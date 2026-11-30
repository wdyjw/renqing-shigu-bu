package com.renqingshigu.app.feature.people

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.renqingshigu.app.core.model.Person
import com.renqingshigu.app.ui.components.EmptyState
import com.renqingshigu.app.ui.components.ScreenHeader
import com.renqingshigu.app.ui.ledgerViewModel

@Composable
fun PeopleScreen(
    onPersonClick: (String) -> Unit,
    onCreatePerson: () -> Unit,
    modifier: Modifier = Modifier
) {
    val viewModel: PeopleViewModel = ledgerViewModel { PeopleViewModel(it) }
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Column(modifier.fillMaxSize()) {
        ScreenHeader(
            title = "人员",
            large = true,
            actions = {
                IconButton(onClick = onCreatePerson) {
                    Icon(Icons.Filled.Add, contentDescription = "新建人员")
                }
            }
        )

        OutlinedTextField(
            value = state.query,
            onValueChange = viewModel::setQuery,
            placeholder = { Text("搜索姓名 / 别名 / 拼音") },
            leadingIcon = {
                Icon(Icons.Filled.Search, contentDescription = null)
            },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        )

        Row(
            modifier = Modifier
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = state.relationFilter == null,
                onClick = { viewModel.setRelationFilter(null) },
                label = { Text("全部") }
            )
            state.tags.forEach { tag ->
                FilterChip(
                    selected = state.relationFilter == tag.name,
                    onClick = { viewModel.setRelationFilter(tag.name) },
                    label = { Text(tag.name) }
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(state.people, key = { it.id }) { person ->
                PersonCard(person = person, onClick = { onPersonClick(person.id) })
            }
            if (!state.loading && state.people.isEmpty()) {
                item {
                    EmptyState(
                        title = "没有找到人员",
                        subtitle = "换个关键词，或点右上角 + 新建"
                    )
                }
            }
        }
    }
}

@Composable
private fun PersonCard(
    person: Person,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = person.name,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
                if (person.tags.isNotEmpty()) {
                    Text(
                        text = person.tags.joinToString(" · ") { it.name },
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                val subParts = buildList {
                    if (person.aliases.isNotEmpty()) {
                        add("别名：${person.aliases.joinToString("、")}")
                    }
                    person.note?.takeIf { it.isNotBlank() }?.let(::add)
                }
                if (subParts.isNotEmpty()) {
                    Text(
                        text = subParts.joinToString(" · "),
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Text(
                text = "›",
                fontSize = 20.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
