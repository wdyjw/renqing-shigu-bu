package com.renqingshigu.app.feature.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.renqingshigu.app.core.model.Direction
import com.renqingshigu.app.core.model.EntryWithContext
import com.renqingshigu.app.core.model.EventSummary
import com.renqingshigu.app.ui.common.formatMillisMonthDay
import com.renqingshigu.app.ui.common.formatMoney
import com.renqingshigu.app.ui.common.formatMonthDay
import com.renqingshigu.app.ui.common.moneySemantics
import com.renqingshigu.app.ui.components.DirectionBadge
import com.renqingshigu.app.ui.components.EventPickerSheet
import com.renqingshigu.app.ui.ledgerViewModel
import com.renqingshigu.app.ui.theme.BlueInk
import com.renqingshigu.app.ui.theme.BlueTint
import com.renqingshigu.app.ui.theme.Ink
import com.renqingshigu.app.ui.theme.OrangeInk
import com.renqingshigu.app.ui.theme.OrangeTint
import java.time.LocalDate

@Composable
fun HomeScreen(
    onSearch: () -> Unit,
    onOpenEvent: (String) -> Unit,
    onOpenPerson: (String) -> Unit,
    onOpenEntry: (String) -> Unit,
    onCreateEvent: (Direction) -> Unit,
    onOpenStats: () -> Unit,
    modifier: Modifier = Modifier
) {
    val viewModel: HomeViewModel = ledgerViewModel { HomeViewModel(it) }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val today = remember { LocalDate.now() }

    var pickerDirection by remember { mutableStateOf<Direction?>(null) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "人情世故簿",
                    style = MaterialTheme.typography.headlineMedium,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onSearch) {
                    Icon(Icons.Filled.Search, contentDescription = "搜索")
                }
            }
        }
        item {
            Text(
                text = "今天 · ${today.monthValue}月${today.dayOfMonth}日",
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        item {
            UpcomingCard(
                state = state,
                onOpenEvent = onOpenEvent
            )
        }

        item {
            QuickActions(
                onReceive = { pickerDirection = Direction.IN },
                onGive = { pickerDirection = Direction.OUT }
            )
        }

        item {
            OverviewCard(
                state = state,
                onOpenStats = onOpenStats
            )
        }

        item {
            Text(
                text = "最近记录",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 6.dp)
            )
        }
        item {
            RecentCard(
                records = state.recent,
                onOpenPerson = onOpenPerson
            )
        }
    }

    pickerDirection?.let { direction ->
        val filtered = remember(state.events, direction) {
            val todayEpochDay = LocalDate.now().toEpochDay()
            state.events
                .filter { it.event.direction == direction }
                .sortedWith(
                    compareBy<EventSummary> {
                        when {
                            it.event.date == todayEpochDay -> 0
                            it.event.date > todayEpochDay -> 1
                            else -> 2
                        }
                    }.thenBy {
                        if (it.event.date >= todayEpochDay) it.event.date else -it.event.date
                    }
                )
        }
        EventPickerSheet(
            title = if (direction == Direction.IN) "收礼 · 选择事件" else "送礼 · 选择事件",
            subtitle = "选择已有事件，或先新建一个",
            events = filtered,
            onDismiss = { pickerDirection = null },
            onSelect = { summary ->
                pickerDirection = null
                onOpenEntry(summary.event.id)
            },
            onCreate = {
                pickerDirection = null
                onCreateEvent(direction)
            },
            emptyHint = if (direction == Direction.IN) {
                "还没有收礼事件，先新建一个"
            } else {
                "还没有送礼事件，先新建一个"
            }
        )
    }
}

@Composable
private fun UpcomingCard(
    state: HomeUiState,
    onOpenEvent: (String) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.secondaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Notifications,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
                Spacer(Modifier.width(12.dp))
                Text(
                    text = "近 7 天事项",
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
                Spacer(Modifier.weight(1f))
                if (state.upcoming.isNotEmpty()) {
                    Text(
                        text = "${state.upcoming.size} 件",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            when {
                state.upcoming.isNotEmpty() -> {
                    Spacer(Modifier.height(8.dp))
                    state.upcoming.forEachIndexed { index, summary ->
                        UpcomingRow(summary) { onOpenEvent(summary.event.id) }
                        if (index != state.upcoming.lastIndex) {
                            HorizontalDivider(
                                modifier = Modifier.padding(vertical = 2.dp),
                                color = MaterialTheme.colorScheme.outlineVariant
                            )
                        }
                    }
                }

                state.nearestLater != null -> {
                    val nearest = state.nearestLater
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "近 7 天没有事项，最近一场：",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    UpcomingRow(nearest) { onOpenEvent(nearest.event.id) }
                }

                else -> {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "接下来没有已登记的事项。办事前先建一个事件，就能按天提醒。",
                        fontSize = 12.sp,
                        lineHeight = 18.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun compactDayLabel(epochDay: Long): String {
    val days = epochDay - LocalDate.now().toEpochDay()
    return when {
        days <= 0 -> "今天"
        days == 1L -> "明天"
        else -> "$days 天后"
    }
}

@Composable
private fun UpcomingRow(
    summary: EventSummary,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.width(62.dp)) {
            Text(
                text = formatMonthDay(summary.event.date),
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = compactDayLabel(summary.event.date),
                fontSize = 10.sp,
                maxLines = 1,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Column(Modifier.weight(1f)) {
            Text(
                text = summary.event.title,
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.sp
            )
            Text(
                text = "${summary.event.type?.name ?: "未分类"} · ${summary.totals.personCount} 人",
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        DirectionBadge(summary.event.direction)
        Spacer(Modifier.width(4.dp))
        Text("›", fontSize = 18.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun QuickActions(
    onReceive: () -> Unit,
    onGive: () -> Unit
) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        QuickAction(
            title = "收礼",
            subtitle = "别人送来多少",
            container = BlueTint,
            content = BlueInk,
            onClick = onReceive,
            modifier = Modifier.weight(1f)
        )
        QuickAction(
            title = "送礼",
            subtitle = "吃酒送了多少",
            container = OrangeTint,
            content = OrangeInk,
            onClick = onGive,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun QuickAction(
    title: String,
    subtitle: String,
    container: Color,
    content: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = container),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(title, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = content)
            Text(
                text = subtitle,
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun OverviewCard(
    state: HomeUiState,
    onOpenStats: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenStats),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "${state.year} 年",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.weight(1f))
                Text(
                    text = "查看统计 ›",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OverviewItem(
                    "收礼",
                    formatMoney(state.totalInCents),
                    BlueInk,
                    Modifier.weight(1f),
                    cents = state.totalInCents
                )
                OverviewItem(
                    "送礼",
                    formatMoney(state.totalOutCents),
                    OrangeInk,
                    Modifier.weight(1f),
                    cents = state.totalOutCents
                )
                OverviewItem(
                    "净额",
                    formattedNet(state.netCents),
                    Ink,
                    Modifier.weight(1f),
                    cents = state.netCents
                )
            }
            Spacer(Modifier.height(10.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(Modifier.height(9.dp))
            Text(
                text = "共 ${state.entryCount} 笔往来",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

private fun formattedNet(cents: Long): String =
    if (cents > 0) "+${formatMoney(cents)}" else formatMoney(cents)

@Composable
private fun OverviewItem(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier,
    cents: Long? = null
) {
    Column(modifier) {
        Text(label, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            text = value,
            modifier = cents?.let { Modifier.moneySemantics(it) } ?: Modifier,
            fontSize = 17.sp,
            fontWeight = FontWeight.Bold,
            color = valueColor
        )
    }
}

@Composable
private fun RecentCard(
    records: List<EntryWithContext>,
    onOpenPerson: (String) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        if (records.isEmpty()) {
            Text(
                text = "还没有往来记录。点上方「收礼」或「送礼」开始。",
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(16.dp)
            )
        } else {
            Column {
                records.forEachIndexed { index, record ->
                    RecentRow(record) { onOpenPerson(record.entry.personId) }
                    if (index != records.lastIndex) {
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            color = MaterialTheme.colorScheme.outlineVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RecentRow(
    record: EntryWithContext,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        DirectionBadge(record.entry.direction)
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(record.personName, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
            Text(
                text = "${record.eventTitle} · ${formatMillisMonthDay(record.entry.occurredAt)}",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Text(
            text = formatMoney(record.entry.amountCents),
            modifier = Modifier.moneySemantics(record.entry.amountCents),
            fontWeight = FontWeight.Bold,
            fontSize = 15.sp
        )
    }
}
