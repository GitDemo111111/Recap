package com.feasy.fupan;

import android.Manifest;
import android.app.Activity;
import android.app.AlarmManager;
import android.app.NotificationManager;
import android.app.TimePickerDialog;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import com.feasy.fupan.reminder.Notifier;
import com.feasy.fupan.reminder.ReminderScheduler;
import com.feasy.fupan.util.Dates;
import com.feasy.fupan.util.Prefs;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Locale;

public class ReminderView {
    private final Activity act;
    private final View root;
    private final Switch swEnabled;
    private final Switch swSecond;
    private final TextView tvTime;
    private final TextView tvPermState;
    private final TextView tvLastRemind;
    private boolean updating = false;

    public ReminderView(Activity a) {
        act = a;
        root = LayoutInflater.from(a).inflate(R.layout.view_reminder, null);
        swEnabled = root.findViewById(R.id.swEnabled);
        swSecond = root.findViewById(R.id.swSecond);
        tvTime = root.findViewById(R.id.tvTime);
        tvPermState = root.findViewById(R.id.tvPermState);
        tvLastRemind = root.findViewById(R.id.tvLastRemind);

        swEnabled.setOnCheckedChangeListener((b, checked) -> {
            if (updating) return;
            Prefs.setReminderEnabled(act, checked);
            ReminderScheduler.scheduleAll(act);
            refresh();
        });
        swSecond.setOnCheckedChangeListener((b, checked) -> {
            if (updating) return;
            Prefs.setSecondEnabled(act, checked);
            ReminderScheduler.scheduleAll(act);
            refresh();
        });
        tvTime.setOnClickListener(v -> new TimePickerDialog(act, (view, hour, minute) -> {
            Prefs.setTime(act, hour, minute);
            ReminderScheduler.scheduleAll(act);
            refresh();
        }, Prefs.hour(act), Prefs.minute(act), true).show());

        root.findViewById(R.id.btnTest).setOnClickListener(v -> {
            Notifier.showTest(act);
            Toast.makeText(act, "测试提醒已发送（约 1 秒后出现在通知栏）", Toast.LENGTH_SHORT).show();
            refresh();
        });
        root.findViewById(R.id.btnPerm).setOnClickListener(v -> openNotificationSettings());
        root.findViewById(R.id.btnBattery).setOnClickListener(v -> openAppSettings());

        refresh();
    }

    public View view() {
        return root;
    }

    public void refresh() {
        updating = true;
        swEnabled.setChecked(Prefs.reminderEnabled(act));
        swSecond.setChecked(Prefs.secondEnabled(act));
        updating = false;
        tvTime.setText(String.format(Locale.CHINA, "%02d:%02d", Prefs.hour(act), Prefs.minute(act)));
        ((TextView) root.findViewById(R.id.tvRemindTitle)).setText(
                String.format(Locale.CHINA, "每天 %02d:%02d 提醒写复盘", Prefs.hour(act), Prefs.minute(act)));

        boolean granted = Build.VERSION.SDK_INT < 33
                || act.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED;
        NotificationManager nm = (NotificationManager) act.getSystemService(Context.NOTIFICATION_SERVICE);
        boolean enabled = nm != null && nm.areNotificationsEnabled();
        boolean exact = Build.VERSION.SDK_INT < 31
                || ((AlarmManager) act.getSystemService(Context.ALARM_SERVICE)).canScheduleExactAlarms();

        String state;
        if (!granted) {
            state = "通知权限没开，提醒发不出来";
        } else if (!enabled) {
            state = "系统里关闭了本应用的通知，提醒发不出来";
        } else if (!exact) {
            state = "通知正常；精确闹钟受限，提醒可能晚几分钟";
        } else {
            state = "通知正常，精确闹钟可用";
        }
        tvPermState.setText(state);
        tvPermState.setTextColor(act.getColor((granted && enabled) ? R.color.green_dark : R.color.red));
        ((TextView) root.findViewById(R.id.btnPerm)).setText(
                (granted && enabled) ? "打开通知设置" : "去开启通知权限");

        long last = Prefs.lastRemindAt(act);
        if (last == 0) {
            tvLastRemind.setText("还没有触发过提醒");
        } else {
            tvLastRemind.setText("上次提醒：" + LocalDateTime.ofInstant(Instant.ofEpochMilli(last),
                    ZoneId.systemDefault()).format(Dates.FULL));
        }
    }

    private void openNotificationSettings() {
        if (Build.VERSION.SDK_INT >= 33
                && act.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            act.requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 20);
            return;
        }
        Intent i = new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                .putExtra(Settings.EXTRA_APP_PACKAGE, act.getPackageName())
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        try {
            act.startActivity(i);
        } catch (Exception e) {
            openAppSettings();
        }
    }

    private void openAppSettings() {
        Intent i = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.parse("package:" + act.getPackageName()))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        try {
            act.startActivity(i);
        } catch (Exception e) {
            Toast.makeText(act, "打不开设置页，请手动到「设置 → 应用 → 复盘笔记」", Toast.LENGTH_LONG).show();
        }
    }
}
