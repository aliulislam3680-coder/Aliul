package com.example.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow
import org.json.JSONArray
import org.json.JSONObject

@Entity(tableName = "study_documents")
data class StudyDocumentEntity(
    @PrimaryKey val id: String,
    val title: String,
    val subject: String,
    val chapter: String,
    val docType: String,
    val content: String,
    val accentHex: String,
    val sourceSummary: String,
    val validationSummary: String,
    val pageCount: Long,
    val flaggedCount: Long,
    val createdAtMs: Long,
    val updatedAtMs: Long
)

@Entity(tableName = "saved_prompts")
data class SavedPromptEntity(
    @PrimaryKey val id: String,
    val title: String,
    val subject: String,
    val promptText: String,
    val usageCount: Long,
    val createdAtMs: Long,
    val updatedAtMs: Long
)

@Entity(tableName = "question_sets")
data class QuestionSetEntity(
    @PrimaryKey val id: String,
    val title: String,
    val subject: String,
    val chapter: String,
    val difficulty: String,
    val format: String,
    val questionCount: Long,
    val questionsJson: String,
    val createdAtMs: Long,
    val updatedAtMs: Long
)

@Entity(tableName = "test_results")
data class TestResultEntity(
    @PrimaryKey val id: String,
    val title: String,
    val subject: String,
    val chaptersJson: String,
    val totalQuestions: Long,
    val attempted: Long,
    val correct: Long,
    val incorrect: Long,
    val score: Long,
    val maxScore: Long,
    val accuracyPercent: Long,
    val durationSeconds: Long,
    val weakTopicsJson: String,
    val createdAtMs: Long
)

@Entity(tableName = "ncert_progress")
data class NcertProgressEntity(
    @PrimaryKey val id: String,
    val subject: String,
    val classLevel: String,
    val chapter: String,
    val status: String,
    val bookmarked: Boolean,
    val updatedAtMs: Long
)

@Entity(tableName = "chat_sessions")
data class ChatSessionEntity(
    @PrimaryKey val id: String,
    val title: String,
    val language: String,
    val messageCount: Long,
    val lastMessagePreview: String,
    val messagesJson: String,
    val createdAtMs: Long,
    val updatedAtMs: Long
)

@Entity(tableName = "study_plans")
data class StudyPlanEntity(
    @PrimaryKey val id: String,
    val title: String,
    val subject: String,
    val scheduleType: String,
    val examGoal: String,
    val hoursPerDay: Long,
    val revisionAdvice: String,
    val practiceAdvice: String,
    val itemsJson: String,
    val createdAtMs: Long,
    val updatedAtMs: Long
)

@Entity(tableName = "whiteboard_lessons")
data class WhiteboardLessonEntity(
    @PrimaryKey val id: String,
    val title: String,
    val subject: String,
    val language: String,
    val problemPrompt: String,
    val stepCount: Long,
    val stepsJson: String,
    val createdAtMs: Long,
    val updatedAtMs: Long
)

@Entity(
    tableName = "registered_students",
    indices = [Index(value = ["mobileNumber"], unique = true)]
)
data class RegisteredStudentEntity(
    @PrimaryKey val mobileNumber: String,
    val fullName: String,
    val classCode: String,
    val streamCode: String,
    val subjectsJson: String,
    val createdAtMs: Long,
    val updatedAtMs: Long
)

@Dao
interface MedxStudyDao {
    @Query("SELECT * FROM study_documents ORDER BY updatedAtMs DESC")
    fun observeDocuments(): Flow<List<StudyDocumentEntity>>

    @Query("SELECT * FROM study_documents WHERE id = :id LIMIT 1")
    suspend fun getDocumentById(id: String): StudyDocumentEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDocument(entity: StudyDocumentEntity)

    @Query("DELETE FROM study_documents WHERE id = :id")
    suspend fun deleteDocument(id: String)

    @Query("SELECT * FROM saved_prompts ORDER BY updatedAtMs DESC")
    fun observePrompts(): Flow<List<SavedPromptEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPrompt(entity: SavedPromptEntity)

    @Query("UPDATE saved_prompts SET usageCount = usageCount + 1, updatedAtMs = :now WHERE id = :id")
    suspend fun incrementPromptUsage(id: String, now: Long)

    @Query("DELETE FROM saved_prompts WHERE id = :id")
    suspend fun deletePrompt(id: String)

    @Query("SELECT * FROM question_sets ORDER BY updatedAtMs DESC")
    fun observeQuestionSets(): Flow<List<QuestionSetEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertQuestionSet(entity: QuestionSetEntity)

    @Query("SELECT * FROM test_results ORDER BY createdAtMs DESC")
    fun observeTestResults(): Flow<List<TestResultEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTestResult(entity: TestResultEntity)

    @Query("SELECT * FROM ncert_progress")
    fun observeNcertProgress(): Flow<List<NcertProgressEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertNcertProgress(entity: NcertProgressEntity)
}

@Dao
interface TutorLocalDao {
    @Query("SELECT * FROM chat_sessions ORDER BY updatedAtMs DESC")
    fun observeChatSessions(): Flow<List<ChatSessionEntity>>

    @Query("SELECT * FROM chat_sessions WHERE id = :id LIMIT 1")
    suspend fun getChatSession(id: String): ChatSessionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertChatSession(entity: ChatSessionEntity)

    @Query("DELETE FROM chat_sessions WHERE id = :id")
    suspend fun deleteChatSession(id: String)

    @Query("SELECT * FROM study_plans ORDER BY updatedAtMs DESC")
    fun observeStudyPlans(): Flow<List<StudyPlanEntity>>

    @Query("SELECT * FROM study_plans WHERE id = :id LIMIT 1")
    suspend fun getStudyPlan(id: String): StudyPlanEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertStudyPlan(entity: StudyPlanEntity)

    @Query("DELETE FROM study_plans WHERE id = :id")
    suspend fun deleteStudyPlan(id: String)

    @Query("SELECT * FROM whiteboard_lessons ORDER BY updatedAtMs DESC")
    fun observeWhiteboardLessons(): Flow<List<WhiteboardLessonEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWhiteboardLesson(entity: WhiteboardLessonEntity)

    @Query("DELETE FROM whiteboard_lessons WHERE id = :id")
    suspend fun deleteWhiteboardLesson(id: String)
}

@Dao
interface StudentRegistrationDao {
    @Query("SELECT * FROM registered_students WHERE mobileNumber = :mobile LIMIT 1")
    suspend fun findByMobile(mobile: String): RegisteredStudentEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertStudent(entity: RegisteredStudentEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertStudent(entity: RegisteredStudentEntity)

    @Query("DELETE FROM registered_students WHERE mobileNumber = :mobile")
    suspend fun deleteByMobile(mobile: String)

    @Query("SELECT * FROM registered_students ORDER BY updatedAtMs DESC")
    fun observeAll(): Flow<List<RegisteredStudentEntity>>
}

@Database(
    entities = [
        StudyDocumentEntity::class,
        SavedPromptEntity::class,
        QuestionSetEntity::class,
        TestResultEntity::class,
        NcertProgressEntity::class,
        ChatSessionEntity::class,
        StudyPlanEntity::class,
        WhiteboardLessonEntity::class,
        RegisteredStudentEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class MedxLocalDatabase : RoomDatabase() {
    abstract fun medxStudyDao(): MedxStudyDao
    abstract fun tutorLocalDao(): TutorLocalDao
    abstract fun studentRegistrationDao(): StudentRegistrationDao

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `registered_students` (
                        `mobileNumber` TEXT NOT NULL,
                        `fullName` TEXT NOT NULL,
                        `classCode` TEXT NOT NULL,
                        `streamCode` TEXT NOT NULL,
                        `subjectsJson` TEXT NOT NULL,
                        `createdAtMs` INTEGER NOT NULL,
                        `updatedAtMs` INTEGER NOT NULL,
                        PRIMARY KEY(`mobileNumber`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS `index_registered_students_mobileNumber` ON `registered_students` (`mobileNumber`)"
                )
            }
        }

        @Volatile
        private var INSTANCE: MedxLocalDatabase? = null

        fun getInstance(context: Context): MedxLocalDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    MedxLocalDatabase::class.java,
                    "medxaliul_local.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { INSTANCE = it }
            }
    }
}

internal object LocalJsonCodec {
    fun encodeStringList(items: List<String>): String =
        JSONArray().apply { items.forEach { put(it) } }.toString()

    fun decodeStringList(raw: String): List<String> = runCatching {
        val arr = JSONArray(raw)
        (0 until arr.length()).mapNotNull { arr.optString(it, "").takeIf(String::isNotEmpty) }
    }.getOrDefault(emptyList())

    fun encodeMapList(items: List<Map<String, Any>>): String =
        JSONArray().apply {
            items.forEach { map ->
                val obj = JSONObject()
                map.forEach { (k, v) ->
                    when (v) {
                        is List<*> -> obj.put(k, JSONArray().apply { v.forEach { put(it) } })
                        else -> obj.put(k, v)
                    }
                }
                put(obj)
            }
        }.toString()

    fun decodeMapList(raw: String): List<Map<String, Any>> = runCatching {
        val arr = JSONArray(raw)
        (0 until arr.length()).mapNotNull { idx ->
            val obj = arr.optJSONObject(idx) ?: return@mapNotNull null
            val out = mutableMapOf<String, Any>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                val value = obj.opt(key)
                when (value) {
                    is JSONArray -> {
                        out[key] = (0 until value.length()).mapNotNull { j -> value.opt(j)?.toString() }
                    }
                    null, JSONObject.NULL -> Unit
                    else -> out[key] = value
                }
            }
            out
        }
    }.getOrDefault(emptyList())
}
