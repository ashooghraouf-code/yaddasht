package ir.yaddasht.app.util

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import java.io.IOException
import java.util.concurrent.TimeUnit

/**
 * سینک دوره‌ای با WorkManager (هر ۱۵ دقیقه، فقط با اینترنت).
 * هنگام بازشدن اپ هم یک سینک فوری در MainActivity انجام می‌شود.
 */
class SyncWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        return try {
            SyncManager.syncNowForWorker(applicationContext)
            Result.success()
        } catch (_: IOException) {
            // شبکه نبود یا سرور جواب نداد؛ دفعه بعد دوباره تلاش شود.
            Result.retry()
        } catch (_: SyncFatalException) {
            // توکن نامعتبر یا آدرس غلط؛ تکرار بی‌پایان فایده ندارد.
            Result.failure()
        } catch (_: Exception) {
            Result.failure()
        }
    }

    companion object {
        private const val UNIQUE_NAME = "yaddasht-periodic-sync"

        fun enqueuePeriodic(context: Context) {
            val request = PeriodicWorkRequestBuilder<SyncWorker>(15, TimeUnit.MINUTES)
                .setConstraints(
                    Constraints.Builder()
                        .setRequiredNetworkType(NetworkType.CONNECTED)
                        .build()
                )
                .build()
            WorkManager.getInstance(context.applicationContext)
                .enqueueUniquePeriodicWork(UNIQUE_NAME, ExistingPeriodicWorkPolicy.KEEP, request)
        }
    }
}
