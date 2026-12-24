package com.example.ui.components

import com.example.R
import com.example.localizedContext

import androidx.compose.material3.TextButton
import androidx.compose.material3.AlertDialog
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import com.example.launcher.apps.normalizedLabel
import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetProviderInfo
import android.view.ViewGroup
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.produceState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.launcher.SystemWidget
import com.example.launcher.SystemWidgets
import com.example.ui.theme.IsolaTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun SystemWidgetBoard(
    widgets: List<SystemWidget>,
    host: SystemWidgets,
    isEditMode: Boolean,
    onEnterEditMode: () -> Unit,
    onResize: (Int, Int) -> Unit,
    onRemove: (Int) -> Unit,
    onMove: (Int, Int) -> Unit,
    isFirst: Boolean = true,
    isLast: Boolean = true,
) {
    val textContext = localizedContext()
    val glass = IsolaTheme.glass
    var removing by remember { mutableStateOf<Int?>(null) }
    removing?.let { id ->
        AlertDialog(
            onDismissRequest = { removing = null },
            title = { Text(textContext.getString(R.string.remove_widget_2), fontSize = 19.sp) },
            text = { Text(textContext.getString(R.string.the_app_stays_installed_add_the_widget)) },
            confirmButton = { TextButton({ removing = null; onRemove(id) }) { Text(textContext.getString(R.string.remove_2), color = Color(0xFFFF7A85)) } },
            dismissButton = { TextButton({ removing = null }) { Text(textContext.getString(R.string.cancel)) } },
        )
    }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        for (widget in widgets) key(widget.id) {
            BoxWithConstraints(Modifier.fillMaxWidth().height(widget.heightDp.dp)) {
                val widthDp = maxWidth.value.toInt()
                val view = host.view(widget.id)
                if (view == null) {
                    Text(
                        textContext.getString(R.string.widget_unavailable_now_tap_to_manage_it), color = glass.subContent, textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(24.dp)).background(glass.fill)
                            .clickable(onClick = onEnterEditMode).wrapContentHeight().padding(16.dp),
                    )
                } else {
                    LaunchedEffect(view, widthDp, widget.heightDp) { host.resize(view, widthDp, widget.heightDp) }
                    AndroidView(
                        factory = { view.also { (it.parent as? ViewGroup)?.removeView(it) } },
                        update = { host.onLongPress(view, onEnterEditMode) },
                        modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(24.dp)),
                    )
                }
                if (isEditMode) {
                    // Copre il widget: in modifica i tocchi non devono aprirne l'app.
                    Box(Modifier.fillMaxSize().clip(RoundedCornerShape(24.dp)).background(Color.Black.copy(alpha = 0.35f))
                        .clickable(enabled = true, onClickLabel = null) {})
                    Row(
                        Modifier.align(Alignment.Center).clip(RoundedCornerShape(20.dp)).background(Color(0xF0101628)),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (widgets.size > 1 || !isFirst || !isLast) {
                            IconButton({ onMove(widget.id, -1) }) { Icon(Icons.Rounded.KeyboardArrowUp, textContext.getString(R.string.move_up), tint = Color.White) }
                            IconButton({ onMove(widget.id, 1) }) { Icon(Icons.Rounded.KeyboardArrowDown, textContext.getString(R.string.move_down), tint = Color.White) }
                        }
                        IconButton({ onResize(widget.id, widget.heightDp - 30) }) { Icon(Icons.Rounded.Remove, textContext.getString(R.string.reduce_height), tint = Color.White) }
                        Text(textContext.getString(R.string.dimension_dp, widget.heightDp), color = Color.White, fontSize = 12.sp)
                        IconButton({ onResize(widget.id, widget.heightDp + 30) }) { Icon(Icons.Rounded.Add, textContext.getString(R.string.increase_height), tint = Color.White) }
                        IconButton({ removing = widget.id }) { Icon(Icons.Rounded.Close, textContext.getString(R.string.remove_widget), tint = glass.accentCoral) }
                    }
                }
            }
        }
    }
}

/** I widget delle app in una pagina a tema, con i comandi per aggiungerli e sistemarli. */
@Composable
fun PageWidgetControls(hasWidgets: Boolean, isEditMode: Boolean, onAdd: () -> Unit, onToggleEdit: () -> Unit) {
    val textContext = localizedContext()
    val glass = IsolaTheme.glass
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
        @Composable
        fun pill(text: String, strong: Boolean, onClick: () -> Unit) = Box(
            Modifier.weight(1f).heightIn(min = 48.dp).clip(RoundedCornerShape(20.dp))
                .background(if (strong) glass.accentCyan else glass.fillStrong).clickable(onClick = onClick),
            contentAlignment = Alignment.Center,
        ) { Text(text, color = if (strong) Color(0xFF041C2B) else Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium) }
        pill(textContext.getString(R.string.add_widget), false, onAdd)
        if (hasWidgets || isEditMode) pill(if (isEditMode) textContext.getString(R.string.edit_mode_done) else textContext.getString(R.string.edit_2), isEditMode, onToggleEdit)
    }
}

/** Dopo un avvio di emergenza i widget restano spenti finche l'utente non li riaccende. */
@Composable
fun SuspendedWidgets(onResume: () -> Unit) {
    val textContext = localizedContext()
    val glass = IsolaTheme.glass
    Text(
        textContext.getString(R.string.widgets_paused_after_an_error_tap_to), color = Color.White, fontSize = 14.sp,
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(glass.fillStrong)
            .clickable(onClick = onResume).padding(20.dp),
    )
}

private class WidgetChoice(val info: AppWidgetProviderInfo, val app: String, val label: String, val size: String)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SystemWidgetPicker(host: SystemWidgets, onDismiss: () -> Unit, onPick: (AppWidgetProviderInfo) -> Unit) {
    val textContext = localizedContext()
    val glass = IsolaTheme.glass
    val context = LocalContext.current
    val choices by produceState<List<WidgetChoice>?>(null) {
        value = withContext(Dispatchers.IO) {
            val pm = context.packageManager
            val density = context.resources.displayMetrics.density
            host.providers().mapNotNull { info ->
                runCatching {
                    val app = pm.getApplicationLabel(pm.getApplicationInfo(info.provider.packageName, 0)).toString()
                    WidgetChoice(info, app, host.label(info), textContext.getString(R.string.widget_dimensions, (info.minWidth / density).toInt(), (info.minHeight / density).toInt()))
                }.getOrNull()
            }.sortedWith(compareBy({ it.app.lowercase() }, { it.label }))
        }
    }
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = Color(0xFF101628)) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
            Text(textContext.getString(R.string.app_widgets), color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            var query by remember { mutableStateOf("") }
            val shown = remember(choices, query) {
                val wanted = normalizedLabel(query).trim()
                choices.orEmpty().filter { wanted in normalizedLabel(it.app) || wanted in normalizedLabel(it.label) }
            }
            OutlinedTextField(
                query, { query = it }, singleLine = true, placeholder = { Text(textContext.getString(R.string.find_by_app)) },
                leadingIcon = { Icon(Icons.Rounded.Search, null) }, shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
            )
            if (choices != null && shown.isEmpty()) Text(textContext.getString(R.string.no_widgets_found), color = glass.subContent, modifier = Modifier.padding(vertical = 20.dp))
            if (choices == null) Text(textContext.getString(R.string.loading_widgets), color = glass.subContent, modifier = Modifier.padding(vertical = 20.dp))
            LazyColumn(Modifier.fillMaxWidth().heightIn(max = 560.dp).padding(top = 10.dp)) {
                items(shown, key = { it.info.provider.flattenToString() + it.info.profile.hashCode() }) { choice ->
                    Column(
                        Modifier.fillMaxWidth().heightIn(min = 56.dp).clickable { onPick(choice.info) }.padding(vertical = 8.dp),
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Text(choice.app, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                        Text(textContext.getString(R.string.widget_label_and_size, choice.label, choice.size), color = glass.subContent, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}
