package com.example.itemmanagement.reminder

import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.itemmanagement.ItemManagementApplication

/**
 * 后台周期性提醒 Worker，替代仅在应用启动时检查的机制
 */
class ReminderWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        return try {
            val app = applicationContext as? ItemManagementApplication
                ?: return Result.failure()
            app.reminderScheduler.checkAndSendRemindersSuspend()
            Result.success()
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
            Log.e(TAG, "后台提醒检查执行失败", e)
            Result.retry()
        }
    }

    companion object {
        private const val TAG = "ReminderWorker"
        const val UNIQUE_WORK_NAME = "periodic_item_reminder_check"
    }
}
