package com.example.data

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
import kotlinx.coroutines.flow.map

@Entity(tableName = "photos")
data class PhotoEntity(
    @PrimaryKey val id: String,
    val title: String,
    val source: String,
    val filePath: String?,
    val editedFilePath: String?,
    val drawableKey: String?,
    val capturedAt: Long,
    val aspectLabel: String,
    val isFavorite: Boolean,
    val isEdited: Boolean,
    val recipeJson: String,
    val analysisJson: String?
)

@Dao
interface PhotoDao {
    @Query("SELECT * FROM photos ORDER BY capturedAt DESC")
    fun observeAll(): Flow<List<PhotoEntity>>

    @Query("SELECT COUNT(*) FROM photos")
    suspend fun count(): Int

    @Query("SELECT * FROM photos WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): PhotoEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: PhotoEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<PhotoEntity>)

    @Query("UPDATE photos SET isFavorite = :favorite WHERE id = :id")
    suspend fun setFavorite(id: String, favorite: Boolean)

    @Query("DELETE FROM photos WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM photos")
    suspend fun deleteAll()
}

@Database(entities = [PhotoEntity::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun photoDao(): PhotoDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "viewfinder.db"
                ).build().also { INSTANCE = it }
            }
    }
}

class PhotoRepository(private val dao: PhotoDao) {
    val photos: Flow<List<PhotoRecord>> = dao.observeAll().map { list ->
        list.map { it.toRecord() }
    }

    suspend fun ensureSeeded() {
        if (dao.count() == 0) {
            seedSamples()
        }
    }

    suspend fun seedSamples() {
        val now = System.currentTimeMillis()
        val hour = 3_600_000L
        val seeded = FilmCatalog.sampleScenes.mapIndexed { idx, scene ->
            PhotoEntity(
                id = "sample_${scene.id}",
                title = scene.title,
                source = PhotoSource.SAMPLE.name,
                filePath = null,
                editedFilePath = null,
                drawableKey = scene.id,
                capturedAt = now - (idx + 1) * hour * 6,
                aspectLabel = AspectPreset.RATIO_3_4.label,
                isFavorite = idx == 0 || idx == 2,
                isEdited = scene.defaultRecipe.isModified(),
                recipeJson = scene.defaultRecipe.toJsonString(),
                analysisJson = scene.presetAnalysis.toJsonString()
            )
        }
        dao.upsertAll(seeded)
    }

    suspend fun resetToSamples() {
        dao.deleteAll()
        seedSamples()
    }

    suspend fun save(record: PhotoRecord) {
        dao.upsert(record.toEntity())
    }

    suspend fun getById(id: String): PhotoRecord? = dao.getById(id)?.toRecord()

    suspend fun toggleFavorite(id: String, favorite: Boolean) {
        dao.setFavorite(id, favorite)
    }

    suspend fun delete(id: String) {
        dao.deleteById(id)
    }

    private fun PhotoEntity.toRecord(): PhotoRecord = PhotoRecord(
        id = id,
        title = title,
        source = runCatching { PhotoSource.valueOf(source) }.getOrDefault(PhotoSource.SAMPLE),
        filePath = filePath,
        editedFilePath = editedFilePath,
        drawableKey = drawableKey,
        capturedAt = capturedAt,
        aspectLabel = aspectLabel,
        isFavorite = isFavorite,
        isEdited = isEdited,
        recipe = EditRecipe.fromJsonString(recipeJson),
        analysis = SceneAnalysis.fromJsonString(analysisJson)
    )

    private fun PhotoRecord.toEntity(): PhotoEntity = PhotoEntity(
        id = id,
        title = title,
        source = source.name,
        filePath = filePath,
        editedFilePath = editedFilePath,
        drawableKey = drawableKey,
        capturedAt = capturedAt,
        aspectLabel = aspectLabel,
        isFavorite = isFavorite,
        isEdited = isEdited,
        recipeJson = recipe.toJsonString(),
        analysisJson = analysis?.toJsonString()
    )
}
