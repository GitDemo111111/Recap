package com.feasy.fupan.util;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;

public final class Dates {
    public static final DateTimeFormatter YMD = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    public static final DateTimeFormatter YM = DateTimeFormatter.ofPattern("yyyy-MM");
    public static final DateTimeFormatter HMS = DateTimeFormatter.ofPattern("HH:mm:ss");
    public static final DateTimeFormatter HM = DateTimeFormatter.ofPattern("HH:mm");
    public static final DateTimeFormatter FULL = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private Dates() {
    }

    public static String today() {
        return LocalDate.now().format(YMD);
    }

    public static String nowFull() {
        return LocalDateTime.now().format(FULL);
    }

    public static String weekdayCn(LocalDate d) {
        switch (d.getDayOfWeek()) {
            case MONDAY: return "星期一";
            case TUESDAY: return "星期二";
            case WEDNESDAY: return "星期三";
            case THURSDAY: return "星期四";
            case FRIDAY: return "星期五";
            case SATURDAY: return "星期六";
            default: return "星期日";
        }
    }

    public static String cn(YearMonth ym) {
        return ym.getYear() + "年" + ym.getMonthValue() + "月";
    }

    public static String cn(String ymd) {
        LocalDate d = LocalDate.parse(ymd, YMD);
        return d.getYear() + "年" + d.getMonthValue() + "月" + d.getDayOfMonth() + "日";
    }
}
