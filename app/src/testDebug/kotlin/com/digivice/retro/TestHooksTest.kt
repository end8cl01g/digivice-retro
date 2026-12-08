package com.digivice.retro

import com.digivice.retro.testing.TestHooks
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** 只喺 debug variant 跑：驗證 launch arguments → 假時鐘／種子／初始狀態。 */
class TestHooksTest {

    @Test
    fun `parses fake clock seed animations and initial state`() {
        val hooks = TestHooks(
            enabled = true,
            fakeNowMs = 1_700_000_000_000L,
            seed = 42,
            animationsEnabled = false,
            initialState = TestHooks.parseInitialState("hunger:1,poop:8,sick:1"),
        )
        assertTrue(hooks.enabled)
        assertEquals(1_700_000_000_000L, hooks.fakeNowMs)
        assertEquals(42, hooks.seed)
        assertFalse(hooks.animationsEnabled)
        assertNotNull(hooks.initialState)
        assertEquals(1, hooks.initialState!!.hungerHearts)
        assertEquals(8, hooks.initialState!!.poopCount)
        assertTrue(hooks.initialState!!.isSick)
    }

    @Test
    fun `blank initial state is null`() {
        assertNull(TestHooks.parseInitialState(""))
    }

    @Test
    fun `unknown keys are ignored`() {
        val pet = TestHooks.parseInitialState("wt:33,nonsense:9")
        assertNotNull(pet)
        assertEquals(33, pet!!.weightGrams)
    }
}
