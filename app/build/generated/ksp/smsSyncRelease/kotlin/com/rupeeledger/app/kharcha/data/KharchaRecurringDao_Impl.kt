package com.rupeeledger.app.kharcha.`data`

import android.database.Cursor
import androidx.room.CoroutinesRoom
import androidx.room.EntityInsertionAdapter
import androidx.room.RoomDatabase
import androidx.room.RoomSQLiteQuery
import androidx.room.RoomSQLiteQuery.Companion.acquire
import androidx.room.SharedSQLiteStatement
import androidx.room.util.getColumnIndexOrThrow
import androidx.room.util.query
import androidx.sqlite.db.SupportSQLiteStatement
import java.lang.Class
import java.util.ArrayList
import java.util.concurrent.Callable
import javax.`annotation`.processing.Generated
import kotlin.Double
import kotlin.Int
import kotlin.String
import kotlin.Suppress
import kotlin.Unit
import kotlin.collections.List
import kotlin.collections.MutableList
import kotlin.jvm.JvmStatic
import kotlinx.coroutines.flow.Flow

@Generated(value = ["androidx.room.RoomProcessor"])
@Suppress(names = ["UNCHECKED_CAST", "DEPRECATION", "REDUNDANT_PROJECTION"])
public class KharchaRecurringDao_Impl(
  __db: RoomDatabase,
) : KharchaRecurringDao {
  private val __db: RoomDatabase

  private val __insertionAdapterOfKharchaRecurringEntity:
      EntityInsertionAdapter<KharchaRecurringEntity>

  private val __preparedStmtOfDeleteById: SharedSQLiteStatement

  private val __preparedStmtOfClearAll: SharedSQLiteStatement
  init {
    this.__db = __db
    this.__insertionAdapterOfKharchaRecurringEntity = object :
        EntityInsertionAdapter<KharchaRecurringEntity>(__db) {
      protected override fun createQuery(): String =
          "INSERT OR REPLACE INTO `kharcha_recurring` (`id`,`title`,`category_id`,`amount`,`day_of_month`,`type`) VALUES (?,?,?,?,?,?)"

      protected override fun bind(statement: SupportSQLiteStatement,
          entity: KharchaRecurringEntity) {
        statement.bindString(1, entity.id)
        statement.bindString(2, entity.title)
        statement.bindString(3, entity.categoryId)
        statement.bindDouble(4, entity.amount)
        statement.bindLong(5, entity.dayOfMonth.toLong())
        statement.bindString(6, entity.type)
      }
    }
    this.__preparedStmtOfDeleteById = object : SharedSQLiteStatement(__db) {
      public override fun createQuery(): String {
        val _query: String = "DELETE FROM kharcha_recurring WHERE id = ?"
        return _query
      }
    }
    this.__preparedStmtOfClearAll = object : SharedSQLiteStatement(__db) {
      public override fun createQuery(): String {
        val _query: String = "DELETE FROM kharcha_recurring"
        return _query
      }
    }
  }

  public override suspend fun upsert(entity: KharchaRecurringEntity): Unit =
      CoroutinesRoom.execute(__db, true, object : Callable<Unit> {
    public override fun call() {
      __db.beginTransaction()
      try {
        __insertionAdapterOfKharchaRecurringEntity.insert(entity)
        __db.setTransactionSuccessful()
      } finally {
        __db.endTransaction()
      }
    }
  })

  public override suspend fun upsertAll(entities: List<KharchaRecurringEntity>): Unit =
      CoroutinesRoom.execute(__db, true, object : Callable<Unit> {
    public override fun call() {
      __db.beginTransaction()
      try {
        __insertionAdapterOfKharchaRecurringEntity.insert(entities)
        __db.setTransactionSuccessful()
      } finally {
        __db.endTransaction()
      }
    }
  })

  public override suspend fun deleteById(id: String): Unit = CoroutinesRoom.execute(__db, true,
      object : Callable<Unit> {
    public override fun call() {
      val _stmt: SupportSQLiteStatement = __preparedStmtOfDeleteById.acquire()
      var _argIndex: Int = 1
      _stmt.bindString(_argIndex, id)
      try {
        __db.beginTransaction()
        try {
          _stmt.executeUpdateDelete()
          __db.setTransactionSuccessful()
        } finally {
          __db.endTransaction()
        }
      } finally {
        __preparedStmtOfDeleteById.release(_stmt)
      }
    }
  })

  public override suspend fun clearAll(): Unit = CoroutinesRoom.execute(__db, true, object :
      Callable<Unit> {
    public override fun call() {
      val _stmt: SupportSQLiteStatement = __preparedStmtOfClearAll.acquire()
      try {
        __db.beginTransaction()
        try {
          _stmt.executeUpdateDelete()
          __db.setTransactionSuccessful()
        } finally {
          __db.endTransaction()
        }
      } finally {
        __preparedStmtOfClearAll.release(_stmt)
      }
    }
  })

  public override fun observeAll(): Flow<List<KharchaRecurringEntity>> {
    val _sql: String = "SELECT * FROM kharcha_recurring ORDER BY day_of_month ASC"
    val _statement: RoomSQLiteQuery = acquire(_sql, 0)
    return CoroutinesRoom.createFlow(__db, false, arrayOf("kharcha_recurring"), object :
        Callable<List<KharchaRecurringEntity>> {
      public override fun call(): List<KharchaRecurringEntity> {
        val _cursor: Cursor = query(__db, _statement, false, null)
        try {
          val _cursorIndexOfId: Int = getColumnIndexOrThrow(_cursor, "id")
          val _cursorIndexOfTitle: Int = getColumnIndexOrThrow(_cursor, "title")
          val _cursorIndexOfCategoryId: Int = getColumnIndexOrThrow(_cursor, "category_id")
          val _cursorIndexOfAmount: Int = getColumnIndexOrThrow(_cursor, "amount")
          val _cursorIndexOfDayOfMonth: Int = getColumnIndexOrThrow(_cursor, "day_of_month")
          val _cursorIndexOfType: Int = getColumnIndexOrThrow(_cursor, "type")
          val _result: MutableList<KharchaRecurringEntity> =
              ArrayList<KharchaRecurringEntity>(_cursor.getCount())
          while (_cursor.moveToNext()) {
            val _item: KharchaRecurringEntity
            val _tmpId: String
            _tmpId = _cursor.getString(_cursorIndexOfId)
            val _tmpTitle: String
            _tmpTitle = _cursor.getString(_cursorIndexOfTitle)
            val _tmpCategoryId: String
            _tmpCategoryId = _cursor.getString(_cursorIndexOfCategoryId)
            val _tmpAmount: Double
            _tmpAmount = _cursor.getDouble(_cursorIndexOfAmount)
            val _tmpDayOfMonth: Int
            _tmpDayOfMonth = _cursor.getInt(_cursorIndexOfDayOfMonth)
            val _tmpType: String
            _tmpType = _cursor.getString(_cursorIndexOfType)
            _item =
                KharchaRecurringEntity(_tmpId,_tmpTitle,_tmpCategoryId,_tmpAmount,_tmpDayOfMonth,_tmpType)
            _result.add(_item)
          }
          return _result
        } finally {
          _cursor.close()
        }
      }

      protected fun finalize() {
        _statement.release()
      }
    })
  }

  public companion object {
    @JvmStatic
    public fun getRequiredConverters(): List<Class<*>> = emptyList()
  }
}
