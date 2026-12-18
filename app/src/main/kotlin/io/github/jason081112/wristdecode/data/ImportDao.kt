package io.github.jason081112.wristdecode.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface ImportDao {

    // sessions
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(s: ImportSessionEntity): Long

    @Query("UPDATE import_sessions SET status = :status, errorMessage = :error, completedAt = :completedAt WHERE id = :id")
    suspend fun updateSessionStatus(id: Long, status: String, error: String?, completedAt: Long?)

    @Query("UPDATE import_sessions SET countRawRecords=:raw, countEvents=:events, countAliases=:aliases, countConflicts=:conflicts, countUnknown=:unknown, countDuplicates=:dups WHERE id=:id")
    suspend fun updateSessionCounts(
        id: Long, raw: Int, events: Int, aliases: Int, conflicts: Int, unknown: Int, dups: Int,
    )

    @Query("SELECT * FROM import_sessions WHERE id = :id")
    suspend fun getSession(id: Long): ImportSessionEntity?

    // source files
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertSourceFile(f: SourceFileEntity)

    // dictionary
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDictionaryVersion(v: DictionaryVersionEntity)

    @Query("SELECT sha256 FROM dictionary_versions ORDER BY parsedAt DESC LIMIT 1")
    suspend fun latestDictSha(): String?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTypeRegistry(items: List<TypeRegistryEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFieldRegistry(items: List<FieldRegistryEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEnumRegistry(items: List<EnumRegistryEntity>)

    @Insert
    suspend fun insertDictChangeLog(e: DictionaryChangeLogEntity)

    @Query("SELECT * FROM enum_registry WHERE dictSha256 = :dictSha AND structure = 'ArrhythmiaResult' AND field = 'ppgIrregularHeartbeat'")
    suspend fun getArrhythmiaEnums(dictSha: String): List<EnumRegistryEntity>

    // raw records & sightings
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertRawRecords(items: List<RawRecordEntity>): List<Long>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertSightings(items: List<RecordSightingEntity>)

    @Query("SELECT id FROM raw_records WHERE payloadHash = :payloadHash LIMIT 1")
    suspend fun findRawIdByPayloadHash(payloadHash: String): Long?

    // events
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertEvents(items: List<EventEntity>): List<Long>

    @Query("SELECT COUNT(*) FROM events")
    suspend fun countEvents(): Int

    // blobs
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertDetailBlobs(items: List<DetailBlobEntity>)

    // conflicts / unknown
    @Insert
    suspend fun insertConflicts(items: List<ConflictQueueEntity>)

    @Insert
    suspend fun insertUnknowns(items: List<UnknownQueueEntity>)

    // audit
    @Insert
    suspend fun insertAudit(e: AuditLogEntity)
}
