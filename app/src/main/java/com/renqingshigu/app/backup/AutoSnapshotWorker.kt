package com.renqingshigu.app.backup

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.renqingshigu.app.RenqingApplication

/** 每日一次私有目录快照；失败时交给 WorkManager 退避重试。 */
class AutoSnapshotWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val application = applicationContext as? RenqingApplication
            ?: return Result.failure()
        return runCatching {
            application.container.backupService.createSnapshot()
        }.fold(
            onSuccess = { Result.success() },
            onFailure = {
                if (runAttemptCount < 3) Result.retry() else Result.failure()
            }
        )
    }

    companion object {
        const val UNIQUE_NAME = "daily_backup_snapshot"
    }
}
