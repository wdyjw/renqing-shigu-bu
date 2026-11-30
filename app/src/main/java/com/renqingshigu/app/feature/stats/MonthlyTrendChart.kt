package com.renqingshigu.app.feature.stats

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.renqingshigu.app.core.model.MonthTotals
import com.renqingshigu.app.ui.common.formatCompactMoney
import com.renqingshigu.app.ui.common.formatMoney
import com.renqingshigu.app.ui.common.signedMoney
import com.renqingshigu.app.ui.theme.Blue
import com.renqingshigu.app.ui.theme.Orange

private val AxisWidth = 46.dp
private val ChartHeight = 140.dp
private val BarWidth = 6.dp

/**
 * 12 个月收 / 送分组柱状图。点按某个月份，下方显示该月明细；
 * 完整数值始终可以通过「数据表」查看，不依赖颜色。
 */
@Composable
fun MonthlyTrendChart(
    months: List<MonthTotals>,
    modifier: Modifier = Modifier
) {
    val maxCents = remember(months) {
        months.maxOfOrNull { maxOf(it.inCents, it.outCents) } ?: 0L
    }
    val safeMax = maxCents.coerceAtLeast(1L)
    var selectedMonth by remember { mutableStateOf<Int?>(null) }
    val selected = selectedMonth?.let { month -> months.firstOrNull { it.month == month } }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .semantics {
                contentDescription = "月度收送趋势柱状图，蓝色为收礼，橙色为送礼，点按月份查看明细"
            }
    ) {
        Legend()
        Spacer(Modifier.height(10.dp))

        Row {
            AxisLabels(safeMax)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(ChartHeight)
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    repeat(3) {
                        HorizontalDivider(
                            thickness = 1.dp,
                            color = MaterialTheme.colorScheme.outlineVariant
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.Bottom
                ) {
                    months.forEach { month ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clickable {
                                    selectedMonth = if (selectedMonth == month.month) {
                                        null
                                    } else {
                                        month.month
                                    }
                                },
                            contentAlignment = Alignment.BottomCenter
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                                verticalAlignment = Alignment.Bottom
                            ) {
                                Bar(month.inCents, safeMax, Blue)
                                Bar(month.outCents, safeMax, Orange)
                            }
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 5.dp)
        ) {
            Spacer(Modifier.width(AxisWidth))
            months.forEach { month ->
                Text(
                    text = month.month.toString(),
                    modifier = Modifier.weight(1f),
                    fontSize = 10.sp,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (selected != null) {
            Spacer(Modifier.height(10.dp))
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
            ) {
                Text(
                    text = "${selected.month} 月 · 收 ${formatMoney(selected.inCents)} · " +
                        "送 ${formatMoney(selected.outCents)} · 净 ${signedMoney(selected.netCents)}",
                    fontSize = 12.sp,
                    lineHeight = 18.sp,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                )
            }
        }
    }
}

@Composable
private fun Legend() {
    Row(verticalAlignment = Alignment.CenterVertically) {
        LegendItem(Blue, "收礼")
        Spacer(Modifier.width(14.dp))
        LegendItem(Orange, "送礼")
        Spacer(Modifier.weight(1f))
        Text(
            text = "点柱子看明细",
            fontSize = 10.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun LegendItem(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .width(8.dp)
                .height(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(Modifier.width(5.dp))
        Text(
            text = label,
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun AxisLabels(maxCents: Long) {
    Column(
        modifier = Modifier
            .width(AxisWidth)
            .height(ChartHeight)
            .padding(end = 8.dp),
        verticalArrangement = Arrangement.SpaceBetween,
        horizontalAlignment = Alignment.End
    ) {
        Text(
            text = formatCompactMoney(maxCents),
            fontSize = 9.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = formatCompactMoney(maxCents / 2),
            fontSize = 9.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = "0",
            fontSize = 9.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun Bar(value: Long, maxCents: Long, color: Color) {
    if (value <= 0) {
        Spacer(Modifier.width(BarWidth))
        return
    }
    val height = (value.toFloat() / maxCents.toFloat() * 132f).dp.coerceAtLeast(2.dp)
    Box(
        modifier = Modifier
            .width(BarWidth)
            .height(height)
            .clip(RoundedCornerShape(topStart = 2.dp, topEnd = 2.dp))
            .background(color)
    )
}

/** 图表的表格视图：文本承载数值，颜色只做辅助。 */
@Composable
fun MonthlyTrendTable(
    months: List<MonthTotals>,
    modifier: Modifier = Modifier
) {
    val active = months.filter { it.totalCents > 0 }
    Column(modifier.fillMaxWidth()) {
        TableRow(
            month = "月份",
            inText = "收礼",
            outText = "送礼",
            netText = "净额",
            header = true
        )
        active.forEach { month ->
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            TableRow(
                month = "${month.month}月",
                inText = formatMoney(month.inCents),
                outText = formatMoney(month.outCents),
                netText = signedMoney(month.netCents),
                header = false
            )
        }
        if (active.size < months.size) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = "其余月份没有记录",
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun TableRow(
    month: String,
    inText: String,
    outText: String,
    netText: String,
    header: Boolean
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val style = if (header) {
            MaterialTheme.typography.labelSmall
        } else {
            MaterialTheme.typography.bodySmall
        }
        val weight = if (header) FontWeight.SemiBold else FontWeight.Normal
        Text(
            text = month,
            modifier = Modifier.weight(0.7f),
            style = style,
            fontWeight = weight,
            color = if (header) {
                MaterialTheme.colorScheme.onSurfaceVariant
            } else {
                MaterialTheme.colorScheme.onSurface
            }
        )
        listOf(inText, outText, netText).forEachIndexed { index, value ->
            Text(
                text = value,
                modifier = Modifier.weight(1.3f),
                style = style,
                fontWeight = if (header) weight else if (index == 2) {
                    FontWeight.SemiBold
                } else {
                    FontWeight.Normal
                },
                textAlign = TextAlign.End,
                maxLines = 1,
                color = if (header) {
                    MaterialTheme.colorScheme.onSurfaceVariant
                } else {
                    MaterialTheme.colorScheme.onSurface
                }
            )
        }
    }
}
