package com.digivice.retro.core

/** 純函數 FSM：唔依賴 Android，方便 L0 單元測試同 L1 契約測試。 */
object DigiviceEngine {
    const val MAX_GAUGE = 10
    const val MENU_SIZE = 8

    /** roll = 0..99，由 ViewModel 用種子 RNG 提供，保證可重現。 */
    fun onKey(state: UiState, key: Key, roll: Int = 0): UiState = when (state.mode) {
        ScreenMode.HOME_IDLE -> when (key) {
            Key.A -> state.copy(mode = ScreenMode.MENU_SELECT, selectedIndex = 0, message = null)
            Key.B -> state.copy(mode = ScreenMode.CLOCK_VIEW, message = null)
            Key.C -> state.copy(message = null, pet = state.pet.withRecalculatedAlert())
        }

        ScreenMode.MENU_SELECT -> when (key) {
            Key.A -> state.copy(
                selectedIndex = ((state.selectedIndex.coerceAtLeast(0) + 1) % MENU_SIZE),
            )
            Key.B -> enterFromMenu(state)
            Key.C -> state.copy(mode = ScreenMode.HOME_IDLE, selectedIndex = -1)
        }

        ScreenMode.STATUS_VIEW -> when (key) {
            Key.A, Key.B -> state.copy(statusPage = 1 - state.statusPage)
            Key.C -> state.copy(mode = ScreenMode.HOME_IDLE)
        }

        ScreenMode.FEED_ACTION -> when (key) {
            Key.A -> state.copy(foodIndex = 1 - state.foodIndex)
            Key.B -> state.copy(pet = feed(state.pet), message = "FEED")
            Key.C -> state.copy(mode = ScreenMode.HOME_IDLE, message = null)
        }

        ScreenMode.TRAIN_GAME -> when (key) {
            Key.A -> state.copy(trainGauge = (state.trainGauge + 1).coerceAtMost(MAX_GAUGE))
            Key.B -> resolveTraining(state)
            Key.C -> state.copy(mode = ScreenMode.HOME_IDLE, trainGauge = 0, message = null)
        }

        ScreenMode.BATTLE_MODE -> when (key) {
            Key.A -> state.copy(battleOpponentIndex = 1 - state.battleOpponentIndex)
            Key.B -> resolveBattle(state, roll)
            Key.C -> state.copy(mode = ScreenMode.HOME_IDLE, message = null)
        }

        ScreenMode.CARE_ACTION -> when (key) {
            Key.A -> state.copy(careIndex = (state.careIndex + 1) % CareIndex.COUNT)
            Key.B -> state.copy(pet = applyCare(state.pet, state.careIndex))
            Key.C -> state.copy(mode = ScreenMode.HOME_IDLE, message = null)
        }

        ScreenMode.CLOCK_VIEW -> state.copy(mode = ScreenMode.HOME_IDLE)
    }

    fun feed(pet: PetState): PetState = pet.copy(
        hungerHearts = (pet.hungerHearts + 1).coerceAtMost(PetState.MAX_HEARTS),
        weightGrams = (pet.weightGrams + 1),
    ).withRecalculatedAlert()

    fun trainSuccess(pet: PetState): PetState = pet.copy(
        strengthHearts = (pet.strengthHearts + 1).coerceAtMost(PetState.MAX_HEARTS),
        weightGrams = (pet.weightGrams - 1).coerceAtLeast(PetState.MIN_WEIGHT_GRAMS),
    ).withRecalculatedAlert()

    fun applyCare(pet: PetState, careIndex: Int): PetState = when (careIndex) {
        CareIndex.CLEAN -> pet.copy(poopCount = 0).withRecalculatedAlert()
        CareIndex.LIGHT -> pet.copy(isSleeping = !pet.isSleeping)
        CareIndex.MEDICAL -> pet.copy(isSick = false)
            .withRecalculatedAlert(includePoopSickness = false)
        else -> pet
    }

    private fun enterFromMenu(state: UiState): UiState {
        val index = state.selectedIndex
        return when (index) {
            0 -> state.copy(mode = ScreenMode.STATUS_VIEW, selectedIndex = -1, statusPage = 0)
            1 -> state.copy(mode = ScreenMode.FEED_ACTION, selectedIndex = -1, foodIndex = 0)
            2 -> state.copy(mode = ScreenMode.TRAIN_GAME, selectedIndex = -1, trainGauge = 0)
            3 -> state.copy(mode = ScreenMode.BATTLE_MODE, selectedIndex = -1)
            in 4..6 -> state.copy(
                mode = ScreenMode.CARE_ACTION,
                selectedIndex = -1,
                careIndex = index - 4,
            )
            7 -> state.copy(
                mode = ScreenMode.HOME_IDLE,
                selectedIndex = -1,
                pet = state.pet.copy(callAlertActive = false),
            )
            else -> state.copy(mode = ScreenMode.HOME_IDLE, selectedIndex = -1)
        }
    }

    private fun resolveTraining(state: UiState): UiState {
        val success = state.trainGauge >= MAX_GAUGE
        val pet = if (success) trainSuccess(state.pet) else state.pet
        return state.copy(
            trainGauge = 0,
            pet = pet,
            message = if (success) "BREAK" else "WEAK",
        )
    }

    private fun resolveBattle(state: UiState, roll: Int): UiState {
        val win = roll < 50 + state.pet.strengthHearts * 5
        val pet = if (win) {
            state.pet.copy(
                battleWins = (state.pet.battleWins + 1).coerceAtMost(PetState.MAX_BATTLES),
                strengthHearts = (state.pet.strengthHearts + 1)
                    .coerceAtMost(PetState.MAX_HEARTS),
            ).withRecalculatedAlert()
        } else {
            state.pet.copy(
                battleLosses = (state.pet.battleLosses + 1).coerceAtMost(PetState.MAX_BATTLES),
            )
        }
        return state.copy(pet = pet, message = if (win) "WIN" else "LOSE")
    }

    private fun PetState.withRecalculatedAlert(includePoopSickness: Boolean = true): PetState {
        val sick = if (includePoopSickness) {
            isSick || poopCount >= PetState.MAX_POOP
        } else {
            isSick
        }
        return copy(
            isSick = sick,
            callAlertActive = sick ||
                hungerHearts <= PetState.CALL_HUNGER_THRESHOLD ||
                poopCount >= PetState.CALL_POOP_THRESHOLD,
        )
    }
}

/** 契約 v1：欄位順序固定，只可追加。 */
fun lcdStateDescription(ui: UiState): String {
    val p = ui.pet
    return "v1" +
        ";mode=${ui.mode.name}" +
        ";selected=${ui.highlightIndex}" +
        ";age=${p.age}" +
        ";wt=${p.weightGrams}" +
        ";hunger=${p.hungerHearts}" +
        ";strong=${p.strengthHearts}" +
        ";poop=${p.poopCount}" +
        ";sick=${if (p.isSick) 1 else 0}" +
        ";sleep=${if (p.isSleeping) 1 else 0}" +
        ";call=${if (p.callAlertActive) 1 else 0}" +
        ";press=${ui.pressedKey?.name ?: "none"}" +
        ";gauge=${ui.trainGauge}" +
        ";page=${ui.statusPage}"
}
