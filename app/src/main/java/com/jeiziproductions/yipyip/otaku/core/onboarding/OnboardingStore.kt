package com.jeiziproductions.yipyip.otaku.core.onboarding

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Local SharedPreferences store for first-launch onboarding progress,
 * completion/skip state, and acknowledged app version for What's New.
 */
class OnboardingStore(context: Context) {

    private val prefs = (context.applicationContext ?: context)
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _state = MutableStateFlow(load())
    val state: StateFlow<OnboardingState> = _state.asStateFlow()

    fun setCurrentStep(step: Int) {
        val clamped = OnboardingLogic.clampStep(step)
        val next = _state.value.copy(currentStep = clamped)
        _state.value = next
        prefs.edit().putInt(KEY_CURRENT_STEP, clamped).apply()
    }

    fun markCompleted(currentVersionName: String) {
        val next = _state.value.copy(
            completed = true,
            skipped = false,
            currentStep = OnboardingLogic.TOTAL_STEPS - 1,
            lastAcknowledgedVersion = currentVersionName.ifBlank { _state.value.lastAcknowledgedVersion }
        )
        _state.value = next
        prefs.edit()
            .putBoolean(KEY_COMPLETED, true)
            .putBoolean(KEY_SKIPPED, false)
            .putInt(KEY_CURRENT_STEP, next.currentStep)
            .apply {
                if (currentVersionName.isNotBlank()) {
                    putString(KEY_LAST_ACK_VERSION, currentVersionName)
                }
            }
            .apply()
    }

    fun markSkipped(currentVersionName: String) {
        val next = _state.value.copy(
            skipped = true,
            currentStep = 0,
            lastAcknowledgedVersion = currentVersionName.ifBlank { _state.value.lastAcknowledgedVersion }
        )
        _state.value = next
        prefs.edit()
            .putBoolean(KEY_SKIPPED, true)
            .putInt(KEY_CURRENT_STEP, 0)
            .apply {
                if (currentVersionName.isNotBlank()) {
                    putString(KEY_LAST_ACK_VERSION, currentVersionName)
                }
            }
            .apply()
    }

    /**
     * Silently grandfathers existing v1.0.0 users so they are never forced into
     * first-launch onboarding, while preserving their ability to reopen it in Settings.
     */
    fun grandfatherExistingUser(currentVersionName: String) {
        if (_state.value.isFinished) return
        val next = _state.value.copy(
            completed = true,
            lastAcknowledgedVersion = _state.value.lastAcknowledgedVersion.ifBlank { currentVersionName }
        )
        _state.value = next
        prefs.edit()
            .putBoolean(KEY_COMPLETED, true)
            .apply {
                if (next.lastAcknowledgedVersion.isNotBlank() && !prefs.contains(KEY_LAST_ACK_VERSION)) {
                    putString(KEY_LAST_ACK_VERSION, next.lastAcknowledgedVersion)
                }
            }
            .apply()
    }

    fun acknowledgeWhatsNew(versionName: String) {
        if (versionName.isBlank()) return
        val next = _state.value.copy(lastAcknowledgedVersion = versionName)
        _state.value = next
        prefs.edit().putString(KEY_LAST_ACK_VERSION, versionName).apply()
    }

    private fun load(): OnboardingState = OnboardingState(
        completed = prefs.getBoolean(KEY_COMPLETED, false),
        skipped = prefs.getBoolean(KEY_SKIPPED, false),
        currentStep = OnboardingLogic.clampStep(prefs.getInt(KEY_CURRENT_STEP, 0)),
        lastAcknowledgedVersion = prefs.getString(KEY_LAST_ACK_VERSION, null).orEmpty()
    )

    companion object {
        private const val PREFS_NAME = "yipyip_otaku_onboarding_prefs"
        private const val KEY_COMPLETED = "onboarding_completed"
        private const val KEY_SKIPPED = "onboarding_skipped"
        private const val KEY_CURRENT_STEP = "onboarding_current_step"
        private const val KEY_LAST_ACK_VERSION = "last_acknowledged_version"
    }
}
