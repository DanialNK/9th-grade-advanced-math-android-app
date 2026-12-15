package com.example

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.unit.dp
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.AppDatabase
import com.example.data.HistoryModule
import com.example.data.HistoryRepository
import com.example.data.SettingsRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp")
class ExampleRobolectricTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<MainActivity>()

    private lateinit var testDb: AppDatabase

    @Before
    fun setUpDb() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        testDb = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        SettingsRepository(context).setShowAlgebraSteps(false)
    }

    @After
    fun tearDownDb() {
        testDb.close()
    }

    @Test
    fun app_name_is_persian_and_completely_offline() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("ریاضی نهم", context.getString(R.string.app_name))

        val pkgInfo = context.packageManager.getPackageInfo(
            context.packageName,
            PackageManager.GET_PERMISSIONS,
        )
        val permissions = pkgInfo.requestedPermissions?.toSet() ?: emptySet()
        assertFalse(
            "App must remain completely offline with no INTERNET permission",
            Manifest.permission.INTERNET in permissions,
        )
    }

    @Test
    fun bottom_navigation_bar_is_fully_visible_and_not_clipped() {
        composeTestRule.waitForIdle()

        val rootBounds = composeTestRule.onRoot().getBoundsInRoot()
        val navBarNode = composeTestRule.onNodeWithTag("bottom_nav_bar")
        navBarNode.assertIsDisplayed()
        val navBounds = navBarNode.getBoundsInRoot()

        assertTrue(
            "Bottom navigation bar bottom (${navBounds.bottom}) must fit inside root (${rootBounds.bottom})",
            navBounds.bottom <= rootBounds.bottom + 0.5.dp,
        )
        assertTrue(
            "Bottom navigation bar height (${navBounds.bottom - navBounds.top}) must be >= 64dp",
            (navBounds.bottom - navBounds.top) >= 64.dp,
        )

        listOf("nav_CALCULATOR", "nav_ALGEBRA", "nav_SETS").forEach { tag ->
            val itemNode = composeTestRule.onNodeWithTag(tag)
            itemNode.assertIsDisplayed()
            val itemBounds = itemNode.getBoundsInRoot()
            assertTrue("$tag top clipped", itemBounds.top >= navBounds.top - 0.5.dp)
            assertTrue("$tag bottom clipped", itemBounds.bottom <= navBounds.bottom + 0.5.dp)
            assertTrue("$tag height >= 48dp", (itemBounds.bottom - itemBounds.top) >= 48.dp)
        }
    }

    @Test
    fun room_history_repository_persists_and_deletes_correctly() = runTest {
        val repo = HistoryRepository(testDb.historyDao())
        repo.saveEntry(HistoryModule.CALCULATOR, "1/2 + 1/4", "3/4")
        repo.saveEntry(HistoryModule.ALGEBRA, "2x + 5 = 15", "x = 5")

        val all = repo.allHistory.first()
        assertEquals(2, all.size)

        val calcOnly = repo.observeModule(HistoryModule.CALCULATOR).first()
        assertEquals(1, calcOnly.size)
        assertEquals("3/4", calcOnly.first().result)

        repo.deleteEntry(calcOnly.first().id)
        assertEquals(1, repo.allHistory.first().size)

        repo.clearAll()
        assertTrue(repo.allHistory.first().isEmpty())
    }

    @Test
    fun cuj_calculator_fraction_decimal_and_cursor_editing() {
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("key_1").performClick()
        composeTestRule.onNodeWithTag("key_÷").performClick()
        composeTestRule.onNodeWithTag("key_2").performClick()
        composeTestRule.onNodeWithTag("key_+").performClick()
        composeTestRule.onNodeWithTag("key_1").performClick()
        composeTestRule.onNodeWithTag("key_÷").performClick()
        composeTestRule.onNodeWithTag("key_4").performClick()
        composeTestRule.onNodeWithTag("key_calculate").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("calc_result_text").assertTextContains("3/4")

        composeTestRule.onNodeWithTag("calc_mode_decimal").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("calc_result_text").assertTextContains("0.75")

        composeTestRule.onNodeWithTag("key_clear").performClick()
        composeTestRule.onNodeWithTag("key_fraction_template").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("fraction_template_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("key_3").performClick()
        composeTestRule.onNodeWithTag("fraction_denominator_input").performClick()
        composeTestRule.onNodeWithTag("key_5").performClick()
        composeTestRule.onNodeWithTag("fraction_insert_button").performClick()
        composeTestRule.onNodeWithTag("key_calculate").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("calc_result_text").assertTextContains("0.6")

        composeTestRule.onNodeWithTag("calc_mode_fraction").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("calc_result_text").assertTextContains("3/5")

        composeTestRule.onNodeWithTag("key_cursor_left").performClick()
        composeTestRule.onNodeWithTag("key_cursor_left").performClick()
        composeTestRule.onNodeWithTag("key_1").performClick()
        composeTestRule.onNodeWithTag("key_calculate").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("calc_result_text").assertTextContains("31/5")
    }

    @Test
    fun cuj_algebra_steps_toggle_persistence_and_factor_mode() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("nav_ALGEBRA").performClick()
        composeTestRule.waitForIdle()

        // Solve 2x + 5 = 15 with steps disabled initially
        composeTestRule.onNodeWithTag("key_2").performClick()
        composeTestRule.onNodeWithTag("key_var_x").performClick()
        composeTestRule.onNodeWithTag("key_+").performClick()
        composeTestRule.onNodeWithTag("key_5").performClick()
        composeTestRule.onNodeWithTag("key_eq").performClick()
        composeTestRule.onNodeWithTag("key_1").performClick()
        composeTestRule.onNodeWithTag("key_5").performClick()
        composeTestRule.onNodeWithTag("key_solve").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("algebra_result_text").assertTextContains("x = 5")
        composeTestRule.onNodeWithTag("algebra_steps_card").assertDoesNotExist()

        // Enable "نمایش روش حل" -> steps appear immediately and persist locally
        composeTestRule.onNodeWithTag("algebra_show_steps_toggle").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("algebra_steps_card").performScrollTo().assertIsDisplayed()
        assertTrue(SettingsRepository(context).showAlgebraSteps.value)

        // Test factorization mode on x^2 - 9
        composeTestRule.onNodeWithTag("key_clear").performClick()
        composeTestRule.onNodeWithTag("algebra_mode_factor").performClick()
        composeTestRule.onNodeWithTag("key_var_x").performClick()
        composeTestRule.onNodeWithTag("key_sq").performClick()
        composeTestRule.onNodeWithTag("key_−").performClick()
        composeTestRule.onNodeWithTag("key_9").performClick()
        composeTestRule.onNodeWithTag("key_solve").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("algebra_result_text").assertTextContains("(x - 3)(x + 3)")

        // Disable "نمایش روش حل" -> steps hide immediately and persist false
        composeTestRule.onNodeWithTag("algebra_show_steps_toggle").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("algebra_steps_card").assertDoesNotExist()
        assertFalse(SettingsRepository(context).showAlgebraSteps.value)
    }

    @Test
    fun cuj_set_visualizer_and_number_line_smooth_panning_and_history() {
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("nav_SETS").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("domain_chip_INTEGER").performClick()
        composeTestRule.onNodeWithTag("key_−").performClick()
        composeTestRule.onNodeWithTag("key_2").performClick()
        composeTestRule.onNodeWithTag("key_le").performClick()
        composeTestRule.onNodeWithTag("key_var_x").performClick()
        composeTestRule.onNodeWithTag("key_le").performClick()
        composeTestRule.onNodeWithTag("key_2").performClick()
        composeTestRule.onNodeWithTag("key_visualize").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("sets_result_text").assertTextContains("A = {-2, -1, 0, 1, 2}")
        composeTestRule.onNodeWithTag("toggle_keyboard_button").performClick()
        composeTestRule.waitForIdle()

        val canvasNode = composeTestRule.onNodeWithTag("number_line_canvas")
        canvasNode.performScrollTo().assertIsDisplayed()

        // Record initial viewport range from SemanticsProperties.StateDescription
        val initialRangeText = canvasNode.fetchSemanticsNode().config[SemanticsProperties.StateDescription]
        assertNotNull(initialRangeText)
        val (initMin, initMax) = initialRangeText.split("..").map { it.toDouble() }

        // Swipe left pans viewport rightward (higher numbers)
        canvasNode.performTouchInput { swipeLeft() }
        composeTestRule.waitForIdle()
        val afterLeftSwipeText = canvasNode.fetchSemanticsNode().config[SemanticsProperties.StateDescription]
        val (afterLeftMin, afterLeftMax) = afterLeftSwipeText.split("..").map { it.toDouble() }
        assertTrue("Expected swipeLeft to increase viewMin ($initMin -> $afterLeftMin)", afterLeftMin > initMin + 0.5)
        assertEquals(initMax - initMin, afterLeftMax - afterLeftMin, 0.2)

        // Swipe right pans viewport leftward (lower numbers)
        canvasNode.performTouchInput { swipeRight() }
        composeTestRule.waitForIdle()
        val afterRightSwipeText = canvasNode.fetchSemanticsNode().config[SemanticsProperties.StateDescription]
        val (afterRightMin, _) = afterRightSwipeText.split("..").map { it.toDouble() }
        assertTrue("Expected swipeRight to decrease viewMin ($afterLeftMin -> $afterRightMin)", afterRightMin < afterLeftMin - 0.5)

        // Open History sheet
        composeTestRule.onNodeWithTag("open_history_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("history_sheet").assertIsDisplayed()
    }
}
