package com.example.data.remote

import android.util.Xml
import com.example.domain.NewsArticleRecord
import okhttp3.OkHttpClient
import okhttp3.Request
import org.xmlpull.v1.XmlPullParser
import java.io.StringReader
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

object NewsRssParser {

    private val rfc822Patterns = listOf(
        "EEE, dd MMM yyyy HH:mm:ss zzz",
        "EEE, dd MMM yyyy HH:mm:ss Z"
    )

    data class NewsTopicQuery(
        val query: String,
        val topicLabel: String,
        val linkedTicker: String? = null,
        val linkedWalletAddress: String? = null
    )

    fun fetchTopic(
        client: OkHttpClient,
        topic: NewsTopicQuery,
        maxItems: Int = 8
    ): List<NewsArticleRecord> {
        return try {
            val encoded = URLEncoder.encode(topic.query, "UTF-8")
            val url = "https://news.google.com/rss/search?q=$encoded&hl=en-US&gl=US&ceid=US:en"
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", "Mozilla/5.0 (Android; TheGriftWatch/1.0)")
                .header("Accept", "application/rss+xml,application/xml,text/xml")
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return emptyList()
                val xml = resp.body?.string().orEmpty()
                if (xml.isBlank()) return emptyList()
                parseRssXml(xml, topic, maxItems)
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun parseRssXml(
        xml: String,
        topic: NewsTopicQuery,
        maxItems: Int
    ): List<NewsArticleRecord> {
        val articles = mutableListOf<NewsArticleRecord>()
        return try {
            val parser = Xml.newPullParser()
            parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
            parser.setInput(StringReader(xml))

            var inItem = false
            var tagName = ""
            var rawTitle = ""
            var rawLink = ""
            var rawPubDate = ""
            var rawSource = ""
            val textBuf = StringBuilder()

            var eventType = parser.eventType
            while (eventType != XmlPullParser.END_DOCUMENT && articles.size < maxItems) {
                when (eventType) {
                    XmlPullParser.START_TAG -> {
                        val name = parser.name?.lowercase(Locale.US).orEmpty()
                        tagName = name
                        textBuf.setLength(0)
                        if (name == "item") {
                            inItem = true
                            rawTitle = ""
                            rawLink = ""
                            rawPubDate = ""
                            rawSource = ""
                        }
                    }

                    XmlPullParser.TEXT -> {
                        if (inItem) textBuf.append(parser.text.orEmpty())
                    }

                    XmlPullParser.END_TAG -> {
                        val name = parser.name?.lowercase(Locale.US).orEmpty()
                        if (inItem) {
                            val text = textBuf.toString().trim()
                            when (name) {
                                "title" -> rawTitle = text
                                "link" -> rawLink = text
                                "pubdate" -> rawPubDate = text
                                "source" -> rawSource = text
                                "item" -> {
                                    inItem = false
                                    if (rawTitle.isNotBlank() && rawLink.startsWith("http")) {
                                        val cleanSource = rawSource.ifBlank {
                                            rawTitle.substringAfterLast(" - ", "News Source").trim()
                                        }
                                        val cleanTitle = if (rawSource.isNotBlank() && rawTitle.endsWith(" - $rawSource")) {
                                            rawTitle.removeSuffix(" - $rawSource").trim()
                                        } else {
                                            rawTitle.substringBeforeLast(" - ").ifBlank { rawTitle }.trim()
                                        }
                                        val pubMs = parseRfc822(rawPubDate)
                                        val pubLabel = formatShortDate(pubMs)
                                        articles += NewsArticleRecord(
                                            id = "${topic.topicLabel}_${cleanTitle.hashCode()}",
                                            title = cleanTitle,
                                            sourceName = cleanSource,
                                            publishedAtMs = pubMs,
                                            publishedLabel = pubLabel,
                                            articleUrl = rawLink,
                                            topicLabel = topic.topicLabel,
                                            linkedTicker = topic.linkedTicker,
                                            linkedWalletAddress = topic.linkedWalletAddress
                                        )
                                    }
                                }
                            }
                        }
                        if (tagName == name) tagName = ""
                        textBuf.setLength(0)
                    }
                }
                eventType = parser.next()
            }
            articles
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun parseRfc822(raw: String): Long {
        if (raw.isBlank()) return 0L
        for (pattern in rfc822Patterns) {
            try {
                val sdf = SimpleDateFormat(pattern, Locale.US)
                sdf.timeZone = TimeZone.getTimeZone("GMT")
                val parsed = sdf.parse(raw.trim())
                if (parsed != null) return parsed.time
            } catch (_: Exception) {
                // try next pattern
            }
        }
        return 0L
    }

    private fun formatShortDate(timestampMs: Long): String {
        if (timestampMs <= 0L) return "Undated"
        return try {
            val sdf = SimpleDateFormat("MMM d, yyyy", Locale.US)
            sdf.format(timestampMs)
        } catch (_: Exception) {
            "Undated"
        }
    }
}
