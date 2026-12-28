package com.example.data.remote

import retrofit2.http.GET
import retrofit2.http.Path

interface BlockscoutApi {

    @GET("api/v2/addresses/{address}")
    suspend fun getAddressInfo(@Path("address") address: String): AddressInfoDto

    @GET("api/v2/addresses/{address}/token-balances")
    suspend fun getTokenBalances(@Path("address") address: String): List<TokenBalanceDto>

    @GET("api/v2/addresses/{address}/transactions")
    suspend fun getTransactions(@Path("address") address: String): TransactionsResponseDto

    @GET("api/v2/addresses/{address}/token-transfers")
    suspend fun getTokenTransfers(@Path("address") address: String): TokenTransfersResponseDto
}
