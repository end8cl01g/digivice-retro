package com.digivice.retro

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.printToString
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.digivice.retro.core.CareIndex
import com.digivice.retro.core.ScreenMode
import com.digivice.retro.core.UiState
import com.digivice.retro.ui.DigiviceScreen
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode

/**
 * L1 語意契約測試：Maestro 用嘅每一個 selector 都必須存在。
 * 呢個測試唔需要 emulator，係「冇本機 emulator」之下嘅第一道閘。
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SemanticsContractTest {

    @get:Rule
    val compose = createComposeRule()

    private fun render(state: UiState) {
        compose.setContent {
            DigiviceScreen(
                ui = state,
                onKey = {},
                onPressed = {},
                exposeTestTags = true,
            )
        }
    }

    private fun lcdDescription(): String =
        compose.onNodeWithTag("lcd-state", useUnmergedTree = true)
            .fetchSemanticsNode()
            .config[SemanticsProperties.ContentDescription]
            .joinToString(";")

    @Test
    fun homeModeExposesEveryContractSelector() {
        render(UiState())
        for (index in 0..7) {
            compose.onNodeWithTag("icon-$index", useUnmergedTree = true).assertExists()
        }
        for (key in listOf("A", "B", "C")) {
            compose.onNodeWithTag("key-$key", useUnmergedTree = true).assertExists()
        }
        compose.onNodeWithTag("lcd-state", useUnmergedTree = true).assertExists()
    }

    @Test
    fun lcdStateMatchesContractV1Exactly() {
        render(UiState())
        assertEquals(
            "v1;mode=HOME_IDLE;selected=-1;age=2;wt=20;hunger=4;strong=4;poop=0;sick=0;sleep=0;call=0;press=none;gauge=0;page=0",
            lcdDescription(),
        )
    }

    @Test
    fun statusViewHighlightsScaleIcon() {
        render(UiState(mode = ScreenMode.STATUS_VIEW))
        val description = lcdDescription()
        assertTrue(description.contains("mode=STATUS_VIEW"))
        assertTrue(description.contains("selected=0"))
    }

    @Test
    fun feedViewHighlightsMeatIcon() {
        render(UiState(mode = ScreenMode.FEED_ACTION))
        val description = lcdDescription()
        assertTrue(description.contains("mode=FEED_ACTION"))
        assertTrue(description.contains("selected=1"))
    }

    @Test
    fun trainViewHighlightsDumbbellIcon() {
        render(UiState(mode = ScreenMode.TRAIN_GAME))
        val description = lcdDescription()
        assertTrue(description.contains("mode=TRAIN_GAME"))
        assertTrue(description.contains("selected=2"))
    }

    @Test
    fun battleViewHighlightsSwordsIcon() {
        render(UiState(mode = ScreenMode.BATTLE_MODE))
        val description = lcdDescription()
        assertTrue(description.contains("mode=BATTLE_MODE"))
        assertTrue(description.contains("selected=3"))
    }

    @Test
    fun careViewHighlightsEachCareIcon() {
        render(UiState(mode = ScreenMode.CARE_ACTION, careIndex = CareIndex.CLEAN))
        assertTrue(lcdDescription().contains("selected=4"))
    }

    @Test
    fun careLightHighlightsBulbIcon() {
        render(UiState(mode = ScreenMode.CARE_ACTION, careIndex = CareIndex.LIGHT))
        assertTrue(lcdDescription().contains("selected=5"))
    }

    @Test
    fun careMedicalHighlightsFirstAidIcon() {
        render(UiState(mode = ScreenMode.CARE_ACTION, careIndex = CareIndex.MEDICAL))
        assertTrue(lcdDescription().contains("selected=6"))
    }

    @Test
    fun menuSelectHighlightsCursor() {
        render(UiState(mode = ScreenMode.MENU_SELECT, selectedIndex = 7))
        val description = lcdDescription()
        assertTrue(description.contains("mode=MENU_SELECT"))
        assertTrue(description.contains("selected=7"))
    }

    @Test
    fun dumpsSemanticsTreeForCiArtifact() {
        render(UiState(mode = ScreenMode.STATUS_VIEW))
        val tree = compose.onRoot(useUnmergedTree = true).printToString()
        val output = File("build/reports/semantics-tree.txt")
        output.parentFile?.mkdirs()
        output.writeText(tree)
        assertTrue(output.length() > 0)
    }
}
