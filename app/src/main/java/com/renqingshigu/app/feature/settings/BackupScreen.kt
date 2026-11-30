package com.renqingshigu.app.feature.settings

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.renqingshigu.app.core.backup.BackupPreview
import com.renqingshigu.app.core.backup.ImportMode
import com.renqingshigu.app.core.backup.SnapshotInfo
import com.renqingshigu.app.ui.common.formatMillisDateTime
import com.renqingshigu.app.ui.components.ScreenHeader
import com.renqingshigu.app.ui.rememberBackupService
import com.renqingshigu.app.ui.rememberCsvExporter
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private data class PreviewState(
    val json: String,
    val preview: BackupPreview,
    val sourceName: String
)

@Composable
fun BackupScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val backupService = rememberBackupService()
    val csvExporter = rememberCsvExporter()

    var busy by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var previewState by remember { mutableStateOf<PreviewState?>(null) }
    var confirmOverwrite by remember { mutableStateOf(false) }
    var snapshots by remember { mutableStateOf<List<SnapshotInfo>>(emptyList()) }
    var refresh by remember { mutableIntStateOf(0) }
    val today = remember { LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE) }

    LaunchedEffect(refresh) {
        snapshots = withContext(Dispatchers.IO) { backupService.snapshots() }
    }

    val exportJsonLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        busy = true
        scope.launch {
            runCatching {
                val json = withContext(Dispatchers.IO) { backupService.exportJson() }
                withContext(Dispatchers.IO) { writeText(context, uri, json) }
            }.onSuccess {
                Toast.makeText(context, "JSON 备份已导出", Toast.LENGTH_SHORT).show()
            }.onFailure {
                errorMessage = it.message ?: "导出失败"
            }
            busy = false
        }
    }

    val exportCsvLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        busy = true
        scope.launch {
            runCatching {
                val csv = withContext(Dispatchers.IO) { csvExporter.export() }
                withContext(Dispatchers.IO) { writeText(context, uri, csv) }
            }.onSuccess {
                Toast.makeText(context, "CSV 已导出，可用 Excel 打开", Toast.LENGTH_SHORT).show()
            }.onFailure {
                errorMessage = it.message ?: "导出失败"
            }
            busy = false
        }
    }

    val openLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        busy = true
        scope.launch {
            runCatching {
                val text = withContext(Dispatchers.IO) { readText(context, uri) }
                val preview = withContext(Dispatchers.IO) { backupService.preview(text) }
                previewState = PreviewState(text, preview, displayName(context, uri))
            }.onFailure {
                errorMessage = it.message ?: "读取备份失败"
            }
            busy = false
        }
    }

    fun importBackup(mode: ImportMode) {
        val state = previewState ?: return
        busy = true
        scope.launch {
            runCatching {
                withContext(Dispatchers.IO) { backupService.import(state.json, mode) }
            }.onSuccess { result ->
                val label = if (mode == ImportMode.OVERWRITE) "覆盖导入完成" else "合并导入完成"
                Toast.makeText(
                    context,
                    "$label：${result.people} 人 · ${result.events} 场 · ${result.entries} 笔",
                    Toast.LENGTH_LONG
                ).show()
                previewState = null
                confirmOverwrite = false
                refresh++
            }.onFailure {
                errorMessage = it.message ?: "导入失败"
            }
            busy = false
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
    ) {
        ScreenHeader(title = "备份与恢复", onBack = onBack)
        if (busy) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }

        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(Modifier.padding(16.dp)) {
                    Text("完整备份", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "导出 JSON，包含人员、事件、往来记录、提醒与设置。建议定期保存到手机以外。",
                        fontSize = 12.sp,
                        lineHeight = 18.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = {
                            exportJsonLauncher.launch("renqing-backup-$today.json")
                        },
                        enabled = !busy,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("导出 JSON")
                    }
                    Spacer(Modifier.height(6.dp))
                    OutlinedButton(
                        onClick = {
                            busy = true
                            scope.launch {
                                runCatching {
                                    withContext(Dispatchers.IO) { backupService.createSnapshot() }
                                }.onSuccess {
                                    Toast.makeText(context, "快照已生成", Toast.LENGTH_SHORT).show()
                                    refresh++
                                }.onFailure {
                                    errorMessage = it.message ?: "快照生成失败"
                                }
                                busy = false
                            }
                        },
                        enabled = !busy,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("立即生成快照")
                    }
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(Modifier.padding(16.dp)) {
                    Text("恢复备份", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "选择之前导出的 JSON。导入前会自动生成快照，可选择覆盖或合并。设置项始终以本机为准。",
                        fontSize = 12.sp,
                        lineHeight = 18.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = {
                            openLauncher.launch(
                                arrayOf(
                                    "application/json",
                                    "text/plain",
                                    "application/octet-stream"
                                )
                            )
                        },
                        enabled = !busy,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("选择备份文件")
                    }
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(Modifier.padding(16.dp)) {
                    Text("表格导出", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "导出 CSV，带 UTF-8 BOM，Excel 直接打开不乱码。",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(12.dp))
                    OutlinedButton(
                        onClick = {
                            exportCsvLauncher.launch("renqing-export-$today.csv")
                        },
                        enabled = !busy,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("导出 CSV")
                    }
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(Modifier.padding(16.dp)) {
                    Text("应用内快照", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "每天自动快照，保留最近 7 份；每次导入前额外保存 3 份。只存在本机私有目录。",
                        fontSize = 12.sp,
                        lineHeight = 18.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(10.dp))

                    if (snapshots.isEmpty()) {
                        Text(
                            text = "还没有快照",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        snapshots.take(6).forEachIndexed { index, snapshot ->
                            if (index > 0) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(vertical = 4.dp),
                                    color = MaterialTheme.colorScheme.outlineVariant
                                )
                            }
                            SnapshotRow(
                                snapshot = snapshot,
                                enabled = !busy,
                                onRestore = {
                                    busy = true
                                    scope.launch {
                                        runCatching {
                                            val text = withContext(Dispatchers.IO) {
                                                backupService.readSnapshot(snapshot.fileName)
                                            }
                                            val preview = withContext(Dispatchers.IO) {
                                                backupService.preview(text)
                                            }
                                            previewState = PreviewState(
                                                json = text,
                                                preview = preview,
                                                sourceName = snapshot.fileName
                                            )
                                        }.onFailure {
                                            errorMessage = it.message ?: "读取快照失败"
                                        }
                                        busy = false
                                    }
                                }
                            )
                        }
                    }
                }
            }

            Text(
                text = "备份文件由你自己保管；本应用不申请网络权限，不会上传任何数据。",
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }

    previewState?.let { state ->
        ImportPreviewDialog(
            state = state,
            enabled = !busy,
            onMerge = { importBackup(ImportMode.MERGE) },
            onOverwrite = { confirmOverwrite = true },
            onDismiss = { previewState = null }
        )
    }

    if (confirmOverwrite) {
        AlertDialog(
            onDismissRequest = { confirmOverwrite = false },
            title = { Text("覆盖导入？") },
            text = {
                Text("会清空当前所有人员、事件、往来记录与提醒，再写入备份内容。导入前会自动生成快照，可在「应用内快照」里找回。")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmOverwrite = false
                        importBackup(ImportMode.OVERWRITE)
                    },
                    enabled = !busy
                ) {
                    Text("确认覆盖")
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmOverwrite = false }) {
                    Text("取消")
                }
            }
        )
    }

    errorMessage?.let { message ->
        AlertDialog(
            onDismissRequest = { errorMessage = null },
            title = { Text("操作失败") },
            text = { Text(message) },
            confirmButton = {
                TextButton(onClick = { errorMessage = null }) {
                    Text("知道了")
                }
            }
        )
    }
}

@Composable
private fun SnapshotRow(
    snapshot: SnapshotInfo,
    enabled: Boolean,
    onRestore: () -> Unit
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(
                text = formatMillisDateTime(snapshot.createdAt),
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = buildString {
                    append(if (snapshot.preImport) "导入前快照" else "自动快照")
                    append(" · ")
                    append(formatSize(snapshot.sizeBytes))
                },
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        TextButton(onClick = onRestore, enabled = enabled) {
            Text("恢复")
        }
    }
}

@Composable
private fun ImportPreviewDialog(
    state: PreviewState,
    enabled: Boolean,
    onMerge: () -> Unit,
    onOverwrite: () -> Unit,
    onDismiss: () -> Unit
) {
    val preview = state.preview
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("备份预览") },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 360.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text("来源：${state.sourceName}", fontSize = 12.sp)
                Text("导出时间：${formatExportedAt(preview.exportedAt)}", fontSize = 12.sp)
                Text("应用版本：${preview.appVersion}", fontSize = 12.sp)
                Text(
                    text = "${preview.peopleCount} 人 · ${preview.eventCount} 场事件 · " +
                        "${preview.entryCount} 笔往来 · ${preview.reminderCount} 条提醒",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = if (preview.checksumValid) "校验通过" else "校验失败，无法导入",
                    fontSize = 12.sp,
                    color = if (preview.checksumValid) {
                        MaterialTheme.colorScheme.secondary
                    } else {
                        MaterialTheme.colorScheme.error
                    }
                )
                Text(
                    text = "合并：保留较新的数据；覆盖：清空当前数据后写入备份。两种方式都会先生成快照。",
                    fontSize = 11.sp,
                    lineHeight = 17.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Row {
                TextButton(
                    onClick = onMerge,
                    enabled = enabled && preview.checksumValid
                ) {
                    Text("合并导入")
                }
                TextButton(
                    onClick = onOverwrite,
                    enabled = enabled && preview.checksumValid
                ) {
                    Text("覆盖导入")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("取消")
            }
        }
    )
}

private fun writeText(context: Context, uri: Uri, text: String) {
    val stream = context.contentResolver.openOutputStream(uri, "wt")
        ?: throw IllegalStateException("无法写入所选文件")
    stream.use { it.write(text.toByteArray(Charsets.UTF_8)) }
}

private fun readText(context: Context, uri: Uri): String {
    val size = runCatching {
        context.contentResolver.openAssetFileDescriptor(uri, "r")?.use { it.length }
    }.getOrNull() ?: -1L
    if (size > MAX_IMPORT_BYTES) {
        throw IllegalStateException("备份文件过大")
    }

    val stream = context.contentResolver.openInputStream(uri)
        ?: throw IllegalStateException("无法读取所选文件")
    return stream.use { input ->
        val text = input.bufferedReader(Charsets.UTF_8).readText()
        if (text.length > MAX_IMPORT_CHARS) {
            throw IllegalStateException("备份文件过大")
        }
        text
    }
}

private fun displayName(context: Context, uri: Uri): String {
    return runCatching {
        context.contentResolver.query(
            uri,
            arrayOf(OpenableColumns.DISPLAY_NAME),
            null,
            null,
            null
        )?.use { cursor ->
            if (cursor.moveToFirst()) cursor.getString(0) else null
        }
    }.getOrNull() ?: uri.lastPathSegment ?: "所选文件"
}

private fun formatExportedAt(raw: String): String =
    runCatching { formatMillisDateTime(java.time.Instant.parse(raw).toEpochMilli()) }
        .getOrDefault(raw)

private fun formatSize(bytes: Long): String = when {
    bytes >= 1024 * 1024 -> "%.1f MB".format(bytes / 1024.0 / 1024.0)
    bytes >= 1024 -> "%.0f KB".format(bytes / 1024.0)
    else -> "$bytes B"
}

private const val MAX_IMPORT_BYTES = 20L * 1024 * 1024
private const val MAX_IMPORT_CHARS = 20 * 1024 * 1024
