package com.example.ui.components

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
) {
    val glass = IsolaTheme.glass
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        for (widget in widgets) key(widget.id) {
            BoxWithConstraints(Modifier.fillMaxWidth().height(widget.heightDp.dp)) {
                val widthDp = maxWidth.value.toInt()
                val view = host.view(widget.id)
                if (view == null) {
                    Text("Widget non più disponibile", color = glass.subContent, modifier = Modifier.align(Alignment.Center))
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
                        IconButton({ onResize(widget.id, widget.heightDp - 30) }) { Icon(Icons.Rounded.Remove, "Riduci altezza", tint = Color.White) }
                        Text("${widget.heightDp} dp", color = Color.White, fontSize = 12.sp)
                        IconButton({ onResize(widget.id, widget.heightDp + 30) }) { Icon(Icons.Rounded.Add, "Aumenta altezza", tint = Color.White) }
                        IconButton({ onRemove(widget.id) }) { Icon(Icons.Rounded.Close, "Rimuovi widget", tint = glass.accentCoral) }
                    }
                }
            }
        }
    }
}

/** Dopo un avvio di emergenza i widget restano spenti finche l'utente non li riaccende. */
@Composable
fun SuspendedWidgets(onResume: () -> Unit) {
    val glass = IsolaTheme.glass
    Text(
        "Widget sospesi dopo un errore. Tocca per riattivarli.", color = Color.White, fontSize = 14.sp,
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(glass.fillStrong)
            .clickable(onClick = onResume).padding(20.dp),
    )
}

private class WidgetChoice(val info: AppWidgetProviderInfo, val app: String, val label: String, val size: String)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SystemWidgetPicker(host: SystemWidgets, onDismiss: () -> Unit, onPick: (AppWidgetProviderInfo) -> Unit) {
    val glass = IsolaTheme.glass
    val context = LocalContext.current
    val choices by produceState<List<WidgetChoice>?>(null) {
        value = withContext(Dispatchers.IO) {
            val pm = context.packageManager
            val density = context.resources.displayMetrics.density
            host.providers().mapNotNull { info ->
                runCatching {
                    val app = pm.getApplicationLabel(pm.getApplicationInfo(info.provider.packageName, 0)).toString()
                    WidgetChoice(info, app, host.label(info), "${(info.minWidth / density).toInt()} × ${(info.minHeight / density).toInt()} dp")
                }.getOrNull()
            }.sortedWith(compareBy({ it.app.lowercase() }, { it.label }))
        }
    }
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = Color(0xFF101628)) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
            Text("Widget delle app", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            if (choices == null) Text("Carico i widget…", color = glass.subContent, modifier = Modifier.padding(vertical = 20.dp))
            LazyColumn(Modifier.fillMaxWidth().heightIn(max = 560.dp).padding(top = 10.dp)) {
                items(choices.orEmpty(), key = { it.info.provider.flattenToString() + it.info.profile.hashCode() }) { choice ->
                    Column(
                        Modifier.fillMaxWidth().heightIn(min = 56.dp).clickable { onPick(choice.info) }.padding(vertical = 8.dp),
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Text(choice.app, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                        Text("${choice.label} · ${choice.size}", color = glass.subContent, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}
