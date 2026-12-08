package com.digivice.retro

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.digivice.retro.core.Clock
import com.digivice.retro.core.DigiviceEngine
import com.digivice.retro.core.FixedClock
import com.digivice.retro.core.Key
import com.digivice.retro.core.PetState
import com.digivice.retro.core.PetTime
import com.digivice.retro.core.SystemWallClock
import com.digivice.retro.core.UiState
import com.digivice.retro.data.PetStore
import com.digivice.retro.testing.TestHooks
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.random.Random
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class DigiviceViewModel(
    private val store: PetStore,
    private val clock: Clock,
    private val hooks: TestHooks,
) : ViewModel() {

    private val random = Random(hooks.seed)
    private val _ui = MutableStateFlow(UiState(pet = hooks.initialState ?: PetState()))
    val ui: StateFlow<UiState> = _ui.asStateFlow()

    init {
        viewModelScope.launch {
            val now = clock.nowMs()
            val stored = hooks.initialState ?: store.state.first()
            val pet = if (stored.lastUpdatedTimestamp <= 0L) {
                stored.copy(lastUpdatedTimestamp = now)
            } else {
                PetTime.advance(stored, stored.lastUpdatedTimestamp, now)
            }
            _ui.update { it.copy(pet = pet) }
            store.save(pet)
            refreshClockText()
            while (true) {
                delay(30_000L)
                advanceToNow()
                refreshClockText()
            }
        }
    }

    fun onKey(key: Key) {
        advanceToNow()
        val roll = random.nextInt(100)
        val next = DigiviceEngine.onKey(_ui.value, key, roll)
        _ui.value = next
        persist(next.pet)
    }

    fun onPressed(key: Key?) {
        _ui.update { it.copy(pressedKey = key) }
    }

    private fun advanceToNow() {
        val current = _ui.value
        val now = clock.nowMs()
        val pet = PetTime.advance(current.pet, current.pet.lastUpdatedTimestamp, now)
        if (pet != current.pet) {
            _ui.value = current.copy(pet = pet)
            persist(pet)
        }
    }

    private fun refreshClockText() {
        val text = SimpleDateFormat("HH:mm", Locale.US).format(Date(clock.nowMs()))
        _ui.update { it.copy(clockText = text) }
    }

    private fun persist(pet: PetState) {
        viewModelScope.launch { store.save(pet) }
    }

    companion object {
        fun factory(context: Context, hooks: TestHooks): ViewModelProvider.Factory =
            viewModelFactory {
                initializer {
                    val clock: Clock = hooks.fakeNowMs?.let(::FixedClock) ?: SystemWallClock
                    DigiviceViewModel(
                        store = PetStore(context.applicationContext),
                        clock = clock,
                        hooks = hooks,
                    )
                }
            }
    }
}
