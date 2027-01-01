package ir.yaddasht.app.util

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

sealed class DictationState {
    object Idle : DictationState()
    object Listening : DictationState()
    object Hearing : DictationState()
    object Restarting : DictationState()
    data class Error(val message: String) : DictationState()
}

class ContinuousDictation(private val context: Context) {

    private val mainHandler = Handler(Looper.getMainLooper())
    private var recognizer: SpeechRecognizer? = null

    @Volatile
    private var active = false

    private var sessionSeq = 0
    private var sessionTerminal = false
    private var sessionReady = false
    private var restartScheduled = false
    private var partialSalvagedSeq = -1
    private var readyWatchdog: Runnable? = null
    private var endWatchdog: Runnable? = null
    private var restartRunnable: Runnable? = null
    private var failuresWithoutReady = 0
    private var networkStreak = 0
    private var startFailureStreak = 0

    private val _committed = MutableStateFlow<String>("")
    val committed: StateFlow<String> = _committed

    private val _partial = MutableStateFlow<String>("")
    val partial: StateFlow<String> = _partial

    private val _state = MutableStateFlow<DictationState>(DictationState.Idle)
    val state: StateFlow<DictationState> = _state

    val isAvailable: Boolean
        get() = SpeechRecognizer.isRecognitionAvailable(context)

    private fun makeListener(seq: Int) = object : RecognitionListener {
        private fun valid(): Boolean = active && seq == sessionSeq && !sessionTerminal

        override fun onReadyForSpeech(params: Bundle?) {
            if (!valid()) return
            sessionReady = true
            failuresWithoutReady = 0
            startFailureStreak = 0
            cancelReadyWatchdog()
            _state.value = DictationState.Listening
        }

        override fun onBeginningOfSpeech() {
            if (!valid()) return
            cancelReadyWatchdog()
            _state.value = DictationState.Hearing
        }

        override fun onRmsChanged(rmsdB: Float) {}
        override fun onBufferReceived(buffer: ByteArray?) {}

        override fun onEndOfSpeech() {
            if (!valid()) return
            armEndWatchdog(seq)
        }

        override fun onError(error: Int) {
            if (!valid()) return
            sessionTerminal = true
            cancelWatchdogs()
            when (error) {
                SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> {
                    salvagePartial(seq)
                    fail("دسترسی میکروفون نداری؛ دیکته متوقف شد.")
                }
                SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> {
                    scheduleRestart(seq, 700L)
                }
                SpeechRecognizer.ERROR_CLIENT -> {
                    salvagePartial(seq)
                    resetRecognizer()
                    scheduleRestart(seq, 600L)
                }
                SpeechRecognizer.ERROR_AUDIO -> {
                    salvagePartial(seq)
                    resetRecognizer()
                    scheduleRestart(seq, 500L)
                }
                SpeechRecognizer.ERROR_SPEECH_TIMEOUT, SpeechRecognizer.ERROR_NO_MATCH -> {
                    salvagePartial(seq)
                    if (sessionReady) scheduleRestart(seq, 220L) else noReadyFailure(seq)
                }
                SpeechRecognizer.ERROR_NETWORK_TIMEOUT, SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_SERVER -> {
                    salvagePartial(seq)
                    networkStreak++
                    if (sessionReady) {
                        scheduleRestart(seq, networkDelay())
                    } else {
                        noReadyFailure(seq)
                    }
                }
                else -> {
                    salvagePartial(seq)
                    if (sessionReady) scheduleRestart(seq, 400L) else noReadyFailure(seq)
                }
            }
        }

        override fun onResults(results: Bundle?) {
            if (!valid()) return
            sessionTerminal = true
            cancelWatchdogs()
            val text = results
                ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                ?.firstOrNull()
            if (!text.isNullOrBlank()) {
                appendFinal(text)
                _partial.value = ""
                failuresWithoutReady = 0
                networkStreak = 0
                startFailureStreak = 0
                scheduleRestart(seq, 100L)
            } else {
                salvagePartial(seq)
                if (sessionReady) scheduleRestart(seq, 220L) else noReadyFailure(seq)
            }
        }

        override fun onPartialResults(partialResults: Bundle?) {
            if (!valid()) return
            val text = partialResults
                ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                ?.firstOrNull()
            if (!text.isNullOrBlank()) {
                cancelReadyWatchdog()
                _partial.value = text
                _state.value = DictationState.Hearing
            }
        }

        override fun onEvent(eventType: Int, params: Bundle?) {}
    }

    fun start() {
        if (active) return
        if (!isAvailable) {
            fail("این دستگاه سرویس گفتار فعال ندارد.")
            return
        }
        active = true
        failuresWithoutReady = 0
        networkStreak = 0
        startFailureStreak = 0
        partialSalvagedSeq = -1
        _committed.value = ""
        _partial.value = ""
        _state.value = DictationState.Listening
        beginListening()
    }

    fun stop(): String {
        val p = _partial.value.trim()
        val full = when {
            p.isNotBlank() && _committed.value.isBlank() -> p
            p.isNotBlank() -> _committed.value + "\n" + p
            else -> _committed.value
        }
        sessionSeq++
        active = false
        cancelAllTasks()
        mainHandler.removeCallbacksAndMessages(null)
        try { recognizer?.cancel() } catch (_: Exception) {}
        resetRecognizer()
        _partial.value = ""
        _committed.value = ""
        _state.value = DictationState.Idle
        return full
    }

    fun cancel() {
        sessionSeq++
        active = false
        cancelAllTasks()
        mainHandler.removeCallbacksAndMessages(null)
        try { recognizer?.cancel() } catch (_: Exception) {}
        resetRecognizer()
        _partial.value = ""
        _committed.value = ""
        _state.value = DictationState.Idle
    }

    fun release() {
        cancel()
    }

    private fun buildIntent(): Intent =
        Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(
                RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
            )
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "fa-IR")
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "fa-IR")
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 4500L)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 4000L)
        }

    private fun beginListening() {
        if (!active) return
        cancelWatchdogs()
        restartScheduled = false
        restartRunnable = null
        sessionSeq++
        val seq = sessionSeq
        sessionTerminal = false
        sessionReady = false

        val r = recognizer ?: try {
            SpeechRecognizer.createSpeechRecognizer(context)
        } catch (_: Exception) {
            onStartFailure(seq)
            return
        }.also { recognizer = it }

        r.setRecognitionListener(makeListener(seq))
        try {
            r.startListening(buildIntent())
            _state.value = DictationState.Listening
            armReadyWatchdog(seq)
        } catch (_: Exception) {
            onStartFailure(seq)
        }
    }

    private fun onStartFailure(seq: Int) {
        if (!active || seq != sessionSeq) return
        sessionTerminal = true
        cancelWatchdogs()
        resetRecognizer()
        startFailureStreak++
        if (startFailureStreak >= 4) {
            fail("شروع دیکته ناموفق بود. میکروفون/سرویس گفتار را بررسی کن.")
        } else {
            scheduleRestart(seq, 600L * startFailureStreak)
        }
    }

    private fun noReadyFailure(seq: Int) {
        failuresWithoutReady++
        if (failuresWithoutReady >= 6) {
            fail("سرویس گفتار پاسخ نداد؛ چند بار تلاش کرد و متوقف شد.")
            return
        }
        val delay = (500L * failuresWithoutReady).coerceAtMost(3000L)
        scheduleRestart(seq, delay)
    }

    private fun networkDelay(): Long = when {
        networkStreak <= 1 -> 500L
        networkStreak == 2 -> 1000L
        networkStreak == 3 -> 2000L
        else -> 4000L
    }

    private fun armReadyWatchdog(seq: Int) {
        cancelReadyWatchdog()
        val r = Runnable {
            if (active && seq == sessionSeq && !sessionTerminal && !sessionReady) {
                sessionTerminal = true
                resetRecognizer()
                failuresWithoutReady++
                if (failuresWithoutReady >= 4) {
                    fail("سرویس گفتار آماده نشد؛ دیکته متوقف شد. دوباره تلاش کن.")
                } else {
                    scheduleRestart(seq, 800L)
                }
            }
        }
        readyWatchdog = r
        mainHandler.postDelayed(r, 8000L)
    }

    private fun armEndWatchdog(seq: Int) {
        cancelEndWatchdog()
        val r = Runnable {
            if (active && seq == sessionSeq && !sessionTerminal) {
                sessionTerminal = true
                salvagePartial(seq)
                try { recognizer?.cancel() } catch (_: Exception) {}
                scheduleRestart(seq, 150L)
            }
        }
        endWatchdog = r
        mainHandler.postDelayed(r, 2500L)
    }

    private fun cancelReadyWatchdog() {
        readyWatchdog?.let { mainHandler.removeCallbacks(it) }
        readyWatchdog = null
    }

    private fun cancelEndWatchdog() {
        endWatchdog?.let { mainHandler.removeCallbacks(it) }
        endWatchdog = null
    }

    private fun cancelWatchdogs() {
        cancelReadyWatchdog()
        cancelEndWatchdog()
    }

    private fun cancelAllTasks() {
        cancelWatchdogs()
        restartRunnable?.let { mainHandler.removeCallbacks(it) }
        restartRunnable = null
        restartScheduled = false
    }

    private fun scheduleRestart(seq: Int, delayMs: Long) {
        if (!active || restartScheduled || seq != sessionSeq) return
        restartScheduled = true
        _state.value = DictationState.Restarting
        val r = Runnable {
            restartRunnable = null
            restartScheduled = false
            if (active && seq == sessionSeq) {
                beginListening()
            }
        }
        restartRunnable = r
        mainHandler.postDelayed(r, delayMs.coerceAtLeast(80L))
    }

    private fun salvagePartial(seq: Int) {
        if (partialSalvagedSeq == seq) return
        partialSalvagedSeq = seq
        val p = _partial.value.trim()
        if (p.isNotBlank()) appendFinal(p)
        _partial.value = ""
    }

    private fun resetRecognizer() {
        try { recognizer?.destroy() } catch (_: Exception) {}
        recognizer = null
    }

    private fun appendFinal(text: String) {
        val t = text.trim()
        if (t.isBlank()) return
        _committed.value = if (_committed.value.isBlank()) {
            t
        } else {
            _committed.value + "\n" + t
        }
    }

    private fun fail(message: String) {
        if (_partial.value.isNotBlank()) salvagePartial(sessionSeq)
        sessionSeq++
        active = false
        cancelAllTasks()
        mainHandler.removeCallbacksAndMessages(null)
        _state.value = DictationState.Error(message)
        resetRecognizer()
    }
}
