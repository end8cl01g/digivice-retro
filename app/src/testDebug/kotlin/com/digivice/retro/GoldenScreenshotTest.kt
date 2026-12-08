package com.digivice.retro

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.digivice.retro.core.CareIndex
import com.digivice.retro.core.PetState
import com.digivice.retro.core.ScreenMode
import com.digivice.retro.core.UiState
import com.digivice.retro.ui.DigiviceScreen
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode

/**
 * L2 像素基準：6 張參考圖各一張 golden。
 * 錄製：./gradlew recordRoborazziDebug
 * 驗證：./gradlew verifyRoborazziDebug
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class GoldenScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    private fun capture(state: UiState, name: String) {
        compose.setContent {
            DigiviceScreen(
                ui = state,
                onKey = {},
                onPressed = {},
                exposeTestTags = true,
            )
        }
        compose.onRoot().captureRoboImage("src/test/screenshots/$name.png")
    }

    @Test
    fun homeIdle() = capture(UiState(), "home_idle")

    @Test
    fun battleMode() = capture(UiState(mode = ScreenMode.BATTLE_MODE), "battle")

    @Test
    fun statusView() = capture(UiState(mode = ScreenMode.STATUS_VIEW), "status")

    @Test
    fun trainGame() = capture(UiState(mode = ScreenMode.TRAIN_GAME, trainGauge = 7), "train")

    @Test
    fun feedAction() = capture(
        UiState(mode = ScreenMode.FEED_ACTION, pet = PetState(hungerHearts = 3), message = "FEED"),
        "feed",
    )

    @Test
    fun careAction() = capture(
        UiState(
            mode = ScreenMode.CARE_ACTION,
            careIndex = CareIndex.MEDICAL,
            pet = PetState(isSick = true),
            message = "HEAL",
        ),
        "care",
    )

    @Test
    fun menuSelect() = capture(UiState(mode = ScreenMode.MENU_SELECT, selectedIndex = 2), "menu_select")

    @Test
    fun clockView() = capture(UiState(mode = ScreenMode.CLOCK_VIEW, clockText = "12:34"), "clock")

    @Test
    fun keyBPressed() {
        compose.setContent {
            DigiviceScreen(
                ui = UiState(mode = ScreenMode.BATTLE_MODE, pressedKey = com.digivice.retro.core.Key.B),
                onKey = {},
                onPressed = {},
                exposeTestTags = true,
            )
        }
        compose.onNodeWithTag("key-B", useUnmergedTree = true).performTouchInput { down(center) }
        compose.onRoot().captureRoboImage("src/test/screenshots/key_b_pressed.png")
        compose.onNodeWithTag("key-B", useUnmergedTree = true).performTouchInput { up() }
    }
}
