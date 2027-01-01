package ir.yaddasht.app.tools

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONArray
import org.json.JSONObject
import org.json.JSONTokener
import java.net.URLDecoder
import java.net.URLEncoder
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import java.util.UUID

// ---------- کمک‌تابع‌های متن ----------
internal fun normalizeFa(s: String): String = s
    .replace('ي', 'ی').replace('ك', 'ک').replace('ة', 'ه').replace('ۀ', 'ه')
    .replace('ؤ', 'و').replace('إ', 'ا').replace('أ', 'ا').replace('ٱ', 'ا')
    .replace("\u0640", "")
    .replace(Regex("[ \\t]+"), " ")

internal fun fixHalfSpace(s: String): String = s
    .replace(Regex("(^|\\s)(ن?می)\\s+(\\S)"), "$1$2\u200C$3")
    .replace(Regex("(\\S)\\s+ها(\\s|$|[،.!؟])"), "$1\u200Cها$2")
    .replace(Regex("(\\S)\\s+های(\\s|$|[،.!؟])"), "$1\u200Cهای$2")
    .replace(Regex("(\\S)\\s+هایی(\\s|$|[،.!؟])"), "$1\u200Cهایی$2")
    .replace(Regex("\\s+([،؛.!؟:])"), "$1")

internal fun slugify(s: String): String {
    val cleaned = s.trim().lowercase().replace(Regex("[^\\p{L}\\p{N}]+"), "-")
    return cleaned.trim('-')
}

private fun titleCase(s: String): String = s.split(" ").joinToString(" ") { w ->
    if (w.isEmpty()) w else w.replaceFirstChar { it.uppercase() }
}

private fun sentenceCase(s: String): String = s.lowercase().replaceFirstChar { it.uppercase() }

private const val LOREM_FA = "این یک متن نمونه برای آزمایش رابط کاربری است. طراحی ساده و خوانا به کاربر کمک می‌کند تا محتوا را سریع‌تر بخواند و با آن کار کند. "

// ================= متن و داده =================
@Composable
internal fun TextLabTool() {
    val context = LocalContext.current
    var text by remember { mutableStateOf("") }
    val words = text.trim().split(Regex("\\s+")).filter { it.isNotBlank() }.size
    val lines = if (text.isEmpty()) 0 else text.count { it == '\n' } + 1
    val noSpace = text.count { !it.isWhitespace() }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        ToolTextArea("متن را اینجا بنویسید", text, { text = it }, 5)
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ResultBox("کلمه", words.faNum(), Tb.teal, Modifier.weight(1f))
            ResultBox("کاراکتر", text.length.faNum(), Tb.gold, Modifier.weight(1f))
            ResultBox("خط", lines.faNum(), Tb.muted, Modifier.weight(1f))
        }
        Spacer(Modifier.height(6.dp))
        Text("${noSpace.faNum()} کاراکتر بدون فاصله", color = Tb.muted, fontSize = 11.sp)
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SegBtn("پاک‌سازی فاصله", false) { text = text.replace(Regex("\\s+"), " ").trim() }
            SegBtn("خطوط تکراری", false) { text = text.lines().distinct().joinToString("\n") }
            SegBtn("مرتب‌سازی خطوط", false) { text = text.lines().sorted().joinToString("\n") }
            SegBtn("خطوط خالی", false) { text = text.lines().filter { it.isNotBlank() }.joinToString("\n") }
        }
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SegBtn("نرمال‌سازی فارسی", false) { text = normalizeFa(text) }
            SegBtn("اصلاح نیم‌فاصله", false) { text = normalizeFa(fixHalfSpace(text)) }
            SegBtn("بزرگ", false) { text = text.uppercase() }
            SegBtn("کوچک", false) { text = text.lowercase() }
            SegBtn("Title Case", false) { text = titleCase(text) }
            SegBtn("Sentence case", false) { text = sentenceCase(text) }
        }
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SegBtn("Slug", false) { text = slugify(text) }
            SegBtn("متن ساختگی", false) {
                text = (LOREM_FA.repeat(2) + "\n\n" + LOREM_FA.repeat(2) + "\n\n" + LOREM_FA.repeat(2)).trim()
            }
            SegBtn("کپی", false) { copyText(context, "text", text) }
            SegBtn("پاک کردن", false) { text = "" }
        }
    }
}

// ================= کدگذاری =================
@Composable
internal fun EncodeTool() {
    val context = LocalContext.current
    var mode by remember { mutableIntStateOf(0) }
    var text by remember { mutableStateOf("") }
    var out by remember { mutableStateOf("") }
    val modes = listOf("Base64", "URL", "HTML")
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            modes.forEachIndexed { i, m -> SegBtn(m, mode == i) { mode = i; out = "" } }
        }
        Spacer(Modifier.height(12.dp))
        ToolTextArea("متن ورودی", text, { text = it }, 4)
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            KeyBtn("کدگذاری", Modifier.weight(1f), Tb.gold, Tb.bg) {
                out = try {
                    when (mode) {
                        0 -> Base64.getEncoder().encodeToString(text.toByteArray(Charsets.UTF_8))
                        1 -> URLEncoder.encode(text, "UTF-8")
                        else -> text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                            .replace("\"", "&quot;").replace("'", "&#39;")
                    }
                } catch (_: Exception) { "خطا" }
            }
            KeyBtn("برگرداندن", Modifier.weight(1f), Tb.card, Tb.teal) {
                out = try {
                    when (mode) {
                        0 -> String(Base64.getDecoder().decode(text.trim()), Charsets.UTF_8)
                        1 -> URLDecoder.decode(text, "UTF-8")
                        else -> text.replace("&lt;", "<").replace("&gt;", ">").replace("&quot;", "\"")
                            .replace("&#39;", "'").replace("&amp;", "&")
                    }
                } catch (_: Exception) { "خطا" }
            }
        }
        Spacer(Modifier.height(12.dp))
        ToolTextArea("نتیجه", out, { out = it }, 4)
        if (out.isNotBlank()) {
            Spacer(Modifier.height(8.dp))
            OutlinedButtonRow("کپی نتیجه", "لمس کنید") { copyText(context, "encode", out) }
        }
    }
}

// ================= JSON =================
@Composable
internal fun JsonTool() {
    val context = LocalContext.current
    var input by remember { mutableStateOf("") }
    var out by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }
    fun run(minify: Boolean) {
        error = ""
        if (input.isBlank()) { out = ""; return }
        try {
            val v = JSONTokener(input).nextValue()
            out = when (v) {
                is JSONObject -> if (minify) v.toString() else v.toString(2)
                is JSONArray -> if (minify) v.toString() else v.toString(2)
                else -> { error = "JSON باید با { یا [ شروع شود"; "" }
            }
        } catch (e: Exception) {
            error = e.message ?: "JSON نامعتبر است"
            out = ""
        }
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        ToolTextArea("متن JSON", input, { input = it }, 5)
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            KeyBtn("قالب‌بندی", Modifier.weight(1f), Tb.gold, Tb.bg) { run(false) }
            KeyBtn("فشرده", Modifier.weight(1f), Tb.card, Tb.teal) { run(true) }
            KeyBtn("اعتبارسنجی", Modifier.weight(1f), Tb.card, Tb.teal) { run(false) }
        }
        Spacer(Modifier.height(10.dp))
        if (error.isNotEmpty()) ResultBox("خطا", error, Tb.red)
        if (out.isNotBlank()) {
            ToolTextArea("نتیجه", out, { out = it }, 8)
            Spacer(Modifier.height(8.dp))
            OutlinedButtonRow("کپی نتیجه", "لمس کنید") { copyText(context, "json", out) }
        }
    }
}

// ================= Regex =================
private data class RxResult(val error: String?, val matches: List<Pair<Int, String>>)

@Composable
internal fun RegexTool() {
    var pattern by remember { mutableStateOf("") }
    var text by remember { mutableStateOf("") }
    val rx = remember(pattern, text) {
        if (pattern.isEmpty()) RxResult(null, emptyList()) else try {
            RxResult(null, Regex(pattern).findAll(text).map { it.range.first to it.value }.toList())
        } catch (e: Exception) {
            RxResult(e.message ?: "الگوی نامعتبر", emptyList())
        }
    }
    val error = rx.error ?: ""
    val matches = rx.matches
    val annotated = remember(matches, text) {
        buildAnnotatedString {
            var last = 0
            for ((start, value) in matches) {
                if (start < last) continue
                append(text.substring(last, start))
                pushStyle(SpanStyle(background = Tb.gold.copy(alpha = 0.45f), color = Tb.bg))
                append(value)
                pop()
                last = start + value.length
            }
            if (last <= text.length) append(text.substring(last))
        }
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        NumField("الگو (Pattern)", pattern) { pattern = it }
        Spacer(Modifier.height(10.dp))
        ToolTextArea("متن", text, { text = it }, 5)
        Spacer(Modifier.height(10.dp))
        if (error.isNotEmpty()) ResultBox("خطا", error, Tb.red)
        else ResultBox("تعداد تطابق", matches.size.faNum(), Tb.gold)
        if (text.isNotEmpty() && pattern.isNotEmpty() && error.isEmpty()) {
            Spacer(Modifier.height(10.dp))
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Tb.surface)
                    .border(1.dp, Tb.border, RoundedCornerShape(14.dp)).padding(12.dp)
            ) {
                Text(annotated, color = Tb.text, fontSize = 14.sp)
            }
        }
        if (matches.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            ResultBox("یافته‌ها", matches.joinToString(" · ") { it.second }.take(500), Tb.teal)
        }
    }
}

// ================= هش =================
private fun hashOf(algo: String, text: String): String {
    return try {
        val md = MessageDigest.getInstance(algo)
        val bytes = md.digest(text.toByteArray(Charsets.UTF_8))
        bytes.joinToString("") { "%02x".format(it) }
    } catch (_: Exception) { "—" }
}

@Composable
internal fun HashTool() {
    val context = LocalContext.current
    var text by remember { mutableStateOf("") }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        ToolTextArea("متن", text, { text = it }, 4)
        Spacer(Modifier.height(12.dp))
        if (text.isEmpty()) ResultBox("هش", "—", Tb.gold)
        else {
            val md5 = hashOf("MD5", text); val s1 = hashOf("SHA-1", text)
            val s256 = hashOf("SHA-256", text); val s512 = hashOf("SHA-512", text)
            ResultBox("MD5", md5, Tb.gold)
            Spacer(Modifier.height(8.dp))
            ResultBox("SHA-1", s1, Tb.teal)
            Spacer(Modifier.height(8.dp))
            ResultBox("SHA-256", s256, Tb.green)
            Spacer(Modifier.height(8.dp))
            ResultBox("SHA-512", s512, Tb.muted)
            Spacer(Modifier.height(8.dp))
            OutlinedButtonRow("کپی SHA-256", "لمس کنید") { copyText(context, "hash", s256) }
        }
    }
}

// ================= Diff =================
private fun diffLines(aLines: List<String>, bLines: List<String>): List<Pair<Char, String>> {
    val n = aLines.size; val m = bLines.size
    val dp = Array(n + 1) { IntArray(m + 1) }
    for (i in n - 1 downTo 0) for (j in m - 1 downTo 0) {
        dp[i][j] = if (aLines[i] == bLines[j]) dp[i + 1][j + 1] + 1 else maxOf(dp[i + 1][j], dp[i][j + 1])
    }
    val out = mutableListOf<Pair<Char, String>>()
    var i = 0; var j = 0
    while (i < n && j < m) {
        if (aLines[i] == bLines[j]) { out.add('=' to aLines[i]); i++; j++ }
        else if (dp[i + 1][j] >= dp[i][j + 1]) { out.add('-' to aLines[i]); i++ }
        else { out.add('+' to bLines[j]); j++ }
    }
    while (i < n) { out.add('-' to aLines[i]); i++ }
    while (j < m) { out.add('+' to bLines[j]); j++ }
    return out
}

@Composable
internal fun DiffTool() {
    var a by remember { mutableStateOf("") }
    var b by remember { mutableStateOf("") }
    val diff = remember(a, b) {
        if (a.isEmpty() && b.isEmpty()) emptyList()
        else diffLines(a.lines().take(300), b.lines().take(300))
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        ToolTextArea("متن اول", a, { a = it }, 4)
        Spacer(Modifier.height(10.dp))
        ToolTextArea("متن دوم", b, { b = it }, 4)
        Spacer(Modifier.height(12.dp))
        if (diff.isEmpty()) ResultBox("تفاوت", "—", Tb.gold)
        else {
            val removed = diff.count { it.first == '-' }
            val added = diff.count { it.first == '+' }
            ResultBox("تفاوت", "${removed.faNum()} حذف · ${added.faNum()} اضافه", Tb.gold)
            Spacer(Modifier.height(8.dp))
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Tb.surface)
                    .border(1.dp, Tb.border, RoundedCornerShape(14.dp)).padding(12.dp)
            ) {
                diff.forEach { (k, line) ->
                    val color = when (k) { '-' -> Tb.red; '+' -> Tb.green; else -> Tb.muted }
                    val prefix = when (k) { '-' -> "− "; '+' -> "+ "; else -> "  " }
                    Text(prefix + line, color = color, fontSize = 12.sp)
                }
            }
        }
    }
}

// ================= UUID و رشتهٔ تصادفی =================
@Composable
internal fun DevGenTool() {
    val context = LocalContext.current
    var len by remember { mutableStateOf("16") }
    var out by remember { mutableStateOf("") }
    val rnd = remember { SecureRandom() }
    val chars = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789"
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        KeyBtn("تولید UUID", Modifier.fillMaxWidth(), Tb.gold, Tb.bg) { out = UUID.randomUUID().toString() }
        Spacer(Modifier.height(12.dp))
        NumField("طول رشتهٔ تصادفی", len) { len = it }
        Spacer(Modifier.height(10.dp))
        KeyBtn("تولید رشتهٔ تصادفی", Modifier.fillMaxWidth(), Tb.card, Tb.teal) {
            val n = (len.toNum()?.toInt() ?: 16).coerceIn(4, 128)
            out = (1..n).map { chars[rnd.nextInt(chars.length)] }.joinToString("")
        }
        Spacer(Modifier.height(14.dp))
        ResultBox("نتیجه", out.ifBlank { "—" }, Tb.gold)
        if (out.isNotBlank()) {
            Spacer(Modifier.height(8.dp))
            OutlinedButtonRow("کپی", "لمس کنید") { copyText(context, "devgen", out) }
        }
    }
}
