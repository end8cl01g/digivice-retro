package com.digivice.retro.testing

import android.content.Intent
import com.digivice.retro.core.PetState

/**
 * Debug 專用測試鉤。由 `launchApp.arguments`（intent extras）注入，
 * 令離線時間、RNG、動畫、初始狀態都可以重現。
 *
 * 呢個檔案只存在於 debug source set；release 有同名 no-op 版本。
 */
class TestHooks(
    val enabled: Boolean,
    val fakeNowMs: Long?,
    val seed: Int,
    val animationsEnabled: Boolean,
    val initialState: PetState?,
) {
    companion object {
        private const val KEY_FAKE_NOW = "maestro_fake_now_ms"
        private const val KEY_SEED = "maestro_seed"
        private const val KEY_ANIMATIONS = "maestro_animations"
        private const val KEY_INITIAL_STATE = "maestro_initial_state"

        val NONE = TestHooks(
            enabled = false,
            fakeNowMs = null,
            seed = 0,
            animationsEnabled = true,
            initialState = null,
        )

        fun fromIntent(intent: Intent?): TestHooks {
            if (intent == null) return NONE
            val fakeNow = intent.getStringExtra(KEY_FAKE_NOW)?.toLongOrNull()
            val seed = intent.getStringExtra(KEY_SEED)?.toIntOrNull()
            val animations = intent.getStringExtra(KEY_ANIMATIONS)
            val initial = intent.getStringExtra(KEY_INITIAL_STATE)?.let(::parseInitialState)
            val enabled = fakeNow != null || seed != null || animations != null || initial != null
            return TestHooks(
                enabled = enabled,
                fakeNowMs = fakeNow,
                seed = seed ?: 0,
                animationsEnabled = animations != "off",
                initialState = initial,
            )
        }

        fun parseInitialState(raw: String): PetState? {
            if (raw.isBlank()) return null
            var pet = PetState()
            raw.split(',').forEach { part ->
                val pieces = part.split(':', limit = 2)
                if (pieces.size != 2) return@forEach
                val key = pieces[0].trim()
                val value = pieces[1].trim()
                pet = when (key) {
                    "age" -> pet.copy(age = value.toIntOrNull() ?: pet.age)
                    "wt" -> pet.copy(weightGrams = value.toIntOrNull() ?: pet.weightGrams)
                    "hunger" -> pet.copy(hungerHearts = value.toIntOrNull() ?: pet.hungerHearts)
                    "strong" -> pet.copy(strengthHearts = value.toIntOrNull() ?: pet.strengthHearts)
                    "poop" -> pet.copy(poopCount = value.toIntOrNull() ?: pet.poopCount)
                    "sick" -> pet.copy(isSick = value != "0")
                    "sleep" -> pet.copy(isSleeping = value != "0")
                    else -> pet
                }
            }
            return pet
        }
    }
}
