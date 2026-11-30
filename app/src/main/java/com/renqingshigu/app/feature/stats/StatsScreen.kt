package com.renqingshigu.app.feature.stats

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.renqingshigu.app.core.model.TypeTotals
import com.renqingshigu.app.ui.common.formatMoney
import com.renqingshigu.app.ui.common.moneyDescription
import com.renqingshigu.app.ui.common.moneySemantics
import com.renqingshigu.app.ui.common.signedMoney
import com.renqingshigu.app.ui.components.EmptyState
import com.renqingshigu.app.ui.components.ScreenHeader
import com.renqingshigu.app.ui.ledgerViewModel
import com.renqingshigu.app.ui.theme.Blue
import com.renqingshigu.app.ui.theme.Ink
import com.renqingshigu.app.ui.theme.Orange

@Composable
fun StatsScreen(modifier: Modifier = Modifier) {
    val viewModel: StatsViewModel = ledgerViewModel { StatsViewModel(it) }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var yearMenuOpen by remember { mutableStateOf(false) }
    val newestYear = state.years.firstOrNull() ?: state.year
    val oldestYear = state.years.lastOrNull() ?: state.year

    Column(modifier.fillMaxSize()) {
        ScreenHeader(title = "统计", large = true)

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(
                onClick = viewModel::previousYear,
                enabled = state.year > oldestYear
            ) {
                Text("‹", fontSize = 22.sp)
            }
            Box {
                TextButton(onClick = { yearMenuOpen = true }) {
                    Text(
                        text = "${state.year} 年 ▾",
                        style = MaterialTheme.typography.titleLarge
                    )
                }
                DropdownMenu(
                    expanded = yearMenuOpen,
                    onDismissRequest = { yearMenuOpen = false }
                ) {
                    state.years.forEach { year ->
                        DropdownMenuItem(
                            text = { Text("$year 年") },
                            onClick = {
                                yearMenuOpen = false
                                viewModel.selectYear(year)
                            }
                        )
                    }
                }
            }
            TextButton(
                onClick = viewModel::nextYear,
                enabled = state.year < newestYear
            ) {
                Text("›", fontSize = 22.sp)
            }
            Spacer(Modifier.weight(1f))
        }
        Text(
            text = "按每笔记录的日期归年",
            fontSize = 11.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 20.dp)
        )

        when {
            state.loading -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }

            state.stats.isEmpty -> {
                EmptyState(
                    title = "${state.year} 年还没有记录",
                    subtitle = "换一年看看，或先记一笔人情",
                    modifier = Modifier.padding(16.dp)
                )
            }

            else -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 12.dp,
                        bottom = 24.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item { SummaryCard(state) }
                    item {
                        TrendCard(
                            state = state,
                            onToggleTable = viewModel::toggleTable
                        )
                    }
                    item { TypeCard(state) }
                    item {
                        Text(
                            text = "统计只计算未删除的记录；已删除的事件与记录不计入。",
                            fontSize = 11.sp,
                            lineHeight = 16.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryCard(state: StatsUiState) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SummaryStat(
                    label = "收礼",
                    value = formatMoney(state.stats.totalInCents),
                    dot = Blue,
                    modifier = Modifier.weight(1f),
                    description = "收礼 ${moneyDescription(state.stats.totalInCents)}"
                )
                SummaryStat(
                    label = "送礼",
                    value = formatMoney(state.stats.totalOutCents),
                    dot = Orange,
                    modifier = Modifier.weight(1f),
                    description = "送礼 ${moneyDescription(state.stats.totalOutCents)}"
                )
                SummaryStat(
                    label = "净额",
                    value = signedMoney(state.stats.netCents),
                    dot = null,
                    modifier = Modifier.weight(1f),
                    description = "净额 ${moneyDescription(state.stats.netCents)}"
                )
            }
            Spacer(Modifier.height(12.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(Modifier.height(9.dp))
            Text(
                text = "共 ${state.stats.entryCount} 笔往来",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun SummaryStat(
    label: String,
    value: String,
    dot: Color?,
    modifier: Modifier = Modifier,
    description: String? = null
) {
    Column(modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (dot != null) {
                Box(
                    modifier = Modifier
                        .width(8.dp)
                        .height(8.dp)
                        .clip(CircleShape)
                        .background(dot)
                )
                Spacer(Modifier.width(5.dp))
            }
            Text(
                text = label,
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.height(3.dp))
        Text(
            text = value,
            modifier = description?.let {
                Modifier.semantics { contentDescription = it }
            } ?: Modifier,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = Ink
        )
    }
}

@Composable
private fun TrendCard(
    state: StatsUiState,
    onToggleTable: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "月度趋势",
                    style = MaterialTheme.typography.titleMedium
                )
                Spacer(Modifier.weight(1f))
                Text(
                    text = "${state.year} 年",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.height(12.dp))
            MonthlyTrendChart(months = state.stats.months)

            Spacer(Modifier.height(8.dp))
            TextButton(onClick = onToggleTable) {
                Text(if (state.showTable) "收起数据表" else "查看数据表")
            }
            if (state.showTable) {
                MonthlyTrendTable(months = state.stats.months)
            }
        }
    }
}

@Composable
private fun TypeCard(state: StatsUiState) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(Modifier.padding(16.dp)) {
            Text("按类型", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(4.dp))
            Text(
                text = "条形长度表示该类型全年往来合计，蓝 / 橙分别为收 / 送",
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(12.dp))

            val maxTotal = state.stats.types.maxOfOrNull { it.totalCents } ?: 0L
            state.stats.types.forEachIndexed { index, type ->
                TypeRow(type = type, maxTotal = maxTotal)
                if (index != state.stats.types.lastIndex) {
                    Spacer(Modifier.height(14.dp))
                }
            }
        }
    }
}

@Composable
private fun TypeRow(type: TypeTotals, maxTotal: Long) {
    Column(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = type.typeName,
                modifier = Modifier.weight(1f),
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp
            )
            Text(
                text = "${type.count} 笔 · ${formatMoney(type.totalCents)}",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.height(3.dp))
        Text(
            text = "收 ${formatMoney(type.inCents)} · 送 ${formatMoney(type.outCents)}",
            fontSize = 11.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(6.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
        ) {
            val fraction = if (maxTotal <= 0) 0f else {
                (type.totalCents.toFloat() / maxTotal.toFloat()).coerceIn(0f, 1f)
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth(fraction)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(4.dp))
            ) {
                if (type.inCents > 0) {
                    Box(
                        Modifier
                            .weight(type.inCents.toFloat())
                            .fillMaxHeight()
                            .background(Blue)
                    )
                }
                if (type.inCents > 0 && type.outCents > 0) {
                    Spacer(
                        Modifier
                            .width(2.dp)
                            .fillMaxHeight()
                            .background(MaterialTheme.colorScheme.surface)
                    )
                }
                if (type.outCents > 0) {
                    Box(
                        Modifier
                            .weight(type.outCents.toFloat())
                            .fillMaxHeight()
                            .background(Orange)
                    )
                }
            }
        }
    }
}
