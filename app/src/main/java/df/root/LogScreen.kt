package df.root

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun LogScreen(
    entries: List<LogEntry>,
    log: String,
    onCopy: () -> Unit,
    onClear: () -> Unit,
    onExport: () -> Unit,
    onDiagnostics: () -> Unit,
) {
    val listState = rememberLazyListState()
    var query by rememberSaveable { mutableStateOf("") }
    var follow by rememberSaveable { mutableStateOf(true) }
    var technical by rememberSaveable { mutableStateOf(false) }
    var confirmClear by remember { mutableStateOf(false) }

    val filteredEntries = remember(entries, query) {
        if (query.isBlank()) {
            entries
        } else {
            entries.filter {
                it.title.contains(query, ignoreCase = true) ||
                    it.detail.contains(query, ignoreCase = true) ||
                    it.stage.contains(query, ignoreCase = true) ||
                    it.raw.contains(query, ignoreCase = true)
            }
        }
    }
    val rows = remember(filteredEntries) { buildRows(filteredEntries) }
    val lines = remember(log, query) {
        if (query.isBlank()) {
            log.lineSequence().toList()
        } else {
            log.lineSequence().filter { it.contains(query, ignoreCase = true) }.toList()
        }
    }
    val displayed = if (technical) lines.size else filteredEntries.size
    val itemCount = if (technical) lines.size else rows.size + 1
    val hasLog = entries.isNotEmpty() || log.isNotEmpty()
    val firstAt = remember(entries) {
        entries.firstOrNull { it.atMs > 0 }?.atMs ?: 0L
    }

    LaunchedEffect(itemCount, follow, technical) {
        if (follow && itemCount > 0) {
            listState.scrollToItem(itemCount - 1)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp)
            .padding(top = 4.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(
                    if (technical) R.string.log_count else R.string.log_events,
                    displayed,
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            LogButton(stringResource(R.string.log_copy), enabled = hasLog, onClick = onCopy)
            LogButton(stringResource(R.string.log_clear), enabled = hasLog) { confirmClear = true }
            LogButton(stringResource(R.string.log_export), enabled = hasLog, onClick = onExport)
            LogButton(stringResource(R.string.log_diag), onClick = onDiagnostics)
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FilterChip(
                selected = !technical,
                onClick = { technical = false },
                label = { Text(stringResource(R.string.log_summary)) },
            )
            FilterChip(
                selected = technical,
                onClick = { technical = true },
                label = { Text(stringResource(R.string.log_technical)) },
            )
            Spacer(Modifier.weight(1f))
            LogButton(
                stringResource(if (follow) R.string.log_follow_on else R.string.log_follow_off),
            ) { follow = !follow }
        }

        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            label = { Text(stringResource(R.string.log_search)) },
            textStyle = MaterialTheme.typography.bodySmall,
        )

        when {
            !hasLog -> EmptyState(stringResource(R.string.log_placeholder))
            displayed == 0 -> EmptyState(stringResource(R.string.log_no_match))
            technical -> TechnicalLog(lines, listState)
            else -> FriendlyLog(rows, entries, firstAt, listState)
        }
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text(stringResource(R.string.log_clear)) },
            text = { Text(stringResource(R.string.log_clear_confirm)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmClear = false
                        onClear()
                    },
                ) { Text(stringResource(R.string.log_clear_yes)) }
            },
            dismissButton = {
                TextButton(onClick = { confirmClear = false }) {
                    Text(stringResource(R.string.log_cancel))
                }
            },
        )
    }
}

@Composable
private fun EmptyState(text: String) {
    Box(Modifier.fillMaxSize().padding(top = 24.dp)) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun FriendlyLog(
    rows: List<LogRowModel>,
    entries: List<LogEntry>,
    firstAt: Long,
    listState: androidx.compose.foundation.lazy.LazyListState,
) {
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 16.dp),
    ) {
        item {
            SummaryCard(entries)
        }
        itemsIndexed(rows, contentType = { _, row -> row::class.simpleName ?: "row" }) { _, row ->
            when (row) {
                is LogRowModel.Header -> StageHeader(row.stage)
                is LogRowModel.Event -> EventRow(row.entry, firstAt)
            }
        }
    }
}

@Composable
private fun SummaryCard(entries: List<LogEntry>) {
    val colors = MaterialTheme.colorScheme
    val result = entries.lastOrNull { it.stage == "Resultado" }
        ?: entries.lastOrNull { it.kind == LogKind.OK || it.kind == LogKind.ERROR }
    val title = result?.title ?: stringResource(R.string.log_running)
    val color = kindColor(result?.kind ?: LogKind.INFO)
    val stages = entries.map { it.stage }.distinct().size
    Surface(
        color = colors.surfaceContainerHigh,
        shape = MaterialTheme.shapes.extraLarge,
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
    ) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
            Text(
                text = stringResource(R.string.log_summary_title),
                style = MaterialTheme.typography.labelMedium,
                color = colors.onSurfaceVariant,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = color,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.log_events_stages, entries.size, stages),
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun StageHeader(stage: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 14.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stage.uppercase(),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
        )
        HorizontalDivider(
            modifier = Modifier.weight(1f).padding(start = 8.dp),
            color = MaterialTheme.colorScheme.outlineVariant,
        )
    }
}

@Composable
private fun EventRow(entry: LogEntry, firstAt: Long) {
    var expanded by remember { mutableStateOf(false) }
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { expanded = !expanded }
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Box(
            modifier = Modifier
                .padding(top = 6.dp)
                .size(8.dp)
                .background(kindColor(entry.kind), CircleShape),
        )
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = entry.title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
            )
            if (entry.detail.isNotEmpty()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = entry.detail,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                )
            }
            if (expanded) {
                Spacer(Modifier.height(6.dp))
                SelectionContainer {
                    Text(
                        text = entry.raw,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            lineHeight = 16.sp,
                        ),
                        color = colors.onSurfaceVariant,
                        overflow = TextOverflow.Visible,
                    )
                }
            }
        }
        val time = relativeTime(entry.atMs, firstAt)
        if (time.isNotEmpty()) {
            Spacer(Modifier.width(8.dp))
            Text(
                text = time,
                style = MaterialTheme.typography.labelSmall,
                color = colors.outline,
            )
        }
    }
}

@Composable
private fun TechnicalLog(
    lines: List<String>,
    listState: androidx.compose.foundation.lazy.LazyListState,
) {
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(vertical = 8.dp),
    ) {
        itemsIndexed(lines, contentType = { _, _ -> "log" }) { index, line ->
            if (index > 0 && isPassHeader(line)) {
                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 8.dp),
                    color = MaterialTheme.colorScheme.outlineVariant,
                )
            }
            SelectionContainer {
                Text(
                    text = line.ifEmpty { " " },
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFamily = FontFamily.Monospace,
                        fontSize = 12.sp,
                        lineHeight = 18.sp,
                        fontWeight = if (isPassHeader(line)) FontWeight.SemiBold else null,
                    ),
                    color = lineColor(line),
                    overflow = TextOverflow.Visible,
                )
            }
        }
    }
}

private sealed interface LogRowModel {
    data class Header(val stage: String) : LogRowModel
    data class Event(val entry: LogEntry) : LogRowModel
}

private fun buildRows(entries: List<LogEntry>): List<LogRowModel> {
    val out = ArrayList<LogRowModel>()
    var last: String? = null
    for (entry in entries) {
        if (entry.stage != last) {
            out.add(LogRowModel.Header(entry.stage))
            last = entry.stage
        }
        out.add(LogRowModel.Event(entry))
    }
    return out
}

@Composable
private fun kindColor(kind: LogKind): Color {
    val colors = MaterialTheme.colorScheme
    return when (kind) {
        LogKind.OK -> colors.primary
        LogKind.ERROR -> colors.error
        LogKind.WARN -> colors.tertiary
        LogKind.INFO -> colors.outline
    }
}

private fun relativeTime(at: Long, firstAt: Long): String {
    if (at <= 0 || firstAt <= 0 || at < firstAt) {
        return ""
    }
    val seconds = (at - firstAt) / 1000L
    return "+${seconds / 60}:${(seconds % 60).toString().padStart(2, '0')}"
}

private fun isPassHeader(line: String): Boolean =
    line.startsWith("=== ") && line.endsWith(" ===")

@Composable
private fun lineColor(line: String): Color {
    val colors = MaterialTheme.colorScheme
    return when {
        line.startsWith("***") -> colors.error
        isPassHeader(line) -> colors.secondary
        line.startsWith("chain:") -> colors.onSurface
        line.startsWith("[kg") || line.startsWith("[overlay]") -> colors.tertiary
        line.startsWith("stage1:") || line.startsWith("stage2:") -> colors.primary
        line.startsWith("*") -> colors.onSurfaceVariant
        else -> colors.onSurfaceVariant
    }
}

@Composable
private fun LogButton(label: String, enabled: Boolean = true, onClick: () -> Unit) {
    TextButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.heightIn(min = 48.dp),
        contentPadding = PaddingValues(horizontal = 8.dp),
    ) {
        Text(label, style = MaterialTheme.typography.labelMedium)
    }
}
