package com.rupeeledger.app.kharcha.`data`

import android.database.Cursor
import android.os.CancellationSignal
import androidx.room.CoroutinesRoom
import androidx.room.CoroutinesRoom.Companion.execute
import androidx.room.EntityDeletionOrUpdateAdapter
import androidx.room.EntityInsertionAdapter
import androidx.room.RoomDatabase
import androidx.room.RoomSQLiteQuery
import androidx.room.RoomSQLiteQuery.Companion.acquire
import androidx.room.SharedSQLiteStatement
import androidx.room.util.createCancellationSignal
import androidx.room.util.getColumnIndexOrThrow
import androidx.room.util.query
import androidx.sqlite.db.SupportSQLiteStatement
import java.lang.Class
import java.util.ArrayList
import java.util.concurrent.Callable
import javax.`annotation`.processing.Generated
import kotlin.Double
import kotlin.Int
import kotlin.Long
import kotlin.String
import kotlin.Suppress
import kotlin.Unit
import kotlin.collections.List
import kotlin.collections.MutableList
import kotlin.jvm.JvmStatic
import kotlinx.coroutines.flow.Flow

@Generated(value = ["androidx.room.RoomProcessor"])
@Suppress(names = ["UNCHECKED_CAST", "DEPRECATION", "REDUNDANT_PROJECTION"])
public class KharchaTxDao_Impl(
  __db: RoomDatabase,
) : KharchaTxDao {
  private val __db: RoomDatabase

  private val __insertionAdapterOfKharchaTxEntity: EntityInsertionAdapter<KharchaTxEntity>

  private val __insertionAdapterOfKharchaTxEntity_1: EntityInsertionAdapter<KharchaTxEntity>

  private val __updateAdapterOfKharchaTxEntity: EntityDeletionOrUpdateAdapter<KharchaTxEntity>

  private val __preparedStmtOfDeleteById: SharedSQLiteStatement

  private val __preparedStmtOfClearAll: SharedSQLiteStatement
  init {
    this.__db = __db
    this.__insertionAdapterOfKharchaTxEntity = object :
        EntityInsertionAdapter<KharchaTxEntity>(__db) {
      protected override fun createQuery(): String =
          "INSERT OR REPLACE INTO `kharcha_transactions` (`id`,`type`,`title`,`category_id`,`amount`,`currency`,`payment_method`,`timestamp_millis`,`note`,`receipt_uri`,`recurring_id`,`sms_hash`) VALUES (?,?,?,?,?,?,?,?,?,?,?,?)"

      protected override fun bind(statement: SupportSQLiteStatement, entity: KharchaTxEntity) {
        statement.bindString(1, entity.id)
        statement.bindString(2, entity.type)
        statement.bindString(3, entity.title)
        statement.bindString(4, entity.categoryId)
        statement.bindDouble(5, entity.amount)
        statement.bindString(6, entity.currency)
        statement.bindString(7, entity.paymentMethod)
        statement.bindLong(8, entity.timestampMillis)
        statement.bindString(9, entity.note)
        val _tmpReceiptUri: String? = entity.receiptUri
        if (_tmpReceiptUri == null) {
          statement.bindNull(10)
        } else {
          statement.bindString(10, _tmpReceiptUri)
        }
        val _tmpRecurringId: String? = entity.recurringId
        if (_tmpRecurringId == null) {
          statement.bindNull(11)
        } else {
          statement.bindString(11, _tmpRecurringId)
        }
        val _tmpSmsHash: String? = entity.smsHash
        if (_tmpSmsHash == null) {
          statement.bindNull(12)
        } else {
          statement.bindString(12, _tmpSmsHash)
        }
      }
    }
    this.__insertionAdapterOfKharchaTxEntity_1 = object :
        EntityInsertionAdapter<KharchaTxEntity>(__db) {
      protected override fun createQuery(): String =
          "INSERT OR IGNORE INTO `kharcha_transactions` (`id`,`type`,`title`,`category_id`,`amount`,`currency`,`payment_method`,`timestamp_millis`,`note`,`receipt_uri`,`recurring_id`,`sms_hash`) VALUES (?,?,?,?,?,?,?,?,?,?,?,?)"

      protected override fun bind(statement: SupportSQLiteStatement, entity: KharchaTxEntity) {
        statement.bindString(1, entity.id)
        statement.bindString(2, entity.type)
        statement.bindString(3, entity.title)
        statement.bindString(4, entity.categoryId)
        statement.bindDouble(5, entity.amount)
        statement.bindString(6, entity.currency)
        statement.bindString(7, entity.paymentMethod)
        statement.bindLong(8, entity.timestampMillis)
        statement.bindString(9, entity.note)
        val _tmpReceiptUri: String? = entity.receiptUri
        if (_tmpReceiptUri == null) {
          statement.bindNull(10)
        } else {
          statement.bindString(10, _tmpReceiptUri)
        }
        val _tmpRecurringId: String? = entity.recurringId
        if (_tmpRecurringId == null) {
          statement.bindNull(11)
        } else {
          statement.bindString(11, _tmpRecurringId)
        }
        val _tmpSmsHash: String? = entity.smsHash
        if (_tmpSmsHash == null) {
          statement.bindNull(12)
        } else {
          statement.bindString(12, _tmpSmsHash)
        }
      }
    }
    this.__updateAdapterOfKharchaTxEntity = object :
        EntityDeletionOrUpdateAdapter<KharchaTxEntity>(__db) {
      protected override fun createQuery(): String =
          "UPDATE OR ABORT `kharcha_transactions` SET `id` = ?,`type` = ?,`title` = ?,`category_id` = ?,`amount` = ?,`currency` = ?,`payment_method` = ?,`timestamp_millis` = ?,`note` = ?,`receipt_uri` = ?,`recurring_id` = ?,`sms_hash` = ? WHERE `id` = ?"

      protected override fun bind(statement: SupportSQLiteStatement, entity: KharchaTxEntity) {
        statement.bindString(1, entity.id)
        statement.bindString(2, entity.type)
        statement.bindString(3, entity.title)
        statement.bindString(4, entity.categoryId)
        statement.bindDouble(5, entity.amount)
        statement.bindString(6, entity.currency)
        statement.bindString(7, entity.paymentMethod)
        statement.bindLong(8, entity.timestampMillis)
        statement.bindString(9, entity.note)
        val _tmpReceiptUri: String? = entity.receiptUri
        if (_tmpReceiptUri == null) {
          statement.bindNull(10)
        } else {
          statement.bindString(10, _tmpReceiptUri)
        }
        val _tmpRecurringId: String? = entity.recurringId
        if (_tmpRecurringId == null) {
          statement.bindNull(11)
        } else {
          statement.bindString(11, _tmpRecurringId)
        }
        val _tmpSmsHash: String? = entity.smsHash
        if (_tmpSmsHash == null) {
          statement.bindNull(12)
        } else {
          statement.bindString(12, _tmpSmsHash)
        }
        statement.bindString(13, entity.id)
      }
    }
    this.__preparedStmtOfDeleteById = object : SharedSQLiteStatement(__db) {
      public override fun createQuery(): String {
        val _query: String = "DELETE FROM kharcha_transactions WHERE id = ?"
        return _query
      }
    }
    this.__preparedStmtOfClearAll = object : SharedSQLiteStatement(__db) {
      public override fun createQuery(): String {
        val _query: String = "DELETE FROM kharcha_transactions"
        return _query
      }
    }
  }

  public override suspend fun upsert(entity: KharchaTxEntity): Unit = CoroutinesRoom.execute(__db,
      true, object : Callable<Unit> {
    public override fun call() {
      __db.beginTransaction()
      try {
        __insertionAdapterOfKharchaTxEntity.insert(entity)
        __db.setTransactionSuccessful()
      } finally {
        __db.endTransaction()
      }
    }
  })

  public override suspend fun insertAllIgnore(entities: List<KharchaTxEntity>): List<Long> =
      CoroutinesRoom.execute(__db, true, object : Callable<List<Long>> {
    public override fun call(): List<Long> {
      __db.beginTransaction()
      try {
        val _result: List<Long> =
            __insertionAdapterOfKharchaTxEntity_1.insertAndReturnIdsList(entities)
        __db.setTransactionSuccessful()
        return _result
      } finally {
        __db.endTransaction()
      }
    }
  })

  public override suspend fun update(entity: KharchaTxEntity): Unit = CoroutinesRoom.execute(__db,
      true, object : Callable<Unit> {
    public override fun call() {
      __db.beginTransaction()
      try {
        __updateAdapterOfKharchaTxEntity.handle(entity)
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

  public override fun observeAll(): Flow<List<KharchaTxEntity>> {
    val _sql: String = "SELECT * FROM kharcha_transactions ORDER BY timestamp_millis DESC"
    val _statement: RoomSQLiteQuery = acquire(_sql, 0)
    return CoroutinesRoom.createFlow(__db, false, arrayOf("kharcha_transactions"), object :
        Callable<List<KharchaTxEntity>> {
      public override fun call(): List<KharchaTxEntity> {
        val _cursor: Cursor = query(__db, _statement, false, null)
        try {
          val _cursorIndexOfId: Int = getColumnIndexOrThrow(_cursor, "id")
          val _cursorIndexOfType: Int = getColumnIndexOrThrow(_cursor, "type")
          val _cursorIndexOfTitle: Int = getColumnIndexOrThrow(_cursor, "title")
          val _cursorIndexOfCategoryId: Int = getColumnIndexOrThrow(_cursor, "category_id")
          val _cursorIndexOfAmount: Int = getColumnIndexOrThrow(_cursor, "amount")
          val _cursorIndexOfCurrency: Int = getColumnIndexOrThrow(_cursor, "currency")
          val _cursorIndexOfPaymentMethod: Int = getColumnIndexOrThrow(_cursor, "payment_method")
          val _cursorIndexOfTimestampMillis: Int = getColumnIndexOrThrow(_cursor,
              "timestamp_millis")
          val _cursorIndexOfNote: Int = getColumnIndexOrThrow(_cursor, "note")
          val _cursorIndexOfReceiptUri: Int = getColumnIndexOrThrow(_cursor, "receipt_uri")
          val _cursorIndexOfRecurringId: Int = getColumnIndexOrThrow(_cursor, "recurring_id")
          val _cursorIndexOfSmsHash: Int = getColumnIndexOrThrow(_cursor, "sms_hash")
          val _result: MutableList<KharchaTxEntity> = ArrayList<KharchaTxEntity>(_cursor.getCount())
          while (_cursor.moveToNext()) {
            val _item: KharchaTxEntity
            val _tmpId: String
            _tmpId = _cursor.getString(_cursorIndexOfId)
            val _tmpType: String
            _tmpType = _cursor.getString(_cursorIndexOfType)
            val _tmpTitle: String
            _tmpTitle = _cursor.getString(_cursorIndexOfTitle)
            val _tmpCategoryId: String
            _tmpCategoryId = _cursor.getString(_cursorIndexOfCategoryId)
            val _tmpAmount: Double
            _tmpAmount = _cursor.getDouble(_cursorIndexOfAmount)
            val _tmpCurrency: String
            _tmpCurrency = _cursor.getString(_cursorIndexOfCurrency)
            val _tmpPaymentMethod: String
            _tmpPaymentMethod = _cursor.getString(_cursorIndexOfPaymentMethod)
            val _tmpTimestampMillis: Long
            _tmpTimestampMillis = _cursor.getLong(_cursorIndexOfTimestampMillis)
            val _tmpNote: String
            _tmpNote = _cursor.getString(_cursorIndexOfNote)
            val _tmpReceiptUri: String?
            if (_cursor.isNull(_cursorIndexOfReceiptUri)) {
              _tmpReceiptUri = null
            } else {
              _tmpReceiptUri = _cursor.getString(_cursorIndexOfReceiptUri)
            }
            val _tmpRecurringId: String?
            if (_cursor.isNull(_cursorIndexOfRecurringId)) {
              _tmpRecurringId = null
            } else {
              _tmpRecurringId = _cursor.getString(_cursorIndexOfRecurringId)
            }
            val _tmpSmsHash: String?
            if (_cursor.isNull(_cursorIndexOfSmsHash)) {
              _tmpSmsHash = null
            } else {
              _tmpSmsHash = _cursor.getString(_cursorIndexOfSmsHash)
            }
            _item =
                KharchaTxEntity(_tmpId,_tmpType,_tmpTitle,_tmpCategoryId,_tmpAmount,_tmpCurrency,_tmpPaymentMethod,_tmpTimestampMillis,_tmpNote,_tmpReceiptUri,_tmpRecurringId,_tmpSmsHash)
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

  public override suspend fun getAllOnce(): List<KharchaTxEntity> {
    val _sql: String = "SELECT * FROM kharcha_transactions ORDER BY timestamp_millis DESC"
    val _statement: RoomSQLiteQuery = acquire(_sql, 0)
    val _cancellationSignal: CancellationSignal? = createCancellationSignal()
    return execute(__db, false, _cancellationSignal, object : Callable<List<KharchaTxEntity>> {
      public override fun call(): List<KharchaTxEntity> {
        val _cursor: Cursor = query(__db, _statement, false, null)
        try {
          val _cursorIndexOfId: Int = getColumnIndexOrThrow(_cursor, "id")
          val _cursorIndexOfType: Int = getColumnIndexOrThrow(_cursor, "type")
          val _cursorIndexOfTitle: Int = getColumnIndexOrThrow(_cursor, "title")
          val _cursorIndexOfCategoryId: Int = getColumnIndexOrThrow(_cursor, "category_id")
          val _cursorIndexOfAmount: Int = getColumnIndexOrThrow(_cursor, "amount")
          val _cursorIndexOfCurrency: Int = getColumnIndexOrThrow(_cursor, "currency")
          val _cursorIndexOfPaymentMethod: Int = getColumnIndexOrThrow(_cursor, "payment_method")
          val _cursorIndexOfTimestampMillis: Int = getColumnIndexOrThrow(_cursor,
              "timestamp_millis")
          val _cursorIndexOfNote: Int = getColumnIndexOrThrow(_cursor, "note")
          val _cursorIndexOfReceiptUri: Int = getColumnIndexOrThrow(_cursor, "receipt_uri")
          val _cursorIndexOfRecurringId: Int = getColumnIndexOrThrow(_cursor, "recurring_id")
          val _cursorIndexOfSmsHash: Int = getColumnIndexOrThrow(_cursor, "sms_hash")
          val _result: MutableList<KharchaTxEntity> = ArrayList<KharchaTxEntity>(_cursor.getCount())
          while (_cursor.moveToNext()) {
            val _item: KharchaTxEntity
            val _tmpId: String
            _tmpId = _cursor.getString(_cursorIndexOfId)
            val _tmpType: String
            _tmpType = _cursor.getString(_cursorIndexOfType)
            val _tmpTitle: String
            _tmpTitle = _cursor.getString(_cursorIndexOfTitle)
            val _tmpCategoryId: String
            _tmpCategoryId = _cursor.getString(_cursorIndexOfCategoryId)
            val _tmpAmount: Double
            _tmpAmount = _cursor.getDouble(_cursorIndexOfAmount)
            val _tmpCurrency: String
            _tmpCurrency = _cursor.getString(_cursorIndexOfCurrency)
            val _tmpPaymentMethod: String
            _tmpPaymentMethod = _cursor.getString(_cursorIndexOfPaymentMethod)
            val _tmpTimestampMillis: Long
            _tmpTimestampMillis = _cursor.getLong(_cursorIndexOfTimestampMillis)
            val _tmpNote: String
            _tmpNote = _cursor.getString(_cursorIndexOfNote)
            val _tmpReceiptUri: String?
            if (_cursor.isNull(_cursorIndexOfReceiptUri)) {
              _tmpReceiptUri = null
            } else {
              _tmpReceiptUri = _cursor.getString(_cursorIndexOfReceiptUri)
            }
            val _tmpRecurringId: String?
            if (_cursor.isNull(_cursorIndexOfRecurringId)) {
              _tmpRecurringId = null
            } else {
              _tmpRecurringId = _cursor.getString(_cursorIndexOfRecurringId)
            }
            val _tmpSmsHash: String?
            if (_cursor.isNull(_cursorIndexOfSmsHash)) {
              _tmpSmsHash = null
            } else {
              _tmpSmsHash = _cursor.getString(_cursorIndexOfSmsHash)
            }
            _item =
                KharchaTxEntity(_tmpId,_tmpType,_tmpTitle,_tmpCategoryId,_tmpAmount,_tmpCurrency,_tmpPaymentMethod,_tmpTimestampMillis,_tmpNote,_tmpReceiptUri,_tmpRecurringId,_tmpSmsHash)
            _result.add(_item)
          }
          return _result
        } finally {
          _cursor.close()
          _statement.release()
        }
      }
    })
  }

  public override suspend fun getById(id: String): KharchaTxEntity? {
    val _sql: String = "SELECT * FROM kharcha_transactions WHERE id = ? LIMIT 1"
    val _statement: RoomSQLiteQuery = acquire(_sql, 1)
    var _argIndex: Int = 1
    _statement.bindString(_argIndex, id)
    val _cancellationSignal: CancellationSignal? = createCancellationSignal()
    return execute(__db, false, _cancellationSignal, object : Callable<KharchaTxEntity?> {
      public override fun call(): KharchaTxEntity? {
        val _cursor: Cursor = query(__db, _statement, false, null)
        try {
          val _cursorIndexOfId: Int = getColumnIndexOrThrow(_cursor, "id")
          val _cursorIndexOfType: Int = getColumnIndexOrThrow(_cursor, "type")
          val _cursorIndexOfTitle: Int = getColumnIndexOrThrow(_cursor, "title")
          val _cursorIndexOfCategoryId: Int = getColumnIndexOrThrow(_cursor, "category_id")
          val _cursorIndexOfAmount: Int = getColumnIndexOrThrow(_cursor, "amount")
          val _cursorIndexOfCurrency: Int = getColumnIndexOrThrow(_cursor, "currency")
          val _cursorIndexOfPaymentMethod: Int = getColumnIndexOrThrow(_cursor, "payment_method")
          val _cursorIndexOfTimestampMillis: Int = getColumnIndexOrThrow(_cursor,
              "timestamp_millis")
          val _cursorIndexOfNote: Int = getColumnIndexOrThrow(_cursor, "note")
          val _cursorIndexOfReceiptUri: Int = getColumnIndexOrThrow(_cursor, "receipt_uri")
          val _cursorIndexOfRecurringId: Int = getColumnIndexOrThrow(_cursor, "recurring_id")
          val _cursorIndexOfSmsHash: Int = getColumnIndexOrThrow(_cursor, "sms_hash")
          val _result: KharchaTxEntity?
          if (_cursor.moveToFirst()) {
            val _tmpId: String
            _tmpId = _cursor.getString(_cursorIndexOfId)
            val _tmpType: String
            _tmpType = _cursor.getString(_cursorIndexOfType)
            val _tmpTitle: String
            _tmpTitle = _cursor.getString(_cursorIndexOfTitle)
            val _tmpCategoryId: String
            _tmpCategoryId = _cursor.getString(_cursorIndexOfCategoryId)
            val _tmpAmount: Double
            _tmpAmount = _cursor.getDouble(_cursorIndexOfAmount)
            val _tmpCurrency: String
            _tmpCurrency = _cursor.getString(_cursorIndexOfCurrency)
            val _tmpPaymentMethod: String
            _tmpPaymentMethod = _cursor.getString(_cursorIndexOfPaymentMethod)
            val _tmpTimestampMillis: Long
            _tmpTimestampMillis = _cursor.getLong(_cursorIndexOfTimestampMillis)
            val _tmpNote: String
            _tmpNote = _cursor.getString(_cursorIndexOfNote)
            val _tmpReceiptUri: String?
            if (_cursor.isNull(_cursorIndexOfReceiptUri)) {
              _tmpReceiptUri = null
            } else {
              _tmpReceiptUri = _cursor.getString(_cursorIndexOfReceiptUri)
            }
            val _tmpRecurringId: String?
            if (_cursor.isNull(_cursorIndexOfRecurringId)) {
              _tmpRecurringId = null
            } else {
              _tmpRecurringId = _cursor.getString(_cursorIndexOfRecurringId)
            }
            val _tmpSmsHash: String?
            if (_cursor.isNull(_cursorIndexOfSmsHash)) {
              _tmpSmsHash = null
            } else {
              _tmpSmsHash = _cursor.getString(_cursorIndexOfSmsHash)
            }
            _result =
                KharchaTxEntity(_tmpId,_tmpType,_tmpTitle,_tmpCategoryId,_tmpAmount,_tmpCurrency,_tmpPaymentMethod,_tmpTimestampMillis,_tmpNote,_tmpReceiptUri,_tmpRecurringId,_tmpSmsHash)
          } else {
            _result = null
          }
          return _result
        } finally {
          _cursor.close()
          _statement.release()
        }
      }
    })
  }

  public override suspend fun getAllSmsHashes(): List<String> {
    val _sql: String = "SELECT sms_hash FROM kharcha_transactions WHERE sms_hash IS NOT NULL"
    val _statement: RoomSQLiteQuery = acquire(_sql, 0)
    val _cancellationSignal: CancellationSignal? = createCancellationSignal()
    return execute(__db, false, _cancellationSignal, object : Callable<List<String>> {
      public override fun call(): List<String> {
        val _cursor: Cursor = query(__db, _statement, false, null)
        try {
          val _result: MutableList<String> = ArrayList<String>(_cursor.getCount())
          while (_cursor.moveToNext()) {
            val _item: String
            _item = _cursor.getString(0)
            _result.add(_item)
          }
          return _result
        } finally {
          _cursor.close()
          _statement.release()
        }
      }
    })
  }

  public companion object {
    @JvmStatic
    public fun getRequiredConverters(): List<Class<*>> = emptyList()
  }
}
