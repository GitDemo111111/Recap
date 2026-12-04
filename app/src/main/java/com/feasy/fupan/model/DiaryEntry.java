package com.feasy.fupan.model;

/** 一天的复盘记录。 */
public class DiaryEntry {
    public String date;   // yyyy-MM-dd
    public int stance;    // 1=看涨（红）, -1=看跌（绿）, 0=未选
    public String note;
    public long updatedAt;

    public DiaryEntry() {
    }

    public DiaryEntry(String date, int stance, String note, long updatedAt) {
        this.date = date;
        this.stance = stance;
        this.note = note == null ? "" : note;
        this.updatedAt = updatedAt;
    }

    public boolean hasNote() {
        return note != null && !note.trim().isEmpty();
    }

    public String stanceLabel() {
        if (stance > 0) return "看涨";
        if (stance < 0) return "看跌";
        return "未选方向";
    }
}
