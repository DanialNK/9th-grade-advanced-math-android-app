package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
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
    fun compact_screen_bottom_nav_bar_not_clipped_and_above_root_bottom() {
        composeTestRule.waitForIdle()

        val rootBounds = composeTestRule.onRoot().getBoundsInRoot()
        val navBarNode = composeTestRule.onNodeWithTag("bottom_nav_bar")
        navBarNode.assertIsDisplayed()
        val navBounds = navBarNode.getBoundsInRoot()

        assertTrue(
            "On compact 320x568dp screen, bottom nav bar bottom (${navBounds.bottom}) must fit within root (${rootBounds.bottom})",
            navBounds.bottom <= rootBounds.bottom + 0.5.dp,
        )
        listOf("nav_CALCULATOR", "nav_ALGEBRA", "nav_SETS").forEach { tag ->
            val itemNode = composeTestRule.onNodeWithTag(tag)
            itemNode.assertIsDisplayed()
            val b = itemNode.getBoundsInRoot()
            assertTrue("$tag clipped at bottom on small screen", b.bottom <= navBounds.bottom + 0.5.dp)
            assertTrue("$tag height >= 48dp", (b.bottom - b.top) >= 48.dp)
        }
    }
}
