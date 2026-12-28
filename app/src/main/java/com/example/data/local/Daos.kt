package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface WalletDao {
    @Query("SELECT * FROM watched_wallets ORDER BY isBuiltIn DESC, totalUsdValue DESC")
    fun observeWallets(): Flow<List<WatchedWalletEntity>>

    @Query("SELECT * FROM watched_wallets")
    suspend fun getAllWalletsOnce(): List<WatchedWalletEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWallet(wallet: WatchedWalletEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIgnoreWallets(wallets: List<WatchedWalletEntity>)

    @Query("DELETE FROM watched_wallets WHERE address = :address AND isBuiltIn = 0")
    suspend fun deleteCustomWallet(address: String)

    @Query("DELETE FROM transactions WHERE walletAddress = :address")
    suspend fun deleteTransactionsForWallet(address: String)
}

@Dao
interface TransactionDao {
    @Query("SELECT * FROM transactions ORDER BY timestampMs DESC LIMIT 200")
    fun observeAllTransactions(): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions WHERE walletAddress = :address ORDER BY timestampMs DESC LIMIT 100")
    fun observeTransactionsForWallet(address: String): Flow<List<TransactionEntity>>

    @Query("SELECT txHash FROM transactions")
    suspend fun getAllSeenTxHashes(): List<String>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTransactions(transactions: List<TransactionEntity>)
}

@Dao
interface AlertDao {
    @Query("SELECT * FROM alert_events WHERE isDismissed = 0 ORDER BY timestampMs DESC")
    fun observeActiveAlerts(): Flow<List<AlertEventEntity>>

    @Query("SELECT COUNT(*) FROM alert_events WHERE isRead = 0 AND isDismissed = 0")
    fun observeUnreadCount(): Flow<Int>

    @Query("SELECT id FROM alert_events")
    suspend fun getExistingAlertIds(): List<String>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIgnoreAlerts(alerts: List<AlertEventEntity>): List<Long>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAlert(alert: AlertEventEntity)

    @Query("UPDATE alert_events SET isRead = 1 WHERE id = :id")
    suspend fun markRead(id: String)

    @Query("UPDATE alert_events SET isRead = 1 WHERE isDismissed = 0")
    suspend fun markAllRead()

    @Query("UPDATE alert_events SET isDismissed = 1 WHERE id = :id")
    suspend fun dismissAlert(id: String)

    @Query("UPDATE alert_events SET wasNotified = 1 WHERE id = :id")
    suspend fun markNotified(id: String)
}

@Dao
interface AlertRuleDao {
    @Query("SELECT * FROM alert_rules WHERE id = 1")
    fun observeRules(): Flow<AlertRuleEntity?>

    @Query("SELECT * FROM alert_rules WHERE id = 1")
    suspend fun getRulesOnce(): AlertRuleEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRules(rules: AlertRuleEntity)
}

@Dao
interface DisclosureDao {
    @Query("SELECT * FROM disclosures ORDER BY estimatedMidUsd DESC")
    fun observeDisclosures(): Flow<List<DisclosureEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDisclosures(disclosures: List<DisclosureEntity>)
}

@Dao
interface StockDao {
    @Query("SELECT * FROM stock_quotes ORDER BY CASE symbol WHEN 'DJT' THEN 0 WHEN 'PSQH' THEN 1 WHEN 'DOMH' THEN 2 WHEN 'ABTC' THEN 3 WHEN 'QXO' THEN 4 ELSE 5 END")
    fun observeAllQuotes(): Flow<List<StockQuoteEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertQuote(quote: StockQuoteEntity)

    @Query("SELECT * FROM stock_trades ORDER BY filingDate DESC, estimatedUsdValue DESC LIMIT 120")
    fun observeTrades(): Flow<List<StockTradeEntity>>

    @Query("SELECT id FROM stock_trades")
    suspend fun getAllTradeIds(): List<String>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTrades(trades: List<StockTradeEntity>)
}
