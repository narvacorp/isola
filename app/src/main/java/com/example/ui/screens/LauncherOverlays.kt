package com.example.ui.screens

import com.example.launcher.orderedPages
import com.example.launcher.IslandTune
import com.example.launcher.HOME_PAGE
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.runtime.key
import androidx.compose.material3.TextButton
import androidx.compose.material3.AlertDialog
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope
import com.example.launcher.MAX_CUSTOM_PAGES
import com.example.launcher.LayoutSnapshot
import com.example.launcher.CustomPage
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Restore
import android.net.Uri
import android.content.Intent
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.provider.Settings
import android.text.format.Formatter
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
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
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FlashlightOff
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Settings as SettingsIcon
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.launcher.AppEntry
import com.example.ui.components.ICON_SHAPES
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

@Composable
fun ControlCenterOverlay(
    visible: Boolean,
    state: LauncherUiState,
    onDismiss: () -> Unit,
    onToggleTorch: () -> Unit,
    onVolumeChange: (Float) -> Unit,
    onOpenSystem: (String) -> Unit,
    onOpenNotifAccess: () -> Unit,
    onOpenUsageAccess: () -> Unit,
    onRequestDefaultLauncher: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    if (visible) BackHandler(onBack = onDismiss)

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
                    .navigationBarsPadding()
                    .padding(top = 56.dp, start = 16.dp, end = 16.dp, bottom = 16.dp)
                    .widthIn(max = 480.dp)
                    .clip(RoundedCornerShape(32.dp))
                    .background(Color(0xE8101624))
                    .border(1.dp, glass.border, RoundedCornerShape(32.dp))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {},
                    )
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        modifier = Modifier.weight(1f),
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
                            Icon(Icons.Rounded.SettingsIcon, "Opzioni", tint = Color.White)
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
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    QuickTileButton(
                        title = "Internet",
                        subtitle = state.networkLabel.ifBlank { "Impostazioni" },
                        icon = Icons.Rounded.Wifi,
                        active = false,
                        accent = glass.accentCyan,
                        onClick = {
                            onOpenSystem(if (Build.VERSION.SDK_INT >= 29) Settings.Panel.ACTION_INTERNET_CONNECTIVITY else Settings.ACTION_WIFI_SETTINGS)
                        },
                        modifier = Modifier.weight(1f),
                    )
                    QuickTileButton(
                        title = "Bluetooth",
                        subtitle = "Impostazioni",
                        icon = Icons.Rounded.Bluetooth,
                        active = false,
                        accent = glass.accentCyan,
                        onClick = { onOpenSystem(Settings.ACTION_BLUETOOTH_SETTINGS) },
                        modifier = Modifier.weight(1f),
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp))
                        .background(Color.White.copy(alpha = 0.08f)).padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(if (state.battery.isCharging) Icons.Rounded.BatteryChargingFull else Icons.Rounded.BatteryStd,
                        "Batteria", tint = glass.accentMint, modifier = Modifier.size(26.dp))
                    Column(Modifier.weight(1f)) {
                        Text(state.battery.label, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Medium)
                        Text(if (state.battery.isCharging) "In carica" else "Batteria",
                            color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp)
                    }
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
                    Icon(Icons.AutoMirrored.Rounded.VolumeUp, "Volume multimediale", tint = Color.White, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(10.dp))
                    Slider(
                        value = state.volumeFraction,
                        onValueChange = onVolumeChange,
                        colors = SliderDefaults.colors(
                            thumbColor = Color.White,
                            activeTrackColor = glass.accentCyan,
                            inactiveTrackColor = Color.White.copy(alpha = 0.22f),
                        ),
                        modifier = Modifier.weight(1f).semantics { contentDescription = "Volume multimediale" },
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "${(state.volumeFraction * 100).toInt()}%",
                        color = Color.White.copy(alpha = 0.78f),
                        fontSize = 12.sp,
                        fontFamily = MonoFontFamily,
                    )
                }

                PhoneHealthSection(onOpenSystem)

                if (!state.notifAccessGranted) {
                    ActionSettingCard(
                        title = "Accesso alle notifiche",
                        description = "Mostra notifiche e sessioni multimediali nella Island.",
                        buttonLabel = "Attiva",
                        icon = Icons.Rounded.NotificationsActive,
                        onClick = onOpenNotifAccess,
                    )
                }
                if (!state.usageAccessGranted) {
                    ActionSettingCard(
                        title = "App più usate",
                        description = "Consenti l’accesso ai dati di utilizzo del telefono.",
                        buttonLabel = "Attiva",
                        icon = Icons.Rounded.Android,
                        onClick = onOpenUsageAccess,
                    )
                }
                if (!state.isDefaultLauncher) {
                    ActionSettingCard(
                        title = "Launcher predefinito",
                        description = "Imposta Isola come schermata iniziale.",
                        buttonLabel = "Attiva",
                        icon = Icons.Rounded.Home,
                        onClick = onRequestDefaultLauncher,
                    )
                }
            }
        }
    }
}

@Composable
private fun PhoneHealthSection(onOpenSystem: (String) -> Unit) {
    val context = LocalContext.current
    var freeSpace by remember { mutableStateOf<String?>(null) }
    val owner = LocalLifecycleOwner.current
    LaunchedEffect(context, owner) {
        owner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            freeSpace = withContext(Dispatchers.IO) {
                runCatching {
                    val bytes = StatFs(Environment.getDataDirectory().path).availableBytes
                    Formatter.formatFileSize(context, bytes)
                }.getOrNull()
            }
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text("Telefono in forma", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
        Text(freeSpace?.let { "$it di spazio libero" } ?: "Spazio libero non disponibile",
            color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp)
        val links = listOf(
            "Uso batteria" to Intent.ACTION_POWER_USAGE_SUMMARY,
            "Memoria" to Settings.ACTION_INTERNAL_STORAGE_SETTINGS,
            "App" to Settings.ACTION_MANAGE_APPLICATIONS_SETTINGS,
            "Risparmio energetico" to Settings.ACTION_BATTERY_SAVER_SETTINGS,
        )
        links.forEach { (label, action) ->
            Row(
                Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(12.dp)).clickable { onOpenSystem(action) }
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(label, color = Color.White, fontSize = 14.sp)
                Icon(Icons.Rounded.ChevronRight, null, tint = Color.White.copy(alpha = 0.7f))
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
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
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
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                Text(subtitle, color = Color.White.copy(alpha = 0.65f), fontSize = 12.sp)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsBottomSheet(
    state: LauncherUiState,
    onDismiss: () -> Unit,
    onSelectWallpaper: (WallpaperPreset, String) -> Unit,
    onPickPhoto: () -> Unit,
    onSetGridColumns: (Int) -> Unit,
    onSetShowLabels: (Boolean) -> Unit,
    onSetIconCorner: (Int) -> Unit,
    onSetEdgeMargin: (Int) -> Unit,
    onSetDockHeight: (Int) -> Unit,
    onSetDockBottomOffset: (Int) -> Unit,
    onToggleThematicPage: (ThematicPage, Boolean) -> Unit,
    onSetHomeAuto: (Boolean) -> Unit,
    onSetSystemStatusBar: (Boolean) -> Unit,
    onSetInstantSearch: (Boolean) -> Unit,
    onSetNightDim: (Boolean) -> Unit,
    onSetIslandLively: (Boolean) -> Unit,
    onSetIslandCare: (Boolean) -> Unit,
    onSetIslandMask: (Boolean) -> Unit,
    onCreatePage: () -> Unit,
    onEditPage: (CustomPage) -> Unit,
    onMovePage: (String, Int) -> Unit,
    onTuneIsland: () -> Unit,
    onOpenSetup: () -> Unit,
    onChangeLauncher: () -> Unit,
    loadHistory: suspend () -> List<LayoutSnapshot>,
    onRestoreLayout: (LayoutSnapshot) -> Unit,
    onExportConfig: (Uri) -> Unit,
    onImportConfig: (Uri) -> Unit,
    onSetWallpaperAccent: (Boolean) -> Unit,
    onChooseCity: () -> Unit,
    onSetIslandAlways: (Boolean) -> Unit,
    onSetIslandAutoExpand: (Boolean) -> Unit,
    onSetIslandHaptics: (Boolean) -> Unit,
    onOpenNotifAccess: () -> Unit,
    onOpenUsageAccess: () -> Unit,
    onRequestDefaultLauncher: () -> Unit,
) {
    val historyScope = rememberCoroutineScope()
    var importing by remember { mutableStateOf<Uri?>(null) }
    importing?.let { file ->
        AlertDialog(
            onDismissRequest = { importing = null },
            title = { Text("Sostituire la configurazione?", fontSize = 19.sp) },
            text = { Text("Home, barra, pagine e aspetto diventano quelli del file. Home, barra e pagine si possono riportare indietro con «Annulla una modifica».") },
            confirmButton = { TextButton({ importing = null; onImportConfig(file) }) { Text("Sostituisci") } },
            dismissButton = { TextButton({ importing = null }) { Text("Annulla") } },
        )
    }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val context = LocalContext.current
    val saveConfig = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { it?.let(onExportConfig) }
    val openConfig = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { importing = it }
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
                        onPickPhoto()
                    },
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .weight(1f)
                        .height(86.dp)
                        .border(if (state.prefs.wallpaperPreset == WallpaperPreset.CUSTOM) 2.5.dp else 1.dp,
                            if (state.prefs.wallpaperPreset == WallpaperPreset.CUSTOM) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                            RoundedCornerShape(16.dp)),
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
                Column(Modifier.weight(1f)) {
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
                                modifier = Modifier.heightIn(min = 48.dp).wrapContentHeight(Alignment.CenterVertically).padding(horizontal = 14.dp),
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
                                modifier = Modifier.heightIn(min = 48.dp).wrapContentHeight(Alignment.CenterVertically).padding(horizontal = 10.dp),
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
                    modifier = Modifier.testTag("settings_dock_height_slider").semantics { contentDescription = "Altezza barra applicazioni" },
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
                    modifier = Modifier.testTag("settings_dock_offset_slider").semantics { contentDescription = "Posizione verticale Dock" },
                )
            }

            // Live Icon Shape Preview + Slider + Presets
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val shapeLabel = when {
                    state.prefs.iconCornerPercent <= 16 -> "Squadrata"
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
                    val previewShape = RoundedCornerShape(percent = state.prefs.iconCornerPercent.coerceIn(6, 50))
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
                    valueRange = 6f..50f,
                    modifier = Modifier.semantics { contentDescription = "Forma delle icone" },
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ICON_SHAPES.forEach { (pct, label) ->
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
                                modifier = Modifier.heightIn(min = 48.dp).wrapContentHeight(Alignment.CenterVertically).padding(horizontal = 12.dp),
                            )
                        }
                    }
                }
            }

            SettingSwitchRow("Etichette nomi app", state.prefs.showLabels, onSetShowLabels)
            SettingSwitchRow("Home con le app più usate", state.prefs.homeAuto, onSetHomeAuto)
            SettingSwitchRow("Tastiera subito nell'elenco app", state.prefs.instantSearch, onSetInstantSearch)
            SettingSwitchRow("Sfondo più scuro di notte", state.prefs.nightDim, onSetNightDim)
            SettingSwitchRow("Colori dallo sfondo", state.prefs.wallpaperAccent, onSetWallpaperAccent)
            ActionSettingCard(
                title = "Meteo",
                description = state.prefs.weatherCity?.name ?: "Scegli la tua città",
                buttonLabel = "Cambia",
                icon = Icons.Rounded.LocationOn,
                onClick = onChooseCity,
            )
            ActionSettingCard(
                title = "App più usate",
                description = if (state.usageAccessGranted) "Accesso ai dati di utilizzo attivo" else "Consenti l’accesso ai dati di utilizzo",
                buttonLabel = if (state.usageAccessGranted) "Gestisci" else "Attiva",
                icon = Icons.Rounded.Android,
                onClick = onOpenUsageAccess,
            )

            Text("Pagine, da sinistra a destra", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
            val order = state.prefs.orderedPages()
            for (id in order) key(id) {
                val theme = ThematicPage.entries.firstOrNull { it.name == id }
                val own = state.prefs.customPages.firstOrNull { it.id == id }
                val title = theme?.label ?: own?.title ?: if (id == HOME_PAGE) "Home" else "Widget"
                Row(Modifier.fillMaxWidth().heightIn(min = 52.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconButton({ onMovePage(id, -1) }, enabled = id != order.first()) { Icon(Icons.Rounded.KeyboardArrowUp, "Sposta $title prima") }
                    IconButton({ onMovePage(id, 1) }, enabled = id != order.last()) { Icon(Icons.Rounded.KeyboardArrowDown, "Sposta $title dopo") }
                    Column(Modifier.weight(1f).padding(horizontal = 8.dp)) {
                        Text(title, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
                        if (theme != null) Text(theme.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (theme != null) Switch(
                        checked = theme in state.prefs.enabledThematicPages, onCheckedChange = { onToggleThematicPage(theme, it) },
                        modifier = Modifier.semantics { contentDescription = title },
                    )
                    if (own != null) TextButton({ onEditPage(own) }) { Text("Modifica") }
                }
            }
            if (state.prefs.customPages.size < MAX_CUSTOM_PAGES) Button(onCreatePage, Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("Crea una pagina tua") }

            Text("Dynamic Island", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
            ActionSettingCard(
                title = "Posizione e misura",
                description = if (state.prefs.islandTune == IslandTune()) "Automatica, attorno alla fotocamera" else "Regolata a mano",
                buttonLabel = "Regola",
                icon = Icons.Rounded.Tune,
                onClick = onTuneIsland,
            )
            SettingSwitchRow("Mostra sempre la pillola", state.prefs.islandAlwaysVisible, onSetIslandAlways)
            SettingSwitchRow("Espandi nuove notifiche", state.prefs.islandAutoExpand, onSetIslandAutoExpand)
            SettingSwitchRow("Island viva: luna, carica, occhi", state.prefs.islandLively, onSetIslandLively)
            SettingSwitchRow("Nascondi codici e importi", state.prefs.islandMask, onSetIslandMask)
            SettingSwitchRow("Promemoria acqua e postura", state.prefs.islandCare, onSetIslandCare)
            SettingSwitchRow("Feedback aptico", state.prefs.islandHaptics, onSetIslandHaptics)
            SettingSwitchRow("Barra di stato di sistema", state.prefs.systemStatusBar, onSetSystemStatusBar)
            Text("Con la barra di stato di sistema attiva, la pillola non riceve tocchi. I comandi si aprono con un doppio tocco su un punto vuoto della home.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

            ActionSettingCard(
                title = stringResource(R.string.permission_notif_title),
                description = if (state.notifAccessGranted) stringResource(R.string.permission_notif_granted) else stringResource(R.string.permission_notif_desc),
                buttonLabel = if (state.notifAccessGranted) "Gestisci" else stringResource(R.string.permission_notif_action),
                icon = Icons.Rounded.NotificationsActive,
                onClick = onOpenNotifAccess,
            )

            ActionSettingCard(
                title = stringResource(R.string.default_launcher_title),
                description = if (state.isDefaultLauncher) "Isola è la tua Home. Da qui puoi tornare a quella di prima." else stringResource(R.string.default_launcher_desc),
                buttonLabel = if (state.isDefaultLauncher) "Cambia" else stringResource(R.string.default_launcher_action),
                icon = Icons.Rounded.Home,
                onClick = { if (state.isDefaultLauncher) onChangeLauncher() else onRequestDefaultLauncher() },
            )
            ActionSettingCard(
                title = "Configurazione guidata",
                description = "Rivedi consensi, città e Island un passo alla volta.",
                buttonLabel = "Apri",
                icon = Icons.Rounded.AutoAwesome,
                onClick = onOpenSetup,
            )
            var history by remember { mutableStateOf<List<LayoutSnapshot>?>(null) }
            ActionSettingCard(
                title = "Annulla una modifica",
                description = "Riporta home, barra e pagine a com'erano. Isola ricorda da sola le ultime 12 modifiche.",
                buttonLabel = if (history == null) "Mostra" else "Chiudi",
                icon = Icons.Rounded.Restore,
                onClick = { if (history == null) historyScope.launch { history = loadHistory() } else history = null },
            )
            history?.let { list ->
                val context = LocalContext.current
                if (list.isEmpty()) Text("Nessuna modifica da annullare", color = MaterialTheme.colorScheme.onSurfaceVariant)
                for (snapshot in list) Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable { onRestoreLayout(snapshot); history = null }
                        .heightIn(min = 48.dp).padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("Prima di: ${snapshot.label}", style = MaterialTheme.typography.bodyLarge)
                        Text(android.text.format.DateUtils.formatDateTime(context, snapshot.at,
                            android.text.format.DateUtils.FORMAT_SHOW_DATE or android.text.format.DateUtils.FORMAT_SHOW_TIME or android.text.format.DateUtils.FORMAT_ABBREV_ALL),
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text("Ripristina", color = MaterialTheme.colorScheme.primary)
                }
            }
            ActionSettingCard(
                title = "Salva la configurazione",
                description = "App in home, barra, aspetto, città e promemoria in un file. I widget delle app restano fuori.",
                buttonLabel = "Salva",
                icon = Icons.Rounded.Save,
                onClick = { runCatching { saveConfig.launch("isola-configurazione.json") } },
            )
            ActionSettingCard(
                title = "Ripristina la configurazione",
                description = "Sostituisce le impostazioni attuali con quelle del file.",
                buttonLabel = "Scegli",
                icon = Icons.Rounded.Restore,
                onClick = { runCatching { openConfig.launch(arrayOf("application/json", "application/octet-stream", "text/plain")) } },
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
        Text(title, modifier = Modifier.weight(1f).padding(end = 12.dp), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
        Switch(checked = checked, onCheckedChange = onCheckedChange, modifier = Modifier.semantics { contentDescription = title })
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
                modifier = Modifier.heightIn(min = 48.dp),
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
    onOpenAppWidgets: (() -> Unit)? = null,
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
            if (onOpenAppWidgets != null) Button(onClick = onOpenAppWidgets, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
                Text("Widget delle app installate")
            }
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
                            modifier = Modifier.heightIn(min = 48.dp).wrapContentHeight(Alignment.CenterVertically).padding(horizontal = 14.dp),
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
                    val shape = RoundedCornerShape(percent = iconCornerPercent.coerceIn(6, 50))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onPickApp(app.uniqueKey) }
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
