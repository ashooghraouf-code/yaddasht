package ir.yaddasht.app.tools

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import ir.yaddasht.app.util.FaDate
import kotlinx.coroutines.delay
import java.util.Calendar
import java.util.TimeZone

// ---------- محاسبهٔ اوقات شرعی (روش نجومی تقریبی) ----------
internal data class PrayerTimes(
    val fajr: Double, val sunrise: Double, val dhuhr: Double,
    val sunset: Double, val maghrib: Double, val midnight: Double
)

private fun julianDay0(y: Int, m: Int, d: Int): Double {
    var yy = y
    var mm = m
    if (mm <= 2) { yy -= 1; mm += 12 }
    val a = yy / 100
    val b = 2 - a + a / 4
    return Math.floor(365.25 * (yy + 4716)) + Math.floor(30.6001 * (mm + 1)) + d + b - 1524.5
}

private fun fixAngle(a: Double): Double = a - 360.0 * Math.floor(a / 360.0)

private fun sunDeclAndEqT(jd: Double): Pair<Double, Double> {
    val dt = jd - 2451545.0
    val g = fixAngle(357.529 + 0.98560028 * dt)
    val q = fixAngle(280.459 + 0.98564736 * dt)
    val l = fixAngle(q + 1.915 * Math.sin(Math.toRadians(g)) + 0.020 * Math.sin(Math.toRadians(2 * g)))
    val e = 23.439 - 0.00000036 * dt
    val ra = Math.toDegrees(
        Math.atan2(Math.cos(Math.toRadians(e)) * Math.sin(Math.toRadians(l)), Math.cos(Math.toRadians(l)))
    ) / 15.0
    val raFix = ra - 24.0 * Math.floor(ra / 24.0)
    var eqt = q / 15.0 - raFix
    if (eqt < -12) eqt += 24 else if (eqt > 12) eqt -= 24
    val decl = Math.asin(Math.sin(Math.toRadians(e)) * Math.sin(Math.toRadians(l)))
    return decl to eqt
}

internal fun calcPrayerTimes(y: Int, m: Int, d: Int, lat: Double, lng: Double, tz: Double): PrayerTimes {
    val jd = julianDay0(y, m, d)
    val (decl, eqt) = sunDeclAndEqT(jd)
    val dhuhr = 12.0 + tz - lng / 15.0 - eqt
    fun ha(alt: Double): Double {
        val cosH = (Math.sin(Math.toRadians(alt)) - Math.sin(decl) * Math.sin(Math.toRadians(lat))) /
            (Math.cos(decl) * Math.cos(Math.toRadians(lat)))
        return Math.toDegrees(Math.acos(cosH.coerceIn(-1.0, 1.0))) / 15.0
    }
    val fajr = dhuhr - ha(-17.7)
    val sunrise = dhuhr - ha(-0.833)
    val sunset = dhuhr + ha(-0.833)
    val maghrib = dhuhr + ha(-4.5)
    var midnight = (sunset + (fajr + 24.0)) / 2.0
    if (midnight >= 24.0) midnight -= 24.0
    if (midnight < 0.0) midnight += 24.0
    return PrayerTimes(fajr, sunrise, dhuhr, sunset, maghrib, midnight)
}

internal fun hmFa(h: Double): String {
    if (h.isNaN() || h.isInfinite()) return "—"
    var total = Math.round(h * 60.0).toInt()
    total = ((total % 1440) + 1440) % 1440
    return faDigits(String.format("%02d:%02d", total / 60, total % 60))
}

private data class FaCity(val name: String, val lat: Double, val lng: Double)

private val IR_CITIES = listOf(
    FaCity("تهران", 35.6892, 51.3890),
    FaCity("مشهد", 36.2970, 59.6060),
    FaCity("اصفهان", 32.6539, 51.6660),
    FaCity("شیراز", 29.5918, 52.5837),
    FaCity("تبریز", 38.0800, 46.2919),
    FaCity("کرج", 35.8355, 50.9915),
    FaCity("اهواز", 31.3183, 48.6706),
    FaCity("قم", 34.6401, 50.8764),
    FaCity("کرمانشاه", 34.3142, 47.0650),
    FaCity("رشت", 37.2808, 49.5832),
    FaCity("ارومیه", 37.5527, 45.0761),
    FaCity("یزد", 31.8974, 54.3569),
    FaCity("کرمان", 30.2839, 57.0834),
    FaCity("زاهدان", 29.4963, 60.8629),
    FaCity("ساری", 36.5633, 53.0601),
    FaCity("بندرعباس", 27.1865, 56.2808),
    FaCity("همدان", 34.7992, 48.5146),
    FaCity("گرگان", 36.8427, 54.4439),
    FaCity("سنندج", 35.3219, 46.9862),
    FaCity("خرم‌آباد", 33.4878, 48.3558)
)

// ================= اوقات شرعی =================
@Composable
internal fun PrayerTimesTool() {
    val context = LocalContext.current
    var cityName by remember { mutableStateOf(IR_CITIES.first().name) }
    var gps by remember { mutableStateOf<Pair<Double, Double>?>(null) }
    var gpsTry by remember { mutableIntStateOf(0) }
    var granted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        )
    }
    val perm = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted = it }
    LaunchedEffect(granted, gpsTry) {
        if (!granted) return@LaunchedEffect
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return@LaunchedEffect
        repeat(12) {
            try {
                val loc = lm.getLastKnownLocation(LocationManager.GPS_PROVIDER)
                    ?: lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
                if (loc != null) { gps = loc.latitude to loc.longitude; return@LaunchedEffect }
            } catch (_: Exception) { }
            delay(700)
        }
    }
    var tick by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) { delay(15000); tick++ }
    }
    val nowMillis = remember(tick) { System.currentTimeMillis() }
    val cal = remember(tick) { Calendar.getInstance() }
    val y = cal.get(Calendar.YEAR)
    val mo = cal.get(Calendar.MONTH) + 1
    val day = cal.get(Calendar.DAY_OF_MONTH)
    val jToday = FaDate.jalali(nowMillis)
    val city = IR_CITIES.first { it.name == cityName }
    val lat = gps?.first ?: city.lat
    val lng = gps?.second ?: city.lng
    val tz = TimeZone.getDefault().getOffset(nowMillis) / 3600000.0
    val pt = calcPrayerTimes(y, mo, day, lat, lng, tz)
    val nowH = cal.get(Calendar.HOUR_OF_DAY) + cal.get(Calendar.MINUTE) / 60.0 + cal.get(Calendar.SECOND) / 3600.0
    val items = listOf(
        "اذان صبح" to pt.fajr,
        "طلوع آفتاب" to pt.sunrise,
        "اذان ظهر" to pt.dhuhr,
        "غروب آفتاب" to pt.sunset,
        "اذان مغرب" to pt.maghrib,
        "نیمه‌شب شرعی" to pt.midnight
    )
    val next = items.firstOrNull { it.second > nowH } ?: items.first()
    val nextName = next.first
    var minsLeft = Math.round((next.second - nowH) * 60.0).toInt()
    if (minsLeft < 0) minsLeft += 1440
    val valid = pt.fajr.isFinite() && pt.maghrib.isFinite()

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Picker("شهر", cityName, IR_CITIES.map { it.name }, Modifier.fillMaxWidth()) {
            cityName = it; gps = null
        }
        Spacer(Modifier.height(8.dp))
        OutlinedButtonRow(
            if (gps != null) "موقعیت فعلی (GPS)" else "موقعیت من (GPS)",
            if (gps != null) faDigits(String.format("%.4f", gps!!.first)) + " , " + faDigits(String.format("%.4f", gps!!.second))
            else if (granted) "لمس کنید" else "نیاز به مجوز موقعیت"
        ) {
            if (granted) gpsTry++ else perm.launch(Manifest.permission.ACCESS_FINE_LOCATION)
        }
        Spacer(Modifier.height(12.dp))
        ResultBox(
            "امروز",
            "${weekdayFa(y, mo, day)} · ${jToday.third.faNum()} ${FaDate.monthName(jToday.second)} ${jToday.first.faNum()}",
            Tb.muted
        )
        Spacer(Modifier.height(10.dp))
        if (!valid) {
            ResultBox("وضعیت", "محاسبه برای این موقعیت ممکن نیست", Tb.red)
        } else {
            items.forEach { (name, t) ->
                val isNext = name == nextName
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 3.dp).clip(RoundedCornerShape(12.dp))
                        .background(if (isNext) Tb.card else Tb.surface)
                        .border(1.dp, if (isNext) Tb.gold else Tb.border, RoundedCornerShape(12.dp))
                        .padding(horizontal = 14.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(name, color = Tb.text, fontSize = 14.sp)
                    Spacer(Modifier.weight(1f))
                    Text(hmFa(t), color = if (isNext) Tb.gold else Tb.text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
            }
            Spacer(Modifier.height(10.dp))
            val hLeft = minsLeft / 60
            val mLeft = minsLeft % 60
            ResultBox("تا $nextName", "${hLeft.faNum()} ساعت و ${mLeft.faNum()} دقیقه", Tb.teal)
        }
        Spacer(Modifier.height(8.dp))
        Text(
            "محاسبه با روش نجومی تقریبی است (فجر ۱۷٫۷ درجه، مغرب ۴٫۵ درجه). ممکن است با تقویم رسمی چند دقیقه اختلاف داشته باشد.",
            color = Tb.muted, fontSize = 11.sp
        )
    }
}

// ================= مناسبت‌های ایرانی و اسلامی =================
private data class Occ(val jm: Int, val jd: Int, val hm: Int, val hd: Int, val name: String)

private val OCCASIONS: List<Occ> = listOf(
    Occ(1, 1, 0, 0, "نوروز، آغاز سال نو"),
    Occ(1, 2, 0, 0, "عید نوروز"),
    Occ(1, 3, 0, 0, "عید نوروز"),
    Occ(1, 4, 0, 0, "عید نوروز"),
    Occ(1, 12, 0, 0, "روز جمهوری اسلامی"),
    Occ(1, 13, 0, 0, "روز طبیعت (سیزده‌بدر)"),
    Occ(2, 10, 0, 0, "روز ملی خلیج فارس"),
    Occ(3, 14, 0, 0, "رحلت امام خمینی"),
    Occ(3, 15, 0, 0, "قیام ۱۵ خرداد"),
    Occ(11, 22, 0, 0, "پیروزی انقلاب اسلامی"),
    Occ(12, 29, 0, 0, "روز ملی شدن صنعت نفت"),
    Occ(0, 0, 1, 1, "آغاز سال قمری (محرم)"),
    Occ(0, 0, 1, 9, "تاسوعای حسینی"),
    Occ(0, 0, 1, 10, "عاشورای حسینی"),
    Occ(0, 0, 2, 20, "اربعین"),
    Occ(0, 0, 2, 28, "رحلت پیامبر (ص) و شهادت امام حسن (ع)"),
    Occ(0, 0, 2, 30, "شهادت امام رضا (ع)"),
    Occ(0, 0, 3, 8, "شهادت امام حسن عسکری (ع)"),
    Occ(0, 0, 3, 17, "میلاد پیامبر (ص) و امام صادق (ع)"),
    Occ(0, 0, 4, 8, "میلاد امام حسن عسکری (ع)"),
    Occ(0, 0, 5, 10, "شهادت حضرت فاطمه (س)"),
    Occ(0, 0, 6, 3, "شهادت حضرت فاطمه (س)"),
    Occ(0, 0, 6, 20, "میلاد حضرت فاطمه (س)"),
    Occ(0, 0, 7, 1, "میلاد امام محمد باقر (ع)"),
    Occ(0, 0, 7, 13, "میلاد امام علی (ع)"),
    Occ(0, 0, 7, 15, "وفات حضرت زینب (س)"),
    Occ(0, 0, 7, 27, "مبعث پیامبر (ص)"),
    Occ(0, 0, 8, 3, "میلاد امام حسین (ع)"),
    Occ(0, 0, 8, 4, "میلاد حضرت ابوالفضل (ع)"),
    Occ(0, 0, 8, 11, "میلاد امام سجاد (ع)"),
    Occ(0, 0, 8, 15, "نیمه شعبان، میلاد امام زمان (عج)"),
    Occ(0, 0, 9, 15, "میلاد امام حسن مجتبی (ع)"),
    Occ(0, 0, 9, 21, "شهادت امام علی (ع)"),
    Occ(0, 0, 10, 1, "عید فطر"),
    Occ(0, 0, 10, 25, "شهادت امام جعفر صادق (ع)"),
    Occ(0, 0, 11, 1, "میلاد حضرت معصومه (س)"),
    Occ(0, 0, 11, 30, "شهادت امام محمد تقی (ع)"),
    Occ(0, 0, 12, 1, "سالگرد ازدواج امام علی (ع) و حضرت فاطمه (س)"),
    Occ(0, 0, 12, 9, "روز عرفه"),
    Occ(0, 0, 12, 10, "عید قربان"),
    Occ(0, 0, 12, 15, "میلاد امام هادی (ع)"),
    Occ(0, 0, 12, 18, "عید غدیر خم")
)

private val HIJRI_MONTH_NAMES = listOf(
    "محرم", "صفر", "ربیع‌الاول", "ربیع‌الثانی", "جمادی‌الاول", "جمادی‌الثانی",
    "رجب", "شعبان", "رمضان", "شوال", "ذی‌القعده", "ذی‌الحجه"
)

@Composable
internal fun OccasionsTool() {
    val now = remember { System.currentTimeMillis() }
    val cal = remember { Calendar.getInstance() }
    val jToday = FaDate.jalali(now)
    val hToday = hijriFromGregorian(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1, cal.get(Calendar.DAY_OF_MONTH))
    val upcoming = remember(now) {
        val list = mutableListOf<Triple<Int, String, String>>()
        for (i in 0..45) {
            val c = Calendar.getInstance()
            c.timeInMillis = now
            c.add(Calendar.DAY_OF_MONTH, i)
            val jj = FaDate.jalali(c.timeInMillis)
            val hh = hijriFromGregorian(c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1, c.get(Calendar.DAY_OF_MONTH))
            OCCASIONS.forEach { o ->
                if (o.jm > 0 && jj.second == o.jm && jj.third == o.jd) {
                    list.add(Triple(i, o.name, "شمسی: ${jj.third.faNum()} ${FaDate.monthName(jj.second)}"))
                }
                if (o.hm > 0 && hh.second == o.hm && hh.third == o.hd) {
                    val mn = if (hh.second in 1..12) HIJRI_MONTH_NAMES[hh.second - 1] else ""
                    list.add(Triple(i, o.name, "قمری: ${hh.third.faNum()} $mn"))
                }
            }
            if (list.size >= 25) break
        }
        list.take(25)
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        ResultBox(
            "امروز (شمسی)",
            "${weekdayFa(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1, cal.get(Calendar.DAY_OF_MONTH))} · ${jToday.third.faNum()} ${FaDate.monthName(jToday.second)} ${jToday.first.faNum()}",
            Tb.gold
        )
        Spacer(Modifier.height(8.dp))
        ResultBox(
            "امروز (قمری)",
            faDigits("${hToday.third}/${hToday.second}/${hToday.first}") + " · " + (if (hToday.second in 1..12) HIJRI_MONTH_NAMES[hToday.second - 1] else ""),
            Tb.teal
        )
        Spacer(Modifier.height(12.dp))
        Text("مناسبت‌های پیش رو", color = Tb.muted, fontSize = 12.sp)
        Spacer(Modifier.height(6.dp))
        if (upcoming.isEmpty()) {
            ResultBox("نتیجه", "در ۴۵ روز آینده مناسبتی در فهرست نیست", Tb.muted)
        }
        upcoming.forEach { (days, title, dateText) ->
            Column(
                Modifier.fillMaxWidth().padding(vertical = 3.dp).clip(RoundedCornerShape(12.dp))
                    .background(Tb.surface).border(1.dp, Tb.border, RoundedCornerShape(12.dp)).padding(12.dp)
            ) {
                Text(title, color = Tb.text, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(2.dp))
                Text(
                    "$dateText · " + if (days == 0) "امروز" else "${days.faNum()} روز دیگر",
                    color = if (days == 0) Tb.gold else Tb.muted, fontSize = 11.sp
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            "تاریخ قمری با تقویم محلی دستگاه حساب می‌شود و ممکن است یک روز با تقویم رسمی اختلاف داشته باشد.",
            color = Tb.muted, fontSize = 11.sp
        )
    }
}

// ================= خمس و زکات =================
@Composable
internal fun KhumsTool() {
    var mode by remember { mutableIntStateOf(0) }
    val modes = listOf("خمس", "فطریه", "زکات")
    var income by remember { mutableStateOf("") }
    var expenses by remember { mutableStateOf("") }
    var perPerson by remember { mutableStateOf("") }
    var people by remember { mutableStateOf("1") }
    var zakatAmount by remember { mutableStateOf("") }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            modes.forEachIndexed { i, m -> SegBtn(m, mode == i) { mode = i } }
        }
        Spacer(Modifier.height(14.dp))
        when (mode) {
            0 -> {
                val surplus = ((income.toNum() ?: 0.0) - (expenses.toNum() ?: 0.0)).coerceAtLeast(0.0)
                ResultBox("خمس", money(surplus * 0.2), Tb.gold)
                Spacer(Modifier.height(8.dp))
                ResultBox("سهم امام / سهم سادات", money(surplus * 0.1) + " / " + money(surplus * 0.1), Tb.teal)
                Spacer(Modifier.height(10.dp))
                NumField("درآمد سالانه (تومان)", income) { income = it }
                Spacer(Modifier.height(8.dp))
                NumField("هزینه‌های معیشتی سال (تومان)", expenses) { expenses = it }
                Spacer(Modifier.height(8.dp))
                Text("خمس = ۲۰٪ از مازاد درآمد سالانه پس از کسر مخارج معیشتی.", color = Tb.muted, fontSize = 11.sp)
            }
            1 -> {
                val total = (perPerson.toNum() ?: 0.0) * (people.toNum() ?: 0.0)
                ResultBox("مجموع فطریه", money(total), Tb.gold)
                Spacer(Modifier.height(10.dp))
                NumField("فطریهٔ هر نفر (تومان)", perPerson) { perPerson = it }
                Spacer(Modifier.height(8.dp))
                NumField("تعداد نفرات", people) { people = it }
                Spacer(Modifier.height(8.dp))
                Text("مبلغ فطریه هر سال را از مرجع خود یا دفاتر مربوط بپرسید.", color = Tb.muted, fontSize = 11.sp)
            }
            else -> {
                ResultBox("زکات (۲٫۵٪)", money((zakatAmount.toNum() ?: 0.0) * 0.025), Tb.gold)
                Spacer(Modifier.height(10.dp))
                NumField("مبلغ نقدی / ارزش طلا و نقره (تومان)", zakatAmount) { zakatAmount = it }
                Spacer(Modifier.height(8.dp))
                Text("زکات نقدینگی، طلا و نقره = ۲٫۵٪ از مبلغ.", color = Tb.muted, fontSize = 11.sp)
            }
        }
        Spacer(Modifier.height(10.dp))
        Text("این ابزار فقط محاسبهٔ ساده است؛ برای احکام دقیق به رسالهٔ مرجع خود رجوع کنید.", color = Tb.muted, fontSize = 11.sp)
    }
}
