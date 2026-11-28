package com.stopscroll.app.ui.onboarding

import android.app.admin.DevicePolicyManager
import android.content.Context
import android.content.Intent
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.stopscroll.app.data.preferences.PreferencesManager
import com.stopscroll.app.domain.models.InstalledApp
import com.stopscroll.app.domain.repository.UsageRepository
import com.stopscroll.app.services.admin.StopScrollDeviceAdminReceiver
import com.stopscroll.app.utils.AppUtils
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class PermissionStates(
    val hasUsageAccess: Boolean = false,
    val hasAccessibility: Boolean = false,
    val hasDeviceAdmin: Boolean = false
) {
    val allGranted: Boolean get() = hasUsageAccess && hasAccessibility && hasDeviceAdmin
}

@HiltViewModel
class OnboardingViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val preferencesManager: PreferencesManager,
    private val repository: UsageRepository
) : ViewModel() {

    private val _currentStep = MutableStateFlow(0)
    val currentStep: StateFlow<Int> = _currentStep.asStateFlow()

    val installedApps: StateFlow<List<InstalledApp>> = repository.getInstalledApps()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _permissions = MutableStateFlow(PermissionStates())
    val permissions: StateFlow<PermissionStates> = _permissions.asStateFlow()

    private val _dailyLimit = MutableStateFlow(60)
    val dailyLimit: StateFlow<Int> = _dailyLimit.asStateFlow()

    private val _focusDuration = MutableStateFlow(25)
    val focusDuration: StateFlow<Int> = _focusDuration.asStateFlow()

    init {
        viewModelScope.launch {
            repository.refreshInstalledApps()
            checkPermissions()
        }
    }

    fun nextStep() {
        if (_currentStep.value < 5) {
            _currentStep.value += 1
            if (_currentStep.value == 3) {
                checkPermissions()
            }
        }
    }

    fun previousStep() {
        if (_currentStep.value > 0) {
            _currentStep.value -= 1
        }
    }

    fun toggleAppSelection(app: InstalledApp) {
        viewModelScope.launch {
            repository.setAppMonitored(app.packageName, !app.isMonitored)
        }
    }

    fun setDailyLimit(minutes: Int) {
        _dailyLimit.value = minutes
    }

    fun setFocusDuration(minutes: Int) {
        _focusDuration.value = minutes
    }

    fun checkPermissions() {
        val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as? DevicePolicyManager
        val isAdmin = dpm?.isAdminActive(StopScrollDeviceAdminReceiver.getComponentName(context)) == true
        _permissions.value = PermissionStates(
            hasUsageAccess = AppUtils.hasUsageStatsPermission(context),
            hasAccessibility = AppUtils.isAccessibilityServiceEnabled(context),
            hasDeviceAdmin = isAdmin
        )
    }

    fun requestDeviceAdmin(activityContext: Context) {
        val intent = Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN).apply {
            putExtra(
                DevicePolicyManager.EXTRA_DEVICE_ADMIN,
                StopScrollDeviceAdminReceiver.getComponentName(activityContext)
            )
            putExtra(
                DevicePolicyManager.EXTRA_ADD_EXPLANATION,
                "Prevents impulsive uninstallation of StopScroll for 48 hours during doom-scrolling urges."
            )
        }
        activityContext.startActivity(intent)
    }

    fun completeOnboarding(onCompleted: () -> Unit) {
        viewModelScope.launch {
            preferencesManager.setDailySocialLimit(_dailyLimit.value)
            preferencesManager.setPreferredFocusDuration(_focusDuration.value)
            preferencesManager.setOnboardingCompleted(true)
            onCompleted()
        }
    }
}
