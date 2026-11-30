package com.renqingshigu.app.security

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.renqingshigu.app.core.settings.AppSettings
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AppLockManagerTest {

    private lateinit var context: Context
    private lateinit var settings: AppSettings
    private var now = 1_000_000L

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences("app_settings", Context.MODE_PRIVATE)
            .edit()
            .clear()
            .commit()
        settings = AppSettings(context)
        settings.setAppLockEnabled(true)
    }

    @After
    fun tearDown() {
        context.getSharedPreferences("app_settings", Context.MODE_PRIVATE)
            .edit()
            .clear()
            .commit()
    }

    @Test
    fun locksOnColdStartAndAfterFiveMinutesInBackground() {
        val manager = AppLockManager(settings) { now }
        assertThat(manager.locked.value).isTrue()

        manager.unlock()
        assertThat(manager.locked.value).isFalse()

        manager.onBackground()
        now += 4 * 60 * 1000L
        manager.onForeground()
        assertThat(manager.locked.value).isFalse()

        manager.onBackground()
        now += 6 * 60 * 1000L
        manager.onForeground()
        assertThat(manager.locked.value).isTrue()
    }

    @Test
    fun disablingLockClearsState() {
        val manager = AppLockManager(settings) { now }
        settings.setAppLockEnabled(false)
        manager.onDisabled()

        assertThat(manager.locked.value).isFalse()
        manager.onForeground()
        assertThat(manager.locked.value).isFalse()
    }
}
