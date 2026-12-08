# AGENTS.md — 復古暴龍機 Android App 開發規範與工程契約

## 1. 專案技術棧規範 (Tech Stack Standards)
- **開發語言**：Kotlin (100%)
- **UI 框架**：Jetpack Compose（利用 `Canvas` 繪製高精度點陣像素矩陣與 LCD 網格紋理，確保各種 Android 螢幕解析度下像素邊緣絕對銳利不模糊）
- **架構模式**：MVVM + MVI（單向資料流 Unidirectional Data Flow，嚴格管理有限狀態機 FSM）
- **本地持久化**：Room Database 或 DataStore（儲存寵物數值、進化階段、最後更新時間戳 `lastUpdatedTimestamp`）
- **音效與震動**：Android `SoundPool`（低延遲播放 8-bit 蜂鳴音效） + `Vibrator` / `HapticFeedback`

---

## 2. 視覺布局與硬體結構規範 (UI & Hardware Layout Spec)
全螢幕固定採用垂直布局（鎖定直向 `PORTRAIT` 模式），由上至下分為三個嚴格比例區塊：
1. **頂部外殼區 (Top Bezel)**：深灰磚紋材質背景，正中央鑲嵌金銀相間的「頂部金屬連線接點（Dock Connector）」裝飾。
2. **中央點陣 LCD 螢幕區 (Dot-Matrix LCD Screen)**：
   - 橄欖綠底色（`#8B9E7B`）搭配深黑像素點（`#1A2118`），覆蓋細微網格線與內凹陰影。
   - **上排狀態圖示列 (Top Icon Bar, Index 0~3)**：`[0] 狀態秤 (Scale)`、`[1] 餵食肉塊 (Meat)`、`[2] 訓練啞鈴 (Dumbbell)`、`[3] 對戰雙劍 (Crossed Swords)`。
   - **中央主舞台區 (Center Stage)**：顯示數碼獸像素精靈動畫、互動特效（吃肉、集氣條與破牆、雙獸噴火對決、醫療針筒）或數值面板。
   - **下排狀態圖示列 (Bottom Icon Bar, Index 4~7)**：`[4] 清潔馬桶 (Toilet)`、`[5] 燈光燈泡 (Lightbulb)`、`[6] 醫療急救箱 (First-Aid)`、`[7] 呼叫鈴鐺 (Call Bell)`。
   - **選取規則**：當前選中的圖示外圍必須繪製「黑色像素矩形選取框（Selection Box）」。
3. **底部實體觸控按鍵區 (Bottom Control Deck)**：
   - 水平等距排列三顆圓形立體黑色按鈕，上方印有白色像素字體 **`A`**、**`B`**、**`C`**。
   - **按壓回饋**：任一按鈕處於 `Pressed` 狀態時，按鈕內縮並亮起白色外發光圓環（White Glow Ring）。

---

## 3. 核心狀態機與按鍵路由契約 (State Machine & Input Contract)

### 3.1 資料模型 (`PetState`)
```kotlin
data class PetState(
    val speciesId: String = "AGUMON_PIXEL",
    val age: Int = 2,                // 顯示格式: "AGE  2"
    val weightGrams: Int = 20,       // 顯示格式: "WT  20G"
    val hungerHearts: Int = 4,       // 範圍 0..4 (HUNGRY 4顆像素愛心)
    val strengthHearts: Int = 4,     // 範圍 0..4 (STRONG 4顆像素愛心)
    val poopCount: Int = 0,          // 範圍 0..8 (滿8個觸發生病)
    val isSick: Boolean = false,     // true 時醫療圖示可治療
    val isSleeping: Boolean = false, // true 時燈泡圖示可關燈
    val callAlertActive: Boolean = false // 需求未滿足時呼叫鈴閃爍
)
```

### 3.2 畫面狀態 (`ScreenMode`) 與按鍵事件路由

| 當前狀態 (`ScreenMode`) | 畫面視覺表現（對應設計圖） | 按下 **A 鍵**（選擇/互動） | 按下 **B 鍵**（確認/執行） | 按下 **C 鍵**（取消/返回） |
| :--- | :--- | :--- | :--- | :--- |
| **`HOME_IDLE`**<br>(主頁待機) | 圖示無高亮框，小恐龍中央待機踱步 | 進入 `MENU_SELECT`，游標停在 `Index 0 (狀態秤)` | 切換顯示 `CLOCK_VIEW`（時鐘畫面） | 清除通知或無動作 |
| **`MENU_SELECT`**<br>(圖示選取中) | 當前 `selectedIndex (0..7)` 圖示顯示黑色外框 | `selectedIndex = (selectedIndex + 1) % 8`（循環切換 8 個圖示） | 確認進入對應圖示的功能畫面 | 取消選取，返回 `HOME_IDLE` |
| **`STATUS_VIEW`**<br>(狀態秤面板) | 左側小恐龍，右側顯示 `AGE`、`WT`、`HUNGRY` 愛心、`STRONG` 愛心 | 切換狀態分頁（基本數值 ↔ 勝率與進化進度） | 切換狀態分頁 | 返回 `HOME_IDLE` |
| **`FEED_ACTION`**<br>(餵食育成) | 上排第 2 圖示高亮；恐龍張嘴吃肉，上方飄出愛心 | 切換食物種類（肉塊 Meat ↔ 蛋白質 Protein） | 執行餵食動畫，`hungerHearts +1`、`weightGrams +1` | 結束餵食，返回 `HOME_IDLE` |
| **`TRAIN_GAME`**<br>(肌力訓練) | 上排第 3 圖示高亮；上方出現能量條，恐龍揮拳擊碎磚牆 | **快速連打 A 鍵**累積能量條（Power Gauge） | 發射能量波擊碎磚牆，成功則 `strengthHearts +1`、`weightGrams -1` | 中斷訓練，返回 `HOME_IDLE` |
| **`BATTLE_MODE`**<br>(對戰模式) | 上排第 4 圖示高亮；左右雙獸對峙並互射像素火球與火花 | 切換對手難度（單機 AI 闖關 ↔ 藍牙/區域連線） | 啟動對戰動畫並結算勝負（影響進化條件） | 結束對戰，返回 `HOME_IDLE` |
| **`CARE_ACTION`**<br>(清潔/開關燈/醫療) | 下排對應圖示高亮；醫療時顯示針筒與十字閃光治癒恐龍 | 切換子選項（清潔馬桶 / 關燈睡覺 / 打針治療） | 執行對應照護動作（清除排泄物 / 治癒疾病） | 返回 `HOME_IDLE` |

---

## 4. AI 開發分階段執行路線 (Phased Development Roadmap)
AI 開發助手必須嚴格按照以下 4 個階段順序實作，每完成一個階段需確保編譯通過且單元測試綠燈：

- **Phase 1：硬體外殼與像素畫布引擎 (UI & Canvas Engine)**
  - 建立 `DigiviceShell` Composable，還原磚紋外殼、頂部金色接點與 A/B/C 按鈕（含按壓內縮與白光環動畫）。
  - 實作 `DotMatrixLcdCanvas`，支援 8 個像素圖示渲染、黑色選取框繪製與點陣網格濾鏡。
- **Phase 2：有限狀態機與按鍵路由 (FSM & Input Router)**
  - 實作 `DigiviceViewModel` 與 `ScreenMode` 狀態流轉，綁定 A/B/C 鍵點擊事件、8-bit 音效與震動回饋。
- **Phase 3：核心互動動畫與小遊戲 (Animations & Mini-Games)**
  - 實作主頁待機、吃肉加愛心、連打 A 鍵集氣破牆訓練、雙獸噴火對戰、狀態數值面板與打針治療動畫。
- **Phase 4：生命週期與時間差演算 (Lifecycle & Persistence)**
  - 接入 DataStore/Room，實作離線時間差計算（每小時自動消耗飽食度、產生排泄物、觸發呼叫鈴與進化判定）。

---

## 5. 開發強制守則 (Strict Constraints)
- **ALWAYS**：所有像素精靈圖（Sprites）與點陣字體必須使用 `FilterQuality.None` 進行最近鄰插值渲染，確保像素顆粒絕對清晰。
- **ALWAYS**：訓練與對戰中的數值結算必須寫入單元測試（Unit Tests），確保愛心上限不超過 4 顆、體重不低於基礎下限（10G）。
- **NEVER**：禁止在畫面中加入任何 Android Material Design 標準浮動按鈕（FAB）、底部導航欄（BottomNavigationBar）或原生對話框（AlertDialog），所有提示必須在橄欖綠 LCD 螢幕內以像素形式呈現。
- **NEVER**：禁止在 UI 主執行緒進行阻塞式的計時器迴圈，所有動畫幀率統一由 Compose `InfiniteTransition` 或協程 `delay` 驅動。
