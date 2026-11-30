package com.renqingshigu.app.core.security

/**
 * SQLCipher 的 JNI 库需要显式加载一次。
 */
object SqlCipherNative {

    @Volatile
    private var loaded = false

    @Synchronized
    fun ensureLoaded() {
        if (loaded) return
        System.loadLibrary("sqlcipher")
        loaded = true
    }
}
