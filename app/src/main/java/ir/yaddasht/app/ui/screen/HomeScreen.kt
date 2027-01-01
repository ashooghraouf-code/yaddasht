package ir.yaddasht.app.ui.screen

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Color as AndroidColor
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import ir.yaddasht.app.R
import ir.yaddasht.app.data.Note
import ir.yaddasht.app.data.NoteDao
import ir.yaddasht.app.data.Priority
import ir.yaddasht.app.data.Task
import ir.yaddasht.app.data.TaskDao
import ir.yaddasht.app.reminder.LeadTime
import ir.yaddasht.app.reminder.ReminderScheduler
import ir.yaddasht.app.ui.theme.Brick
import ir.yaddasht.app.ui.theme.DeepGreen
import ir.yaddasht.app.ui.theme.DeepGreenSoft
import ir.yaddasht.app.ui.theme.Ink
import ir.yaddasht.app.ui.theme.LalezarFont
import ir.yaddasht.app.ui.theme.LineGreen
import ir.yaddasht.app.ui.theme.MutedGreenText
import ir.yaddasht.app.ui.theme.PaperWhite
import ir.yaddasht.app.ui.theme.Saffron
import ir.yaddasht.app.ui.theme.VazirFont
import ir.yaddasht.app.ui.theme.ThemeBackground
import ir.yaddasht.app.ui.theme.ThemeKit
import ir.yaddasht.app.util.Checklist
import ir.yaddasht.app.util.FaDate
import ir.yaddasht.app.util.FullBackup
import ir.yaddasht.app.util.NoteLock
import ir.yaddasht.app.util.fa
import ir.yaddasht.app.util.faDigits
import ir.yaddasht.app.util.relativeTimeFa
import ir.yaddasht.app.util.shareBackupFile
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Calendar
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

private val HOLIDAY_RED = Color(0xFFE5484D)
private val WEEK_FA = listOf("ش", "ی", "د", "س", "چ", "پ", "ج")
private const val DAY_MS = 86_400_000L

private const val HOME_THEME_PREFS = "home_theme_prefs"
private const val HOME_THEME_KEY = "home_theme_config"
private const val HOME_DEFAULT_PRIMARY = 0xFF0F3D2E.toInt()

private enum class HomeThemeKind {
    Solid,
    Gradient,
    Pattern
}

private enum class HomePatternKind {
    None,
    Dots,
    Lines,
    Grid,
    Diagonal,
    Linen,
    Waves,
    Stars,
    Bokeh,
    Diamonds
}

private data class HomeThemeConfig(
    val kind: HomeThemeKind = HomeThemeKind.Solid,
    val primary: Int = HOME_DEFAULT_PRIMARY,
    val secondary: Int? = null,
    val pattern: HomePatternKind = HomePatternKind.None,
    val textureAlpha: Float = 0.10f,
    val dim: Float = 0f
)

private data class HomeSwatch(
    val name: String,
    val emoji: String,
    val color: Int
)

private data class HomeGradient(
    val name: String,
    val emoji: String,
    val from: Int,
    val to: Int
)

private val HomeSolidPresets = listOf(
    HomeSwatch("کاغذ کرم", "📜", 0xFFFFF8E1.toInt()),
    HomeSwatch("سپیا", "🧻", 0xFFF4ECD8.toInt()),
    HomeSwatch("چای نبات", "🍵", 0xFFE8DCC4.toInt()),
    HomeSwatch("ابریشم", "🤍", 0xFFFFFBF0.toInt()),
    HomeSwatch("کاغذ پوستی", "📃", 0xFFEFE6D3.toInt()),
    HomeSwatch("مومیایی", "🏺", 0xFFE0D3B8.toInt()),

    HomeSwatch("شب", "🌙", 0xFF121212.toInt()),
    HomeSwatch("نفتی", "🛢️", 0xFF0E1116.toInt()),
    HomeSwatch("جنگلان", "🌲", 0xFF102018.toInt()),
    HomeSwatch("زغالی", "🪨", 0xFF1A1A1A.toInt()),
    HomeSwatch("نیمه‌شب", "🌌", 0xFF0B1026.toInt()),
    HomeSwatch("دود", "🌫️", 0xFF20232A.toInt()),

    HomeSwatch("سبز چراغ", "🏮", 0xFF0F3D2E.toInt()),
    HomeSwatch("باغ", "🌿", 0xFF1B5E20.toInt()),
    HomeSwatch("زیتون", "🫒", 0xFF33691E.toInt()),
    HomeSwatch("کاج", "🌲", 0xFF0B3D2C.toInt()),
    HomeSwatch("یشم", "💎", 0xFF2E7D52.toInt()),
    HomeSwatch("جنگل بارانی", "🌧️", 0xFF143D2B.toInt()),

    HomeSwatch("آسمان", "☁️", 0xFFE3F2FD.toInt()),
    HomeSwatch("دریا", "🌊", 0xFF01579B.toInt()),
    HomeSwatch("فیروزه", "🧿", 0xFF00838F.toInt()),
    HomeSwatch("نیلی", "🔵", 0xFF1A237E.toInt()),
    HomeSwatch("اقیانوس", "🐋", 0xFF023E5C.toInt()),
    HomeSwatch("مه", "🌫️", 0xFFCFD8DC.toInt()),

    HomeSwatch("آفتاب", "☀️", 0xFFFFF3E0.toInt()),
    HomeSwatch("نارنج", "🍊", 0xFFE65100.toInt()),
    HomeSwatch("گل‌گون", "🌸", 0xFFF8BBD0.toInt()),
    HomeSwatch("عنابی", "🍇", 0xFF880E4F.toInt()),
    HomeSwatch("زعفران", "🌼", 0xFFFFB74D.toInt()),
    HomeSwatch("آجر", "🧱", 0xFFB71C1C.toInt()),

    HomeSwatch("فیروزه ایرانی", "🕌", 0xFF00A6A6.toInt()),
    HomeSwatch("لاجورد", "🔷", 0xFF283593.toInt()),
    HomeSwatch("زرشک", "🍒", 0xFF8E1B3A.toInt()),
    HomeSwatch("کویر", "🏜️", 0xFF8D6E63.toInt()),
    HomeSwatch("مس", "🥉", 0xFFB87333.toInt()),
    HomeSwatch("زیتون ایرانی", "🌿", 0xFF6B8E23.toInt()),

    HomeSwatch("ارغوانی", "🪻", 0xFF6A1B9A.toInt()),
    HomeSwatch("فیروزهٔ روشن", "🩵", 0xFF4DD0E1.toInt()),
    HomeSwatch("لیمویی تیره", "🍈", 0xFF9E9D24.toInt()),
    HomeSwatch("صورتی چرخی", "🍥", 0xFFEC407A.toInt()),
    HomeSwatch("آبی بادامی", "🫧", 0xFF4FC3F7.toInt()),
    HomeSwatch("قهوه شیری", "🥛", 0xFFA1887F.toInt())
)

private val HomeGradientPresets = listOf(
    HomeGradient("سپیده‌دم", "🌅", 0xFF0F2027.toInt(), 0xFF2C5364.toInt()),
    HomeGradient("جنگل مه‌آلود", "🌫️", 0xFF134E5E.toInt(), 0xFF0F2027.toInt()),
    HomeGradient("شب تار", "🌑", 0xFF090909.toInt(), 0xFF1F1F1F.toInt()),
    HomeGradient("باغ سبز", "🌿", 0xFF0F3D2E.toInt(), 0xFF1B5E20.toInt()),
    HomeGradient("آسمان نیلی", "🔵", 0xFF1A237E.toInt(), 0xFF0D47A1.toInt()),
    HomeGradient("غروب کویر", "🏜️", 0xFF8D6E63.toInt(), 0xFFBF360C.toInt()),
    HomeGradient("زعفران", "🌼", 0xFFFFB74D.toInt(), 0xFFE65100.toInt()),
    HomeGradient("یاقوت", "❤️‍🔥", 0xFF880E4F.toInt(), 0xFF4A148C.toInt()),
    HomeGradient("فیروزه", "🧿", 0xFF00838F.toInt(), 0xFF006064.toInt()),
    HomeGradient("کاغذ و چای", "🍵", 0xFFFFF8E1.toInt(), 0xFFE0D3B8.toInt()),
    HomeGradient("ارغوان", "🪻", 0xFF6A1B9A.toInt(), 0xFFAD1457.toInt()),
    HomeGradient("اقیانوس", "🐋", 0xFF023E5C.toInt(), 0xFF006064.toInt())
)

private val HomePatternLabels = listOf(
    HomePatternKind.None to "بدون طرح",
    HomePatternKind.Dots to "نقاط",
    HomePatternKind.Lines to "خط‌دار",
    HomePatternKind.Grid to "شطرنجی",
    HomePatternKind.Diagonal to "مورب",
    HomePatternKind.Linen to "کتان",
    HomePatternKind.Waves to "موج",
    HomePatternKind.Stars to "ستاره",
    HomePatternKind.Bokeh to "بوکه",
    HomePatternKind.Diamonds to "الماس"
)

private fun homeThemePrefs(context: Context) =
    context.getSharedPreferences(HOME_THEME_PREFS, Context.MODE_PRIVATE)

fun homeThemePrimary(context: Context): Int =
    homeThemeGet(context).primary

private fun homeThemeGet(context: Context): HomeThemeConfig {
    val stored = homeThemePrefs(context).getString(HOME_THEME_KEY, null)

    if (!stored.isNullOrBlank()) {
        val decoded = homeThemeDecode(stored)
        if (decoded != null) return decoded
    }

    return HomeThemeConfig(
        kind = HomeThemeKind.Solid,
        primary = HOME_DEFAULT_PRIMARY
    )
}

private fun homeThemeSet(context: Context, config: HomeThemeConfig) {
    homeThemePrefs(context).edit()
        .putString(HOME_THEME_KEY, homeThemeEncode(config))
        .apply()
}

private fun homeThemeEncode(config: HomeThemeConfig): String =
    buildString {
        append(config.kind.name).append('|')
        append(config.primary).append('|')
        append(config.secondary?.toString() ?: "n").append('|')
        append(config.pattern.name).append('|')
        append(config.textureAlpha).append('|')
        append(config.dim)
    }

private fun homeThemeDecode(raw: String): HomeThemeConfig? {
    val parts = raw.split("|")
    if (parts.size < 6) return null

    val kind = runCatching {
        HomeThemeKind.valueOf(parts[0])
    }.getOrDefault(HomeThemeKind.Solid)

    val pattern = runCatching {
        HomePatternKind.valueOf(parts[3])
    }.getOrDefault(HomePatternKind.None)

    val primary = parts[1].toIntOrNull() ?: HOME_DEFAULT_PRIMARY
    val secondary = if (parts[2] == "n") null else parts[2].toIntOrNull()
    val textureAlpha = parts[4].toFloatOrNull() ?: 0.10f
    val dim = parts[5].toFloatOrNull() ?: 0f

    return HomeThemeConfig(
        kind = kind,
        primary = primary,
        secondary = secondary,
        pattern = pattern,
        textureAlpha = textureAlpha,
        dim = dim
    )
}

private fun Color.luminance(): Float {
    val r = red.coerceIn(0f, 1f)
    val g = green.coerceIn(0f, 1f)
    val b = blue.coerceIn(0f, 1f)
    return 0.2126f * r + 0.7152f * g + 0.0722f * b
}

private fun autoAccent(base: Color): Int =
    if (base.luminance() > 0.55f) 0xFF1A1A1A.toInt() else 0xFFFFFFFF.toInt()

private fun homePatternLabel(kind: HomePatternKind): String =
    HomePatternLabels.firstOrNull { it.first == kind }?.second ?: kind.name

private fun launchHomeToolbox(context: Context) {
    val classNames = listOf(
        "ir.yaddasht.app.tools.ToolboxActivity",
        "ir.yaddasht.app.ui.screen.ToolboxActivity"
    )

    for (name in classNames) {
        try {
            val intent = Intent()
                .setClassName(context, name)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            return
        } catch (_: Exception) {
        }
    }

    Toast.makeText(context, "جعبه‌ابزار نصب/ثبت نشده است 🧰", Toast.LENGTH_SHORT).show()
}

private fun homeHash01(i: Int, salt: Int): Float =
    abs(sin(i * 12.9898f + salt * 78.233f) * 43758.5453f) % 1f

@Composable
private fun HomeBackground(
    config: HomeThemeConfig,
    modifier: Modifier = Modifier
) {
    Box(modifier) {
        when (config.kind) {
            HomeThemeKind.Solid -> {
                Box(
                    Modifier
                        .matchParentSize()
                        .background(Color(config.primary))
                )
            }

            HomeThemeKind.Gradient -> {
                val c1 = Color(config.primary)
                val c2 = Color(config.secondary ?: config.primary)

                Box(
                    Modifier
                        .matchParentSize()
                        .background(Brush.linearGradient(listOf(c1, c2)))
                )
            }

            HomeThemeKind.Pattern -> {
                if (config.pattern == HomePatternKind.None) {
                    Box(
                        Modifier
                            .matchParentSize()
                            .background(Color(config.primary))
                    )
                } else {
                    HomePatternCanvas(
                        base = Color(config.primary),
                        accent = Color(config.secondary ?: autoAccent(Color(config.primary))),
                        alpha = config.textureAlpha,
                        kind = config.pattern,
                        modifier = Modifier.matchParentSize()
                    )
                }
            }
        }

        if (config.dim > 0f) {
            Box(
                Modifier
                    .matchParentSize()
                    .background(Color.Black.copy(alpha = config.dim.coerceIn(0f, 0.85f)))
            )
        }
    }
}

@Composable
private fun HomePatternCanvas(
    base: Color,
    accent: Color,
    alpha: Float,
    kind: HomePatternKind,
    modifier: Modifier = Modifier
) {
    Canvas(modifier) {
        drawRect(base)

        val col = accent.copy(alpha = alpha.coerceIn(0.02f, 0.45f))

        when (kind) {
            HomePatternKind.None -> Unit

            HomePatternKind.Dots -> {
                val step = 28.dp.toPx()
                val radius = 1.1.dp.toPx()
                var y = step / 2f
                var row = 0

                while (y < size.height) {
                    var x = if (row % 2 == 0) step / 2f else step

                    while (x < size.width) {
                        drawCircle(color = col, radius = radius, center = Offset(x, y))
                        x += step
                    }

                    y += step
                    row++
                }
            }

            HomePatternKind.Lines -> {
                val spacing = 30.dp.toPx()
                var y = spacing

                while (y < size.height) {
                    drawLine(
                        color = col,
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = 1f
                    )
                    y += spacing
                }
            }

            HomePatternKind.Grid -> {
                val cell = 34.dp.toPx()

                var x = cell
                while (x < size.width) {
                    drawLine(
                        color = col,
                        start = Offset(x, 0f),
                        end = Offset(x, size.height),
                        strokeWidth = 1f
                    )
                    x += cell
                }

                var y = cell
                while (y < size.height) {
                    drawLine(
                        color = col,
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = 1f
                    )
                    y += cell
                }
            }

            HomePatternKind.Diagonal -> {
                val spacing = 22.dp.toPx()
                var x = -size.height

                while (x < size.width) {
                    drawLine(
                        color = col,
                        start = Offset(x, 0f),
                        end = Offset(x + size.height, size.height),
                        strokeWidth = 1f
                    )
                    x += spacing
                }
            }

            HomePatternKind.Linen -> {
                val spacing = 9.dp.toPx()
                val thin = col.copy(alpha = col.alpha * 0.55f)

                var x = 0f
                while (x < size.width) {
                    drawLine(
                        color = thin,
                        start = Offset(x, 0f),
                        end = Offset(x, size.height),
                        strokeWidth = 1f
                    )
                    x += spacing
                }

                var y = 0f
                while (y < size.height) {
                    drawLine(
                        color = thin,
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = 1f
                    )
                    y += spacing
                }
            }

            HomePatternKind.Waves -> {
                val amplitude = 14.dp.toPx()
                val wavelength = 150.dp.toPx()
                val stepY = 38.dp.toPx()

                var y = stepY
                while (y < size.height + amplitude) {
                    val path = Path()
                    path.moveTo(0f, y)

                    var x = 0f
                    while (x <= size.width) {
                        val yy = y + sin((x / wavelength) * 2f * PI.toFloat()) * amplitude
                        path.lineTo(x, yy)
                        x += 8f
                    }

                    drawPath(path = path, color = col, style = Stroke(width = 1.4f))
                    y += stepY
                }
            }

            HomePatternKind.Stars -> {
                val baseR = 1.2.dp.toPx()

                for (i in 0 until 110) {
                    val x = homeHash01(i, 1) * size.width
                    val y = homeHash01(i, 2) * size.height
                    val r = if (i % 9 == 0) baseR * 1.7f else baseR
                    val starAlpha = if (i % 5 == 0) 0.9f else 0.55f

                    drawCircle(
                        color = col.copy(alpha = col.alpha * starAlpha),
                        radius = r,
                        center = Offset(x, y)
                    )
                }
            }

            HomePatternKind.Bokeh -> {
                for (i in 0 until 18) {
                    val x = homeHash01(i, 3) * size.width
                    val y = homeHash01(i, 4) * size.height
                    val r = (18f + (i % 5) * 14f).dp.toPx()

                    drawCircle(
                        color = col.copy(alpha = col.alpha * 0.22f),
                        radius = r,
                        center = Offset(x, y)
                    )
                }
            }

            HomePatternKind.Diamonds -> {
                val spacing = 42.dp.toPx()
                var x = -size.height

                while (x < size.width) {
                    drawLine(
                        color = col,
                        start = Offset(x, 0f),
                        end = Offset(x + size.height, size.height),
                        strokeWidth = 1f
                    )

                    drawLine(
                        color = col,
                        start = Offset(x + size.height, 0f),
                        end = Offset(x, size.height),
                        strokeWidth = 1f
                    )

                    x += spacing
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomeScreen(
    dao: NoteDao,
    taskDao: TaskDao,
    onOpenNote: (Long) -> Unit,
    onNewNote: () -> Unit,
    onOpenTask: (Long) -> Unit,
    onThemeChanged: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var homeTheme by remember { mutableStateOf(homeThemeGet(context)) }

    val baseColor = Color(homeTheme.primary)
    val isLightBackground = baseColor.luminance() > 0.55f && homeTheme.dim < 0.25f

    val onBg = if (isLightBackground) Color(0xFF17201B) else PaperWhite
    val onBgMuted = if (isLightBackground) Color(0xFF5B665F) else MutedGreenText
    val onBgAccent = if (isLightBackground) Color(0xFF8A5A00) else Saffron

    val window = (context as? Activity)?.window

    DisposableEffect(window) {
        if (window != null) {
            WindowCompat.setDecorFitsSystemWindows(window, false)

            @Suppress("DEPRECATION")
            window.statusBarColor = AndroidColor.TRANSPARENT

            @Suppress("DEPRECATION")
            window.navigationBarColor = AndroidColor.TRANSPARENT

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                window.isStatusBarContrastEnforced = false
                window.isNavigationBarContrastEnforced = false
            }
        }

        onDispose { }
    }

    SideEffect {
        window?.let { w ->
            val controller = WindowCompat.getInsetsController(w, w.decorView)
            controller.isAppearanceLightStatusBars = isLightBackground
            controller.isAppearanceLightNavigationBars = isLightBackground
        }
    }

    val notes by dao.observeNotes().collectAsState(initial = emptyList())
    val counts by dao.observeAttachmentCounts().collectAsState(initial = emptyList())
    val countMap = counts.associate { it.noteId to it.count }

    val tasks by taskDao.getAllTasks().collectAsState(initial = emptyList())

    var tab by rememberSaveable { mutableIntStateOf(0) }
    var query by rememberSaveable { mutableStateOf("") }

    var noteToDelete by remember { mutableStateOf<Note?>(null) }
    var showTrash by remember { mutableStateOf(false) }
    var showStats by remember { mutableStateOf(false) }
    var hideMemory by rememberSaveable { mutableStateOf(false) }

    var showAddTask by remember { mutableStateOf(false) }
    var editTask by remember { mutableStateOf<Task?>(null) }
    var newTaskOnDate by remember { mutableLongStateOf(0L) }

    var showThemePicker by remember { mutableStateOf(false) }
    var showSyncSettings by remember { mutableStateOf(false) }

    BackHandler(enabled = tab == 3 || tab == 4) {
        tab = 0
    }

    val today = FaDate.jalali(System.currentTimeMillis())
    var calJy by remember { mutableIntStateOf(today.first) }
    var calJm by remember { mutableIntStateOf(today.second) }
    var calDay by remember { mutableIntStateOf(today.third) }

    LaunchedEffect(tab) {
        if (tab == 2) {
            val now = FaDate.jalali(System.currentTimeMillis())
            calJy = now.first
            calJm = now.second
            calDay = now.third
        }
    }

    val restoreLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch(Dispatchers.IO) {
                val result = FullBackup.importAll(context, dao, taskDao, uri)

                withContext(Dispatchers.Main) {
                    val msg = if (result.first + result.second > 0) {
                        "${result.first} یادداشت و ${result.second} وظیفه بازیابی شد ✅"
                    } else {
                        "فایل پشتیبان معتبر نبود ❌"
                    }

                    Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    fun doBackup() {
        scope.launch(Dispatchers.IO) {
            val file = FullBackup.exportAll(context, dao, taskDao)

            withContext(Dispatchers.Main) {
                shareBackupFile(context, file)
            }
        }
    }

    val filteredNotes = notes.filter {
        query.isBlank() ||
            it.title.contains(query, true) ||
            (!NoteLock.isLocked(it.body) && it.body.contains(query, true))
    }

    val pinned = filteredNotes.filter { it.pinned }
    val others = filteredNotes.filterNot { it.pinned }
    val filteredTasks = tasks.filter { query.isBlank() || it.title.contains(query, true) }

    val memory = remember(notes) { pickMemory(notes) }

    val itemsByDay = remember(tasks, notes, calJy, calJm) {
        val list = mutableListOf<Triple<String, Long, Boolean>>()

        tasks.filter { it.dueDate > 0 }.forEach {
            list.add(Triple("task:${it.id}", it.dueDate, it.isCompleted))
        }

        notes.filter { it.reminderAt > 0 }.forEach {
            list.add(Triple("note:${it.id}", it.reminderAt, false))
        }

        list.groupBy {
            val date = FaDate.jalali(it.second)
            Triple(date.first, date.second, date.third)
        }
    }

    Scaffold(
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets.systemBars,
        floatingActionButton = {
            when (tab) {
                0 -> NewNoteFab(onNewNote = onNewNote)

                1 -> ExtendedFloatingActionButton(
                    onClick = {
                        newTaskOnDate = 0L
                        showAddTask = true
                    },
                    containerColor = Saffron,
                    contentColor = Ink
                ) {
                    Icon(Icons.Filled.Add, contentDescription = "جدید")
                    Spacer(Modifier.width(8.dp))
                    Text("وظیفه جدید", fontFamily = LalezarFont, fontSize = 17.sp)
                }
            }
        }
    ) { padding ->
        Box(Modifier.fillMaxSize()) {
            HomeBackground(
                config = homeTheme,
                modifier = Modifier.fillMaxSize()
            )

            if (tab == 3) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .padding(padding)
                ) {
                    BoardScreen(
                        notes = notes,
                        noteDao = dao,
                        onOpenNote = { id -> onOpenNote(id) },
                        onBack = { tab = 0 }
                    )
                }
            } else {
                Column(
                    Modifier
                        .fillMaxSize()
                        .padding(padding)
                ) {
                    HomeHeader(
                        count = notes.size,
                        onStats = { showStats = true },
                        onBackup = { doBackup() },
                        onRestore = { restoreLauncher.launch(arrayOf("*/*")) },
                        onThemePicker = { showThemePicker = true },
                        onSyncSettings = { showSyncSettings = true },
                        onTrash = { showTrash = true },
                        onBg = onBg,
                        onBgMuted = onBgMuted,
                        onBgAccent = onBgAccent
                    )

                    TabRow(
                        selectedTabIndex = tab,
                        containerColor = Color.Transparent,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 0.dp)
                    ) {
                        Tab(
                            selected = tab == 0,
                            onClick = { tab = 0 },
                            text = { Text("📝 یادداشت", fontFamily = LalezarFont, fontSize = 13.sp) },
                            selectedContentColor = onBgAccent,
                            unselectedContentColor = onBgMuted
                        )

                        Tab(
                            selected = tab == 1,
                            onClick = { tab = 1 },
                            text = { Text("✅ وظیفه", fontFamily = LalezarFont, fontSize = 13.sp) },
                            selectedContentColor = onBgAccent,
                            unselectedContentColor = onBgMuted
                        )

                        Tab(
                            selected = tab == 2,
                            onClick = { tab = 2 },
                            text = { Text("📅 تقویم", fontFamily = LalezarFont, fontSize = 13.sp) },
                            selectedContentColor = onBgAccent,
                            unselectedContentColor = onBgMuted
                        )

                        Tab(
                            selected = tab == 3,
                            onClick = { tab = 3 },
                            text = { Text("📌 تابلو", fontFamily = LalezarFont, fontSize = 13.sp) },
                            selectedContentColor = onBgAccent,
                            unselectedContentColor = onBgMuted
                        )

                        Tab(
                            selected = tab == 4,
                            onClick = { tab = 4 },
                            text = { Text("🌱 برنامه‌ریز", fontFamily = LalezarFont, fontSize = 13.sp) },
                            selectedContentColor = onBgAccent,
                            unselectedContentColor = onBgMuted
                        )
                    }

                    if (tab == 0 && !hideMemory && memory != null && query.isBlank()) {
                        Surface(
                            onClick = { onOpenNote(memory.id) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 4.dp),
                            shape = RoundedCornerShape(14.dp),
                            color = onBgAccent.copy(alpha = .14f),
                            border = BorderStroke(1.dp, onBgAccent.copy(alpha = .4f))
                        ) {
                            Row(
                                Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("⏳", fontSize = 20.sp)
                                Spacer(Modifier.width(10.dp))

                                Column(Modifier.weight(1f)) {
                                    Text(
                                        "خاطره‌ای از گذشته",
                                        fontFamily = LalezarFont,
                                        fontSize = 13.sp,
                                        color = onBgAccent
                                    )

                                    Text(
                                        memory.title.ifBlank { "بدون عنوان" },
                                        fontSize = 12.sp,
                                        color = onBg,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                IconButton(
                                    onClick = { hideMemory = true },
                                    modifier = Modifier.size(26.dp)
                                ) {
                                    Icon(
                                        Icons.Filled.Close,
                                        contentDescription = null,
                                        tint = onBgMuted,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }
                        }
                    }

                    if (tab != 2 && tab != 4) {
                        SearchBox(
                            query = query,
                            onQueryChange = { query = it },
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                        )
                    }

                    when (tab) {
                        0 -> when {
                            notes.isEmpty() -> EmptyState(
                                onBg = onBg,
                                onBgMuted = onBgMuted,
                                accent = onBgAccent
                            )

                            filteredNotes.isEmpty() -> CenterMessage(
                                text = "چیزی پیدا نشد 🔍",
                                color = onBgMuted
                            )

                            else -> LazyVerticalGrid(
                                columns = GridCells.Adaptive(168.dp),
                                contentPadding = PaddingValues(
                                    start = 14.dp,
                                    top = 10.dp,
                                    end = 14.dp,
                                    bottom = 120.dp
                                ),
                                modifier = Modifier.fillMaxSize()
                            ) {
                                if (pinned.isNotEmpty()) {
                                    item(span = { GridItemSpan(maxLineSpan) }) {
                                        SectionLabel(text = "📌 سنجاق‌شده", color = onBgAccent)
                                    }

                                    items(pinned, key = { "p${it.id}" }) { note ->
                                        NoteCard(
                                            note = note,
                                            attachCount = countMap[note.id] ?: 0,
                                            onClick = { onOpenNote(note.id) },
                                            onLongClick = { togglePin(scope, dao, note) },
                                            onDelete = { noteToDelete = note }
                                        )
                                    }
                                }

                                if (others.isNotEmpty()) {
                                    if (pinned.isNotEmpty()) {
                                        item(span = { GridItemSpan(maxLineSpan) }) {
                                            SectionLabel(text = "🗒️ یادداشت‌ها", color = onBgAccent)
                                        }
                                    }

                                    items(others, key = { "n${it.id}" }) { note ->
                                        NoteCard(
                                            note = note,
                                            attachCount = countMap[note.id] ?: 0,
                                            onClick = { onOpenNote(note.id) },
                                            onLongClick = { togglePin(scope, dao, note) },
                                            onDelete = { noteToDelete = note }
                                        )
                                    }
                                }
                            }
                        }

                        1 -> when {
                            tasks.isEmpty() -> EmptyTasksState(
                                onBg = onBg,
                                onBgMuted = onBgMuted,
                                accent = onBgAccent
                            )

                            filteredTasks.isEmpty() -> CenterMessage(
                                text = "وظیفه‌ای پیدا نشد 🔍",
                                color = onBgMuted
                            )

                            else -> LazyColumn(
                                contentPadding = PaddingValues(
                                    start = 16.dp,
                                    top = 10.dp,
                                    end = 16.dp,
                                    bottom = 120.dp
                                ),
                                modifier = Modifier.fillMaxSize()
                            ) {
                                filteredTasks.forEach { task ->
                                    item {
                                        TaskCard(
                                            task = task,
                                            onClick = { editTask = task },
                                            onToggle = {
                                                scope.launch(Dispatchers.IO) {
                                                    taskDao.update(task.copy(isCompleted = !task.isCompleted))
                                                }
                                            },
                                            onDelete = {
                                                scope.launch(Dispatchers.IO) {
                                                    ReminderScheduler.cancelAll(context, task.id, true)
                                                    taskDao.trashById(task.id, System.currentTimeMillis())
                                                }
                                            }
                                        )

                                        Spacer(Modifier.height(10.dp))
                                    }
                                }
                            }
                        }

                        4 -> Box(
                            Modifier
                                .weight(1f)
                                .fillMaxWidth()
                        ) {
                            HabitScreen()
                        }

                        else -> {
                            val holidayDays = remember(calJy, calJm) {
                                computeHolidayDays(jy = calJy, jm = calJm)
                            }

                            val occasionsByDay = remember(calJy, calJm) {
                                val occMap = mutableMapOf<Int, List<CalendarOccasion>>()
                                val lenM = monthLen(jy = calJy, jm = calJm)
                                for (d in 1..lenM) {
                                    val millisD = jalaliMillis(jy = calJy, jm = calJm, jd = d, hour = 12)
                                    val hijriD = iranHijri(millisD)
                                    val calD = Calendar.getInstance()
                                    calD.timeInMillis = millisD
                                    val lastSafarD = hijriD.first == 2 && iranHijri(millisD + DAY_MS).first == 3
                                    val occD = CalendarOccasions.forDay(
                                        calJy, calJm, d, hijriD.first, hijriD.second, lastSafarD
                                    )
                                    if (occD.isNotEmpty()) occMap[d] = occD
                                }
                                occMap
                            }

                            Column(
                                Modifier
                                    .fillMaxSize()
                                    .verticalScroll(rememberScrollState())
                                    .padding(horizontal = 14.dp)
                            ) {
                                Spacer(Modifier.height(6.dp))

                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(onClick = {
                                        if (calJm > 1) {
                                            calJm--
                                        } else {
                                            calJm = 12
                                            calJy--
                                        }
                                    }) {
                                        Icon(
                                            Icons.Filled.ChevronRight,
                                            contentDescription = "قبل",
                                            tint = onBgAccent
                                        )
                                    }

                                    Column(
                                        Modifier.weight(1f),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            "${FaDate.monthName(calJm)} ${calJy.fa()}",
                                            fontFamily = LalezarFont,
                                            fontSize = 20.sp,
                                            color = onBg
                                        )

                                        val infoMillis = jalaliMillis(
                                            jy = calJy,
                                            jm = calJm,
                                            jd = calDay,
                                            hour = 12
                                        )

                                        Text(
                                            "🌙 قمری: " + hijriFullFa(infoMillis),
                                            fontSize = 10.sp,
                                            color = onBgMuted
                                        )

                                        Text(
                                            "🌍 میلادی: " + gregorianFullFa(infoMillis),
                                            fontSize = 10.sp,
                                            color = onBgMuted
                                        )

                                        TextButton(onClick = {
                                            calJy = today.first
                                            calJm = today.second
                                            calDay = today.third
                                        }) {
                                            Text(
                                                "امروز 📍",
                                                fontSize = 11.sp,
                                                color = onBgAccent,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }

                                    IconButton(onClick = {
                                        if (calJm < 12) {
                                            calJm++
                                        } else {
                                            calJm = 1
                                            calJy++
                                        }
                                    }) {
                                        Icon(
                                            Icons.Filled.ChevronLeft,
                                            contentDescription = "بعد",
                                            tint = onBgAccent
                                        )
                                    }
                                }

                                Spacer(Modifier.height(6.dp))

                                Row(
                                    Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceEvenly
                                ) {
                                    LegendItem(
                                        color = HOLIDAY_RED,
                                        label = "تعطیل رسمی",
                                        textColor = onBgMuted
                                    )

                                    LegendItem(
                                        color = Color(0xFF46A758),
                                        label = "وظیفه دور",
                                        textColor = onBgMuted
                                    )

                                    LegendItem(
                                        color = onBgAccent,
                                        label = "یادآور یادداشت",
                                        textColor = onBgMuted
                                    )
                                }

                                Spacer(Modifier.height(4.dp))

                                Row(
                                    Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    WEEK_FA.forEach { w ->
                                        Text(
                                            w,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = onBgAccent,
                                            modifier = Modifier.weight(1f),
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }

                                Spacer(Modifier.height(4.dp))

                                val cells =
                                    List(leadingBlanks(jy = calJy, jm = calJm)) { 0 } +
                                        (1..monthLen(jy = calJy, jm = calJm)).toList()

                                cells.chunked(7).forEach { row ->
                                    Row(
                                        Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        row.forEach { d ->
                                            if (d == 0) {
                                                Box(Modifier.weight(1f))
                                            } else {
                                                val dayItems = itemsByDay[Triple(calJy, calJm, d)].orEmpty()
                                                val isToday = calJy == today.first && calJm == today.second && d == today.third
                                                val isSel = calDay == d
                                                val isHoliday = holidayDays.contains(d)

                                                Box(
                                                    Modifier
                                                        .weight(1f)
                                                        .height(88.dp)
                                                        .clip(RoundedCornerShape(12.dp))
                                                        .background(if (isSel) DeepGreenSoft else Color.Transparent)
                                                        .border(
                                                            width = if (isHoliday) 2.dp else if (isToday) 1.5.dp else 0.dp,
                                                            color = if (isHoliday) HOLIDAY_RED else onBgAccent,
                                                            shape = RoundedCornerShape(12.dp)
                                                        )
                                                        .combinedClickable(
                                                            onClick = { calDay = d },
                                                            onLongClick = {
                                                                calDay = d
                                                                newTaskOnDate = jalaliMillis(
                                                                    jy = calJy,
                                                                    jm = calJm,
                                                                    jd = d,
                                                                    hour = 0
                                                                )
                                                                showAddTask = true
                                                            }
                                                        )
                                                        .padding(3.dp)
                                                ) {
                                                    Column(
                                                        Modifier.fillMaxSize(),
                                                        horizontalAlignment = Alignment.CenterHorizontally
                                                    ) {
                                                        val dayTextColor = when {
                                                            isHoliday -> HOLIDAY_RED
                                                            isSel -> PaperWhite
                                                            isToday -> onBgAccent
                                                            else -> onBg
                                                        }

                                                        Text(
                                                            d.fa(),
                                                            fontSize = 12.sp,
                                                            color = dayTextColor,
                                                            fontWeight = if (isToday || isSel || isHoliday) {
                                                                FontWeight.Bold
                                                            } else {
                                                                FontWeight.Normal
                                                            }
                                                        )

                                                        val firstOcc = occasionsByDay[d].orEmpty().firstOrNull()
                                                        if (firstOcc != null) {
                                                            Text(
                                                                firstOcc.shortTitle,
                                                                fontSize = 8.sp,
                                                                lineHeight = 10.sp,
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis,
                                                                color = if (isSel) {
                                                                    PaperWhite
                                                                } else if (firstOcc.isHoliday) {
                                                                    HOLIDAY_RED
                                                                } else {
                                                                    onBgAccent
                                                                },
                                                                fontWeight = if (firstOcc.isHoliday) {
                                                                    FontWeight.Bold
                                                                } else {
                                                                    FontWeight.Normal
                                                                },
                                                                textAlign = TextAlign.Center,
                                                                modifier = Modifier.fillMaxWidth().padding(horizontal = 1.dp)
                                                            )
                                                        }

                                                        val taskItems = dayItems.filter { it.first.startsWith("task:") }
                                                        val noteItems = dayItems.filter { it.first.startsWith("note:") }

                                                        taskItems.take(2).forEach { entry ->
                                                            Box(
                                                                Modifier
                                                                    .fillMaxWidth()
                                                                    .height(6.dp)
                                                                    .padding(top = 2.dp)
                                                                    .clip(RoundedCornerShape(3.dp))
                                                                    .background(
                                                                        taskTint(
                                                                            due = entry.second,
                                                                            completed = entry.third
                                                                        )
                                                                    )
                                                            )
                                                        }

                                                        noteItems.take(
                                                            (2 - taskItems.size.coerceAtMost(2)).coerceAtLeast(0)
                                                        ).forEach { _ ->
                                                            Box(
                                                                Modifier
                                                                    .fillMaxWidth()
                                                                    .height(6.dp)
                                                                    .padding(top = 2.dp)
                                                                    .clip(RoundedCornerShape(3.dp))
                                                                    .background(Saffron)
                                                            )
                                                        }

                                                        if (dayItems.size > 2) {
                                                            Text(
                                                                "+${(dayItems.size - 2).fa()}",
                                                                fontSize = 8.sp,
                                                                color = if (isSel) {
                                                                    PaperWhite.copy(alpha = .7f)
                                                                } else {
                                                                    onBgMuted
                                                                }
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }

                                        repeat(7 - row.size) {
                                            Box(Modifier.weight(1f))
                                        }
                                    }

                                    Spacer(Modifier.height(3.dp))
                                }

                                Spacer(Modifier.height(10.dp))

                                Row(
                                    Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        "📍 ${calDay.fa()} ${FaDate.monthName(calJm)}",
                                        fontFamily = LalezarFont,
                                        fontSize = 16.sp,
                                        color = onBgAccent,
                                        modifier = Modifier.weight(1f)
                                    )

                                    Surface(
                                        onClick = {
                                            newTaskOnDate = jalaliMillis(
                                                jy = calJy,
                                                jm = calJm,
                                                jd = calDay,
                                                hour = 0
                                            )
                                            showAddTask = true
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                        color = Saffron
                                    ) {
                                        Row(
                                            Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                Icons.Filled.Add,
                                                contentDescription = null,
                                                tint = Ink,
                                                modifier = Modifier.size(14.dp)
                                            )

                                            Spacer(Modifier.width(4.dp))

                                            Text(
                                                "وظیفه جدید",
                                                fontSize = 11.sp,
                                                color = Ink,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }

                                Spacer(Modifier.height(6.dp))

                                val selOccasions = occasionsByDay[calDay].orEmpty()
                                val selMillis = jalaliMillis(jy = calJy, jm = calJm, jd = calDay, hour = 12)
                                val selCal = Calendar.getInstance()
                                selCal.timeInMillis = selMillis
                                val selIsFriday = selCal.get(Calendar.DAY_OF_WEEK) == Calendar.FRIDAY
                                val selIsToday = calJy == today.first && calJm == today.second && calDay == today.third
                                val selIsHoliday = holidayDays.contains(calDay)

                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = DeepGreenSoft,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(Modifier.padding(12.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                "🗓️ مناسبت این روز",
                                                fontFamily = LalezarFont,
                                                fontSize = 15.sp,
                                                color = PaperWhite,
                                                modifier = Modifier.weight(1f)
                                            )
                                            if (selIsHoliday) {
                                                Surface(
                                                    shape = RoundedCornerShape(8.dp),
                                                    color = HOLIDAY_RED
                                                ) {
                                                    Text(
                                                        "تعطیل رسمی",
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = Color.White,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                    )
                                                }
                                                Spacer(Modifier.width(6.dp))
                                            }
                                            if (selIsFriday) {
                                                Surface(
                                                    shape = RoundedCornerShape(8.dp),
                                                    color = onBgAccent
                                                ) {
                                                    Text(
                                                        "جمعه",
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = Ink,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                    )
                                                }
                                                Spacer(Modifier.width(6.dp))
                                            }
                                            if (selIsToday) {
                                                Surface(
                                                    shape = RoundedCornerShape(8.dp),
                                                    color = Saffron
                                                ) {
                                                    Text(
                                                        "امروز",
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = Ink,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                    )
                                                }
                                            }
                                        }

                                        Spacer(Modifier.height(4.dp))

                                        Text(
                                            weekdayFa(selMillis) + "، " + calDay.fa() + " " + FaDate.monthName(calJm) + " " + calJy.fa() + " · قمری: " + hijriFullFa(selMillis),
                                            fontSize = 11.sp,
                                            color = PaperWhite.copy(alpha = .85f)
                                        )

                                        Spacer(Modifier.height(6.dp))

                                        if (selOccasions.isEmpty()) {
                                            Text(
                                                "مناسبت خاصی برای این روز ثبت نشده است.",
                                                fontSize = 12.sp,
                                                color = PaperWhite.copy(alpha = .75f)
                                            )
                                        }

                                        selOccasions.forEach { occ ->
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text(if (occ.isHoliday) "🔴" else "🗓️", fontSize = 12.sp)
                                                Spacer(Modifier.width(6.dp))
                                                Column(Modifier.weight(1f)) {
                                                    val kindText = if (occ.estimated) occ.kindFa + " · برآوردی" else occ.kindFa
                                                    Text(
                                                        occ.title,
                                                        fontSize = 12.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = PaperWhite
                                                    )
                                                    Text(
                                                        kindText,
                                                        fontSize = 10.sp,
                                                        color = PaperWhite.copy(alpha = .7f)
                                                    )
                                                }
                                            }
                                            Spacer(Modifier.height(4.dp))
                                        }

                                        Text(
                                            "تعطیلات رسمی سال‌های ۱۴۰۴ تا ۱۴۰۶ از تقویم رسمی کشور است؛ مناسبت‌های قمری دیگر با تقویم قمری دستگاه محاسبه می‌شوند و ممکن است یک روز اختلاف داشته باشند.",
                                            fontSize = 9.sp,
                                            color = PaperWhite.copy(alpha = .55f)
                                        )
                                    }
                                }

                                Spacer(Modifier.height(10.dp))

                                val selectedItems = itemsByDay[Triple(calJy, calJm, calDay)].orEmpty()

                                if (selectedItems.isEmpty()) {
                                    Text(
                                        "برای این روز یادآور یا وظیفه‌ای نیست 🌤️",
                                        fontSize = 12.sp,
                                        color = onBgMuted
                                    )
                                }

                                selectedItems.forEach { entry ->
                                    if (entry.first.startsWith("note:")) {
                                        val noteId = entry.first.removePrefix("note:").toLongOrNull() ?: -1L
                                        val note = notes.find { it.id == noteId }

                                        if (note != null) {
                                            Row(
                                                Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(18.dp))
                                                    .background(DeepGreenSoft)
                                                    .border(
                                                        1.5.dp,
                                                        Saffron.copy(alpha = .75f),
                                                        RoundedCornerShape(18.dp)
                                                    )
                                                    .clickable { onOpenNote(note.id) }
                                                    .padding(12.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text("📝", fontSize = 18.sp)
                                                Spacer(Modifier.width(8.dp))

                                                Column(Modifier.weight(1f)) {
                                                    Text(
                                                        note.title.ifBlank { "یادداشت" },
                                                        fontFamily = VazirFont,
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 14.sp,
                                                        color = PaperWhite
                                                    )

                                                    Text(
                                                        "⏰ " + fullDateTime(note.reminderAt),
                                                        fontSize = 11.sp,
                                                        color = Saffron
                                                    )
                                                }
                                            }
                                        }
                                    } else {
                                        val taskId = entry.first.removePrefix("task:").toLongOrNull() ?: -1L
                                        val task = tasks.find { it.id == taskId }

                                        if (task != null) {
                                            TaskCard(
                                                task = task,
                                                onClick = { editTask = task },
                                                onToggle = {
                                                    scope.launch(Dispatchers.IO) {
                                                        taskDao.update(task.copy(isCompleted = !task.isCompleted))
                                                    }
                                                },
                                                onDelete = {
                                                    scope.launch(Dispatchers.IO) {
                                                        ReminderScheduler.cancelAll(context, task.id, true)
                                                        taskDao.trashById(task.id, System.currentTimeMillis())
                                                    }
                                                }
                                            )
                                        }
                                    }

                                    Spacer(Modifier.height(8.dp))
                                }

                                Spacer(Modifier.height(4.dp))

                                Text(
                                    "🗓️ مناسبت‌های " + FaDate.monthName(calJm) + " " + calJy.fa(),
                                    fontFamily = LalezarFont,
                                    fontSize = 16.sp,
                                    color = onBgAccent
                                )

                                Spacer(Modifier.height(6.dp))

                                if (occasionsByDay.isEmpty()) {
                                    Text(
                                        "در این ماه مناسبت ثبت‌شده‌ای نیست.",
                                        fontSize = 12.sp,
                                        color = onBgMuted
                                    )
                                }

                                occasionsByDay.keys.sorted().forEach { d ->
                                    val occs = occasionsByDay[d].orEmpty()
                                    val occFirst = occs.firstOrNull()
                                    if (occFirst != null) {
                                        val rowSel = d == calDay
                                        Row(
                                            Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(if (rowSel) DeepGreenSoft else Color.Transparent)
                                                .clickable { calDay = d }
                                                .padding(horizontal = 10.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Box(
                                                Modifier
                                                    .size(34.dp)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(if (occFirst.isHoliday) HOLIDAY_RED else onBgAccent.copy(alpha = .25f)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    d.fa(),
                                                    color = if (occFirst.isHoliday) Color.White else onBg,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 13.sp
                                                )
                                            }
                                            Spacer(Modifier.width(10.dp))
                                            Column(Modifier.weight(1f)) {
                                                Text(
                                                    occFirst.title,
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (rowSel) PaperWhite else onBg,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    occs.joinToString(" · ") { it.kindFa },
                                                    fontSize = 10.sp,
                                                    color = if (rowSel) PaperWhite.copy(alpha = .7f) else onBgMuted
                                                )
                                            }
                                            if (occs.size > 1) {
                                                Text(
                                                    "+" + (occs.size - 1).fa(),
                                                    fontSize = 10.sp,
                                                    color = onBgMuted
                                                )
                                            }
                                        }
                                        Spacer(Modifier.height(4.dp))
                                    }
                                }

                                Spacer(Modifier.height(120.dp))
                            }
                        }
                    }
                }
            }
        }
    }

    if (showStats) {
        StatsDialog(
            notes = notes,
            attachTotal = counts.sumOf { it.count },
            onDismiss = { showStats = false }
        )
    }

    if (showSyncSettings) {
        SyncSettingsDialog(onDismiss = { showSyncSettings = false })
    }

    if (showAddTask) {
        AddTaskDialog(
            initialDate = newTaskOnDate,
            onDismiss = {
                showAddTask = false
                newTaskOnDate = 0L
            },
            onSave = { title, due, priority, leadTimes ->
                scope.launch(Dispatchers.IO) {
                    val id = taskDao.insert(
                        Task(
                            title = title,
                            dueDate = due,
                            priority = priority
                        )
                    )

                    if (due > 0) {
                        ReminderScheduler.scheduleMulti(
                            context,
                            id,
                            title,
                            due,
                            true,
                            leadTimes
                        )
                    }
                }

                showAddTask = false
                newTaskOnDate = 0L
                Toast.makeText(context, "وظیفه اضافه شد ✅", Toast.LENGTH_SHORT).show()
            }
        )
    }

    editTask?.let { task ->
        AddTaskDialog(
            initialDate = 0L,
            initialTask = task,
            onDismiss = { editTask = null },
            onSave = { title, due, priority, leadTimes ->
                scope.launch(Dispatchers.IO) {
                    ReminderScheduler.cancelAll(context, task.id, true)

                    taskDao.update(
                        task.copy(
                            title = title,
                            dueDate = due,
                            priority = priority
                        )
                    )

                    if (due > 0) {
                        ReminderScheduler.scheduleMulti(
                            context,
                            task.id,
                            title,
                            due,
                            true,
                            leadTimes
                        )
                    }
                }

                editTask = null
                Toast.makeText(context, "وظیفه به‌روز شد ✅", Toast.LENGTH_SHORT).show()
            }
        )
    }

    if (showTrash) {
        TrashDialog(dao = dao, taskDao = taskDao, onDismiss = { showTrash = false })
    }

    noteToDelete?.let { note ->
        AlertDialog(
            onDismissRequest = { noteToDelete = null },
            title = {
                Text("حذف یادداشت؟", fontFamily = LalezarFont, fontSize = 20.sp)
            },
            text = {
                Text("«${note.title.ifBlank { "بدون عنوان" }}» به سطل زباله می‌رود و تا ۳۰ روز قابل بازیابی است.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        noteToDelete = null

                        scope.launch(Dispatchers.IO) {
                            ReminderScheduler.cancel(context, note.id, false)
                            dao.trashById(note.id, System.currentTimeMillis())
                        }
                    }
                ) {
                    Text("حذف", color = Brick, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { noteToDelete = null }) {
                    Text("انصراف")
                }
            }
        )
    }

    if (showThemePicker) {
        HomeThemeStudioDialog(
            config = homeTheme,
            onDismiss = { showThemePicker = false },
            onApply = { newConfig ->
                homeTheme = newConfig
                homeThemeSet(context, newConfig)
                onThemeChanged()
                showThemePicker = false
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HomeThemeStudioDialog(
    config: HomeThemeConfig,
    onDismiss: () -> Unit,
    onApply: (HomeThemeConfig) -> Unit
) {
    val gold = Color(0xFFFFB74D)
    val muted = Color(0xFF8B949E)
    val text = Color(0xFFE6EDF3)

    var draft by remember(config) { mutableStateOf(config) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF151A20),
        title = {
            Text(
                "🎨 استودیوی تم",
                color = gold,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                HomePreviewCard(
                    config = draft,
                    dark = Color(0xFF1A1A1A),
                    light = Color(0xFFF7F7F7)
                )

                HomeStyleChips(
                    selected = draft.kind,
                    gold = gold,
                    text = text
                ) { kind ->
                    draft = when (kind) {
                        HomeThemeKind.Solid -> draft.copy(
                            kind = HomeThemeKind.Solid,
                            pattern = HomePatternKind.None,
                            secondary = null
                        )

                        HomeThemeKind.Gradient -> {
                            if (draft.secondary == null) {
                                val g = HomeGradientPresets.first()
                                draft.copy(
                                    kind = HomeThemeKind.Gradient,
                                    primary = g.from,
                                    secondary = g.to,
                                    pattern = HomePatternKind.None
                                )
                            } else {
                                draft.copy(
                                    kind = HomeThemeKind.Gradient,
                                    pattern = HomePatternKind.None
                                )
                            }
                        }

                        HomeThemeKind.Pattern -> draft.copy(
                            kind = HomeThemeKind.Pattern,
                            pattern = if (draft.pattern == HomePatternKind.None) {
                                HomePatternKind.Dots
                            } else {
                                draft.pattern
                            },
                            secondary = null
                        )
                    }
                }

                if (draft.kind == HomeThemeKind.Pattern) {
                    HomeSectionLabel("طرح زمینه", muted)

                    HomePatternChips(
                        selected = draft.pattern,
                        gold = gold,
                        text = text
                    ) { pattern ->
                        draft = draft.copy(pattern = pattern)
                    }

                    HomeSectionLabel("شدت طرح", muted)

                    HomeSliderRow(
                        label = "شدت",
                        value = draft.textureAlpha,
                        min = 0.03f,
                        max = 0.40f,
                        text = text,
                        muted = muted
                    ) { v ->
                        draft = draft.copy(textureAlpha = v)
                    }
                }

                HomeSectionLabel("رنگ پایه", muted)

                HomeSwatchGrid(
                    presets = HomeSolidPresets,
                    selected = draft.primary,
                    gold = gold,
                    muted = muted
                ) { color ->
                    draft = draft.copy(primary = color)
                }

                if (draft.kind == HomeThemeKind.Gradient) {
                    HomeSectionLabel("گرادیان آماده", muted)

                    HomeGradientStrip(
                        presets = HomeGradientPresets,
                        selectedFrom = draft.primary,
                        selectedTo = draft.secondary ?: 0,
                        muted = muted
                    ) { g ->
                        draft = draft.copy(
                            kind = HomeThemeKind.Gradient,
                            primary = g.from,
                            secondary = g.to,
                            pattern = HomePatternKind.None
                        )
                    }
                }

                HomeSectionLabel("تیرگی", muted)

                HomeSliderRow(
                    label = "تیرگی",
                    value = draft.dim,
                    min = 0f,
                    max = 0.55f,
                    text = text,
                    muted = muted
                ) { v ->
                    draft = draft.copy(dim = v)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onApply(draft) }) {
                Text("اعمال", color = gold, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                TextButton(onClick = { draft = HomeThemeConfig() }) {
                    Text("پیش‌فرض", color = muted)
                }

                TextButton(onClick = onDismiss) {
                    Text("انصراف", color = muted)
                }
            }
        }
    )
}

@Composable
private fun HomePreviewCard(
    config: HomeThemeConfig,
    dark: Color,
    light: Color
) {
    Box(
        Modifier
            .fillMaxWidth()
            .height(130.dp)
            .clip(RoundedCornerShape(18.dp))
            .border(1.dp, Color.White.copy(alpha = .12f), RoundedCornerShape(18.dp))
    ) {
        HomeBackground(
            config = config,
            modifier = Modifier.fillMaxSize()
        )

        val useDark = Color(config.primary).luminance() > 0.55f && config.dim < 0.25f
        val fg = if (useDark) dark else light

        Column(Modifier.padding(14.dp)) {
            Text(
                "پیش‌نمایش",
                color = fg,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(Modifier.height(4.dp))

            Text(
                "چراغ راه 🏮",
                color = fg.copy(alpha = .75f),
                fontSize = 12.sp
            )
        }
    }
}

@Composable
private fun HomeSectionLabel(text: String, color: Color) {
    Text(
        text,
        color = color,
        fontSize = 12.sp,
        fontWeight = FontWeight.Bold
    )
}

@Composable
private fun HomeStyleChips(
    selected: HomeThemeKind,
    gold: Color,
    text: Color,
    onSelect: (HomeThemeKind) -> Unit
) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        HomeThemeKind.values().forEach { kind ->
            val label = when (kind) {
                HomeThemeKind.Solid -> "ساده"
                HomeThemeKind.Gradient -> "گرادیان"
                HomeThemeKind.Pattern -> "طرح"
            }

            HomeChip(
                label = label,
                selected = selected == kind,
                gold = gold,
                text = text,
                onClick = { onSelect(kind) }
            )
        }
    }
}

@Composable
private fun HomePatternChips(
    selected: HomePatternKind,
    gold: Color,
    text: Color,
    onSelect: (HomePatternKind) -> Unit
) {
    Row(
        Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        HomePatternKind.values().forEach { kind ->
            HomeChip(
                label = homePatternLabel(kind),
                selected = selected == kind,
                gold = gold,
                text = text,
                onClick = { onSelect(kind) }
            )
        }
    }
}

@Composable
private fun HomeChip(
    label: String,
    selected: Boolean,
    gold: Color,
    text: Color,
    onClick: () -> Unit
) {
    Box(
        Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) gold else Color.White.copy(alpha = .08f))
            .border(
                1.dp,
                if (selected) gold else Color.White.copy(alpha = .14f),
                RoundedCornerShape(10.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp)
    ) {
        Text(
            label,
            color = if (selected) Color(0xFF111111) else text,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun HomeSwatchGrid(
    presets: List<HomeSwatch>,
    selected: Int,
    gold: Color,
    muted: Color,
    onSelect: (Int) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        presets.chunked(5).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { swatch ->
                    Box(
                        Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(Color(swatch.color))
                            .border(
                                if (selected == swatch.color) 2.dp else 1.dp,
                                if (selected == swatch.color) gold else Color.White.copy(alpha = .18f),
                                CircleShape
                            )
                            .clickable { onSelect(swatch.color) }
                    )
                }
            }
        }

        Text(
            presets.firstOrNull { it.color == selected }?.name ?: "دلخواه",
            color = muted,
            fontSize = 11.sp
        )
    }
}

@Composable
private fun HomeGradientStrip(
    presets: List<HomeGradient>,
    selectedFrom: Int,
    selectedTo: Int,
    muted: Color,
    onSelect: (HomeGradient) -> Unit
) {
    Row(
        Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        presets.forEach { g ->
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    Modifier
                        .width(92.dp)
                        .height(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Brush.linearGradient(listOf(Color(g.from), Color(g.to))))
                        .border(
                            if (selectedFrom == g.from && selectedTo == g.to) 2.dp else 1.dp,
                            if (selectedFrom == g.from && selectedTo == g.to) {
                                Color(0xFFFFB74D)
                            } else {
                                Color.White.copy(alpha = .16f)
                            },
                            RoundedCornerShape(12.dp)
                        )
                        .clickable { onSelect(g) }
                )

                Spacer(Modifier.height(4.dp))

                Text(
                    g.name,
                    color = muted,
                    fontSize = 10.sp,
                    maxLines = 1
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HomeSliderRow(
    label: String,
    value: Float,
    min: Float,
    max: Float,
    text: Color,
    muted: Color,
    onChange: (Float) -> Unit
) {
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                label,
                color = text,
                fontSize = 12.sp,
                modifier = Modifier.weight(1f)
            )

            Text(
                "${(value * 100).toInt()}٪",
                color = muted,
                fontSize = 11.sp
            )
        }

        Slider(
            value = value,
            onValueChange = onChange,
            valueRange = min..max,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun LegendItem(color: Color, label: String, textColor: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .size(10.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(color)
        )

        Spacer(Modifier.width(4.dp))

        Text(label, fontSize = 9.sp, color = textColor)
    }
}

@Composable
private fun TaskCard(
    task: Task,
    onClick: () -> Unit,
    onToggle: () -> Unit,
    onDelete: () -> Unit
) {
    val tint = taskTint(due = task.dueDate, completed = task.isCompleted)

    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(DeepGreenSoft)
            .border(1.5.dp, tint.copy(alpha = .75f), RoundedCornerShape(18.dp))
            .clickable { onClick() }
            .padding(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(
                checked = task.isCompleted,
                onCheckedChange = { onToggle() },
                colors = CheckboxDefaults.colors(
                    checkedColor = tint,
                    checkmarkColor = DeepGreen
                )
            )

            Spacer(Modifier.width(6.dp))

            Column(Modifier.weight(1f)) {
                Text(
                    task.title,
                    fontFamily = VazirFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = if (task.isCompleted) MutedGreenText else PaperWhite,
                    textDecoration = if (task.isCompleted) TextDecoration.LineThrough else null
                )

                if (task.dueDate > 0) {
                    Spacer(Modifier.height(2.dp))

                    Text(
                        "📅  " + fullDateTime(task.dueDate),
                        fontSize = 11.sp,
                        color = tint,
                        fontWeight = FontWeight.Bold
                    )
                }

                Text(
                    "✏️ برای ویرایش ضربه بزن",
                    fontSize = 9.sp,
                    color = MutedGreenText.copy(alpha = .7f)
                )
            }

            if (task.priority == Priority.HIGH && !task.isCompleted) {
                Text("🔴", fontSize = 12.sp)
            }

            IconButton(
                onClick = onDelete,
                modifier = Modifier.size(30.dp)
            ) {
                Icon(
                    Icons.Filled.Close,
                    contentDescription = "حذف",
                    tint = Brick,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun AddTaskDialog(
    initialDate: Long = 0L,
    initialTask: Task? = null,
    onDismiss: () -> Unit,
    onSave: (String, Long, Priority, Set<LeadTime>) -> Unit
) {
    var title by remember { mutableStateOf(initialTask?.title ?: "") }
    var dueDate by remember { mutableLongStateOf(initialTask?.dueDate ?: initialDate) }
    var showCalendar by remember { mutableStateOf(false) }
    var priority by remember { mutableStateOf(initialTask?.priority ?: Priority.NORMAL) }
    var leadTimes by remember { mutableStateOf(setOf(LeadTime.NONE, LeadTime.HOUR_1)) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (initialTask != null) "✏️ ویرایش وظیفه" else "✅ وظیفه جدید",
                fontFamily = LalezarFont,
                fontSize = 20.sp
            )
        },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("عنوان وظیفه") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(Modifier.height(12.dp))

                Surface(
                    onClick = { showCalendar = true },
                    shape = RoundedCornerShape(12.dp),
                    color = DeepGreenSoft,
                    border = BorderStroke(1.dp, LineGreen)
                ) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("📅", fontSize = 18.sp)
                        Spacer(Modifier.width(8.dp))

                        Column(Modifier.weight(1f)) {
                            Text(
                                "سررسید + ساعت",
                                fontSize = 10.sp,
                                color = MutedGreenText
                            )

                            Text(
                                if (dueDate > 0) fullDateTime(dueDate) else "انتخاب نشده",
                                fontSize = 13.sp,
                                color = if (dueDate > 0) Saffron else PaperWhite,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        if (dueDate > 0) {
                            IconButton(
                                onClick = { dueDate = 0L },
                                modifier = Modifier.size(24.dp)
                            ) {
                                Icon(
                                    Icons.Filled.Close,
                                    contentDescription = "حذف",
                                    tint = Brick,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    QuickDateChip(label = "امروز ۲۱:۰۰") {
                        dueDate = Calendar.getInstance().apply {
                            set(Calendar.HOUR_OF_DAY, 21)
                            set(Calendar.MINUTE, 0)
                            set(Calendar.SECOND, 0)
                        }.timeInMillis
                    }

                    QuickDateChip(label = "فردا ۱۲:۰۰") {
                        dueDate = Calendar.getInstance().apply {
                            add(Calendar.DAY_OF_YEAR, 1)
                            set(Calendar.HOUR_OF_DAY, 12)
                            set(Calendar.MINUTE, 0)
                        }.timeInMillis
                    }

                    QuickDateChip(label = "هفته بعد") {
                        dueDate = Calendar.getInstance().apply {
                            add(Calendar.DAY_OF_YEAR, 7)
                            set(Calendar.HOUR_OF_DAY, 9)
                            set(Calendar.MINUTE, 0)
                        }.timeInMillis
                    }
                }

                Spacer(Modifier.height(14.dp))

                Text(
                    "🔔 هشدارها (چند تا می‌تونی تیک بزنی)",
                    fontFamily = LalezarFont,
                    fontSize = 14.sp,
                    color = Saffron
                )

                Spacer(Modifier.height(6.dp))

                Row(
                    Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    LeadTime.values().forEach { lead ->
                        LeadToggleChip(
                            label = lead.label,
                            selected = leadTimes.contains(lead)
                        ) {
                            leadTimes = if (leadTimes.contains(lead)) {
                                leadTimes - lead
                            } else {
                                leadTimes + lead
                            }
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    DueChip(label = "🔴 مهم", selected = priority == Priority.HIGH) {
                        priority = Priority.HIGH
                    }

                    DueChip(label = "🟡 عادی", selected = priority == Priority.NORMAL) {
                        priority = Priority.NORMAL
                    }

                    DueChip(label = "🟢 کم", selected = priority == Priority.LOW) {
                        priority = Priority.LOW
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = title.isNotBlank(),
                onClick = { onSave(title.trim(), dueDate, priority, leadTimes) }
            ) {
                Text(
                    if (initialTask != null) "ذخیره" else "افزودن",
                    color = if (title.isNotBlank()) Saffron else Brick,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("انصراف")
            }
        }
    )

    if (showCalendar) {
        YadavarDatePickerDialog(
            onConfirm = {
                dueDate = it
                showCalendar = false
            },
            onDismiss = { showCalendar = false }
        )
    }
}

@Composable
private fun QuickDateChip(label: String, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = DeepGreenSoft,
        border = BorderStroke(1.dp, LineGreen)
    ) {
        Text(
            label,
            Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            fontSize = 11.sp,
            color = PaperWhite
        )
    }
}

@Composable
private fun DueChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = if (selected) Saffron else DeepGreenSoft,
        border = BorderStroke(1.dp, if (selected) Saffron else LineGreen)
    ) {
        Text(
            label,
            Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            fontSize = 11.sp,
            color = if (selected) Ink else PaperWhite
        )
    }
}

@Composable
private fun EmptyTasksState(onBg: Color, onBgMuted: Color, accent: Color) {
    Column(
        Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            Modifier
                .size(110.dp)
                .clip(CircleShape)
                .border(2.dp, accent.copy(alpha = .5f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text("✅", fontSize = 46.sp)
        }

        Spacer(Modifier.height(20.dp))

        Text(
            "لیست وظایفت خالی است",
            fontFamily = LalezarFont,
            fontSize = 26.sp,
            color = onBg
        )

        Spacer(Modifier.height(8.dp))

        Text(
            "با دکمه «وظیفه جدید» اولین کار را اضافه کن 🎯",
            fontSize = 13.sp,
            color = onBgMuted,
            textAlign = TextAlign.Center
        )
    }
}

private fun pickMemory(notes: List<Note>): Note? {
    val candidates = notes.filterNot { NoteLock.isLocked(it.body) }
    val now = Calendar.getInstance()

    val sameDayPastYears = candidates.filter {
        val c = Calendar.getInstance().apply { timeInMillis = it.createdAt }
        c.get(Calendar.MONTH) == now.get(Calendar.MONTH) &&
            c.get(Calendar.DAY_OF_MONTH) == now.get(Calendar.DAY_OF_MONTH) &&
            c.get(Calendar.YEAR) < now.get(Calendar.YEAR)
    }

    val oldNotes = candidates.filter {
        System.currentTimeMillis() - it.createdAt > 45L * 24 * 3600 * 1000
    }

    return sameDayPastYears.ifEmpty { oldNotes }.randomOrNull()
}

private fun togglePin(scope: CoroutineScope, dao: NoteDao, note: Note) {
    scope.launch(Dispatchers.IO) {
        dao.update(
            note.copy(
                pinned = !note.pinned,
                updatedAt = System.currentTimeMillis()
            )
        )
    }
}

@Composable
private fun TrashDialog(
    dao: NoteDao,
    taskDao: TaskDao,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val trashedNotes by dao.observeTrashedNotes().collectAsState(initial = emptyList())
    val trashedTasks by taskDao.observeTrashedTasks().collectAsState(initial = emptyList())
    var confirmNoteId by remember { mutableStateOf<Long?>(null) }
    var confirmTaskId by remember { mutableStateOf<Long?>(null) }

    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) {
            val cutoff = System.currentTimeMillis() - 30L * 86_400_000L
            dao.trashedNotesSync().forEach { n ->
                val d = n.deletedAt
                if (d != null && d < cutoff) {
                    dao.attachmentsByNote(n.id).forEach { File(it.filePath).delete() }
                    dao.deleteById(n.id)
                }
            }
            taskDao.trashedTasksSync().forEach { t ->
                val d = t.deletedAt
                if (d != null && d < cutoff) {
                    taskDao.taskAttachmentsByTask(t.id).forEach { File(it.filePath).delete() }
                    ReminderScheduler.cancelAll(context, t.id, true)
                    taskDao.deleteById(t.id)
                }
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("🗑️ سطل زباله", fontFamily = LalezarFont, fontSize = 20.sp) },
        text = {
            Column(
                Modifier
                    .fillMaxWidth()
                    .height(480.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Text("حذف‌ها تا ۳۰ روز نگه داشته می‌شوند؛ بعد از آن برای همیشه پاک می‌شوند.", fontSize = 12.sp, color = Color.Gray)
                Spacer(Modifier.height(10.dp))
                if (trashedNotes.isEmpty() && trashedTasks.isEmpty()) {
                    Text("سطل زباله خالی است.", fontSize = 14.sp)
                }
                trashedNotes.forEach { note ->
                    val deletedAtMs = note.deletedAt ?: System.currentTimeMillis()
                    val elapsedDays = ((System.currentTimeMillis() - deletedAtMs) / 86_400_000L).toInt()
                    val daysLeft = (30 - elapsedDays).coerceIn(0, 30)
                    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("📝 " + note.title.ifBlank { "بدون عنوان" }, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("حذف‌شده: " + FaDate.full(deletedAtMs) + " • " + daysLeft.fa() + " روز مانده", fontSize = 11.sp, color = Color.Gray)
                        }
                        if (confirmNoteId == note.id) {
                            TextButton(onClick = {
                                scope.launch(Dispatchers.IO) {
                                    ReminderScheduler.cancel(context, note.id, false)
                                    dao.attachmentsByNote(note.id).forEach { File(it.filePath).delete() }
                                    dao.deleteById(note.id)
                                    withContext(Dispatchers.Main) { confirmNoteId = null }
                                }
                            }) { Text("برای همیشه حذف شود", color = Brick, fontWeight = FontWeight.Bold, fontSize = 12.sp) }
                        } else {
                            TextButton(onClick = {
                                scope.launch(Dispatchers.IO) {
                                    dao.restoreById(note.id)
                                    if (note.reminderAt > System.currentTimeMillis()) {
                                        ReminderScheduler.schedule(context, note.id, note.title, note.reminderAt, false)
                                    }
                                }
                            }) { Text("بازیابی", fontSize = 12.sp) }
                            TextButton(onClick = { confirmNoteId = note.id }) { Text("حذف دائمی", color = Brick, fontSize = 12.sp) }
                        }
                    }
                }
                trashedTasks.forEach { task ->
                    val deletedAtMs = task.deletedAt ?: System.currentTimeMillis()
                    val elapsedDays = ((System.currentTimeMillis() - deletedAtMs) / 86_400_000L).toInt()
                    val daysLeft = (30 - elapsedDays).coerceIn(0, 30)
                    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("✅ " + task.title.ifBlank { "بدون عنوان" }, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("حذف‌شده: " + FaDate.full(deletedAtMs) + " • " + daysLeft.fa() + " روز مانده", fontSize = 11.sp, color = Color.Gray)
                        }
                        if (confirmTaskId == task.id) {
                            TextButton(onClick = {
                                scope.launch(Dispatchers.IO) {
                                    ReminderScheduler.cancelAll(context, task.id, true)
                                    taskDao.taskAttachmentsByTask(task.id).forEach { File(it.filePath).delete() }
                                    taskDao.deleteById(task.id)
                                    withContext(Dispatchers.Main) { confirmTaskId = null }
                                }
                            }) { Text("برای همیشه حذف شود", color = Brick, fontWeight = FontWeight.Bold, fontSize = 12.sp) }
                        } else {
                            TextButton(onClick = {
                                scope.launch(Dispatchers.IO) {
                                    taskDao.restoreById(task.id)
                                    val nowMs = System.currentTimeMillis()
                                    val whenMs = when {
                                        task.hasReminder && task.reminderTime > nowMs -> task.reminderTime
                                        task.dueDate > nowMs -> task.dueDate
                                        else -> 0L
                                    }
                                    if (whenMs > 0L) {
                                        ReminderScheduler.scheduleMulti(context, task.id, task.title, whenMs, true, setOf(LeadTime.NONE))
                                    }
                                }
                            }) { Text("بازیابی", fontSize = 12.sp) }
                            TextButton(onClick = { confirmTaskId = task.id }) { Text("حذف دائمی", color = Brick, fontSize = 12.sp) }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("بستن") } },
        dismissButton = {}
    )
}

@Composable
private fun HomeHeader(
    count: Int,
    onStats: () -> Unit,
    onBackup: () -> Unit,
    onRestore: () -> Unit,
    onThemePicker: () -> Unit,
    onSyncSettings: () -> Unit,
    onTrash: () -> Unit,
    onBg: Color,
    onBgMuted: Color,
    onBgAccent: Color
) {
    val context = LocalContext.current
    var showGuide by remember { mutableStateOf(false) }

    Column(
        Modifier.padding(start = 12.dp, end = 6.dp, top = 4.dp, bottom = 2.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = { showGuide = true },
                modifier = Modifier.size(40.dp)
            ) {
                Box(
                    Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFFFF6DB)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_guide_lantern),
                        contentDescription = "راهنمای چراغ راه",
                        modifier = Modifier.size(32.dp),
                        tint = Color.Unspecified
                    )
                }
            }

            Spacer(Modifier.width(8.dp))

            Column(Modifier.weight(1f, fill = false)) {
                Text(
                    text = "چراغ راه",
                    fontFamily = LalezarFont,
                    fontSize = 20.sp,
                    color = onBg,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 22.sp
                )

                Text(
                    FaDate.full(System.currentTimeMillis()),
                    fontSize = 10.sp,
                    color = onBgMuted,
                    maxLines = 1,
                    lineHeight = 12.sp
                )
            }

            Spacer(Modifier.width(2.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(0.dp)) {
                HeaderIcon(onClick = onThemePicker) { Text("🎨", fontSize = 15.sp) }
                HeaderIcon(onClick = { launchHomeToolbox(context) }) { Text("🧰", fontSize = 15.sp) }
                HeaderIcon(onClick = onBackup) {
                    Icon(Icons.Filled.FileUpload, "پشتیبان", tint = onBgMuted, modifier = Modifier.size(17.dp))
                }
                HeaderIcon(onClick = onRestore) {
                    Icon(Icons.Filled.FileDownload, "بازیابی", tint = onBgMuted, modifier = Modifier.size(17.dp))
                }
                HeaderIcon(onClick = onSyncSettings) { Text("☁️", fontSize = 15.sp) }
                HeaderIcon(onClick = onTrash) { Text("🗑", fontSize = 15.sp) }
                HeaderIcon(onClick = onStats) {
                    Icon(Icons.Filled.BarChart, "آمار", tint = onBgMuted, modifier = Modifier.size(17.dp))
                }
            }
        }
    }

    if (showGuide) {
        AppGuideDialog(count = count, onDismiss = { showGuide = false })
    }
}

@Composable
private fun HeaderIcon(
    onClick: () -> Unit,
    content: @Composable () -> Unit
) {
    IconButton(
        onClick = onClick,
        modifier = Modifier.size(32.dp)
    ) {
        content()
    }
}

@Composable
private fun AppGuideDialog(
    count: Int,
    onDismiss: () -> Unit
) {
    val gold = Color(0xFFFFB74D)
    val muted = Color(0xFF8B949E)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF151A20),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFFFF6DB)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_guide_lantern),
                        contentDescription = null,
                        modifier = Modifier.size(28.dp),
                        tint = Color.Unspecified
                    )
                }

                Spacer(Modifier.width(10.dp))

                Column {
                    Text(
                        "چراغ راه 🏮",
                        color = gold,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = LalezarFont
                    )

                    Text(
                        "$count یادداشت در دفترچه‌ات",
                        color = muted,
                        fontSize = 11.sp
                    )
                }
            }
        },
        text = {
            Column(
                Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                GuideRow("📝", "یادداشت‌ها", "دفترچهٔ بی‌نهایت؛ کاغذ رنگی و طرح‌دار، قفلِ رمز با کد بازیابی، چک‌لیست، دیکتهٔ مداوم، ضمیمهٔ عکس/صدا/فایل، و خروجی PDF/Word/عکس/JSON.")
                GuideRow("📋", "کپی در چراغ راه", "هر متنی را در پیامک یا برنامه‌های دیگر انتخاب کنید و «کپی در چراغ راه» را بزنید؛ متن مستقیم به‌صورت یادداشت جدید ذخیره می‌شود (مثلاً کد پیامک).")
                GuideRow("🔗", "اشتراک‌گذاری", "از منوی اشتراکِ هر برنامه می‌توانید متن، عکس یا ویدیو (تکی یا چندتایی) را با «ذخیره در چراغ راه» بفرستید تا یادداشت تازه ساخته شود؛ نوشتهٔ همراه، متنِ همان یادداشت می‌شود.")
                GuideRow("🗑️", "سطل زباله", "حذف‌ها اول به سطل می‌روند و تا ۳۰ روز از آیکن سطل بالای صفحه می‌توانید بازیابی‌شان کنید یا برای همیشه حذفشان کنید.")
                GuideRow("🖼️", "ویرایش عکس", "هنگام افزودن عکس می‌توانید بچرخانید، برش آزاد یا نسبت آماده را با جای قابل‌جابه‌جایی انتخاب کنید و اندازهٔ دلخواه (عرض/ارتفاع) بدهید؛ پیش‌نمایش زنده و خروجیِ آماده با ابعاد و حجم نمایش داده می‌شود و اصل عکس تغییری نمی‌کند.")
                GuideRow("📎", "باز کردن ضمیمه‌ها", "با لمس هر ضمیمهٔ PDF، Word یا فایل دیگر، محتوا همان‌جا با برنامهٔ مناسب باز می‌شود؛ عکس هم تمام‌صفحه نمایش داده می‌شود و دکمهٔ ارسال/حذف هم کنارش هست.")
                GuideRow("✅", "وظیفه", "لیست کارها با سررسید و ساعت، اولویت، یادآورِ چندمرحله‌ای و تیکِ انجام.")
                GuideRow("📅", "تقویم", "تقویم جلالی با مناسبت نوشته‌شده روی هر روز، تعطیلات رسمی، فهرست مناسبت‌های ماه، نمایش هم‌زمان قمری و میلادی، و چیدمان یادآور/وظیفه روی روزها.")
                GuideRow("📌", "تابلو", "بومِ نامحدود؛ یادداشت و عکس را بچسبان، جابه‌جا/چرخش/زوم بده، با 🔗 به هم وصل کن و خروجی PDF/PNG با کیفیت چاپ بگیر.")
                GuideRow("🌱", "برنامه‌ریز", "عادت‌های روزانه با تیک/شمارنده، زنجیره، heat-map و روز استراحت.")
                GuideRow("🎨", "استودیوی تم", "پس‌زمینهٔ اپ، تابلو و کاغذِ هر یادداشت؛ رنگ، گرادیان، طرح و شدت تا ۴۰٪.")
                GuideRow("🧰", "جعبه‌ابزار", "ابزارهای جانبیِ چراغ راه.")
                GuideRow("⬆️", "پشتیبان", "گرفتن نسخهٔ کاملِ یادداشت‌ها و وظایف در یک فایل.")
                GuideRow("⬇️", "بازیابی", "بازگرداندن همه‌چیز از فایل پشتیبان.")
                GuideRow("📊", "آمار", "شمارش یادداشت، کلمه، قفل‌ها و چک‌لیست‌ها.")

                Spacer(Modifier.height(4.dp))

                Text(
                    "نکته: با لمسِ آیکون فانوس بالای صفحه، همین راهنما باز می‌شود.",
                    color = muted,
                    fontSize = 11.sp
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("فهمیدم ✅", color = gold, fontWeight = FontWeight.Bold)
            }
        }
    )
}

@Composable
private fun GuideRow(
    emoji: String,
    title: String,
    desc: String
) {
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top
    ) {
        Text(
            emoji,
            fontSize = 18.sp,
            modifier = Modifier.width(28.dp)
        )

        Spacer(Modifier.width(6.dp))

        Column(Modifier.weight(1f)) {
            Text(
                title,
                color = Color(0xFFFFB74D),
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = LalezarFont
            )

            Text(
                desc,
                color = Color(0xFFE6EDF3),
                fontSize = 12.sp,
                lineHeight = 18.sp
            )
        }
    }
}

@Composable
private fun StatsDialog(
    notes: List<Note>,
    attachTotal: Int,
    onDismiss: () -> Unit
) {
    val unlocked = notes.filterNot { NoteLock.isLocked(it.body) }
    val totalWords = unlocked.sumOf { it.body.split(Regex("\\s+")).count(String::isNotBlank) }
    val thisWeek = notes.count {
        System.currentTimeMillis() - it.updatedAt < 7L * 24 * 3600 * 1000
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF151A20),
        title = {
            Text(
                "📊 آمار دفترچه",
                fontFamily = LalezarFont,
                fontSize = 20.sp,
                color = Color(0xFFFFB74D)
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                StatRow(label = "کل یادداشت‌ها", value = notes.size.fa())
                StatRow(label = "کلمه‌های نوشته‌شده", value = totalWords.fa())
                StatRow(label = "ویرایش در این هفته", value = thisWeek.fa())
                StatRow(label = "ضمیمه‌ها", value = attachTotal.fa())
                StatRow(label = "سنجاق‌شده", value = notes.count { it.pinned }.fa())
                StatRow(label = "قفل‌شده 🔒", value = notes.count { NoteLock.isLocked(it.body) }.fa())
                StatRow(label = "چک‌لیست فعال", value = notes.count { Checklist.isChecklist(it.body) }.fa())
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("بستن", color = Color(0xFFFFB74D), fontWeight = FontWeight.Bold)
            }
        }
    )
}

@Composable
private fun StatRow(label: String, value: String) {
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            label,
            fontSize = 13.sp,
            color = Color(0xFFBFC9C3),
            modifier = Modifier.weight(1f)
        )

        Text(
            value,
            fontFamily = LalezarFont,
            fontSize = 18.sp,
            color = Color(0xFFFFB74D)
        )
    }
}

@Composable
private fun SearchBox(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var focused by remember { mutableStateOf(false) }

    val boxHeight by animateDpAsState(
        targetValue = if (focused) 56.dp else 44.dp,
        animationSpec = tween(180),
        label = "searchBoxHeight"
    )

    val fontSp by animateFloatAsState(
        targetValue = if (focused) 15f else 13f,
        animationSpec = tween(180),
        label = "searchFontSize"
    )

    Row(
        modifier
            .fillMaxWidth()
            .height(boxHeight)
            .clip(RoundedCornerShape(12.dp))
            .background(DeepGreenSoft)
            .border(
                1.dp,
                if (focused) Saffron else LineGreen,
                RoundedCornerShape(12.dp)
            )
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            Icons.Filled.Search,
            contentDescription = null,
            tint = Saffron,
            modifier = Modifier.size(16.dp)
        )

        Spacer(Modifier.width(8.dp))

        BasicTextField(
            value = query,
            onValueChange = onQueryChange,
            singleLine = true,
            textStyle = TextStyle(
                color = PaperWhite,
                fontSize = fontSp.sp,
                fontFamily = VazirFont
            ),
            cursorBrush = SolidColor(Saffron),
            modifier = Modifier
                .weight(1f)
                .onFocusChanged { focused = it.isFocused },
            decorationBox = { inner ->
                Box(contentAlignment = Alignment.CenterStart) {
                    if (query.isEmpty()) {
                        Text(
                            "جستجو…",
                            color = MutedGreenText,
                            fontSize = (fontSp - 1f).sp,
                            fontFamily = VazirFont
                        )
                    }
                    inner()
                }
            }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun NoteCard(
    note: Note,
    attachCount: Int,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onDelete: () -> Unit
) {
    val context = LocalContext.current
    val angle = remember(note.id) { ((note.id % 3) - 1) * 1.3f }
    val locked = NoteLock.isLocked(note.body)
    val checklist = Checklist.isChecklist(note.body)
    val hasReminder = note.reminderAt > System.currentTimeMillis()

    val paperConfig = remember(note.id, note.color) {
        ThemeKit.getNotePaperOr(context, note.id, note.color)
    }

    val tones = ThemeKit.contentColors(paperConfig)
    val ink = tones.onSurface
    val inkSoft = tones.muted
    val accent = tones.accent

    Box(
        Modifier
            .padding(5.dp)
            .fillMaxWidth()
            .graphicsLayer {
                rotationZ = angle
                shadowElevation = 9f
                shape = RoundedCornerShape(18.dp)
                clip = true
            }
    ) {
        Box(
            Modifier
                .clip(RoundedCornerShape(18.dp))
                .combinedClickable(onClick = onClick, onLongClick = onLongClick)
        ) {
            ThemeBackground(
                config = paperConfig,
                modifier = Modifier.matchParentSize()
            )

            Column(Modifier.padding(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        (if (note.pinned) "📌  " else "") + note.title.ifBlank { "بدون عنوان" },
                        fontFamily = LalezarFont,
                        fontSize = 17.sp,
                        color = ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )

                    Icon(
                        Icons.Filled.Close,
                        contentDescription = "حذف",
                        tint = inkSoft.copy(alpha = .55f),
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onDelete)
                            .padding(5.dp)
                    )
                }

                Spacer(Modifier.height(6.dp))

                when {
                    locked -> Text("🔒 محتوای محرمانه", fontSize = 12.sp, color = inkSoft)

                    checklist -> {
                        val progress = Checklist.progress(note.body)
                        Text(
                            "✅ ${progress.first.fa()} از ${progress.second.fa()} انجام شد",
                            fontSize = 12.sp,
                            color = ink,
                            fontWeight = FontWeight.Bold
                        )

                        Spacer(Modifier.height(4.dp))

                        Text(
                            note.body.lines().take(3).joinToString("\n") {
                                it.removePrefix("☐ ").removePrefix("☑ ")
                            },
                            fontSize = 11.5.sp,
                            color = inkSoft,
                            maxLines = 3,
                            lineHeight = 18.sp
                        )
                    }

                    else -> if (note.body.isNotBlank()) {
                        Text(
                            note.body,
                            fontFamily = VazirFont,
                            fontSize = 12.5.sp,
                            color = inkSoft,
                            maxLines = 4,
                            overflow = TextOverflow.Ellipsis,
                            lineHeight = 20.sp
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (attachCount > 0) {
                        Text("📎 ${attachCount.fa()}", fontSize = 11.sp, color = inkSoft)
                    }

                    if (hasReminder) {
                        Text(
                            "⏰  " + fullDateTime(note.reminderAt),
                            fontSize = 10.sp,
                            color = accent,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Spacer(Modifier.weight(1f))

                    Text(
                        relativeTimeFa(note.updatedAt),
                        fontSize = 10.sp,
                        color = inkSoft.copy(alpha = .8f)
                    )
                }
            }
        }
    }
}

@Composable
private fun SectionLabel(text: String, color: Color) {
    Text(
        text,
        fontFamily = LalezarFont,
        fontSize = 16.sp,
        color = color,
        modifier = Modifier.padding(start = 6.dp, top = 6.dp, bottom = 2.dp)
    )
}

@Composable
private fun NewNoteFab(onNewNote: () -> Unit) {
    ExtendedFloatingActionButton(
        onClick = onNewNote,
        containerColor = Saffron,
        contentColor = Ink
    ) {
        Icon(Icons.Filled.Add, contentDescription = "جدید")
        Spacer(Modifier.width(8.dp))
        Text("یادداشت جدید", fontFamily = LalezarFont, fontSize = 17.sp)
    }
}

@Composable
private fun EmptyState(onBg: Color, onBgMuted: Color, accent: Color) {
    Column(
        Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            Modifier
                .size(110.dp)
                .clip(CircleShape)
                .border(2.dp, accent.copy(alpha = .5f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text("✍️", fontSize = 46.sp)
        }

        Spacer(Modifier.height(20.dp))

        Text(
            "دفترچه‌ات خالی است",
            fontFamily = LalezarFont,
            fontSize = 26.sp,
            color = onBg
        )

        Spacer(Modifier.height(8.dp))

        Text(
            "یادداشت بنویس، صدا ضبط کن، نقاشی بکش، چک‌لیست بساز و رویشان قفل بگذار ✨",
            fontSize = 13.sp,
            color = onBgMuted,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun CenterMessage(text: String, color: Color) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(text, fontSize = 15.sp, color = color)
    }
}

private fun jalaliMillis(jy: Int, jm: Int, jd: Int, hour: Int = 12): Long {
    var est = 1617220800000L +
        (jy - 1400).toLong() * 365L * DAY_MS +
        (jm - 1).toLong() * 30L * DAY_MS +
        (jd - 1).toLong() * DAY_MS

    for (i in 0 until 700) {
        val date = FaDate.jalali(est)

        if (date.first == jy && date.second == jm && date.third == jd) {
            val c = Calendar.getInstance()
            c.timeInMillis = est
            c.set(Calendar.HOUR_OF_DAY, hour)
            c.set(Calendar.MINUTE, 0)
            c.set(Calendar.SECOND, 0)
            c.set(Calendar.MILLISECOND, 0)
            return c.timeInMillis
        }

        val dir = when {
            date.first < jy -> 1
            date.first > jy -> -1
            date.second < jm -> 1
            date.second > jm -> -1
            date.third < jd -> 1
            else -> -1
        }

        est += dir * DAY_MS
    }

    return est
}

private fun leadingBlanks(jy: Int, jm: Int): Int {
    val c = Calendar.getInstance()
    c.timeInMillis = jalaliMillis(jy = jy, jm = jm, jd = 1, hour = 12)

    return when (c.get(Calendar.DAY_OF_WEEK)) {
        Calendar.SATURDAY -> 0
        Calendar.SUNDAY -> 1
        Calendar.MONDAY -> 2
        Calendar.TUESDAY -> 3
        Calendar.WEDNESDAY -> 4
        Calendar.THURSDAY -> 5
        else -> 6
    }
}

private fun monthLen(jy: Int, jm: Int): Int {
    val next = if (jm == 12) jy + 1 to 1 else jy to jm + 1

    return ((jalaliMillis(jy = next.first, jm = next.second, jd = 1, hour = 12) -
        jalaliMillis(jy = jy, jm = jm, jd = 1, hour = 12)) / DAY_MS).toInt()
}

private fun iranHijri(millis: Long): Triple<Int, Int, Int> {
    val cal = android.icu.util.IslamicCalendar()
    cal.timeInMillis = millis + DAY_MS

    return Triple(
        cal.get(android.icu.util.Calendar.MONTH) + 1,
        cal.get(android.icu.util.Calendar.DAY_OF_MONTH),
        cal.get(android.icu.util.Calendar.YEAR)
    )
}

private fun weekdayFa(millis: Long): String {
    val c = Calendar.getInstance()
    c.timeInMillis = millis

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

private fun taskTint(due: Long, completed: Boolean): Color {
    if (completed) return Color(0xFF5E8077)
    if (due <= 0L) return Color(0xFF888888)

    val days = (due - System.currentTimeMillis()).toFloat() / DAY_MS
    val t = days.coerceIn(0f, 7f) / 7f

    val red = Color(0xFFE5484D)
    val amber = Color(0xFFF5A524)
    val green = Color(0xFF46A758)

    return if (t < .5f) {
        lerp(red, amber, t / .5f)
    } else {
        lerp(amber, green, (t - .5f) / .5f)
    }
}

private fun gregorianFullFa(millis: Long): String {
    val c = Calendar.getInstance()
    c.timeInMillis = millis

    val d = c.get(Calendar.DAY_OF_MONTH)
    val m = c.get(Calendar.MONTH) + 1
    val y = c.get(Calendar.YEAR)

    val names = arrayOf(
        "ژانویه", "فوریه", "مارس", "آوریل", "مه", "ژوئن",
        "ژوئیه", "اوت", "سپتامبر", "اکتبر", "نوامبر", "دسامبر"
    )

    return "${weekdayFa(millis)}، ${d.fa()} ${names.getOrElse(m - 1) { " " }} ${y.fa()}"
}

private fun hijriFullFa(millis: Long): String {
    val hijri = iranHijri(millis)
    val m = hijri.first
    val d = hijri.second
    val y = hijri.third

    val names = arrayOf(
        "محرم", "صفر", "ربیع‌الاول", "ربیع‌الثانی", "جمادی‌الاول", "جمادی‌الثانی",
        "رجب", "شعبان", "رمضان", "شوال", "ذی‌القعده", "ذی‌الحجه"
    )

    return "${d.fa()} ${names.getOrElse(m - 1) { " " }} ${y.fa()}"
}

private fun fullDateTime(millis: Long): String {
    val date = FaDate.jalali(millis)
    val c = Calendar.getInstance()
    c.timeInMillis = millis

    val h = c.get(Calendar.HOUR_OF_DAY).toString().padStart(2, '0').faDigits()
    val m = c.get(Calendar.MINUTE).toString().padStart(2, '0').faDigits()

    return "${weekdayFa(millis)}، ${date.third.fa()} ${FaDate.monthName(date.second)} ${date.first.fa()}، ساعت $h:$m"
}

private fun isIranHoliday(jy: Int, jm: Int, jd: Int): Boolean {
    val millis = jalaliMillis(jy = jy, jm = jm, jd = jd, hour = 12)
    val c = Calendar.getInstance()
    c.timeInMillis = millis

    if (c.get(Calendar.DAY_OF_WEEK) == Calendar.FRIDAY) return true

    if (CalendarOccasions.isOfficialYear(jy)) {
        return CalendarOccasions.officialHoliday(jy, jm, jd) != null
    }

    when {
        jm == 1 && jd in 1..4 -> return true
        jm == 1 && jd == 12 -> return true
        jm == 1 && jd == 13 -> return true
        jm == 3 && jd == 14 -> return true
        jm == 3 && jd == 15 -> return true
        jm == 11 && jd == 22 -> return true
        jm == 12 && jd == 29 -> return true
    }

    val hijri = iranHijri(millis)
    val hm = hijri.first
    val hd = hijri.second

    if (hm == 2 && hd == 29 && iranHijri(millis + DAY_MS).first == 3) return true

    return when {
        hm == 1 && hd == 9 -> true
        hm == 1 && hd == 10 -> true
        hm == 2 && hd == 20 -> true
        hm == 2 && hd == 28 -> true
        hm == 2 && hd == 30 -> true
        hm == 3 && hd == 8 -> true
        hm == 3 && hd == 17 -> true
        hm == 6 && hd == 3 -> true
        hm == 7 && hd == 13 -> true
        hm == 7 && hd == 27 -> true
        hm == 8 && hd == 15 -> true
        hm == 9 && hd == 21 -> true
        hm == 10 && hd == 1 -> true
        hm == 10 && hd == 2 -> true
        hm == 10 && hd == 25 -> true
        hm == 12 && hd == 10 -> true
        hm == 12 && hd == 18 -> true
        else -> false
    }
}

private fun computeHolidayDays(jy: Int, jm: Int): Set<Int> {
    val set = mutableSetOf<Int>()

    for (d in 1..monthLen(jy = jy, jm = jm)) {
        if (isIranHoliday(jy = jy, jm = jm, jd = d)) {
            set.add(d)
        }
    }

    return set
}
// ✅ END OF HomeScreen.kt
