package com.stopscroll.app.ui.focus

import android.content.Context
import android.content.Intent
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.stopscroll.app.data.dao.FocusDao
import com.stopscroll.app.data.entities.FocusSessionEntity
import com.stopscroll.app.data.preferences.PreferencesManager
import com.stopscroll.app.services.focus.FocusForegroundService
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class FocusViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val preferencesManager: PreferencesManager,
    private val focusDao: FocusDao
) : ViewModel() {

    val isFocusActive: StateFlow<Boolean> = preferencesManager.isFocusActive
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val currentFocusStartTime: StateFlow<Long> = preferencesManager.currentFocusStartTime
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0L)

    val plannedDurationMinutes: StateFlow<Int> = preferencesManager.currentFocusDurationMinutes
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 25)

    val focusPresets: StateFlow<List<Int>> = preferencesManager.focusPresets
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), listOf(15, 25, 45, 60))

    private val _remainingSeconds = MutableStateFlow(25 * 60L)
    val remainingSeconds: StateFlow<Long> = _remainingSeconds.asStateFlow()

    private val _completedSessionMinutes = MutableStateFlow<Int?>(null)
    val completedSessionMinutes: StateFlow<Int?> = _completedSessionMinutes.asStateFlow()

    val completedHistory: StateFlow<List<FocusSessionEntity>> = focusDao.getAllSessions()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val totalCompletedMinutes: StateFlow<Int> = focusDao.getTotalCompletedMinutes()
        .map { it ?: 0 }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    private var countdownJob: Job? = null
    private var wasFocusActive = false
    private var lastActiveDuration = 25

    init {
        viewModelScope.launch {
            combine(isFocusActive, currentFocusStartTime, plannedDurationMinutes) { active, start, duration ->
                Triple(active, start, duration)
            }.collect { (active, start, duration) ->
                if (active && start > 0) {
                    wasFocusActive = true
                    lastActiveDuration = duration
                    startLocalTicker(start, duration)
                } else {
                    if (wasFocusActive && _remainingSeconds.value <= 2L) {
                        _completedSessionMinutes.value = lastActiveDuration
                    }
                    wasFocusActive = false
                    countdownJob?.cancel()
                    _remainingSeconds.value = duration * 60L
                }
            }
        }
    }

    fun dismissCompletionDialog() {
        _completedSessionMinutes.value = null
    }

    fun addCustomPreset(minutes: Int) {
        viewModelScope.launch {
            preferencesManager.addCustomFocusPreset(minutes)
        }
    }

    fun removeCustomPreset(minutes: Int) {
        viewModelScope.launch {
            preferencesManager.removeCustomFocusPreset(minutes)
        }
    }

    private fun startLocalTicker(startTime: Long, durationMinutes: Int) {
        countdownJob?.cancel()
        countdownJob = viewModelScope.launch {
            val totalSeconds = durationMinutes * 60L
            while (isActive) {
                val elapsed = (System.currentTimeMillis() - startTime) / 1000
                val remaining = (totalSeconds - elapsed).coerceAtLeast(0L)
                _remainingSeconds.value = remaining
                if (remaining <= 0) {
                    break
                }
                delay(1000L)
            }
        }
    }

    fun startFocus(durationMinutes: Int) {
        val now = System.currentTimeMillis()
        viewModelScope.launch {
            preferencesManager.startFocusSession(now, durationMinutes)
            val intent = Intent(context, FocusForegroundService::class.java).apply {
                action = FocusForegroundService.ACTION_START
                putExtra(FocusForegroundService.EXTRA_START_TIME, now)
                putExtra(FocusForegroundService.EXTRA_DURATION_MINUTES, durationMinutes)
            }
            context.startForegroundService(intent)
        }
    }

    fun stopFocus() {
        val intent = Intent(context, FocusForegroundService::class.java).apply {
            action = FocusForegroundService.ACTION_STOP
        }
        context.startService(intent)
    }
}
