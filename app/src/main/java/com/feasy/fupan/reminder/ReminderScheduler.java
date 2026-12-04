package com.feasy.fupan.reminder;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

import com.feasy.fupan.util.Prefs;

import java.time.ZonedDateTime;

public final class ReminderScheduler {
    public static final int REQ_MAIN = 1001;
    public static final int REQ_SECOND = 1002;

    private ReminderScheduler() {
    }

    public static void scheduleAll(Context c) {
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        if (am == null) {
            return;
        }
        cancel(c, am, REQ_MAIN);
        cancel(c, am, REQ_SECOND);
        if (!Prefs.reminderEnabled(c)) {
            return;
        }
        set(c, am, REQ_MAIN, Prefs.hour(c), Prefs.minute(c));
        if (Prefs.secondEnabled(c)) {
            set(c, am, REQ_SECOND, 20, 30);
        }
    }

    private static void set(Context c, AlarmManager am, int req, int hour, int minute) {
        long at = nextAt(hour, minute);
        PendingIntent pi = pi(c, req);
        try {
            if (Build.VERSION.SDK_INT >= 31 && !am.canScheduleExactAlarms()) {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi);
            } else {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi);
            }
        } catch (SecurityException e) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi);
        }
    }

    /** 下一次 hour:minute 的时间戳（今天已过就排明天）。 */
    public static long nextAt(int hour, int minute) {
        ZonedDateTime now = ZonedDateTime.now();
        ZonedDateTime target = now.withHour(hour).withMinute(minute).withSecond(0).withNano(0);
        if (!target.isAfter(now)) {
            target = target.plusDays(1);
        }
        return target.toInstant().toEpochMilli();
    }

    public static PendingIntent pi(Context c, int req) {
        Intent intent = new Intent(c, ReminderReceiver.class).putExtra("req", req);
        return PendingIntent.getBroadcast(c, req, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    private static void cancel(Context c, AlarmManager am, int req) {
        try {
            am.cancel(pi(c, req));
        } catch (Exception ignored) {
            // 忽略：没有已排的闹钟
        }
    }
}
