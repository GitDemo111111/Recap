package com.feasy.fupan.db;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import com.feasy.fupan.model.DiaryEntry;
import com.feasy.fupan.model.Tip;

import java.util.ArrayList;
import java.util.List;

public class DiaryDb extends SQLiteOpenHelper {
    private static final String NAME = "fupan.db";
    private static final int VERSION = 1;
    private static DiaryDb instance;

    public static synchronized DiaryDb get(Context c) {
        if (instance == null) {
            instance = new DiaryDb(c.getApplicationContext());
        }
        return instance;
    }

    private DiaryDb(Context c) {
        super(c, NAME, null, VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE diary ("
                + "date TEXT PRIMARY KEY,"
                + "stance INTEGER NOT NULL DEFAULT 0,"
                + "note TEXT NOT NULL DEFAULT '',"
                + "updated_at INTEGER NOT NULL DEFAULT 0)");
        db.execSQL("CREATE TABLE tips ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT,"
                + "title TEXT NOT NULL,"
                + "content TEXT NOT NULL,"
                + "created_at INTEGER NOT NULL,"
                + "updated_at INTEGER NOT NULL)");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // v1 起，暂无迁移
    }

    // ---------------- 日记 ----------------

    public DiaryEntry load(String date) {
        try (Cursor cur = getReadableDatabase().query("diary",
                new String[]{"date", "stance", "note", "updated_at"},
                "date=?", new String[]{date}, null, null, null)) {
            if (cur.moveToFirst()) {
                return new DiaryEntry(cur.getString(0), cur.getInt(1), cur.getString(2), cur.getLong(3));
            }
        }
        return null;
    }

    public void save(String date, int stance, String note) {
        String text = note == null ? "" : note;
        if (stance == 0 && text.trim().isEmpty()) {
            delete(date);
            return;
        }
        ContentValues cv = new ContentValues();
        cv.put("date", date);
        cv.put("stance", stance);
        cv.put("note", text);
        cv.put("updated_at", System.currentTimeMillis());
        getWritableDatabase().insertWithOnConflict("diary", null, cv, SQLiteDatabase.CONFLICT_REPLACE);
    }

    public void delete(String date) {
        getWritableDatabase().delete("diary", "date=?", new String[]{date});
    }

    public boolean hasNote(String date) {
        DiaryEntry e = load(date);
        return e != null && e.hasNote();
    }

    public List<DiaryEntry> loadAll() {
        List<DiaryEntry> list = new ArrayList<>();
        try (Cursor cur = getReadableDatabase().query("diary",
                new String[]{"date", "stance", "note", "updated_at"},
                null, null, null, null, "date ASC")) {
            while (cur.moveToNext()) {
                list.add(new DiaryEntry(cur.getString(0), cur.getInt(1), cur.getString(2), cur.getLong(3)));
            }
        }
        return list;
    }

    public List<DiaryEntry> loadRange(String from, String to) {
        List<DiaryEntry> list = new ArrayList<>();
        try (Cursor cur = getReadableDatabase().query("diary",
                new String[]{"date", "stance", "note", "updated_at"},
                "date>=? AND date<=?", new String[]{from, to}, null, null, "date ASC")) {
            while (cur.moveToNext()) {
                list.add(new DiaryEntry(cur.getString(0), cur.getInt(1), cur.getString(2), cur.getLong(3)));
            }
        }
        return list;
    }

    /** @return [看涨天数, 看跌天数] */
    public int[] stanceCounts(String yearMonth) {
        int up = 0, down = 0;
        try (Cursor cur = getReadableDatabase().rawQuery(
                "SELECT stance, COUNT(*) FROM diary WHERE date LIKE ? GROUP BY stance",
                new String[]{yearMonth + "-%"})) {
            while (cur.moveToNext()) {
                int s = cur.getInt(0);
                int n = cur.getInt(1);
                if (s > 0) up += n;
                else if (s < 0) down += n;
            }
        }
        return new int[]{up, down};
    }

    public int noteCount(String yearMonth) {
        try (Cursor cur = getReadableDatabase().rawQuery(
                "SELECT COUNT(*) FROM diary WHERE date LIKE ? AND TRIM(note) <> ''",
                new String[]{yearMonth + "-%"})) {
            if (cur.moveToFirst()) return cur.getInt(0);
        }
        return 0;
    }

    /** 本月有记录的天数（选了方向或写了内容）。 */
    public int recordedDays(String yearMonth) {
        try (Cursor cur = getReadableDatabase().rawQuery(
                "SELECT COUNT(*) FROM diary WHERE date LIKE ? AND (stance <> 0 OR TRIM(note) <> '')",
                new String[]{yearMonth + "-%"})) {
            if (cur.moveToFirst()) return cur.getInt(0);
        }
        return 0;
    }

    // ---------------- 技巧 ----------------

    public List<Tip> tips() {
        List<Tip> list = new ArrayList<>();
        try (Cursor cur = getReadableDatabase().query("tips",
                new String[]{"id", "title", "content", "created_at", "updated_at"},
                null, null, null, null, "updated_at DESC, id DESC")) {
            while (cur.moveToNext()) {
                list.add(new Tip(cur.getLong(0), cur.getString(1), cur.getString(2),
                        cur.getLong(3), cur.getLong(4)));
            }
        }
        return list;
    }

    public long addTip(String title, String content) {
        long now = System.currentTimeMillis();
        ContentValues cv = new ContentValues();
        cv.put("title", title);
        cv.put("content", content);
        cv.put("created_at", now);
        cv.put("updated_at", now);
        return getWritableDatabase().insert("tips", null, cv);
    }

    public void updateTip(long id, String title, String content) {
        ContentValues cv = new ContentValues();
        cv.put("title", title);
        cv.put("content", content);
        cv.put("updated_at", System.currentTimeMillis());
        getWritableDatabase().update("tips", cv, "id=?", new String[]{String.valueOf(id)});
    }

    public void deleteTip(long id) {
        getWritableDatabase().delete("tips", "id=?", new String[]{String.valueOf(id)});
    }
}
