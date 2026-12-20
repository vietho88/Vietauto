package net.prototux.aare.workspace

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import net.prototux.aare.R
import net.prototux.aare.host.templates.CarKeyboard
import net.prototux.aare.host.templates.CarTextField
import net.prototux.aare.host.templates.KeyboardMode
import net.prototux.aare.host.templates.KeyboardSink
import net.prototux.aare.ui.car.RoundIcon
import net.prototux.aare.ui.car.carClickable
import net.prototux.aare.ui.theme.LocalCarDimens

/**
 * ProjectionDisplay delivers touches directly to the Presentation's decor view. A phone
 * AlertDialog would require another window (and token); the phone IME can't appear here either.
 * Stay inside that view and intercept blank-area taps, leaving live panes underneath untouched.
 */
@Composable
internal fun WorkspaceCarPicker(
    slot: Int,
    apps: List<WorkspaceApp>,
    onPick: (String?) -> Unit,
    onDismiss: () -> Unit,
    loading: Boolean,
    error: Boolean,
    retry: () -> Unit,
    reopen: (() -> Unit)? = null,
    panes: List<String?>,
    running: Map<String, String>,
    choosePane: (Int) -> Unit,
    closePane: (Int, String) -> Unit,
) {
    var query by remember(slot) { mutableStateOf("") }
    var editing by remember(slot) { mutableStateOf(false) }
    val matches = remember(apps, query) {
        val q = query.trim()
        apps.filter { it.label.contains(q, true) || it.pkg.contains(q, true) }
    }
    val focus = remember { FocusRequester() }
    val inputMode = LocalInputModeManager.current.inputMode
    LaunchedEffect(slot, inputMode) { runCatching { focus.requestFocus(FocusDirection.Enter) } }
    val colors = MaterialTheme.colorScheme
    Column(
        Modifier.fillMaxSize().background(colors.surface.copy(alpha = 1f))
            .focusRequester(focus).focusProperties {
                onExit = { if (requestedFocusDirection != FocusDirection.Enter) cancelFocusChange() }
            }.focusGroup().clickable(enabled = false) {}.padding(horizontal = 12.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CarTextField(
                value = query, editing = editing, onFocus = { editing = true }, onClear = { query = "" },
                hint = stringResource(R.string.workspace_slot_label, slot + 1, stringResource(R.string.workspace_search_apps)),
                modifier = Modifier.weight(1f),
            )
            RoundIcon(Icons.Rounded.Close, stringResource(R.string.common_cancel), filled = false, onClick = onDismiss)
        }
        if (editing) {
            val sink = remember(slot) {
                object : KeyboardSink {
                    override fun type(text: String) { query += text }
                    override fun backspace() { query = query.dropLast(1) }
                    override fun submit() { editing = false }
                    override fun hide() { editing = false }
                }
            }
            CarKeyboard(KeyboardMode.Text, sink, Icons.Rounded.Search,
                Modifier.weight(1f).verticalScroll(rememberScrollState()))
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(216.dp), modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (query.isBlank()) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Text("Đang chạy trên xe · ${panes.count { it != null && it in running }}   •   Chọn ô để đổi ứng dụng",
                            style = MaterialTheme.typography.titleMedium)
                    }
                    panes.forEachIndexed { index, pkg ->
                        item {
                            val live = pkg?.let { running[it] }
                            val name = live ?: when (pkg) {
                                null -> stringResource(R.string.workspace_empty)
                                WorkspaceConfig.DASHBOARD -> stringResource(R.string.workspace_dashboard)
                                else -> apps.firstOrNull { it.pkg == pkg }?.label ?: pkg
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(Modifier.weight(1f)) {
                                    val mark = if (index == slot) "✓ " else ""
                                    PickerTile("${mark}Ô ${index + 1} · $name") { choosePane(index) }
                                }
                                if (live != null && pkg != null) {
                                    RoundIcon(Icons.Rounded.Close, "Đóng $name trên xe", filled = false,
                                        onClick = { closePane(index, pkg) })
                                }
                            }
                        }
                    }
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Text("Ứng dụng cho ô ${slot + 1}", style = MaterialTheme.typography.titleMedium)
                    }
                    if (reopen != null) item { PickerTile("Mở lại ô", onClick = reopen) }
                    item { PickerTile(stringResource(R.string.workspace_dashboard)) { onPick(WorkspaceConfig.DASHBOARD) } }
                    item { PickerTile(stringResource(R.string.workspace_empty)) { onPick(null) } }
                }
                if (loading || error || matches.isEmpty()) item(span = { GridItemSpan(maxLineSpan) }) {
                    when {
                        loading -> Text(stringResource(R.string.workspace_apps_loading))
                        error -> Column {
                            Text(stringResource(R.string.workspace_apps_error))
                            PickerTile(stringResource(R.string.common_try_again), onClick = retry)
                        }
                        else -> Text(stringResource(R.string.common_no_items))
                    }
                }
                items(matches, key = { it.pkg }) { app ->
                    PickerTile(app.label, app) { onPick(app.pkg) }
                }
            }
        }
    }
}

@Composable
private fun PickerTile(label: String, app: WorkspaceApp? = null, onClick: () -> Unit) {
    val shape = MaterialTheme.shapes.medium
    Row(
        Modifier.fillMaxWidth().heightIn(min = LocalCarDimens.current.touchTarget).clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .carClickable(shape, onClick = onClick).padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically,
    ) {
        app?.icon?.let { Image(it.asImageBitmap(), null, Modifier.size(36.dp)) }
        Text(label, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

