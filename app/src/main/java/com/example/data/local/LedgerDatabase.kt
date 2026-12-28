package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        WatchedWalletEntity::class,
        TransactionEntity::class,
        AlertEventEntity::class,
        AlertRuleEntity::class,
        DisclosureEntity::class,
        StockQuoteEntity::class,
        StockTradeEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class LedgerDatabase : RoomDatabase() {
    abstract fun walletDao(): WalletDao
    abstract fun transactionDao(): TransactionDao
    abstract fun alertDao(): AlertDao
    abstract fun alertRuleDao(): AlertRuleDao
    abstract fun disclosureDao(): DisclosureDao
    abstract fun stockDao(): StockDao

    companion object {
        @Volatile
        private var INSTANCE: LedgerDatabase? = null

        fun getInstance(context: Context): LedgerDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    LedgerDatabase::class.java,
                    "ledgerwatch_db"
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
