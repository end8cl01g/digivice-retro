package com.digivice.retro

import com.digivice.retro.core.DigiviceEngine
import com.digivice.retro.core.Key
import com.digivice.retro.core.PetState
import com.digivice.retro.core.PetTime
import com.digivice.retro.core.UiState
import com.digivice.retro.core.lcdStateDescription
import com.digivice.retro.testing.TestHooks
import java.io.File
import kotlin.random.Random
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

/**
 * 冇本機 emulator 之下嘅替代驗證：
 * 直接讀 `.maestro/flows` 內全部 yaml，用同一個 FSM + 同一個種子重播，
 * 逐條 assertVisible regex 對 `lcd-state` 做匹配。
 *
 * 作用：喺推 CI 之前就捉到「flow 寫錯 tap 次數／期望值」。
 */
class FlowMirrorTest {

    private class Step

    @Test
    fun `all maestro flows match the engine`() {
        val dir = File("../.maestro/flows")
        val files = dir.listFiles { f -> f.extension == "yaml" }?.sortedBy { it.name }
            ?: error("找不到 .maestro/flows")
        assertTrue("flow 數量應該 >= 9", files.size >= 9)
        files.forEach { flow ->
            replay(flow)
        }
    }

    private fun replay(file: File) {
        val lines = file.readLines()
        var state = UiState()
        var now = 0L
        var rng = Random(0)
        val rngSeed = 42

        var i = 0
        while (i < lines.size) {
            val line = lines[i]
            when {
                line.trimStart().startsWith("- launchApp") -> {
                    var clearState = false
                    var initial: PetState? = null
                    var newNow = now
                    var seed = rngSeed
                    i++
                    while (i < lines.size && !lines[i].trimStart().startsWith("- ")) {
                        val l = lines[i].trim()
                        if (l.startsWith("clearState:")) clearState = l.endsWith("true")
                        if (l.startsWith("maestro_initial_state:")) {
                            initial = TestHooks.parseInitialState(unquote(l.substringAfter(':')))
                        }
                        if (l.startsWith("maestro_fake_now_ms:")) {
                            newNow = unquote(l.substringAfter(':')).toLong()
                        }
                        if (l.startsWith("maestro_seed:")) {
                            seed = unquote(l.substringAfter(':')).toInt()
                        }
                        i++
                    }
                    if (clearState) {
                        state = UiState(pet = initial ?: PetState())
                        now = newNow
                    } else if (newNow != now) {
                        state = state.copy(pet = PetTime.advance(state.pet, state.pet.lastUpdatedTimestamp, newNow))
                        now = newNow
                    } else if (initial != null) {
                        state = state.copy(pet = initial)
                    }
                    // 程序重啟：VM 一定由 HOME_IDLE 開始
                    state = state.copy(
                        mode = com.digivice.retro.core.ScreenMode.HOME_IDLE,
                        selectedIndex = -1,
                        trainGauge = 0,
                        message = null,
                    )
                    rng = Random(seed)
                    continue
                }

                line.trimStart().startsWith("- stopApp") -> {
                    i++
                    continue
                }

                line.trimStart().startsWith("- tapOn") -> {
                    i++
                    var id = ""
                    while (i < lines.size && !lines[i].trimStart().startsWith("- ") && !lines[i].contains("---")) {
                        val l = lines[i].trim()
                        if (l.startsWith("id:")) id = unquote(l.substringAfter(':'))
                        i++
                    }
                    val key = when (id) {
                        "key-A" -> Key.A
                        "key-B" -> Key.B
                        "key-C" -> Key.C
                        else -> error("${file.name}: 未知 selector '$id'")
                    }
                    state = state.copy(pet = advanceTo(state.pet, now))
                    state = DigiviceEngine.onKey(state, key, rng.nextInt(100))
                    continue
                }

                line.trimStart().startsWith("- assertVisible") -> {
                    i++
                    var text: String? = null
                    while (i < lines.size && !lines[i].trimStart().startsWith("- ") && !lines[i].contains("---")) {
                        val l = lines[i].trim()
                        if (l.startsWith("text:")) text = unquote(l.substringAfter(':'))
                        i++
                    }
                    text?.let {
                        val actual = lcdStateDescription(state)
                        val ok = Regex(it).containsMatchIn(actual)
                        if (!ok) {
                            fail("${file.name}: 期望 /$it/ 但實際 = $actual")
                        }
                    }
                    continue
                }

                else -> i++
            }
        }
    }

    private fun advanceTo(pet: PetState, now: Long): PetState =
        if (now <= 0L) pet else PetTime.advance(pet, pet.lastUpdatedTimestamp, now)

    private fun unquote(raw: String): String =
        raw.trim().removePrefix("\"").removeSuffix("\"")
}
