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

public class GoldHistoryDbHelper extends SQLiteOpenHelper {

    private static final String DB_NAME = "gold_history.db";
    private static final int DB_VERSION = 1;

    public static final String TABLE_HISTORY = "gold_history";
    public static final String COL_DATE = "price_date";
    public static final String COL_BASE_PRICE = "base_price_vnd_ounce";
    public static final String COL_SOURCE = "source";

    public GoldHistoryDbHelper(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        String createTable = "CREATE TABLE " + TABLE_HISTORY + " ("
                + COL_DATE + " TEXT PRIMARY KEY, "
                + COL_BASE_PRICE + " REAL NOT NULL, "
                + COL_SOURCE + " TEXT"
                + ")";
        db.execSQL(createTable);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // Chưa cần xử lý upgrade cho bài này
    }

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

    public int getCount() {
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT COUNT(*) FROM " + TABLE_HISTORY, null);

        int count = 0;
        if (cursor.moveToFirst()) {
            count = cursor.getInt(0);
        }
        cursor.close();
        return count;
    }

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

        // Query DESC LIMIT 7, nên đảo lại để vẽ từ cũ -> mới
        Collections.reverse(items);
        return items;
    }

    public void seedSampleDataIfEmpty(double todayBasePrice) {
        if (getCount() > 0) return;

        // 7 mốc giá mẫu, dao động nhẹ quanh giá hiện tại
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
}