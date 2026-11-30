package com.renqingshigu.app.feature.trash

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.renqingshigu.app.core.model.DeletedEntry
import com.renqingshigu.app.core.model.Event
import com.renqingshigu.app.ui.common.formatDate
import com.renqingshigu.app.ui.common.formatMillisDateTime
import com.renqingshigu.app.ui.common.formatMoney
import com.renqingshigu.app.ui.common.moneySemantics
import com.renqingshigu.app.ui.components.DirectionBadge
import com.renqingshigu.app.ui.components.EmptyState
import com.renqingshigu.app.ui.components.ScreenHeader
import com.renqingshigu.app.ui.components.SectionTitle
import com.renqingshigu.app.ui.ledgerViewModel
import com.renqingshigu.app.ui.rememberReminderService
import kotlinx.coroutines.launch

@Composable
fun TrashScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val viewModel: TrashViewModel = ledgerViewModel { TrashViewModel(it) }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val reminderService = rememberReminderService()
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    Column(modifier.fillMaxSize()) {
        ScreenHeader(title = "回收站", onBack = onBack)

        Column(
            modifier = Modifier.padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Text(
                    text = "删除的事件和记录会保留 30 天；超过 30 天自动清理。恢复事件时，它的往来记录会一起回来。",
                    fontSize = 12.sp,
                    lineHeight = 18.sp,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(14.dp)
                )
            }
        }

        if (!state.loading && state.isEmpty) {
            EmptyState(
                title = "回收站是空的",
                subtitle = "删除的事件和记录会出现在这里",
                modifier = Modifier.padding(16.dp)
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 10.dp,
                    bottom = 24.dp
                ),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (state.events.isNotEmpty()) {
                    item { SectionTitle("事件（${state.events.size}）") }
                    items(state.events, key = { "event-${it.id}" }) { event ->
                        DeletedEventRow(
                            event = event,
                            onRestore = {
                                viewModel.restoreEvent(event.id)
                                scope.launch { reminderService.rescheduleAll() }
                                Toast.makeText(context, "事件已恢复", Toast.LENGTH_SHORT).show()
                            }
                        )
                    }
                }

                if (state.entries.isNotEmpty()) {
                    item { SectionTitle("往来记录（${state.entries.size}）") }
                    items(state.entries, key = { "entry-${it.entry.id}" }) { entry ->
                        DeletedEntryRow(
                            item = entry,
                            onRestore = {
                                viewModel.restoreEntry(entry.entry.id)
                                Toast.makeText(context, "记录已恢复", Toast.LENGTH_SHORT).show()
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DeletedEventRow(
    event: Event,
    onRestore: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(event.title, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                Text(
                    text = "${event.type?.name ?: "未分类"} · ${formatDate(event.date)}",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                event.deletedAt?.let {
                    Text(
                        text = "删除于 ${formatMillisDateTime(it)}",
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            TextButton(onClick = onRestore) {
                Text("恢复")
            }
        }
    }
}

@Composable
private fun DeletedEntryRow(
    item: DeletedEntry,
    onRestore: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            DirectionBadge(item.entry.direction)
            Spacer(Modifier.width(8.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = item.personName ?: "已删除人员",
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp
                )
                Text(
                    text = "${item.eventTitle ?: "已删除事件"} · " +
                        formatMillisDateTime(item.entry.occurredAt),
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
                fontSize = 14.sp
            )
            TextButton(onClick = onRestore) {
                Text("恢复")
            }
        }
    }
}
