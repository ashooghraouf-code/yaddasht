package ir.yaddasht.app.tools

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.RectF
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream

internal fun shareLocalFile(context: Context, file: File, mime: String, title: String) {
    try {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mime
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, title)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "ذخیره / اشتراک‌گذاری"))
    } catch (e: Exception) {
        android.widget.Toast.makeText(context, "خطا: ${e.message}", android.widget.Toast.LENGTH_LONG).show()
    }
}

private fun bytesHuman(b: Long): String = when {
    b >= 1_048_576 -> faDigits(String.format("%.2f", b / 1_048_576.0)) + " MB"
    b >= 1024 -> faDigits(String.format("%.1f", b / 1024.0)) + " KB"
    else -> faDigits(b.toString()) + " B"
}

private fun copyUriToCache(context: Context, uri: Uri, name: String): File {
    val f = File(context.cacheDir, name)
    context.contentResolver.openInputStream(uri)?.use { inp ->
        FileOutputStream(f).use { out -> inp.copyTo(out) }
    }
    return f
}

private fun drawFit(canvas: android.graphics.Canvas, bmp: Bitmap, pageW: Float, pageH: Float, margin: Float) {
    val maxW = pageW - margin * 2
    val maxH = pageH - margin * 2
    val scale = minOf(maxW / bmp.width, maxH / bmp.height)
    val w = bmp.width * scale
    val h = bmp.height * scale
    val left = (pageW - w) / 2f
    val top = (pageH - h) / 2f
    canvas.drawBitmap(bmp, null, RectF(left, top, left + w, top + h), null)
}

// ================= تصویر به PDF =================
@Composable
internal fun ImgToPdfTool() {
    val context = LocalContext.current
    var uris by remember { mutableStateOf<List<Uri>>(emptyList()) }
    var status by remember { mutableStateOf("") }
    var outFile by remember { mutableStateOf<File?>(null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetMultipleContents()) { list ->
        uris = list; outFile = null; status = ""
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        OutlinedButtonRow("انتخاب تصاویر", if (uris.isEmpty()) "لمس کنید" else "${uris.size.faNum()} تصویر انتخاب شد") {
            picker.launch("image/*")
        }
        Spacer(Modifier.height(10.dp))
        if (uris.isNotEmpty()) {
            KeyBtn("ساخت PDF", Modifier.fillMaxWidth(), Tb.gold, Tb.bg) {
                try {
                    val doc = PdfDocument()
                    var pageNo = 1
                    var okCount = 0
                    uris.forEach { u ->
                        val bmp = try {
                            context.contentResolver.openInputStream(u)?.use { BitmapFactory.decodeStream(it) }
                        } catch (_: Exception) { null }
                        if (bmp != null) {
                            val page = doc.startPage(PdfDocument.PageInfo.Builder(595, 842, pageNo++).create())
                            val c = page.canvas
                            c.drawColor(Color.WHITE)
                            drawFit(c, bmp, 595f, 842f, 20f)
                            doc.finishPage(page)
                            okCount++
                            bmp.recycle()
                        }
                    }
                    if (okCount == 0) {
                        doc.close()
                        status = "هیچ تصویری خوانده نشد"
                    } else {
                        val f = File(context.cacheDir, "images_${System.currentTimeMillis()}.pdf")
                        FileOutputStream(f).use { doc.writeTo(it) }
                        doc.close()
                        outFile = f
                        status = "PDF با ${okCount.faNum()} صفحه ساخته شد"
                    }
                } catch (e: Exception) {
                    status = "خطا: ${e.message}"
                }
            }
        }
        if (status.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            ResultBox("نتیجه", status, Tb.teal)
        }
        outFile?.let { f ->
            Spacer(Modifier.height(8.dp))
            ResultBox("حجم فایل", bytesHuman(f.length()), Tb.muted)
            Spacer(Modifier.height(8.dp))
            OutlinedButtonRow("ذخیره / اشتراک‌گذاری PDF", f.name) { shareLocalFile(context, f, "application/pdf", "PDF") }
        }
        Spacer(Modifier.height(10.dp))
        Text("تصاویر به‌ترتیب انتخاب، هر کدام در یک صفحهٔ A4 بدون حاشیهٔ اضافه قرار می‌گیرند.", color = Tb.muted, fontSize = 11.sp)
    }
}

// ================= اطلاعات PDF =================
@Composable
internal fun PdfInfoTool() {
    val context = LocalContext.current
    var info by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            try {
                val tmp = copyUriToCache(context, uri, "info_${System.currentTimeMillis()}.pdf")
                val pfd = ParcelFileDescriptor.open(tmp, ParcelFileDescriptor.MODE_READ_ONLY)
                val r = PdfRenderer(pfd)
                val n = r.pageCount
                val sb = StringBuilder()
                sb.append("تعداد صفحات: ${n.faNum()}\n")
                val lim = minOf(n, 8)
                for (i in 0 until lim) {
                    val p = r.openPage(i)
                    sb.append("صفحه ${(i + 1).faNum()}: ${p.width.faNum()} × ${p.height.faNum()} pt\n")
                    p.close()
                }
                if (n > lim) sb.append("… و ${(n - lim).faNum()} صفحهٔ دیگر\n")
                sb.append("حجم فایل: ${bytesHuman(tmp.length())}")
                info = sb.toString()
                error = ""
                r.close()
                pfd.close()
            } catch (e: Exception) {
                error = "فایل خوانده نشد"
                info = ""
            }
        }
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        OutlinedButtonRow("انتخاب PDF", "لمس کنید") { picker.launch(arrayOf("application/pdf")) }
        Spacer(Modifier.height(12.dp))
        if (error.isNotEmpty()) ResultBox("خطا", error, Tb.red)
        else if (info.isEmpty()) ResultBox("نتیجه", "—", Tb.gold)
        else ResultBox("اطلاعات PDF", info, Tb.gold)
        Spacer(Modifier.height(8.dp))
        Text("اندازهٔ صفحه بر حسب pt است (۱ pt ≈ ۰٫۳۵ میلی‌متر). A4 برابر ۵۹۵ × ۸۴۲ است.", color = Tb.muted, fontSize = 11.sp)
    }
}

// ================= PDF به تصویر =================
@Composable
internal fun PdfToImgTool() {
    val context = LocalContext.current
    var file by remember { mutableStateOf<File?>(null) }
    var pageCount by remember { mutableIntStateOf(0) }
    var pageIdx by remember { mutableIntStateOf(1) }
    var status by remember { mutableStateOf("") }
    var outPng by remember { mutableStateOf<File?>(null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            try {
                val tmp = copyUriToCache(context, uri, "in_${System.currentTimeMillis()}.pdf")
                val pfd = ParcelFileDescriptor.open(tmp, ParcelFileDescriptor.MODE_READ_ONLY)
                val r = PdfRenderer(pfd)
                pageCount = r.pageCount
                r.close()
                pfd.close()
                file = tmp
                pageIdx = 1
                outPng = null
                status = ""
            } catch (e: Exception) {
                status = "فایل خوانده نشد"
                file = null
                pageCount = 0
            }
        }
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        OutlinedButtonRow("انتخاب PDF", if (file != null) "تعداد صفحات: ${pageCount.faNum()}" else "لمس کنید") {
            picker.launch(arrayOf("application/pdf"))
        }
        Spacer(Modifier.height(10.dp))
        if (file != null && pageCount > 0) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SegBtn("صفحهٔ قبل", false) { if (pageIdx > 1) { pageIdx--; outPng = null } }
                SegBtn("صفحهٔ بعد", false) { if (pageIdx < pageCount) { pageIdx++; outPng = null } }
            }
            Spacer(Modifier.height(8.dp))
            ResultBox("صفحه", "${pageIdx.faNum()} از ${pageCount.faNum()}", Tb.gold)
            Spacer(Modifier.height(10.dp))
            KeyBtn("ساخت تصویر PNG", Modifier.fillMaxWidth(), Tb.gold, Tb.bg) {
                try {
                    val pfd = ParcelFileDescriptor.open(file!!, ParcelFileDescriptor.MODE_READ_ONLY)
                    val r = PdfRenderer(pfd)
                    val page = r.openPage(pageIdx - 1)
                    val bmp = Bitmap.createBitmap(page.width * 2, page.height * 2, Bitmap.Config.ARGB_8888)
                    bmp.eraseColor(Color.WHITE)
                    val m2 = Matrix().apply { setScale(2f, 2f) }
                    page.render(bmp, null, m2, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    page.close()
                    r.close()
                    pfd.close()
                    val f = File(context.cacheDir, "page_${pageIdx}_${System.currentTimeMillis()}.png")
                    FileOutputStream(f).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
                    bmp.recycle()
                    outPng = f
                    status = "تصویر ساخته شد"
                } catch (e: Exception) {
                    status = "خطا: ${e.message}"
                }
            }
        }
        if (status.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            ResultBox("نتیجه", status, if (status.startsWith("خطا") || status.contains("خوانده نشد")) Tb.red else Tb.teal)
        }
        outPng?.let { f ->
            Spacer(Modifier.height(8.dp))
            ResultBox("حجم تصویر", bytesHuman(f.length()), Tb.muted)
            Spacer(Modifier.height(8.dp))
            OutlinedButtonRow("ذخیره / اشتراک‌گذاری تصویر", f.name) { shareLocalFile(context, f, "image/png", "PNG") }
        }
        Spacer(Modifier.height(10.dp))
        Text("هر صفحه با کیفیت نمایشی به PNG تبدیل می‌شود.", color = Tb.muted, fontSize = 11.sp)
    }
}

// ================= ادغام PDF =================
@Composable
internal fun PdfMergeTool() {
    val context = LocalContext.current
    var uris by remember { mutableStateOf<List<Uri>>(emptyList()) }
    var status by remember { mutableStateOf("") }
    var outFile by remember { mutableStateOf<File?>(null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetMultipleContents()) { list ->
        uris = list; outFile = null; status = ""
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        OutlinedButtonRow("انتخاب PDFها", if (uris.isEmpty()) "لمس کنید" else "${uris.size.faNum()} فایل انتخاب شد") {
            picker.launch("application/pdf")
        }
        Spacer(Modifier.height(10.dp))
        if (uris.isNotEmpty()) {
            KeyBtn("ادغام PDFها", Modifier.fillMaxWidth(), Tb.gold, Tb.bg) {
                try {
                    val doc = PdfDocument()
                    var pageNo = 1
                    var total = 0
                    var failed = 0
                    for (u in uris) {
                        if (total >= 40) break
                        val tmp = try { copyUriToCache(context, u, "merge_${System.currentTimeMillis()}_${pageNo}.pdf") } catch (_: Exception) { failed++; continue }
                        try {
                            val pfd = ParcelFileDescriptor.open(tmp, ParcelFileDescriptor.MODE_READ_ONLY)
                            val r = PdfRenderer(pfd)
                            val n = r.pageCount
                            for (i in 0 until n) {
                                if (total >= 40) break
                                val p = r.openPage(i)
                                val bmp = Bitmap.createBitmap(p.width * 2, p.height * 2, Bitmap.Config.ARGB_8888)
                                bmp.eraseColor(Color.WHITE)
                                val m2 = Matrix().apply { setScale(2f, 2f) }
                                p.render(bmp, null, m2, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                                p.close()
                                val page = doc.startPage(PdfDocument.PageInfo.Builder(595, 842, pageNo++).create())
                                page.canvas.drawColor(Color.WHITE)
                                drawFit(page.canvas, bmp, 595f, 842f, 0f)
                                doc.finishPage(page)
                                bmp.recycle()
                                total++
                            }
                            r.close()
                            pfd.close()
                        } catch (_: Exception) {
                            failed++
                        }
                    }
                    if (total == 0) {
                        doc.close()
                        status = "هیچ صفحه‌ای خوانده نشد"
                    } else {
                        val f = File(context.cacheDir, "merged_${System.currentTimeMillis()}.pdf")
                        FileOutputStream(f).use { doc.writeTo(it) }
                        doc.close()
                        outFile = f
                        status = "PDF با ${total.faNum()} صفحه ساخته شد" + if (failed > 0) " (${failed.faNum()} فایل خطا داشت)" else ""
                    }
                } catch (e: Exception) {
                    status = "خطا: ${e.message}"
                }
            }
        }
        if (status.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            ResultBox("نتیجه", status, Tb.teal)
        }
        outFile?.let { f ->
            Spacer(Modifier.height(8.dp))
            ResultBox("حجم فایل", bytesHuman(f.length()), Tb.muted)
            Spacer(Modifier.height(8.dp))
            OutlinedButtonRow("ذخیره / اشتراک‌گذاری PDF", f.name) { shareLocalFile(context, f, "application/pdf", "PDF") }
        }
        Spacer(Modifier.height(10.dp))
        Text("در این روش هر صفحه به تصویر تبدیل و در PDF جدید گذاشته می‌شود، پس متن قابل انتخاب نیست. حداکثر ۴۰ صفحه.", color = Tb.muted, fontSize = 11.sp)
    }
}
