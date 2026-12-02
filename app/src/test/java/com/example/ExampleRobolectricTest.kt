package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.AppDatabase
import com.example.data.HistoryModule
import com.example.data.HistoryRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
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
    }

    @After
    fun tearDownDb() {
        testDb.close()
    }

    @Test
    fun app_name_is_persian() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("ریاضی نهم", context.getString(R.string.app_name))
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

        // Enter 1/2 + 1/4 via custom math keyboard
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

        // Switch to Decimal mode
        composeTestRule.onNodeWithTag("calc_mode_decimal").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("calc_result_text").assertTextContains("0.75")

        // Test Fraction Builder template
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

        // Display mode is still DECIMAL from earlier step -> 3/5 = 0.6
        composeTestRule.onNodeWithTag("calc_result_text").assertTextContains("0.6")

        // Switch back to FRACTION mode -> 3/5
        composeTestRule.onNodeWithTag("calc_mode_fraction").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("calc_result_text").assertTextContains("3/5")

        // Verify cursor movement & middle editing: move cursor left 2 chars ("3|/5") -> insert "1" => "31/5"
        composeTestRule.onNodeWithTag("key_cursor_left").performClick()
        composeTestRule.onNodeWithTag("key_cursor_left").performClick()
        composeTestRule.onNodeWithTag("key_1").performClick()
        composeTestRule.onNodeWithTag("key_calculate").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("calc_result_text").assertTextContains("31/5")
    }

    @Test
    fun cuj_algebra_solver_and_set_visualizer_and_history() {
        composeTestRule.waitForIdle()

        // Switch to Algebra module and solve 2x + 5 = 15
        composeTestRule.onNodeWithTag("nav_ALGEBRA").performClick()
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

        // Switch to Set Visualizer and test integer discrete domain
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
        composeTestRule.onNodeWithTag("number_line_canvas").performScrollTo().assertIsDisplayed()

        // Toggle keyboard off to inspect full number line, then open History sheet
        composeTestRule.onNodeWithTag("toggle_keyboard_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("number_line_canvas").assertIsDisplayed()

        composeTestRule.onNodeWithTag("open_history_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("history_sheet").assertIsDisplayed()
    }
}
