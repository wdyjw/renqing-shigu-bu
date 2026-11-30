package com.renqingshigu.app.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.renqingshigu.app.RenqingApplication
import com.renqingshigu.app.core.backup.BackupService
import com.renqingshigu.app.core.backup.CsvExporter
import com.renqingshigu.app.core.data.LedgerRepository
import com.renqingshigu.app.core.settings.AppSettings
import com.renqingshigu.app.reminder.ReminderService
import com.renqingshigu.app.security.AppLockManager

@Composable
fun rememberLedgerRepository(): LedgerRepository {
    val context = LocalContext.current
    return remember(context) {
        (context.applicationContext as RenqingApplication).container.ledgerRepository
    }
}

@Composable
fun rememberReminderService(): ReminderService {
    val context = LocalContext.current
    return remember(context) {
        (context.applicationContext as RenqingApplication).container.reminderService
    }
}

@Composable
fun rememberBackupService(): BackupService {
    val context = LocalContext.current
    return remember(context) {
        (context.applicationContext as RenqingApplication).container.backupService
    }
}

@Composable
fun rememberCsvExporter(): CsvExporter {
    val context = LocalContext.current
    return remember(context) {
        (context.applicationContext as RenqingApplication).container.csvExporter
    }
}

@Composable
fun rememberAppSettings(): AppSettings {
    val context = LocalContext.current
    return remember(context) {
        (context.applicationContext as RenqingApplication).container.appSettings
    }
}

@Composable
fun rememberAppLockManager(): AppLockManager {
    val context = LocalContext.current
    return remember(context) {
        (context.applicationContext as RenqingApplication).container.appLockManager
    }
}

/**
 * 为单个界面创建 ViewModel，并注入仓库。
 * key 用于带参数的详情页，避免不同 id 复用同一个 ViewModel。
 */
@Composable
inline fun <reified VM : ViewModel> ledgerViewModel(
    key: String? = null,
    crossinline create: (LedgerRepository) -> VM
): VM {
    val repository = rememberLedgerRepository()
    return viewModel(
        key = key,
        factory = viewModelFactory {
            initializer { create(repository) }
        }
    )
}
