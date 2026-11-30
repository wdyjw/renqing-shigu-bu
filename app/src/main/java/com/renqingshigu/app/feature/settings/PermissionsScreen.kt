package com.renqingshigu.app.feature.settings

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.renqingshigu.app.reminder.NotificationHelper
import com.renqingshigu.app.reminder.ReminderPermissions
import com.renqingshigu.app.ui.components.ScreenHeader
import com.renqingshigu.app.ui.rememberLedgerRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

@Composable
fun PermissionsScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val repository = rememberLedgerRepository()
    val scope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current
    var statusTick by remember { mutableIntStateOf(0) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                statusTick++
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val notificationsEnabled = remember(statusTick) {
        ReminderPermissions.notificationsEnabled(context)
    }
    val exactAlarmEnabled = remember(statusTick) {
        ReminderPermissions.canScheduleExactAlarms(context)
    }
    val (brandName, brandSteps) = remember {
        ReminderPermissions.backgroundGuidance()
    }

    var askedNotificationOnce by rememberSaveable { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {
        statusTick++
    }

    fun requestNotificationPermission() {
        val permissionMissing = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED

        when {
            permissionMissing && !askedNotificationOnce -> {
                askedNotificationOnce = true
                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }

            else -> ReminderPermissions.openNotificationSettings(context)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
    ) {
        ScreenHeader(title = "提醒权限", onBack = onBack)

        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(Modifier.padding(16.dp)) {
                    Text(
                        text = "应用内事项始终可用",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "即使通知被系统拦截，打开首页也能看到「近 7 天事项」。下面的设置只影响到点弹通知的及时性。",
                        fontSize = 12.sp,
                        lineHeight = 18.sp,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(Modifier.padding(16.dp)) {
                    PermissionRow(
                        title = "通知权限",
                        subtitle = if (notificationsEnabled) {
                            "已开启，到点会弹通知"
                        } else {
                            "未开启，只能靠应用内事项"
                        },
                        statusOk = notificationsEnabled,
                        action = if (notificationsEnabled) "通知设置" else "去开启",
                        onAction = ::requestNotificationPermission
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 10.dp),
                        color = MaterialTheme.colorScheme.outlineVariant
                    )
                    PermissionRow(
                        title = "精确闹钟",
                        subtitle = when {
                            Build.VERSION.SDK_INT < Build.VERSION_CODES.S ->
                                "当前系统不需要单独授权"

                            exactAlarmEnabled -> "已允许，提醒更准时"
                            else -> "未允许，提醒可能延迟"
                        },
                        statusOk = exactAlarmEnabled,
                        action = if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
                            null
                        } else {
                            "去设置"
                        },
                        onAction = { ReminderPermissions.openExactAlarmSettings(context) }
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 10.dp),
                        color = MaterialTheme.colorScheme.outlineVariant
                    )
                    PermissionRow(
                        title = "后台运行",
                        subtitle = "国产系统可能限制后台与自启动",
                        statusOk = null,
                        action = "打开应用设置",
                        onAction = { ReminderPermissions.openAppDetails(context) }
                    )
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(Modifier.padding(16.dp)) {
                    Text(
                        text = "$brandName 后台设置建议",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Spacer(Modifier.height(8.dp))
                    brandSteps.forEach { step ->
                        Row(
                            modifier = Modifier.padding(vertical = 3.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Text(
                                text = "·",
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.secondary
                            )
                            Text(
                                text = step,
                                fontSize = 12.sp,
                                lineHeight = 18.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(start = 6.dp)
                            )
                        }
                    }
                }
            }

            OutlinedButton(
                onClick = {
                    if (!NotificationHelper.canPostNotifications(context)) {
                        Toast.makeText(context, "请先开启通知权限", Toast.LENGTH_SHORT).show()
                        requestNotificationPermission()
                    } else {
                        scope.launch {
                            val latest = repository.observeEventSummaries().first().firstOrNull()
                            NotificationHelper.showTest(
                                context = context,
                                eventId = latest?.event?.id,
                                eventTitle = latest?.event?.title
                            )
                            Toast.makeText(context, "测试通知已发送", Toast.LENGTH_SHORT).show()
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("发送测试通知")
            }

            Button(
                onClick = { ReminderPermissions.openAppDetails(context) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("打开应用详情设置")
            }

            Text(
                text = "本应用不申请网络权限，提醒与数据都在本机完成。",
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun PermissionRow(
    title: String,
    subtitle: String,
    statusOk: Boolean?,
    action: String?,
    onAction: () -> Unit
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(title, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                if (statusOk != null) {
                    Spacer(Modifier.padding(horizontal = 3.dp))
                    Text(
                        text = if (statusOk) "已开启" else "未开启",
                        fontSize = 11.sp,
                        color = if (statusOk) {
                            MaterialTheme.colorScheme.secondary
                        } else {
                            MaterialTheme.colorScheme.error
                        }
                    )
                }
            }
            Text(
                text = subtitle,
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (action != null) {
            TextButton(onClick = onAction) {
                Text(action, fontSize = 12.sp)
            }
        }
    }
}
