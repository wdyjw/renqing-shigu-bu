package com.renqingshigu.app.core.settings

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AppSettingsTest {

    private lateinit var context: Context
    private lateinit var settings: AppSettings

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        clearPrefs()
        settings = AppSettings(context)
    }

    @After
    fun tearDown() {
        clearPrefs()
    }

    @Test
    fun pinIsHashedAndVerified() {
        assertThat(settings.setPin("12345")).isFalse()
        assertThat(settings.hasPin.value).isFalse()

        assertThat(settings.setPin("123456")).isTrue()
        assertThat(settings.hasPin.value).isTrue()
        assertThat(settings.verifyPin("123456")).isTrue()
        assertThat(settings.verifyPin("654321")).isFalse()

        // 新实例从磁盘读取，仍能验证且不保存明文。
        val reloaded = AppSettings(context)
        assertThat(reloaded.hasPin.value).isTrue()
        assertThat(reloaded.verifyPin("123456")).isTrue()
        val prefs = context.getSharedPreferences("app_settings", Context.MODE_PRIVATE)
        assertThat(prefs.getString("pin_hash", null)).doesNotContain("123456")
    }

    @Test
    fun fontScaleIsClamped() {
        settings.setFontScale(2f)
        assertThat(settings.fontScale.value).isEqualTo(1.3f)

        settings.setFontScale(0.5f)
        assertThat(settings.fontScale.value).isEqualTo(1f)
    }

    @Test
    fun lockSwitchPersists() {
        assertThat(settings.appLockEnabled.value).isFalse()
        settings.setAppLockEnabled(true)
        assertThat(AppSettings(context).appLockEnabled.value).isTrue()
        settings.clearPin()
        assertThat(settings.hasPin.value).isFalse()
    }

    private fun clearPrefs() {
        context.getSharedPreferences("app_settings", Context.MODE_PRIVATE)
            .edit()
            .clear()
            .commit()
    }
}
