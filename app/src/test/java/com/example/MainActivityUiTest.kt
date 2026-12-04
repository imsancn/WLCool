package com.example

import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp-xxhdpi")
class MainActivityUiTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    private fun pumpFrames(count: Int = 10, stepMs: Long = 60L) {
        repeat(count) {
            composeRule.mainClock.advanceTimeBy(stepMs)
        }
    }

    @Test
    fun `all six bottom navigation tabs render cleanly without crash`() {
        composeRule.mainClock.autoAdvance = false
        pumpFrames(10)

        // Default tab 0: Arena + global autopilot bar
        composeRule.onNodeWithTag("autopilot_pulse_bar").assertIsDisplayed()
        composeRule.onNodeWithTag("firebase_ai_notice_banner").assertIsDisplayed()

        // Navigate across all remaining tabs
        val navTags = listOf(
            "nav_bestiary",
            "nav_breeding",
            "nav_formation",
            "nav_expedition",
            "nav_collection",
            "nav_arena"
        )
        navTags.forEach { tag ->
            composeRule.onNodeWithTag(tag).performClick()
            pumpFrames(10)
        }

        composeRule.onNodeWithTag("firebase_ai_notice_banner").assertIsDisplayed()
    }

    @Test
    fun `bestiary supports english element search and opens spirit detail sheet`() {
        composeRule.mainClock.autoAdvance = false
        pumpFrames(10)

        composeRule.onNodeWithTag("nav_bestiary").performClick()
        pumpFrames(12)

        composeRule.onNodeWithTag("search_spirit_input").performTextInput("fire")
        pumpFrames(10)

        // Zhuque (FIRE) should match 'fire', while Yinglong (WATER) should be filtered out
        assertTrue(
            "Expected Zhuque card to be present when searching 'fire'",
            composeRule.onAllNodesWithTag("spirit_card_zhuque").fetchSemanticsNodes().isNotEmpty()
        )
        assertTrue(
            "Expected Yinglong (WATER) to be filtered out when searching 'fire'",
            composeRule.onAllNodesWithTag("spirit_card_yinglong").fetchSemanticsNodes().isEmpty()
        )

        // Open Zhuque detail bottom sheet
        composeRule.onNode(hasTestTag("spirit_card_zhuque")).performClick()
        pumpFrames(12)
        assertTrue(
            "SpiritDetailBottomSheet hero scroll should render for Zhuque",
            composeRule.onAllNodesWithTag("shanhai_hero_scroll_zhuque").fetchSemanticsNodes().isNotEmpty()
        )
    }

    @Test
    fun `spirit detail 3D showcase controls toggle zoom spotlight mutation and reset cleanly`() {
        composeRule.mainClock.autoAdvance = false
        pumpFrames(10)

        composeRule.onNodeWithTag("nav_bestiary").performClick()
        pumpFrames(12)

        composeRule.onNodeWithTag("search_spirit_input").performTextInput("zhuque")
        pumpFrames(10)

        composeRule.onNode(hasTestTag("spirit_card_zhuque")).performClick()
        pumpFrames(14)

        val buttonRoleMatcher = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button)
        composeRule.onNodeWithTag("shanhai_hero_scroll_zhuque").assertExists()

        composeRule.onNodeWithTag("btn_3d_zoom")
            .assertExists()
            .assert(buttonRoleMatcher)
            .assertTextContains("1.0x", substring = true)
            .performSemanticsAction(SemanticsActions.OnClick)
        pumpFrames(8)
        composeRule.onNodeWithTag("btn_3d_zoom").assertTextContains("1.45x", substring = true)

        composeRule.onNodeWithTag("btn_3d_autospin")
            .assert(buttonRoleMatcher)
            .performSemanticsAction(SemanticsActions.OnClick)
        composeRule.onNodeWithTag("btn_3d_spotlight")
            .assert(buttonRoleMatcher)
            .performSemanticsAction(SemanticsActions.OnClick)
        composeRule.onNodeWithTag("btn_toggle_mutated_preview")
            .assert(buttonRoleMatcher)
            .assertTextContains("鉴赏异化法相", substring = true)
            .performSemanticsAction(SemanticsActions.OnClick)
        pumpFrames(8)

        composeRule.onNodeWithTag("btn_toggle_mutated_preview")
            .assertTextContains("切换原典真身", substring = true)
        composeRule.onNodeWithText("《异化典藏版手办》").assertExists()

        composeRule.onNodeWithTag("btn_3d_reset")
            .assert(buttonRoleMatcher)
            .performSemanticsAction(SemanticsActions.OnClick)
        pumpFrames(8)
        composeRule.onNodeWithTag("btn_3d_zoom").assertTextContains("1.0x", substring = true)
    }

    @Test
    fun `formation screen renders 3D compass and auto-formation lock toggle works`() {
        composeRule.mainClock.autoAdvance = false
        pumpFrames(10)

        composeRule.onNodeWithTag("nav_formation").performClick()
        pumpFrames(12)

        composeRule.onNodeWithTag("btn_toggle_auto_formation").performScrollTo().assertIsDisplayed().performClick()
        pumpFrames(6)
        composeRule.onNodeWithTag("formation_3d_compass_stage").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `breeding screen displays five-element generation resonance rate and swaps parents cleanly`() {
        composeRule.mainClock.autoAdvance = false
        pumpFrames(12)

        composeRule.onNodeWithTag("nav_breeding").performClick()
        pumpFrames(10)

        // Pick Yinglong (WATER) for Slot A via ModalBottomSheet
        composeRule.onNodeWithTag("parent_slot_a").performClick()
        pumpFrames(12)
        composeRule.onNodeWithTag("picker_spirit_yinglong")
            .assertExists()
            .performSemanticsAction(SemanticsActions.OnClick)
        pumpFrames(10)

        // Pick Qingluan (WOOD) for Slot B via ModalBottomSheet
        composeRule.onNodeWithTag("parent_slot_b").performClick()
        pumpFrames(12)
        composeRule.onNodeWithTag("picker_spirit_qingluan")
            .assertExists()
            .performSemanticsAction(SemanticsActions.OnClick)
        pumpFrames(10)

        // Verify 水木相生 resonance preview and live mutation percentage (10 base + 40 帝流浆 + 15 水木相生 = 65%)
        composeRule.onNodeWithTag("breeding_resonance_card").assertExists()
        composeRule.onNodeWithText("【水木相生（生机浩瀚）】").assertExists()
        composeRule.onNodeWithText("预计异化率 65%").assertExists()

        // Swap parents and verify slots exchanged while symmetric resonance stays active
        composeRule.onNodeWithTag("parent_slot_a").assertTextContains("应龙神君", substring = true)
        composeRule.onNodeWithTag("btn_swap_breeding_parents").performClick()
        pumpFrames(6)
        composeRule.onNodeWithTag("parent_slot_a").assertTextContains("青鸾仙鸟", substring = true)
        composeRule.onNodeWithTag("parent_slot_b").assertTextContains("应龙神君", substring = true)
        composeRule.onNodeWithText("【水木相生（生机浩瀚）】").assertExists()
    }
}
