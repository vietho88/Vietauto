package net.prototux.aare.workspace

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import net.prototux.aare.R

@Composable
fun WorkspaceAppPicker(
    slot: Int,
    apps: List<WorkspaceApp>,
    onPick: (String?) -> Unit,
    onDismiss: () -> Unit,
    loading: Boolean = false,
    error: Boolean = false,
    retry: () -> Unit = {},
) {
    var query by remember { mutableStateOf("") }
    val filtered = apps.filter { it.label.contains(query.trim(), true) || it.pkg.contains(query.trim(), true) }
    AlertDialog(onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.workspace_slot_label, slot + 1, stringResource(R.string.workspace_choose_app))) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(query, { query = it }, singleLine = true,
                    label = { Text(stringResource(R.string.workspace_search_apps)) }, modifier = Modifier.fillMaxWidth())
                LazyColumn(Modifier.heightIn(max = 340.dp)) {
                    item { TextButton(onClick = { onPick(WorkspaceConfig.DASHBOARD) }, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.workspace_dashboard))
                    } }
                    item { TextButton(onClick = { onPick(WorkspaceConfig.GUIDANCE) }, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.workspace_guidance))
                    } }
                    item { TextButton(onClick = { onPick(null) }, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.workspace_empty))
                    } }
                    if (loading) item { Text(stringResource(R.string.workspace_apps_loading), Modifier.padding(12.dp)) }
                    if (error) item { Column {
                        Text(stringResource(R.string.workspace_apps_error))
                        TextButton(onClick = retry) { Text(stringResource(R.string.common_try_again)) }
                    } }
                    items(filtered, key = { it.pkg }) { app ->
                        TextButton(onClick = { onPick(app.pkg) }, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                app.icon?.let { Image(it.asImageBitmap(), null, Modifier.size(36.dp)); Spacer(Modifier.width(12.dp)) }
                                Text(app.label)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(android.R.string.cancel)) } },
    )
}
