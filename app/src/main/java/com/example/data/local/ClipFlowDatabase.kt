package com.example.data.local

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
import com.example.domain.model.AspectRatioOption
import com.example.domain.model.MediaMixMode
import com.example.domain.model.TrendingStyle
import com.example.domain.model.VideoProject
import com.example.domain.model.VideoScene
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.Json

@Entity(tableName = "video_projects")
data class VideoProjectEntity(
    @PrimaryKey val id: String,
    val prompt: String,
    val styleName: String,
    val aspectRatioName: String,
    val targetDurationSeconds: Int,
    val scenesJson: String,
    val detectedMoodLabel: String,
    val mediaMixModeName: String,
    val isSampleAiPlan: Boolean,
    val aiNotice: String,
    val exportedFilePath: String?,
    val exportedGalleryUri: String?,
    val createdAt: Long
)

@Dao
interface VideoProjectDao {
    @Query("SELECT * FROM video_projects ORDER BY createdAt DESC")
    fun getAllProjects(): Flow<List<VideoProjectEntity>>

    @Query("SELECT * FROM video_projects WHERE id = :id LIMIT 1")
    suspend fun getProjectById(id: String): VideoProjectEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProject(project: VideoProjectEntity)

    @Query("DELETE FROM video_projects WHERE id = :id")
    suspend fun deleteProjectById(id: String)
}

@Database(entities = [VideoProjectEntity::class], version = 2, exportSchema = false)
abstract class ClipFlowDatabase : RoomDatabase() {
    abstract fun videoProjectDao(): VideoProjectDao

    companion object {
        @Volatile
        private var INSTANCE: ClipFlowDatabase? = null

        fun getInstance(context: Context): ClipFlowDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    ClipFlowDatabase::class.java,
                    "clipflow_db"
                )
                    .fallbackToDestructiveMigration(true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}

class VideoProjectRepository(private val dao: VideoProjectDao) {
    private val json = Json { ignoreUnknownKeys = true }

    val allProjects: Flow<List<VideoProject>> = dao.getAllProjects().map { list ->
        list.map { it.toDomain() }
    }

    suspend fun saveProject(project: VideoProject) {
        dao.upsertProject(project.toEntity())
    }

    suspend fun getProject(id: String): VideoProject? {
        return dao.getProjectById(id)?.toDomain()
    }

    suspend fun deleteProject(id: String) {
        dao.deleteProjectById(id)
    }

    private fun VideoProject.toEntity(): VideoProjectEntity {
        return VideoProjectEntity(
            id = id,
            prompt = prompt,
            styleName = style.name,
            aspectRatioName = aspectRatio.name,
            targetDurationSeconds = targetDurationSeconds,
            scenesJson = json.encodeToString(scenes),
            detectedMoodLabel = detectedMoodLabel,
            mediaMixModeName = mediaMixMode.name,
            isSampleAiPlan = isSampleAiPlan,
            aiNotice = aiNotice,
            exportedFilePath = exportedFilePath,
            exportedGalleryUri = exportedGalleryUri,
            createdAt = createdAt
        )
    }

    private fun VideoProjectEntity.toDomain(): VideoProject {
        val style = runCatching { TrendingStyle.valueOf(styleName) }
            .getOrDefault(TrendingStyle.CINEMATIC_STORY)
        val aspect = runCatching { AspectRatioOption.valueOf(aspectRatioName) }
            .getOrDefault(AspectRatioOption.PORTRAIT_9_16)
        val parsedScenes = runCatching { json.decodeFromString<List<VideoScene>>(scenesJson) }
            .getOrDefault(emptyList())
        val mixMode = runCatching { MediaMixMode.valueOf(mediaMixModeName) }
            .getOrDefault(MediaMixMode.VIDEO_AND_IMAGES)
        return VideoProject(
            id = id,
            prompt = prompt,
            style = style,
            aspectRatio = aspect,
            targetDurationSeconds = targetDurationSeconds,
            scenes = parsedScenes,
            detectedMoodLabel = detectedMoodLabel,
            mediaMixMode = mixMode,
            isSampleAiPlan = isSampleAiPlan,
            aiNotice = aiNotice,
            exportedFilePath = exportedFilePath,
            exportedGalleryUri = exportedGalleryUri,
            createdAt = createdAt
        )
    }
}
