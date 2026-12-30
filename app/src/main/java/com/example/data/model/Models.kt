package com.example.data.model

import android.graphics.drawable.Drawable
import androidx.room.Entity
import androidx.room.PrimaryKey

enum class AppLanguage(val code: String, val nativeLabel: String) {
    ENGLISH("en", "EN"),
    KHMER("km", "ខ្មែរ")
}

enum class OverlayHudStyle(
    val id: String,
    val labelEn: String,
    val labelKm: String
) {
    COMPACT("compact", "Compact", "តូច"),
    STANDARD("standard", "FPS + Hz", "FPS + Hz"),
    PRO("pro", "Pro HUD", "ពេញលេញ");

    companion object {
        fun fromId(id: String): OverlayHudStyle = entries.firstOrNull { it.id == id } ?: STANDARD
    }
}

enum class PerformanceMode(
    val id: String,
    val targetFps: Int,
    val labelEn: String,
    val labelKm: String,
    val descEn: String,
    val descKm: String
) {
    BALANCED(
        id = "balanced",
        targetFps = 60,
        labelEn = "Balanced",
        labelKm = "តុល្យភាព",
        descEn = "Smooth 60 FPS with steady battery drain",
        descKm = "60 FPS រលូន និងសន្សំថ្ម"
    ),
    HIGH_FPS(
        id = "high_fps",
        targetFps = 90,
        labelEn = "High FPS",
        labelKm = "FPS ខ្ពស់",
        descEn = "Prioritizes 90Hz frame pacing & memory headroom",
        descKm = "ផ្តោតលើល្បឿន 90Hz និងបង្កើន RAM"
    ),
    ESPORTS_MAX(
        id = "esports_max",
        targetFps = 120,
        labelEn = "Esports Max",
        labelKm = "Esports អតិបរមា",
        descEn = "Peak frame rate target, focus mode & full cleanup",
        descKm = "FPS អតិបរមា បិទការរំខាន និងសម្អាតពេញលេញ"
    ),
    COOLER_GUARD(
        id = "cooler_guard",
        targetFps = 45,
        labelEn = "Cooler Guard",
        labelKm = "ការពារកម្តៅ",
        descEn = "Reduces thermal throttling on long sessions",
        descKm = "កាត់បន្ថយកម្តៅទូរស័ព្ទពេលលេងយូរ"
    );

    companion object {
        fun fromId(id: String): PerformanceMode = entries.firstOrNull { it.id == id } ?: HIGH_FPS
    }
}

enum class ThermalState(val labelEn: String, val labelKm: String, val severity: Int) {
    COOL("Optimal", "ត្រជាក់ល្អ", 0),
    LIGHT("Warm", "ក្តៅតិច", 1),
    MODERATE("Elevated", "ក្តៅមធ្យម", 2),
    SEVERE("Throttling", "ក្តៅខ្លាំង", 3),
    CRITICAL("Critical", "គ្រោះថ្នាក់កម្តៅ", 4)
}

enum class NetworkTransport(val labelEn: String, val labelKm: String) {
    WIFI("Wi-Fi", "Wi-Fi"),
    CELLULAR("Cellular", "ទិន្នន័យចល័ត"),
    ETHERNET("Ethernet", "Ethernet"),
    OFFLINE("Offline", "គ្មានអ៊ីនធឺណិត")
}

data class DeviceTelemetry(
    val totalRamMb: Long = 0L,
    val availableRamMb: Long = 0L,
    val usedRamMb: Long = 0L,
    val ramUsagePercent: Int = 0,
    val isLowMemory: Boolean = false,
    val totalStorageGb: Float = 0f,
    val availableStorageGb: Float = 0f,
    val storageUsagePercent: Int = 0,
    val batteryPercent: Int = 0,
    val batteryTempCelsius: Float = 0f,
    val isCharging: Boolean = false,
    val isPowerSaveMode: Boolean = false,
    val thermalState: ThermalState = ThermalState.COOL,
    val currentRefreshRateHz: Float = 60f,
    val maxSupportedRefreshRateHz: Float = 60f,
    val supportedRefreshRates: List<Float> = listOf(60f),
    val screenResolution: String = "",
    val networkTransport: NetworkTransport = NetworkTransport.OFFLINE,
    val downlinkMbps: Int = 0,
    val isDndEnabled: Boolean = false,
    val hasDndPolicyAccess: Boolean = false,
    val cpuCores: Int = 0,
    val deviceModel: String = "",
    val androidVersion: String = "",
    val abiInfo: String = "",
    val readinessScore: Int = 0
)

data class BoostStepState(
    val labelEn: String,
    val labelKm: String,
    val progress: Float,
    val detail: String = ""
)

data class BoostResult(
    val ramBeforeMb: Long,
    val ramAfterMb: Long,
    val ramFreedMb: Long,
    val cacheClearedKb: Long,
    val backgroundAppsTrimmed: Int,
    val readinessBefore: Int,
    val readinessAfter: Int,
    val modeUsed: PerformanceMode,
    val timestamp: Long = System.currentTimeMillis()
)

data class PingRegion(
    val id: String,
    val nameEn: String,
    val nameKm: String,
    val host: String,
    val port: Int
)

val DEFAULT_PING_REGIONS = listOf(
    PingRegion("sg", "SEA / Singapore", "អាស៊ីអាគ្នេយ៍ (SG)", "1.1.1.1", 443),
    PingRegion("global", "Global DNS", "DNS សកល", "8.8.8.8", 443),
    PingRegion("dns9", "Quad9 Edge", "Quad9 Edge", "9.9.9.9", 443),
    PingRegion("backup", "Cloudflare Alt", "Cloudflare Alt", "1.0.0.1", 443)
)

data class PingSample(
    val latencyMs: Long,
    val success: Boolean,
    val timestamp: Long = System.currentTimeMillis()
)

data class PingReport(
    val region: PingRegion,
    val samples: List<PingSample> = emptyList(),
    val avgMs: Long = 0L,
    val minMs: Long = 0L,
    val maxMs: Long = 0L,
    val jitterMs: Long = 0L,
    val packetLossPercent: Int = 0,
    val isTesting: Boolean = false
)

data class FpsSnapshot(
    val currentFps: Float = 0f,
    val avgFps: Float = 0f,
    val onePercentLowFps: Float = 0f,
    val frameTimeMs: Float = 0f,
    val jankFrames: Int = 0,
    val totalFrames: Int = 0,
    val stabilityPercent: Int = 100,
    val targetHz: Float = 60f,
    val frameTimeHistoryMs: List<Float> = emptyList()
)

data class InstalledAppInfo(
    val packageName: String,
    val appName: String,
    val isDetectedGame: Boolean,
    val icon: Drawable? = null
)

@Entity(tableName = "game_profiles")
data class GameProfileEntity(
    @PrimaryKey val packageName: String,
    val displayName: String,
    val modeId: String = PerformanceMode.HIGH_FPS.id,
    val targetFps: Int = 90,
    val boostCount: Int = 0,
    val lastBoostedAt: Long = 0L,
    val addedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "boost_logs")
data class BoostLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val timestamp: Long = System.currentTimeMillis(),
    val modeId: String,
    val ramBeforeUsedMb: Long,
    val ramAfterUsedMb: Long,
    val ramFreedMb: Long,
    val cacheClearedKb: Long,
    val appsTrimmed: Int,
    val readinessScore: Int,
    val batteryTempCelsius: Float,
    val pingMs: Long = 0L,
    val measuredFps: Int = 0,
    val targetAppName: String = ""
)

data class UserPreferences(
    val language: AppLanguage = AppLanguage.ENGLISH,
    val autoClearCache: Boolean = true,
    val hapticFeedback: Boolean = true,
    val thermalGuard: Boolean = true,
    val defaultMode: PerformanceMode = PerformanceMode.HIGH_FPS,
    val fpsOverlayInApp: Boolean = true,
    val keepOverlayEverywhere: Boolean = false,
    val fpsOverlayStyle: OverlayHudStyle = OverlayHudStyle.STANDARD,
    val fpsOverlayOpacity: Float = 0.9f,
    val fpsOverlayScale: Float = 1.0f,
    val fpsOverlayShowRam: Boolean = true,
    val fpsOverlayShowTemp: Boolean = true
)
