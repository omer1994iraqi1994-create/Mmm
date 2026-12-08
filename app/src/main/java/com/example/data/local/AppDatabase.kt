package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [
        UserEntity::class,
        DeviceBindingEntity::class,
        KycSubmissionEntity::class,
        JournalTransactionEntity::class,
        LedgerEntryEntity::class,
        RewardTaskEntity::class,
        TelecomProviderEntity::class,
        WithdrawalRequestEntity::class,
        FraudAlertEntity::class,
        AuditLogEntity::class,
        AppConfigEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun userDao(): UserDao
    abstract fun deviceBindingDao(): DeviceBindingDao
    abstract fun kycDao(): KycDao
    abstract fun ledgerDao(): LedgerDao
    abstract fun fraudAlertDao(): FraudAlertDao
    abstract fun auditLogDao(): AuditLogDao
    abstract fun appConfigDao(): AppConfigDao
    abstract fun providerSeedDao(): ProviderSeedDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "makafat_rewards_ledger.db"
                )
                    .addCallback(SeedCallback(context.applicationContext))
                    .build()
                INSTANCE = instance
                instance
            }
        }

        suspend fun ensureSeeded(db: AppDatabase) {
            db.appConfigDao().insertDefault(AppConfigEntity())
            db.providerSeedDao().insertAll(defaultProviders)
            db.providerSeedDao().insertTasks(defaultTasks)
        }

        private val defaultProviders = listOf(
            TelecomProviderEntity(
                id = "prov_asiacell_iq",
                code = "ASIACELL",
                nameAr = "آسيا سيل (العراق)",
                nameEn = "Asiacell (Iraq)",
                countryCode = "IQ",
                phoneRegex = "^(077|\\+?96477)[0-9]{8}$",
                supportsDirectTopUp = true,
                supportsVoucherPin = true,
                apiAdapter = "RELOADLY",
                availableDenominationsIqd = "5000,10000,25000",
                providerBalanceUsdCents = 0L,
                lowBalanceThresholdCents = 10000L,
                active = true
            ),
            TelecomProviderEntity(
                id = "prov_zain_iq",
                code = "ZAIN_IQ",
                nameAr = "زين العراق",
                nameEn = "Zain Iraq",
                countryCode = "IQ",
                phoneRegex = "^(078|079|\\+?9647[89])[0-9]{8}$",
                supportsDirectTopUp = true,
                supportsVoucherPin = true,
                apiAdapter = "DTONE",
                availableDenominationsIqd = "5000,10000,25000",
                providerBalanceUsdCents = 0L,
                lowBalanceThresholdCents = 10000L,
                active = false
            ),
            TelecomProviderEntity(
                id = "prov_korek_iq",
                code = "KOREK",
                nameAr = "كورك تيليكوم",
                nameEn = "Korek Telecom",
                countryCode = "IQ",
                phoneRegex = "^(075|\\+?96475)[0-9]{8}$",
                supportsDirectTopUp = true,
                supportsVoucherPin = true,
                apiAdapter = "DTONE",
                availableDenominationsIqd = "5000,10000,25000",
                providerBalanceUsdCents = 0L,
                lowBalanceThresholdCents = 10000L,
                active = false
            )
        )

        private val defaultTasks = listOf(
            RewardTaskEntity(
                id = "task_admob_rewarded",
                network = "ADMOB",
                category = "VIDEO_AD",
                titleAr = "مشاهدة إعلان مكافأة (AdMob)",
                titleEn = "Watch Rewarded Video (AdMob)",
                descriptionAr = "يتحقق الخادم عبر S2S Postback قبل إضافة النقاط.",
                descriptionEn = "Server verifies S2S postback before crediting points.",
                rewardPoints = 15L,
                estimatedRevenueCents = 2L,
                dailyLimit = 20,
                active = true
            ),
            RewardTaskEntity(
                id = "task_cpx_survey",
                network = "CPX_RESEARCH",
                category = "SURVEY",
                titleAr = "استبيان رأي (CPX Research)",
                titleEn = "Opinion Survey (CPX Research)",
                descriptionAr = "أكمل استبياناً مؤهلاً واستلم حصتك بعد تأكيد الشبكة.",
                descriptionEn = "Complete a qualified survey; points post after network callback.",
                rewardPoints = 350L,
                estimatedRevenueCents = 50L,
                dailyLimit = 5,
                active = true
            ),
            RewardTaskEntity(
                id = "task_bitlabs_survey",
                network = "BITLABS",
                category = "SURVEY",
                titleAr = "استبيان سريع (BitLabs)",
                titleEn = "Quick Survey (BitLabs)",
                descriptionAr = "استبيان قصير موثّق بتوقيع HMAC من الخادم.",
                descriptionEn = "Short survey validated via HMAC server postback.",
                rewardPoints = 220L,
                estimatedRevenueCents = 32L,
                dailyLimit = 5,
                active = true
            ),
            RewardTaskEntity(
                id = "task_adgem_install",
                network = "ADGEM",
                category = "APP_INSTALL",
                titleAr = "جدار العروض وتثبيت التطبيقات (AdGem)",
                titleEn = "Offerwall & App Install (AdGem)",
                descriptionAr = "تجربة تطبيقات معلنة بتوثيق من طرف الشبكة.",
                descriptionEn = "Try sponsored apps verified server-side by AdGem.",
                rewardPoints = 600L,
                estimatedRevenueCents = 90L,
                dailyLimit = 3,
                active = true
            )
        )
    }

    private class SeedCallback(private val appContext: Context) : Callback() {
        override fun onCreate(db: SupportSQLiteDatabase) {
            super.onCreate(db)
            CoroutineScope(Dispatchers.IO).launch {
                ensureSeeded(getInstance(appContext))
            }
        }
    }
}
