package net.prototux.aare.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import net.prototux.aare.R
import net.prototux.aare.diagnostics.SupportHistory
import net.prototux.aare.diagnostics.SupportIncidents
import net.prototux.aare.diagnostics.SupportLog

/** Phone only. Never attach the general connection or developer logs to either report. */
@Composable
internal fun SupportReport() {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        IncidentReports()
        ReportSection(
            title = R.string.support_preview,
            privacy = stringResource(R.string.support_privacy, SupportHistory.LIMIT),
            empty = R.string.support_empty,
            clearQuestion = R.string.support_clear_question,
            clearHint = R.string.support_clear_hint,
            read = SupportLog::preview,
            clear = SupportLog::clear,
        )
    }
}

@Composable
private fun IncidentReports() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var enabled by remember { mutableStateOf(SupportLog.incidentsEnabled()) }
    var changing by remember { mutableStateOf(false) }
    val title = stringResource(R.string.support_incident_toggle)
    ReportSection(
        title = R.string.support_incident_title,
        privacy = stringResource(
            R.string.support_incident_privacy, SupportIncidents.WINDOW_MS / 1000,
            SupportIncidents.MAX_INCIDENTS, SupportIncidents.RETENTION_DAYS,
        ),
        empty = R.string.support_incident_empty,
        clearQuestion = R.string.support_incident_clear_question,
        clearHint = R.string.support_incident_clear_hint,
        read = SupportLog::incidentPreview,
        clear = SupportLog::clearIncidents,
        visible = enabled,
        enabled = !changing,
        controls = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(title, Modifier.weight(1f))
                Switch(
                    checked = enabled,
                    onCheckedChange = { wanted ->
                        changing = true
                        scope.launch {
                            val changed = withContext(Dispatchers.IO) { SupportLog.setIncidentsEnabled(wanted) }
                            enabled = SupportLog.incidentsEnabled()
                            changing = false
                            if (!changed) Toast.makeText(context, R.string.support_incident_setting_failed, Toast.LENGTH_SHORT).show()
                        }
                    },
                    enabled = !changing,
                    modifier = Modifier.semantics { contentDescription = title },
                )
            }
        },
    )
}

@Composable
private fun ReportSection(
    title: Int,
    privacy: String,
    empty: Int,
    clearQuestion: Int,
    clearHint: Int,
    read: () -> String,
    clear: () -> Boolean,
    visible: Boolean = true,
    enabled: Boolean = true,
    controls: @Composable () -> Unit = {},
) {
    Section(stringResource(title)) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(privacy, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            controls()
            if (visible) ReportContent(empty, clearQuestion, clearHint, read, clear, enabled)
        }
    }
}

@Composable
private fun ReportContent(
    empty: Int,
    clearQuestion: Int,
    clearHint: Int,
    read: () -> String,
    clear: () -> Boolean,
    enabled: Boolean,
) {
    val context = LocalContext.current
    val contextResources = androidx.compose.ui.platform.LocalResources.current
    val scope = rememberCoroutineScope()
    var preview by remember { mutableStateOf(read()) }
    var confirmClear by remember { mutableStateOf(false) }
    var clearing by remember { mutableStateOf(false) }
    fun notice(message: Int) = Toast.makeText(context, message, Toast.LENGTH_SHORT).show()

    // Keep the exact text the user reviewed, even while events continue to arrive.
    val report = preview
    if (report.isEmpty()) {
        Text(stringResource(empty))
    } else {
        key(report) {
            Text(
                report,
                Modifier.fillMaxWidth().heightIn(max = 300.dp).verticalScroll(rememberScrollState()).padding(vertical = 6.dp),
                style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
            )
        }
        Button(
            onClick = {
                runCatching {
                    val send = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, report)
                    }
                    context.startActivity(Intent.createChooser(send, contextResources.getString(R.string.support_share)))
                }.onFailure { notice(R.string.support_share_failed) }
            },
            modifier = Modifier.fillMaxWidth(),
            enabled = enabled && !clearing,
        ) { Text(stringResource(R.string.support_share)) }
        OutlinedButton(
            onClick = {
                runCatching {
                    val clipboard = checkNotNull(context.getSystemService(ClipboardManager::class.java))
                    clipboard.setPrimaryClip(ClipData.newPlainText(contextResources.getString(R.string.support_title), report))
                }.onSuccess { notice(R.string.support_copied) }.onFailure { notice(R.string.support_copy_failed) }
            },
            modifier = Modifier.fillMaxWidth(),
            enabled = enabled && !clearing,
        ) { Text(stringResource(R.string.support_copy)) }
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        TextButton(onClick = { preview = read() }, enabled = enabled && !clearing) {
            Text(stringResource(R.string.support_refresh))
        }
        if (report.isNotEmpty()) TextButton(onClick = { confirmClear = true }, enabled = enabled && !clearing) {
            Text(stringResource(R.string.support_clear), color = MaterialTheme.colorScheme.error)
        }
    }
    if (confirmClear) AlertDialog(
        onDismissRequest = { confirmClear = false },
        title = { Text(stringResource(clearQuestion)) },
        text = { Text(stringResource(clearHint)) },
        confirmButton = {
            TextButton(enabled = enabled && !clearing, onClick = {
                confirmClear = false
                clearing = true
                scope.launch {
                    val cleared = withContext(Dispatchers.IO) { clear() }
                    preview = read()
                    clearing = false
                    if (!cleared) notice(R.string.support_clear_failed)
                }
            }) { Text(stringResource(R.string.common_clear)) }
        },
        dismissButton = {
            TextButton(onClick = { confirmClear = false }) { Text(stringResource(R.string.common_cancel)) }
        },
    )
}
