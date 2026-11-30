package com.renqingshigu.app.core.security

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.renqingshigu.app.core.backup.BackupStorage
import java.io.File
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LocalCryptoTest {

    private val context = ApplicationProvider.getApplicationContext<Context>()

    @Test
    fun databasePassphraseIsStableHex() {
        val first = LocalCrypto.databasePassphrase(context)
        val second = LocalCrypto.databasePassphrase(context)

        assertThat(first).hasLength(64)
        assertThat(String(first, Charsets.US_ASCII)).matches("[0-9a-f]{64}")
        assertThat(first).isEqualTo(second)
    }

    @Test
    fun snapshotFileDoesNotLeakPlaintext() {
        val dir = File(context.cacheDir, "crypto-test-${System.nanoTime()}")
        try {
            val storage = BackupStorage(context, dir)
            val json = """{"name":"张三","amountCents":60000}"""
            storage.writeSnapshot(json)

            val file = dir.listFiles()!!.single()
            val raw = file.readText(Charsets.UTF_8)

            assertThat(raw).startsWith("RQSG-ENC-1")
            assertThat(raw).doesNotContain("张三")
            assertThat(raw).doesNotContain("60000")
            assertThat(LocalCrypto.decryptText(context, raw)).isEqualTo(json)
        } finally {
            dir.deleteRecursively()
        }
    }
}
