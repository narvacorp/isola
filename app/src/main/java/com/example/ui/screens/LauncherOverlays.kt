package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.FlashlightOff
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.launcher.AppEntry
import com.example.launcher.IslandType
import com.example.launcher.LauncherUiState
import com.example.launcher.ThematicPage
import com.example.launcher.WallpaperPreset
import com.example.launcher.WidgetKind
import com.example.launcher.WidgetSize
import com.example.ui.theme.AuroraCyan
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.DuskCoral
import com.example.ui.theme.EmeraldMint
import com.example.ui.theme.IrisViolet
import com.example.ui.theme.IsolaTheme
import com.example.ui.theme.MonoFontFamily

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ControlCenterOverlay(
    visible: Boolean,
    state: LauncherUiState,
    onDismiss: () -> Unit,
    onToggleTorch: () -> Unit,
    onToggleDarkTheme: () -> Unit,
    onToggleAutoExpand: () -> Unit,
    onVolumeChange: (Float) -> Unit,
    onTriggerIsland: (IslandType) -> Unit,
    onOpenNotifAccess: () -> Unit,
    onRequestDefaultLauncher: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    if (visible) BackHandler(onBack = onDismiss)
    var dragY by remember { mutableFloatStateOf(0f) }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + slideInVertically { -it / 3 },
        exit = fadeOut() + slideOutVertically { -it / 3 },
    ) {
        val glass = IsolaTheme.glass
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xAB040710))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss,
                ),
        ) {
            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = 56.dp, start = 16.dp, end = 16.dp)
                    .widthIn(max = 480.dp)
                    .clip(RoundedCornerShape(32.dp))
                    .background(Color(0xE8101624))
                    .border(1.dp, glass.border, RoundedCornerShape(32.dp))
                    .pointerInput(Unit) {
                        detectVerticalDragGestures(
                            onDragEnd = {
                                if (dragY < -55f) onDismiss()
                                dragY = 0f
                            },
                            onDragCancel = { dragY = 0f },
                            onVerticalDrag = { _, amt -> dragY += amt },
                        )
                    }
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {},
                    )
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.control_center_title),
                        color = Color.White,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = DisplayFontFamily,
                    )
                    Row {
                        IconButton(
                            onClick = onOpenSettings,
                            modifier = Modifier.testTag("control_center_settings_button"),
                        ) {
                            Icon(Icons.Rounded.Settings, "Opzioni", tint = Color.White)
                        }
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Rounded.Close, "Chiudi", tint = Color.White.copy(alpha = 0.78f))
                        }
                    }
                }

                // Quick Toggle Grid
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    QuickTileButton(
                        title = stringResource(R.string.flashlight_label),
                        subtitle = if (state.torchOn) "Accesa" else "Spenta",
                        icon = if (state.torchOn) Icons.Rounded.FlashlightOn else Icons.Rounded.FlashlightOff,
                        active = state.torchOn,
                        accent = glass.accentAmber,
                        onClick = onToggleTorch,
                        modifier = Modifier.weight(1f).testTag("cc_torch_toggle"),
                    )
                    QuickTileButton(
                        title = if (state.prefs.darkTheme) "Scuro" else "Chiaro",
                        subtitle = "Aspetto",
                        icon = if (state.prefs.darkTheme) Icons.Rounded.DarkMode else Icons.Rounded.LightMode,
                        active = state.prefs.darkTheme,
                        accent = glass.accentViolet,
                        onClick = onToggleDarkTheme,
                        modifier = Modifier.weight(1f).testTag("cc_theme_toggle"),
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    QuickTileButton(
                        title = if (state.prefs.islandAutoExpand) "Auto-espandi" else "Silenzioso",
                        subtitle = "Dynamic Island",
                        icon = if (state.prefs.islandAutoExpand) Icons.Rounded.NotificationsActive else Icons.Rounded.NotificationsOff,
                        active = state.prefs.islandAutoExpand,
                        accent = glass.accentCyan,
                        onClick = onToggleAutoExpand,
                        modifier = Modifier.weight(1f).testTag("cc_island_mode_toggle"),
                    )
                    QuickTileButton(
                        title = "${state.battery.percent}%",
                        subtitle = if (state.battery.isCharging) "In carica" else state.networkLabel,
                        icon = if (state.battery.isCharging) Icons.Rounded.BatteryChargingFull else Icons.Rounded.BatteryStd,
                        active = state.battery.isCharging,
                        accent = glass.accentMint,
                        onClick = { onTriggerIsland(IslandType.BATTERY) },
                        modifier = Modifier.weight(1f),
                    )
                }

                // Volume Slider
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color.White.copy(alpha = 0.08f))
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.AutoMirrored.Rounded.VolumeUp, null, tint = Color.White, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(10.dp))
                    Slider(
                        value = state.volumeFraction,
                        onValueChange = onVolumeChange,
                        colors = SliderDefaults.colors(
                            thumbColor = Color.White,
                            activeTrackColor = glass.accentCyan,
                            inactiveTrackColor = Color.White.copy(alpha = 0.22f),
                        ),
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "${(state.volumeFraction * 100).toInt()}%",
                        color = Color.White.copy(alpha = 0.78f),
                        fontSize = 12.sp,
                        fontFamily = MonoFontFamily,
                    )
                }

                // Dynamic Island Live Notifications Lab
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.island_lab_title),
                        color = Color.White.copy(alpha = 0.85f),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        IslandTestChip("Messaggio", Icons.Rounded.ChatBubble, glass.accentMint, "cc_test_msg") {
                            onTriggerIsland(IslandType.MESSAGE)
                        }
                        IslandTestChip("Chiamata", Icons.Rounded.Call, glass.accentMint, "cc_test_call") {
                            onTriggerIsland(IslandType.INCOMING_CALL)
                        }
                        IslandTestChip("Musica", Icons.Rounded.MusicNote, glass.accentViolet, "cc_test_music") {
                            onTriggerIsland(IslandType.MUSIC)
                        }
                        IslandTestChip("Timer 5m", Icons.Rounded.Timer, glass.accentAmber, "cc_test_timer") {
                            onTriggerIsland(IslandType.TIMER)
                        }
                        IslandTestChip("Consegna", Icons.Rounded.LocalShipping, glass.accentCyan, "cc_test_delivery") {
                            onTriggerIsland(IslandType.DELIVERY)
                        }
                    }
                }

                // Subtle swipe-up handle indicator
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .padding(top = 2.dp)
                        .width(38.dp)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.3f)),
                )
            }
        }
    }
}

@Composable
private fun QuickTileButton(
    title: String,
    subtitle: String,
    icon: ImageVector,
    active: Boolean,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(22.dp),
        color = if (active) accent.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.08f),
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(if (active) accent else Color.White.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = if (active) Color(0xFF06101B) else Color.White,
                    modifier = Modifier.size(18.dp),
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(title, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                Text(subtitle, color = Color.White.copy(alpha = 0.65f), fontSize = 11.sp, maxLines = 1)
            }
        }
    }
}

@Composable
private fun IslandTestChip(
    label: String,
    icon: ImageVector,
    accent: Color,
    tag: String,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = accent.copy(alpha = 0.2f),
        modifier = Modifier.testTag(tag),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Icon(icon, null, tint = accent, modifier = Modifier.size(15.dp))
            Text(label, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
fun SpotlightSearchOverlay(
    visible: Boolean,
    apps: List<AppEntry>,
    iconCornerPercent: Int,
    onDismiss: () -> Unit,
    onLaunchApp: (AppEntry) -> Unit,
    onStartTimer: (Int) -> Unit,
    onToggleTorch: () -> Unit,
    onTriggerMessage: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    if (visible) BackHandler(onBack = onDismiss)

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + slideInVertically { it / 6 },
        exit = fadeOut() + slideOutVertically { it / 6 },
    ) {
        val glass = IsolaTheme.glass
        var query by remember { mutableStateOf("") }
        val filteredApps = remember(apps, query) {
            if (query.isBlank()) apps.take(8) else apps.filter { it.label.contains(query, ignoreCase = true) }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xC9060914))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss,
                ),
        ) {
            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = 62.dp, start = 16.dp, end = 16.dp)
                    .widthIn(max = 520.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(30.dp))
                    .background(Color(0xEC121727))
                    .border(1.dp, glass.border, RoundedCornerShape(30.dp))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {},
                    )
                    .padding(16.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color.White.copy(alpha = 0.1f))
                        .padding(horizontal = 14.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.Search, null, tint = glass.accentCyan, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(modifier = Modifier.weight(1f).padding(vertical = 10.dp)) {
                        if (query.isEmpty()) {
                            Text(
                                text = stringResource(R.string.search_hint),
                                color = Color.White.copy(alpha = 0.5f),
                                fontSize = 15.sp,
                            )
                        }
                        BasicTextField(
                            value = query,
                            onValueChange = { query = it },
                            singleLine = true,
                            textStyle = TextStyle(color = Color.White, fontSize = 15.sp),
                            cursorBrush = SolidColor(glass.accentCyan),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("spotlight_search_input"),
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, "Chiudi", tint = Color.White.copy(alpha = 0.72f))
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "Azioni rapide",
                    color = Color.White.copy(alpha = 0.6f),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SpotlightQuickAction("Timer 5m", Icons.Rounded.Timer) {
                        onStartTimer(300)
                        onDismiss()
                    }
                    SpotlightQuickAction("Torcia", Icons.Rounded.FlashlightOn) {
                        onToggleTorch()
                        onDismiss()
                    }
                    SpotlightQuickAction("Test Island", Icons.Rounded.ChatBubble) {
                        onTriggerMessage()
                        onDismiss()
                    }
                    SpotlightQuickAction("Opzioni", Icons.Rounded.Settings) {
                        onOpenSettings()
                        onDismiss()
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = if (query.isBlank()) "App installate" else "Risultati (${filteredApps.size})",
                    color = Color.White.copy(alpha = 0.6f),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(modifier = Modifier.height(6.dp))

                if (filteredApps.isEmpty()) {
                    Text(
                        text = stringResource(R.string.empty_search_title),
                        color = Color.White.copy(alpha = 0.7f),
                        modifier = Modifier.padding(vertical = 20.dp),
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.heightIn(max = 320.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        items(filteredApps, key = { it.uniqueKey }) { app ->
                            val iconShape = RoundedCornerShape(percent = iconCornerPercent.coerceIn(14, 50))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable { onLaunchApp(app) }
                                    .padding(horizontal = 8.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(iconShape)
                                        .background(Color.Transparent),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (app.icon != null) {
                                        Image(
                                            bitmap = app.icon,
                                            contentDescription = app.label,
                                            contentScale = ContentScale.Fit,
                                            modifier = Modifier.fillMaxSize(),
                                        )
                                    } else {
                                        Icon(Icons.Rounded.Android, app.label, tint = Color.White)
                                    }
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(app.label, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                                    Text(app.category.label, color = app.category.accent, fontSize = 11.sp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SpotlightQuickAction(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = Color.White.copy(alpha = 0.09f),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(icon, null, tint = IsolaTheme.glass.accentCyan, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.height(3.dp))
            Text(label, color = Color.White, fontSize = 10.sp, maxLines = 1)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsBottomSheet(
    state: LauncherUiState,
    onDismiss: () -> Unit,
    onSelectWallpaper: (WallpaperPreset, String) -> Unit,
    onSetGridColumns: (Int) -> Unit,
    onSetShowLabels: (Boolean) -> Unit,
    onSetIconCorner: (Int) -> Unit,
    onSetEdgeMargin: (Int) -> Unit,
    onSetDockHeight: (Int) -> Unit,
    onSetDockBottomOffset: (Int) -> Unit,
    onToggleThematicPage: (ThematicPage, Boolean) -> Unit,
    onSetDarkTheme: (Boolean) -> Unit,
    onSetIslandAlways: (Boolean) -> Unit,
    onSetIslandAutoExpand: (Boolean) -> Unit,
    onSetIslandHaptics: (Boolean) -> Unit,
    onOpenNotifAccess: () -> Unit,
    onRequestDefaultLauncher: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri: Uri? ->
        if (uri != null) {
            onSelectWallpaper(WallpaperPreset.CUSTOM, uri.toString())
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = stringResource(R.string.settings_title),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )

            // Wallpapers
            Text("Sfondo schermata iniziale", style = MaterialTheme.typography.titleSmall)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                WallpaperThumb(
                    label = "Aurora",
                    resId = R.drawable.img_wallpaper_aurora,
                    selected = state.prefs.wallpaperPreset == WallpaperPreset.AURORA,
                    onClick = { onSelectWallpaper(WallpaperPreset.AURORA, "") },
                    modifier = Modifier.weight(1f),
                )
                WallpaperThumb(
                    label = "Tramonto",
                    resId = R.drawable.img_wallpaper_dusk,
                    selected = state.prefs.wallpaperPreset == WallpaperPreset.DUSK,
                    onClick = { onSelectWallpaper(WallpaperPreset.DUSK, "") },
                    modifier = Modifier.weight(1f),
                )
                WallpaperThumb(
                    label = "Smeraldo",
                    resId = R.drawable.img_wallpaper_emerald,
                    selected = state.prefs.wallpaperPreset == WallpaperPreset.EMERALD,
                    onClick = { onSelectWallpaper(WallpaperPreset.EMERALD, "") },
                    modifier = Modifier.weight(1f),
                )
                Surface(
                    onClick = {
                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .weight(1f)
                        .height(86.dp),
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Icon(Icons.Rounded.PhotoLibrary, "Galleria", tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("Foto", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface)
                    }
                }
            }

            // Grid Columns
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text("Colonne icone Home", style = MaterialTheme.typography.titleSmall)
                    Text("Layout compatto (4 col) o esteso (5 col)", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(4, 5).forEach { cols ->
                        Surface(
                            onClick = { onSetGridColumns(cols) },
                            shape = RoundedCornerShape(14.dp),
                            color = if (state.prefs.gridColumns == cols) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                        ) {
                            Text(
                                text = "$cols col",
                                color = if (state.prefs.gridColumns == cols) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                            )
                        }
                    }
                }
            }

            // Curved Edge Margin selector (Motorola Edge 60 6.67" quad-curved display)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Margini bordi curvi", style = MaterialTheme.typography.titleSmall)
                    Text("Protegge icone e gesture sui lati (20:9)", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Spacer(modifier = Modifier.width(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(14 to "Base", 20 to "Edge", 26 to "Ampio").forEach { (dpVal, label) ->
                        Surface(
                            onClick = { onSetEdgeMargin(dpVal) },
                            shape = RoundedCornerShape(14.dp),
                            color = if (state.prefs.edgeSafeMarginDp == dpVal) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                        ) {
                            Text(
                                text = label,
                                color = if (state.prefs.edgeSafeMarginDp == dpVal) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            )
                        }
                    }
                }
            }

            // Dock Height & Vertical Offset sliders
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Altezza barra applicazioni", style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = "${state.prefs.dockHeightDp} dp",
                        color = MaterialTheme.colorScheme.primary,
                        fontSize = 12.sp,
                        fontFamily = MonoFontFamily,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                Slider(
                    value = state.prefs.dockHeightDp.toFloat(),
                    onValueChange = { onSetDockHeight(it.toInt().coerceIn(60, 104)) },
                    valueRange = 60f..104f,
                    modifier = Modifier.testTag("settings_dock_height_slider"),
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Posizione verticale Dock", style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = "${state.prefs.dockBottomOffsetDp} dp",
                        color = MaterialTheme.colorScheme.primary,
                        fontSize = 12.sp,
                        fontFamily = MonoFontFamily,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                Slider(
                    value = state.prefs.dockBottomOffsetDp.toFloat(),
                    onValueChange = { onSetDockBottomOffset(it.toInt().coerceIn(0, 120)) },
                    valueRange = 0f..120f,
                    modifier = Modifier.testTag("settings_dock_offset_slider"),
                )
            }

            // Live Icon Shape Preview + Slider + Presets
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val shapeLabel = when {
                    state.prefs.iconCornerPercent <= 21 -> "Squadrata"
                    state.prefs.iconCornerPercent <= 34 -> "Morbida"
                    else -> "Tonda"
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Forma delle icone", style = MaterialTheme.typography.titleSmall)
                    Text(shapeLabel, color = MaterialTheme.colorScheme.primary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .padding(vertical = 12.dp, horizontal = 16.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val previewColors = listOf(AuroraCyan, IrisViolet, EmeraldMint, DuskCoral)
                    val previewIcons = listOf(Icons.Rounded.Wifi, Icons.Rounded.MusicNote, Icons.Rounded.Call, Icons.Rounded.Timer)
                    val previewShape = RoundedCornerShape(percent = state.prefs.iconCornerPercent.coerceIn(14, 50))
                    previewColors.forEachIndexed { idx, col ->
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(previewShape)
                                .background(col.copy(alpha = 0.28f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(previewIcons[idx], null, tint = col, modifier = Modifier.size(20.dp))
                        }
                    }
                }

                Slider(
                    value = state.prefs.iconCornerPercent.toFloat(),
                    onValueChange = { onSetIconCorner(it.toInt()) },
                    valueRange = 16f..50f,
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(18 to "Squadrata", 28 to "Morbida", 50 to "Tonda").forEach { (pct, label) ->
                        Surface(
                            onClick = { onSetIconCorner(pct) },
                            shape = RoundedCornerShape(12.dp),
                            color = if (kotlin.math.abs(state.prefs.iconCornerPercent - pct) <= 3) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant
                            },
                        ) {
                            Text(
                                text = label,
                                color = if (kotlin.math.abs(state.prefs.iconCornerPercent - pct) <= 3) {
                                    MaterialTheme.colorScheme.onPrimary
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            )
                        }
                    }
                }
            }

            SettingSwitchRow("Etichette nomi app", state.prefs.showLabels, onSetShowLabels)
            SettingSwitchRow("Tema scuro vetro", state.prefs.darkTheme, onSetDarkTheme)

            Text("Pagine tematiche", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
            ThematicPage.entries.forEach { page ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Text(page.label, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
                        Text(page.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(
                        checked = page in state.prefs.enabledThematicPages,
                        onCheckedChange = { onToggleThematicPage(page, it) },
                    )
                }
            }

            Text("Dynamic Island", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
            SettingSwitchRow("Mostra sempre la pillola", state.prefs.islandAlwaysVisible, onSetIslandAlways)
            SettingSwitchRow("Espandi nuove notifiche", state.prefs.islandAutoExpand, onSetIslandAutoExpand)
            SettingSwitchRow("Feedback aptico", state.prefs.islandHaptics, onSetIslandHaptics)

            ActionSettingCard(
                title = stringResource(R.string.permission_notif_title),
                description = if (state.notifAccessGranted) stringResource(R.string.permission_notif_granted) else stringResource(R.string.permission_notif_desc),
                buttonLabel = if (state.notifAccessGranted) "Gestisci" else stringResource(R.string.permission_notif_action),
                icon = Icons.Rounded.NotificationsActive,
                onClick = onOpenNotifAccess,
            )

            ActionSettingCard(
                title = stringResource(R.string.default_launcher_title),
                description = if (state.isDefaultLauncher) "Isola è già la tua Home predefinita." else stringResource(R.string.default_launcher_desc),
                buttonLabel = if (state.isDefaultLauncher) "OK" else stringResource(R.string.default_launcher_action),
                icon = Icons.Rounded.Home,
                onClick = onRequestDefaultLauncher,
            )
        }
    }
}

@Composable
private fun WallpaperThumb(
    label: String,
    resId: Int,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .height(86.dp)
            .clip(RoundedCornerShape(16.dp))
            .border(
                width = if (selected) 2.5.dp else 1.dp,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                shape = RoundedCornerShape(16.dp),
            )
            .clickable { onClick() },
    ) {
        Image(
            painter = painterResource(id = resId),
            contentDescription = label,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(Color.Black.copy(alpha = 0.52f))
                .padding(vertical = 3.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(label, color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Medium)
        }
        if (selected) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(4.dp)
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.Check, null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(12.dp))
            }
        }
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun ActionSettingCard(
    title: String,
    description: String,
    buttonLabel: String,
    icon: ImageVector,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(26.dp))
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                Text(description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(modifier = Modifier.width(8.dp))
            Button(
                onClick = onClick,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
            ) {
                Text(buttonLabel, fontSize = 12.sp)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WidgetPickerSheet(
    onDismiss: () -> Unit,
    onPick: (WidgetKind, WidgetSize) -> Unit,
) {
    var selectedSize by remember { mutableStateOf(WidgetSize.COMPACT) }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Aggiungi widget", style = MaterialTheme.typography.headlineMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                WidgetSize.entries.forEach { size ->
                    Surface(
                        onClick = { selectedSize = size },
                        shape = RoundedCornerShape(14.dp),
                        color = if (selectedSize == size) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                    ) {
                        Text(
                            text = size.label,
                            color = if (selectedSize == size) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                        )
                    }
                }
            }
            LazyColumn(
                modifier = Modifier.heightIn(max = 360.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(WidgetKind.entries) { kind ->
                    Surface(
                        onClick = { onPick(kind, selectedSize) },
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth().testTag("pick_widget_${kind.name}"),
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(kind.title, style = MaterialTheme.typography.titleSmall)
                                Text(kind.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Icon(Icons.Rounded.Add, "Aggiungi", tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DockSlotPickerSheet(
    apps: List<AppEntry>,
    iconCornerPercent: Int,
    onDismiss: () -> Unit,
    onPickApp: (String) -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
        ) {
            Text(stringResource(R.string.dock_edit_hint), style = MaterialTheme.typography.titleLarge)
            Spacer(modifier = Modifier.height(10.dp))
            LazyColumn(
                modifier = Modifier.heightIn(max = 360.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                items(apps, key = { it.uniqueKey }) { app ->
                    val shape = RoundedCornerShape(percent = iconCornerPercent.coerceIn(14, 50))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onPickApp(app.packageName) }
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(shape)
                                .background(Color.Transparent),
                        ) {
                            if (app.icon != null) {
                                Image(app.icon, app.label, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize())
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(app.label, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        }
    }
}
