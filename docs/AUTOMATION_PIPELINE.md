# AUTOMATION_PIPELINE — 由 6 張實機圖反推嘅 GitHub Actions + Maestro 全自動管線

| 項目 | 值 |
|---|---|
| 文件版本 | v1.0（2026-12-08） |
| 狀態 | **計劃已拍板，尚未實作** |
| 適用專案 | `/root/暴龍機`（復古暴龍機 Android App） |
| 上游規格 | `AGENTS.md`（工程契約）、`SOUL.md`（設計靈魂） |
| 硬約束 | **執行期一律不使用本機 emulator**；本機只跑 JVM（單元 / Robolectric / Roborazzi） |
| 不在範圍 | iOS、藍牙真實配對、Maestro Cloud、平板/橫向、多語言、效能 benchmark |

---

## 1. 終點定義（Done 嘅意思）

管線完成後，以下五件事必須同時成立：

1. **每次 push / PR**：L0+L1+L2 自動跑完，`< 6 分鐘`，紅燈即擋。
2. **合併 main**：L3（Maestro smoke）自動跑完，`< 15 分鐘`。
3. **每晚 03:00 UTC**：L3 regression（含離線時間差）跑完，`< 25 分鐘`。
4. **任何紅燈**：artifact 內齊 `report.xml` + 失敗截圖 + `hierarchy.txt` + `logcat.txt`，可以本地重現。
5. **6 張參考圖**：每張都有 Roborazzi golden + 至少一條 Maestro flow 覆蓋；release APK 內測試鉤字串數 = **0**。

---

## 2. 由 6 張圖反推：每張圖要向 CI 證明啲乜

> 前提事實：**Maestro 只讀 accessibility tree，Canvas 像素佢完全睇唔到。**
> 所以「行為」同「像素」必須分開兩套工具驗，唔可以一條 flow 做晒。

| # | 圖 | `ScreenMode` | 圖上證據 | Maestro 斷言（行為） | Roborazzi golden（像素） |
|---|---|---|---|---|---|
| 1 | HOME | `HOME_IDLE` | 8 圖示、無選取框、中央 AGUMON | `mode=HOME_IDLE;selected=-1;age=2;wt=20;hunger=4;strong=4;poop=0` | `home_idle.png` |
| 2 | BATTLE | `BATTLE_MODE` | 選取框在 `[3]`、雙獸、火球、B 光環 | `selected=3;mode=BATTLE_MODE` + 按 B 後 `press=B` | `battle.png`、`key_b_pressed.png` |
| 3 | STATUS | `STATUS_VIEW` | 選取框 `[0]`、AGE/WT/HUNGRY×4/STRONG×4、A 光環 | `selected=0;mode=STATUS_VIEW;age=2;wt=20;hunger=4;strong=4` | `status.png`、`key_a_pressed.png` |
| 4 | TRAIN | `TRAIN_GAME` | 選取框 `[2]`、能量條、磚牆、A 光環 | `mode=TRAIN_GAME;gauge=n` → 成功後 `strong+1;wt-1` | `train.png` |
| 5 | FEED | `FEED_ACTION` | 選取框 `[1]`、食肉、愛心、B 光環 | `mode=FEED_ACTION` → 餵食後 `hunger=min(4,+1);wt+1` | `feed.png` |
| 6 | CARE | `CARE_ACTION` | 選取框 `[6]`、針筒、十字、C 光環 | `mode=CARE_ACTION` → 治療後 `sick=false` | `care.png`、`key_c_pressed.png` |

**由圖直接推論出嘅三個硬需求**

1. 八個圖示一定要有**穩定 id**（`icon-0`…`icon-7`），任何座標點擊都唔接受。
2. 圖上所有文字／數值都係像素 → 必須另外開一個 **LCD 狀態語意節點**（`lcd-state`），Maestro 先有嘢可讀。
3. 按鍵光環（白色外發光環）係瞬態動畫，Maestro 一定捉唔到 → 交俾 Roborazzi 拍「按下」golden。

---

## 3. 四層驗證架構（因為冇本機 emulator）

| 層 | 工具 | 跑喺邊 | 驗啲乜 | 預算時間 |
|---|---|---|---|---|
| **L0** | JUnit | 本機 + CI | FSM reducer、愛心 0..4、體重 ≥10G、poop 0..8、時間差、進化判定 | 秒 |
| **L1** | Robolectric + Compose UI Test | 本機 + CI | 8 icon 選取循環、A/B/C 路由、`ScreenMode` 轉換、**語意契約**、pressed 狀態 | 十秒 |
| **L2** | Roborazzi | 本機 + CI | 6 個畫面 golden、三鍵 pressed golden | 一分鐘 |
| **L3** | Maestro | **只有 GitHub Actions** | 真 APK 冷啟動、`clearState` 後持久化、真觸控、跨程序時間推進 | 8–12 分鐘 |

**覆蓋分配：L0–L2 承擔 ~75%，Maestro 只保留 5–6 條 smoke。**

理由：冇本機 emulator，Maestro 每次迭代要 push + 等 CI。如果將行為矩陣放晒落 Maestro，就會變成「改一行 YAML 等十分鐘」，最後一定有人加 `retry`/`sleep` 遮蓋 → 直接背離目的。

### 3.1 語意契約測試（呢個係新地基）

喺 JVM（Robolectric）斷言以下全部存在，並將整棵語意樹 print 成 artifact：

```
icon-0 … icon-7
key-A / key-B / key-C
lcd-state
```

作用：**未開任何 emulator 之前，就保證 Maestro 一定搵到元素。**
呢個取代原本嘅本機 `maestro hierarchy` / `maestro studio`。

> 注意：Robolectric 語意樹 ≈ 但**不等於** UIAutomator 樹。
> 所以 Phase 3 第一次 CI 必須 dump 真 `maestro hierarchy` 對賬，有出入就返去改契約。

### 3.2 Flow Mirror（已實作）

`FlowMirrorTest` 會讀 `.maestro/flows` 內全部 YAML，用同一個 FSM、同一個 RNG 種子重播
`tapOn` / `launchApp` / `stopApp`，逐條 `assertVisible` regex 對 `lcd-state` 驗證。
作用係喺推 CI 之前就捉到「flow 寫錯 tap 次數／期望值順序」，唔需要 emulator。

---

## 4. 測試契約（實作時逐項照抄）

### 4.1 ScreenMode

```kotlin
enum class ScreenMode {
    HOME_IDLE, MENU_SELECT, STATUS_VIEW, FEED_ACTION,
    TRAIN_GAME, BATTLE_MODE, CARE_ACTION
}
```

### 4.2 Selector / testTag 命名（唯一真源）

| 元素 | testTag | 說明 |
|---|---|---|
| 上排圖示 0 | `icon-0` | 狀態秤 Scale |
| 上排圖示 1 | `icon-1` | 餵食 Meat |
| 上排圖示 2 | `icon-2` | 訓練 Dumbbell |
| 上排圖示 3 | `icon-3` | 對戰 Crossed Swords |
| 下排圖示 4 | `icon-4` | 清潔 Toilet |
| 下排圖示 5 | `icon-5` | 燈光 Lightbulb |
| 下排圖示 6 | `icon-6` | 醫療 First-Aid |
| 下排圖示 7 | `icon-7` | 呼叫 Bell |
| 按鍵 | `key-A` / `key-B` / `key-C` | 一定要用真正 `clickable` 的 Box 做 hit target，唔可以只靠 Canvas 座標判定 |
| LCD 狀態 | `lcd-state` | 不可見狀態描述，用 `contentDescription` 承載 |

**規則**
- `.testTag()` 必須直接貼在目標 composable 上，唔可以貼 wrapper。
- 根節點要有 `Modifier.semantics { testTagsAsResourceId = true }`（**只限 debug**），Maestro 才會當 `resource-id` 讀。
- 每個 icon 必須係 48dp 以上 hit target，並在同一個 semantics node 上合併 label。

### 4.3 `lcd-state` 格式（契約版本 `v1`）

```
v1;mode=<ScreenMode>;selected=<0..7|-1>;age=<int>;wt=<int>;hunger=<0..4>;strong=<0..4>;poop=<0..8>;sick=<0|1>;sleep=<0|1>;call=<0|1>;press=<none|A|B|C>;gauge=<0..10>;page=<0|1>
```

範例：

```
v1;mode=STATUS_VIEW;selected=0;age=2;wt=20;hunger=4;strong=4;poop=0;sick=0;sleep=0;call=0;press=A;gauge=0;page=0
```

規則：
- 欄位順序固定、數值唔加單位、布林用 `0/1`。
- 只可以**追加**欄位，唔可以改名／改序（否則所有 flow 一起死）；改格式要升 `v<n>`。
- 用 `contentDescription` 承載，Maestro 用 `text:` regex 讀。

### 4.4 Debug-only 測試鉤（`launchApp.arguments` → Android intent extras）

| key | 型別 | 作用 |
|---|---|---|
| `maestro_fake_now_ms` | string（long） | 覆寫 `Clock.now()`；用嚟測離線時間差 |
| `maestro_seed` | string（int） | 對戰／進化 RNG 種子 |
| `maestro_animations` | string（`on`/`off`） | `off` 時停用常駐待機動畫（避免 Maestro settle 失效） |
| `maestro_initial_state` | string | 覆寫初始狀態，例：`hunger:1,poop:8,sick:1` |

**隔離方式（強制）**

```
app/src/main/kotlin/.../TestHooks.kt          // interface，release 用 no-op
app/src/debug/kotlin/.../TestHooksImpl.kt     // 真 parse intent
app/src/release/kotlin/.../TestHooksImpl.kt   // 全部 no-op
```

- 禁止把測試鉤寫入 `main` source set。
- CI 加一步守門：release APK 內 `grep -c "maestro_"` 必須 = 0。
- 禁止用 AlertDialog / Debug 選單做測試入口（違反 `AGENTS.md` §5）。

### 4.5 其他必須寫入實作嘅決定

- `android:screenOrientation="portrait"`，並用 `BackHandler {}` 吞掉系統返回鍵（C 鍵才係返回）。
- 音效／震動抽象成 `FeedbackSink`；CI 用 fake 記錄，唔對 SoundPool/Vibrator 行為斷言。
- 藍牙對戰在 `TestHooks.enabled == true` 時隱藏（emulator 冇藍牙）。

---

## 5. Maestro flow 規格

### 5.1 目錄

```
.maestro/
├── config.yaml
└── flows/
    ├── 01_home_idle.yaml
    ├── 02_menu_select.yaml
    ├── 03_status_view.yaml
    ├── 04_feed_action.yaml
    ├── 05_train_game.yaml
    ├── 06_battle_mode.yaml
    ├── 07_care_action.yaml
    ├── 08_offline_delta.yaml
    └── 09_persistence.yaml
```

### 5.2 共用模板

```yaml
appId: com.xxx.digivice
name: 01_home_idle
tags: [smoke]
---
- launchApp:
    clearState: true
    arguments:
      maestro_fake_now_ms: "1767225600000"
      maestro_seed: "42"
      maestro_animations: "off"
- assertVisible:
    text: "v1;mode=HOME_IDLE;.*"
- assertVisible:
    id: "icon-0"
- assertVisible:
    id: "key-A"
```

### 5.3 每條 flow 覆蓋

| flow | 步驟要點 | tag |
|---|---|---|
| 01 home | 冷啟動 → `HOME_IDLE`、`selected=-1`、預設數值 | smoke |
| 02 menu | A×8 循環（0→7→0）、每次斷言 `selected`、C 返回 | smoke |
| 03 status | A 進入 menu → 選 `icon-0` → B → 斷言四組數值 → C 返回 | smoke |
| 04 feed | 選 `icon-1` → B → `hunger` +1（上限 4）、`wt` +1 | regression |
| 05 train | 選 `icon-2` → A×N → 斷言 `gauge=n` → B → `strong` +1、`wt` −1（下限 10G） | regression |
| 06 battle | 選 `icon-3` → B → 斷言 `mode=BATTLE_MODE` → C 返回 | regression |
| 07 care | `initial_state=sick:1,poop:8` → 選 `icon-6` → B → `sick=0`；再選 `icon-4` → B → `poop=0` | regression |
| 08 offline | 啟動 T → 餵食 → `stopApp` → 以 T+8h 再 `launchApp`（**不清 state**）→ 斷言 `hunger` 下降、`poop` 增加 | regression |
| 09 persistence | 餵食 → `stopApp` → `launchApp`（不清 state、同一時間）→ 狀態保持 | regression |

### 5.4 禁令（寫入 code review checklist）

- ❌ `point:` / 座標點擊
- ❌ `waitForAnimationToEnd`（常駐動畫永遠唔會 settle；而且 timeout 有失效記錄）
- ❌ `sleep` / 固定延遲
- ❌ 用 `retry` 遮蓋 flake（要修根因）
- ❌ 依賴 wall-clock（一律用 `maestro_fake_now_ms`）
- ❌ 在 flow 之間共享狀態（每條開頭 `clearState: true`）
- ❌ `back` 鍵（App 設計上吞掉返回鍵）

---

## 6. GitHub Actions 管線

### 6.1 Job 圖

```
push / PR / schedule / dispatch
        │
        ├─ jvm (ubuntu-latest, ~4–6 min)
        │    gradlew test            → L0 + L1
        │    gradlew verifyRoborazzi → L2
        │    gradlew assembleDebug   → APK artifact
        │    release-hook-guard      → APK 內 maestro_ 字串 = 0
        │
        └─ e2e (ubuntu-latest, ~10–15 min)   [條件式]
             download APK
             enable KVM
             android-emulator-runner (api 35, x86_64, pixel_7)
             adb install → maestro test
             always(): upload report.xml / screenshots / hierarchy.txt / logcat.txt
             failure()+debug label: tmate session
```

### 6.2 觸發策略

| 事件 | jvm | e2e |
|---|---|---|
| `pull_request` | ✅ 必跑 | 只有 label `e2e` 才跑 |
| `push` → `main` | ✅ | ✅ smoke |
| `schedule` 03:00 UTC | ✅ | ✅ regression（全部 flow） |
| `workflow_dispatch` | ✅ | ✅（可選 tags / flow） |

理由：PR 唔可以被 15 分鐘 emulator 拖住；但 main 同 nightly 一定要跑，否則等於冇 E2E。

### 6.3 `ci.yml` 骨架

```yaml
name: ci
on:
  pull_request:
  push:
    branches: [main]
  schedule:
    - cron: '0 3 * * *'
  workflow_dispatch:

concurrency:
  group: ci-${{ github.ref }}
  cancel-in-progress: true

permissions:
  contents: read
  checks: write
  pull-requests: write

env:
  MAESTRO_VERSION: "2.x"          # 實作時查最新穩定並記錄來源，然後鎖死
  MAESTRO_DRIVER_STARTUP_TIMEOUT: "60000"

jobs:
  jvm:
    runs-on: ubuntu-latest
    timeout-minutes: 20
    steps:
      - uses: actions/checkout@v6
      - uses: actions/setup-java@v5
        with: { distribution: temurin, java-version: '21' }
      - uses: gradle/actions/setup-gradle@v5
      - run: ./gradlew test verifyRoborazziDebug --stacktrace
      - run: ./gradlew assembleDebug
      - name: Release hook guard
        run: |
          ./gradlew assembleRelease
          COUNT=$(unzip -p app/build/outputs/apk/release/app-release-unsigned.apk 'classes*.dex' | grep -ac 'maestro_' || true)
          echo "maestro_ strings in release dex: $COUNT"
          test "$COUNT" -eq 0
      - uses: actions/upload-artifact@v4
        if: always()
        with:
          name: jvm-report
          path: |
            app/build/reports/tests/
            app/build/outputs/roborazzi/
            app/build/test-results/
            app/build/reports/semantics-tree.txt
      - uses: actions/upload-artifact@v4
        with:
          name: app-debug
          path: app/build/outputs/apk/debug/app-debug.apk

  e2e:
    needs: jvm
    if: >
      (github.event_name == 'push' && github.ref == 'refs/heads/main') ||
      github.event_name == 'schedule' ||
      github.event_name == 'workflow_dispatch' ||
      contains(github.event.pull_request.labels.*.name, 'e2e')
    runs-on: ubuntu-latest
    timeout-minutes: 30
    steps:
      - uses: actions/checkout@v6
      - uses: actions/download-artifact@v4
        with: { name: app-debug, path: . }
      - name: Enable KVM (documented udev rule + fail-fast)
        run: |
          echo 'KERNEL=="kvm", GROUP="kvm", MODE="0666", OPTIONS+="static_node=kvm"' \
            | sudo tee /etc/udev/rules.d/99-kvm4all.rules
          sudo udevadm control --reload-rules
          sudo udevadm trigger --name-match=kvm
          df -h /
          # 冇 KVM 就即刻紅，唔好跌落 TCG 白等 15 分鐘
          test -w /dev/kvm || { echo "::error::/dev/kvm not writable (KVM unavailable)"; exit 1; }
      - name: Install Maestro (pinned)
        run: |
          curl -Ls "https://get.maestro.mobile.dev" | bash
          ~/.maestro/bin/maestro -v
      - name: AVD cache
        uses: actions/cache@v5
        with:
          path: |
            ~/.android/avd/*
            ~/.android/adb*
          key: avd-35-pixel7-x86_64
      - uses: reactivecircus/android-emulator-runner@v2
        with:
          api-level: 35
          target: aosp_atd
          arch: x86_64
          profile: pixel_7
          disable-animations: true
          emulator-boot-timeout: 600
          script: |
            set -x
            adb install -r app-debug.apk
            mkdir -p maestro-out
            # 先取原生截圖同 hierarchy，萬一 Maestro 起唔到都有證據
            adb shell monkey -p com.xxx.digivice -c android.intent.category.LAUNCHER 1
            adb exec-out screencap -p > maestro-out/boot.png || true
            ~/.maestro/bin/maestro hierarchy > maestro-out/hierarchy.txt 2>&1 || true
            TAGS="--include-tags=smoke"
            if [ "${{ github.event_name }}" = "schedule" ]; then TAGS="--include-tags=regression"; fi
            ~/.maestro/bin/maestro test .maestro \
              $TAGS \
              --format junit --output maestro-out/report.xml \
              --test-output-dir maestro-out/screens
            adb logcat -d > maestro-out/logcat.txt || true
      - uses: actions/upload-artifact@v4
        if: always()
        with:
          name: e2e-artifacts
          path: maestro-out/
      - uses: mxschmitt/action-tmate@v3
        if: failure() && contains(github.event.pull_request.labels.*.name, 'debug')
        timeout-minutes: 20
```

> **KVM 三個要記住嘅事實**
> 1. 標準 Linux runner（`ubuntu-latest`）**硬體上支援** KVM：2024-04-02 changelog 已由 4 vCPU 擴展到 2 vCPU 標準 runner；2026-07 仍有實測。
> 2. 但 **`/dev/kvm` 權限唔會預設開俾 runner user**，每個 job 都要自己加 udev rule；`sudo chmod 777 /dev/kvm` 只可以做後備，因為權限會被 udev 事件重置（runner-images #8670）。
> 3. GitHub 官方文件明講 nested virtualization **not officially supported / experimental / no guarantees**，所以一定要有 fail-fast，唔可以假設永遠有。
>
> 另外：`ubuntu-24.04-arm` **完全冇 KVM**，所以一定要用 amd64 runner + `arch: x86_64`。

> 所有 `uses:` 實作時一律改成 commit SHA pin（`@<sha> # vX.Y.Z`）。

### 6.4 Artifact 清單（任何一紅都必須齊）

| 檔 | 用途 |
|---|---|
| `maestro-out/report.xml` | JUnit，餵 `dorny/test-reporter` 出 PR 註解 |
| `maestro-out/screens/` | 失敗步驟截圖 |
| `maestro-out/boot.png` | Maestro 未起時嘅原生截圖 |
| `maestro-out/hierarchy.txt` | 真機語意樹，同 §4.2 契約對賬 |
| `maestro-out/logcat.txt` | crash / ANR 證據 |
| `app/build/outputs/roborazzi/` | golden 同 diff |

### 6.5 失敗診斷 runbook

1. 睇 `report.xml` 邊條 flow 邊個 command 紅。
2. 睇 `screens/` 最後一張截圖 → 對比 `lcd-state` 期望值。
3. `hierarchy.txt` 搵唔到 target → 係**契約問題**（返 Phase 2），唔係 timing 問題。
4. `logcat.txt` 有 crash / ANR → 係 app bug。
5. 以上都唔清 → 加 `debug` label 重跑，用 tmate 入 runner 手動 `maestro hierarchy` / `adb shell`。
6. **禁止**第一步就加大 timeout 或加 `retry`。

### 6.6 成本預算

| 項目 | 估算 |
|---|---|
| jvm job | 4–6 分鐘（有快取） |
| e2e job（冷 AVD） | 12–15 分鐘 |
| e2e job（有 AVD 快取） | 9–12 分鐘 |
| nightly（9 條 flow） | 15–20 分鐘 |

**Runner 規格（標準 `ubuntu-latest`，會直接影響速度同穩定性）**

| Repo 類型 | vCPU / RAM | SSD | 免費額度 | 分鐘倍率 |
|---|---|---|---|---|
| 公開 | 4 vCPU / 16 GB | 14 GB | 免費、不限分鐘 | 1x |
| 私人 | 2 vCPU / 8 GB | 14 GB | 扣 included minutes | 1x |

- Windows 2x、macOS 10x；本管線只用 Linux，所以係最低倍率。
- 14 GB SSD 係實際瓶頸：Android SDK + system image + AVD + Gradle 會逼，所以 e2e job 加 `df -h /` 診斷；**唔好一開始就亂刪預裝工具**。
- 私人 repo 只有 2 vCPU / 8 GB，emulator 會明顯慢，亦係本專案選擇公開 repo 嘅原因之一。

---

## 7. 風險登記冊（流沙 + 監控）

| # | 失敗模式 | 為何必定死 | 對策 | 監控指標 |
|---|---|---|---|---|
| 1 | Maestro 斷言 Canvas 像素 | 只讀 accessibility tree | `lcd-state` + Roborazzi | — |
| 2 | `point:` 座標點擊 | 換 density/profile 即歪 | 只准 id/text | review 擋 |
| 3 | `waitForAnimationToEnd` + 常駐動畫 | 永不安靜；timeout 有 bug | 測試模式停動畫 | flake 率 |
| 4 | 靠 wall-clock | 時區/午夜/慢 runner | 注入假時鐘 | flake 率 |
| 5 | 用 Maestro 做探索式開發 | 每次迭代 10 分鐘 | 先 L1 契約，後寫 flow | 迭代次數 |
| 6 | 只靠 CI 睇畫面 | 冇得肉眼 review | Roborazzi golden | golden 覆蓋率 |
| 7 | 浮動版本 | 不可重現 | 全 pin + SHA | 版本表 |
| 8 | flow 之間狀態洩漏 | 斷言錯 | `clearState: true` | flake 率 |
| 9 | 測 release APK | R8 收縮、測試鉤消失 | 只測 debug | — |
| 10 | 測試鉤入 main | 後門上架 | `src/debug` + release guard | guard job |
| 11 | 對音效/震動斷言 | CI 無聲無震 | fake `FeedbackSink` | — |
| 12 | 每 PR 跑 full suite | 30–45 分鐘 | label 才跑 + nightly | 排隊時間 |
| 13 | KVM 未開 / 預設 `x86` | 慢 10–20 倍或 boot 唔起 | udev 規則 + `x86_64` | boot 時間 |
| 14 | artifact 冇 `always()` | 失敗冇證據 | `always()` | — |
| 15 | 攞 JPG 做 golden | JPEG 噪聲 | 由實作 capture PNG | — |
| 16 | 假設 KVM 永遠存在 | 官方明講 nested virt **未支援**，image rollout 可令 `/dev/kvm` 消失 → 靜默跌落 TCG，15 分鐘後 timeout | udev rule + `test -w /dev/kvm` fail-fast | e2e 失敗原因分佈 |
| 17 | 忽略 14 GB SSD 上限 | system image + AVD + Gradle cache 會逼爆磁碟，錯誤訊息通常誤導 | `df -h /` 診斷；必要時清 cache，唔亂刪預裝工具 | 磁碟剩餘量 |
| 18 | 用 `target: default` 冷開機 | Launcher（Quickstep）ANR dialog 會蓋住 accessibility tree，Maestro 全部 selector 都搵唔到 | 改用 `aosp_atd`；另加 `hide_error_dialogs=1` 同 dismiss 舊 dialog | e2e 失敗原因 |

**健康指標（每兩週檢一次）**
- Flake 率 = 無改 code 而紅 / 總跑次數，目標 **< 2%**。
- e2e p50 / p95 時長。
- Emulator boot 時長。
- 連續綠燈日數（目標 ≥ 7 日）。

---

## 8. 分階段落地

### Phase 1 — 骨架 + L0/L1/L2（本機可驗）
- 內容：gradle wrapper、app module、version catalog 全 pin、`.gitignore`、`PetState` 單測、Robolectric 契約測試、Roborazzi 6 張 golden。
- **驗收**：本機 `./gradlew test verifyRoborazziDebug assembleDebug` 綠，< 5 分鐘。
- **Rollback**：revert 單一 commit。
- **Stop**：Robolectric 渲染同 mockup 差異不可接受 → 需另行批准改用 emulator 截圖 baseline。

### Phase 2 — 可測性契約 + debug 鉤
- 內容：`testTagsAsResourceId`（debug root）、`icon-0..7` / `key-A/B/C` / `lcd-state`、`src/debug` 假時鐘 + seed + 停動畫、`FeedbackSink`。
- **驗收**：契約測試綠；`build/reports/semantics-tree.txt` 同 §4.2 逐項對照。
- **Rollback**：移除 semantics modifier + `src/debug`。
- **Stop**：語意節點令 render 變慢或 crash → 改 overlay 透明 Box。

### Phase 3 — CI 首跑（`workflow_dispatch`）
- 內容：`ci.yml` 的 jvm + e2e；只跑 `01_home_idle`。
- **驗收**：dispatch 綠；artifact 四件齊；`hierarchy.txt` 同契約一致。
- **Rollback**：`if: false` 停 e2e。
- **Stop**：boot > 10 分鐘 ×2、KVM 不可用、hierarchy 對唔上。

### Phase 4 — 擴至 5–6 條 smoke + PR gate
- **驗收**：連續 5 次綠、flake = 0；main 分支保護加入 `jvm` 必過。
- **Stop**：flake > 1/5 → 修根因，唔准加 retry。

### Phase 5 — nightly regression + 時間差
- 內容：9 條 flow、tags、nightly、需要才 shard。
- **驗收**：6 圖全覆蓋；nightly 連續 7 日綠。
- **Stop**：suite > 20 分鐘 → 先拆 shard，再考慮雲端。

---

## 9. 決策記錄（2026-12-08 拍板）

| # | 決策 | 理由 |
|---|---|---|
| 1 | 本階段只交付本文件，唔實作 | 緊扣「將流程放入 md」 |
| 2 | 文件位置 `docs/AUTOMATION_PIPELINE.md` | 與程式碼分離、易 review |
| 3 | Maestro 迭代 = `workflow_dispatch` + artifact，失敗可開 tmate | 冇本機 emulator 之下唯一可行迴路 |
| 4 | 圖 6 語義：B=執行、C=返回；圖中 A/B 變暗只當「停用」示意 | 跟 `AGENTS.md` §3.2 |
| 5 | Roborazzi 0 容差 + 鎖死環境（JDK 21、sdk 35、固定 qualifiers） | 像素藝術唔容許模糊差異 |
| 6 | CI emulator：api 35、`pixel_7`、**`target: aosp_atd`**、`x86_64` | ATD 冇 launcher，避免冷開機 Quickstep ANR 蓋住 accessibility tree |
| 7 | Repo 公開 | Actions 免費；remote 由使用者提供，agent 唔會 push |
| 8 | 本機只跑 JVM 層，Android 真機行為只在 CI 驗 | 使用者明確排除本機 emulator |
| 9 | KVM 用官方 udev rule + `test -w /dev/kvm` fail-fast；`chmod 777` 只做後備 | KVM 屬未官方支援且權限會被重置，fail-fast 避免靜默跌落 TCG |
| 10 | 用 `ubuntu-latest`（amd64）+ `arch: x86_64`，公開 repo | 4 vCPU/16 GB、1x 分鐘倍率；arm64 runner 無 KVM |

---

## 10. 研究來源（R2，≥2 獨立來源）

| 來源 | 日期 | 用嚟證實 |
|---|---|---|
| https://docs.maestro.dev/reference/commands-available/launchapp | 2026 | `arguments` → Android intent extras；`clearState` |
| https://docs.maestro.dev/reference/commands-available/clearstate | 2026 | `clearState` = `adb shell pm clear` |
| https://docs.maestro.dev/maestro-flows/flow-control-and-logic/wait-commands | 2026 | `assertVisible` 內建輪詢、`extendedWaitUntil` |
| https://docs.maestro.dev/maestro-cli/maestro-cli-commands-and-options | 2026 | `--format junit`、`--output`、`--test-output-dir`、`--include-tags` |
| https://developer.android.com/develop/ui/compose/testing/interoperability | 2026-10 | Compose 需 `testTagsAsResourceId` |
| https://github.com/mobile-dev-inc/maestro/issues/763 | 2023→2024 | 未開語意屬性時 Maestro 見唔到 testTag |
| https://github.com/ReactiveCircus/android-emulator-runner | 2026 | KVM udev、`arch` 預設 `x86`、`disable-animations` 預設 true、AVD 快取 |
| https://testingbot.com/resources/courses/maestro/debugging-and-flakiness | 2026-11 | `MAESTRO_DRIVER_STARTUP_TIMEOUT`、狀態洩漏 |
| https://devicelab.dev/blog/maestro-flakiness-not-enough | 2025-12 | 0.5% 像素差、2 秒 settle 上限、`waitForAnimationToEnd` timeout 失效 |
| https://github.com/takahirom/roborazzi | 2026 | JVM/Robolectric 截圖、`record/verifyRoborazziDebug` |
| https://github.blog/changelog/2024-04-02-github-actions-hardware-accelerated-android-virtualization-now-available | 2024-04-02 | KVM 由 4 vCPU 擴展到 2 vCPU 標準 Linux runner |
| https://docs.github.com/en/actions/concepts/runners/github-hosted-runners | 2026 | nested virt「not officially supported」、arm64 不支援 |
| https://docs.github.com/en/actions/reference/runners/github-hosted-runners | 2026 | 公開 4 vCPU/16 GB、私人 2 vCPU/8 GB、14 GB SSD |
| https://github.com/actions/runner-images/issues/8670 | 2024 | composite action 改嘅 `/dev/kvm` 權限會被 reset |
| https://github.com/actions/runner-images/issues/14482 | 2026-07 | 標準 runner 上 KVM 仍有實測可用 |

---

## 10.1 實際驗證記錄（2026-12-08）

| 項目 | 結果 |
|---|---|
| CI run（smoke） | https://github.com/end8cl01g/digivice-retro/actions/runs/48007678282 ✅ |
| CI run（regression） | https://github.com/end8cl01g/digivice-retro/actions/runs/48008300856 ✅ |
| jvm job | 44 tests + 9 goldens + release guard，全綠 |
| Maestro smoke | 3/3 flows passed |
| Maestro regression | 6/6 flows passed（含 08 離線 8 小時、09 持久化） |
| 真機 hierarchy | `key-A`、`lcd-state`、`icon-0` 全部以 resource-id 出現 |

實作期間修正咗三個真實問題：
1. `android-emulator-runner` 逐行執行 script → 變數唔跨行，改為 `tools/ci-e2e.sh`。
2. `testTagsAsResourceId` 貼錯喺 Canvas（sibling）→ 移到 screen root。
3. `config.yaml` 只有註解會被 Maestro 判為格式錯誤 → 刪除。

---

## 11. 附錄：實作檢查清單（Phase 1 開工前逐項剔）

- [ ] `.gitignore`：`build/`、`.gradle/`、`local.properties`、`*.apk`、`*.iml`、`.idea/`
- [ ] `gradle/wrapper` 已 commit（唔靠系統 gradle）
- [ ] version catalog 全部有版本，冇 `+` / `latest`
- [ ] `android:screenOrientation="portrait"`
- [ ] `BackHandler {}` 已加
- [ ] `testTagsAsResourceId` 只在 debug root
- [ ] `icon-0..7` / `key-A/B/C` / `lcd-state` 全部有
- [ ] `src/debug` 測試鉤 + `src/release` no-op
- [ ] `FeedbackSink` 抽象完成
- [ ] 6 張 golden 由實作 capture，經人工 approve
- [ ] 契約測試 print 語意樹到 `build/reports/semantics-tree.txt`
- [ ] release guard：APK 內 `maestro_` 字串 = 0
- [ ] 所有 GitHub Actions 用 SHA pin
