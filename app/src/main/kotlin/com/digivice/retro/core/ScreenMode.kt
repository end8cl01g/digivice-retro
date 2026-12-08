package com.digivice.retro.core

/** FSM 畫面狀態。改名／改序會令所有 Maestro flow 失效，只可追加。 */
enum class ScreenMode {
    HOME_IDLE,
    MENU_SELECT,
    STATUS_VIEW,
    FEED_ACTION,
    TRAIN_GAME,
    BATTLE_MODE,
    CARE_ACTION,
    CLOCK_VIEW,
}

enum class Key { A, B, C }

/** 照護子選項：0 清潔、1 燈光、2 醫療。 */
object CareIndex {
    const val CLEAN = 0
    const val LIGHT = 1
    const val MEDICAL = 2
    const val COUNT = 3
}
