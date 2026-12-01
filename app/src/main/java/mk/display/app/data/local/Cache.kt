package mk.display.app.data.local

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

/*
 * The cache keeps whole API responses as JSON, keyed by the request. That is
 * enough for the two things it has to do — open instantly, and work on a train
 * with no signal — and it means a new field on the server needs no migration
 * here.
 */
@Entity(tableName = "cached_response")
data class CachedResponse(
    @PrimaryKey val key: String,
    val json: String,
    val fetchedAt: Long,
)

/** A TV the user saved. The JSON is kept so the list works offline. */
@Entity(tableName = "saved_tv")
data class SavedTv(
    @PrimaryKey val id: String,
    val brand: String,
    val model: String,
    val json: String,
    val savedAt: Long,
)

@Dao
interface CacheDao {
    @Query("SELECT * FROM cached_response WHERE `key` = :key")
    suspend fun get(key: String): CachedResponse?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun put(response: CachedResponse)

    @Query("DELETE FROM cached_response WHERE fetchedAt < :before")
    suspend fun deleteOlderThan(before: Long)
}

@Dao
interface SavedTvDao {
    @Query("SELECT * FROM saved_tv ORDER BY savedAt DESC")
    fun all(): Flow<List<SavedTv>>

    @Query("SELECT id FROM saved_tv")
    fun savedIds(): Flow<List<String>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun save(tv: SavedTv)

    @Query("DELETE FROM saved_tv WHERE id = :id")
    suspend fun remove(id: String)

    @Query("SELECT COUNT(*) FROM saved_tv WHERE id = :id")
    suspend fun count(id: String): Int
}

@Database(
    entities = [CachedResponse::class, SavedTv::class],
    version = 1,
    exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun cacheDao(): CacheDao
    abstract fun savedTvDao(): SavedTvDao
}
