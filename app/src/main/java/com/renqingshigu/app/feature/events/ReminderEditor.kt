package com.renqingshigu.app.feature.events

import android.Manifest
import android.app.TimePickerDialog
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.renqingshigu.app.core.model.Event
import com.renqingshigu.app.core.model.EventReminder
import com.renqingshigu.app.core.reminder.ReminderTimes
import com.renqingshigu.app.reminder.ReminderPermissions
import com.renqingshigu.app.ui.common.formatDate
import com.renqingshigu.app.ui.common.formatMillisDateTime
import com.renqingshigu.app.ui.components.SectionTitle
import java.util.UUID

private val offsetPresets = listOf(0, 1, 2, 3, 7)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReminderSection(
    eventEpochDay: Long,
    reminders: List<EventReminder>,
    onRemindersChange: (List<EventReminder>) -> Unit,
    modifier: Modifier = Modifier,
    showTitle: Boolean = true
) {
    val context = LocalContext.current
    var showAddDialog by remember { mutableStateOf(false) }
    var notificationsOn by remember {
        mutableStateOf(ReminderPermissions.notificationsEnabled(context))
    }
    var exactAlarmOn by remember {
        mutableStateOf(ReminderPermissions.canScheduleExactAlarms(context))
    }
    var askedNotificationOnce by rememberSaveable { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        notificationsOn = granted || ReminderPermissions.notificationsEnabled(context)
    }

    LifecycleResumeEffect(Unit) {
        notificationsOn = ReminderPermissions.notificationsEnabled(context)
        exactAlarmOn = ReminderPermissions.canScheduleExactAlarms(context)
        onPauseOrDispose { }
    }

    fun requestNotifications() {
        notificationsOn = ReminderPermissions.notificationsEnabled(context)
        val permissionMissing = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED

        when {
            // 第一次给系统弹窗；被拒后再次点击直接去通知设置，避免无效重试。
            permissionMissing && !askedNotificationOnce -> {
                askedNotificationOnce = true
                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }

            permissionMissing || !notificationsOn -> {
                ReminderPermissions.openNotificationSettings(context)
            }
        }
    }

    Column(modifier.fillMaxWidth()) {
        if (showTitle) {
            SectionTitle("提醒")
        }
        Text(
            text = "到日子前提醒自己。即使系统通知被拦截，首页「近 7 天事项」也能看到。",
            fontSize = 12.sp,
            lineHeight = 18.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(8.dp))

        if (reminders.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                reminders.sortedBy { it.triggerAt }.forEach { reminder ->
                    ReminderRow(
                        reminder = reminder,
                        onDelete = {
                            onRemindersChange(reminders - reminder)
                        }
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
        }

        OutlinedButton(
            onClick = { showAddDialog = true },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("＋ 添加提醒")
        }

        if (reminders.isNotEmpty() && !notificationsOn) {
            PermissionNote(
                text = "系统通知未开启，应用内事项仍可用",
                action = "去开启",
                onAction = ::requestNotifications
            )
        }
        if (reminders.isNotEmpty() && !exactAlarmOn) {
            PermissionNote(
                text = "精确闹钟未开启，提醒可能延迟",
                action = "去设置",
                onAction = { ReminderPermissions.openExactAlarmSettings(context) }
            )
        }
    }

    if (showAddDialog) {
        AddReminderDialog(
            eventEpochDay = eventEpochDay,
            existing = reminders,
            onDismiss = { showAddDialog = false },
            onAdd = { reminder ->
                requestNotifications()
                onRemindersChange(
                    (reminders + reminder).sortedBy { it.triggerAt }
                )
                showAddDialog = false
            }
        )
    }
}

@Composable
private fun ReminderRow(
    reminder: EventReminder,
    onDelete: () -> Unit
) {
    val isPast = reminder.triggerAt <= System.currentTimeMillis()
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = "${ReminderTimes.offsetLabel(reminder.offsetDays)} " +
                        ReminderTimes.timeLabel(reminder.hour, reminder.minute),
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp
                )
                Text(
                    text = if (isPast) {
                        "时间已过，不会提醒"
                    } else {
                        "将于 ${formatMillisDateTime(reminder.triggerAt)} 提醒"
                    },
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Filled.Close, contentDescription = "删除提醒")
            }
        }
    }
}

@Composable
private fun PermissionNote(
    text: String,
    action: String,
    onAction: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp),
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
    ) {
        Row(
            modifier = Modifier.padding(start = 10.dp, end = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = text,
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f)
            )
            TextButton(onClick = onAction) {
                Text(action, fontSize = 12.sp)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddReminderDialog(
    eventEpochDay: Long,
    existing: List<EventReminder>,
    onDismiss: () -> Unit,
    onAdd: (EventReminder) -> Unit
) {
    val context = LocalContext.current
    var offsetDays by rememberSaveable { mutableIntStateOf(1) }
    var hour by rememberSaveable { mutableIntStateOf(9) }
    var minute by rememberSaveable { mutableIntStateOf(0) }

    val triggerAt = ReminderTimes.triggerAt(eventEpochDay, offsetDays, hour, minute)
    val isFuture = triggerAt > System.currentTimeMillis()
    val duplicate = existing.any {
        it.offsetDays == offsetDays && it.hour == hour && it.minute == minute
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("添加提醒") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("提前天数", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    offsetPresets.forEach { days ->
                        FilterChip(
                            selected = offsetDays == days,
                            onClick = { offsetDays = days },
                            label = { Text(ReminderTimes.offsetLabel(days)) }
                        )
                    }
                }

                Spacer(Modifier.height(4.dp))
                Text("提醒时间", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                OutlinedButton(
                    onClick = {
                        TimePickerDialog(
                            context,
                            { _, pickedHour, pickedMinute ->
                                hour = pickedHour
                                minute = pickedMinute
                            },
                            hour,
                            minute,
                            true
                        ).show()
                    }
                ) {
                    Text(
                        ReminderTimes.timeLabel(hour, minute),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Spacer(Modifier.height(4.dp))
                Text(
                    text = when {
                        duplicate -> "已经有相同的提醒"
                        isFuture -> "将于 ${formatMillisDateTime(triggerAt)} 提醒"
                        else -> "这个时间已经过了，请调整提前天数或时间"
                    },
                    fontSize = 12.sp,
                    lineHeight = 18.sp,
                    color = if (isFuture && !duplicate) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        MaterialTheme.colorScheme.error
                    }
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onAdd(
                        EventReminder(
                            id = UUID.randomUUID().toString(),
                            eventId = "",
                            triggerAt = triggerAt,
                            offsetDays = offsetDays,
                            hour = hour,
                            minute = minute,
                            enabled = true
                        )
                    )
                },
                enabled = isFuture && !duplicate
            ) {
                Text("添加")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("取消")
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReminderSheet(
    event: Event,
    reminders: List<EventReminder>,
    onDismiss: () -> Unit,
    onSave: (List<EventReminder>) -> Unit
) {
    var draft by remember(reminders) { mutableStateOf(reminders) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.9f)
                .padding(horizontal = 16.dp)
        ) {
            Text("事件提醒", style = MaterialTheme.typography.titleLarge)
            Text(
                text = "${event.title} · ${formatDate(event.date)}",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(10.dp))
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
            ) {
                ReminderSection(
                    eventEpochDay = event.date,
                    reminders = draft,
                    onRemindersChange = { draft = it },
                    showTitle = false
                )
            }
            Button(
                onClick = { onSave(draft) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 16.dp)
            ) {
                Text("保存提醒")
            }
        }
    }
}
