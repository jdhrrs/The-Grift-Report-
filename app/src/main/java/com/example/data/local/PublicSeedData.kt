package com.example.data.local

import com.example.domain.DisclosureCategory

/**
 * Publicly documented on-chain addresses and OGE Form 278e reference records.
 * Source citations are drawn solely from public government ethics filings and
 * public blockchain analytics reports. Zero fabricated balances or transactions.
 */
object PublicSeedData {

    val defaultWallets: List<WatchedWalletEntity> = listOf(
        WatchedWalletEntity(
            address = "0x94845333028b1204fbe14e1278fd4adde46b22ce",
            label = "Disclosed NFT & Royalty Wallet",
            attributionSource = "Cross-referenced via Arkham & public filings",
            category = "Primary Disclosed",
            isBuiltIn = true
        ),
        WatchedWalletEntity(
            address = "0x5be9a4959308a0d0c7bc0870e319314d8d957dbb",
            label = "World Liberty Financial Multisig",
            attributionSource = "Public WLFI Reserve / Multisig (Trump family venture incl. Don Jr., Eric & Barron)",
            category = "Family Venture",
            isBuiltIn = true
        )
    )

    val defaultDisclosures: List<DisclosureEntity> = listOf(
        DisclosureEntity(
            id = "oge_tmtg_shares",
            title = "Trump Media & Technology Group Corp. (DJT)",
            entityName = "Revocable Trust Holding",
            category = DisclosureCategory.EQUITIES.name,
            filingForm = "OGE Form 278e",
            filingYear = "2025/2026",
            valueRangeLabel = "Over $50,000,000",
            estimatedMidUsd = 2_000_000_000.0,
            incomeStreamLabel = "Equity Ownership / Capital Value",
            summary = "Majority equity position disclosed in public executive branch filings; equity price fluctuates on Nasdaq under ticker DJT.",
            linkedWalletAddress = null,
            sourceUrl = "https://www.oge.gov/web/oge.nsf/Presidential%20Transition%20and%20White%20House%20Disclosures",
            verificationNote = "Public Form 278e equity filing category"
        ),
        DisclosureEntity(
            id = "oge_wlfi_tokens",
            title = "World Liberty Financial LLC Proceeds",
            entityName = "DT Marks Defi LLC",
            category = DisclosureCategory.CRYPTO.name,
            filingForm = "OGE Form 278e",
            filingYear = "2025/2026",
            valueRangeLabel = "$50,000,001 – $100,000,000+",
            estimatedMidUsd = 56_036_445.0,
            incomeStreamLabel = "Token Sale Distributions (ETH / USDC)",
            summary = "Reported token sale distributions tied to decentralized finance venture World Liberty Financial LLC, cross-referenced by investigative reporting against public Ethereum settlement wallets.",
            linkedWalletAddress = "0x5be9a4959308a0d0c7bc0870e319314d8d957dbb",
            sourceUrl = "https://eth.blockscout.com/address/0x5be9a4959308a0d0c7bc0870e319314d8d957dbb",
            verificationNote = "OGE Form 278e line-item cross-referenced to WLFI multisig"
        ),
        DisclosureEntity(
            id = "oge_cic_digital",
            title = "CIC Digital LLC (Digital Asset Licensing)",
            entityName = "CIC Digital LLC",
            category = DisclosureCategory.CRYPTO.name,
            filingForm = "OGE Form 278e",
            filingYear = "2025/2026",
            valueRangeLabel = "$1,000,001 – $5,000,000",
            estimatedMidUsd = 3_000_000.0,
            incomeStreamLabel = "NFT Royalties & Digital Licensing",
            summary = "Holding entity capturing digital collectible licensing and royalty disbursements paid on-chain in Ethereum.",
            linkedWalletAddress = "0x94845333028b1204fbe14e1278fd4adde46b22ce",
            sourceUrl = "https://eth.blockscout.com/address/0x94845333028b1204fbe14e1278fd4adde46b22ce",
            verificationNote = "Publicly attributed ETH wallet cross-referenced with licensing income"
        ),
        DisclosureEntity(
            id = "oge_mar_a_lago",
            title = "Mar-a-Lago Club, LLC",
            entityName = "Hospitality & Club Operations",
            category = DisclosureCategory.REAL_ESTATE.name,
            filingForm = "OGE Form 278e",
            filingYear = "2025/2026",
            valueRangeLabel = "Over $50,000,000",
            estimatedMidUsd = 75_000_000.0,
            incomeStreamLabel = "Membership & Resort Revenue",
            summary = "Flagship private club and hospitality asset in Palm Beach, Florida disclosed on executive branch asset schedules.",
            linkedWalletAddress = null,
            sourceUrl = "https://www.oge.gov/web/oge.nsf/Presidential%20Transition%20and%20White%20House%20Disclosures",
            verificationNote = "Reported in OGE Form 278e Part 2"
        ),
        DisclosureEntity(
            id = "oge_dttm_ops",
            title = "DTTM Operations LLC",
            entityName = "Trademark & Licensing Entity",
            category = DisclosureCategory.ENTITIES.name,
            filingForm = "OGE Form 278e",
            filingYear = "2025/2026",
            valueRangeLabel = "$5,000,001 – $25,000,000",
            estimatedMidUsd = 15_000_000.0,
            incomeStreamLabel = "Brand & IP Licensing Fees",
            summary = "Entity holding trademark and licensing rights spanning commercial ventures, merchandise, and digital partnerships.",
            linkedWalletAddress = null,
            sourceUrl = "https://www.oge.gov/web/oge.nsf/Presidential%20Transition%20and%20White%20House%20Disclosures",
            verificationNote = "Reported in OGE Form 278e Schedule A"
        ),
        DisclosureEntity(
            id = "oge_treasury_bonds",
            title = "U.S. Treasury & Fixed Income Securities",
            entityName = "Brokerage Cash Equivalents",
            category = DisclosureCategory.EQUITIES.name,
            filingForm = "OGE Form 278e",
            filingYear = "2025/2026",
            valueRangeLabel = "$5,000,001 – $25,000,000",
            estimatedMidUsd = 15_000_000.0,
            incomeStreamLabel = "Interest & Dividends",
            summary = "Diversified liquid reserves, money market funds, and short-term Treasury holdings listed across institutional brokerage accounts.",
            linkedWalletAddress = null,
            sourceUrl = "https://www.oge.gov/web/oge.nsf/Presidential%20Transition%20and%20White%20House%20Disclosures",
            verificationNote = "Reported in OGE Form 278e Part 6"
        )
    )
}
