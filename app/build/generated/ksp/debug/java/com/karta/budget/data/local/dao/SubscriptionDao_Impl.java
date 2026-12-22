package com.karta.budget.data.local.dao;

import android.database.Cursor;
import android.os.CancellationSignal;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.room.CoroutinesRoom;
import androidx.room.EntityDeletionOrUpdateAdapter;
import androidx.room.EntityInsertionAdapter;
import androidx.room.EntityUpsertionAdapter;
import androidx.room.RoomDatabase;
import androidx.room.RoomSQLiteQuery;
import androidx.room.SharedSQLiteStatement;
import androidx.room.util.CursorUtil;
import androidx.room.util.DBUtil;
import androidx.sqlite.db.SupportSQLiteStatement;
import com.karta.budget.data.local.converter.BillingCycleConverter;
import com.karta.budget.data.local.entity.SubscriptionEntity;
import com.karta.budget.domain.model.BillingCycle;
import java.lang.Class;
import java.lang.Exception;
import java.lang.IllegalStateException;
import java.lang.Integer;
import java.lang.Long;
import java.lang.Object;
import java.lang.Override;
import java.lang.String;
import java.lang.SuppressWarnings;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.Callable;
import javax.annotation.processing.Generated;
import kotlin.Unit;
import kotlin.coroutines.Continuation;
import kotlinx.coroutines.flow.Flow;

@Generated("androidx.room.RoomProcessor")
@SuppressWarnings({"unchecked", "deprecation"})
public final class SubscriptionDao_Impl implements SubscriptionDao {
  private final RoomDatabase __db;

  private final EntityDeletionOrUpdateAdapter<SubscriptionEntity> __deletionAdapterOfSubscriptionEntity;

  private final SharedSQLiteStatement __preparedStmtOfSoftDeleteById;

  private final SharedSQLiteStatement __preparedStmtOfDeleteById;

  private final SharedSQLiteStatement __preparedStmtOfDeleteAll;

  private final EntityUpsertionAdapter<SubscriptionEntity> __upsertionAdapterOfSubscriptionEntity;

  private final BillingCycleConverter __billingCycleConverter = new BillingCycleConverter();

  public SubscriptionDao_Impl(@NonNull final RoomDatabase __db) {
    this.__db = __db;
    this.__deletionAdapterOfSubscriptionEntity = new EntityDeletionOrUpdateAdapter<SubscriptionEntity>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "DELETE FROM `subscriptions` WHERE `id` = ?";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          @NonNull final SubscriptionEntity entity) {
        statement.bindLong(1, entity.getId());
      }
    };
    this.__preparedStmtOfSoftDeleteById = new SharedSQLiteStatement(__db) {
      @Override
      @NonNull
      public String createQuery() {
        final String _query = "UPDATE subscriptions SET isDeleted = 1, updatedAt = ? WHERE id = ?";
        return _query;
      }
    };
    this.__preparedStmtOfDeleteById = new SharedSQLiteStatement(__db) {
      @Override
      @NonNull
      public String createQuery() {
        final String _query = "DELETE FROM subscriptions WHERE id = ?";
        return _query;
      }
    };
    this.__preparedStmtOfDeleteAll = new SharedSQLiteStatement(__db) {
      @Override
      @NonNull
      public String createQuery() {
        final String _query = "DELETE FROM subscriptions";
        return _query;
      }
    };
    this.__upsertionAdapterOfSubscriptionEntity = new EntityUpsertionAdapter<SubscriptionEntity>(new EntityInsertionAdapter<SubscriptionEntity>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "INSERT INTO `subscriptions` (`id`,`serviceName`,`amount`,`billingCycle`,`nextBillingTimestamp`,`reminderDaysBefore`,`cardId`,`eWalletId`,`customIntervalDays`,`updatedAt`,`isDeleted`) VALUES (nullif(?, 0),?,?,?,?,?,?,?,?,?,?)";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          @NonNull final SubscriptionEntity entity) {
        statement.bindLong(1, entity.getId());
        statement.bindString(2, entity.getServiceName());
        statement.bindDouble(3, entity.getAmount());
        final String _tmp = __billingCycleConverter.fromBillingCycle(entity.getBillingCycle());
        if (_tmp == null) {
          statement.bindNull(4);
        } else {
          statement.bindString(4, _tmp);
        }
        statement.bindLong(5, entity.getNextBillingTimestamp());
        statement.bindLong(6, entity.getReminderDaysBefore());
        if (entity.getCardId() == null) {
          statement.bindNull(7);
        } else {
          statement.bindLong(7, entity.getCardId());
        }
        if (entity.getEWalletId() == null) {
          statement.bindNull(8);
        } else {
          statement.bindString(8, entity.getEWalletId());
        }
        if (entity.getCustomIntervalDays() == null) {
          statement.bindNull(9);
        } else {
          statement.bindLong(9, entity.getCustomIntervalDays());
        }
        statement.bindLong(10, entity.getUpdatedAt());
        final int _tmp_1 = entity.isDeleted() ? 1 : 0;
        statement.bindLong(11, _tmp_1);
      }
    }, new EntityDeletionOrUpdateAdapter<SubscriptionEntity>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "UPDATE `subscriptions` SET `id` = ?,`serviceName` = ?,`amount` = ?,`billingCycle` = ?,`nextBillingTimestamp` = ?,`reminderDaysBefore` = ?,`cardId` = ?,`eWalletId` = ?,`customIntervalDays` = ?,`updatedAt` = ?,`isDeleted` = ? WHERE `id` = ?";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          @NonNull final SubscriptionEntity entity) {
        statement.bindLong(1, entity.getId());
        statement.bindString(2, entity.getServiceName());
        statement.bindDouble(3, entity.getAmount());
        final String _tmp = __billingCycleConverter.fromBillingCycle(entity.getBillingCycle());
        if (_tmp == null) {
          statement.bindNull(4);
        } else {
          statement.bindString(4, _tmp);
        }
        statement.bindLong(5, entity.getNextBillingTimestamp());
        statement.bindLong(6, entity.getReminderDaysBefore());
        if (entity.getCardId() == null) {
          statement.bindNull(7);
        } else {
          statement.bindLong(7, entity.getCardId());
        }
        if (entity.getEWalletId() == null) {
          statement.bindNull(8);
        } else {
          statement.bindString(8, entity.getEWalletId());
        }
        if (entity.getCustomIntervalDays() == null) {
          statement.bindNull(9);
        } else {
          statement.bindLong(9, entity.getCustomIntervalDays());
        }
        statement.bindLong(10, entity.getUpdatedAt());
        final int _tmp_1 = entity.isDeleted() ? 1 : 0;
        statement.bindLong(11, _tmp_1);
        statement.bindLong(12, entity.getId());
      }
    });
  }

  @Override
  public Object delete(final SubscriptionEntity subscription,
      final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        __db.beginTransaction();
        try {
          __deletionAdapterOfSubscriptionEntity.handle(subscription);
          __db.setTransactionSuccessful();
          return Unit.INSTANCE;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Object softDeleteById(final long subscriptionId, final long updatedAt,
      final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        final SupportSQLiteStatement _stmt = __preparedStmtOfSoftDeleteById.acquire();
        int _argIndex = 1;
        _stmt.bindLong(_argIndex, updatedAt);
        _argIndex = 2;
        _stmt.bindLong(_argIndex, subscriptionId);
        try {
          __db.beginTransaction();
          try {
            _stmt.executeUpdateDelete();
            __db.setTransactionSuccessful();
            return Unit.INSTANCE;
          } finally {
            __db.endTransaction();
          }
        } finally {
          __preparedStmtOfSoftDeleteById.release(_stmt);
        }
      }
    }, $completion);
  }

  @Override
  public Object deleteById(final long subscriptionId,
      final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        final SupportSQLiteStatement _stmt = __preparedStmtOfDeleteById.acquire();
        int _argIndex = 1;
        _stmt.bindLong(_argIndex, subscriptionId);
        try {
          __db.beginTransaction();
          try {
            _stmt.executeUpdateDelete();
            __db.setTransactionSuccessful();
            return Unit.INSTANCE;
          } finally {
            __db.endTransaction();
          }
        } finally {
          __preparedStmtOfDeleteById.release(_stmt);
        }
      }
    }, $completion);
  }

  @Override
  public Object deleteAll(final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        final SupportSQLiteStatement _stmt = __preparedStmtOfDeleteAll.acquire();
        try {
          __db.beginTransaction();
          try {
            _stmt.executeUpdateDelete();
            __db.setTransactionSuccessful();
            return Unit.INSTANCE;
          } finally {
            __db.endTransaction();
          }
        } finally {
          __preparedStmtOfDeleteAll.release(_stmt);
        }
      }
    }, $completion);
  }

  @Override
  public Object upsert(final SubscriptionEntity subscription,
      final Continuation<? super Long> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Long>() {
      @Override
      @NonNull
      public Long call() throws Exception {
        __db.beginTransaction();
        try {
          final Long _result = __upsertionAdapterOfSubscriptionEntity.upsertAndReturnId(subscription);
          __db.setTransactionSuccessful();
          return _result;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Object getAllForSync(final Continuation<? super List<SubscriptionEntity>> $completion) {
    final String _sql = "SELECT * FROM subscriptions";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 0);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<List<SubscriptionEntity>>() {
      @Override
      @NonNull
      public List<SubscriptionEntity> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfServiceName = CursorUtil.getColumnIndexOrThrow(_cursor, "serviceName");
          final int _cursorIndexOfAmount = CursorUtil.getColumnIndexOrThrow(_cursor, "amount");
          final int _cursorIndexOfBillingCycle = CursorUtil.getColumnIndexOrThrow(_cursor, "billingCycle");
          final int _cursorIndexOfNextBillingTimestamp = CursorUtil.getColumnIndexOrThrow(_cursor, "nextBillingTimestamp");
          final int _cursorIndexOfReminderDaysBefore = CursorUtil.getColumnIndexOrThrow(_cursor, "reminderDaysBefore");
          final int _cursorIndexOfCardId = CursorUtil.getColumnIndexOrThrow(_cursor, "cardId");
          final int _cursorIndexOfEWalletId = CursorUtil.getColumnIndexOrThrow(_cursor, "eWalletId");
          final int _cursorIndexOfCustomIntervalDays = CursorUtil.getColumnIndexOrThrow(_cursor, "customIntervalDays");
          final int _cursorIndexOfUpdatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "updatedAt");
          final int _cursorIndexOfIsDeleted = CursorUtil.getColumnIndexOrThrow(_cursor, "isDeleted");
          final List<SubscriptionEntity> _result = new ArrayList<SubscriptionEntity>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final SubscriptionEntity _item;
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final String _tmpServiceName;
            _tmpServiceName = _cursor.getString(_cursorIndexOfServiceName);
            final double _tmpAmount;
            _tmpAmount = _cursor.getDouble(_cursorIndexOfAmount);
            final BillingCycle _tmpBillingCycle;
            final String _tmp;
            if (_cursor.isNull(_cursorIndexOfBillingCycle)) {
              _tmp = null;
            } else {
              _tmp = _cursor.getString(_cursorIndexOfBillingCycle);
            }
            final BillingCycle _tmp_1 = __billingCycleConverter.toBillingCycle(_tmp);
            if (_tmp_1 == null) {
              throw new IllegalStateException("Expected NON-NULL 'com.karta.budget.domain.model.BillingCycle', but it was NULL.");
            } else {
              _tmpBillingCycle = _tmp_1;
            }
            final long _tmpNextBillingTimestamp;
            _tmpNextBillingTimestamp = _cursor.getLong(_cursorIndexOfNextBillingTimestamp);
            final int _tmpReminderDaysBefore;
            _tmpReminderDaysBefore = _cursor.getInt(_cursorIndexOfReminderDaysBefore);
            final Long _tmpCardId;
            if (_cursor.isNull(_cursorIndexOfCardId)) {
              _tmpCardId = null;
            } else {
              _tmpCardId = _cursor.getLong(_cursorIndexOfCardId);
            }
            final String _tmpEWalletId;
            if (_cursor.isNull(_cursorIndexOfEWalletId)) {
              _tmpEWalletId = null;
            } else {
              _tmpEWalletId = _cursor.getString(_cursorIndexOfEWalletId);
            }
            final Integer _tmpCustomIntervalDays;
            if (_cursor.isNull(_cursorIndexOfCustomIntervalDays)) {
              _tmpCustomIntervalDays = null;
            } else {
              _tmpCustomIntervalDays = _cursor.getInt(_cursorIndexOfCustomIntervalDays);
            }
            final long _tmpUpdatedAt;
            _tmpUpdatedAt = _cursor.getLong(_cursorIndexOfUpdatedAt);
            final boolean _tmpIsDeleted;
            final int _tmp_2;
            _tmp_2 = _cursor.getInt(_cursorIndexOfIsDeleted);
            _tmpIsDeleted = _tmp_2 != 0;
            _item = new SubscriptionEntity(_tmpId,_tmpServiceName,_tmpAmount,_tmpBillingCycle,_tmpNextBillingTimestamp,_tmpReminderDaysBefore,_tmpCardId,_tmpEWalletId,_tmpCustomIntervalDays,_tmpUpdatedAt,_tmpIsDeleted);
            _result.add(_item);
          }
          return _result;
        } finally {
          _cursor.close();
          _statement.release();
        }
      }
    }, $completion);
  }

  @Override
  public Object getById(final long subscriptionId,
      final Continuation<? super SubscriptionEntity> $completion) {
    final String _sql = "SELECT * FROM subscriptions WHERE id = ? LIMIT 1";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    _statement.bindLong(_argIndex, subscriptionId);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<SubscriptionEntity>() {
      @Override
      @Nullable
      public SubscriptionEntity call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfServiceName = CursorUtil.getColumnIndexOrThrow(_cursor, "serviceName");
          final int _cursorIndexOfAmount = CursorUtil.getColumnIndexOrThrow(_cursor, "amount");
          final int _cursorIndexOfBillingCycle = CursorUtil.getColumnIndexOrThrow(_cursor, "billingCycle");
          final int _cursorIndexOfNextBillingTimestamp = CursorUtil.getColumnIndexOrThrow(_cursor, "nextBillingTimestamp");
          final int _cursorIndexOfReminderDaysBefore = CursorUtil.getColumnIndexOrThrow(_cursor, "reminderDaysBefore");
          final int _cursorIndexOfCardId = CursorUtil.getColumnIndexOrThrow(_cursor, "cardId");
          final int _cursorIndexOfEWalletId = CursorUtil.getColumnIndexOrThrow(_cursor, "eWalletId");
          final int _cursorIndexOfCustomIntervalDays = CursorUtil.getColumnIndexOrThrow(_cursor, "customIntervalDays");
          final int _cursorIndexOfUpdatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "updatedAt");
          final int _cursorIndexOfIsDeleted = CursorUtil.getColumnIndexOrThrow(_cursor, "isDeleted");
          final SubscriptionEntity _result;
          if (_cursor.moveToFirst()) {
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final String _tmpServiceName;
            _tmpServiceName = _cursor.getString(_cursorIndexOfServiceName);
            final double _tmpAmount;
            _tmpAmount = _cursor.getDouble(_cursorIndexOfAmount);
            final BillingCycle _tmpBillingCycle;
            final String _tmp;
            if (_cursor.isNull(_cursorIndexOfBillingCycle)) {
              _tmp = null;
            } else {
              _tmp = _cursor.getString(_cursorIndexOfBillingCycle);
            }
            final BillingCycle _tmp_1 = __billingCycleConverter.toBillingCycle(_tmp);
            if (_tmp_1 == null) {
              throw new IllegalStateException("Expected NON-NULL 'com.karta.budget.domain.model.BillingCycle', but it was NULL.");
            } else {
              _tmpBillingCycle = _tmp_1;
            }
            final long _tmpNextBillingTimestamp;
            _tmpNextBillingTimestamp = _cursor.getLong(_cursorIndexOfNextBillingTimestamp);
            final int _tmpReminderDaysBefore;
            _tmpReminderDaysBefore = _cursor.getInt(_cursorIndexOfReminderDaysBefore);
            final Long _tmpCardId;
            if (_cursor.isNull(_cursorIndexOfCardId)) {
              _tmpCardId = null;
            } else {
              _tmpCardId = _cursor.getLong(_cursorIndexOfCardId);
            }
            final String _tmpEWalletId;
            if (_cursor.isNull(_cursorIndexOfEWalletId)) {
              _tmpEWalletId = null;
            } else {
              _tmpEWalletId = _cursor.getString(_cursorIndexOfEWalletId);
            }
            final Integer _tmpCustomIntervalDays;
            if (_cursor.isNull(_cursorIndexOfCustomIntervalDays)) {
              _tmpCustomIntervalDays = null;
            } else {
              _tmpCustomIntervalDays = _cursor.getInt(_cursorIndexOfCustomIntervalDays);
            }
            final long _tmpUpdatedAt;
            _tmpUpdatedAt = _cursor.getLong(_cursorIndexOfUpdatedAt);
            final boolean _tmpIsDeleted;
            final int _tmp_2;
            _tmp_2 = _cursor.getInt(_cursorIndexOfIsDeleted);
            _tmpIsDeleted = _tmp_2 != 0;
            _result = new SubscriptionEntity(_tmpId,_tmpServiceName,_tmpAmount,_tmpBillingCycle,_tmpNextBillingTimestamp,_tmpReminderDaysBefore,_tmpCardId,_tmpEWalletId,_tmpCustomIntervalDays,_tmpUpdatedAt,_tmpIsDeleted);
          } else {
            _result = null;
          }
          return _result;
        } finally {
          _cursor.close();
          _statement.release();
        }
      }
    }, $completion);
  }

  @Override
  public Flow<List<SubscriptionEntity>> observeAllSubscriptions() {
    final String _sql = "SELECT * FROM subscriptions WHERE isDeleted = 0 ORDER BY nextBillingTimestamp ASC";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 0);
    return CoroutinesRoom.createFlow(__db, false, new String[] {"subscriptions"}, new Callable<List<SubscriptionEntity>>() {
      @Override
      @NonNull
      public List<SubscriptionEntity> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfServiceName = CursorUtil.getColumnIndexOrThrow(_cursor, "serviceName");
          final int _cursorIndexOfAmount = CursorUtil.getColumnIndexOrThrow(_cursor, "amount");
          final int _cursorIndexOfBillingCycle = CursorUtil.getColumnIndexOrThrow(_cursor, "billingCycle");
          final int _cursorIndexOfNextBillingTimestamp = CursorUtil.getColumnIndexOrThrow(_cursor, "nextBillingTimestamp");
          final int _cursorIndexOfReminderDaysBefore = CursorUtil.getColumnIndexOrThrow(_cursor, "reminderDaysBefore");
          final int _cursorIndexOfCardId = CursorUtil.getColumnIndexOrThrow(_cursor, "cardId");
          final int _cursorIndexOfEWalletId = CursorUtil.getColumnIndexOrThrow(_cursor, "eWalletId");
          final int _cursorIndexOfCustomIntervalDays = CursorUtil.getColumnIndexOrThrow(_cursor, "customIntervalDays");
          final int _cursorIndexOfUpdatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "updatedAt");
          final int _cursorIndexOfIsDeleted = CursorUtil.getColumnIndexOrThrow(_cursor, "isDeleted");
          final List<SubscriptionEntity> _result = new ArrayList<SubscriptionEntity>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final SubscriptionEntity _item;
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final String _tmpServiceName;
            _tmpServiceName = _cursor.getString(_cursorIndexOfServiceName);
            final double _tmpAmount;
            _tmpAmount = _cursor.getDouble(_cursorIndexOfAmount);
            final BillingCycle _tmpBillingCycle;
            final String _tmp;
            if (_cursor.isNull(_cursorIndexOfBillingCycle)) {
              _tmp = null;
            } else {
              _tmp = _cursor.getString(_cursorIndexOfBillingCycle);
            }
            final BillingCycle _tmp_1 = __billingCycleConverter.toBillingCycle(_tmp);
            if (_tmp_1 == null) {
              throw new IllegalStateException("Expected NON-NULL 'com.karta.budget.domain.model.BillingCycle', but it was NULL.");
            } else {
              _tmpBillingCycle = _tmp_1;
            }
            final long _tmpNextBillingTimestamp;
            _tmpNextBillingTimestamp = _cursor.getLong(_cursorIndexOfNextBillingTimestamp);
            final int _tmpReminderDaysBefore;
            _tmpReminderDaysBefore = _cursor.getInt(_cursorIndexOfReminderDaysBefore);
            final Long _tmpCardId;
            if (_cursor.isNull(_cursorIndexOfCardId)) {
              _tmpCardId = null;
            } else {
              _tmpCardId = _cursor.getLong(_cursorIndexOfCardId);
            }
            final String _tmpEWalletId;
            if (_cursor.isNull(_cursorIndexOfEWalletId)) {
              _tmpEWalletId = null;
            } else {
              _tmpEWalletId = _cursor.getString(_cursorIndexOfEWalletId);
            }
            final Integer _tmpCustomIntervalDays;
            if (_cursor.isNull(_cursorIndexOfCustomIntervalDays)) {
              _tmpCustomIntervalDays = null;
            } else {
              _tmpCustomIntervalDays = _cursor.getInt(_cursorIndexOfCustomIntervalDays);
            }
            final long _tmpUpdatedAt;
            _tmpUpdatedAt = _cursor.getLong(_cursorIndexOfUpdatedAt);
            final boolean _tmpIsDeleted;
            final int _tmp_2;
            _tmp_2 = _cursor.getInt(_cursorIndexOfIsDeleted);
            _tmpIsDeleted = _tmp_2 != 0;
            _item = new SubscriptionEntity(_tmpId,_tmpServiceName,_tmpAmount,_tmpBillingCycle,_tmpNextBillingTimestamp,_tmpReminderDaysBefore,_tmpCardId,_tmpEWalletId,_tmpCustomIntervalDays,_tmpUpdatedAt,_tmpIsDeleted);
            _result.add(_item);
          }
          return _result;
        } finally {
          _cursor.close();
        }
      }

      @Override
      protected void finalize() {
        _statement.release();
      }
    });
  }

  @Override
  public Flow<List<SubscriptionEntity>> observeSubscriptionsForCard(final long cardId) {
    final String _sql = "\n"
            + "        SELECT * FROM subscriptions\n"
            + "        WHERE isDeleted = 0 AND cardId = ?\n"
            + "        ORDER BY nextBillingTimestamp ASC\n"
            + "        ";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    _statement.bindLong(_argIndex, cardId);
    return CoroutinesRoom.createFlow(__db, false, new String[] {"subscriptions"}, new Callable<List<SubscriptionEntity>>() {
      @Override
      @NonNull
      public List<SubscriptionEntity> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfServiceName = CursorUtil.getColumnIndexOrThrow(_cursor, "serviceName");
          final int _cursorIndexOfAmount = CursorUtil.getColumnIndexOrThrow(_cursor, "amount");
          final int _cursorIndexOfBillingCycle = CursorUtil.getColumnIndexOrThrow(_cursor, "billingCycle");
          final int _cursorIndexOfNextBillingTimestamp = CursorUtil.getColumnIndexOrThrow(_cursor, "nextBillingTimestamp");
          final int _cursorIndexOfReminderDaysBefore = CursorUtil.getColumnIndexOrThrow(_cursor, "reminderDaysBefore");
          final int _cursorIndexOfCardId = CursorUtil.getColumnIndexOrThrow(_cursor, "cardId");
          final int _cursorIndexOfEWalletId = CursorUtil.getColumnIndexOrThrow(_cursor, "eWalletId");
          final int _cursorIndexOfCustomIntervalDays = CursorUtil.getColumnIndexOrThrow(_cursor, "customIntervalDays");
          final int _cursorIndexOfUpdatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "updatedAt");
          final int _cursorIndexOfIsDeleted = CursorUtil.getColumnIndexOrThrow(_cursor, "isDeleted");
          final List<SubscriptionEntity> _result = new ArrayList<SubscriptionEntity>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final SubscriptionEntity _item;
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final String _tmpServiceName;
            _tmpServiceName = _cursor.getString(_cursorIndexOfServiceName);
            final double _tmpAmount;
            _tmpAmount = _cursor.getDouble(_cursorIndexOfAmount);
            final BillingCycle _tmpBillingCycle;
            final String _tmp;
            if (_cursor.isNull(_cursorIndexOfBillingCycle)) {
              _tmp = null;
            } else {
              _tmp = _cursor.getString(_cursorIndexOfBillingCycle);
            }
            final BillingCycle _tmp_1 = __billingCycleConverter.toBillingCycle(_tmp);
            if (_tmp_1 == null) {
              throw new IllegalStateException("Expected NON-NULL 'com.karta.budget.domain.model.BillingCycle', but it was NULL.");
            } else {
              _tmpBillingCycle = _tmp_1;
            }
            final long _tmpNextBillingTimestamp;
            _tmpNextBillingTimestamp = _cursor.getLong(_cursorIndexOfNextBillingTimestamp);
            final int _tmpReminderDaysBefore;
            _tmpReminderDaysBefore = _cursor.getInt(_cursorIndexOfReminderDaysBefore);
            final Long _tmpCardId;
            if (_cursor.isNull(_cursorIndexOfCardId)) {
              _tmpCardId = null;
            } else {
              _tmpCardId = _cursor.getLong(_cursorIndexOfCardId);
            }
            final String _tmpEWalletId;
            if (_cursor.isNull(_cursorIndexOfEWalletId)) {
              _tmpEWalletId = null;
            } else {
              _tmpEWalletId = _cursor.getString(_cursorIndexOfEWalletId);
            }
            final Integer _tmpCustomIntervalDays;
            if (_cursor.isNull(_cursorIndexOfCustomIntervalDays)) {
              _tmpCustomIntervalDays = null;
            } else {
              _tmpCustomIntervalDays = _cursor.getInt(_cursorIndexOfCustomIntervalDays);
            }
            final long _tmpUpdatedAt;
            _tmpUpdatedAt = _cursor.getLong(_cursorIndexOfUpdatedAt);
            final boolean _tmpIsDeleted;
            final int _tmp_2;
            _tmp_2 = _cursor.getInt(_cursorIndexOfIsDeleted);
            _tmpIsDeleted = _tmp_2 != 0;
            _item = new SubscriptionEntity(_tmpId,_tmpServiceName,_tmpAmount,_tmpBillingCycle,_tmpNextBillingTimestamp,_tmpReminderDaysBefore,_tmpCardId,_tmpEWalletId,_tmpCustomIntervalDays,_tmpUpdatedAt,_tmpIsDeleted);
            _result.add(_item);
          }
          return _result;
        } finally {
          _cursor.close();
        }
      }

      @Override
      protected void finalize() {
        _statement.release();
      }
    });
  }

  @Override
  public Flow<List<SubscriptionEntity>> observeSubscriptionsForEWallet(final String eWalletId) {
    final String _sql = "\n"
            + "        SELECT * FROM subscriptions\n"
            + "        WHERE isDeleted = 0 AND eWalletId = ?\n"
            + "        ORDER BY nextBillingTimestamp ASC\n"
            + "        ";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    _statement.bindString(_argIndex, eWalletId);
    return CoroutinesRoom.createFlow(__db, false, new String[] {"subscriptions"}, new Callable<List<SubscriptionEntity>>() {
      @Override
      @NonNull
      public List<SubscriptionEntity> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfServiceName = CursorUtil.getColumnIndexOrThrow(_cursor, "serviceName");
          final int _cursorIndexOfAmount = CursorUtil.getColumnIndexOrThrow(_cursor, "amount");
          final int _cursorIndexOfBillingCycle = CursorUtil.getColumnIndexOrThrow(_cursor, "billingCycle");
          final int _cursorIndexOfNextBillingTimestamp = CursorUtil.getColumnIndexOrThrow(_cursor, "nextBillingTimestamp");
          final int _cursorIndexOfReminderDaysBefore = CursorUtil.getColumnIndexOrThrow(_cursor, "reminderDaysBefore");
          final int _cursorIndexOfCardId = CursorUtil.getColumnIndexOrThrow(_cursor, "cardId");
          final int _cursorIndexOfEWalletId = CursorUtil.getColumnIndexOrThrow(_cursor, "eWalletId");
          final int _cursorIndexOfCustomIntervalDays = CursorUtil.getColumnIndexOrThrow(_cursor, "customIntervalDays");
          final int _cursorIndexOfUpdatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "updatedAt");
          final int _cursorIndexOfIsDeleted = CursorUtil.getColumnIndexOrThrow(_cursor, "isDeleted");
          final List<SubscriptionEntity> _result = new ArrayList<SubscriptionEntity>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final SubscriptionEntity _item;
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final String _tmpServiceName;
            _tmpServiceName = _cursor.getString(_cursorIndexOfServiceName);
            final double _tmpAmount;
            _tmpAmount = _cursor.getDouble(_cursorIndexOfAmount);
            final BillingCycle _tmpBillingCycle;
            final String _tmp;
            if (_cursor.isNull(_cursorIndexOfBillingCycle)) {
              _tmp = null;
            } else {
              _tmp = _cursor.getString(_cursorIndexOfBillingCycle);
            }
            final BillingCycle _tmp_1 = __billingCycleConverter.toBillingCycle(_tmp);
            if (_tmp_1 == null) {
              throw new IllegalStateException("Expected NON-NULL 'com.karta.budget.domain.model.BillingCycle', but it was NULL.");
            } else {
              _tmpBillingCycle = _tmp_1;
            }
            final long _tmpNextBillingTimestamp;
            _tmpNextBillingTimestamp = _cursor.getLong(_cursorIndexOfNextBillingTimestamp);
            final int _tmpReminderDaysBefore;
            _tmpReminderDaysBefore = _cursor.getInt(_cursorIndexOfReminderDaysBefore);
            final Long _tmpCardId;
            if (_cursor.isNull(_cursorIndexOfCardId)) {
              _tmpCardId = null;
            } else {
              _tmpCardId = _cursor.getLong(_cursorIndexOfCardId);
            }
            final String _tmpEWalletId;
            if (_cursor.isNull(_cursorIndexOfEWalletId)) {
              _tmpEWalletId = null;
            } else {
              _tmpEWalletId = _cursor.getString(_cursorIndexOfEWalletId);
            }
            final Integer _tmpCustomIntervalDays;
            if (_cursor.isNull(_cursorIndexOfCustomIntervalDays)) {
              _tmpCustomIntervalDays = null;
            } else {
              _tmpCustomIntervalDays = _cursor.getInt(_cursorIndexOfCustomIntervalDays);
            }
            final long _tmpUpdatedAt;
            _tmpUpdatedAt = _cursor.getLong(_cursorIndexOfUpdatedAt);
            final boolean _tmpIsDeleted;
            final int _tmp_2;
            _tmp_2 = _cursor.getInt(_cursorIndexOfIsDeleted);
            _tmpIsDeleted = _tmp_2 != 0;
            _item = new SubscriptionEntity(_tmpId,_tmpServiceName,_tmpAmount,_tmpBillingCycle,_tmpNextBillingTimestamp,_tmpReminderDaysBefore,_tmpCardId,_tmpEWalletId,_tmpCustomIntervalDays,_tmpUpdatedAt,_tmpIsDeleted);
            _result.add(_item);
          }
          return _result;
        } finally {
          _cursor.close();
        }
      }

      @Override
      protected void finalize() {
        _statement.release();
      }
    });
  }

  @Override
  public Flow<List<SubscriptionEntity>> observeUpcomingSubscriptions(final long untilTimestamp) {
    final String _sql = "\n"
            + "        SELECT * FROM subscriptions\n"
            + "        WHERE isDeleted = 0 AND nextBillingTimestamp <= ?\n"
            + "        ORDER BY nextBillingTimestamp ASC\n"
            + "        ";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    _statement.bindLong(_argIndex, untilTimestamp);
    return CoroutinesRoom.createFlow(__db, false, new String[] {"subscriptions"}, new Callable<List<SubscriptionEntity>>() {
      @Override
      @NonNull
      public List<SubscriptionEntity> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfServiceName = CursorUtil.getColumnIndexOrThrow(_cursor, "serviceName");
          final int _cursorIndexOfAmount = CursorUtil.getColumnIndexOrThrow(_cursor, "amount");
          final int _cursorIndexOfBillingCycle = CursorUtil.getColumnIndexOrThrow(_cursor, "billingCycle");
          final int _cursorIndexOfNextBillingTimestamp = CursorUtil.getColumnIndexOrThrow(_cursor, "nextBillingTimestamp");
          final int _cursorIndexOfReminderDaysBefore = CursorUtil.getColumnIndexOrThrow(_cursor, "reminderDaysBefore");
          final int _cursorIndexOfCardId = CursorUtil.getColumnIndexOrThrow(_cursor, "cardId");
          final int _cursorIndexOfEWalletId = CursorUtil.getColumnIndexOrThrow(_cursor, "eWalletId");
          final int _cursorIndexOfCustomIntervalDays = CursorUtil.getColumnIndexOrThrow(_cursor, "customIntervalDays");
          final int _cursorIndexOfUpdatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "updatedAt");
          final int _cursorIndexOfIsDeleted = CursorUtil.getColumnIndexOrThrow(_cursor, "isDeleted");
          final List<SubscriptionEntity> _result = new ArrayList<SubscriptionEntity>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final SubscriptionEntity _item;
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final String _tmpServiceName;
            _tmpServiceName = _cursor.getString(_cursorIndexOfServiceName);
            final double _tmpAmount;
            _tmpAmount = _cursor.getDouble(_cursorIndexOfAmount);
            final BillingCycle _tmpBillingCycle;
            final String _tmp;
            if (_cursor.isNull(_cursorIndexOfBillingCycle)) {
              _tmp = null;
            } else {
              _tmp = _cursor.getString(_cursorIndexOfBillingCycle);
            }
            final BillingCycle _tmp_1 = __billingCycleConverter.toBillingCycle(_tmp);
            if (_tmp_1 == null) {
              throw new IllegalStateException("Expected NON-NULL 'com.karta.budget.domain.model.BillingCycle', but it was NULL.");
            } else {
              _tmpBillingCycle = _tmp_1;
            }
            final long _tmpNextBillingTimestamp;
            _tmpNextBillingTimestamp = _cursor.getLong(_cursorIndexOfNextBillingTimestamp);
            final int _tmpReminderDaysBefore;
            _tmpReminderDaysBefore = _cursor.getInt(_cursorIndexOfReminderDaysBefore);
            final Long _tmpCardId;
            if (_cursor.isNull(_cursorIndexOfCardId)) {
              _tmpCardId = null;
            } else {
              _tmpCardId = _cursor.getLong(_cursorIndexOfCardId);
            }
            final String _tmpEWalletId;
            if (_cursor.isNull(_cursorIndexOfEWalletId)) {
              _tmpEWalletId = null;
            } else {
              _tmpEWalletId = _cursor.getString(_cursorIndexOfEWalletId);
            }
            final Integer _tmpCustomIntervalDays;
            if (_cursor.isNull(_cursorIndexOfCustomIntervalDays)) {
              _tmpCustomIntervalDays = null;
            } else {
              _tmpCustomIntervalDays = _cursor.getInt(_cursorIndexOfCustomIntervalDays);
            }
            final long _tmpUpdatedAt;
            _tmpUpdatedAt = _cursor.getLong(_cursorIndexOfUpdatedAt);
            final boolean _tmpIsDeleted;
            final int _tmp_2;
            _tmp_2 = _cursor.getInt(_cursorIndexOfIsDeleted);
            _tmpIsDeleted = _tmp_2 != 0;
            _item = new SubscriptionEntity(_tmpId,_tmpServiceName,_tmpAmount,_tmpBillingCycle,_tmpNextBillingTimestamp,_tmpReminderDaysBefore,_tmpCardId,_tmpEWalletId,_tmpCustomIntervalDays,_tmpUpdatedAt,_tmpIsDeleted);
            _result.add(_item);
          }
          return _result;
        } finally {
          _cursor.close();
        }
      }

      @Override
      protected void finalize() {
        _statement.release();
      }
    });
  }

  @Override
  public Object getSubscriptionsDueForReminder(final long nowMillis,
      final Continuation<? super List<SubscriptionEntity>> $completion) {
    final String _sql = "\n"
            + "        SELECT * FROM subscriptions\n"
            + "        WHERE isDeleted = 0\n"
            + "            AND (nextBillingTimestamp - (reminderDaysBefore * 86400000)) <= ?\n"
            + "            AND nextBillingTimestamp >= ?\n"
            + "        ORDER BY nextBillingTimestamp ASC\n"
            + "        ";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 2);
    int _argIndex = 1;
    _statement.bindLong(_argIndex, nowMillis);
    _argIndex = 2;
    _statement.bindLong(_argIndex, nowMillis);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<List<SubscriptionEntity>>() {
      @Override
      @NonNull
      public List<SubscriptionEntity> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfServiceName = CursorUtil.getColumnIndexOrThrow(_cursor, "serviceName");
          final int _cursorIndexOfAmount = CursorUtil.getColumnIndexOrThrow(_cursor, "amount");
          final int _cursorIndexOfBillingCycle = CursorUtil.getColumnIndexOrThrow(_cursor, "billingCycle");
          final int _cursorIndexOfNextBillingTimestamp = CursorUtil.getColumnIndexOrThrow(_cursor, "nextBillingTimestamp");
          final int _cursorIndexOfReminderDaysBefore = CursorUtil.getColumnIndexOrThrow(_cursor, "reminderDaysBefore");
          final int _cursorIndexOfCardId = CursorUtil.getColumnIndexOrThrow(_cursor, "cardId");
          final int _cursorIndexOfEWalletId = CursorUtil.getColumnIndexOrThrow(_cursor, "eWalletId");
          final int _cursorIndexOfCustomIntervalDays = CursorUtil.getColumnIndexOrThrow(_cursor, "customIntervalDays");
          final int _cursorIndexOfUpdatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "updatedAt");
          final int _cursorIndexOfIsDeleted = CursorUtil.getColumnIndexOrThrow(_cursor, "isDeleted");
          final List<SubscriptionEntity> _result = new ArrayList<SubscriptionEntity>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final SubscriptionEntity _item;
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final String _tmpServiceName;
            _tmpServiceName = _cursor.getString(_cursorIndexOfServiceName);
            final double _tmpAmount;
            _tmpAmount = _cursor.getDouble(_cursorIndexOfAmount);
            final BillingCycle _tmpBillingCycle;
            final String _tmp;
            if (_cursor.isNull(_cursorIndexOfBillingCycle)) {
              _tmp = null;
            } else {
              _tmp = _cursor.getString(_cursorIndexOfBillingCycle);
            }
            final BillingCycle _tmp_1 = __billingCycleConverter.toBillingCycle(_tmp);
            if (_tmp_1 == null) {
              throw new IllegalStateException("Expected NON-NULL 'com.karta.budget.domain.model.BillingCycle', but it was NULL.");
            } else {
              _tmpBillingCycle = _tmp_1;
            }
            final long _tmpNextBillingTimestamp;
            _tmpNextBillingTimestamp = _cursor.getLong(_cursorIndexOfNextBillingTimestamp);
            final int _tmpReminderDaysBefore;
            _tmpReminderDaysBefore = _cursor.getInt(_cursorIndexOfReminderDaysBefore);
            final Long _tmpCardId;
            if (_cursor.isNull(_cursorIndexOfCardId)) {
              _tmpCardId = null;
            } else {
              _tmpCardId = _cursor.getLong(_cursorIndexOfCardId);
            }
            final String _tmpEWalletId;
            if (_cursor.isNull(_cursorIndexOfEWalletId)) {
              _tmpEWalletId = null;
            } else {
              _tmpEWalletId = _cursor.getString(_cursorIndexOfEWalletId);
            }
            final Integer _tmpCustomIntervalDays;
            if (_cursor.isNull(_cursorIndexOfCustomIntervalDays)) {
              _tmpCustomIntervalDays = null;
            } else {
              _tmpCustomIntervalDays = _cursor.getInt(_cursorIndexOfCustomIntervalDays);
            }
            final long _tmpUpdatedAt;
            _tmpUpdatedAt = _cursor.getLong(_cursorIndexOfUpdatedAt);
            final boolean _tmpIsDeleted;
            final int _tmp_2;
            _tmp_2 = _cursor.getInt(_cursorIndexOfIsDeleted);
            _tmpIsDeleted = _tmp_2 != 0;
            _item = new SubscriptionEntity(_tmpId,_tmpServiceName,_tmpAmount,_tmpBillingCycle,_tmpNextBillingTimestamp,_tmpReminderDaysBefore,_tmpCardId,_tmpEWalletId,_tmpCustomIntervalDays,_tmpUpdatedAt,_tmpIsDeleted);
            _result.add(_item);
          }
          return _result;
        } finally {
          _cursor.close();
          _statement.release();
        }
      }
    }, $completion);
  }

  @NonNull
  public static List<Class<?>> getRequiredConverters() {
    return Collections.emptyList();
  }
}
