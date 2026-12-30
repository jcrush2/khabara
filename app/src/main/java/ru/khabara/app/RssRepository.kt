package ru.khabara.app

import android.util.Xml
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.xmlpull.v1.XmlPullParser
import java.net.HttpURLConnection
import java.net.URL

data class NewsItem(
    val id: String,
    val title: String,
    val description: String,
    val link: String,
    val imageUrl: String?,
    val pubDate: String
)

object RssRepository {
    const val FEED_URL = "https://khabara.ru/rss.xml"

    suspend fun load(): List<NewsItem> = withContext(Dispatchers.IO) {
        val connection = (URL(FEED_URL).openConnection() as HttpURLConnection).apply {
            connectTimeout = 12_000
            readTimeout = 15_000
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", "KhabaraAndroid/0.0.4")
            setRequestProperty("Accept", "application/rss+xml, application/xml, text/xml, */*")
        }
        try {
            connection.inputStream.use { input ->
                val parser = Xml.newPullParser().apply {
                    setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, true)
                    setInput(input, "UTF-8")
                }
                val result = ArrayList<NewsItem>(30)
                var event = parser.eventType
                var inItem = false
                var title = ""
                var description = ""
                var link = ""
                var guid = ""
                var pubDate = ""
                var imageUrl: String? = null

                fun resetItem() {
                    title = ""; description = ""; link = ""; guid = ""; pubDate = ""; imageUrl = null
                }

                while (event != XmlPullParser.END_DOCUMENT) {
                    when (event) {
                        XmlPullParser.START_TAG -> {
                            val tag = parser.name.substringAfter(':').lowercase()
                            if (tag == "item" || tag == "entry") {
                                inItem = true
                                resetItem()
                            } else if (inItem) {
                                when (tag) {
                                    "title" -> title = parser.nextText().trim()
                                    "description", "encoded", "summary", "content" -> {
                                        val enclosureUrl = attribute(parser, "url")
                                        if (imageUrl == null && !enclosureUrl.isNullOrBlank()) imageUrl = enclosureUrl
                                        val value = parser.nextText().trim()
                                        if (description.isBlank()) description = value
                                        if (imageUrl == null) imageUrl = findImage(value)
                                    }
                                    "link" -> {
                                        val href = attribute(parser, "href")
                                        val value = if (!href.isNullOrBlank()) href else parser.nextText().trim()
                                        if (link.isBlank()) link = value
                                    }
                                    "guid", "id" -> guid = parser.nextText().trim()
                                    "pubdate", "published", "updated", "date" -> pubDate = parser.nextText().trim()
                                    "enclosure", "thumbnail" -> {
                                        val url = attribute(parser, "url") ?: attribute(parser, "href")
                                        if (imageUrl == null && !url.isNullOrBlank()) imageUrl = url
                                    }
                                }
                            }
                        }
                        XmlPullParser.END_TAG -> {
                            val tag = parser.name.substringAfter(':').lowercase()
                            if ((tag == "item" || tag == "entry") && inItem) {
                                val stableId = guid.ifBlank { link }.ifBlank { "$title|$pubDate" }
                                if (result.size < 50 && title.isNotBlank() && link.startsWith("http")) {
                                    result += NewsItem(
                                        stableId, title.unescapeHtml().stripHtml(),
                                        description.unescapeHtml().stripHtml(), link,
                                        imageUrl?.let(::absoluteUrl), pubDate
                                    )
                                }
                                inItem = false
                            }
                        }
                    }
                    event = parser.next()
                }
                result
            }
        } finally {
            connection.disconnect()
        }
    }

    private fun attribute(parser: XmlPullParser, name: String): String? {
        for (index in 0 until parser.attributeCount) {
            if (parser.getAttributeName(index).substringAfter(':').equals(name, ignoreCase = true)) {
                return parser.getAttributeValue(index)
            }
        }
        return null
    }

    private fun absoluteUrl(value: String): String = when {
        value.startsWith("//") -> "https:$value"
        value.startsWith("/") -> "https://khabara.ru$value"
        else -> value
    }

    private fun findImage(html: String): String? {
        val match = Regex(
            """<img[^>]+src=["']([^"']+)["']""", RegexOption.IGNORE_CASE
        ).find(html)
        return match?.groupValues?.getOrNull(1)
    }

    private fun String.stripHtml() =
        replace(Regex("<[^>]*>"), " ").replace(Regex("\\s+"), " ").trim()

    private fun String.unescapeHtml() = this
        .replace("&amp;", "&", true)
        .replace("&quot;", "\"", true)
        .replace("&#39;", "'", true)
        .replace("&apos;", "'", true)
        .replace("&lt;", "<", true)
        .replace("&gt;", ">", true)
}
