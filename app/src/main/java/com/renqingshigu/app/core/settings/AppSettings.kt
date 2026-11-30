package com.renqingshigu.app.core.settings

import android.content.Context
import android.util.Base64
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * 轻量本地设置：字号、应用锁开关与 PIN 哈希。
 * 不存明文 PIN；使用随机盐 + PBKDF2-HMAC-SHA256。
 */
class AppSettings(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _fontScale = MutableStateFlow(
        prefs.getFloat(KEY_FONT_SCALE, 1f).coerceIn(MIN_FONT_SCALE, MAX_FONT_SCALE)
    )
    val fontScale: StateFlow<Float> = _fontScale.asStateFlow()

    private val _appLockEnabled = MutableStateFlow(prefs.getBoolean(KEY_LOCK_ENABLED, false))
    val appLockEnabled: StateFlow<Boolean> = _appLockEnabled.asStateFlow()

    private val _hasPin = MutableStateFlow(prefs.contains(KEY_PIN_HASH))
    val hasPin: StateFlow<Boolean> = _hasPin.asStateFlow()

    fun setFontScale(scale: Float) {
        val value = scale.coerceIn(MIN_FONT_SCALE, MAX_FONT_SCALE)
        prefs.edit().putFloat(KEY_FONT_SCALE, value).apply()
        _fontScale.value = value
    }

    fun setAppLockEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_LOCK_ENABLED, enabled).apply()
        _appLockEnabled.value = enabled
    }

    /** 返回 false 表示 PIN 不合法（必须 6 位数字）。 */
    fun setPin(pin: String): Boolean {
        if (!pin.matches(Regex("\\d{6}"))) return false

        val salt = ByteArray(SALT_BYTES).also { SecureRandom().nextBytes(it) }
        val hash = hash(pin, salt, ITERATIONS)
        prefs.edit()
            .putString(KEY_PIN_SALT, Base64.encodeToString(salt, Base64.NO_WRAP))
            .putString(KEY_PIN_HASH, Base64.encodeToString(hash, Base64.NO_WRAP))
            .putInt(KEY_PIN_ITERATIONS, ITERATIONS)
            .apply()
        _hasPin.value = true
        return true
    }

    fun verifyPin(pin: String): Boolean {
        if (!pin.matches(Regex("\\d{6}"))) return false
        val salt = prefs.getString(KEY_PIN_SALT, null)?.let {
            runCatching { Base64.decode(it, Base64.NO_WRAP) }.getOrNull()
        } ?: return false
        val expected = prefs.getString(KEY_PIN_HASH, null)?.let {
            runCatching { Base64.decode(it, Base64.NO_WRAP) }.getOrNull()
        } ?: return false
        val iterations = prefs.getInt(KEY_PIN_ITERATIONS, ITERATIONS)
        val actual = hash(pin, salt, iterations)
        return MessageDigest.isEqual(expected, actual)
    }

    fun clearPin() {
        prefs.edit()
            .remove(KEY_PIN_SALT)
            .remove(KEY_PIN_HASH)
            .remove(KEY_PIN_ITERATIONS)
            .apply()
        _hasPin.value = false
    }

    private fun hash(pin: String, salt: ByteArray, iterations: Int): ByteArray {
        val spec = PBEKeySpec(pin.toCharArray(), salt, iterations, HASH_BITS)
        return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
            .generateSecret(spec)
            .encoded
    }

    private companion object {
        const val PREFS_NAME = "app_settings"
        const val KEY_FONT_SCALE = "font_scale"
        const val KEY_LOCK_ENABLED = "app_lock_enabled"
        const val KEY_PIN_SALT = "pin_salt"
        const val KEY_PIN_HASH = "pin_hash"
        const val KEY_PIN_ITERATIONS = "pin_iterations"

        const val MIN_FONT_SCALE = 1f
        const val MAX_FONT_SCALE = 1.3f
        const val SALT_BYTES = 16
        const val HASH_BITS = 256
        const val ITERATIONS = 120_000
    }
}
