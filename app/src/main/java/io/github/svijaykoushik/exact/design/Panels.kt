package io.github.svijaykoushik.exact.design

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.svijaykoushik.exact.R
import io.github.svijaykoushik.exact.calccore.session.HistoryEntry
import io.github.svijaykoushik.designsystem.theme.EvenTheme
import io.github.svijaykoushik.exact.haptics.pulsing
import io.github.svijaykoushik.exact.haptics.Pulse

@Composable
internal fun HistoryPanel(
    items: List<HistoryEntry>,
    onSelect: (Int) -> Unit,
    onDelete: (Int) -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.padding(CalcDimens.ScreenPadding).testTag("history-panel")) {
        if (items.isEmpty()) {
            Text(stringResource(R.string.history_empty), color = EvenTheme.colors.inkMuted, style = MaterialTheme.typography.bodyLarge)
        } else {
            LazyColumn(modifier = Modifier.heightIn(max = 480.dp)) {
                itemsIndexed(items) { position, item ->
                    val description = stringResource(R.string.history_item_description, item.expression, item.result)
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().testTag("history-item-$position")) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clickable(onClick = pulsing { onSelect(position) })
                                .heightIn(min = CalcDimens.KeyMinSize)
                                .padding(vertical = 8.dp)
                                .semantics(mergeDescendants = true) { contentDescription = description },
                        ) {
                            Text(item.expression, color = EvenTheme.colors.inkMuted, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.End, modifier = Modifier.fillMaxWidth())
                            Text(item.result, color = EvenTheme.colors.ink, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.End, modifier = Modifier.fillMaxWidth())
                        }
                        val delete = stringResource(R.string.history_delete)
                        TextButton(onClick = pulsing(Pulse.Destructive) { onDelete(position) }, modifier = Modifier.heightIn(min = CalcDimens.KeyMinSize).semantics { contentDescription = delete }) { Text("\u00d7") }
                    }
                    HorizontalDivider(color = EvenTheme.colors.outline)
                }
            }
            TextButton(onClick = pulsing(Pulse.Destructive, onClick = onClear), modifier = Modifier.heightIn(min = CalcDimens.KeyMinSize)) { Text(stringResource(R.string.history_clear)) }
        }
    }
}


@Composable
internal fun MemoryPanel(
    items: List<String>,
    onLoad: (Int) -> Unit,
    onAdd: (Int) -> Unit,
    onSubtract: (Int) -> Unit,
    onClear: (Int) -> Unit,
    onClearAll: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.padding(CalcDimens.ScreenPadding).testTag("memory-panel")) {
        if (items.isEmpty()) {
            Text(stringResource(R.string.memory_empty), color = EvenTheme.colors.inkMuted, style = MaterialTheme.typography.bodyLarge)
        } else {
            LazyColumn(modifier = Modifier.heightIn(max = 480.dp)) {
                itemsIndexed(items) { position, value ->
                    val description = stringResource(R.string.memory_item_description, value)
                    Column(modifier = Modifier.fillMaxWidth().testTag("memory-item-$position")) {
                        Text(
                            value,
                            color = EvenTheme.colors.ink,
                            style = MaterialTheme.typography.titleLarge,
                            textAlign = TextAlign.End,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(onClick = pulsing { onLoad(position) })
                                .heightIn(min = CalcDimens.KeyMinSize)
                                .padding(vertical = 8.dp)
                                .semantics { contentDescription = description },
                        )
                        Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                            val clear = stringResource(R.string.memory_item_clear)
                            val add = stringResource(R.string.memory_item_add)
                            val sub = stringResource(R.string.memory_item_subtract)
                            TextButton(onClick = pulsing(Pulse.Destructive) { onClear(position) }, modifier = Modifier.heightIn(min = CalcDimens.KeyMinSize).semantics { contentDescription = clear }) { Text(stringResource(R.string.mc)) }
                            TextButton(onClick = pulsing { onAdd(position) }, modifier = Modifier.heightIn(min = CalcDimens.KeyMinSize).semantics { contentDescription = add }) { Text(stringResource(R.string.m_plus)) }
                            TextButton(onClick = pulsing { onSubtract(position) }, modifier = Modifier.heightIn(min = CalcDimens.KeyMinSize).semantics { contentDescription = sub }) { Text(stringResource(R.string.m_minus)) }
                        }
                    }
                    HorizontalDivider(color = EvenTheme.colors.outline)
                }
            }
            TextButton(onClick = pulsing(Pulse.Destructive, onClick = onClearAll), modifier = Modifier.heightIn(min = CalcDimens.KeyMinSize)) { Text(stringResource(R.string.memory_clear_all)) }
        }
    }
}
