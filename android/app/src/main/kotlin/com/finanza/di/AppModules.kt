package com.finanza.di

import android.content.Context
import android.os.Build
import androidx.room.Room
import com.finanza.BuildConfig
import com.finanza.core.database.FinanzaDatabase
import com.finanza.core.datastore.UserPreferencesDataStore
import com.finanza.core.network.AuthInterceptor
import com.finanza.core.network.TokenAuthenticator
import com.finanza.core.security.SecureSessionStore
import com.finanza.data.remote.api.AccountApi
import com.finanza.data.remote.api.AuthApi
import com.finanza.data.remote.api.BudgetApi
import com.finanza.data.remote.api.CatalogApi
import com.finanza.data.remote.api.CategoryApi
import com.finanza.data.remote.api.CreditApi
import com.finanza.data.remote.api.InsightsApi
import com.finanza.data.remote.api.NotificationApi
import com.finanza.data.remote.api.PersonalDebtApi
import com.finanza.data.remote.api.RecurringApi
import com.finanza.data.remote.api.ReportApi
import com.finanza.data.remote.api.SavingsApi
import com.finanza.data.remote.api.TransactionApi
import com.finanza.data.remote.api.TransferApi
import com.finanza.data.remote.api.UserApi
import com.finanza.data.repository.AccountRepositoryImpl
import com.finanza.data.repository.AuthRepositoryImpl
import com.finanza.data.repository.BudgetRepositoryImpl
import com.finanza.data.repository.CategoryRepositoryImpl
import com.finanza.data.repository.CreditRepositoryImpl
import com.finanza.data.repository.InsightsRepositoryImpl
import com.finanza.data.repository.NotificationRepositoryImpl
import com.finanza.data.repository.PersonalDebtRepositoryImpl
import com.finanza.data.repository.RecurringRepositoryImpl
import com.finanza.data.repository.ReportRepositoryImpl
import com.finanza.data.repository.SavingsRepositoryImpl
import com.finanza.data.repository.TransactionRepositoryImpl
import com.finanza.data.repository.TransferRepositoryImpl
import com.finanza.data.repository.UserRepositoryImpl
import com.finanza.domain.repository.AccountRepository
import com.finanza.domain.repository.AuthRepository
import com.finanza.domain.repository.BudgetRepository
import com.finanza.domain.repository.CategoryRepository
import com.finanza.domain.repository.CreditRepository
import com.finanza.domain.repository.InsightsRepository
import com.finanza.domain.repository.NotificationRepository
import com.finanza.domain.repository.PersonalDebtRepository
import com.finanza.domain.repository.RecurringRepository
import com.finanza.domain.repository.ReportRepository
import com.finanza.domain.repository.SavingsRepository
import com.finanza.domain.repository.TransactionRepository
import com.finanza.domain.repository.TransferRepository
import com.finanza.domain.repository.UserRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.util.concurrent.TimeUnit
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    @Provides
    @Singleton
    fun provideJson(): Json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        explicitNulls = false
    }

    @Provides
    @Singleton
    fun provideOkHttpClient(
        authInterceptor: AuthInterceptor,
        tokenAuthenticator: TokenAuthenticator
    ): OkHttpClient {
        val logging = HttpLoggingInterceptor().apply {
            redactHeader("Authorization")
            redactHeader("Cookie")
            level = if (BuildConfig.DEBUG) {
                HttpLoggingInterceptor.Level.BASIC
            } else {
                HttpLoggingInterceptor.Level.NONE
            }
        }
        return OkHttpClient.Builder()
            .addInterceptor(authInterceptor)
            .addInterceptor(logging)
            .authenticator(tokenAuthenticator)
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .writeTimeout(60, TimeUnit.SECONDS)
            .build()
    }

    @Provides
    @Singleton
    fun provideRetrofit(okHttpClient: OkHttpClient, json: Json): Retrofit {
        val contentType = "application/json".toMediaType()
        return Retrofit.Builder()
            .baseUrl(resolveApiBaseUrl())
            .client(okHttpClient)
            .addConverterFactory(json.asConverterFactory(contentType))
            .build()
    }

    private fun resolveApiBaseUrl(): String {
        val raw = if (BuildConfig.DEBUG && isRunningOnEmulator()) {
            "http://10.0.2.2:8080/api/v1/"
        } else {
            BuildConfig.API_BASE_URL.trim()
        }
        return if (raw.endsWith("/")) raw else "$raw/"
    }

    private fun isRunningOnEmulator(): Boolean {
        val fingerprint = Build.FINGERPRINT.lowercase()
        val model = Build.MODEL.lowercase()
        val brand = Build.BRAND.lowercase()
        val device = Build.DEVICE.lowercase()
        val product = Build.PRODUCT.lowercase()
        val hardware = Build.HARDWARE.lowercase()
        return fingerprint.startsWith("generic") ||
            fingerprint.startsWith("unknown") ||
            fingerprint.contains("emulator") ||
            model.contains("google_sdk") ||
            model.contains("emulator") ||
            model.contains("android sdk built for") ||
            hardware.contains("goldfish") ||
            hardware.contains("ranchu") ||
            product.contains("sdk") ||
            product.contains("emulator") ||
            (brand.startsWith("generic") && device.startsWith("generic"))
    }

    @Provides
    @Singleton
    fun provideAuthApi(retrofit: Retrofit): AuthApi = retrofit.create(AuthApi::class.java)

    @Provides
    @Singleton
    fun provideUserApi(retrofit: Retrofit): UserApi = retrofit.create(UserApi::class.java)

    @Provides @Singleton fun provideAccountApi(retrofit: Retrofit): AccountApi = retrofit.create(AccountApi::class.java)
    @Provides @Singleton fun provideCategoryApi(retrofit: Retrofit): CategoryApi = retrofit.create(CategoryApi::class.java)
    @Provides @Singleton fun provideCatalogApi(retrofit: Retrofit): CatalogApi = retrofit.create(CatalogApi::class.java)
    @Provides @Singleton fun provideTransactionApi(retrofit: Retrofit): TransactionApi = retrofit.create(TransactionApi::class.java)
    @Provides @Singleton fun provideTransferApi(retrofit: Retrofit): TransferApi = retrofit.create(TransferApi::class.java)
    @Provides @Singleton fun provideBudgetApi(retrofit: Retrofit): BudgetApi = retrofit.create(BudgetApi::class.java)
    @Provides @Singleton fun provideSavingsApi(retrofit: Retrofit): SavingsApi = retrofit.create(SavingsApi::class.java)
    @Provides @Singleton fun provideRecurringApi(retrofit: Retrofit): RecurringApi = retrofit.create(RecurringApi::class.java)
    @Provides @Singleton fun provideReportApi(retrofit: Retrofit): ReportApi = retrofit.create(ReportApi::class.java)
    @Provides @Singleton fun provideNotificationApi(retrofit: Retrofit): NotificationApi = retrofit.create(NotificationApi::class.java)
    @Provides @Singleton fun provideCreditApi(retrofit: Retrofit): CreditApi = retrofit.create(CreditApi::class.java)
    @Provides @Singleton fun provideInsightsApi(retrofit: Retrofit): InsightsApi = retrofit.create(InsightsApi::class.java)
    @Provides @Singleton fun providePersonalDebtApi(retrofit: Retrofit): PersonalDebtApi = retrofit.create(PersonalDebtApi::class.java)
}

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideFinanzaDatabase(@ApplicationContext context: Context): FinanzaDatabase =
        Room.databaseBuilder(context, FinanzaDatabase::class.java, "finanza_local.db")
            .fallbackToDestructiveMigration()
            .build()

    @Provides fun provideAccountDao(db: FinanzaDatabase) = db.accountDao()
    @Provides fun provideCategoryDao(db: FinanzaDatabase) = db.categoryDao()
    @Provides fun provideTransactionDao(db: FinanzaDatabase) = db.transactionDao()
    @Provides fun provideBudgetDao(db: FinanzaDatabase) = db.budgetDao()
    @Provides fun provideSavingsGoalDao(db: FinanzaDatabase) = db.savingsGoalDao()
    @Provides fun provideNotificationDao(db: FinanzaDatabase) = db.notificationDao()
}

@Module
@InstallIn(SingletonComponent::class)
object SecurityModule {

    @Provides
    @Singleton
    fun provideUserPreferencesDataStore(@ApplicationContext context: Context): UserPreferencesDataStore =
        UserPreferencesDataStore(context)

    @Provides
    @Singleton
    fun provideSecureSessionStore(@ApplicationContext context: Context): SecureSessionStore =
        SecureSessionStore(context)
}

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindAuthRepository(impl: AuthRepositoryImpl): AuthRepository

    @Binds
    @Singleton
    abstract fun bindUserRepository(impl: UserRepositoryImpl): UserRepository

    @Binds @Singleton abstract fun bindAccountRepository(impl: AccountRepositoryImpl): AccountRepository
    @Binds @Singleton abstract fun bindCategoryRepository(impl: CategoryRepositoryImpl): CategoryRepository
    @Binds @Singleton abstract fun bindTransactionRepository(impl: TransactionRepositoryImpl): TransactionRepository
    @Binds @Singleton abstract fun bindTransferRepository(impl: TransferRepositoryImpl): TransferRepository
    @Binds @Singleton abstract fun bindBudgetRepository(impl: BudgetRepositoryImpl): BudgetRepository
    @Binds @Singleton abstract fun bindSavingsRepository(impl: SavingsRepositoryImpl): SavingsRepository
    @Binds @Singleton abstract fun bindRecurringRepository(impl: RecurringRepositoryImpl): RecurringRepository
    @Binds @Singleton abstract fun bindReportRepository(impl: ReportRepositoryImpl): ReportRepository
    @Binds @Singleton abstract fun bindNotificationRepository(impl: NotificationRepositoryImpl): NotificationRepository
    @Binds @Singleton abstract fun bindCreditRepository(impl: CreditRepositoryImpl): CreditRepository
    @Binds @Singleton abstract fun bindInsightsRepository(impl: InsightsRepositoryImpl): InsightsRepository
    @Binds @Singleton abstract fun bindPersonalDebtRepository(impl: PersonalDebtRepositoryImpl): PersonalDebtRepository
}
