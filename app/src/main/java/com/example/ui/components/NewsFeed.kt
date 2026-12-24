package com.example.ui.components

import com.example.R
import com.example.localizedContext

import androidx.compose.ui.platform.LocalContext
import androidx.compose.material3.IconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.Icons
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.border
import java.util.Date
import android.text.format.DateFormat
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.launcher.live.NewsEdition
import com.example.launcher.live.NewsItem
import com.example.launcher.live.NewsState
import com.example.launcher.live.NewsTopic
import com.example.ui.theme.IsolaTheme

/** Notizie di Google News in un solo pannello. Si aggiorna solo quando la si guarda; da mettere dentro un contenitore scorrevole. */
@Composable
fun NewsFeed(
    news: NewsState,
    onSelectTopic: (NewsTopic) -> Unit,
    onRefresh: () -> Unit,
    onOpen: (NewsItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    val textContext = localizedContext()
    val glass = IsolaTheme.glass
    val context = LocalContext.current
    val shape = RoundedCornerShape(26.dp)
    val nation = remember(textContext) { NewsEdition.of(textContext).countryName(textContext.resources.configuration.locales[0]) }
    LaunchedEffect(Unit) { onSelectTopic(news.topic) }
    Column(modifier.fillMaxWidth().clip(shape).background(glass.fillStrong).border(1.dp, glass.border, shape).padding(vertical = 8.dp)) {
        Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(textContext.getString(R.string.google_news), color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                Text(
                    when {
                        news.loading -> textContext.getString(R.string.updating)
                        news.failed -> textContext.getString(R.string.unavailable_try_again)
                        else -> news.updatedAt?.let { textContext.getString(R.string.updated_at_2, DateFormat.getTimeFormat(context).format(Date(it))) }.orEmpty()
                    },
                    color = glass.subContent, fontSize = 12.sp,
                )
            }
            IconButton(onClick = onRefresh, enabled = !news.loading) {
                if (news.loading) CircularProgressIndicator(Modifier.size(20.dp), color = glass.accentCyan, strokeWidth = 2.dp)
                else Icon(Icons.Rounded.Refresh, textContext.getString(R.string.refresh_news), tint = glass.accentCyan)
            }
        }
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp), Arrangement.spacedBy(4.dp)) {
            for (topic in NewsTopic.entries) {
                val active = topic == news.topic
                Box(
                    Modifier.heightIn(min = 48.dp).clip(CircleShape)
                        .clickable(role = Role.Tab) { onSelectTopic(topic) }.semantics { selected = active },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        if (topic == NewsTopic.NATION) nation else textContext.getString(topic.labelRes), fontSize = 13.sp, fontWeight = FontWeight.Medium,
                        color = if (active) Color(0xFF0B1020) else Color.White.copy(alpha = 0.85f),
                        modifier = Modifier.clip(CircleShape).background(if (active) glass.accentCyan else Color.Transparent)
                            .padding(horizontal = 12.dp, vertical = 7.dp),
                    )
                }
            }
        }
        news.items.forEachIndexed { index, item ->
            if (index > 0) Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp).height(1.dp).background(Color.White.copy(alpha = 0.09f)))
            NewsRow(item) { onOpen(item) }
        }
    }
}

@Composable
private fun NewsRow(item: NewsItem, onClick: () -> Unit) {
    val glass = IsolaTheme.glass
    val context = localizedContext()
    val age = item.publishedAt?.let { ageLabel(context, System.currentTimeMillis() - it) }
    Column(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 11.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Text(
            item.title, color = Color.White, fontSize = 15.sp, lineHeight = 20.sp,
            fontWeight = FontWeight.Medium, maxLines = 3, overflow = TextOverflow.Ellipsis,
        )
        Text(
            when {
                age == null -> item.source
                item.source.isBlank() -> age
                else -> context.getString(R.string.widget_label_and_size, item.source, age)
            },
            color = glass.accentCyan, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
        )
    }
}

internal fun ageLabel(context: android.content.Context, elapsedMs: Long): String {
    val minutes = (elapsedMs / 60_000).coerceAtLeast(0)
    return when {
        minutes < 1 -> context.getString(R.string.now)
        minutes < 60 -> context.getString(R.string.min_ago, minutes)
        minutes < 24 * 60 -> context.getString(R.string.hr_ago, minutes / 60)
        minutes < 48 * 60 -> context.getString(R.string.yesterday)
        else -> context.resources.getQuantityString(R.plurals.days_ago, (minutes / (24 * 60)).coerceAtMost(Int.MAX_VALUE.toLong()).toInt(), minutes / (24 * 60))
    }
}
