package com.stopscroll.app.ui.apps

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.stopscroll.app.domain.models.InstalledApp
import com.stopscroll.app.domain.repository.UsageRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class AppFilter {
    ALL,
    MONITORED_ONLY,
    UNRESTRICTED
}

data class AppManagementOverview(
    val totalInstalledApps: Int = 0,
    val monitoredAppsCount: Int = 0,
    val totalLimitMinutes: Int = 0
)

@HiltViewModel
class AppsViewModel @Inject constructor(
    private val repository: UsageRepository
) : ViewModel() {

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedFilter = MutableStateFlow(AppFilter.ALL)
    val selectedFilter: StateFlow<AppFilter> = _selectedFilter.asStateFlow()

    // All installed apps from repository
    val allInstalledApps: StateFlow<List<InstalledApp>> = repository.getInstalledApps()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // App Statistics Overview calculated dynamically from real data
    val overviewStats: StateFlow<AppManagementOverview> = allInstalledApps.map { apps ->
        val installedCount = apps.size
        val monitored = apps.filter { it.isMonitored }
        val monitoredCount = monitored.size
        val totalLimit = monitored.sumOf { it.dailyLimitMinutes }
        AppManagementOverview(
            totalInstalledApps = installedCount,
            monitoredAppsCount = monitoredCount,
            totalLimitMinutes = totalLimit
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppManagementOverview())

    // Filtered and sorted application list for display
    val appsList: StateFlow<List<InstalledApp>> = combine(
        allInstalledApps,
        _searchQuery,
        _selectedFilter
    ) { apps, query, filter ->
        apps.filter { app ->
            val matchesQuery = query.isBlank() ||
                    app.appName.contains(query, ignoreCase = true) ||
                    app.packageName.contains(query, ignoreCase = true)
            val matchesFilter = when (filter) {
                AppFilter.ALL -> true
                AppFilter.MONITORED_ONLY -> app.isMonitored
                AppFilter.UNRESTRICTED -> !app.isMonitored
            }
            matchesQuery && matchesFilter
        }.sortedWith(
            compareByDescending<InstalledApp> { it.isMonitored }
                .thenByDescending { it.todayUsageSeconds }
                .thenBy { it.appName.lowercase() }
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        // Refresh installed applications on screen initialization
        refreshApps()
    }

    fun refreshApps() {
        viewModelScope.launch {
            repository.refreshInstalledApps()
            repository.syncUsageWithSystem()
        }
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setFilter(filter: AppFilter) {
        _selectedFilter.value = filter
    }

    fun toggleMonitored(app: InstalledApp) {
        viewModelScope.launch {
            repository.setAppMonitored(app.packageName, !app.isMonitored)
        }
    }

    fun setMonitored(app: InstalledApp, isMonitored: Boolean) {
        viewModelScope.launch {
            repository.setAppMonitored(app.packageName, isMonitored)
        }
    }

    fun updateDailyLimit(app: InstalledApp, limitMinutes: Int) {
        viewModelScope.launch {
            repository.setAppDailyLimit(app.packageName, limitMinutes)
        }
    }

    fun toggleExcluded(app: InstalledApp) {
        viewModelScope.launch {
            repository.setAppExcluded(app.packageName, !app.isExcluded)
        }
    }
}
