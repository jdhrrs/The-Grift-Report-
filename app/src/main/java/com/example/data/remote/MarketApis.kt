package com.example.data.remote

import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Path
import retrofit2.http.Query

interface MarketApi {
    @GET("v8/finance/chart/{symbol}")
    suspend fun getChart(
        @Path("symbol") symbol: String,
        @Query("range") range: String = "1mo",
        @Query("interval") interval: String = "1d",
        @Header("User-Agent") userAgent: String = "Mozilla/5.0 (Android; LedgerWatch/1.0)"
    ): YahooChartResponseDto
}

interface SecEdgarApi {
    @GET("submissions/CIK{cik}.json")
    suspend fun getSubmissions(
        @Path("cik") cik: String,
        @Header("User-Agent") userAgent: String = "LedgerWatchCivicMonitor contact@ledgerwatch-app.org"
    ): SecSubmissionsDto
}
