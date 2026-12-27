# 计划手账重复计划完成显示验证

2026-12-28。正式版本 1.4.3 / code19，已发布并核对公开下载。

## 发布结果

2026-12-28T01:53:49+08:00 已发布 [v1.4.3](https://github.com/LieerTsuki/Daybud/releases/tag/v1.4.3)。标签对应[源码提交](https://github.com/LieerTsuki/Daybud/commit/0017c209e78823d9ca17c6e13bdb9fde4fcfd6dd)，已核对为正式 Latest Release。通过公开链接匿名下载 APK、UPDATE.md、SIGNING.json 和 SHA256SUMS.txt，全部与本地文件逐字节及 SHA-256 一致。见[下载回执](evidence/calendar-1.4.3-publication.json)和[标签的远程 CI](https://github.com/LieerTsuki/Daybud/actions/runs/52148211620)。下文测试数字来自本地报告。

## 行为

月历按原重复规则、截止日期和取消记录展示各次安排。勾选完成后，各次标签沿用普通已完成任务的灰色配色。勾选当天没有安排时，月历不会额外插入一条记录。撤销完成后，同一组日期恢复原象限配色。

完成仍作用于整个系列。没有结束日期的系列会在以后月份继续显示为灰色。四象限仍将已完成项归入可折叠分组，统计按系列计数。没有修改提醒调度、Room 8 或 V4 备份格式。

## 复现与检查

修复前，运行下列四个测试类共 44 项，6 项失败。隔天重复的样例原定 10 月 11、13、15 日，取消 13 日后在 14 日勾选，旧月历只显示 14 日。修复目标是只保留 11 日和 15 日的两条灰色标签。

- `PlanCalendarQueryTest` 检查原定日期、重复间隔、结束日、取消记录、跨月过夜和全天计划跨时区显示。
- `PlanCalendarTitlesComposeTest` 在浅色主题下检查非勾选日的标题可见，并读取文字布局核对灰色文字。
- `PlanOverviewViewModelTest` 检查完成计数和已取消日期。
- `PlanOverviewRoomTest` 通过内存 Room 数据库执行完成和撤销，核对月历日期、计划 ID 和取消记录。

## 版本号更新前的开发验证

计划模块 33 个测试类、441 项 JVM 测试全部通过，失败、错误和跳过均为 0，包含上述 6 项回归测试。项目结构检查通过，24 项结构测试全部通过。

```powershell
.\gradlew.bat --offline --console=plain --max-workers=4 :app:testDebugUnitTest --tests 'com.example.lifemanager.domain.plan.*' --tests 'com.example.lifemanager.ui.plan.*' --tests 'com.example.lifemanager.data.plan.*'
python tools/check_project_structure.py
python -m unittest discover -s tools -p test_project_structure.py
```

开发阶段使用 Robolectric 验证界面和 Room 读写，以上数字只对应版本号更新前的测试。

## 1.4.3 / code19 发布前验证

本轮在版本号更新后重新执行。[验证摘要](evidence/calendar-1.4.3-validation.json)记录测试计数、签名、升级样本和标签颜色。

| 检查 | 本轮结果 |
| --- | --- |
| JVM 全量测试 | 121 个测试类、1,282 项，失败、错误、跳过均为 0 |
| 工具 | 项目结构检查、24 项结构测试、17 项签名工具测试通过 |
| 构建与 Lint | Debug、Release、DebugAndroidTest 构建通过。Debug 和 Release Lint 各 0 错误、23 警告 |
| 正式签名 | 包名和版本正确，非调试包，签名轮换链、API 26/27/28/32/33/35 六个签名检查点、16 KiB 对齐通过。签名前后 157 个 ZIP 条目的解压内容一致 |
| 覆盖升级 | 在独立 API 35 模拟器安装已发布的 1.4.2，写入合成样本并启动，再通过 `adb install -r` 升级至正式签名的 1.4.3。未卸载、未清除数据。两次安装的 APK 均与对应文件的 SHA-256 一致，UID 保持 10148 |
| 数据核对 | 25 张表的结构、行数、字段值及 SQLite 类型（含 NULL）、Room 身份和自增序列保持一致。完整性检查及外键检查通过。非空样本包括计划、取消例外、标签和关联、习惯、订阅及日记正文 |
| 签名包界面 | 在四象限勾选“晨间阅读”，12 月 8、10、14、16 日均保留标签，跳过已取消的 12 日，勾选日 28 日未新增记录。用界面节点边界和截图核对，浅色和深色主题分别为灰色 `#E0E0E0` 和 `#424242`。撤销后分别恢复 `#FFB69F` 和 `#74432F` |

正式签名 APK 共 12,706,144 字节，SHA-256 为 `dd44607773201dd9bb91c5b044fae5dcc1fd9b4a84601fe2db9086a4566f4e19`。本地构建日志、签名回执、模拟器快照和截图保存在 `.tools/release-1.4.3/`，未纳入 Git。

限制与过程记录：仅实测 API 35 模拟器，未运行完整设备自动化或真机回归，未覆盖媒体附件、所有私有文件和厂商迁移。首轮安装前的空包检查遇到未安装时的非零退出码，改用包列表核对后继续。模拟器启动时系统桌面出现无响应提示，关闭提示后确认应用界面正常。颜色检查按日期格和标题的实际屏幕范围匹配，修正了初次脚本对节点父子关系的假设。Gradle 运行时查询线程状态产生了一条诊断管道写入错误，构建退出码为 0，测试 XML 已单独汇总。
