package com.stopscroll.app.services.accessibility

import android.accessibilityservice.AccessibilityService
import android.app.admin.DevicePolicyManager
import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.Toast
import com.stopscroll.app.data.preferences.PreferencesManager
import com.stopscroll.app.domain.blocking.BlockingDecision
import com.stopscroll.app.domain.blocking.BlockingPolicyEngine
import com.stopscroll.app.domain.models.BlockingIntensity
import com.stopscroll.app.domain.models.InterventionAction
import com.stopscroll.app.services.admin.StopScrollDeviceAdminReceiver
import com.stopscroll.app.ui.intervention.InterventionActivity
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import javax.inject.Inject

@AndroidEntryPoint
class AppBlockerAccessibilityService : AccessibilityService() {

    @Inject
    lateinit var blockingPolicyEngine: BlockingPolicyEngine

    @Inject
    lateinit var preferencesManager: PreferencesManager

    private val serviceScope = CoroutineScope(Dispatchers.Main + SupervisorJob())

    private var currentForegroundPackage: String? = null
    private var trackingJob: Job? = null
    private var foregroundStartTime: Long = 0L

    companion object {
        var instance: AppBlockerAccessibilityService? = null
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return

        val newPackage = event.packageName?.toString() ?: return

        // Anti-tamper & Uninstall Protection check on Settings / Package Installer
        if (isSettingsOrInstaller(newPackage)) {
            checkUninstallTamper(event, newPackage)
        }

        // Skip our own intervention screens and home launchers
        if (newPackage == packageName || blockingPolicyEngine.isEssentialPackage(newPackage)) {
            if (newPackage != currentForegroundPackage) {
                stopForegroundTracking()
                currentForegroundPackage = newPackage
            }
            return
        }

        if (event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            handlePackageTransition(newPackage)
        }
    }

    private fun handlePackageTransition(newPackage: String) {
        if (newPackage != currentForegroundPackage) {
            stopForegroundTracking()
            currentForegroundPackage = newPackage
            foregroundStartTime = System.currentTimeMillis()
            startForegroundTracking(newPackage)
        }
    }

    private fun startForegroundTracking(pkg: String) {
        trackingJob?.cancel()
        trackingJob = serviceScope.launch {
            // Check immediately on app launch
            checkAndBlock(pkg)

            // Continue checking every 2 seconds while user is actively inside the app
            while (isActive && currentForegroundPackage == pkg) {
                delay(2000L)
                val currentSessionSeconds = (System.currentTimeMillis() - foregroundStartTime) / 1000
                checkAndBlock(pkg, currentSessionSeconds)
            }
        }
    }

    private fun stopForegroundTracking() {
        trackingJob?.cancel()
        trackingJob = null
        currentForegroundPackage = null
    }

    private suspend fun checkAndBlock(pkg: String, activeSessionSeconds: Long = 0L) {
        val decision = blockingPolicyEngine.shouldBlockApp(pkg, activeSessionSeconds)
        if (decision is BlockingDecision.Blocked) {
            if (blockingPolicyEngine.canTriggerIntervention(pkg)) {
                when (decision.intensity) {
                    BlockingIntensity.GENTLE -> {
                        // Gentle: Do NOT eject user, show brief warning toast and record reminder
                        Handler(Looper.getMainLooper()).post {
                            Toast.makeText(
                                applicationContext,
                                "⏳ StopScroll: Daily limit reached for ${decision.appName} (${decision.dailyLimitMinutes}m)",
                                Toast.LENGTH_LONG
                            ).show()
                        }
                        blockingPolicyEngine.recordIntervention(
                            decision.packageName,
                            decision.appName,
                            decision.reason,
                            InterventionAction.INTENTIONAL_OVERRIDE
                        )
                    }
                    BlockingIntensity.INTENTIONAL_PAUSE -> {
                        // Intentional Pause: Show "used a lot — closing in 3, 2, 1" overlay directly over the app
                        triggerIntervention(
                            packageName = decision.packageName,
                            appName = decision.appName,
                            reason = decision.reason,
                            usedSeconds = decision.usedSeconds,
                            dailyLimitMinutes = decision.dailyLimitMinutes,
                            allowOverride = true
                        )
                    }
                    BlockingIntensity.STRICT -> {
                        // Strict: Show "used a lot — closing in 3, 2, 1" overlay and auto-close without override
                        triggerIntervention(
                            packageName = decision.packageName,
                            appName = decision.appName,
                            reason = decision.reason,
                            usedSeconds = decision.usedSeconds,
                            dailyLimitMinutes = decision.dailyLimitMinutes,
                            allowOverride = false
                        )
                    }
                }
            }
        }
    }

    private fun triggerIntervention(
        packageName: String,
        appName: String,
        reason: String,
        usedSeconds: Long,
        dailyLimitMinutes: Int,
        allowOverride: Boolean
    ) {
        val intent = Intent(this, InterventionActivity::class.java).apply {
            putExtra(InterventionActivity.EXTRA_PACKAGE_NAME, packageName)
            putExtra(InterventionActivity.EXTRA_APP_NAME, appName)
            putExtra(InterventionActivity.EXTRA_REASON, reason)
            putExtra(InterventionActivity.EXTRA_USED_SECONDS, usedSeconds)
            putExtra(InterventionActivity.EXTRA_DAILY_LIMIT_MINUTES, dailyLimitMinutes)
            putExtra(InterventionActivity.EXTRA_ALLOW_OVERRIDE, allowOverride)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP or
                    Intent.FLAG_ACTIVITY_NO_ANIMATION
        }
        startActivity(intent)
    }

    private fun isSettingsOrInstaller(pkg: String): Boolean {
        return pkg.contains("packageinstaller") ||
                pkg == "com.android.settings" ||
                pkg == "com.samsung.android.settings" ||
                pkg.contains("settings")
    }

    private fun checkUninstallTamper(event: AccessibilityEvent, pkg: String) {
        val dpm = getSystemService(Context.DEVICE_POLICY_SERVICE) as? DevicePolicyManager
        val isAdminActive = dpm?.isAdminActive(StopScrollDeviceAdminReceiver.getComponentName(this)) == true

        serviceScope.launch {
            val prefEnabled = preferencesManager.uninstallProtectionEnabled.first()
            val unlockRequestedAt = preferencesManager.uninstallUnlockRequestedAt.first()
            val cooldownElapsed = unlockRequestedAt > 0L &&
                    (System.currentTimeMillis() - unlockRequestedAt) >= 2L * 24L * 60L * 60L * 1000L

            if ((!isAdminActive && !prefEnabled) || cooldownElapsed) return@launch

            val collectedText = StringBuilder()
            event.text?.forEach { collectedText.append(it).append(" ") }
            rootInActiveWindow?.let { root ->
                collectNodeText(root, collectedText, depth = 0)
            }
            val textLower = collectedText.toString().lowercase()
            if (!textLower.contains("stopscroll")) return@launch

            // Allow activating Device Admin, block uninstall / deactivate / force-stop attempts
            val isTamperAttempt = textLower.contains("uninstall") ||
                    textLower.contains("deactivate") ||
                    textLower.contains("force stop") ||
                    (pkg.contains("packageinstaller") && textLower.contains("remove"))

            if (isTamperAttempt && blockingPolicyEngine.canTriggerIntervention("stopscroll_uninstall_guard")) {
                performGlobalAction(GLOBAL_ACTION_HOME)
                triggerIntervention(
                    packageName = packageName,
                    appName = "Uninstall Protection",
                    reason = "Uninstall Protection Active",
                    usedSeconds = 0L,
                    dailyLimitMinutes = 0,
                    allowOverride = false
                )
            }
        }
    }

    private fun collectNodeText(node: AccessibilityNodeInfo?, out: StringBuilder, depth: Int) {
        if (node == null || depth > 5) return
        node.text?.let { out.append(it).append(" ") }
        node.contentDescription?.let { out.append(it).append(" ") }
        for (i in 0 until node.childCount.coerceAtMost(12)) {
            collectNodeText(node.getChild(i), out, depth + 1)
        }
    }

    override fun onInterrupt() {
        stopForegroundTracking()
    }

    override fun onDestroy() {
        super.onDestroy()
        instance = null
        stopForegroundTracking()
        serviceScope.cancel()
    }
}
