package io.github.jason081112.wristdecode.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "import_sessions")
data class ImportSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val zipSha256: String,
    val dictSha256: String?,
    val formatProfile: String,
    val status: String,
    val startedAt: Long,
    val completedAt: Long?,
    val countRawRecords: Int = 0,
    val countEvents: Int = 0,
    val countAliases: Int = 0,
    val countConflicts: Int = 0,
    val countUnknown: Int = 0,
    val countDuplicates: Int = 0,
    val errorMessage: String?,
    val mode: String,
)

@Entity(
    tableName = "source_files",
    indices = [Index(value = ["sessionId", "path"], unique = true)],
)
data class SourceFileEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sessionId: Long,
    val path: String,
    val sha256: String,
    val size: Long,
)

@Entity(tableName = "dictionary_versions")
data class DictionaryVersionEntity(
    @PrimaryKey val sha256: String,
    val parsedAt: Long,
    val sheetCount: Int,
    val note: String?,
)

@Entity(
    tableName = "type_registry",
    primaryKeys = ["dictSha256", "code"],
)
data class TypeRegistryEntity(
    val dictSha256: String,
    val code: Int,
    val nameEn: String,
    val nameZh: String?,
)

@Entity(
    tableName = "field_registry",
    primaryKeys = ["dictSha256", "structure", "fieldName"],
)
data class FieldRegistryEntity(
    val dictSha256: String,
    val structure: String,
    val fieldName: String,
    val description: String?,
)

@Entity(
    tableName = "enum_registry",
    primaryKeys = ["dictSha256", "structure", "field", "code"],
)
data class EnumRegistryEntity(
    val dictSha256: String,
    val structure: String,
    val field: String,
    val code: Int,
    val text: String,
)

@Entity(tableName = "dictionary_change_log")
data class DictionaryChangeLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val oldSha: String?,
    val newSha: String,
    val summary: String,
    val changedAt: Long,
)

@Entity(
    tableName = "raw_records",
    indices = [Index(value = ["payloadHash"], unique = true)],
)
data class RawRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val payloadHash: String,
    val zipSha256: String,
    val memberPath: String,
    val recordIndex: Int,
    val type: Int,
    val recordId: String,
    val payloadJson: String,
    val sourceObservationId: String,
    val dictSha256: String?,
    val createdAt: Long,
)

@Entity(
    tableName = "record_sightings",
    indices = [Index(value = ["sourceObservationId"], unique = true)],
)
data class RecordSightingEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sourceObservationId: String,
    val rawId: Long?,
    val sessionId: Long,
    val zipSha256: String,
    val memberPath: String,
    val recordIndex: Int,
)

@Entity(tableName = "events")
data class EventEntity(
    @PrimaryKey val eventUuid: String,
    val canonicalMetric: Int,
    val rawType: Int,
    val recordId: String,
    val startTime: Long,
    val endTime: Long?,
    val localDate: String?,
    val localHour: Int?,
    val localMonth: String?,
    val valueNum: Double?,
    val valueText: String?,
    val measureType: Int?,
    val deviceCode: String?,
    val appType: String?,
    val timeZone: String?,
    val isAliasDuplicate: Boolean = false,
    val evidenceStatus: String?,
    val dictVersion: String?,
    val payloadHash: String,
    val sessionId: Long?,
)

@Entity(tableName = "event_revisions")
data class EventRevisionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val eventUuid: String,
    val revisionNo: Int,
    val payloadJson: String,
    val changedAt: Long,
    val reason: String,
)

@Entity(tableName = "snapshot_values")
data class SnapshotValueEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val scope: String,
    val valueKey: String,
    val valueJson: String,
    val source: String,
    val capturedAt: Long,
)

@Entity(tableName = "detail_blobs")
data class DetailBlobEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val eventUuid: String?,
    val type: Int,
    val detailEncoding: String,
    val detailDecoded: Boolean = false,
    val detailSha256: String,
    val blobBytes: ByteArray,
    val summaryJson: String?,
    val createdAt: Long,
)

@Entity(tableName = "conflict_queue")
data class ConflictQueueEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val canonicalMetric: Int,
    val recordId: String,
    val startTime: Long,
    val existingEventUuid: String?,
    val incomingPayloadHash: String,
    val payloadJson: String,
    val sessionId: Long,
    val createdAt: Long,
    val resolved: Boolean = false,
)

@Entity(tableName = "unknown_queue")
data class UnknownQueueEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val reason: String,
    val rawType: Int,
    val rawKey: String?,
    val payloadJson: String,
    val sessionId: Long,
    val createdAt: Long,
)

@Entity(tableName = "audit_log")
data class AuditLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sessionId: Long?,
    val event: String,
    val detail: String,
    val at: Long,
)
