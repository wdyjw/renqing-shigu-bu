package com.renqingshigu.app.feature.search

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.renqingshigu.app.core.model.EntryWithContext
import com.renqingshigu.app.core.model.EventSummary
import com.renqingshigu.app.core.model.Person
import com.renqingshigu.app.ui.common.formatDate
import com.renqingshigu.app.ui.common.formatMillisDate
import com.renqingshigu.app.ui.common.formatMoney
import com.renqingshigu.app.ui.common.moneySemantics
import com.renqingshigu.app.ui.components.DirectionBadge
import com.renqingshigu.app.ui.components.EmptyState
import com.renqingshigu.app.ui.components.SectionTitle
import com.renqingshigu.app.ui.ledgerViewModel

@Composable
fun SearchScreen(
    onBack: () -> Unit,
    onOpenPerson: (String) -> Unit,
    onOpenEvent: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val viewModel: SearchViewModel = ledgerViewModel { SearchViewModel(it) }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    Column(modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 4.dp, end = 12.dp, top = 8.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
            }
            OutlinedTextField(
                value = state.query,
                onValueChange = viewModel::setQuery,
                placeholder = { Text("姓名 / 事件 / 备注") },
                leadingIcon = {
                    Icon(Icons.Filled.Search, contentDescription = null)
                },
                trailingIcon = {
                    if (state.query.isNotEmpty()) {
                        IconButton(onClick = { viewModel.setQuery("") }) {
                            Icon(Icons.Filled.Close, contentDescription = "清空")
                        }
                    }
                },
                singleLine = true,
                modifier = Modifier
                    .weight(1f)
                    .focusRequester(focusRequester)
            )
        }

        when {
            !state.hasQuery -> {
                SearchHint()
            }

            state.isEmptyResult -> {
                EmptyState(
                    title = "没有找到「${state.query.trim()}」",
                    subtitle = "换个姓名、别名或拼音首字母试试"
                )
            }

            else -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (state.people.isNotEmpty()) {
                        item { SectionTitle("人员（${state.people.size}）") }
                        items(state.people, key = { "person-${it.id}" }) { person ->
                            PersonResultRow(person) { onOpenPerson(person.id) }
                        }
                    }
                    if (state.events.isNotEmpty()) {
                        item { SectionTitle("事件（${state.events.size}）") }
                        items(state.events, key = { "event-${it.event.id}" }) { summary ->
                            EventResultRow(summary) { onOpenEvent(summary.event.id) }
                        }
                    }
                    if (state.entries.isNotEmpty()) {
                        item { SectionTitle("往来记录（${state.entries.size}）") }
                        items(state.entries, key = { "entry-${it.entry.id}" }) { item ->
                            EntryResultRow(item) { onOpenEvent(item.entry.eventId) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchHint() {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("搜索什么", style = MaterialTheme.typography.titleMedium)
            Text(
                text = "· 人员：姓名、别名、拼音或首字母，如 zhangwei、zw",
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "· 事件：名称、类型、地点、备注",
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "· 往来记录：姓名、事件、实物、备注",
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun PersonResultRow(person: Person, onClick: () -> Unit) {
    ResultCard(onClick) {
        Column(Modifier.weight(1f)) {
            Text(person.name, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
            val detail = buildList {
                if (person.tags.isNotEmpty()) {
                    add(person.tags.joinToString(" · ") { it.name })
                }
                if (person.aliases.isNotEmpty()) {
                    add("别名：${person.aliases.joinToString("、")}")
                }
            }.joinToString(" · ")
            if (detail.isNotEmpty()) {
                Text(
                    text = detail,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Text("›", fontSize = 18.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun EventResultRow(summary: EventSummary, onClick: () -> Unit) {
    ResultCard(onClick) {
        Column(Modifier.weight(1f)) {
            Text(
                text = summary.event.title,
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.sp
            )
            Text(
                text = "${summary.event.type?.name ?: "未分类"} · ${formatDate(summary.event.date)} · ${summary.totals.personCount} 人",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Text(
            text = formatMoney(summary.totals.totalCents),
            modifier = Modifier.moneySemantics(summary.totals.totalCents),
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp
        )
        Spacer(Modifier.width(6.dp))
        DirectionBadge(summary.event.direction)
    }
}

@Composable
private fun EntryResultRow(item: EntryWithContext, onClick: () -> Unit) {
    ResultCard(onClick) {
        DirectionBadge(item.entry.direction)
        Spacer(Modifier.width(8.dp))
        Column(Modifier.weight(1f)) {
            Text(item.personName, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
            Text(
                text = "${item.eventTitle} · ${formatMillisDate(item.entry.occurredAt)}",
                fontSize = 12.sp,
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
    }
}

@Composable
private fun ResultCard(
    onClick: () -> Unit,
    content: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            content = content
        )
    }
}
