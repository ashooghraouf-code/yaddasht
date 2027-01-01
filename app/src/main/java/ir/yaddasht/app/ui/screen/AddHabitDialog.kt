package ir.yaddasht.app.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.yaddasht.app.data.Habit
import ir.yaddasht.app.data.HabitSchedule
import ir.yaddasht.app.reminder.LeadTime
import ir.yaddasht.app.ui.theme.DeepGreenSoft
import ir.yaddasht.app.ui.theme.Ink
import ir.yaddasht.app.ui.theme.LalezarFont
import ir.yaddasht.app.ui.theme.LineGreen
import ir.yaddasht.app.ui.theme.MutedGreenText
import ir.yaddasht.app.ui.theme.PaperWhite
import ir.yaddasht.app.ui.theme.Saffron

// ✅ FINAL-DIALOG-v2
val HabitPalette = listOf(
    Color(0xFF2E7D52), Color(0xFF0F3D2E), Color(0xFFB87333), Color(0xFF8E1B3A),
    Color(0xFF283593), Color(0xFF00838F), Color(0xFFE65100), Color(0xFF6A1B9A),
    Color(0xFF9E9D24), Color(0xFFEC407A)
)

private data class HabitTemplate(
    val name: String,
    val emoji: String,
    val kind: String,
    val target: Int,
    val unit: String,
    val basePattern: String,
    val weekdaysMask: Int,
    val everyNDays: Int,
    val remindHour: Int,
    val remindMinute: Int,
    val cue: String,
    val reward: String,
    val colorIndex: Int
)

private val HabitTemplates = listOf(
    HabitTemplate("مطالعه/درس", "📚", "COUNT", 25, "دقیقه", "DAILY", 0, 1, 20, 0, "میز خلوت، گوشی سایلنت", "یک چای/موسیقی کوتاه", 4),
    HabitTemplate("قرص/دارو", "💊", "BINARY", 1, "بار", "DAILY", 0, 1, 9, 0, "کنار لیوان آب بگذار", "", 3),
    HabitTemplate("آب", "💧", "COUNT", 8, "لیوان", "DAILY", 0, 1, -1, 0, "هر ساعت یک لیوان", "", 5),
    HabitTemplate("ورزش", "🏋️", "BINARY", 1, "بار", "WEEKLY_DAYS", (1 shl 2) or (1 shl 4) or (1 shl 6), 1, 18, 0, "لباس ورزش آماده باشد", "دوش گرم و استراحت", 6),
    HabitTemplate("خواب به‌موقع", "😴", "BINARY", 1, "بار", "DAILY", 0, 1, 23, 0, "گوشی را کنار بگذار", "", 1),
    HabitTemplate("مدیتیشن", "🧘", "COUNT", 10, "دقیقه", "DAILY", 0, 1, 7, 0, "بعد از بیدار شدن", "یک نفس عمیق و لبخند", 0),
    HabitTemplate("کتاب", "📖", "COUNT", 20, "صفحه", "DAILY", 0, 1, 22, 0, "قبل از خواب", "", 2),
    HabitTemplate("پیاده‌روی", "🚶", "COUNT", 30, "دقیقه", "DAILY", 0, 1, 17, 0, "کفش راحت", "یه موز یا چای", 7),
    HabitTemplate("نماز/معنویت", "🙏", "BINARY", 1, "بار", "DAILY", 0, 1, 6, 0, "اول صبح", "", 1),
    HabitTemplate("زبان/یادگیری", "🧠", "COUNT", 15, "دقیقه", "DAILY", 0, 1, 21, 0, "۱۰ لغت + ۵ دقیقه گوش دادن", "", 8)
)

private val HabitEmojis = listOf(
    "✅", "💊", "🏋️", "📚", "🧘", "💧", "🥗", "📖", "😴", "🌱",
    "✍️", "🎯", "☀️", "🙏", "🎸", "🚶", "🧹", "❤️", "🧠", "🍎"
)

private val WeekLetters = listOf("ش", "ی", "د", "س", "چ", "پ", "ج")

@Composable
fun AddHabitDialog(
    initial: Habit?,
    onDismiss: () -> Unit,
    onSave: (Habit) -> Unit
) {
    val initialBase = HabitSchedule.basePattern(initial?.pattern ?: "DAILY")
    val initialReminderMin = HabitSchedule.reminderMinutes(initial?.pattern ?: "")
    val initialIntervalAnchor = HabitSchedule.intervalAnchorMinutes(initial?.pattern ?: "") ?: (9 * 60)

    var title by remember { mutableStateOf(initial?.title ?: "") }
    var emoji by remember { mutableStateOf(initial?.emoji ?: "✅") }
    var colorIndex by remember { mutableIntStateOf(initial?.colorIndex ?: 0) }
    var kind by remember { mutableStateOf(initial?.kind ?: "BINARY") }
    var target by remember { mutableIntStateOf(initial?.targetPerDay ?: 1) }
    var unit by remember { mutableStateOf(initial?.unit ?: "بار") }
    var pattern by remember { mutableStateOf(initialBase) }
    var mask by remember { mutableIntStateOf(initial?.weekdaysMask ?: 0) }
    var everyN by remember { mutableIntStateOf(initial?.everyNDays ?: 1) }
    var cue by remember { mutableStateOf(initial?.cueText ?: "") }
    var reward by remember { mutableStateOf(initial?.rewardText ?: "") }
    val createdAt by remember { mutableLongStateOf(initial?.createdAt ?: System.currentTimeMillis()) }

    var reminderEnabled by remember { mutableStateOf(initialReminderMin != null) }
    var remindHour by remember { mutableIntStateOf(initialReminderMin?.let { it / 60 } ?: 21) }
    var remindMinute by remember { mutableIntStateOf(initialReminderMin?.let { it % 60 } ?: 0) }
    var intervalHours by remember {
        mutableIntStateOf(
            HabitSchedule.intervalHours(initial?.pattern ?: "").takeIf { it > 0 } ?: 8
        )
    }
    var startHour by remember { mutableIntStateOf(initialIntervalAnchor / 60) }
    var startMinute by remember { mutableIntStateOf(initialIntervalAnchor % 60) }
    var leads by remember {
        mutableStateOf(
            (initial?.reminderLeads ?: "0").split(',')
                .mapNotNull { it.trim().toIntOrNull() }
                .let { codes -> LeadTime.values().filter { it.typeCode in codes }.toSet() }
                .ifEmpty { setOf(LeadTime.NONE) }
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (initial == null) "🌱 عادت جدید" else "✏️ ویرایش عادت",
                fontFamily = LalezarFont,
                fontSize = 20.sp
            )
        },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("قالب آماده", fontSize = 12.sp, color = MutedGreenText, fontWeight = FontWeight.Bold)
                Row(
                    Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    HabitTemplates.forEach { t ->
                        SmallChip("${t.emoji} ${t.name}", false) {
                            title = t.name
                            emoji = t.emoji
                            kind = t.kind
                            target = t.target
                            unit = t.unit
                            pattern = t.basePattern
                            mask = t.weekdaysMask
                            everyN = t.everyNDays
                            cue = t.cue
                            reward = t.reward
                            colorIndex = t.colorIndex
                            if (t.remindHour >= 0) {
                                reminderEnabled = true
                                remindHour = t.remindHour
                                remindMinute = t.remindMinute
                            } else {
                                reminderEnabled = false
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("نام عادت") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text("ایموجی", fontSize = 12.sp, color = MutedGreenText, fontWeight = FontWeight.Bold)
                Row(
                    Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    HabitEmojis.forEach { e ->
                        Box(
                            Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(if (emoji == e) Saffron else DeepGreenSoft)
                                .border(1.dp, if (emoji == e) Saffron else LineGreen, CircleShape)
                                .clickable { emoji = e },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(e, fontSize = 16.sp)
                        }
                    }
                }

                Text("رنگ", fontSize = 12.sp, color = MutedGreenText, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    HabitPalette.forEachIndexed { i, c ->
                        Box(
                            Modifier
                                .size(26.dp)
                                .clip(CircleShape)
                                .background(c)
                                .border(
                                    if (colorIndex == i) 2.dp else 1.dp,
                                    if (colorIndex == i) PaperWhite else Color.Transparent,
                                    CircleShape
                                )
                                .clickable { colorIndex = i }
                        )
                    }
                }

                Text("نوع", fontSize = 12.sp, color = MutedGreenText, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SmallChip("تیک", kind == "BINARY") { kind = "BINARY" }
                    SmallChip("شمارشی", kind == "COUNT") { kind = "COUNT" }
                }

                if (kind == "COUNT") {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = target.toString(),
                            onValueChange = { target = it.filter { ch -> ch.isDigit() }.toIntOrNull() ?: 1 },
                            label = { Text("هدف روزانه") },
                            singleLine = true,
                            modifier = Modifier.width(120.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        OutlinedTextField(
                            value = unit,
                            onValueChange = { unit = it },
                            label = { Text("واحد") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Text("الگو", fontSize = 12.sp, color = MutedGreenText, fontWeight = FontWeight.Bold)
                Row(
                    Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SmallChip("هر روز", pattern == "DAILY") { pattern = "DAILY" }
                    SmallChip("یک روز در میان", pattern == "EVERY_N" && everyN == 2) {
                        pattern = "EVERY_N"
                        everyN = 2
                    }
                    SmallChip("هر N روز", pattern == "EVERY_N" && everyN != 2) {
                        pattern = "EVERY_N"
                        if (everyN == 2) everyN = 3
                    }
                    SmallChip("هر چند ساعت", pattern == "INTERVAL_HOURS") { pattern = "INTERVAL_HOURS" }
                    SmallChip("روزهای خاص", pattern == "WEEKLY_DAYS") { pattern = "WEEKLY_DAYS" }
                    SmallChip("روزهای زوج", pattern == "EVEN_DAYS") { pattern = "EVEN_DAYS" }
                    SmallChip("روزهای فرد", pattern == "ODD_DAYS") { pattern = "ODD_DAYS" }
                }

                if (pattern == "INTERVAL_HOURS") {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("هر", fontSize = 13.sp)
                        Spacer(Modifier.width(6.dp))
                        OutlinedTextField(
                            value = intervalHours.toString(),
                            onValueChange = {
                                intervalHours = (it.filter { ch -> ch.isDigit() }.toIntOrNull() ?: 1)
                                    .coerceIn(1, HabitSchedule.MAX_INTERVAL_HOURS)
                            },
                            label = { Text("ساعت") },
                            singleLine = true,
                            modifier = Modifier.width(80.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("ساعت یک‌بار", fontSize = 13.sp)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("شروع از ساعت", fontSize = 13.sp)
                        Spacer(Modifier.width(6.dp))
                        OutlinedTextField(
                            value = startHour.toString(),
                            onValueChange = { startHour = it.filter { ch -> ch.isDigit() }.toIntOrNull()?.coerceIn(0, 23) ?: 0 },
                            label = { Text("ساعت") },
                            singleLine = true,
                            modifier = Modifier.width(80.dp)
                        )
                        Text(" : ", fontSize = 18.sp, color = PaperWhite)
                        OutlinedTextField(
                            value = startMinute.toString(),
                            onValueChange = { startMinute = it.filter { ch -> ch.isDigit() }.toIntOrNull()?.coerceIn(0, 59) ?: 0 },
                            label = { Text("دقیقه") },
                            singleLine = true,
                            modifier = Modifier.width(80.dp)
                        )
                    }
                    Text(
                        "از ساعت ${startHour.toString().padStart(2, '0')}:${startMinute.toString().padStart(2, '0')} هر $intervalHours ساعت یک‌بار زنگ‌دار می‌شود",
                        fontSize = 11.sp,
                        color = Saffron
                    )
                }

                if (pattern == "WEEKLY_DAYS") {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        WeekLetters.forEachIndexed { i, w ->
                            val on = (mask shr i) and 1 == 1
                            Box(
                                Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(if (on) Saffron else DeepGreenSoft)
                                    .border(1.dp, if (on) Saffron else LineGreen, CircleShape)
                                    .clickable { mask = mask xor (1 shl i) },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    w,
                                    fontSize = 13.sp,
                                    color = if (on) Ink else PaperWhite,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                if (pattern == "EVERY_N") {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("هر", fontSize = 13.sp)
                        Spacer(Modifier.width(6.dp))
                        OutlinedTextField(
                            value = everyN.toString(),
                            onValueChange = { everyN = (it.filter { ch -> ch.isDigit() }.toIntOrNull() ?: 1).coerceAtLeast(1) },
                            singleLine = true,
                            modifier = Modifier.width(80.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(if (everyN == 2) "روز یک‌بار (یک روز در میان)" else "روز یک‌بار", fontSize = 13.sp)
                    }
                }

                Text("⏰ یادآور ساعتی", fontSize = 12.sp, color = MutedGreenText, fontWeight = FontWeight.Bold)
                if (pattern != "INTERVAL_HOURS") {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        SmallChip("بدون یادآور", !reminderEnabled) { reminderEnabled = false }
                        SmallChip("با یادآور", reminderEnabled) { reminderEnabled = true }
                    }

                    if (reminderEnabled) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                value = remindHour.toString(),
                                onValueChange = { remindHour = it.filter { ch -> ch.isDigit() }.toIntOrNull()?.coerceIn(0, 23) ?: 0 },
                                label = { Text("ساعت") },
                                singleLine = true,
                                modifier = Modifier.width(90.dp)
                            )
                            Text(" : ", fontSize = 18.sp, color = PaperWhite)
                            OutlinedTextField(
                                value = remindMinute.toString(),
                                onValueChange = { remindMinute = it.filter { ch -> ch.isDigit() }.toIntOrNull()?.coerceIn(0, 59) ?: 0 },
                                label = { Text("دقیقه") },
                                singleLine = true,
                                modifier = Modifier.width(90.dp)
                            )
                        }
                        Text(
                            "سر ساعت ${remindHour.toString().padStart(2, '0')}:${remindMinute.toString().padStart(2, '0')} نوتیفیکیشن زنگ‌دار می‌گیری",
                            fontSize = 11.sp,
                            color = Saffron
                        )
                    }
                }

                if (reminderEnabled || pattern == "INTERVAL_HOURS") {
                    Text("🔔 زنگ هشدار (چند تا می‌تونی تیک بزنی)", fontSize = 12.sp, color = MutedGreenText, fontWeight = FontWeight.Bold)
                    Row(
                        Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        LeadTime.values().forEach { lead ->
                            SmallChip(lead.label, leads.contains(lead)) {
                                leads = if (leads.contains(lead)) leads - lead else leads + lead
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = cue,
                    onValueChange = { cue = it },
                    label = { Text("اشاره/شرایط — اختیاری") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = reward,
                    onValueChange = { reward = it },
                    label = { Text("پاداش — اختیاری") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = title.isNotBlank(),
                onClick = {
                    val finalBase = if (pattern == "WEEKLY_DAYS" && mask == 0) "DAILY" else pattern
                    val finalMask = if (finalBase == "WEEKLY_DAYS") mask else 0
                    val finalEveryN = if (finalBase == "EVERY_N") everyN.coerceAtLeast(1) else 1
                    val isInterval = finalBase == HabitSchedule.INTERVAL_HOURS
                    val finalPattern = if (isInterval) {
                        HabitSchedule.makeIntervalPattern(
                            hours = intervalHours.coerceIn(1, HabitSchedule.MAX_INTERVAL_HOURS),
                            startMinutes = startHour.coerceIn(0, 23) * 60 + startMinute.coerceIn(0, 59)
                        )
                    } else {
                        val minutes = if (reminderEnabled) {
                            remindHour.coerceIn(0, 23) * 60 + remindMinute.coerceIn(0, 59)
                        } else {
                            null
                        }
                        HabitSchedule.makePattern(base = finalBase, minutes = minutes)
                    }
                    val finalLeads = if ((reminderEnabled || isInterval) && leads.isNotEmpty()) {
                        leads.sortedBy { it.typeCode }.joinToString(",") { it.typeCode.toString() }
                    } else {
                        "0"
                    }

                    onSave(
                        Habit(
                            id = initial?.id ?: 0L,
                            title = title.trim(),
                            emoji = emoji,
                            colorIndex = colorIndex,
                            kind = kind,
                            targetPerDay = if (kind == "COUNT") target.coerceAtLeast(1) else 1,
                            unit = unit.ifBlank { "بار" },
                            pattern = finalPattern,
                            weekdaysMask = finalMask,
                            everyNDays = finalEveryN,
                            reminderLeads = finalLeads,
                            cueText = cue.trim(),
                            rewardText = reward.trim(),
                            createdAt = createdAt
                        )
                    )
                }
            ) {
                Text("ذخیره", color = Saffron, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("انصراف")
            }
        }
    )
}

@Composable
private fun SmallChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) Saffron else DeepGreenSoft)
            .border(1.dp, if (selected) Saffron else LineGreen, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Text(label, fontSize = 11.sp, color = if (selected) Ink else PaperWhite)
    }
}
