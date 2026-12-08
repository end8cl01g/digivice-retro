package com.digivice.retro.core

/**
 * 數碼獸狀態。數值上下限為硬性契約，單元測試必須守住。
 */
data class PetState(
    val speciesId: String = SPECIES_AGUMON,
    val age: Int = 2,
    val weightGrams: Int = 20,
    val hungerHearts: Int = 4,
    val strengthHearts: Int = 4,
    val poopCount: Int = 0,
    val isSick: Boolean = false,
    val isSleeping: Boolean = false,
    val callAlertActive: Boolean = false,
    val battleWins: Int = 0,
    val battleLosses: Int = 0,
    val lastUpdatedTimestamp: Long = 0L,
) {
    val canEvolve: Boolean
        get() = age >= 3 && battleWins >= 2 && strengthHearts >= 3

    companion object {
        const val SPECIES_AGUMON = "AGUMON_PIXEL"
        const val MAX_HEARTS = 4
        const val MIN_WEIGHT_GRAMS = 10
        const val MAX_POOP = 8
        const val CALL_HUNGER_THRESHOLD = 1
        const val CALL_POOP_THRESHOLD = 6
        const val MAX_BATTLES = 999
    }
}
