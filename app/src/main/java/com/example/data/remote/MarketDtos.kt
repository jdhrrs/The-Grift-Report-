package com.example.data.remote

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = false)
data class YahooChartResponseDto(
    @param:Json(name = "chart") val chart: YahooChartDto? = null
)

@JsonClass(generateAdapter = false)
data class YahooChartDto(
    @param:Json(name = "result") val result: List<YahooChartResultDto>? = null
)

@JsonClass(generateAdapter = false)
data class YahooChartResultDto(
    @param:Json(name = "meta") val meta: YahooChartMetaDto? = null,
    @param:Json(name = "timestamp") val timestamp: List<Long>? = null,
    @param:Json(name = "indicators") val indicators: YahooIndicatorsDto? = null
)

@JsonClass(generateAdapter = false)
data class YahooChartMetaDto(
    @param:Json(name = "symbol") val symbol: String? = null,
    @param:Json(name = "currency") val currency: String? = null,
    @param:Json(name = "regularMarketPrice") val regularMarketPrice: Double? = null,
    @param:Json(name = "chartPreviousClose") val chartPreviousClose: Double? = null,
    @param:Json(name = "previousClose") val previousClose: Double? = null,
    @param:Json(name = "regularMarketDayHigh") val regularMarketDayHigh: Double? = null,
    @param:Json(name = "regularMarketDayLow") val regularMarketDayLow: Double? = null,
    @param:Json(name = "regularMarketVolume") val regularMarketVolume: Long? = null,
    @param:Json(name = "fiftyTwoWeekHigh") val fiftyTwoWeekHigh: Double? = null,
    @param:Json(name = "fiftyTwoWeekLow") val fiftyTwoWeekLow: Double? = null
)

@JsonClass(generateAdapter = false)
data class YahooIndicatorsDto(
    @param:Json(name = "quote") val quote: List<YahooQuoteSeriesDto>? = null
)

@JsonClass(generateAdapter = false)
data class YahooQuoteSeriesDto(
    @param:Json(name = "close") val close: List<Double?>? = null
)

@JsonClass(generateAdapter = false)
data class SecSubmissionsDto(
    @param:Json(name = "cik") val cik: String? = null,
    @param:Json(name = "name") val name: String? = null,
    @param:Json(name = "tickers") val tickers: List<String>? = null,
    @param:Json(name = "filings") val filings: SecFilingsWrapperDto? = null
)

@JsonClass(generateAdapter = false)
data class SecFilingsWrapperDto(
    @param:Json(name = "recent") val recent: SecRecentFilingsDto? = null
)

@JsonClass(generateAdapter = false)
data class SecRecentFilingsDto(
    @param:Json(name = "accessionNumber") val accessionNumber: List<String>? = null,
    @param:Json(name = "filingDate") val filingDate: List<String>? = null,
    @param:Json(name = "reportDate") val reportDate: List<String>? = null,
    @param:Json(name = "form") val form: List<String>? = null,
    @param:Json(name = "primaryDocument") val primaryDocument: List<String>? = null,
    @param:Json(name = "primaryDocDescription") val primaryDocDescription: List<String>? = null
)
