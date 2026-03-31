package com.example.btqt_1;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * SQLite helper dùng để quản lý 2 nhóm dữ liệu:
 * 1. gold_history: dữ liệu giá theo ngày để vẽ biểu đồ.
 * 2. conversion_history: lịch sử những lần người dùng tra cứu / quy đổi.
 */
public class GoldHistoryDbHelper extends SQLiteOpenHelper {

    private static final String DB_NAME = "gold_history.db";
    private static final int DB_VERSION = 2;

    // ===== Bảng dữ liệu giá theo ngày =====
    public static final String TABLE_HISTORY = "gold_history";
    public static final String COL_DATE = "price_date";
    public static final String COL_BASE_PRICE = "base_price_vnd_ounce";
    public static final String COL_SOURCE = "source";

    // ===== Bảng lịch sử quy đổi của người dùng =====
    public static final String TABLE_CONVERSION_HISTORY = "conversion_history";
    public static final String COL_ID = "id";
    public static final String COL_CREATED_AT = "created_at";
    public static final String COL_GOLD_TYPE = "gold_type";
    public static final String COL_UNIT = "unit";
    public static final String COL_AMOUNT = "amount";
    public static final String COL_RESULT_VND = "result_vnd";

    public GoldHistoryDbHelper(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        // Bảng giá theo ngày: mỗi ngày chỉ có 1 record.
        String createPriceHistoryTable = "CREATE TABLE " + TABLE_HISTORY + " ("
                + COL_DATE + " TEXT PRIMARY KEY, "
                + COL_BASE_PRICE + " REAL NOT NULL, "
                + COL_SOURCE + " TEXT"
                + ")";
        db.execSQL(createPriceHistoryTable);

        // Bảng lịch sử tra cứu: cho phép thêm nhiều record, tăng id tự động.
        String createConversionHistoryTable = "CREATE TABLE " + TABLE_CONVERSION_HISTORY + " ("
                + COL_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + COL_CREATED_AT + " TEXT NOT NULL, "
                + COL_GOLD_TYPE + " TEXT NOT NULL, "
                + COL_UNIT + " TEXT NOT NULL, "
                + COL_AMOUNT + " REAL NOT NULL, "
                + COL_RESULT_VND + " REAL NOT NULL"
                + ")";
        db.execSQL(createConversionHistoryTable);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // Version 2 bổ sung bảng conversion_history.
        if (oldVersion < 2) {
            String createConversionHistoryTable = "CREATE TABLE IF NOT EXISTS " + TABLE_CONVERSION_HISTORY + " ("
                    + COL_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                    + COL_CREATED_AT + " TEXT NOT NULL, "
                    + COL_GOLD_TYPE + " TEXT NOT NULL, "
                    + COL_UNIT + " TEXT NOT NULL, "
                    + COL_AMOUNT + " REAL NOT NULL, "
                    + COL_RESULT_VND + " REAL NOT NULL"
                    + ")";
            db.execSQL(createConversionHistoryTable);
        }
    }

    // =====================================================
    // PHẦN 1 - DỮ LIỆU CHO BIỂU ĐỒ 7 NGÀY
    // =====================================================

    /**
     * Thêm hoặc cập nhật giá của một ngày.
     * Nếu ngày đã tồn tại thì ghi đè bằng giá mới.
     */
    public void upsertDailyPrice(String date, double basePriceVndPerOunce, String source) {
        SQLiteDatabase db = getWritableDatabase();

        ContentValues values = new ContentValues();
        values.put(COL_DATE, date);
        values.put(COL_BASE_PRICE, basePriceVndPerOunce);
        values.put(COL_SOURCE, source);

        db.insertWithOnConflict(
                TABLE_HISTORY,
                null,
                values,
                SQLiteDatabase.CONFLICT_REPLACE
        );
    }

    /** Đếm số record hiện có trong bảng giá theo ngày. */
    public int getPriceHistoryCount() {
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT COUNT(*) FROM " + TABLE_HISTORY, null);

        int count = 0;
        if (cursor.moveToFirst()) {
            count = cursor.getInt(0);
        }
        cursor.close();
        return count;
    }

    /** Lấy record giá mới nhất để dùng cho converter và dashboard. */
    public GoldHistoryItem getLatestRecord() {
        SQLiteDatabase db = getReadableDatabase();

        Cursor cursor = db.query(
                TABLE_HISTORY,
                null,
                null,
                null,
                null,
                null,
                COL_DATE + " DESC",
                "1"
        );

        GoldHistoryItem item = null;

        if (cursor.moveToFirst()) {
            String date = cursor.getString(cursor.getColumnIndexOrThrow(COL_DATE));
            double basePrice = cursor.getDouble(cursor.getColumnIndexOrThrow(COL_BASE_PRICE));
            String source = cursor.getString(cursor.getColumnIndexOrThrow(COL_SOURCE));

            item = new GoldHistoryItem(date, basePrice, source);
        }

        cursor.close();
        return item;
    }

    /**
     * Lấy 7 ngày gần nhất trong DB.
     * Query lấy DESC để nhanh, sau đó đảo lại ASC để biểu đồ hiển thị từ cũ -> mới.
     */
    public List<GoldHistoryItem> getLatest7DaysAsc() {
        SQLiteDatabase db = getReadableDatabase();

        Cursor cursor = db.query(
                TABLE_HISTORY,
                null,
                null,
                null,
                null,
                null,
                COL_DATE + " DESC",
                "7"
        );

        List<GoldHistoryItem> items = new ArrayList<>();

        while (cursor.moveToNext()) {
            String date = cursor.getString(cursor.getColumnIndexOrThrow(COL_DATE));
            double basePrice = cursor.getDouble(cursor.getColumnIndexOrThrow(COL_BASE_PRICE));
            String source = cursor.getString(cursor.getColumnIndexOrThrow(COL_SOURCE));

            items.add(new GoldHistoryItem(date, basePrice, source));
        }

        cursor.close();
        Collections.reverse(items);
        return items;
    }

    /**
     * Seed 7 bản ghi mẫu nếu DB đang rỗng.
     * Mục đích: biểu đồ có dữ liệu ngay lần đầu cài app, không cần chờ 7 ngày thật.
     */
    public void seedSampleDataIfEmpty(double todayBasePrice) {
        if (getPriceHistoryCount() > 0) {
            return;
        }

        double[] factors = {0.972, 0.978, 0.985, 0.991, 0.997, 1.003, 1.000};

        Calendar calendar = Calendar.getInstance();
        calendar.add(Calendar.DAY_OF_YEAR, -6);

        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.US);

        for (double factor : factors) {
            String date = sdf.format(calendar.getTime());
            double price = todayBasePrice * factor;

            upsertDailyPrice(date, price, "seed");
            calendar.add(Calendar.DAY_OF_YEAR, 1);
        }
    }

    // =====================================================
    // PHẦN 2 - LỊCH SỬ TRA CỨU / QUY ĐỔI
    // =====================================================

    /** Lưu một record lịch sử mới khi người dùng bấm nút xem kết quả. */
    public void insertConversionHistory(String createdAt, String goldType, String unit, double amount, double resultVnd) {
        SQLiteDatabase db = getWritableDatabase();

        ContentValues values = new ContentValues();
        values.put(COL_CREATED_AT, createdAt);
        values.put(COL_GOLD_TYPE, goldType);
        values.put(COL_UNIT, unit);
        values.put(COL_AMOUNT, amount);
        values.put(COL_RESULT_VND, resultVnd);

        db.insert(TABLE_CONVERSION_HISTORY, null, values);
    }

    /** Đếm tổng số bản ghi lịch sử để tính số trang. */
    public int getConversionHistoryCount() {
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT COUNT(*) FROM " + TABLE_CONVERSION_HISTORY, null);

        int count = 0;
        if (cursor.moveToFirst()) {
            count = cursor.getInt(0);
        }
        cursor.close();
        return count;
    }

    /**
     * Lấy lịch sử theo phân trang.
     * - pageSize: số bản ghi mỗi trang
     * - offset: vị trí bắt đầu lấy dữ liệu
     */
    public List<ConversionHistoryItem> getConversionHistoriesByPage(int pageSize, int offset) {
        SQLiteDatabase db = getReadableDatabase();

        String sql = "SELECT * FROM " + TABLE_CONVERSION_HISTORY
                + " ORDER BY " + COL_ID + " DESC"
                + " LIMIT ? OFFSET ?";

        Cursor cursor = db.rawQuery(
                sql,
                new String[]{String.valueOf(pageSize), String.valueOf(offset)}
        );

        List<ConversionHistoryItem> items = new ArrayList<>();

        while (cursor.moveToNext()) {
            long id = cursor.getLong(cursor.getColumnIndexOrThrow(COL_ID));
            String createdAt = cursor.getString(cursor.getColumnIndexOrThrow(COL_CREATED_AT));
            String goldType = cursor.getString(cursor.getColumnIndexOrThrow(COL_GOLD_TYPE));
            String unit = cursor.getString(cursor.getColumnIndexOrThrow(COL_UNIT));
            double amount = cursor.getDouble(cursor.getColumnIndexOrThrow(COL_AMOUNT));
            double resultVnd = cursor.getDouble(cursor.getColumnIndexOrThrow(COL_RESULT_VND));

            items.add(new ConversionHistoryItem(id, createdAt, goldType, unit, amount, resultVnd));
        }

        cursor.close();
        return items;
    }
}
