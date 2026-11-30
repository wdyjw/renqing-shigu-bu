package com.renqingshigu.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.core.view.WindowCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.renqingshigu.app.core.settings.AppSettings
import com.renqingshigu.app.feature.lock.LockScreen
import com.renqingshigu.app.navigation.RenqingApp
import com.renqingshigu.app.reminder.NotificationHelper
import com.renqingshigu.app.security.AppLockManager
import com.renqingshigu.app.ui.theme.RenqingTheme

class MainActivity : FragmentActivity() {

    private var openEventId by mutableStateOf<String?>(null)
    private lateinit var appSettings: AppSettings
    private lateinit var appLockManager: AppLockManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = true
            isAppearanceLightNavigationBars = true
        }

        val container = (application as RenqingApplication).container
        appSettings = container.appSettings
        appLockManager = container.appLockManager

        handleIntent(intent)

        setContent {
            val fontScale by appSettings.fontScale.collectAsStateWithLifecycle()
            val locked by appLockManager.locked.collectAsStateWithLifecycle()
            val hasPin by appSettings.hasPin.collectAsStateWithLifecycle()

            RenqingTheme(fontScale = fontScale) {
                Box(Modifier.fillMaxSize()) {
                    RenqingApp(
                        initialEventId = openEventId,
                        onInitialEventHandled = { openEventId = null }
                    )
                    if (locked) {
                        LockScreen(
                            hasPin = hasPin,
                            verifyPin = appSettings::verifyPin,
                            onUnlocked = appLockManager::unlock
                        )
                    }
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        appLockManager.onForeground()
    }

    override fun onStop() {
        appLockManager.onBackground()
        super.onStop()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        val eventId = intent?.getStringExtra(NotificationHelper.EXTRA_OPEN_EVENT_ID)
        if (!eventId.isNullOrBlank()) {
            openEventId = eventId
            // 避免旋转屏幕重建 Activity 时重复跳转。
            intent.removeExtra(NotificationHelper.EXTRA_OPEN_EVENT_ID)
        }
    }
}
