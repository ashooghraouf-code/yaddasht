package ir.yaddasht.app.tools

import android.os.SystemClock
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

private fun fmtClock(ms: Long): String {
    val totalSec = ms / 1000
    val h = totalSec / 3600
    val m = (totalSec % 3600) / 60
    val s = totalSec % 60
    val cs = (ms % 1000) / 10
    return if (h > 0) faDigits("%d:%02d:%02d".format(h, m, s))
    else faDigits("%02d:%02d.%02d".format(m, s, cs))
}

// ================= کرنومتر =================
@Composable
internal fun StopwatchTool() {
    var running by remember { mutableStateOf(false) }
    var base by remember { mutableStateOf(0L) }
    var startAt by remember { mutableStateOf(0L) }
    var tick by remember { mutableIntStateOf(0) }
    val laps = remember { mutableStateListOf<Long>() }
    LaunchedEffect(running) {
        while (running) {
            delay(30)
            tick++
        }
    }
    val elapsed = remember(tick, running) { base + if (running) SystemClock.elapsedRealtime() - startAt else 0L }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Box(
            Modifier.fillMaxWidth().padding(top = 20.dp).clip(RoundedCornerShape(18.dp)).background(Tb.surface)
                .border(1.dp, Tb.border, RoundedCornerShape(18.dp)).padding(vertical = 30.dp),
            contentAlignment = Alignment.Center
        ) { Text(fmtClock(elapsed), color = Tb.gold, fontSize = 46.sp, fontWeight = FontWeight.Bold) }
        Spacer(Modifier.height(20.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            KeyBtn(if (running) "توقف" else "شروع", Modifier.weight(1f), if (running) Tb.red else Tb.green, Color.White) {
                if (running) { base = elapsed; running = false }
                else { startAt = SystemClock.elapsedRealtime(); running = true }
            }
            KeyBtn("Lap", Modifier.weight(1f), Tb.card, Tb.teal) { if (running) laps.add(0, elapsed) }
            KeyBtn("صفر", Modifier.weight(1f), Tb.surface, Tb.muted) { running = false; base = 0L; laps.clear() }
        }
        if (laps.isNotEmpty()) {
            Spacer(Modifier.height(16.dp))
            Text("ثبت‌ها", color = Tb.muted, fontSize = 12.sp)
            laps.forEachIndexed { i, l ->
                Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Lap ${(laps.size - i).faNum()}", color = Tb.muted, fontSize = 13.sp)
                    Text(fmtClock(l), color = Tb.text, fontSize = 14.sp)
                }
            }
        }
    }
}

// ================= تایمر =================
@Composable
internal fun TimerTool() {
    val context = LocalContext.current
    var minutes by remember { mutableStateOf("5") }
    var seconds by remember { mutableStateOf("0") }
    var remaining by remember { mutableStateOf(0L) }
    var running by remember { mutableStateOf(false) }
    var finished by remember { mutableStateOf(false) }
    val total = ((minutes.toNum() ?: 0.0) * 60 + (seconds.toNum() ?: 0.0)).toLong() * 1000
    LaunchedEffect(running) {
        while (running && remaining > 0) {
            delay(100)
            remaining = (remaining - 100).coerceAtLeast(0)
            if (remaining == 0L) {
                running = false
                finished = true
                vibrate(context)
            }
        }
    }
    val shown = if (running || remaining > 0) remaining else total
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Box(
            Modifier.fillMaxWidth().padding(top = 10.dp).clip(RoundedCornerShape(18.dp)).background(Tb.surface)
                .border(1.dp, Tb.border, RoundedCornerShape(18.dp)).padding(vertical = 28.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                faDigits("%02d:%02d".format(shown / 1000 / 60, (shown / 1000) % 60)),
                color = if (finished) Tb.green else Tb.gold, fontSize = 46.sp, fontWeight = FontWeight.Bold
            )
        }
        if (finished) { Spacer(Modifier.height(10.dp)); ResultBox("پایان", "زمان تمام شد ⏰", Tb.green) }
        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.weight(1f)) { NumField("دقیقه", minutes) { minutes = it } }
            Box(Modifier.weight(1f)) { NumField("ثانیه", seconds) { seconds = it } }
        }
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(1, 3, 5, 10, 15, 30, 60).forEach { m ->
                SegBtn("${m.faNum()} دقیقه", false) { minutes = m.toString(); seconds = "0"; remaining = 0; finished = false; running = false }
            }
        }
        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            KeyBtn(if (running) "توقف" else "شروع", Modifier.weight(1f), if (running) Tb.red else Tb.green, Color.White) {
                if (running) running = false
                else {
                    finished = false
                    if (remaining <= 0) remaining = total
                    if (remaining > 0) running = true
                }
            }
            KeyBtn("صفر", Modifier.weight(1f), Tb.surface, Tb.muted) { running = false; remaining = 0; finished = false }
        }
    }
}

// ================= پومودورو =================
@Composable
internal fun PomodoroTool() {
    val context = LocalContext.current
    val work = 25 * 60; val shortBreak = 5 * 60; val longBreak = 15 * 60
    var phase by remember { mutableIntStateOf(0) }
    var cycle by remember { mutableIntStateOf(0) }
    var remaining by remember { mutableIntStateOf(work) }
    var running by remember { mutableStateOf(false) }
    LaunchedEffect(running) {
        while (running) {
            delay(1000)
            if (remaining > 1) remaining--
            else {
                vibrate(context)
                when (phase) {
                    0 -> {
                        cycle++
                        phase = if (cycle % 4 == 0) 2 else 1
                        remaining = if (phase == 2) longBreak else shortBreak
                    }
                    else -> { phase = 0; remaining = work }
                }
                running = false
            }
        }
    }
    val phaseName = when (phase) { 0 -> "تمرکز"; 1 -> "استراحت کوتاه"; 2 -> "استراحت بلند"; else -> "تمرکز" }
    val phaseColor = when (phase) { 0 -> Tb.red; 1 -> Tb.green; 2 -> Tb.teal; else -> Tb.gold }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally) {
        Spacer(Modifier.height(8.dp))
        Text("پومودورو ${cycle.faNum()}", color = Tb.muted, fontSize = 13.sp)
        Spacer(Modifier.height(12.dp))
        Box(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Tb.surface)
                .border(1.dp, Tb.border, RoundedCornerShape(20.dp)).padding(vertical = 30.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(phaseName, color = phaseColor, fontSize = 14.sp)
                Spacer(Modifier.height(8.dp))
                Text(
                    faDigits("%02d:%02d".format(remaining / 60, remaining % 60)),
                    color = Tb.text, fontSize = 48.sp, fontWeight = FontWeight.Bold
                )
            }
        }
        Spacer(Modifier.height(18.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            KeyBtn(if (running) "توقف" else "شروع", Modifier.weight(1f), if (running) Tb.red else Tb.green, Color.White) {
                running = !running
            }
            KeyBtn("ریست", Modifier.weight(1f), Tb.surface, Tb.muted) {
                running = false; phase = 0; cycle = 0; remaining = work
            }
        }
        Spacer(Modifier.height(10.dp))
        Text("چرخهٔ ۲۵ دقیقه کار · ۵ دقیقه استراحت · هر ۴ چرخه ۱۵ دقیقه استراحت بلند", color = Tb.muted, fontSize = 11.sp)
    }
}

// ================= ساعت جهانی =================
private data class CityClock(val name: String, val zone: String)

private val WORLD_CITIES = listOf(
    CityClock("تهران", "Asia/Tehran"), CityClock("دبی", "Asia/Dubai"), CityClock("استانبول", "Europe/Istanbul"),
    CityClock("بغداد", "Asia/Baghdad"), CityClock("ریاض", "Asia/Riyadh"), CityClock("کابل", "Asia/Kabul"),
    CityClock("مسکو", "Europe/Moscow"), CityClock("لندن", "Europe/London"), CityClock("پاریس", "Europe/Paris"),
    CityClock("نیویورک", "America/New_York"), CityClock("لس‌آنجلس", "America/Los_Angeles"),
    CityClock("توکیو", "Asia/Tokyo"), CityClock("سیدنی", "Australia/Sydney")
)

@Composable
internal fun WorldClockTool() {
    var tick by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1000)
            tick++
        }
    }
    val now = remember(tick) { ZonedDateTime.now() }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Text("وقت فعلی: ${faDigits(now.format(DateTimeFormatter.ofPattern("yyyy/MM/dd HH:mm:ss")))}", color = Tb.muted, fontSize = 12.sp)
        Spacer(Modifier.height(10.dp))
        WORLD_CITIES.forEach { c ->
            val z = remember(tick, c.zone) { try { ZonedDateTime.now(ZoneId.of(c.zone)) } catch (_: Exception) { null } }
            Row(
                Modifier.fillMaxWidth().padding(vertical = 4.dp).clip(RoundedCornerShape(12.dp))
                    .background(Tb.surface).border(1.dp, Tb.border, RoundedCornerShape(12.dp)).padding(12.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(c.name, color = Tb.text, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    Text(c.zone, color = Tb.muted, fontSize = 10.sp)
                }
                if (z == null) Text("—", color = Tb.muted)
                else Column(horizontalAlignment = Alignment.End) {
                    Text(faDigits(z.format(DateTimeFormatter.ofPattern("HH:mm"))), color = Tb.gold, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    Text(faDigits(z.format(DateTimeFormatter.ofPattern("yyyy/MM/dd"))) + " · " + z.dayOfWeek.getDisplayName(java.time.format.TextStyle.SHORT, Locale.ENGLISH), color = Tb.muted, fontSize = 10.sp)
                }
            }
            Spacer(Modifier.height(2.dp))
        }
    }
}
