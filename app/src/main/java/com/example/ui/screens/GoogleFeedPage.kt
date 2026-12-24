package com.example.ui.screens

import com.example.R
import com.example.localizedContext

import com.example.ui.components.ShortcutPreset
import com.example.ui.components.QuickLinksGrid
import com.example.launcher.EditLinks
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.ExperimentalMaterial3Api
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

/**
 * Pixel / Motorola-style Google section on the leftmost Home pager screen.
 * Connects directly to Google Search, Voice Search, Lens, Discover, installed Google apps,
 * and core Google web services via real Android intents.
 */
@OptIn(ExperimentalMaterial3Api::class)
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
    onEditLinks: EditLinks,
    refreshing: Boolean,
    onRefresh: () -> Unit,
    newsContent: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    val textContext = localizedContext()
    val glass = IsolaTheme.glass
    var query by remember { mutableStateOf("") }

    val installedGoogleApps = remember(state.apps, state.usageRanking) {
        state.apps.filter { AppCatalog.isGoogle(it.packageName) }.byUsage(state.usageRanking).take(24)
    }

    val edition = com.example.launcher.live.NewsEdition.of(localizedContext())
    val shortcuts = remember(edition) {
        listOf(
            ShortcutPreset(
                id = "Notizie",
                titleRes = R.string.news,
                subtitleRes = R.string.google_news,
                icon = Icons.Rounded.Newspaper,
                accent = GoogleBlue,
                packageName = "com.google.android.apps.magazines",
                fallbackUrl = edition.homeUrl,
            ),
            ShortcutPreset(
                id = "Meteo",
                titleRes = R.string.weather,
                subtitleRes = R.string.live_forecast,
                icon = Icons.Rounded.WbSunny,
                accent = GoogleYellow,
                packageName = null,
                fallbackUrl = "https://www.google.com/search?q=meteo",
            ),
            ShortcutPreset(
                id = "Maps",
                titleRes = R.string.maps,
                subtitleRes = R.string.traffic_and_directions,
                icon = Icons.Rounded.Map,
                accent = GoogleGreen,
                packageName = "com.google.android.apps.maps",
                fallbackUrl = "https://maps.google.com",
            ),
            ShortcutPreset(
                id = "Traduttore",
                titleRes = R.string.translate,
                subtitleRes = R.string.text_and_voice,
                icon = Icons.Rounded.Translate,
                accent = GoogleBlue,
                packageName = "com.google.android.apps.translate",
                fallbackUrl = "https://translate.google.com",
            ),
            ShortcutPreset(
                id = "YouTube",
                titleRes = R.string.youtube,
                subtitleRes = R.string.video_and_music,
                icon = Icons.Rounded.PlayCircle,
                accent = GoogleRed,
                packageName = "com.google.android.youtube",
                fallbackUrl = "https://m.youtube.com",
            ),
            ShortcutPreset(
                id = "Foto",
                titleRes = R.string.photos,
                subtitleRes = R.string.cloud_library,
                icon = Icons.Rounded.PhotoLibrary,
                accent = GoogleGreen,
                packageName = "com.google.android.apps.photos",
                fallbackUrl = "https://photos.google.com",
            ),
        )
    }

    val dynamicBottomPad = 18.dp

    PullToRefreshBox(isRefreshing = refreshing, onRefresh = onRefresh, modifier = modifier.fillMaxSize()) { Column(
        modifier = Modifier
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
                        text = textContext.getString(R.string.g),
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = DisplayFontFamily,
                    )
                }
                Column {
                    Text(
                        text = textContext.getString(R.string.google),
                        color = Color.White,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = DisplayFontFamily,
                    )
                    Text(
                        text = textContext.getString(R.string.search_and_news),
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
                        text = textContext.getString(R.string.discover),
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                        contentDescription = textContext.getString(R.string.open_google_discover),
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
                Icon(Icons.Rounded.Search, textContext.getString(R.string.search_google), tint = GoogleBlue, modifier = Modifier.size(22.dp))
            }
            Spacer(modifier = Modifier.width(10.dp))
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                if (query.isEmpty()) {
                    Text(
                        text = textContext.getString(R.string.search_google_2),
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
                        .semantics { contentDescription = textContext.getString(R.string.search_google) }
                        .testTag("google_search_input"),
                )
            }
            if (query.isNotEmpty()) {
                IconButton(onClick = { query = "" }) {
                    Icon(
                        imageVector = Icons.Rounded.Clear,
                        contentDescription = textContext.getString(R.string.clear_text),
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
                        contentDescription = textContext.getString(R.string.google_voice_search),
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
                        contentDescription = textContext.getString(R.string.open_google_lens),
                        tint = GoogleYellow,
                        modifier = Modifier.size(21.dp),
                    )
                }
            }
        }

        // Installed Google Apps strip
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = textContext.getString(R.string.google_apps_on_this_device),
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
                                text = textContext.getString(R.string.use_google_in_your_browser),
                                color = Color.White,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = textContext.getString(R.string.no_native_google_apps_found_here),
                                color = Color.White.copy(alpha = 0.65f),
                                fontSize = 12.sp,
                            )
                        }
                    }
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            newsContent()
        }

        // Google Services & Discover shortcuts grid
        QuickLinksGrid(
            title = textContext.getString(R.string.explore_google),
            page = "GOOGLE",
            presets = shortcuts,
            saved = state.prefs.quickLinks["GOOGLE"],
            onEdit = onEditLinks,
            onOpen = onOpenService,
        )
    } }
}
