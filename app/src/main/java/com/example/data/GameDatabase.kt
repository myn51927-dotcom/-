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
import com.example.model.GameSnapshot
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

@Entity(tableName = "game_saves")
data class GameSaveEntity(
    @PrimaryKey val slotId: Int = 1,
    val jsonData: String,
    val updatedAt: Long,
)

@Dao
interface GameSaveDao {
    @Query("SELECT * FROM game_saves WHERE slotId = 1")
    fun observeSave(): Flow<GameSaveEntity?>

    @Query("SELECT * FROM game_saves WHERE slotId = 1")
    suspend fun getSave(): GameSaveEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSave(entity: GameSaveEntity)

    @Query("DELETE FROM game_saves WHERE slotId = 1")
    suspend fun clearSave()
}

@Database(entities = [GameSaveEntity::class], version = 1, exportSchema = false)
abstract class AppGameDatabase : RoomDatabase() {
    abstract fun saveDao(): GameSaveDao

    companion object {
        @Volatile
        private var INSTANCE: AppGameDatabase? = null

        fun getInstance(context: Context): AppGameDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppGameDatabase::class.java,
                    "kaftarbazi_game.db",
                ).build().also { INSTANCE = it }
            }
        }
    }
}

class GameRepository(private val dao: GameSaveDao) {
    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()
    private val adapter = moshi.adapter(GameSnapshot::class.java)

    val hasSaveFlow: Flow<Boolean> = dao.observeSave().map { it != null }

    suspend fun load(): GameSnapshot? = withContext(Dispatchers.IO) {
        val entity = dao.getSave() ?: return@withContext null
        runCatching { adapter.fromJson(entity.jsonData) }.getOrNull()
    }

    suspend fun save(snapshot: GameSnapshot) = withContext(Dispatchers.IO) {
        val json = adapter.toJson(snapshot.copy(lastSavedMillis = System.currentTimeMillis()))
        dao.upsertSave(GameSaveEntity(slotId = 1, jsonData = json, updatedAt = System.currentTimeMillis()))
    }

    suspend fun clear() = withContext(Dispatchers.IO) {
        dao.clearSave()
    }
}
