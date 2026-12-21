package com.example.ui.components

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
import com.example.launcher.live.NewsItem
import com.example.launcher.live.NewsState
import com.example.launcher.live.NewsTopic
import com.example.ui.theme.IsolaTheme

/** Notizie di Google News. Si aggiorna solo quando la si guarda; da mettere dentro un contenitore scorrevole. */
@Composable
fun NewsFeed(
    news: NewsState,
    onSelectTopic: (NewsTopic) -> Unit,
    onOpen: (NewsItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    val glass = IsolaTheme.glass
    LaunchedEffect(Unit) { onSelectTopic(news.topic) }
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), Arrangement.spacedBy(8.dp)) {
            for (topic in NewsTopic.entries) {
                val active = topic == news.topic
                Box(
                    Modifier.heightIn(min = 48.dp).clip(CircleShape)
                        .clickable(role = Role.Tab) { onSelectTopic(topic) }.semantics { selected = active },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        topic.label, fontSize = 13.sp, fontWeight = FontWeight.Medium,
                        color = if (active) Color(0xFF0B1020) else Color.White.copy(alpha = 0.85f),
                        modifier = Modifier.clip(CircleShape).background(if (active) glass.accentCyan else glass.fillStrong)
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                    )
                }
            }
        }
        if (news.items.isEmpty()) {
            Text(
                when {
                    news.loading -> "Carico le notizie…"
                    news.failed -> "Notizie non raggiungibili. Tocca per riprovare."
                    else -> ""
                },
                color = glass.subContent, fontSize = 14.sp,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    .clickable(enabled = news.failed) { onSelectTopic(news.topic) }.padding(vertical = 14.dp),
            )
        }
        if (news.failed && news.items.isNotEmpty()) Text(
            "Titoli non aggiornati. Tocca per riprovare.", color = glass.subContent, fontSize = 13.sp,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable { onSelectTopic(news.topic) }.padding(vertical = 14.dp),
        )
        news.items.forEachIndexed { index, item -> NewsCard(item, lead = index == 0) { onOpen(item) } }
    }
}

@Composable
private fun NewsCard(item: NewsItem, lead: Boolean, onClick: () -> Unit) {
    val glass = IsolaTheme.glass
    val age = remember(item) { item.publishedAt?.let { ageLabel(System.currentTimeMillis() - it) } }
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(if (lead) 26.dp else 20.dp))
            .background(if (lead) glass.accentCyan.copy(alpha = 0.22f) else glass.fillStrong)
            .clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = if (lead) 18.dp else 13.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            listOfNotNull(item.source.ifBlank { null }, age).joinToString(" · "),
            color = glass.accentCyan, fontSize = 12.sp, fontWeight = FontWeight.Medium,
            maxLines = 1, overflow = TextOverflow.Ellipsis,
        )
        Text(
            item.title, color = Color.White, fontSize = if (lead) 20.sp else 15.sp, lineHeight = if (lead) 26.sp else 20.sp,
            fontWeight = if (lead) FontWeight.SemiBold else FontWeight.Medium, maxLines = 4, overflow = TextOverflow.Ellipsis,
        )
    }
}

internal fun ageLabel(elapsedMs: Long): String {
    val minutes = (elapsedMs / 60_000).coerceAtLeast(0)
    return when {
        minutes < 1 -> "adesso"
        minutes < 60 -> "$minutes min fa"
        minutes < 24 * 60 -> "${minutes / 60} h fa"
        minutes < 48 * 60 -> "ieri"
        else -> "${minutes / (24 * 60)} giorni fa"
    }
}
