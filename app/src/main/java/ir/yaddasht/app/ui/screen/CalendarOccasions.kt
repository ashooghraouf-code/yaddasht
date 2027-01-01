package ir.yaddasht.app.ui.screen

// مناسبت‌های تقویم: تعطیلات رسمی، مناسبت‌های قمری و شمسی.
// تعطیلات رسمی سال‌های ۱۴۰۴ تا ۱۴۰۶ از تقویم رسمی کشور (مرکز تقویم مؤسسه ژئوفیزیک
// دانشگاه تهران) گرفته شده‌اند تا اختلاف یک‌روزهٔ محاسبهٔ قمری روی تعطیلات اثر نگذارد.
// برای سال‌های دیگر، مناسبت‌های قمری با تبدیل قمری دستگاه محاسبه می‌شوند.

enum class CalendarOccasionKind(val faLabel: String) {
    OFFICIAL("تعطیل رسمی"),
    HIJRI("مناسبت قمری"),
    JALALI("مناسبت شمسی")
}

data class CalendarOccasion(
    val title: String,
    val shortTitle: String,
    val isHoliday: Boolean,
    val kind: CalendarOccasionKind,
    val estimated: Boolean = false
) {
    val kindFa: String get() = kind.faLabel
}

object CalendarOccasions {

    private data class OfficialEntry(
        val title: String,
        val shortTitle: String,
        val estimated: Boolean = false
    )

    private data class HijriOcc(
        val title: String,
        val shortTitle: String,
        val isHoliday: Boolean
    )

    // کلید تاریخ شمسی: ماه * ۱۰۰ + روز
    private val OFFICIAL: Map<Int, Map<Int, OfficialEntry>> = mapOf(
        1404 to mapOf(
            101 to OfficialEntry("نوروز، جشن آغاز سال نو", "نوروز"),
            102 to OfficialEntry("عید نوروز · شهادت حضرت امام علی (ع)", "نوروز"),
            103 to OfficialEntry("عید نوروز", "نوروز"),
            104 to OfficialEntry("عید نوروز", "نوروز"),
            111 to OfficialEntry("عید سعید فطر", "عید فطر"),
            112 to OfficialEntry("روز جمهوری اسلامی ایران · تعطیل عید سعید فطر", "جمهوری اسلامی"),
            113 to OfficialEntry("روز طبیعت (سیزده‌بدر)", "سیزده‌بدر"),
            204 to OfficialEntry("شهادت حضرت امام جعفر صادق (ع)", "امام صادق"),
            314 to OfficialEntry("رحلت حضرت امام خمینی (ره)", "رحلت امام خمینی"),
            315 to OfficialEntry("قیام خونین ۱۵ خرداد", "۱۵ خرداد"),
            316 to OfficialEntry("عید سعید قربان", "عید قربان"),
            324 to OfficialEntry("عید سعید غدیر خم", "عید غدیر"),
            414 to OfficialEntry("تاسوعای حسینی", "تاسوعا"),
            415 to OfficialEntry("عاشورای حسینی", "عاشورا"),
            523 to OfficialEntry("اربعین حسینی", "اربعین"),
            531 to OfficialEntry("رحلت حضرت رسول اکرم (ص) و شهادت امام حسن مجتبی (ع)", "رحلت پیامبر"),
            602 to OfficialEntry("شهادت حضرت امام رضا (ع)", "امام رضا"),
            610 to OfficialEntry("شهادت امام حسن عسکری (ع) و آغاز امامت حضرت ولی‌عصر (عج)", "امام عسکری"),
            619 to OfficialEntry("ولادت حضرت رسول اکرم (ص) و ولادت امام جعفر صادق (ع)", "ولادت پیامبر"),
            903 to OfficialEntry("شهادت حضرت فاطمه زهرا (س)", "شهادت حضرت فاطمه"),
            1013 to OfficialEntry("ولادت حضرت امام علی (ع) · روز پدر", "ولادت امام علی"),
            1027 to OfficialEntry("مبعث حضرت رسول اکرم (ص)", "مبعث"),
            1115 to OfficialEntry("ولادت حضرت قائم (عج) · نیمه شعبان", "نیمه شعبان"),
            1122 to OfficialEntry("پیروزی انقلاب اسلامی ایران", "انقلاب اسلامی"),
            1220 to OfficialEntry("شهادت حضرت امام علی (ع)", "شهادت امام علی"),
            1229 to OfficialEntry("روز ملی شدن صنعت نفت ایران", "ملی شدن نفت")
        ),
        1405 to mapOf(
            101 to OfficialEntry("عید سعید فطر · نوروز، جشن آغاز سال نو", "نوروز"),
            102 to OfficialEntry("عید نوروز · تعطیل به مناسبت عید سعید فطر", "نوروز"),
            103 to OfficialEntry("عید نوروز", "نوروز"),
            104 to OfficialEntry("عید نوروز", "نوروز"),
            112 to OfficialEntry("روز جمهوری اسلامی ایران", "جمهوری اسلامی"),
            113 to OfficialEntry("روز طبیعت (سیزده‌بدر)", "سیزده‌بدر"),
            125 to OfficialEntry("شهادت حضرت امام جعفر صادق (ع)", "امام صادق"),
            306 to OfficialEntry("عید سعید قربان", "عید قربان"),
            314 to OfficialEntry("عید سعید غدیر خم · رحلت حضرت امام خمینی (ره)", "رحلت امام خمینی"),
            315 to OfficialEntry("قیام خونین ۱۵ خرداد", "۱۵ خرداد"),
            403 to OfficialEntry("تاسوعای حسینی", "تاسوعا"),
            404 to OfficialEntry("عاشورای حسینی", "عاشورا"),
            513 to OfficialEntry("اربعین حسینی", "اربعین"),
            521 to OfficialEntry("رحلت حضرت رسول اکرم (ص) و شهادت امام حسن مجتبی (ع)", "رحلت پیامبر"),
            522 to OfficialEntry("شهادت حضرت امام رضا (ع)", "امام رضا"),
            530 to OfficialEntry("شهادت امام حسن عسکری (ع) و آغاز امامت حضرت ولی‌عصر (عج)", "امام عسکری"),
            608 to OfficialEntry("ولادت حضرت رسول اکرم (ص) و ولادت امام جعفر صادق (ع)", "ولادت پیامبر"),
            822 to OfficialEntry("شهادت حضرت فاطمه زهرا (س)", "شهادت حضرت فاطمه"),
            1002 to OfficialEntry("ولادت حضرت امام علی (ع) · روز پدر", "ولادت امام علی"),
            1016 to OfficialEntry("مبعث حضرت رسول اکرم (ص)", "مبعث"),
            1104 to OfficialEntry("ولادت حضرت قائم (عج) · نیمه شعبان", "نیمه شعبان"),
            1122 to OfficialEntry("پیروزی انقلاب اسلامی ایران", "انقلاب اسلامی"),
            1209 to OfficialEntry("شهادت حضرت امام علی (ع)", "شهادت امام علی"),
            1219 to OfficialEntry("عید سعید فطر", "عید فطر"),
            1220 to OfficialEntry("تعطیل به مناسبت عید سعید فطر", "عید فطر"),
            1229 to OfficialEntry("روز ملی شدن صنعت نفت ایران", "ملی شدن نفت")
        ),
        1406 to mapOf(
            101 to OfficialEntry("نوروز، جشن آغاز سال نو", "نوروز"),
            102 to OfficialEntry("عید نوروز", "نوروز"),
            103 to OfficialEntry("عید نوروز", "نوروز"),
            104 to OfficialEntry("عید نوروز", "نوروز"),
            112 to OfficialEntry("روز جمهوری اسلامی ایران", "جمهوری اسلامی"),
            113 to OfficialEntry("روز طبیعت (سیزده‌بدر)", "سیزده‌بدر"),
            114 to OfficialEntry("شهادت حضرت امام جعفر صادق (ع)", "امام صادق"),
            227 to OfficialEntry("عید سعید قربان", "عید قربان"),
            304 to OfficialEntry("عید سعید غدیر خم", "عید غدیر"),
            314 to OfficialEntry("رحلت حضرت امام خمینی (ره)", "رحلت امام خمینی"),
            315 to OfficialEntry("قیام خونین ۱۵ خرداد", "۱۵ خرداد"),
            324 to OfficialEntry("تاسوعای حسینی", "تاسوعا"),
            325 to OfficialEntry("عاشورای حسینی", "عاشورا"),
            503 to OfficialEntry("اربعین حسینی", "اربعین"),
            511 to OfficialEntry("رحلت حضرت رسول اکرم (ص) و شهادت امام حسن مجتبی (ع)", "رحلت پیامبر"),
            512 to OfficialEntry("شهادت حضرت امام رضا (ع)", "امام رضا"),
            520 to OfficialEntry("شهادت امام حسن عسکری (ع) و آغاز امامت حضرت ولی‌عصر (عج)", "امام عسکری"),
            529 to OfficialEntry("ولادت حضرت رسول اکرم (ص) و ولادت امام جعفر صادق (ع)", "ولادت پیامبر"),
            811 to OfficialEntry("شهادت حضرت فاطمه زهرا (س)", "شهادت حضرت فاطمه"),
            921 to OfficialEntry("ولادت حضرت امام علی (ع) · روز پدر", "ولادت امام علی"),
            1005 to OfficialEntry("مبعث حضرت رسول اکرم (ص)", "مبعث"),
            1023 to OfficialEntry("ولادت حضرت قائم (عج) · نیمه شعبان", "نیمه شعبان"),
            1122 to OfficialEntry("پیروزی انقلاب اسلامی ایران", "انقلاب اسلامی"),
            1228 to OfficialEntry("شهادت حضرت امام علی (ع)", "شهادت امام علی"),
            1208 to OfficialEntry("عید سعید فطر", "عید فطر", estimated = true),
            1209 to OfficialEntry("تعطیل به مناسبت عید سعید فطر", "عید فطر", estimated = true),
            1229 to OfficialEntry("روز ملی شدن صنعت نفت ایران", "ملی شدن نفت")
        )
    )

    fun isOfficialYear(jy: Int): Boolean = OFFICIAL.containsKey(jy)

    fun officialHoliday(jy: Int, jm: Int, jd: Int): OfficialEntry? =
        OFFICIAL[jy]?.get(jm * 100 + jd)

    // مناسبت‌های ثابت شمسی (کلید: ماه * ۱۰۰ + روز). تعطیلات ثابت هم برای سال‌های غیررسمی نگه داشته شده‌اند.
    private val JALALI_OCCASIONS: Map<Int, CalendarOccasion> = mapOf(
        101 to CalendarOccasion("نوروز، جشن آغاز سال نو", "نوروز", true, CalendarOccasionKind.JALALI),
        102 to CalendarOccasion("عید نوروز", "نوروز", true, CalendarOccasionKind.JALALI),
        103 to CalendarOccasion("عید نوروز", "نوروز", true, CalendarOccasionKind.JALALI),
        104 to CalendarOccasion("عید نوروز", "نوروز", true, CalendarOccasionKind.JALALI),
        112 to CalendarOccasion("روز جمهوری اسلامی ایران", "جمهوری اسلامی", true, CalendarOccasionKind.JALALI),
        113 to CalendarOccasion("روز طبیعت (سیزده‌بدر)", "سیزده‌بدر", true, CalendarOccasionKind.JALALI),
        210 to CalendarOccasion("روز ملی خلیج فارس", "خلیج فارس", false, CalendarOccasionKind.JALALI),
        211 to CalendarOccasion("روز معلم · شهادت آیت‌الله مطهری", "روز معلم", false, CalendarOccasionKind.JALALI),
        225 to CalendarOccasion("روز بزرگداشت حکیم فردوسی", "فردوسی", false, CalendarOccasionKind.JALALI),
        314 to CalendarOccasion("رحلت حضرت امام خمینی (ره)", "رحلت امام خمینی", true, CalendarOccasionKind.JALALI),
        315 to CalendarOccasion("قیام خونین ۱۵ خرداد", "۱۵ خرداد", true, CalendarOccasionKind.JALALI),
        406 to CalendarOccasion("شهادت آیت‌الله بهشتی و شهدای هفتم تیر", "شهدای هفتم تیر", false, CalendarOccasionKind.JALALI),
        601 to CalendarOccasion("روز بزرگداشت ابوعلی سینا · روز پزشک", "روز پزشک", false, CalendarOccasionKind.JALALI),
        813 to CalendarOccasion("روز مبارزه با استکبار جهانی", "۱۳ آبان", false, CalendarOccasionKind.JALALI),
        1019 to CalendarOccasion("قیام خونین مردم قم", "۱۹ دی", false, CalendarOccasionKind.JALALI),
        1122 to CalendarOccasion("پیروزی انقلاب اسلامی ایران", "انقلاب اسلامی", true, CalendarOccasionKind.JALALI),
        1215 to CalendarOccasion("روز درختکاری", "درختکاری", false, CalendarOccasionKind.JALALI),
        1229 to CalendarOccasion("روز ملی شدن صنعت نفت ایران", "ملی شدن نفت", true, CalendarOccasionKind.JALALI)
    )

    // مناسبت‌های قمری (کلید: ماه قمری * ۱۰۰ + روز قمری)
    private val HIJRI_OCCASIONS: Map<Int, HijriOcc> = mapOf(
        101 to HijriOcc("آغاز سال قمری", "سال قمری", false),
        109 to HijriOcc("تاسوعای حسینی", "تاسوعا", true),
        110 to HijriOcc("عاشورای حسینی", "عاشورا", true),
        220 to HijriOcc("اربعین حسینی", "اربعین", true),
        228 to HijriOcc("رحلت حضرت رسول اکرم (ص) و شهادت امام حسن مجتبی (ع)", "رحلت پیامبر", true),
        230 to HijriOcc("شهادت حضرت امام رضا (ع)", "امام رضا", true),
        308 to HijriOcc("شهادت امام حسن عسکری (ع) و آغاز امامت حضرت ولی‌عصر (عج)", "امام عسکری", true),
        317 to HijriOcc("ولادت حضرت رسول اکرم (ص) و ولادت امام جعفر صادق (ع)", "ولادت پیامبر", true),
        408 to HijriOcc("میلاد امام حسن عسکری (ع)", "امام حسن عسکری", false),
        510 to HijriOcc("شهادت حضرت فاطمه زهرا (س) · روایت اول", "شهادت حضرت فاطمه", false),
        603 to HijriOcc("شهادت حضرت فاطمه زهرا (س)", "شهادت حضرت فاطمه", true),
        620 to HijriOcc("ولادت حضرت فاطمه زهرا (س)", "ولادت حضرت فاطمه", false),
        701 to HijriOcc("میلاد امام محمد باقر (ع)", "امام باقر", false),
        713 to HijriOcc("ولادت حضرت امام علی (ع)", "ولادت امام علی", true),
        715 to HijriOcc("وفات حضرت زینب (س)", "حضرت زینب", false),
        727 to HijriOcc("مبعث حضرت رسول اکرم (ص)", "مبعث", true),
        803 to HijriOcc("میلاد امام حسین (ع)", "امام حسین", false),
        804 to HijriOcc("میلاد حضرت ابوالفضل العباس (ع)", "ابوالفضل", false),
        811 to HijriOcc("میلاد امام سجاد (ع)", "امام سجاد", false),
        815 to HijriOcc("ولادت حضرت قائم (عج) · نیمه شعبان", "نیمه شعبان", true),
        915 to HijriOcc("میلاد امام حسن مجتبی (ع)", "امام حسن مجتبی", false),
        921 to HijriOcc("شهادت حضرت امام علی (ع)", "شهادت امام علی", true),
        1001 to HijriOcc("عید سعید فطر", "عید فطر", true),
        1002 to HijriOcc("تعطیل به مناسبت عید سعید فطر", "عید فطر", true),
        1025 to HijriOcc("شهادت حضرت امام جعفر صادق (ع)", "امام صادق", true),
        1101 to HijriOcc("میلاد حضرت فاطمه معصومه (س)", "حضرت معصومه", false),
        1111 to HijriOcc("میلاد حضرت امام رضا (ع)", "امام رضا", false),
        1130 to HijriOcc("شهادت امام محمد تقی (ع)", "امام محمد تقی", false),
        1201 to HijriOcc("سالگرد ازدواج امام علی (ع) و حضرت فاطمه (س)", "ازدواج امام علی", false),
        1209 to HijriOcc("روز عرفه", "عرفه", false),
        1210 to HijriOcc("عید سعید قربان", "عید قربان", true),
        1215 to HijriOcc("میلاد امام هادی (ع)", "امام هادی", false),
        1218 to HijriOcc("عید سعید غدیر خم", "عید غدیر", true)
    )

    // مناسبت‌های قمری‌ای که تعطیل رسمی‌اند؛ در سال‌های رسمی از جدول رسمی خوانده می‌شوند و اینجا تکرار نمی‌شوند.
    private val OFFICIAL_HIJRI_KEYS: Set<Int> = setOf(
        109, 110, 220, 228, 230, 308, 317, 603, 713, 727, 815, 921, 1001, 1002, 1025, 1210, 1218
    )

    fun forDay(
        jy: Int,
        jm: Int,
        jd: Int,
        hm: Int,
        hd: Int,
        isLastDayOfSafar: Boolean
    ): List<CalendarOccasion> {
        val out = mutableListOf<CalendarOccasion>()
        val officialYear = isOfficialYear(jy)

        val off = officialHoliday(jy, jm, jd)
        if (off != null) {
            out.add(
                CalendarOccasion(
                    off.title, off.shortTitle, true,
                    CalendarOccasionKind.OFFICIAL, off.estimated
                )
            )
        }

        val jal = JALALI_OCCASIONS[jm * 100 + jd]
        if (jal != null && out.none { it.shortTitle == jal.shortTitle }) {
            out.add(jal)
        }

        val hijriKey = hm * 100 + hd
        val hij = HIJRI_OCCASIONS[hijriKey]
        if (hij != null) {
            val suppressed = officialYear && hijriKey in OFFICIAL_HIJRI_KEYS
            if (!suppressed && out.none { it.shortTitle == hij.shortTitle }) {
                out.add(
                    CalendarOccasion(
                        hij.title, hij.shortTitle, hij.isHoliday,
                        CalendarOccasionKind.HIJRI
                    )
                )
            }
        }

        if (!officialYear && hm == 2 && isLastDayOfSafar) {
            val title = "شهادت حضرت امام رضا (ع) · آخرین روز صفر"
            if (out.none { it.shortTitle == "امام رضا" }) {
                out.add(
                    CalendarOccasion(
                        title, "امام رضا", true,
                        CalendarOccasionKind.HIJRI
                    )
                )
            }
        }

        return out
    }
}
