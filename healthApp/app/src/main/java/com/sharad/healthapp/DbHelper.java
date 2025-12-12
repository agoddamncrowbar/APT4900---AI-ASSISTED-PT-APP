package com.sharad.healthapp;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import java.util.ArrayList;
import java.util.List;

public class DbHelper extends SQLiteOpenHelper {

    private static final String DATABASE_NAME = "RehabTracker.db";
    private static final int DATABASE_VERSION = 1;

    // SQL statement to create the table
    private static final String CREATE_TABLE =
            "CREATE TABLE " + ExerciseRecord.TABLE_NAME + " ("
                    + ExerciseRecord.COLUMN_ID + " INTEGER PRIMARY KEY AUTOINCREMENT,"
                    + ExerciseRecord.COLUMN_EXERCISE_NAME + " TEXT,"
                    + ExerciseRecord.COLUMN_DATE + " TEXT NOT NULL" // YYYY-MM-DD format
                    + ");";

    public DbHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL(CREATE_TABLE);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + ExerciseRecord.TABLE_NAME);
        onCreate(db);
    }

    /**
     * Inserts a new correct exercise record into the database.
     */
    public long insertRecord(String exerciseName, String date) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(ExerciseRecord.COLUMN_EXERCISE_NAME, exerciseName);
        values.put(ExerciseRecord.COLUMN_DATE, date);

        long id = db.insert(ExerciseRecord.TABLE_NAME, null, values);
        db.close();
        return id;
    }

    /**
     * Retrieves all unique dates a user has exercised, sorted descending.
     */
    public List<String> getAllUniqueDates() {
        List<String> dates = new ArrayList<>();
        // Use DISTINCT to count a day only once, even if multiple exercises were done.
        String selectQuery = "SELECT DISTINCT " + ExerciseRecord.COLUMN_DATE
                + " FROM " + ExerciseRecord.TABLE_NAME
                + " ORDER BY " + ExerciseRecord.COLUMN_DATE + " DESC";

        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.rawQuery(selectQuery, null);

        if (cursor.moveToFirst()) {
            do {
                // Assuming COLUMN_DATE is at index 0 in the DISTINCT query result
                dates.add(cursor.getString(0));
            } while (cursor.moveToNext());
        }
        cursor.close();
        db.close();
        return dates;
    }
}