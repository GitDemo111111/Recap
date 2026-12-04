package com.feasy.fupan.reminder;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

import com.feasy.fupan.db.DiaryDb;
import com.feasy.fupan.util.Dates;
import com.feasy.fupan.util.TradingCalendar;

import java.time.LocalDate;

public class ReminderReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        int req = intent == null
                ? ReminderScheduler.REQ_MAIN
                : intent.getIntExtra("req", ReminderScheduler.REQ_MAIN);

        boolean tradingDay = TradingCalendar.isTradingDay(LocalDate.now());
        boolean written = DiaryDb.get(context).hasNote(Dates.today());
        if (tradingDay && !written) {
            if (req == ReminderScheduler.REQ_SECOND) {
                Notifier.show(context, "今天还没写复盘",
                        "已经 20:30 了，今天的多空判断和复盘还没记，点一下现在补上。");
            } else {
                Notifier.show(context, "该写今天的复盘了",
                        "15 点了，先定个方向（看涨 / 看跌），再写几句今天的关键点。");
            }
        }
        // 每次触发后重排下一天，避免被系统清掉重复闹钟
        ReminderScheduler.scheduleAll(context);
    }
}
