package com.stopscroll.app.domain.blocking

import android.content.Context
import com.stopscroll.app.data.dao.AppDao
import com.stopscroll.app.data.dao.InterventionDao
import com.stopscroll.app.data.entities.InterventionEntity
import com.stopscroll.app.data.preferences.PreferencesManager
import com.stopscroll.app.domain.models.BlockingIntensity
import com.stopscroll.app.domain.models.InterventionAction
import com.stopscroll.app.domain.repository.UsageRepository
import com.stopscroll.app.utils.AppUtils
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.first
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class BlockingPolicyEngine @Inject constructor(
    @ApplicationContext private val context: Context,
    private val appDao: AppDao,
    private val interventionDao: InterventionDao,
    private val preferencesManager: PreferencesManager,
    private val usageRepository: UsageRepository
) {
    // Temporary intentional pass granted timestamps: PackageName -> ExpiryEpochMs
    private val activePasses = ConcurrentHashMap<String, Long>()

    // Prevent repeated launch spamming
    private val recentInterventions = ConcurrentHashMap<String, Long>()

    suspend fun shouldBlockApp(packageName: String, additionalActiveSeconds: Long = 0L): BlockingDecision {
        // 1. Self package and system launchers should never be blocked
        if (packageName == context.packageName || isEssentialPackage(packageName)) {
            return BlockingDecision.Allowed
        }

        // 2. Check if under intentional temporary pass (e.g. user granted 5 min intentional use)
        val passExpiry = activePasses[packageName]
        if (passExpiry != null) {
            if (System.currentTimeMillis() < passExpiry) {
                return BlockingDecision.Allowed
            } else {
                activePasses.remove(packageName)
            }
        }

        // 3. Check if app is monitored in DB
        val app = appDao.getApp(packageName)
        if (app == null || !app.isMonitored || app.isExcluded) {
            return BlockingDecision.Allowed
        }

        val intensityStr = preferencesManager.blockingIntensity.first()
        val intensity = try {
            BlockingIntensity.valueOf(intensityStr)
        } catch (e: Exception) {
            BlockingIntensity.INTENTIONAL_PAUSE
        }

        // 4. Check if a Focus Session is currently active
        val isFocusActive = preferencesManager.isFocusActive.first()
        if (isFocusActive) {
            return BlockingDecision.Blocked(
                appName = app.appName,
                packageName = packageName,
                reason = "Focus Mode Active",
                usedSeconds = 0,
                dailyLimitMinutes = 0,
                intensity = BlockingIntensity.STRICT // Always strict during deep focus
            )
        }

        // 5. Check daily usage limit + current ongoing session seconds
        val usedSeconds = usageRepository.getTodayUsageSecondsForApp(packageName) + additionalActiveSeconds
        val dailyLimitSeconds = app.dailyLimitMinutes * 60L

        if (usedSeconds >= dailyLimitSeconds) {
            return BlockingDecision.Blocked(
                appName = app.appName,
                packageName = packageName,
                reason = "Daily Limit Exceeded (${app.dailyLimitMinutes}m)",
                usedSeconds = usedSeconds,
                dailyLimitMinutes = app.dailyLimitMinutes,
                intensity = intensity
            )
        }

        return BlockingDecision.Allowed
    }

    fun canTriggerIntervention(packageName: String): Boolean {
        val lastTime = recentInterventions[packageName] ?: 0L
        val now = System.currentTimeMillis()
        if (now - lastTime > 2500L) { // 2.5s debouncer
            recentInterventions[packageName] = now
            return true
        }
        return false
    }

    suspend fun recordIntervention(
        packageName: String,
        appName: String,
        reason: String,
        action: InterventionAction
    ) {
        val date = AppUtils.getTodayDateString()
        interventionDao.insertIntervention(
            InterventionEntity(
                packageName = packageName,
                appName = appName,
                timestamp = System.currentTimeMillis(),
                date = date,
                interventionType = reason,
                userAction = action.name
            )
        )
    }

    fun grantIntentionalPass(packageName: String, durationMinutes: Int = 5) {
        val expiry = System.currentTimeMillis() + (durationMinutes * 60 * 1000L)
        activePasses[packageName] = expiry
    }

    fun isEssentialPackage(packageName: String): Boolean {
        return packageName.contains("launcher") ||
                packageName.contains("systemui") ||
                packageName.contains("dialer") ||
                packageName.contains("contacts") ||
                packageName.contains("phone") ||
                packageName.contains("settings") ||
                packageName.contains("google.android.googlequicksearchbox") ||
                packageName == "com.android.settings"
    }
}

sealed class BlockingDecision {
    object Allowed : BlockingDecision()
    data class Blocked(
        val appName: String,
        val packageName: String,
        val reason: String,
        val usedSeconds: Long,
        val dailyLimitMinutes: Int,
        val intensity: BlockingIntensity
    ) : BlockingDecision()
}
