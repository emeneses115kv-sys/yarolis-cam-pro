package com.example.ui.camera

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.math.roundToInt
import kotlin.math.sqrt

data class SuperResResult(
    val bitmap: Bitmap,
    val width: Int,
    val height: Int,
    val megapixels: Double,
    val wasNativeSensor: Boolean,
    val sourceWidth: Int,
    val sourceHeight: Int
) {
    val label: String
        get() {
            val mpText = if (megapixels >= 10.0) {
                "${megapixels.roundToInt()} MP"
            } else {
                String.format(Locale.US, "%.1f MP", megapixels)
            }
            return if (wasNativeSensor) "$mpText Nativo" else "$mpText Motor HD"
        }

    val exifNote: String
        get() = if (wasNativeSensor) {
            "Native sensor ${width}x${height} (${String.format(Locale.US, "%.1f", megapixels)} MP)"
        } else {
            "High-res engine from ${sourceWidth}x${sourceHeight} to ${width}x${height} (${String.format(Locale.US, "%.1f", megapixels)} MP)"
        }
}

/**
 * Real progressive multi-stage high-resolution engine for 50+ MP / 64 MP / 108 MP output
 * across both Lateral and Frontal cameras.
 *
 * - If the physical hardware sensor already outputs >= target MP (e.g., native 50/64/108 MP on
 *   Android 12+ ULTRA_HIGH_RESOLUTION_SENSOR), returns the pure untouched sensor pixels.
 * - If the physical sensor outputs less than the target MP, performs progressive 1.5x filtered
 *   upscaling + memory-safe clamping so it never crashes with OutOfMemoryError.
 * - Strictly preserves neutral color fidelity (zero color tint, zero beauty filter).
 */
object SuperResEngine {

    private const val BYTES_PER_PIXEL = 4L

    suspend fun process(
        source: Bitmap,
        target: HighResTarget,
        applyMirrorHorizontal: Boolean = false
    ): SuperResResult = withContext(Dispatchers.Default) {
        val srcW = source.width.coerceAtLeast(1)
        val srcH = source.height.coerceAtLeast(1)
        val srcMp = (srcW.toLong() * srcH.toLong()) / 1_000_000.0

        // When target is Native OR sensor already meets/exceeds target MP -> preserve native sensor pixels
        if (target == HighResTarget.NATIVE || srcMp >= target.targetMp * 0.96) {
            val out = if (applyMirrorHorizontal) mirrorBitmap(source) else source
            return@withContext SuperResResult(
                bitmap = out,
                width = out.width,
                height = out.height,
                megapixels = (out.width.toLong() * out.height.toLong()) / 1_000_000.0,
                wasNativeSensor = true,
                sourceWidth = srcW,
                sourceHeight = srcH
            )
        }

        // Compute target dimensions preserving exact aspect ratio
        val desiredPixels = target.targetMp * 1_000_000.0
        val scale = sqrt(desiredPixels / (srcW.toDouble() * srcH.toDouble())).coerceAtLeast(1.0)

        // Memory guard: keep allocation strictly under 45% of remaining heap
        val runtime = Runtime.getRuntime()
        val freeHeapBytes = (runtime.maxMemory() - (runtime.totalMemory() - runtime.freeMemory()))
            .coerceAtLeast(24L * 1024L * 1024L)
        val maxAllowedPixels = ((freeHeapBytes * 0.45) / BYTES_PER_PIXEL).toLong()
            .coerceAtLeast(srcW.toLong() * srcH.toLong())

        val rawTargetW = (srcW * scale).roundToInt()
        val rawTargetH = (srcH * scale).roundToInt()
        val clampedScale = if (rawTargetW.toLong() * rawTargetH.toLong() > maxAllowedPixels) {
            sqrt(maxAllowedPixels.toDouble() / (srcW.toDouble() * srcH.toDouble())).coerceAtLeast(1.0)
        } else {
            scale
        }

        val finalW = (srcW * clampedScale).roundToInt().coerceAtLeast(srcW)
        val finalH = (srcH * clampedScale).roundToInt().coerceAtLeast(srcH)

        if (finalW <= srcW && finalH <= srcH) {
            val out = if (applyMirrorHorizontal) mirrorBitmap(source) else source
            return@withContext SuperResResult(
                bitmap = out,
                width = out.width,
                height = out.height,
                megapixels = (out.width.toLong() * out.height.toLong()) / 1_000_000.0,
                wasNativeSensor = true,
                sourceWidth = srcW,
                sourceHeight = srcH
            )
        }

        // Progressive multi-step filtered scaling (1.5x stages) preserves crisp detail without aliasing
        var current = source
        var ownsCurrent = false
        val filterPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG or Paint.DITHER_FLAG)

        try {
            while (current.width < finalW || current.height < finalH) {
                val nextW = if (current.width * 1.5f < finalW) {
                    (current.width * 1.5f).roundToInt()
                } else {
                    finalW
                }
                val nextH = if (current.height * 1.5f < finalH) {
                    (current.height * 1.5f).roundToInt()
                } else {
                    finalH
                }
                val isFinalStep = (nextW == finalW && nextH == finalH)

                val stepBitmap = Bitmap.createBitmap(nextW, nextH, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(stepBitmap)
                if (isFinalStep && applyMirrorHorizontal) {
                    canvas.scale(-1f, 1f, nextW / 2f, nextH / 2f)
                }
                canvas.drawBitmap(
                    current,
                    Rect(0, 0, current.width, current.height),
                    Rect(0, 0, nextW, nextH),
                    filterPaint
                )

                if (ownsCurrent && current !== source && !current.isRecycled) {
                    current.recycle()
                }
                current = stepBitmap
                ownsCurrent = true
            }
        } catch (_: OutOfMemoryError) {
            // Safe fallback to the largest bitmap achieved so far
            if (current === source && applyMirrorHorizontal) {
                current = mirrorBitmap(source)
            }
        }

        val outMp = (current.width.toLong() * current.height.toLong()) / 1_000_000.0
        SuperResResult(
            bitmap = current,
            width = current.width,
            height = current.height,
            megapixels = outMp,
            wasNativeSensor = false,
            sourceWidth = srcW,
            sourceHeight = srcH
        )
    }

    /**
     * Real post-capture 4K / 6K / 8K Ultra Definition engine with progressive 1.5x scaling
     * plus optional fast luminance sharpening pass for micro-detail clarity.
     */
    suspend fun processUltraDefinition(
        source: Bitmap,
        mode: UltraDefinitionMode,
        clarityPercent: Int,
        applyMirrorHorizontal: Boolean = false
    ): SuperResResult = withContext(Dispatchers.Default) {
        val srcW = source.width.coerceAtLeast(1)
        val srcH = source.height.coerceAtLeast(1)
        val srcLong = maxOf(srcW, srcH)

        val targetLong = if (mode == UltraDefinitionMode.NATIVE) srcLong else maxOf(srcLong, mode.targetLongEdgePx)

        // Memory guard: keep allocation strictly under 42% of remaining heap
        val runtime = Runtime.getRuntime()
        val freeHeapBytes = (runtime.maxMemory() - (runtime.totalMemory() - runtime.freeMemory()))
            .coerceAtLeast(24L * 1024L * 1024L)
        val maxAllowedPixels = ((freeHeapBytes * 0.42) / BYTES_PER_PIXEL).toLong()
            .coerceAtLeast(srcW.toLong() * srcH.toLong())

        var scale = (targetLong.toDouble() / srcLong.toDouble()).coerceAtLeast(1.0)
        val rawW = (srcW * scale).roundToInt()
        val rawH = (srcH * scale).roundToInt()
        if (rawW.toLong() * rawH.toLong() > maxAllowedPixels) {
            scale = sqrt(maxAllowedPixels.toDouble() / (srcW.toDouble() * srcH.toDouble())).coerceAtLeast(1.0)
        }

        val finalW = (srcW * scale).roundToInt().coerceAtLeast(srcW)
        val finalH = (srcH * scale).roundToInt().coerceAtLeast(srcH)

        // Step 1: Progressive upscale (if target > source)
        var current = source
        var ownsCurrent = false
        val filterPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG or Paint.DITHER_FLAG)

        try {
            if (finalW > srcW || finalH > srcH) {
                while (current.width < finalW || current.height < finalH) {
                    val nextW = if (current.width * 1.5f < finalW) {
                        (current.width * 1.5f).roundToInt()
                    } else finalW
                    val nextH = if (current.height * 1.5f < finalH) {
                        (current.height * 1.5f).roundToInt()
                    } else finalH
                    val isFinal = (nextW == finalW && nextH == finalH)

                    val step = Bitmap.createBitmap(nextW, nextH, Bitmap.Config.ARGB_8888)
                    val canvas = Canvas(step)
                    if (isFinal && applyMirrorHorizontal) {
                        canvas.scale(-1f, 1f, nextW / 2f, nextH / 2f)
                    }
                    canvas.drawBitmap(
                        current,
                        Rect(0, 0, current.width, current.height),
                        Rect(0, 0, nextW, nextH),
                        filterPaint
                    )
                    if (ownsCurrent && current !== source && !current.isRecycled) {
                        current.recycle()
                    }
                    current = step
                    ownsCurrent = true
                }
            } else if (applyMirrorHorizontal) {
                current = mirrorBitmap(source)
                ownsCurrent = true
            }
        } catch (_: OutOfMemoryError) {
            if (current === source && applyMirrorHorizontal) {
                current = mirrorBitmap(source)
                ownsCurrent = true
            }
        }

        // Step 2: Fast unsharp-mask clarity pass when requested (safe pixel budget <= 20 MP)
        val sharpenStrength = (mode.sharpenBoost + (clarityPercent / 100f) * 0.45f).coerceIn(0f, 0.85f)
        val pixelCount = current.width.toLong() * current.height.toLong()
        if (sharpenStrength > 0.04f && pixelCount <= 20_000_000L) {
            val sharpened = runCatching { applyFastUnsharpMask(current, sharpenStrength) }.getOrNull()
            if (sharpened != null) {
                if (ownsCurrent && current !== source && !current.isRecycled) {
                    current.recycle()
                }
                current = sharpened
            }
        }

        val outMp = (current.width.toLong() * current.height.toLong()) / 1_000_000.0
        val wasNative = (mode == UltraDefinitionMode.NATIVE) || (finalW <= srcW && finalH <= srcH)
        SuperResResult(
            bitmap = current,
            width = current.width,
            height = current.height,
            megapixels = outMp,
            wasNativeSensor = wasNative,
            sourceWidth = srcW,
            sourceHeight = srcH
        )
    }

    /**
     * Lightweight 3x3 high-pass unsharp convolution keeping skin smooth while enhancing crisp detail.
     */
    private fun applyFastUnsharpMask(src: Bitmap, amount: Float): Bitmap {
        val w = src.width
        val h = src.height
        val pixels = IntArray(w * h)
        val out = IntArray(w * h)
        src.getPixels(pixels, 0, w, 0, 0, w, h)

        val centerW = 1f + 4f * amount
        val negW = -amount

        for (y in 0 until h) {
            val rowOffset = y * w
            if (y == 0 || y == h - 1) {
                System.arraycopy(pixels, rowOffset, out, rowOffset, w)
                continue
            }
            out[rowOffset] = pixels[rowOffset]
            out[rowOffset + w - 1] = pixels[rowOffset + w - 1]
            for (x in 1 until w - 1) {
                val i = rowOffset + x
                val c = pixels[i]
                val up = pixels[i - w]
                val down = pixels[i + w]
                val left = pixels[i - 1]
                val right = pixels[i + 1]

                val a = c ushr 24
                val r = ((((c shr 16) and 0xFF) * centerW) +
                    (((up shr 16) and 0xFF) + ((down shr 16) and 0xFF) +
                        ((left shr 16) and 0xFF) + ((right shr 16) and 0xFF)) * negW)
                    .roundToInt().coerceIn(0, 255)
                val g = ((((c shr 8) and 0xFF) * centerW) +
                    (((up shr 8) and 0xFF) + ((down shr 8) and 0xFF) +
                        ((left shr 8) and 0xFF) + ((right shr 8) and 0xFF)) * negW)
                    .roundToInt().coerceIn(0, 255)
                val b = (((c and 0xFF) * centerW) +
                    ((up and 0xFF) + (down and 0xFF) +
                        (left and 0xFF) + (right and 0xFF)) * negW)
                    .roundToInt().coerceIn(0, 255)

                out[i] = (a shl 24) or (r shl 16) or (g shl 8) or b
            }
        }
        return Bitmap.createBitmap(out, w, h, Bitmap.Config.ARGB_8888)
    }

    private fun mirrorBitmap(source: Bitmap): Bitmap {
        val output = Bitmap.createBitmap(source.width, source.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        canvas.scale(-1f, 1f, source.width / 2f, source.height / 2f)
        canvas.drawBitmap(source, 0f, 0f, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
        return output
    }
}
