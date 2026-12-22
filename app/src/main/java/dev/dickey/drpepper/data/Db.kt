package dev.dickey.drpepper.data

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface PepperDao {
    @Query("SELECT * FROM entries ORDER BY timestamp DESC, id DESC")
    fun observeAll(): Flow<List<PepperEntry>>

    @Query("SELECT * FROM entries ORDER BY timestamp DESC, id DESC")
    suspend fun all(): List<PepperEntry>

    @Query("SELECT COUNT(*) FROM entries")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: PepperEntry): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entries: List<PepperEntry>)

    @Update
    suspend fun update(entry: PepperEntry)

    @Query("DELETE FROM entries WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM entries")
    suspend fun deleteAll()
}

@Database(entities = [PepperEntry::class], version = 1, exportSchema = false)
abstract class PepperDatabase : RoomDatabase() {
    abstract fun dao(): PepperDao
}