package com.example.data.remote

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = false)
data class AddressInfoDto(
    @param:Json(name = "hash") val hash: String? = null,
    @param:Json(name = "coin_balance") val coinBalance: String? = null,
    @param:Json(name = "exchange_rate") val exchangeRate: String? = null,
    @param:Json(name = "name") val name: String? = null,
    @param:Json(name = "ens_domain_name") val ensDomainName: String? = null,
    @param:Json(name = "is_contract") val isContract: Boolean? = null,
    @param:Json(name = "is_verified") val isVerified: Boolean? = null
)

@JsonClass(generateAdapter = false)
data class TokenBalanceDto(
    @param:Json(name = "value") val value: String? = null,
    @param:Json(name = "token") val token: TokenMetaDto? = null
)

@JsonClass(generateAdapter = false)
data class TokenMetaDto(
    @param:Json(name = "address") val address: String? = null,
    @param:Json(name = "address_hash") val addressHash: String? = null,
    @param:Json(name = "symbol") val symbol: String? = null,
    @param:Json(name = "name") val name: String? = null,
    @param:Json(name = "decimals") val decimals: String? = null,
    @param:Json(name = "exchange_rate") val exchangeRate: String? = null,
    @param:Json(name = "type") val type: String? = null
)

@JsonClass(generateAdapter = false)
data class TransactionsResponseDto(
    @param:Json(name = "items") val items: List<TransactionDto>? = null
)

@JsonClass(generateAdapter = false)
data class TransactionDto(
    @param:Json(name = "hash") val hash: String? = null,
    @param:Json(name = "block_number") val blockNumber: Long? = null,
    @param:Json(name = "timestamp") val timestamp: String? = null,
    @param:Json(name = "from") val from: AddressRefDto? = null,
    @param:Json(name = "to") val to: AddressRefDto? = null,
    @param:Json(name = "value") val value: String? = null,
    @param:Json(name = "fee") val fee: FeeDto? = null,
    @param:Json(name = "gas_price") val gasPrice: String? = null,
    @param:Json(name = "status") val status: String? = null,
    @param:Json(name = "result") val result: String? = null,
    @param:Json(name = "method") val method: String? = null,
    @param:Json(name = "tx_types") val txTypes: List<String>? = null
)

@JsonClass(generateAdapter = false)
data class AddressRefDto(
    @param:Json(name = "hash") val hash: String? = null,
    @param:Json(name = "name") val name: String? = null,
    @param:Json(name = "ens_domain_name") val ensDomainName: String? = null,
    @param:Json(name = "is_contract") val isContract: Boolean? = null,
    @param:Json(name = "is_verified") val isVerified: Boolean? = null
)

@JsonClass(generateAdapter = false)
data class FeeDto(
    @param:Json(name = "value") val value: String? = null
)

@JsonClass(generateAdapter = false)
data class TokenTransfersResponseDto(
    @param:Json(name = "items") val items: List<TokenTransferDto>? = null
)

@JsonClass(generateAdapter = false)
data class TokenTransferDto(
    @param:Json(name = "transaction_hash") val transactionHash: String? = null,
    @param:Json(name = "tx_hash") val txHash: String? = null,
    @param:Json(name = "block_number") val blockNumber: Long? = null,
    @param:Json(name = "timestamp") val timestamp: String? = null,
    @param:Json(name = "from") val from: AddressRefDto? = null,
    @param:Json(name = "to") val to: AddressRefDto? = null,
    @param:Json(name = "total") val total: TransferTotalDto? = null,
    @param:Json(name = "token") val token: TokenMetaDto? = null,
    @param:Json(name = "method") val method: String? = null,
    @param:Json(name = "type") val type: String? = null
)

@JsonClass(generateAdapter = false)
data class TransferTotalDto(
    @param:Json(name = "decimals") val decimals: String? = null,
    @param:Json(name = "value") val value: String? = null
)
