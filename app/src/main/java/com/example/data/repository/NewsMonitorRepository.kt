package com.example.data.repository

import com.example.data.remote.NewsRssParser
import com.example.domain.NewsArticleRecord
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient

class NewsMonitorRepository(
    private val httpClient: OkHttpClient
) {
    private val _articles = MutableStateFlow<List<NewsArticleRecord>>(emptyList())
    val articles: StateFlow<List<NewsArticleRecord>> = _articles.asStateFlow()

    private val topicQueries = listOf(
        NewsRssParser.NewsTopicQuery(
            query = "\"Trump\" (pardon OR clemency) (crypto OR Binance OR BitMEX OR Ulbricht OR \"World Liberty\")",
            topicLabel = "Pardons & Clemency",
            linkedWalletAddress = "0x5be9a4959308a0d0c7bc0870e319314d8d957dbb"
        ),
        NewsRssParser.NewsTopicQuery(
            query = "\"World Liberty Financial\" OR USD1 crypto",
            topicLabel = "WLFI / Crypto",
            linkedWalletAddress = "0x5be9a4959308a0d0c7bc0870e319314d8d957dbb"
        ),
        NewsRssParser.NewsTopicQuery(
            query = "\"Trump Media\" DJT SEC stock",
            topicLabel = "DJT Equity",
            linkedTicker = "DJT"
        ),
        NewsRssParser.NewsTopicQuery(
            query = "\"American Bitcoin\" ABTC OR \"Dominari Holdings\" DOMH",
            topicLabel = "Family Ventures",
            linkedTicker = "ABTC"
        ),
        NewsRssParser.NewsTopicQuery(
            query = "\"Affinity Partners\" \"Jared Kushner\"",
            topicLabel = "Affinity / Kushner",
            linkedTicker = "QXO"
        )
    )

    suspend fun syncNews(): Int = withContext(Dispatchers.IO) {
        val fetched = mutableListOf<NewsArticleRecord>()
        for (topic in topicQueries) {
            fetched += NewsRssParser.fetchTopic(httpClient, topic, maxItems = 6)
        }
        val deduped = fetched
            .distinctBy { it.title.lowercase() }
            .sortedByDescending { it.publishedAtMs }
        if (deduped.isNotEmpty()) {
            _articles.value = deduped
        }
        deduped.size
    }
}
