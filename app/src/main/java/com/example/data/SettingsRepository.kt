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

    fun setShowAlgebraSteps(enabled: Boolean) {
        _showAlgebraSteps.value = enabled
        prefs?.edit()?.putBoolean(KEY_SHOW_ALGEBRA_STEPS, enabled)?.apply()
    }

    companion object {
        private const val PREFS_NAME = "riazi_nohom_settings"
        private const val KEY_SHOW_ALGEBRA_STEPS = "show_algebra_steps"
    }
}
