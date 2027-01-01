package ir.yaddasht.app.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "habits")
data class Habit(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,

    val title: String,
    val emoji: String = "✅",
    val colorIndex: Int = 0,

    // BINARY = انجام شد / نشد
    // COUNT  = شمارشی، مثلا ۸ لیوان آب یا ۲۵ دقیقه مطالعه
    val kind: String = "BINARY",

    val targetPerDay: Int = 1,
    val unit: String = "بار",

    // DAILY | WEEKLY_DAYS | EVERY_N
    // اختیاری: @HH:mm برای یادآور ساعتی
    // مثال: DAILY@21:30
    val pattern: String = "DAILY",

    // برای WEEKLY_DAYS
    // بیت ۰ = شنبه، بیت ۱ = یکشنبه، ... بیت ۶ = جمعه
    val weekdaysMask: Int = 0,

    // برای EVERY_N
    val everyNDays: Int = 1,

    // کدهای LeadTime انتخاب‌شده برای هشدارهای زنگ‌دار، جدا با کاما. پیش‌فرض "0" = سر وقت.
    val reminderLeads: String = "0",

    val cueText: String = "",
    val rewardText: String = "",

    val archived: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)
