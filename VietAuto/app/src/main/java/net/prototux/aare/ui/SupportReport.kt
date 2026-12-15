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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import net.prototux.aare.R
import net.prototux.aare.diagnostics.SupportHistory
import net.prototux.aare.diagnostics.SupportLog

/** Phone only. Never attach the general connection or developer logs to this report. */
@Composable
internal fun SupportReport() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var preview by remember { mutableStateOf(SupportLog.preview()) }
    var confirmClear by remember { mutableStateOf(false) }
    var clearing by remember { mutableStateOf(false) }
    fun notice(message: Int) = Toast.makeText(context, message, Toast.LENGTH_SHORT).show()

    Section(stringResource(R.string.support_preview)) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                stringResource(R.string.support_privacy, SupportHistory.LIMIT),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            // Keep the exact text the user reviewed, even while the car reconnects.
            val report = preview
            if (report.isEmpty()) {
                Text(stringResource(R.string.support_empty))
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
                            context.startActivity(Intent.createChooser(send, context.getString(R.string.support_share)))
                        }.onFailure { notice(R.string.support_share_failed) }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !clearing,
                ) { Text(stringResource(R.string.support_share)) }
                OutlinedButton(
                    onClick = {
                        runCatching {
                            val clipboard = checkNotNull(context.getSystemService(ClipboardManager::class.java))
                            clipboard.setPrimaryClip(ClipData.newPlainText(context.getString(R.string.support_title), report))
                        }.onSuccess { notice(R.string.support_copied) }.onFailure { notice(R.string.support_copy_failed) }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !clearing,
                ) { Text(stringResource(R.string.support_copy)) }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                TextButton(onClick = { preview = SupportLog.preview() }, enabled = !clearing) {
                    Text(stringResource(R.string.support_refresh))
                }
                if (report.isNotEmpty()) TextButton(onClick = { confirmClear = true }, enabled = !clearing) {
                    Text(stringResource(R.string.support_clear), color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
    if (confirmClear) AlertDialog(
        onDismissRequest = { confirmClear = false },
        title = { Text(stringResource(R.string.support_clear_question)) },
        text = { Text(stringResource(R.string.support_clear_hint)) },
        confirmButton = {
            TextButton(onClick = {
                confirmClear = false
                clearing = true
                scope.launch {
                    val cleared = withContext(Dispatchers.IO) { SupportLog.clear() }
                    preview = SupportLog.preview()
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
