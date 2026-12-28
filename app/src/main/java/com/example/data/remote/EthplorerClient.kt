package com.example.data.remote

import com.example.domain.Formatters
import com.example.domain.RiskLevel
import com.example.domain.TokenHolding
import com.example.domain.TrackedTransaction
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.math.BigDecimal
import java.math.RoundingMode

data class EthWalletSnapshot(
    val ethBalance: Double,
    val ethPriceUsd: Double,
    val topTokens: List<TokenHolding>,
    val tokenUsdTotal: Double,
    val transactions: List<TrackedTransaction>,
    val isContract: Boolean
)

/**
 * Keyless fallback Ethereum Mainnet indexer & price client using:
 * - Ethplorer public API (freekey) for address info, token balances, native txs & ERC-20 transfers
 * - DefiLlama coins API for live ETH/USD spot price when Blockscout omits exchange_rate
 */
object EthplorerClient {

    private const val ETHPLORER_BASE = "https://api.ethplorer.io"
    private const val DEFILLAMA_ETH_PRICE_URL =
        "https://coins.llama.fi/prices/current/coingecko:ethereum"

    fun fetchEthPriceUsd(client: OkHttpClient): Double {
        return try {
            val req = Request.Builder()
                .url(DEFILLAMA_ETH_PRICE_URL)
                .header("Accept", "application/json")
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return 0.0
                val body = resp.body?.string().orEmpty()
                if (body.isBlank()) return 0.0
                val root = JSONObject(body)
                root.optJSONObject("coins")
                    ?.optJSONObject("coingecko:ethereum")
                    ?.optDouble("price", 0.0)
                    ?.takeIf { it.isFinite() && it > 0.0 }
                    ?: 0.0
            }
        } catch (_: Exception) {
            0.0
        }
    }

    fun fetchWalletSnapshot(
        client: OkHttpClient,
        address: String,
        walletLabel: String
    ): EthWalletSnapshot {
        val canonical = address.trim().lowercase()
        val infoJson = getJsonObject(client, "$ETHPLORER_BASE/getAddressInfo/$canonical?apiKey=freekey")
            ?: throw IllegalStateException("Ethplorer address lookup unavailable")

        val ethObj = infoJson.optJSONObject("ETH")
        val ethBalance = ethObj?.optDouble("balance", 0.0)?.takeIf { it.isFinite() } ?: 0.0
        val ethPriceFromInfo = ethObj?.optJSONObject("price")?.optDouble("rate", 0.0)
            ?.takeIf { it.isFinite() && it > 0.0 } ?: 0.0
        val ethPrice = if (ethPriceFromInfo > 0.0) ethPriceFromInfo else fetchEthPriceUsd(client)
        val isContract = infoJson.has("contractInfo") && !infoJson.isNull("contractInfo")

        val tokens = parseTokens(infoJson.optJSONArray("tokens"))
        val tokenUsdTotal = tokens.sumOf { it.usdValue }

        val rawTxs = mutableListOf<TrackedTransaction>()
        rawTxs += fetchNativeTransactions(client, canonical, walletLabel, ethPrice)
        rawTxs += fetchTokenTransfers(client, canonical, walletLabel)

        return EthWalletSnapshot(
            ethBalance = ethBalance,
            ethPriceUsd = ethPrice,
            topTokens = tokens.take(8),
            tokenUsdTotal = tokenUsdTotal,
            transactions = rawTxs,
            isContract = isContract
        )
    }

    private fun parseTokens(tokensArr: JSONArray?): List<TokenHolding> {
        if (tokensArr == null) return emptyList()
        val parsed = mutableListOf<TokenHolding>()
        for (i in 0 until tokensArr.length()) {
            val obj = tokensArr.optJSONObject(i) ?: continue
            val tokenInfo = obj.optJSONObject("tokenInfo") ?: continue
            val decimals = tokenInfo.optString("decimals", "18").toIntOrNull() ?: 18
            val rawBalance = obj.optString("rawBalance").takeIf { it.isNotBlank() }
            val qty = if (rawBalance != null) {
                parseUnits(rawBalance, decimals)
            } else {
                val numericBal = obj.optDouble("balance", 0.0)
                if (numericBal.isFinite() && numericBal > 0.0) {
                    parseUnits(BigDecimal.valueOf(numericBal).toPlainString(), decimals)
                } else {
                    0.0
                }
            }
            if (qty <= 0.0) continue

            val symbol = tokenInfo.optString("symbol").takeIf { it.isNotBlank() } ?: "TOKEN"
            val name = tokenInfo.optString("name").takeIf { it.isNotBlank() } ?: symbol
            // Ethplorer returns "price": false when unpriced, so optJSONObject safely ignores it
            val price = tokenInfo.optJSONObject("price")?.optDouble("rate", 0.0)
                ?.takeIf { it.isFinite() && it > 0.0 }
                ?: if (symbol.uppercase() in STABLECOINS) 1.0 else 0.0
            val usd = qty * price

            parsed += TokenHolding(
                symbol = symbol,
                name = name,
                balanceFormatted = Formatters.formatCryptoAmount(qty, symbol),
                usdValue = usd,
                contractAddress = tokenInfo.optString("address")
            )
        }
        return parsed.sortedByDescending { it.usdValue }
    }

    private fun fetchNativeTransactions(
        client: OkHttpClient,
        address: String,
        walletLabel: String,
        fallbackEthPrice: Double
    ): List<TrackedTransaction> {
        val arr = getJsonArray(
            client,
            "$ETHPLORER_BASE/getAddressTransactions/$address?apiKey=freekey&limit=30"
        ) ?: return emptyList()

        val list = mutableListOf<TrackedTransaction>()
        for (i in 0 until arr.length()) {
            val dto = arr.optJSONObject(i) ?: continue
            val hash = dto.optString("hash").takeIf { it.isNotBlank() } ?: continue
            val fromAddr = dto.optString("from")
            val toAddr = dto.optString("to")
            val valueEth = dto.optDouble("value", 0.0).takeIf { it.isFinite() } ?: 0.0
            val usdDirect = dto.optDouble("usdValue", 0.0).takeIf { it.isFinite() && it > 0.0 }
            val usdPrice = dto.optDouble("usdPrice", 0.0).takeIf { it.isFinite() && it > 0.0 }
                ?: fallbackEthPrice
            val usd = usdDirect ?: (valueEth * usdPrice)
            val isOut = fromAddr.equals(address, ignoreCase = true)
            val isIn = toAddr.equals(address, ignoreCase = true)
            val direction = when {
                isOut && isIn -> "CONTRACT"
                isOut -> "OUT"
                isIn -> "IN"
                else -> "CONTRACT"
            }
            val timestampSec = dto.optLong("timestamp", 0L)
            val success = dto.optBoolean("success", true)

            list += TrackedTransaction(
                txHash = hash,
                walletAddress = address,
                walletLabel = walletLabel,
                direction = direction,
                assetSymbol = "ETH",
                amountFormatted = if (valueEth > 0.0) Formatters.formatCryptoAmount(valueEth, "ETH") else "Contract Call",
                usdValue = usd,
                fromAddress = fromAddr,
                fromLabel = null,
                toAddress = toAddr,
                toLabel = null,
                methodName = null,
                isContractInteraction = valueEth <= 0.0,
                isToVerifiedContract = true,
                isTokenTransfer = false,
                gasFeeEth = 0.0,
                gasPriceGwei = 0.0,
                blockNumber = 0L,
                timestampMs = if (timestampSec > 0L) timestampSec * 1000L else 0L,
                status = if (success) "ok" else "error",
                riskScore = 0,
                riskLevel = RiskLevel.LOW,
                riskReasons = emptyList()
            )
        }
        return list
    }

    private fun fetchTokenTransfers(
        client: OkHttpClient,
        address: String,
        walletLabel: String
    ): List<TrackedTransaction> {
        val obj = getJsonObject(
            client,
            "$ETHPLORER_BASE/getAddressHistory/$address?apiKey=freekey&limit=30"
        ) ?: return emptyList()
        val ops = obj.optJSONArray("operations") ?: return emptyList()

        val list = mutableListOf<TrackedTransaction>()
        for (i in 0 until ops.length()) {
            val op = ops.optJSONObject(i) ?: continue
            val baseHash = op.optString("transactionHash").takeIf { it.isNotBlank() } ?: continue
            val tokenInfo = op.optJSONObject("tokenInfo")
            val decimals = tokenInfo?.optString("decimals", "18")?.toIntOrNull() ?: 18
            val amount = parseUnits(op.optString("value"), decimals)
            val symbol = tokenInfo?.optString("symbol")?.takeIf { it.isNotBlank() } ?: "ERC20"
            val price = tokenInfo?.optJSONObject("price")?.optDouble("rate", 0.0)
                ?.takeIf { it.isFinite() && it > 0.0 }
                ?: if (symbol.uppercase() in STABLECOINS) 1.0 else 0.0
            val usd = amount * price
            val fromAddr = op.optString("from")
            val toAddr = op.optString("to")
            val isOut = fromAddr.equals(address, ignoreCase = true)
            val direction = if (isOut) "OUT" else "IN"
            val timestampSec = op.optLong("timestamp", 0L)
            val opType = op.optString("type").takeIf { it.isNotBlank() }

            list += TrackedTransaction(
                txHash = "${baseHash}_${symbol}_${if (isOut) "o" else "i"}",
                walletAddress = address,
                walletLabel = walletLabel,
                direction = direction,
                assetSymbol = symbol,
                amountFormatted = Formatters.formatCryptoAmount(amount, symbol),
                usdValue = usd,
                fromAddress = fromAddr,
                fromLabel = null,
                toAddress = toAddr,
                toLabel = null,
                methodName = opType,
                isContractInteraction = false,
                isToVerifiedContract = true,
                isTokenTransfer = true,
                gasFeeEth = 0.0,
                gasPriceGwei = 0.0,
                blockNumber = 0L,
                timestampMs = if (timestampSec > 0L) timestampSec * 1000L else 0L,
                status = "ok",
                riskScore = 0,
                riskLevel = RiskLevel.LOW,
                riskReasons = emptyList()
            )
        }
        return list
    }

    private fun getJsonObject(client: OkHttpClient, url: String): JSONObject? {
        return try {
            val req = Request.Builder()
                .url(url)
                .header("Accept", "application/json")
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return null
                val body = resp.body?.string().orEmpty()
                if (body.isBlank()) return null
                val json = JSONObject(body)
                if (json.has("error")) null else json
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun getJsonArray(client: OkHttpClient, url: String): JSONArray? {
        return try {
            val req = Request.Builder()
                .url(url)
                .header("Accept", "application/json")
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return null
                val body = resp.body?.string().orEmpty()
                if (body.isBlank() || !body.trimStart().startsWith("[")) return null
                JSONArray(body)
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun parseUnits(raw: String?, decimals: Int): Double {
        if (raw.isNullOrBlank()) return 0.0
        return try {
            val bd = BigDecimal(raw.trim())
            val safeDecimals = decimals.coerceIn(0, 36)
            bd.movePointLeft(safeDecimals).setScale(8, RoundingMode.HALF_UP).toDouble()
        } catch (_: Exception) {
            0.0
        }
    }

    private val STABLECOINS = setOf("USDC", "USDT", "DAI", "USD1", "USDS")
}
