package com.example.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Fully offline local settings repository backed by Android SharedPreferences.
 */
class SettingsRepository(context: Context? = null) {
    private val prefs = context?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _showAlgebraSteps = MutableStateFlow(
        prefs?.getBoolean(KEY_SHOW_ALGEBRA_STEPS, false) ?: false
    )
    val showAlgebraSteps: StateFlow<Boolean> = _showAlgebraSteps.asStateFlow()

    private val _showRepeatingSteps = MutableStateFlow(
        prefs?.getBoolean(KEY_SHOW_REPEATING_STEPS, false) ?: false
    )
    val showRepeatingSteps: StateFlow<Boolean> = _showRepeatingSteps.asStateFlow()

    private val _showRationalizeSteps = MutableStateFlow(
        prefs?.getBoolean(KEY_SHOW_RATIONALIZE_STEPS, false) ?: false
    )
    val showRationalizeSteps: StateFlow<Boolean> = _showRationalizeSteps.asStateFlow()

    fun setShowAlgebraSteps(enabled: Boolean) {
        _showAlgebraSteps.value = enabled
        prefs?.edit()?.putBoolean(KEY_SHOW_ALGEBRA_STEPS, enabled)?.apply()
    }

    fun setShowRepeatingSteps(enabled: Boolean) {
        _showRepeatingSteps.value = enabled
        prefs?.edit()?.putBoolean(KEY_SHOW_REPEATING_STEPS, enabled)?.apply()
    }

    fun setShowRationalizeSteps(enabled: Boolean) {
        _showRationalizeSteps.value = enabled
        prefs?.edit()?.putBoolean(KEY_SHOW_RATIONALIZE_STEPS, enabled)?.apply()
    }

    companion object {
        private const val PREFS_NAME = "riazi_nohom_settings"
        private const val KEY_SHOW_ALGEBRA_STEPS = "show_algebra_steps"
        private const val KEY_SHOW_REPEATING_STEPS = "show_repeating_steps"
        private const val KEY_SHOW_RATIONALIZE_STEPS = "show_rationalize_steps"
    }
}
