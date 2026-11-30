package com.renqingshigu.app.security

import com.renqingshigu.app.core.settings.AppSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * 应用锁状态：冷启动锁定；退到后台超过 5 分钟再回前台也锁定。
 * 状态放在 Application 级容器里，Activity 重建不会意外解锁。
 */
class AppLockManager(
    private val settings: AppSettings,
    private val now: () -> Long = System::currentTimeMillis
) {

    private val _locked = MutableStateFlow(settings.appLockEnabled.value)
    val locked: StateFlow<Boolean> = _locked.asStateFlow()

    private var backgroundAt: Long? = null

    fun onForeground() {
        if (!settings.appLockEnabled.value) {
            _locked.value = false
            backgroundAt = null
            return
        }
        val since = backgroundAt
        if (since == null || now() - since >= LOCK_AFTER_MS) {
            _locked.value = true
        }
    }

    fun onBackground() {
        if (settings.appLockEnabled.value) {
            backgroundAt = now()
        }
    }

    fun unlock() {
        _locked.value = false
        backgroundAt = null
    }

    fun onDisabled() {
        _locked.value = false
        backgroundAt = null
    }

    private companion object {
        const val LOCK_AFTER_MS = 5 * 60 * 1000L
    }
}
