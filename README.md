# 多人考勤（纯本地）

Android 原生实现：Kotlin + Jetpack Compose，**无网络、无账号、无云同步**，数据存本机应用私有目录。

蓝本是本机闭源应用「考勤助手」（`org.ccc.aa`，数据层只有打卡/工时/工资表、没有人员表，只能单人用）。本项目保留其「工时 + 加班 + 请假」的现实语义，但把**名单做成主视图**，按多人考勤重排交互。

## 与蓝本的关键差异

| 维度 | 考勤助手 | 本项目 |
| --- | --- | --- |
| 数据主体 | 本机用户（单人） | `staff` 人员表，一人一行，支持班组与在职状态 |
| 打卡入口 | 为自己打卡 | 今日页人员卡片直点，或勾选多人「一键上班」 |
| 时间规则 | 固定在工作制里 | 规则下沉到 `shifts` 班次（上下班/休息/弹性/跨天/工作日），人员只挂默认班次 |
| 例外 | 当天记录 | `schedules` 按天覆盖排班，`leaves` 请假区间，`overtimes` 加班追加 |
| 异常 | 落库快照 | **实时计算不落库**：改班次或弹性后历史统计随之变化 |
| 统计 | 月薪/工时 | 按人：应出勤/实出勤/缺卡/迟到/早退/请假/工时/加班，点行下钻日明细 |
| 存储 | 本地库 + 云备份 | 单文件 `kaoqin.json`（应用私有目录），可导出 CSV/JSON |

## 结构

```
app/src/main/java/org/eta/kaoqin/
  Data.kt        # 数据模型 + Store（JSON 持久化）
  Rules.kt       # 出勤判定：迟到/早退/缺卡/工时/加班
  Ui.kt          # 主题、今日页、人员卡片、补卡/请假/加班弹层
  Ui2.kt         # 人员管理、班次与排班、月度统计、数据导出
  MainActivity.kt
.github/workflows/build.yml   # 推送即在 GitHub 云端构建 debug APK
```

## 构建

本机（Android 手机上的 Linux）没有 Android SDK / aapt2，无法本地编译。构建放在 GitHub Actions：

- push 到 `main` 自动触发
- 产物：Actions → 对应 run → Artifacts → `app-debug`
- 也可手动 `workflow_dispatch`

本地有环境时：

```bash
gradle assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

## 数据模型

```
staff      {id,name,code,group,color,shiftId,active}
shifts     {id,name,inMin,outMin,breakMin,flexMin,crossDay,workdays[]}
schedules  {id,date,staffId,shiftId|null}      # null = 休息
punches    {id,staffId,date,inMin,outMin,source}
leaves     {id,staffId,from,to,type}
overtimes  {id,staffId,date,hours,note}
```

判定：迟到 = 上班 > 班次上班 + 弹性；早退 = 下班 < 班次下班 − 弹性；工时 = 下班 − 上班 − 休息（跨天 +1440）；加班 = max(0, 工时 − 标准工时) + 手工加班。

## 待办

- 按班组整周批量排班
- 工资 / 扣款联动
- 二维码、NFC 打卡
- PDF 报表
- 迁移到 Room（数据量大时）