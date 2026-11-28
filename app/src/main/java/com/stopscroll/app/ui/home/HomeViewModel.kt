package com.stopscroll.app.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.stopscroll.app.data.preferences.PreferencesManager
import com.stopscroll.app.domain.models.DailyUsageStats
import com.stopscroll.app.domain.models.InstalledApp
import com.stopscroll.app.domain.repository.UsageRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val repository: UsageRepository,
    private val preferencesManager: PreferencesManager
) : ViewModel() {

    val dailyStats: StateFlow<DailyUsageStats?> = repository.getTodayUsageSummary()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val monitoredApps: StateFlow<List<InstalledApp>> = repository.getInstalledApps()
        .map { apps -> apps.filter { it.isMonitored }.sortedByDescending { it.todayUsageSeconds } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val isFocusActive: StateFlow<Boolean> = preferencesManager.isFocusActive
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    fun refreshData() {
        viewModelScope.launch {
            repository.syncUsageWithSystem()
        }
    }
}
