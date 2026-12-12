package com.tostes.royal

import android.util.Xml
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.xmlpull.v1.XmlPullParser
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Locale

data class NewsItem(val title: String, val link: String, val published: Long, val category: String?, val image: String?)

/** Manchetes da CNN Brasil, pelo feed público do site. */
object NewsSource {
    const val SITE = "https://www.cnnbrasil.com.br/"
    private const val FEED = "https://www.cnnbrasil.com.br/feed/"

    private var cache: List<NewsItem> = emptyList()
    private var cacheTime = 0L

    suspend fun latest(force: Boolean = false): List<NewsItem> {
        if (!force && cache.isNotEmpty() && System.currentTimeMillis() - cacheTime < 15 * 60_000L) return cache
        val fresh = fetch()
        if (fresh.isNotEmpty()) {
            cache = fresh
            cacheTime = System.currentTimeMillis()
        }
        return cache
    }

    private fun open(address: String, hops: Int = 0): HttpURLConnection {
        val conn = URL(address).openConnection() as HttpURLConnection
        conn.connectTimeout = 9000
        conn.readTimeout = 9000
        conn.instanceFollowRedirects = true
        conn.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 13) Royal Launcher")
        conn.setRequestProperty("Accept", "application/rss+xml, application/xml, text/xml")
        val code = conn.responseCode
        if (code in 300..399 && hops < 4) {
            val next = conn.getHeaderField("Location")
            conn.disconnect()
            if (next != null) return open(URL(URL(address), next).toString(), hops + 1)
        }
        return conn
    }

    private suspend fun fetch(): List<NewsItem> = withContext(Dispatchers.IO) {
        try {
            val conn = open(FEED)
            val items = conn.inputStream.use { parse(it) }
            conn.disconnect()
            items.sortedByDescending { it.published }.take(30)
        } catch (e: Exception) {
            emptyList()
        }
    }

    private fun parse(input: java.io.InputStream): List<NewsItem> {
        val parser = Xml.newPullParser()
        parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
        parser.setInput(input, null)
        val out = mutableListOf<NewsItem>()
        val date = SimpleDateFormat("EEE, dd MMM yyyy HH:mm:ss Z", Locale.ENGLISH)
        var inItem = false
        var title = ""
        var link = ""
        var pub = 0L
        var category: String? = null
        var image: String? = null
        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> when (parser.name) {
                    "item" -> {
                        inItem = true
                        title = ""; link = ""; pub = 0L; category = null; image = null
                    }
                    "title" -> if (inItem) title = parser.nextText().trim()
                    "link" -> if (inItem) link = parser.nextText().trim()
                    "pubDate" -> if (inItem) pub = try { date.parse(parser.nextText().trim())?.time ?: 0L } catch (e: Exception) { 0L }
                    "category" -> if (inItem && category == null) category = parser.nextText().trim()
                    "media:content", "media:thumbnail", "enclosure" ->
                        if (inItem && image == null) image = parser.getAttributeValue(null, "url")
                }
                XmlPullParser.END_TAG -> if (parser.name == "item") {
                    inItem = false
                    if (title.isNotBlank() && link.isNotBlank()) {
                        out += NewsItem(android.text.Html.fromHtml(title, 0).toString(), link, pub, category, image)
                    }
                }
            }
            event = parser.next()
        }
        return out
    }

    fun ago(t: Long): String {
        if (t <= 0) return ""
        val m = (System.currentTimeMillis() - t) / 60_000L
        return when {
            m < 1 -> "agora"
            m < 60 -> "há $m min"
            m < 24 * 60 -> "há ${m / 60} h"
            else -> "há ${m / (24 * 60)} d"
        }
    }
}
