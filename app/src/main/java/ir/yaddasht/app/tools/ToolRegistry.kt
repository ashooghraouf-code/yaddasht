package ir.yaddasht.app.tools

import androidx.compose.ui.graphics.Color

internal enum class Cat(val fa: String) {
    CALC("محاسبه"), CONVERT("تبدیل"), TEXT("متن و داده"), IMAGE("تصویر"), SENSOR("سنسورها"),
    PDF("PDF و سند"), TIME("زمان"), SECURITY("امنیت"), SYSTEM("سیستم"), ISLAMIC("ایرانی و اسلامی"), LIFE("زندگی")
}

internal data class Tool(val id: String, val title: String, val subtitle: String, val emoji: String, val cat: Cat, val accent: Color)

internal val ALL_TOOLS = listOf(
    Tool("calc", "ماشین‌حساب علمی", "مثلثات، لگاریتم، توان، رادیکال", "🧮", Cat.CALC, Tb.gold),
    Tool("percent", "درصد، تخفیف و مالیات", "درصد، تخفیف، سود، مالیات", "💯", Cat.CALC, Tb.teal),
    Tool("loan", "وام و اقساط", "قسط ماهانه و سود کل", "🏦", Cat.CALC, Tb.green),
    Tool("salary", "حقوق و اضافه‌کاری", "بیمه، مالیات، مالیات معکوس", "💼", Cat.CALC, Tb.gold),
    Tool("health", "سلامت و تناسب", "BMI، BMR، کالری، وزن ایده‌آل", "❤️", Cat.CALC, Tb.red),
    Tool("age", "سن و فاصلهٔ تاریخ", "سن دقیق شمسی و میلادی", "🎂", Cat.CALC, Tb.teal),
    Tool("algebra", "جبر و هندسه", "درجه دو، فیثاغورس، ب.م.م، ک.م.م", "📐", Cat.CALC, Tb.green),
    Tool("split", "تقسیم صورت‌حساب", "با انعام و نفرات", "🍽️", Cat.CALC, Tb.green),
    Tool("unit", "تبدیل واحد", "طول، وزن، حجم، دما، داده، آشپزی…", "📏", Cat.CONVERT, Tb.teal),
    Tool("bases", "مبنای اعداد", "۲، ۸، ۱۰ و ۱۶", "🔢", Cat.CONVERT, Tb.gold),
    Tool("dateconv", "تبدیل تاریخ", "شمسی ↔ میلادی ↔ قمری", "📆", Cat.CONVERT, Tb.gold),
    Tool("words", "عدد به حروف", "خواندن عدد به فارسی", "🔤", Cat.CONVERT, Tb.teal),
    Tool("text", "متن و داده", "شمارش، پاک‌سازی، نرمال‌سازی فارسی", "📝", Cat.TEXT, Tb.teal),
    Tool("encode", "کدگذاری متن", "Base64، URL، HTML", "🧬", Cat.TEXT, Tb.gold),
    Tool("json", "ابزار JSON", "قالب‌بندی، فشرده‌سازی، اعتبارسنجی", "📦", Cat.TEXT, Tb.green),
    Tool("regex", "تست Regex", "تست الگوهای منظم", "🧩", Cat.TEXT, Tb.teal),
    Tool("hash", "هش متن", "MD5، SHA-1، SHA-256، SHA-512", "🔑", Cat.TEXT, Tb.gold),
    Tool("diff", "مقایسهٔ متن", "نمایش تفاوت خطی", "🆚", Cat.TEXT, Tb.red),
    Tool("devgen", "UUID و رشتهٔ تصادفی", "برای توسعه‌دهندگان", "🎲", Cat.TEXT, Tb.green),
    Tool("level", "تراز دیجیتال", "حباب دو محوره با شتاب‌سنج", "📐", Cat.SENSOR, Tb.gold),
    Tool("lux", "نورسنج", "اندازه‌گیری نور محیط", "☀️", Cat.SENSOR, Tb.gold),
    Tool("barometer", "فشارسنج و ارتفاع‌سنج", "فشار هوا و ارتفاع", "⛰️", Cat.SENSOR, Tb.teal),
    Tool("rawsensors", "سنسورهای خام", "شتاب، ژیرو، مغناطیس", "🎛️", Cat.SENSOR, Tb.teal),
    Tool("seismo", "لرزش‌سنج", "ثبت ارتعاشات", "📳", Cat.SENSOR, Tb.red),
    Tool("decibel", "صداسنج", "سطح صدا با dBFS", "🔊", Cat.SENSOR, Tb.teal),
    Tool("ruler", "خط‌کش صفحه", "کالیبره با DPI دستگاه", "📏", Cat.SENSOR, Tb.green),
    Tool("gpsmeter", "فاصله‌سنج و سرعت‌سنج", "بر اساس GPS", "🛰️", Cat.SENSOR, Tb.green),
    Tool("steps", "گام‌شمار", "شمارندهٔ گام‌ها", "👣", Cat.SENSOR, Tb.gold),
    Tool("deadpixel", "تست پیکسل مرده", "رنگ‌های تمام‌صفحه", "🖥️", Cat.SENSOR, Tb.muted),
    Tool("sensortest", "تست سنسورها", "فهرست سنسورهای دستگاه", "🧪", Cat.SENSOR, Tb.teal),
    Tool("img2pdf", "تصویر به PDF", "چند تصویر در یک فایل PDF", "🖼️", Cat.PDF, Tb.gold),
    Tool("pdf2img", "PDF به تصویر", "تبدیل هر صفحه به PNG", "📄", Cat.PDF, Tb.teal),
    Tool("pdfinfo", "اطلاعات PDF", "تعداد صفحات، اندازه و حجم", "📊", Cat.PDF, Tb.green),
    Tool("pdfmerge", "ادغام PDF", "چند PDF در یک فایل", "🧷", Cat.PDF, Tb.gold),
    Tool("stopwatch", "کرنومتر", "با ثبت Lap", "⏱️", Cat.TIME, Tb.gold),
    Tool("timer", "تایمر", "شمارش معکوس", "⏳", Cat.TIME, Tb.teal),
    Tool("pomodoro", "پومودورو", "۲۵/۵/۱۵ با اعلان", "🍅", Cat.TIME, Tb.red),
    Tool("worldclock", "ساعت جهانی", "مناطق زمانی", "🌍", Cat.TIME, Tb.green),
    Tool("passgen", "رمز عبور", "مولد و سنجش قدرت", "🔐", Cat.SECURITY, Tb.gold),
    Tool("aes", "رمزنگاری AES-256", "رمزنگاری متن محلی", "🛡️", Cat.SECURITY, Tb.teal),
    Tool("device", "اطلاعات دستگاه", "باتری، حافظه، پردازنده", "📱", Cat.SYSTEM, Tb.teal),
    Tool("qibla", "قبله‌نما", "جهت کعبه با قطب‌نما", "🕋", Cat.ISLAMIC, Tb.green),
    Tool("prayertimes", "اوقات شرعی", "اذان صبح، ظهر، مغرب و نیمه‌شب", "🕌", Cat.ISLAMIC, Tb.teal),
    Tool("occasions", "مناسبت‌ها", "مناسبت‌های ایرانی و اسلامی", "🗓️", Cat.ISLAMIC, Tb.gold),
    Tool("khums", "خمس و زکات", "خمس، فطریه، زکات", "💰", Cat.ISLAMIC, Tb.green),
    Tool("tasbih", "تسبیح دیجیتال", "شمارنده با لرزش", "📿", Cat.ISLAMIC, Tb.gold),
    Tool("water", "شمارگر آب", "هدف روزانهٔ نوشیدن", "💧", Cat.LIFE, Tb.teal),
    Tool("habit", "عادت روزانه", "زنجیرهٔ انجام کار", "✅", Cat.LIFE, Tb.green)
)
