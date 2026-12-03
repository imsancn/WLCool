package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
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
    fun `formation screen renders 3D compass and auto-formation lock toggle works`() {
        composeRule.mainClock.autoAdvance = false
        pumpFrames(10)

        composeRule.onNodeWithTag("nav_formation").performClick()
        pumpFrames(12)

        composeRule.onNodeWithTag("btn_toggle_auto_formation").performScrollTo().assertIsDisplayed().performClick()
        pumpFrames(6)
        composeRule.onNodeWithTag("formation_3d_compass_stage").performScrollTo().assertIsDisplayed()
    }
}
