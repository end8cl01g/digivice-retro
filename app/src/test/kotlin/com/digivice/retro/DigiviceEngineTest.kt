package com.digivice.retro

import com.digivice.retro.core.CareIndex
import com.digivice.retro.core.DigiviceEngine
import com.digivice.retro.core.Key
import com.digivice.retro.core.PetState
import com.digivice.retro.core.ScreenMode
import com.digivice.retro.core.UiState
import com.digivice.retro.core.lcdStateDescription
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DigiviceEngineTest {

    @Test
    fun `feed caps hunger at four hearts`() {
        val pet = PetState(hungerHearts = 4)
        assertEquals(4, DigiviceEngine.feed(pet).hungerHearts)
    }

    @Test
    fun `feed adds one heart and one gram`() {
        val pet = PetState(hungerHearts = 2, weightGrams = 20)
        val after = DigiviceEngine.feed(pet)
        assertEquals(3, after.hungerHearts)
        assertEquals(21, after.weightGrams)
    }

    @Test
    fun `training caps strength and never drops below ten grams`() {
        val pet = PetState(strengthHearts = 4, weightGrams = 10)
        val after = DigiviceEngine.trainSuccess(pet)
        assertEquals(4, after.strengthHearts)
        assertEquals(10, after.weightGrams)
    }

    @Test
    fun `menu A cycles through eight icons and wraps`() {
        var state = UiState(mode = ScreenMode.MENU_SELECT, selectedIndex = 0)
        repeat(7) { state = DigiviceEngine.onKey(state, Key.A) }
        assertEquals(7, state.selectedIndex)
        state = DigiviceEngine.onKey(state, Key.A)
        assertEquals(0, state.selectedIndex)
    }

    @Test
    fun `menu B enters status view for index zero`() {
        val state = DigiviceEngine.onKey(
            UiState(mode = ScreenMode.MENU_SELECT, selectedIndex = 0),
            Key.B,
        )
        assertEquals(ScreenMode.STATUS_VIEW, state.mode)
        assertEquals(0, state.highlightIndex)
    }

    @Test
    fun `care B heals a sick pet`() {
        val state = DigiviceEngine.onKey(
            UiState(
                mode = ScreenMode.CARE_ACTION,
                careIndex = CareIndex.MEDICAL,
                pet = PetState(isSick = true, poopCount = 8),
            ),
            Key.B,
        )
        assertFalse(state.pet.isSick)
    }

    @Test
    fun `care B cleans poop`() {
        val state = DigiviceEngine.onKey(
            UiState(mode = ScreenMode.CARE_ACTION, careIndex = CareIndex.CLEAN, pet = PetState(poopCount = 5)),
            Key.B,
        )
        assertEquals(0, state.pet.poopCount)
    }

    @Test
    fun `training with a full gauge adds strength and removes one gram`() {
        val state = DigiviceEngine.onKey(
            UiState(
                mode = ScreenMode.TRAIN_GAME,
                trainGauge = DigiviceEngine.MAX_GAUGE,
                pet = PetState(strengthHearts = 2, weightGrams = 20),
            ),
            Key.B,
        )
        assertEquals(3, state.pet.strengthHearts)
        assertEquals(19, state.pet.weightGrams)
        assertEquals(0, state.trainGauge)
    }

    @Test
    fun `training with a partial gauge does nothing but reset`() {
        val state = DigiviceEngine.onKey(
            UiState(mode = ScreenMode.TRAIN_GAME, trainGauge = 3, pet = PetState(strengthHearts = 2)),
            Key.B,
        )
        assertEquals(2, state.pet.strengthHearts)
        assertEquals(0, state.trainGauge)
    }

    @Test
    fun `battle result is deterministic for the same roll`() {
        val state = UiState(mode = ScreenMode.BATTLE_MODE, pet = PetState(strengthHearts = 4))
        val win = DigiviceEngine.onKey(state, Key.B, roll = 10)
        val lose = DigiviceEngine.onKey(state, Key.B, roll = 99)
        assertEquals(1, win.pet.battleWins)
        assertEquals(0, lose.pet.battleWins)
        assertEquals(1, lose.pet.battleLosses)
    }

    @Test
    fun `battle wins cannot exceed four strength hearts`() {
        val state = UiState(mode = ScreenMode.BATTLE_MODE, pet = PetState(strengthHearts = 4))
        val after = DigiviceEngine.onKey(state, Key.B, roll = 0)
        assertEquals(PetState.MAX_HEARTS, after.pet.strengthHearts)
    }

    @Test
    fun `lcd state string follows contract v1`() {
        val expected = "v1;mode=HOME_IDLE;selected=-1;age=2;wt=20;hunger=4;strong=4;poop=0;sick=0;sleep=0;call=0;press=none;gauge=0;page=0"
        assertEquals(expected, lcdStateDescription(UiState()))
    }

    @Test
    fun `every mode maps to exactly one highlighted icon`() {
        assertEquals(-1, UiState(mode = ScreenMode.HOME_IDLE).highlightIndex)
        assertEquals(-1, UiState(mode = ScreenMode.CLOCK_VIEW).highlightIndex)
        assertEquals(0, UiState(mode = ScreenMode.STATUS_VIEW).highlightIndex)
        assertEquals(1, UiState(mode = ScreenMode.FEED_ACTION).highlightIndex)
        assertEquals(2, UiState(mode = ScreenMode.TRAIN_GAME).highlightIndex)
        assertEquals(3, UiState(mode = ScreenMode.BATTLE_MODE).highlightIndex)
        assertEquals(4, UiState(mode = ScreenMode.CARE_ACTION, careIndex = 0).highlightIndex)
        assertEquals(5, UiState(mode = ScreenMode.CARE_ACTION, careIndex = 1).highlightIndex)
        assertEquals(6, UiState(mode = ScreenMode.CARE_ACTION, careIndex = 2).highlightIndex)
        assertTrue(UiState(mode = ScreenMode.MENU_SELECT, selectedIndex = 7).highlightIndex == 7)
    }
}
