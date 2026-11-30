package com.renqingshigu.app.feature.entry

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.renqingshigu.app.core.model.Direction
import com.renqingshigu.app.core.model.Person
import com.renqingshigu.app.core.search.SearchKeys
import com.renqingshigu.app.ui.common.formatAmountInput
import com.renqingshigu.app.ui.common.formatMoney
import com.renqingshigu.app.ui.common.moneyDescription
import com.renqingshigu.app.ui.components.DirectionBadge
import com.renqingshigu.app.ui.components.EmptyState
import com.renqingshigu.app.ui.components.ScreenHeader
import com.renqingshigu.app.ui.ledgerViewModel
import com.renqingshigu.app.ui.theme.BlueInk
import kotlinx.coroutines.delay

@Composable
fun EntryScreen(
    eventId: String,
    personId: String?,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val viewModel: EntryViewModel = ledgerViewModel(
        key = "entry-$eventId-${personId.orEmpty()}"
    ) {
        EntryViewModel(it, eventId, personId)
    }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val focusManager = LocalFocusManager.current

    var suggestionsVisible by remember { mutableStateOf(true) }
    var showOptional by remember { mutableStateOf(false) }

    LaunchedEffect(state.lastSaved) {
        if (state.lastSaved != null) {
            delay(5_000)
            viewModel.dismissSaved()
        }
    }

    Column(modifier.fillMaxSize().imePadding()) {
        ScreenHeader(
            title = state.event?.title ?: "快速录入",
            subtitle = state.event?.let {
                "${directionLabel(it.direction)} · ${state.eventPersonCount} 人 · 合计 ${formatMoney(state.eventTotalCents)}"
            },
            onBack = onBack,
            actions = {
                state.event?.let { DirectionBadge(it.direction) }
            }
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

            state.event == null -> {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    EmptyState(title = "事件不存在或已删除")
                }
            }

            else -> {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    state.lastSaved?.let { flash ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            color = Color(0xFFF0EFE9),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(
                                    start = 12.dp,
                                    end = 4.dp,
                                    top = 2.dp,
                                    bottom = 2.dp
                                ),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "刚刚：${flash.personName} ${formatMoney(flash.amountCents)}",
                                    fontSize = 12.sp,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(onClick = viewModel::undo) {
                                    Text("撤销")
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = state.name,
                        onValueChange = {
                            viewModel.setName(it)
                            suggestionsVisible = true
                        },
                        placeholder = { Text("输入姓名或别名") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (
                        suggestionsVisible &&
                        state.selectedPersonId == null &&
                        state.name.isNotBlank()
                    ) {
                        val query = state.name.trim()
                        val matches = state.people
                            .filter { person -> SearchKeys.matches(person, query) }
                            .take(3)
                        val exactMatch = state.people.any { it.name == query }

                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            matches.forEach { person ->
                                SuggestionRow(person = person) {
                                    viewModel.selectPerson(person)
                                    suggestionsVisible = false
                                    focusManager.clearFocus()
                                }
                            }
                            if (!exactMatch) {
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable {
                                            suggestionsVisible = false
                                            focusManager.clearFocus()
                                        },
                                    color = MaterialTheme.colorScheme.surface,
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(
                                        1.dp,
                                        MaterialTheme.colorScheme.outlineVariant
                                    )
                                ) {
                                    Text(
                                        text = "＋ 新建 “$query”",
                                        color = BlueInk,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(12.dp)
                                    )
                                }
                            }
                        }
                    }

                    AmountCard(
                        state = state,
                        onKey = { key ->
                            focusManager.clearFocus()
                            viewModel.pressKey(key)
                        },
                        onChip = { yuan ->
                            focusManager.clearFocus()
                            viewModel.setAmountChip(yuan)
                        }
                    )

                    TextButton(onClick = { showOptional = !showOptional }) {
                        Text(
                            if (showOptional) {
                                "收起实物 / 备注"
                            } else {
                                "实物 / 备注（选填）"
                            }
                        )
                    }

                    if (showOptional) {
                        OutlinedTextField(
                            value = state.item,
                            onValueChange = viewModel::setItem,
                            placeholder = { Text("实物，如：两瓶酒、一床被子") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = state.note,
                            onValueChange = viewModel::setNote,
                            placeholder = { Text("备注") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Spacer(Modifier.height(8.dp))
                }

                Surface(color = MaterialTheme.colorScheme.background) {
                    Button(
                        onClick = { viewModel.save() },
                        enabled = state.canSave,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                    ) {
                        Text(if (state.saving) "保存中…" else "保存并继续")
                    }
                }
            }
        }
    }

    state.duplicatePrompt?.let { prompt ->
        AlertDialog(
            onDismissRequest = viewModel::dismissDuplicate,
            title = { Text("疑似重复记录") },
            text = {
                Text(
                    "刚刚已经记过「${prompt.personName} · ${formatMoney(prompt.amountCents)}」。还要再记一笔吗？"
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.dismissDuplicate()
                        viewModel.save(force = true)
                    }
                ) {
                    Text("仍然保存")
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::dismissDuplicate) {
                    Text("取消")
                }
            }
        )
    }
}

@Composable
private fun SuggestionRow(
    person: Person,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick),
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(person.name, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
            Spacer(Modifier.weight(1f))
            Text(
                text = person.tags.joinToString(" · ") { it.name },
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun AmountCard(
    state: EntryUiState,
    onKey: (String) -> Unit,
    onChip: (Long) -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(Modifier.padding(14.dp)) {
            Text(
                text = "金额",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "¥" + formatAmountInput(state.amountText),
                fontSize = 34.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.End,
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics {
                        contentDescription = "金额 ${moneyDescription(state.amountCents)}"
                    },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(100L, 200L, 500L, 600L, 800L, 1000L).forEach { yuan ->
                    AssistChip(
                        onClick = { onChip(yuan) },
                        label = { Text(yuan.toString(), fontSize = 12.sp) }
                    )
                }
            }

            Keypad(onKey = onKey)
        }
    }
}

@Composable
private fun Keypad(onKey: (String) -> Unit) {
    val keys = listOf(
        "1", "2", "3",
        "4", "5", "6",
        "7", "8", "9",
        ".", "0", "back"
    )
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        keys.chunked(3).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                row.forEach { key ->
                    OutlinedButton(
                        onClick = { onKey(key) },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .then(
                                if (key == "back") {
                                    Modifier.semantics { contentDescription = "退格" }
                                } else {
                                    Modifier
                                }
                            ),
                        contentPadding = PaddingValues(0.dp)
                    ) {
                        Text(
                            text = if (key == "back") "⌫" else key,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

private fun directionLabel(direction: Direction): String =
    if (direction == Direction.IN) "收礼" else "送礼"
