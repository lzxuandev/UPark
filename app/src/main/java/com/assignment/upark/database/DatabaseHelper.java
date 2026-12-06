package com.assignment.upark.database;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import com.assignment.upark.models.User;
import com.google.firebase.Timestamp;

import java.util.Date;

public class DatabaseHelper extends SQLiteOpenHelper {

    private static final String DATABASE_NAME = "upark.db";
    private static final int DATABASE_VERSION = 1;

    public static final String TABLE_USER = "user_profile";

    public static final String COL_UID = "uid";
    public static final String COL_FULL_NAME = "fullName";
    public static final String COL_EMAIL = "email";
    public static final String COL_UTAR_ID = "utarId";
    public static final String COL_PHONE = "phone";
    public static final String COL_ROLE = "role";
    public static final String COL_CREATED_AT = "createdAt";
    public static final String COL_UPDATED_AT = "updatedAt";

    private static DatabaseHelper instance;

    public static synchronized DatabaseHelper getInstance(Context context) {
        if (instance == null) {
            instance = new DatabaseHelper(context.getApplicationContext());
        }
        return instance;
    }

    private DatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        String sql = "CREATE TABLE " + TABLE_USER + " ("
                + COL_UID + " TEXT PRIMARY KEY NOT NULL, "
                + COL_FULL_NAME + " TEXT NOT NULL, "
                + COL_EMAIL + " TEXT NOT NULL, "
                + COL_UTAR_ID + " TEXT NOT NULL, "
                + COL_PHONE + " TEXT NOT NULL, "
                + COL_ROLE + " TEXT NOT NULL, "
                + COL_CREATED_AT + " INTEGER, "
                + COL_UPDATED_AT + " INTEGER)";

        db.execSQL(sql);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_USER);
        onCreate(db);
    }

    // Insert or replace cached user profile
    public boolean saveUser(User user) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues values = new ContentValues();

        values.put(COL_UID, user.getUid());
        values.put(COL_FULL_NAME, user.getFullName());
        values.put(COL_EMAIL, user.getEmail());
        values.put(COL_UTAR_ID, user.getUtarId());
        values.put(COL_PHONE, user.getPhone());
        values.put(COL_ROLE, user.getRole());

        if (user.getCreatedAt() != null) {
            values.put(COL_CREATED_AT, user.getCreatedAt().toDate().getTime());
        }

        if (user.getUpdatedAt() != null) {
            values.put(COL_UPDATED_AT, user.getUpdatedAt().toDate().getTime());
        }

        return db.insertWithOnConflict(
                TABLE_USER, null, values,
                SQLiteDatabase.CONFLICT_REPLACE
        ) != -1;
    }

    // Retrieve cached user profile
    public User getUser(String uid) {
        SQLiteDatabase db = getReadableDatabase();

        try (Cursor cursor = db.query(
                TABLE_USER, null,
                COL_UID + " = ?", new String[]{uid},
                null, null, null)) {

            if (!cursor.moveToFirst()) {
                return null;
            }

            User user = new User();

            user.setUid(cursor.getString(cursor.getColumnIndexOrThrow(COL_UID)));
            user.setFullName(cursor.getString(cursor.getColumnIndexOrThrow(COL_FULL_NAME)));
            user.setEmail(cursor.getString(cursor.getColumnIndexOrThrow(COL_EMAIL)));
            user.setUtarId(cursor.getString(cursor.getColumnIndexOrThrow(COL_UTAR_ID)));
            user.setPhone(cursor.getString(cursor.getColumnIndexOrThrow(COL_PHONE)));
            user.setRole(cursor.getString(cursor.getColumnIndexOrThrow(COL_ROLE)));

            int createdAtIndex = cursor.getColumnIndexOrThrow(COL_CREATED_AT);
            int updatedAtIndex = cursor.getColumnIndexOrThrow(COL_UPDATED_AT);

            if (!cursor.isNull(createdAtIndex)) {
                user.setCreatedAt(new Timestamp(new Date(cursor.getLong(createdAtIndex))));
            }

            if (!cursor.isNull(updatedAtIndex)) {
                user.setUpdatedAt(new Timestamp(new Date(cursor.getLong(updatedAtIndex))));
            }

            return user;
        }
    }

    // Delete a specific cached user profile
    public boolean deleteUser(String uid) {
        SQLiteDatabase db = getWritableDatabase();

        return db.delete(
                TABLE_USER,
                COL_UID + " = ?",
                new String[]{uid}
        ) > 0;
    }

    // Clear all cached user profiles
    public void clearUsers() {
        getWritableDatabase().delete(TABLE_USER, null, null);
    }
}