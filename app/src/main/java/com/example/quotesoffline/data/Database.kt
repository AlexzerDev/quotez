package com.example.quotesoffline.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Delete
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "quotes")
data class QuoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val text: String,
    val author: String = "",
    val source: String = "",
    val createdAt: Long = System.currentTimeMillis(),
)

@Dao
interface QuoteDao {
    @Query(
        "SELECT * FROM quotes " +
            "WHERE :query = '' OR text LIKE '%' || :query || '%' OR author LIKE '%' || :query || '%' " +
            "ORDER BY createdAt DESC"
    )
    fun observe(query: String): Flow<List<QuoteEntity>>

    @Query("SELECT COUNT(*) FROM quotes")
    suspend fun count(): Int

    /** Indexed access: the quote at position [index] in a stable (id) order. */
    @Query("SELECT * FROM quotes ORDER BY id ASC LIMIT 1 OFFSET :index")
    suspend fun getAt(index: Int): QuoteEntity?

    @Insert
    suspend fun insert(quote: QuoteEntity): Long

    @Update
    suspend fun update(quote: QuoteEntity)

    @Delete
    suspend fun delete(quote: QuoteEntity)
}

@Database(entities = [QuoteEntity::class], version = 1, exportSchema = false)
abstract class QuotesDatabase : RoomDatabase() {
    abstract fun quoteDao(): QuoteDao

    companion object {
        @Volatile
        private var instance: QuotesDatabase? = null

        fun get(context: Context): QuotesDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    QuotesDatabase::class.java,
                    "quotes.db"
                ).build().also { instance = it }
            }
    }
}
