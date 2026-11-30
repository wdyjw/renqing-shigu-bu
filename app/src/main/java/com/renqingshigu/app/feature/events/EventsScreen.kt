package com.renqingshigu.app.feature.events

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.renqingshigu.app.core.model.Direction
import com.renqingshigu.app.core.model.EventSummary
import com.renqingshigu.app.ui.common.formatDate
import com.renqingshigu.app.ui.common.formatMoney
import com.renqingshigu.app.ui.common.moneySemantics
import com.renqingshigu.app.ui.components.DirectionBadge
import com.renqingshigu.app.ui.components.EmptyState
import com.renqingshigu.app.ui.components.ScreenHeader
import com.renqingshigu.app.ui.ledgerViewModel

@Composable
fun EventsScreen(
    onEventClick: (String) -> Unit,
    onCreateEvent: () -> Unit,
    modifier: Modifier = Modifier
) {
    val viewModel: EventsViewModel = ledgerViewModel { EventsViewModel(it) }
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Column(modifier.fillMaxSize()) {
        ScreenHeader(
            title = "事件",
            large = true,
            actions = {
                IconButton(onClick = onCreateEvent) {
                    Icon(Icons.Filled.Add, contentDescription = "新建事件")
                }
            }
        )
        DirectionFilterRow(selected = state.filter, onSelect = viewModel::setFilter)
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(state.events, key = { it.event.id }) { summary ->
                EventCard(summary = summary, onClick = { onEventClick(summary.event.id) })
            }
            if (!state.loading && state.events.isEmpty()) {
                item {
                    EmptyState(
                        title = "还没有事件",
                        subtitle = "点右上角 + 新建第一个事件"
                    )
                }
            }
        }
    }
}

@Composable
private fun DirectionFilterRow(
    selected: Direction?,
    onSelect: (Direction?) -> Unit
) {
    Row(
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        FilterChip(
            selected = selected == null,
            onClick = { onSelect(null) },
            label = { Text("全部") }
        )
        FilterChip(
            selected = selected == Direction.IN,
            onClick = { onSelect(Direction.IN) },
            label = { Text("收礼") }
        )
        FilterChip(
            selected = selected == Direction.OUT,
            onClick = { onSelect(Direction.OUT) },
            label = { Text("送礼") }
        )
    }
}

@Composable
private fun EventCard(
    summary: EventSummary,
    onClick: () -> Unit
) {
    val event = summary.event
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = event.title,
                    modifier = Modifier.weight(1f),
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
                DirectionBadge(event.direction)
            }
            Spacer(Modifier.height(5.dp))
            Text(
                text = "${event.type?.name ?: "未分类"} · ${formatDate(event.date)}",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(10.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(Modifier.height(9.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "${summary.totals.personCount} 人",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.weight(1f))
                Text(
                    text = formatMoney(summary.totals.totalCents),
                    modifier = Modifier.moneySemantics(summary.totals.totalCents),
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            }
        }
    }
}
