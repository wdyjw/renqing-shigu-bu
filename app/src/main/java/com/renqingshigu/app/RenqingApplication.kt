package com.renqingshigu.app

import android.app.Application
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.renqingshigu.app.backup.AutoSnapshotWorker
import com.renqingshigu.app.di.AppContainer
import com.renqingshigu.app.reminder.NotificationHelper
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class RenqingApplication : Application() {

    lateinit var container: AppContainer
        private set

    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        NotificationHelper.ensureChannel(this)
        scheduleDailySnapshot()

        // 开机广播可能被国产 ROM 拦截，每次冷启动再补一次排期。
        applicationScope.launch {
            runCatching { container.reminderService.rescheduleAll() }
        }
    }

    private fun scheduleDailySnapshot() {
        val request = PeriodicWorkRequestBuilder<AutoSnapshotWorker>(1, TimeUnit.DAYS)
            .setInitialDelay(1, TimeUnit.HOURS)
            .build()
        runCatching {
            WorkManager.getInstance(this).enqueueUniquePeriodicWork(
                AutoSnapshotWorker.UNIQUE_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }
    }
}
