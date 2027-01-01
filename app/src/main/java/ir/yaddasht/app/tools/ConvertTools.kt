package ir.yaddasht.app.tools

import android.icu.util.IslamicCalendar
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.yaddasht.app.util.FaDate
import java.util.Calendar

// ---------- تبدیل تاریخ قمری ----------
internal fun hijriFromGregorian(gy: Int, gm: Int, gd: Int): Triple<Int, Int, Int> {
    return try {
        val gc = java.util.GregorianCalendar(gy, gm - 1, gd, 12, 0, 0)
        val ic = IslamicCalendar()
        ic.timeInMillis = gc.timeInMillis
        Triple(ic.get(IslamicCalendar.YEAR), ic.get(IslamicCalendar.MONTH) + 1, ic.get(IslamicCalendar.DAY_OF_MONTH))
    } catch (_: Exception) {
        Triple(0, 0, 0)
    }
}

internal fun gregorianFromHijri(hy: Int, hm: Int, hd: Int): Triple<Int, Int, Int>? {
    return try {
        val ic = IslamicCalendar()
        ic.clear()
        ic.set(hy, hm - 1, hd)
        val gc = java.util.GregorianCalendar()
        gc.timeInMillis = ic.timeInMillis
        Triple(gc.get(Calendar.YEAR), gc.get(Calendar.MONTH) + 1, gc.get(Calendar.DAY_OF_MONTH))
    } catch (_: Exception) {
        null
    }
}

internal fun weekdayFa(y: Int, m: Int, d: Int): String {
    val c = Calendar.getInstance()
    c.clear(); c.set(y, m - 1, d, 12, 0, 0)
    return when (c.get(Calendar.DAY_OF_WEEK)) {
        Calendar.SATURDAY -> "شنبه"
        Calendar.SUNDAY -> "یکشنبه"
        Calendar.MONDAY -> "دوشنبه"
        Calendar.TUESDAY -> "سه‌شنبه"
        Calendar.WEDNESDAY -> "چهارشنبه"
        Calendar.THURSDAY -> "پنجشنبه"
        else -> "جمعه"
    }
}

private fun faYmd(t: Triple<Int, Int, Int>): String =
    faDigits("${t.first}/${t.second}/${t.third}")

// ================= تبدیل واحد =================
private data class CU(val name: String, val factor: Double)

private val UNIT_GROUPS2: Map<String, List<CU>> = linkedMapOf(
    "طول" to listOf(
        CU("متر", 1.0), CU("کیلومتر", 1000.0), CU("سانتی‌متر", 0.01), CU("میلی‌متر", 0.001),
        CU("مایل", 1609.344), CU("فوت", 0.3048), CU("اینچ", 0.0254), CU("یارد", 0.9144), CU("فرسنگ", 6000.0)
    ),
    "وزن" to listOf(
        CU("کیلوگرم", 1.0), CU("گرم", 0.001), CU("میلی‌گرم", 0.000001), CU("تن", 1000.0),
        CU("پوند", 0.45359237), CU("اونس", 0.028349523), CU("قیراط", 0.0002)
    ),
    "حجم" to listOf(
        CU("لیتر", 1.0), CU("میلی‌لیتر", 0.001), CU("متر مکعب", 1000.0), CU("سانتی‌متر مکعب", 0.001),
        CU("گالن آمریکایی", 3.785411784), CU("گالن انگلیسی", 4.54609), CU("پیمانه", 0.24)
    ),
    "مساحت" to listOf(
        CU("متر مربع", 1.0), CU("کیلومتر مربع", 1_000_000.0), CU("هکتار", 10_000.0),
        CU("سانتی‌متر مربع", 0.0001), CU("فوت مربع", 0.092903), CU("جریب", 4046.856)
    ),
    "دما" to listOf(CU("سلسیوس", 0.0), CU("فارنهایت", 0.0), CU("کلوین", 0.0)),
    "سرعت" to listOf(
        CU("متر/ثانیه", 1.0), CU("کیلومتر/ساعت", 0.2777778), CU("مایل/ساعت", 0.44704),
        CU("گره دریایی", 0.5144444), CU("فوت/ثانیه", 0.3048)
    ),
    "زمان" to listOf(
        CU("ثانیه", 1.0), CU("دقیقه", 60.0), CU("ساعت", 3600.0), CU("روز", 86400.0),
        CU("هفته", 604800.0), CU("ماه (۳۰ روز)", 2592000.0), CU("سال (۳۶۵ روز)", 31536000.0)
    ),
    "فشار" to listOf(
        CU("پاسکال", 1.0), CU("کیلوپاسکال", 1000.0), CU("بار", 100000.0), CU("اتمسفر", 101325.0),
        CU("میلی‌متر جیوه", 133.322), CU("psi", 6894.757)
    ),
    "انرژی" to listOf(
        CU("ژول", 1.0), CU("کیلوژول", 1000.0), CU("کالری", 4.184), CU("کیلوکالری", 4184.0),
        CU("وات‌ساعت", 3600.0), CU("کیلووات‌ساعت", 3_600_000.0)
    ),
    "توان" to listOf(
        CU("وات", 1.0), CU("کیلووات", 1000.0), CU("مگاوات", 1_000_000.0), CU("اسب بخار", 745.6999)
    ),
    "حجم داده" to listOf(
        CU("بایت", 1.0), CU("کیلوبایت", 1024.0), CU("مگابایت", 1_048_576.0),
        CU("گیگابایت", 1_073_741_824.0), CU("ترابایت", 1_099_511_627_776.0)
    ),
    "آشپزی" to listOf(
        CU("گرم", 1.0), CU("کیلوگرم", 1000.0), CU("پیمانه", 200.0), CU("قاشق غذاخوری", 15.0),
        CU("قاشق چای‌خوری", 5.0), CU("فنجان", 240.0), CU("میلی‌لیتر (آب)", 1.0)
    )
)

private fun convertTemp2(v: Double, from: String, to: String): Double {
    val c = when (from) { "فارنهایت" -> (v - 32) * 5 / 9; "کلوین" -> v - 273.15; else -> v }
    return when (to) { "فارنهایت" -> c * 9 / 5 + 32; "کلوین" -> c + 273.15; else -> c }
}

@Composable
internal fun UnitConverterTool() {
    val groups = UNIT_GROUPS2.keys.toList()
    var group by remember { mutableStateOf(groups.first()) }
    val units = UNIT_GROUPS2[group]!!
    var from by remember { mutableStateOf(units[0].name) }
    var to by remember { mutableStateOf(units[1].name) }
    var value by remember { mutableStateOf("1") }
    LaunchedEffect(group) {
        val u = UNIT_GROUPS2[group]!!
        from = u[0].name
        to = u[1].name
    }
    val v = value.toNum() ?: 0.0
    val res = if (group == "دما") fmtResult(convertTemp2(v, from, to))
    else fmtResult(v * units.first { it.name == from }.factor / units.first { it.name == to }.factor)
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            groups.forEach { g -> SegBtn(g, group == g) { group = g } }
        }
        Spacer(Modifier.height(14.dp))
        NumField("مقدار", value) { value = it }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Picker("از", from, units.map { it.name }, Modifier.weight(1f)) { from = it }
            Picker("به", to, units.map { it.name }, Modifier.weight(1f)) { to = it }
        }
        Spacer(Modifier.height(16.dp))
        ResultBox("نتیجه", res, Tb.gold)
        Spacer(Modifier.height(8.dp))
        ResultBox("فرمول", "${faDigits(fmtResult(v))} $from = $res $to", Tb.muted)
    }
}

// ================= مبنای اعداد =================
@Composable
internal fun BaseTool() {
    var input by remember { mutableStateOf("") }
    var base by remember { mutableIntStateOf(10) }
    val bases = listOf(2, 8, 10, 16)
    val basesFa = listOf("دودویی (۲)", "هشت‌هشتی (۸)", "ده‌دهی (۱۰)", "شانزده‌شانزدهی (۱۶)")
    val cleaned = input.enDigits().trim().replace(" ", "").uppercase()
    val value = cleaned.toLongOrNull(base)
    val invalid = cleaned.isNotEmpty() && value == null
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        NumField("عدد", input) { input = it }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            basesFa.forEachIndexed { i, s -> SegBtn(s.substringAfter("(").substringBefore(")"), base == bases[i]) { base = bases[i] } }
        }
        Spacer(Modifier.height(14.dp))
        if (invalid) ResultBox("خطا", "عدد در این مبنا نامعتبر است", Tb.red)
        else if (value == null) ResultBox("نتیجه", "—", Tb.gold)
        else {
            ResultBox("دودویی", faDigits(java.lang.Long.toBinaryString(value)), Tb.gold)
            Spacer(Modifier.height(8.dp))
            ResultBox("هشت‌هشتی", faDigits(java.lang.Long.toOctalString(value)), Tb.teal)
            Spacer(Modifier.height(8.dp))
            ResultBox("ده‌دهی", faDigits(value.toString()), Tb.green)
            Spacer(Modifier.height(8.dp))
            ResultBox("شانزده‌شانزدهی", faDigits(java.lang.Long.toHexString(value).uppercase()), Tb.gold)
        }
    }
}

// ================= تبدیل تاریخ =================
private fun faMonthsJ() = listOf("فروردین", "اردیبهشت", "خرداد", "تیر", "مرداد", "شهریور", "مهر", "آبان", "آذر", "دی", "بهمن", "اسفند")
private fun faMonthsG() = listOf("ژانویه", "فوریه", "مارس", "آوریل", "مه", "ژوئن", "ژوئیه", "اوت", "سپتامبر", "اکتبر", "نوامبر", "دسامبر")
private fun faMonthsH() = listOf("محرم", "صفر", "ربیع‌الاول", "ربیع‌الثانی", "جمادی‌الاول", "جمادی‌الثانی", "رجب", "شعبان", "رمضان", "شوال", "ذی‌القعده", "ذی‌الحجه")

@Composable
internal fun DateConvertTool() {
    var src by remember { mutableIntStateOf(0) } // 0=شمسی 1=میلادی 2=قمری
    var input by remember { mutableStateOf("") }
    val nowJ = FaDate.jalali(System.currentTimeMillis())
    val cal = Calendar.getInstance()
    val todayText = when (src) {
        0 -> "${nowJ.first}-${"%02d".format(nowJ.second)}-${"%02d".format(nowJ.third)}"
        1 -> "${cal.get(Calendar.YEAR)}-${"%02d".format(cal.get(Calendar.MONTH) + 1)}-${"%02d".format(cal.get(Calendar.DAY_OF_MONTH))}"
        else -> {
            val h = hijriFromGregorian(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1, cal.get(Calendar.DAY_OF_MONTH))
            "${h.first}-${"%02d".format(h.second)}-${"%02d".format(h.third)}"
        }
    }
    val parts = input.enDigits().trim().split("-", "/", ".").mapNotNull { it.trim().toIntOrNull() }
    var gy: Int? = null; var gm = 0; var gd = 0
    var error = ""
    if (parts.size == 3) {
        val (y, m, d) = Triple(parts[0], parts[1], parts[2])
        when (src) {
            0 -> { val g = FaDate.toGregorian(y, m, d); gy = g.first; gm = g.second; gd = g.third }
            1 -> { gy = y; gm = m; gd = d }
            else -> { val g = gregorianFromHijri(y, m, d); if (g != null) { gy = g.first; gm = g.second; gd = g.third } }
        }
        if (gy == null || gm !in 1..12 || gd !in 1..31) error = "تاریخ نامعتبر است"
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SegBtn("شمسی", src == 0) { src = 0; input = "" }
            SegBtn("میلادی", src == 1) { src = 1; input = "" }
            SegBtn("قمری", src == 2) { src = 2; input = "" }
        }
        Spacer(Modifier.height(12.dp))
        OutlinedButtonRow("امروز", todayText) { input = todayText }
        Spacer(Modifier.height(10.dp))
        NumField("تاریخ (YYYY-MM-DD)", input) { input = it }
        Spacer(Modifier.height(14.dp))
        if (error.isNotEmpty()) ResultBox("خطا", error, Tb.red)
        else if (gy == null) ResultBox("نتیجه", "—", Tb.gold)
        else {
            val g = Triple(gy!!, gm, gd)
            val c = Calendar.getInstance(); c.clear(); c.set(g.first, g.second - 1, g.third, 12, 0, 0)
            val jj = FaDate.jalali(c.timeInMillis)
            val hh = hijriFromGregorian(g.first, g.second, g.third)
            ResultBox("شمسی", faYmd(jj) + "  ·  ${todayTextMonth(jj.second, true)}", Tb.gold)
            Spacer(Modifier.height(8.dp))
            ResultBox("میلادی", faYmd(g) + "  ·  ${todayTextMonth(g.second, false)}", Tb.teal)
            Spacer(Modifier.height(8.dp))
            ResultBox("قمری", faYmd(hh) + if (hh.second in 1..12) "  ·  ${faMonthsH()[hh.second - 1]}" else "", Tb.green)
            Spacer(Modifier.height(8.dp))
            ResultBox("روز هفته", weekdayFa(g.first, g.second, g.third), Tb.muted)
        }
    }
}

private fun todayTextMonth(m: Int, jalali: Boolean): String =
    if (jalali) (if (m in 1..12) faMonthsJ()[m - 1] else "") else (if (m in 1..12) faMonthsG()[m - 1] else "")

// ================= عدد به حروف =================
@Composable
internal fun WordsTool() {
    val context = LocalContext.current
    var text by remember { mutableStateOf("") }
    val n = text.enDigits().trim().replace(" ", "").toLongOrNull()
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        NumField("عدد (تا تریلیون)", text) { text = it }
        Spacer(Modifier.height(14.dp))
        if (n == null) ResultBox("نتیجه", "—", Tb.gold)
        else {
            val words = numToFa(n)
            ResultBox("به حروف", words, Tb.gold)
            Spacer(Modifier.height(8.dp))
            OutlinedButtonRow("کپی", "لمس کنید") { copyText(context, "words", words) }
        }
    }
}
