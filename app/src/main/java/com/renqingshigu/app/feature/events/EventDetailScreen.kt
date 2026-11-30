package com.renqingshigu.app.feature.events

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.renqingshigu.app.core.model.EntryWithPerson
import com.renqingshigu.app.core.model.EventReminder
import com.renqingshigu.app.core.reminder.ReminderTimes
import com.renqingshigu.app.ui.common.formatDate
import com.renqingshigu.app.ui.common.formatMoney
import com.renqingshigu.app.ui.common.moneySemantics
import com.renqingshigu.app.ui.components.DirectionBadge
import com.renqingshigu.app.ui.components.EmptyState
import com.renqingshigu.app.ui.components.ScreenHeader
import com.renqingshigu.app.ui.components.SectionTitle
import com.renqingshigu.app.ui.ledgerViewModel
import com.renqingshigu.app.ui.rememberLedgerRepository
import com.renqingshigu.app.ui.rememberReminderService
import kotlinx.coroutines.launch

@Composable
fun EventDetailScreen(
    eventId: String,
    onBack: () -> Unit,
    onContinue: () -> Unit,
    modifier: Modifier = Modifier
) {
    val viewModel: EventDetailViewModel = ledgerViewModel(key = "event-$eventId") {
        EventDetailViewModel(it, eventId)
    }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val reminderService = rememberReminderService()
    val repository = rememberLedgerRepository()
    var showReminderSheet by remember { mutableStateOf(false) }
    var showEventMenu by remember { mutableStateOf(false) }
    var confirmDeleteEvent by remember { mutableStateOf(false) }
    var pendingDeleteEntry by remember { mutableStateOf<EntryWithPerson?>(null) }

    Column(modifier.fillMaxSize()) {
        ScreenHeader(
            title = state.event?.title ?: "事件",
            subtitle = state.event?.let {
                "${it.type?.name ?: "未分类"} · ${formatDate(it.date)}"
            },
            onBack = onBack,
            actions = {
                IconButton(
                    onClick = {
                        if (state.event == null) {
                            Toast.makeText(context, "事件不存在或已删除", Toast.LENGTH_SHORT).show()
                        } else {
                            showReminderSheet = true
                        }
                    }
                ) {
                    Icon(
                        Icons.Filled.Notifications,
                        contentDescription = "事件提醒",
                        tint = if (state.reminders.isEmpty()) {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        } else {
                            MaterialTheme.colorScheme.secondary
                        }
                    )
                }
                IconButton(
                    onClick = {
                        Toast.makeText(context, "编辑事件将在后续版本接入", Toast.LENGTH_SHORT).show()
                    }
                ) {
                    Icon(Icons.Filled.Edit, contentDescription = "编辑")
                }
                Box {
                    IconButton(onClick = { showEventMenu = true }) {
                        Icon(Icons.Filled.MoreVert, contentDescription = "更多")
                    }
                    DropdownMenu(
                        expanded = showEventMenu,
                        onDismissRequest = { showEventMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("删除事件") },
                            onClick = {
                                showEventMenu = false
                                confirmDeleteEvent = true
                            }
                        )
                    }
                }
            }
        )

        when {
            state.loading -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }

            state.event == null -> {
                EmptyState(
                    title = "事件不存在或已删除",
                    modifier = Modifier.padding(16.dp)
                )
            }

            else -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        EventSummaryCard(
                            totalCents = state.totalCents,
                            personCount = state.personCount,
                            entryCount = state.entries.size,
                            reminders = state.reminders,
                            onManageReminders = { showReminderSheet = true },
                            onContinue = onContinue
                        )
                    }
                    item { SectionTitle("本场记录") }
                    if (state.entries.isEmpty()) {
                        item {
                            EmptyState(
                                title = "还没有记录",
                                subtitle = "点上方「继续录入」开始"
                            )
                        }
                    } else {
                        items(state.entries, key = { it.entry.id }) { item ->
                            EventEntryRow(
                                item = item,
                                onDelete = { pendingDeleteEntry = item }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showReminderSheet) {
        state.event?.let { event ->
            ReminderSheet(
                event = event,
                reminders = state.reminders,
                onDismiss = { showReminderSheet = false },
                onSave = { reminders ->
                    scope.launch {
                        reminderService.saveReminders(event.id, reminders)
                        showReminderSheet = false
                    }
                }
            )
        }
    }

    if (confirmDeleteEvent) {
        val event = state.event
        AlertDialog(
            onDismissRequest = { confirmDeleteEvent = false },
            title = { Text("删除事件？") },
            text = {
                Text(
                    "「${event?.title ?: "该事件"}」和它的 ${state.entries.size} 条记录会移入回收站，30 天内可恢复。"
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmDeleteEvent = false
                        val target = event ?: return@TextButton
                        scope.launch {
                            repository.softDeleteEvent(target.id, System.currentTimeMillis())
                            runCatching { reminderService.rescheduleAll() }
                            Toast.makeText(context, "事件已移入回收站", Toast.LENGTH_SHORT).show()
                            onBack()
                        }
                    }
                ) {
                    Text("删除")
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDeleteEvent = false }) {
                    Text("取消")
                }
            }
        )
    }

    pendingDeleteEntry?.let { item ->
        AlertDialog(
            onDismissRequest = { pendingDeleteEntry = null },
            title = { Text("删除这笔记录？") },
            text = {
                Text(
                    "${item.personName} · ${formatMoney(item.entry.amountCents)} 会移入回收站，30 天内可恢复。"
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val target = item
                        pendingDeleteEntry = null
                        scope.launch {
                            repository.softDeleteEntry(target.entry.id, System.currentTimeMillis())
                            Toast.makeText(context, "记录已移入回收站", Toast.LENGTH_SHORT).show()
                        }
                    }
                ) {
                    Text("删除")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteEntry = null }) {
                    Text("取消")
                }
            }
        )
    }
}

@Composable
private fun EventSummaryCard(
    totalCents: Long,
    personCount: Int,
    entryCount: Int,
    reminders: List<EventReminder>,
    onManageReminders: () -> Unit,
    onContinue: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(
                text = formatMoney(totalCents),
                modifier = Modifier.moneySemantics(totalCents),
                fontSize = 30.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "$personCount 人 · $entryCount 笔",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = reminderSummary(reminders),
                    modifier = Modifier.weight(1f),
                    fontSize = 12.sp,
                    color = if (reminders.isEmpty()) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    }
                )
                TextButton(onClick = onManageReminders) {
                    Text(if (reminders.isEmpty()) "设置提醒" else "修改提醒")
                }
            }
            Spacer(Modifier.height(6.dp))
            Button(
                onClick = onContinue,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("＋ 继续录入")
            }
        }
    }
}

private fun reminderSummary(reminders: List<EventReminder>): String {
    if (reminders.isEmpty()) return "还没有设置提醒"
    val sorted = reminders.sortedBy { it.triggerAt }
    val shown = sorted.take(2).joinToString("、") {
        "${ReminderTimes.offsetLabel(it.offsetDays)} ${ReminderTimes.timeLabel(it.hour, it.minute)}"
    }
    return if (sorted.size > 2) "提醒：$shown 等 ${sorted.size} 条" else "提醒：$shown"
}

@Composable
private fun EventEntryRow(
    item: EntryWithPerson,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            DirectionBadge(item.entry.direction)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = item.personName,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp
                )
                val detail = listOfNotNull(item.entry.item, item.entry.note)
                    .filter { it.isNotBlank() }
                    .joinToString(" · ")
                if (detail.isNotEmpty()) {
                    Text(
                        text = detail,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Text(
                text = formatMoney(item.entry.amountCents),
                modifier = Modifier.moneySemantics(item.entry.amountCents),
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp
            )
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Filled.Delete,
                    contentDescription = "删除记录",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
