package com.digivice.retro

import com.digivice.retro.core.PetState
import com.digivice.retro.core.PetTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PetTimeTest {

    private val start = 1_700_000_000_000L

    @Test
    fun `less than one hour does nothing but refresh timestamp`() {
        val pet = PetState(lastUpdatedTimestamp = start)
        val after = PetTime.advance(pet, start, start + 59 * 60_000L)
        assertEquals(pet.copy(lastUpdatedTimestamp = start + 59 * 60_000L), after)
    }

    @Test
    fun `eight hours drains hunger and adds poop`() {
        val pet = PetState(hungerHearts = 4, poopCount = 0, weightGrams = 20, lastUpdatedTimestamp = start)
        val after = PetTime.advance(pet, start, start + 8 * PetTime.HOUR_MS)
        assertEquals(0, after.hungerHearts)
        assertEquals(4, after.poopCount)
        assertEquals(18, after.weightGrams)
        assertTrue(after.callAlertActive)
        assertFalse(after.isSick)
    }

    @Test
    fun `sixteen hours makes the pet sick at max poop`() {
        val pet = PetState(hungerHearts = 4, poopCount = 0, lastUpdatedTimestamp = start)
        val after = PetTime.advance(pet, start, start + 16 * PetTime.HOUR_MS)
        assertEquals(PetState.MAX_POOP, after.poopCount)
        assertTrue(after.isSick)
    }

    @Test
    fun `poop never exceeds the maximum`() {
        val pet = PetState(poopCount = 7, lastUpdatedTimestamp = start)
        val after = PetTime.advance(pet, start, start + 100 * PetTime.HOUR_MS)
        assertEquals(PetState.MAX_POOP, after.poopCount)
    }

    @Test
    fun `weight never drops below the ten gram floor`() {
        val pet = PetState(weightGrams = 12, lastUpdatedTimestamp = start)
        val after = PetTime.advance(pet, start, start + 72 * PetTime.HOUR_MS)
        assertEquals(PetState.MIN_WEIGHT_GRAMS, after.weightGrams)
    }

    @Test
    fun `age increases once per full day`() {
        val pet = PetState(age = 2, lastUpdatedTimestamp = start)
        val after = PetTime.advance(pet, start, start + 48 * PetTime.HOUR_MS)
        assertEquals(4, after.age)
    }

    @Test
    fun `missing timestamp is treated as first launch`() {
        val pet = PetState(lastUpdatedTimestamp = 0L)
        val after = PetTime.advance(pet, 0L, start + 100 * PetTime.HOUR_MS)
        assertEquals(pet.copy(lastUpdatedTimestamp = start + 100 * PetTime.HOUR_MS), after)
    }
}
