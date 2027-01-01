package ir.yaddasht.app.data

import ir.yaddasht.app.util.FaDate
import java.util.Calendar
import kotlin.math.max

/**
 * موتور محاسبهٔ زمان‌بندی عادت‌ها.
 *
 * الگوهای پشتیبانی‌شده (ذخیره‌شده در فیلد `Habit.pattern`):
 *  - "DAILY@21:00"          → هر روز ساعت ۲۱:۰۰
 *  - "WEEKLY_DAYS@08:30"    → روزهای منتخب هفته (با weekdaysMask) ساعت ۰۸:۳۰
 *  - "EVERY_N@10:00"        → هر N روز (everyNDays) ساعت ۱۰:۰۰ (N=2 یعنی یک روز در میان)
 *  - "EVEN_DAYS@10:00"      → روزهای زوج ماه شمسی ساعت ۱۰:۰۰
 *  - "ODD_DAYS@10:00"       → روزهای فرد ماه شمسی ساعت ۱۰:۰۰
 *  - "INTERVAL_HOURS@8"     → هر ۸ ساعت یک‌بار از لحظهٔ ساخت
 *  - "INTERVAL_HOURS@8@09:00" → هر ۸ ساعت یک‌بار با ساعت شروع ۰۹:۰۰
 *
 * نکتهٔ کلیدی دربارهٔ «INTERVAL_HOURS»:
 *   این الگو به زمانِ روز وابسته نیست؛ اگر ساعت شروع ذکر شده باشد، از همان ساعتِ
 *   امروز لنگر می‌گیرد و هر N ساعت جلو می‌رود (۹، ۱۷، ۱ بامداد). پس از هر زنگ اصلی،
 *   HabitReminderReceiver دوباره schedule را صدا می‌زند و nextTriggerMillis با
 *   `now` مقدار نخستین نقطهٔ آینده را برمی‌گرداند؛ یعنی حلقهٔ تکرار خودکار است.
 */
object HabitSchedule {

    const val DAILY = "DAILY"
    const val WEEKLY_DAYS = "WEEKLY_DAYS"
    const val EVERY_N = "EVERY_N"
    const val EVEN_DAYS = "EVEN_DAYS"
    const val ODD_DAYS = "ODD_DAYS"

    /** هر چند ساعت یک‌بار (یادآور دوره‌ای داخل روز). */
    const val INTERVAL_HOURS = "INTERVAL_HOURS"

    private const val DAY_MS = 86_400_000L
    private const val HOUR_MS = 3_600_000L

    /** حداکثر بازهٔ مجاز برای INTERVAL_HOURS (۲۴ ساعت = معادل روزانه). */
    const val MAX_INTERVAL_HOURS = 24

    /** بخش پایهٔ الگو (قبل از «@»)، با حروف بزرگ. */
    fun basePattern(pattern: String): String =
        pattern.substringBefore('@').trim().uppercase()

    /** برای الگوهای روزانه: دقیقهٔ ساعتِ روز (۰..۱۴۳۹) یا null. */
    fun reminderMinutes(pattern: String): Int? {
        val idx = pattern.indexOf('@')
        if (idx < 0) return null
        val parts = pattern.substring(idx + 1).trim().split(':')
        if (parts.size == 2) {
            val h = parts[0].trim().toIntOrNull() ?: return null
            val m = parts[1].trim().toIntOrNull() ?: return null
            if (h in 0..23 && m in 0..59) return h * 60 + m
        }
        return null
    }

    /** برای الگوی دوره‌ای: تعداد ساعت بین دو یادآور (۱..۲۴) یا ۰ اگر نامعتبر باشد. */
    fun intervalHours(pattern: String): Int {
        val idx = pattern.indexOf('@')
        if (idx < 0) return 0
        // پشتیبانی از "INTERVAL_HOURS@8"، "INTERVAL_HOURS@8:00" و "INTERVAL_HOURS@8@09:00"
        val raw = pattern.substring(idx + 1).trim().substringBefore('@').trim()
        val h = raw.substringBefore(':').trim().toIntOrNull() ?: return 0
        return h.coerceIn(1, MAX_INTERVAL_HOURS)
    }

    /** ساعت شروع الگوی دوره‌ای (دقیقهٔ روز، ۰..۱۴۳۹) یا null اگر تعیین نشده باشد. */
    fun intervalAnchorMinutes(pattern: String): Int? {
        val first = pattern.indexOf('@')
        if (first < 0) return null
        val rest = pattern.substring(first + 1)
        val second = rest.indexOf('@')
        if (second < 0) return null
        val parts = rest.substring(second + 1).trim().split(':')
        if (parts.size != 2) return null
        val h = parts[0].trim().toIntOrNull() ?: return null
        val m = parts[1].trim().toIntOrNull() ?: return null
        if (h in 0..23 && m in 0..59) return h * 60 + m
        return null
    }

    /** ساخت الگوی روزانه: "BASE@HH:MM". */
    fun makePattern(base: String, minutes: Int? = null): String {
        val b = base.trim().uppercase()
        if (minutes == null) return b
        val h = (minutes / 60).coerceIn(0, 23)
        val m = (minutes % 60).coerceIn(0, 59)
        return "$b@${h.toString().padStart(2, '0')}:${m.toString().padStart(2, '0')}"
    }

    /** ساخت الگوی دوره‌ای: "INTERVAL_HOURS@N" یا با ساعت شروع "INTERVAL_HOURS@N@HH:MM". */
    fun makeIntervalPattern(hours: Int, startMinutes: Int? = null): String {
        val base = "$INTERVAL_HOURS@${hours.coerceIn(1, MAX_INTERVAL_HOURS)}"
        if (startMinutes == null) return base
        val h = (startMinutes / 60).coerceIn(0, 23)
        val m = (startMinutes % 60).coerceIn(0, 59)
        return "$base@${h.toString().padStart(2, '0')}:${m.toString().padStart(2, '0')}"
    }

    /** آیا این الگو از نوع دوره‌ای (هر چند ساعت) است؟ */
    fun isInterval(pattern: String): Boolean = basePattern(pattern) == INTERVAL_HOURS

    /** کدهای نوع هشدار (LeadTime.typeCode) انتخاب‌شده برای این عادت؛ پیش‌فرض سر وقت (۰). */
    fun leadCodes(habit: Habit): List<Int> =
        habit.reminderLeads.split(',')
            .mapNotNull { it.trim().toIntOrNull() }
            .distinct()
            .ifEmpty { listOf(0) }

    fun dateKey(millis: Long): String {
        val (y, m, d) = FaDate.jalali(millis)
        return "${y.toString().padStart(4, '0')}-" +
            "${m.toString().padStart(2, '0')}-" +
            "${d.toString().padStart(2, '0')}"
    }

    fun weekdayIndex(millis: Long): Int {
        val cal = Calendar.getInstance().apply { timeInMillis = millis }
        return cal.get(Calendar.DAY_OF_WEEK) % 7
    }

    /**
     * آیا در این لحظه باید اجرا شود؟
     * برای INTERVAL_HOURS همیشه true است (زمان‌بندی مبتنی‌بر بازه است، نه روز).
     */
    fun isScheduledOn(habit: Habit, millis: Long): Boolean {
        val base = basePattern(habit.pattern)
        return when (base) {
            WEEKLY_DAYS -> habit.weekdaysMask == 0 ||
                ((habit.weekdaysMask shr weekdayIndex(millis)) and 1) == 1
            EVERY_N -> {
                val n = max(habit.everyNDays, 1)
                val origin = if (habit.createdAt > 0) habit.createdAt else millis
                val days = daysBetween(origin, millis)
                days >= 0 && days % n == 0L
            }
            EVEN_DAYS -> FaDate.jalali(millis).third % 2 == 0
            ODD_DAYS -> FaDate.jalali(millis).third % 2 == 1
            INTERVAL_HOURS -> true
            else -> true // DAILY و سایر
        }
    }

    /**
     * نزدیک‌ترین لحظهٔ اجرا بعد از `from`.
     * - برای INTERVAL_HOURS: نزدیک‌ترین نقطهٔ شبکهٔ «origin + k*interval» که > from باشد.
     * - برای بقیه: نزدیک‌ترین روز آینده که در ساعت ثابتِ یادآور و isScheduledOn برقرار باشد.
     */
    fun nextTriggerMillis(habit: Habit, from: Long): Long? {
        val base = basePattern(habit.pattern)

        // ── الگوی دوره‌ای: هر چند ساعت یک‌بار ─────────────────────────────
        if (base == INTERVAL_HOURS) {
            val hours = intervalHours(habit.pattern)
            if (hours <= 0) return null
            val intervalMs = hours * HOUR_MS
            val anchorMin = intervalAnchorMinutes(habit.pattern)
            val origin = if (anchorMin != null) {
                // لنگر روی ساعت مشخص امروز؛ مثلا شروع ۰۹:۰۰ هر ۸ ساعت → ۹، ۱۷، ۱ بامداد
                Calendar.getInstance().apply {
                    timeInMillis = from
                    set(Calendar.HOUR_OF_DAY, anchorMin / 60)
                    set(Calendar.MINUTE, anchorMin % 60)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }.timeInMillis
            } else if (habit.createdAt > 0) {
                habit.createdAt
            } else {
                from
            }
            var next = origin
            if (next <= from) {
                // اگر چند بازه جا مانده باشد، تا نخستین لحظهٔ آینده جلو برو
                // (یادآورهای از‌دست‌رفته را پشت سر هم نمی‌اندازد).
                val steps = (from - origin) / intervalMs + 1
                next = origin + steps * intervalMs
            }
            return next
        }

        // ── الگوهای روزانه با ساعت ثابت ────────────────────────────────────
        val minutes = reminderMinutes(habit.pattern) ?: return null
        val h = minutes / 60
        val m = minutes % 60
        for (i in 0..400) {
            val cal = Calendar.getInstance().apply {
                timeInMillis = from
                add(Calendar.DAY_OF_YEAR, i)
                set(Calendar.HOUR_OF_DAY, h)
                set(Calendar.MINUTE, m)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            val t = cal.timeInMillis
            if (t > from && isScheduledOn(habit, t)) return t
        }
        return null
    }

    fun isDone(habit: Habit, log: HabitLog?): Boolean {
        if (log == null) return false
        if (log.rest) return true
        return if (habit.kind == "COUNT") {
            log.count >= max(habit.targetPerDay, 1)
        } else {
            log.count >= 1
        }
    }

    fun progressText(habit: Habit, log: HabitLog?): String {
        if (habit.kind == "COUNT") {
            val count = log?.count ?: 0
            return "$count/${max(habit.targetPerDay, 1)} ${habit.unit}"
        }
        return ""
    }

    private fun startOfDay(millis: Long): Long =
        Calendar.getInstance().apply {
            timeInMillis = millis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

    private fun daysBetween(from: Long, to: Long): Long =
        (startOfDay(to) - startOfDay(from)) / DAY_MS
}
