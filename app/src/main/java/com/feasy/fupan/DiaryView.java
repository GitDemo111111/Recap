package com.feasy.fupan;

import android.app.Activity;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;

import com.feasy.fupan.db.DiaryDb;
import com.feasy.fupan.model.DiaryEntry;
import com.feasy.fupan.util.Dates;
import com.feasy.fupan.util.TradingCalendar;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;

public class DiaryView {
    private final Activity act;
    private final View root;
    private final DiaryDb db;
    private final TextView tvDate;
    private final TextView tvBadge;
    private final TextView tvTradeChip;
    private final TextView tvStanceHint;
    private final View btnUp;
    private final View btnDown;
    private final TextView tvUpTitle;
    private final TextView tvUpSub;
    private final TextView tvDownTitle;
    private final TextView tvDownSub;
    private final TextView tvSaveState;
    private final TextView tvChars;
    private final EditText etNote;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable autoSave = this::saveNow;

    private String date = Dates.today();
    private int stance = 0;
    private boolean loading = false;
    private String saveLabel = "";
    private String lastSeenToday = Dates.today();

    public DiaryView(Activity a) {
        act = a;
        db = DiaryDb.get(a);
        root = LayoutInflater.from(a).inflate(R.layout.view_diary, null);
        tvDate = root.findViewById(R.id.tvDate);
        tvBadge = root.findViewById(R.id.tvBadge);
        tvTradeChip = root.findViewById(R.id.tvTradeChip);
        tvStanceHint = root.findViewById(R.id.tvStanceHint);
        btnUp = root.findViewById(R.id.btnUp);
        btnDown = root.findViewById(R.id.btnDown);
        tvUpTitle = root.findViewById(R.id.tvUpTitle);
        tvUpSub = root.findViewById(R.id.tvUpSub);
        tvDownTitle = root.findViewById(R.id.tvDownTitle);
        tvDownSub = root.findViewById(R.id.tvDownSub);
        tvSaveState = root.findViewById(R.id.tvSaveState);
        tvChars = root.findViewById(R.id.tvChars);
        etNote = root.findViewById(R.id.etNote);

        root.findViewById(R.id.btnPrevDay).setOnClickListener(v -> shiftDay(-1));
        root.findViewById(R.id.btnNextDay).setOnClickListener(v -> shiftDay(1));
        btnUp.setOnClickListener(v -> toggleStance(1));
        btnDown.setOnClickListener(v -> toggleStance(-1));

        etNote.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                if (loading) return;
                tvChars.setText(s.length() + " 字");
                handler.removeCallbacks(autoSave);
                handler.postDelayed(autoSave, 600);
            }
        });

        setDate(Dates.today());
    }

    public View view() {
        return root;
    }

    public void setDate(String ymd) {
        handler.removeCallbacks(autoSave);
        loading = true;
        date = ymd;
        lastSeenToday = Dates.today();
        DiaryEntry e = db.load(ymd);
        stance = e == null ? 0 : e.stance;
        etNote.setText(e == null ? "" : e.note);
        etNote.setSelection(etNote.getText().length());
        loading = false;
        if (e != null && e.updatedAt > 0) {
            saveLabel = "已保存 " + LocalDateTime.ofInstant(
                    Instant.ofEpochMilli(e.updatedAt), ZoneId.systemDefault()).format(Dates.HMS);
        } else {
            saveLabel = "";
        }
        render();
        updateState();
    }

    public void onResume() {
        String today = Dates.today();
        if (date.equals(lastSeenToday) && !date.equals(today)) {
            setDate(today);
        } else {
            render();
        }
    }

    private void shiftDay(int delta) {
        saveNow();
        LocalDate d = LocalDate.parse(date, Dates.YMD).plusDays(delta);
        setDate(d.format(Dates.YMD));
    }

    private void toggleStance(int s) {
        stance = (stance == s) ? 0 : s;
        render();
        saveNow();
    }

    private void render() {
        LocalDate d = LocalDate.parse(date, Dates.YMD);
        tvDate.setText(Dates.cn(date) + " " + Dates.weekdayCn(d));
        tvBadge.setVisibility(date.equals(Dates.today()) ? View.VISIBLE : View.GONE);

        boolean trading = TradingCalendar.isTradingDay(d);
        tvTradeChip.setText(trading ? "交易日" : "休市 · " + TradingCalendar.closedReason(d));
        tvTradeChip.setTextColor(act.getColor(trading ? R.color.text_muted : R.color.text_faint));

        tvStanceHint.setText(trading
                ? act.getString(R.string.stance_hint)
                : "今天休市（" + TradingCalendar.closedReason(d) + "），可补写，但不计入红绿占比");

        styleStance(btnUp, 1);
        styleStance(btnDown, -1);
    }

    private void styleStance(View v, int s) {
        boolean on = stance == s;
        if (s > 0) {
            v.setBackgroundResource(on ? R.drawable.bg_pill_up_on : R.drawable.bg_pill_up_off);
            tvUpTitle.setTextColor(act.getColor(on ? R.color.white : R.color.red));
            tvUpSub.setTextColor(act.getColor(on ? R.color.white : R.color.red));
        } else {
            v.setBackgroundResource(on ? R.drawable.bg_pill_down_on : R.drawable.bg_pill_down_off);
            tvDownTitle.setTextColor(act.getColor(on ? R.color.white : R.color.green));
            tvDownSub.setTextColor(act.getColor(on ? R.color.white : R.color.green));
        }
    }

    public void saveNow() {
        handler.removeCallbacks(autoSave);
        String note = etNote.getText().toString();
        db.save(date, stance, note);
        if (stance == 0 && note.trim().isEmpty()) {
            saveLabel = "";
        } else {
            saveLabel = "已自动保存 " + LocalDateTime.now().format(Dates.HMS);
        }
        updateState();
    }

    private void updateState() {
        tvChars.setText(etNote.getText().length() + " 字");
        tvSaveState.setText(saveLabel);
        tvSaveState.setVisibility(saveLabel.isEmpty() ? View.GONE : View.VISIBLE);
    }
}
