package com.colorflow.watersort.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.SoundPool
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.colorflow.watersort.save.SaveManager

object AudioManager {
    private var soundPool: SoundPool? = null
    private val sfxMap = HashMap<String, Int>()
    private var musicPlayer: MediaPlayer? = null
    private var vibrator: Vibrator? = null
    private var initialized = false

    fun init(context: Context) {
        if (initialized) return
        initialized = true

        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        soundPool = SoundPool.Builder()
            .setMaxStreams(8)
            .setAudioAttributes(attrs)
            .build()

        val sfxNames = listOf("click", "invalid", "pour", "reward", "select", "victory")
        for (name in sfxNames) {
            try {
                val afd = context.assets.openFd("audio/sfx_$name.wav")
                val id = soundPool?.load(afd, 1) ?: 0
                if (id != 0) sfxMap[name] = id
                afd.close()
            } catch (_: Exception) {
            }
        }

        try {
            val afd = context.assets.openFd("audio/music_ambient.wav")
            musicPlayer = MediaPlayer().apply {
                setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                isLooping = true
                prepare()
            }
            afd.close()
            syncMusicState()
        } catch (_: Exception) {
        }

        vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            vm?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }

    fun syncMusicState() {
        val st = SaveManager.current.settings
        val player = musicPlayer ?: return
        try {
            if (st.muted || st.musicVolume <= 0.01f) {
                if (player.isPlaying) player.pause()
            } else {
                player.setVolume(st.musicVolume * 0.45f, st.musicVolume * 0.45f)
                if (!player.isPlaying) player.start()
            }
        } catch (_: Exception) {
        }
    }

    fun playSfx(name: String, pitch: Float = 1.0f) {
        val st = SaveManager.current.settings
        if (st.muted || st.sfxVolume <= 0.01f) return
        val id = sfxMap[name] ?: return
        try {
            soundPool?.play(id, st.sfxVolume, st.sfxVolume, 1, 0, pitch.coerceIn(0.6f, 1.5f))
        } catch (_: Exception) {
        }
    }

    fun triggerHaptic(durationMs: Long = 20L) {
        val st = SaveManager.current.settings
        if (!st.haptics) return
        val vib = vibrator ?: return
        try {
            if (!vib.hasVibrator()) return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vib.vibrate(VibrationEffect.createOneShot(durationMs, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                vib.vibrate(durationMs)
            }
        } catch (_: Exception) {
        }
    }

    fun onPause() {
        try {
            if (musicPlayer?.isPlaying == true) {
                musicPlayer?.pause()
            }
        } catch (_: Exception) {
        }
    }

    fun onResume() {
        syncMusicState()
    }

    fun release() {
        try {
            musicPlayer?.release()
        } catch (_: Exception) {
        }
        musicPlayer = null
        try {
            soundPool?.release()
        } catch (_: Exception) {
        }
        soundPool = null
        sfxMap.clear()
        initialized = false
    }
}
