package com.karta.budget.data.local;

import androidx.annotation.NonNull;
import androidx.room.DatabaseConfiguration;
import androidx.room.InvalidationTracker;
import androidx.room.RoomDatabase;
import androidx.room.RoomOpenHelper;
import androidx.room.migration.AutoMigrationSpec;
import androidx.room.migration.Migration;
import androidx.room.util.DBUtil;
import androidx.room.util.TableInfo;
import androidx.sqlite.db.SupportSQLiteDatabase;
import androidx.sqlite.db.SupportSQLiteOpenHelper;
import com.karta.budget.data.local.dao.CardDao;
import com.karta.budget.data.local.dao.CardDao_Impl;
import com.karta.budget.data.local.dao.CashDao;
import com.karta.budget.data.local.dao.CashDao_Impl;
import com.karta.budget.data.local.dao.EWalletDao;
import com.karta.budget.data.local.dao.EWalletDao_Impl;
import com.karta.budget.data.local.dao.ExpenseDao;
import com.karta.budget.data.local.dao.ExpenseDao_Impl;
import com.karta.budget.data.local.dao.SplitDao;
import com.karta.budget.data.local.dao.SplitDao_Impl;
import com.karta.budget.data.local.dao.SubscriptionDao;
import com.karta.budget.data.local.dao.SubscriptionDao_Impl;
import com.karta.budget.data.local.dao.TransferDao;
import com.karta.budget.data.local.dao.TransferDao_Impl;
import com.karta.budget.data.local.dao.WalletAdjustmentDao;
import com.karta.budget.data.local.dao.WalletAdjustmentDao_Impl;
import com.karta.budget.data.local.dao.WishlistDao;
import com.karta.budget.data.local.dao.WishlistDao_Impl;
import java.lang.Class;
import java.lang.Override;
import java.lang.String;
import java.lang.SuppressWarnings;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.annotation.processing.Generated;

@Generated("androidx.room.RoomProcessor")
@SuppressWarnings({"unchecked", "deprecation"})
public final class AppDatabase_Impl extends AppDatabase {
  private volatile CardDao _cardDao;

  private volatile EWalletDao _eWalletDao;

  private volatile ExpenseDao _expenseDao;

  private volatile SubscriptionDao _subscriptionDao;

  private volatile CashDao _cashDao;

  private volatile TransferDao _transferDao;

  private volatile WishlistDao _wishlistDao;

  private volatile SplitDao _splitDao;

  private volatile WalletAdjustmentDao _walletAdjustmentDao;

  @Override
  @NonNull
  protected SupportSQLiteOpenHelper createOpenHelper(@NonNull final DatabaseConfiguration config) {
    final SupportSQLiteOpenHelper.Callback _openCallback = new RoomOpenHelper(config, new RoomOpenHelper.Delegate(11) {
      @Override
      public void createAllTables(@NonNull final SupportSQLiteDatabase db) {
        db.execSQL("CREATE TABLE IF NOT EXISTS `cards` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `cardName` TEXT NOT NULL, `lastFourDigits` TEXT NOT NULL, `spendingLimit` REAL NOT NULL, `accentHex` TEXT NOT NULL, `expirationDate` TEXT NOT NULL, `cardType` TEXT NOT NULL, `cutOffDay` INTEGER, `dueDay` INTEGER, `updatedAt` INTEGER NOT NULL, `isDeleted` INTEGER NOT NULL, `customColorStartHex` TEXT, `customColorEndHex` TEXT, `useCustomColor` INTEGER NOT NULL)");
        db.execSQL("CREATE TABLE IF NOT EXISTS `ewallets` (`id` TEXT NOT NULL, `provider` TEXT NOT NULL, `label` TEXT, `balance` REAL NOT NULL, `createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, `isDeleted` INTEGER NOT NULL, `customColorStartHex` TEXT, `customColorEndHex` TEXT, `useCustomColor` INTEGER NOT NULL, PRIMARY KEY(`id`))");
        db.execSQL("CREATE TABLE IF NOT EXISTS `expenses` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `title` TEXT NOT NULL, `amount` REAL NOT NULL, `category` TEXT NOT NULL, `timestamp` INTEGER NOT NULL, `cardId` INTEGER, `eWalletId` TEXT, `customCategoryLabel` TEXT, `updatedAt` INTEGER NOT NULL, `isDeleted` INTEGER NOT NULL, FOREIGN KEY(`cardId`) REFERENCES `cards`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL , FOREIGN KEY(`eWalletId`) REFERENCES `ewallets`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL )");
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_expenses_cardId` ON `expenses` (`cardId`)");
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_expenses_eWalletId` ON `expenses` (`eWalletId`)");
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_expenses_timestamp` ON `expenses` (`timestamp`)");
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_expenses_category` ON `expenses` (`category`)");
        db.execSQL("CREATE TABLE IF NOT EXISTS `subscriptions` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `serviceName` TEXT NOT NULL, `amount` REAL NOT NULL, `billingCycle` TEXT NOT NULL, `nextBillingTimestamp` INTEGER NOT NULL, `reminderDaysBefore` INTEGER NOT NULL, `cardId` INTEGER, `eWalletId` TEXT, `customIntervalDays` INTEGER, `updatedAt` INTEGER NOT NULL, `isDeleted` INTEGER NOT NULL, FOREIGN KEY(`cardId`) REFERENCES `cards`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL , FOREIGN KEY(`eWalletId`) REFERENCES `ewallets`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL )");
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_subscriptions_cardId` ON `subscriptions` (`cardId`)");
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_subscriptions_eWalletId` ON `subscriptions` (`eWalletId`)");
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_subscriptions_nextBillingTimestamp` ON `subscriptions` (`nextBillingTimestamp`)");
        db.execSQL("CREATE TABLE IF NOT EXISTS `cash_entries` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `amount` REAL NOT NULL, `source` TEXT, `timestamp` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, `isDeleted` INTEGER NOT NULL)");
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_cash_entries_timestamp` ON `cash_entries` (`timestamp`)");
        db.execSQL("CREATE TABLE IF NOT EXISTS `transfers` (`id` TEXT NOT NULL, `fromType` TEXT NOT NULL, `fromId` TEXT, `toType` TEXT NOT NULL, `toId` TEXT, `amount` REAL NOT NULL, `feeAmount` REAL NOT NULL, `note` TEXT, `createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, `isDeleted` INTEGER NOT NULL, PRIMARY KEY(`id`))");
        db.execSQL("CREATE TABLE IF NOT EXISTS `wishlist` (`id` TEXT NOT NULL, `itemName` TEXT NOT NULL, `price` REAL NOT NULL, `category` TEXT NOT NULL, `status` TEXT NOT NULL, `unlockAt` INTEGER NOT NULL, `reasonTag` TEXT, `createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, `isDeleted` INTEGER NOT NULL, PRIMARY KEY(`id`))");
        db.execSQL("CREATE TABLE IF NOT EXISTS `splits` (`id` TEXT NOT NULL, `expenseId` INTEGER NOT NULL, `personName` TEXT NOT NULL, `owedAmount` REAL NOT NULL, `isPaid` INTEGER NOT NULL, `paidToType` TEXT, `paidToId` TEXT, `createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, `isDeleted` INTEGER NOT NULL, PRIMARY KEY(`id`))");
        db.execSQL("CREATE TABLE IF NOT EXISTS `wallet_adjustments` (`id` TEXT NOT NULL, `accountType` TEXT NOT NULL, `accountId` TEXT NOT NULL, `amountDelta` REAL NOT NULL, `title` TEXT NOT NULL, `timestamp` INTEGER NOT NULL, PRIMARY KEY(`id`))");
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_wallet_adjustments_accountType_accountId` ON `wallet_adjustments` (`accountType`, `accountId`)");
        db.execSQL("CREATE TABLE IF NOT EXISTS room_master_table (id INTEGER PRIMARY KEY,identity_hash TEXT)");
        db.execSQL("INSERT OR REPLACE INTO room_master_table (id,identity_hash) VALUES(42, '8eec6cd22246d19b723e239d1046c80d')");
      }

      @Override
      public void dropAllTables(@NonNull final SupportSQLiteDatabase db) {
        db.execSQL("DROP TABLE IF EXISTS `cards`");
        db.execSQL("DROP TABLE IF EXISTS `ewallets`");
        db.execSQL("DROP TABLE IF EXISTS `expenses`");
        db.execSQL("DROP TABLE IF EXISTS `subscriptions`");
        db.execSQL("DROP TABLE IF EXISTS `cash_entries`");
        db.execSQL("DROP TABLE IF EXISTS `transfers`");
        db.execSQL("DROP TABLE IF EXISTS `wishlist`");
        db.execSQL("DROP TABLE IF EXISTS `splits`");
        db.execSQL("DROP TABLE IF EXISTS `wallet_adjustments`");
        final List<? extends RoomDatabase.Callback> _callbacks = mCallbacks;
        if (_callbacks != null) {
          for (RoomDatabase.Callback _callback : _callbacks) {
            _callback.onDestructiveMigration(db);
          }
        }
      }

      @Override
      public void onCreate(@NonNull final SupportSQLiteDatabase db) {
        final List<? extends RoomDatabase.Callback> _callbacks = mCallbacks;
        if (_callbacks != null) {
          for (RoomDatabase.Callback _callback : _callbacks) {
            _callback.onCreate(db);
          }
        }
      }

      @Override
      public void onOpen(@NonNull final SupportSQLiteDatabase db) {
        mDatabase = db;
        db.execSQL("PRAGMA foreign_keys = ON");
        internalInitInvalidationTracker(db);
        final List<? extends RoomDatabase.Callback> _callbacks = mCallbacks;
        if (_callbacks != null) {
          for (RoomDatabase.Callback _callback : _callbacks) {
            _callback.onOpen(db);
          }
        }
      }

      @Override
      public void onPreMigrate(@NonNull final SupportSQLiteDatabase db) {
        DBUtil.dropFtsSyncTriggers(db);
      }

      @Override
      public void onPostMigrate(@NonNull final SupportSQLiteDatabase db) {
      }

      @Override
      @NonNull
      public RoomOpenHelper.ValidationResult onValidateSchema(
          @NonNull final SupportSQLiteDatabase db) {
        final HashMap<String, TableInfo.Column> _columnsCards = new HashMap<String, TableInfo.Column>(14);
        _columnsCards.put("id", new TableInfo.Column("id", "INTEGER", true, 1, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsCards.put("cardName", new TableInfo.Column("cardName", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsCards.put("lastFourDigits", new TableInfo.Column("lastFourDigits", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsCards.put("spendingLimit", new TableInfo.Column("spendingLimit", "REAL", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsCards.put("accentHex", new TableInfo.Column("accentHex", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsCards.put("expirationDate", new TableInfo.Column("expirationDate", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsCards.put("cardType", new TableInfo.Column("cardType", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsCards.put("cutOffDay", new TableInfo.Column("cutOffDay", "INTEGER", false, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsCards.put("dueDay", new TableInfo.Column("dueDay", "INTEGER", false, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsCards.put("updatedAt", new TableInfo.Column("updatedAt", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsCards.put("isDeleted", new TableInfo.Column("isDeleted", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsCards.put("customColorStartHex", new TableInfo.Column("customColorStartHex", "TEXT", false, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsCards.put("customColorEndHex", new TableInfo.Column("customColorEndHex", "TEXT", false, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsCards.put("useCustomColor", new TableInfo.Column("useCustomColor", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        final HashSet<TableInfo.ForeignKey> _foreignKeysCards = new HashSet<TableInfo.ForeignKey>(0);
        final HashSet<TableInfo.Index> _indicesCards = new HashSet<TableInfo.Index>(0);
        final TableInfo _infoCards = new TableInfo("cards", _columnsCards, _foreignKeysCards, _indicesCards);
        final TableInfo _existingCards = TableInfo.read(db, "cards");
        if (!_infoCards.equals(_existingCards)) {
          return new RoomOpenHelper.ValidationResult(false, "cards(com.karta.budget.data.local.entity.CardEntity).\n"
                  + " Expected:\n" + _infoCards + "\n"
                  + " Found:\n" + _existingCards);
        }
        final HashMap<String, TableInfo.Column> _columnsEwallets = new HashMap<String, TableInfo.Column>(10);
        _columnsEwallets.put("id", new TableInfo.Column("id", "TEXT", true, 1, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsEwallets.put("provider", new TableInfo.Column("provider", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsEwallets.put("label", new TableInfo.Column("label", "TEXT", false, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsEwallets.put("balance", new TableInfo.Column("balance", "REAL", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsEwallets.put("createdAt", new TableInfo.Column("createdAt", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsEwallets.put("updatedAt", new TableInfo.Column("updatedAt", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsEwallets.put("isDeleted", new TableInfo.Column("isDeleted", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsEwallets.put("customColorStartHex", new TableInfo.Column("customColorStartHex", "TEXT", false, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsEwallets.put("customColorEndHex", new TableInfo.Column("customColorEndHex", "TEXT", false, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsEwallets.put("useCustomColor", new TableInfo.Column("useCustomColor", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        final HashSet<TableInfo.ForeignKey> _foreignKeysEwallets = new HashSet<TableInfo.ForeignKey>(0);
        final HashSet<TableInfo.Index> _indicesEwallets = new HashSet<TableInfo.Index>(0);
        final TableInfo _infoEwallets = new TableInfo("ewallets", _columnsEwallets, _foreignKeysEwallets, _indicesEwallets);
        final TableInfo _existingEwallets = TableInfo.read(db, "ewallets");
        if (!_infoEwallets.equals(_existingEwallets)) {
          return new RoomOpenHelper.ValidationResult(false, "ewallets(com.karta.budget.data.local.entity.EWalletEntity).\n"
                  + " Expected:\n" + _infoEwallets + "\n"
                  + " Found:\n" + _existingEwallets);
        }
        final HashMap<String, TableInfo.Column> _columnsExpenses = new HashMap<String, TableInfo.Column>(10);
        _columnsExpenses.put("id", new TableInfo.Column("id", "INTEGER", true, 1, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsExpenses.put("title", new TableInfo.Column("title", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsExpenses.put("amount", new TableInfo.Column("amount", "REAL", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsExpenses.put("category", new TableInfo.Column("category", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsExpenses.put("timestamp", new TableInfo.Column("timestamp", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsExpenses.put("cardId", new TableInfo.Column("cardId", "INTEGER", false, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsExpenses.put("eWalletId", new TableInfo.Column("eWalletId", "TEXT", false, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsExpenses.put("customCategoryLabel", new TableInfo.Column("customCategoryLabel", "TEXT", false, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsExpenses.put("updatedAt", new TableInfo.Column("updatedAt", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsExpenses.put("isDeleted", new TableInfo.Column("isDeleted", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        final HashSet<TableInfo.ForeignKey> _foreignKeysExpenses = new HashSet<TableInfo.ForeignKey>(2);
        _foreignKeysExpenses.add(new TableInfo.ForeignKey("cards", "SET NULL", "NO ACTION", Arrays.asList("cardId"), Arrays.asList("id")));
        _foreignKeysExpenses.add(new TableInfo.ForeignKey("ewallets", "SET NULL", "NO ACTION", Arrays.asList("eWalletId"), Arrays.asList("id")));
        final HashSet<TableInfo.Index> _indicesExpenses = new HashSet<TableInfo.Index>(4);
        _indicesExpenses.add(new TableInfo.Index("index_expenses_cardId", false, Arrays.asList("cardId"), Arrays.asList("ASC")));
        _indicesExpenses.add(new TableInfo.Index("index_expenses_eWalletId", false, Arrays.asList("eWalletId"), Arrays.asList("ASC")));
        _indicesExpenses.add(new TableInfo.Index("index_expenses_timestamp", false, Arrays.asList("timestamp"), Arrays.asList("ASC")));
        _indicesExpenses.add(new TableInfo.Index("index_expenses_category", false, Arrays.asList("category"), Arrays.asList("ASC")));
        final TableInfo _infoExpenses = new TableInfo("expenses", _columnsExpenses, _foreignKeysExpenses, _indicesExpenses);
        final TableInfo _existingExpenses = TableInfo.read(db, "expenses");
        if (!_infoExpenses.equals(_existingExpenses)) {
          return new RoomOpenHelper.ValidationResult(false, "expenses(com.karta.budget.data.local.entity.ExpenseEntity).\n"
                  + " Expected:\n" + _infoExpenses + "\n"
                  + " Found:\n" + _existingExpenses);
        }
        final HashMap<String, TableInfo.Column> _columnsSubscriptions = new HashMap<String, TableInfo.Column>(11);
        _columnsSubscriptions.put("id", new TableInfo.Column("id", "INTEGER", true, 1, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsSubscriptions.put("serviceName", new TableInfo.Column("serviceName", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsSubscriptions.put("amount", new TableInfo.Column("amount", "REAL", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsSubscriptions.put("billingCycle", new TableInfo.Column("billingCycle", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsSubscriptions.put("nextBillingTimestamp", new TableInfo.Column("nextBillingTimestamp", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsSubscriptions.put("reminderDaysBefore", new TableInfo.Column("reminderDaysBefore", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsSubscriptions.put("cardId", new TableInfo.Column("cardId", "INTEGER", false, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsSubscriptions.put("eWalletId", new TableInfo.Column("eWalletId", "TEXT", false, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsSubscriptions.put("customIntervalDays", new TableInfo.Column("customIntervalDays", "INTEGER", false, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsSubscriptions.put("updatedAt", new TableInfo.Column("updatedAt", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsSubscriptions.put("isDeleted", new TableInfo.Column("isDeleted", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        final HashSet<TableInfo.ForeignKey> _foreignKeysSubscriptions = new HashSet<TableInfo.ForeignKey>(2);
        _foreignKeysSubscriptions.add(new TableInfo.ForeignKey("cards", "SET NULL", "NO ACTION", Arrays.asList("cardId"), Arrays.asList("id")));
        _foreignKeysSubscriptions.add(new TableInfo.ForeignKey("ewallets", "SET NULL", "NO ACTION", Arrays.asList("eWalletId"), Arrays.asList("id")));
        final HashSet<TableInfo.Index> _indicesSubscriptions = new HashSet<TableInfo.Index>(3);
        _indicesSubscriptions.add(new TableInfo.Index("index_subscriptions_cardId", false, Arrays.asList("cardId"), Arrays.asList("ASC")));
        _indicesSubscriptions.add(new TableInfo.Index("index_subscriptions_eWalletId", false, Arrays.asList("eWalletId"), Arrays.asList("ASC")));
        _indicesSubscriptions.add(new TableInfo.Index("index_subscriptions_nextBillingTimestamp", false, Arrays.asList("nextBillingTimestamp"), Arrays.asList("ASC")));
        final TableInfo _infoSubscriptions = new TableInfo("subscriptions", _columnsSubscriptions, _foreignKeysSubscriptions, _indicesSubscriptions);
        final TableInfo _existingSubscriptions = TableInfo.read(db, "subscriptions");
        if (!_infoSubscriptions.equals(_existingSubscriptions)) {
          return new RoomOpenHelper.ValidationResult(false, "subscriptions(com.karta.budget.data.local.entity.SubscriptionEntity).\n"
                  + " Expected:\n" + _infoSubscriptions + "\n"
                  + " Found:\n" + _existingSubscriptions);
        }
        final HashMap<String, TableInfo.Column> _columnsCashEntries = new HashMap<String, TableInfo.Column>(6);
        _columnsCashEntries.put("id", new TableInfo.Column("id", "INTEGER", true, 1, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsCashEntries.put("amount", new TableInfo.Column("amount", "REAL", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsCashEntries.put("source", new TableInfo.Column("source", "TEXT", false, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsCashEntries.put("timestamp", new TableInfo.Column("timestamp", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsCashEntries.put("updatedAt", new TableInfo.Column("updatedAt", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsCashEntries.put("isDeleted", new TableInfo.Column("isDeleted", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        final HashSet<TableInfo.ForeignKey> _foreignKeysCashEntries = new HashSet<TableInfo.ForeignKey>(0);
        final HashSet<TableInfo.Index> _indicesCashEntries = new HashSet<TableInfo.Index>(1);
        _indicesCashEntries.add(new TableInfo.Index("index_cash_entries_timestamp", false, Arrays.asList("timestamp"), Arrays.asList("ASC")));
        final TableInfo _infoCashEntries = new TableInfo("cash_entries", _columnsCashEntries, _foreignKeysCashEntries, _indicesCashEntries);
        final TableInfo _existingCashEntries = TableInfo.read(db, "cash_entries");
        if (!_infoCashEntries.equals(_existingCashEntries)) {
          return new RoomOpenHelper.ValidationResult(false, "cash_entries(com.karta.budget.data.local.entity.CashEntryEntity).\n"
                  + " Expected:\n" + _infoCashEntries + "\n"
                  + " Found:\n" + _existingCashEntries);
        }
        final HashMap<String, TableInfo.Column> _columnsTransfers = new HashMap<String, TableInfo.Column>(11);
        _columnsTransfers.put("id", new TableInfo.Column("id", "TEXT", true, 1, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsTransfers.put("fromType", new TableInfo.Column("fromType", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsTransfers.put("fromId", new TableInfo.Column("fromId", "TEXT", false, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsTransfers.put("toType", new TableInfo.Column("toType", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsTransfers.put("toId", new TableInfo.Column("toId", "TEXT", false, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsTransfers.put("amount", new TableInfo.Column("amount", "REAL", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsTransfers.put("feeAmount", new TableInfo.Column("feeAmount", "REAL", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsTransfers.put("note", new TableInfo.Column("note", "TEXT", false, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsTransfers.put("createdAt", new TableInfo.Column("createdAt", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsTransfers.put("updatedAt", new TableInfo.Column("updatedAt", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsTransfers.put("isDeleted", new TableInfo.Column("isDeleted", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        final HashSet<TableInfo.ForeignKey> _foreignKeysTransfers = new HashSet<TableInfo.ForeignKey>(0);
        final HashSet<TableInfo.Index> _indicesTransfers = new HashSet<TableInfo.Index>(0);
        final TableInfo _infoTransfers = new TableInfo("transfers", _columnsTransfers, _foreignKeysTransfers, _indicesTransfers);
        final TableInfo _existingTransfers = TableInfo.read(db, "transfers");
        if (!_infoTransfers.equals(_existingTransfers)) {
          return new RoomOpenHelper.ValidationResult(false, "transfers(com.karta.budget.data.local.entity.TransferEntity).\n"
                  + " Expected:\n" + _infoTransfers + "\n"
                  + " Found:\n" + _existingTransfers);
        }
        final HashMap<String, TableInfo.Column> _columnsWishlist = new HashMap<String, TableInfo.Column>(10);
        _columnsWishlist.put("id", new TableInfo.Column("id", "TEXT", true, 1, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsWishlist.put("itemName", new TableInfo.Column("itemName", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsWishlist.put("price", new TableInfo.Column("price", "REAL", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsWishlist.put("category", new TableInfo.Column("category", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsWishlist.put("status", new TableInfo.Column("status", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsWishlist.put("unlockAt", new TableInfo.Column("unlockAt", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsWishlist.put("reasonTag", new TableInfo.Column("reasonTag", "TEXT", false, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsWishlist.put("createdAt", new TableInfo.Column("createdAt", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsWishlist.put("updatedAt", new TableInfo.Column("updatedAt", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsWishlist.put("isDeleted", new TableInfo.Column("isDeleted", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        final HashSet<TableInfo.ForeignKey> _foreignKeysWishlist = new HashSet<TableInfo.ForeignKey>(0);
        final HashSet<TableInfo.Index> _indicesWishlist = new HashSet<TableInfo.Index>(0);
        final TableInfo _infoWishlist = new TableInfo("wishlist", _columnsWishlist, _foreignKeysWishlist, _indicesWishlist);
        final TableInfo _existingWishlist = TableInfo.read(db, "wishlist");
        if (!_infoWishlist.equals(_existingWishlist)) {
          return new RoomOpenHelper.ValidationResult(false, "wishlist(com.karta.budget.data.local.entity.WishlistEntity).\n"
                  + " Expected:\n" + _infoWishlist + "\n"
                  + " Found:\n" + _existingWishlist);
        }
        final HashMap<String, TableInfo.Column> _columnsSplits = new HashMap<String, TableInfo.Column>(10);
        _columnsSplits.put("id", new TableInfo.Column("id", "TEXT", true, 1, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsSplits.put("expenseId", new TableInfo.Column("expenseId", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsSplits.put("personName", new TableInfo.Column("personName", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsSplits.put("owedAmount", new TableInfo.Column("owedAmount", "REAL", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsSplits.put("isPaid", new TableInfo.Column("isPaid", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsSplits.put("paidToType", new TableInfo.Column("paidToType", "TEXT", false, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsSplits.put("paidToId", new TableInfo.Column("paidToId", "TEXT", false, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsSplits.put("createdAt", new TableInfo.Column("createdAt", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsSplits.put("updatedAt", new TableInfo.Column("updatedAt", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsSplits.put("isDeleted", new TableInfo.Column("isDeleted", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        final HashSet<TableInfo.ForeignKey> _foreignKeysSplits = new HashSet<TableInfo.ForeignKey>(0);
        final HashSet<TableInfo.Index> _indicesSplits = new HashSet<TableInfo.Index>(0);
        final TableInfo _infoSplits = new TableInfo("splits", _columnsSplits, _foreignKeysSplits, _indicesSplits);
        final TableInfo _existingSplits = TableInfo.read(db, "splits");
        if (!_infoSplits.equals(_existingSplits)) {
          return new RoomOpenHelper.ValidationResult(false, "splits(com.karta.budget.data.local.entity.SplitEntity).\n"
                  + " Expected:\n" + _infoSplits + "\n"
                  + " Found:\n" + _existingSplits);
        }
        final HashMap<String, TableInfo.Column> _columnsWalletAdjustments = new HashMap<String, TableInfo.Column>(6);
        _columnsWalletAdjustments.put("id", new TableInfo.Column("id", "TEXT", true, 1, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsWalletAdjustments.put("accountType", new TableInfo.Column("accountType", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsWalletAdjustments.put("accountId", new TableInfo.Column("accountId", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsWalletAdjustments.put("amountDelta", new TableInfo.Column("amountDelta", "REAL", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsWalletAdjustments.put("title", new TableInfo.Column("title", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsWalletAdjustments.put("timestamp", new TableInfo.Column("timestamp", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        final HashSet<TableInfo.ForeignKey> _foreignKeysWalletAdjustments = new HashSet<TableInfo.ForeignKey>(0);
        final HashSet<TableInfo.Index> _indicesWalletAdjustments = new HashSet<TableInfo.Index>(1);
        _indicesWalletAdjustments.add(new TableInfo.Index("index_wallet_adjustments_accountType_accountId", false, Arrays.asList("accountType", "accountId"), Arrays.asList("ASC", "ASC")));
        final TableInfo _infoWalletAdjustments = new TableInfo("wallet_adjustments", _columnsWalletAdjustments, _foreignKeysWalletAdjustments, _indicesWalletAdjustments);
        final TableInfo _existingWalletAdjustments = TableInfo.read(db, "wallet_adjustments");
        if (!_infoWalletAdjustments.equals(_existingWalletAdjustments)) {
          return new RoomOpenHelper.ValidationResult(false, "wallet_adjustments(com.karta.budget.data.local.entity.WalletAdjustmentEntity).\n"
                  + " Expected:\n" + _infoWalletAdjustments + "\n"
                  + " Found:\n" + _existingWalletAdjustments);
        }
        return new RoomOpenHelper.ValidationResult(true, null);
      }
    }, "8eec6cd22246d19b723e239d1046c80d", "48e51d1e2d8812242a9061e71cc248c9");
    final SupportSQLiteOpenHelper.Configuration _sqliteConfig = SupportSQLiteOpenHelper.Configuration.builder(config.context).name(config.name).callback(_openCallback).build();
    final SupportSQLiteOpenHelper _helper = config.sqliteOpenHelperFactory.create(_sqliteConfig);
    return _helper;
  }

  @Override
  @NonNull
  protected InvalidationTracker createInvalidationTracker() {
    final HashMap<String, String> _shadowTablesMap = new HashMap<String, String>(0);
    final HashMap<String, Set<String>> _viewTables = new HashMap<String, Set<String>>(0);
    return new InvalidationTracker(this, _shadowTablesMap, _viewTables, "cards","ewallets","expenses","subscriptions","cash_entries","transfers","wishlist","splits","wallet_adjustments");
  }

  @Override
  public void clearAllTables() {
    super.assertNotMainThread();
    final SupportSQLiteDatabase _db = super.getOpenHelper().getWritableDatabase();
    final boolean _supportsDeferForeignKeys = android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.LOLLIPOP;
    try {
      if (!_supportsDeferForeignKeys) {
        _db.execSQL("PRAGMA foreign_keys = FALSE");
      }
      super.beginTransaction();
      if (_supportsDeferForeignKeys) {
        _db.execSQL("PRAGMA defer_foreign_keys = TRUE");
      }
      _db.execSQL("DELETE FROM `cards`");
      _db.execSQL("DELETE FROM `ewallets`");
      _db.execSQL("DELETE FROM `expenses`");
      _db.execSQL("DELETE FROM `subscriptions`");
      _db.execSQL("DELETE FROM `cash_entries`");
      _db.execSQL("DELETE FROM `transfers`");
      _db.execSQL("DELETE FROM `wishlist`");
      _db.execSQL("DELETE FROM `splits`");
      _db.execSQL("DELETE FROM `wallet_adjustments`");
      super.setTransactionSuccessful();
    } finally {
      super.endTransaction();
      if (!_supportsDeferForeignKeys) {
        _db.execSQL("PRAGMA foreign_keys = TRUE");
      }
      _db.query("PRAGMA wal_checkpoint(FULL)").close();
      if (!_db.inTransaction()) {
        _db.execSQL("VACUUM");
      }
    }
  }

  @Override
  @NonNull
  protected Map<Class<?>, List<Class<?>>> getRequiredTypeConverters() {
    final HashMap<Class<?>, List<Class<?>>> _typeConvertersMap = new HashMap<Class<?>, List<Class<?>>>();
    _typeConvertersMap.put(CardDao.class, CardDao_Impl.getRequiredConverters());
    _typeConvertersMap.put(EWalletDao.class, EWalletDao_Impl.getRequiredConverters());
    _typeConvertersMap.put(ExpenseDao.class, ExpenseDao_Impl.getRequiredConverters());
    _typeConvertersMap.put(SubscriptionDao.class, SubscriptionDao_Impl.getRequiredConverters());
    _typeConvertersMap.put(CashDao.class, CashDao_Impl.getRequiredConverters());
    _typeConvertersMap.put(TransferDao.class, TransferDao_Impl.getRequiredConverters());
    _typeConvertersMap.put(WishlistDao.class, WishlistDao_Impl.getRequiredConverters());
    _typeConvertersMap.put(SplitDao.class, SplitDao_Impl.getRequiredConverters());
    _typeConvertersMap.put(WalletAdjustmentDao.class, WalletAdjustmentDao_Impl.getRequiredConverters());
    return _typeConvertersMap;
  }

  @Override
  @NonNull
  public Set<Class<? extends AutoMigrationSpec>> getRequiredAutoMigrationSpecs() {
    final HashSet<Class<? extends AutoMigrationSpec>> _autoMigrationSpecsSet = new HashSet<Class<? extends AutoMigrationSpec>>();
    return _autoMigrationSpecsSet;
  }

  @Override
  @NonNull
  public List<Migration> getAutoMigrations(
      @NonNull final Map<Class<? extends AutoMigrationSpec>, AutoMigrationSpec> autoMigrationSpecs) {
    final List<Migration> _autoMigrations = new ArrayList<Migration>();
    return _autoMigrations;
  }

  @Override
  public CardDao cardDao() {
    if (_cardDao != null) {
      return _cardDao;
    } else {
      synchronized(this) {
        if(_cardDao == null) {
          _cardDao = new CardDao_Impl(this);
        }
        return _cardDao;
      }
    }
  }

  @Override
  public EWalletDao eWalletDao() {
    if (_eWalletDao != null) {
      return _eWalletDao;
    } else {
      synchronized(this) {
        if(_eWalletDao == null) {
          _eWalletDao = new EWalletDao_Impl(this);
        }
        return _eWalletDao;
      }
    }
  }

  @Override
  public ExpenseDao expenseDao() {
    if (_expenseDao != null) {
      return _expenseDao;
    } else {
      synchronized(this) {
        if(_expenseDao == null) {
          _expenseDao = new ExpenseDao_Impl(this);
        }
        return _expenseDao;
      }
    }
  }

  @Override
  public SubscriptionDao subscriptionDao() {
    if (_subscriptionDao != null) {
      return _subscriptionDao;
    } else {
      synchronized(this) {
        if(_subscriptionDao == null) {
          _subscriptionDao = new SubscriptionDao_Impl(this);
        }
        return _subscriptionDao;
      }
    }
  }

  @Override
  public CashDao cashDao() {
    if (_cashDao != null) {
      return _cashDao;
    } else {
      synchronized(this) {
        if(_cashDao == null) {
          _cashDao = new CashDao_Impl(this);
        }
        return _cashDao;
      }
    }
  }

  @Override
  public TransferDao transferDao() {
    if (_transferDao != null) {
      return _transferDao;
    } else {
      synchronized(this) {
        if(_transferDao == null) {
          _transferDao = new TransferDao_Impl(this);
        }
        return _transferDao;
      }
    }
  }

  @Override
  public WishlistDao wishlistDao() {
    if (_wishlistDao != null) {
      return _wishlistDao;
    } else {
      synchronized(this) {
        if(_wishlistDao == null) {
          _wishlistDao = new WishlistDao_Impl(this);
        }
        return _wishlistDao;
      }
    }
  }

  @Override
  public SplitDao splitDao() {
    if (_splitDao != null) {
      return _splitDao;
    } else {
      synchronized(this) {
        if(_splitDao == null) {
          _splitDao = new SplitDao_Impl(this);
        }
        return _splitDao;
      }
    }
  }

  @Override
  public WalletAdjustmentDao walletAdjustmentDao() {
    if (_walletAdjustmentDao != null) {
      return _walletAdjustmentDao;
    } else {
      synchronized(this) {
        if(_walletAdjustmentDao == null) {
          _walletAdjustmentDao = new WalletAdjustmentDao_Impl(this);
        }
        return _walletAdjustmentDao;
      }
    }
  }
}
