package com.digivice.retro.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.digivice.retro.core.PetState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.petDataStore: DataStore<Preferences> by preferencesDataStore(name = "digivice_pet")

class PetStore(private val context: Context) {

    val state: Flow<PetState> = context.petDataStore.data.map { it.toPetState() }

    suspend fun save(pet: PetState) {
        context.petDataStore.edit { it.writePet(pet) }
    }

    private object Keys {
        val species = stringPreferencesKey("speciesId")
        val age = intPreferencesKey("age")
        val weight = intPreferencesKey("weightGrams")
        val hunger = intPreferencesKey("hungerHearts")
        val strength = intPreferencesKey("strengthHearts")
        val poop = intPreferencesKey("poopCount")
        val sick = booleanPreferencesKey("isSick")
        val sleeping = booleanPreferencesKey("isSleeping")
        val call = booleanPreferencesKey("callAlertActive")
        val wins = intPreferencesKey("battleWins")
        val losses = intPreferencesKey("battleLosses")
        val updated = longPreferencesKey("lastUpdatedTimestamp")
    }

    private fun Preferences.toPetState(): PetState {
        val defaults = PetState()
        return PetState(
            speciesId = this[Keys.species] ?: defaults.speciesId,
            age = this[Keys.age] ?: defaults.age,
            weightGrams = this[Keys.weight] ?: defaults.weightGrams,
            hungerHearts = this[Keys.hunger] ?: defaults.hungerHearts,
            strengthHearts = this[Keys.strength] ?: defaults.strengthHearts,
            poopCount = this[Keys.poop] ?: defaults.poopCount,
            isSick = this[Keys.sick] ?: defaults.isSick,
            isSleeping = this[Keys.sleeping] ?: defaults.isSleeping,
            callAlertActive = this[Keys.call] ?: defaults.callAlertActive,
            battleWins = this[Keys.wins] ?: defaults.battleWins,
            battleLosses = this[Keys.losses] ?: defaults.battleLosses,
            lastUpdatedTimestamp = this[Keys.updated] ?: defaults.lastUpdatedTimestamp,
        )
    }

    private fun androidx.datastore.preferences.core.MutablePreferences.writePet(pet: PetState) {
        this[Keys.species] = pet.speciesId
        this[Keys.age] = pet.age
        this[Keys.weight] = pet.weightGrams
        this[Keys.hunger] = pet.hungerHearts
        this[Keys.strength] = pet.strengthHearts
        this[Keys.poop] = pet.poopCount
        this[Keys.sick] = pet.isSick
        this[Keys.sleeping] = pet.isSleeping
        this[Keys.call] = pet.callAlertActive
        this[Keys.wins] = pet.battleWins
        this[Keys.losses] = pet.battleLosses
        this[Keys.updated] = pet.lastUpdatedTimestamp
    }
}
