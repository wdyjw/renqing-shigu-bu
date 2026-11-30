package com.renqingshigu.app.feature.events

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.renqingshigu.app.core.model.Direction
import com.renqingshigu.app.core.model.Event
import com.renqingshigu.app.core.model.EventReminder
import com.renqingshigu.app.core.reminder.ReminderTimes
import com.renqingshigu.app.ui.common.epochDayToLocalDate
import com.renqingshigu.app.ui.common.formatDate
import com.renqingshigu.app.ui.common.todayEpochDay
import com.renqingshigu.app.ui.components.ScreenHeader
import com.renqingshigu.app.ui.components.SectionTitle
import com.renqingshigu.app.ui.rememberLedgerRepository
import com.renqingshigu.app.ui.rememberReminderService
import java.time.Instant
import java.time.ZoneOffset
import java.util.UUID
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun EventCreateScreen(
    onBack: () -> Unit,
    onSaved: (eventId: String) -> Unit,
    modifier: Modifier = Modifier,
    initialDirection: Direction = Direction.IN
) {
    val repository = rememberLedgerRepository()
    val reminderService = rememberReminderService()
    val types by repository.observeEventTypes()
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val scope = rememberCoroutineScope()

    var title by rememberSaveable { mutableStateOf("") }
    var direction by remember(initialDirection) { mutableStateOf(initialDirection) }
    var selectedTypeId by rememberSaveable { mutableStateOf<String?>(null) }
    var dateEpochDay by remember { mutableStateOf(todayEpochDay()) }
    var location by rememberSaveable { mutableStateOf("") }
    var saving by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }
    var reminders by remember { mutableStateOf(emptyList<EventReminder>()) }

    LaunchedEffect(types) {
        if (selectedTypeId == null) {
            selectedTypeId = types.firstOrNull { !it.hidden }?.id
        }
    }

    Column(modifier.fillMaxSize()) {
        ScreenHeader(title = "新建事件", onBack = onBack)

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            SectionTitle("方向")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = direction == Direction.IN,
                    onClick = { direction = Direction.IN },
                    label = { Text("收礼") }
                )
                FilterChip(
                    selected = direction == Direction.OUT,
                    onClick = { direction = Direction.OUT },
                    label = { Text("送礼") }
                )
            }

            SectionTitle("事件名称")
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                placeholder = { Text("如：王家满月、老李家嫁女") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            SectionTitle("事件类型")
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                types.filter { !it.hidden }.forEach { type ->
                    FilterChip(
                        selected = selectedTypeId == type.id,
                        onClick = { selectedTypeId = type.id },
                        label = { Text(type.name) }
                    )
                }
            }

            SectionTitle("日期")
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { showDatePicker = true },
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                color = MaterialTheme.colorScheme.surface
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = formatDate(dateEpochDay),
                        modifier = Modifier.weight(1f)
                    )
                    Icon(Icons.Filled.DateRange, contentDescription = "选择日期")
                }
            }

            ReminderSection(
                eventEpochDay = dateEpochDay,
                reminders = reminders,
                onRemindersChange = { reminders = it }
            )

            SectionTitle("地点（选填）")
            OutlinedTextField(
                value = location,
                onValueChange = { location = it },
                placeholder = { Text("如：老家祠堂") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(16.dp))
        }

        Surface(color = MaterialTheme.colorScheme.background) {
            Button(
                onClick = {
                    val trimmed = title.trim()
                    if (trimmed.isNotEmpty() && !saving) {
                        saving = true
                        scope.launch {
                            val now = System.currentTimeMillis()
                            val eventId = UUID.randomUUID().toString()
                            repository.saveEvent(
                                Event(
                                    id = eventId,
                                    title = trimmed,
                                    type = types.firstOrNull { it.id == selectedTypeId },
                                    date = dateEpochDay,
                                    location = location.trim().ifBlank { null },
                                    direction = direction,
                                    createdAt = now,
                                    updatedAt = now
                                )
                            )
                            if (reminders.isNotEmpty()) {
                                reminderService.saveReminders(eventId, reminders)
                            }
                            onSaved(eventId)
                        }
                    }
                },
                enabled = title.isNotBlank() && !saving,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Text(if (saving) "保存中…" else "创建事件")
            }
        }
    }

    if (showDatePicker) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = epochDayToLocalDate(dateEpochDay)
                .atStartOfDay(ZoneOffset.UTC)
                .toInstant()
                .toEpochMilli()
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { millis ->
                            val pickedDay = Instant.ofEpochMilli(millis)
                                .atZone(ZoneOffset.UTC)
                                .toLocalDate()
                                .toEpochDay()
                            dateEpochDay = pickedDay
                            reminders = reminders.map { reminder ->
                                reminder.copy(
                                    triggerAt = ReminderTimes.triggerAt(
                                        eventEpochDay = pickedDay,
                                        offsetDays = reminder.offsetDays,
                                        hour = reminder.hour,
                                        minute = reminder.minute
                                    )
                                )
                            }
                        }
                        showDatePicker = false
                    }
                ) {
                    Text("确定")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("取消")
                }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }
}
