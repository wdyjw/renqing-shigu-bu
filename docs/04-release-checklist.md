# 发布检查清单

## 1. 版本与文档

- [ ] `app/build.gradle.kts` 中 `versionCode` / `versionName` 更新
- [ ] `CHANGELOG.md` 写入本次变更
- [ ] README 截图、功能列表与版本号同步
- [ ] LICENSE / NOTICE 版权主体确认

## 2. 质量

```bash
./gradlew :app:testDebugUnitTest
./gradlew :app:connectedDebugAndroidTest
./gradlew :app:lintDebug
```

- [ ] 单元测试与集成测试全部通过
- [ ] 标准字号、特大字号各过一遍主要页面
- [ ] Android 13+ 通知权限拒绝、精确闹钟关闭两种降级路径
- [ ] 备份 → 清空数据 → 恢复；CSV 用 Excel 打开
- [ ] 应用锁冷启动、后台 5 分钟、错误 PIN
- [ ] 回收站恢复事件与记录

## 3. 隐私断言

```bash
./gradlew :app:assembleDebug :app:assembleRelease
python3 scripts/check_no_internet.py \
  app/build/intermediates/merged_manifest/debug/processDebugMainManifest/AndroidManifest.xml
python3 scripts/check_no_internet.py \
  app/build/intermediates/merged_manifest/release/processReleaseMainManifest/AndroidManifest.xml
```

- [ ] 两个 Manifest 都没有 `INTERNET`
- [ ] 未新增网络 / 广告 / 统计依赖
- [ ] 安装后数据库文件头不是 `SQLite format 3`（SQLCipher 已生效）
- [ ] 自动快照文件以 `RQSG-ENC-1` 开头，且搜不到姓名 / 金额明文
- [ ] 导出 JSON / CSV 仍能正常导入或打开（导出保持明文是预期行为）

## 4. 签名

签名密钥不入库。构建时通过环境变量注入：

```bash
export RELEASE_STORE_FILE=/absolute/path/renqing-release.jks
export RELEASE_STORE_PASSWORD='...'
export RELEASE_KEY_ALIAS='...'
export RELEASE_KEY_PASSWORD='...'
./gradlew :app:assembleRelease
```

- [ ] 使用独立 release keystore，并离线备份（丢失后无法覆盖升级）
- [ ] `apksigner verify --print-certs` 检查签名
- [ ] 记录 APK 的 SHA-256 校验和
- [ ] 确认 release APK 不是 debuggable

## 5. 发布

- [ ] Git 标签 `v1.0.0`
- [ ] GitHub Release 附 APK、校验和、CHANGELOG
- [ ] 开源仓库确认不含 `local.properties`、签名文件、真实账本或备份
- [ ] 应用商店（如发布）准备隐私说明：数据仅存本机、无网络、权限用途
