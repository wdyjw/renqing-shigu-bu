# 人情世故簿 (Renqing Shigu Bu)

[![CI](https://github.com/wdyjw/renqing-shigu-bu/actions/workflows/ci.yml/badge.svg)](https://github.com/wdyjw/renqing-shigu-bu/actions/workflows/ci.yml)

一款**纯本地、离线优先**的 Android 人情往来账本：记录酒席上的「收礼」与「送礼」，按「人 × 事件」双维度管理，随时查到"这家上次送了多少"。

仓库：<https://github.com/wdyjw/renqing-shigu-bu>

> **当前状态：v1.0.0 发布准备**。功能闭环，本地数据库与自动快照已加密，CI、无 `INTERNET` 断言、Apache-2.0 许可证与 release 签名配置已就绪；正式发布由维护者执行。

## 开发进度

- [x] M1 工程骨架
- [x] M2 Room 数据层（9 张表 + 集成测试）
- [x] M3 事件 / 人员界面与示例数据
- [x] M4 快速录入（姓名联想、金额键盘、保存并继续、撤销、重复提醒）
- [x] M5 首页真实数据 / 拼音搜索 / 年度统计 / 应用内近 7 天事项
- [x] M6 事件提醒（多提醒点、系统通知、通知跳转、权限引导、应用内兜底）
- [x] M7 JSON 备份 / 恢复（覆盖 / 合并）/ 导入前快照 / 每日自动快照 / CSV 导出
- [x] M8 三档字号 / 应用锁（指纹 / PIN）/ 回收站（30 天恢复）
- [x] M9 无障碍语义 / CI 无 `INTERNET` 断言 / LICENSE / release 签名配置
- [x] M10 本地存储加密（SQLCipher + Keystore）/ v1.0.0 release 签名包

## 界面截图

| 首页 | 事件 |
| --- | --- |
| <img src="docs/screenshots/m1-home.png" width="280" /> | <img src="docs/screenshots/m3-events.png" width="280" /> |

| 人员详情（还礼参考） | 事件详情 |
| --- | --- |
| <img src="docs/screenshots/m3-person-detail.png" width="280" /> | <img src="docs/screenshots/m3-event-detail.png" width="280" /> |

| 快速录入 | 重复提醒 |
| --- | --- |
| <img src="docs/screenshots/m4-entry.png" width="280" /> | <img src="docs/screenshots/m4-duplicate.png" width="280" /> |

| 保存后的撤销条 | 首页（真实数据） |
| --- | --- |
| <img src="docs/screenshots/m4-undo.png" width="280" /> | <img src="docs/screenshots/m5-home.png" width="280" /> |

| 拼音搜索（zw → 张伟） | 统计 |
| --- | --- |
| <img src="docs/screenshots/m5-search.png" width="280" /> | <img src="docs/screenshots/m5-stats.png" width="280" /> |

| 统计表格 | 收 / 送先选事件 |
| --- | --- |
| <img src="docs/screenshots/m5-stats-table.png" width="280" /> | <img src="docs/screenshots/m5-event-picker.png" width="280" /> |

| 事件提醒 | 提醒设置 |
| --- | --- |
| <img src="docs/screenshots/m6-reminder-detail.png" width="280" /> | <img src="docs/screenshots/m6-reminder-sheet.png" width="280" /> |

| 提醒权限 | 到点通知 |
| --- | --- |
| <img src="docs/screenshots/m6-permissions.png" width="280" /> | <img src="docs/screenshots/m6-notification.png" width="280" /> |

| 备份与恢复 | 导入预览 |
| --- | --- |
| <img src="docs/screenshots/m7-backup.png" width="280" /> | <img src="docs/screenshots/m7-import-preview.png" width="280" /> |

| 字号与应用锁 | 特大字号 |
| --- | --- |
| <img src="docs/screenshots/m8-settings.png" width="280" /> | <img src="docs/screenshots/m8-large-font.png" width="280" /> |

| 应用锁 | 回收站 |
| --- | --- |
| <img src="docs/screenshots/m8-lock.png" width="280" /> | <img src="docs/screenshots/m8-trash.png" width="280" /> |

> 更多截图见 `docs/screenshots/`。

## 技术栈

Kotlin + Jetpack Compose · Android 8.0+ · Room + SQLCipher · kotlinx.serialization · WorkManager · 纯本地 · **不申请 `INTERNET` 权限**

本应用无法联网。Manifest 中与系统能力相关的权限：

- `POST_NOTIFICATIONS`：事件提醒通知
- `SCHEDULE_EXACT_ALARM`：精确闹钟（可降级为不精确）
- `RECEIVE_BOOT_COMPLETED`：开机后重排提醒与快照任务
- `USE_BIOMETRIC`（旧系统另合并 `USE_FINGERPRINT`）：应用锁的指纹 / 面容验证
- WorkManager 合并的 `ACCESS_NETWORK_STATE`（只读取网络状态用于任务约束，不能联网）、`WAKE_LOCK`、`FOREGROUND_SERVICE`

所有权限都能在系统设置中关闭；通知被拦截时，应用内「近 7 天事项」仍可用。

## 功能

- 📒 **双维度账本**：事件（酒席）下批量录入，人员维度自动汇总
- ⚡ **酒席快速录入**：常用金额、连续录入、5 秒撤销、重复提醒
- 🔍 **还礼参考**：最近一次往来置顶高亮，历史往来按时间倒序、每页 5 条可翻页
- 🔤 **拼音搜索**：姓名、别名、全拼与首字母（如 `zhangwei`、`zw`），并带出该人的往来记录
- 📊 **统计汇总**：年度收 / 送 / 净额、12 个月趋势、按类型分布，附表格视图
- 🔔 **事件提醒**：可设多个提醒点（当天 / 提前 N 天 + 自定义时刻）；精确闹钟可用时准点提醒，不可用时自动降级；点通知直达事件；首页「近 7 天事项」始终兜底
- 🔒 **隐私优先**：数据只存本机，不申请 `INTERNET` 权限；Room 数据库由 SQLCipher 整库加密，每日自动快照同样加密；随机主密钥由 Android Keystore 保护，只保存在本机，不随代码或备份分发
- 📤 **完整备份**：JSON 全量备份；导入预览、校验和、覆盖 / 合并、导入前自动快照；每日私有快照保留 7 份；CSV 导出带 UTF-8 BOM。用户主动导出的 JSON / CSV 为明文，便于跨设备恢复与 Excel 查看，请自行保管
- 👵 **适老化**：标准 / 大 / 特大三档字号（叠加系统字号，上限 1.6 倍），48dp 以上触控区域，少层级
- 🔐 **应用锁**：支持指纹 / 面容，忘记或设备不支持时可设 6 位 PIN；冷启动或离开超过 5 分钟自动上锁
- 🗑️ **回收站**：删除的事件与往来记录保留 30 天，可恢复；超期自动清理

## 开发与构建

### 环境

- JDK 17
- Android SDK 35 / Build Tools 35.0.0
- Gradle 8.9（Wrapper 已包含）

### 构建

```bash
./gradlew :app:assembleDebug
```

APK 输出：`app/build/outputs/apk/debug/app-debug.apk`

发布版（签名 APK）将附在 GitHub Releases；仓库本身不提交二进制包。

### 安装到手机

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

### 测试

```bash
# 纯 JVM 单元测试
./gradlew :app:testDebugUnitTest

# Room / 备份 / 应用锁集成测试（需要已启动的模拟器 / 真机）
./gradlew :app:connectedDebugAndroidTest

# 隐私断言：合并后的 Manifest 不得包含 INTERNET
python3 scripts/check_no_internet.py \
  app/build/intermediates/merged_manifest/debug/processDebugMainManifest/AndroidManifest.xml
```

> `connectedDebugAndroidTest` 会重装并清空应用数据；测完可在设置页重新「加载示例数据」。
>
> 国内网络已在 `settings.gradle.kts` 配置阿里云 Maven 镜像，Wrapper 使用腾讯 Gradle 镜像；如需官方源可自行替换。

### Release 签名

签名文件不入库，通过环境变量注入：

```bash
export RELEASE_STORE_FILE=/absolute/path/renqing-release.jks
export RELEASE_STORE_PASSWORD='...'
export RELEASE_KEY_ALIAS='...'
export RELEASE_KEY_PASSWORD='...'
./gradlew :app:assembleRelease
```

未配置环境变量时仍可 `assembleRelease`，产出未签名包，CI 用它验证可构建性。

CI 配置见 [.github/workflows/ci.yml](.github/workflows/ci.yml)：构建、单测、Lint、无 `INTERNET` 断言、release 构建与模拟器集成测试。发布步骤见 [docs/04-release-checklist.md](docs/04-release-checklist.md)。

## 文档

- [01 · 需求分析 v0.4](docs/01-requirements-analysis.md)
- [02 · 信息架构与页面流程 v0.1](docs/02-information-architecture.md)
- [03 · 系统设计 v0.1](docs/03-system-design.md)
- [04 · 发布检查清单](docs/04-release-checklist.md)
- [更新日志](CHANGELOG.md) · [贡献指南](CONTRIBUTING.md) · [安全说明](SECURITY.md)

## 交互原型

- [打开原型](prototype/index.html) —— 手机尺寸、可点击；覆盖 10 个页面，收礼/送礼会先选择已有事件或新建事件
- [原型说明](prototype/README.md) —— 深链、已实现交互、演示数据说明

> 原型为纯静态 HTML，无构建依赖；演示数据刷新即重置。支持 `#person=p1`、`#entry=e2` 等深链。

## 路线图

| 版本 | 内容 |
| --- | --- |
| v1.0 | 事件、人员、快速录入、还礼参考、年度统计、提醒、备份、适老化、应用锁、回收站、本地数据库与快照加密 |
| v1.1 | 搜索增强、导出增强、关系/类型管理 |
| v2 | iOS（评估，需重写 UI 层）、云备份（评估）、语音输入（评估）、OCR |

## 许可证

[Apache-2.0](LICENSE)。版权与归属见 [NOTICE](NOTICE)；第三方组件许可见 [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md)。
