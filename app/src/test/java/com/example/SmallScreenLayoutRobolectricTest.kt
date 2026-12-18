package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w320dp-h568dp")
class SmallScreenLayoutRobolectricTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun compact_screen_dashboard_and_tool_keyboards_fit_within_bounds() {
        composeTestRule.waitForIdle()

        // No permanent bottom navigation bar
        composeTestRule.onNodeWithTag("bottom_nav_bar").assertDoesNotExist()
        composeTestRule.onNodeWithTag("dashboard_screen").assertIsDisplayed()

        val rootBounds = composeTestRule.onRoot().getBoundsInRoot()
        val grid = composeTestRule.onNodeWithTag("dashboard_grid")
        listOf(
            "dashboard_card_CALCULATOR",
            "dashboard_card_ALGEBRA",
            "dashboard_card_SETS",
            "dashboard_card_REPEATING_DECIMAL",
            "dashboard_card_RATIONALIZE",
        ).forEach { tag ->
            grid.performScrollToNode(hasTestTag(tag))
            val card = composeTestRule.onNodeWithTag(tag)
            card.assertIsDisplayed()
            val b = card.getBoundsInRoot()
            assertTrue("$tag right clipped on 320dp", b.right <= rootBounds.right + 0.5.dp)
            assertTrue("$tag left clipped on 320dp", b.left >= rootBounds.left - 0.5.dp)
        }

        // Open Repeating Decimal on 320x568dp and verify Back button + Convert button fit cleanly
        grid.performScrollToNode(hasTestTag("dashboard_card_REPEATING_DECIMAL"))
        composeTestRule.onNodeWithTag("dashboard_card_REPEATING_DECIMAL").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("back_to_dashboard_button").assertIsDisplayed()
        val convertBounds = composeTestRule.onNodeWithTag("key_convert").getBoundsInRoot()
        assertTrue("Convert button bottom fits in root", convertBounds.bottom <= rootBounds.bottom + 0.5.dp)

        // Return to dashboard and verify Rationalize fits cleanly too
        composeTestRule.onNodeWithTag("back_to_dashboard_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("dashboard_grid").performScrollToNode(hasTestTag("dashboard_card_RATIONALIZE"))
        composeTestRule.onNodeWithTag("dashboard_card_RATIONALIZE").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("back_to_dashboard_button").assertIsDisplayed()
        val ratBounds = composeTestRule.onNodeWithTag("key_rationalize").getBoundsInRoot()
        assertTrue("Rationalize button bottom fits in root", ratBounds.bottom <= rootBounds.bottom + 0.5.dp)
    }
}
