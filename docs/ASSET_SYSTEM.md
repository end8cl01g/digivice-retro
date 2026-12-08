# ASSET SYSTEM — 暴龍機 UI 資產系統

| 項目 | 值 |
|---|---|
| 版本 | v1.0（2026-12-08） |
| 唯一來源 | 專案根目錄 6 張參考 JPG（768×1376） |
| 產生方式 | `python3 tools/extract_assets.py`（裁切 + alpha 去背） |
| 輸出 | `app/src/main/res/drawable-nodpi/` |
| 硬規則 | **唔准重繪**；所有靜態圖像必須由原圖裁切。只有動態數值／文字係程式繪製。 |

## 1. 設計座標系

App 以 768×1376 為設計像素（與參考圖 1:1）。`DigiviceScreen` 會用
`scale = min(w/768, h/1376)` 等比縮放並置中，所以任何螢幕尺寸都保持Same比例同像素對齊。

| 區塊 | 設計座標 (x, y, w, h) |
|---|---|
| 外殼 | (0, 0, 768, 1376) |
| LCD 內屏 | (92, 297, 584, 590) |
| 上排 icon | y 319–396 |
| 下排 icon | y 788–867 |
| A/B/C 按鍵中心 | (161, 1210) / (383, 1210) / (606, 1210) |

## 2. 資產清單（對應 Asset System 圖）

| 分類 | 檔名 | 來源 | 用途 |
|---|---|---|---|
| 外殼 | `shell_bg.png` | 103964035 全圖 | 磚紋外殼、金色接點、機身按鍵底 |
| LCD | `lcd_patch.png` | 103964035 @ (560,420) 40×40 | 網格紋理，平鋪 |
| 圖示 | `icon_0.png` … `icon_7.png` | 103964035 上下排 | Scale / Meat / Dumbbell / Swords / Toilet / Bulb / First-Aid / Bell |
| 精靈 | `sprite_idle.png` | 103964035 | IDLE 待機 |
| 精靈 | `sprite_eating.png` | 597959426 | EATING 食肉 |
| 精靈 | `sprite_punching.png` | 564262584 | PUNCHING 揮拳 |
| 精靈 | `sprite_healing.png` | 852256673 | HEALING 治療 |
| 精靈 | `sprite_battle_left.png` | 13215655 左 | 對戰我方 |
| 精靈 | `sprite_battle_right.png` | 13215655 右 | 對戰對手 |
| 生命 | `heart.png` | 539947173 | HUNGRY / STRONG 愛心 |
| 按鍵 | `deck_a_pressed.png` | 539947173 | A 按下（含白光環） |
| 按鍵 | `deck_b_pressed.png` | 597959426 | B 按下 |
| 按鍵 | `deck_c_pressed.png` | 852256673 | C 按下 |

> 未按下嘅按鍵已經包含在 `shell_bg.png`；按下時只覆蓋 1070–1340 嘅機身條，
> 因為 6 張圖嘅磚紋完全對位，所以合成後無縫。

### 2.1 Selection Box

參考圖提供獨立 Selection Box，但原圖冇「淨框」資產（框內一定連住 icon）。
因此 selection box 用 4px 黑色矩形描邊（`Stroke`）繪製，位置貼住 icon bbox 外 6px。
呢個係**唯一**允許程式繪製嘅靜態元素，原因係佢係框線而唔係圖像。

## 3. 去背規則

`tools/extract_assets.py` 用亮度做 alpha：

```
alpha = clamp((118 - luminance) * 5, 0, 255)
```

- 深色像素（墨色）→ 不透明
- 綠色 LCD 底 → 透明
- 保留 JPEG 邊緣嘅自然抗鋸齒，避免硬切造成白邊

## 4. 動態元素（唯一例外）

以下一定要由程式繪製，因為數值隨狀態改變：

- `AGE n`、`WT nnG`
- 能量條（10 格）
- `WIN / LOSE / EVO`
- 時鐘 `HH:MM`
- 對戰火球、牆磚、訊息文字

數值文字使用 5×7 點陣字型（`PixelFont.kt`），字型顏色 `#1A2118`，與原圖一致。

## 5. 色票

| 名稱 | 值 | 用途 |
|---|---|---|
| Ink | `#1A2118` | 所有 LCD 墨色 |
| LCD | `#8B9E7B` | LCD 底色 |
| Shell | `#2A2A2A` / `#1B1B1B` | 外殼 |
| Gold | `#C9A227` | 接點 |
| Silver | `#B8B8B8` | 接點 |

## 6. 重新產生

```bash
python3 tools/extract_assets.py
./gradlew :app:recordRoborazziDebug
```

改動資產後必須重錄 golden，並經人工對照 6 張參考圖批准。
