package com.renqingshigu.app.core.security

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.io.ByteArrayOutputStream
import java.security.KeyStore
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.Mac
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

/**
 * 本机数据的加密根密钥。
 *
 * - 安装后首次使用时生成 32 字节随机主密钥。
 * - 主密钥用 Android Keystore 里不可导出的 AES 密钥包裹，只把密文写进 SharedPreferences。
 * - 数据库口令和快照文件密钥都由主密钥经 HKDF 派生，互不复用。
 *
 * 目标：其他应用、普通文件读取、adb 备份拿不到明文；不承诺对抗已 root 且正在
 * 运行本应用的攻击者（此时密钥必须存在于进程内存中）。
 */
object LocalCrypto {

    private const val PREFS_NAME = "local_crypto"
    private const val KEY_WRAPPED_MASTER = "wrapped_master_v1"

    private const val KEYSTORE_PROVIDER = "AndroidKeyStore"
    private const val MASTER_ALIAS = "renqing_local_master_v1"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"
    private const val GCM_TAG_BITS = 128
    private const val IV_BYTES = 12
    private const val MASTER_BYTES = 32

    private const val DB_INFO = "renqing-db-v1"
    private const val FILE_INFO = "renqing-snapshot-v1"
    private val WRAP_AAD = "renqing-master-wrap-v1".toByteArray(Charsets.UTF_8)
    private val FILE_AAD = "renqing-snapshot-file-v1".toByteArray(Charsets.UTF_8)

    private const val FILE_PREFIX = "RQSG-ENC-1"

    /** SQLCipher 口令：HKDF 派生后转成 64 位十六进制 ASCII，避免任意字节编码问题。 */
    fun databasePassphrase(context: Context): ByteArray =
        derive(context, DB_INFO, MASTER_BYTES).toHex().toByteArray(Charsets.UTF_8)

    fun encryptText(context: Context, plaintext: String): String {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(
            Cipher.ENCRYPT_MODE,
            SecretKeySpec(derive(context, FILE_INFO, MASTER_BYTES), "AES")
        )
        cipher.updateAAD(FILE_AAD)
        val ciphertext = cipher.doFinal(plaintext.toByteArray(Charsets.UTF_8))

        return buildString {
            append(FILE_PREFIX).append('\n')
            append(Base64.encodeToString(cipher.iv, Base64.NO_WRAP)).append('\n')
            append(Base64.encodeToString(ciphertext, Base64.NO_WRAP)).append('\n')
        }
    }

    fun isEncryptedText(text: String): Boolean = text.startsWith("$FILE_PREFIX\n")

    /**
     * 解密快照。升级前留下的旧明文快照仍可读取，避免一次性丢历史。
     */
    fun decryptText(context: Context, stored: String): String {
        if (!isEncryptedText(stored)) return stored

        val lines = stored.lineSequence().toList()
        if (lines.size < 3) throw LocalCryptoException("加密快照格式损坏")

        val iv: ByteArray
        val ciphertext: ByteArray
        try {
            iv = Base64.decode(lines[1], Base64.NO_WRAP)
            ciphertext = Base64.decode(lines[2], Base64.NO_WRAP)
        } catch (error: IllegalArgumentException) {
            throw LocalCryptoException("加密快照内容损坏", error)
        }

        return try {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(
                Cipher.DECRYPT_MODE,
                SecretKeySpec(derive(context, FILE_INFO, MASTER_BYTES), "AES"),
                GCMParameterSpec(GCM_TAG_BITS, iv)
            )
            cipher.updateAAD(FILE_AAD)
            String(cipher.doFinal(ciphertext), Charsets.UTF_8)
        } catch (error: Exception) {
            throw LocalCryptoException("无法解密本地快照，密钥可能已失效", error)
        }
    }

    private fun derive(context: Context, info: String, length: Int): ByteArray =
        hkdf(masterSecret(context), info, length)

    @Synchronized
    private fun masterSecret(context: Context): ByteArray {
        val prefs = context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val wrapped = prefs.getString(KEY_WRAPPED_MASTER, null)
        if (wrapped != null) return unwrap(wrapped)

        val secret = ByteArray(MASTER_BYTES).also { SecureRandom().nextBytes(it) }
        val encoded = wrap(secret)
        // 必须落盘成功后再用这把密钥建库，否则重启后无法解密。
        if (!prefs.edit().putString(KEY_WRAPPED_MASTER, encoded).commit()) {
            throw LocalCryptoException("无法保存本地加密密钥")
        }
        return secret
    }

    private fun wrap(secret: ByteArray): String {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, keystoreMasterKey())
        cipher.updateAAD(WRAP_AAD)
        val ciphertext = cipher.doFinal(secret)
        return Base64.encodeToString(cipher.iv + ciphertext, Base64.NO_WRAP)
    }

    private fun unwrap(encoded: String): ByteArray {
        val bytes = try {
            Base64.decode(encoded, Base64.NO_WRAP)
        } catch (error: IllegalArgumentException) {
            throw LocalCryptoException("本地加密密钥记录损坏", error)
        }
        if (bytes.size <= IV_BYTES) throw LocalCryptoException("本地加密密钥记录损坏")

        val iv = bytes.copyOfRange(0, IV_BYTES)
        val ciphertext = bytes.copyOfRange(IV_BYTES, bytes.size)
        return try {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(
                Cipher.DECRYPT_MODE,
                keystoreMasterKey(),
                GCMParameterSpec(GCM_TAG_BITS, iv)
            )
            cipher.updateAAD(WRAP_AAD)
            cipher.doFinal(ciphertext)
        } catch (error: Exception) {
            throw LocalCryptoException(
                "本地加密密钥不可用，账本无法解密；请从导出的 JSON 备份恢复",
                error
            )
        }
    }

    private fun keystoreMasterKey(): SecretKey {
        val keyStore = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
        val existing = keyStore.getEntry(MASTER_ALIAS, null)
        if (existing is KeyStore.SecretKeyEntry) return existing.secretKey

        val generator = KeyGenerator.getInstance(
            KeyProperties.KEY_ALGORITHM_AES,
            KEYSTORE_PROVIDER
        )
        generator.init(
            KeyGenParameterSpec.Builder(
                MASTER_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .setRandomizedEncryptionRequired(true)
                // 不绑定用户认证：提醒、每日快照等后台任务需要在本机锁屏时也能读库。
                .build()
        )
        return generator.generateKey()
    }

    /** RFC 5869 HKDF-SHA256，salt 取 32 字节零值。 */
    private fun hkdf(secret: ByteArray, info: String, length: Int): ByteArray {
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(secret, "HmacSHA256"))
        val prk = mac.doFinal(ByteArray(32))
        mac.init(SecretKeySpec(prk, "HmacSHA256"))

        val infoBytes = info.toByteArray(Charsets.UTF_8)
        val output = ByteArrayOutputStream()
        var previous = ByteArray(0)
        var counter = 1
        while (output.size() < length) {
            mac.reset()
            mac.update(previous)
            mac.update(infoBytes)
            mac.update(counter.toByte())
            previous = mac.doFinal()
            output.write(previous)
            counter++
        }
        return output.toByteArray().copyOf(length)
    }

    private fun ByteArray.toHex(): String {
        val digits = "0123456789abcdef"
        val builder = StringBuilder(size * 2)
        for (byte in this) {
            val value = byte.toInt() and 0xff
            builder.append(digits[value ushr 4])
            builder.append(digits[value and 0x0f])
        }
        return builder.toString()
    }
}

class LocalCryptoException(message: String, cause: Throwable? = null) :
    IllegalStateException(message, cause)
