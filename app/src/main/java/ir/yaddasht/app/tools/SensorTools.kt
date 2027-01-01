package ir.yaddasht.app.tools

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.location.Location
import android.location.LocationManager
import android.media.MediaRecorder
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.sqrt

// ---------- اتصال به سنسور ----------
@Composable
private fun sensorEffect(type: Int, onEvent: (SensorEvent) -> Unit): Boolean {
    val context = LocalContext.current
    var has by remember { mutableStateOf(false) }
    val latest = rememberUpdatedState(onEvent)
    DisposableEffect(type) {
        val sm = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val s = sm?.getDefaultSensor(type)
        has = s != null
        val listener = object : SensorEventListener {
            override fun onSensorChanged(e: SensorEvent) { latest.value(e) }
            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
        }
        if (s != null) sm?.registerListener(listener, s, SensorManager.SENSOR_DELAY_UI)
        onDispose { sm?.unregisterListener(listener) }
    }
    return has
}

@Composable
private fun NoSensor(name: String) {
    ResultBox("سنسور موجود نیست", "این دستگاه $name ندارد", Tb.red)
}

// ================= تراز دیجیتال =================
@Composable
internal fun LevelTool() {
    var ax by remember { mutableStateOf(0f) }
    var ay by remember { mutableStateOf(0f) }
    val has = sensorEffect(Sensor.TYPE_ACCELEROMETER) { e ->
        ax = e.values[0]; ay = e.values[1]
    }
    val roll = Math.toDegrees(atan2(ax.toDouble(), 9.81)).toFloat()
    val pitch = Math.toDegrees(atan2(ay.toDouble(), 9.81)).toFloat()
    val level = abs(roll) < 1.5f && abs(pitch) < 1.5f
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally) {
        if (!has) { NoSensor("شتاب‌سنج"); return@Column }
        Box(
            Modifier.padding(top = 16.dp).size(240.dp).clip(CircleShape).background(Tb.surface)
                .border(2.dp, if (level) Tb.green else Tb.border, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Box(Modifier.size(90.dp).clip(CircleShape).border(1.dp, Tb.border, CircleShape))
            Box(
                Modifier.align(Alignment.Center).size(26.dp).clip(CircleShape).background(if (level) Tb.green else Tb.gold)
                    .graphicsLayer {
                        translationX = (-roll / 30f).coerceIn(-1f, 1f) * 100.dp.toPx()
                        translationY = (pitch / 30f).coerceIn(-1f, 1f) * 100.dp.toPx()
                    }
            )
        }
        Spacer(Modifier.height(18.dp))
        if (level) ResultBox("وضعیت", "تراز است ✅", Tb.green)
        else ResultBox("وضعیت", "کمی کج است", Tb.muted)
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ResultBox("شیب افقی", faDigits(String.format("%.1f", roll)) + "°", Tb.gold, Modifier.weight(1f))
            ResultBox("شیب عمودی", faDigits(String.format("%.1f", pitch)) + "°", Tb.teal, Modifier.weight(1f))
        }
    }
}

// ================= نورسنج =================
@Composable
internal fun LuxTool() {
    var lux by remember { mutableStateOf(0f) }
    var maxLux by remember { mutableStateOf(0f) }
    val ok = sensorEffect(Sensor.TYPE_LIGHT) { e ->
        lux = e.values[0]
        if (lux > maxLux) maxLux = lux
    }
    val fraction = (log10((lux + 1f).toDouble()) / log10(2000.0)).coerceIn(0.0, 1.0).toFloat()
    val label = when {
        lux < 10 -> "خیلی کم (شب)"
        lux < 50 -> "کم (اتاق)"
        lux < 300 -> "متوسط"
        lux < 1000 -> "روشن"
        else -> "خیلی روشن (آفتاب)"
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        if (!ok) { NoSensor("نورسنج"); return@Column }
        ResultBox("نور محیط", "${money(lux.toDouble())} lux", Tb.gold)
        Spacer(Modifier.height(10.dp))
        Box(Modifier.fillMaxWidth().height(18.dp).clip(RoundedCornerShape(9.dp)).background(Tb.surface)) {
            Box(Modifier.fillMaxWidth(fraction).height(18.dp).clip(RoundedCornerShape(9.dp)).background(Tb.gold))
        }
        Spacer(Modifier.height(10.dp))
        ResultBox("وضعیت", label, Tb.teal)
        Spacer(Modifier.height(8.dp))
        ResultBox("بیشترین مقدار", "${money(maxLux.toDouble())} lux", Tb.muted)
    }
}

// ================= فشارسنج و ارتفاع‌سنج =================
@Composable
internal fun BarometerTool() {
    var hpa by remember { mutableStateOf(0f) }
    val ok = sensorEffect(Sensor.TYPE_PRESSURE) { e -> hpa = e.values[0] }
    val altitude = if (hpa > 0f) 44330.0 * (1.0 - (hpa / 1013.25).toDouble().pow(0.1903)) else 0.0
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        if (!ok) { NoSensor("فشارسنج"); return@Column }
        ResultBox("فشار هوا", faDigits(String.format("%.1f", hpa)) + " hPa", Tb.gold)
        Spacer(Modifier.height(8.dp))
        ResultBox("ارتفاع تقریبی", "${money(altitude)} متر", Tb.teal)
        Spacer(Modifier.height(8.dp))
        Text("ارتفاع از روی فشار استاندارد در سطح دریا حساب می‌شود و ممکن است چند متر خطا داشته باشد.", color = Tb.muted, fontSize = 11.sp)
    }
}

// ================= نمایش مقادیر خام سنسورها =================
@Composable
internal fun RawSensorsTool() {
    var acc by remember { mutableStateOf(floatArrayOf(0f, 0f, 0f)) }
    var gyro by remember { mutableStateOf(floatArrayOf(0f, 0f, 0f)) }
    var mag by remember { mutableStateOf(floatArrayOf(0f, 0f, 0f)) }
    val okA = sensorEffect(Sensor.TYPE_ACCELEROMETER) { e -> acc = e.values.copyOf(3) }
    val okG = sensorEffect(Sensor.TYPE_GYROSCOPE) { e -> gyro = e.values.copyOf(3) }
    val okM = sensorEffect(Sensor.TYPE_MAGNETIC_FIELD) { e -> mag = e.values.copyOf(3) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        ResultBox("شتاب‌سنج (m/s²)", if (okA) vectorText(acc) else "ندارد", Tb.gold)
        Spacer(Modifier.height(8.dp))
        ResultBox("ژیروسکوپ (rad/s)", if (okG) vectorText(gyro) else "ندارد", Tb.teal)
        Spacer(Modifier.height(8.dp))
        ResultBox("مغناطیس‌سنج (µT)", if (okM) vectorText(mag) else "ندارد", Tb.green)
        Spacer(Modifier.height(8.dp))
        ResultBox("شدت میدان مغناطیسی", if (okM) faDigits(String.format("%.1f", sqrt(mag[0] * mag[0] + mag[1] * mag[1] + mag[2] * mag[2]))) + " µT" else "—", Tb.muted)
    }
}

private fun vectorText(v: FloatArray): String =
    "x: ${faDigits(String.format("%.2f", v[0]))} · y: ${faDigits(String.format("%.2f", v[1]))} · z: ${faDigits(String.format("%.2f", v[2]))}"

// ================= لرزش‌سنج =================
@Composable
internal fun SeismoTool() {
    var current by remember { mutableStateOf(0f) }
    var peak by remember { mutableStateOf(0f) }
    val history = remember { mutableListOf<Float>() }
    var tick by remember { mutableIntStateOf(0) }
    var gravity by remember { mutableStateOf(9.81f) }
    val ok = sensorEffect(Sensor.TYPE_ACCELEROMETER) { e ->
        val mag = sqrt(e.values[0] * e.values[0] + e.values[1] * e.values[1] + e.values[2] * e.values[2])
        gravity = gravity * 0.95f + mag * 0.05f
        val v = abs(mag - gravity)
        current = v
        if (v > peak) peak = v
        if (history.size >= 60) history.removeAt(0)
        history.add(v)
        tick++
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        if (!ok) { NoSensor("شتاب‌سنج"); return@Column }
        ResultBox("لرزش فعلی", faDigits(String.format("%.2f", current)) + " m/s²", Tb.gold)
        Spacer(Modifier.height(8.dp))
        ResultBox("بیشترین لرزش", faDigits(String.format("%.2f", peak)) + " m/s²", Tb.teal)
        Spacer(Modifier.height(12.dp))
        Row(
            Modifier.fillMaxWidth().height(110.dp).clip(RoundedCornerShape(12.dp)).background(Tb.surface).padding(6.dp),
            verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            val data = remember(tick) { history.toList() }
            data.forEach { v ->
                val h = (v / 5f).coerceIn(0.02f, 1f)
                Box(Modifier.weight(1f).height((100 * h).dp).background(if (v > 2f) Tb.red else Tb.gold))
            }
        }
        Spacer(Modifier.height(10.dp))
        OutlinedButtonRow("صفر کردن بیشینه", "لمس کنید") { peak = 0f; history.clear() }
    }
}

// ================= صداسنج =================
@Composable
internal fun DecibelTool() {
    val context = LocalContext.current
    var granted by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED)
    }
    val perm = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted = it }
    var db by remember { mutableStateOf(-90f) }
    var maxDb by remember { mutableStateOf(-90f) }
    var running by remember { mutableStateOf(false) }
    var recorder by remember { mutableStateOf<MediaRecorder?>(null) }
    DisposableEffect(granted) {
        if (granted) {
            try {
                @Suppress("DEPRECATION")
                val mr = MediaRecorder()
                mr.setAudioSource(MediaRecorder.AudioSource.MIC)
                mr.setOutputFormat(MediaRecorder.OutputFormat.THREE_GPP)
                mr.setAudioEncoder(MediaRecorder.AudioEncoder.AMR_NB)
                mr.setOutputFile(context.cacheDir.absolutePath + "/decibel_tmp.3gp")
                mr.prepare()
                mr.start()
                recorder = mr
                running = true
            } catch (_: Exception) { running = false }
        }
        onDispose {
            running = false
            try { recorder?.stop() } catch (_: Exception) {}
            try { recorder?.release() } catch (_: Exception) {}
            recorder = null
        }
    }
    LaunchedEffect(running) {
        while (running) {
            delay(120)
            try {
                val amp = recorder?.maxAmplitude ?: 0
                val d = if (amp > 0) 20 * log10(amp / 32767.0).toFloat() else -90f
                db = d.coerceAtLeast(-90f)
                if (db > maxDb) maxDb = db
            } catch (_: Exception) {}
        }
    }
    val fraction = ((db + 90f) / 90f).coerceIn(0f, 1f)
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        if (!granted) {
            Text("برای اندازه‌گیری صدا به مجوز میکروفون نیاز است.", color = Tb.muted, fontSize = 12.sp)
            Spacer(Modifier.height(10.dp))
            OutlinedButtonRow("دادن مجوز میکروفون", "لمس کنید") { perm.launch(Manifest.permission.RECORD_AUDIO) }
            return@Column
        }
        ResultBox("سطح صدا", faDigits(String.format("%.1f", db)) + " dBFS", Tb.gold)
        Spacer(Modifier.height(10.dp))
        Box(Modifier.fillMaxWidth().height(16.dp).clip(RoundedCornerShape(8.dp)).background(Tb.surface)) {
            Box(Modifier.fillMaxWidth(fraction).height(16.dp).clip(RoundedCornerShape(8.dp)).background(if (db > -10f) Tb.red else Tb.teal))
        }
        Spacer(Modifier.height(10.dp))
        ResultBox("بیشترین سطح", faDigits(String.format("%.1f", maxDb)) + " dBFS", Tb.muted)
        Spacer(Modifier.height(8.dp))
        OutlinedButtonRow("صفر کردن بیشینه", "لمس کنید") { maxDb = -90f }
        Spacer(Modifier.height(8.dp))
        Text("عدد dBFS نسبت به بلندترین صدای قابل ثبت میکروفون است؛ صفر یعنی بلندترین صدا.", color = Tb.muted, fontSize = 11.sp)
    }
}

// ================= خط‌کش =================
@Composable
internal fun RulerTool() {
    val context = LocalContext.current
    val dm = context.resources.displayMetrics
    val dpi = dm.xdpi
    val widthCm = if (dpi > 0) dm.widthPixels / dpi * 2.54 else 0.0
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        ResultBox("عرض صفحه", faDigits(String.format("%.1f", widthCm)) + " سانتی‌متر", Tb.gold)
        Spacer(Modifier.height(12.dp))
        Canvas(Modifier.fillMaxWidth().height(90.dp).clip(RoundedCornerShape(12.dp)).background(Tb.surface)) {
            val pxPerMm = dpi / 25.4f
            var mm = 0
            var x = 0f
            while (x <= size.width) {
                val len = if (mm % 10 == 0) size.height * 0.75f else if (mm % 5 == 0) size.height * 0.55f else size.height * 0.35f
                drawLine(
                    color = if (mm % 10 == 0) Color(0xFFFFB74D) else Color(0xFF8B949E),
                    start = Offset(x, 0f), end = Offset(x, len), strokeWidth = if (mm % 10 == 0) 3f else 1.5f
                )
                mm++
                x = mm * pxPerMm
            }
        }
        Spacer(Modifier.height(6.dp))
        Text("هر خط بلند = ۱ سانتی‌متر · خط کوتاه = ۱ میلی‌متر", color = Tb.muted, fontSize = 11.sp)
        Spacer(Modifier.height(12.dp))
        ResultBox("دقت تخمینی", "بر اساس ${dpi.toInt().faNum()} dpi صفحه", Tb.muted)
    }
}

// ================= فاصله‌سنج و سرعت‌سنج GPS =================
@Composable
internal fun GpsMeterTool() {
    val context = LocalContext.current
    var granted by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED)
    }
    val perm = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted = it }
    var running by remember { mutableStateOf(false) }
    var speed by remember { mutableStateOf(0f) }
    var distance by remember { mutableStateOf(0.0) }
    var lat by remember { mutableStateOf(0.0) }
    var lng by remember { mutableStateOf(0.0) }
    var accuracy by remember { mutableStateOf(0f) }
    var lastLoc by remember { mutableStateOf<Location?>(null) }
    LaunchedEffect(running, granted) {
        if (!running || !granted) return@LaunchedEffect
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
        while (running) {
            try {
                val loc = lm?.getLastKnownLocation(LocationManager.GPS_PROVIDER)
                    ?: lm?.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
                if (loc != null) {
                    speed = if (loc.hasSpeed()) loc.speed else 0f
                    accuracy = loc.accuracy
                    lat = loc.latitude; lng = loc.longitude
                    val prev = lastLoc
                    if (prev != null) distance += prev.distanceTo(loc).toDouble()
                    lastLoc = loc
                }
            } catch (_: Exception) {}
            delay(1000)
        }
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        if (!granted) {
            Text("برای اندازه‌گیری فاصله و سرعت به مجوز موقعیت نیاز است.", color = Tb.muted, fontSize = 12.sp)
            Spacer(Modifier.height(10.dp))
            OutlinedButtonRow("دادن مجوز موقعیت", "لمس کنید") { perm.launch(Manifest.permission.ACCESS_FINE_LOCATION) }
            return@Column
        }
        ResultBox("سرعت", faDigits(String.format("%.1f", speed * 3.6f)) + " کیلومتر/ساعت", Tb.gold)
        Spacer(Modifier.height(8.dp))
        ResultBox("فاصلهٔ طی‌شده", if (distance >= 1000) faDigits(String.format("%.2f", distance / 1000)) + " کیلومتر" else money(distance) + " متر", Tb.teal)
        Spacer(Modifier.height(8.dp))
        ResultBox("موقعیت", if (lat == 0.0 && lng == 0.0) "هنوز ثبت نشده" else faDigits(String.format("%.5f", lat)) + " , " + faDigits(String.format("%.5f", lng)), Tb.muted)
        Spacer(Modifier.height(8.dp))
        ResultBox("دقت GPS", if (accuracy > 0f) "± " + money(accuracy.toDouble()) + " متر" else "—", Tb.muted)
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            KeyBtn(if (running) "توقف" else "شروع", Modifier.weight(1f), if (running) Tb.red else Tb.green, Color.White) { running = !running }
            KeyBtn("صفر", Modifier.weight(1f), Tb.surface, Tb.muted) { distance = 0.0; lastLoc = null; speed = 0f }
        }
        Spacer(Modifier.height(8.dp))
        Text("برای دقت بیشتر، برنامه را زیر آسمان باز نگه دارید.", color = Tb.muted, fontSize = 11.sp)
    }
}

// ================= گام‌شمار =================
@Composable
internal fun StepsTool() {
    val context = LocalContext.current
    var sinceBoot by remember { mutableStateOf(0f) }
    var baseline by remember { mutableStateOf(-1f) }
    val has = sensorEffect(Sensor.TYPE_STEP_COUNTER) { e -> sinceBoot = e.values[0] }
    LaunchedEffect(sinceBoot) {
        if (baseline < 0f && sinceBoot > 0f) baseline = sinceBoot
    }
    val today = if (baseline >= 0f && sinceBoot >= baseline) (sinceBoot - baseline).toInt() else 0
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        if (!has) { NoSensor("گام‌شمار"); return@Column }
        ResultBox("گام‌های این نشست", today.faNum(), Tb.gold)
        Spacer(Modifier.height(8.dp))
        ResultBox("از روشن شدن گوشی", sinceBoot.toInt().faNum(), Tb.teal)
        Spacer(Modifier.height(8.dp))
        ResultBox("فاصلهٔ تقریبی", money(today * 0.75) + " متر", Tb.muted)
        Spacer(Modifier.height(10.dp))
        OutlinedButtonRow("شروع دوباره از اینجا", "لمس کنید") { baseline = sinceBoot }
        Spacer(Modifier.height(8.dp))
        Text("شمارنده از روشن شدن گوشی می‌شمارد؛ با دکمهٔ بالا می‌توانید از الان بشمارید.", color = Tb.muted, fontSize = 11.sp)
    }
}

// ================= تست پیکسل مرده =================
@Composable
internal fun DeadPixelTool() {
    val colors = listOf(Color.White, Color.Black, Color(0xFFFF0000), Color(0xFF00FF00), Color(0xFF0000FF), Color(0xFF808080))
    val names = listOf("سفید", "مشکی", "قرمز", "سبز", "آبی", "خاکستری")
    var idx by remember { mutableIntStateOf(0) }
    Column(Modifier.fillMaxSize()) {
        Box(
            Modifier.fillMaxWidth().height(360.dp).clip(RoundedCornerShape(14.dp)).background(colors[idx]).clickable { idx = (idx + 1) % colors.size },
            contentAlignment = Alignment.Center
        ) {
            if (idx == 0 || idx == 3 || idx == 4) Text("برای تغییر رنگ لمس کنید", color = Color.Black, fontSize = 12.sp)
        }
        Spacer(Modifier.height(12.dp))
        ResultBox("رنگ فعلی", "${names[idx]} (${idx + 1} از ${colors.size})", Tb.gold)
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            names.forEachIndexed { i, n -> SegBtn(n, idx == i) { idx = i } }
        }
        Spacer(Modifier.height(10.dp))
        Text("تمام صفحه را با هر رنگ نگاه کنید و دنبال نقطهٔ سیاه یا رنگی بگردید.", color = Tb.muted, fontSize = 11.sp)
    }
}

// ================= تست سنسورها =================
@Composable
internal fun SensorTestTool() {
    val context = LocalContext.current
    val sensors = remember {
        try {
            val sm = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
            sm?.getSensorList(Sensor.TYPE_ALL).orEmpty()
        } catch (_: Exception) { emptyList() }
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        ResultBox("تعداد سنسورها", sensors.size.faNum(), Tb.gold)
        Spacer(Modifier.height(10.dp))
        if (sensors.isEmpty()) {
            ResultBox("نتیجه", "سنسوری پیدا نشد", Tb.red)
        }
        sensors.forEach { s ->
            Column(
                Modifier.fillMaxWidth().padding(vertical = 4.dp).clip(RoundedCornerShape(12.dp)).background(Tb.surface)
                    .border(1.dp, Tb.border, RoundedCornerShape(12.dp)).padding(12.dp)
            ) {
                Text(s.name, color = Tb.text, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                Text("سازنده: ${s.vendor} · نسخه: ${s.version.faNum()}", color = Tb.muted, fontSize = 11.sp)
                Text("بیشینه: ${faDigits(String.format("%.1f", s.maximumRange))} · توان: ${faDigits(String.format("%.2f", s.power))} mA", color = Tb.muted, fontSize = 11.sp)
            }
        }
    }
}

// ---------- مسیریابی ابزارهای جدید ----------
@Composable
internal fun ExtraToolContent(id: String) {
    when (id) {
        "level" -> LevelTool()
        "lux" -> LuxTool()
        "barometer" -> BarometerTool()
        "rawsensors" -> RawSensorsTool()
        "seismo" -> SeismoTool()
        "decibel" -> DecibelTool()
        "ruler" -> RulerTool()
        "gpsmeter" -> GpsMeterTool()
        "steps" -> StepsTool()
        "deadpixel" -> DeadPixelTool()
        "sensortest" -> SensorTestTool()
        "prayertimes" -> PrayerTimesTool()
        "occasions" -> OccasionsTool()
        "khums" -> KhumsTool()
        "img2pdf" -> ImgToPdfTool()
        "pdf2img" -> PdfToImgTool()
        "pdfinfo" -> PdfInfoTool()
        "pdfmerge" -> PdfMergeTool()
        else -> ResultBox("ابزار", "این ابزار هنوز آماده نیست", Tb.muted)
    }
}
