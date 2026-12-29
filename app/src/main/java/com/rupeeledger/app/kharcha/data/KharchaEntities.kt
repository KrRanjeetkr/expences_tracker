package com.rupeeledger.app.kharcha.data

import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Entity(
    tableName = "kharcha_transactions",
    indices = [
        Index(value = ["timestamp_millis"]),
        Index(value = ["sms_hash"], unique = true)
    ]
)
data class KharchaTxEntity(
    @PrimaryKey val id: String,
    val type: String,
    val title: String,
    @ColumnInfo(name = "category_id") val categoryId: String,
    val amount: Double,
    val currency: String = "INR",
    @ColumnInfo(name = "payment_method") val paymentMethod: String,
    @ColumnInfo(name = "timestamp_millis") val timestampMillis: Long,
    val note: String = "",
    @ColumnInfo(name = "receipt_uri") val receiptUri: String? = null,
    @ColumnInfo(name = "recurring_id") val recurringId: String? = null,
    @ColumnInfo(name = "sms_hash") val smsHash: String? = null
)

@Entity(tableName = "kharcha_budgets")
data class KharchaBudgetEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "category_id") val categoryId: String,
    val month: String,
    @ColumnInfo(name = "limit_amount") val limitAmount: Double
)

@Entity(tableName = "kharcha_month_history")
data class KharchaMonthHistoryEntity(
    @PrimaryKey val month: String,
    val income: Double,
    val expenses: Double,
    val note: String? = null,
    @ColumnInfo(name = "spent_by_day_22") val spentByDay22: Double? = null
)

@Entity(tableName = "kharcha_recurring")
data class KharchaRecurringEntity(
    @PrimaryKey val id: String,
    val title: String,
    @ColumnInfo(name = "category_id") val categoryId: String,
    val amount: Double,
    @ColumnInfo(name = "day_of_month") val dayOfMonth: Int,
    val type: String = "expense"
)

@Dao
interface KharchaTxDao {
    @Query("SELECT * FROM kharcha_transactions ORDER BY timestamp_millis DESC")
    fun observeAll(): Flow<List<KharchaTxEntity>>

    @Query("SELECT * FROM kharcha_transactions ORDER BY timestamp_millis DESC")
    suspend fun getAllOnce(): List<KharchaTxEntity>

    @Query("SELECT * FROM kharcha_transactions WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): KharchaTxEntity?

    @Query("SELECT sms_hash FROM kharcha_transactions WHERE sms_hash IS NOT NULL")
    suspend fun getAllSmsHashes(): List<String>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: KharchaTxEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAllIgnore(entities: List<KharchaTxEntity>): List<Long>

    @Update
    suspend fun update(entity: KharchaTxEntity)

    @Query("DELETE FROM kharcha_transactions WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM kharcha_transactions")
    suspend fun clearAll()
}

@Dao
interface KharchaBudgetDao {
    @Query("SELECT * FROM kharcha_budgets")
    fun observeAll(): Flow<List<KharchaBudgetEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: KharchaBudgetEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<KharchaBudgetEntity>)

    @Query("DELETE FROM kharcha_budgets WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM kharcha_budgets")
    suspend fun clearAll()
}

@Dao
interface KharchaMonthHistoryDao {
    @Query("SELECT * FROM kharcha_month_history ORDER BY month ASC")
    fun observeAll(): Flow<List<KharchaMonthHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<KharchaMonthHistoryEntity>)

    @Query("DELETE FROM kharcha_month_history")
    suspend fun clearAll()
}

@Dao
interface KharchaRecurringDao {
    @Query("SELECT * FROM kharcha_recurring ORDER BY day_of_month ASC")
    fun observeAll(): Flow<List<KharchaRecurringEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: KharchaRecurringEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<KharchaRecurringEntity>)

    @Query("DELETE FROM kharcha_recurring WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM kharcha_recurring")
    suspend fun clearAll()
}

@Database(
    entities = [
        KharchaTxEntity::class,
        KharchaBudgetEntity::class,
        KharchaMonthHistoryEntity::class,
        KharchaRecurringEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class KharchaDatabase : RoomDatabase() {
    abstract fun txDao(): KharchaTxDao
    abstract fun budgetDao(): KharchaBudgetDao
    abstract fun monthHistoryDao(): KharchaMonthHistoryDao
    abstract fun recurringDao(): KharchaRecurringDao

    companion object {
        const val DATABASE_NAME = "kharcha.db"
    }
}
