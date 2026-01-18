package com.example.voicetts

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioManager
import android.os.IBinder
import android.speech.tts.TextToSpeech
import android.util.Log
import androidx.core.app.NotificationCompat
import java.util.Locale

class BluetoothConnectionService : Service(), TextToSpeech.OnInitListener {

    private val CHANNEL_ID = "BluetoothServiceChannel"
    private var tts: TextToSpeech? = null
    private var volumeReceiver: BroadcastReceiver? = null
    private lateinit var audioManager: AudioManager

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        audioManager = getSystemService(Context.AUDIO_SERVICE) as AudioManager
        tts = TextToSpeech(this, this)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = intent?.getStringExtra("ACTION")
        val deviceName = intent?.getStringExtra("DEVICE_NAME") ?: "Unknown Device"

        // Always call startForeground immediately to prevent ForegroundServiceDidNotStartInTimeException
        val notification = createNotification("Bluetooth Service", "Active")
        startForeground(1, notification)

        if (action == "CONNECTED") {
            updateNotification("Bluetooth Connected", "Monitoring volume for $deviceName")
            registerVolumeReceiver()
        } else if (action == "DISCONNECTED") {
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
        }

        return START_STICKY
    }

    private fun registerVolumeReceiver() {
        if (volumeReceiver == null) {
            volumeReceiver = object : BroadcastReceiver() {
                override fun onReceive(context: Context, intent: Intent) {
                    if (intent.action == "android.media.VOLUME_CHANGED_ACTION") {
                        val currentVolume = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
                        speak("$currentVolume")
                    }
                }
            }
            val filter = IntentFilter("android.media.VOLUME_CHANGED_ACTION")
            registerReceiver(volumeReceiver, filter)
        }
    }

    private fun unregisterVolumeReceiver() {
        volumeReceiver?.let {
            unregisterReceiver(it)
            volumeReceiver = null
        }
    }

    private fun speak(text: String) {
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "VolumeID")
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            tts?.language = Locale.US
            tts?.setSpeechRate(1.5f)
            
            val voices = tts?.voices
            if (voices != null) {
                val targetVoice = voices.find { it.name == "en-US-Wavenet-C" }
                if (targetVoice != null) {
                    tts?.voice = targetVoice
                    Log.d("TTS_VOICES", "Voice successfully set to: ${targetVoice.name}")
                } else {
                    Log.e("TTS_VOICES", "Target voice not found")
                }
            }
        } else {
            Log.e("TTS", "Initialization failed")
        }
    }

    override fun onDestroy() {
        unregisterVolumeReceiver()
        tts?.stop()
        tts?.shutdown()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? {
        return null
    }

    private fun createNotification(title: String, content: String): Notification {
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle(title)
            .setContentText(content)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    private fun updateNotification(title: String, content: String) {
        val notification = createNotification(title, content)
        val manager = getSystemService(NotificationManager::class.java)
        manager.notify(1, notification)
    }

    private fun createNotificationChannel() {
        val serviceChannel = NotificationChannel(
            CHANNEL_ID,
            "Bluetooth Connection Service Channel",
            NotificationManager.IMPORTANCE_LOW
        )
        val manager = getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(serviceChannel)
    }
}
