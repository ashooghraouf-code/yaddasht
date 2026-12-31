package ir.yaddasht.app.util

import android.content.Context
import ir.yaddasht.app.data.AppDatabase
import ir.yaddasht.app.data.Note
import ir.yaddasht.app.data.Priority
import ir.yaddasht.app.data.Task
import ir.yaddasht.app.reminder.ReminderScheduler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.IOException

/** نتیجه یک دور همگام‌سازی؛ skipped یعنی تنظیمات کامل نیست یا سینک خاموش است. */
data class SyncResult(
    val downloadedNotes: Int = 0,
    val downloadedTasks: Int = 0,
    val uploaded: Int = 0,
    val acked: Int = 0,
    val skipped: Boolean = false
)

/**
 * منطق سینک بین سرور و دیتابیس محلی:
 * ۱) اگر کاربر صریحاً آپلود موجودها را روشن کرده باشد، یادداشت/وظیفه‌های
 *    بدون remote_id اول در مخزن دائمی سرور (item:<id>) گذاشته می‌شوند، نه در
 *    صف pending؛ remote_id آن‌ها ثبت می‌شود و بعداً ack نمی‌شوند.
 * ۲) بعد pendingها گرفته می‌شوند؛ هر مورد فقط اگرremote_id آن در دیتابیس
 *    نباشد درج می‌شود (ایندکس یکتا + ABORT جلوی تکراری را می‌گیرد).
 * ۳) در پایان فقط مواردی که با موفقیت داخل دیتابیس هستند ack می‌شوند.
 */
object SyncManager {

    // فقط یک سینک در هر لحظه؛ جلوی ساخت remote_id تکراری در آپلود هم‌زمان را می‌گیرد.
    private val mutex = Mutex()

    suspend fun syncNow(context: Context): SyncResult = mutex.withLock {
        withContext(Dispatchers.IO) {
        val appContext = context.applicationContext
        if (!SyncSettings.isConfigured(appContext) || !SyncSettings.syncEnabled(appContext)) {
            return@withContext SyncResult(skipped = true)
        }

        val db = AppDatabase.get(appContext)
        val noteDao = db.dao()
        val taskDao = db.taskDao()

        var uploaded = 0
        if (SyncSettings.uploadExistingEnabled(appContext)) {
            for (note in noteDao.notesWithoutRemoteId()) {
                try {
                    val remoteId = SyncClient.createNote(appContext, note)
                    noteDao.setRemoteId(note.id, remoteId)
                    uploaded++
                } catch (_: Exception) {
                    // یک مورد ناموفق بقیه صف را متوقف نمی‌کند.
                }
            }
            for (task in taskDao.tasksWithoutRemoteId()) {
                try {
                    val remoteId = SyncClient.createTask(appContext, task)
                    taskDao.setRemoteId(task.id, remoteId)
                    uploaded++
                } catch (_: Exception) {
                }
            }
        }

        val pending = SyncClient.fetchPending(appContext)
        val ackIds = mutableListOf<String>()
        var downloadedNotes = 0
        var downloadedTasks = 0
        val now = System.currentTimeMillis()

        for (item in pending) {
            when (item.type) {
                "note" -> {
                    if (noteDao.noteByRemoteId(item.remoteId) == null) {
                        val d = item.data
                        val note = Note(
                            title = d.optString("title", ""),
                            body = d.optString("body", ""),
                            color = d.optInt("color", 0),
                            pinned = d.optBoolean("pinned", false),
                            reminderAt = d.optLong("reminderAt", 0L),
                            createdAt = d.optLong("createdAt", now),
                            updatedAt = d.optLong("updatedAt", now),
                            remoteId = item.remoteId
                        )
                        try {
                            val id = noteDao.insertRemote(note)
                            downloadedNotes++
                            if (note.reminderAt > now) {
                                ReminderScheduler.schedule(appContext, id, note.title, note.reminderAt)
                            }
                        } catch (_: Exception) {
                            // درج ABORT یعنی هم‌زمان درج شده؛ اگر واقعاً موجود نیست ack نمی‌شود.
                            if (noteDao.noteByRemoteId(item.remoteId) == null) continue
                        }
                    }
                    ackIds += item.remoteId
                }

                "task" -> {
                    if (taskDao.taskByRemoteId(item.remoteId) == null) {
                        val d = item.data
                        val priority = try {
                            Priority.valueOf(d.optString("priority", "NORMAL"))
                        } catch (_: Exception) {
                            Priority.NORMAL
                        }
                        val task = Task(
                            title = d.optString("title", ""),
                            description = d.optString("description", ""),
                            dueDate = d.optLong("dueDate", 0L),
                            priority = priority,
                            isCompleted = d.optBoolean("isCompleted", false),
                            reminderTime = d.optLong("reminderTime", 0L),
                            hasReminder = d.optBoolean("hasReminder", false),
                            remoteId = item.remoteId
                        )
                        try {
                            val id = taskDao.insertRemote(task)
                            downloadedTasks++
                            val whenMs = when {
                                task.hasReminder && task.reminderTime > now -> task.reminderTime
                                task.dueDate > now -> task.dueDate
                                else -> 0L
                            }
                            if (whenMs > 0L) {
                                ReminderScheduler.schedule(appContext, id, task.title, whenMs, isTask = true)
                            }
                        } catch (_: Exception) {
                            if (taskDao.taskByRemoteId(item.remoteId) == null) continue
                        }
                    }
                    ackIds += item.remoteId
                }

                else -> {
                    // نوع ناشناخته: برای جلوگیری از گیرکردن صف، ack و رد می‌شود.
                    ackIds += item.remoteId
                }
            }
        }

        if (ackIds.isNotEmpty()) {
            SyncClient.ack(appContext, ackIds)
        }
        SyncSettings.markSynced(appContext)

        SyncResult(
            downloadedNotes = downloadedNotes,
            downloadedTasks = downloadedTasks,
            uploaded = uploaded,
            acked = ackIds.size,
            skipped = false
        )
        }
    }

    /** برای صدازدن از WorkManager: خطای شبکه retry می‌خورد، بقیه خطاها failure. */
    suspend fun syncNowForWorker(context: Context): SyncResult {
        try {
            return syncNow(context)
        } catch (e: IOException) {
            throw e
        }
    }
}
