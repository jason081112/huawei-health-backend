package io.github.jason081112.wristdecode.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        ImportSessionEntity::class,
        SourceFileEntity::class,
        DictionaryVersionEntity::class,
        TypeRegistryEntity::class,
        FieldRegistryEntity::class,
        EnumRegistryEntity::class,
        DictionaryChangeLogEntity::class,
        RawRecordEntity::class,
        RecordSightingEntity::class,
        EventEntity::class,
        EventRevisionEntity::class,
        SnapshotValueEntity::class,
        DetailBlobEntity::class,
        ConflictQueueEntity::class,
        UnknownQueueEntity::class,
        AuditLogEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
abstract class WristDecodeDatabase : RoomDatabase() {
    abstract fun importDao(): ImportDao

    companion object {
        @Volatile
        private var instance: WristDecodeDatabase? = null

        fun get(context: Context): WristDecodeDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    WristDecodeDatabase::class.java,
                    "wristdecode.db",
                ).build().also { instance = it }
            }
    }
}

/** 简单服务定位器（M4 可换 Hilt）。 */
class AppContainer(context: Context) {
    val db: WristDecodeDatabase = WristDecodeDatabase.get(context)
    val importDao: ImportDao = db.importDao()
}
