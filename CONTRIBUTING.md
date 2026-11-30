# 贡献指南

欢迎提交 Issue 和 Pull Request。项目面向长辈使用，优先考虑**简单、可靠、离线**。

## 开发环境

- JDK 17
- Android SDK 35 / Build Tools 35.0.0
- Gradle 8.9（Wrapper 已包含）

```bash
./gradlew :app:assembleDebug
./gradlew :app:testDebugUnitTest
./gradlew :app:connectedDebugAndroidTest   # 需要模拟器或真机
```

> Windows 中文用户名下，如果单元测试 worker 启动失败，可以设置一个 ASCII 路径的
> `GRADLE_USER_HOME`（例如目录联接）后再运行。

## 硬性规则

1. **不申请 `INTERNET` 权限**，不引入网络库、统计 SDK、广告 SDK、崩溃上报 SDK。
2. 所有金额以 `Long` 存“分”，禁止用浮点数存金额。
3. 事件日期用 `epochDay`，记录时刻用 `epochMillis`，展示时再转本地时区。
4. 删除一律软删除（`deleted_at`），回收站恢复依赖这一点。
5. 新增数据库字段必须提供 Room Migration 和迁移测试，禁止 `fallbackToDestructiveMigration`。
6. 用户可见文案用中文，面向长辈：少术语、句子短、按钮大。
7. 本地落盘数据必须加密：数据库走 SQLCipher；自动快照通过 `BackupStorage` 写入，不得直接写明文 JSON；禁止把密钥、口令或账本内容打进日志。用户主动导出的 JSON / CSV 允许明文，但界面要提示妥善保管。

## 代码风格

- Kotlin 官方风格，`kotlin.code.style=official`。
- UI 采用 Compose + 单向数据流：Screen → ViewModel（StateFlow）→ Repository → Room。
- 业务逻辑放 `core/`、`reminder/`、`security/`，不要写进 Composable。
- 新增金额展示时同时考虑读屏：可用 `Modifier.moneySemantics(cents)`。
- 新增依赖前确认许可证与体积，并在 PR 中说明。

## 提交前检查

```bash
./gradlew :app:assembleDebug :app:testDebugUnitTest :app:lintDebug
python3 scripts/check_no_internet.py \
  app/build/intermediates/merged_manifest/debug/processDebugMainManifest/AndroidManifest.xml
./gradlew :app:connectedDebugAndroidTest
```

## Pull Request

- 描述改了什么、为什么改、如何验证。
- UI 改动请附截图（标准字号 + 特大字号各一张更佳）。
- 涉及数据层或备份格式的改动，请说明兼容性。
- 不要提交 `local.properties`、签名文件、`.env`、备份文件。

## 许可证

贡献的代码默认按 [Apache-2.0](LICENSE) 授权。
