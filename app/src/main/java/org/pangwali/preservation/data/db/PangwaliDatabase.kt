package org.pangwali.preservation.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [
        ContributorEntity::class,
        SessionEntity::class,
        SpeakerEntity::class,
        ConsentEntity::class,
        RecordingEntity::class,
        LanguageEntity::class,
        SpeechVarietyEntity::class,
        PromptEntity::class,
        LexiconEntity::class,
        WordlistEntity::class,
        MarkerEntity::class,
        CollectionEntity::class,
        CollectionCardEntity::class,
        CardProgressEntity::class
    ],
    version = 11,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class PangwaliDatabase : RoomDatabase() {
    abstract fun contributorDao(): ContributorDao
    abstract fun sessionDao(): SessionDao
    abstract fun speakerDao(): SpeakerDao
    abstract fun consentDao(): ConsentDao
    abstract fun recordingDao(): RecordingDao
    abstract fun languageDao(): LanguageDao
    abstract fun varietyDao(): SpeechVarietyDao
    abstract fun promptDao(): PromptDao
    abstract fun markerDao(): MarkerDao
    abstract fun lexiconDao(): LexiconDao
    abstract fun wordlistDao(): WordlistDao
    abstract fun collectionDao(): CollectionDao

    companion object {
        @Volatile
        private var INSTANCE: PangwaliDatabase? = null

        fun getDatabase(context: Context): PangwaliDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    PangwaliDatabase::class.java,
                    "pangwali_database_v3"
                )
                .addMigrations(MIGRATION_9_10, MIGRATION_10_11)
                .fallbackToDestructiveMigration()
                .addCallback(object : RoomDatabase.Callback() {
                    override fun onOpen(db: SupportSQLiteDatabase) {
                        super.onOpen(db)
                        CoroutineScope(Dispatchers.IO).launch {
                            seedPangwaliData(getDatabase(context))
                        }
                    }
                })
                .build()
                INSTANCE = instance
                instance
            }
        }

        private val MIGRATION_9_10 = object : androidx.room.migration.Migration(9, 10) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // 1. Add new columns
                db.execSQL("ALTER TABLE recordings ADD COLUMN dialectSource TEXT NOT NULL DEFAULT 'UNKNOWN'")
                db.execSQL("ALTER TABLE recordings ADD COLUMN subtype TEXT")

                // 2. Migrate data from old columns to the new 'subtype' column
                db.execSQL("""
                    UPDATE recordings 
                    SET subtype = CASE 
                        WHEN rawSubtype IS NOT NULL THEN rawSubtype
                        WHEN hindiPromptSubtype IS NOT NULL THEN hindiPromptSubtype
                        WHEN wordlistSubtype IS NOT NULL THEN wordlistSubtype
                        ELSE NULL
                    END
                """.trimIndent())

                // 3. Normalize RecordingType values
                db.execSQL("UPDATE recordings SET recordingType = 'PROMPT' WHERE recordingType = 'HINDI_PROMPT'")
                db.execSQL("UPDATE recordings SET recordingType = 'TRANSCRIBED', subtype = 'WORDLIST' WHERE recordingType = 'WORDLIST'")
            }
        }

        private val MIGRATION_10_11 = object : androidx.room.migration.Migration(10, 11) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS collections (
                        uuid TEXT NOT NULL PRIMARY KEY,
                        name TEXT NOT NULL,
                        originalFileName TEXT NOT NULL,
                        type TEXT NOT NULL,
                        createdAt INTEGER NOT NULL
                    )
                """.trimIndent())

                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS collection_cards (
                        uuid TEXT NOT NULL PRIMARY KEY,
                        collectionId TEXT NOT NULL,
                        cardIndex INTEGER NOT NULL,
                        cardType TEXT NOT NULL,
                        hindi TEXT,
                        pangwali TEXT,
                        ipa TEXT,
                        gloss TEXT,
                        english TEXT,
                        partOfSpeech TEXT,
                        category TEXT,
                        subtype TEXT,
                        topic TEXT,
                        example TEXT,
                        concept TEXT,
                        dialectNotes TEXT
                    )
                """.trimIndent())

                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS card_progress (
                        collectionId TEXT NOT NULL,
                        cardId TEXT NOT NULL,
                        decision TEXT NOT NULL,
                        updatedAt INTEGER NOT NULL,
                        PRIMARY KEY(collectionId, cardId)
                    )
                """.trimIndent())

                db.execSQL("ALTER TABLE recordings ADD COLUMN collectionId TEXT")
                db.execSQL("ALTER TABLE recordings ADD COLUMN cardId TEXT")
            }
        }

        private suspend fun seedPangwaliData(db: PangwaliDatabase) {
            val pangwaliUuid = "pangwali-uuid"
            val existing = db.languageDao().getLanguageByUuid(pangwaliUuid)
            if (existing == null) {
                db.languageDao().insertLanguage(LanguageEntity(uuid = pangwaliUuid, name = "Pangwali", isoCode = "pgg"))
                
                val varieties = listOf(
                    SpeechVarietyEntity(uuid = "variety-sach", languageUuid = pangwaliUuid, name = "Sach", source = "System"),
                    SpeechVarietyEntity(uuid = "variety-Killar", languageUuid = pangwaliUuid, name = "Killar", source = "System"),
                    SpeechVarietyEntity(uuid = "variety-Dharwas", languageUuid = pangwaliUuid, name = "Dharwas", source = "System"),
                    SpeechVarietyEntity(uuid = "variety-Purthi", languageUuid = pangwaliUuid, name = "Purthi", source = "System")
                )
                varieties.forEach { db.varietyDao().insertVariety(it) }
            }
        }
    }
}
