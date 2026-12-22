package com.example.ui.screens

import androidx.compose.material.icons.rounded.Notifications
import com.example.launcher.IslandMode
import androidx.compose.material.icons.rounded.FolderOff
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.FilterChip
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import com.example.launcher.AppCategory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Launch
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.launcher.AppEntry
import com.example.launcher.AppMenuState
import com.example.launcher.apps.AppShortcut
import com.example.ui.theme.IsolaLauncherTheme
import com.example.ui.theme.IsolaTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppMenuSheet(
    menu: AppMenuState,
    iconCornerPercent: Int,
    onDismiss: () -> Unit,
    onLaunchShortcut: (AppShortcut) -> Unit,
    onToggleHome: (AppEntry) -> Unit,
    onToggleDock: (AppEntry) -> Unit,
    onTakeOut: (AppEntry) -> Unit,
    onSetCategory: (AppEntry, AppCategory) -> Unit,
    islandMode: IslandMode,
    onSetIslandMode: (AppEntry, IslandMode) -> Unit,
    onNotifications: (AppEntry) -> Unit,
    onAppInfo: (AppEntry) -> Unit,
    onUninstall: (AppEntry) -> Unit,
) {
    IsolaLauncherTheme(darkTheme = true) {
        val glass = IsolaTheme.glass
        ModalBottomSheet(onDismissRequest = onDismiss, containerColor = MaterialTheme.colorScheme.surface) {
            Column(
                Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp).padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    Box(
                        Modifier.size(60.dp).clip(RoundedCornerShape(percent = iconCornerPercent.coerceIn(6, 50)))
                            .background(glass.fillStrong),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (menu.app.icon != null) {
                            Image(menu.app.icon, menu.app.label, contentScale = ContentScale.Fit, modifier = Modifier.size(60.dp))
                        } else Icon(Icons.Rounded.Android, menu.app.label, tint = glass.subContent)
                    }
                    Column(Modifier.weight(1f)) {
                        Text(menu.app.label, style = MaterialTheme.typography.titleLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        if (menu.app.isWorkProfile) Text("Profilo di lavoro", style = MaterialTheme.typography.bodySmall, color = glass.subContent)
                    }
                }
                if (menu.shortcuts.isNotEmpty()) {
                    Text("Scorciatoie", style = MaterialTheme.typography.titleSmall, color = glass.subContent, modifier = Modifier.padding(top = 12.dp))
                    menu.shortcuts.forEach { shortcut ->
                        Row(
                            Modifier.fillMaxWidth().heightIn(min = 48.dp).clip(RoundedCornerShape(14.dp))
                                .clickable { onLaunchShortcut(shortcut) }.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            if (shortcut.icon != null) Image(shortcut.icon, null, modifier = Modifier.size(28.dp))
                            else Icon(Icons.Rounded.Launch, null, tint = glass.accentCyan, modifier = Modifier.size(28.dp))
                            Text(shortcut.label, style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                    HorizontalDivider(color = glass.border)
                }
                if (menu.inFolder) MenuAction("Togli dalla cartella", Icons.Rounded.FolderOff) { onTakeOut(menu.app) }
                MenuAction(
                    if (menu.onHome) "Rimuovi dalla Home" else "Aggiungi alla Home",
                    if (menu.onHome) Icons.Rounded.Remove else Icons.Rounded.Add,
                ) { onToggleHome(menu.app) }
                MenuAction(
                    if (menu.inDock) "Rimuovi dal Dock" else "Aggiungi al Dock",
                    if (menu.inDock) Icons.Rounded.Remove else Icons.Rounded.Add,
                ) { onToggleDock(menu.app) }
                var choosing by remember(menu.app.uniqueKey) { mutableStateOf(false) }
                MenuAction("Raccolta: ${menu.app.category.label}", Icons.Rounded.GridView) { choosing = !choosing }
                if (choosing) FlowRow(Modifier.padding(horizontal = 12.dp), Arrangement.spacedBy(8.dp)) {
                    for (category in AppCategory.entries) FilterChip(
                        selected = category == menu.app.category,
                        onClick = { onSetCategory(menu.app, category) },
                        label = { Text(category.label) },
                    )
                }
                var alerts by remember(menu.app.uniqueKey) { mutableStateOf(false) }
                MenuAction("Avvisi nella Island: ${islandMode.label}", Icons.Rounded.Notifications) { alerts = !alerts }
                if (alerts) Column(Modifier.padding(horizontal = 12.dp)) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        for (mode in IslandMode.entries) FilterChip(mode == islandMode, { onSetIslandMode(menu.app, mode) }, { Text(mode.label) })
                    }
                    MenuAction("Banner e suoni di Android", Icons.Rounded.Launch) { onNotifications(menu.app) }
                }
                MenuAction("Informazioni app", Icons.Rounded.Info) { onAppInfo(menu.app) }
                if (menu.canUninstall) MenuAction("Disinstalla", Icons.Rounded.DeleteOutline, glass.accentCoral) { onUninstall(menu.app) }
            }
        }
    }
}

@Composable
private fun MenuAction(label: String, icon: ImageVector, tint: Color = IsolaTheme.glass.content, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 48.dp).clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick).padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Icon(icon, null, tint = tint)
        Text(label, color = tint, style = MaterialTheme.typography.bodyLarge)
    }
}
