package com.example.ui.screens

import android.graphics.Rect
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.CenterFocusWeak
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Newspaper
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.launcher.AppEntry
import com.example.launcher.badgeKey
import com.example.launcher.apps.AppCatalog
import com.example.launcher.apps.byUsage
import com.example.launcher.LauncherUiState
import com.example.ui.components.AppIconTile
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.IsolaTheme

private val GoogleBlue = Color(0xFF4285F4)
private val GoogleRed = Color(0xFFEA4335)
private val GoogleYellow = Color(0xFFFBBC05)
private val GoogleGreen = Color(0xFF34A853)

private data class GoogleShortcut(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val accent: Color,
    val packageName: String?,
    val fallbackUrl: String,
)

/**
 * Pixel / Motorola-style Google section on the leftmost Home pager screen.
 * Connects directly to Google Search, Voice Search, Lens, Discover, installed Google apps,
 * and core Google web services via real Android intents.
 */
@Composable
fun GoogleFeedPage(
    state: LauncherUiState,
    badges: Map<String, Int>,
    onLaunchApp: (AppEntry, Rect?) -> Unit,
    onOpenAppMenu: (AppEntry) -> Unit,
    onSearch: (String) -> Unit,
    onVoiceSearch: () -> Unit,
    onOpenLens: () -> Unit,
    onOpenDiscover: () -> Unit,
    onOpenService: (packageName: String?, fallbackUrl: String, label: String) -> Unit,
    newsContent: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    val glass = IsolaTheme.glass
    var query by remember { mutableStateOf("") }

    val installedGoogleApps = remember(state.apps, state.usageRanking) {
        state.apps.filter { AppCatalog.isGoogle(it.packageName) }.byUsage(state.usageRanking).take(24)
    }

    val shortcuts = remember {
        listOf(
            GoogleShortcut(
                title = "Notizie",
                subtitle = "Google News",
                icon = Icons.Rounded.Newspaper,
                accent = GoogleBlue,
                packageName = "com.google.android.apps.magazines",
                fallbackUrl = "https://news.google.com/?hl=it&gl=IT",
            ),
            GoogleShortcut(
                title = "Meteo",
                subtitle = "Previsioni live",
                icon = Icons.Rounded.WbSunny,
                accent = GoogleYellow,
                packageName = null,
                fallbackUrl = "https://www.google.com/search?q=meteo",
            ),
            GoogleShortcut(
                title = "Maps",
                subtitle = "Traffico e percorsi",
                icon = Icons.Rounded.Map,
                accent = GoogleGreen,
                packageName = "com.google.android.apps.maps",
                fallbackUrl = "https://maps.google.com",
            ),
            GoogleShortcut(
                title = "Traduttore",
                subtitle = "Testo e voce",
                icon = Icons.Rounded.Translate,
                accent = GoogleBlue,
                packageName = "com.google.android.apps.translate",
                fallbackUrl = "https://translate.google.com",
            ),
            GoogleShortcut(
                title = "YouTube",
                subtitle = "Video e musica",
                icon = Icons.Rounded.PlayCircle,
                accent = GoogleRed,
                packageName = "com.google.android.youtube",
                fallbackUrl = "https://m.youtube.com",
            ),
            GoogleShortcut(
                title = "Foto",
                subtitle = "Libreria cloud",
                icon = Icons.Rounded.PhotoLibrary,
                accent = GoogleGreen,
                packageName = "com.google.android.apps.photos",
                fallbackUrl = "https://photos.google.com",
            ),
        )
    }

    val dynamicBottomPad = 18.dp

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = state.prefs.edgeSafeMarginDp.dp)
            .padding(top = 10.dp, bottom = dynamicBottomPad),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        // Minimal Google brand header with direct Discover button
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.sweepGradient(
                                listOf(GoogleBlue, GoogleGreen, GoogleYellow, GoogleRed, GoogleBlue)
                            )
                        )
                        .padding(2.5.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF0E1320)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "G",
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = DisplayFontFamily,
                    )
                }
                Column {
                    Text(
                        text = "Google",
                        color = Color.White,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = DisplayFontFamily,
                    )
                    Text(
                        text = "Ricerca e notizie",
                        color = Color.White.copy(alpha = 0.65f),
                        fontSize = 12.sp,
                    )
                }
            }
            Surface(
                onClick = onOpenDiscover,
                shape = RoundedCornerShape(18.dp),
                color = glass.fillStrong,
                modifier = Modifier.heightIn(min = 48.dp).testTag("google_open_discover_button"),
            ) {
                Row(
                    modifier = Modifier.heightIn(min = 48.dp).padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Text(
                        text = "Discover",
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                        contentDescription = "Apri Google Discover",
                        tint = GoogleBlue,
                        modifier = Modifier.size(15.dp),
                    )
                }
            }
        }

        // Pixel / Motorola-style Google Search pill with Voice & Lens
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .clip(RoundedCornerShape(28.dp))
                .background(Color(0xCC111827))
                .border(0.6.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(28.dp))
                .padding(start = 16.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = { onSearch(query) }) {
                Icon(Icons.Rounded.Search, "Cerca su Google", tint = GoogleBlue, modifier = Modifier.size(22.dp))
            }
            Spacer(modifier = Modifier.width(10.dp))
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                if (query.isEmpty()) {
                    Text(
                        text = "Cerca su Google…",
                        color = Color.White.copy(alpha = 0.56f),
                        fontSize = 15.sp,
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    textStyle = TextStyle(color = Color.White, fontSize = 15.sp),
                    cursorBrush = SolidColor(GoogleBlue),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(
                        onSearch = {
                            onSearch(query)
                            query = ""
                        }
                    ),
                    decorationBox = { inner ->
                        Box(Modifier.fillMaxWidth().heightIn(min = 48.dp), contentAlignment = Alignment.CenterStart) { inner() }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .semantics { contentDescription = "Cerca su Google" }
                        .testTag("google_search_input"),
                )
            }
            if (query.isNotEmpty()) {
                IconButton(onClick = { query = "" }) {
                    Icon(
                        imageVector = Icons.Rounded.Clear,
                        contentDescription = "Cancella testo",
                        tint = Color.White.copy(alpha = 0.7f),
                        modifier = Modifier.size(19.dp),
                    )
                }
            } else {
                IconButton(
                    onClick = onVoiceSearch,
                    modifier = Modifier.testTag("google_voice_search_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Mic,
                        contentDescription = "Ricerca vocale Google",
                        tint = GoogleRed,
                        modifier = Modifier.size(21.dp),
                    )
                }
                IconButton(
                    onClick = onOpenLens,
                    modifier = Modifier.testTag("google_lens_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CenterFocusWeak,
                        contentDescription = "Apri Google Lens",
                        tint = GoogleYellow,
                        modifier = Modifier.size(21.dp),
                    )
                }
            }
        }

        // Installed Google Apps strip
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = "App Google sul dispositivo",
                color = Color.White.copy(alpha = 0.85f),
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
            )
            if (installedGoogleApps.isNotEmpty()) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(end = 8.dp),
                ) {
                    items(installedGoogleApps, key = { it.uniqueKey }) { app ->
                        AppIconTile(
                            app = app,
                            iconSize = 54.dp,
                            iconCornerPercent = state.prefs.iconCornerPercent,
                            showLabel = true,
                            isEditMode = false,
                            badgeCount = badges[badgeKey(app.packageName, app.userSerial)] ?: 0,
                            onClick = { bounds -> onLaunchApp(app, bounds) },
                            onLongClick = { onOpenAppMenu(app) },
                            modifier = Modifier.width(68.dp),
                        )
                    }
                }
            } else {
                Surface(
                    onClick = onOpenDiscover,
                    shape = RoundedCornerShape(20.dp),
                    color = glass.fill,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = GoogleBlue,
                            modifier = Modifier.size(22.dp),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Usa Google dal browser",
                                color = Color.White,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = "Nessuna app Google nativa rilevata qui",
                                color = Color.White.copy(alpha = 0.65f),
                                fontSize = 12.sp,
                            )
                        }
                    }
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Notizie da Google News",
                color = Color.White.copy(alpha = 0.85f),
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
            )
            newsContent()
        }

        // Google Services & Discover shortcuts grid
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = "Esplora Google",
                color = Color.White.copy(alpha = 0.85f),
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
            )
            shortcuts.chunked(2).forEach { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    pair.forEach { item ->
                        Surface(
                            onClick = { onOpenService(item.packageName, item.fallbackUrl, item.title) },
                            shape = RoundedCornerShape(22.dp),
                            color = glass.fillStrong,
                            modifier = Modifier
                                .weight(1f)
                                .border(0.5.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(22.dp))
                                .testTag("google_shortcut_${item.title.lowercase()}"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(item.accent.copy(alpha = 0.2f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = item.icon,
                                        contentDescription = item.title,
                                        tint = item.accent,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.title,
                                        color = Color.White,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = item.subtitle,
                                        color = Color.White.copy(alpha = 0.65f),
                                        fontSize = 11.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
