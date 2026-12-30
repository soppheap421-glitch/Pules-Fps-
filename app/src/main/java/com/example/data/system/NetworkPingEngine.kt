package com.example.data.system

import com.example.data.model.PingRegion
import com.example.data.model.PingReport
import com.example.data.model.PingSample
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.net.InetSocketAddress
import java.net.Socket
import kotlin.math.abs
import kotlin.math.roundToInt

class NetworkPingEngine {

    suspend fun runPingTest(
        region: PingRegion,
        sampleCount: Int = 8,
        onProgress: (PingReport) -> Unit
    ): PingReport = withContext(Dispatchers.IO) {
        val samples = mutableListOf<PingSample>()
        onProgress(PingReport(region = region, samples = emptyList(), isTesting = true))

        repeat(sampleCount) { index ->
            val sample = measureTcpHandshake(region.host, region.port)
            samples.add(sample)
            onProgress(buildReport(region, samples, isTesting = index < sampleCount - 1))
            if (index < sampleCount - 1) {
                delay(180)
            }
        }
        buildReport(region, samples, isTesting = false)
    }

    private fun measureTcpHandshake(host: String, port: Int, timeoutMs: Int = 1800): PingSample {
        val socket = Socket()
        return try {
            val startNs = System.nanoTime()
            socket.connect(InetSocketAddress(host, port), timeoutMs)
            val elapsedMs = ((System.nanoTime() - startNs) / 1_000_000L).coerceAtLeast(1L)
            PingSample(latencyMs = elapsedMs, success = true)
        } catch (_: Exception) {
            PingSample(latencyMs = 0L, success = false)
        } finally {
            try {
                socket.close()
            } catch (_: Exception) {
                // Ignore
            }
        }
    }

    private fun buildReport(region: PingRegion, samples: List<PingSample>, isTesting: Boolean): PingReport {
        val okSamples = samples.filter { it.success }.map { it.latencyMs }
        val lossPercent = if (samples.isNotEmpty()) {
            (((samples.size - okSamples.size).toFloat() / samples.size) * 100f).roundToInt()
        } else 0
        val avg = if (okSamples.isNotEmpty()) okSamples.average().roundToInt().toLong() else 0L
        val min = okSamples.minOrNull() ?: 0L
        val max = okSamples.maxOrNull() ?: 0L
        val jitter = if (okSamples.size >= 2) {
            var diffSum = 0L
            for (i in 1 until okSamples.size) {
                diffSum += abs(okSamples[i] - okSamples[i - 1])
            }
            diffSum / (okSamples.size - 1)
        } else 0L

        return PingReport(
            region = region,
            samples = samples.toList(),
            avgMs = avg,
            minMs = min,
            maxMs = max,
            jitterMs = jitter,
            packetLossPercent = lossPercent,
            isTesting = isTesting
        )
    }
}
