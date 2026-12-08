# 暴龍機（Digivice Retro）

[![ci](https://github.com/end8cl01g/digivice-retro/actions/workflows/ci.yml/badge.svg)](https://github.com/end8cl01g/digivice-retro/actions/workflows/ci.yml)

復古怪獸對打機風格嘅 Android 電子寵物 App。
Kotlin + Jetpack Compose，所有圖像由 6 張參考圖 1:1 裁切，唔重繪。

## 現況

| 層 | 內容 | 狀態 |
|---|---|---|
| L0 | FSM、數值上下限、離線時間差、測試鉤單元測試 | ✅ 23 tests |
| L1 | Robolectric + Compose 語意契約測試（`icon-0..7`、`key-A/B/C`、`lcd-state`） | ✅ 11 tests |
| L2 | Roborazzi 像素 golden（9 張，含 pressed） | ✅ 錄製 + verify |
| L3 | Maestro 9 條 flow + FlowMirror 重播測試 | ✅ CI 實跑：smoke 3/3、regression 6/6 |
| CI | GitHub Actions：JVM job + e2e job | ✅ 已實跑全綠（aosp_atd, API 35） |

## 安裝（手機）

最新版本：<https://github.com/end8cl01g/digivice-retro/releases/latest>

- **`digivice-retro-<version>-signed.apk`** — 建議用呢個（v2 簽名，可直接安裝）
- `digivice-retro-<version>-debug.apk` — debug 簽名，含 Maestro 測試鉤

> 如果之前裝過同一個 package 但唔同簽名嘅版本，Android 會拒絕安裝（`簽名不一致`），
> 要先解除安裝舊版。更新時請保留 `keystore/digivice-release.jks`（唔會入 git）。

### 簽名設定

`local.properties`（已 gitignore）：

```properties
keystore.file=keystore/digivice-release.jks
keystore.password=...
keystore.alias=digivice
keystore.keyPassword=...
```

有呢四行 → `./gradlew assembleRelease` 產出已簽名 `app-release.apk`；
冇 → 產出 `app-release-unsigned.apk`（CI 預設，仍然會跑 release guard）。

## 指令

```bash
# 本機（唔需要 emulator）
./gradlew test                          # L0 + L1
./gradlew verifyRoborazziDebug          # L2 像素比對
./gradlew assembleDebug

# 重錄 golden（改 UI 後）
./gradlew recordRoborazziDebug

# 重新由參考圖裁切資產
python3 tools/extract_assets.py
```

## 文件

- [`docs/AUTOMATION_PIPELINE.md`](docs/AUTOMATION_PIPELINE.md) — 全自動管線設計（反向推理、四層驗證、CI、風險）
- [`docs/ASSET_SYSTEM.md`](docs/ASSET_SYSTEM.md) — 資產系統與裁切規則
- [`AGENTS.md`](AGENTS.md) — 工程契約
- [`SOUL.md`](SOUL.md) — 設計靈魂

## 測試契約（v1）

`lcd-state` 係 LCD 上一個不可見語意節點，Maestro 靠佢斷言：

```
v1;mode=HOME_IDLE;selected=-1;age=2;wt=20;hunger=4;strong=4;poop=0;sick=0;sleep=0;call=0;press=none;gauge=0;page=0
```

- `icon-0` … `icon-7`：上排 Scale/Meat/Dumbbell/Swords，下排 Toilet/Bulb/First-Aid/Bell
- `key-A` / `key-B` / `key-C`
- 詳見 `docs/AUTOMATION_PIPELINE.md` §4

## Maestro 測試鉤（只限 debug）

以 `launchApp.arguments` 注入 intent extras：

| key | 作用 |
|---|---|
| `maestro_fake_now_ms` | 假時鐘（測離線時間差） |
| `maestro_seed` | 對戰 RNG 種子 |
| `maestro_animations` | `off` 停常駐動畫 |
| `maestro_initial_state` | 例：`hunger:2,sick:1,poop:8` |

release 版本係 no-op，CI 有 guard 確保 release dex 冇 `maestro_` 字串。
