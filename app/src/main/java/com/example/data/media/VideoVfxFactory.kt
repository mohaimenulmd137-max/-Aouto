package com.example.data.media

import android.graphics.Matrix
import androidx.annotation.OptIn
import androidx.media3.common.Effect
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.Contrast
import androidx.media3.effect.HslAdjustment
import androidx.media3.effect.MatrixTransformation
import androidx.media3.effect.Presentation
import androidx.media3.effect.RgbAdjustment
import com.example.domain.model.CameraMotion
import com.example.domain.model.VfxGrade

/**
 * Creates Media3 GPU video effects for professional camera motion,
 * dynamic opening cut transitions, and mood-matched VFX color grading.
 */
@OptIn(UnstableApi::class)
object VideoVfxFactory {

    fun buildSceneEffects(
        presentation: Presentation,
        durationMs: Long,
        cameraMotion: CameraMotion,
        vfxGrade: VfxGrade
    ): List<Effect> {
        val motionEffect = createCameraMotionEffect(
            durationMs = durationMs,
            cameraMotion = cameraMotion
        )
        val colorEffects = createVfxColorEffects(vfxGrade)
        return buildList {
            add(presentation)
            add(motionEffect)
            addAll(colorEffects)
        }
    }

    private fun createCameraMotionEffect(
        durationMs: Long,
        cameraMotion: CameraMotion
    ): MatrixTransformation {
        val safeDurationUs = (durationMs * 1000L).coerceAtLeast(1_500_000L)
        val cutTransitionUs = minOf(320_000f, safeDurationUs * 0.22f)

        return MatrixTransformation { presentationTimeUs ->
            val t = (presentationTimeUs.toFloat() / safeDurationUs.toFloat()).coerceIn(0f, 1f)
            // Smooth cubic easing for organic camera movement
            val smooth = t * t * (3f - 2f * t)
            // Fast ease-out cut-in curve for the first ~320ms of each shot
            val cutT = (presentationTimeUs.toFloat() / cutTransitionUs).coerceIn(0f, 1f)
            val cutSnap = 1f - (1f - cutT) * (1f - cutT)

            var scale = 1.0f
            var tx = 0f
            var ty = 0f

            when (cameraMotion) {
                CameraMotion.PUSH_IN -> {
                    // Subtle punch settle + continuous forward push
                    val entryBoost = (1f - cutSnap) * 0.04f
                    scale = 1.05f + 0.14f * smooth + entryBoost
                    ty = -0.015f * smooth
                }
                CameraMotion.PULL_OUT -> {
                    // Reveal pull-back with gentle vertical lift
                    scale = 1.22f - 0.17f * smooth
                    ty = 0.015f * (1f - smooth)
                }
                CameraMotion.PAN_LEFT -> {
                    // Keep scale >= 1.18f so panning +/- 0.10f in NDC never exposes edges
                    scale = 1.18f + 0.03f * smooth
                    tx = 0.10f - 0.20f * smooth
                }
                CameraMotion.PAN_RIGHT -> {
                    scale = 1.18f + 0.03f * smooth
                    tx = -0.10f + 0.20f * smooth
                }
                CameraMotion.WHIP_ZOOM -> {
                    // Dynamic editorial whip-cut snap in first 320ms, then rising tension zoom
                    val whipImpulse = (1f - cutSnap) * 0.16f
                    scale = 1.10f + 0.14f * smooth + whipImpulse
                    tx = (1f - cutSnap) * 0.045f
                }
            }

            // Clamp translation safely inside scaled NDC bounds so no black border ever appears
            val maxShift = (scale - 1.0f).coerceAtLeast(0f)
            val safeTx = tx.coerceIn(-maxShift, maxShift)
            val safeTy = ty.coerceIn(-maxShift, maxShift)

            Matrix().apply {
                setScale(scale, scale)
                postTranslate(safeTx, safeTy)
            }
        }
    }

    private fun createVfxColorEffects(grade: VfxGrade): List<Effect> {
        return when (grade) {
            VfxGrade.CINEMA_TEAL_AMBER -> listOf(
                Contrast(0.16f),
                HslAdjustment.Builder()
                    .adjustSaturation(10f)
                    .build(),
                RgbAdjustment.Builder()
                    .setRedScale(1.04f)
                    .setGreenScale(1.00f)
                    .setBlueScale(0.95f)
                    .build()
            )
            VfxGrade.NOIR_MYSTERY -> listOf(
                Contrast(0.24f),
                HslAdjustment.Builder()
                    .adjustSaturation(-22f)
                    .adjustLightness(-5f)
                    .build(),
                RgbAdjustment.Builder()
                    .setRedScale(0.92f)
                    .setGreenScale(0.97f)
                    .setBlueScale(1.09f)
                    .build()
            )
            VfxGrade.GOLDEN_EMOTION -> listOf(
                Contrast(0.10f),
                HslAdjustment.Builder()
                    .adjustSaturation(12f)
                    .adjustLightness(3f)
                    .build(),
                RgbAdjustment.Builder()
                    .setRedScale(1.09f)
                    .setGreenScale(1.02f)
                    .setBlueScale(0.88f)
                    .build()
            )
            VfxGrade.VIVID_NATURE -> listOf(
                Contrast(0.14f),
                HslAdjustment.Builder()
                    .adjustSaturation(18f)
                    .build(),
                RgbAdjustment.Builder()
                    .setRedScale(0.98f)
                    .setGreenScale(1.05f)
                    .setBlueScale(1.02f)
                    .build()
            )
            VfxGrade.CRISP_DOCUMENTARY -> listOf(
                Contrast(0.18f),
                HslAdjustment.Builder()
                    .adjustSaturation(4f)
                    .build(),
                RgbAdjustment.Builder()
                    .setRedScale(1.00f)
                    .setGreenScale(1.01f)
                    .setBlueScale(1.03f)
                    .build()
            )
        }
    }
}
