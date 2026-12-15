package com.nordsheets.stage4.ui

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.nordsheets.stage4.midi.NordMidiConstants
import kotlin.math.ceil

enum class HapticKind {
    TAP,
    CONFIRM,
    DRAG,
    FADER
}

class HapticHelper(context: Context) {
    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

    private var lastFaderHapticAt = 0L

    fun trigger(kind: HapticKind, value: Int = 0, prevValue: Int? = null) {
        val vib = vibrator ?: return
        if (!vib.hasVibrator()) return
        try {
            when (kind) {
                HapticKind.CONFIRM -> {
                    vib.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 10, 24, 14), -1))
                }
                HapticKind.DRAG -> {
                    vib.vibrate(VibrationEffect.createOneShot(20, VibrationEffect.DEFAULT_AMPLITUDE))
                }
                HapticKind.TAP -> {
                    vib.vibrate(VibrationEffect.createOneShot(10, VibrationEffect.DEFAULT_AMPLITUDE))
                }
                HapticKind.FADER -> {
                    if (prevValue == value) return
                    val now = System.currentTimeMillis()
                    val atEdge = value == 0 || value == 127
                    if (!atEdge && now - lastFaderHapticAt < 32L) return
                    val segNew = if (value <= 0) 0 else ceil((value / 127f) * NordMidiConstants.LED_SEGMENTS).toInt()
                    val segPrev = if (prevValue == null || prevValue <= 0) 0 else ceil((prevValue / 127f) * NordMidiConstants.LED_SEGMENTS).toInt()
                    when {
                        atEdge -> {
                            lastFaderHapticAt = now
                            vib.vibrate(VibrationEffect.createOneShot(14, VibrationEffect.DEFAULT_AMPLITUDE))
                        }
                        segNew != segPrev -> {
                            lastFaderHapticAt = now
                            vib.vibrate(VibrationEffect.createOneShot(8, VibrationEffect.DEFAULT_AMPLITUDE))
                        }
                        prevValue != null && (value / 4) != (prevValue / 4) -> {
                            lastFaderHapticAt = now
                            vib.vibrate(VibrationEffect.createOneShot(3, 80))
                        }
                    }
                }
            }
        } catch (_: Exception) {}
    }
}
