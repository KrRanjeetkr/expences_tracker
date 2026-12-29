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
public class KharchaBudgetDao_Impl(
  __db: RoomDatabase,
) : KharchaBudgetDao {
  private val __db: RoomDatabase

  private val __insertionAdapterOfKharchaBudgetEntity: EntityInsertionAdapter<KharchaBudgetEntity>

  private val __preparedStmtOfDeleteById: SharedSQLiteStatement

  private val __preparedStmtOfClearAll: SharedSQLiteStatement
  init {
    this.__db = __db
    this.__insertionAdapterOfKharchaBudgetEntity = object :
        EntityInsertionAdapter<KharchaBudgetEntity>(__db) {
      protected override fun createQuery(): String =
          "INSERT OR REPLACE INTO `kharcha_budgets` (`id`,`category_id`,`month`,`limit_amount`) VALUES (?,?,?,?)"

      protected override fun bind(statement: SupportSQLiteStatement, entity: KharchaBudgetEntity) {
        statement.bindString(1, entity.id)
        statement.bindString(2, entity.categoryId)
        statement.bindString(3, entity.month)
        statement.bindDouble(4, entity.limitAmount)
      }
    }
    this.__preparedStmtOfDeleteById = object : SharedSQLiteStatement(__db) {
      public override fun createQuery(): String {
        val _query: String = "DELETE FROM kharcha_budgets WHERE id = ?"
        return _query
      }
    }
    this.__preparedStmtOfClearAll = object : SharedSQLiteStatement(__db) {
      public override fun createQuery(): String {
        val _query: String = "DELETE FROM kharcha_budgets"
        return _query
      }
    }
  }

  public override suspend fun upsert(entity: KharchaBudgetEntity): Unit =
      CoroutinesRoom.execute(__db, true, object : Callable<Unit> {
    public override fun call() {
      __db.beginTransaction()
      try {
        __insertionAdapterOfKharchaBudgetEntity.insert(entity)
        __db.setTransactionSuccessful()
      } finally {
        __db.endTransaction()
      }
    }
  })

  public override suspend fun upsertAll(entities: List<KharchaBudgetEntity>): Unit =
      CoroutinesRoom.execute(__db, true, object : Callable<Unit> {
    public override fun call() {
      __db.beginTransaction()
      try {
        __insertionAdapterOfKharchaBudgetEntity.insert(entities)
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

  public override fun observeAll(): Flow<List<KharchaBudgetEntity>> {
    val _sql: String = "SELECT * FROM kharcha_budgets"
    val _statement: RoomSQLiteQuery = acquire(_sql, 0)
    return CoroutinesRoom.createFlow(__db, false, arrayOf("kharcha_budgets"), object :
        Callable<List<KharchaBudgetEntity>> {
      public override fun call(): List<KharchaBudgetEntity> {
        val _cursor: Cursor = query(__db, _statement, false, null)
        try {
          val _cursorIndexOfId: Int = getColumnIndexOrThrow(_cursor, "id")
          val _cursorIndexOfCategoryId: Int = getColumnIndexOrThrow(_cursor, "category_id")
          val _cursorIndexOfMonth: Int = getColumnIndexOrThrow(_cursor, "month")
          val _cursorIndexOfLimitAmount: Int = getColumnIndexOrThrow(_cursor, "limit_amount")
          val _result: MutableList<KharchaBudgetEntity> =
              ArrayList<KharchaBudgetEntity>(_cursor.getCount())
          while (_cursor.moveToNext()) {
            val _item: KharchaBudgetEntity
            val _tmpId: String
            _tmpId = _cursor.getString(_cursorIndexOfId)
            val _tmpCategoryId: String
            _tmpCategoryId = _cursor.getString(_cursorIndexOfCategoryId)
            val _tmpMonth: String
            _tmpMonth = _cursor.getString(_cursorIndexOfMonth)
            val _tmpLimitAmount: Double
            _tmpLimitAmount = _cursor.getDouble(_cursorIndexOfLimitAmount)
            _item = KharchaBudgetEntity(_tmpId,_tmpCategoryId,_tmpMonth,_tmpLimitAmount)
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
