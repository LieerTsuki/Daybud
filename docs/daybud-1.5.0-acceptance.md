# 日子芽 1.5.0 / code20 发布验收

状态：候选包已完成正式签名与 API 35 覆盖升级验证，待 GitHub Release 发布回下载核对。

## 构建与测试

| 检查 | 结果 |
| --- | --- |
| JVM | 1,333 项通过，failure/error/skipped 均为 0 |
| 项目结构 | 24 项通过 |
| API 35 设备 | 84 项设备测试与 6 项备份设备测试通过 |
| 签名工具 | 17 项通过 |
| Debug/Release lint | 构建成功，Debug 和 Release lint 任务通过 |
| Release APK | 1.5.0/code20，非 debuggable，16 KiB 对齐 |
| 签名矩阵 | SDK 26/27/28/32/33/35 验证通过，旧证书到新证书轮换链保持 |

## 覆盖升级

在 API 35 x86_64 隔离模拟器中先安装正式 1.4.3/code19 APK，写入包含计划、标签、习惯、森林、订阅、付款、提醒、日记和设置的非空合成数据，再使用 adb install -r 安装 1.5.0/code20。没有卸载、清数据或绕过签名校验。

升级前后核对结果如下。

- 包名保持 com.example.lifemanager。
- 应用 UID 保持 10150。
- Room user_version 保持 8。
- 数据库 schema SHA-256 保持 6ed41d81a09e390d540f985bf0f363d045fcf3c83eddf18a39f807cc1c7c6433。
- 25 张表的行数与内容摘要保持一致。
- 新包实际 SHA-256 为 a600ae02fb70294197a6755efb3f9799c37c3fabc75a0a6bb03ba83c5572d227。

详细机器证据见 [验收 JSON](evidence/daybud-1.5.0-validation.json) 和公开签名回执 [公开 SIGNING.json](https://github.com/LieerTsuki/Daybud/releases/download/v1.5.0/SIGNING.json)。

## 数据兼容与限制

Room 8 和 V4 备份格式未改变。正式升级仍建议先导出完整备份，并使用同签名 APK 覆盖安装。日记 PDF 未加密，桌面组件为只读，显示偏好只保存在设备上。

本机没有 API 26/28 系统镜像，因此没有把这两个平台的真实覆盖升级写成已通过。真机通知、不同桌面宿主和应用商店审核仍需另行验证。