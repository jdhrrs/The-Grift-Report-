package com.example.data.remote

import android.util.Xml
import okhttp3.OkHttpClient
import okhttp3.Request
import org.xmlpull.v1.XmlPullParser
import java.io.StringReader
import java.util.Locale

data class ParsedForm4Trade(
    val ownerName: String,
    val ownerRole: String,
    val securityTitle: String,
    val transactionDate: String,
    val transactionCode: String, // P=Purchase, S=Sale, G=Gift, M=Exercise, etc.
    val shares: Double,
    val pricePerShare: Double,
    val acquiredOrDisposed: String // "A" or "D"
)

/**
 * Lightweight XmlPullParser for official SEC EDGAR Form 4 XML filings.
 * Extracts insider owner name, role, transaction code, share count, and price.
 */
object Form4XmlParser {

    fun fetchAndParse(client: OkHttpClient, url: String): List<ParsedForm4Trade> {
        return try {
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", "LedgerWatchCivicMonitor contact@ledgerwatch-app.org")
                .header("Accept", "application/xml,text/xml")
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return emptyList()
                val xml = resp.body?.string().orEmpty()
                if (xml.isBlank()) return emptyList()
                parseXml(xml)
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun parseXml(xml: String): List<ParsedForm4Trade> {
        val trades = mutableListOf<ParsedForm4Trade>()
        return try {
            val parser = Xml.newPullParser()
            parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
            parser.setInput(StringReader(xml))

            var ownerName = ""
            var isDirector = false
            var isOfficer = false
            var isTenPct = false
            var officerTitle = ""

            var inNonDerivativeTx = false
            var curSecurity = ""
            var curDate = ""
            var curCode = ""
            var curShares = 0.0
            var curPrice = 0.0
            var curAd = ""

            val pathStack = mutableListOf<String>()
            var currentText = StringBuilder()

            var eventType = parser.eventType
            while (eventType != XmlPullParser.END_DOCUMENT) {
                when (eventType) {
                    XmlPullParser.START_TAG -> {
                        val name = parser.name?.lowercase(Locale.US).orEmpty()
                        pathStack.add(name)
                        currentText = StringBuilder()
                        if (name == "nonderivativetransaction") {
                            inNonDerivativeTx = true
                            curSecurity = ""
                            curDate = ""
                            curCode = ""
                            curShares = 0.0
                            curPrice = 0.0
                            curAd = ""
                        }
                    }

                    XmlPullParser.TEXT -> {
                        currentText.append(parser.text.orEmpty())
                    }

                    XmlPullParser.END_TAG -> {
                        val name = parser.name?.lowercase(Locale.US).orEmpty()
                        val text = currentText.toString().trim()
                        val parent = if (pathStack.size >= 2) pathStack[pathStack.size - 2] else ""
                        val grandParent = if (pathStack.size >= 3) pathStack[pathStack.size - 3] else ""

                        when {
                            name == "rptownername" && text.isNotEmpty() -> ownerName = text
                            name == "isdirector" -> isDirector = text == "1" || text.equals("true", true)
                            name == "isofficer" -> isOfficer = text == "1" || text.equals("true", true)
                            name == "istenpercentowner" -> isTenPct = text == "1" || text.equals("true", true)
                            name == "officertitle" && text.isNotEmpty() -> officerTitle = text

                            inNonDerivativeTx && name == "value" && parent == "securitytitle" -> curSecurity = text
                            inNonDerivativeTx && name == "value" && parent == "transactiondate" -> curDate = text
                            inNonDerivativeTx && name == "transactioncode" -> curCode = text.uppercase(Locale.US)
                            inNonDerivativeTx && name == "value" && parent == "transactionshares" ->
                                curShares = text.toDoubleOrNull() ?: 0.0
                            inNonDerivativeTx && name == "value" && parent == "transactionpricepershare" ->
                                curPrice = text.toDoubleOrNull() ?: 0.0
                            inNonDerivativeTx && name == "value" && parent == "transactionacquireddisposedcode" ->
                                curAd = text.uppercase(Locale.US)
                            inNonDerivativeTx && grandParent == "nonderivativetransaction" && name == "transactioncoding" -> Unit
                        }

                        if (name == "nonderivativetransaction" && inNonDerivativeTx) {
                            inNonDerivativeTx = false
                            if (curShares > 0.0 || curCode.isNotEmpty()) {
                                val role = buildList {
                                    if (isTenPct) add("10% Owner")
                                    if (isOfficer) add(officerTitle.ifBlank { "Officer" })
                                    if (isDirector) add("Director")
                                }.joinToString(" · ").ifBlank { "Reporting Insider" }

                                trades += ParsedForm4Trade(
                                    ownerName = ownerName.ifBlank { "Insider Filing" },
                                    ownerRole = role,
                                    securityTitle = curSecurity.ifBlank { "Common Stock (DJT)" },
                                    transactionDate = curDate,
                                    transactionCode = curCode,
                                    shares = curShares,
                                    pricePerShare = curPrice,
                                    acquiredOrDisposed = curAd
                                )
                            }
                        }

                        if (pathStack.isNotEmpty()) pathStack.removeAt(pathStack.lastIndex)
                        currentText = StringBuilder()
                    }
                }
                eventType = parser.next()
            }
            trades
        } catch (_: Exception) {
            emptyList()
        }
    }
}
