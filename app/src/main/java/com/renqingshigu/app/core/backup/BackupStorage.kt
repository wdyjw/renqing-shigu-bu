package com.renqingshigu.app.core.backup

import android.content.Context
import com.renqingshigu.app.core.security.LocalCrypto
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 应用私有目录里的自动快照。用户看不到，也不会进入云同步；
 * 导入前会额外写一份 pre-import 快照用于回滚。
 *
 * 快照内容用本机 Keystore 派生的密钥加密；用户主动导出的 JSON/CSV 仍是明文。
 */
class BackupStorage(
    context: Context,
    rootDir: File = File(context.filesDir, "backups")
) {

    private val appContext = context.applicationContext
    private val dir = rootDir.apply { mkdirs() }
    private val nameFormat = SimpleDateFormat("yyyyMMdd-HHmmss-SSS", Locale.US)

    fun writeSnapshot(json: String, preImport: Boolean = false): SnapshotInfo {
        val prefix = if (preImport) PRE_IMPORT_PREFIX else SNAPSHOT_PREFIX
        val name = "$prefix-${nameFormat.format(Date())}.json"
        val target = File(dir, name)
        val temp = File(dir, "$name.tmp")

        temp.writeText(LocalCrypto.encryptText(appContext, json), Charsets.UTF_8)
        if (!temp.renameTo(target)) {
            temp.delete()
            throw BackupException("无法写入快照文件")
        }

        prune()
        return target.toInfo()
    }

    fun list(): List<SnapshotInfo> =
        dir.listFiles()
            .orEmpty()
            .filter { it.isFile && it.name.endsWith(".json") }
            .sortedByDescending { it.lastModified() }
            .map { it.toInfo() }

    fun read(fileName: String): String {
        val file = resolve(fileName)
        if (!file.isFile) throw BackupException("快照不存在或已被删除")
        return runCatching {
            LocalCrypto.decryptText(appContext, file.readText(Charsets.UTF_8))
        }.getOrElse { throw BackupException("读取快照失败：${it.message ?: "未知错误"}") }
    }

    fun prune() {
        prunePrefix(SNAPSHOT_PREFIX, KEEP_SNAPSHOTS)
        prunePrefix(PRE_IMPORT_PREFIX, KEEP_PRE_IMPORT)
    }

    private fun prunePrefix(prefix: String, keep: Int) {
        dir.listFiles()
            .orEmpty()
            .filter { it.isFile && it.name.startsWith("$prefix-") && it.name.endsWith(".json") }
            .sortedByDescending { it.lastModified() }
            .drop(keep)
            .forEach { it.delete() }
    }

    private fun resolve(fileName: String): File {
        if (fileName.contains('/') || fileName.contains('\\')) {
            throw BackupException("非法的快照文件名")
        }
        val file = File(dir, fileName).canonicalFile
        if (file.parentFile != dir.canonicalFile) {
            throw BackupException("非法的快照路径")
        }
        return file
    }

    private fun File.toInfo(): SnapshotInfo = SnapshotInfo(
        fileName = name,
        sizeBytes = length(),
        createdAt = lastModified(),
        preImport = name.startsWith("$PRE_IMPORT_PREFIX-")
    )

    companion object {
        private const val SNAPSHOT_PREFIX = "snapshot"
        private const val PRE_IMPORT_PREFIX = "pre-import"
        private const val KEEP_SNAPSHOTS = 7
        private const val KEEP_PRE_IMPORT = 3
    }
}
