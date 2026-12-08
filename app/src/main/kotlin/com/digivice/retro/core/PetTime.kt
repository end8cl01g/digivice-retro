package com.digivice.retro.core

/** 離線時間差演算：每小時扣飽食、每 2 小時加排泄、每 4 小時減重、每 24 小時加年齡。 */
object PetTime {
    const val HOUR_MS = 3_600_000L

    fun advance(pet: PetState, fromMs: Long, toMs: Long): PetState {
        if (fromMs <= 0L) return pet.copy(lastUpdatedTimestamp = toMs)
        val elapsed = toMs - fromMs
        if (elapsed < HOUR_MS) return pet.copy(lastUpdatedTimestamp = toMs)

        val hours = (elapsed / HOUR_MS).toInt()
        var next = pet.copy(age = pet.age + hours / 24)
        next = next.copy(
            hungerHearts = (next.hungerHearts - hours).coerceIn(0, PetState.MAX_HEARTS),
        )
        next = next.copy(
            poopCount = (next.poopCount + hours / 2).coerceIn(0, PetState.MAX_POOP),
        )
        next = next.copy(
            weightGrams = (next.weightGrams - hours / 4).coerceAtLeast(PetState.MIN_WEIGHT_GRAMS),
        )
        val sick = next.isSick || next.poopCount >= PetState.MAX_POOP
        return next.copy(
            isSick = sick,
            callAlertActive = sick ||
                next.hungerHearts <= PetState.CALL_HUNGER_THRESHOLD ||
                next.poopCount >= PetState.CALL_POOP_THRESHOLD,
            lastUpdatedTimestamp = toMs,
        )
    }
}
