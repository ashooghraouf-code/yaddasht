package ir.yaddasht.app

import android.app.Activity
import android.app.KeyguardManager
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.lifecycleScope
import ir.yaddasht.app.data.AppDatabase
import ir.yaddasht.app.ui.screen.DrawScreen
import ir.yaddasht.app.ui.screen.EditorScreen
import ir.yaddasht.app.ui.screen.HomeScreen
import ir.yaddasht.app.ui.screen.TaskEditorScreen
import ir.yaddasht.app.ui.screen.homeThemePrimary
import ir.yaddasht.app.ui.theme.DeepGreen
import ir.yaddasht.app.ui.theme.LalezarFont
import ir.yaddasht.app.ui.theme.MutedGreenText
import ir.yaddasht.app.ui.theme.PaperWhite
import ir.yaddasht.app.ui.theme.Saffron
import ir.yaddasht.app.ui.theme.YaddashtTheme
import ir.yaddasht.app.util.ClipboardToNote
import ir.yaddasht.app.util.NoteLock
import ir.yaddasht.app.util.SyncManager
import ir.yaddasht.app.util.SyncWorker
import ir.yaddasht.app.widget.NoteWidget
import ir.yaddasht.app.widget.TaskWidget
import ir.yaddasht.app.widget.WidgetColorPickerActivity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import android.widget.Toast

const val NEW_NOTE_ID = -1L

sealed class Screen {
    data object Home : Screen()
    data class Editor(val noteId: Long) : Screen()
    data class Draw(val noteId: Long, val isTask: Boolean = false) : Screen()
    data class TaskEditor(val taskId: Long) : Screen()

    companion object {
        val SAVER: Saver<Screen, String> = Saver(
            save = { s ->
                when (s) {
                    is Home -> "home"
                    is Editor -> "e:${s.noteId}"
                    is Draw -> "d:${s.noteId}:${if (s.isTask) 1 else 0}"
                    is TaskEditor -> "t:${s.taskId}"
                }
            },
            restore = { str ->
                when {
                    str.startsWith("e:") -> Editor(str.removePrefix("e:").toLongOrNull() ?: NEW_NOTE_ID)
                    str.startsWith("d:") -> {
                        val parts = str.removePrefix("d:").split(":")
                        Draw(
                            parts.getOrNull(0)?.toLongOrNull() ?: NEW_NOTE_ID,
                            parts.getOrNull(1) == "1"
                        )
                    }
                    str.startsWith("t:") -> TaskEditor(str.removePrefix("t:").toLongOrNull() ?: 0L)
                    else -> Home
                }
            }
        )
    }
}

class MainActivity : FragmentActivity() {
    private var sensorManager: SensorManager? = null
    private var shakeHits = 0
    private var lastHitTime = 0L
    private var lastTrigger = 0L
    private var onShake: (() -> Unit)? = null
    private var clipListener: ClipboardManager.OnPrimaryClipChangedListener? = null

    private val shakeListener = object : SensorEventListener {
        override fun onSensorChanged(e: SensorEvent) {
            val x = e.values[0]
            val y = e.values[1]
            val z = e.values[2]
            val g = kotlin.math.sqrt(x * x + y * y + z * z)
            val now = System.currentTimeMillis()

            if (g > 22) {
                if (now - lastHitTime > 700) shakeHits = 0
                lastHitTime = now
                shakeHits++

                if (shakeHits >= 4 && now - lastTrigger > 3000) {
                    lastTrigger = now
                    shakeHits = 0

                    (getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator)?.let {
                        if (Build.VERSION.SDK_INT >= 26) {
                            it.vibrate(VibrationEffect.createOneShot(70, VibrationEffect.DEFAULT_AMPLITUDE))
                        }
                    }

                    onShake?.invoke()
                }
            }
        }

        override fun onAccuracyChanged(s: Sensor?, a: Int) {}
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        sensorManager = getSystemService(Context.SENSOR_SERVICE) as? SensorManager

        setContent {
            var themeVersion by remember { mutableIntStateOf(0) }
            val appContext = LocalContext.current.applicationContext

            val bgColor = remember(themeVersion) {
                Color(homeThemePrimary(appContext))
            }

            YaddashtTheme(bgColor = bgColor) {
                val context = LocalContext.current
                val dao = remember { AppDatabase.get(context.applicationContext).dao() }
                val taskDao = remember { AppDatabase.get(context.applicationContext).taskDao() }

                // سینک خودکار هنگام بازشدن اپ: صف دوره‌ای WorkManager هم همین‌جا ثبت می‌شود.
                LaunchedEffect(Unit) {
                    withContext(Dispatchers.IO) {
                        try { SyncWorker.enqueuePeriodic(context) } catch (_: Exception) {}
                        try { SyncManager.syncNow(context) } catch (_: Exception) {}
                    }
                }

                var authRequired by remember { mutableStateOf(false) }
                var authChecked by remember { mutableStateOf(false) }
                var authPassed by remember { mutableStateOf(false) }

                val keyguardLauncher = rememberLauncherForActivityResult(
                    ActivityResultContracts.StartActivityForResult()
                ) { result ->
                    if (result.resultCode == Activity.RESULT_OK) {
                        authPassed = true
                        authRequired = false
                    }
                }

                LaunchedEffect(Unit) {
                    val hasLocked = withContext(Dispatchers.IO) {
                        dao.allNotesSync().any { NoteLock.isLocked(it.body) }
                    }

                    if (hasLocked) {
                        val keyguardManager =
                            context.getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager
                        if (keyguardManager.isDeviceSecure) authRequired = true
                    }

                    authChecked = true
                }

                LaunchedEffect(authRequired) {
                    if (authRequired && !authPassed) {
                        val keyguardManager =
                            context.getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager
                        val intent = keyguardManager.createConfirmDeviceCredentialIntent(
                            "قفل چراغ راه 🔒",
                            "با اثر انگشت یا رمز باز کن"
                        )

                        if (intent != null) keyguardLauncher.launch(intent)
                        else {
                            authRequired = false
                            authPassed = true
                        }
                    }
                }

                if (authRequired && !authPassed) {
                    LockScreen {
                        val keyguardManager =
                            context.getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager
                        val intent = keyguardManager.createConfirmDeviceCredentialIntent(
                            "قفل چراغ راه 🔒",
                            "با اثر انگشت یا رمز باز کن"
                        )

                        if (intent != null) keyguardLauncher.launch(intent)
                    }
                } else if (authChecked) {
                    if (intent.getBooleanExtra("open_widget_settings", false)) {
                        startActivity(Intent(this@MainActivity, WidgetColorPickerActivity::class.java))
                        intent.removeExtra("open_widget_settings")
                    }

                    val openNoteId = remember { intent.getLongExtra("note_id", 0L) }
                    val isTaskExtra = remember { intent.getBooleanExtra("is_task", false) }

                    var screen by rememberSaveable(stateSaver = Screen.SAVER) {
                        mutableStateOf<Screen>(
                            when {
                                isTaskExtra && openNoteId > 0 -> Screen.TaskEditor(openNoteId)
                                openNoteId == NEW_NOTE_ID -> Screen.Editor(NEW_NOTE_ID)
                                openNoteId > 0 -> Screen.Editor(openNoteId)
                                else -> Screen.Home
                            }
                        )
                    }

                    LaunchedEffect(screen) {
                        if (screen is Screen.Home) NoteWidget.forceUpdate(this@MainActivity)
                    }

                    DisposableEffect(Unit) {
                        onShake = { screen = Screen.Editor(NEW_NOTE_ID) }
                        onDispose { onShake = null }
                    }

                    when (val s = screen) {
                        is Screen.Home -> HomeScreen(
                            dao = dao,
                            taskDao = taskDao,
                            onOpenNote = { screen = Screen.Editor(it) },
                            onNewNote = { screen = Screen.Editor(NEW_NOTE_ID) },
                            onOpenTask = { screen = Screen.TaskEditor(it) },
                            onThemeChanged = { themeVersion++ }
                        )

                        is Screen.Editor -> EditorScreen(
                            dao = dao,
                            noteId = s.noteId,
                            onBack = { screen = Screen.Home },
                            onOpenDraw = { screen = Screen.Draw(it, false) }
                        )

                        is Screen.Draw -> DrawScreen(
                            dao = dao,
                            noteId = s.noteId,
                            isTask = s.isTask,
                            taskDao = taskDao,
                            onBack = {
                                screen = if (s.isTask) Screen.TaskEditor(s.noteId) else Screen.Editor(s.noteId)
                            }
                        )

                        is Screen.TaskEditor -> TaskEditorScreen(
                            taskDao = taskDao,
                            taskId = s.taskId,
                            onBack = { screen = Screen.Home },
                            onOpenDraw = { screen = Screen.Draw(it, true) }
                        )
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)?.let {
            sensorManager?.registerListener(shakeListener, it, SensorManager.SENSOR_DELAY_UI)
        }
        val cm = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        val listener = clipListener ?: ClipboardManager.OnPrimaryClipChangedListener {
            captureClipboard()
        }.also { clipListener = it }
        cm?.addPrimaryClipChangedListener(listener)
        NoteWidget.forceUpdate(this)
        TaskWidget.forceUpdate(this)
    }

    override fun onPause() {
        super.onPause()
        sensorManager?.unregisterListener(shakeListener)
        val cm = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipListener?.let { cm?.removePrimaryClipChangedListener(it) }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) captureClipboard()
    }

    // کپی خودکار در یادداشت: فقط وقتی پنجره اپ فوکوس دارد (محدودیت اندروید ۱۰ به بعد).
    private fun captureClipboard() {
        if (!ClipboardToNote.isEnabled(this)) return
        lifecycleScope.launch {
            val added = try {
                ClipboardToNote.captureIfNeeded(this@MainActivity)
            } catch (_: Exception) {
                false
            }
            if (added) {
                Toast.makeText(this@MainActivity, "متن کپی به یادداشت اضافه شد ✅", Toast.LENGTH_SHORT).show()
            }
        }
    }
}

@Composable
private fun LockScreen(onUnlock: () -> Unit) {
    Box(
        Modifier
            .fillMaxSize()
            .background(DeepGreen),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("🏮", fontSize = 60.sp)
            Spacer(Modifier.height(12.dp))
            Text(
                "چراغ راه قفل است",
                fontFamily = LalezarFont,
                fontSize = 26.sp,
                color = PaperWhite
            )
            Spacer(Modifier.height(6.dp))
            Text(
                "یادداشت محرمانه داری؛ اول خودت را ثابت کن!",
                fontSize = 12.sp,
                color = MutedGreenText
            )
            Spacer(Modifier.height(20.dp))
            Button(
                onClick = onUnlock,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Saffron,
                    contentColor = DeepGreen
                )
            ) {
                Text(
                    "باز کردن 🔓",
                    fontFamily = LalezarFont,
                    fontSize = 16.sp
                )
            }
        }
    }
}
