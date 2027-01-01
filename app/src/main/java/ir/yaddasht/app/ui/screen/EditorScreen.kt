package ir.yaddasht.app.ui.screen

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import coil.compose.AsyncImage
import ir.yaddasht.app.NEW_NOTE_ID
import ir.yaddasht.app.data.Attachment
import ir.yaddasht.app.data.Note
import ir.yaddasht.app.data.NoteDao
import ir.yaddasht.app.reminder.LeadTime
import ir.yaddasht.app.reminder.ReminderScheduler
import ir.yaddasht.app.ui.theme.*
import ir.yaddasht.app.util.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

private enum class LockMode {
    Set,
    Unlock
}

private const val DOCX_CONTENT_TYPES = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types"><Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/><Default Extension="xml" ContentType="application/xml"/><Override PartName="/word/document.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml"/></Types>"""

private const val DOCX_RELS = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships"><Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="word/document.xml"/></Relationships>"""

private fun xmlEsc(s: String): String =
    s.replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")

private fun buildDocumentXml(title: String, body: String): String {
    val sb = StringBuilder()
    sb.append("<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>")
    sb.append("<w:document xmlns:w=\"http://schemas.openxmlformats.org/wordprocessingml/2006/main\"><w:body>")
    sb.append("<w:p><w:pPr><w:jc w:val=\"right\"/><w:rtl/></w:pPr><w:r><w:rPr><w:b/><w:sz w:val=\"44\"/><w:rtl/></w:rPr><w:t xml:space=\"preserve\">")
    sb.append(xmlEsc(title))
    sb.append("</w:t></w:r></w:p>")

    body.split("\n").forEach { line ->
        sb.append("<w:p><w:pPr><w:jc w:val=\"right\"/><w:rtl/></w:pPr><w:r><w:rPr><w:rtl/></w:rPr><w:t xml:space=\"preserve\">")
        sb.append(xmlEsc(line))
        sb.append("</w:t></w:r></w:p>")
    }

    sb.append("<w:sectPr/></w:body></w:document>")
    return sb.toString()
}

private fun safeName(s: String): String =
    s.take(24)
        .replace(Regex("[^\\p{L}\\p{N}_-]"), "_")
        .ifBlank { "note" }

private fun editorLaunchToolbox(context: Context) {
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

private fun readableOn(c: Color): Color {
    val lum = c.red * 0.299f + c.green * 0.587f + c.blue * 0.114f
    return if (lum > 0.6f) Color.Black else Color.White
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditorScreen(
    dao: NoteDao,
    noteId: Long,
    onBack: () -> Unit,
    onOpenDraw: (Long) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var realId by remember { mutableLongStateOf(noteId) }
    var ready by remember { mutableStateOf(noteId != NEW_NOTE_ID) }
    var note by remember { mutableStateOf<Note?>(null) }
    var lastSaved by remember { mutableStateOf<Note?>(null) }
    var attachments by remember { mutableStateOf<List<Attachment>>(emptyList()) }
    var pendingCameraFile by remember { mutableStateOf<File?>(null) }
    var showPaperStudio by remember { mutableStateOf(false) }
    var paperVersion by remember { mutableIntStateOf(0) }
    var confirmDelete by remember { mutableStateOf(false) }
    var viewerImage by remember { mutableStateOf<Attachment?>(null) }
    var pendingEditFiles by remember { mutableStateOf<List<File>>(emptyList()) }
    var editRotation by remember { mutableIntStateOf(0) }
    var editCropAspect by remember { mutableStateOf<Float?>(null) }
    var editCropFree by remember { mutableStateOf(false) }
    var editCropCenterX by remember { mutableStateOf(0.5f) }
    var editCropCenterY by remember { mutableStateOf(0.5f) }
    var editFreeWidth by remember { mutableStateOf(0.85f) }
    var editFreeHeight by remember { mutableStateOf(0.85f) }
    var editCropScale by remember { mutableStateOf(1f) }
    var editCropLock by remember { mutableStateOf(false) }
    var editMaxDimension by remember { mutableIntStateOf(0) }
    var editCustomWidth by remember { mutableStateOf("") }
    var editCustomHeight by remember { mutableStateOf("") }
    var preparedEditFile by remember { mutableStateOf<File?>(null) }
    var editBusy by remember { mutableStateOf(false) }

    fun advanceEditQueue() {
        pendingEditFiles = pendingEditFiles.drop(1)
        editRotation = 0
        editCropAspect = null
        editCropFree = false
        editCropCenterX = 0.5f
        editCropCenterY = 0.5f
        editFreeWidth = 0.85f
        editFreeHeight = 0.85f
        editCropScale = 1f
        editCropLock = false
        editMaxDimension = 0
        editCustomWidth = ""
        editCustomHeight = ""
        preparedEditFile = null
    }

    var showFocus by remember { mutableStateOf(false) }
    var showAi by remember { mutableStateOf(false) }
    var showExport by remember { mutableStateOf(false) }
    var lockMode by remember { mutableStateOf<LockMode?>(null) }
    var pass1 by remember { mutableStateOf("") }
    var pass2 by remember { mutableStateOf("") }
    var lockError by remember { mutableStateOf("") }
    var showRecoveryCode by remember { mutableStateOf<String?>(null) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showLeads by remember { mutableStateOf(false) }
    var pickedDate by remember { mutableLongStateOf(0L) }
    var leads by remember { mutableStateOf<Set<LeadTime>>(setOf(LeadTime.NONE, LeadTime.HOUR_1)) }
    var recorder by remember { mutableStateOf<MediaRecorder?>(null) }
    var recordingFile by remember { mutableStateOf<File?>(null) }
    var recordSeconds by remember { mutableIntStateOf(0) }

    var bodyFocused by remember { mutableStateOf(false) }

    val isLocked = note?.body?.let(NoteLock::isLocked) == true
    val isChecklist = note?.body?.let(Checklist::isChecklist) == true
    val baseIndex = note?.color ?: 0

    val paperConfig = remember(realId, baseIndex, paperVersion) {
        ThemeKit.getNotePaperOr(context, realId, baseIndex)
    }

    val baseConfig = remember(baseIndex) {
        paperConfigForIndex(baseIndex)
    }

    val paperTone = ThemeKit.contentColors(paperConfig)
    val paperInk = paperTone.onSurface
    val paperInkSoft = paperTone.muted
    val paperAccent = paperTone.accent

    val dictation = remember { ContinuousDictation(context.applicationContext) }
    var dictating by remember { mutableStateOf(false) }
    var pendingDictation by remember { mutableStateOf(false) }

    val committed by dictation.committed.collectAsState()
    val partial by dictation.partial.collectAsState()
    val dictationState by dictation.state.collectAsState()

    val rootView = LocalView.current

    DisposableEffect(dictating) {
        rootView.keepScreenOn = dictating
        onDispose {
            rootView.keepScreenOn = false
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            dictation.release()
        }
    }

    fun appendDictationText(text: String) {
        if (text.isBlank()) return

        val current = note?.body.orEmpty()
        note = (note ?: Note(id = realId)).copy(
            body = if (current.isBlank()) text else "$current\n$text"
        )
    }

    val dictationPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted && pendingDictation) {
            pendingDictation = false
            dictating = true
            dictation.start()
        } else if (!granted) {
            pendingDictation = false
            Toast.makeText(
                context,
                "بدون دسترسی میکروفون دیکته ممکن نیست",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    LaunchedEffect(dictationState) {
        val st = dictationState
        if (st is DictationState.Error && dictating) {
            val text = dictation.stop()
            appendDictationText(text)
            dictating = false
            Toast.makeText(context, st.message, Toast.LENGTH_SHORT).show()
        }
    }

    fun toggleDictation() {
        if (isLocked || pendingDictation) return

        if (dictating) {
            val text = dictation.stop()
            appendDictationText(text)
            dictating = false
        } else {
            if (!dictation.isAvailable) {
                Toast.makeText(context, "این دستگاه دیکته ندارد", Toast.LENGTH_SHORT).show()
                return
            }

            if (ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.RECORD_AUDIO
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                pendingDictation = true
                dictationPermission.launch(Manifest.permission.RECORD_AUDIO)
            } else {
                dictating = true
                dictation.start()
            }
        }
    }

    LaunchedEffect(ready, realId) {
        if (!ready) return@LaunchedEffect

        dao.observeNote(realId).collect { n ->
            if (note == null) note = n
            if (lastSaved == null) lastSaved = n
        }
    }

    LaunchedEffect(ready, realId) {
        if (!ready) return@LaunchedEffect

        dao.observeAttachments(realId).collect { attachments = it }
    }

    LaunchedEffect(ready) {
        if (!ready) return@LaunchedEffect

        snapshotFlow { note }
            .debounce(350)
            .collect { n ->
                val saved = lastSaved
                if (n != null && saved != null && n.copy(updatedAt = saved.updatedAt) != saved) {
                    val stamped = n.copy(updatedAt = System.currentTimeMillis())
                    lastSaved = stamped
                    withContext(Dispatchers.IO) {
                        dao.update(stamped)
                    }
                }
            }
    }

    LaunchedEffect(recorder != null) {
        if (recorder != null) {
            while (true) {
                delay(1000)
                recordSeconds++
            }
        }
    }

    val exit: () -> Unit = {
        scope.launch {
            if (dictating) {
                val text = dictation.stop()
                appendDictationText(text)
                dictating = false
            }

            val n = note
            if (n != null) {
                val count = withContext(Dispatchers.IO) {
                    dao.attachmentCount(n.id)
                }

                withContext(Dispatchers.IO) {
                    if (n.title.isBlank() && n.body.isBlank() && count == 0) {
                        dao.deleteById(n.id)
                    } else {
                        dao.update(n.copy(updatedAt = System.currentTimeMillis()))
                    }
                }
            }

            onBack()
        }
    }

    BackHandler(onBack = exit)

    val takePicture = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { ok ->
        val file = pendingCameraFile
        pendingCameraFile = null
        if (ok && file != null && file.length() > 0) {
            editRotation = 0
            editCropAspect = null
            editCropFree = false
            editCropCenterX = 0.5f
            editCropCenterY = 0.5f
            editFreeWidth = 0.85f
            editFreeHeight = 0.85f
            editCropScale = 1f
            editCropLock = false
            editMaxDimension = 0
            editCustomWidth = ""
            editCustomHeight = ""
            preparedEditFile = null
            pendingEditFiles = pendingEditFiles + file
        } else {
            file?.delete()
        }
    }

    val pickImages = rememberLauncherForActivityResult(
        ActivityResultContracts.GetMultipleContents()
    ) { uris ->
        queueImagesForEdit(context, scope, uris) { files ->
            if (files.isNotEmpty()) {
                editRotation = 0
                editCropAspect = null
                editCropFree = false
                editCropCenterX = 0.5f
                editCropCenterY = 0.5f
                editFreeWidth = 0.85f
                editFreeHeight = 0.85f
                editCropScale = 1f
                editCropLock = false
                editMaxDimension = 0
                editCustomWidth = ""
                editCustomHeight = ""
                preparedEditFile = null
                pendingEditFiles = pendingEditFiles + files
            }
        }
    }

    val pickDocs = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        val imageUris = uris.filter { uri ->
            context.contentResolver.getType(uri)?.startsWith("image/") == true
        }
        val otherUris = uris.filter { it !in imageUris }
        if (otherUris.isNotEmpty()) importUris(context, scope, dao, realId, otherUris)
        if (imageUris.isNotEmpty()) {
            queueImagesForEdit(context, scope, imageUris) { files ->
                if (files.isNotEmpty()) {
                    editRotation = 0
                    editCropAspect = null
                    editCropFree = false
                    editCropCenterX = 0.5f
                    editCropCenterY = 0.5f
                    editFreeWidth = 0.85f
                    editFreeHeight = 0.85f
                    editCropScale = 1f
                    editCropLock = false
                    editMaxDimension = 0
                    editCustomWidth = ""
                    editCustomHeight = ""
                    preparedEditFile = null
                    pendingEditFiles = pendingEditFiles + files
                }
            }
        }
    }

    val notifPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    fun startRecording() {
        val file = AttachmentStore.createAudioFile(context)
        val r = if (Build.VERSION.SDK_INT >= 31) MediaRecorder(context) else MediaRecorder()

        try {
            r.setAudioSource(MediaRecorder.AudioSource.MIC)
            r.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            r.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            r.setOutputFile(file.absolutePath)
            r.prepare()
            r.start()

            recorder = r
            recordingFile = file
            recordSeconds = 0
        } catch (_: Exception) {
            r.release()
            Toast.makeText(context, "ضبط شروع نشد", Toast.LENGTH_SHORT).show()
        }
    }

    fun stopRecording() {
        try {
            recorder?.stop()
        } catch (_: Exception) {
        }

        recorder?.release()
        recorder = null

        val f = recordingFile
        recordingFile = null

        if (f != null && f.length() > 2000) {
            scope.launch(Dispatchers.IO) {
                dao.insertAttachment(
                    Attachment(
                        noteId = realId,
                        fileName = f.name,
                        filePath = f.absolutePath,
                        mimeType = "audio/mp4",
                        isImage = false
                    )
                )
            }
        } else {
            f?.delete()
            Toast.makeText(context, "ضبط خیلی کوتاه بود", Toast.LENGTH_SHORT).show()
        }
    }

    val audioPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            startRecording()
        } else {
            Toast.makeText(
                context,
                "بدون دسترسی میکروفون ضبط ممکن نیست",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    fun micClick() {
        if (recorder != null) {
            stopRecording()
        } else if (ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
        ) {
            startRecording()
        } else {
            audioPermission.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    fun scheduleReminder(ts: Long, leadsSet: Set<LeadTime>) {
        val n = note ?: return
        note = n.copy(reminderAt = ts)

        ReminderScheduler.scheduleMulti(
            context,
            realId,
            n.title.ifBlank { "یادداشت" },
            ts,
            false,
            leadsSet
        )

        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            notifPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }

        Toast.makeText(
            context,
            "یادآور با ${leadsSet.size.fa()} هشدار تنظیم شد ⏰",
            Toast.LENGTH_SHORT
        ).show()
    }

    fun exportPdf() {
        val n = note ?: return
        val pdfNote = if (isLocked) n.copy(body = "🔒 این یادداشت قفل است") else n

        scope.launch(Dispatchers.IO) {
            val file = PdfExporter.exportNote(context, pdfNote)

            withContext(Dispatchers.Main) {
                if (file != null) {
                    sharePdf(context, file, n.title)
                } else {
                    Toast.makeText(context, "ساخت PDF ناموفق بود", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    fun exportWord() {
        val n = note ?: return

        scope.launch(Dispatchers.IO) {
            try {
                val dir = File(context.filesDir, "exports")
                if (!dir.exists()) dir.mkdirs()

                val file = File(dir, "yaddasht-${System.currentTimeMillis()}.docx")

                ZipOutputStream(FileOutputStream(file)).use { zip ->
                    zip.putNextEntry(ZipEntry("[Content_Types].xml"))
                    zip.write(DOCX_CONTENT_TYPES.toByteArray(Charsets.UTF_8))
                    zip.closeEntry()

                    zip.putNextEntry(ZipEntry("_rels/.rels"))
                    zip.write(DOCX_RELS.toByteArray(Charsets.UTF_8))
                    zip.closeEntry()

                    zip.putNextEntry(ZipEntry("word/document.xml"))
                    zip.write(
                        buildDocumentXml(
                            n.title.ifBlank { "بدون عنوان" },
                            n.body
                        ).toByteArray(Charsets.UTF_8)
                    )
                    zip.closeEntry()
                }

                if (file.length() == 0L) {
                    withContext(Dispatchers.Main) {
                        Toast.makeText(
                            context,
                            "خطا: فایل خالی ساخته شد!",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                    return@launch
                }

                val uri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    file
                )

                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    putExtra(Intent.EXTRA_SUBJECT, n.title.ifBlank { "یادداشت" })
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }

                withContext(Dispatchers.Main) {
                    context.startActivity(
                        Intent.createChooser(intent, "اشتراک‌گذاری فایل Word")
                    )
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    Toast.makeText(
                        context,
                        "خطا در ساخت Word: ${e.message}",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }
    }

    fun exportJsonNote() {
        val n = note ?: return

        scope.launch(Dispatchers.IO) {
            val atts = dao.attachmentsByNote(n.id)

            val json = JSONObject().apply {
                put("title", n.title)
                put("body", n.body)
                put("color", n.color)
                put("pinned", n.pinned)
                put("reminderAt", n.reminderAt)
                put("createdAt", n.createdAt)
                put("updatedAt", n.updatedAt)
                put(
                    "attachments",
                    JSONArray().apply {
                        atts.forEach { a ->
                            put(
                                JSONObject().apply {
                                    put("fileName", a.fileName)
                                    put("mimeType", a.mimeType)
                                    put("isImage", a.isImage)
                                }
                            )
                        }
                    }
                )
            }

            val dir = File(context.filesDir, "exports").apply {
                if (!exists()) mkdirs()
            }

            val file = File(dir, "${safeName(n.title)}.json")

            FileOutputStream(file).use { fos ->
                fos.write(json.toString(2).toByteArray(Charsets.UTF_8))
                fos.flush()
            }

            withContext(Dispatchers.Main) {
                shareBackupFile(context, file)
            }
        }
    }

    fun exportImage() {
        val n = note ?: return

        scope.launch(Dispatchers.IO) {
            try {
                val dir = File(context.filesDir, "exports")
                if (!dir.exists()) dir.mkdirs()

                val file = File(dir, "${safeName(n.title)}.png")
                val width = 1080
                val lineHeight = 60
                val padding = 60
                val titleSize = 64f
                val bodySize = 42f
                val dateSize = 32f

                val lines = if (isLocked) {
                    listOf("🔒 این یادداشت قفل است")
                } else {
                    n.body.split("\n")
                }

                val totalLines = lines.size.coerceAtMost(30)
                val height = (padding + 100 + 40 + totalLines * lineHeight + 80 + padding)
                    .coerceAtLeast(800)

                val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(bitmap)

                val bgColor = EditorPaperColors.getOrElse(n.color) { EditorPaperColors[0] }
                canvas.drawColor(bgColor.toArgb())

                val titlePaint = Paint().apply {
                    color = 0xFF2D2D2D.toInt()
                    textSize = titleSize
                    isFakeBoldText = true
                    textAlign = Paint.Align.RIGHT
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                }

                canvas.drawText(
                    n.title.ifBlank { "بدون عنوان" },
                    (width - padding).toFloat(),
                    (padding + titleSize).toFloat(),
                    titlePaint
                )

                val linePaint = Paint().apply {
                    color = 0xFFFFB74D.toInt()
                    strokeWidth = 4f
                }

                val lineY = padding + titleSize + 30f
                canvas.drawLine(
                    padding.toFloat(),
                    lineY,
                    (width - padding).toFloat(),
                    lineY,
                    linePaint
                )

                val bodyPaint = Paint().apply {
                    color = 0xFF3D3D3D.toInt()
                    textSize = bodySize
                    textAlign = Paint.Align.RIGHT
                }

                var y = lineY + 50f
                for (line in lines.take(30)) {
                    canvas.drawText(
                        line.ifEmpty { " " },
                        (width - padding).toFloat(),
                        y,
                        bodyPaint
                    )
                    y += lineHeight
                }

                val datePaint = Paint().apply {
                    color = 0xFF888888.toInt()
                    textSize = dateSize
                    textAlign = Paint.Align.LEFT
                }

                val dateStr = SimpleDateFormat("yyyy/MM/dd HH:mm", Locale.US)
                    .format(Date(n.updatedAt))

                canvas.drawText(
                    dateStr,
                    padding.toFloat(),
                    (height - padding).toFloat(),
                    datePaint
                )

                file.outputStream().use { out ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                }

                bitmap.recycle()

                withContext(Dispatchers.Main) {
                    val uri = FileProvider.getUriForFile(
                        context,
                        "${context.packageName}.fileprovider",
                        file
                    )

                    val intent = Intent(Intent.ACTION_SEND).apply {
                        type = "image/png"
                        putExtra(Intent.EXTRA_STREAM, uri)
                        putExtra(Intent.EXTRA_SUBJECT, n.title.ifBlank { "یادداشت" })
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }

                    context.startActivity(
                        Intent.createChooser(intent, "اشتراک‌گذاری عکس یادداشت")
                    )
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    Toast.makeText(
                        context,
                        "خطا در ساخت عکس: ${e.message}",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        if (noteId == NEW_NOTE_ID) {
            realId = withContext(Dispatchers.IO) {
                dao.insert(Note())
            }

            val activity = context as? Activity

            if (activity?.intent?.getBooleanExtra("auto_camera", false) == true) {
                val file = AttachmentStore.createCameraFile(context)
                pendingCameraFile = file

                val uri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    file
                )

                takePicture.launch(uri)
                activity.intent.removeExtra("auto_camera")
            }

            if (activity?.intent?.getBooleanExtra("auto_dictation", false) == true) {
                toggleDictation()
                activity.intent.removeExtra("auto_dictation")
            }
        }

        ready = true
        delay(600)

        if (note == null) {
            val n = withContext(Dispatchers.IO) {
                dao.allNotesSync().firstOrNull { it.id == realId }
            }

            if (n != null) {
                note = n
                if (lastSaved == null) lastSaved = n
            }
        }
    }

    val titleFontSize by animateFloatAsState(
        targetValue = if (bodyFocused) 15f else 26f,
        animationSpec = tween(180),
        label = "titleFontSize"
    )

    val titleVerticalPadding by animateDpAsState(
        targetValue = if (bodyFocused) 2.dp else 8.dp,
        animationSpec = tween(180),
        label = "titlePadding"
    )

    val titleSpacerHeight by animateDpAsState(
        targetValue = if (bodyFocused) 2.dp else 6.dp,
        animationSpec = tween(180),
        label = "titleSpacer"
    )

    Scaffold(
        containerColor = DeepGreen,
        contentWindowInsets = WindowInsets.safeDrawing
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = exit) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowBack,
                        "بازگشت",
                        tint = PaperWhite
                    )
                }

                Text(
                    if (isLocked) "🔒 یادداشت محرمانه" else "یادداشت",
                    fontFamily = LalezarFont,
                    fontSize = 20.sp,
                    color = PaperWhite,
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 4.dp)
                )

                IconButton(onClick = {
                    note = (note ?: Note(id = realId)).copy(
                        pinned = !(note?.pinned ?: false)
                    )
                }) {
                    Icon(
                        Icons.Filled.PushPin,
                        "سنجاق",
                        tint = if (note?.pinned == true) Saffron else Color(0xFF5E8077)
                    )
                }

                IconButton(onClick = { showExport = true }) {
                    Icon(
                        Icons.Filled.Share,
                        "ارسال و خروجی",
                        tint = PaperWhite
                    )
                }

                IconButton(onClick = { confirmDelete = true }) {
                    Icon(
                        Icons.Filled.Delete,
                        "حذف",
                        tint = Brick
                    )
                }
            }

            Row(
                Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ToolChip(
                    emoji = "🔒",
                    label = if (isLocked) "باز کن" else "قفل"
                ) {
                    lockError = ""
                    pass1 = ""
                    pass2 = ""
                    lockMode = if (isLocked) LockMode.Unlock else LockMode.Set
                }

                ToolChip("⏰", "یادآور") {
                    showDatePicker = true
                }

                ToolChip(
                    "✅",
                    if (isChecklist) "خروج از چک‌لیست" else "چک‌لیست"
                ) {
                    if (!isLocked) {
                        note?.let { n ->
                            note = n.copy(
                                body = if (isChecklist) {
                                    Checklist.fromChecklist(n.body)
                                } else {
                                    Checklist.toChecklist(n.body)
                                }
                            )
                        }
                    }
                }

                ToolChip(
                    if (dictating) "🛑" else "🗣️",
                    if (dictating) "توقف دیکته" else "دیکته"
                ) {
                    toggleDictation()
                }

                ToolChip("🧰", "جعبه‌ابزار") {
                    editorLaunchToolbox(context)
                }

                ToolChip("🎨", "کاغذ") {
                    showPaperStudio = true
                }

                ToolChip("✒️", "تمرکز") {
                    if (!isLocked && !isChecklist) showFocus = true
                }

                ToolChip("🤖", "هوش مصنوعی") {
                    showAi = true
                }
            }

            Column(
                Modifier
                    .weight(1f)
                    .padding(horizontal = 16.dp)
            ) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .clip(RoundedCornerShape(22.dp))
                ) {
                    ThemeBackground(
                        config = paperConfig,
                        modifier = Modifier.matchParentSize()
                    )

                    Column(
                        Modifier
                            .fillMaxSize()
                            .padding(16.dp)
                    ) {
                        val rem = note?.reminderAt ?: 0

                        if (rem > System.currentTimeMillis()) {
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(paperAccent.copy(alpha = .28f))
                                    .padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "⏰ یادآور: " +
                                        FaDate.full(rem) +
                                        " – " +
                                        SimpleDateFormat("HH:mm", Locale.US).format(Date(rem)),
                                    fontSize = 12.sp,
                                    color = paperInk,
                                    modifier = Modifier.weight(1f)
                                )

                                Icon(
                                    Icons.Filled.Close,
                                    "لغو یادآور",
                                    tint = Brick,
                                    modifier = Modifier
                                        .size(20.dp)
                                        .clickable {
                                            note = note?.copy(reminderAt = 0)
                                            ReminderScheduler.cancelAll(context, realId, false)
                                        }
                                )
                            }

                            Spacer(Modifier.height(10.dp))
                        }

                        BasicTextField(
                            value = note?.title.orEmpty(),
                            onValueChange = {
                                note = (note ?: Note(id = realId)).copy(title = it)
                            },
                            singleLine = true,
                            textStyle = TextStyle(
                                fontFamily = LalezarFont,
                                fontSize = titleFontSize.sp,
                                color = paperInk,
                                textDirection = TextDirection.Rtl
                            ),
                            cursorBrush = SolidColor(paperAccent),
                            decorationBox = { inner ->
                                Box(
                                    Modifier.fillMaxWidth(),
                                    contentAlignment = Alignment.CenterStart
                                ) {
                                    if (note?.title.isNullOrBlank()) {
                                        Text(
                                            "عنوان یادداشت",
                                            style = TextStyle(
                                                fontFamily = LalezarFont,
                                                fontSize = (titleFontSize - 2f).coerceAtLeast(12f).sp,
                                                color = paperInkSoft,
                                                textDirection = TextDirection.Rtl
                                            )
                                        )
                                    }
                                    inner()
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = titleVerticalPadding)
                        )

                        Spacer(Modifier.height(titleSpacerHeight))

                        if (!isLocked && attachments.isNotEmpty()) {
                            AttachmentsSection(
                                attachments = attachments,
                                ink = paperInk,
                                inkSoft = paperInkSoft,
                                accent = paperAccent,
                                onImageClick = { viewerImage = it },
                                onDocumentClick = { openAttachment(context, it) },
                                onShare = { shareAttachment(context, it) },
                                onDelete = { att ->
                                    scope.launch(Dispatchers.IO) {
                                        dao.deleteAttachment(att)
                                        File(att.filePath).delete()
                                    }
                                }
                            )

                            Spacer(Modifier.height(10.dp))
                        }

                        if (dictating) {
                            val state = dictationState
                            val live = when {
                                partial.isNotBlank() && committed.isNotBlank() -> "$committed\n$partial"
                                partial.isNotBlank() -> partial
                                else -> committed
                            }

                            val statusText = when (state) {
                                is DictationState.Hearing -> "دارم می‌شنوم…"
                                is DictationState.Restarting -> "در حال اتصال مجدد…"
                                is DictationState.Listening -> "آماده‌ی شنیدن…"
                                is DictationState.Error -> state.message
                                is DictationState.Idle -> "…"
                            }

                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(paperAccent.copy(alpha = .22f))
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("🎙️", fontSize = 16.sp)
                                Spacer(Modifier.width(8.dp))

                                Column(Modifier.weight(1f)) {
                                    Text(
                                        statusText,
                                        fontSize = 11.sp,
                                        color = paperInkSoft
                                    )

                                    Text(
                                        live.ifBlank {
                                            "هر وقت خواستی 🛑 بزن؛ خودش وصل می‌ماند."
                                        },
                                        fontSize = 13.sp,
                                        color = paperInk,
                                        maxLines = 3,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            Spacer(Modifier.height(8.dp))
                        }

                        when {
                            isLocked -> {
                                LockedBox(
                                    ink = paperInk,
                                    inkSoft = paperInkSoft
                                ) {
                                    lockError = ""
                                    pass1 = ""
                                    lockMode = LockMode.Unlock
                                }
                            }

                            isChecklist && note != null -> {
                                ChecklistEditor(
                                    note = note!!,
                                    ink = paperInk,
                                    inkSoft = paperInkSoft,
                                    accent = paperAccent,
                                    onChange = { note = it }
                                )
                            }

                            else -> {
                                BasicTextField(
                                    value = note?.body.orEmpty(),
                                    onValueChange = {
                                        note = (note ?: Note(id = realId)).copy(body = it)
                                    },
                                    textStyle = TextStyle(
                                        fontFamily = VazirFont,
                                        fontSize = 15.sp,
                                        color = paperInk,
                                        lineHeight = 28.sp,
                                        letterSpacing = 0.2.sp,
                                        textAlign = TextAlign.Start,
                                        textDirection = TextDirection.Rtl
                                    ),
                                    cursorBrush = SolidColor(paperAccent),
                                    decorationBox = { inner ->
                                        Box(Modifier.fillMaxSize()) {
                                            if (note?.body.isNullOrBlank()) {
                                                Text(
                                                    "اینجا بنویس یا از «دیکته» و «چک‌لیست» استفاده کن",
                                                    style = TextStyle(
                                                        fontSize = 15.sp,
                                                        color = paperInkSoft,
                                                        textDirection = TextDirection.Rtl
                                                    )
                                                )
                                            }
                                            inner()
                                        }
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .weight(1f)
                                        .verticalScroll(rememberScrollState())
                                        .onFocusChanged { bodyFocused = it.isFocused }
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(24.dp))
            }

            Column(
                Modifier
                    .fillMaxWidth()
                    .background(DeepGreen)
            ) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (recorder != null) {
                            RecordStopPill(recordSeconds, ::stopRecording)
                        } else {
                            AttachButton(
                                text = "صدا",
                                icon = Icons.Filled.Mic,
                                modifier = Modifier.weight(1f),
                                onClick = ::micClick
                            )
                        }

                        AttachButton(
                            text = "دوربین",
                            icon = Icons.Filled.CameraAlt,
                            modifier = Modifier.weight(1f)
                        ) {
                            val file = AttachmentStore.createCameraFile(context)
                            pendingCameraFile = file

                            val uri = FileProvider.getUriForFile(
                                context,
                                "${context.packageName}.fileprovider",
                                file
                            )

                            takePicture.launch(uri)
                        }

                        AttachButton(
                            text = "گالری",
                            icon = Icons.Filled.Image,
                            modifier = Modifier.weight(1f)
                        ) {
                            pickImages.launch("image/*")
                        }
                    }

                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AttachButton(
                            text = "فایل",
                            icon = Icons.Filled.AttachFile,
                            modifier = Modifier.weight(1f)
                        ) {
                            pickDocs.launch(arrayOf("*/*"))
                        }

                        AttachButton(
                            text = "نقاشی",
                            icon = Icons.Filled.Brush,
                            modifier = Modifier.weight(1f)
                        ) {
                            onOpenDraw(realId)
                        }
                    }
                }
            }
        }
    }

    if (showExport && note != null) {
        val n = note!!

        AlertDialog(
            onDismissRequest = { showExport = false },
            title = {
                Text(
                    "📤 ارسال / خروجی",
                    fontFamily = LalezarFont,
                    fontSize = 22.sp,
                    color = Saffron
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ExportItem("📤 اشتراک متن یادداشت") {
                        shareNoteText(
                            context,
                            n.title,
                            if (isLocked) "🔒 (محتوا قفل است)" else n.body
                        )
                        showExport = false
                    }

                    ExportItem("📄 خروجی PDF") {
                        if (!isLocked) exportPdf()
                        showExport = false
                    }

                    ExportItem("📝 خروجی Word") {
                        if (!isLocked) exportWord()
                        showExport = false
                    }

                    ExportItem("🧾 خروجی JSON") {
                        exportJsonNote()
                        showExport = false
                    }

                    ExportItem("🖼️ خروجی عکس") {
                        if (!isLocked) exportImage()
                        showExport = false
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showExport = false }) {
                    Text("بستن", color = Saffron, fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = {
                Text("حذف یادداشت؟", fontFamily = LalezarFont, fontSize = 20.sp)
            },
            text = {
                Text(
                    "«${note?.title?.ifBlank { "بدون عنوان" } ?: "بدون عنوان"}» " +
                        "به سطل زباله می‌رود و تا ۳۰ روز قابل بازیابی است."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmDelete = false
                        val n = note

                        scope.launch {
                            if (n != null) {
                                withContext(Dispatchers.IO) {
                                    ReminderScheduler.cancel(context, n.id, false)
                                    dao.trashById(n.id, System.currentTimeMillis())
                                }
                            }
                            onBack()
                        }
                    }
                ) {
                    Text("حذف", color = Brick, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) {
                    Text("انصراف")
                }
            }
        )
    }

    lockMode?.let { mode ->
        AlertDialog(
            onDismissRequest = { lockMode = null },
            title = {
                Text(
                    if (mode == LockMode.Set) "🔒 گذاشتن رمز" else "🔓 باز کردن قفل",
                    fontFamily = LalezarFont,
                    fontSize = 20.sp
                )
            },
            text = {
                Column {
                    OutlinedTextField(
                        value = pass1,
                        onValueChange = { pass1 = it },
                        label = {
                            Text(
                                if (mode == LockMode.Unlock) {
                                    "رمز یا کد بازیابی"
                                } else {
                                    "رمز عبور"
                                }
                            )
                        },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (mode == LockMode.Set) {
                        Spacer(Modifier.height(8.dp))

                        OutlinedTextField(
                            value = pass2,
                            onValueChange = { pass2 = it },
                            label = { Text("تکرار رمز") },
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    if (lockError.isNotBlank()) {
                        Spacer(Modifier.height(8.dp))
                        Text(lockError, color = Brick, fontSize = 12.sp)
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        when (mode) {
                            LockMode.Set -> {
                                when {
                                    pass1.length < 4 -> {
                                        lockError = "رمز حداقل ۴ کاراکتر باشد"
                                    }

                                    pass1 != pass2 -> {
                                        lockError = "تکرار رمز یکسان نیست"
                                    }

                                    note?.body.isNullOrBlank() -> {
                                        lockError = "یادداشت خالی است!"
                                    }

                                    else -> {
                                        val original = note!!.body
                                        val code = Recovery.genCode()

                                        note = note?.copy(
                                            body = NoteLock.lock(original, pass1)
                                        )

                                        Recovery.saveBackup(context, realId, code, original)

                                        lockMode = null
                                        showRecoveryCode = code

                                        Toast.makeText(
                                            context,
                                            "یادداشت قفل شد 🔒",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                }
                            }

                            LockMode.Unlock -> {
                                val unlocked = note?.body?.let {
                                    NoteLock.unlock(it, pass1)
                                }

                                if (unlocked != null) {
                                    note = note?.copy(body = unlocked)
                                    lockMode = null
                                } else {
                                    val rec = Recovery.tryRecover(context, realId, pass1)

                                    if (rec != null) {
                                        note = note?.copy(body = rec)
                                        lockMode = null

                                        Toast.makeText(
                                            context,
                                            "با کد بازیابی باز شد 🔑",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    } else {
                                        lockError = "رمز یا کد بازیابی اشتباه است! ❌"
                                    }
                                }
                            }
                        }
                    }
                ) {
                    Text("تأیید", color = Saffron, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { lockMode = null }) {
                    Text("انصراف")
                }
            }
        )
    }

    showRecoveryCode?.let { code ->
        AlertDialog(
            onDismissRequest = { showRecoveryCode = null },
            title = {
                Text("🔑 کد بازیابی", fontFamily = LalezarFont, fontSize = 20.sp)
            },
            text = {
                Column {
                    Text(
                        "این کد را جای امن بنویس! اگه روزی رمزت را فراموش کردی، " +
                            "با همین کد می‌تونی یادداشت را باز کنی:"
                    )

                    Spacer(Modifier.height(12.dp))

                    Text(
                        code,
                        fontFamily = LalezarFont,
                        fontSize = 30.sp,
                        color = Saffron,
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Center
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showRecoveryCode = null }) {
                    Text("ذخیره کردم ✅", color = Saffron, fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    if (showDatePicker) {
        YadavarDatePickerDialog(
            onConfirm = {
                pickedDate = it
                showDatePicker = false
                showLeads = true
            },
            onDismiss = {
                showDatePicker = false
            }
        )
    }

    if (showLeads) {
        AlertDialog(
            onDismissRequest = { showLeads = false },
            title = {
                Text(
                    "🔔 هشدارهای یادآور",
                    fontFamily = LalezarFont,
                    fontSize = 18.sp
                )
            },
            text = {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    LeadTime.values().forEach { lead ->
                        LeadToggleChip(
                            lead.label,
                            leads.contains(lead)
                        ) {
                            leads = if (leads.contains(lead)) {
                                leads - lead
                            } else {
                                leads + lead
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        scheduleReminder(pickedDate, leads)
                        showLeads = false
                    }
                ) {
                    Text("تنظیم ⏰", color = Saffron, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showLeads = false }) {
                    Text("انصراف")
                }
            }
        )
    }

    viewerImage?.let { att ->
        Dialog(onDismissRequest = { viewerImage = null }) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color(0xFF06100E))
            ) {
                AsyncImage(
                    model = File(att.filePath),
                    contentDescription = att.fileName,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )

                IconButton(
                    onClick = { viewerImage = null },
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp)
                ) {
                    Icon(
                        Icons.Filled.Close,
                        "بستن",
                        tint = Color.White
                    )
                }

                IconButton(
                    onClick = { shareAttachment(context, att) },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(10.dp)
                ) {
                    Icon(
                        Icons.Filled.Share,
                        "ارسال",
                        tint = Saffron
                    )
                }
            }
        }
    }

    val editSource = pendingEditFiles.firstOrNull()
    if (editSource != null) {
        var previewBase by remember(editSource) { mutableStateOf<Bitmap?>(null) }
        var dragMode by remember(editSource) { mutableIntStateOf(0) }
        var dragAspect by remember(editSource) { mutableStateOf(1f) }
        LaunchedEffect(editSource) {
            previewBase = withContext(Dispatchers.IO) {
                ImageEditHelper.loadNormalizedBitmap(editSource, 1400)
            }
        }
        val previewRotated = remember(previewBase, editRotation) {
            previewBase?.let { ImageEditHelper.rotateForPreview(it, editRotation) }
        }
        val sourceDims = remember(editSource) { ImageEditHelper.sourceDimensions(editSource) }
        val rotatedDims = if (editRotation % 180 != 0) sourceDims.second to sourceDims.first else sourceDims

        val customWidth = ImageEditHelper.normalizeDigits(editCustomWidth).filter { it.isDigit() }.toIntOrNull() ?: 0
        val customHeight = ImageEditHelper.normalizeDigits(editCustomHeight).filter { it.isDigit() }.toIntOrNull() ?: 0
        val customValid = (customWidth == 0 || customWidth in 16..8000) &&
            (customHeight == 0 || customHeight in 16..8000)
        val cropActive = editCropFree || editCropAspect != null
        val currentSpec = ImageEditSpec(
            rotationDegrees = editRotation,
            cropAspect = if (editCropFree) null else editCropAspect,
            cropCenterX = editCropCenterX,
            cropCenterY = editCropCenterY,
            cropScale = editCropScale,
            useFreeCrop = editCropFree,
            freeCropWidthFraction = editFreeWidth,
            freeCropHeightFraction = editFreeHeight,
            maxDimension = if (customWidth > 0 || customHeight > 0) 0 else editMaxDimension,
            targetWidth = customWidth,
            targetHeight = customHeight
        )
        val outputDims = if (rotatedDims.first > 0) {
            ImageEditHelper.outputDimensions(rotatedDims.first, rotatedDims.second, currentSpec)
        } else {
            0 to 0
        }
        val preparedFile = preparedEditFile
        val dlgBg = Color(0xFF10231C)
        val dlgText = Color(0xFFFAF5E8)
        val dlgMuted = Color(0xFFB9CFC2)
        val dlgError = Color(0xFFFF9D94)

        fun discardPrepared() {
            preparedEditFile?.delete()
            preparedEditFile = null
        }

        Dialog(
            onDismissRequest = {
                if (!editBusy) {
                    discardPrepared()
                    editSource.delete()
                    advanceEditQueue()
                }
            },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = dlgBg,
                contentColor = dlgText,
                modifier = Modifier.fillMaxWidth().padding(12.dp)
            ) {
                Column(
                    Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp)
                ) {
                    Text("✏️ ویرایش عکس", fontFamily = LalezarFont, fontSize = 22.sp, color = dlgText)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "عکس را بچرخانید، جای برش را با کشیدن روی عکس یا لغزنده‌ها تنظیم کنید و اندازهٔ خروجی را ببینید؛ اصل عکس تغییری نمی‌کند و نتیجه فقط پس از آماده‌سازی موفق به یادداشت اضافه می‌شود.",
                        fontSize = 13.sp,
                        color = dlgMuted,
                        lineHeight = 20.sp
                    )
                    if (pendingEditFiles.size > 1) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "پس از این عکس، ${pendingEditFiles.size - 1} عکس دیگر در صف ویرایش است.",
                            fontSize = 12.sp,
                            color = dlgMuted
                        )
                    }
                    Spacer(Modifier.height(14.dp))

                    if (preparedFile != null) {
                        Text("خروجی آماده است", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = dlgText)
                        Spacer(Modifier.height(8.dp))
                        Box(
                            Modifier.fillMaxWidth().height(260.dp).clip(RoundedCornerShape(14.dp)).background(Color.Black),
                            contentAlignment = Alignment.Center
                        ) {
                            AsyncImage(
                                model = preparedFile,
                                contentDescription = "خروجی آمادهٔ عکس",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        val preparedDims = remember(preparedFile) { ImageEditHelper.fileDimensions(preparedFile) }
                        val rawSize = if (preparedFile.length() >= 1024 * 1024) {
                            String.format(Locale.US, "%.1f", preparedFile.length() / 1048576.0) + " مگابایت"
                        } else {
                            "${((preparedFile.length() + 512) / 1024).toInt()} کیلوبایت"
                        }
                        val sizeFa = rawSize.map { ch -> if (ch.isDigit()) ('۰' + (ch - '0')) else ch }.joinToString("")
                        Text(
                            "ابعاد خروجی: ${preparedDims.first.fa()} × ${preparedDims.second.fa()} پیکسل • حجم فایل: $sizeFa",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = Saffron
                        )
                        if (editBusy) {
                            Spacer(Modifier.height(10.dp))
                            LinearProgressIndicator(Modifier.fillMaxWidth(), color = Saffron)
                        }
                        Spacer(Modifier.height(14.dp))
                        Button(
                            onClick = {
                                editBusy = true
                                scope.launch(Dispatchers.IO) {
                                    dao.insertAttachment(
                                        Attachment(
                                            noteId = realId,
                                            fileName = preparedFile.name,
                                            filePath = preparedFile.absolutePath,
                                            mimeType = "image/jpeg",
                                            isImage = true
                                        )
                                    )
                                    editSource.delete()
                                    withContext(Dispatchers.Main) {
                                        editBusy = false
                                        preparedEditFile = null
                                        Toast.makeText(context, "عکس به یادداشت اضافه شد ✔", Toast.LENGTH_SHORT).show()
                                        advanceEditQueue()
                                    }
                                }
                            },
                            enabled = !editBusy,
                            modifier = Modifier.fillMaxWidth().height(56.dp)
                        ) { Text("افزودن همین عکس به یادداشت ✔", fontSize = 16.sp, fontWeight = FontWeight.Bold) }
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = { if (!editBusy) discardPrepared() },
                            enabled = !editBusy,
                            modifier = Modifier.fillMaxWidth().height(52.dp)
                        ) { Text("بازگشت به ویرایش", fontSize = 15.sp, color = dlgText) }
                    } else {
                        Box(
                            Modifier.fillMaxWidth().height(280.dp).clip(RoundedCornerShape(14.dp)).background(Color.Black)
                                .then(
                                    if (cropActive && !editBusy) {
                                        Modifier.pointerInput(previewRotated, editRotation) {
                                            detectDragGestures(
                                                onDragStart = { offset ->
                                                    dragMode = 0
                                                    val bmp0 = previewRotated
                                                    if (bmp0 != null) {
                                                        fun ad(v: Float): Float = if (v < 0f) -v else v
                                                        val rect0 = ImageEditHelper.computeCropRect(
                                                            bmp0.width,
                                                            bmp0.height,
                                                            ImageEditSpec(
                                                                cropAspect = if (editCropFree) null else editCropAspect,
                                                                cropCenterX = editCropCenterX,
                                                                cropCenterY = editCropCenterY,
                                                                useFreeCrop = editCropFree,
                                                                freeCropWidthFraction = editFreeWidth,
                                                                freeCropHeightFraction = editFreeHeight,
                                                                cropScale = editCropScale
                                                            )
                                                        )
                                                        val bw0 = bmp0.width.toFloat()
                                                        val bh0 = bmp0.height.toFloat()
                                                        val sc0 = minOf(size.width / bw0, size.height / bh0)
                                                        val offX0 = (size.width - bw0 * sc0) / 2f
                                                        val offY0 = (size.height - bh0 * sc0) / 2f
                                                        val l0 = offX0 + rect0.left * sc0
                                                        val t0 = offY0 + rect0.top * sc0
                                                        val r0 = offX0 + rect0.right * sc0
                                                        val b0 = offY0 + rect0.bottom * sc0
                                                        val tol = 36.dp.toPx()
                                                        val nearL = ad(offset.x - l0) <= tol
                                                        val nearR = ad(offset.x - r0) <= tol
                                                        val nearT = ad(offset.y - t0) <= tol
                                                        val nearB = ad(offset.y - b0) <= tol
                                                        val inX = offset.x in l0..r0
                                                        val inY = offset.y in t0..b0
                                                        dragAspect = if (rect0.height() > 0) rect0.width().toFloat() / rect0.height().toFloat() else 1f
                                                        dragMode = when {
                                                            nearL && nearT && inX && inY -> 5
                                                            nearR && nearT && inX && inY -> 6
                                                            nearL && nearB && inX && inY -> 7
                                                            nearR && nearB && inX && inY -> 8
                                                            nearL && inY -> 1
                                                            nearR && inY -> 2
                                                            nearT && inX -> 3
                                                            nearB && inX -> 4
                                                            else -> 0
                                                        }
                                                    }
                                                },
                                                onDragEnd = { dragMode = 0 },
                                                onDragCancel = { dragMode = 0 },
                                                onDrag = { change, dragAmount ->
                                                    change.consume()
                                                    val bmp = previewRotated
                                                    if (bmp != null) {
                                                        val bw = bmp.width.toFloat()
                                                        val bh = bmp.height.toFloat()
                                                        val dispScale = minOf(size.width / bw, size.height / bh)
                                                        val dispW = bw * dispScale
                                                        val dispH = bh * dispScale
                                                        if (dispW > 0f && dispH > 0f) {
                                                            val dFx = dragAmount.x / dispW
                                                            val dFy = dragAmount.y / dispH
                                                            val rect = ImageEditHelper.computeCropRect(
                                                                bmp.width,
                                                                bmp.height,
                                                                ImageEditSpec(
                                                                    cropAspect = if (editCropFree) null else editCropAspect,
                                                                    cropCenterX = editCropCenterX,
                                                                    cropCenterY = editCropCenterY,
                                                                    useFreeCrop = editCropFree,
                                                                    freeCropWidthFraction = editFreeWidth,
                                                                    freeCropHeightFraction = editFreeHeight,
                                                                    cropScale = editCropScale
                                                                )
                                                            )
                                                            var l = rect.left / bw
                                                            var t = rect.top / bh
                                                            var r = rect.right / bw
                                                            var b = rect.bottom / bh
                                                            if (dragMode == 0) {
                                                                val wf = r - l
                                                                val hf = b - t
                                                                editCropCenterX = (editCropCenterX + dFx).coerceIn(wf / 2f, 1f - wf / 2f)
                                                                editCropCenterY = (editCropCenterY + dFy).coerceIn(hf / 2f, 1f - hf / 2f)
                                                            } else {
                                                                when (dragMode) {
                                                                    1 -> l = (l + dFx).coerceIn(0f, r - 0.05f)
                                                                    2 -> r = (r + dFx).coerceIn(l + 0.05f, 1f)
                                                                    3 -> t = (t + dFy).coerceIn(0f, b - 0.05f)
                                                                    4 -> b = (b + dFy).coerceIn(t + 0.05f, 1f)
                                                                    5 -> { l = (l + dFx).coerceIn(0f, r - 0.05f); t = (t + dFy).coerceIn(0f, b - 0.05f) }
                                                                    6 -> { r = (r + dFx).coerceIn(l + 0.05f, 1f); t = (t + dFy).coerceIn(0f, b - 0.05f) }
                                                                    7 -> { l = (l + dFx).coerceIn(0f, r - 0.05f); b = (b + dFy).coerceIn(t + 0.05f, 1f) }
                                                                    8 -> { r = (r + dFx).coerceIn(l + 0.05f, 1f); b = (b + dFy).coerceIn(t + 0.05f, 1f) }
                                                                }
                                                                val cx = (l + r) / 2f
                                                                val cy = (t + b) / 2f
                                                                val enforce = !editCropFree || editCropLock
                                                                if (enforce) {
                                                                    val a = if (!editCropFree) (editCropAspect ?: dragAspect) else dragAspect
                                                                    if (a > 0f) {
                                                                        var wf = r - l
                                                                        var hf = b - t
                                                                        if (dragMode == 3 || dragMode == 4) {
                                                                            wf = (hf * a * bh / bw).coerceIn(0.05f, 1f)
                                                                            hf = wf * bw / (a * bh)
                                                                        } else {
                                                                            hf = (wf * bw / (a * bh)).coerceIn(0.05f, 1f)
                                                                            wf = hf * a * bh / bw
                                                                        }
                                                                        when (dragMode) {
                                                                            1 -> l = r - wf
                                                                            2 -> r = l + wf
                                                                            3 -> { t = b - hf; l = cx - wf / 2f; r = cx + wf / 2f }
                                                                            4 -> { b = t + hf; l = cx - wf / 2f; r = cx + wf / 2f }
                                                                            5 -> { l = r - wf; t = b - hf }
                                                                            6 -> { r = l + wf; t = b - hf }
                                                                            7 -> { l = r - wf; b = t + hf }
                                                                            8 -> { r = l + wf; b = t + hf }
                                                                        }
                                                                        if (dragMode == 1 || dragMode == 2) { t = cy - hf / 2f; b = cy + hf / 2f }
                                                                        if (l < 0f) { r -= l; l = 0f }
                                                                        if (r > 1f) { l -= r - 1f; r = 1f }
                                                                        if (t < 0f) { b -= t; t = 0f }
                                                                        if (b > 1f) { t -= b - 1f; b = 1f }
                                                                        l = l.coerceIn(0f, 1f); r = r.coerceIn(0f, 1f)
                                                                        t = t.coerceIn(0f, 1f); b = b.coerceIn(0f, 1f)
                                                                    }
                                                                }
                                                                editCropCenterX = ((l + r) / 2f).coerceIn(0f, 1f)
                                                                editCropCenterY = ((t + b) / 2f).coerceIn(0f, 1f)
                                                                if (editCropFree) {
                                                                    editFreeWidth = (r - l).coerceIn(0.05f, 1f)
                                                                    editFreeHeight = (b - t).coerceIn(0.05f, 1f)
                                                                } else {
                                                                    val a2 = editCropAspect ?: 1f
                                                                    val maxWf = if (bw / bh > a2) a2 * bh / bw else 1f
                                                                    if (maxWf > 0f) {
                                                                        editCropScale = ((r - l) / maxWf).coerceIn(0.05f, 1f)
                                                                    }
                                                                }
                                                            }
                                                        }
                                                    }
                                                }
                                            )
                                        }
                                    } else {
                                        Modifier
                                    }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            val bmp = previewRotated
                            if (bmp != null) {
                                androidx.compose.foundation.Image(
                                    bitmap = bmp.asImageBitmap(),
                                    contentDescription = "پیش‌نمایش عکس",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.fillMaxSize()
                                )
                                if (cropActive) {
                                    androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
                                        val scale = minOf(size.width / bmp.width, size.height / bmp.height)
                                        val dispW = bmp.width * scale
                                        val dispH = bmp.height * scale
                                        val offX = (size.width - dispW) / 2f
                                        val offY = (size.height - dispH) / 2f
                                        val rect = ImageEditHelper.computeCropRect(bmp.width, bmp.height, currentSpec)
                                        val left = offX + rect.left * scale
                                        val top = offY + rect.top * scale
                                        val rw = rect.width() * scale
                                        val rh = rect.height() * scale
                                        val hole = androidx.compose.ui.geometry.Rect(left, top, left + rw, top + rh)
                                        val path = androidx.compose.ui.graphics.Path().apply {
                                            addRect(androidx.compose.ui.geometry.Rect(0f, 0f, size.width, size.height))
                                            addRect(hole)
                                            fillType = androidx.compose.ui.graphics.PathFillType.EvenOdd
                                        }
                                        drawPath(path, color = Color.Black.copy(alpha = 0.55f))
                                        drawRect(
                                            color = Saffron,
                                            topLeft = Offset(left, top),
                                            size = Size(rw, rh),
                                            style = androidx.compose.ui.graphics.drawscope.Stroke(width = 3f)
                                        )
                                        val cl = 26f
                                        val csw = 6f
                                        drawLine(Saffron, Offset(left, top), Offset(left + cl, top), strokeWidth = csw)
                                        drawLine(Saffron, Offset(left, top), Offset(left, top + cl), strokeWidth = csw)
                                        drawLine(Saffron, Offset(left + rw, top), Offset(left + rw - cl, top), strokeWidth = csw)
                                        drawLine(Saffron, Offset(left + rw, top), Offset(left + rw, top + cl), strokeWidth = csw)
                                        drawLine(Saffron, Offset(left, top + rh), Offset(left + cl, top + rh), strokeWidth = csw)
                                        drawLine(Saffron, Offset(left, top + rh), Offset(left, top + rh - cl), strokeWidth = csw)
                                        drawLine(Saffron, Offset(left + rw, top + rh), Offset(left + rw - cl, top + rh), strokeWidth = csw)
                                        drawLine(Saffron, Offset(left + rw, top + rh), Offset(left + rw, top + rh - cl), strokeWidth = csw)
                                    }
                                }
                            } else {
                                LinearProgressIndicator(color = Saffron)
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            if (cropActive) "برای جابه‌جایی قاب روی عکس بکشید؛ گوشه‌ها و لبه‌های قاب را بکشید تا اندازه‌اش تغییر کند." else "پیش‌نمایش همان جهت و اندازه‌ای را نشان می‌دهد که ذخیره می‌شود.",
                            fontSize = 12.sp,
                            color = dlgMuted
                        )

                        Spacer(Modifier.height(14.dp))
                        Text("جهت عکس", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = dlgText)
                        Spacer(Modifier.height(6.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { editRotation = (editRotation + 270) % 360 },
                                enabled = !editBusy,
                                modifier = Modifier.weight(1f).height(52.dp)
                            ) { Text("↺ چرخش به چپ ۹۰°", fontSize = 14.sp, color = dlgText, maxLines = 2, textAlign = TextAlign.Center) }
                            OutlinedButton(
                                onClick = { editRotation = (editRotation + 90) % 360 },
                                enabled = !editBusy,
                                modifier = Modifier.weight(1f).height(52.dp)
                            ) { Text("↻ چرخش به راست ۹۰°", fontSize = 14.sp, color = dlgText, maxLines = 2, textAlign = TextAlign.Center) }
                        }
                        if (editRotation != 0) {
                            Spacer(Modifier.height(4.dp))
                            Text("چرخش فعلی: ${editRotation.fa()}°", fontSize = 12.sp, color = dlgMuted)
                        }

                        Spacer(Modifier.height(14.dp))
                        Text("برش", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = dlgText)
                        Spacer(Modifier.height(6.dp))
                        val cropOptions: List<Triple<String, Boolean, Float?>> = listOf(
                            Triple("بدون برش", false, null),
                            Triple("برش آزاد", true, null),
                            Triple("۱:۱", false, 1f),
                            Triple("۴:۳", false, 4f / 3f),
                            Triple("۳:۴", false, 3f / 4f),
                            Triple("۱۶:۹", false, 16f / 9f),
                            Triple("۹:۱۶", false, 9f / 16f)
                        )
                        cropOptions.chunked(3).forEach { rowItems ->
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                rowItems.forEach { (label, isFree, aspect) ->
                                    val selected = if (isFree) editCropFree else (!editCropFree && editCropAspect == aspect)
                                    Surface(
                                        onClick = {
                                            if (!editBusy) {
                                                editCropFree = isFree
                                                editCropAspect = aspect
                                                editCropScale = 1f
                                                if (isFree) {
                                                    editFreeWidth = 0.85f
                                                    editFreeHeight = 0.85f
                                                    editCropScale = 1f
                                                    editCropLock = false
                                                }
                                            }
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (selected) Saffron else DeepGreenSoft,
                                        border = BorderStroke(1.dp, if (selected) Saffron else LineGreen),
                                        modifier = Modifier.weight(1f).height(46.dp)
                                    ) {
                                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                            Text(
                                                (if (selected) "✓ " else "") + label,
                                                fontSize = 14.sp,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                                color = if (selected) Ink else PaperWhite,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                                repeat(3 - rowItems.size) { Spacer(Modifier.weight(1f)) }
                            }
                            Spacer(Modifier.height(8.dp))
                        }

                        if (cropActive) {
                            Text("جای قاب برش", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = dlgText)
                            Spacer(Modifier.height(4.dp))
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Text("افقی", fontSize = 13.sp, color = dlgMuted, modifier = Modifier.width(44.dp))
                                Slider(
                                    value = editCropCenterX,
                                    onValueChange = { editCropCenterX = it },
                                    enabled = !editBusy,
                                    modifier = Modifier.weight(1f)
                                )
                                Text("${(editCropCenterX * 100).toInt().fa()}٪", fontSize = 13.sp, color = dlgText, modifier = Modifier.width(48.dp), textAlign = TextAlign.End)
                            }
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Text("عمودی", fontSize = 13.sp, color = dlgMuted, modifier = Modifier.width(44.dp))
                                Slider(
                                    value = editCropCenterY,
                                    onValueChange = { editCropCenterY = it },
                                    enabled = !editBusy,
                                    modifier = Modifier.weight(1f)
                                )
                                Text("${(editCropCenterY * 100).toInt().fa()}٪", fontSize = 13.sp, color = dlgText, modifier = Modifier.width(48.dp), textAlign = TextAlign.End)
                            }
                            if (!editCropFree) {
                                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                    Text("اندازهٔ قاب", fontSize = 13.sp, color = dlgMuted, modifier = Modifier.width(44.dp))
                                    Slider(
                                        value = editCropScale,
                                        onValueChange = { editCropScale = it },
                                        valueRange = 0.2f..1f,
                                        enabled = !editBusy,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text("${(editCropScale * 100).toInt().fa()}٪", fontSize = 13.sp, color = dlgText, modifier = Modifier.width(48.dp), textAlign = TextAlign.End)
                                }
                            }
                            if (editCropFree) {
                                Spacer(Modifier.height(4.dp))
                                Text("اندازهٔ قاب برش آزاد", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = dlgText)
                                Spacer(Modifier.height(4.dp))
                                Surface(
                                    onClick = { if (!editBusy) editCropLock = !editCropLock },
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (editCropLock) Saffron else DeepGreenSoft,
                                    border = BorderStroke(1.dp, if (editCropLock) Saffron else LineGreen),
                                    modifier = Modifier.fillMaxWidth().height(42.dp)
                                ) {
                                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                        Text(
                                            if (editCropLock) "✓ 🔒 قفل نسبت روشن" else "🔓 قفل نسبت خاموش",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (editCropLock) Ink else PaperWhite
                                        )
                                    }
                                }
                                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                    Text("عرض", fontSize = 13.sp, color = dlgMuted, modifier = Modifier.width(44.dp))
                                    Slider(
                                        value = editFreeWidth,
                                        onValueChange = { v ->
                                            if (editCropLock && rotatedDims.first > 0 && rotatedDims.second > 0 && editFreeHeight > 0f) {
                                                val aspectNow = (editFreeWidth * rotatedDims.first.toFloat()) / (editFreeHeight * rotatedDims.second.toFloat())
                                                editFreeWidth = v
                                                editFreeHeight = (v * rotatedDims.first.toFloat() / (aspectNow * rotatedDims.second.toFloat())).coerceIn(0.1f, 1f)
                                            } else {
                                                editFreeWidth = v
                                            }
                                        },
                                        valueRange = 0.2f..1f,
                                        enabled = !editBusy,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text("${(editFreeWidth * 100).toInt().fa()}٪", fontSize = 13.sp, color = dlgText, modifier = Modifier.width(48.dp), textAlign = TextAlign.End)
                                }
                                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                    Text("ارتفاع", fontSize = 13.sp, color = dlgMuted, modifier = Modifier.width(44.dp))
                                    Slider(
                                        value = editFreeHeight,
                                        onValueChange = { v ->
                                            if (editCropLock && rotatedDims.first > 0 && rotatedDims.second > 0 && editFreeWidth > 0f) {
                                                val aspectNow = (editFreeWidth * rotatedDims.first.toFloat()) / (editFreeHeight * rotatedDims.second.toFloat())
                                                editFreeHeight = v
                                                editFreeWidth = (v * aspectNow * rotatedDims.second.toFloat() / rotatedDims.first.toFloat()).coerceIn(0.1f, 1f)
                                            } else {
                                                editFreeHeight = v
                                            }
                                        },
                                        valueRange = 0.2f..1f,
                                        enabled = !editBusy,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text("${(editFreeHeight * 100).toInt().fa()}٪", fontSize = 13.sp, color = dlgText, modifier = Modifier.width(48.dp), textAlign = TextAlign.End)
                                }
                            }
                        }

                        Spacer(Modifier.height(14.dp))
                        Text("تغییر اندازهٔ خروجی", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = dlgText)
                        Spacer(Modifier.height(6.dp))
                        val sizeOptions = listOf(
                            "اصلی" to 0,
                            "۲۰۰۰" to 2000,
                            "۱۲۰۰" to 1200,
                            "۸۰۰" to 800,
                            "۴۰۰" to 400
                        )
                        sizeOptions.chunked(3).forEach { rowItems ->
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                rowItems.forEach { (label, dim) ->
                                    val selected = customWidth == 0 && customHeight == 0 && editMaxDimension == dim
                                    Surface(
                                        onClick = {
                                            if (!editBusy) {
                                                editMaxDimension = dim
                                                editCustomWidth = ""
                                                editCustomHeight = ""
                                            }
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (selected) Saffron else DeepGreenSoft,
                                        border = BorderStroke(1.dp, if (selected) Saffron else LineGreen),
                                        modifier = Modifier.weight(1f).height(46.dp)
                                    ) {
                                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                            Text(
                                                (if (selected) "✓ " else "") + label,
                                                fontSize = 14.sp,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                                color = if (selected) Ink else PaperWhite,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                                repeat(3 - rowItems.size) { Spacer(Modifier.weight(1f)) }
                            }
                            Spacer(Modifier.height(8.dp))
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = editCustomWidth,
                                onValueChange = { v ->
                                    editCustomWidth = ImageEditHelper.normalizeDigits(v).filter { it.isDigit() }.take(5)
                                    if (editCustomWidth.isNotEmpty() || editCustomHeight.isNotEmpty()) editMaxDimension = 0
                                },
                                label = { Text("عرض دلخواه (پیکسل)") },
                                singleLine = true,
                                enabled = !editBusy,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                textStyle = TextStyle(color = dlgText, fontSize = 14.sp),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = editCustomHeight,
                                onValueChange = { v ->
                                    editCustomHeight = ImageEditHelper.normalizeDigits(v).filter { it.isDigit() }.take(5)
                                    if (editCustomWidth.isNotEmpty() || editCustomHeight.isNotEmpty()) editMaxDimension = 0
                                },
                                label = { Text("ارتفاع دلخواه (پیکسل)") },
                                singleLine = true,
                                enabled = !editBusy,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                textStyle = TextStyle(color = dlgText, fontSize = 14.sp),
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (!customValid) {
                            Spacer(Modifier.height(4.dp))
                            Text("عرض و ارتفاع دلخواه باید بین ۱۶ تا ۸۰۰۰ پیکسل باشند.", fontSize = 12.sp, color = dlgError)
                        }
                        Spacer(Modifier.height(6.dp))
                        if (customValid && ((customWidth > 0) xor (customHeight > 0))) {
                            Text("فقط یک ضلع وارد شده؛ ضلع دیگر متناسب تنظیم می‌شود.", fontSize = 12.sp, color = dlgMuted)
                            Spacer(Modifier.height(2.dp))
                        }
                        Text(
                            "ابعاد خروجی: ${outputDims.first.fa()} × ${outputDims.second.fa()} پیکسل",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = Saffron
                        )

                        if (editBusy) {
                            Spacer(Modifier.height(10.dp))
                            LinearProgressIndicator(Modifier.fillMaxWidth(), color = Saffron)
                            Spacer(Modifier.height(4.dp))
                            Text("در حال آماده‌سازی عکس…", fontSize = 12.sp, color = dlgMuted)
                        }

                        Spacer(Modifier.height(16.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = {
                                    discardPrepared()
                                    editSource.delete()
                                    advanceEditQueue()
                                },
                                enabled = !editBusy,
                                modifier = Modifier.weight(1f).height(52.dp)
                            ) { Text("انصراف", fontSize = 15.sp, color = dlgText) }
                            OutlinedButton(
                                onClick = {
                                    scope.launch(Dispatchers.IO) {
                                        val mime = guessMimeType(editSource.name)
                                        dao.insertAttachment(
                                            Attachment(
                                                noteId = realId,
                                                fileName = editSource.name,
                                                filePath = editSource.absolutePath,
                                                mimeType = if (mime.startsWith("image/")) mime else "image/jpeg",
                                                isImage = true
                                            )
                                        )
                                        withContext(Dispatchers.Main) {
                                            Toast.makeText(context, "ضمیمه اضافه شد ✔", Toast.LENGTH_SHORT).show()
                                            advanceEditQueue()
                                        }
                                    }
                                },
                                enabled = !editBusy,
                                modifier = Modifier.weight(1.3f).height(52.dp)
                            ) { Text("افزودن بدون ویرایش", fontSize = 14.sp, color = dlgText, maxLines = 2, textAlign = TextAlign.Center) }
                        }
                        Spacer(Modifier.height(8.dp))
                        Button(
                            onClick = {
                                editBusy = true
                                val spec = currentSpec
                                scope.launch(Dispatchers.IO) {
                                    val outFile = ImageEditHelper.applyEdit(
                                        editSource,
                                        spec,
                                        AttachmentStore.attachmentsDir(context)
                                    )
                                    withContext(Dispatchers.Main) {
                                        editBusy = false
                                        if (outFile != null) {
                                            preparedEditFile = outFile
                                        } else {
                                            Toast.makeText(context, "ویرایش عکس ناموفق بود؛ چیزی اضافه نشد", Toast.LENGTH_LONG).show()
                                        }
                                    }
                                }
                            },
                            enabled = !editBusy && customValid && previewRotated != null,
                            modifier = Modifier.fillMaxWidth().height(56.dp)
                        ) { Text("آماده‌سازی و نمایش خروجی ✔", fontSize = 16.sp, fontWeight = FontWeight.Bold) }
                    }
                }
            }
        }
    }

    if (showFocus && note != null && !isLocked) {
        FocusModeOverlay(
            body = note!!.body,
            onChange = { newBody ->
                note = (note ?: Note(id = realId)).copy(body = newBody)
            },
            onExit = {
                showFocus = false
            }
        )
    }

    if (showAi && note != null) {
        AiAnalysisDialog(
            title = note?.title ?: "",
            content = note?.body ?: "",
            isLocked = isLocked,
            onDismiss = {
                showAi = false
            }
        )
    }

    if (showPaperStudio) {
        ThemeStudioDialog(
            scope = ThemeScope.NotePaper,
            initial = paperConfig,
            titleOverride = "🎨 کاغذ این یادداشت",
            defaultConfig = baseConfig,
            onDismiss = {
                showPaperStudio = false
            },
            onApply = { cfg ->
                if (realId > 0L) {
                    ThemeKit.setNotePaper(context, realId, cfg)
                } else {
                    ThemeKit.set(context, ThemeScope.NotePaper, cfg)
                }

                paperVersion++
                showPaperStudio = false
            }
        )
    }
}

@Composable
private fun ExportItem(
    label: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = PaperWhite,
        border = BorderStroke(1.dp, LineGreen)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                fontSize = 15.sp,
                color = Ink,
                fontWeight = FontWeight.Bold,
                fontFamily = VazirFont
            )

            Spacer(Modifier.weight(1f))

            Icon(
                Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = null,
                tint = Saffron,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun transparentFieldColors() = TextFieldDefaults.colors(
    focusedContainerColor = Color.Transparent,
    unfocusedContainerColor = Color.Transparent,
    disabledContainerColor = Color.Transparent,
    focusedIndicatorColor = Color.Transparent,
    unfocusedIndicatorColor = Color.Transparent,
    disabledIndicatorColor = Color.Transparent
)

@Composable
private fun ToolChip(
    emoji: String,
    label: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = DeepGreenSoft,
        border = BorderStroke(1.dp, LineGreen)
    ) {
        Row(
            Modifier
                .padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(emoji, fontSize = 14.sp)
            Spacer(Modifier.width(5.dp))
            Text(label, fontSize = 12.sp, color = PaperWhite)
        }
    }
}

@Composable
private fun LockedBox(
    ink: Color,
    inkSoft: Color,
    onUnlock: () -> Unit
) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("🔒", fontSize = 42.sp)

        Spacer(Modifier.height(10.dp))

        Text(
            "این یادداشت قفل است",
            fontFamily = LalezarFont,
            fontSize = 19.sp,
            color = ink
        )

        Spacer(Modifier.height(14.dp))

        Button(
            onClick = onUnlock,
            colors = ButtonDefaults.buttonColors(
                containerColor = ink.copy(alpha = .92f),
                contentColor = readableOn(ink)
            )
        ) {
            Text("باز کردن با رمز", fontFamily = VazirFont)
        }
    }
}

@Composable
private fun ChecklistEditor(
    note: Note,
    ink: Color,
    inkSoft: Color,
    accent: Color,
    onChange: (Note) -> Unit
) {
    val lines = note.body.lines()
    val (done, total) = Checklist.progress(note.body)

    if (total > 0) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            LinearProgressIndicator(
                progress = { done.toFloat() / total.coerceAtLeast(1) },
                modifier = Modifier
                    .weight(1f)
                    .height(9.dp)
                    .clip(RoundedCornerShape(5.dp)),
                color = if (done == total) Color(0xFF3E9B4F) else accent,
                trackColor = ink.copy(alpha = .08f)
            )

            Spacer(Modifier.width(10.dp))

            Text(
                "${done.fa()}/${total.fa()}",
                fontFamily = LalezarFont,
                fontSize = 16.sp,
                color = ink
            )
        }

        if (done == total) {
            Spacer(Modifier.height(8.dp))

            Text(
                "🎉 آفرین! همهٔ کارها انجام شد",
                color = accent,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp
            )
        }

        Spacer(Modifier.height(10.dp))
    }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
    ) {
        lines.forEachIndexed { i, line ->
            val checked = line.startsWith("☑ ")
            val text = line.removePrefix("☐ ").removePrefix("☑ ")

            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(
                    checked = checked,
                    onCheckedChange = {
                        onChange(note.copy(body = Checklist.toggleLine(note.body, i)))
                    },
                    colors = CheckboxDefaults.colors(
                        checkedColor = accent,
                        checkmarkColor = readableOn(accent)
                    )
                )

                TextField(
                    value = text,
                    onValueChange = { v ->
                        val mark = if (checked) "☑ " else "☐ "
                        val list = lines.toMutableList()
                        list[i] = mark + v
                        onChange(note.copy(body = list.joinToString("\n")))
                    },
                    textStyle = TextStyle(
                        fontFamily = VazirFont,
                        fontSize = 15.sp,
                        color = ink,
                        lineHeight = 26.sp,
                        letterSpacing = 0.2.sp,
                        textDecoration = if (checked) {
                            TextDecoration.LineThrough
                        } else {
                            TextDecoration.None
                        },
                        textAlign = TextAlign.Start,
                        textDirection = TextDirection.Rtl
                    ),
                    colors = transparentFieldColors(),
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }

    TextButton(
        onClick = {
            onChange(note.copy(body = note.body.trimEnd('\n') + "\n☐ "))
        }
    ) {
        Text("+ مورد جدید", color = accent, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun RecordStopPill(
    seconds: Int,
    onStop: () -> Unit
) {
    val transition = rememberInfiniteTransition(label = "blink")

    val dotAlpha by transition.animateFloat(
        initialValue = 1f,
        targetValue = .25f,
        animationSpec = infiniteRepeatable(
            tween(550),
            RepeatMode.Reverse
        ),
        label = "dot"
    )

    val timeText = "${seconds / 60}:${(seconds % 60).toString().padStart(2, '0')}"
        .faDigits()

    Surface(
        onClick = onStop,
        shape = RoundedCornerShape(14.dp),
        color = Brick
    ) {
        Row(
            Modifier
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = dotAlpha))
            )

            Spacer(Modifier.width(7.dp))

            Text(
                "توقف ضبط • $timeText",
                color = Color.White,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun AttachButton(
    text: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = DeepGreenSoft,
        border = BorderStroke(1.dp, LineGreen)
    ) {
        Row(
            Modifier
                .padding(horizontal = 13.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                icon,
                null,
                tint = Saffron,
                modifier = Modifier.size(18.dp)
            )

            Spacer(Modifier.width(6.dp))

            Text(
                text,
                color = PaperWhite,
                fontSize = 13.sp,
                fontFamily = VazirFont,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun AttachmentsSection(
    attachments: List<Attachment>,
    ink: Color,
    inkSoft: Color,
    accent: Color,
    onImageClick: (Attachment) -> Unit,
    onDocumentClick: (Attachment) -> Unit,
    onShare: (Attachment) -> Unit,
    onDelete: (Attachment) -> Unit
) {
    val images = attachments.filter { it.isImage }
    val audios = attachments.filter { !it.isImage && it.mimeType.startsWith("audio/") }
    val docs = attachments.filter { !it.isImage && !it.mimeType.startsWith("audio/") }

    if (images.isNotEmpty()) {
        Row(
            Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
        ) {
            images.forEach { att ->
                Box(
                    Modifier
                        .padding(end = 10.dp)
                        .size(96.dp)
                        .clip(RoundedCornerShape(14.dp))
                ) {
                    AsyncImage(
                        model = File(att.filePath),
                        contentDescription = att.fileName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .clickable { onImageClick(att) }
                    )

                    IconButton(
                        onClick = { onDelete(att) },
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = .45f))
                    ) {
                        Icon(
                            Icons.Filled.Close,
                            null,
                            tint = Color.White,
                            modifier = Modifier.size(15.dp)
                        )
                    }

                    IconButton(
                        onClick = { onShare(att) },
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = .45f))
                    ) {
                        Icon(
                            Icons.Filled.Share,
                            null,
                            tint = Saffron,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(12.dp))
    }

    audios.forEach { att ->
        AudioAttachmentRow(
            att = att,
            ink = ink,
            inkSoft = inkSoft,
            accent = accent,
            onShare = { onShare(att) },
            onDelete = { onDelete(att) }
        )
    }

    docs.forEach { att ->
        Row(
            Modifier
                .fillMaxWidth()
                .padding(vertical = 3.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(ink.copy(alpha = .05f))
                .clickable { onDocumentClick(att) }
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("📄", fontSize = 18.sp)
            Spacer(Modifier.width(8.dp))

            Text(
                att.fileName,
                fontSize = 12.sp,
                color = ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )

            IconButton(
                onClick = { onShare(att) },
                modifier = Modifier.size(30.dp)
            ) {
                Icon(
                    Icons.Filled.Share,
                    "ارسال",
                    tint = inkSoft,
                    modifier = Modifier.size(16.dp)
                )
            }

            IconButton(
                onClick = { onDelete(att) },
                modifier = Modifier.size(30.dp)
            ) {
                Icon(
                    Icons.Filled.Close,
                    "حذف",
                    tint = Brick,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun AudioAttachmentRow(
    att: Attachment,
    ink: Color,
    inkSoft: Color,
    accent: Color,
    onShare: () -> Unit,
    onDelete: () -> Unit
) {
    var player by remember { mutableStateOf<MediaPlayer?>(null) }
    var playing by remember { mutableStateOf(false) }

    DisposableEffect(att.id) {
        onDispose {
            player?.release()
        }
    }

    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(accent.copy(alpha = .18f))
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("🎤", fontSize = 18.sp)
        Spacer(Modifier.width(8.dp))

        Text(
            "پیام صوتی",
            fontSize = 12.sp,
            color = ink,
            modifier = Modifier.weight(1f)
        )

        IconButton(
            onClick = {
                if (playing) {
                    player?.stop()
                    player?.release()
                    player = null
                    playing = false
                } else {
                    player = MediaPlayer().apply {
                        setDataSource(att.filePath)
                        setOnCompletionListener { mp ->
                            playing = false
                            mp.release()
                        }
                        prepare()
                        start()
                    }
                    playing = true
                }
            },
            modifier = Modifier.size(32.dp)
        ) {
            Icon(
                if (playing) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                if (playing) "توقف" else "پخش",
                tint = ink
            )
        }

        IconButton(
            onClick = onShare,
            modifier = Modifier.size(30.dp)
        ) {
            Icon(
                Icons.Filled.Share,
                "ارسال",
                tint = inkSoft,
                modifier = Modifier.size(16.dp)
            )
        }

        IconButton(
            onClick = onDelete,
            modifier = Modifier.size(30.dp)
        ) {
            Icon(
                Icons.Filled.Close,
                "حذف",
                tint = Brick,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
private fun FocusModeOverlay(
    body: String,
    onChange: (String) -> Unit,
    onExit: () -> Unit
) {
    val words = remember(body) {
        body.split(Regex("\\s+")).count { it.isNotBlank() }
    }

    Dialog(
        onDismissRequest = onExit,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .background(PaperWhite)
        ) {
            Column(Modifier.fillMaxSize()) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onExit) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            "خروج",
                            tint = InkSoft
                        )
                    }

                    Spacer(Modifier.weight(1f))

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            "${words.fa()} کلمه",
                            fontFamily = LalezarFont,
                            fontSize = 15.sp,
                            color = InkSoft
                        )

                        Text(
                            "•",
                            fontSize = 15.sp,
                            color = InkSoft
                        )

                        Text(
                            "${body.length.fa()} حرف",
                            fontFamily = LalezarFont,
                            fontSize = 15.sp,
                            color = InkSoft
                        )
                    }

                    Spacer(Modifier.weight(1f))

                    Text("✒️", fontSize = 20.sp)
                }

                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(2.dp)
                        .background(Saffron.copy(alpha = .5f))
                )

                TextField(
                    value = body,
                    onValueChange = onChange,
                    textStyle = TextStyle(
                        fontFamily = VazirFont,
                        fontSize = 19.sp,
                        color = Ink,
                        lineHeight = 36.sp,
                        letterSpacing = 0.2.sp,
                        textAlign = TextAlign.Start,
                        textDirection = TextDirection.Rtl
                    ),
                    colors = transparentFieldColors(),
                    placeholder = {
                        Text(
                            "فقط بنویس",
                            color = InkSoft.copy(alpha = .6f),
                            fontSize = 18.sp
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(horizontal = 26.dp, vertical = 10.dp)
                )
            }
        }
    }
}

private fun queueImagesForEdit(
    context: Context,
    scope: CoroutineScope,
    uris: List<Uri>,
    onReady: (List<File>) -> Unit
) {
    if (uris.isEmpty()) return

    scope.launch(Dispatchers.IO) {
        val files = uris.mapNotNull { uri -> AttachmentStore.copyToPrivate(context, uri) }
        withContext(Dispatchers.Main) { onReady(files) }
    }
}

private fun importUris(
    context: Context,
    scope: CoroutineScope,
    dao: NoteDao,
    noteId: Long,
    uris: List<Uri>
) {
    if (uris.isEmpty()) return

    scope.launch(Dispatchers.IO) {
        uris.forEach { uri ->
            val file = AttachmentStore.copyToPrivate(context, uri) ?: return@forEach
            val mime = context.contentResolver.getType(uri) ?: guessMimeType(file.name)

            dao.insertAttachment(
                Attachment(
                    noteId = noteId,
                    fileName = file.name,
                    filePath = file.absolutePath,
                    mimeType = mime,
                    isImage = mime.startsWith("image/")
                )
            )
        }

        withContext(Dispatchers.Main) {
            Toast.makeText(context, "ضمیمه اضافه شد ✔", Toast.LENGTH_SHORT).show()
        }
    }
}
// ✅ END OF EditorScreen.kt — اگر این خط را دیدی، فایل کامل است.
