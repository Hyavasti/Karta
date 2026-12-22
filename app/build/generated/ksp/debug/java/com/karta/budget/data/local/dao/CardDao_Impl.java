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
import com.karta.budget.data.local.entity.CardEntity;
import com.karta.budget.domain.model.CardSummary;
import java.lang.Class;
import java.lang.Exception;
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
public final class CardDao_Impl implements CardDao {
  private final RoomDatabase __db;

  private final EntityDeletionOrUpdateAdapter<CardEntity> __deletionAdapterOfCardEntity;

  private final SharedSQLiteStatement __preparedStmtOfSoftDeleteById;

  private final SharedSQLiteStatement __preparedStmtOfDeleteById;

  private final SharedSQLiteStatement __preparedStmtOfDeleteAll;

  private final EntityUpsertionAdapter<CardEntity> __upsertionAdapterOfCardEntity;

  public CardDao_Impl(@NonNull final RoomDatabase __db) {
    this.__db = __db;
    this.__deletionAdapterOfCardEntity = new EntityDeletionOrUpdateAdapter<CardEntity>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "DELETE FROM `cards` WHERE `id` = ?";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          @NonNull final CardEntity entity) {
        statement.bindLong(1, entity.getId());
      }
    };
    this.__preparedStmtOfSoftDeleteById = new SharedSQLiteStatement(__db) {
      @Override
      @NonNull
      public String createQuery() {
        final String _query = "UPDATE cards SET isDeleted = 1, updatedAt = ? WHERE id = ?";
        return _query;
      }
    };
    this.__preparedStmtOfDeleteById = new SharedSQLiteStatement(__db) {
      @Override
      @NonNull
      public String createQuery() {
        final String _query = "DELETE FROM cards WHERE id = ?";
        return _query;
      }
    };
    this.__preparedStmtOfDeleteAll = new SharedSQLiteStatement(__db) {
      @Override
      @NonNull
      public String createQuery() {
        final String _query = "DELETE FROM cards";
        return _query;
      }
    };
    this.__upsertionAdapterOfCardEntity = new EntityUpsertionAdapter<CardEntity>(new EntityInsertionAdapter<CardEntity>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "INSERT INTO `cards` (`id`,`cardName`,`lastFourDigits`,`spendingLimit`,`accentHex`,`expirationDate`,`cardType`,`cutOffDay`,`dueDay`,`updatedAt`,`isDeleted`,`customColorStartHex`,`customColorEndHex`,`useCustomColor`) VALUES (nullif(?, 0),?,?,?,?,?,?,?,?,?,?,?,?,?)";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          @NonNull final CardEntity entity) {
        statement.bindLong(1, entity.getId());
        statement.bindString(2, entity.getCardName());
        statement.bindString(3, entity.getLastFourDigits());
        statement.bindDouble(4, entity.getSpendingLimit());
        statement.bindString(5, entity.getAccentHex());
        statement.bindString(6, entity.getExpirationDate());
        statement.bindString(7, entity.getCardType());
        if (entity.getCutOffDay() == null) {
          statement.bindNull(8);
        } else {
          statement.bindLong(8, entity.getCutOffDay());
        }
        if (entity.getDueDay() == null) {
          statement.bindNull(9);
        } else {
          statement.bindLong(9, entity.getDueDay());
        }
        statement.bindLong(10, entity.getUpdatedAt());
        final int _tmp = entity.isDeleted() ? 1 : 0;
        statement.bindLong(11, _tmp);
        if (entity.getCustomColorStartHex() == null) {
          statement.bindNull(12);
        } else {
          statement.bindString(12, entity.getCustomColorStartHex());
        }
        if (entity.getCustomColorEndHex() == null) {
          statement.bindNull(13);
        } else {
          statement.bindString(13, entity.getCustomColorEndHex());
        }
        final int _tmp_1 = entity.getUseCustomColor() ? 1 : 0;
        statement.bindLong(14, _tmp_1);
      }
    }, new EntityDeletionOrUpdateAdapter<CardEntity>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "UPDATE `cards` SET `id` = ?,`cardName` = ?,`lastFourDigits` = ?,`spendingLimit` = ?,`accentHex` = ?,`expirationDate` = ?,`cardType` = ?,`cutOffDay` = ?,`dueDay` = ?,`updatedAt` = ?,`isDeleted` = ?,`customColorStartHex` = ?,`customColorEndHex` = ?,`useCustomColor` = ? WHERE `id` = ?";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          @NonNull final CardEntity entity) {
        statement.bindLong(1, entity.getId());
        statement.bindString(2, entity.getCardName());
        statement.bindString(3, entity.getLastFourDigits());
        statement.bindDouble(4, entity.getSpendingLimit());
        statement.bindString(5, entity.getAccentHex());
        statement.bindString(6, entity.getExpirationDate());
        statement.bindString(7, entity.getCardType());
        if (entity.getCutOffDay() == null) {
          statement.bindNull(8);
        } else {
          statement.bindLong(8, entity.getCutOffDay());
        }
        if (entity.getDueDay() == null) {
          statement.bindNull(9);
        } else {
          statement.bindLong(9, entity.getDueDay());
        }
        statement.bindLong(10, entity.getUpdatedAt());
        final int _tmp = entity.isDeleted() ? 1 : 0;
        statement.bindLong(11, _tmp);
        if (entity.getCustomColorStartHex() == null) {
          statement.bindNull(12);
        } else {
          statement.bindString(12, entity.getCustomColorStartHex());
        }
        if (entity.getCustomColorEndHex() == null) {
          statement.bindNull(13);
        } else {
          statement.bindString(13, entity.getCustomColorEndHex());
        }
        final int _tmp_1 = entity.getUseCustomColor() ? 1 : 0;
        statement.bindLong(14, _tmp_1);
        statement.bindLong(15, entity.getId());
      }
    });
  }

  @Override
  public Object delete(final CardEntity card, final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        __db.beginTransaction();
        try {
          __deletionAdapterOfCardEntity.handle(card);
          __db.setTransactionSuccessful();
          return Unit.INSTANCE;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Object softDeleteById(final long cardId, final long updatedAt,
      final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        final SupportSQLiteStatement _stmt = __preparedStmtOfSoftDeleteById.acquire();
        int _argIndex = 1;
        _stmt.bindLong(_argIndex, updatedAt);
        _argIndex = 2;
        _stmt.bindLong(_argIndex, cardId);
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
  public Object deleteById(final long cardId, final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        final SupportSQLiteStatement _stmt = __preparedStmtOfDeleteById.acquire();
        int _argIndex = 1;
        _stmt.bindLong(_argIndex, cardId);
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
  public Object upsert(final CardEntity card, final Continuation<? super Long> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Long>() {
      @Override
      @NonNull
      public Long call() throws Exception {
        __db.beginTransaction();
        try {
          final Long _result = __upsertionAdapterOfCardEntity.upsertAndReturnId(card);
          __db.setTransactionSuccessful();
          return _result;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Object getAllForSync(final Continuation<? super List<CardEntity>> $completion) {
    final String _sql = "SELECT * FROM cards";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 0);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<List<CardEntity>>() {
      @Override
      @NonNull
      public List<CardEntity> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfCardName = CursorUtil.getColumnIndexOrThrow(_cursor, "cardName");
          final int _cursorIndexOfLastFourDigits = CursorUtil.getColumnIndexOrThrow(_cursor, "lastFourDigits");
          final int _cursorIndexOfSpendingLimit = CursorUtil.getColumnIndexOrThrow(_cursor, "spendingLimit");
          final int _cursorIndexOfAccentHex = CursorUtil.getColumnIndexOrThrow(_cursor, "accentHex");
          final int _cursorIndexOfExpirationDate = CursorUtil.getColumnIndexOrThrow(_cursor, "expirationDate");
          final int _cursorIndexOfCardType = CursorUtil.getColumnIndexOrThrow(_cursor, "cardType");
          final int _cursorIndexOfCutOffDay = CursorUtil.getColumnIndexOrThrow(_cursor, "cutOffDay");
          final int _cursorIndexOfDueDay = CursorUtil.getColumnIndexOrThrow(_cursor, "dueDay");
          final int _cursorIndexOfUpdatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "updatedAt");
          final int _cursorIndexOfIsDeleted = CursorUtil.getColumnIndexOrThrow(_cursor, "isDeleted");
          final int _cursorIndexOfCustomColorStartHex = CursorUtil.getColumnIndexOrThrow(_cursor, "customColorStartHex");
          final int _cursorIndexOfCustomColorEndHex = CursorUtil.getColumnIndexOrThrow(_cursor, "customColorEndHex");
          final int _cursorIndexOfUseCustomColor = CursorUtil.getColumnIndexOrThrow(_cursor, "useCustomColor");
          final List<CardEntity> _result = new ArrayList<CardEntity>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final CardEntity _item;
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final String _tmpCardName;
            _tmpCardName = _cursor.getString(_cursorIndexOfCardName);
            final String _tmpLastFourDigits;
            _tmpLastFourDigits = _cursor.getString(_cursorIndexOfLastFourDigits);
            final double _tmpSpendingLimit;
            _tmpSpendingLimit = _cursor.getDouble(_cursorIndexOfSpendingLimit);
            final String _tmpAccentHex;
            _tmpAccentHex = _cursor.getString(_cursorIndexOfAccentHex);
            final String _tmpExpirationDate;
            _tmpExpirationDate = _cursor.getString(_cursorIndexOfExpirationDate);
            final String _tmpCardType;
            _tmpCardType = _cursor.getString(_cursorIndexOfCardType);
            final Integer _tmpCutOffDay;
            if (_cursor.isNull(_cursorIndexOfCutOffDay)) {
              _tmpCutOffDay = null;
            } else {
              _tmpCutOffDay = _cursor.getInt(_cursorIndexOfCutOffDay);
            }
            final Integer _tmpDueDay;
            if (_cursor.isNull(_cursorIndexOfDueDay)) {
              _tmpDueDay = null;
            } else {
              _tmpDueDay = _cursor.getInt(_cursorIndexOfDueDay);
            }
            final long _tmpUpdatedAt;
            _tmpUpdatedAt = _cursor.getLong(_cursorIndexOfUpdatedAt);
            final boolean _tmpIsDeleted;
            final int _tmp;
            _tmp = _cursor.getInt(_cursorIndexOfIsDeleted);
            _tmpIsDeleted = _tmp != 0;
            final String _tmpCustomColorStartHex;
            if (_cursor.isNull(_cursorIndexOfCustomColorStartHex)) {
              _tmpCustomColorStartHex = null;
            } else {
              _tmpCustomColorStartHex = _cursor.getString(_cursorIndexOfCustomColorStartHex);
            }
            final String _tmpCustomColorEndHex;
            if (_cursor.isNull(_cursorIndexOfCustomColorEndHex)) {
              _tmpCustomColorEndHex = null;
            } else {
              _tmpCustomColorEndHex = _cursor.getString(_cursorIndexOfCustomColorEndHex);
            }
            final boolean _tmpUseCustomColor;
            final int _tmp_1;
            _tmp_1 = _cursor.getInt(_cursorIndexOfUseCustomColor);
            _tmpUseCustomColor = _tmp_1 != 0;
            _item = new CardEntity(_tmpId,_tmpCardName,_tmpLastFourDigits,_tmpSpendingLimit,_tmpAccentHex,_tmpExpirationDate,_tmpCardType,_tmpCutOffDay,_tmpDueDay,_tmpUpdatedAt,_tmpIsDeleted,_tmpCustomColorStartHex,_tmpCustomColorEndHex,_tmpUseCustomColor);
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
  public Object getById(final long cardId, final Continuation<? super CardEntity> $completion) {
    final String _sql = "SELECT * FROM cards WHERE id = ? LIMIT 1";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    _statement.bindLong(_argIndex, cardId);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<CardEntity>() {
      @Override
      @Nullable
      public CardEntity call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfCardName = CursorUtil.getColumnIndexOrThrow(_cursor, "cardName");
          final int _cursorIndexOfLastFourDigits = CursorUtil.getColumnIndexOrThrow(_cursor, "lastFourDigits");
          final int _cursorIndexOfSpendingLimit = CursorUtil.getColumnIndexOrThrow(_cursor, "spendingLimit");
          final int _cursorIndexOfAccentHex = CursorUtil.getColumnIndexOrThrow(_cursor, "accentHex");
          final int _cursorIndexOfExpirationDate = CursorUtil.getColumnIndexOrThrow(_cursor, "expirationDate");
          final int _cursorIndexOfCardType = CursorUtil.getColumnIndexOrThrow(_cursor, "cardType");
          final int _cursorIndexOfCutOffDay = CursorUtil.getColumnIndexOrThrow(_cursor, "cutOffDay");
          final int _cursorIndexOfDueDay = CursorUtil.getColumnIndexOrThrow(_cursor, "dueDay");
          final int _cursorIndexOfUpdatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "updatedAt");
          final int _cursorIndexOfIsDeleted = CursorUtil.getColumnIndexOrThrow(_cursor, "isDeleted");
          final int _cursorIndexOfCustomColorStartHex = CursorUtil.getColumnIndexOrThrow(_cursor, "customColorStartHex");
          final int _cursorIndexOfCustomColorEndHex = CursorUtil.getColumnIndexOrThrow(_cursor, "customColorEndHex");
          final int _cursorIndexOfUseCustomColor = CursorUtil.getColumnIndexOrThrow(_cursor, "useCustomColor");
          final CardEntity _result;
          if (_cursor.moveToFirst()) {
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final String _tmpCardName;
            _tmpCardName = _cursor.getString(_cursorIndexOfCardName);
            final String _tmpLastFourDigits;
            _tmpLastFourDigits = _cursor.getString(_cursorIndexOfLastFourDigits);
            final double _tmpSpendingLimit;
            _tmpSpendingLimit = _cursor.getDouble(_cursorIndexOfSpendingLimit);
            final String _tmpAccentHex;
            _tmpAccentHex = _cursor.getString(_cursorIndexOfAccentHex);
            final String _tmpExpirationDate;
            _tmpExpirationDate = _cursor.getString(_cursorIndexOfExpirationDate);
            final String _tmpCardType;
            _tmpCardType = _cursor.getString(_cursorIndexOfCardType);
            final Integer _tmpCutOffDay;
            if (_cursor.isNull(_cursorIndexOfCutOffDay)) {
              _tmpCutOffDay = null;
            } else {
              _tmpCutOffDay = _cursor.getInt(_cursorIndexOfCutOffDay);
            }
            final Integer _tmpDueDay;
            if (_cursor.isNull(_cursorIndexOfDueDay)) {
              _tmpDueDay = null;
            } else {
              _tmpDueDay = _cursor.getInt(_cursorIndexOfDueDay);
            }
            final long _tmpUpdatedAt;
            _tmpUpdatedAt = _cursor.getLong(_cursorIndexOfUpdatedAt);
            final boolean _tmpIsDeleted;
            final int _tmp;
            _tmp = _cursor.getInt(_cursorIndexOfIsDeleted);
            _tmpIsDeleted = _tmp != 0;
            final String _tmpCustomColorStartHex;
            if (_cursor.isNull(_cursorIndexOfCustomColorStartHex)) {
              _tmpCustomColorStartHex = null;
            } else {
              _tmpCustomColorStartHex = _cursor.getString(_cursorIndexOfCustomColorStartHex);
            }
            final String _tmpCustomColorEndHex;
            if (_cursor.isNull(_cursorIndexOfCustomColorEndHex)) {
              _tmpCustomColorEndHex = null;
            } else {
              _tmpCustomColorEndHex = _cursor.getString(_cursorIndexOfCustomColorEndHex);
            }
            final boolean _tmpUseCustomColor;
            final int _tmp_1;
            _tmp_1 = _cursor.getInt(_cursorIndexOfUseCustomColor);
            _tmpUseCustomColor = _tmp_1 != 0;
            _result = new CardEntity(_tmpId,_tmpCardName,_tmpLastFourDigits,_tmpSpendingLimit,_tmpAccentHex,_tmpExpirationDate,_tmpCardType,_tmpCutOffDay,_tmpDueDay,_tmpUpdatedAt,_tmpIsDeleted,_tmpCustomColorStartHex,_tmpCustomColorEndHex,_tmpUseCustomColor);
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
  public Flow<List<CardEntity>> observeAllCards() {
    final String _sql = "SELECT * FROM cards WHERE isDeleted = 0 ORDER BY cardName ASC";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 0);
    return CoroutinesRoom.createFlow(__db, false, new String[] {"cards"}, new Callable<List<CardEntity>>() {
      @Override
      @NonNull
      public List<CardEntity> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfCardName = CursorUtil.getColumnIndexOrThrow(_cursor, "cardName");
          final int _cursorIndexOfLastFourDigits = CursorUtil.getColumnIndexOrThrow(_cursor, "lastFourDigits");
          final int _cursorIndexOfSpendingLimit = CursorUtil.getColumnIndexOrThrow(_cursor, "spendingLimit");
          final int _cursorIndexOfAccentHex = CursorUtil.getColumnIndexOrThrow(_cursor, "accentHex");
          final int _cursorIndexOfExpirationDate = CursorUtil.getColumnIndexOrThrow(_cursor, "expirationDate");
          final int _cursorIndexOfCardType = CursorUtil.getColumnIndexOrThrow(_cursor, "cardType");
          final int _cursorIndexOfCutOffDay = CursorUtil.getColumnIndexOrThrow(_cursor, "cutOffDay");
          final int _cursorIndexOfDueDay = CursorUtil.getColumnIndexOrThrow(_cursor, "dueDay");
          final int _cursorIndexOfUpdatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "updatedAt");
          final int _cursorIndexOfIsDeleted = CursorUtil.getColumnIndexOrThrow(_cursor, "isDeleted");
          final int _cursorIndexOfCustomColorStartHex = CursorUtil.getColumnIndexOrThrow(_cursor, "customColorStartHex");
          final int _cursorIndexOfCustomColorEndHex = CursorUtil.getColumnIndexOrThrow(_cursor, "customColorEndHex");
          final int _cursorIndexOfUseCustomColor = CursorUtil.getColumnIndexOrThrow(_cursor, "useCustomColor");
          final List<CardEntity> _result = new ArrayList<CardEntity>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final CardEntity _item;
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final String _tmpCardName;
            _tmpCardName = _cursor.getString(_cursorIndexOfCardName);
            final String _tmpLastFourDigits;
            _tmpLastFourDigits = _cursor.getString(_cursorIndexOfLastFourDigits);
            final double _tmpSpendingLimit;
            _tmpSpendingLimit = _cursor.getDouble(_cursorIndexOfSpendingLimit);
            final String _tmpAccentHex;
            _tmpAccentHex = _cursor.getString(_cursorIndexOfAccentHex);
            final String _tmpExpirationDate;
            _tmpExpirationDate = _cursor.getString(_cursorIndexOfExpirationDate);
            final String _tmpCardType;
            _tmpCardType = _cursor.getString(_cursorIndexOfCardType);
            final Integer _tmpCutOffDay;
            if (_cursor.isNull(_cursorIndexOfCutOffDay)) {
              _tmpCutOffDay = null;
            } else {
              _tmpCutOffDay = _cursor.getInt(_cursorIndexOfCutOffDay);
            }
            final Integer _tmpDueDay;
            if (_cursor.isNull(_cursorIndexOfDueDay)) {
              _tmpDueDay = null;
            } else {
              _tmpDueDay = _cursor.getInt(_cursorIndexOfDueDay);
            }
            final long _tmpUpdatedAt;
            _tmpUpdatedAt = _cursor.getLong(_cursorIndexOfUpdatedAt);
            final boolean _tmpIsDeleted;
            final int _tmp;
            _tmp = _cursor.getInt(_cursorIndexOfIsDeleted);
            _tmpIsDeleted = _tmp != 0;
            final String _tmpCustomColorStartHex;
            if (_cursor.isNull(_cursorIndexOfCustomColorStartHex)) {
              _tmpCustomColorStartHex = null;
            } else {
              _tmpCustomColorStartHex = _cursor.getString(_cursorIndexOfCustomColorStartHex);
            }
            final String _tmpCustomColorEndHex;
            if (_cursor.isNull(_cursorIndexOfCustomColorEndHex)) {
              _tmpCustomColorEndHex = null;
            } else {
              _tmpCustomColorEndHex = _cursor.getString(_cursorIndexOfCustomColorEndHex);
            }
            final boolean _tmpUseCustomColor;
            final int _tmp_1;
            _tmp_1 = _cursor.getInt(_cursorIndexOfUseCustomColor);
            _tmpUseCustomColor = _tmp_1 != 0;
            _item = new CardEntity(_tmpId,_tmpCardName,_tmpLastFourDigits,_tmpSpendingLimit,_tmpAccentHex,_tmpExpirationDate,_tmpCardType,_tmpCutOffDay,_tmpDueDay,_tmpUpdatedAt,_tmpIsDeleted,_tmpCustomColorStartHex,_tmpCustomColorEndHex,_tmpUseCustomColor);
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
  public Flow<CardEntity> observeCardById(final long cardId) {
    final String _sql = "SELECT * FROM cards WHERE id = ? AND isDeleted = 0";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    _statement.bindLong(_argIndex, cardId);
    return CoroutinesRoom.createFlow(__db, false, new String[] {"cards"}, new Callable<CardEntity>() {
      @Override
      @Nullable
      public CardEntity call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfCardName = CursorUtil.getColumnIndexOrThrow(_cursor, "cardName");
          final int _cursorIndexOfLastFourDigits = CursorUtil.getColumnIndexOrThrow(_cursor, "lastFourDigits");
          final int _cursorIndexOfSpendingLimit = CursorUtil.getColumnIndexOrThrow(_cursor, "spendingLimit");
          final int _cursorIndexOfAccentHex = CursorUtil.getColumnIndexOrThrow(_cursor, "accentHex");
          final int _cursorIndexOfExpirationDate = CursorUtil.getColumnIndexOrThrow(_cursor, "expirationDate");
          final int _cursorIndexOfCardType = CursorUtil.getColumnIndexOrThrow(_cursor, "cardType");
          final int _cursorIndexOfCutOffDay = CursorUtil.getColumnIndexOrThrow(_cursor, "cutOffDay");
          final int _cursorIndexOfDueDay = CursorUtil.getColumnIndexOrThrow(_cursor, "dueDay");
          final int _cursorIndexOfUpdatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "updatedAt");
          final int _cursorIndexOfIsDeleted = CursorUtil.getColumnIndexOrThrow(_cursor, "isDeleted");
          final int _cursorIndexOfCustomColorStartHex = CursorUtil.getColumnIndexOrThrow(_cursor, "customColorStartHex");
          final int _cursorIndexOfCustomColorEndHex = CursorUtil.getColumnIndexOrThrow(_cursor, "customColorEndHex");
          final int _cursorIndexOfUseCustomColor = CursorUtil.getColumnIndexOrThrow(_cursor, "useCustomColor");
          final CardEntity _result;
          if (_cursor.moveToFirst()) {
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final String _tmpCardName;
            _tmpCardName = _cursor.getString(_cursorIndexOfCardName);
            final String _tmpLastFourDigits;
            _tmpLastFourDigits = _cursor.getString(_cursorIndexOfLastFourDigits);
            final double _tmpSpendingLimit;
            _tmpSpendingLimit = _cursor.getDouble(_cursorIndexOfSpendingLimit);
            final String _tmpAccentHex;
            _tmpAccentHex = _cursor.getString(_cursorIndexOfAccentHex);
            final String _tmpExpirationDate;
            _tmpExpirationDate = _cursor.getString(_cursorIndexOfExpirationDate);
            final String _tmpCardType;
            _tmpCardType = _cursor.getString(_cursorIndexOfCardType);
            final Integer _tmpCutOffDay;
            if (_cursor.isNull(_cursorIndexOfCutOffDay)) {
              _tmpCutOffDay = null;
            } else {
              _tmpCutOffDay = _cursor.getInt(_cursorIndexOfCutOffDay);
            }
            final Integer _tmpDueDay;
            if (_cursor.isNull(_cursorIndexOfDueDay)) {
              _tmpDueDay = null;
            } else {
              _tmpDueDay = _cursor.getInt(_cursorIndexOfDueDay);
            }
            final long _tmpUpdatedAt;
            _tmpUpdatedAt = _cursor.getLong(_cursorIndexOfUpdatedAt);
            final boolean _tmpIsDeleted;
            final int _tmp;
            _tmp = _cursor.getInt(_cursorIndexOfIsDeleted);
            _tmpIsDeleted = _tmp != 0;
            final String _tmpCustomColorStartHex;
            if (_cursor.isNull(_cursorIndexOfCustomColorStartHex)) {
              _tmpCustomColorStartHex = null;
            } else {
              _tmpCustomColorStartHex = _cursor.getString(_cursorIndexOfCustomColorStartHex);
            }
            final String _tmpCustomColorEndHex;
            if (_cursor.isNull(_cursorIndexOfCustomColorEndHex)) {
              _tmpCustomColorEndHex = null;
            } else {
              _tmpCustomColorEndHex = _cursor.getString(_cursorIndexOfCustomColorEndHex);
            }
            final boolean _tmpUseCustomColor;
            final int _tmp_1;
            _tmp_1 = _cursor.getInt(_cursorIndexOfUseCustomColor);
            _tmpUseCustomColor = _tmp_1 != 0;
            _result = new CardEntity(_tmpId,_tmpCardName,_tmpLastFourDigits,_tmpSpendingLimit,_tmpAccentHex,_tmpExpirationDate,_tmpCardType,_tmpCutOffDay,_tmpDueDay,_tmpUpdatedAt,_tmpIsDeleted,_tmpCustomColorStartHex,_tmpCustomColorEndHex,_tmpUseCustomColor);
          } else {
            _result = null;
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
  public Flow<CardSummary> observeCardSummary(final long cardId) {
    final String _sql = "\n"
            + "        SELECT c.*,\n"
            + "            COALESCE((SELECT SUM(e.amount) FROM expenses e WHERE e.cardId = c.id AND e.isDeleted = 0), 0.0) AS totalSpent,\n"
            + "            (c.spendingLimit - COALESCE((SELECT SUM(e.amount) FROM expenses e WHERE e.cardId = c.id AND e.isDeleted = 0), 0.0)) AS remainingLimit,\n"
            + "            (SELECT COUNT(*) FROM subscriptions s WHERE s.cardId = c.id AND s.isDeleted = 0) AS subscriptionCount\n"
            + "        FROM cards c\n"
            + "        WHERE c.id = ? AND c.isDeleted = 0\n"
            + "        ";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    _statement.bindLong(_argIndex, cardId);
    return CoroutinesRoom.createFlow(__db, false, new String[] {"expenses", "subscriptions",
        "cards"}, new Callable<CardSummary>() {
      @Override
      @Nullable
      public CardSummary call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfCardName = CursorUtil.getColumnIndexOrThrow(_cursor, "cardName");
          final int _cursorIndexOfLastFourDigits = CursorUtil.getColumnIndexOrThrow(_cursor, "lastFourDigits");
          final int _cursorIndexOfSpendingLimit = CursorUtil.getColumnIndexOrThrow(_cursor, "spendingLimit");
          final int _cursorIndexOfAccentHex = CursorUtil.getColumnIndexOrThrow(_cursor, "accentHex");
          final int _cursorIndexOfExpirationDate = CursorUtil.getColumnIndexOrThrow(_cursor, "expirationDate");
          final int _cursorIndexOfCardType = CursorUtil.getColumnIndexOrThrow(_cursor, "cardType");
          final int _cursorIndexOfCutOffDay = CursorUtil.getColumnIndexOrThrow(_cursor, "cutOffDay");
          final int _cursorIndexOfDueDay = CursorUtil.getColumnIndexOrThrow(_cursor, "dueDay");
          final int _cursorIndexOfUpdatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "updatedAt");
          final int _cursorIndexOfIsDeleted = CursorUtil.getColumnIndexOrThrow(_cursor, "isDeleted");
          final int _cursorIndexOfCustomColorStartHex = CursorUtil.getColumnIndexOrThrow(_cursor, "customColorStartHex");
          final int _cursorIndexOfCustomColorEndHex = CursorUtil.getColumnIndexOrThrow(_cursor, "customColorEndHex");
          final int _cursorIndexOfUseCustomColor = CursorUtil.getColumnIndexOrThrow(_cursor, "useCustomColor");
          final int _cursorIndexOfTotalSpent = CursorUtil.getColumnIndexOrThrow(_cursor, "totalSpent");
          final int _cursorIndexOfRemainingLimit = CursorUtil.getColumnIndexOrThrow(_cursor, "remainingLimit");
          final int _cursorIndexOfSubscriptionCount = CursorUtil.getColumnIndexOrThrow(_cursor, "subscriptionCount");
          final CardSummary _result;
          if (_cursor.moveToFirst()) {
            final double _tmpTotalSpent;
            _tmpTotalSpent = _cursor.getDouble(_cursorIndexOfTotalSpent);
            final double _tmpRemainingLimit;
            _tmpRemainingLimit = _cursor.getDouble(_cursorIndexOfRemainingLimit);
            final int _tmpSubscriptionCount;
            _tmpSubscriptionCount = _cursor.getInt(_cursorIndexOfSubscriptionCount);
            final CardEntity _tmpCard;
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final String _tmpCardName;
            _tmpCardName = _cursor.getString(_cursorIndexOfCardName);
            final String _tmpLastFourDigits;
            _tmpLastFourDigits = _cursor.getString(_cursorIndexOfLastFourDigits);
            final double _tmpSpendingLimit;
            _tmpSpendingLimit = _cursor.getDouble(_cursorIndexOfSpendingLimit);
            final String _tmpAccentHex;
            _tmpAccentHex = _cursor.getString(_cursorIndexOfAccentHex);
            final String _tmpExpirationDate;
            _tmpExpirationDate = _cursor.getString(_cursorIndexOfExpirationDate);
            final String _tmpCardType;
            _tmpCardType = _cursor.getString(_cursorIndexOfCardType);
            final Integer _tmpCutOffDay;
            if (_cursor.isNull(_cursorIndexOfCutOffDay)) {
              _tmpCutOffDay = null;
            } else {
              _tmpCutOffDay = _cursor.getInt(_cursorIndexOfCutOffDay);
            }
            final Integer _tmpDueDay;
            if (_cursor.isNull(_cursorIndexOfDueDay)) {
              _tmpDueDay = null;
            } else {
              _tmpDueDay = _cursor.getInt(_cursorIndexOfDueDay);
            }
            final long _tmpUpdatedAt;
            _tmpUpdatedAt = _cursor.getLong(_cursorIndexOfUpdatedAt);
            final boolean _tmpIsDeleted;
            final int _tmp;
            _tmp = _cursor.getInt(_cursorIndexOfIsDeleted);
            _tmpIsDeleted = _tmp != 0;
            final String _tmpCustomColorStartHex;
            if (_cursor.isNull(_cursorIndexOfCustomColorStartHex)) {
              _tmpCustomColorStartHex = null;
            } else {
              _tmpCustomColorStartHex = _cursor.getString(_cursorIndexOfCustomColorStartHex);
            }
            final String _tmpCustomColorEndHex;
            if (_cursor.isNull(_cursorIndexOfCustomColorEndHex)) {
              _tmpCustomColorEndHex = null;
            } else {
              _tmpCustomColorEndHex = _cursor.getString(_cursorIndexOfCustomColorEndHex);
            }
            final boolean _tmpUseCustomColor;
            final int _tmp_1;
            _tmp_1 = _cursor.getInt(_cursorIndexOfUseCustomColor);
            _tmpUseCustomColor = _tmp_1 != 0;
            _tmpCard = new CardEntity(_tmpId,_tmpCardName,_tmpLastFourDigits,_tmpSpendingLimit,_tmpAccentHex,_tmpExpirationDate,_tmpCardType,_tmpCutOffDay,_tmpDueDay,_tmpUpdatedAt,_tmpIsDeleted,_tmpCustomColorStartHex,_tmpCustomColorEndHex,_tmpUseCustomColor);
            _result = new CardSummary(_tmpCard,_tmpTotalSpent,_tmpRemainingLimit,_tmpSubscriptionCount);
          } else {
            _result = null;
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
  public Flow<List<CardSummary>> observeAllCardSummaries() {
    final String _sql = "\n"
            + "        SELECT c.*,\n"
            + "            COALESCE((SELECT SUM(e.amount) FROM expenses e WHERE e.cardId = c.id AND e.isDeleted = 0), 0.0) AS totalSpent,\n"
            + "            (c.spendingLimit - COALESCE((SELECT SUM(e.amount) FROM expenses e WHERE e.cardId = c.id AND e.isDeleted = 0), 0.0)) AS remainingLimit,\n"
            + "            (SELECT COUNT(*) FROM subscriptions s WHERE s.cardId = c.id AND s.isDeleted = 0) AS subscriptionCount\n"
            + "        FROM cards c\n"
            + "        WHERE c.isDeleted = 0\n"
            + "        ORDER BY c.cardName ASC\n"
            + "        ";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 0);
    return CoroutinesRoom.createFlow(__db, false, new String[] {"expenses", "subscriptions",
        "cards"}, new Callable<List<CardSummary>>() {
      @Override
      @NonNull
      public List<CardSummary> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfCardName = CursorUtil.getColumnIndexOrThrow(_cursor, "cardName");
          final int _cursorIndexOfLastFourDigits = CursorUtil.getColumnIndexOrThrow(_cursor, "lastFourDigits");
          final int _cursorIndexOfSpendingLimit = CursorUtil.getColumnIndexOrThrow(_cursor, "spendingLimit");
          final int _cursorIndexOfAccentHex = CursorUtil.getColumnIndexOrThrow(_cursor, "accentHex");
          final int _cursorIndexOfExpirationDate = CursorUtil.getColumnIndexOrThrow(_cursor, "expirationDate");
          final int _cursorIndexOfCardType = CursorUtil.getColumnIndexOrThrow(_cursor, "cardType");
          final int _cursorIndexOfCutOffDay = CursorUtil.getColumnIndexOrThrow(_cursor, "cutOffDay");
          final int _cursorIndexOfDueDay = CursorUtil.getColumnIndexOrThrow(_cursor, "dueDay");
          final int _cursorIndexOfUpdatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "updatedAt");
          final int _cursorIndexOfIsDeleted = CursorUtil.getColumnIndexOrThrow(_cursor, "isDeleted");
          final int _cursorIndexOfCustomColorStartHex = CursorUtil.getColumnIndexOrThrow(_cursor, "customColorStartHex");
          final int _cursorIndexOfCustomColorEndHex = CursorUtil.getColumnIndexOrThrow(_cursor, "customColorEndHex");
          final int _cursorIndexOfUseCustomColor = CursorUtil.getColumnIndexOrThrow(_cursor, "useCustomColor");
          final int _cursorIndexOfTotalSpent = CursorUtil.getColumnIndexOrThrow(_cursor, "totalSpent");
          final int _cursorIndexOfRemainingLimit = CursorUtil.getColumnIndexOrThrow(_cursor, "remainingLimit");
          final int _cursorIndexOfSubscriptionCount = CursorUtil.getColumnIndexOrThrow(_cursor, "subscriptionCount");
          final List<CardSummary> _result = new ArrayList<CardSummary>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final CardSummary _item;
            final double _tmpTotalSpent;
            _tmpTotalSpent = _cursor.getDouble(_cursorIndexOfTotalSpent);
            final double _tmpRemainingLimit;
            _tmpRemainingLimit = _cursor.getDouble(_cursorIndexOfRemainingLimit);
            final int _tmpSubscriptionCount;
            _tmpSubscriptionCount = _cursor.getInt(_cursorIndexOfSubscriptionCount);
            final CardEntity _tmpCard;
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final String _tmpCardName;
            _tmpCardName = _cursor.getString(_cursorIndexOfCardName);
            final String _tmpLastFourDigits;
            _tmpLastFourDigits = _cursor.getString(_cursorIndexOfLastFourDigits);
            final double _tmpSpendingLimit;
            _tmpSpendingLimit = _cursor.getDouble(_cursorIndexOfSpendingLimit);
            final String _tmpAccentHex;
            _tmpAccentHex = _cursor.getString(_cursorIndexOfAccentHex);
            final String _tmpExpirationDate;
            _tmpExpirationDate = _cursor.getString(_cursorIndexOfExpirationDate);
            final String _tmpCardType;
            _tmpCardType = _cursor.getString(_cursorIndexOfCardType);
            final Integer _tmpCutOffDay;
            if (_cursor.isNull(_cursorIndexOfCutOffDay)) {
              _tmpCutOffDay = null;
            } else {
              _tmpCutOffDay = _cursor.getInt(_cursorIndexOfCutOffDay);
            }
            final Integer _tmpDueDay;
            if (_cursor.isNull(_cursorIndexOfDueDay)) {
              _tmpDueDay = null;
            } else {
              _tmpDueDay = _cursor.getInt(_cursorIndexOfDueDay);
            }
            final long _tmpUpdatedAt;
            _tmpUpdatedAt = _cursor.getLong(_cursorIndexOfUpdatedAt);
            final boolean _tmpIsDeleted;
            final int _tmp;
            _tmp = _cursor.getInt(_cursorIndexOfIsDeleted);
            _tmpIsDeleted = _tmp != 0;
            final String _tmpCustomColorStartHex;
            if (_cursor.isNull(_cursorIndexOfCustomColorStartHex)) {
              _tmpCustomColorStartHex = null;
            } else {
              _tmpCustomColorStartHex = _cursor.getString(_cursorIndexOfCustomColorStartHex);
            }
            final String _tmpCustomColorEndHex;
            if (_cursor.isNull(_cursorIndexOfCustomColorEndHex)) {
              _tmpCustomColorEndHex = null;
            } else {
              _tmpCustomColorEndHex = _cursor.getString(_cursorIndexOfCustomColorEndHex);
            }
            final boolean _tmpUseCustomColor;
            final int _tmp_1;
            _tmp_1 = _cursor.getInt(_cursorIndexOfUseCustomColor);
            _tmpUseCustomColor = _tmp_1 != 0;
            _tmpCard = new CardEntity(_tmpId,_tmpCardName,_tmpLastFourDigits,_tmpSpendingLimit,_tmpAccentHex,_tmpExpirationDate,_tmpCardType,_tmpCutOffDay,_tmpDueDay,_tmpUpdatedAt,_tmpIsDeleted,_tmpCustomColorStartHex,_tmpCustomColorEndHex,_tmpUseCustomColor);
            _item = new CardSummary(_tmpCard,_tmpTotalSpent,_tmpRemainingLimit,_tmpSubscriptionCount);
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

  @NonNull
  public static List<Class<?>> getRequiredConverters() {
    return Collections.emptyList();
  }
}
