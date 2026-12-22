package io.github.jacobpeterson.trimlab.data

import androidx.room3.ConstructedBy
import androidx.room3.Dao
import androidx.room3.Database
import androidx.room3.Entity
import androidx.room3.Insert
import androidx.room3.PrimaryKey
import androidx.room3.Query
import androidx.room3.RoomDatabase
import androidx.room3.RoomDatabaseConstructor
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.Flow

@Database(entities = [DesignRow::class], version = 1)
@ConstructedBy(TrimLabDatabaseConstructor::class)
abstract class TrimLabDatabase : RoomDatabase() {
    abstract fun designs(): DesignDao
}

@Suppress("KotlinNoActualForExpect")
expect object TrimLabDatabaseConstructor : RoomDatabaseConstructor<TrimLabDatabase> {
    override fun initialize(): TrimLabDatabase
}

@Entity(tableName = "designs")
data class DesignRow(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val document: String,
    val updatedAt: Long,
)

@Dao
interface DesignDao {
    @Query("SELECT * FROM designs ORDER BY updatedAt DESC, id DESC LIMIT 1")
    suspend fun latest(): DesignRow?

    @Query("SELECT * FROM designs ORDER BY updatedAt DESC, id DESC")
    fun all(): Flow<List<DesignRow>>

    @Query("SELECT COUNT(*) FROM designs")
    suspend fun count(): Int

    @Insert
    suspend fun insert(row: DesignRow): Long

    @Query("UPDATE designs SET document = :document, updatedAt = :updatedAt WHERE id = :id")
    suspend fun setDocument(
        id: Long,
        document: String,
        updatedAt: Long,
    )

    @Query("UPDATE designs SET name = :name WHERE id = :id")
    suspend fun setName(
        id: Long,
        name: String,
    )
}

internal fun RoomDatabase.Builder<TrimLabDatabase>.open(): TrimLabDatabase =
    setDriver(BundledSQLiteDriver()).setQueryCoroutineContext(Dispatchers.IO).build()

internal const val DATABASE_NAME = "trimlab.db"
