package com.example.ui.screens

import com.example.R
import com.example.localizedContext

import android.graphics.Rect
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.Image
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Work
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.launcher.AppEntry
import com.example.launcher.CustomPage
import com.example.launcher.EditLinks
import com.example.launcher.LauncherUiState
import com.example.launcher.apps.normalizedLabel
import com.example.launcher.badgeKey
import com.example.ui.components.AppIconTile
import com.example.ui.components.QuickLinksGrid
import com.example.ui.theme.AuroraCyan
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.DuskCoral
import com.example.ui.theme.EmeraldMint
import com.example.ui.theme.IrisViolet
import com.example.ui.theme.IsolaTheme
import com.example.ui.theme.SolarAmber

private val PageIcons: Map<String, Pair<Int, ImageVector>> = linkedMapOf(
    "star" to (R.string.star to Icons.Rounded.Star), "work" to (R.string.work to Icons.Rounded.Work), "home" to (R.string.home to Icons.Rounded.Home),
    "music" to (R.string.music to Icons.Rounded.MusicNote), "travel" to (R.string.travel to Icons.Rounded.Flight), "health" to (R.string.health to Icons.Rounded.Favorite),
    "sport" to (R.string.sports to Icons.Rounded.FitnessCenter), "money" to (R.string.money to Icons.Rounded.Savings), "shop" to (R.string.shopping to Icons.Rounded.ShoppingCart),
    "read" to (R.string.reading to Icons.AutoMirrored.Rounded.MenuBook), "game" to (R.string.games to Icons.Rounded.SportsEsports), "food" to (R.string.cooking to Icons.Rounded.Restaurant),
    "art" to (R.string.creativity to Icons.Rounded.Palette),
)
private val PageColors = listOf(R.string.sky_blue to AuroraCyan, R.string.purple to IrisViolet, R.string.green to EmeraldMint, R.string.coral to DuskCoral, R.string.amber to SolarAmber)

internal fun pageIcon(page: CustomPage): ImageVector = PageIcons[page.icon]?.second ?: Icons.Rounded.Star
private fun pageColor(page: CustomPage): Color = PageColors[Math.floorMod(page.color, PageColors.size)].second

@Composable
fun CustomPageView(
    page: CustomPage,
    state: LauncherUiState,
    onLaunchApp: (AppEntry, Rect?) -> Unit,
    onOpenAppMenu: (AppEntry) -> Unit,
    onOpenService: (packageName: String?, fallbackUrl: String, label: String) -> Unit,
    onEditLinks: EditLinks,
    onSetApps: (List<String>) -> Unit,
    onEditPage: () -> Unit,
    widgets: @Composable () -> Unit,
) {
    val textContext = localizedContext()
    var picking by remember { mutableStateOf(false) }
    val apps = remember(state.apps, page.apps) {
        val index = state.apps.associateBy { it.uniqueKey }
        page.apps.mapNotNull(index::get)
    }
    val accent = pageColor(page)
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState())
            .padding(horizontal = state.prefs.edgeSafeMarginDp.dp).padding(top = 10.dp, bottom = 18.dp),
        Arrangement.spacedBy(18.dp),
    ) {
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
            Box(Modifier.size(38.dp).clip(CircleShape).background(accent.copy(alpha = 0.2f)), Alignment.Center) {
                Icon(pageIcon(page), null, Modifier.size(21.dp), accent)
            }
            Text(page.title, Modifier.weight(1f), Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold, fontFamily = DisplayFontFamily, maxLines = 1)
            IconButton(onEditPage) { Icon(Icons.Rounded.Edit, textContext.getString(R.string.edit_page), Modifier.size(20.dp), Color.White.copy(alpha = 0.7f)) }
        }
        Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(10.dp)) {
            for (row in apps.chunked(4)) Row(Modifier.fillMaxWidth()) {
                for (app in row) key(app.uniqueKey) {
                    AppIconTile(
                        app, 56.dp, state.prefs.iconCornerPercent, true, false, false, state.badges[badgeKey(app.packageName, app.userSerial)] ?: 0,
                        onClick = { onLaunchApp(app, it) }, onLongClick = { onOpenAppMenu(app) }, modifier = Modifier.weight(1f),
                    )
                }
                repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
            }
            Box(
                Modifier.fillMaxWidth().heightIn(min = 48.dp).clip(RoundedCornerShape(20.dp)).background(IsolaTheme.glass.fillStrong).clickable { picking = true },
                Alignment.Center,
            ) { Text(if (apps.isEmpty()) textContext.getString(R.string.choose_apps_for_this_page) else textContext.getString(R.string.change_apps), color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium) }
        }
        QuickLinksGrid(textContext.getString(R.string.quick_shortcuts), page.id, emptyList(), state.prefs.quickLinks[page.id], onEditLinks, onOpenService)
        widgets()
    }
    if (picking) AppsPicker(state.apps, page.apps, onDismiss = { picking = false }) { onSetApps(it); picking = false }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AppsPicker(all: List<AppEntry>, chosen: List<String>, onDismiss: () -> Unit, onDone: (List<String>) -> Unit) {
    val textContext = localizedContext()
    // Le app non disponibili ora (scheda, profilo spento) restano scelte.
    var picked by remember { mutableStateOf(chosen) }
    var query by remember { mutableStateOf("") }
    val shown = remember(all, query) {
        val wanted = normalizedLabel(query).trim()
        val first = chosen.toSet()
        all.filter { wanted in normalizedLabel(it.label) }.sortedBy { it.uniqueKey !in first }
    }
    ModalBottomSheet(onDismiss) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 20.dp), Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(textContext.getString(R.string.page_apps), Modifier.weight(1f), fontSize = 20.sp)
                TextButton({ onDone(picked) }) { Text(textContext.getString(R.string.done_4, picked.size)) }
            }
            OutlinedTextField(query, { query = it }, Modifier.fillMaxWidth(), placeholder = { Text(textContext.getString(R.string.search)) }, singleLine = true, shape = RoundedCornerShape(20.dp))
            LazyColumn(Modifier.heightIn(max = 420.dp)) {
                items(shown, key = { it.uniqueKey }) { app ->
                    val on = app.uniqueKey in picked
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                            .clickable(role = Role.Checkbox) { picked = if (on) picked - app.uniqueKey else picked + app.uniqueKey }.padding(6.dp),
                        Arrangement.spacedBy(12.dp), Alignment.CenterVertically,
                    ) {
                        Box(Modifier.size(38.dp)) { app.icon?.let { Image(it, null, Modifier.fillMaxSize()) } }
                        Text(app.label, Modifier.weight(1f))
                        Checkbox(on, null, Modifier.padding(8.dp))
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CustomPageEditor(page: CustomPage, isNew: Boolean, onSave: (CustomPage) -> Unit, onDelete: () -> Unit, onDismiss: () -> Unit) {
    val textContext = localizedContext()
    var draft by remember(page.id) { mutableStateOf(page) }
    var confirming by remember { mutableStateOf(false) }
    if (confirming) return AlertDialog(
        onDismissRequest = { confirming = false },
        title = { Text(textContext.getString(R.string.delete_2, page.title), fontSize = 19.sp) },
        text = { Text(textContext.getString(R.string.your_apps_stay_installed_its_widgets_move)) },
        confirmButton = { TextButton(onDelete) { Text(textContext.getString(R.string.delete), color = Color(0xFFFF7A85)) } },
        dismissButton = { TextButton({ confirming = false }) { Text(textContext.getString(R.string.cancel)) } },
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isNew) textContext.getString(R.string.new_page) else textContext.getString(R.string.edit_page), fontSize = 19.sp) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(draft.title, { draft = draft.copy(title = it.take(24)) }, Modifier.fillMaxWidth(), label = { Text(textContext.getString(R.string.name)) }, singleLine = true)
                val accent = pageColor(draft)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    for ((id, icon) in PageIcons) {
                        val active = id == draft.icon
                        Box(
                            Modifier.size(48.dp).clip(CircleShape).background(if (active) accent.copy(alpha = 0.28f) else Color.Transparent)
                                .clickable(role = Role.RadioButton) { draft = draft.copy(icon = id) }.semantics { selected = active },
                            Alignment.Center,
                        ) { Icon(icon.second, textContext.getString(icon.first), Modifier.size(24.dp), if (active) accent else Color.White.copy(alpha = 0.7f)) }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    PageColors.forEachIndexed { index, (name, color) ->
                        val active = index == draft.color
                        Box(
                            Modifier.size(48.dp).clip(CircleShape).clickable(role = Role.RadioButton, onClickLabel = textContext.getString(name)) { draft = draft.copy(color = index) }
                                .semantics { selected = active }.border(if (active) 2.dp else 0.dp, if (active) Color.White else Color.Transparent, CircleShape),
                            Alignment.Center,
                        ) { Box(Modifier.size(30.dp).clip(CircleShape).background(color)) }
                    }
                }
                if (!isNew) TextButton({ confirming = true }) { Text(textContext.getString(R.string.delete_page), color = Color(0xFFFF7A85)) }
            }
        },
        confirmButton = { TextButton({ onSave(draft.copy(title = draft.title.trim())) }, enabled = draft.title.isNotBlank()) { Text(textContext.getString(R.string.save)) } },
        dismissButton = { TextButton(onDismiss) { Text(textContext.getString(R.string.cancel)) } },
    )
}
