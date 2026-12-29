package com.rupeeledger.app.kharcha.`data`

import androidx.room.DatabaseConfiguration
import androidx.room.InvalidationTracker
import androidx.room.RoomDatabase
import androidx.room.RoomOpenHelper
import androidx.room.migration.AutoMigrationSpec
import androidx.room.migration.Migration
import androidx.room.util.TableInfo
import androidx.room.util.TableInfo.Companion.read
import androidx.room.util.dropFtsSyncTriggers
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import java.lang.Class
import java.util.ArrayList
import java.util.HashMap
import java.util.HashSet
import javax.`annotation`.processing.Generated
import kotlin.Any
import kotlin.Lazy
import kotlin.String
import kotlin.Suppress
import kotlin.collections.List
import kotlin.collections.Map
import kotlin.collections.MutableList
import kotlin.collections.Set

@Generated(value = ["androidx.room.RoomProcessor"])
@Suppress(names = ["UNCHECKED_CAST", "DEPRECATION", "REDUNDANT_PROJECTION"])
public class KharchaDatabase_Impl : KharchaDatabase() {
  private val _kharchaTxDao: Lazy<KharchaTxDao> = lazy {
    KharchaTxDao_Impl(this)
  }


  private val _kharchaBudgetDao: Lazy<KharchaBudgetDao> = lazy {
    KharchaBudgetDao_Impl(this)
  }


  private val _kharchaMonthHistoryDao: Lazy<KharchaMonthHistoryDao> = lazy {
    KharchaMonthHistoryDao_Impl(this)
  }


  private val _kharchaRecurringDao: Lazy<KharchaRecurringDao> = lazy {
    KharchaRecurringDao_Impl(this)
  }


  protected override fun createOpenHelper(config: DatabaseConfiguration): SupportSQLiteOpenHelper {
    val _openCallback: SupportSQLiteOpenHelper.Callback = RoomOpenHelper(config, object :
        RoomOpenHelper.Delegate(1) {
      public override fun createAllTables(db: SupportSQLiteDatabase) {
        db.execSQL("CREATE TABLE IF NOT EXISTS `kharcha_transactions` (`id` TEXT NOT NULL, `type` TEXT NOT NULL, `title` TEXT NOT NULL, `category_id` TEXT NOT NULL, `amount` REAL NOT NULL, `currency` TEXT NOT NULL, `payment_method` TEXT NOT NULL, `timestamp_millis` INTEGER NOT NULL, `note` TEXT NOT NULL, `receipt_uri` TEXT, `recurring_id` TEXT, `sms_hash` TEXT, PRIMARY KEY(`id`))")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_kharcha_transactions_timestamp_millis` ON `kharcha_transactions` (`timestamp_millis`)")
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_kharcha_transactions_sms_hash` ON `kharcha_transactions` (`sms_hash`)")
        db.execSQL("CREATE TABLE IF NOT EXISTS `kharcha_budgets` (`id` TEXT NOT NULL, `category_id` TEXT NOT NULL, `month` TEXT NOT NULL, `limit_amount` REAL NOT NULL, PRIMARY KEY(`id`))")
        db.execSQL("CREATE TABLE IF NOT EXISTS `kharcha_month_history` (`month` TEXT NOT NULL, `income` REAL NOT NULL, `expenses` REAL NOT NULL, `note` TEXT, `spent_by_day_22` REAL, PRIMARY KEY(`month`))")
        db.execSQL("CREATE TABLE IF NOT EXISTS `kharcha_recurring` (`id` TEXT NOT NULL, `title` TEXT NOT NULL, `category_id` TEXT NOT NULL, `amount` REAL NOT NULL, `day_of_month` INTEGER NOT NULL, `type` TEXT NOT NULL, PRIMARY KEY(`id`))")
        db.execSQL("CREATE TABLE IF NOT EXISTS room_master_table (id INTEGER PRIMARY KEY,identity_hash TEXT)")
        db.execSQL("INSERT OR REPLACE INTO room_master_table (id,identity_hash) VALUES(42, 'fc1e0af3c561b71435118b7bcb242175')")
      }

      public override fun dropAllTables(db: SupportSQLiteDatabase) {
        db.execSQL("DROP TABLE IF EXISTS `kharcha_transactions`")
        db.execSQL("DROP TABLE IF EXISTS `kharcha_budgets`")
        db.execSQL("DROP TABLE IF EXISTS `kharcha_month_history`")
        db.execSQL("DROP TABLE IF EXISTS `kharcha_recurring`")
        val _callbacks: List<RoomDatabase.Callback>? = mCallbacks
        if (_callbacks != null) {
          for (_callback: RoomDatabase.Callback in _callbacks) {
            _callback.onDestructiveMigration(db)
          }
        }
      }

      public override fun onCreate(db: SupportSQLiteDatabase) {
        val _callbacks: List<RoomDatabase.Callback>? = mCallbacks
        if (_callbacks != null) {
          for (_callback: RoomDatabase.Callback in _callbacks) {
            _callback.onCreate(db)
          }
        }
      }

      public override fun onOpen(db: SupportSQLiteDatabase) {
        mDatabase = db
        internalInitInvalidationTracker(db)
        val _callbacks: List<RoomDatabase.Callback>? = mCallbacks
        if (_callbacks != null) {
          for (_callback: RoomDatabase.Callback in _callbacks) {
            _callback.onOpen(db)
          }
        }
      }

      public override fun onPreMigrate(db: SupportSQLiteDatabase) {
        dropFtsSyncTriggers(db)
      }

      public override fun onPostMigrate(db: SupportSQLiteDatabase) {
      }

      public override fun onValidateSchema(db: SupportSQLiteDatabase):
          RoomOpenHelper.ValidationResult {
        val _columnsKharchaTransactions: HashMap<String, TableInfo.Column> =
            HashMap<String, TableInfo.Column>(12)
        _columnsKharchaTransactions.put("id", TableInfo.Column("id", "TEXT", true, 1, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsKharchaTransactions.put("type", TableInfo.Column("type", "TEXT", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsKharchaTransactions.put("title", TableInfo.Column("title", "TEXT", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsKharchaTransactions.put("category_id", TableInfo.Column("category_id", "TEXT", true,
            0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsKharchaTransactions.put("amount", TableInfo.Column("amount", "REAL", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsKharchaTransactions.put("currency", TableInfo.Column("currency", "TEXT", true, 0,
            null, TableInfo.CREATED_FROM_ENTITY))
        _columnsKharchaTransactions.put("payment_method", TableInfo.Column("payment_method", "TEXT",
            true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsKharchaTransactions.put("timestamp_millis", TableInfo.Column("timestamp_millis",
            "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsKharchaTransactions.put("note", TableInfo.Column("note", "TEXT", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsKharchaTransactions.put("receipt_uri", TableInfo.Column("receipt_uri", "TEXT",
            false, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsKharchaTransactions.put("recurring_id", TableInfo.Column("recurring_id", "TEXT",
            false, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsKharchaTransactions.put("sms_hash", TableInfo.Column("sms_hash", "TEXT", false, 0,
            null, TableInfo.CREATED_FROM_ENTITY))
        val _foreignKeysKharchaTransactions: HashSet<TableInfo.ForeignKey> =
            HashSet<TableInfo.ForeignKey>(0)
        val _indicesKharchaTransactions: HashSet<TableInfo.Index> = HashSet<TableInfo.Index>(2)
        _indicesKharchaTransactions.add(TableInfo.Index("index_kharcha_transactions_timestamp_millis",
            false, listOf("timestamp_millis"), listOf("ASC")))
        _indicesKharchaTransactions.add(TableInfo.Index("index_kharcha_transactions_sms_hash", true,
            listOf("sms_hash"), listOf("ASC")))
        val _infoKharchaTransactions: TableInfo = TableInfo("kharcha_transactions",
            _columnsKharchaTransactions, _foreignKeysKharchaTransactions,
            _indicesKharchaTransactions)
        val _existingKharchaTransactions: TableInfo = read(db, "kharcha_transactions")
        if (!_infoKharchaTransactions.equals(_existingKharchaTransactions)) {
          return RoomOpenHelper.ValidationResult(false, """
              |kharcha_transactions(com.rupeeledger.app.kharcha.data.KharchaTxEntity).
              | Expected:
              |""".trimMargin() + _infoKharchaTransactions + """
              |
              | Found:
              |""".trimMargin() + _existingKharchaTransactions)
        }
        val _columnsKharchaBudgets: HashMap<String, TableInfo.Column> =
            HashMap<String, TableInfo.Column>(4)
        _columnsKharchaBudgets.put("id", TableInfo.Column("id", "TEXT", true, 1, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsKharchaBudgets.put("category_id", TableInfo.Column("category_id", "TEXT", true, 0,
            null, TableInfo.CREATED_FROM_ENTITY))
        _columnsKharchaBudgets.put("month", TableInfo.Column("month", "TEXT", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsKharchaBudgets.put("limit_amount", TableInfo.Column("limit_amount", "REAL", true, 0,
            null, TableInfo.CREATED_FROM_ENTITY))
        val _foreignKeysKharchaBudgets: HashSet<TableInfo.ForeignKey> =
            HashSet<TableInfo.ForeignKey>(0)
        val _indicesKharchaBudgets: HashSet<TableInfo.Index> = HashSet<TableInfo.Index>(0)
        val _infoKharchaBudgets: TableInfo = TableInfo("kharcha_budgets", _columnsKharchaBudgets,
            _foreignKeysKharchaBudgets, _indicesKharchaBudgets)
        val _existingKharchaBudgets: TableInfo = read(db, "kharcha_budgets")
        if (!_infoKharchaBudgets.equals(_existingKharchaBudgets)) {
          return RoomOpenHelper.ValidationResult(false, """
              |kharcha_budgets(com.rupeeledger.app.kharcha.data.KharchaBudgetEntity).
              | Expected:
              |""".trimMargin() + _infoKharchaBudgets + """
              |
              | Found:
              |""".trimMargin() + _existingKharchaBudgets)
        }
        val _columnsKharchaMonthHistory: HashMap<String, TableInfo.Column> =
            HashMap<String, TableInfo.Column>(5)
        _columnsKharchaMonthHistory.put("month", TableInfo.Column("month", "TEXT", true, 1, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsKharchaMonthHistory.put("income", TableInfo.Column("income", "REAL", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsKharchaMonthHistory.put("expenses", TableInfo.Column("expenses", "REAL", true, 0,
            null, TableInfo.CREATED_FROM_ENTITY))
        _columnsKharchaMonthHistory.put("note", TableInfo.Column("note", "TEXT", false, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsKharchaMonthHistory.put("spent_by_day_22", TableInfo.Column("spent_by_day_22",
            "REAL", false, 0, null, TableInfo.CREATED_FROM_ENTITY))
        val _foreignKeysKharchaMonthHistory: HashSet<TableInfo.ForeignKey> =
            HashSet<TableInfo.ForeignKey>(0)
        val _indicesKharchaMonthHistory: HashSet<TableInfo.Index> = HashSet<TableInfo.Index>(0)
        val _infoKharchaMonthHistory: TableInfo = TableInfo("kharcha_month_history",
            _columnsKharchaMonthHistory, _foreignKeysKharchaMonthHistory,
            _indicesKharchaMonthHistory)
        val _existingKharchaMonthHistory: TableInfo = read(db, "kharcha_month_history")
        if (!_infoKharchaMonthHistory.equals(_existingKharchaMonthHistory)) {
          return RoomOpenHelper.ValidationResult(false, """
              |kharcha_month_history(com.rupeeledger.app.kharcha.data.KharchaMonthHistoryEntity).
              | Expected:
              |""".trimMargin() + _infoKharchaMonthHistory + """
              |
              | Found:
              |""".trimMargin() + _existingKharchaMonthHistory)
        }
        val _columnsKharchaRecurring: HashMap<String, TableInfo.Column> =
            HashMap<String, TableInfo.Column>(6)
        _columnsKharchaRecurring.put("id", TableInfo.Column("id", "TEXT", true, 1, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsKharchaRecurring.put("title", TableInfo.Column("title", "TEXT", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsKharchaRecurring.put("category_id", TableInfo.Column("category_id", "TEXT", true, 0,
            null, TableInfo.CREATED_FROM_ENTITY))
        _columnsKharchaRecurring.put("amount", TableInfo.Column("amount", "REAL", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsKharchaRecurring.put("day_of_month", TableInfo.Column("day_of_month", "INTEGER",
            true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsKharchaRecurring.put("type", TableInfo.Column("type", "TEXT", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        val _foreignKeysKharchaRecurring: HashSet<TableInfo.ForeignKey> =
            HashSet<TableInfo.ForeignKey>(0)
        val _indicesKharchaRecurring: HashSet<TableInfo.Index> = HashSet<TableInfo.Index>(0)
        val _infoKharchaRecurring: TableInfo = TableInfo("kharcha_recurring",
            _columnsKharchaRecurring, _foreignKeysKharchaRecurring, _indicesKharchaRecurring)
        val _existingKharchaRecurring: TableInfo = read(db, "kharcha_recurring")
        if (!_infoKharchaRecurring.equals(_existingKharchaRecurring)) {
          return RoomOpenHelper.ValidationResult(false, """
              |kharcha_recurring(com.rupeeledger.app.kharcha.data.KharchaRecurringEntity).
              | Expected:
              |""".trimMargin() + _infoKharchaRecurring + """
              |
              | Found:
              |""".trimMargin() + _existingKharchaRecurring)
        }
        return RoomOpenHelper.ValidationResult(true, null)
      }
    }, "fc1e0af3c561b71435118b7bcb242175", "b5649fdfddd7f50c04a33d16b002de58")
    val _sqliteConfig: SupportSQLiteOpenHelper.Configuration =
        SupportSQLiteOpenHelper.Configuration.builder(config.context).name(config.name).callback(_openCallback).build()
    val _helper: SupportSQLiteOpenHelper = config.sqliteOpenHelperFactory.create(_sqliteConfig)
    return _helper
  }

  protected override fun createInvalidationTracker(): InvalidationTracker {
    val _shadowTablesMap: HashMap<String, String> = HashMap<String, String>(0)
    val _viewTables: HashMap<String, Set<String>> = HashMap<String, Set<String>>(0)
    return InvalidationTracker(this, _shadowTablesMap, _viewTables,
        "kharcha_transactions","kharcha_budgets","kharcha_month_history","kharcha_recurring")
  }

  public override fun clearAllTables() {
    super.assertNotMainThread()
    val _db: SupportSQLiteDatabase = super.openHelper.writableDatabase
    try {
      super.beginTransaction()
      _db.execSQL("DELETE FROM `kharcha_transactions`")
      _db.execSQL("DELETE FROM `kharcha_budgets`")
      _db.execSQL("DELETE FROM `kharcha_month_history`")
      _db.execSQL("DELETE FROM `kharcha_recurring`")
      super.setTransactionSuccessful()
    } finally {
      super.endTransaction()
      _db.query("PRAGMA wal_checkpoint(FULL)").close()
      if (!_db.inTransaction()) {
        _db.execSQL("VACUUM")
      }
    }
  }

  protected override fun getRequiredTypeConverters(): Map<Class<out Any>, List<Class<out Any>>> {
    val _typeConvertersMap: HashMap<Class<out Any>, List<Class<out Any>>> =
        HashMap<Class<out Any>, List<Class<out Any>>>()
    _typeConvertersMap.put(KharchaTxDao::class.java, KharchaTxDao_Impl.getRequiredConverters())
    _typeConvertersMap.put(KharchaBudgetDao::class.java,
        KharchaBudgetDao_Impl.getRequiredConverters())
    _typeConvertersMap.put(KharchaMonthHistoryDao::class.java,
        KharchaMonthHistoryDao_Impl.getRequiredConverters())
    _typeConvertersMap.put(KharchaRecurringDao::class.java,
        KharchaRecurringDao_Impl.getRequiredConverters())
    return _typeConvertersMap
  }

  public override fun getRequiredAutoMigrationSpecs(): Set<Class<out AutoMigrationSpec>> {
    val _autoMigrationSpecsSet: HashSet<Class<out AutoMigrationSpec>> =
        HashSet<Class<out AutoMigrationSpec>>()
    return _autoMigrationSpecsSet
  }

  public override
      fun getAutoMigrations(autoMigrationSpecs: Map<Class<out AutoMigrationSpec>, AutoMigrationSpec>):
      List<Migration> {
    val _autoMigrations: MutableList<Migration> = ArrayList<Migration>()
    return _autoMigrations
  }

  public override fun txDao(): KharchaTxDao = _kharchaTxDao.value

  public override fun budgetDao(): KharchaBudgetDao = _kharchaBudgetDao.value

  public override fun monthHistoryDao(): KharchaMonthHistoryDao = _kharchaMonthHistoryDao.value

  public override fun recurringDao(): KharchaRecurringDao = _kharchaRecurringDao.value
}
