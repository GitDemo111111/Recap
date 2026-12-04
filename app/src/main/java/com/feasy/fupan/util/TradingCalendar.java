package com.feasy.fupan.util;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

/**
 * A 股交易日：周一至周五，且不在休市安排内。
 * 目前内置 2026 年沪深交易所休市的工作日（周末单独判断），
 * 其他年份退化为「周一至周五」，需要时在 HOLIDAYS 里补日期即可。
 */
public final class TradingCalendar {

    private static final Set<LocalDate> HOLIDAYS = new HashSet<>();
    private static final Set<LocalDate> EMPTY = Collections.emptySet();

    static {
        // 2026 年 A 股休市（只列落在工作日的那几天；周末本来就不开市）
        // 元旦 1/1(四)-1/3(六) 休市
        add("2026-01-01", "2026-01-02");
        // 春节 2/15(日)-2/23(一) 休市
        add("2026-02-16", "2026-02-17", "2026-02-18", "2026-02-19", "2026-02-20", "2026-02-23");
        // 清明 4/4(六)-4/6(一) 休市
        add("2026-04-06");
        // 劳动节 5/1(五)-5/5(二) 休市
        add("2026-05-01", "2026-05-04", "2026-05-05");
        // 端午 6/19(五)-6/21(日) 休市
        add("2026-06-19");
        // 中秋 9/25(五)-9/27(日) 休市
        add("2026-09-25");
        // 国庆 10/1(四)-10/7(三) 休市
        add("2026-10-01", "2026-10-02", "2026-10-05", "2026-10-06", "2026-10-07");
    }

    private TradingCalendar() {
    }

    private static void add(String... dates) {
        for (String d : dates) {
            HOLIDAYS.add(LocalDate.parse(d));
        }
    }

    public static boolean hasHolidayData(int year) {
        return year == 2026;
    }

    public static boolean isHoliday(LocalDate d) {
        return holidaysOf(d.getYear()).contains(d);
    }

    private static Set<LocalDate> holidaysOf(int year) {
        return year == 2026 ? HOLIDAYS : EMPTY;
    }

    public static boolean isTradingDay(LocalDate d) {
        DayOfWeek w = d.getDayOfWeek();
        if (w == DayOfWeek.SATURDAY || w == DayOfWeek.SUNDAY) {
            return false;
        }
        return !isHoliday(d);
    }

    public static int tradingDaysIn(YearMonth ym) {
        int n = 0;
        int len = ym.lengthOfMonth();
        for (int day = 1; day <= len; day++) {
            if (isTradingDay(ym.atDay(day))) {
                n++;
            }
        }
        return n;
    }

    public static int tradingDaysIn(int year) {
        int n = 0;
        for (int m = 1; m <= 12; m++) {
            n += tradingDaysIn(YearMonth.of(year, m));
        }
        return n;
    }

    /** 休市原因，用于界面上提示。 */
    public static String closedReason(LocalDate d) {
        DayOfWeek w = d.getDayOfWeek();
        if (w == DayOfWeek.SATURDAY || w == DayOfWeek.SUNDAY) {
            return "周末";
        }
        if (isHoliday(d)) {
            return "节假日";
        }
        return "";
    }
}
