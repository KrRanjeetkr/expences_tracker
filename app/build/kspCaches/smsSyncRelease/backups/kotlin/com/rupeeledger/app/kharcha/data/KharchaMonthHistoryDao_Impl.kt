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
public class KharchaMonthHistoryDao_Impl(
  __db: RoomDatabase,
) : KharchaMonthHistoryDao {
  private val __db: RoomDatabase

  private val __insertionAdapterOfKharchaMonthHistoryEntity:
      EntityInsertionAdapter<KharchaMonthHistoryEntity>

  private val __preparedStmtOfClearAll: SharedSQLiteStatement
  init {
    this.__db = __db
    this.__insertionAdapterOfKharchaMonthHistoryEntity = object :
        EntityInsertionAdapter<KharchaMonthHistoryEntity>(__db) {
      protected override fun createQuery(): String =
          "INSERT OR REPLACE INTO `kharcha_month_history` (`month`,`income`,`expenses`,`note`,`spent_by_day_22`) VALUES (?,?,?,?,?)"

      protected override fun bind(statement: SupportSQLiteStatement,
          entity: KharchaMonthHistoryEntity) {
        statement.bindString(1, entity.month)
        statement.bindDouble(2, entity.income)
        statement.bindDouble(3, entity.expenses)
        val _tmpNote: String? = entity.note
        if (_tmpNote == null) {
          statement.bindNull(4)
        } else {
          statement.bindString(4, _tmpNote)
        }
        val _tmpSpentByDay22: Double? = entity.spentByDay22
        if (_tmpSpentByDay22 == null) {
          statement.bindNull(5)
        } else {
          statement.bindDouble(5, _tmpSpentByDay22)
        }
      }
    }
    this.__preparedStmtOfClearAll = object : SharedSQLiteStatement(__db) {
      public override fun createQuery(): String {
        val _query: String = "DELETE FROM kharcha_month_history"
        return _query
      }
    }
  }

  public override suspend fun upsertAll(entities: List<KharchaMonthHistoryEntity>): Unit =
      CoroutinesRoom.execute(__db, true, object : Callable<Unit> {
    public override fun call() {
      __db.beginTransaction()
      try {
        __insertionAdapterOfKharchaMonthHistoryEntity.insert(entities)
        __db.setTransactionSuccessful()
      } finally {
        __db.endTransaction()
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

  public override fun observeAll(): Flow<List<KharchaMonthHistoryEntity>> {
    val _sql: String = "SELECT * FROM kharcha_month_history ORDER BY month ASC"
    val _statement: RoomSQLiteQuery = acquire(_sql, 0)
    return CoroutinesRoom.createFlow(__db, false, arrayOf("kharcha_month_history"), object :
        Callable<List<KharchaMonthHistoryEntity>> {
      public override fun call(): List<KharchaMonthHistoryEntity> {
        val _cursor: Cursor = query(__db, _statement, false, null)
        try {
          val _cursorIndexOfMonth: Int = getColumnIndexOrThrow(_cursor, "month")
          val _cursorIndexOfIncome: Int = getColumnIndexOrThrow(_cursor, "income")
          val _cursorIndexOfExpenses: Int = getColumnIndexOrThrow(_cursor, "expenses")
          val _cursorIndexOfNote: Int = getColumnIndexOrThrow(_cursor, "note")
          val _cursorIndexOfSpentByDay22: Int = getColumnIndexOrThrow(_cursor, "spent_by_day_22")
          val _result: MutableList<KharchaMonthHistoryEntity> =
              ArrayList<KharchaMonthHistoryEntity>(_cursor.getCount())
          while (_cursor.moveToNext()) {
            val _item: KharchaMonthHistoryEntity
            val _tmpMonth: String
            _tmpMonth = _cursor.getString(_cursorIndexOfMonth)
            val _tmpIncome: Double
            _tmpIncome = _cursor.getDouble(_cursorIndexOfIncome)
            val _tmpExpenses: Double
            _tmpExpenses = _cursor.getDouble(_cursorIndexOfExpenses)
            val _tmpNote: String?
            if (_cursor.isNull(_cursorIndexOfNote)) {
              _tmpNote = null
            } else {
              _tmpNote = _cursor.getString(_cursorIndexOfNote)
            }
            val _tmpSpentByDay22: Double?
            if (_cursor.isNull(_cursorIndexOfSpentByDay22)) {
              _tmpSpentByDay22 = null
            } else {
              _tmpSpentByDay22 = _cursor.getDouble(_cursorIndexOfSpentByDay22)
            }
            _item =
                KharchaMonthHistoryEntity(_tmpMonth,_tmpIncome,_tmpExpenses,_tmpNote,_tmpSpentByDay22)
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
