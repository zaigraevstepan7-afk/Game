package com.onetap.watch

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/** Small vibration helper so every game gives tactile feedback on the wrist. */
object Haptics {

    private fun vibrator(ctx: Context): Vibrator? = try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val mgr = ctx.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            mgr?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            ctx.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    } catch (e: Exception) {
        null
    }

    private fun buzz(ctx: Context, ms: Long, amplitude: Int) {
        val v = vibrator(ctx) ?: return
        if (!v.hasVibrator()) return
        try {
            v.vibrate(VibrationEffect.createOneShot(ms, amplitude))
        } catch (_: Exception) {
        }
    }

    /** Light feedback for a successful tap / point scored. */
    fun tick(ctx: Context) = buzz(ctx, 18, 70)

    /** Slightly stronger feedback for a milestone / new record. */
    fun pop(ctx: Context) = buzz(ctx, 35, 140)

    /** Strong feedback when the player loses. */
    fun crash(ctx: Context) = buzz(ctx, 120, 255)
}
