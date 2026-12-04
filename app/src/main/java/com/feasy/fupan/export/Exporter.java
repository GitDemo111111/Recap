package com.feasy.fupan.export;

import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.MediaStore;
import android.widget.Toast;

import com.feasy.fupan.db.DiaryDb;
import com.feasy.fupan.model.DiaryEntry;
import com.feasy.fupan.model.Tip;
import com.feasy.fupan.util.Dates;
import com.feasy.fupan.util.Prefs;
import com.feasy.fupan.util.TradingCalendar;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

public final class Exporter {
    private static final DateTimeFormatter TIP_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    private static final String DIR = "复盘笔记";

    private Exporter() {
    }

    /** 把全部数据拼成一个 txt 的正文。 */
    public static String build(Context c) {
        DiaryDb db = DiaryDb.get(c);
        List<DiaryEntry> all = db.loadAll();
        List<Tip> tips = db.tips();

        int up = 0;
        int down = 0;
        int notes = 0;
        int recordedTrading = 0;
        LocalDate min = null;
        LocalDate max = null;
        for (DiaryEntry e : all) {
            LocalDate d = LocalDate.parse(e.date, Dates.YMD);
            if (min == null || d.isBefore(min)) {
                min = d;
            }
            if (max == null || d.isAfter(max)) {
                max = d;
            }
            if (e.hasNote()) {
                notes++;
            }
            if (TradingCalendar.isTradingDay(d)) {
                if (e.stance > 0) {
                    up++;
                } else if (e.stance < 0) {
                    down++;
                }
                if (e.stance != 0 || e.hasNote()) {
                    recordedTrading++;
                }
            }
        }
        if (min == null) {
            min = LocalDate.now();
            max = min;
        }
        int tradingDays = 0;
        for (LocalDate d = min; !d.isAfter(max); d = d.plusDays(1)) {
            if (TradingCalendar.isTradingDay(d)) {
                tradingDays++;
            }
        }

        int total = up + down;
        String pct = total == 0 ? "—" : String.format(Locale.CHINA, "%.1f%%", up * 100.0 / total);

        StringBuilder sb = new StringBuilder(4096);
        sb.append("复盘笔记 · 全部数据汇总\n");
        sb.append("导出时间：").append(LocalDateTime.now().format(Dates.FULL)).append("\n");
        sb.append("共 ").append(notes).append(" 篇笔记 · 看涨 ").append(up).append(" 天（").append(pct)
                .append("）· 看跌 ").append(down).append(" 天\n");
        sb.append("交易日覆盖 ").append(recordedTrading).append("/").append(tradingDays)
                .append("（休市日不计入红绿统计）\n");
        sb.append("\n================ 日记 ================\n\n");

        if (all.isEmpty()) {
            sb.append("（还没有任何记录）\n\n");
        }
        for (DiaryEntry e : all) {
            if (!e.hasNote() && e.stance == 0) {
                continue;
            }
            LocalDate d = LocalDate.parse(e.date, Dates.YMD);
            sb.append("【").append(e.date).append(" ").append(Dates.weekdayCn(d)).append("】 ")
                    .append(e.stanceLabel());
            if (e.stance > 0) {
                sb.append(" 🔴");
            } else if (e.stance < 0) {
                sb.append(" 🟢");
            }
            if (!TradingCalendar.isTradingDay(d)) {
                sb.append("（休市）");
            }
            sb.append("\n");
            sb.append(e.hasNote() ? e.note.trim() : "（只记了方向，没有写内容）");
            sb.append("\n\n");
        }

        sb.append("================ 技巧 ================\n\n");
        if (tips.isEmpty()) {
            sb.append("（还没有技巧记录）\n");
        }
        for (int i = 0; i < tips.size(); i++) {
            Tip t = tips.get(i);
            sb.append("[").append(i + 1).append("] ").append(t.title).append("\n");
            if (t.content != null && !t.content.trim().isEmpty()) {
                sb.append(t.content.trim()).append("\n");
            }
            sb.append("（更新于 ").append(LocalDateTime.ofInstant(
                    Instant.ofEpochMilli(t.updatedAt), ZoneId.systemDefault()).format(TIP_TIME)).append("）\n\n");
        }
        return sb.toString();
    }

    /** 写到「下载 / 复盘笔记 / <日期>复盘笔记.txt」，返回文件 Uri。 */
    public static Uri export(Context c) throws IOException {
        String text = build(c);
        String name = Dates.today() + "复盘笔记.txt";

        if (Build.VERSION.SDK_INT >= 29) {
            ContentResolver cr = c.getContentResolver();
            ContentValues cv = new ContentValues();
            cv.put(MediaStore.MediaColumns.DISPLAY_NAME, name);
            cv.put(MediaStore.MediaColumns.MIME_TYPE, "text/plain");
            cv.put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/" + DIR);

            Uri uri = cr.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, cv);
            if (uri == null) {
                throw new IOException("无法在「下载」目录创建文件");
            }
            try (OutputStream os = cr.openOutputStream(uri)) {
                if (os == null) {
                    throw new IOException("无法写入文件");
                }
                os.write(text.getBytes(StandardCharsets.UTF_8));
                os.flush();
            }

            String shown = name;
            try (Cursor cur = cr.query(uri, new String[]{MediaStore.MediaColumns.DISPLAY_NAME},
                    null, null, null)) {
                if (cur != null && cur.moveToFirst() && cur.getString(0) != null) {
                    shown = cur.getString(0);
                }
            }
            Prefs.setLastExportPath(c, "下载/" + DIR + "/" + shown);
            return uri;
        }

        // Android 9 及以下：直接写公共下载目录
        File dir = new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), DIR);
        if (!dir.exists() && !dir.mkdirs()) {
            throw new IOException("无法创建目录 " + dir.getAbsolutePath());
        }
        File file = new File(dir, name);
        try (FileOutputStream fos = new FileOutputStream(file)) {
            fos.write(text.getBytes(StandardCharsets.UTF_8));
        }
        Prefs.setLastExportPath(c, "下载/" + DIR + "/" + name);
        return Uri.fromFile(file);
    }

    public static void share(Context c, Uri uri) {
        try {
            Intent send = new Intent(Intent.ACTION_SEND)
                    .setType("text/plain")
                    .putExtra(Intent.EXTRA_STREAM, uri)
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            c.startActivity(Intent.createChooser(send, "分享复盘笔记"));
        } catch (Exception e) {
            Toast.makeText(c, "分享失败：" + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }
}
