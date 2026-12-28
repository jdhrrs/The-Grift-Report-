package com.example.di

import android.content.Context
import com.example.alerts.AlertNotificationHelper
import com.example.data.local.LedgerDatabase
import com.example.data.remote.BlockscoutApi
import com.example.data.remote.MarketApi
import com.example.data.remote.SecEdgarApi
import com.example.data.repository.StockMonitorRepository
import com.example.data.repository.WalletMonitorRepository
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.util.concurrent.TimeUnit

class AppContainer(context: Context) {

    private val okHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .addInterceptor { chain ->
                val original = chain.request()
                val builder = original.newBuilder()
                if (original.header("Accept") == null) {
                    builder.header("Accept", "application/json")
                }
                if (original.header("User-Agent") == null) {
                    builder.header(
                        "User-Agent",
                        "Mozilla/5.0 (Linux; Android 14; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"
                    )
                }
                chain.proceed(builder.build())
            }
            .build()
    }

    private val blockscoutOkHttpClient: OkHttpClient by lazy {
        okHttpClient.newBuilder()
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(9, TimeUnit.SECONDS)
            .callTimeout(10, TimeUnit.SECONDS)
            .build()
    }

    private val moshi: Moshi by lazy {
        Moshi.Builder()
            .addLast(KotlinJsonAdapterFactory())
            .build()
    }

    private val blockscoutApi: BlockscoutApi by lazy {
        Retrofit.Builder()
            .baseUrl("https://eth.blockscout.com/")
            .client(blockscoutOkHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(BlockscoutApi::class.java)
    }

    private val marketApi: MarketApi by lazy {
        Retrofit.Builder()
            .baseUrl("https://query1.finance.yahoo.com/")
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(MarketApi::class.java)
    }

    private val secEdgarApi: SecEdgarApi by lazy {
        Retrofit.Builder()
            .baseUrl("https://data.sec.gov/")
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(SecEdgarApi::class.java)
    }

    private val database: LedgerDatabase by lazy {
        LedgerDatabase.getInstance(context)
    }

    val notificationHelper: AlertNotificationHelper by lazy {
        AlertNotificationHelper(context)
    }

    val repository: WalletMonitorRepository by lazy {
        WalletMonitorRepository(
            api = blockscoutApi,
            httpClient = okHttpClient,
            walletDao = database.walletDao(),
            transactionDao = database.transactionDao(),
            alertDao = database.alertDao(),
            alertRuleDao = database.alertRuleDao(),
            disclosureDao = database.disclosureDao(),
            notificationHelper = notificationHelper
        )
    }

    val stockRepository: StockMonitorRepository by lazy {
        StockMonitorRepository(
            marketApi = marketApi,
            secEdgarApi = secEdgarApi,
            httpClient = okHttpClient,
            stockDao = database.stockDao(),
            alertDao = database.alertDao(),
            alertRuleDao = database.alertRuleDao(),
            notificationHelper = notificationHelper
        )
    }

    val newsRepository: com.example.data.repository.NewsMonitorRepository by lazy {
        com.example.data.repository.NewsMonitorRepository(httpClient = okHttpClient)
    }
}
