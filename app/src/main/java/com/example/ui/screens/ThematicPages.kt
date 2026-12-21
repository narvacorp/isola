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
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Newspaper
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.ShowChart
import androidx.compose.material.icons.rounded.TravelExplore
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import com.example.launcher.AppCategory
import com.example.launcher.AppEntry
import com.example.launcher.badgeKey
import com.example.launcher.apps.byUsage
import com.example.launcher.LauncherUiState
import com.example.ui.components.AppIconTile
import com.example.ui.theme.AuroraCyan
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.DuskCoral
import com.example.ui.theme.EmeraldMint
import com.example.ui.theme.IrisViolet
import com.example.ui.theme.IsolaTheme
import com.example.ui.theme.SolarAmber

private data class ThematicShortcut(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val accent: Color,
    val packageName: String?,
    val fallbackUrl: String,
)

private data class AiProviderOption(
    val label: String,
    val baseUrl: String,
    val queryParam: String,
)

/**
 * Thematic Page: Tool AI
 * Groups installed AI apps alongside quick-launch shortcuts to leading AI assistants and tools.
 */
@Composable
fun AiToolsPage(
    state: LauncherUiState,
    badges: Map<String, Int>,
    onLaunchApp: (AppEntry, Rect?) -> Unit,
    onOpenAppMenu: (AppEntry) -> Unit,
    onOpenService: (packageName: String?, fallbackUrl: String, label: String) -> Unit,
    onOpenAiPrompt: (providerBaseUrl: String, queryParam: String, prompt: String, label: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val glass = IsolaTheme.glass
    var prompt by remember { mutableStateOf("") }
    var selectedProvider by remember { mutableIntStateOf(0) }

    val providers = remember {
        listOf(
            AiProviderOption("Perplexity", "https://www.perplexity.ai/search", "q"),
            AiProviderOption("ChatGPT", "https://chatgpt.com/", "q"),
            AiProviderOption("Gemini", "https://gemini.google.com/app", "q"),
            AiProviderOption("Claude", "https://claude.ai/new", "q"),
        )
    }

    val installedAiApps = remember(state.apps, state.usageRanking) {
        state.apps.filter { it.category == AppCategory.AI }.byUsage(state.usageRanking)
    }

    val shortcuts = remember {
        listOf(
            ThematicShortcut("Gemini", "Assistente Google", Icons.Rounded.AutoAwesome, AuroraCyan, "com.google.android.apps.bard", "https://gemini.google.com"),
            ThematicShortcut("ChatGPT", "OpenAI", Icons.Rounded.Forum, EmeraldMint, "com.openai.chatgpt", "https://chatgpt.com"),
            ThematicShortcut("Claude", "Anthropic", Icons.Rounded.Psychology, DuskCoral, "com.anthropic.claude", "https://claude.ai"),
            ThematicShortcut("Perplexity", "Ricerca AI", Icons.Rounded.TravelExplore, IrisViolet, "ai.perplexity.app.android", "https://www.perplexity.ai"),
            ThematicShortcut("NotebookLM", "Studio e note", Icons.Rounded.AutoStories, SolarAmber, null, "https://notebooklm.google.com"),
            ThematicShortcut("Canva AI", "Immagini e design", Icons.Rounded.Brush, Color(0xFF42A5F5), "com.canva.editor", "https://www.canva.com"),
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
        ThematicHeader(
            title = "Tool AI",
            subtitle = "Assistenti e strumenti intelligenti",
            icon = Icons.Rounded.AutoAwesome,
            accent = IrisViolet,
        )

        // Quick AI prompt launcher bar
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            val active = providers[selectedProvider]
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .background(Color(0xCC111827))
                    .border(0.6.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(28.dp))
                    .padding(start = 16.dp, end = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.AutoAwesome, null, tint = IrisViolet, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(10.dp))
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                    if (prompt.isEmpty()) {
                        Text(
                            text = "Chiedi a ${active.label}…",
                            color = Color.White.copy(alpha = 0.56f),
                            fontSize = 15.sp,
                        )
                    }
                    BasicTextField(
                        value = prompt,
                        onValueChange = { prompt = it },
                        singleLine = true,
                        textStyle = TextStyle(color = Color.White, fontSize = 15.sp),
                        cursorBrush = SolidColor(IrisViolet),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(
                            onSearch = {
                                onOpenAiPrompt(active.baseUrl, active.queryParam, prompt, active.label)
                                prompt = ""
                            }
                        ),
                        decorationBox = { inner ->
                            Box(Modifier.fillMaxWidth().heightIn(min = 48.dp), contentAlignment = Alignment.CenterStart) { inner() }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .semantics { contentDescription = "Scrivi una richiesta AI" }
                            .testTag("ai_prompt_input"),
                    )
                }
                if (prompt.isNotEmpty()) {
                    IconButton(onClick = { prompt = "" }) {
                        Icon(Icons.Rounded.Clear, "Cancella", tint = Color.White.copy(alpha = 0.7f), modifier = Modifier.size(18.dp))
                    }
                }
                IconButton(
                    onClick = {
                        onOpenAiPrompt(active.baseUrl, active.queryParam, prompt, active.label)
                        prompt = ""
                    },
                    modifier = Modifier.testTag("ai_prompt_send"),
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, "Apri ${active.label}", tint = AuroraCyan, modifier = Modifier.size(20.dp))
                }
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(providers.size) { index ->
                    val option = providers[index]
                    val selected = index == selectedProvider
                    Surface(
                        onClick = { selectedProvider = index },
                        shape = RoundedCornerShape(16.dp),
                        color = if (selected) IrisViolet.copy(alpha = 0.34f) else glass.fill,
                        modifier = Modifier.heightIn(min = 48.dp).border(
                            width = 0.6.dp,
                            color = if (selected) IrisViolet.copy(alpha = 0.7f) else Color.White.copy(alpha = 0.1f),
                            shape = RoundedCornerShape(16.dp),
                        ),
                    ) {
                        Box(Modifier.heightIn(min = 48.dp), contentAlignment = Alignment.Center) {
                            Text(
                                text = option.label,
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                            )
                        }
                    }
                }
            }
        }

        if (installedAiApps.isNotEmpty()) {
            InstalledAppsStrip(
                title = "App AI sul dispositivo",
                apps = installedAiApps,
                badges = badges,
                iconCornerPercent = state.prefs.iconCornerPercent,
                onLaunchApp = onLaunchApp,
                onOpenAppMenu = onOpenAppMenu,
            )
        }

        ShortcutsGrid(
            title = "Strumenti rapidi",
            shortcuts = shortcuts,
            onOpenService = onOpenService,
        )
    }
}

/**
 * Thematic Page: Notizie
 * Groups installed news/reading apps alongside Italian and tech press quick links plus Google News search.
 */
@Composable
fun NewsHubPage(
    state: LauncherUiState,
    badges: Map<String, Int>,
    onLaunchApp: (AppEntry, Rect?) -> Unit,
    onOpenAppMenu: (AppEntry) -> Unit,
    onSearchNews: (String) -> Unit,
    onOpenService: (packageName: String?, fallbackUrl: String, label: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var query by remember { mutableStateOf("") }

    val installedNewsApps = remember(state.apps, state.usageRanking) {
        state.apps.filter { it.category == AppCategory.NEWS }.byUsage(state.usageRanking)
    }

    val shortcuts = remember {
        listOf(
            ThematicShortcut("Google News", "Tutte le fonti", Icons.Rounded.Newspaper, AuroraCyan, "com.google.android.apps.magazines", "https://news.google.com/?hl=it&gl=IT"),
            ThematicShortcut("ANSA", "Ultime notizie", Icons.Rounded.Public, EmeraldMint, null, "https://www.ansa.it"),
            ThematicShortcut("Corriere", "Cronaca Italia", Icons.Rounded.AutoStories, Color(0xFF90CAF9), null, "https://www.corriere.it"),
            ThematicShortcut("Repubblica", "Attualità", Icons.Rounded.Newspaper, DuskCoral, null, "https://www.repubblica.it"),
            ThematicShortcut("Sole 24 Ore", "Finanza e mercati", Icons.Rounded.ShowChart, SolarAmber, null, "https://www.ilsole24ore.com"),
            ThematicShortcut("The Verge", "Tech globale", Icons.Rounded.TravelExplore, IrisViolet, null, "https://www.theverge.com"),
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
        ThematicHeader(
            title = "Notizie",
            subtitle = "Attualità, economia e tecnologia",
            icon = Icons.Rounded.Newspaper,
            accent = DuskCoral,
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .clip(RoundedCornerShape(28.dp))
                .background(Color(0xCC111827))
                .border(0.6.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(28.dp))
                .padding(start = 16.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Rounded.Search, null, tint = DuskCoral, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(10.dp))
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                if (query.isEmpty()) {
                    Text(
                        text = "Cerca su Google News…",
                        color = Color.White.copy(alpha = 0.56f),
                        fontSize = 15.sp,
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    textStyle = TextStyle(color = Color.White, fontSize = 15.sp),
                    cursorBrush = SolidColor(DuskCoral),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(
                        onSearch = {
                            onSearchNews(query)
                            query = ""
                        }
                    ),
                    decorationBox = { inner ->
                        Box(Modifier.fillMaxWidth().heightIn(min = 48.dp), contentAlignment = Alignment.CenterStart) { inner() }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .semantics { contentDescription = "Cerca notizie" }
                        .testTag("news_search_input"),
                )
            }
            if (query.isNotEmpty()) {
                IconButton(onClick = { query = "" }) {
                    Icon(Icons.Rounded.Clear, "Cancella", tint = Color.White.copy(alpha = 0.7f), modifier = Modifier.size(18.dp))
                }
            }
            IconButton(
                onClick = {
                    onSearchNews(query)
                    query = ""
                },
                modifier = Modifier.testTag("news_search_send"),
            ) {
                Icon(Icons.AutoMirrored.Rounded.ArrowForward, "Cerca notizie", tint = AuroraCyan, modifier = Modifier.size(20.dp))
            }
        }

        if (installedNewsApps.isNotEmpty()) {
            InstalledAppsStrip(
                title = "App lettura sul dispositivo",
                apps = installedNewsApps,
                badges = badges,
                iconCornerPercent = state.prefs.iconCornerPercent,
                onLaunchApp = onLaunchApp,
                onOpenAppMenu = onOpenAppMenu,
            )
        }

        ShortcutsGrid(
            title = "Testate rapide",
            shortcuts = shortcuts,
            onOpenService = onOpenService,
        )
    }
}

/**
 * Optional Thematic Page: Media & Relax
 * Toggleable from Settings for users who want a dedicated entertainment & photo hub.
 */
@Composable
fun MediaHubPage(
    state: LauncherUiState,
    badges: Map<String, Int>,
    onLaunchApp: (AppEntry, Rect?) -> Unit,
    onOpenAppMenu: (AppEntry) -> Unit,
    onOpenService: (packageName: String?, fallbackUrl: String, label: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val installedMediaApps = remember(state.apps, state.usageRanking) {
        state.apps.filter { it.category == AppCategory.MEDIA }.byUsage(state.usageRanking)
    }

    val shortcuts = remember {
        listOf(
            ThematicShortcut("YouTube", "Video e live", Icons.Rounded.PlayCircle, Color(0xFFFF5252), "com.google.android.youtube", "https://m.youtube.com"),
            ThematicShortcut("Spotify", "Musica e podcast", Icons.Rounded.Headphones, EmeraldMint, "com.spotify.music", "https://open.spotify.com"),
            ThematicShortcut("Netflix", "Film e serie", Icons.Rounded.Movie, Color(0xFFE53935), "com.netflix.mediaclient", "https://www.netflix.com"),
            ThematicShortcut("Prime Video", "Streaming", Icons.Rounded.LiveTv, AuroraCyan, "com.amazon.avod.thirdpartyclient", "https://www.primevideo.com"),
            ThematicShortcut("YT Music", "Playlist", Icons.Rounded.MusicNote, DuskCoral, "com.google.android.apps.youtube.music", "https://music.youtube.com"),
            ThematicShortcut("Foto", "Ricordi e album", Icons.Rounded.PhotoLibrary, SolarAmber, "com.google.android.apps.photos", "https://photos.google.com"),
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
        ThematicHeader(
            title = "Media & Relax",
            subtitle = "Musica, streaming e galleria",
            icon = Icons.Rounded.PlayCircle,
            accent = EmeraldMint,
        )

        if (installedMediaApps.isNotEmpty()) {
            InstalledAppsStrip(
                title = "Le tue app media",
                apps = installedMediaApps,
                badges = badges,
                iconCornerPercent = state.prefs.iconCornerPercent,
                onLaunchApp = onLaunchApp,
                onOpenAppMenu = onOpenAppMenu,
            )
        }

        ShortcutsGrid(
            title = "Piattaforme rapide",
            shortcuts = shortcuts,
            onOpenService = onOpenService,
        )
    }
}

@Composable
private fun ThematicHeader(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(accent.copy(alpha = 0.2f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, null, tint = accent, modifier = Modifier.size(21.dp))
        }
        Column {
            Text(
                text = title,
                color = Color.White,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = DisplayFontFamily,
            )
            Text(
                text = subtitle,
                color = Color.White.copy(alpha = 0.65f),
                fontSize = 12.sp,
            )
        }
    }
}

@Composable
private fun InstalledAppsStrip(
    title: String,
    apps: List<AppEntry>,
    badges: Map<String, Int>,
    iconCornerPercent: Int,
    onLaunchApp: (AppEntry, Rect?) -> Unit,
    onOpenAppMenu: (AppEntry) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = title,
            color = Color.White.copy(alpha = 0.85f),
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
        )
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(end = 8.dp),
        ) {
            items(apps, key = { it.uniqueKey }) { app ->
                AppIconTile(
                    app = app,
                    iconSize = 54.dp,
                    iconCornerPercent = iconCornerPercent,
                    showLabel = true,
                    isEditMode = false,
                    badgeCount = badges[badgeKey(app.packageName, app.userSerial)] ?: 0,
                    onClick = { bounds -> onLaunchApp(app, bounds) },
                    onLongClick = { onOpenAppMenu(app) },
                    modifier = Modifier.width(68.dp),
                )
            }
        }
    }
}

@Composable
private fun ShortcutsGrid(
    title: String,
    shortcuts: List<ThematicShortcut>,
    onOpenService: (packageName: String?, fallbackUrl: String, label: String) -> Unit,
) {
    val glass = IsolaTheme.glass
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = title,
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
                            .testTag("thematic_shortcut_${item.title.lowercase().replace(" ", "_")}"),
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
