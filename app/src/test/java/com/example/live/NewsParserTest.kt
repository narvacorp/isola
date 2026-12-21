package com.example.live

import com.example.launcher.live.parseNews
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class NewsParserTest {
    private fun parse(items: String) =
        parseNews("<rss><channel><title>Google News</title><link>https://news.google.com/</link>$items</channel></rss>".byteInputStream())

    @Test fun leggeTitoloFonteEData() {
        val news = parse(
            "<item><title>Prova &amp; riprova - Testata</title><link>https://news.google.com/a</link>" +
                "<pubDate>Mon, 21 Dec 2026 20:00:00 GMT</pubDate><source url=\"https://x.it\">Testata</source></item>",
        ).single()
        assertEquals("Prova & riprova", news.title)
        assertEquals("Testata", news.source)
        assertEquals(1797883200000L, news.publishedAt)
    }

    @Test fun scartaVociIncompleteOLinkNonSicuri() {
        val news = parse(
            "<item><title>Senza link</title></item><item><title>A</title><link>http://x.it</link></item>" +
                "<item><title>B</title><link>https://x.it</link><pubDate>boh</pubDate></item>",
        )
        assertEquals(listOf("B"), news.map { it.title })
        assertNull(news.single().publishedAt)
    }
}
