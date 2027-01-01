package ir.yaddasht.app.tools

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.yaddasht.app.util.FaDate
import java.util.Calendar
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.roundToLong
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

// ---------- کمک‌تابع‌های عددی و فارسی ----------
internal const val FA_DIGITS = "۰۱۲۳۴۵۶۷۸۹"

internal fun String.enDigits(): String = buildString {
    for (ch in this@enDigits) {
        val idx = FA_DIGITS.indexOf(ch)
        when {
            idx >= 0 -> append(('0'.code + idx).toChar())
            ch == '٫' || ch == '،' || ch == ',' || ch == '٬' -> append(' ')
            else -> append(ch)
        }
    }
}

internal fun String.toNum(): Double? = trim().replace(" ", "").enDigits().toDoubleOrNull()

internal fun faDigits(s: String): String = buildString {
    for (ch in s) append(if (ch in '0'..'9') FA_DIGITS[ch - '0'] else ch)
}

internal fun formatGrouped(v: Double, decimals: Int = 0): String {
    if (v.isNaN() || v.isInfinite()) return "—"
    val neg = v < 0
    val absStr = if (decimals <= 0) abs(v).roundToLong().toString() else String.format("%.${decimals}f", abs(v))
    val whole = absStr.substringBefore(".")
    val frac = absStr.substringAfter(".", "")
    val sb = StringBuilder()
    for (i in whole.indices) {
        if (i > 0 && (whole.length - i) % 3 == 0) sb.append(',')
        sb.append(whole[i])
    }
    return (if (neg) "-" else "") + sb.toString() + if (frac.isNotEmpty()) ".$frac" else ""
}

internal fun money(v: Double, decimals: Int = 0): String = faDigits(formatGrouped(v, decimals))

internal fun fmtResult(v: Double): String {
    if (v.isNaN() || v.isInfinite()) return "—"
    return if (abs(v) < 1e15 && abs(v - v.roundToLong()) < 1e-9) v.roundToLong().toString()
    else faDigits(String.format("%.6f", v).trimEnd('0').trimEnd('.'))
}

internal fun copyText(context: android.content.Context, label: String, text: String) {
    try {
        val cm = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
        cm.setPrimaryClip(android.content.ClipData.newPlainText(label, text))
    } catch (_: Exception) {
    }
}

@Composable
internal fun ToolTextArea(label: String, value: String, onChange: (String) -> Unit, minLines: Int = 3) {
    OutlinedTextField(
        value = value, onValueChange = onChange, label = { Text(label, color = Tb.muted) },
        minLines = minLines, modifier = Modifier.fillMaxWidth(),
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = Tb.text, unfocusedTextColor = Tb.text,
            focusedBorderColor = Tb.gold, unfocusedBorderColor = Tb.border, cursorColor = Tb.gold
        )
    )
}

// ================= ماشین‌حساب علمی =================
@Composable
internal fun ScientificCalcTool() {
    val context = LocalContext.current
    var expr by remember { mutableStateOf("") }
    var deg by remember { mutableStateOf(true) }
    var result by remember { mutableStateOf("") }
    val history = remember { mutableStateListOf<String>() }

    fun ins(s: String) {
        expr += s; result = ""
    }

    fun eval() {
        if (expr.isBlank()) return
        try {
            val v = SciEval(expr, deg).parse()
            if (v.isNaN() || v.isInfinite()) { result = "خطا"; return }
            val s = fmtResult(v)
            result = s
            history.add(0, "$expr = $s")
            if (history.size > 30) history.removeAt(history.size - 1)
        } catch (_: Exception) {
            result = "خطا"
        }
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Tb.surface)
                .border(1.dp, Tb.border, RoundedCornerShape(16.dp)).padding(16.dp)
        ) {
            OutlinedTextField(
                value = expr, onValueChange = { expr = it; result = "" },
                placeholder = { Text("مثلاً sin(30)+log(100)", color = Tb.muted, fontSize = 14.sp) },
                textStyle = androidx.compose.ui.text.TextStyle(color = Tb.text, fontSize = 18.sp),
                singleLine = true, modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Tb.gold, unfocusedBorderColor = Tb.border, cursorColor = Tb.gold
                )
            )
            Spacer(Modifier.height(8.dp))
            Text(
                result.ifBlank { " " }, color = Tb.gold, fontSize = 30.sp, fontWeight = FontWeight.Bold,
                textAlign = TextAlign.End, modifier = Modifier.fillMaxWidth()
            )
        }
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SegBtn("DEG", deg) { deg = true }
            SegBtn("RAD", !deg) { deg = false }
            Spacer(Modifier.weight(1f))
            SegBtn("C", false) { expr = ""; result = "" }
            SegBtn("⌫", false) { expr = expr.dropLast(1); result = "" }
        }
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("sin(" to "sin(", "cos(" to "cos(", "tan(" to "tan(", "log(" to "log(", "ln(" to "ln(",
                "√(" to "√(", "^" to "^", "(" to "(", ")" to ")", "π" to "π", "e" to "e", "!" to "!").forEach { (label, v) ->
                FuncBtn(label) { ins(v) }
            }
        }
        Spacer(Modifier.height(10.dp))
        val rows = listOf(
            listOf("7", "8", "9", "÷"),
            listOf("4", "5", "6", "×"),
            listOf("1", "2", "3", "−"),
            listOf("0", ".", "%", "+")
        )
        rows.forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { k ->
                    val isOp = k in listOf("÷", "×", "−", "+", "%")
                    KeyBtn(k, Modifier.weight(1f), if (isOp) Tb.card else Tb.surface, if (isOp) Tb.teal else Tb.text) {
                        ins(k.replace("×", "*").replace("÷", "/").replace("−", "-"))
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            KeyBtn("=", Modifier.weight(3f), Tb.gold, Tb.bg) { eval() }
            KeyBtn("📋", Modifier.weight(1f), Tb.surface, Tb.muted) {
                if (result.isNotBlank()) copyText(context, "calc", result)
            }
        }
        if (history.isNotEmpty()) {
            Spacer(Modifier.height(12.dp))
            Text("تاریخچه", color = Tb.muted, fontSize = 12.sp)
            Column(Modifier.fillMaxWidth().height(110.dp).verticalScroll(rememberScrollState())) {
                history.forEach { h ->
                    Text(
                        h, color = Tb.text, fontSize = 13.sp,
                        modifier = Modifier.fillMaxWidth().clickable {
                            expr = h.substringBefore(" ="); result = h.substringAfter(" =")
                        }.padding(vertical = 4.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun FuncBtn(label: String, onClick: () -> Unit) {
    Box(
        Modifier.clip(RoundedCornerShape(10.dp)).background(Tb.card).border(1.dp, Tb.border, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick).padding(horizontal = 12.dp, vertical = 9.dp)
    ) { Text(label, color = Tb.teal, fontSize = 15.sp, fontWeight = FontWeight.Bold) }
}

private class SciEval(src: String, private val deg: Boolean) {
    private val s = src.replace("×", "*").replace("÷", "/").replace("−", "-").replace("٫", ".").replace(" ", "")
    private var pos = 0
    private fun peek(): Char? = if (pos < s.length) s[pos] else null
    fun parse(): Double { val v = expr(); if (pos < s.length) throw IllegalArgumentException(); return v }

    private fun expr(): Double {
        var v = term()
        while (true) {
            when (peek()) {
                '+' -> { pos++; v += term() }
                '-' -> { pos++; v -= term() }
                else -> return v
            }
        }
    }

    private fun term(): Double {
        var v = unary()
        while (true) {
            when (peek()) {
                '*' -> { pos++; v *= unary() }
                '/' -> { pos++; val d = unary(); v = if (d == 0.0) Double.NaN else v / d }
                else -> {
                    val c = peek()
                    if (c == '(' || c == 'π' || c == '√') v *= unary() else return v
                }
            }
        }
    }

    private fun unary(): Double {
        return when (peek()) {
            '+' -> { pos++; unary() }
            '-' -> { pos++; -unary() }
            else -> power()
        }
    }

    private fun power(): Double {
        val base = postfix()
        return if (peek() == '^') { pos++; base.pow(unary()) } else base
    }

    private fun postfix(): Double {
        var v = primary()
        while (true) {
            when (peek()) {
                '!' -> { pos++; v = factorial(v) }
                '%' -> { pos++; v /= 100.0 }
                else -> return v
            }
        }
    }

    private fun primary(): Double {
        val c = peek() ?: throw IllegalArgumentException()
        if (c == '(') { pos++; val v = expr(); if (peek() == ')') pos++; return v }
        if (c == 'π') { pos++; return PI }
        if (c == '√') { pos++; return sqrt(unary()) }
        if (c.isLetter()) {
            val start = pos
            while (pos < s.length && (s[pos].isLetter() || s[pos].isDigit())) pos++
            val name = s.substring(start, pos).lowercase()
            if (name == "pi") return PI
            if (name == "e") return Math.E
            val arg = if (peek() == '(') { pos++; val v = expr(); if (peek() == ')') pos++; v } else unary()
            return when (name) {
                "sin" -> sin(ang(arg))
                "cos" -> cos(ang(arg))
                "tan" -> tan(ang(arg))
                "asin" -> degOut(asin(arg))
                "acos" -> degOut(acos(arg))
                "atan" -> degOut(atan(arg))
                "log" -> log10(arg)
                "ln" -> ln(arg)
                "sqrt" -> sqrt(arg)
                "abs" -> abs(arg)
                "exp" -> exp(arg)
                "round" -> arg.roundToLong().toDouble()
                "floor" -> floor(arg)
                "ceil" -> ceil(arg)
                "fact" -> factorial(arg)
                else -> throw IllegalArgumentException()
            }
        }
        val start = pos
        while (pos < s.length && (s[pos].isDigit() || s[pos] == '.')) pos++
        if (start == pos) throw IllegalArgumentException()
        return s.substring(start, pos).toDouble()
    }

    private fun ang(v: Double) = if (deg) Math.toRadians(v) else v
    private fun degOut(v: Double) = if (deg) Math.toDegrees(v) else v
    private fun factorial(x: Double): Double {
        val n = x.roundToInt()
        if (n < 0 || n > 170) return Double.NaN
        var r = 1.0
        for (i in 2..n) r *= i
        return r
    }
}

// ================= وام و اقساط =================
@Composable
internal fun LoanTool() {
    var amount by remember { mutableStateOf("") }
    var rate by remember { mutableStateOf("") }
    var months by remember { mutableStateOf("") }
    val p = amount.toNum()
    val annual = rate.toNum()
    val n = months.toNum()?.toInt()
    var monthly = "—"; var total = "—"; var interest = "—"
    if (p != null && annual != null && n != null && n > 0) {
        val r = annual / 100.0 / 12.0
        val m = if (r == 0.0) p / n else p * r * (1 + r).pow(n) / ((1 + r).pow(n) - 1)
        val t = m * n
        monthly = money(m)
        total = money(t)
        interest = money(t - p)
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        NumField("مبلغ وام (تومان)", amount) { amount = it }
        Spacer(Modifier.height(10.dp))
        NumField("نرخ سود سالانه %", rate) { rate = it }
        Spacer(Modifier.height(10.dp))
        NumField("مدت بازپرداخت (ماه)", months) { months = it }
        Spacer(Modifier.height(16.dp))
        ResultBox("قسط ماهانه", monthly, Tb.gold)
        Spacer(Modifier.height(8.dp))
        ResultBox("مجموع پرداختی", total, Tb.teal)
        Spacer(Modifier.height(8.dp))
        ResultBox("سود کل", interest, Tb.muted)
    }
}

// ================= حقوق و اضافه‌کاری =================
@Composable
internal fun SalaryTool() {
    var base by remember { mutableStateOf("") }
    var hours by remember { mutableStateOf("") }
    var rate by remember { mutableStateOf("") }
    var insPct by remember { mutableStateOf("7") }
    var taxPct by remember { mutableStateOf("10") }
    var targetNet by remember { mutableStateOf("") }
    val b = base.toNum() ?: 0.0
    val h = hours.toNum() ?: 0.0
    val ins = insPct.toNum() ?: 0.0
    val tax = taxPct.toNum() ?: 0.0
    val hourly = (rate.toNum() ?: (if (b > 0) b / 220.0 * 1.4 else 0.0))
    val overtime = h * hourly
    val gross = b + overtime
    val insurance = gross * ins / 100.0
    val taxAmt = gross * tax / 100.0
    val net = gross - insurance - taxAmt
    val target = targetNet.toNum()
    val reverseGross = if (target != null && target > 0) target / (1.0 - (ins + tax) / 100.0) else null
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        ResultBox("حقوق ناخالص", money(gross), Tb.gold)
        Spacer(Modifier.height(8.dp))
        ResultBox("حقوق خالص", money(net), Tb.green)
        Spacer(Modifier.height(8.dp))
        ResultBox("بیمه و مالیات", "بیمه ${money(insurance)} · مالیات ${money(taxAmt)}", Tb.muted)
        Spacer(Modifier.height(14.dp))
        NumField("حقوق پایه (تومان)", base) { base = it }
        Spacer(Modifier.height(10.dp))
        NumField("ساعت اضافه‌کاری", hours) { hours = it }
        Spacer(Modifier.height(10.dp))
        NumField("نرخ هر ساعت اضافه‌کاری (خالی = خودکار)", rate) { rate = it }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.weight(1f)) { NumField("بیمه %", insPct) { insPct = it } }
            Box(Modifier.weight(1f)) { NumField("مالیات %", taxPct) { taxPct = it } }
        }
        Spacer(Modifier.height(10.dp))
        ResultBox("اضافه‌کاری", money(overtime), Tb.teal)
        Spacer(Modifier.height(14.dp))
        NumField("مالیات معکوس: خالص هدف (تومان)", targetNet) { targetNet = it }
        Spacer(Modifier.height(8.dp))
        ResultBox("ناخالص لازم", if (reverseGross == null) "—" else money(reverseGross), Tb.gold)
    }
}

// ================= سلامت =================
@Composable
internal fun HealthTool() {
    var male by remember { mutableStateOf(true) }
    var age by remember { mutableStateOf("") }
    var weight by remember { mutableStateOf("") }
    var height by remember { mutableStateOf("") }
    var activity by remember { mutableIntStateOf(1) }
    val a = age.toNum() ?: 0.0
    val w = weight.toNum() ?: 0.0
    val ht = (height.toNum() ?: 0.0) / 100.0
    val bmi = if (ht > 0) w / (ht * ht) else 0.0
    val bmiCat = when {
        bmi <= 0.0 -> "—"
        bmi < 18.5 -> "کمبود وزن"
        bmi < 25.0 -> "وزن نرمال"
        bmi < 30.0 -> "اضافه وزن"
        else -> "چاقی"
    }
    val bmr = if (a > 0 && w > 0 && ht > 0) (if (male) 10 * w + 6.25 * ht * 100 - 5 * a + 5 else 10 * w + 6.25 * ht * 100 - 5 * a - 161) else 0.0
    val factors = listOf(1.2, 1.375, 1.55, 1.725, 1.9)
    val acts = listOf("کم‌تحرک", "سبک", "متوسط", "زیاد", "خیلی زیاد")
    val tdee = bmr * factors[activity]
    val ideal = if (ht > 0) (ht * 100 - 100) * 0.9 else 0.0
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SegBtn("مرد", male) { male = true }
            SegBtn("زن", !male) { male = false }
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.weight(1f)) { NumField("سن", age) { age = it } }
            Box(Modifier.weight(1f)) { NumField("وزن (kg)", weight) { weight = it } }
            Box(Modifier.weight(1f)) { NumField("قد (cm)", height) { height = it } }
        }
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            acts.forEachIndexed { i, s -> SegBtn(s, activity == i) { activity = i } }
        }
        Spacer(Modifier.height(14.dp))
        ResultBox("BMI", if (bmi > 0) "${fmt(bmi)} · $bmiCat" else "—", Tb.gold)
        Spacer(Modifier.height(8.dp))
        ResultBox("BMR (سوخت‌وساز پایه)", if (bmr > 0) "${money(bmr)} کالری" else "—", Tb.teal)
        Spacer(Modifier.height(8.dp))
        ResultBox("کالری روزانه (TDEE)", if (tdee > 0) "${money(tdee)} کالری" else "—", Tb.green)
        Spacer(Modifier.height(8.dp))
        ResultBox("وزن ایده‌آل تقریبی", if (ideal > 0) "${fmt(ideal)} kg" else "—", Tb.muted)
    }
}

// ================= سن و فاصلهٔ تاریخ =================
private fun gDay(y: Int, m: Int, d: Int): Long {
    val c = Calendar.getInstance()
    c.clear()
    c.set(y, m - 1, d, 12, 0, 0)
    return Math.floorDiv(c.timeInMillis, 86_400_000L)
}

private fun jDay(y: Int, m: Int, d: Int): Long {
    val (gy, gm, gd) = FaDate.toGregorian(y, m, d)
    return gDay(gy, gm, gd)
}

private fun parseYmd(s: String): Triple<Int, Int, Int>? {
    val p = s.enDigits().trim().split("-", "/", ".").mapNotNull { it.trim().toIntOrNull() }
    if (p.size != 3) return null
    return Triple(p[0], p[1], p[2])
}

private fun monthLen(y: Int, m: Int, jalali: Boolean): Int =
    if (jalali) FaDate.monthLength(y, m)
    else { val c = Calendar.getInstance(); c.clear(); c.set(y, m - 1, 1); c.getActualMaximum(Calendar.DAY_OF_MONTH) }

// سن دقیق: سال/ماه/روز
private fun exactAge(by: Int, bm: Int, bd: Int, ny: Int, nm: Int, nd: Int, jalali: Boolean): Triple<Int, Int, Int> {
    var y = ny - by; var m = nm - bm; var d = nd - bd
    if (d < 0) {
        m--
        val pm = if (nm == 1) 12 else nm - 1
        val py = if (nm == 1) ny - 1 else ny
        d += monthLen(py, pm, jalali)
    }
    if (m < 0) { m += 12; y-- }
    return Triple(y, m, d)
}

@Composable
internal fun AgeTool() {
    var jalali by remember { mutableStateOf(true) }
    var birth by remember { mutableStateOf("") }
    var mode by remember { mutableIntStateOf(0) }
    var from by remember { mutableStateOf("") }
    var to by remember { mutableStateOf("") }
    val nowCal = Calendar.getInstance()
    val nowJ = FaDate.jalali(System.currentTimeMillis())
    val todayStr = if (jalali) "${nowJ.first}-${"%02d".format(nowJ.second)}-${"%02d".format(nowJ.third)}"
    else "${nowCal.get(Calendar.YEAR)}-${"%02d".format(nowCal.get(Calendar.MONTH) + 1)}-${"%02d".format(nowCal.get(Calendar.DAY_OF_MONTH))}"
    val todayJ = gDay(nowCal.get(Calendar.YEAR), nowCal.get(Calendar.MONTH) + 1, nowCal.get(Calendar.DAY_OF_MONTH))

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SegBtn("سن دقیق", mode == 0) { mode = 0 }
            SegBtn("فاصلهٔ دو تاریخ", mode == 1) { mode = 1 }
            Spacer(Modifier.weight(1f))
            SegBtn("شمسی", jalali) { jalali = true }
            SegBtn("میلادی", !jalali) { jalali = false }
        }
        Spacer(Modifier.height(12.dp))
        if (mode == 0) {
            OutlinedButtonRow("تاریخ تولد (YYYY-MM-DD)", if (birth.isBlank()) "مثلاً $todayStr" else birth) { birth = todayStr }
            OutlinedTextField(
                value = birth, onValueChange = { birth = it }, singleLine = true,
                label = { Text(if (jalali) "تاریخ تولد شمسی" else "تاریخ تولد میلادی", color = Tb.muted) },
                placeholder = { Text(todayStr, color = Tb.muted) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Tb.text, unfocusedTextColor = Tb.text, focusedBorderColor = Tb.gold, unfocusedBorderColor = Tb.border, cursorColor = Tb.gold)
            )
            Spacer(Modifier.height(14.dp))
            val b = parseYmd(birth)
            if (b == null) {
                ResultBox("سن", "—", Tb.gold)
            } else {
                val (by, bm, bd) = b
                val valid = bm in 1..12 && bd in 1..31
                val bDay = if (jalali) jDay(by, bm, bd) else gDay(by, bm, bd)
                val totalDays = todayJ - bDay
                if (!valid || totalDays < 0) {
                    ResultBox("سن", "تاریخ نامعتبر یا در آینده", Tb.red)
                } else {
                    val (ay, am, ad) = if (jalali) exactAge(by, bm, bd, nowJ.first, nowJ.second, nowJ.third, true)
                    else exactAge(by, bm, bd, nowCal.get(Calendar.YEAR), nowCal.get(Calendar.MONTH) + 1, nowCal.get(Calendar.DAY_OF_MONTH), false)
                    ResultBox("سن دقیق", "${ay.faNum()} سال و ${am.faNum()} ماه و ${ad.faNum()} روز", Tb.gold)
                    Spacer(Modifier.height(8.dp))
                    ResultBox("مجموع روزهای عمر", "${money(totalDays.toDouble())} روز", Tb.teal)
                    Spacer(Modifier.height(8.dp))
                    val (gy, gm, gd) = if (jalali) FaDate.toGregorian(by, bm, bd) else Triple(by, bm, bd)
                    val cal = Calendar.getInstance(); cal.clear(); cal.set(gy, gm - 1, gd, 12, 0, 0)
                    val jj = FaDate.jalali(cal.timeInMillis)
                    val hij = hijriFromGregorian(gy, gm, gd)
                    ResultBox("شمسی / میلادی / قمری", "${faDigits("${jj.first}/${jj.second}/${jj.third}")} · ${faDigits("$gy/$gm/$gd")} · ${faDigits("${hij.first}/${hij.second}/${hij.third}")}", Tb.muted)
                }
            }
        } else {
            Spacer(Modifier.height(4.dp))
            OutlinedTextField(
                value = from, onValueChange = { from = it }, singleLine = true,
                label = { Text("از تاریخ (YYYY-MM-DD)", color = Tb.muted) },
                placeholder = { Text(todayStr, color = Tb.muted) },
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Tb.text, unfocusedTextColor = Tb.text, focusedBorderColor = Tb.gold, unfocusedBorderColor = Tb.border, cursorColor = Tb.gold)
            )
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = to, onValueChange = { to = it }, singleLine = true,
                label = { Text("تا تاریخ (YYYY-MM-DD)", color = Tb.muted) },
                placeholder = { Text(todayStr, color = Tb.muted) },
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Tb.text, unfocusedTextColor = Tb.text, focusedBorderColor = Tb.gold, unfocusedBorderColor = Tb.border, cursorColor = Tb.gold)
            )
            Spacer(Modifier.height(14.dp))
            val a = parseYmd(from); val b = parseYmd(to)
            if (a == null || b == null) {
                ResultBox("فاصله", "—", Tb.gold)
            } else {
                val da = if (jalali) jDay(a.first, a.second, a.third) else gDay(a.first, a.second, a.third)
                val db = if (jalali) jDay(b.first, b.second, b.third) else gDay(b.first, b.second, b.third)
                val diff = abs(db - da)
                ResultBox("فاصله", "${money(diff.toDouble())} روز", Tb.gold)
                Spacer(Modifier.height(8.dp))
                ResultBox("تقریبی", "${(diff / 7).toInt().faNum()} هفته · ${(diff / 30).toInt().faNum()} ماه", Tb.muted)
            }
        }
    }
}

// ================= جبر و هندسه =================
@Composable
internal fun AlgebraTool() {
    var mode by remember { mutableIntStateOf(0) }
    var a by remember { mutableStateOf("") }
    var b by remember { mutableStateOf("") }
    var c by remember { mutableStateOf("") }
    val modes = listOf("معادله درجه دو", "فیثاغورس", "ب.م.م / ک.م.م")
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            modes.forEachIndexed { i, m -> SegBtn(m, mode == i) { mode = i; a = ""; b = ""; c = "" } }
        }
        Spacer(Modifier.height(14.dp))
        when (mode) {
            0 -> {
                ResultBox("معادله", "a·x² + b·x + c = ۰", Tb.muted)
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(Modifier.weight(1f)) { NumField("a", a) { a = it } }
                    Box(Modifier.weight(1f)) { NumField("b", b) { b = it } }
                    Box(Modifier.weight(1f)) { NumField("c", c) { c = it } }
                }
                Spacer(Modifier.height(14.dp))
                val av = a.toNum(); val bv = b.toNum(); val cv = c.toNum()
                if (av == null || bv == null || cv == null || av == 0.0) {
                    ResultBox("ریشه‌ها", "—", Tb.gold)
                } else {
                    val d = bv * bv - 4 * av * cv
                    ResultBox("دلتا", fmtResult(d), Tb.teal)
                    Spacer(Modifier.height(8.dp))
                    if (d >= 0) {
                        val x1 = (-bv + sqrt(d)) / (2 * av)
                        val x2 = (-bv - sqrt(d)) / (2 * av)
                        ResultBox("ریشه‌ها", "x₁ = ${fmtResult(x1)}   ·   x₂ = ${fmtResult(x2)}", Tb.gold)
                    } else {
                        val re = -bv / (2 * av)
                        val im = sqrt(-d) / (2 * av)
                        ResultBox("ریشه‌ها (مختلط)", "x = ${fmtResult(re)} ± ${fmtResult(im)}i", Tb.gold)
                    }
                }
            }
            1 -> {
                Spacer(Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(Modifier.weight(1f)) { NumField("ضلع a", a) { a = it } }
                    Box(Modifier.weight(1f)) { NumField("ضلع b", b) { b = it } }
                }
                Spacer(Modifier.height(10.dp))
                val av = a.toNum(); val bv = b.toNum()
                if (av == null || bv == null) {
                    ResultBox("وتر c", "—", Tb.gold)
                } else {
                    ResultBox("وتر c", fmtResult(sqrt(av * av + bv * bv)), Tb.gold)
                    Spacer(Modifier.height(8.dp))
                    ResultBox("زاویهٔ مقابل a", faDigits(String.format("%.1f", Math.toDegrees(kotlin.math.atan2(av, bv)))) + "°", Tb.muted)
                    Spacer(Modifier.height(8.dp))
                    ResultBox("مساحت مثلث", fmtResult(av * bv / 2), Tb.teal)
                    Spacer(Modifier.height(8.dp))
                    ResultBox("محیط مثلث", fmtResult(av + bv + sqrt(av * av + bv * bv)), Tb.muted)
                }
            }
            else -> {
                Spacer(Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(Modifier.weight(1f)) { NumField("عدد اول", a) { a = it } }
                    Box(Modifier.weight(1f)) { NumField("عدد دوم", b) { b = it } }
                }
                Spacer(Modifier.height(14.dp))
                val x = a.toNum()?.toLong() ?: 0L; val y = b.toNum()?.toLong() ?: 0L
                if (x <= 0 || y <= 0) {
                    ResultBox("ب.م.م و ک.م.م", "—", Tb.gold)
                } else {
                    var g = x; var h = y
                    while (h != 0L) { val t = g % h; g = h; h = t }
                    val l = x / g * y
                    ResultBox("ب.م.م", money(g.toDouble()), Tb.gold)
                    Spacer(Modifier.height(8.dp))
                    ResultBox("ک.م.م", money(l.toDouble()), Tb.teal)
                }
            }
        }
    }
}
