package com.example.data.system

import android.view.Choreographer
import com.example.data.model.FpsSnapshot
import kotlin.math.roundToInt

/**
 * Measures real on-device rendering FPS, frame time (ms), 1% low FPS, and jank
 * directly via Android's Choreographer vsync callback.
 */
class FpsMonitor(
    private val targetHzProvider: () -> Float,
    private val onSnapshot: (FpsSnapshot) -> Unit
) : Choreographer.FrameCallback {

    private var running = false
    private var lastFrameNs = 0L
    private var lastPublishNs = 0L

    private val recentFrameTimesMs = ArrayDeque<Float>(120)
    private val rollingHistoryMs = ArrayDeque<Float>(60)
    private var totalFrames = 0
    private var jankFrames = 0
    private var fpsSum = 0.0
    private var fpsSampleCount = 0

    fun start() {
        if (running) return
        running = true
        lastFrameNs = 0L
        lastPublishNs = 0L
        Choreographer.getInstance().postFrameCallback(this)
    }

    fun stop() {
        running = false
        Choreographer.getInstance().removeFrameCallback(this)
    }

    fun reset() {
        recentFrameTimesMs.clear()
        rollingHistoryMs.clear()
        totalFrames = 0
        jankFrames = 0
        fpsSum = 0.0
        fpsSampleCount = 0
        lastFrameNs = 0L
        onSnapshot(FpsSnapshot(targetHz = targetHzProvider()))
    }

    override fun doFrame(frameTimeNanos: Long) {
        if (!running) return
        if (lastFrameNs != 0L) {
            val deltaNs = frameTimeNanos - lastFrameNs
            if (deltaNs > 0L) {
                val frameMs = (deltaNs / 1_000_000f).coerceIn(1f, 250f)
                val targetHz = targetHzProvider().coerceAtLeast(30f)
                val targetBudgetMs = 1000f / targetHz

                totalFrames++
                if (frameMs > targetBudgetMs * 1.55f) {
                    jankFrames++
                }

                if (recentFrameTimesMs.size >= 120) recentFrameTimesMs.removeFirst()
                recentFrameTimesMs.addLast(frameMs)

                if (rollingHistoryMs.size >= 60) rollingHistoryMs.removeFirst()
                rollingHistoryMs.addLast(frameMs)

                val instFps = (1000f / frameMs).coerceIn(1f, targetHz + 10f)
                fpsSum += instFps
                fpsSampleCount++

                if (frameTimeNanos - lastPublishNs >= 180_000_000L) {
                    lastPublishNs = frameTimeNanos
                    val sortedDesc = recentFrameTimesMs.sortedDescending()
                    val worstSliceCount = (sortedDesc.size * 0.05f).roundToInt().coerceAtLeast(1)
                    val worstAvgMs = sortedDesc.take(worstSliceCount).average().toFloat().coerceAtLeast(1f)
                    val onePercentLow = (1000f / worstAvgMs).coerceIn(1f, targetHz)
                    val avgMs = recentFrameTimesMs.average().toFloat().coerceAtLeast(1f)
                    val currentFps = (1000f / avgMs).coerceIn(1f, targetHz)
                    val avgFps = if (fpsSampleCount > 0) (fpsSum / fpsSampleCount).toFloat() else currentFps
                    val stability = if (totalFrames > 0) {
                        (((totalFrames - jankFrames).toFloat() / totalFrames) * 100f).roundToInt().coerceIn(0, 100)
                    } else 100

                    onSnapshot(
                        FpsSnapshot(
                            currentFps = currentFps,
                            avgFps = avgFps,
                            onePercentLowFps = onePercentLow,
                            frameTimeMs = frameMs,
                            jankFrames = jankFrames,
                            totalFrames = totalFrames,
                            stabilityPercent = stability,
                            targetHz = targetHz,
                            frameTimeHistoryMs = rollingHistoryMs.toList()
                        )
                    )
                }
            }
        }
        lastFrameNs = frameTimeNanos
        Choreographer.getInstance().postFrameCallback(this)
    }
}
