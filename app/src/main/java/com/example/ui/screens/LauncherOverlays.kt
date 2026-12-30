package com.example.ui.screens

import com.example.ui.island.LivingEyes
import com.example.launcher.live.EyeMood
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.geometry.Offset
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.material.icons.rounded.ViewCarousel
import androidx.compose.material.icons.rounded.RemoveRedEye
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.animation.togetherWith
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.core.tween
import androidx.compose.animation.AnimatedContent
import com.example.localizedContext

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
    val textContext = localizedContext()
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
                            Icon(Icons.Rounded.SettingsIcon, textContext.getString(R.string.edit_mode_settings), tint = Color.White)
                        }
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Rounded.Close, textContext.getString(R.string.close), tint = Color.White.copy(alpha = 0.78f))
                        }
                    }
                }

                // Quick Toggle Grid
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    QuickTileButton(
                        title = stringResource(R.string.flashlight_label),
                        subtitle = if (state.torchOn) textContext.getString(R.string.on_2) else textContext.getString(R.string.off),
                        icon = if (state.torchOn) Icons.Rounded.FlashlightOn else Icons.Rounded.FlashlightOff,
                        active = state.torchOn,
                        accent = glass.accentAmber,
                        onClick = onToggleTorch,
                        modifier = Modifier.weight(1f).testTag("cc_torch_toggle"),
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    QuickTileButton(
                        title = textContext.getString(R.string.internet),
                        subtitle = state.networkLabel.ifBlank { textContext.getString(R.string.settings) },
                        icon = Icons.Rounded.Wifi,
                        active = false,
                        accent = glass.accentCyan,
                        onClick = {
                            onOpenSystem(if (Build.VERSION.SDK_INT >= 29) Settings.Panel.ACTION_INTERNET_CONNECTIVITY else Settings.ACTION_WIFI_SETTINGS)
                        },
                        modifier = Modifier.weight(1f),
                    )
                    QuickTileButton(
                        title = textContext.getString(R.string.bluetooth),
                        subtitle = textContext.getString(R.string.settings),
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
                        textContext.getString(R.string.battery_on_battery), tint = glass.accentMint, modifier = Modifier.size(26.dp))
                    Column(Modifier.weight(1f)) {
                        Text(state.battery.label(textContext), color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Medium)
                        Text(if (state.battery.isCharging) textContext.getString(R.string.battery_charging) else textContext.getString(R.string.battery_on_battery),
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
                    Icon(Icons.AutoMirrored.Rounded.VolumeUp, textContext.getString(R.string.media_volume), tint = Color.White, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(10.dp))
                    Slider(
                        value = state.volumeFraction,
                        onValueChange = onVolumeChange,
                        colors = SliderDefaults.colors(
                            thumbColor = Color.White,
                            activeTrackColor = glass.accentCyan,
                            inactiveTrackColor = Color.White.copy(alpha = 0.22f),
                        ),
                        modifier = Modifier.weight(1f).semantics { contentDescription = textContext.getString(R.string.media_volume) },
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = textContext.getString(R.string.percentage, (state.volumeFraction * 100).toInt()),
                        color = Color.White.copy(alpha = 0.78f),
                        fontSize = 12.sp,
                        fontFamily = MonoFontFamily,
                    )
                }

                PhoneHealthSection(onOpenSystem)

                if (!state.notifAccessGranted) {
                    ActionSettingCard(
                        title = textContext.getString(R.string.notification_access),
                        description = textContext.getString(R.string.show_notifications_and_media_sessions_in_the),
                        buttonLabel = textContext.getString(R.string.permission_notif_action),
                        icon = Icons.Rounded.NotificationsActive,
                        onClick = onOpenNotifAccess,
                    )
                }
                if (!state.usageAccessGranted) {
                    ActionSettingCard(
                        title = textContext.getString(R.string.most_used_apps),
                        description = textContext.getString(R.string.allow_access_to_app_usage_data_on),
                        buttonLabel = textContext.getString(R.string.permission_notif_action),
                        icon = Icons.Rounded.Android,
                        onClick = onOpenUsageAccess,
                    )
                }
                if (!state.isDefaultLauncher) {
                    ActionSettingCard(
                        title = textContext.getString(R.string.default_launcher_title),
                        description = textContext.getString(R.string.set_isola_as_your_home_screen),
                        buttonLabel = textContext.getString(R.string.permission_notif_action),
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
    val textContext = localizedContext()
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
        Text(textContext.getString(R.string.device_health), color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
        Text(freeSpace?.let { textContext.getString(R.string.free, it) } ?: textContext.getString(R.string.free_space_unavailable),
            color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp)
        val links = listOf(
            textContext.getString(R.string.battery_usage) to Intent.ACTION_POWER_USAGE_SUMMARY,
            textContext.getString(R.string.memory) to Settings.ACTION_INTERNAL_STORAGE_SETTINGS,
            textContext.getString(R.string.apps) to Settings.ACTION_MANAGE_APPLICATIONS_SETTINGS,
            textContext.getString(R.string.battery_saver) to Settings.ACTION_BATTERY_SAVER_SETTINGS,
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
    val textContext = localizedContext()
    val historyScope = rememberCoroutineScope()
    var importing by remember { mutableStateOf<Uri?>(null) }
    importing?.let { file ->
        AlertDialog(
            onDismissRequest = { importing = null },
            title = { Text(textContext.getString(R.string.replace_configuration), fontSize = 19.sp) },
            text = { Text(textContext.getString(R.string.home_dock_pages_and_appearance_will_use)) },
            confirmButton = { TextButton({ importing = null; onImportConfig(file) }) { Text(textContext.getString(R.string.replace)) } },
            dismissButton = { TextButton({ importing = null }) { Text(textContext.getString(R.string.cancel)) } },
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
        // Un menu corto e una pagina per argomento: nessuno deve scorrere trenta voci per trovarne una.
        var section by rememberSaveable { mutableStateOf<SettingsSection?>(null) }
        BackHandler(section != null) { section = null }
        AnimatedContent(
            targetState = section,
            transitionSpec = {
                val way = if (targetState != null) 1 else -1
                (slideInHorizontally(tween(220)) { way * it / 5 } + fadeIn(tween(220))) togetherWith fadeOut(tween(90))
            },
            label = "settingsSection",
        ) { open ->
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (open != null) IconButton({ section = null }, Modifier.offset(x = (-12).dp).testTag("settings_back")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, textContext.getString(R.string.settings_back), tint = MaterialTheme.colorScheme.onSurface)
                }
                Text(
                    text = textContext.getString(open?.title ?: R.string.settings_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.semantics { heading() },
                )
            }
            when (open) {
                null -> {
                    // Cio che manca perche Isola funzioni bene sta in cima, e sparisce una volta fatto.
                    if (!state.isDefaultLauncher) {
                        ActionSettingCard(
                            title = stringResource(R.string.default_launcher_title),
                            description = stringResource(R.string.default_launcher_desc),
                            buttonLabel = stringResource(R.string.default_launcher_action),
                            icon = Icons.Rounded.Home,
                            onClick = onRequestDefaultLauncher,
                        )
                    }
                    if (!state.notifAccessGranted) {
                        ActionSettingCard(
                            title = stringResource(R.string.permission_notif_title),
                            description = stringResource(R.string.permission_notif_desc),
                            buttonLabel = stringResource(R.string.permission_notif_action),
                            icon = Icons.Rounded.NotificationsActive,
                            onClick = onOpenNotifAccess,
                        )
                    }
                    SettingsCard {
                        SettingsSection.entries.forEach { item ->
                            SectionRow(
                                textContext.getString(item.title), item.about.joinToString(", ") { textContext.getString(it) }, item.icon,
                            ) { section = item }
                        }
                    }
                }
                SettingsSection.LOOK -> {
                    // Wallpapers
                    Text(textContext.getString(R.string.home_wallpaper), style = MaterialTheme.typography.titleSmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        WallpaperThumb(
                            label = textContext.getString(R.string.aurora),
                            resId = R.drawable.img_wallpaper_aurora,
                            selected = state.prefs.wallpaperPreset == WallpaperPreset.AURORA,
                            onClick = { onSelectWallpaper(WallpaperPreset.AURORA, "") },
                            modifier = Modifier.weight(1f),
                        )
                        WallpaperThumb(
                            label = textContext.getString(R.string.sunset),
                            resId = R.drawable.img_wallpaper_dusk,
                            selected = state.prefs.wallpaperPreset == WallpaperPreset.DUSK,
                            onClick = { onSelectWallpaper(WallpaperPreset.DUSK, "") },
                            modifier = Modifier.weight(1f),
                        )
                        WallpaperThumb(
                            label = textContext.getString(R.string.emerald),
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
                                Icon(Icons.Rounded.PhotoLibrary, textContext.getString(R.string.gallery), tint = MaterialTheme.colorScheme.primary)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(textContext.getString(R.string.photos), fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface)
                            }
                        }
                    }
                    SettingsCard {
                        SettingSwitchRow(textContext.getString(R.string.colors_from_wallpaper), state.prefs.wallpaperAccent, onSetWallpaperAccent)
                        SettingSwitchRow(textContext.getString(R.string.dim_wallpaper_at_night), state.prefs.nightDim, onSetNightDim)
                    }
                    // Live Icon Shape Preview + Slider + Presets
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        val shapeLabel = when {
                            state.prefs.iconCornerPercent <= 16 -> textContext.getString(R.string.square)
                            state.prefs.iconCornerPercent <= 34 -> textContext.getString(R.string.rounded)
                            else -> textContext.getString(R.string.round)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(textContext.getString(R.string.icon_shape), style = MaterialTheme.typography.titleSmall)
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
                            modifier = Modifier.semantics { contentDescription = textContext.getString(R.string.icon_shape) },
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
                                        text = textContext.getString(label),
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
                    SettingsCard {
                        SettingSwitchRow(textContext.getString(R.string.app_name_labels), state.prefs.showLabels, onSetShowLabels)
                    }
                }
                SettingsSection.HOME -> {
                    // Grid Columns
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(textContext.getString(R.string.home_icon_columns), style = MaterialTheme.typography.titleSmall)
                            Text(textContext.getString(R.string.compact_4_columns_or_wide_5_columns), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(4, 5).forEach { cols ->
                                Surface(
                                    onClick = { onSetGridColumns(cols) },
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (state.prefs.gridColumns == cols) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                ) {
                                    Text(
                                        text = textContext.resources.getQuantityString(R.plurals.columns, cols, cols),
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
                            Text(textContext.getString(R.string.curved_screen_margins), style = MaterialTheme.typography.titleSmall)
                            Text(textContext.getString(R.string.protects_icons_and_gestures_at_the_edges), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(14 to R.string.basic, 20 to R.string.edge, 26 to R.string.wide).forEach { (dpVal, label) ->
                                Surface(
                                    onClick = { onSetEdgeMargin(dpVal) },
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (state.prefs.edgeSafeMarginDp == dpVal) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                ) {
                                    Text(
                                        text = textContext.getString(label),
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
                            Text(textContext.getString(R.string.dock_height), style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = textContext.getString(R.string.dimension_dp, state.prefs.dockHeightDp),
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
                            modifier = Modifier.testTag("settings_dock_height_slider").semantics { contentDescription = textContext.getString(R.string.dock_height) },
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(textContext.getString(R.string.vertical_dock_position), style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = textContext.getString(R.string.dimension_dp, state.prefs.dockBottomOffsetDp),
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
                            modifier = Modifier.testTag("settings_dock_offset_slider").semantics { contentDescription = textContext.getString(R.string.vertical_dock_position) },
                        )
                    }
                    SettingsCard {
                        SettingSwitchRow(textContext.getString(R.string.most_used_apps_on_home), state.prefs.homeAuto, onSetHomeAuto)
                        SettingSwitchRow(textContext.getString(R.string.open_keyboard_with_app_list), state.prefs.instantSearch, onSetInstantSearch)
                    }
                    // Senza il permesso le app piu usate non si possono sapere: si chiede qui, dove serve.
                    if (state.prefs.homeAuto || state.usageAccessGranted) ActionSettingCard(
                        title = textContext.getString(R.string.most_used_apps),
                        description = if (state.usageAccessGranted) textContext.getString(R.string.usage_access_enabled) else textContext.getString(R.string.allow_usage_access),
                        buttonLabel = if (state.usageAccessGranted) textContext.getString(R.string.manage) else textContext.getString(R.string.permission_notif_action),
                        icon = Icons.Rounded.Android,
                        onClick = onOpenUsageAccess,
                    )
                    ActionSettingCard(
                        title = textContext.getString(R.string.weather),
                        description = state.prefs.weatherCity?.name ?: textContext.getString(R.string.choose_your_city),
                        buttonLabel = textContext.getString(R.string.change),
                        icon = Icons.Rounded.LocationOn,
                        onClick = onChooseCity,
                    )
                }
                SettingsSection.PAGES -> {
                    Text(textContext.getString(R.string.pages_left_to_right), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                    val order = state.prefs.orderedPages()
                    for (id in order) key(id) {
                        val theme = ThematicPage.entries.firstOrNull { it.name == id }
                        val own = state.prefs.customPages.firstOrNull { it.id == id }
                        val title = theme?.let { textContext.getString(it.labelRes) } ?: own?.title ?: if (id == HOME_PAGE) textContext.getString(R.string.page_home) else textContext.getString(R.string.edit_mode_add_widget)
                        Row(Modifier.fillMaxWidth().heightIn(min = 52.dp), verticalAlignment = Alignment.CenterVertically) {
                            IconButton({ onMovePage(id, -1) }, enabled = id != order.first()) { Icon(Icons.Rounded.KeyboardArrowUp, textContext.getString(R.string.move_earlier_2, title)) }
                            IconButton({ onMovePage(id, 1) }, enabled = id != order.last()) { Icon(Icons.Rounded.KeyboardArrowDown, textContext.getString(R.string.move_later_2, title)) }
                            Column(Modifier.weight(1f).padding(horizontal = 8.dp)) {
                                Text(title, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
                                if (theme != null) Text(textContext.getString(theme.subtitleRes), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            if (theme != null) Switch(
                                checked = theme in state.prefs.enabledThematicPages, onCheckedChange = { onToggleThematicPage(theme, it) },
                                modifier = Modifier.semantics { contentDescription = title },
                            )
                            if (own != null) TextButton({ onEditPage(own) }) { Text(textContext.getString(R.string.edit_2)) }
                        }
                    }
                    if (state.prefs.customPages.size < MAX_CUSTOM_PAGES) Button(onCreatePage, Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text(textContext.getString(R.string.create_a_page)) }
                }
                SettingsSection.ISLAND -> {
                    if (state.prefs.islandLively) EyesPreview()
                    SettingsCard {
                        SettingSwitchRow(textContext.getString(R.string.lively_island_moon_charging_eyes), state.prefs.islandLively, onSetIslandLively)
                        SettingSwitchRow(textContext.getString(R.string.always_show_pill), state.prefs.islandAlwaysVisible, onSetIslandAlways)
                        SettingSwitchRow(textContext.getString(R.string.expand_new_notifications), state.prefs.islandAutoExpand, onSetIslandAutoExpand)
                        SettingSwitchRow(textContext.getString(R.string.haptic_feedback), state.prefs.islandHaptics, onSetIslandHaptics)
                    }
                    ActionSettingCard(
                        title = textContext.getString(R.string.position_and_size),
                        description = if (state.prefs.islandTune == IslandTune()) textContext.getString(R.string.automatic_around_the_camera) else textContext.getString(R.string.adjusted_manually),
                        buttonLabel = textContext.getString(R.string.adjust),
                        icon = Icons.Rounded.Tune,
                        onClick = onTuneIsland,
                    )
                    SettingsCard {
                        SettingSwitchRow(textContext.getString(R.string.hide_codes_and_amounts), state.prefs.islandMask, onSetIslandMask)
                        SettingSwitchRow(textContext.getString(R.string.water_and_posture_reminders), state.prefs.islandCare, onSetIslandCare)
                        SettingSwitchRow(textContext.getString(R.string.system_status_bar), state.prefs.systemStatusBar, onSetSystemStatusBar)
                    }
                    Text(textContext.getString(R.string.with_the_system_status_bar_on_the),
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                SettingsSection.CARE -> {
                    ActionSettingCard(
                        title = stringResource(R.string.permission_notif_title),
                        description = if (state.notifAccessGranted) stringResource(R.string.permission_notif_granted) else stringResource(R.string.permission_notif_desc),
                        buttonLabel = if (state.notifAccessGranted) textContext.getString(R.string.manage) else stringResource(R.string.permission_notif_action),
                        icon = Icons.Rounded.NotificationsActive,
                        onClick = onOpenNotifAccess,
                    )
                    ActionSettingCard(
                        title = stringResource(R.string.default_launcher_title),
                        description = if (state.isDefaultLauncher) textContext.getString(R.string.isola_is_your_home_you_can_switch) else stringResource(R.string.default_launcher_desc),
                        buttonLabel = if (state.isDefaultLauncher) textContext.getString(R.string.change) else stringResource(R.string.default_launcher_action),
                        icon = Icons.Rounded.Home,
                        onClick = { if (state.isDefaultLauncher) onChangeLauncher() else onRequestDefaultLauncher() },
                    )
                    ActionSettingCard(
                        title = textContext.getString(R.string.setup_guide),
                        description = textContext.getString(R.string.review_permissions_city_and_island_one_step),
                        buttonLabel = textContext.getString(R.string.island_open),
                        icon = Icons.Rounded.AutoAwesome,
                        onClick = onOpenSetup,
                    )
                    var history by remember { mutableStateOf<List<LayoutSnapshot>?>(null) }
                    ActionSettingCard(
                        title = textContext.getString(R.string.undo_a_change),
                        description = textContext.getString(R.string.restore_home_dock_and_pages_to_an),
                        buttonLabel = if (history == null) textContext.getString(R.string.show_2) else textContext.getString(R.string.close),
                        icon = Icons.Rounded.Restore,
                        onClick = { if (history == null) historyScope.launch { history = loadHistory() } else history = null },
                    )
                    history?.let { list ->
                        val context = LocalContext.current
                        if (list.isEmpty()) Text(textContext.getString(R.string.no_changes_to_undo), color = MaterialTheme.colorScheme.onSurfaceVariant)
                        for (snapshot in list) Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable { onRestoreLayout(snapshot); history = null }
                                .heightIn(min = 48.dp).padding(horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(textContext.getString(R.string.before, snapshot.displayLabel(textContext)), style = MaterialTheme.typography.bodyLarge)
                                Text(android.text.format.DateUtils.formatDateTime(context, snapshot.at,
                                    android.text.format.DateUtils.FORMAT_SHOW_DATE or android.text.format.DateUtils.FORMAT_SHOW_TIME or android.text.format.DateUtils.FORMAT_ABBREV_ALL),
                                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text(textContext.getString(R.string.reset), color = MaterialTheme.colorScheme.primary)
                        }
                    }
                    ActionSettingCard(
                        title = textContext.getString(R.string.save_configuration),
                        description = textContext.getString(R.string.save_home_apps_dock_appearance_city_and),
                        buttonLabel = textContext.getString(R.string.save),
                        icon = Icons.Rounded.Save,
                        onClick = { runCatching { saveConfig.launch(textContext.getString(R.string.isola_configuration_json)) } },
                    )
                    ActionSettingCard(
                        title = textContext.getString(R.string.restore_configuration),
                        description = textContext.getString(R.string.replace_your_current_settings_with_those_from),
                        buttonLabel = textContext.getString(R.string.choose),
                        icon = Icons.Rounded.Restore,
                        onClick = { runCatching { openConfig.launch(arrayOf("application/json", "application/octet-stream", "text/plain")) } },
                    )
                }
            }
        }
        }
    }
}

/** Gli argomenti delle impostazioni, dal piu cercato. */
private enum class SettingsSection(val title: Int, val icon: ImageVector, vararg val about: Int) {
    LOOK(R.string.appearance, Icons.Rounded.Palette, R.string.edit_mode_wallpaper, R.string.icon_shape, R.string.app_name_labels),
    HOME(R.string.page_home, Icons.Rounded.Home, R.string.home_icon_columns, R.string.dock, R.string.weather),
    PAGES(R.string.pages, Icons.Rounded.ViewCarousel, R.string.pages_left_to_right),
    ISLAND(R.string.dynamic_island_2, Icons.Rounded.RemoveRedEye, R.string.position_and_size, R.string.hide_codes_and_amounts),
    CARE(R.string.backup_and_permissions, Icons.Rounded.Restore, R.string.setup_guide, R.string.undo_a_change, R.string.save_configuration),
}

@Composable
private fun SettingsCard(content: @Composable ColumnScope.() -> Unit) = Surface(
    shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth(),
) { Column(Modifier.padding(vertical = 4.dp), content = content) }

@Composable
private fun SectionRow(title: String, about: String, icon: ImageVector, onClick: () -> Unit) = Row(
    Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick).heightIn(min = 72.dp).padding(horizontal = 16.dp, vertical = 10.dp),
    verticalAlignment = Alignment.CenterVertically,
) {
    Box(Modifier.size(40.dp).clip(CircleShape).background(MaterialTheme.colorScheme.secondary.copy(alpha = 0.16f)), contentAlignment = Alignment.Center) {
        Icon(icon, null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(22.dp))
    }
    Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
        Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
        Text(about, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
}

/** Gli occhi in persona, da stuzzicare con un dito. */
@Composable
private fun EyesPreview() {
    var tickle by remember { mutableIntStateOf(0) }
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Box(
            Modifier.size(150.dp, 60.dp).clip(CircleShape).background(Color.Black)
                .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                .clearAndSetSemantics { }.clickable(remember { MutableInteractionSource() }, null) { tickle++ },
        ) { LivingEyes(18.dp, EyeMood.CALM, 1.5f, { Offset.Zero }, tickle) }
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
    // Si tocca tutta la riga, non solo l'interruttore.
    Row(
        modifier = Modifier.fillMaxWidth().toggleable(checked, role = Role.Switch, onValueChange = onCheckedChange)
            .heightIn(min = 56.dp).padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, modifier = Modifier.weight(1f).padding(end = 12.dp), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
        Switch(checked = checked, onCheckedChange = null)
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
            Icon(icon, null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(26.dp))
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
    val textContext = localizedContext()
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
            Text(textContext.getString(R.string.add_widget), style = MaterialTheme.typography.headlineMedium)
            if (onOpenAppWidgets != null) Button(onClick = onOpenAppWidgets, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
                Text(textContext.getString(R.string.widgets_from_installed_apps))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                WidgetSize.entries.forEach { size ->
                    Surface(
                        onClick = { selectedSize = size },
                        shape = RoundedCornerShape(14.dp),
                        color = if (selectedSize == size) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                    ) {
                        Text(
                            text = textContext.getString(size.labelRes),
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
                                Text(textContext.getString(kind.titleRes), style = MaterialTheme.typography.titleSmall)
                                Text(textContext.getString(kind.descriptionRes), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Icon(Icons.Rounded.Add, textContext.getString(R.string.add), tint = MaterialTheme.colorScheme.primary)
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
