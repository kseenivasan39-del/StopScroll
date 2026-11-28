package com.stopscroll.app.services.focus

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.RingtoneManager
import android.media.ToneGenerator
import android.os.Build
import android.os.IBinder
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import com.stopscroll.app.R
import com.stopscroll.app.data.dao.FocusDao
import com.stopscroll.app.data.entities.FocusSessionEntity
import com.stopscroll.app.data.preferences.PreferencesManager
import com.stopscroll.app.ui.MainActivity
import com.stopscroll.app.ui.focus.TimerTimeUpActivity
import com.stopscroll.app.utils.AppUtils
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.*
import javax.inject.Inject

@AndroidEntryPoint
class FocusForegroundService : Service() {

    @Inject
    lateinit var preferencesManager: PreferencesManager

    @Inject
    lateinit var focusDao: FocusDao

    private val serviceScope = CoroutineScope(Dispatchers.Main + SupervisorJob())
    private var timerJob: Job? = null

    private var startTimeMillis: Long = 0L
    private var plannedDurationMinutes: Int = 25
    private var plannedDurationSeconds: Int = 25 * 60
    private var isBreakMode: Boolean = false
    private var sessionTitle: String = "Deep Focus"

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = intent?.action
        when (action) {
            ACTION_START -> {
                startTimeMillis = intent.getLongExtra(EXTRA_START_TIME, System.currentTimeMillis())
                plannedDurationMinutes = intent.getIntExtra(EXTRA_DURATION_MINUTES, 25)
                val explicitSeconds = intent.getIntExtra(EXTRA_DURATION_SECONDS, -1)
                plannedDurationSeconds = if (explicitSeconds > 0) explicitSeconds else (plannedDurationMinutes * 60)
                isBreakMode = intent.getBooleanExtra(EXTRA_IS_BREAK_MODE, false)
                sessionTitle = intent.getStringExtra(EXTRA_SESSION_TITLE)
                    ?: if (isBreakMode) "Mindful Break" else "Deep Focus"
                createNotificationChannel()
                val initialFormatted = AppUtils.formatDuration(plannedDurationSeconds.toLong())
                startForeground(NOTIFICATION_ID, buildNotification("$sessionTitle • $initialFormatted remaining"))
                startTimer()
            }
            ACTION_STOP -> {
                stopFocus(completed = false)
            }
        }
        return START_NOT_STICKY
    }

    private fun startTimer() {
        timerJob?.cancel()
        timerJob = serviceScope.launch {
            val totalSeconds = plannedDurationSeconds
            while (isActive) {
                val elapsedSeconds = (System.currentTimeMillis() - startTimeMillis) / 1000
                val remainingSeconds = totalSeconds - elapsedSeconds

                if (remainingSeconds <= 0) {
                    stopFocus(completed = true)
                    break
                }

                val formatted = AppUtils.formatDuration(remainingSeconds)
                val notification = buildNotification("$sessionTitle • $formatted remaining")
                val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                manager.notify(NOTIFICATION_ID, notification)

                delay(1000L)
            }
        }
    }

    private fun stopFocus(completed: Boolean) {
        timerJob?.cancel()
        serviceScope.launch {
            if (!isBreakMode) {
                val actualMinutes = ((System.currentTimeMillis() - startTimeMillis) / (1000 * 60)).toInt()
                focusDao.insertSession(
                    FocusSessionEntity(
                        startTime = startTimeMillis,
                        endTime = System.currentTimeMillis(),
                        plannedDurationMinutes = plannedDurationMinutes,
                        actualDurationMinutes = if (completed) plannedDurationMinutes else actualMinutes,
                        status = if (completed) "COMPLETED" else "INTERRUPTED",
                        date = AppUtils.getTodayDateString()
                    )
                )
                preferencesManager.stopFocusSession()
            }
            if (completed) {
                playCompletionSoundAndVibration()
                showCompletionNotification()
                launchTimeUpScreen()
            }
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
        }
    }

    private fun launchTimeUpScreen() {
        try {
            val durationLabel = if (plannedDurationSeconds < 60) {
                "${plannedDurationSeconds}s"
            } else {
                "${(plannedDurationSeconds / 60).coerceAtLeast(1)}m"
            }
            val timeUpIntent = Intent(this, TimerTimeUpActivity::class.java).apply {
                putExtra(TimerTimeUpActivity.EXTRA_SESSION_TITLE, sessionTitle)
                putExtra(TimerTimeUpActivity.EXTRA_DURATION_LABEL, durationLabel)
                putExtra(TimerTimeUpActivity.EXTRA_IS_BREAK_MODE, isBreakMode)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_CLEAR_TOP or
                        Intent.FLAG_ACTIVITY_SINGLE_TOP
            }
            startActivity(timeUpIntent)
        } catch (_: Exception) {}
    }

    private fun playCompletionSoundAndVibration() {
        try {
            val notificationUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            if (notificationUri != null) {
                val ringtone = RingtoneManager.getRingtone(applicationContext, notificationUri)
                if (ringtone != null) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                        ringtone.audioAttributes = AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_NOTIFICATION_EVENT)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    }
                    ringtone.play()
                }
            } else {
                val toneGen = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 90)
                toneGen.startTone(ToneGenerator.TONE_PROP_ACK, 500)
            }
        } catch (_: Exception) {
            try {
                val toneGen = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 90)
                toneGen.startTone(ToneGenerator.TONE_PROP_ACK, 500)
            } catch (_: Exception) {}
        }

        try {
            val pattern = longArrayOf(0L, 220L, 120L, 320L)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vibratorManager = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vibratorManager?.defaultVibrator?.vibrate(
                    VibrationEffect.createWaveform(pattern, -1)
                )
            } else {
                @Suppress("DEPRECATION")
                val vibrator = getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator?.vibrate(VibrationEffect.createWaveform(pattern, -1))
                } else {
                    @Suppress("DEPRECATION")
                    vibrator?.vibrate(pattern, -1)
                }
            }
        } catch (_: Exception) {}
    }

    private fun showCompletionNotification() {
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val completeChannel = NotificationChannel(
                CHANNEL_COMPLETE_ID,
                "Focus Completion Alerts",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Plays a chime and alert when your Deep Focus session completes"
                enableVibration(true)
            }
            manager.createNotificationChannel(completeChannel)
        }

        val pendingIntent = PendingIntent.getActivity(
            this,
            1,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val durationLabel = if (plannedDurationSeconds < 60) {
            "${plannedDurationSeconds}s"
        } else {
            "${(plannedDurationSeconds / 60).coerceAtLeast(1)}m"
        }
        val notification = NotificationCompat.Builder(this, CHANNEL_COMPLETE_ID)
            .setContentTitle("Time's Up! $sessionTitle Complete")
            .setContentText("You completed your $durationLabel $sessionTitle session. Great work!")
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .build()

        manager.notify(NOTIFICATION_COMPLETE_ID, notification)
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Focus Sessions",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Shows live remaining time during active focus sessions"
            }
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(contentText: String): Notification {
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("StopScroll Focus Mode")
            .setContentText(contentText)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setOngoing(true)
            .setContentIntent(pendingIntent)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    override fun onDestroy() {
        super.onDestroy()
        serviceScope.cancel()
    }

    companion object {
        const val CHANNEL_ID = "stopscroll_focus_channel"
        const val CHANNEL_COMPLETE_ID = "stopscroll_focus_complete_channel"
        const val NOTIFICATION_ID = 1001
        const val NOTIFICATION_COMPLETE_ID = 1002
        const val ACTION_START = "ACTION_START"
        const val ACTION_STOP = "ACTION_STOP"
        const val EXTRA_START_TIME = "EXTRA_START_TIME"
        const val EXTRA_DURATION_MINUTES = "EXTRA_DURATION_MINUTES"
        const val EXTRA_DURATION_SECONDS = "EXTRA_DURATION_SECONDS"
        const val EXTRA_IS_BREAK_MODE = "EXTRA_IS_BREAK_MODE"
        const val EXTRA_SESSION_TITLE = "EXTRA_SESSION_TITLE"
    }
}
