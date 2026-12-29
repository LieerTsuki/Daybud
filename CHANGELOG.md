# 更新内容

本文件随每次版本更新维护。未发布区是开发进度，不代表手机安装包已经包含新功能。

## 1.6.0 / code21 · 成长工具（2026-12-29 已发布）

- 番茄专注支持关联计划与习惯，后台计时、暂停恢复、结束提醒、休息倒计时、今日和七日统计。完整专注可为纪念林获得水滴。
- 长期目标支持阶段进度、跟随关联计划完成状态、归档与恢复、截止提醒。完成后解锁纪念树。
- 未来书信支持本机正文加密、到期通知、主动拆信和树木开花。纪念日支持公历和农历重复、提前提醒、自定义背景色和只读桌面组件。
- Room 8 非破坏迁移至 9。V5 完整备份纳入成长工具，旧档恢复保留本机成长记录并解除原关联。升级前导出备份，同签名覆盖安装，勿卸载或降级。
- 已知限制。V5 备份与保护备份含明文书信，请妥善保管。通知须主动开启，可能受系统权限、省电和调时影响。成长数据加密后总量需小于 1,800,000 字节。
- [本轮验收记录](docs/daybud-1.6.0-acceptance.md)

**正式发布信息**。2026-12-29 发布，源码提交 `491e2008e5edbdfff57d07fa3aecb82c92cf6d24`，标签 `v1.6.0`。
[下载 1.6.0 正式 APK](https://github.com/LieerTsuki/Daybud/releases/download/v1.6.0/rizhiya-1.6.0.apk) · [GitHub 发布页](https://github.com/LieerTsuki/Daybud/releases/tag/v1.6.0) · [公开发布回执](docs/evidence/daybud-1.6.0-publication.json)
APK SHA-256 `031a86b5d8ce86a2e44ab3f09b262619d625f1c7718b7c918e5f829ab925a20c`。JVM 1,345 项、结构 24 项、签名工具 17 项、设备 16 项全部通过。

## 1.5.0 / code20 · 分阶段功能正式版（2026-12-28 已发布）

基于 1.4.3/code19，保持包名、正式签名轮换链、Room 8 和 V4 备份格式不变。

- 计划手账新增今天、本周、查找和一句话添加，可预览昨日、明日、时间重叠与白天空档。在今天页可选三件优先事项，往日未完成的普通计划可改期。
- 重复计划支持按次完成、跳过、拆出、延后一天、拆分后续系列或结束整个系列。按次完成的记录在原日期变灰，可从原象限撤销。
- 今天页补充待打卡、预计扣费、日记入口和生活回顾。生活回顾支持周、月、年时间轴、热力图、趋势以及 PNG/PDF 汇总导出。
- 日记新增搜索、心情月历、年度像素图、模板、相册、字数统计、往年回忆和按月文字 PDF。
- 习惯新增七日周表、补卡与撤销、成长档案、近 30 日曲线、成就，以及随季节和昼夜变化的森林。
- 订阅新增提前 1/3/7 天提醒、分币种年度分析和剩余预测、分类占比、十二个月趋势、账单月历及年付报价比较。
- 新增今日计划、月历、习惯、森林四类只读桌面组件，以及主题色、紧凑四象限、宽屏四列、截屏与后台预览保护。
- 兼容与升级。Room 8、V4 备份和数据世代保持不变，重复计划按次记录使用现有例外和独立计划机制。升级前仍建议导出完整备份，使用同签名 APK 覆盖安装，不要卸载或清数据。
- 验证记录。1,333 项 JVM 测试、24 项结构检查、84 项 API 35 设备测试、6 项备份设备测试和 17 项签名工具测试通过。正式 APK 非 debuggable、16 KiB 对齐，签名矩阵覆盖 SDK 26/27/28/32/33/35。API 35 x86_64 隔离模拟器完成 1.4.3/code19 到 1.5.0/code20 的不卸载覆盖升级，25 张表、Room 版本、schema 和应用 UID 保持一致。
- 已知限制。本机没有 API 26/28 系统镜像，因此没有执行这两个平台的真实覆盖升级。尚未完成真机通知、不同桌面宿主和应用商店审核。

- 2026-12-28T03:43:57Z（北京时间 11:43:57）发布正式 Latest Release。发布源码 dc6356885eb7e6b3688586078777015ee488d588 已推送 main，tag 为 v1.5.0。APK、UPDATE.md、SIGNING.json 和 SHA256SUMS.txt 已匿名回下载并逐字节核对一致。[下载 1.5.0 正式 APK](https://github.com/LieerTsuki/Daybud/releases/download/v1.5.0/rizhiya-1.5.0.apk) · [正式 Release](https://github.com/LieerTsuki/Daybud/releases/tag/v1.5.0) · [发布回执](docs/evidence/daybud-1.5.0-publication.json) · [验收记录](docs/daybud-1.5.0-acceptance.md)。

## 1.4.3 / code19 · 重复计划完成显示（2026-12-28 已发布）

- 修复重复计划勾选完成后从原日期消失的问题。月历在各次原定日期保留灰色标签，撤销完成后恢复原象限配色。已取消的日期继续跳过。
- 勾选仍完成整个系列。未设结束日期的系列在后续月份也会按原规则显示灰色标签，不再触发提醒。四象限的已完成分组和统计方式保持不变。
- 沿用原包名、签名轮换链、Room 8 和 V4 备份格式，无需迁移。升级前建议导出备份，使用同签名正式 APK 覆盖安装，不卸载、不清数据。详见[验证记录](docs/recurring-calendar-completion.md)。
- 版本更新后 1,282 项 JVM 测试、24 项结构测试与 17 项签名工具测试通过。Debug、Release 和设备测试包构建成功，Debug 和 Release Lint 各 0 错误、23 警告。API 35 独立模拟器从 1.4.2 覆盖升级后，25 张表和应用 UID 核对一致，明暗主题的完成与撤销已实测。未运行完整设备自动化或真机回归，合成样本未覆盖附件。见[验证摘要](docs/evidence/calendar-1.4.3-validation.json)。
- 2026-12-28T01:53:49+08:00 发布正式 Latest Release。发布源码 `0017c209e78823d9ca17c6e13bdb9fde4fcfd6dd` 已推送 main。APK、UPDATE.md、SIGNING.json 和 SHA256SUMS.txt 已匿名回下载，逐字节及 SHA-256 均与本地一致。[下载 1.4.3 正式 APK](https://github.com/LieerTsuki/Daybud/releases/download/v1.4.3/rizhiya-1.4.3.apk) · [正式 Release](https://github.com/LieerTsuki/Daybud/releases/tag/v1.4.3) · [发布回执](docs/evidence/calendar-1.4.3-publication.json)。

## 1.4.2 / code18 · 月历完成状态配色（2026-10-27已发布）

- 计划月历：已完成的有日期任务名称标签统一显示为灰色，适配明暗主题；撤销完成后恢复原四象限配色。只调整月历显示，任务所属象限、日期和数据保持不变。
- 目标版本1.4.2/code18，沿用包名、正式签名与轮换链、Room8及V4备份，无数据库迁移；使用同签名APK覆盖升级，不卸载或清数据。
- 本轮1279项JVM测试、24项结构测试及17项签名工具测试通过；Debug、Release、androidTest构建通过，Debug/Release Lint各0错误、35警告。独立API35模拟器以8条四象限合成任务验证1.4.1→1.4.2覆盖升级，全部表的结构、字段值、类型、NULL、序列及Room身份、应用UID保持；签名包明暗主题灰色显示、撤销完成恢复原色已实测。未运行本轮完整设备自动化或真机回归，空业务表不代表非空用户数据覆盖，见[验收记录](docs/calendar-completed-colors-acceptance.md)及[验证摘要](docs/evidence/calendar-1.4.2-validation.json)。
- 已于2026-10-27T08:30:37+08:00发布正式Latest Release，发布源码`408f0871e0c89a9bffffff26b0e34dae239c6f45`已推送main。APK、UPDATE.md、SIGNING.json与SHA256SUMS.txt四个附件匿名完整回下载，字节数与SHA256全部一致。[下载1.4.2正式APK](https://github.com/LieerTsuki/Daybud/releases/download/v1.4.2/rizhiya-1.4.2.apk) · [正式Release](https://github.com/LieerTsuki/Daybud/releases/tag/v1.4.2) · [发布回执](docs/evidence/calendar-1.4.2-publication.json)。

## 1.4.1 / code17 · 架构改进版（2026-10-23已发布）

发布日期：2026-10-23。正式版本1.4.1/code17，包含以下架构与工程改进。

- 系统备份策略：关闭Android系统云备份，配置旧版备份和新版云备份/设备迁移数据排除规则；应用内完整归档导出、保护备份及确认恢复流程保持。
- 日记读取：以轻量失效通知和同事务内容读取替代重复订阅，用批量关联查询消除逐条附件查询，并覆盖附件关联单独变化的刷新；仍保留完整列表，未实现分页。
- 导航：通过编辑器端口和真实ViewModel适配器处理离开确认及通知，保留世代、渲染戳、草稿与消费保护。
- 媒体端口移至domain、Android导入实现移至data，共用解码放入platform；增加当前架构边界检查及负向验证。
- 提供固定Gradle9.4.1 Wrapper和官方分发包摘要、GitHub Actions检查入口；重建当前架构/索引并完整归档历史文档。
- 修正计划界面Compose回归测试的异步列表等待条件，避免尚未收到目标记录时直接查找控件；不改变应用运行逻辑。
- README首页重新介绍完整应用，明确当前main进度、正式下载及本轮改进；原README全文复制到根目录[README.history.md](README.history.md)，保留原相对链接语境、历史Release与全部记录。
- 数据兼容：版本升级为1.4.1/code17，包名、正式签名身份/轮换链、Room8与V4保持；不清库、不卸载升级。关闭系统备份不删除已有本地记录、归档或旧系统备份，厂商专有迁移行为需另行验证。
- 已完成改进的前一架构阶段验证见[架构验收](docs/architecture-foundation-acceptance.md)和[旧阶段验证摘要](docs/evidence/architecture-foundation-validation.json)。其中20篇含附件fixture的日记内容查询42→2次，联合快照4次，表示查询数量减少，不是手机性能测评。
- 本轮重新完成1279项JVM测试、77项API35设备测试、24项结构检查及17项签名工具测试，failure/error/skipped均为0；Debug/androidTest/Release构建成功，Debug和Release Lint各0错误/23警告。正式签名六个SDK检查点及16KiB对齐通过。API26/28/35独立模拟器以非空合成数据完成1.4.0→1.4.1覆盖升级，逐值保留23张表的结构、字段类型、NULL、序列及Room身份、两份PNG附件、UID与签名，并核对安装APK及重复启动稳定性。模拟数据不代表真实用户或全部私有文件/偏好、OEM迁移和真机性能覆盖。[验证摘要](docs/evidence/architecture-1.4.1-validation.json) · [升级快照](docs/evidence/architecture-1.4.1-upgrades.json) · [发布验收](docs/architecture-1.4.1-acceptance.md)。

- 已于2026-10-23T22:40:40+08:00发布正式Latest Release，发布源码`e536de47571798484eeee5ddd389a64aca6ae0db`。APK、UPDATE.md、SIGNING.json及SHA256SUMS.txt均经匿名完整回下载，字节数与SHA256一致。[下载1.4.1正式APK](https://github.com/LieerTsuki/Daybud/releases/download/v1.4.1/rizhiya-1.4.1.apk) · [正式Release](https://github.com/LieerTsuki/Daybud/releases/tag/v1.4.1) · [公开发布回执](docs/evidence/architecture-1.4.1-publication.json)。

## 1.4.0 / code16 · 保留普通日记、移除AI（2026-10-22已发布）

- 按用户要求移除全部AI日记功能：AI回顾、AI设置、云端/手机推理、模型下载/导入、原生推理库和联网权限；普通日记、草稿、心情、照片/视频、列表/日历、统计和那年今日保留。
- 沿用Room8与V4，旧回顾仅作为历史备份数据保留，不再提供AI页面或运行入口。已排队的旧AI Worker保留不执行的退役类，避免旧任务恢复；备份/恢复不再依赖AI设置。
- README改为项目介绍、功能与安装指南，原全部发布流水和验收链接保留到历史记录部分。
- 使用更高版本号覆盖升级，不以降级、卸载或清数据实现回退。本轮1269项JVM、77项API35设备及17项签名工具测试通过；Debug/androidTest/Release构建成功，Debug/Release lint均0错误/23警告，APK残留检查、正式签名与16KiB对齐通过。API26/28/35覆盖升级保留23张表、UID及签名；现有升级库仅三条默认行，业务空表的保留不代表真实非空用户库。验收与限制见[本轮验收](docs/diary-only-1.4.0-acceptance.md)和[验证汇总](docs/evidence/diary-only-1.4.0-validation.json)。

已于2026-10-22T19:10:12+08:00发布正式Latest Release，发布源码`548b4e288b6577c5a2428ea3ce3cfb585df05ce1`已推送main。APK、更新说明、签名回执和校验文件四个资产均经匿名完整回下载核对。[下载APK](https://github.com/LieerTsuki/Daybud/releases/download/v1.4.0/rizhiya-1.4.0.apk) · [Release](https://github.com/LieerTsuki/Daybud/releases/tag/v1.4.0) · [发布回执](docs/evidence/diary-only-1.4.0-publication.json)。

## 1.3.1-preview / code15 · 纯离线总结测试版（2026-10-22已发布预发布版）

- 按已确认的[设计](docs/superpowers/specs/2026-10-22-offline-only-fast-reviews-design.md)实施：设置与生成只使用手机模型，移除云端入口和生产网络生成依赖；旧自动回顾工作退役，独立离线配置不读取旧密钥，定向清理旧专用凭据。
- GGUF 元数据改为有界缓冲读取，保留完整大小、SHA256、结构与张量校验；显示实际已用时间，区分加载超时、生成超时、进程退出和输出不合格。
- 新增独立的短总结与两条建议协议，按真实分词预算一次纳入全部有效来源；不再因超过8篇强制分批，不静默截断。新旧结果分别校验，保留旧五段存储、Room8、备份V4及历史回顾。新增 ARM dotprod 候选构建与独立能力探测，默认关闭，尚未作手机性能启用判断。
- 用户于2026-10-22明确要求发布当前实现，本轮以测试版发布，不将质量/速度未通过的结果改记为通过。多组真实模型生成仍有事实误述和建议相关性问题；没有 Pura 70 或其他 ARM 真机速度证据，不能宣称已解决等待或满足多数手机。[本轮调查](docs/offline-only-fast-reviews-feasibility.md) · [实施验收进度](docs/offline-only-fast-reviews-acceptance.md) · [测试版发布验收](docs/offline-only-preview-1.3.1-acceptance.md)。
- 开发阶段1462项JVM、79项业务设备、5项实际JNI运行及1项引擎映射检查通过；Debug/androidTest构建成功、lint0错误/34警告。模拟器三篇1135汉字一次观测53234ms，内容质量仍不合格，不是手机速度证明。[开发验证](docs/evidence/offline-only-fast-reviews-20261022-validation.json)。
- 本次发布步骤重新完成Release构建、lint0错误/33警告、17项签名工具测试、正式签名六个SDK点及16KiB检查；API26/28/35覆盖升级保留23张表、UID及签名。测试库为三条默认行/业务空表，不代表非空真实用户库；app/src和schemas与开发测试提交一致，仅版本号改变，未重跑全套开发测试。[发布验证](docs/evidence/offline-preview-1.3.1-validation.json)。

- 已于2026-10-22T17:20:29+08:00公开发布为预发布测试版，源码`0fe9f8d49e6833c46c86281fe1a19d66c4798746`已推送main；APK、更新说明、签名回执、许可证及SHA256SUMS均经匿名完整回下载核对。1.3.0正式Latest保留。 [下载测试版APK](https://github.com/LieerTsuki/Daybud/releases/download/v1.3.1-offline-preview/rizhiya-1.3.1-preview.apk) · [Release](https://github.com/LieerTsuki/Daybud/releases/tag/v1.3.1-offline-preview) · [发布回执](docs/evidence/offline-preview-1.3.1-publication.json)。

## 1.3.0 / code14 · 手机离线原文摘选（2026-10-22已发布，离线功能试用）

- 新增「手机离线 / 云端服务」选择。模型准备完成后可脱离电脑和网络，使用固定llama.cpp CPU引擎在应用私有进程中处理文字；离线无需Key，不自动转用云端。
- 用户已选择保守回顾：模型只选原文编号，程序逐字回填并核对所属日记、日期、字段及来源；心情直接展示已填标签。最多16篇、实际分词和有界分片，超出预算明确拒绝。摘选可能重复、分错类别或遗漏，并非完整总结；自由生成候选因内容偏差和性能限制未纳入交付。
- 模型单独下载或导入，完整大小/SHA256/GGUF校验后启用；模型与配置不进入V4备份。支持取消、删除和运行检查，64位CPU为运行基础，资源不足明确提示；没有多数品牌真机覆盖声明。
- 切换模式持久暂停旧云端自动授权，发送准入避免旧任务在切换完成后继续发送；明确HTTP拒绝显示经过处理的状态类别，真正结果未知仍禁止自动重发。
- 沿用包名、Room8、备份V4和正式签名轮换链，无数据库迁移；保留旧版本。构建、设备、签名、升级及公开下载核对结果见[本轮验收](docs/offline-ai-acceptance.md)。旧版APK和Release保留。
- 本轮1395项JVM、79项业务设备、5项真实原生离线及17项签名工具测试通过；三篇1135汉字的模拟器摘选约96秒、取消8ms。该结果不能代替ARM手机或多数品牌适配验证。正式签名候选六个SDK检查点与16KiB对齐通过；API26/28/35现有模拟器覆盖升级保留23张表字段、类型、NULL、序列、UID及签名，API26/28另保留1.2.0→1.2.1基线步骤。仅有三条默认行、业务空表，不能推断真实用户非空数据覆盖或全部私有文件/偏好。[验证汇总](docs/evidence/offline-ai-1.3.0-validation.json) · [升级证据](docs/evidence/offline-ai-1.3.0-upgrades.json)。已于2026-10-22T00:11:09+08:00发布正式Latest Release（离线原文摘选功能为试用），发布源码`bca5e2f5e1c76c25a7f86c814097d223d6080246`已推送main；APK、两份模型、许可证及校验文件均经匿名完整回下载核对。 [下载1.3.0 APK](https://github.com/LieerTsuki/Daybud/releases/download/v1.3.0/rizhiya-1.3.0.apk) · [Release与模型](https://github.com/LieerTsuki/Daybud/releases/tag/v1.3.0) · [发布回执](docs/evidence/offline-ai-1.3.0-publication.json)

## 1.2.1 / code13 · 页面调整（2026-10-20已发布正式版）

- 计划四象限完整展示全部未完成计划，移除“展开其余”及未完成列表收起操作；已完成计划仍可展开和收起。
- 日记按记录日期倒序，同日按创建时间、ID倒序；补写或修改旧日期后回到对应日期位置。
- AI回顾开始、结束日期改为只读日期框，右侧日历按钮选择日期，确认后更新范围，取消保持原值；上周、上月快捷项保留。
- Room8、V4完整备份及正式签名身份沿用1.2.0，无数据库迁移；本轮验证与发布状态见[页面调整验收](docs/page-polish-1.2.1-acceptance.md)。
- 本轮1295项JVM/125套件、79项API35设备测试、17项签名工具测试全部通过，failure/error/skipped均为0；Debug/androidTest/Release构建成功，lint0错误/51警告。正式签名六个SDK检查点及16KiB对齐通过。现有API35正式1.2.0覆盖升级到1.2.1后，23张表全部字段、类型、NULL值及序列逐值一致，应用UID和签名身份保持。本轮覆盖升级仅验证一台已有数据的API35模拟器，空表仅证明空表保留；未新增API26/28覆盖升级或真机验收，数据库比对不覆盖私有文件和偏好设置。[验证汇总](docs/evidence/page-polish-1.2.1-validation.json)。已于2026-10-20T15:43:28+08:00发布正式Latest Release，发布源码`636e8510ace3dc6d530722263796386164d145b3`已推送main；公开APK及SHA256SUMS回下载一致。[下载1.2.1正式APK](https://github.com/LieerTsuki/Daybud/releases/download/v1.2.1/rizhiya-1.2.1.apk) · [正式Release](https://github.com/LieerTsuki/Daybud/releases/tag/v1.2.1) · [发布回执](docs/evidence/page-polish-1.2.1-publication.json)

## 1.2.0 / code12 · 日记与AI回顾（2026-10-20已发布正式版）

- 新增日记列表/日历、文字与手机图库照片/视频、心情、详情和持久草稿，统一原有界面风格；增加连续记录、月记录次数和那年今日。
- 接入自填HTTPS兼容服务的AI回顾及独立服务设置，按所选真实日记生成五段摘要；密钥使用Android Keystore加密且不进入手动备份。
- Room7→8仅新增日记相关表；完整V4归档包含日记、草稿、媒体和回顾，旧V1–V3恢复保留现有日记。迁移、取消、媒体和维护流程回归已通过。
- 已于2026-10-20T08:52:36+08:00发布[正式Latest Release](https://github.com/LieerTsuki/Daybud/releases/tag/v1.2.0)，源码`f05cced242fad87e8a3d108d4195db348b862c9c`已直接推送main，公开APK及SHA256SUMS回下载一致。[下载APK](https://github.com/LieerTsuki/Daybud/releases/download/v1.2.0/rizhiya-1.2.0.apk) · [发布回执](docs/evidence/diary-1.2.0-publication.json)。1290项JVM/124套件及78项API35设备测试全部通过（0 failure/error/skipped），Debug/androidTest/Release构建成功，lint0错误/51警告；独立审查三项问题已修正并复核。已生成正式签名APK，六个SDK签名边界和API26/28/35三条1.1.4覆盖升级通过，原16张应用表全部字段和序列一致。失败过程、图库/视频实测及截图见[日记验收记录](docs/diary-acceptance.md) · [验证汇总](docs/evidence/diary-1.2.0-validation.json)。

## 1.1.4 / code11 · 正式签名（2026-10-19已发布正式版）

- 引入专用发布密钥、旧→新签名轮换链及可重复使用的签名验证工具。Android9+使用新v3证书，Android8保留旧v2签名以支持覆盖升级。
- 仅版本与发布流程变化，界面沿用1.1.3；包名、Room7、format3/schema7备份与业务数据契约保持。保留历史Release和APK。
- 用户已确认此前真机验证完成。本轮重新执行1210项JVM/107套件全部通过，failure/error/skipped均0；Debug/androidTest/Release构建成功，lint0错误/50警告；17项签名工具保护测试通过。六个精确SDK签名检查点与API26/28/35三条真实覆盖升级通过，16张表及序列一致；API35额外冷启动通过。已于2026-10-19T10:58:44+08:00发布[正式Latest Release](https://github.com/LieerTsuki/Daybud/releases/tag/v1.1.4)，发布源码`4c1838312ebf59c8f3bf5d41f7159c5f60727f51`已直接推送main，公开APK与校验文件回下载一致。[下载正式APK](https://github.com/LieerTsuki/Daybud/releases/download/v1.1.4/rizhiya-1.1.4.apk) · [发布回执](docs/evidence/stable-1.1.4-publication.json)。[正式发布验收](docs/stable-release-acceptance.md) · [签名与恢复](docs/release-signing.md)。

## 1.1.3 / code10 · 设置页精简（2026-10-19已发布预览版）

- 设置页沿用奶油白、薄荷绿与圆角卡片，主题改为紧凑选项，提醒保留计划/订阅开关；备份、恢复和清空改为简洁操作行。
- 移除日期格式调整及首页功能介绍、长权限说明；统一日期展示为YYYY-MM-DD，日期时间保留原时区转换及HH:mm，旧MDY/DMY设置不再改变界面。
- 通知与权限、关于日子芽改为点击打开详情；版本与离线许可证收进关于，保留完整许可证阅读与返回路径。
- 旧日期偏好、业务数据、Room7及format3/schema7备份契约保持，备份授权/保护备份/最终确认和维护保护不减弱。
- 本轮1210项JVM/107套件、74项API35设备测试/27套件全部通过，failure/error/skipped均0；Debug/androidTest/Release及lint成功（0错误/29警告）。真实1.1.2覆盖升级核对16张表所有字段和自增序列一致，历史DMY设置原样保留。已于2026-10-19T00:54:02+08:00发布[1.1.3预览Release](https://github.com/LieerTsuki/Daybud/releases/tag/v1.1.3-rizhiya-preview-20261019)，源码`86e228c3d7b0feb50e9a6afd31712cb13904ac32`直接推送main；公开APK回下载一致。[下载APK](https://github.com/LieerTsuki/Daybud/releases/download/v1.1.3-rizhiya-preview-20261019/rizhiya-1.1.3-settings-polish-preview.apk) · [发布回执](docs/evidence/settings-polish-1.1.3-publication.json) · [验证汇总](docs/evidence/settings-polish-1.1.3-validation.json)，过程及本轮结果见[设置改版验收](docs/settings-polish-acceptance.md)。

## 1.1.2 / code9 · 订阅账单（2026-10-18已发布预览版）

- 订阅列表沿用奶油白、薄荷绿和圆角卡片，显示本月预计费用、使用中订阅及扣费日期；移除CSV导出和多币种说明。
- 新建固定人民币；订阅表单移除币种选择、分类、备注和提前提醒选择，按订阅信息、周期和扣费安排分组，提供日期选择器。旧外币金额保留原币种，不换算或重新标记人民币。
- “统计”改为“账单”：按月切换、预计总额和日期分组明细，突出今天及临近扣费；实际扣费记录单独展示，不自动将预计标为已支付；移除趋势、分类和周期分布图。
- 所有有效订阅改为设备当地扣费当天09:00提醒，沿用系统授权、全局开关和世代保护；旧提前闹钟/通知退役。旧提醒数据不改写，Room7及format3/schema7备份格式保持。
- 本轮1206项JVM/107套件、74项API35设备测试/27套件全部通过（failure/error/skipped均0），Debug/androidTest/Release及lint成功（0错误/29警告）；真实1.1.1覆盖升级核对16张表全部字段和自增序列一致，真实AlarmManager在09:00观察到通知。已于2026-10-18T23:56:24+08:00发布[预览Release](https://github.com/LieerTsuki/Daybud/releases/tag/v1.1.2-rizhiya-preview-20261018)，源码`0bc4d0661b5731e924893a087cd5b33f9effc167`已直接推送main，公开APK回下载与本地12,517,815字节及SHA-256一致。[下载APK](https://github.com/LieerTsuki/Daybud/releases/download/v1.1.2-rizhiya-preview-20261018/rizhiya-1.1.2-subscription-bills-preview.apk) · [发布回执](docs/evidence/subscription-bills-1.1.2-publication.json)。失败轮修正、截图及限制见[订阅账单验收](docs/subscription-bills-acceptance.md)和[验证汇总](docs/evidence/subscription-bills-1.1.2-validation.json)。

## 1.1.1 / code8 · 互动森林（2026-10-18已发布预览版）

- 所有任务的种子、成长树和历代成树共同种在连续的卡通森林里，替换逐任务树木卡片；奶油色天空、薄荷绿山丘、草地、小路、池塘和花草沿用日子芽风格。
- 单击树木打开底部详情面板，查看对应任务、水滴与成长，再手动浇水。成熟树保留；该任务全部树成熟后可再种一棵。仅在实际成长写入后显示水滴动效。
- 支持拖动、双指缩放、缩放/复位按钮与树木查找定位；统计页优先展示共享森林，月历与任务统计保留。
- 安装身份、原预览证书、Room7及format3备份保持，不修改现有任务、记录、树木或浇水关联。已于2026-10-18T13:44:10+08:00发布[1.1.1预览Release](https://github.com/LieerTsuki/Daybud/releases/tag/v1.1.1-rizhiya-preview-20261018)，源码`8cdf1c25800a8758121363feb244ec9d29326dc0`已合并main。
- 本轮1194项JVM/104套件、73项API35设备测试均通过，failure/error/skipped均0；Debug/androidTest/Release构建通过，lint0 error/29 warning。实际1.1.0同签名覆盖升级，16张表全部字段和自增序列一致；六任务、七树与46个浇水关联保留。失败轮次、测试同步修正、APK摘要、截图和限制见[互动森林验收](docs/interactive-forest-acceptance.md)。

- [下载APK](https://github.com/LieerTsuki/Daybud/releases/download/v1.1.1-rizhiya-preview-20261018/rizhiya-1.1.1-interactive-forest-preview.apk)，12,501,431字节，SHA-256 `105eaa52fe81ca632fa947e2ce005a68258ecd1b30f2266eefbb00c896600acf`；公开回下载与本地摘要一致，tag固定在上述已验收源码。发布沿用原签名候选，应用代码未再变更。[发布回执](docs/evidence/interactive-forest-1.1.1-publication.json)。

## 1.1.0 / code7 · 打卡林场（2026-10-17已发布预览版）

- 打卡任务改为六种树木插画；编辑移除图标名称和颜色输入，改为树种选择。
- 统计保留月历，热力图替换为共享林场；每条打卡获得本任务1滴水，手动浇水，20次成熟后可再种一棵。
- 浇水关联具体打卡，撤销精确回退原树；重复点击、维护与数据替换沿用保护。删除任务会连同该任务记录、水滴和树木一起删除，界面需明确确认。
- Room6显式升级到7，只新增林场/浇水表；旧记录折算未使用水滴。新完整备份为format3/schema7，包含全部树木与浇水，严格兼容旧V1/V2导入；旧版应用不能读取新格式。不清库、不改写原图标/颜色等历史字段。
- 本轮1187项JVM/103 suites及72项API35设备测试全部通过，构建成功，lint0 error/50 warning；实际1.0.3同签名覆盖升级，旧13张应用表及Android元数据逐值一致。源码[8bc71db](https://github.com/LieerTsuki/Daybud/commit/8bc71db5f0de03c3c46677a559ddf21139f219ed)已按用户要求快进合并main并推送GitHub，已于2026-10-17T21:19:20+08:00公开发布[1.1.0预览Release](https://github.com/LieerTsuki/Daybud/releases/tag/v1.1.0-rizhiya-preview-20261017)，tag固定在源码同步记录提交`3811291`，应用代码与验收源码一致。公开APK字节数和SHA-256已回下载核对；APK摘要、截图、原始证据和限制见[林场验收记录](docs/habit-forest-acceptance.md)。

- 发布沿用原已验收签名APK；本次重新核对摘要、版本、签名、非debuggable与对齐、tag及59个归档源码文件，未重跑全部测试。[下载APK](https://github.com/LieerTsuki/Daybud/releases/download/v1.1.0-rizhiya-preview-20261017/rizhiya-1.1.0-habit-forest-preview.apk) · [发布回执](docs/evidence/habit-forest-1.1.0-publication.json)。升级前独立备份，同签名覆盖，不降级旧schema；新V3备份需新版恢复。仍使用预览证书，真机、手动TalkBack、大林场性能、全部云文件提供方及正式商店签名未验收。

## 1.0.3 / code6 · 计划界面精简（2026-10-16已发布）

- 隐藏操作成功记录、移除计划搜索；月历周日首列、任务统一字号且每条单行按象限配色，目标显示四个汉字。
- 修复同月点击日期重读整月导致月历短暂消失；刷新保留已核对月历，跨月与世代更换仍阻断旧数据操作。
- 详情、编辑与当天详情精简为名称、备注、有效日期/区间、重复；编辑增加闹钟开关，日期/时间选择器，上海时间展示不显示时区。
- 安装身份、Room6、备份格式保持；既有隐藏字段与实际时刻保留。本轮1161项JVM/97 suites、70项API35设备测试通过，构建/lint通过（0 error/47既有warning），1.0.2覆盖升级后15张表逐值一致。已直接合并main并发布[1.0.3预览Release](https://github.com/LieerTsuki/Daybud/releases/tag/v1.0.3-rizhiya-preview-20261016)，源码`bc260a9c240b60b5354c1ce12591c6e1fb65a721`，公开下载摘要核对一致。验证和发布状态见[本轮验收](docs/planner-polish-acceptance.md)，未验证项不计通过。

## 1.0.2 / code5 · 内嵌月历（2026-10-16已发布）

- 月历内嵌四象限页，默认收起，按钮展开；移除独立日历/统计界面及周、日视图，保留打卡模块自身统计。
- 每个任务名称严格单行、整条按所属象限配色，11至8sp自适应缩字后才省略；空日期格收紧、忙日期自然增高，最多四条及剩余数量。
- 双击日期打开当天全部计划详情，含已完成；长按及无障碍操作同样可打开，完整标题可横向查看，备注与时间等详情完整展示。月份与展开状态随返回/旋转保留，数据替换及维护保护保持。
- 版本1.0.2/code5，安装身份、schema6、原预览证书、V2及旧V1备份兼容不变。升级前保留独立完整备份，同签名覆盖，不卸载清数据。
- 本轮1144项JVM/97 suites和70项API35设备测试通过（均0 failure/error/skipped），Debug/androidTest/Release及lint通过（0 error/47既有warning）。实际1.0.1覆盖升级前后六条合成计划和15张应用数据库表逐值一致，真实双击、单行布局及界面截图已核对。
- 已按既有授权直接合并main并发布[1.0.2预览Release](https://github.com/LieerTsuki/Daybud/releases/tag/v1.0.2-rizhiya-preview-20261016)，源码`e6fdde5984ab61116ad6563a78c993a9c4ef20ee`；本轮记录见[内嵌月历验收](docs/inline-month-acceptance.md)，历史Release和APK保留。

## 1.0.1 / code4 · 四象限计划（2026-10-16已发布）

- 计划首页改为 2×2 四象限，每格均可直接添加计划；移除分类、状态、日期、优先级、标签及排序筛选条和顶部大新增按钮，保留搜索。已完成计划在原象限展开查看并可撤销完成。
- 手动选择「重要且紧急／重要不紧急／紧急不重要／不重要不紧急」。沿用 HIGH／MEDIUM／LOW／NONE 保存，旧计划按原值显示；修改日期不会挪动象限。
- 月历日期格直接显示前两项计划名称及其余数量，选择日期后可查看当天完整列表；未设置日期的计划不进入日历。
- 安装身份、Room schema6、V2备份及旧V1严格兼容不变；沿用预览证书，覆盖前建议独立导出备份，不卸载清数据。版本为1.0.1/code4，历史1.0.0 Release与APK保留。
- 本轮1138项JVM/95 suites和70项API35设备测试通过（均0 failure/error/skipped）；Debug/androidTest/Release与lint复核通过（0 error/47既有warning）。实际1.0.0覆盖升级后六条合成计划及15张数据库表内容不变，补齐真实界面截图和非调试候选性能采样；真机与稳定60fps不作为本轮通过项。
- 已发布[1.0.1预览Release](https://github.com/LieerTsuki/Daybud/releases/tag/v1.0.1-rizhiya-preview-20261016)并合并main，[PR #1](https://github.com/LieerTsuki/Daybud/pull/1)已合并；源码`1f68e3308464e6e664a590d6720c96600e0194b9`。发布前main强制重跑1138项JVM并复核构建/lint通过；70项设备、升级及性能来自前序同源码验收。APK、SHA-256、本轮结果与限制见[四象限改版验收](docs/plan-quadrants-acceptance.md)。

## 1.0.0 / code3 · 统一计划预览版（2026-10-16已发布）

- 发布：[v1.0.0-rizhiya-preview-20261016](https://github.com/LieerTsuki/Daybud/releases/tag/v1.0.0-rizhiya-preview-20261016)；已验收APK源码 [`4db24de`](https://github.com/LieerTsuki/Daybud/commit/4db24deb56d9562fede555d7d3aa7100f5013cee)，V1已合并main。历史Release不覆盖，当前安装身份仍为`com.example.lifemanager`，数据库schema6。
- 新版统一计划／打卡／订阅／设置四入口，计划详情编辑、同ID日期转换、完成/撤销、日历和全库统计；接入统一提醒及V2备份，严格兼容旧V1恢复。此前A至F的开发记录保留在下方。
- 下载[非调试预览Release APK](https://github.com/LieerTsuki/Daybud/releases/download/v1.0.0-rizhiya-preview-20261016/rizhiya-1.0.0-preview-release.apk)，12,435,895字节，SHA-256 `acd7349f8445500fd6928952c8d602db89c0a92eb295a769f7ee0b410d34db94`；沿用0.1.1预览证书。
- 升级前在旧版导出独立完整备份；同签名覆盖安装，不卸载清数据解决签名冲突，不向schema6设备降级安装旧版。V2导出／旧V1严格转换、独立保护备份、最终确认及原子事务保持；不同URI文件别名与六表MAX/耗尽序列保护边界不变。
- 合并后本次强制重跑1122项JVM/92 suites通过，Debug/androidTest/Release/lint核对通过；70项API35设备与覆盖升级／文件往返／性能来自同一源码4db24de的前一验收，未冒充本次新增设备运行。模拟器冷启动中位496ms／最大631ms；真机、稳定60fps、大库/云提供方、正式签名和商店资格未验收。
- 证据：[F完整验收](docs/v1-delivery-acceptance.md)、[发布与合并记录](docs/v1-publication.md)、[交付说明](docs/v1-release-notes.md)。

## V1开发历史（以下为发布前记录）

以下记录1.0.0发布前各批当时状态；当时公开下载仍为0.1.1。当前公开发布、版本及入口以上方1.0.0发布记录为准。

### 2026-10-16 · F：设备回归与1.0.0候选交付

- 版本提升至1.0.0/code3，安装身份不变，统一计划/打卡/订阅/设置及V2备份继续使用同一生产Room6数据库。
- 补三项真实Activity设备闭环，覆盖新增、同ID日期转换、筛选、完成/撤销、统计/日历、草稿旋转和严格新计划通知；修正通知替换启动Intent引发的生命周期跟踪问题、计划两个控件最小48dp布局及设备测试的旧文案/异步等待。
- 本轮1122项JVM/92 suites强制重跑和70项API35设备测试通过，0 failure/error/skipped；Debug/androidTest/Release构建成功，lint0 error/47既有warning。首轮67项/12失败和后续15项定向通过均保留，不复用历史数字。
- 同签名覆盖升级、真实Downloads与系统选择器备份往返、非调试Release证书/体积/性能及原始采证脚本见[交付验收](docs/v1-delivery-acceptance.md)。升级前保留独立备份，不卸载清数据处理签名冲突，不在schema6设备安装旧版降级。旧V1严格校验后转换，导出只产生V2；六张自增表MAX/耗尽序列恢复保护不变。
- 候选使用本机既有预览证书，无正式签名/商店发布承诺；真机、稳定60fps、大库、云提供方和厂商后台策略仍待专项验收。main和历史Release保持原状，交付入口及SHA以[交付说明](docs/v1-release-notes.md)为准。

### 2026-10-15 · 第十九批 E6：统一生产接线（源码验收通过，未发布）

- 在同一个生产数据库中接入统一计划、保留打卡与订阅，迁移链延伸至 v6；同时接入新版设置、V2 备份及统一提醒。退役旧独立待办/日程页面和写入接口，保留迁移、历史备份解析及旧通知清理需要的兼容类型。
- MainActivity保留九个真实模块VM，计划与订阅通知共用原世代、草稿/维护/备份保护；旧持久Worker安全排空，旧Receiver保留组件身份但不再读退役表。新导出仅V2，旧V1严格验证后转换导入，历史数据库与原始wire/hash证据保留。
- 最终1122项JVM/92 suites强制重跑通过（0 failure/error/skipped），Debug重新打包、androidTest构建检查、lint重新分析和报告生成通过（0 error/47 warning）；独立源码复审无遗留问题。修正Windows测试库长路径、暂停生命周期夹具和误选同名回执等测试问题，不以删除业务断言规避失败。旧用例移植/退役有明确[覆盖映射](docs/e6-test-coverage-mapping.md)，不维持历史1400条数，也不声称所有旧协程交错等价。
- 当前应用仍0.1.1/code2，仅本分支源码为schema6；main、已发布APK与用户数据不变。F的覆盖安装、设备执行、真实文件提供方、Release、性能和1.0.0/code3版本交付尚未完成，历史APK不覆盖。完整过程、警告及升级限制见[本批验收](docs/v1-unified-plans-acceptance.md)。

### 2026-10-15 · E6 前置：统计工作区测试同步修复（验证通过，未发布）

- E6开始前基线出现1项统计页面测试失败；用测试专用延迟调度闸门稳定复现切页后尚在加载的窗口，改为等待新鲜数据就绪再执行原有统计/筛选断言。生产代码、数据库、版本和APK不变。
- 定向4项与全量1400项/120 suites强制重跑通过（0 failure/error/skipped），Debug/androidTest为缓存构建检查，lint0 error/55既有warning。仅测试同步修复，不表示E6生产接线完成；验证过程见[验收记录](docs/v1-unified-plans-acceptance.md)。

### 2026-10-15 · 第十八批 E5：新版备份设置与导航保护（局部验收通过，未发布）

- 在V1准备工作区连接独立V2备份所有者和真实设置控件，旧V1严格校验后转换预览，恢复必须另存验证保护备份并独立最终确认；清空可选择保护备份，保留设置。
- 增加文件选择票据、维护/原世代和切页/偏好写入保护；提交成功、未变更和结果未知分开，未知结果必须显式读取当前完整快照，不自动重试SQL。修正提前取消卡busy、重建重复打开选择器、等待通知交付跨越备份检查三处时序问题，独立复审关闭。
- 新增32项测试，最终1400项JVM/120 suites强制重跑通过（0 failure/error/skipped），Debug重新打包、androidTest编译/构建检查通过，lint0 error/55既有warning；实际命令、失败过程与限制见[本批验收](docs/v1-unified-plans-acceptance.md)。
- 仅开发准备：不更改生产数据库/绑定、实际版本、main或下载APK，不代表手机已启用新版备份；实际文件提供方、生产覆盖升级及F验收仍后续。

### 2026-10-14 · 第十七批 E4：统一导航与新版设置准备（局部验收通过）

- 四入口准备导航显式绑定实际计划、打卡、订阅和设置页面；保留模块所有者/目的地状态，保护草稿与日历选择，不创建空页或业务示例。
- 严格计划点击协议、原世代/到达序号/草稿修订确认，新通知等待保存或放弃，旧通知不读取旧ID；维护中Back/关闭拒绝，错误详情允许安全恢复导航，新请求被拒不会留下无法关闭的旧弹窗。
- 新版领域设置与完整v6 Room事务、独立StateFlow和共享展示控件，仅计划/订阅提醒；严格单行/原始SQL类型/标志校验，提交交付与提醒分离，取消后仅重试效果，未获准不安排后台。保留旧生产设置UI行为。
- 新增51项/5 suites，最终1368项 JVM/116 suites强制重跑通过，Debug重新打包、androidTest重新编译/构建检查，lint0 error/55既有warning；独立源复审全部关闭。完整RED/GREEN、首次全量后弹窗回归及最终证据见[分批验收](docs/v1-unified-plans-acceptance.md)。
- 既有Robolectric SQLite CloseGuard资源警告归属仍未确定。不切生产Room/Hilt/MainActivity/默认备份/提醒，不改0.1.1/code2/schema5或main，不发布/安装APK；新版备份设置、生产统一激活、设备/旋转/进程重建/覆盖升级/Release/性能仍后续，不是V1发布。

### 2026-10-14 · 第十六批 E3：日历与独立全库统计（局部验收通过）

- 准备统一月/周/日日历和独立统计页，复用共享发生、重复例外与全库完成/逾期规则；仅日期民用日期展示与今日真实窗口统计分开处理。
- 准备工作区切换真实已实现页面，日历同身份详情及返回日期/视图保留，编辑草稿保护；前台恢复和可见时每60秒重新查询/计算。
- TDD新增42项/5 suites，最终1317项 JVM/111 suites强制重跑通过（0 failure/error/skipped），Debug重新打包、androidTest编译/构建检查及lint通过（0 error/55既有warning）；独立复审无遗留问题。新旧工作区9项定向复验通过，两次页面同步问题及完整RED/GREEN过程保留在[分批验收](docs/v1-unified-plans-acceptance.md)。
- 保留归属待定位的Robolectric SQLite资源关闭警告；不是小时拖拽时间轴，跨时区日历日期格不等于今日真实窗口统计。读取失败不显示成功零值。
- 未接生产数据库/Hilt/根导航/提醒/备份，无设备执行、进程重建、Release或性能验收；当前0.1.1/code2/schema5、main和既有APK不变，不是V1发布。

### 2026-10-10 · 第一批：领域底座

- 统一 Plan 模型：无日期待办、精确或仅日期截止、时间区间、全天四种模式。
- 完成/撤销、重复系列整体完成、同身份截止转换和移除日期时保留非活动配置的领域规则。
- 全库完成率、按展示时区计算今日完成、按计划时区计算非重复逾期；坏记录不产生成功统计结果。
- 新增 34 项领域测试。提交 `21a4dc2` 的本地验收为 703 项 JVM / 70 suites 全量重跑通过，Debug 构建检查通过，lint 0 error / 55 warning，独立审查意见已关闭。
- 尚未接入数据库、备份、提醒或 UI；不新增空入口、不更换 schema、不修改用户数据，不是 V1 全部完成。本批无设备升级/新页面验收。
- 详情：[V1 分批验收](docs/v1-unified-plans-acceptance.md)、[实施计划](docs/superpowers/plans/2026-10-10-v1-unified-plans.md)。

### 交付规则

- 每次版本更新必须同步本文、README 与对应验收记录；此规则已写入仓库 `AGENTS.md`。
- 数据库统一切换、新版页面与 1.0.0 包将在兼容链路接通并验收后交付。安装升级前先保存完整备份；不得卸载/清库来规避迁移问题。
- 后续分批结果追加至此，只有实际发布时才将对应已实现项目归入发布版本。

### 2026-10-10 · 第二批 B1：旧数据转换底座（局部验收通过）

- 实现共享原始字段转换、双来源 ID 映射与父子/标签/例外重映射；保留 Long、空值、原文本、非活动时间和重复星期原始字符串，不按标题去重。
- 用户已选择兼容保留旧备份中有效固定偏移时区和空白标题；读取/统计兼容，新建/编辑仍严格，不自动修复源数据。
- 第一批与更新文档规则已推送功能分支至 `3aefb01`；main 和已发布 APK 不变。推送前 703 项 JVM 实际重跑通过，Debug/lint 为缓存检查。
- 按 TDD 实现并新增 26 项测试；最终 729 项 JVM / 72 suites 全量重跑通过，Debug 构建检查通过，lint 0 error / 55 warning。独立审查及补强测试的定向复审已关闭。
- 仅转换底座局部验收；未接生产，不包含真实 v5→v6 SQL 迁移、Room 事务或设备覆盖安装，没有修改应用版本、schema、页面或用户数据。完整证据与限制见[分批验收](docs/v1-unified-plans-acceptance.md)。

### 2026-10-11 · 第三批 B2：统一存储与事务底座（局部验收通过）

- 实现统一 Room 实体、DAO、关系快照、领域仓库接口及事务保存/完成/撤销；添加日期保留身份、历史原文和非活动字段，不复活已删除记录，旧草稿不能覆盖最新完成状态。
- 父删除只解绑子项，清理自身标签/例外/来源关联；普通写核对原世代但不推进世代，故障或取消回滚，坏关系/日期读取明确失败。保留已关联历史标签的原始名称、ID 和颜色，仅新增标签规范化。
- 按 TDD 新增 31 项测试；最终 760 项 JVM / 74 suites 强制重跑通过，Debug 重新打包成功，lint 重新分析通过（0 error / 55 warning）。计划及代码审查意见均已复审关闭。
- 仅使用独立合成内存 Room fixture，不是完整 v6 或设备升级验收。生产数据库/Hilt/页面/备份/提醒尚未接线，全局维护准入留后续用例层；原版本、schema、已发布 APK 和 main 不变。SQL 迁移/真实覆盖安装属于 B3 和后续交付，实际记录见[分批验收](docs/v1-unified-plans-acceptance.md)。

### 2026-10-11 · 第四批 B3：完整 v6 隔离迁移装置（局部验收通过）

- 实现共享 SQL 迁移：旧双来源顺序映射、27 字段原值保留、父/标签/例外重映射、提醒设置合并和本机世代推进一次；严格拒绝坏源、不套用外部备份 100k 上限、不要求整库入内存。
- 完整 12 实体 v6 fixture 验证历史 1–5 升级链和新建默认值；SQL / 最终 schema 故障完整回滚，4→5→6 失败恢复原始 v4。审查补强末尾无关表校验、故障点到达证明、全字段/极值断言及 SQLite 类型、自增状态回滚检查。
- 新增 15 项 JVM、10 项 API 35 项目模拟器设备测试，均通过；最终全量 775 项 JVM / 75 suites 强制重跑通过，Debug/androidTest 构建检查与 lint 通过（0 error / 55 warning）。独立计划及代码审查问题均已关闭。
- 仅测试专用合成数据库升级；生产仍为 0.1.1 / code 2 / schema v5，Hilt/备份/提醒/UI 未切换，无空入口，不合并 main 或发布新 APK。缺少原始 v1 schema、大库性能和真机/生产覆盖安装限制详见[分批验收](docs/v1-unified-plans-acceptance.md)。

### 2026-10-11 · 第五批 C1：共享发生与触发点计算（局部验收通过）

- 明确点/日期截止、真实区间、全天闭区间和系列完成标记；NONE 不入日历，完成系列仅显示一次，不捏造历史执行记录。
- 共享原锚点重复展开、半开窗口冲突与未来提醒 trigger；覆盖跨日/时区/DST、月末/闰年、例外及撤销，不追补已错过提醒，不使用固定两年 horizon。
- 严格限制计算预算为 1–10,000；取消/窗口外预选也计数，冲突操作共享预算，错误与超限不伪装成成功空结果。代码审查发现的上限绕过已用真实 RED/GREEN 修复。
- 新增 69 项 JVM 测试（发生 36、冲突 11、提醒 22）；最终 844 项 / 78 suites 强制重跑通过，Debug 重新打包成功，lint 0 error / 55 warning，独立计划和代码审查意见均已关闭。
- 仅纯领域底座，不切换生产 v5/Hilt/旧提醒/UI/版本或备份，不发布 APK；本批无设备或 Android 闹钟验收。完整投递资格、维护、身份/排程/Receiver/校准留 C2，窗口冲突不等于无限未来无冲突。详见[分批验收](docs/v1-unified-plans-acceptance.md)。

### 2026-10-11 · 第六批 C2a：维护安全用例与提醒身份底座（局部验收通过）

- 保存、完成/撤销、删除和例外共用原世代维护准入与模块锁；维护等待已准入事务、回执交接及提醒结束，旧 token / 维护忙明确拒绝，不排队重放。
- 真实 Room 事务 body 可取消，提交后的 ID 返回和短回执交接受保护；提醒普通失败与“未保存”分离，retry 只同步当前资格、不重复写入。审查发现实际 Job 取消会丢失异常回执，已用四个真实取消 RED/GREEN 场景修复到外层维护边界。
- 提醒值身份包含完整 Long ID/世代/发生日期/毫秒 trigger，严格 canonical URI 拒绝旧 namespace、坏值、非 canonical 别名和亚毫秒截断；hash 碰撞不合并完整身份，解析不代表投递授权。
- 新增 43 项 JVM 测试；最终 887 项 / 81 suites 强制重跑通过，Debug 重新打包成功，lint 0 error / 55 warning，计划及代码审查意见全部关闭。
- Android 排程/Receiver/通知清理/投递资格与校准待 C2b/C2c；实际 UI 回执消费与生产统一接线仍归 E。本批无设备/UI/Release/性能验收，不改变生产 v5/Hilt/版本、旧提醒、备份、main 或已发布 APK。完整证据见[分批验收](docs/v1-unified-plans-acceptance.md)。

### 2026-10-12 · 第七批 C2b：隔离 Android 排程与投递（局部验收通过）

- 实现 Room 提醒技术库存、canonical URI 与四项 Long 元数据交叉检查、当前 Room 资格校验、隔离 Android 排程/通知及异步 Receiver；重复/旧/篡改/提前/过期广播不消费。
- 完成/删除/改期/开关/例外按当前事实撤旧重排，精确权限拒绝使用非精确兜底；读错、通知/标记/推进故障与实际取消保留明确结果及可清理身份，不重复写业务数据。
- 审查发现的过去 trigger 安装与可观察通知阻止已按实质 RED/GREEN 修复；post 后撤本次完整 tag 保留另一计划卡片的回归有 mutation RED 证明。Receiver 测试只补模拟安装的私有签名权限，保留非导出和通知拒绝检查。
- 新增 56 项 JVM（协议/资格 8、真实 Room/系统服务集成 48）；最终 943 项 / 83 suites 强制重跑无 failure / error / skipped，Debug 缓存构建检查成功，lint 测试源重新分析通过（0 error / 55 既有 warning）。独立计划/代码审查意见关闭。
- 本批不注册生产 Receiver/Hilt 或切换数据库、页面、备份、版本、main 和 APK；新增技术表的完整升级链及旧身份清理/统一校准仍需 C2c，统一生产接线归 E。未做设备/UI/Release/性能验收，不借用 B3 历史结果。通知提交不等于用户收到，Room 与系统通知非原子、崩溃窗口可能再次提示；完整证据见[分批验收](docs/v1-unified-plans-acceptance.md)。

### 2026-10-12 · 第八批 C2c1：提醒技术表完整迁移（局部验收通过）

- 将 C2b 提醒技术表纳入唯一 v6 迁移 SQL、完整 JVM/Android Room 装置和 KAPT 导出目标 schema；历史 1–5 链/新安装以空库存起步，不伪造已投递记录。生产 v5/历史 2–5 schema 不变。
- 真实 Room 库存的 Long 极值、精确 CAS、文件重开和业务删除后保留清理身份通过；建表故障及世代推进/旧表删除后的库存 schema 校验故障回滚完整 v4/v5，保留原行/类型/关系/自增/版本。
- 新增 5 项 JVM、4 项设备用例；最终 948 项 / 83 suites JVM 强制重跑与专用 API35 AVD 指定迁移类 14 项测试全部通过，Debug/androidTest 重新打包、lint 0 error / 55 既有 warning。独立计划/代码复审意见关闭。
- 本子批不激活生产 v6、不改变旧提醒/UI/备份、版本、main 或已发布 APK；旧身份清理及统一校准仍待 C2c2。无真机/生产用户库升级/UI/Release/性能验收，v1 缺少原始 schema 限制保留。完整结果见[分批验收](docs/v1-unified-plans-acceptance.md)和[schema 说明](app/schemas/README.md)。

### 2026-10-13 · 第九批 C2c2：统一校准与旧身份清理（局部验收通过）

- 实现严格目标库设置/双来源读取、旧闹钟完整URI/无data及技术缓存清理，普通/重置统一校准和捕获完整token的维护清理；读错/普通故障/取消明确区分，不导入或删除用户业务数据。
- 五列技术DDL不变，兼容旧0/1并细化2为安装请求返回后等待到达；全token/预期状态CAS、失败重装/实际到达修复、已决定单次及有限重复边界防回拨，保留设备清理线索而非依靠已划掉的通知。不是全历史投递账本或OS交付保证。
- 新版订阅和计划清理共享严格归属判断，避免组合旧频道sweep及cancelAll旁路误删陌生/坏元数据通知；订阅业务算法及生产默认构造/提醒路径不变。
- 新Worker缺绑定安全retry、取消传播；严格reason-only输入、独立即时APPEND_OR_REPLACE和一天周期KEEP，实际验证运行期间排队并执行新鲜Room校准。Plan广播opt-in取消/8秒超时请求未来修复，旧Runner默认行为不变。
- 新增53项测试；2026-10-13最终1001项 JVM /87 suites强制重跑通过、Debug/androidTest重新打包、lint三类源重新分析通过（0 error /55既有warning），独立复审3项Important及所有权旁路均关闭。
- 不激活生产v6/Hilt/Manifest/Boot/旧Worker/页面/备份，不改0.1.1/code2/main或发布APK。本批无设备执行/真机/UI/Release/性能验收；下一批D为备份维护适配，E整体生产激活，F版本交付。数据兼容、测试证据及限制见[分批验收](docs/v1-unified-plans-acceptance.md)。

### 2026-10-13 · 第十批 D1：v2备份格式底座（局部验收通过）

- 实现独立format2/schema6 raw文档、十业务表/计划27列/六字段设置白名单、有效时间和完整关系校验；保留历史标题/偏移、原始星期字符串、非活动字段及完成组合，不归一化数据。
- canonical UTF8与原payload SHA256、新旧版本互拒、Long精度、重复键/未知字段/非法UTF8/版本/hash/关系错误及64MiB/100k上限通过；来源行计入总数，100k父链使用迭代检查，技术库存/世代不在备份内。
- 共享通用校验与JSON语法，原v1codec/schema/默认20字段预算保持；仅显式v2使用27列预算。原v1黄金值/全量旧回归通过。
- TDD新增29项测试，复审补独立原文预期和明确[]/null边界；2026-10-13最终1030项 JVM /89 suites强制重跑通过，Debug/androidTest构建检查、lint0 error/55既有warning，计划和代码复审问题关闭。
- 不改变默认生产v1备份/Hilt/UI/schema/0.1.1/code2/main/已发布APK；无用户文件或数据库操作、实际文件导入/Room恢复/设备执行/Release/性能验收。下一批D2旧v1转换和版本分派，后续目标库/维护及E整体激活仍待完成。见[v2格式说明](docs/backup-format-v2.md)与[分批验收](docs/v1-unified-plans-acceptance.md)。

### 2026-10-13 · 第十一批 D2：旧备份转换与版本分派（局部验收通过）

- 隔离VersionedBackupCodec仅导出format2/schema6，严格接受v1/schema5或v2/schema6；受限版本识别后对应codec完整再校验，保持v1原20成员预算，失败无fallback。
- 旧原payload SHA256/字段/类型/关系先通过，再复用迁移转换器按TODO/SCHEDULE旧signed ID分别升序映射；保留同号不同来源、父/标签/例外、原文本/Long/重复及非活动字段、历史完成组合、固定偏移和空标题、六张未变表/设置与源元数据。
- 转换器直接调用也校验目标v2；来源映射增行计入100k上限，完整canonical信封计入64MiB，超限拒绝不截断。返回来源版本、真实逐表数量、仅旧TODO存在时的注入时区说明；元信息不进入导出，不导入本机世代/技术库存。
- 新增31项测试（转换16、分派15），最终1061项 JVM /91 suites强制重跑全部通过，Debug/设备测试包构建检查通过，lint0 error/55既有warning；计划2 Minor及代码复审全部关闭。TDD过程、覆盖补强和缓存范围见[验收记录](docs/v1-unified-plans-acceptance.md)。
- 当前仍0.1.1/code2/schema5，生产v1/Hilt/UI/文件/Room路径、main和已发布APK不变；无真实文件/保护备份/Room恢复/设备/UI/Release/性能验收，受限内存额外解析不是流式或低内存保证。D3目标库/维护适配及E/F仍待完成，非V1正式交付。见[v2格式与兼容](docs/backup-format-v2.md)。

### 2026-10-13 · 第十二批 D3：目标库快照与原子恢复（局部验收通过）

- 隔离完整v6 Room目标库读取十业务表/设置的真实原值；行数及UTF8文本预检、严格SQLite类型、payload验证与canonical字节限制，事务一致快照。不制造导出元数据，完整文件信封仍由codec限额检查。
- 恢复先验证并深拷贝自有源，静态依赖顺序写入、第二遍恢复前向父关系；原始标题/偏移/非活动字段/历史完成组合/关系及Long精度保留。清空保留设置，技术库存不导入或删除。
- 按用户方案1在删除前拒绝六张自增表MAX主键和已有序列耗尽/损坏，不重编号或重置高水位；其余Long极值/codec契约不变，MAX库仍可只读救援导出。世代仅推进一次，提交前复核原值/设置/世代/序列/库存指纹，SQL故障、触发器悄改或真实取消全部回滚。
- TDD新增35项Room测试；全量复验暴露旧日程测试真实线程清理竞态，确定性RED/GREEN新增1项回归，仅修复测试作用域join/Main重置顺序，不改旧业务行为。1097项 JVM /93 suites强制重跑、Debug/androidTest构建检查与lint通过（0 error/55既有warning），独立复审无遗留问题。仍有归属待定位的Robolectric SQLite资源警告，实际重复结果及失败历史保留在[分批验收](docs/v1-unified-plans-acceptance.md)。
- 生产v5/Hilt/UI/文件工作流/0.1.1/code2/main与已发布APK不变；仅合成测试库验收，未操作个人数据/文件，无设备/UI/Release/大库性能验收。D4文件/保护备份/维护效果、E整体启用及F交付未完成，不是V1正式发布。见[v2格式说明](docs/backup-format-v2.md)。

### 2026-10-13 · 第十三批 D4：文件与维护流程（局部验收通过）

- 新增隔离v2文件用例：原世代许可内快照后释放准入再写文件；关闭后有界重读、完整文档及真实v2来源一致才成功。v1/v2私有暂存预览保留实际计数/旧TODO时区来源，全部可变集合在挂起前拥有，不覆盖来源或删用户输出。
- 同一冻结会话下的保护备份、独立最终确认、原子恢复/清空和精确提醒清理接通；清空可显式不备份但仍确认/保留设置。短SQL身份捕获结束后才枚举系统卡片，保留双来源signed旧ID、订阅ID、闹钟B与卡片A，枚举失败不当空库存，旧身份不误撤同ID新世代。
- SQL体受原writer取消guard控制，仅Room完成/回执交接短暂NonCancellable；提交前回滚和已提交返回取消严格区分。丢返回仅读同库已完成事务世代，原值/精确防溢出原+1/其他或不可读三分支；不确定明确上报，不自动重复数据写入。会话所有出口请求新鲜提醒校准，正常出口释放冻结后8秒限时校准，失败为pending而非数据回滚。
- 新增42项测试（文件12、捕获6、维护24），77项D4+D3组合及全量1139项 JVM /96 suites强制重跑通过，Debug/androidTest构建检查与lint0 error/55既有warning；独立审查无遗留问题。取消跨层误报由真实持久化/事务状态诊断与RED/GREEN修复，失败历史/重复验证/缓存范围见[验收记录](docs/v1-unified-plans-acceptance.md)，不掩盖SQLite资源关闭警告。
- 仅合成私有文件、完整Room和Robolectric系统集成，无用户库/文件操作；生产Hilt/旧工作流/schema5/版本/main与发布APK不变。未执行本轮设备/SAF/云提供方/UI/Release/真机/大库性能验收；提供方URI别名/协作取消/跨系统非原子等限制保留。E统一页面与生产接线、F正式版本和覆盖升级仍待完成，不等于V1已发布。见[v2格式与流程](docs/backup-format-v2.md)、[文件安全](docs/backup-file-safety.md)。

### 2026-10-13 · 第十四批 E1：统一列表准备（局部验收通过）

- 实现统一列表、全部/待办/日程分类、默认未完成/已完成/全部状态、标题/备注搜索、标签身份和优先级筛选、今天/明天/本周/全部日期、创建/日期/优先级稳定排序。无日期待办日期筛选不适用且日期排序最后；重复发生/取消例外沿用共享规则，结束系列不虚构下一次。
- PlanViewModel 使用真实仓库 Flow 和 StateFlow，在维护许可内重新读取并发布原世代结果；完成/撤销保留筛选和关系，提交回执先于提醒，失败/取消只重试提醒。修复观察失败重试、提交后核对失败误称未保存、时区发布以及旧 Compose 回调借用新世代的问题。
- 复用原生卡通手账主题，滚动筛选、真实空态/读取失败/维护提示、可访问勾选操作、浅深色与长文本；没有新增/编辑/日历/统计假按钮，不伪造全库统计。
- 新增52项测试（查询20、VM18、Compose9、真实Room5）；最终1191项 JVM /100 suites强制重跑、Debug/androidTest构建检查、lint通过（0 error/55既有warning）。独立审查1 Important/2 Minor已逐项验证、修复并复审关闭。失败历史、缓存范围和归属待定位的SQLite资源警告见[分批验收](docs/v1-unified-plans-acceptance.md)。
- 本批仍未接生产Hilt/导航/v6，实际版本0.1.1/code2/schema5、main和已发布APK不变；未操作个人数据，也未执行本轮设备/Release/覆盖升级/进程重建/大库性能验收。下一批E2详情/编辑与日期转换，之后日历/统计和完整E激活，F正式版本交付；不是V1发布。

### 2026-10-14 · 第十五批 E2：详情与编辑准备（局部验收通过）

- 新建、详情、编辑、完成/撤销及确认删除接入统一准备工作区；四时间模式、仅日期/时刻截止、标签/优先级/地点/参与人/颜色/重复/单项提醒配置已实现。模式变更确认展示保留配置；同身份待办↔日程转换不重置完成/创建/父关系/排序，保留非活动时间和重复参数，截止日期与时刻仍按已批准的互斥契约保存所选表示。
- 保存前在维护准入与共享计划锁内核对当前内容/最新完成、有限窗口冲突及取消例外，旧证明与旧确认回调失效；删除也重新比较已确认记录快照，不删除锁等待期间改变的内容。维护取消保留草稿、世代替换失效、历史固定偏移/空标题可读而新编辑严格校验；读取失败不伪装成功。
- 保存回执先消费新建草稿，提醒故障/取消仅按明确ID重试效果；跨页面和多次新建保留待处理回执，不重复插入。返回/切换保护未保存输入，完成/分类转换保留列表筛选；复用圆润原生手账主题，小屏/大字体/深色与长弹窗正文滚动。
- 新增84项/6 suites（草稿26、保存核查11、编辑VM25、编辑/详情Compose11、工作区Compose5、完整Room6）；最终1275项 JVM /106 suites强制重跑、Debug/androidTest构建检查和lint通过（0 error/55既有warning）。独立核心/整合/修复复审反馈全部关闭；完整失败历史、缓存范围和归属待定位的SQLite资源警告见[验收记录](docs/v1-unified-plans-acceptance.md)，不将编译描述成设备执行。
- 生产Hilt/根导航/schema5、0.1.1/code2、main和已发布APK不变，本批不是手机可安装的V1发布。后续日历/全库统计、最终E生产统一切换与F覆盖升级/版本/设备/Release/性能交付仍未完成；无个人数据操作，不执行destructive migration。

## 0.1.1 预览版 · 2026-10-09

- 应用更名为「日子芽」，提供圆润卡通手账/新芽的原生矢量自适应、圆形及单色图标。
- 预览版包含 Phase 1–5 已实现功能和第一批卡通手账主题/导航/待办 UI；其他页面整页视觉改版尚未完成。
- applicationId、Debug 签名与数据库 schema v5 不变。此包为测试预览版，不是应用商店正式发布。
- 已发布标识：`v0.1.1-rizhiya-preview-20261009`，源码 `777e1e9`。后续 main 整合不等于 APK 被重新发布。
- 真机、稳定 60fps 与正式签名等限制仍保留。详情：[名称与图标验收](docs/branding-acceptance.md)、[UI 验收](docs/ui-redesign-acceptance.md)、[预览版](https://github.com/lieer-12/app/releases/tag/v0.1.1-rizhiya-preview-20261009)。
