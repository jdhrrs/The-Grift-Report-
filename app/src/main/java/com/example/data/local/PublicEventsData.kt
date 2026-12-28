package com.example.data.local

import com.example.domain.EventCategory
import com.example.domain.PublicEventRecord
import java.time.LocalDate
import java.time.ZoneOffset

/**
 * Curated, dated public events from 2025–2026 drawn from SEC records, congressional
 * disclosures, and mainstream reporting (Reuters, Bloomberg, ProPublica, Senate/House sites).
 * Every entry pairs critics' concerns with the entity's or administration's stated response.
 * Temporal overlap against on-chain/SEC data does NOT establish causation or intent.
 */
object PublicEventsData {

    private fun isoToMs(iso: String): Long = try {
        LocalDate.parse(iso).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
    } catch (_: Exception) {
        0L
    }

    val timelineEvents: List<PublicEventRecord> = listOf(
        PublicEventRecord(
            id = "evt_sec_wlfi_closed_2025",
            title = "Preliminary SEC Inquiry Into WLFI Closed",
            dateIso = "2025-02-20",
            timestampMs = isoToMs("2025-02-20"),
            category = EventCategory.REGULATORY,
            personLabel = "Donald Trump & Family",
            factualSummary = "Oversight records later indicated a preliminary SEC inquiry examining World Liberty Financial was closed in February 2025, shortly after the presidential inauguration.",
            criticsPerspective = "Congressional Democrats and ethics watchdogs questioned whether leadership changes at the SEC created a conflict of interest given the family's financial ties to WLFI.",
            responsePerspective = "SEC leadership under the new administration stated it was broadly narrowing enforcement to focus on clear fraud rather than novel digital-asset compliance disputes.",
            attributionSource = "House/Senate oversight records & financial press",
            sourceUrl = "https://www.sec.gov/",
            linkedWalletAddress = "0x5be9a4959308a0d0c7bc0870e319314d8d957dbb"
        ),
        PublicEventRecord(
            id = "evt_dominari_advisory_2025",
            title = "Dominari Holdings Advisory Roles & Equity Grants",
            dateIso = "2025-02-18",
            timestampMs = isoToMs("2025-02-18"),
            category = EventCategory.VENTURES,
            personLabel = "Don Jr. & Eric Trump",
            factualSummary = "SEC Schedule 13G filings disclosed substantial share and warrant positions in Dominari Holdings (DOMH) after Donald Trump Jr. and Eric Trump joined its advisory board.",
            criticsPerspective = "Watchdog groups noted sharp stock volatility following the announcement and raised concerns about public office boosting privately linked corporate ventures.",
            responsePerspective = "Company disclosures described the advisory roles as standard commercial arrangements for strategic growth, networking, and data-center business development.",
            attributionSource = "SEC EDGAR (CIK 0000012239 / 0002016181)",
            sourceUrl = "https://www.sec.gov/edgar/browse/?CIK=0000012239",
            linkedTicker = "DOMH"
        ),
        PublicEventRecord(
            id = "evt_american_bitcoin_2025",
            title = "American Bitcoin Launch & Hut 8 Partnership",
            dateIso = "2025-03-31",
            timestampMs = isoToMs("2025-03-31"),
            category = EventCategory.VENTURES,
            personLabel = "Eric Trump & Don Jr.",
            factualSummary = "Dominari's spun-out subsidiary partnered with Hut 8 Corp. to form American Bitcoin Corp. (later merged to trade on Nasdaq as ABTC), with Eric Trump serving as co-founder and CSO.",
            criticsPerspective = "Critics highlighted potential policy overlaps as federal regulators and energy agencies simultaneously oversee U.S. Bitcoin mining and grid infrastructure.",
            responsePerspective = "Executives stated American Bitcoin operates as an independent commercial mining firm aimed at strengthening domestic energy-linked computing capacity.",
            attributionSource = "SEC EDGAR (CIK 0001755953) & Nasdaq",
            sourceUrl = "https://www.sec.gov/edgar/browse/?CIK=0001755953",
            linkedTicker = "ABTC"
        ),
        PublicEventRecord(
            id = "evt_mgx_usd1_2025",
            title = "Abu Dhabi MGX Deal Utilizing WLFI USD1 Stablecoin",
            dateIso = "2025-05-01",
            timestampMs = isoToMs("2025-05-01"),
            category = EventCategory.FOREIGN_CAPITAL,
            personLabel = "Trump Family / WLFI",
            factualSummary = "Reports by Reuters and Bloomberg detailed state-backed Abu Dhabi investment firm MGX using World Liberty Financial's USD1 stablecoin in a multi-billion-dollar digital-asset transaction.",
            criticsPerspective = "Ethics analysts and lawmakers argued foreign state-linked use of a presidential family's stablecoin generated substantial reserve interest and liquidity tied to diplomatic ties.",
            responsePerspective = "Spokespeople for WLFI and administration defenders maintained that USD1 is a regulated, dollar-backed stablecoin selected on commercial merit and that federal operations comply with applicable law.",
            attributionSource = "Reuters, Bloomberg & Congressional letters",
            sourceUrl = "https://eth.blockscout.com/address/0x5be9a4959308a0d0c7bc0870e319314d8d957dbb",
            linkedWalletAddress = "0x5be9a4959308a0d0c7bc0870e319314d8d957dbb"
        ),
        PublicEventRecord(
            id = "evt_affinity_gulf_aum_2025",
            title = "Affinity Partners Reports Multi-Billion Gulf Backing",
            dateIso = "2025-06-15",
            timestampMs = isoToMs("2025-06-15"),
            category = EventCategory.FOREIGN_CAPITAL,
            personLabel = "Jared Kushner",
            factualSummary = "Form ADV disclosures and congressional probes reported Affinity Partners' assets scaling past $4.8B–$6B, predominantly anchored by Saudi PIF, Qatar's QIA, and UAE-backed entities while Kushner advised on regional diplomacy.",
            criticsPerspective = "Sen. Ron Wyden and Rep. Robert Garcia raised FARA transparency and conflict-of-interest questions regarding management fees collected from foreign sovereign funds during diplomatic talks.",
            responsePerspective = "Kushner and defenders rejected allegations of impropriety, stating his private equity firm is independently managed and his regional relationships aid U.S. diplomatic efforts.",
            attributionSource = "SEC Form ADV / Senate Finance Committee",
            sourceUrl = "https://www.sec.gov/edgar/browse/?CIK=0002059583",
            linkedTicker = "QXO"
        ),
        PublicEventRecord(
            id = "evt_sec_justin_sun_2026",
            title = "SEC Resolves Justin Sun Civil Case via $10M Settlement",
            dateIso = "2026-02-26",
            timestampMs = isoToMs("2026-02-26"),
            category = EventCategory.REGULATORY,
            personLabel = "WLFI / Crypto Policy",
            factualSummary = "The SEC dismissed major civil fraud charges against Tron founder Justin Sun—previously an early ~$45M backer of WLFI—following a $10 million settlement agreement.",
            criticsPerspective = "Sen. Richard Blumenthal requested records examining whether Sun's earlier investments in WLFI influenced the agency's decision to scale back enforcement.",
            responsePerspective = "The SEC and White House rejected suggestions of favoritism, pointing to a broader agency-wide reset dismissing or settling numerous crypto lawsuits initiated by the prior administration.",
            attributionSource = "SEC litigation releases & Senate Judiciary letters",
            sourceUrl = "https://www.sec.gov/",
            linkedWalletAddress = "0x5be9a4959308a0d0c7bc0870e319314d8d957dbb"
        ),
        PublicEventRecord(
            id = "evt_wlfi_sun_lawsuit_2026",
            title = "WLFI Legal Dispute & Court Disclosure Sanctions",
            dateIso = "2026-09-18",
            timestampMs = isoToMs("2026-09-18"),
            category = EventCategory.POLICY,
            personLabel = "WLFI / Foreign Ownership",
            factualSummary = "Following token freezes and a civil dispute with Justin Sun, a federal court sanctioned WLFI and counsel over delayed disclosures of foreign ownership structures linked to the UAE.",
            criticsPerspective = "Critics pointed to the court ruling as evidence that foreign governance ties inside presidentially linked crypto ventures lacked adequate transparency.",
            responsePerspective = "WLFI countersued Sun for defamation, denied unlawful token manipulation, and asserted it works with legal counsel to remediate corporate reporting issues.",
            attributionSource = "Federal court filings & financial press",
            sourceUrl = "https://eth.blockscout.com/address/0x5be9a4959308a0d0c7bc0870e319314d8d957dbb",
            linkedWalletAddress = "0x5be9a4959308a0d0c7bc0870e319314d8d957dbb"
        ),
        PublicEventRecord(
            id = "evt_cz_pardon_2025",
            title = "Pardon of Binance Founder Changpeng \"CZ\" Zhao",
            dateIso = "2025-10-23",
            timestampMs = isoToMs("2025-10-23"),
            category = EventCategory.PARDONS,
            personLabel = "White House Clemency",
            factualSummary = "The White House announced a full presidential pardon for Binance founder Changpeng \"CZ\" Zhao, who pleaded guilty in late 2023 to failing to maintain effective anti-money-laundering controls and served a four-month sentence in 2024.",
            criticsPerspective = "Lawmakers and outlets including Reuters and Bloomberg raised scrutiny over the intersection of a high-profile crypto pardon with broader administration policy and family-linked digital-asset ventures.",
            responsePerspective = "The White House defended the pardon as reversing what it described as prior-administration overreach against the cryptocurrency industry, and officials denied any improper quid pro quo.",
            attributionSource = "White House / CNN, Reuters & Bloomberg",
            sourceUrl = "https://www.justice.gov/pardon",
            linkedWalletAddress = "0x5be9a4959308a0d0c7bc0870e319314d8d957dbb"
        ),
        PublicEventRecord(
            id = "evt_bitmex_pardon_2025",
            title = "Pardon of BitMEX & Co-Founders",
            dateIso = "2025-03-27",
            timestampMs = isoToMs("2025-03-27"),
            category = EventCategory.PARDONS,
            personLabel = "White House Clemency",
            factualSummary = "President Trump pardoned crypto exchange BitMEX (HDR Global Trading Limited) and co-founders including Arthur Hayes, Benjamin Delo, and Samuel Reed following earlier guilty pleas under the Bank Secrecy Act.",
            criticsPerspective = "Ethics analysts and former prosecutors called pardoning a corporate crypto entity unusual and warned it could weaken deterrence for anti-money-laundering compliance.",
            responsePerspective = "Supporters and the administration framed the clemency as rolling back overly aggressive enforcement against digital-asset builders.",
            attributionSource = "DOJ Office of the Pardon Attorney",
            sourceUrl = "https://www.justice.gov/pardon"
        ),
        PublicEventRecord(
            id = "evt_ulbricht_pardon_2025",
            title = "Full Pardon of Silk Road Founder Ross Ulbricht",
            dateIso = "2025-01-21",
            timestampMs = isoToMs("2025-01-21"),
            category = EventCategory.PARDONS,
            personLabel = "White House Clemency",
            factualSummary = "On his first full day back in office, President Trump issued a full, unconditional pardon to Ross Ulbricht, ending a double life sentence tied to the Silk Road darknet marketplace.",
            criticsPerspective = "Opponents argued the sentence reflected severe harm tied to illicit online commerce and warned against granting broad clemency for major criminal convictions.",
            responsePerspective = "Trump said the pardon fulfilled a 2024 campaign pledge to Libertarian and crypto advocates who argued the original sentence was disproportionately harsh.",
            attributionSource = "DOJ Office of the Pardon Attorney & press reports",
            sourceUrl = "https://www.justice.gov/pardon"
        ),
        PublicEventRecord(
            id = "evt_oge_278e_wlfi_match_2026",
            title = "OGE Form 278e Cross-Referenced to Token Distributions",
            dateIso = "2026-06-30",
            timestampMs = isoToMs("2026-06-30"),
            category = EventCategory.POLICY,
            personLabel = "Donald Trump",
            factualSummary = "Investigative reporting by ProPublica matched OGE Form 278e line items—including $56,036,445 in WLFI token-sale distributions via DT Marks Defi LLC—to on-chain Ethereum settlement activity.",
            criticsPerspective = "Ethics watchdogs described the scale of disclosed digital-asset income for a sitting president as unprecedented and called for statutory conflict-of-interest updates.",
            responsePerspective = "Administration representatives emphasized that all required public disclosures were timely filed under federal law and that the president is separated from day-to-day venture management.",
            attributionSource = "OGE Form 278e & ProPublica",
            sourceUrl = "https://www.oge.gov/web/oge.nsf/Presidential%20Transition%20and%20White%20House%20Disclosures",
            linkedWalletAddress = "0x94845333028b1204fbe14e1278fd4adde46b22ce"
        )
    ).sortedByDescending { it.timestampMs }
}
