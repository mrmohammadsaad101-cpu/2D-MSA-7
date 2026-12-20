package com.example.msa7.storage

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "projects")
data class ProjectEntity(
    @PrimaryKey val id: String,
    val title: String,
    val description: String,
    val folder: String,
    val style: String,
    val coverBgId: String,
    val screenplay: String,
    val fps: Int,
    val aspectRatio: String,
    val updatedAt: Long,
    val createdAt: Long
)

@Entity(tableName = "characters")
data class CharacterEntity(
    @PrimaryKey val id: String,
    val name: String,
    val description: String,
    val style: String,
    val bodyType: String,
    val skinColorHex: Long,
    val hairColorHex: Long,
    val shirtColorHex: Long,
    val pantsColorHex: Long,
    val shoesColorHex: Long,
    val eyeColorHex: Long,
    val hairStyle: String,
    val facialHair: String,
    val hasGlasses: Boolean,
    val noseScale: Float,
    val eyeScale: Float,
    val importedArtworkUri: String?,
    val voiceProfileName: String,
    val voicePitch: Float,
    val voiceSpeed: Float,
    val isFavorite: Boolean,
    val folder: String,
    val tagsJson: String,
    val isAiGenerated: Boolean,
    val createdAt: Long
)

@Entity(tableName = "custom_expressions")
data class CustomExpressionEntity(
    @PrimaryKey val id: String,
    val name: String,
    val category: String,
    val paramsJson: String,
    val tagsJson: String,
    val isFavorite: Boolean
)

@Entity(tableName = "custom_actions")
data class CustomActionEntity(
    @PrimaryKey val id: String,
    val name: String,
    val category: String,
    val motionKind: String,
    val defaultDurationMs: Long,
    val speed: Float,
    val intensity: Float,
    val looping: Boolean,
    val basePoseJson: String,
    val targetPoseJson: String,
    val suggestedExpressionId: String,
    val travelSpeedX: Float,
    val isFavorite: Boolean
)

@Entity(tableName = "backgrounds")
data class BackgroundEntity(
    @PrimaryKey val id: String,
    val name: String,
    val drawableName: String?,
    val importedUri: String?,
    val topColorHex: Long,
    val bottomColorHex: Long,
    val category: String,
    val isFavorite: Boolean
)

@Entity(tableName = "scenes")
data class SceneEntity(
    @PrimaryKey val id: String,
    val projectId: String,
    val episodeNumber: Int,
    val sceneNumber: Int,
    val title: String,
    val description: String,
    val backgroundId: String,
    val durationMs: Long,
    val fps: Int,
    val lighting: String,
    val weatherFx: String,
    val payloadJson: String,
    val updatedAt: Long
)

@Entity(tableName = "export_records")
data class ExportRecordEntity(
    @PrimaryKey val id: String,
    val projectId: String,
    val sceneTitle: String,
    val filePath: String,
    val contentUri: String?,
    val resolution: String,
    val fps: Int,
    val aspectRatio: String,
    val durationMs: Long,
    val sizeBytes: Long,
    val createdAt: Long
)

@Dao
interface Msa7Dao {
    @Query("SELECT * FROM projects ORDER BY updatedAt DESC")
    fun observeProjects(): Flow<List<ProjectEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProject(entity: ProjectEntity)

    @Query("DELETE FROM projects WHERE id = :id")
    suspend fun deleteProject(id: String)

    @Query("SELECT * FROM characters ORDER BY createdAt DESC")
    fun observeCharacters(): Flow<List<CharacterEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCharacter(entity: CharacterEntity)

    @Query("DELETE FROM characters WHERE id = :id")
    suspend fun deleteCharacter(id: String)

    @Query("SELECT * FROM custom_expressions ORDER BY name ASC")
    fun observeCustomExpressions(): Flow<List<CustomExpressionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCustomExpression(entity: CustomExpressionEntity)

    @Query("DELETE FROM custom_expressions WHERE id = :id")
    suspend fun deleteCustomExpression(id: String)

    @Query("SELECT * FROM custom_actions ORDER BY name ASC")
    fun observeCustomActions(): Flow<List<CustomActionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCustomAction(entity: CustomActionEntity)

    @Query("DELETE FROM custom_actions WHERE id = :id")
    suspend fun deleteCustomAction(id: String)

    @Query("SELECT * FROM backgrounds ORDER BY name ASC")
    fun observeBackgrounds(): Flow<List<BackgroundEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBackground(entity: BackgroundEntity)

    @Query("DELETE FROM backgrounds WHERE id = :id")
    suspend fun deleteBackground(id: String)

    @Query("SELECT * FROM scenes WHERE projectId = :projectId ORDER BY episodeNumber, sceneNumber")
    fun observeScenesForProject(projectId: String): Flow<List<SceneEntity>>

    @Query("SELECT * FROM scenes ORDER BY updatedAt DESC")
    fun observeAllScenes(): Flow<List<SceneEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertScene(entity: SceneEntity)

    @Query("DELETE FROM scenes WHERE id = :id")
    suspend fun deleteScene(id: String)

    @Query("DELETE FROM scenes WHERE projectId = :projectId")
    suspend fun deleteScenesByProject(projectId: String)

    @Query("SELECT * FROM export_records ORDER BY createdAt DESC")
    fun observeExports(): Flow<List<ExportRecordEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertExport(entity: ExportRecordEntity)

    @Query("DELETE FROM export_records WHERE id = :id")
    suspend fun deleteExport(id: String)

    @Query("SELECT COUNT(*) FROM projects")
    suspend fun countProjects(): Int

    @Query("SELECT COUNT(*) FROM backgrounds")
    suspend fun countBackgrounds(): Int

    @Query("SELECT COUNT(*) FROM characters")
    suspend fun countCharacters(): Int
}

@Database(
    entities = [
        ProjectEntity::class,
        CharacterEntity::class,
        CustomExpressionEntity::class,
        CustomActionEntity::class,
        BackgroundEntity::class,
        SceneEntity::class,
        ExportRecordEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class Msa7Database : RoomDatabase() {
    abstract fun dao(): Msa7Dao

    companion object {
        @Volatile
        private var INSTANCE: Msa7Database? = null

        fun getInstance(context: Context): Msa7Database =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    Msa7Database::class.java,
                    "msa7_studio.db"
                ).fallbackToDestructiveMigration(true)
                    .build()
                    .also { INSTANCE = it }
            }
    }
}
