package com.stopscroll.app.ui.profile

import android.app.admin.DevicePolicyManager
import android.content.Context
import android.content.Intent
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.stopscroll.app.data.database.AppDatabase
import com.stopscroll.app.data.preferences.PreferencesManager
import com.stopscroll.app.domain.models.BlockingIntensity
import com.stopscroll.app.services.admin.StopScrollDeviceAdminReceiver
import com.stopscroll.app.utils.AppUtils
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ProfileViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val preferencesManager: PreferencesManager,
    private val database: AppDatabase
) : ViewModel() {

    val dailySocialLimit: StateFlow<Int> = preferencesManager.dailySocialLimitMinutes
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 60)

    val blockingIntensity: StateFlow<String> = preferencesManager.blockingIntensity
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "INTENTIONAL_PAUSE")

    val notificationsEnabled: StateFlow<Boolean> = preferencesManager.notificationsEnabled
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val uninstallProtectionEnabled: StateFlow<Boolean> = preferencesManager.uninstallProtectionEnabled
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val uninstallUnlockRequestedAt: StateFlow<Long> = preferencesManager.uninstallUnlockRequestedAt
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0L)

    val isFocusActive: StateFlow<Boolean> = preferencesManager.isFocusActive
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    private val _hasUsagePermission = MutableStateFlow(false)
    val hasUsagePermission: StateFlow<Boolean> = _hasUsagePermission.asStateFlow()

    private val _hasAccessibilityPermission = MutableStateFlow(false)
    val hasAccessibilityPermission: StateFlow<Boolean> = _hasAccessibilityPermission.asStateFlow()

    private val _isDeviceAdminActive = MutableStateFlow(false)
    val isDeviceAdminActive: StateFlow<Boolean> = _isDeviceAdminActive.asStateFlow()

    init {
        checkPermissions()
    }

    fun checkPermissions() {
        _hasUsagePermission.value = AppUtils.hasUsageStatsPermission(context)
        _hasAccessibilityPermission.value = AppUtils.isAccessibilityServiceEnabled(context)
        val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as? DevicePolicyManager
        val adminActive = dpm?.isAdminActive(StopScrollDeviceAdminReceiver.getComponentName(context)) == true
        _isDeviceAdminActive.value = adminActive
        if (adminActive) {
            viewModelScope.launch {
                preferencesManager.setUninstallProtectionEnabled(true)
            }
        }
    }

    fun requestEnableDeviceAdmin(activityContext: Context) {
        viewModelScope.launch {
            preferencesManager.setUninstallProtectionEnabled(true)
            preferencesManager.setUninstallUnlockRequestedAt(0L)
        }
        val intent = Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN).apply {
            putExtra(
                DevicePolicyManager.EXTRA_DEVICE_ADMIN,
                StopScrollDeviceAdminReceiver.getComponentName(activityContext)
            )
            putExtra(
                DevicePolicyManager.EXTRA_ADD_EXPLANATION,
                "Prevents impulsive uninstallation of StopScroll for 48 hours during intense doom-scrolling urges."
            )
        }
        activityContext.startActivity(intent)
    }

    fun requestUnlockCooldown() {
        viewModelScope.launch {
            preferencesManager.setUninstallUnlockRequestedAt(System.currentTimeMillis())
        }
    }

    fun cancelUnlockCooldown() {
        viewModelScope.launch {
            preferencesManager.setUninstallUnlockRequestedAt(0L)
        }
    }

    fun disableUninstallProtection() {
        viewModelScope.launch {
            val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as? DevicePolicyManager
            val adminComponent = StopScrollDeviceAdminReceiver.getComponentName(context)
            if (dpm?.isAdminActive(adminComponent) == true) {
                dpm.removeActiveAdmin(adminComponent)
            }
            preferencesManager.setUninstallProtectionEnabled(false)
            preferencesManager.setUninstallUnlockRequestedAt(0L)
            _isDeviceAdminActive.value = false
        }
    }

    companion object {
        const val UNINSTALL_COOLDOWN_MS = 2L * 24L * 60L * 60L * 1000L // 48 hours (2 days)
    }

    fun setDailyLimit(minutes: Int) {
        viewModelScope.launch {
            preferencesManager.setDailySocialLimit(minutes)
        }
    }

    fun setIntensity(intensity: BlockingIntensity) {
        viewModelScope.launch {
            preferencesManager.setBlockingIntensity(intensity.name)
        }
    }

    fun toggleNotifications(enabled: Boolean) {
        viewModelScope.launch {
            preferencesManager.setNotificationsEnabled(enabled)
        }
    }

    fun resetData(onComplete: () -> Unit) {
        viewModelScope.launch {
            database.clearAllTables()
            preferencesManager.clearAll()
            onComplete()
        }
    }
}
