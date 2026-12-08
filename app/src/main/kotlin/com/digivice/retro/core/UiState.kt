package com.digivice.retro.core

/**
 * 畫面狀態（UI state）。所有可被外部觀察嘅值都集中在呢度，
 * 令 `lcd-state` 語意字串可以完整重建。
 */
data class UiState(
    val pet: PetState = PetState(),
    val mode: ScreenMode = ScreenMode.HOME_IDLE,
    /** 只在 MENU_SELECT 有意義：游標 0..7；其他情況為 -1。 */
    val selectedIndex: Int = -1,
    val statusPage: Int = 0,
    val foodIndex: Int = 0,
    val trainGauge: Int = 0,
    val careIndex: Int = CareIndex.CLEAN,
    val battleOpponentIndex: Int = 0,
    val pressedKey: Key? = null,
    val clockText: String = "--:--",
    val message: String? = null,
) {
    /** 目前高亮嘅圖示 index；-1 = 無。 */
    val highlightIndex: Int
        get() = when (mode) {
            ScreenMode.HOME_IDLE, ScreenMode.CLOCK_VIEW -> -1
            ScreenMode.MENU_SELECT -> selectedIndex
            ScreenMode.STATUS_VIEW -> 0
            ScreenMode.FEED_ACTION -> 1
            ScreenMode.TRAIN_GAME -> 2
            ScreenMode.BATTLE_MODE -> 3
            ScreenMode.CARE_ACTION -> 4 + careIndex
        }
}
