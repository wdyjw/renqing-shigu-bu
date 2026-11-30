package com.renqingshigu.app.feature.people

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.renqingshigu.app.core.model.Person
import com.renqingshigu.app.ui.components.ScreenHeader
import com.renqingshigu.app.ui.components.SectionTitle
import com.renqingshigu.app.ui.rememberLedgerRepository
import java.util.UUID
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PersonCreateScreen(
    onBack: () -> Unit,
    onSaved: () -> Unit,
    modifier: Modifier = Modifier
) {
    val repository = rememberLedgerRepository()
    val tags by repository.observeRelationTags()
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val scope = rememberCoroutineScope()

    var name by rememberSaveable { mutableStateOf("") }
    var aliasesText by rememberSaveable { mutableStateOf("") }
    var note by rememberSaveable { mutableStateOf("") }
    val selectedTagIds = remember { mutableStateListOf<String>() }
    var saving by remember { mutableStateOf(false) }

    Column(modifier.fillMaxSize()) {
        ScreenHeader(title = "新建人员", onBack = onBack)

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            SectionTitle("姓名")
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                placeholder = { Text("如：张伟") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            SectionTitle("别名（选填）")
            OutlinedTextField(
                value = aliasesText,
                onValueChange = { aliasesText = it },
                placeholder = { Text("用顿号或空格分隔，如：小伟、伟哥") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            SectionTitle("关系标签")
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                tags.forEach { tag ->
                    FilterChip(
                        selected = tag.id in selectedTagIds,
                        onClick = {
                            if (tag.id in selectedTagIds) {
                                selectedTagIds.remove(tag.id)
                            } else {
                                selectedTagIds.add(tag.id)
                            }
                        },
                        label = { Text(tag.name) }
                    )
                }
            }

            SectionTitle("备注（选填）")
            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                placeholder = { Text("如：老家堂哥") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(16.dp))
        }

        Surface(color = MaterialTheme.colorScheme.background) {
            Button(
                onClick = {
                    val trimmed = name.trim()
                    if (trimmed.isNotEmpty() && !saving) {
                        saving = true
                        scope.launch {
                            val now = System.currentTimeMillis()
                            val aliases = aliasesText
                                .split('、', '，', ',', ' ')
                                .map { it.trim() }
                                .filter { it.isNotEmpty() }
                                .distinct()
                            repository.savePerson(
                                Person(
                                    id = UUID.randomUUID().toString(),
                                    name = trimmed,
                                    aliases = aliases,
                                    note = note.trim().ifBlank { null },
                                    tags = tags.filter { it.id in selectedTagIds },
                                    createdAt = now,
                                    updatedAt = now
                                )
                            )
                            onSaved()
                        }
                    }
                },
                enabled = name.isNotBlank() && !saving,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Text(if (saving) "保存中…" else "保存人员")
            }
        }
    }
}
