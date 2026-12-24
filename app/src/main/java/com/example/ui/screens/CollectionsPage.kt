package com.example.ui.screens

import com.example.R
import com.example.localizedContext

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.launcher.AppCategory
import com.example.launcher.AppEntry
import com.example.ui.theme.IsolaTheme

private const val RECENT = 5

/** Tutte le app raccolte per tema; in ogni riquadro prima quelle che si usano di piu. */
@Composable
fun CollectionsPage(
    apps: List<AppEntry>,
    usageRanking: List<String>,
    iconCornerPercent: Int,
    edgeSafeMarginDp: Int,
    onLaunchApp: (AppEntry, android.graphics.Rect?) -> Unit,
    onOpenAppMenu: (AppEntry) -> Unit,
    onOpenCategory: (AppCategory) -> Unit,
) {
    val textContext = localizedContext()
    val groups = remember(apps, usageRanking) {
        val rank = usageRanking.withIndex().associate { it.value to it.index }
        apps.groupBy { it.category }.toSortedMap()
            .map { (category, list) -> category to list.sortedBy { rank[it.uniqueKey] ?: Int.MAX_VALUE } }
    }
    val recent = remember(apps) {
        val since = System.currentTimeMillis() - 30L * 24 * 60 * 60 * 1000
        apps.filter { it.installedAt > since }.distinctBy { it.packageName }.sortedByDescending { it.installedAt }.take(RECENT)
    }
    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = edgeSafeMarginDp.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Text(textContext.getString(R.string.collections), color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.SemiBold)
        }
        if (recent.isNotEmpty()) item(span = { GridItemSpan(maxLineSpan) }) {
            val glass = IsolaTheme.glass
            val shape = RoundedCornerShape(26.dp)
            Column(Modifier.clip(shape).background(glass.fillStrong).border(1.dp, glass.border, shape).padding(14.dp)) {
                Text(textContext.getString(R.string.recently_added), color = glass.content, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                Row(Modifier.padding(top = 10.dp), Arrangement.spacedBy(12.dp)) {
                    for (index in 0 until RECENT) {
                        val app = recent.getOrNull(index)
                        val cell = Modifier.weight(1f).aspectRatio(1f)
                        if (app == null) Spacer(cell) else AppCell(app, iconCornerPercent, cell, onLaunchApp, onOpenAppMenu)
                    }
                }
            }
        }
        items(groups, key = { it.first.name }) { (category, list) ->
            CollectionCard(category, list, iconCornerPercent, onLaunchApp, onOpenAppMenu) { onOpenCategory(category) }
        }
    }
}

@Composable
private fun CollectionCard(
    category: AppCategory,
    apps: List<AppEntry>,
    corner: Int,
    onLaunch: (AppEntry, android.graphics.Rect?) -> Unit,
    onMenu: (AppEntry) -> Unit,
    onOpen: () -> Unit,
) {
    val textContext = localizedContext()
    val glass = IsolaTheme.glass
    val shape = RoundedCornerShape(26.dp)
    // Tre app dirette; il quarto riquadro apre l'intera raccolta, se ce ne sono altre.
    val direct = if (apps.size <= 4) apps else apps.take(3)
    Column(
        Modifier.clip(shape).background(glass.fillStrong).border(1.dp, glass.border, shape)
            .clickable(onClick = onOpen).padding(12.dp),
    ) {
        for (row in 0..1) {
            if (row == 1) Spacer(Modifier.padding(top = 10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                for (column in 0..1) {
                    val index = row * 2 + column
                    val cell = Modifier.weight(1f).aspectRatio(1f)
                    when {
                        index < direct.size -> AppCell(direct[index], corner, cell, onLaunch, onMenu)
                        index == 3 && apps.size > 4 -> MoreCell(apps.drop(3), corner, cell)
                        else -> Spacer(cell)
                    }
                }
            }
        }
        Text(
            textContext.getString(category.labelRes), color = glass.content, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
            maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 10.dp, start = 2.dp),
        )
        Text(textContext.resources.getQuantityString(R.plurals.apps_2, apps.size, apps.size), color = glass.subContent, fontSize = 12.sp, modifier = Modifier.padding(start = 2.dp))
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AppCell(
    app: AppEntry,
    corner: Int,
    modifier: Modifier,
    onLaunch: (AppEntry, android.graphics.Rect?) -> Unit,
    onMenu: (AppEntry) -> Unit,
) = Box(
    modifier.clip(RoundedCornerShape(corner))
        .combinedClickable(onClick = { onLaunch(app, null) }, onLongClick = { onMenu(app) })
        .semantics { contentDescription = app.label },
) {
    app.icon?.let { Image(it, null, Modifier.fillMaxSize()) }
}

@Composable
private fun MoreCell(apps: List<AppEntry>, corner: Int, modifier: Modifier) = Column(
    modifier.clip(RoundedCornerShape(corner)).background(Color.White.copy(alpha = 0.08f)).padding(7.dp),
    verticalArrangement = Arrangement.spacedBy(5.dp),
) {
    for (pair in apps.take(4).chunked(2)) {
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(5.dp), Alignment.CenterVertically) {
            for (app in pair) Box(Modifier.weight(1f).aspectRatio(1f).clip(RoundedCornerShape(corner))) {
                app.icon?.let { Image(it, null, Modifier.fillMaxSize()) }
            }
            if (pair.size == 1) Spacer(Modifier.weight(1f))
        }
    }
}
