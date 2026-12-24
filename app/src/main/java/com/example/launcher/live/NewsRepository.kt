package com.example.launcher.live

import com.example.R

import android.content.Context
import android.util.Xml
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Locale
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.xmlpull.v1.XmlPullParser

enum class NewsTopic(@androidx.annotation.StringRes val labelRes: Int, internal val path: String) {
    TOP(R.string.top_stories, ""),
    NATION(R.string.italy, "/headlines/section/topic/NATION"),
    WORLD(R.string.world, "/headlines/section/topic/WORLD"),
    TECHNOLOGY(R.string.technology, "/headlines/section/topic/TECHNOLOGY"),
    BUSINESS(R.string.business, "/headlines/section/topic/BUSINESS"),
    SCIENCE(R.string.science, "/headlines/section/topic/SCIENCE"),
    SPORTS(R.string.sports, "/headlines/section/topic/SPORTS"),
    HEALTH(R.string.health, "/headlines/section/topic/HEALTH"),
    ENTERTAINMENT(R.string.entertainment, "/headlines/section/topic/ENTERTAINMENT"),
}

data class NewsItem(val title: String, val source: String, val link: String, val publishedAt: Long?)

data class NewsState(
    val topic: NewsTopic = NewsTopic.TOP,
    val items: List<NewsItem> = emptyList(),
    val loading: Boolean = false,
    val failed: Boolean = false,
    val updatedAt: Long? = null,
)

/** Feed pubblico di Google News, per uso personale come da sua licenza. Nessun account e nessun dato inviato. */
class NewsRepository(context: Context) {
    private val folder = File(context.applicationContext.cacheDir, "news")

    suspend fun cached(topic: NewsTopic): List<NewsItem> = withContext(Dispatchers.IO) {
        runCatching { file(topic).inputStream().use(::parseNews) }.getOrDefault(emptyList())
    }

    fun updatedAt(topic: NewsTopic): Long? = file(topic).lastModified().takeIf { it > 0 }

    fun isStale(topic: NewsTopic, now: Long = System.currentTimeMillis()): Boolean =
        now - file(topic).lastModified() !in 0 until 30 * 60_000L

    suspend fun fetch(topic: NewsTopic): Result<List<NewsItem>> = withContext(Dispatchers.IO) {
        try {
            val bytes = get("https://news.google.com/rss${topic.path}?hl=it&gl=IT&ceid=IT:it")
            val items = parseNews(bytes.inputStream())
            if (items.isEmpty()) throw IOException("Nessuna notizia ricevuta")
            folder.mkdirs()
            file(topic).writeBytes(bytes)
            Result.success(items)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun file(topic: NewsTopic) = File(folder, "${topic.ordinal}.xml")

    private fun get(address: String): ByteArray {
        var url = URL(address)
        repeat(4) {
            if (url.protocol != "https" || url.host != "news.google.com") throw IOException("Indirizzo inatteso")
            val connection = url.openConnection() as HttpURLConnection
            try {
                connection.connectTimeout = 8_000
                connection.readTimeout = 8_000
                connection.instanceFollowRedirects = false
                connection.setRequestProperty("User-Agent", "Isola")
                when (val status = connection.responseCode) {
                    in 200..299 -> return connection.inputStream.use { it.readBytes() }
                    in 300..399 -> url = URL(url, connection.getHeaderField("Location") ?: throw IOException("Risposta incompleta"))
                    else -> throw IOException("Notizie non disponibili (HTTP $status)")
                }
            } finally {
                connection.disconnect()
            }
        }
        throw IOException("Troppi reindirizzamenti")
    }
}

internal fun parseNews(stream: InputStream): List<NewsItem> {
    val parser = Xml.newPullParser().apply {
        setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
        setInput(stream, null)
    }
    val dates = SimpleDateFormat("EEE, dd MMM yyyy HH:mm:ss zzz", Locale.US)
    val items = mutableListOf<NewsItem>()
    var fields: MutableMap<String, String>? = null
    while (parser.next() != XmlPullParser.END_DOCUMENT) {
        when (parser.eventType) {
            XmlPullParser.START_TAG -> when (parser.name) {
                "item" -> fields = mutableMapOf()
                "title", "link", "pubDate", "source" -> fields?.let { it[parser.name] = parser.nextText().trim() }
            }
            XmlPullParser.END_TAG -> if (parser.name == "item") {
                val f = fields.orEmpty()
                fields = null
                val source = f["source"].orEmpty()
                val title = f["title"].orEmpty().removeSuffix(" - $source")
                val link = f["link"].orEmpty()
                if (title.isNotBlank() && link.startsWith("https://")) {
                    items += NewsItem(title, source, link, f["pubDate"]?.let { runCatching { dates.parse(it)?.time }.getOrNull() })
                }
            }
        }
    }
    return items.distinctBy { it.link }
}
