package com.example.ui.screens

import com.example.R
import com.example.localizedContext

import android.graphics.Rect
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FolderOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.launcher.AppEntry
import com.example.launcher.apps.FOLDER_NAME_MAX
import com.example.launcher.apps.HomeFolder
import com.example.launcher.badgeKey
import com.example.ui.components.AppIconTile
import com.example.ui.components.CountBadge
import com.example.ui.components.iconLabelStyle
import com.example.ui.theme.IsolaTheme

/** Una casella della home: un'app oppure una cartella con le sue app presenti sul telefono. */
@Immutable
internal data class HomeItem(val key: String, val folder: HomeFolder?, val apps: List<AppEntry>)

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun FolderTile(
    folder: HomeFolder,
    apps: List<AppEntry>,
    iconSize: Dp,
    corner: Int,
    showLabel: Boolean,
    badgeCount: Int,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val textContext = localizedContext()
    val glass = IsolaTheme.glass
    val shape = RoundedCornerShape(percent = corner.coerceIn(6, 50))
    Column(
        modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
            .combinedClickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onOpen, onLongClick = {})
            .semantics { contentDescription = textContext.resources.getQuantityString(R.plurals.folder_app_count, apps.size, folder.title, apps.size) }
            .padding(vertical = 4.dp, horizontal = 2.dp).testTag("home_${folder.id}"),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.size(iconSize)) {
            Column(
                Modifier.fillMaxSize().clip(shape).background(Color(0xFF0B1020).copy(alpha = 0.35f)).background(Color.White.copy(alpha = 0.16f))
                    .border(1.dp, glass.border, shape).padding(iconSize * if (corner > 40) 0.18f else 0.13f),
                verticalArrangement = Arrangement.SpaceEvenly,
            ) {
                for (row in 0..1) Row(Modifier.fillMaxWidth().weight(1f), Arrangement.SpaceEvenly, Alignment.CenterVertically) {
                    for (column in 0..1) {
                        val icon = apps.getOrNull(row * 2 + column)?.icon
                        val cell = Modifier.weight(1f).aspectRatio(1f).padding(1.5.dp).clip(shape)
                        if (icon != null) Image(icon, null, cell) else Spacer(cell)
                    }
                }
            }
            if (badgeCount > 0) CountBadge(badgeCount, Modifier.align(Alignment.TopEnd).offset(x = 7.dp, y = (-7).dp))
        }
        if (showLabel) {
            Spacer(Modifier.height(5.dp))
            Text(folder.title, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Medium, maxLines = 1,
                overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center, style = iconLabelStyle)
        }
    }
}

@Composable
internal fun FolderOverlay(
    folder: HomeFolder,
    apps: List<AppEntry>,
    corner: Int,
    badges: Map<String, Int>,
    onDismiss: () -> Unit,
    onLaunch: (AppEntry, Rect?) -> Unit,
    onMenu: (AppEntry) -> Unit,
    onRename: (String) -> Unit,
    onDissolve: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val textContext = localizedContext()
    val glass = IsolaTheme.glass
    val focus = LocalFocusManager.current
    var title by remember(folder.id) { mutableStateOf(folder.title) }
    val rename by rememberUpdatedState(onRename)
    // Il nome si salva comunque si esca: conferma, tocco fuori, indietro o tasto Home.
    DisposableEffect(folder.id) { onDispose { if (title.trim() != folder.title) rename(title) } }
    val enter = remember { Animatable(0f) }
    LaunchedEffect(Unit) { enter.animateTo(1f, spring(dampingRatio = 0.8f, stiffness = 500f)) }
    BackHandler(onBack = onDismiss)
    Box(
        modifier.fillMaxSize().graphicsLayer { alpha = enter.value.coerceIn(0f, 1f) }.background(Color.Black.copy(alpha = 0.6f))
            .clickable(remember { MutableInteractionSource() }, null, onClickLabel = textContext.getString(R.string.close_folder), onClick = onDismiss)
            .safeDrawingPadding().padding(24.dp).testTag("folder_overlay"),
        contentAlignment = Alignment.Center,
    ) {
        val shape = RoundedCornerShape(32.dp)
        Column(
            Modifier.widthIn(max = 420.dp).fillMaxWidth().graphicsLayer { val s = 0.85f + 0.15f * enter.value; scaleX = s; scaleY = s }
                .clip(shape).background(Color(0xE6131A2B)).border(1.dp, glass.border, shape)
                .clickable(remember { MutableInteractionSource() }, null) { focus.clearFocus() }
                .padding(horizontal = 14.dp, vertical = 12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                BasicTextField(
                    value = title, onValueChange = { title = it.take(FOLDER_NAME_MAX) }, singleLine = true,
                    textStyle = TextStyle(color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.SemiBold),
                    cursorBrush = SolidColor(glass.accentCyan),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { focus.clearFocus() }),
                    modifier = Modifier.weight(1f).padding(horizontal = 10.dp, vertical = 12.dp)
                        .semantics { contentDescription = textContext.getString(R.string.folder_name) }.testTag("folder_title"),
                )
                IconButton(onClick = onDissolve) { Icon(Icons.Rounded.FolderOff, textContext.getString(R.string.dissolve_folder), tint = glass.subContent) }
            }
            Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()).padding(top = 8.dp), Arrangement.spacedBy(10.dp)) {
                for (row in apps.chunked(4)) Row(Modifier.fillMaxWidth()) {
                    for (app in row) key(app.uniqueKey) {
                        AppIconTile(app, 56.dp, corner, true, false, false, badges[badgeKey(app.packageName, app.userSerial)] ?: 0,
                            onClick = { onLaunch(app, it) }, onLongClick = { onMenu(app) }, modifier = Modifier.weight(1f))
                    }
                    repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}
