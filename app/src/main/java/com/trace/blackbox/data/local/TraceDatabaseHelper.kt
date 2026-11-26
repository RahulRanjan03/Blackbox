package com.trace.blackbox.data.local

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.trace.blackbox.domain.model.EventCategory
import com.trace.blackbox.domain.model.Incident
import com.trace.blackbox.domain.model.Journey
import com.trace.blackbox.domain.model.MedicalId
import com.trace.blackbox.domain.model.SensorEventType
import com.trace.blackbox.domain.model.SensorObservation
import com.trace.blackbox.domain.model.TrustedContact
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.withContext
import java.io.File

class TraceDatabaseHelper(context: Context) : SQLiteOpenHelper(context, DATABASE_NAME, null, DATABASE_VERSION) {

    companion object {
        const val DATABASE_NAME = "trace_blackbox.db"
        const val DATABASE_VERSION = 1

        const val TABLE_SENSOR_EVENTS = "sensor_events"
        const val TABLE_INCIDENTS = "incidents"
        const val TABLE_MEDICAL_ID = "medical_id"
        const val TABLE_CONTACTS = "trusted_contacts"
        const val TABLE_JOURNEY = "journey"

        @Volatile
        private var instance: TraceDatabaseHelper? = null

        fun getInstance(context: Context): TraceDatabaseHelper {
            return instance ?: synchronized(this) {
                instance ?: TraceDatabaseHelper(context.applicationContext).also { instance = it }
            }
        }
    }

    private val dbContext = context

    private val _dbChanges = MutableSharedFlow<String>(extraBufferCapacity = 64)
    val dbChanges: SharedFlow<String> = _dbChanges.asSharedFlow()

    private fun notifyChange(table: String) {
        _dbChanges.tryEmit(table)
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE $TABLE_SENSOR_EVENTS (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                timestamp INTEGER NOT NULL,
                type TEXT NOT NULL,
                category TEXT NOT NULL,
                x REAL NOT NULL,
                y REAL NOT NULL,
                z REAL NOT NULL,
                magnitude REAL NOT NULL,
                latitude REAL,
                longitude REAL,
                speed REAL,
                accuracy REAL,
                confidence REAL NOT NULL,
                is_observation INTEGER NOT NULL,
                is_simulated INTEGER NOT NULL,
                source TEXT NOT NULL,
                detail TEXT NOT NULL,
                sha256_hash TEXT NOT NULL,
                incident_id TEXT
            )
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX idx_sensor_events_timestamp ON $TABLE_SENSOR_EVENTS(timestamp)")
        db.execSQL("CREATE INDEX idx_sensor_events_incident ON $TABLE_SENSOR_EVENTS(incident_id)")

        db.execSQL(
            """
            CREATE TABLE $TABLE_INCIDENTS (
                id TEXT PRIMARY KEY,
                timestamp INTEGER NOT NULL,
                type TEXT NOT NULL,
                status TEXT NOT NULL,
                event_count INTEGER NOT NULL,
                start_time INTEGER NOT NULL,
                end_time INTEGER NOT NULL,
                latitude REAL,
                longitude REAL,
                location_address TEXT,
                manifest_hash TEXT NOT NULL,
                chained_root_hash TEXT NOT NULL,
                encrypted_data TEXT,
                is_encrypted INTEGER NOT NULL
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE $TABLE_MEDICAL_ID (
                id INTEGER PRIMARY KEY,
                full_name TEXT NOT NULL,
                blood_group TEXT NOT NULL,
                allergies TEXT NOT NULL,
                medications TEXT NOT NULL,
                conditions TEXT NOT NULL,
                emergency_notes TEXT NOT NULL,
                organ_donor INTEGER NOT NULL,
                updated_at INTEGER NOT NULL
            )
            """.trimIndent()
        )

        // Seed default medical record
        db.execSQL(
            """
            INSERT OR IGNORE INTO $TABLE_MEDICAL_ID (id, full_name, blood_group, allergies, medications, conditions, emergency_notes, organ_donor, updated_at)
            VALUES (1, 'User Emergency Profile', 'Unknown', 'None recorded', 'None', 'None', 'Emergency contacts configured in TRACE', 0, ${System.currentTimeMillis()})
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE $TABLE_CONTACTS (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                name TEXT NOT NULL,
                phone TEXT NOT NULL,
                relationship TEXT NOT NULL,
                notify_sos INTEGER NOT NULL,
                notify_journey INTEGER NOT NULL
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE $TABLE_JOURNEY (
                id INTEGER PRIMARY KEY,
                destination TEXT NOT NULL,
                eta_timestamp INTEGER NOT NULL,
                check_in_interval INTEGER NOT NULL,
                last_check_in INTEGER NOT NULL,
                is_active INTEGER NOT NULL,
                is_overdue INTEGER NOT NULL,
                contact_phones TEXT NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            INSERT OR IGNORE INTO $TABLE_JOURNEY (id, destination, eta_timestamp, check_in_interval, last_check_in, is_active, is_overdue, contact_phones)
            VALUES (1, '', 0, 15, 0, 0, 0, '')
            """.trimIndent()
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS $TABLE_SENSOR_EVENTS")
        db.execSQL("DROP TABLE IF EXISTS $TABLE_INCIDENTS")
        db.execSQL("DROP TABLE IF EXISTS $TABLE_MEDICAL_ID")
        db.execSQL("DROP TABLE IF EXISTS $TABLE_CONTACTS")
        db.execSQL("DROP TABLE IF EXISTS $TABLE_JOURNEY")
        onCreate(db)
    }

    // --- SENSOR EVENTS DAO METHODS ---

    suspend fun insertSensorEvent(event: SensorObservation): Long = withContext(Dispatchers.IO) {
        val db = writableDatabase
        val cv = ContentValues().apply {
            put("timestamp", event.timestamp)
            put("type", event.type.name)
            put("category", event.category.name)
            put("x", event.x)
            put("y", event.y)
            put("z", event.z)
            put("magnitude", event.magnitude)
            if (event.latitude != null) put("latitude", event.latitude) else putNull("latitude")
            if (event.longitude != null) put("longitude", event.longitude) else putNull("longitude")
            if (event.speed != null) put("speed", event.speed) else putNull("speed")
            if (event.accuracy != null) put("accuracy", event.accuracy) else putNull("accuracy")
            put("confidence", event.confidence)
            put("is_observation", if (event.isObservation) 1 else 0)
            put("is_simulated", if (event.isSimulated) 1 else 0)
            put("source", event.source)
            put("detail", event.detail)
            put("sha256_hash", event.sha256Hash)
            putNull("incident_id")
        }
        val id = db.insert(TABLE_SENSOR_EVENTS, null, cv)
        notifyChange(TABLE_SENSOR_EVENTS)
        id
    }

    suspend fun insertSensorEventBatch(events: List<SensorObservation>) = withContext(Dispatchers.IO) {
        if (events.isEmpty()) return@withContext
        val db = writableDatabase
        db.beginTransaction()
        try {
            for (event in events) {
                val cv = ContentValues().apply {
                    put("timestamp", event.timestamp)
                    put("type", event.type.name)
                    put("category", event.category.name)
                    put("x", event.x)
                    put("y", event.y)
                    put("z", event.z)
                    put("magnitude", event.magnitude)
                    if (event.latitude != null) put("latitude", event.latitude) else putNull("latitude")
                    if (event.longitude != null) put("longitude", event.longitude) else putNull("longitude")
                    if (event.speed != null) put("speed", event.speed) else putNull("speed")
                    if (event.accuracy != null) put("accuracy", event.accuracy) else putNull("accuracy")
                    put("confidence", event.confidence)
                    put("is_observation", if (event.isObservation) 1 else 0)
                    put("is_simulated", if (event.isSimulated) 1 else 0)
                    put("source", event.source)
                    put("detail", event.detail)
                    put("sha256_hash", event.sha256Hash)
                    putNull("incident_id")
                }
                db.insert(TABLE_SENSOR_EVENTS, null, cv)
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
        notifyChange(TABLE_SENSOR_EVENTS)
    }

    suspend fun pruneEventsOlderThan(cutoffTimestamp: Long): Int = withContext(Dispatchers.IO) {
        val db = writableDatabase
        // CRITICAL PRIVACY & FORENSIC RULE: Only prune events that are NOT frozen into an incident!
        val deletedCount = db.delete(
            TABLE_SENSOR_EVENTS,
            "timestamp < ? AND (incident_id IS NULL OR incident_id = '')",
            arrayOf(cutoffTimestamp.toString())
        )
        if (deletedCount > 0) {
            notifyChange(TABLE_SENSOR_EVENTS)
        }
        deletedCount
    }

    suspend fun clearBuffer(includeSimulatedOnly: Boolean = false): Int = withContext(Dispatchers.IO) {
        val db = writableDatabase
        val where = if (includeSimulatedOnly) {
            "is_simulated = 1 AND (incident_id IS NULL OR incident_id = '')"
        } else {
            "incident_id IS NULL OR incident_id = ''"
        }
        val deleted = db.delete(TABLE_SENSOR_EVENTS, where, null)
        notifyChange(TABLE_SENSOR_EVENTS)
        deleted
    }

    suspend fun purgeAllData(): Boolean = withContext(Dispatchers.IO) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            db.delete(TABLE_SENSOR_EVENTS, null, null)
            db.delete(TABLE_INCIDENTS, null, null)
            db.delete(TABLE_CONTACTS, null, null)
            db.setTransactionSuccessful()
            notifyChange(TABLE_SENSOR_EVENTS)
            notifyChange(TABLE_INCIDENTS)
            notifyChange(TABLE_CONTACTS)
            true
        } catch (e: Exception) {
            false
        } finally {
            db.endTransaction()
        }
    }

    suspend fun getRecentEvents(limit: Int = 100): List<SensorObservation> = withContext(Dispatchers.IO) {
        val list = mutableListOf<SensorObservation>()
        val db = readableDatabase
        val cursor = db.query(
            TABLE_SENSOR_EVENTS,
            null,
            null,
            null,
            null,
            null,
            "timestamp DESC",
            limit.toString()
        )
        cursor.use {
            while (it.moveToNext()) {
                list.add(cursorToSensorObservation(it))
            }
        }
        list
    }

    suspend fun getEventsInTimeWindow(start: Long, end: Long): List<SensorObservation> = withContext(Dispatchers.IO) {
        val list = mutableListOf<SensorObservation>()
        val db = readableDatabase
        val cursor = db.query(
            TABLE_SENSOR_EVENTS,
            null,
            "timestamp >= ? AND timestamp <= ?",
            arrayOf(start.toString(), end.toString()),
            null,
            null,
            "timestamp ASC"
        )
        cursor.use {
            while (it.moveToNext()) {
                list.add(cursorToSensorObservation(it))
            }
        }
        list
    }

    suspend fun getBufferStats(): Triple<Int, Long?, Long?> = withContext(Dispatchers.IO) {
        val db = readableDatabase
        var count = 0
        var oldest: Long? = null
        var newest: Long? = null

        val cursor = db.rawQuery(
            "SELECT COUNT(*), MIN(timestamp), MAX(timestamp) FROM $TABLE_SENSOR_EVENTS WHERE incident_id IS NULL OR incident_id = ''",
            null
        )
        cursor.use {
            if (it.moveToFirst()) {
                count = it.getInt(0)
                if (!it.isNull(1)) oldest = it.getLong(1)
                if (!it.isNull(2)) newest = it.getLong(2)
            }
        }
        Triple(count, oldest, newest)
    }

    fun getDatabaseSizeBytes(): Long {
        return try {
            val dbFile: File = dbContext.getDatabasePath(DATABASE_NAME)
            if (dbFile.exists()) dbFile.length() else 0L
        } catch (e: Exception) {
            0L
        }
    }

    // --- INCIDENTS DAO METHODS ---

    suspend fun freezeIncident(
        incident: Incident,
        startTime: Long,
        endTime: Long
    ): Boolean = withContext(Dispatchers.IO) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            // 1. Insert incident record
            val cv = ContentValues().apply {
                put("id", incident.id)
                put("timestamp", incident.timestamp)
                put("type", incident.type)
                put("status", incident.status)
                put("event_count", incident.eventCount)
                put("start_time", incident.startTime)
                put("end_time", incident.endTime)
                if (incident.latitude != null) put("latitude", incident.latitude) else putNull("latitude")
                if (incident.longitude != null) put("longitude", incident.longitude) else putNull("longitude")
                if (incident.locationAddress != null) put("location_address", incident.locationAddress) else putNull("location_address")
                put("manifest_hash", incident.manifestHash)
                put("chained_root_hash", incident.chainedRootHash)
                put("encrypted_data", incident.encryptedData)
                put("is_encrypted", if (incident.isEncrypted) 1 else 0)
            }
            db.insertWithOnConflict(TABLE_INCIDENTS, null, cv, SQLiteDatabase.CONFLICT_REPLACE)

            // 2. Tag events in the window to protect them permanently from rolling buffer expiration
            val updateCv = ContentValues().apply {
                put("incident_id", incident.id)
            }
            db.update(
                TABLE_SENSOR_EVENTS,
                updateCv,
                "timestamp >= ? AND timestamp <= ?",
                arrayOf(startTime.toString(), endTime.toString())
            )

            db.setTransactionSuccessful()
            notifyChange(TABLE_INCIDENTS)
            notifyChange(TABLE_SENSOR_EVENTS)
            true
        } catch (e: Exception) {
            false
        } finally {
            db.endTransaction()
        }
    }

    suspend fun getAllIncidents(): List<Incident> = withContext(Dispatchers.IO) {
        val list = mutableListOf<Incident>()
        val db = readableDatabase
        val cursor = db.query(TABLE_INCIDENTS, null, null, null, null, null, "timestamp DESC")
        cursor.use {
            while (it.moveToNext()) {
                list.add(cursorToIncident(it))
            }
        }
        list
    }

    suspend fun getIncidentById(id: String): Incident? = withContext(Dispatchers.IO) {
        val db = readableDatabase
        val cursor = db.query(TABLE_INCIDENTS, null, "id = ?", arrayOf(id), null, null, null)
        cursor.use {
            if (it.moveToFirst()) cursorToIncident(it) else null
        }
    }

    suspend fun getEventsForIncident(incidentId: String): List<SensorObservation> = withContext(Dispatchers.IO) {
        val list = mutableListOf<SensorObservation>()
        val db = readableDatabase
        val cursor = db.query(TABLE_SENSOR_EVENTS, null, "incident_id = ?", arrayOf(incidentId), null, null, "timestamp ASC")
        cursor.use {
            while (it.moveToNext()) {
                list.add(cursorToSensorObservation(it))
            }
        }
        list
    }

    // --- MEDICAL ID DAO METHODS ---

    suspend fun getMedicalId(): MedicalId = withContext(Dispatchers.IO) {
        val db = readableDatabase
        val cursor = db.query(TABLE_MEDICAL_ID, null, "id = 1", null, null, null, null)
        cursor.use {
            if (it.moveToFirst()) {
                MedicalId(
                    id = it.getInt(it.getColumnIndexOrThrow("id")),
                    fullName = it.getString(it.getColumnIndexOrThrow("full_name")),
                    bloodGroup = it.getString(it.getColumnIndexOrThrow("blood_group")),
                    allergies = it.getString(it.getColumnIndexOrThrow("allergies")),
                    medications = it.getString(it.getColumnIndexOrThrow("medications")),
                    conditions = it.getString(it.getColumnIndexOrThrow("conditions")),
                    emergencyNotes = it.getString(it.getColumnIndexOrThrow("emergency_notes")),
                    organDonor = it.getInt(it.getColumnIndexOrThrow("organ_donor")) == 1,
                    updatedAt = it.getLong(it.getColumnIndexOrThrow("updated_at"))
                )
            } else {
                MedicalId()
            }
        }
    }

    suspend fun saveMedicalId(medicalId: MedicalId): Boolean = withContext(Dispatchers.IO) {
        val db = writableDatabase
        val cv = ContentValues().apply {
            put("id", 1)
            put("full_name", medicalId.fullName)
            put("blood_group", medicalId.bloodGroup)
            put("allergies", medicalId.allergies)
            put("medications", medicalId.medications)
            put("conditions", medicalId.conditions)
            put("emergency_notes", medicalId.emergencyNotes)
            put("organ_donor", if (medicalId.organDonor) 1 else 0)
            put("updated_at", System.currentTimeMillis())
        }
        val rows = db.insertWithOnConflict(TABLE_MEDICAL_ID, null, cv, SQLiteDatabase.CONFLICT_REPLACE)
        notifyChange(TABLE_MEDICAL_ID)
        rows != -1L
    }

    // --- TRUSTED CONTACTS DAO METHODS ---

    suspend fun getTrustedContacts(): List<TrustedContact> = withContext(Dispatchers.IO) {
        val list = mutableListOf<TrustedContact>()
        val db = readableDatabase
        val cursor = db.query(TABLE_CONTACTS, null, null, null, null, null, "id ASC")
        cursor.use {
            while (it.moveToNext()) {
                list.add(
                    TrustedContact(
                        id = it.getLong(it.getColumnIndexOrThrow("id")),
                        name = it.getString(it.getColumnIndexOrThrow("name")),
                        phone = it.getString(it.getColumnIndexOrThrow("phone")),
                        relationship = it.getString(it.getColumnIndexOrThrow("relationship")),
                        notifyOnSos = it.getInt(it.getColumnIndexOrThrow("notify_sos")) == 1,
                        notifyOnJourney = it.getInt(it.getColumnIndexOrThrow("notify_journey")) == 1
                    )
                )
            }
        }
        list
    }

    suspend fun insertContact(contact: TrustedContact): Long = withContext(Dispatchers.IO) {
        val db = writableDatabase
        val cv = ContentValues().apply {
            put("name", contact.name)
            put("phone", contact.phone)
            put("relationship", contact.relationship)
            put("notify_sos", if (contact.notifyOnSos) 1 else 0)
            put("notify_journey", if (contact.notifyOnJourney) 1 else 0)
        }
        val id = db.insert(TABLE_CONTACTS, null, cv)
        notifyChange(TABLE_CONTACTS)
        id
    }

    suspend fun updateContact(contact: TrustedContact): Boolean = withContext(Dispatchers.IO) {
        val db = writableDatabase
        val cv = ContentValues().apply {
            put("name", contact.name)
            put("phone", contact.phone)
            put("relationship", contact.relationship)
            put("notify_sos", if (contact.notifyOnSos) 1 else 0)
            put("notify_journey", if (contact.notifyOnJourney) 1 else 0)
        }
        val count = db.update(TABLE_CONTACTS, cv, "id = ?", arrayOf(contact.id.toString()))
        notifyChange(TABLE_CONTACTS)
        count > 0
    }

    suspend fun deleteContact(id: Long): Boolean = withContext(Dispatchers.IO) {
        val db = writableDatabase
        val count = db.delete(TABLE_CONTACTS, "id = ?", arrayOf(id.toString()))
        notifyChange(TABLE_CONTACTS)
        count > 0
    }

    // --- JOURNEY DAO METHODS ---

    suspend fun getJourney(): Journey = withContext(Dispatchers.IO) {
        val db = readableDatabase
        val cursor = db.query(TABLE_JOURNEY, null, "id = 1", null, null, null, null)
        cursor.use {
            if (it.moveToFirst()) {
                Journey(
                    id = 1,
                    destination = it.getString(it.getColumnIndexOrThrow("destination")),
                    etaTimestamp = it.getLong(it.getColumnIndexOrThrow("eta_timestamp")),
                    checkInIntervalMinutes = it.getInt(it.getColumnIndexOrThrow("check_in_interval")),
                    lastCheckInTimestamp = it.getLong(it.getColumnIndexOrThrow("last_check_in")),
                    isActive = it.getInt(it.getColumnIndexOrThrow("is_active")) == 1,
                    isOverdue = it.getInt(it.getColumnIndexOrThrow("is_overdue")) == 1,
                    trustedContactPhones = it.getString(it.getColumnIndexOrThrow("contact_phones"))
                )
            } else {
                Journey()
            }
        }
    }

    suspend fun saveJourney(journey: Journey): Boolean = withContext(Dispatchers.IO) {
        val db = writableDatabase
        val cv = ContentValues().apply {
            put("id", 1)
            put("destination", journey.destination)
            put("eta_timestamp", journey.etaTimestamp)
            put("check_in_interval", journey.checkInIntervalMinutes)
            put("last_check_in", journey.lastCheckInTimestamp)
            put("is_active", if (journey.isActive) 1 else 0)
            put("is_overdue", if (journey.isOverdue) 1 else 0)
            put("contact_phones", journey.trustedContactPhones)
        }
        val rows = db.insertWithOnConflict(TABLE_JOURNEY, null, cv, SQLiteDatabase.CONFLICT_REPLACE)
        notifyChange(TABLE_JOURNEY)
        rows != -1L
    }

    // --- HELPER MAPPERS ---

    private fun getLongSafe(c: Cursor, col: String, default: Long = 0L): Long {
        val idx = c.getColumnIndex(col)
        return if (idx >= 0 && !c.isNull(idx)) c.getLong(idx) else default
    }

    private fun getFloatSafe(c: Cursor, col: String, default: Float = 0f): Float {
        val idx = c.getColumnIndex(col)
        return if (idx >= 0 && !c.isNull(idx)) c.getFloat(idx) else default
    }

    private fun getStringSafe(c: Cursor, col: String, default: String = ""): String {
        val idx = c.getColumnIndex(col)
        return if (idx >= 0 && !c.isNull(idx)) c.getString(idx) else default
    }

    private fun getIntSafe(c: Cursor, col: String, default: Int = 0): Int {
        val idx = c.getColumnIndex(col)
        return if (idx >= 0 && !c.isNull(idx)) c.getInt(idx) else default
    }

    private fun getDoubleOrNull(c: Cursor, col: String): Double? {
        val idx = c.getColumnIndex(col)
        return if (idx >= 0 && !c.isNull(idx)) c.getDouble(idx) else null
    }

    private fun getFloatOrNull(c: Cursor, col: String): Float? {
        val idx = c.getColumnIndex(col)
        return if (idx >= 0 && !c.isNull(idx)) c.getFloat(idx) else null
    }

    private fun cursorToSensorObservation(c: Cursor): SensorObservation {
        val typeStr = getStringSafe(c, "type", "ACCELERATION")
        val catStr = getStringSafe(c, "category", "MOVEMENT")
        return SensorObservation(
            id = getLongSafe(c, "id", 0L),
            timestamp = getLongSafe(c, "timestamp", System.currentTimeMillis()),
            type = try {
                SensorEventType.valueOf(typeStr)
            } catch (e: Exception) {
                SensorEventType.ACCELERATION
            },
            category = try {
                EventCategory.valueOf(catStr)
            } catch (e: Exception) {
                EventCategory.MOVEMENT
            },
            x = getFloatSafe(c, "x", 0f),
            y = getFloatSafe(c, "y", 0f),
            z = getFloatSafe(c, "z", 9.8f),
            magnitude = getFloatSafe(c, "magnitude", 9.8f),
            latitude = getDoubleOrNull(c, "latitude"),
            longitude = getDoubleOrNull(c, "longitude"),
            speed = getFloatOrNull(c, "speed"),
            accuracy = getFloatOrNull(c, "accuracy"),
            confidence = getFloatSafe(c, "confidence", 1.0f),
            isObservation = getIntSafe(c, "is_observation", 1) == 1,
            isSimulated = getIntSafe(c, "is_simulated", 0) == 1,
            source = getStringSafe(c, "source", "Hardware Sensor"),
            detail = getStringSafe(c, "detail", "Sensor observation"),
            sha256Hash = getStringSafe(c, "sha256_hash", "")
        )
    }

    private fun cursorToIncident(c: Cursor): Incident {
        return Incident(
            id = c.getString(c.getColumnIndexOrThrow("id")),
            timestamp = c.getLong(c.getColumnIndexOrThrow("timestamp")),
            type = c.getString(c.getColumnIndexOrThrow("type")),
            status = c.getString(c.getColumnIndexOrThrow("status")),
            eventCount = c.getInt(c.getColumnIndexOrThrow("event_count")),
            startTime = c.getLong(c.getColumnIndexOrThrow("start_time")),
            endTime = c.getLong(c.getColumnIndexOrThrow("end_time")),
            latitude = if (!c.isNull(c.getColumnIndexOrThrow("latitude"))) c.getDouble(c.getColumnIndexOrThrow("latitude")) else null,
            longitude = if (!c.isNull(c.getColumnIndexOrThrow("longitude"))) c.getDouble(c.getColumnIndexOrThrow("longitude")) else null,
            locationAddress = if (!c.isNull(c.getColumnIndexOrThrow("location_address"))) c.getString(c.getColumnIndexOrThrow("location_address")) else null,
            manifestHash = c.getString(c.getColumnIndexOrThrow("manifest_hash")),
            chainedRootHash = c.getString(c.getColumnIndexOrThrow("chained_root_hash")),
            encryptedData = if (!c.isNull(c.getColumnIndexOrThrow("encrypted_data"))) c.getString(c.getColumnIndexOrThrow("encrypted_data")) else null,
            isEncrypted = c.getInt(c.getColumnIndexOrThrow("is_encrypted")) == 1
        )
    }

    /** Permanently delete all stored data (user-initiated). */
    suspend fun deleteAllData() = withContext(Dispatchers.IO) {
        writableDatabase.apply {
            beginTransaction()
            try {
                delete(TABLE_SENSOR_EVENTS, null, null)
                delete(TABLE_INCIDENTS, null, null)
                delete(TABLE_MEDICAL_ID, null, null)
                delete(TABLE_CONTACTS, null, null)
                delete(TABLE_JOURNEY, null, null)
                setTransactionSuccessful()
            } finally {
                endTransaction()
            }
        }
        notifyChange("ALL_DELETED")
    }
}

