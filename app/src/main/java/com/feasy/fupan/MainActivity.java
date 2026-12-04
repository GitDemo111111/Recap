package com.feasy.fupan;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.view.WindowInsets;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import com.feasy.fupan.export.Exporter;
import com.feasy.fupan.reminder.Notifier;
import com.feasy.fupan.reminder.ReminderScheduler;
import com.feasy.fupan.util.Dates;
import com.feasy.fupan.util.Prefs;

public class MainActivity extends Activity {
    private FrameLayout pageContainer;
    private FrameLayout overlayHost;
    private DiaryView diaryView;
    private CalendarView calendarView;
    private ReminderView reminderView;
    private TipsPanel tipsPanel;
    private LinearLayout tabDiary;
    private LinearLayout tabCalendar;
    private LinearLayout tabReminder;
    private ImageView iconDiary;
    private ImageView iconCalendar;
    private ImageView iconReminder;
    private TextView labelDiary;
    private TextView labelCalendar;
    private TextView labelReminder;
    private int currentTab = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        View root = findViewById(R.id.root);
        applyInsets(root);

        pageContainer = findViewById(R.id.pageContainer);
        overlayHost = findViewById(R.id.overlayHost);
        tabDiary = findViewById(R.id.tabDiary);
        tabCalendar = findViewById(R.id.tabCalendar);
        tabReminder = findViewById(R.id.tabReminder);
        iconDiary = findViewById(R.id.iconDiary);
        iconCalendar = findViewById(R.id.iconCalendar);
        iconReminder = findViewById(R.id.iconReminder);
        labelDiary = findViewById(R.id.labelDiary);
        labelCalendar = findViewById(R.id.labelCalendar);
        labelReminder = findViewById(R.id.labelReminder);

        diaryView = new DiaryView(this);
        calendarView = new CalendarView(this);
        reminderView = new ReminderView(this);
        calendarView.setListener(this::openDiary);

        pageContainer.addView(diaryView.view(), new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        pageContainer.addView(calendarView.view(), new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        pageContainer.addView(reminderView.view(), new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        tipsPanel = new TipsPanel(this, overlayHost);

        findViewById(R.id.btnExport).setOnClickListener(v -> onExport());
        findViewById(R.id.btnTips).setOnClickListener(v -> tipsPanel.show());
        tabDiary.setOnClickListener(v -> showTab(0));
        tabCalendar.setOnClickListener(v -> showTab(1));
        tabReminder.setOnClickListener(v -> showTab(2));

        showTab(0);
        Notifier.ensureChannel(this);
        ReminderScheduler.scheduleAll(this);
        askNotificationPermission();
        handleIntent(getIntent());
    }

    private void applyInsets(View root) {
        root.setOnApplyWindowInsetsListener((v, insets) -> {
            int top;
            int bottom;
            if (Build.VERSION.SDK_INT >= 30) {
                android.graphics.Insets sys = insets.getInsets(WindowInsets.Type.systemBars());
                android.graphics.Insets ime = insets.getInsets(WindowInsets.Type.ime());
                top = sys.top;
                bottom = Math.max(sys.bottom, ime.bottom);
            } else {
                top = insets.getSystemWindowInsetTop();
                bottom = insets.getSystemWindowInsetBottom();
            }
            v.setPadding(0, top, 0, bottom);
            return insets;
        });
    }

    private void askNotificationPermission() {
        if (Build.VERSION.SDK_INT >= 33
                && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 10);
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        reminderView.refresh();
    }

    private void handleIntent(Intent intent) {
        if (intent != null && intent.getBooleanExtra("open_today", false)) {
            showTab(0);
            diaryView.setDate(Dates.today());
        }
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        handleIntent(intent);
    }

    private void openDiary(String date) {
        showTab(0);
        diaryView.setDate(date);
    }

    private void showTab(int index) {
        currentTab = index;
        diaryView.view().setVisibility(index == 0 ? View.VISIBLE : View.GONE);
        calendarView.view().setVisibility(index == 1 ? View.VISIBLE : View.GONE);
        reminderView.view().setVisibility(index == 2 ? View.VISIBLE : View.GONE);
        styleTabs();
        if (index == 1) {
            calendarView.refresh();
        } else if (index == 2) {
            reminderView.refresh();
        }
    }

    private void styleTabs() {
        int active = getColor(R.color.red);
        int normal = getColor(R.color.text_faint);

        labelDiary.setTextColor(currentTab == 0 ? active : normal);
        labelCalendar.setTextColor(currentTab == 1 ? active : normal);
        labelReminder.setTextColor(currentTab == 2 ? active : normal);

        labelDiary.setTypeface(null, currentTab == 0 ? Typeface.BOLD : Typeface.NORMAL);
        labelCalendar.setTypeface(null, currentTab == 1 ? Typeface.BOLD : Typeface.NORMAL);
        labelReminder.setTypeface(null, currentTab == 2 ? Typeface.BOLD : Typeface.NORMAL);

        iconDiary.setColorFilter(currentTab == 0 ? active : normal);
        iconCalendar.setColorFilter(currentTab == 1 ? active : normal);
        iconReminder.setColorFilter(currentTab == 2 ? active : normal);
    }

    private void onExport() {
        try {
            Uri uri = Exporter.export(this);
            String path = Prefs.lastExportPath(this);
            new AlertDialog.Builder(this)
                    .setTitle("已导出")
                    .setMessage(path + "\n\n文件在手机的「下载 / 复盘笔记」目录里。")
                    .setPositiveButton("分享", (d, w) -> Exporter.share(this, uri))
                    .setNeutralButton("打开", (d, w) -> openExport(uri))
                    .setNegativeButton("关闭", null)
                    .show();
        } catch (Exception e) {
            new AlertDialog.Builder(this)
                    .setTitle("导出失败")
                    .setMessage(String.valueOf(e.getMessage()))
                    .setPositiveButton("好", null)
                    .show();
        }
    }

    private void openExport(Uri uri) {
        Intent view = new Intent(Intent.ACTION_VIEW)
                .setDataAndType(uri, "text/plain")
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        try {
            startActivity(view);
        } catch (Exception e) {
            Toast.makeText(this, "手机上还没有能打开 txt 的应用", Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        Notifier.ensureChannel(this);
        diaryView.onResume();
        if (currentTab == 1) {
            calendarView.refresh();
        } else if (currentTab == 2) {
            reminderView.refresh();
        }
    }

    @Override
    protected void onPause() {
        diaryView.saveNow();
        super.onPause();
    }

    @Override
    public void onBackPressed() {
        if (tipsPanel != null) {
            if (tipsPanel.isEditing()) {
                tipsPanel.closeEditor();
                return;
            }
            if (tipsPanel.isShowing()) {
                tipsPanel.hide();
                return;
            }
        }
        if (currentTab != 0) {
            showTab(0);
            return;
        }
        super.onBackPressed();
    }
}
