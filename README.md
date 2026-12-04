# 复盘笔记（个人版）

一个只用本机数据的 Android 复盘日记 App：每天先选看涨/看跌，写复盘自动保存；日历按交易日看红绿占比，支持月/年两个视角；全部数据可导出成一个 txt；交易日 15:00 提醒；右上角「技巧」存放验证过的手法。

- 包名：`com.feasy.fupan`
- 版本：1.1（versionCode 2）
- 适配：minSdk 26 / targetSdk 35 / compileSdk 35
- 验证设备：Redmi 24117RK2CC（Android 16 / HyperOS 3.0），1440×3200

## 功能

| 模块 | 说明 |
| --- | --- |
| 日记 | 默认今天，`‹ ›` 翻任意一天补写；先选「看涨（红）/ 看跌（绿）」（再点一次取消）；正文停止输入 0.6 秒自动落库，右上角胶囊显示「已自动保存 HH:mm:ss」；休市日会标注「休市 · 周末/节假日」，仍可补写但不计入红绿统计 |
| 日历 | 月视角：交易日红底=看涨、绿底=看跌、白底带点=只写笔记、灰底=没记录；周末与 2026 年 A 股节假日置灰，不计入统计；今日描边；底部环形图 + 红绿天数 + 看涨占比 + 交易日覆盖率；点日期跳到当天日记 |
| 年视角 | 日历顶部「月 / 年」切换，默认月；年视角显示 12 个月卡片（红/绿/复盘覆盖率），点某月回到该月；年统计同样只算交易日 |
| 导出 | 顶栏「导出」把全部日记 + 技巧 + 统计写成 UTF-8 的 `YYYY-MM-DD复盘笔记.txt`，保存到 `Download/复盘笔记/`；弹窗可分享/打开；同名不覆盖；休市日条目加「（休市）」标记 |
| 提醒 | 交易日 15:00（可改时间）；当天写过就静默跳过；20:30 还没写再补一次（可关）；**休市日不提醒**；有「发一条测试提醒」；开机/更新后自动重排 |
| 技巧 | 顶栏「技巧」打开全屏面板；新增/编辑是**全屏输入页**（大标题 + 占满剩余高度的正文，键盘弹出不遮挡）；点条目编辑、长按删除、编辑页内也可删除；按更新时间倒序 |

## 界面

| 日记 | 日历 · 月 | 日历 · 年 |
| --- | --- | --- |
| ![日记](screenshots/01-diary.png) | ![日历月](screenshots/02-calendar-month.png) | ![日历年](screenshots/03-calendar-year.png) |

| 技巧 | 全屏编辑 | 提醒 |
| --- | --- | --- |
| ![技巧](screenshots/04-tips.png) | ![编辑](screenshots/05-editor.png) | ![提醒](screenshots/06-reminder.png) |

> 截图来自 Android 29 模拟器（1080×2280），真机（Redmi 24117RK2CC / Android 16）安装后外观与之一致，仅状态栏样式不同。

## 交易日规则

`util/TradingCalendar.java` 内置 **2026 年 A 股休市安排**（上交所 2026 年休市公告），只列落在工作日的那几天，周末单独判断：

```
元旦 1/1–1/3：1/1、1/2
春节 2/15–2/23：2/16–2/20、2/23
清明 4/4–4/6：4/6
劳动节 5/1–5/5：5/1、5/4、5/5
端午 6/19–6/21：6/19
中秋 9/25–9/27：9/25
国庆 10/1–10/7：10/1、10/2、10/5、10/6、10/7
```

- `isTradingDay(d)` = 周一~周五 且不在上表；
- 其他年份没有节假日数据时退化为「周一~周五」，补数据只需在 `TradingCalendar.HOLIDAYS` 里 `add(...)`；
- 红绿占比、看涨占比、覆盖率、导出统计都只统计交易日；休市日的记录照常保存与导出。

## 数据存储

- `/data/data/com.feasy.fupan/databases/fupan.db`
  - `diary(date TEXT PRIMARY KEY, stance INTEGER, note TEXT, updated_at INTEGER)`，`stance`：1=看涨、-1=看跌、0=未选
  - `tips(id INTEGER PRIMARY KEY AUTOINCREMENT, title TEXT, content TEXT, created_at INTEGER, updated_at INTEGER)`
- `/data/data/com.feasy.fupan/shared_prefs/prefs.xml`：提醒开关、时间、上次提醒/导出时间
- 纯本地，不申请网络权限。

## 构建

环境：Android SDK `D:\Android`（platforms 35 / build-tools 35.0.0），JDK 21 用 `D:\Android Studio\jbr`，Gradle 8.12 + AGP 8.9.1，无第三方依赖（不用 AndroidX / Kotlin）。

```bash
cd fupan-note
export JAVA_HOME="D:/Android Studio/jbr"
export PATH="$JAVA_HOME/bin:$PATH"
"/c/Users/feasycom/.gradle/wrapper/dists/gradle-8.12-all/ejduaidbjup3bmmkhw3rie4zb/gradle-8.12/bin/gradle" \
  --no-daemon --console=plain assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

产物：`app/build/outputs/apk/debug/app-debug.apk`（debug 签名）。

## 使用提示（小米 / HyperOS）

1. 首次打开请求通知权限，选「始终允许」。
2. 到点收不到提醒：「提醒」页 → 去设置后台权限 → 省电策略选**无限制**、自启动打开。
3. 本 app 只做本地记录与提醒，不上传任何数据。

## 清空数据

设置 → 应用管理 → 复盘笔记 → 清除数据（同时把提醒偏好重置为 15:00、开启）。

## 版本记录

- v1.1：全屏技巧编辑、交易日历（周末+2026 节假日）、月/年双视角、环形图、整体 UI 重做、休市日不提醒
- v1.0：日记/看涨看跌/日历/导出/提醒/技巧首版
