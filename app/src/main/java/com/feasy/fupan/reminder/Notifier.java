package com.feasy.fupan.reminder;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;

import com.feasy.fupan.MainActivity;
import com.feasy.fupan.R;
import com.feasy.fupan.util.Prefs;

public final class Notifier {
    public static final String CHANNEL = "fupan_reminder";
    private static final int ID = 1001;

    private Notifier() {
    }

    public static void ensureChannel(Context c) {
        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) {
            return;
        }
        if (nm.getNotificationChannel(CHANNEL) != null) {
            return;
        }
        NotificationChannel ch = new NotificationChannel(CHANNEL, "复盘提醒", NotificationManager.IMPORTANCE_HIGH);
        ch.setDescription("每天提醒写复盘日记");
        ch.enableVibration(true);
        nm.createNotificationChannel(ch);
    }

    public static void show(Context c, String title, String text) {
        ensureChannel(c);
        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) {
            return;
        }
        Intent intent = new Intent(c, MainActivity.class)
                .putExtra("open_today", true)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent pi = PendingIntent.getActivity(c, 0, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        Notification n = new Notification.Builder(c, CHANNEL)
                .setSmallIcon(R.drawable.ic_notify)
                .setContentTitle(title)
                .setContentText(text)
                .setStyle(new Notification.BigTextStyle().bigText(text))
                .setContentIntent(pi)
                .setAutoCancel(true)
                .setShowWhen(true)
                .build();
        try {
            nm.notify(ID, n);
            Prefs.setLastRemindAt(c, System.currentTimeMillis());
        } catch (SecurityException ignored) {
            // 没有通知权限：提醒设置页会显示状态
        }
    }

    public static void showTest(Context c) {
        show(c, "复盘提醒（测试）", "每天 15:00 会像这样提醒你：花 3 分钟写下今天的复盘。");
    }
}
