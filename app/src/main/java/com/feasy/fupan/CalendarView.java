package com.feasy.fupan;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.GridLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.feasy.fupan.db.DiaryDb;
import com.feasy.fupan.model.DiaryEntry;
import com.feasy.fupan.util.Dates;
import com.feasy.fupan.util.TradingCalendar;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class CalendarView {
    public interface Listener {
        void onOpenDiary(String date);
    }

    private static final int MODE_MONTH = 0;
    private static final int MODE_YEAR = 1;

    private final Activity act;
    private final DiaryDb db;
    private final View root;
    private final TextView tvTitle;
    private final TextView segMonth;
    private final TextView segYear;
    private final TextView tvStats;
    private final TextView tvStatsSub;
    private final TextView tvCoverage;
    private final TextView tvMonthEmpty;
    private final TextView tvHint;
    private final GridLayout grid;
    private final GridLayout yearGrid;
    private final LinearLayout monthBox;
    private final LinearLayout yearBox;
    private final LinearLayout weekdayRow;
    private final View barUp;
    private final View barDown;
    private final DonutView donut;

    private int mode = MODE_MONTH;
    private YearMonth ym = YearMonth.now();
    private int year = LocalDate.now().getYear();
    private Listener listener;

    public CalendarView(Activity a) {
        act = a;
        db = DiaryDb.get(a);
        root = LayoutInflater.from(a).inflate(R.layout.view_calendar, null);
        tvTitle = root.findViewById(R.id.tvTitle);
        segMonth = root.findViewById(R.id.segMonth);
        segYear = root.findViewById(R.id.segYear);
        tvStats = root.findViewById(R.id.tvStats);
        tvStatsSub = root.findViewById(R.id.tvStatsSub);
        tvCoverage = root.findViewById(R.id.tvCoverage);
        tvMonthEmpty = root.findViewById(R.id.tvMonthEmpty);
        tvHint = root.findViewById(R.id.tvHint);
        grid = root.findViewById(R.id.grid);
        yearGrid = root.findViewById(R.id.yearGrid);
        monthBox = root.findViewById(R.id.monthBox);
        yearBox = root.findViewById(R.id.yearBox);
        weekdayRow = root.findViewById(R.id.weekdayRow);
        barUp = root.findViewById(R.id.barUp);
        barDown = root.findViewById(R.id.barDown);
        donut = root.findViewById(R.id.donut);

        root.findViewById(R.id.btnPrevMonth).setOnClickListener(v -> {
            if (mode == MODE_MONTH) {
                ym = ym.minusMonths(1);
            } else {
                year--;
            }
            render();
        });
        root.findViewById(R.id.btnNextMonth).setOnClickListener(v -> {
            if (mode == MODE_MONTH) {
                ym = ym.plusMonths(1);
            } else {
                year++;
            }
            render();
        });
        segMonth.setOnClickListener(v -> setMode(MODE_MONTH));
        segYear.setOnClickListener(v -> setMode(MODE_YEAR));

        buildWeekdays();
        render();
    }

    public View view() {
        return root;
    }

    public void setListener(Listener l) {
        listener = l;
    }

    public void refresh() {
        render();
    }

    private void setMode(int m) {
        if (m == MODE_YEAR) {
            year = ym.getYear();
        } else {
            ym = YearMonth.of(year, ym.getMonthValue());
        }
        mode = m;
        render();
    }

    private void render() {
        boolean monthMode = mode == MODE_MONTH;

        segMonth.setBackgroundResource(monthMode ? R.drawable.bg_segment_active : 0);
        segYear.setBackgroundResource(monthMode ? 0 : R.drawable.bg_segment_active);
        segMonth.setTextColor(act.getColor(monthMode ? R.color.text : R.color.text_muted));
        segYear.setTextColor(act.getColor(monthMode ? R.color.text_muted : R.color.text));
        segMonth.setTypeface(null, monthMode ? android.graphics.Typeface.BOLD : android.graphics.Typeface.NORMAL);
        segYear.setTypeface(null, monthMode ? android.graphics.Typeface.NORMAL : android.graphics.Typeface.BOLD);

        monthBox.setVisibility(monthMode ? View.VISIBLE : View.GONE);
        yearBox.setVisibility(monthMode ? View.GONE : View.VISIBLE);
        tvHint.setVisibility(monthMode ? View.VISIBLE : View.GONE);

        if (monthMode) {
            tvTitle.setText(Dates.cn(ym));
            renderMonth();
        } else {
            tvTitle.setText(year + "年");
            renderYear();
        }
    }

    // ---------------- 月视角 ----------------

    private void renderMonth() {
        LocalDate first = ym.atDay(1);
        int offset = first.getDayOfWeek().getValue() - 1; // 周一=0
        int days = ym.lengthOfMonth();
        int rows = (offset + days + 6) / 7;
        String prefix = ym.format(Dates.YM);

        List<DiaryEntry> entries = db.loadRange(prefix + "-01", prefix + "-31");
        Map<String, DiaryEntry> map = new HashMap<>();
        for (DiaryEntry e : entries) {
            map.put(e.date, e);
        }

        grid.removeAllViews();
        int cellH = dp(44);
        for (int i = 0; i < rows * 7; i++) {
            int col = i % 7;
            int dayNum = i - offset + 1;
            if (dayNum < 1 || dayNum > days) {
                FrameLayout placeholder = new FrameLayout(act);
                placeholder.setLayoutParams(cellParams(cellH, col));
                grid.addView(placeholder);
                continue;
            }
            LocalDate d = ym.atDay(dayNum);
            grid.addView(buildCell(d, map.get(d.format(Dates.YMD)), cellH, col));
        }

        int[] s = monthStats(ym);
        updateStats(s[0], s[1], s[2], s[3]);
        tvMonthEmpty.setVisibility(s[2] == 0 ? View.VISIBLE : View.GONE);
        tvMonthEmpty.setText("这个月还没有记录");
    }

    private GridLayout.LayoutParams cellParams(int height, int col) {
        GridLayout.LayoutParams lp = new GridLayout.LayoutParams();
        lp.width = 0;
        lp.height = height;
        lp.columnSpec = GridLayout.spec(col, 1f);
        lp.setMargins(dp(2), dp(2), dp(2), dp(2));
        return lp;
    }

    private FrameLayout buildCell(LocalDate d, DiaryEntry e, int cellH, int col) {
        FrameLayout cell = new FrameLayout(act);
        cell.setLayoutParams(cellParams(cellH, col));

        boolean trading = TradingCalendar.isTradingDay(d);
        boolean up = trading && e != null && e.stance > 0;
        boolean down = trading && e != null && e.stance < 0;
        boolean hasNote = e != null && e.hasNote();
        boolean today = d.format(Dates.YMD).equals(Dates.today());

        int fill;
        int fg;
        if (up) {
            fill = act.getColor(R.color.red);
            fg = Color.WHITE;
        } else if (down) {
            fill = act.getColor(R.color.green);
            fg = Color.WHITE;
        } else if (!trading) {
            fill = Color.TRANSPARENT;
            fg = hasNote ? act.getColor(R.color.text_muted) : act.getColor(R.color.text_faint);
        } else if (hasNote) {
            fill = act.getColor(R.color.card);
            fg = act.getColor(R.color.text);
        } else {
            fill = act.getColor(R.color.neutral_cell);
            fg = act.getColor(R.color.text_muted);
        }

        if (fill != Color.TRANSPARENT) {
            GradientDrawable bg = new GradientDrawable();
            bg.setShape(GradientDrawable.RECTANGLE);
            bg.setCornerRadius(dp(11));
            bg.setColor(fill);
            if (today) {
                bg.setStroke(dp(2), (up || down) ? act.getColor(R.color.text) : act.getColor(R.color.red));
            } else if (trading && !up && !down && hasNote) {
                bg.setStroke(dp(1), act.getColor(R.color.line));
            }
            cell.setBackground(bg);
        } else if (today) {
            GradientDrawable bg = new GradientDrawable();
            bg.setShape(GradientDrawable.RECTANGLE);
            bg.setCornerRadius(dp(11));
            bg.setColor(Color.TRANSPARENT);
            bg.setStroke(dp(2), act.getColor(R.color.red));
            cell.setBackground(bg);
        }

        TextView tv = new TextView(act);
        tv.setText(String.valueOf(d.getDayOfMonth()));
        tv.setGravity(Gravity.CENTER);
        tv.setTextSize(15);
        tv.setTextColor(fg);
        if (today) {
            tv.setTypeface(null, android.graphics.Typeface.BOLD);
        }
        cell.addView(tv, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        if (hasNote) {
            View dot = new View(act);
            GradientDrawable dotBg = new GradientDrawable();
            dotBg.setShape(GradientDrawable.OVAL);
            dotBg.setColor((up || down) ? Color.WHITE
                    : (trading ? act.getColor(R.color.text_muted) : act.getColor(R.color.text_faint)));
            dot.setBackground(dotBg);
            FrameLayout.LayoutParams dlp = new FrameLayout.LayoutParams(dp(4), dp(4));
            dlp.gravity = Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL;
            dlp.bottomMargin = dp(4);
            cell.addView(dot, dlp);
        }

        cell.setOnClickListener(v -> {
            if (listener != null) {
                listener.onOpenDiary(d.format(Dates.YMD));
            }
        });
        return cell;
    }

    // ---------------- 年视角 ----------------

    private void renderYear() {
        yearGrid.removeAllViews();
        int up = 0;
        int down = 0;
        int recorded = 0;
        int trading = 0;
        for (int m = 1; m <= 12; m++) {
            YearMonth ym2 = YearMonth.of(year, m);
            int[] s = monthStats(ym2);
            up += s[0];
            down += s[1];
            recorded += s[2];
            trading += s[3];
            yearGrid.addView(buildYearCard(ym2, s, m - 1));
        }
        updateStats(up, down, recorded, trading);
        tvMonthEmpty.setVisibility(View.GONE);
    }

    private View buildYearCard(YearMonth m, int[] s, int index) {
        LinearLayout card = new LinearLayout(act);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackgroundResource(R.drawable.bg_card);
        card.setPadding(dp(10), dp(10), dp(10), dp(10));
        card.setClickable(true);
        card.setFocusable(true);

        GridLayout.LayoutParams lp = new GridLayout.LayoutParams();
        lp.width = 0;
        lp.height = GridLayout.LayoutParams.WRAP_CONTENT;
        lp.columnSpec = GridLayout.spec(index % 3, 1f);
        lp.setMargins(dp(4), dp(4), dp(4), dp(4));
        card.setLayoutParams(lp);

        TextView title = new TextView(act);
        title.setText(m.getMonthValue() + "月");
        title.setTextSize(13);
        title.setTextColor(act.getColor(R.color.text));
        title.setTypeface(null, android.graphics.Typeface.BOLD);
        card.addView(title);

        TextView counts = new TextView(act);
        counts.setText(String.format(Locale.CHINA, "红 %d · 绿 %d", s[0], s[1]));
        counts.setTextSize(11);
        counts.setTextColor(act.getColor(R.color.text_muted));
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        clp.topMargin = dp(4);
        card.addView(counts, clp);

        LinearLayout bar = new LinearLayout(act);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        GradientDrawable barBg = new GradientDrawable();
        barBg.setColor(act.getColor(R.color.neutral_cell));
        barBg.setCornerRadius(dp(3));
        bar.setBackground(barBg);
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(5));
        blp.topMargin = dp(7);
        card.addView(bar, blp);

        int total = s[0] + s[1];
        View upBar = new View(act);
        upBar.setBackgroundColor(act.getColor(R.color.red));
        View downBar = new View(act);
        downBar.setBackgroundColor(act.getColor(R.color.green));
        LinearLayout.LayoutParams upLp = new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.MATCH_PARENT, total == 0 ? 0 : s[0]);
        LinearLayout.LayoutParams downLp = new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.MATCH_PARENT, total == 0 ? 0 : s[1]);
        bar.addView(upBar, upLp);
        bar.addView(downBar, downLp);

        TextView cov = new TextView(act);
        cov.setText(String.format(Locale.CHINA, "复盘 %d/%d", s[2], s[3]));
        cov.setTextSize(10);
        cov.setTextColor(act.getColor(R.color.text_faint));
        LinearLayout.LayoutParams vlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        vlp.topMargin = dp(5);
        card.addView(cov, vlp);

        card.setOnClickListener(v -> {
            ym = m;
            mode = MODE_MONTH;
            render();
        });
        return card;
    }

    // ---------------- 统计 ----------------

    /** @return [看涨, 看跌, 已复盘交易日, 当月交易日] */
    private int[] monthStats(YearMonth m) {
        String prefix = m.format(Dates.YM);
        List<DiaryEntry> list = db.loadRange(prefix + "-01", prefix + "-31");
        int up = 0;
        int down = 0;
        int recorded = 0;
        for (DiaryEntry e : list) {
            LocalDate d = LocalDate.parse(e.date, Dates.YMD);
            if (!TradingCalendar.isTradingDay(d)) {
                continue; // 休市日不计入红绿与覆盖率
            }
            if (e.stance > 0) {
                up++;
            } else if (e.stance < 0) {
                down++;
            }
            if (e.stance != 0 || e.hasNote()) {
                recorded++;
            }
        }
        return new int[]{up, down, recorded, TradingCalendar.tradingDaysIn(m)};
    }

    private void updateStats(int up, int down, int recorded, int trading) {
        int total = up + down;
        donut.setData(up, down);
        tvStats.setText(String.format(Locale.CHINA, "红 %d 天 · 绿 %d 天", up, down));
        if (total == 0) {
            tvStatsSub.setText("还没有方向记录");
        } else {
            tvStatsSub.setText(String.format(Locale.CHINA, "看涨占比 %d%%（%d/%d）",
                    Math.round(up * 100f / total), up, total));
        }
        int coverage = trading == 0 ? 0 : Math.round(recorded * 100f / trading);
        tvCoverage.setText(String.format(Locale.CHINA, "交易日 %d · 已复盘 %d · 覆盖率 %d%%",
                trading, recorded, coverage));
        setBarWeight(barUp, up);
        setBarWeight(barDown, down);
    }

    private void setBarWeight(View bar, int weight) {
        LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) bar.getLayoutParams();
        lp.width = 0;
        lp.weight = weight;
        bar.setLayoutParams(lp);
    }

    private void buildWeekdays() {
        weekdayRow.removeAllViews();
        String[] names = {"一", "二", "三", "四", "五", "六", "日"};
        for (String n : names) {
            TextView tv = new TextView(act);
            tv.setText(n);
            tv.setGravity(Gravity.CENTER);
            tv.setTextSize(12);
            tv.setTextColor(act.getColor(R.color.text_faint));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0,
                    LinearLayout.LayoutParams.MATCH_PARENT, 1f);
            weekdayRow.addView(tv, lp);
        }
    }

    private int dp(int v) {
        return Math.round(v * act.getResources().getDisplayMetrics().density);
    }
}
