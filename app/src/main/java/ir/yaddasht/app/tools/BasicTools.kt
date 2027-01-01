package ir.yaddasht.app.tools

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.StatFs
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

// ================= رمز عبور =================
@Composable
internal fun PassGenTool() {
    val context = LocalContext.current
    var len by remember { mutableStateOf("16") }
    var upper by remember { mutableStateOf(true) }
    var lower by remember { mutableStateOf(true) }
    var digits by remember { mutableStateOf(true) }
    var symbols by remember { mutableStateOf(true) }
    var pass by remember { mutableStateOf("") }
    val rnd = remember { SecureRandom() }
    fun gen() {
        val sets = buildList {
            if (upper) add("ABCDEFGHJKLMNPQRSTUVWXYZ")
            if (lower) add("abcdefghijkmnopqrstuvwxyz")
            if (digits) add("23456789")
            if (symbols) add("!@#\$%^&*()-_=+[] {}".replace(" ", ""))
        }
        if (sets.isEmpty()) { pass = "حداقل یک گزینه را انتخاب کنید"; return }
        val all = sets.joinToString("")
        val n = (len.toNum()?.toInt() ?: 16).coerceIn(4, 64)
        val chars = ArrayList<Char>()
        sets.forEach { chars.add(it[rnd.nextInt(it.length)]) }
        while (chars.size < n) chars.add(all[rnd.nextInt(all.length)])
        chars.shuffle()
        pass = chars.joinToString("")
    }
    val strength = when {
        pass.length < 8 -> 0
        pass.length < 12 -> 1
        upper && lower && digits && symbols && pass.length >= 14 -> 3
        else -> 2
    }
    val strengthName = listOf("ضعیف", "متوسط", "قوی", "بسیار قوی")[strength]
    val strengthColor = listOf(Tb.red, Tb.gold, Tb.teal, Tb.green)[strength]
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        NumField("طول رمز", len) { len = it }
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SegBtn("حروف بزرگ", upper) { upper = !upper }
            SegBtn("حروف کوچک", lower) { lower = !lower }
            SegBtn("اعداد", digits) { digits = !digits }
            SegBtn("نمادها", symbols) { symbols = !symbols }
        }
        Spacer(Modifier.height(14.dp))
        KeyBtn("تولید رمز", Modifier.fillMaxWidth(), Tb.gold, Tb.bg) { gen() }
        Spacer(Modifier.height(14.dp))
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Tb.surface)
                .border(1.dp, Tb.border, RoundedCornerShape(14.dp)).padding(14.dp)
        ) {
            Text("رمز عبور", color = Tb.muted, fontSize = 12.sp)
            Spacer(Modifier.height(6.dp))
            Text(pass.ifBlank { "—" }, color = Tb.gold, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            if (pass.isNotBlank() && pass.length <= 64) {
                Spacer(Modifier.height(10.dp))
                Box(Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)).background(Tb.card)) {
                    Box(
                        Modifier.fillMaxWidth((strength + 1) / 4f).height(8.dp).clip(RoundedCornerShape(4.dp)).background(strengthColor)
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text("قدرت: $strengthName", color = strengthColor, fontSize = 12.sp)
            }
        }
        if (pass.isNotBlank()) {
            Spacer(Modifier.height(10.dp))
            OutlinedButtonRow("کپی رمز", "لمس کنید") { copyText(context, "password", pass) }
        }
    }
}

// ================= رمزنگاری AES-256 =================
private const val PBKDF_ITER = 12000

private fun aesKey(pass: String, salt: ByteArray): SecretKeySpec {
    val spec = PBEKeySpec(pass.toCharArray(), salt, PBKDF_ITER, 256)
    val f = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
    return SecretKeySpec(f.generateSecret(spec).encoded, "AES")
}

private fun aesEncrypt(text: String, pass: String): String {
    val rnd = SecureRandom()
    val salt = ByteArray(16).also { rnd.nextBytes(it) }
    val iv = ByteArray(16).also { rnd.nextBytes(it) }
    val cipher = Cipher.getInstance("AES/CBC/PKCS5Padding")
    cipher.init(Cipher.ENCRYPT_MODE, aesKey(pass, salt), IvParameterSpec(iv))
    val ct = cipher.doFinal(text.toByteArray(Charsets.UTF_8))
    return Base64.getEncoder().encodeToString(salt + iv + ct)
}

private fun aesDecrypt(data: String, pass: String): String {
    val all = Base64.getDecoder().decode(data.trim())
    if (all.size < 33) throw IllegalArgumentException("دادهٔ رمزنگاری‌شده کوتاه است")
    val salt = all.copyOfRange(0, 16)
    val iv = all.copyOfRange(16, 32)
    val ct = all.copyOfRange(32, all.size)
    val cipher = Cipher.getInstance("AES/CBC/PKCS5Padding")
    cipher.init(Cipher.DECRYPT_MODE, aesKey(pass, salt), IvParameterSpec(iv))
    return String(cipher.doFinal(ct), Charsets.UTF_8)
}

@Composable
internal fun AesTool() {
    val context = LocalContext.current
    var mode by remember { mutableIntStateOf(0) }
    var text by remember { mutableStateOf("") }
    var pass by remember { mutableStateOf("") }
    var out by remember { mutableStateOf("") }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SegBtn("رمزنگاری", mode == 0) { mode = 0; out = "" }
            SegBtn("رمزگشایی", mode == 1) { mode = 1; out = "" }
        }
        Spacer(Modifier.height(10.dp))
        Text("متن روی دستگاه و با AES-256 رمز می‌شود. رمز عبور به هیچ سروری فرستاده نمی‌شود.", color = Tb.muted, fontSize = 11.sp)
        Spacer(Modifier.height(10.dp))
        ToolTextArea(if (mode == 0) "متن اصلی" else "متن رمزنگاری‌شده (Base64)", text, { text = it }, 4)
        Spacer(Modifier.height(10.dp))
        NumField("رمز عبور", pass) { pass = it }
        Spacer(Modifier.height(12.dp))
        KeyBtn(if (mode == 0) "رمزنگاری کن" else "رمزگشایی کن", Modifier.fillMaxWidth(), Tb.gold, Tb.bg) {
            out = try {
                if (text.isBlank() || pass.isBlank()) "متن و رمز عبور را وارد کنید"
                else if (mode == 0) aesEncrypt(text, pass) else aesDecrypt(text, pass)
            } catch (e: Exception) { "خطا: رمز عبور اشتباه یا دادهٔ نامعتبر" }
        }
        Spacer(Modifier.height(12.dp))
        ToolTextArea("نتیجه", out, { out = it }, 4)
        if (out.isNotBlank()) {
            Spacer(Modifier.height(8.dp))
            OutlinedButtonRow("کپی نتیجه", "لمس کنید") { copyText(context, "aes", out) }
        }
    }
}

// ================= اطلاعات دستگاه =================
@Composable
internal fun DeviceInfoTool() {
    val context = LocalContext.current
    val rows = remember {
        val list = mutableListOf<Pair<String, String>>()
        list.add("مدل" to "${Build.MANUFACTURER} ${Build.MODEL}")
        list.add("برند" to Build.BRAND)
        list.add("اندروید" to "${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
        list.add("Build" to Build.DISPLAY)
        list.add("پردازنده" to "${Runtime.getRuntime().availableProcessors()} هسته")
        try {
            val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
            val mi = ActivityManager.MemoryInfo()
            am.getMemoryInfo(mi)
            list.add("RAM کل" to "${money(mi.totalMem / 1_073_741_824.0, 1)} گیگابایت")
            list.add("RAM آزاد" to "${money(mi.availMem / 1_073_741_824.0, 1)} گیگابایت")
        } catch (_: Exception) { }
        try {
            val sf = StatFs(Environment.getDataDirectory().path)
            val total = sf.totalBytes; val free = sf.availableBytes
            list.add("حافظهٔ کل" to "${money(total / 1_073_741_824.0, 1)} گیگابایت")
            list.add("حافظهٔ آزاد" to "${money(free / 1_073_741_824.0, 1)} گیگابایت")
        } catch (_: Exception) { }
        try {
            val dm = context.resources.displayMetrics
            list.add("صفحه‌نمایش" to "${dm.widthPixels} × ${dm.heightPixels} · ${dm.densityDpi} dpi")
        } catch (_: Exception) { }
        try {
            val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            if (intent != null) {
                val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
                val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100)
                val temp = intent.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) / 10.0
                val volt = intent.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0)
                val pct = if (scale > 0) level * 100 / scale else -1
                list.add("باتری" to "${pct.faNum()}٪")
                list.add("دمای باتری" to "${faDigits(String.format("%.1f", temp))}°C")
                list.add("ولتاژ باتری" to "${volt.faNum()} mV")
                val health = when (intent.getIntExtra(BatteryManager.EXTRA_HEALTH, 0)) {
                    BatteryManager.BATTERY_HEALTH_GOOD -> "سالم"
                    BatteryManager.BATTERY_HEALTH_OVERHEAT -> "داغ"
                    BatteryManager.BATTERY_HEALTH_DEAD -> "تمام‌شده"
                    BatteryManager.BATTERY_HEALTH_OVER_VOLTAGE -> "ولتاژ بالا"
                    BatteryManager.BATTERY_HEALTH_COLD -> "سرد"
                    else -> "نامشخص"
                }
                list.add("سلامت باتری" to health)
                val bm = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
                val charge = bm?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CHARGE_COUNTER) ?: Int.MIN_VALUE
                if (charge > 0 && pct > 0) list.add("ظرفیت تخمینی" to money(charge / 1000.0 / pct * 100.0) + " mAh")
            }
        } catch (_: Exception) { }
        list
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        rows.forEach { (k, v) ->
            Column(
                Modifier.fillMaxWidth().padding(vertical = 4.dp).clip(RoundedCornerShape(12.dp)).background(Tb.surface)
                    .border(1.dp, Tb.border, RoundedCornerShape(12.dp)).padding(12.dp)
            ) {
                Text(k, color = Tb.muted, fontSize = 11.sp)
                Spacer(Modifier.height(3.dp))
                Text(v, color = Tb.text, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}
