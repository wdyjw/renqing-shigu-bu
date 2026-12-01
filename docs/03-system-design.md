# 人情世故簿 · 系统设计 v0.1

| 项目 | 内容 |
| --- | --- |
| 文档版本 | v0.1（草案） |
| 日期 | 2026-11-25 |
| 阶段 | 设计（未进入原型 / 开发） |
| 上游 | [需求分析 v0.2](01-requirements-analysis.md) · [信息架构 v0.1](02-information-architecture.md) |
| 技术栈 | Kotlin + Jetpack Compose |
| 状态 | 待确认 |

---

## 1. 技术选型

| 领域 | 选型 | 理由 |
| --- | --- | --- |
| 语言 | Kotlin 2.x | 官方首选；协程、空安全；开源社区熟悉 |
| UI | Jetpack Compose + Material 3 | 声明式、易做动态字号与主题；减少 XML 负担 |
| 架构 | MVVM + Repository + 单向数据流 | 结构清晰、可测试、便于二次开发 |
| 本地数据库 | Room + SQLCipher（SQLite，WAL） | 编译期校验 SQL、迁移工具完善、Flow 支持；整库加密 |
| 异步 | Coroutines + Flow | 与 Room / Compose 天然契合 |
| 导航 | Navigation Compose | 单 Activity；支持 deep link（通知跳转） |
| 偏好设置 | DataStore（Preferences） | 替代 SharedPreferences，异步安全 |
| 序列化 | kotlinx.serialization（JSON） | 备份格式；编译期生成，无反射 |
| 拼音检索 | TinyPinyin | 轻量、Apache-2.0；生成全拼与首字母 |
| 提醒 | AlarmManager + NotificationCompat | 精确调度；不依赖云推送 |
| 周期任务 | WorkManager | 每日快照、备份提醒；可容忍延迟 |
| 依赖注入 | 手动 `AppContainer` | 单模块小应用，避免 Hilt/KSP 构建复杂度；后续可平滑替换 |
| 生物识别 | androidx.biometric | 系统标准 API，含设备凭据降级 |
| 测试 | JUnit4 + Truth + Turbine + Robolectric + Compose UI Test | 覆盖单测、DAO、UI |
| 构建 | Gradle KTS + Version Catalog | 版本集中管理，开源友好 |
| 最低版本 | minSdk 26（Android 8.0） | 覆盖长辈旧机；Room/Compose 均支持 |
| 目标版本 | compileSdk / targetSdk 35 | 满足新系统行为要求 |

**明确不用**：Hilt、Retrofit/OkHttp、任何网络库、云推送、广告/统计 SDK、图片加载库。

---

## 2. 总体架构

```mermaid
flowchart TB
  subgraph UI["UI 层（Compose）"]
    S["Screen"] --> VM["ViewModel（StateFlow<UiState>）"]
  end
  VM --> UC["UseCase / Repository"]
  UC --> DB["Room DAO"]
  UC --> DS["DataStore"]
  UC --> FS["文件（备份 / 快照 / 导出）"]
  UC --> AL["AlarmManager / WorkManager"]
  DB --> SQL[("SQLite")]
```

- **单向数据流**：UI 事件 → ViewModel → Repository → 数据库；数据库变更通过 Flow 回流到 UI。
- **无网络层**：v1 的 Manifest 不声明 `INTERNET` 权限，从系统层面保证数据不出设备。
- **单一数据源**：所有页面读同一个 Room 数据库，避免状态分裂。
- **即时落库**：快速录入每条即时写入，不攒批提交。

---

## 3. 工程结构

单 `app` 模块 + 清晰分包（后续可平滑拆分为多模块）：

```
app/src/main/java/<applicationId>/
├── RenqingApplication.kt
├── MainActivity.kt
├── di/
│   └── AppContainer.kt
├── navigation/
│   ├── AppNavHost.kt
│   └── Routes.kt
├── ui/
│   ├── theme/            # Color / Type / Theme / Dimens
│   └── components/       # 通用组件：金额文本、空状态、确认弹窗…
├── feature/
│   ├── home/
│   ├── events/           # list / detail / edit
│   ├── entry/            # 快速录入
│   ├── people/           # list / detail / edit
│   ├── stats/
│   └── settings/         # main / tags / types / backup / trash / about
└── core/
    ├── model/            # 领域模型（与 Room Entity 分离）
    ├── database/
    │   ├── AppDatabase.kt
    │   ├── entity/
    │   ├── dao/
    │   └── converter/
    ├── data/             # Repository 实现
    ├── backup/           # JSON 导入导出、校验、合并
    ├── reminder/         # 调度、Receiver、通知
    ├── search/           # 拼音与 search_key
    └── common/           # 金额格式化、日期、结果类型
```

> `applicationId` 建议 `com.github.<你的GitHub用户名>.renqingshigu`，避免与开源生态冲突；正式建工程时确认。

---

## 4. 数据模型（定稿草案）

### 4.1 ER 图

```mermaid
erDiagram
  PEOPLE ||--o{ ENTRIES : "1:N"
  EVENTS ||--o{ ENTRIES : "1:N"
  EVENTS ||--o{ EVENT_REMINDERS : "1:N"
  PEOPLE ||--o{ PERSON_ALIASES : "1:N"
  PEOPLE ||--o{ PERSON_RELATIONS : "1:N"
  RELATION_TAGS ||--o{ PERSON_RELATIONS : "1:N"
  EVENT_TYPES ||--o{ EVENTS : "1:N"
```

### 4.2 表结构

**relation_tags（关系标签）**

```sql
CREATE TABLE relation_tags (
  id         TEXT PRIMARY KEY NOT NULL,
  name       TEXT NOT NULL,
  color      INTEGER NOT NULL DEFAULT 0,
  sort       INTEGER NOT NULL DEFAULT 0,
  builtin    INTEGER NOT NULL DEFAULT 0,
  created_at INTEGER NOT NULL
);
CREATE UNIQUE INDEX idx_relation_tags_name ON relation_tags(name);
```

**people（人员）**

```sql
CREATE TABLE people (
  id         TEXT PRIMARY KEY NOT NULL,
  name       TEXT NOT NULL,
  note       TEXT,
  search_key TEXT NOT NULL DEFAULT '',  -- 姓名+别名+全拼+首字母，小写
  created_at INTEGER NOT NULL,
  updated_at INTEGER NOT NULL,
  deleted_at INTEGER
);
CREATE INDEX idx_people_search ON people(search_key);
CREATE INDEX idx_people_name   ON people(name);
```

**person_aliases（别名）**

```sql
CREATE TABLE person_aliases (
  id        TEXT PRIMARY KEY NOT NULL,
  person_id TEXT NOT NULL REFERENCES people(id) ON DELETE CASCADE,
  alias     TEXT NOT NULL
);
CREATE INDEX idx_person_aliases_person ON person_aliases(person_id);
```

**person_relations（人员-标签）**

```sql
CREATE TABLE person_relations (
  person_id TEXT NOT NULL REFERENCES people(id) ON DELETE CASCADE,
  tag_id    TEXT NOT NULL REFERENCES relation_tags(id) ON DELETE CASCADE,
  PRIMARY KEY (person_id, tag_id)
);
```

**event_types（事件类型）**

```sql
CREATE TABLE event_types (
  id      TEXT PRIMARY KEY NOT NULL,
  name    TEXT NOT NULL,
  builtin INTEGER NOT NULL DEFAULT 0,
  hidden  INTEGER NOT NULL DEFAULT 0,   -- 预置项只允许隐藏，不允许删除
  sort    INTEGER NOT NULL DEFAULT 0
);
```

**events（事件）**

```sql
CREATE TABLE events (
  id         TEXT PRIMARY KEY NOT NULL,
  title      TEXT NOT NULL,
  type_id    TEXT REFERENCES event_types(id),
  event_date INTEGER NOT NULL,          -- epochDay（本地日期，避免时区漂移）
  location   TEXT,
  direction  TEXT NOT NULL CHECK(direction IN ('in','out')),
  note       TEXT,
  status     TEXT NOT NULL DEFAULT 'active' CHECK(status IN ('active','archived')),
  created_at INTEGER NOT NULL,
  updated_at INTEGER NOT NULL,
  deleted_at INTEGER
);
CREATE INDEX idx_events_date    ON events(event_date DESC);
CREATE INDEX idx_events_deleted ON events(deleted_at);
```

**entries（来往记录）**

```sql
CREATE TABLE entries (
  id           TEXT PRIMARY KEY NOT NULL,
  event_id     TEXT NOT NULL REFERENCES events(id),
  person_id    TEXT NOT NULL REFERENCES people(id),
  direction    TEXT NOT NULL CHECK(direction IN ('in','out')),
  amount_cents INTEGER NOT NULL CHECK(amount_cents >= 0),
  item         TEXT,
  note         TEXT,
  recorder     TEXT,                    -- 记账人（可选）
  occurred_at  INTEGER NOT NULL,        -- epoch millis
  created_at   INTEGER NOT NULL,
  updated_at   INTEGER NOT NULL,
  deleted_at   INTEGER
);
CREATE INDEX idx_entries_person_time ON entries(person_id, occurred_at DESC, created_at DESC);
CREATE INDEX idx_entries_event       ON entries(event_id);
CREATE INDEX idx_entries_deleted     ON entries(deleted_at);
```

**event_reminders（事件提醒）**

```sql
CREATE TABLE event_reminders (
  id          TEXT PRIMARY KEY NOT NULL,
  event_id    TEXT NOT NULL REFERENCES events(id) ON DELETE CASCADE,
  trigger_at  INTEGER NOT NULL,        -- epoch millis，落库前算好
  offset_days INTEGER NOT NULL,        -- -N 提前，0 当天
  hour        INTEGER NOT NULL,
  minute      INTEGER NOT NULL,
  enabled     INTEGER NOT NULL DEFAULT 1,
  created_at  INTEGER NOT NULL
);
CREATE INDEX idx_reminders_event   ON event_reminders(event_id);
CREATE INDEX idx_reminders_trigger ON event_reminders(enabled, trigger_at);
```

**settings（设置）**

```sql
CREATE TABLE settings (
  key   TEXT PRIMARY KEY NOT NULL,
  value TEXT NOT NULL
);
```

### 4.3 约定

| 约定 | 说明 |
| --- | --- |
| 金额 | 一律 `Long` 存"分"；展示层格式化；禁止 Double |
| 日期 | 事件日期用 `epochDay`；记录时刻用 `epochMillis`；均按本地时区展示 |
| 方向 | `in` = 收，`out` = 送；Entry 默认继承 Event，允许单条覆盖（P1） |
| 软删除 | `deleted_at` 非空即删除；查询统一过滤 |
| 外键 | 开启 `PRAGMA foreign_keys = ON`，WAL 模式 |
| ID | UUID（`java.util.UUID`），保证导入合并时无冲突 |
| 快照字段 | Entry 不冗余存姓名/事件名，避免改名后历史不一致；展示时 JOIN |
| 删除人员 | 有记录时禁止；无记录才软删除 |
| 删除事件 | 软删除事件；其记录不改，查询时 JOIN 排除已删事件 |

### 4.4 关键查询

**还礼参考 · 参考卡**

```sql
-- 最近一次对方送我
SELECT e.* FROM entries e
JOIN events ev ON ev.id = e.event_id AND ev.deleted_at IS NULL
WHERE e.person_id = ? AND e.direction = 'in' AND e.deleted_at IS NULL
ORDER BY e.occurred_at DESC, e.created_at DESC
LIMIT 1;

-- 收/送合计
SELECT e.direction, SUM(e.amount_cents) AS total
FROM entries e
JOIN events ev ON ev.id = e.event_id AND ev.deleted_at IS NULL
WHERE e.person_id = ? AND e.deleted_at IS NULL
GROUP BY e.direction;

-- 分页列表（每页 5）
SELECT e.* FROM entries e
JOIN events ev ON ev.id = e.event_id AND ev.deleted_at IS NULL
WHERE e.person_id = ? AND e.deleted_at IS NULL
ORDER BY e.occurred_at DESC, e.created_at DESC
LIMIT 5 OFFSET ?;
```

**搜索**

```sql
SELECT * FROM people
WHERE deleted_at IS NULL AND search_key LIKE '%' || ? || '%'
ORDER BY updated_at DESC;
```

`search_key` 在保存人员时重建：`lower(姓名 + 别名 + 全拼 + 首字母)`，用空格分隔。1 万条以内 `LIKE` + 索引足够；若后期增长再换 FTS5。

**首页近 7 天事项**

```sql
SELECT * FROM events
WHERE deleted_at IS NULL
  AND event_date BETWEEN ? AND ?
ORDER BY event_date ASC;
```

### 4.5 迁移策略

- Room `Migration` 显式编写，禁止 `fallbackToDestructiveMigration`（开源项目更不能丢用户数据）。
- 每个 schema 版本附带迁移测试（`MigrationTestHelper`）。
- 备份 JSON 独立版本号，与数据库 schema 解耦；导入时先迁移到当前结构。

---

## 5. 关键技术方案

### 5.1 快速录入

- **状态机**：`姓名 → 金额 → 保存`，ViewModel 持有 `EntryDraft(personId?, nameQuery, amountCents, item, note)`。
- **即时落库**：点保存立即 `INSERT`，成功后清空草稿、更新合计（Flow 自动回流）。
- **撤销**：保存后 5 秒内可撤销。实现为删除刚插入的 Entry（hard delete，仅限刚创建的记录），并恢复草稿。
- **重复检测**：查询同事件 + 同人 + 同额且 `created_at > now-30s` 的记录；命中则弹 D01，不阻断。
- **焦点管理**：保存后 `FocusRequester` 聚焦姓名框；金额键盘常驻顶部区域。
- **性能**：单条插入与合计查询均走索引；合计使用 `SUM` 实时计算（万级数据毫秒级）。

### 5.2 搜索与拼音

- TinyPinyin 生成全拼（`zhangwei`）与首字母（`zw`）。
- 保存人员/别名时重建 `search_key`；搜索输入统一小写。
- 排序：姓名前缀匹配优先 → 更新时间倒序。
- 至少 1 个字符即可搜索，防抖 150ms。

### 5.3 提醒与国产 ROM

**调度**

```kotlin
val alarmManager = context.getSystemService(AlarmManager::class.java)
val canExact = Build.VERSION.SDK_INT < 31 || alarmManager.canScheduleExactAlarms()
if (canExact) {
    alarmManager.setExactAndAllowWhileIdle(RTC_WAKEUP, triggerAt, pendingIntent)
} else {
    // 降级：允许系统批量，可能延迟
    alarmManager.setAndAllowWhileIdle(RTC_WAKEUP, triggerAt, pendingIntent)
}
```

- API 31+ 需用户授予"闹钟与提醒"权限（`SCHEDULE_EXACT_ALARM`）；**不使用** `USE_EXACT_ALARM`（政策上留给闹钟/日历类应用，记账类可能被拒）。
- 每个提醒用稳定 `requestCode`（reminder id 的 hash）避免覆盖。
- `BootReceiver`（`RECEIVE_BOOT_COMPLETED`）在开机后重排所有未来提醒。
- 监听 `TIMEZONE_CHANGED` / `DATE_CHANGED`，重算并重排。
- 事件日期或提醒时间修改时，取消旧闹钟并按新值重排。

**通知**

- 渠道 `event_reminders`，重要性 HIGH，开启声音/振动（用户可在系统调整）。
- 点击通过 deep link 打开 P03（`app://event/{id}`）。
- Android 13+ 首次设置提醒时请求 `POST_NOTIFICATIONS`。

**国产 ROM 兜底**

- P18 权限引导页按品牌给出步骤（ColorOS / OriginOS / MagicOS / OxygenOS）：通知权限、精确闹钟、自启动、后台运行、电池优化白名单。
- 不直接跳转厂商隐藏设置页（版本差异大、易失效）；提供"打开应用详情设置"按钮 + 图文步骤。
- **应用内 P01 "今日/近 7 天事项" 始终可用**，不依赖任何权限，作为最终兜底。
- 文档与 UI 均不承诺"必达"，明确能力边界。

### 5.4 备份与恢复

**JSON 格式（schema v1）**

```json
{
  "schema": 1,
  "appVersion": "1.0.0",
  "exportedAt": "2026-11-25T12:00:00Z",
  "checksum": "sha256:…",
  "data": {
    "relationTags": [],
    "people": [],
    "personAliases": [],
    "personRelations": [],
    "eventTypes": [],
    "events": [],
    "eventReminders": [],
    "entries": [],
    "settings": {}
  }
}
```

- `checksum` = 对 `data` 的规范化 JSON 做 SHA-256，导入时校验。
- 导出通过 SAF（`ACTION_CREATE_DOCUMENT`）或系统分享；文件只在本机流转。

**导入流程**

1. 读取 → 解析 JSON → 校验 schema、必需字段、校验和。
2. 预览：人数、事件数、记录数、导出时间。
3. 用户选择策略：**覆盖**（清空后导入）或 **合并**。
4. 导入前自动生成本地快照。
5. 单事务执行；异常回滚并保留快照。
6. 完成后展示统计对照。

**合并规则**

| 数据 | 规则 |
| --- | --- |
| 按 id 匹配且双方都有 | 保留 `updated_at` 较新者 |
| 仅一方有 | 直接插入/保留 |
| settings | 当前设备的设置优先，不被备份覆盖 |
| 软删除标记 | 保留较新的删除状态 |

**自动快照**

- WorkManager 每日一次，写入应用私有目录，保留最近 7 份。
- 导入前额外生成一份 `pre-import-*.json`。
- 快照不自动上传，仅在 P13 中可见/可恢复。

### 5.5 表格导出（CSV）

- UTF-8 **带 BOM**，保证 Excel 直接打开不乱码。
- 按 RFC 4180 转义（逗号、引号、换行）。
- 列：事件日期、事件、类型、方向、姓名、关系、金额(元)、实物、备注、记账人、记录时间。
- 真正的 `.xlsx` 需要较重依赖，v1.1 先用 CSV；如确有需求再评估轻量 xlsx 库。

### 5.6 应用锁（P1）

- 首选 `BiometricPrompt`（BIOMETRIC_WEAK + DEVICE_CREDENTIAL），无生物识别时降级为设备密码。
- 备用 6 位 PIN：PBKDF2-HMAC-SHA256（随机盐 + 足够迭代）存于 Keystore 保护的偏好中。
- 触发：冷启动；后台超过 5 分钟再回前台。
- 忘记 PIN：仅能通过系统凭据或清除数据（明确告知）。

### 5.7 字号与适老化

- 尊重系统 `fontScale`；应用内三档倍率（1.0 / 1.15 / 1.3）通过 `LocalDensity` 叠加，上限 1.6。
- 所有文本用 sp；禁止固定高度容器承载多行文本。
- 组件层统一 `minTouchTarget = 48.dp`。
- 金额读屏文案："六百元"而非"600"。

### 5.8 无网络与隐私

- Manifest 不声明 `INTERNET`；CI 增加检查：合并后的 Manifest 若出现 `INTERNET` 则构建失败。
- 无第三方统计/广告/崩溃上报 SDK。
- 分享文件使用 `FileProvider`，仅授予临时读权限。
- 隐私说明：数据仅存本机；卸载即删除；用户主动导出的备份文件由用户自行保管。

### 5.9 数据加密（v1.0 已实现）

- Room 数据库使用 SQLCipher 整库加密，WAL / SHM 同样加密；数据库文件头不是 `SQLite format 3`。
- 首次使用时生成 32 字节随机主密钥；主密钥由 Android Keystore 中不可导出的 AES-256-GCM 密钥包裹，SharedPreferences 只保存包裹后的密文。
- 数据库口令与快照文件密钥由主密钥经 HKDF-SHA256 派生，按用途隔离。
- 每日自动快照、导入前快照使用 AES-256-GCM 加密，文件头为 `RQSG-ENC-1`；旧版明文快照仍可读取。
- Keystore 密钥不绑定用户认证，保证锁屏时提醒与每日快照仍能访问数据库；因此不承诺对抗已 root 且能注入应用进程的攻击者。
- 用户主动导出的 JSON / CSV 保持明文，便于跨设备恢复与 Excel 查看；这是有意的取舍，文档与界面需明确提示。

---

## 6. 权限清单

| 权限 | 版本 | 用途 | 备注 |
| --- | --- | --- | --- |
| `POST_NOTIFICATIONS` | 33+ | 事件提醒 | 运行时请求，拒绝不影响应用内事项 |
| `SCHEDULE_EXACT_ALARM` | 31+ | 精确提醒 | 用户可授予；不可用时降级 |
| `RECEIVE_BOOT_COMPLETED` | all | 开机重排提醒 | 仅调度，不后台常驻 |
| `USE_BIOMETRIC` | 28+ | 应用锁（P1） | 可选功能；旧系统由库合并 `USE_FINGERPRINT` |
| `ACCESS_NETWORK_STATE` | all | WorkManager 任务约束 | 由 WorkManager 库合并；只读网络状态，不能联网 |
| `WAKE_LOCK` / `FOREGROUND_SERVICE` | all | WorkManager 调度 | 由 WorkManager 库合并 |
| ~~`INTERNET`~~ | — | **不申请** | 从系统层保证离线 |

> 不申请：通讯录、相机、存储（用 SAF）、位置、电话状态。

---

## 7. 依赖清单（初稿）

| 依赖 | 用途 | 许可 |
| --- | --- | --- |
| androidx.compose.*（BOM） | UI | Apache-2.0 |
| androidx.navigation:navigation-compose | 导航 | Apache-2.0 |
| androidx.room:room-*（KSP） | 数据库 | Apache-2.0 |
| androidx.datastore:datastore-preferences | 设置 | Apache-2.0 |
| androidx.work:work-runtime-ktx | 快照/备份提醒 | Apache-2.0 |
| androidx.biometric:biometric | 应用锁 | Apache-2.0 |
| org.jetbrains.kotlinx:kotlinx-serialization-json | 备份序列化 | Apache-2.0 |
| com.github.promeg:tinypinyin | 拼音 | Apache-2.0 |
| junit / truth / turbine / robolectric / compose-ui-test | 测试 | 各自开源许可 |

> 具体版本在初始化工程时用 Version Catalog 固定；引入任何新依赖需检查许可证与体积。

---

## 8. 测试策略

| 层级 | 内容 |
| --- | --- |
| 单元测试 | 金额格式化与解析、还礼汇总、重复检测、备份校验与合并、提醒时间计算、拼音 search_key |
| DAO 测试 | 关键查询（还礼分页、合计、软删除过滤）、外键、索引命中 |
| 迁移测试 | 每个 Room schema 版本；`MigrationTestHelper` |
| UI 测试 | 快速录入连续保存、撤销、同名选择、人员详情分页、导入预览 |
| 手工测试 | ColorOS / OriginOS / MagicOS / OxygenOS 各一台；字号 1.5x / 2x；通知权限拒绝；精确闹钟关闭；飞行模式 |
| 回归清单 | 备份→清库→恢复；删除→回收站→恢复；跨年统计；改名后历史展示 |

---

## 9. 构建、签名与分发

- Gradle KTS + Version Catalog；`debug` / `release` 两种构建。
- Release 签名密钥不入库；GitHub Actions 通过 Secrets 注入。
- CI：`assembleDebug` + 单元测试 + Manifest 无网络断言 + Lint。
- 发布：GitHub Releases 附带签名 APK 与校验和；后续可评估 F-Droid（需可复现构建与元数据）。
- 版本号：`versionCode` 递增，`versionName` 语义化。

---

## 10. 风险与对策

| # | 风险 | 对策 |
| --- | --- | --- |
| R1 | 国产 ROM 杀后台 / 拦截通知 | 应用内事项兜底；分品牌引导；不承诺必达 |
| R2 | Android 14+ 精确闹钟权限收紧 | 用 `SCHEDULE_EXACT_ALARM` + 降级；避免 `USE_EXACT_ALARM` |
| R3 | 纯本地导致数据丢失 | 自动快照、备份提醒、导入前快照 |
| R4 | 大字号下布局错乱 | sp + 不固定高度；1.5x/2x 真机验收 |
| R5 | CSV 在 Excel 乱码 | UTF-8 BOM |
| R6 | 备份格式演进破坏兼容 | schema 版本 + 迁移 + 校验和 |
| R7 | 人员删除破坏历史 | 有记录禁止删除；提供合并 |
| R8 | 开源后依赖许可问题 | 只用 Apache/MIT 等宽松许可；记录清单 |
| R9 | 快速录入误触重复 | 同名同额 30 秒检测 + 撤销 |
| R10 | 多入口状态不一致 | 单一 Room 数据源 + Flow 回流 |

---

## 11. 里程碑（实现顺序）

| 阶段 | 内容 | 产出 |
| --- | --- | --- |
| M0 | 需求 + 设计确认 | 本文档定稿 |
| M1 | 工程骨架、主题、导航、AppContainer | 可运行空壳 |
| M2 | Room 数据库、实体、DAO、迁移框架、种子数据 | 数据层可用 |
| M3 | 事件与人员 CRUD | 可建事件/人员 |
| M4 | 快速录入 + 撤销 + 重复检测 | 核心录入闭环 |
| M5 | 首页真实数据 + 搜索（拼音）+ 年度统计 + 应用内近 7 天事项 | 核心查询闭环（已完成） |
| M6 | 系统提醒 + 通知权限 + 国产 ROM 引导 | 提醒闭环（已完成） |
| M7 | 备份 / 恢复 / CSV 导出 + 自动快照 | 数据安全闭环（已完成） |
| M8 | 适老化、应用锁、回收站 | 体验收尾（已完成） |
| M9 | 测试、开源整理（README/CONTRIBUTING/LICENSE） | v1.0 可发布（发布准备已完成，签名发布由维护者执行） |

> 原型（交互稿）在 M0 之后、M1 之前进行。

---

## 12. 待确认

| # | 问题 | 默认 |
| --- | --- | --- |
| S1 | applicationId / 仓库地址 | 建工程时确认 |
| S2 | 预置事件类型清单 | 婚嫁、满月、升学、乔迁、寿宴、白事、其他 |
| S3 | 预置关系标签 | 亲戚、朋友、同事、邻居、同学；可增删 |
| S4 | 是否安装包内附带示例数据 | 不附带；v1.0.1 起移除示例数据入口 |
| S5 | CSV 之外是否需要真 xlsx | v1.1 评估 |
| S6 | 应用锁锁定策略 | 冷启动 + 后台 5 分钟 |
| S7 | 备份是否包含设置 | 导出包含；导入时设置以当前设备为准 |
