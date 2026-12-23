package io.github.jacobpeterson.trimlab.data

import androidx.room3.AutoMigration
import androidx.room3.ColumnInfo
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

@Database(
    entities = [DesignRow::class],
    version = 4,
    autoMigrations =
        [
            AutoMigration(from = 1, to = 2),
            AutoMigration(from = 2, to = 3),
            AutoMigration(from = 3, to = 4),
        ],
)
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
    @ColumnInfo(defaultValue = "0") val openedAt: Long = 0,
    val photoFile: String? = null,
    val photoCorners: String? = null,
    val photoForeground: String? = null,
)

@Dao
interface DesignDao {
    @Query("SELECT * FROM designs ORDER BY openedAt DESC, updatedAt DESC, id DESC LIMIT 1")
    suspend fun lastOpened(): DesignRow?

    @Query("SELECT * FROM designs WHERE id = :id")
    suspend fun byId(id: Long): DesignRow?

    @Query("UPDATE designs SET openedAt = :openedAt WHERE id = :id")
    suspend fun setOpenedAt(
        id: Long,
        openedAt: Long,
    )

    @Query("SELECT * FROM designs ORDER BY updatedAt DESC, id DESC")
    fun all(): Flow<List<DesignRow>>

    @Query("SELECT COUNT(*) FROM designs")
    suspend fun count(): Int

    @Query("DELETE FROM designs WHERE id = :id")
    suspend fun delete(id: Long)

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

    @Query(
        "UPDATE designs SET photoFile = :file, photoCorners = :corners, photoForeground = :foreground WHERE id = :id",
    )
    suspend fun setPhoto(
        id: Long,
        file: String?,
        corners: String?,
        foreground: String?,
    )
}

internal fun RoomDatabase.Builder<TrimLabDatabase>.open(): TrimLabDatabase =
    setDriver(BundledSQLiteDriver()).setQueryCoroutineContext(Dispatchers.IO).build()

internal const val DATABASE_NAME = "trimlab.db"
