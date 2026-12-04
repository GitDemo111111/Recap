package com.feasy.fupan.util;

import android.content.Context;
import android.content.SharedPreferences;

public final class Prefs {
    private static final String NAME = "prefs";
    private static final String K_ENABLED = "reminder_enabled";
    private static final String K_HOUR = "reminder_hour";
    private static final String K_MINUTE = "reminder_minute";
    private static final String K_SECOND = "reminder_second_enabled";
    private static final String K_LAST_REMIND = "last_remind_at";
    private static final String K_LAST_EXPORT = "last_export_path";

    private Prefs() {
    }

    private static SharedPreferences sp(Context c) {
        return c.getSharedPreferences(NAME, Context.MODE_PRIVATE);
    }

    public static boolean reminderEnabled(Context c) {
        return sp(c).getBoolean(K_ENABLED, true);
    }

    public static void setReminderEnabled(Context c, boolean v) {
        sp(c).edit().putBoolean(K_ENABLED, v).apply();
    }

    public static int hour(Context c) {
        return sp(c).getInt(K_HOUR, 15);
    }

    public static int minute(Context c) {
        return sp(c).getInt(K_MINUTE, 0);
    }

    public static void setTime(Context c, int hour, int minute) {
        sp(c).edit().putInt(K_HOUR, hour).putInt(K_MINUTE, minute).apply();
    }

    public static boolean secondEnabled(Context c) {
        return sp(c).getBoolean(K_SECOND, true);
    }

    public static void setSecondEnabled(Context c, boolean v) {
        sp(c).edit().putBoolean(K_SECOND, v).apply();
    }

    public static long lastRemindAt(Context c) {
        return sp(c).getLong(K_LAST_REMIND, 0L);
    }

    public static void setLastRemindAt(Context c, long v) {
        sp(c).edit().putLong(K_LAST_REMIND, v).apply();
    }

    public static String lastExportPath(Context c) {
        return sp(c).getString(K_LAST_EXPORT, "");
    }

    public static void setLastExportPath(Context c, String v) {
        sp(c).edit().putString(K_LAST_EXPORT, v).apply();
    }
}
