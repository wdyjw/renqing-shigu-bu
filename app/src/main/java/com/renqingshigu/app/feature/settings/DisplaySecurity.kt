package com.renqingshigu.app.feature.settings

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.renqingshigu.app.security.BiometricUnlocker
import com.renqingshigu.app.ui.rememberAppLockManager
import com.renqingshigu.app.ui.rememberAppSettings

private data class FontChoice(val scale: Float, val label: String, val hint: String)

private val fontChoices = listOf(
    FontChoice(1f, "标准", "按系统默认字号"),
    FontChoice(1.15f, "大", "适合日常阅读"),
    FontChoice(1.3f, "特大", "适合长辈")
)

private fun fontLabel(scale: Float): String =
    fontChoices.firstOrNull { kotlin.math.abs(it.scale - scale) < 0.01f }?.label ?: "标准"

@Composable
fun DisplaySecuritySection(modifier: Modifier = Modifier) {
    val settings = rememberAppSettings()
    val lockManager = rememberAppLockManager()
    val fontScale by settings.fontScale.collectAsStateWithLifecycle()
    val lockEnabled by settings.appLockEnabled.collectAsStateWithLifecycle()
    val hasPin by settings.hasPin.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val unlocker = remember(context) {
        (context as? FragmentActivity)?.let(::BiometricUnlocker)
    }
    val biometricAvailable = remember(unlocker) { unlocker?.isAvailable() == true }

    var showFontDialog by remember { mutableStateOf(false) }
    var showLockDialog by remember { mutableStateOf(false) }
    var showPinDialog by remember { mutableStateOf(false) }
    var pinForEnable by remember { mutableStateOf(false) }
    var lockError by remember { mutableStateOf<String?>(null) }

    fun enableWithBiometric() {
        if (unlocker == null || !biometricAvailable) {
            lockError = "当前设备没有可用的指纹或面容"
            return
        }
        lockError = null
        unlocker.authenticate(
            title = "开启应用锁",
            subtitle = "验证身份后开启",
            onSuccess = {
                settings.setAppLockEnabled(true)
                lockManager.unlock()
                showLockDialog = false
            },
            onError = { lockError = it }
        )
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showFontDialog = true }
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text("字号", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "当前：${fontLabel(fontScale)}",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = "›",
                    fontSize = 20.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 16.dp),
                color = MaterialTheme.colorScheme.outlineVariant
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        lockError = null
                        showLockDialog = true
                    }
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text("应用锁", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = if (lockEnabled) {
                            if (hasPin) "已开启 · 指纹 / PIN" else "已开启 · 指纹 / 面容"
                        } else {
                            "未开启"
                        },
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = "›",
                    fontSize = 20.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }

    if (showFontDialog) {
        AlertDialog(
            onDismissRequest = { showFontDialog = false },
            title = { Text("字号") },
            text = {
                Column {
                    fontChoices.forEach { choice ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    settings.setFontScale(choice.scale)
                                    showFontDialog = false
                                }
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = kotlin.math.abs(fontScale - choice.scale) < 0.01f,
                                onClick = {
                                    settings.setFontScale(choice.scale)
                                    showFontDialog = false
                                }
                            )
                            Spacer(Modifier.width(6.dp))
                            Column {
                                Text(choice.label, fontSize = 15.sp)
                                Text(
                                    text = choice.hint,
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                    Text(
                        text = "会叠加系统字号，最大不超过 1.6 倍。",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showFontDialog = false }) {
                    Text("关闭")
                }
            }
        )
    }

    if (showLockDialog) {
        AppLockDialog(
            enabled = lockEnabled,
            hasPin = hasPin,
            biometricAvailable = biometricAvailable,
            error = lockError,
            onEnableBiometric = ::enableWithBiometric,
            onSetPin = {
                showLockDialog = false
                if (!lockEnabled && hasPin) {
                    // 已有 PIN，直接开启。
                    settings.setAppLockEnabled(true)
                    lockManager.unlock()
                } else {
                    pinForEnable = !lockEnabled
                    showPinDialog = true
                }
            },
            onDisable = {
                settings.setAppLockEnabled(false)
                lockManager.onDisabled()
                showLockDialog = false
            },
            onDismiss = { showLockDialog = false }
        )
    }

    if (showPinDialog) {
        PinSetupDialog(
            onDismiss = { showPinDialog = false },
            onSave = { pin ->
                if (settings.setPin(pin)) {
                    if (pinForEnable) {
                        settings.setAppLockEnabled(true)
                        lockManager.unlock()
                    }
                    showPinDialog = false
                    showLockDialog = false
                    Toast.makeText(
                        context,
                        if (pinForEnable) "应用锁已开启" else "PIN 已更新",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        )
    }
}

@Composable
private fun AppLockDialog(
    enabled: Boolean,
    hasPin: Boolean,
    biometricAvailable: Boolean,
    error: String?,
    onEnableBiometric: () -> Unit,
    onSetPin: () -> Unit,
    onDisable: () -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("应用锁", style = MaterialTheme.typography.titleLarge)
                Text(
                    text = if (enabled) {
                        "已开启：冷启动或离开超过 5 分钟后，需要先解锁。"
                    } else {
                        "开启后，查看账本前需要验证身份。建议同时设置 6 位 PIN 作为备用。"
                    },
                    fontSize = 12.sp,
                    lineHeight = 18.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(2.dp))

                if (enabled) {
                    OutlinedButton(
                        onClick = onSetPin,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(if (hasPin) "修改 6 位 PIN" else "设置备用 PIN")
                    }
                    Button(
                        onClick = onDisable,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("关闭应用锁")
                    }
                } else {
                    if (biometricAvailable) {
                        Button(
                            onClick = onEnableBiometric,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("用指纹 / 面容开启")
                        }
                    }
                    OutlinedButton(
                        onClick = onSetPin,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(if (hasPin) "使用已有 PIN 开启" else "设置 6 位 PIN")
                    }
                }

                error?.let {
                    Text(
                        text = it,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.align(Alignment.End)
                ) {
                    Text("取消")
                }
            }
        }
    }
}

@Composable
private fun PinSetupDialog(
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    var pin by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("设置 6 位 PIN") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = pin,
                    onValueChange = { pin = it.filter { c -> c.isDigit() }.take(6); error = null },
                    label = { Text("输入 6 位 PIN") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = confirm,
                    onValueChange = { confirm = it.filter { c -> c.isDigit() }.take(6); error = null },
                    label = { Text("再次输入") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = "PIN 只以加盐哈希保存在本机，忘记后只能清除应用数据。",
                    fontSize = 11.sp,
                    lineHeight = 16.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                error?.let {
                    Text(it, fontSize = 12.sp, color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    when {
                        pin.length != 6 -> error = "请输入 6 位数字"
                        pin != confirm -> error = "两次输入不一致"
                        else -> onSave(pin)
                    }
                },
                enabled = pin.length == 6 && confirm.length == 6
            ) {
                Text("保存")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("取消")
            }
        }
    )
}
