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
import androidx.compose.ui.test.onNodeWithText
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
import kotlin.math.abs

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
        SettingsRepository(context).apply {
            setShowAlgebraSteps(false)
            setShowRepeatingSteps(false)
            setShowRationalizeSteps(false)
        }
    }

    @After
    fun tearDownDb() {
        testDb.close()
    }

    @Test
    fun app_name_is_emom_and_completely_offline() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("EMOM", context.getString(R.string.app_name))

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
    fun dashboard_launches_directly_with_five_square_cards_and_no_bottom_navigation() {
        composeTestRule.waitForIdle()

        // Permanent bottom navigation bar must be completely removed
        composeTestRule.onNodeWithTag("bottom_nav_bar").assertDoesNotExist()
        composeTestRule.onNodeWithTag("dashboard_screen").assertIsDisplayed()
        // No Settings section/card on dashboard
        composeTestRule.onNodeWithText("تنظیمات").assertDoesNotExist()

        val rootBounds = composeTestRule.onRoot().getBoundsInRoot()
        listOf(
            "dashboard_card_CALCULATOR",
            "dashboard_card_ALGEBRA",
            "dashboard_card_SETS",
            "dashboard_card_REPEATING_DECIMAL",
            "dashboard_card_RATIONALIZE",
        ).forEach { tag ->
            val card = composeTestRule.onNodeWithTag(tag)
            card.performScrollTo().assertIsDisplayed()
            val b = card.getBoundsInRoot()
            val width = (b.right - b.left).value
            val height = (b.bottom - b.top).value
            assertTrue("$tag should be square (w=$width, h=$height)", abs(width - height) <= 2f)
            assertTrue("$tag right edge within root", b.right <= rootBounds.right + 0.5.dp)
            assertTrue("$tag left edge within root", b.left >= rootBounds.left - 0.5.dp)
        }
    }

    @Test
    fun back_to_dashboard_navigation_preserves_module_state() {
        composeTestRule.waitForIdle()

        // Enter Calculator, type 42, navigate back to dashboard
        composeTestRule.onNodeWithTag("dashboard_card_CALCULATOR").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("back_to_dashboard_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("key_4").performClick()
        composeTestRule.onNodeWithTag("key_2").performClick()
        composeTestRule.onNodeWithTag("key_calculate").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("calc_result_text").assertTextContains("42")

        composeTestRule.onNodeWithTag("back_to_dashboard_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("dashboard_screen").assertIsDisplayed()

        // Re-open Calculator and verify state was preserved
        composeTestRule.onNodeWithTag("dashboard_card_CALCULATOR").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("calc_result_text").assertTextContains("42")
    }

    @Test
    fun room_history_repository_persists_all_five_modules() = runTest {
        val repo = HistoryRepository(testDb.historyDao())
        repo.saveEntry(HistoryModule.CALCULATOR, "1/2 + 1/4", "3/4")
        repo.saveEntry(HistoryModule.ALGEBRA, "2x + 5 = 15", "x = 5")
        repo.saveEntry(HistoryModule.SET_VISUALIZER, "{x ∈ ℤ | -1 ≤ x ≤ 1}", "{-1, 0, 1}")
        repo.saveEntry(HistoryModule.REPEATING_DECIMAL, "0.1(6)", "1/6")
        repo.saveEntry(HistoryModule.RATIONALIZE, "1 / √(2)", "√2 / 2")

        assertEquals(5, repo.allHistory.first().size)

        val repOnly = repo.observeModule(HistoryModule.REPEATING_DECIMAL).first()
        assertEquals(1, repOnly.size)
        assertEquals("1/6", repOnly.first().result)

        val ratOnly = repo.observeModule(HistoryModule.RATIONALIZE).first()
        assertEquals(1, ratOnly.size)
        assertEquals("√2 / 2", ratOnly.first().result)

        repo.deleteEntry(repOnly.first().id)
        assertEquals(4, repo.allHistory.first().size)

        repo.clearAll()
        assertTrue(repo.allHistory.first().isEmpty())
    }

    @Test
    fun cuj_calculator_fraction_decimal_and_cursor_editing() {
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("dashboard_card_CALCULATOR").performClick()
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

        composeTestRule.onNodeWithTag("dashboard_card_ALGEBRA").performClick()
        composeTestRule.waitForIdle()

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

        composeTestRule.onNodeWithTag("algebra_show_steps_toggle").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("algebra_steps_card").performScrollTo().assertIsDisplayed()
        assertTrue(SettingsRepository(context).showAlgebraSteps.value)

        composeTestRule.onNodeWithTag("key_clear").performClick()
        composeTestRule.onNodeWithTag("algebra_mode_factor").performClick()
        composeTestRule.onNodeWithTag("key_var_x").performClick()
        composeTestRule.onNodeWithTag("key_sq").performClick()
        composeTestRule.onNodeWithTag("key_−").performClick()
        composeTestRule.onNodeWithTag("key_9").performClick()
        composeTestRule.onNodeWithTag("key_solve").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("algebra_result_text").assertTextContains("(x - 3)(x + 3)")

        composeTestRule.onNodeWithTag("algebra_show_steps_toggle").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("algebra_steps_card").assertDoesNotExist()
        assertFalse(SettingsRepository(context).showAlgebraSteps.value)
    }

    @Test
    fun cuj_set_visualizer_and_number_line_smooth_panning_and_history() {
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("dashboard_card_SETS").performClick()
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

        val initialRangeText = canvasNode.fetchSemanticsNode().config[SemanticsProperties.StateDescription]
        assertNotNull(initialRangeText)
        val (initMin, initMax) = initialRangeText.split("..").map { it.toDouble() }

        canvasNode.performTouchInput { swipeLeft() }
        composeTestRule.waitForIdle()
        val afterLeftSwipeText = canvasNode.fetchSemanticsNode().config[SemanticsProperties.StateDescription]
        val (afterLeftMin, afterLeftMax) = afterLeftSwipeText.split("..").map { it.toDouble() }
        assertTrue("Expected swipeLeft to increase viewMin ($initMin -> $afterLeftMin)", afterLeftMin > initMin + 0.5)
        assertEquals(initMax - initMin, afterLeftMax - afterLeftMin, 0.2)

        canvasNode.performTouchInput { swipeRight() }
        composeTestRule.waitForIdle()
        val afterRightSwipeText = canvasNode.fetchSemanticsNode().config[SemanticsProperties.StateDescription]
        val (afterRightMin, _) = afterRightSwipeText.split("..").map { it.toDouble() }
        assertTrue("Expected swipeRight to decrease viewMin ($afterLeftMin -> $afterRightMin)", afterRightMin < afterLeftMin - 0.5)

        composeTestRule.onNodeWithTag("open_history_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("history_sheet").assertIsDisplayed()
    }

    @Test
    fun cuj_repeating_decimal_to_fraction_and_steps() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("dashboard_card_REPEATING_DECIMAL").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("back_to_dashboard_button").assertIsDisplayed()

        // Enter 0.1(6): switch to Non-Repeating, type 1, switch to Repeating, type 6
        composeTestRule.onNodeWithTag("repeating_nonrep_input").performClick()
        composeTestRule.onNodeWithTag("key_1").performClick()
        composeTestRule.onNodeWithTag("key_repeating_next").performClick()
        composeTestRule.onNodeWithTag("key_6").performClick()
        composeTestRule.onNodeWithTag("key_convert").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("repeating_result_text").assertTextContains("1/6")
        composeTestRule.onNodeWithTag("repeating_steps_card").assertDoesNotExist()

        // Enable steps toggle -> 6-step solution appears and persists
        composeTestRule.onNodeWithTag("repeating_show_steps_toggle").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("repeating_steps_card").performScrollTo().assertIsDisplayed()
        assertTrue(SettingsRepository(context).showRepeatingSteps.value)

        // Scroll back up to quick example chips and load -1.25(45)
        composeTestRule.onNodeWithTag("repeating_mode_segmented").performScrollTo()
        composeTestRule.onNodeWithTag("repeating_example_3").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("repeating_result_text").assertTextContains("-69/55")
    }

    @Test
    fun cuj_rationalize_denominator_and_steps() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("dashboard_card_RATIONALIZE").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("back_to_dashboard_button").assertIsDisplayed()

        // Enter 1 in numerator, switch to denominator, enter 2 + √(3)
        composeTestRule.onNodeWithTag("rationalize_numerator_input").performClick()
        composeTestRule.onNodeWithTag("key_1").performClick()
        composeTestRule.onNodeWithTag("key_rationalize_switch").performClick()
        composeTestRule.onNodeWithTag("key_2").performClick()
        composeTestRule.onNodeWithTag("key_+").performClick()
        composeTestRule.onNodeWithTag("key_sqrt").performClick()
        composeTestRule.onNodeWithTag("key_3").performClick()
        composeTestRule.onNodeWithTag("key_rationalize").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("rationalize_result_text").assertTextContains("2 - √3")
        composeTestRule.onNodeWithTag("rationalize_steps_card").assertDoesNotExist()

        // Enable steps toggle -> step breakdown appears and persists
        composeTestRule.onNodeWithTag("rationalize_show_steps_toggle").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("rationalize_steps_card").performScrollTo().assertIsDisplayed()
        assertTrue(SettingsRepository(context).showRationalizeSteps.value)

        // Scroll back up to quick example chips and load 1 / (√5 - √2)
        composeTestRule.onNodeWithTag("rationalize_numerator_input").performScrollTo()
        composeTestRule.onNodeWithTag("rationalize_example_2").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("rationalize_result_text").assertTextContains("(√2 + √5) / 3")
    }
}
