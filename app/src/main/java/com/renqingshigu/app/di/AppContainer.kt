package com.renqingshigu.app.di

import android.content.Context
import com.renqingshigu.app.core.backup.BackupService
import com.renqingshigu.app.core.backup.BackupStorage
import com.renqingshigu.app.core.backup.CsvExporter
import com.renqingshigu.app.core.data.DefaultLedgerRepository
import com.renqingshigu.app.core.data.LedgerRepository
import com.renqingshigu.app.core.database.AppDatabase
import com.renqingshigu.app.core.settings.AppSettings
import com.renqingshigu.app.reminder.AlarmReminderScheduler
import com.renqingshigu.app.reminder.ReminderScheduler
import com.renqingshigu.app.reminder.ReminderService
import com.renqingshigu.app.security.AppLockManager

/**
 * 手动依赖容器。数据库与仓库都是懒加载，首屏不会触发建库。
 */
class AppContainer(appContext: Context) {

    private val appContext = appContext.applicationContext

    private val database: AppDatabase by lazy { AppDatabase.build(appContext) }

    val appSettings: AppSettings by lazy { AppSettings(appContext) }

    val appLockManager: AppLockManager by lazy {
        AppLockManager(appSettings)
    }

    val ledgerRepository: LedgerRepository by lazy {
        DefaultLedgerRepository(database)
    }

    val reminderScheduler: ReminderScheduler by lazy {
        AlarmReminderScheduler(appContext)
    }

    val reminderService: ReminderService by lazy {
        ReminderService(ledgerRepository, reminderScheduler)
    }

    val backupStorage: BackupStorage by lazy {
        BackupStorage(appContext)
    }

    val backupService: BackupService by lazy {
        BackupService(
            database = database,
            storage = backupStorage,
            appVersion = appVersionName(),
            reminderService = reminderService
        )
    }

    private fun appVersionName(): String = runCatching {
        appContext.packageManager.getPackageInfo(appContext.packageName, 0).versionName
    }.getOrNull().orEmpty().ifBlank { "1.0.1" }

    val csvExporter: CsvExporter by lazy {
        CsvExporter(database.backupDao())
    }
}
