package com.renqingshigu.app.feature.people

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
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.renqingshigu.app.core.model.EntryWithEvent
import com.renqingshigu.app.ui.common.formatMillisDate
import com.renqingshigu.app.ui.common.formatMillisMonthDay
import com.renqingshigu.app.ui.common.formatMoney
import com.renqingshigu.app.ui.common.moneySemantics
import com.renqingshigu.app.ui.common.signedMoney
import com.renqingshigu.app.ui.components.DirectionBadge
import com.renqingshigu.app.ui.components.EmptyState
import com.renqingshigu.app.ui.components.EventPickerSheet
import com.renqingshigu.app.ui.components.ScreenHeader
import com.renqingshigu.app.ui.components.SectionTitle
import com.renqingshigu.app.ui.ledgerViewModel
import com.renqingshigu.app.ui.rememberLedgerRepository
import com.renqingshigu.app.ui.theme.BlueInk

@Composable
fun PersonDetailScreen(
    personId: String,
    onBack: () -> Unit,
    onAddEntry: (String) -> Unit,
    onCreateEvent: () -> Unit,
    modifier: Modifier = Modifier
) {
    val viewModel: PersonDetailViewModel = ledgerViewModel(key = "person-$personId") {
        PersonDetailViewModel(it, personId)
    }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val repository = rememberLedgerRepository()
    val events by repository.observeEventSummaries()
        .collectAsStateWithLifecycle(initialValue = emptyList())
    var showEventPicker by remember { mutableStateOf(false) }

    Column(modifier.fillMaxSize()) {
        ScreenHeader(
            title = state.person?.name ?: "人员",
            subtitle = state.person?.tags
                ?.joinToString(" · ") { it.name }
                ?.takeIf { it.isNotBlank() },
            onBack = onBack
        )

        when {
            state.loading -> {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }

            state.person == null -> {
                EmptyState(
                    title = "人员不存在或已删除",
                    modifier = Modifier.padding(16.dp)
                )
            }

            else -> {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item { ReferenceCard(state) }
                    item {
                        PersonFilterRow(
                            selected = state.filter,
                            onSelect = viewModel::setFilter
                        )
                    }
                    item { SectionTitle("往来记录（${state.totalCount}）") }

                    if (state.entries.isEmpty()) {
                        item {
                            EmptyState(
                                title = "暂无往来记录",
                                subtitle = "点下方「记一笔」开始"
                            )
                        }
                    } else {
                        items(state.entries, key = { it.entry.id }) { item ->
                            PersonEntryRow(item)
                        }
                        if (state.hasMore) {
                            item {
                                OutlinedButton(
                                    onClick = viewModel::loadMore,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("加载更多（${state.visibleCount} / ${state.totalCount}）")
                                }
                            }
                        } else {
                            item {
                                Text(
                                    text = "已全部展示 · 共 ${state.totalCount} 条",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 8.dp)
                                )
                            }
                        }
                    }
                }

                Surface(color = MaterialTheme.colorScheme.background) {
                    Button(
                        onClick = { showEventPicker = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                    ) {
                        Text("＋ 记一笔")
                    }
                }
            }
        }
    }

    if (showEventPicker) {
        EventPickerSheet(
            title = "选择事件",
            subtitle = "为 ${state.person?.name ?: "该人员"} 记一笔",
            events = events,
            onDismiss = { showEventPicker = false },
            onSelect = { summary ->
                showEventPicker = false
                onAddEntry(summary.event.id)
            },
            onCreate = {
                showEventPicker = false
                onCreateEvent()
            },
            emptyHint = "还没有事件，先新建一个"
        )
    }
}

@Composable
private fun ReferenceCard(state: PersonDetailUiState) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFF2F7FE)),
        border = BorderStroke(1.dp, Color(0x2E2A78D6))
    ) {
        Column(Modifier.padding(18.dp)) {
            Text(
                text = "还礼参考",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = BlueInk,
                letterSpacing = 1.sp
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "最近一次他送你",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = state.lastIn?.let { formatMoney(it.entry.amountCents) } ?: "—",
                modifier = state.lastIn?.let {
                    Modifier.moneySemantics(it.entry.amountCents)
                } ?: Modifier,
                fontSize = 30.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = state.lastIn?.let {
                    "${formatMillisDate(it.entry.occurredAt)} · ${it.eventTitle}"
                } ?: "暂无对方送你的记录",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            HorizontalDivider(
                modifier = Modifier.padding(vertical = 14.dp),
                color = Color(0x252A78D6)
            )

            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                RefItem(
                    label = "你送他最近一次",
                    value = state.lastOut?.let { formatMoney(it.entry.amountCents) } ?: "—",
                    sub = state.lastOut?.let {
                        "${formatMillisDate(it.entry.occurredAt)} · ${it.eventTitle}"
                    } ?: "暂无",
                    modifier = Modifier.weight(1f)
                )
                RefItem(
                    label = "累计净额",
                    value = signedMoney(state.totalInCents - state.totalOutCents),
                    sub = "收 ${formatMoney(state.totalInCents)} · 送 ${formatMoney(state.totalOutCents)}",
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun RefItem(
    label: String,
    value: String,
    sub: String,
    modifier: Modifier = Modifier
) {
    Column(modifier) {
        Text(
            text = label,
            fontSize = 11.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = sub,
            fontSize = 11.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun PersonFilterRow(
    selected: EntryFilter,
    onSelect: (EntryFilter) -> Unit
) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(
            selected = selected == EntryFilter.ALL,
            onClick = { onSelect(EntryFilter.ALL) },
            label = { Text("全部") }
        )
        FilterChip(
            selected = selected == EntryFilter.IN,
            onClick = { onSelect(EntryFilter.IN) },
            label = { Text("只看收") }
        )
        FilterChip(
            selected = selected == EntryFilter.OUT,
            onClick = { onSelect(EntryFilter.OUT) },
            label = { Text("只看送") }
        )
    }
}

@Composable
private fun PersonEntryRow(item: EntryWithEvent) {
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
            Text(
                text = formatMillisMonthDay(item.entry.occurredAt),
                modifier = Modifier.width(38.dp),
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            DirectionBadge(item.entry.direction)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = item.eventTitle,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val detail = listOfNotNull(item.eventTypeName, item.entry.item, item.entry.note)
                    .filter { it.isNotBlank() }
                    .joinToString(" · ")
                Text(
                    text = if (detail.isEmpty()) {
                        formatMillisDate(item.entry.occurredAt)
                    } else {
                        "${formatMillisDate(item.entry.occurredAt)} · $detail"
                    },
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = formatMoney(item.entry.amountCents),
                modifier = Modifier.moneySemantics(item.entry.amountCents),
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp
            )
        }
    }
}
