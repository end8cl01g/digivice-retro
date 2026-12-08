package com.digivice.retro.testing

import android.content.Intent
import com.digivice.retro.core.PetState

/**
 * Release 版測試鉤：全部 no-op。
 * 刻意唔包含任何 intent extra 字串，確保 release dex 冇測試後門。
 */
class TestHooks(
    val enabled: Boolean,
    val fakeNowMs: Long?,
    val seed: Int,
    val animationsEnabled: Boolean,
    val initialState: PetState?,
) {
    companion object {
        val NONE = TestHooks(
            enabled = false,
            fakeNowMs = null,
            seed = 0,
            animationsEnabled = true,
            initialState = null,
        )

        fun fromIntent(intent: Intent?): TestHooks = NONE
    }
}
