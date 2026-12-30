package com.example.data.system

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.data.model.AppLanguage
import com.example.data.model.DeviceTelemetry
import com.example.data.model.GameProfileEntity
import com.example.data.model.OverlayHudStyle
import com.example.data.model.PerformanceMode
import com.example.data.model.ThermalState
import com.example.data.model.UserPreferences
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

enum class ConfigFileFormat(
    val extension: String,
    val mimeType: String,
    val label: String
) {
    CFG("cfg", "text/plain", ".CFG"),
    JSON("json", "application/json", ".JSON"),
    TXT("txt", "text/plain", ".TXT")
}

enum class DeviceTier(
    val labelEn: String,
    val labelKm: String,
    val recommendedGraphics: String,
    val recommendedRenderScale: Int,
    val recommendedShadows: String,
    val recommendedAa: String
) {
    ENTRY("Entry Tier", "កម្រិតមូលដ្ឋាន", "Smooth / Low", 75, "OFF", "OFF"),
    MID_RANGE("Mid-Range", "កម្រិតមធ្យម", "Smooth / Medium", 85, "LOW", "OFF"),
    UPPER_MID("Upper Mid", "កម្រិតខ្ពស់មធ្យម", "Balanced / High", 95, "MEDIUM", "2x MSAA"),
    FLAGSHIP("Flagship", "កម្រិតកំពូល", "HD / Ultra", 100, "HIGH", "4x MSAA")
}

data class ConfigGenerationOptions(
    val format: ConfigFileFormat = ConfigFileFormat.CFG,
    val targetMode: PerformanceMode = PerformanceMode.HIGH_FPS,
    val includeHardwareSpecs: Boolean = true,
    val includeGameProfiles: Boolean = true,
    val applyThermalCap: Boolean = true,
    val customProfileName: String = "PulseFPS_Config"
)

data class SavedConfigFile(
    val file: File,
    val name: String,
    val format: ConfigFileFormat,
    val sizeBytes: Long,
    val lastModified: Long
)

data class ImportedConfigProfile(
    val mode: PerformanceMode?,
    val hudStyle: OverlayHudStyle?,
    val hudOpacity: Float?,
    val hudScale: Float?,
    val showRam: Boolean?,
    val showTemp: Boolean?,
    val profileName: String
)

class FpsConfigGenerator(private val context: Context) {

    private val configsDir: File
        get() = File(context.filesDir, "fps_configs").apply { mkdirs() }

    fun classifyDevice(telemetry: DeviceTelemetry): DeviceTier {
        val ramGb = telemetry.totalRamMb / 1024f
        val cores = telemetry.cpuCores
        val maxHz = telemetry.maxSupportedRefreshRateHz
        return when {
            ramGb >= 10f && (cores >= 8 || maxHz >= 120f) -> DeviceTier.FLAGSHIP
            ramGb >= 6f && (cores >= 8 || maxHz >= 90f) -> DeviceTier.UPPER_MID
            ramGb >= 4f -> DeviceTier.MID_RANGE
            else -> DeviceTier.ENTRY
        }
    }

    fun recommendMode(telemetry: DeviceTelemetry): PerformanceMode {
        if (telemetry.thermalState.severity >= ThermalState.MODERATE.severity) {
            return PerformanceMode.COOLER_GUARD
        }
        return when (classifyDevice(telemetry)) {
            DeviceTier.FLAGSHIP -> if (telemetry.maxSupportedRefreshRateHz >= 120f) {
                PerformanceMode.ESPORTS_MAX
            } else PerformanceMode.HIGH_FPS
            DeviceTier.UPPER_MID -> PerformanceMode.HIGH_FPS
            DeviceTier.MID_RANGE -> PerformanceMode.BALANCED
            DeviceTier.ENTRY -> PerformanceMode.COOLER_GUARD
        }
    }

    fun buildFileName(options: ConfigGenerationOptions, telemetry: DeviceTelemetry): String {
        val safeName = options.customProfileName
            .trim()
            .replace(Regex("[^a-zA-Z0-9_-]"), "_")
            .trim('_')
            .ifBlank { "PulseFPS" }
        val effectiveFps = computeEffectiveFps(options, telemetry)
        return "${safeName}_${effectiveFps}fps.${options.format.extension}"
    }

    fun computeEffectiveFps(options: ConfigGenerationOptions, telemetry: DeviceTelemetry): Int {
        var fps = options.targetMode.targetFps
        if (options.applyThermalCap && telemetry.thermalState.severity >= ThermalState.MODERATE.severity) {
            fps = fps.coerceAtMost(60)
        }
        if (telemetry.maxSupportedRefreshRateHz >= 30f) {
            val maxHz = telemetry.maxSupportedRefreshRateHz.roundToInt()
            if (fps > maxHz && options.targetMode != PerformanceMode.ESPORTS_MAX) {
                fps = maxHz
            }
        }
        return fps
    }

    fun generateContent(
        options: ConfigGenerationOptions,
        telemetry: DeviceTelemetry,
        preferences: UserPreferences,
        gameProfiles: List<GameProfileEntity>
    ): String {
        val tier = classifyDevice(telemetry)
        val effectiveFps = computeEffectiveFps(options, telemetry)
        val dateStr = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())

        return when (options.format) {
            ConfigFileFormat.JSON -> generateJson(options, telemetry, preferences, gameProfiles, tier, effectiveFps, dateStr)
            ConfigFileFormat.CFG -> generateCfg(options, telemetry, preferences, gameProfiles, tier, effectiveFps, dateStr)
            ConfigFileFormat.TXT -> generateGuideTxt(options, telemetry, preferences, gameProfiles, tier, effectiveFps, dateStr)
        }
    }

    private fun generateJson(
        options: ConfigGenerationOptions,
        telemetry: DeviceTelemetry,
        preferences: UserPreferences,
        gameProfiles: List<GameProfileEntity>,
        tier: DeviceTier,
        effectiveFps: Int,
        dateStr: String
    ): String {
        val root = JSONObject().apply {
            put("schema", "pulsefps.profile.v1")
            put("profile_name", options.customProfileName.ifBlank { "PulseFPS_Config" })
            put("generated_at", dateStr)
            put("device_tier", tier.labelEn)
            put("note", "Safe Android optimization helper profile. Does not modify protected game APKs/data.")

            put("performance_target", JSONObject().apply {
                put("mode_id", options.targetMode.id)
                put("mode_label", options.targetMode.labelEn)
                put("target_fps", effectiveFps)
                put("frame_budget_ms", ((1000f / effectiveFps.coerceAtLeast(30)) * 10f).roundToInt() / 10f)
                put("graphics_preset", tier.recommendedGraphics)
                put("render_scale_percent", tier.recommendedRenderScale)
                put("shadows", tier.recommendedShadows)
                put("anti_aliasing", tier.recommendedAa)
                put("thermal_guard_cap", options.applyThermalCap)
            })

            put("fps_hud_settings", JSONObject().apply {
                put("style", preferences.fpsOverlayStyle.id)
                put("opacity", (preferences.fpsOverlayOpacity * 100).roundToInt() / 100.0)
                put("scale", (preferences.fpsOverlayScale * 100).roundToInt() / 100.0)
                put("show_ram", preferences.fpsOverlayShowRam)
                put("show_temp", preferences.fpsOverlayShowTemp)
            })

            if (options.includeHardwareSpecs) {
                put("device_hardware", JSONObject().apply {
                    put("model", telemetry.deviceModel)
                    put("android_version", telemetry.androidVersion)
                    put("cpu_cores", telemetry.cpuCores)
                    put("abi", telemetry.abiInfo)
                    put("total_ram_mb", telemetry.totalRamMb)
                    put("available_ram_mb", telemetry.availableRamMb)
                    put("screen_resolution", telemetry.screenResolution)
                    put("current_hz", telemetry.currentRefreshRateHz.roundToInt())
                    put("max_supported_hz", telemetry.maxSupportedRefreshRateHz.roundToInt())
                    put("battery_temp_c", telemetry.batteryTempCelsius)
                    put("thermal_state", telemetry.thermalState.labelEn)
                    put("readiness_score", telemetry.readinessScore)
                })
            }

            if (options.includeGameProfiles && gameProfiles.isNotEmpty()) {
                val arr = JSONArray()
                gameProfiles.forEach { profile ->
                    arr.put(
                        JSONObject().apply {
                            put("name", profile.displayName)
                            put("package", profile.packageName)
                            put("mode", profile.modeId)
                            put("target_fps", profile.targetFps)
                        }
                    )
                }
                put("games", arr)
            }
        }
        return root.toString(2)
    }

    private fun generateCfg(
        options: ConfigGenerationOptions,
        telemetry: DeviceTelemetry,
        preferences: UserPreferences,
        gameProfiles: List<GameProfileEntity>,
        tier: DeviceTier,
        effectiveFps: Int,
        dateStr: String
    ): String = buildString {
        appendLine("// ==============================================")
        appendLine("// PulseFPS Phone Performance Helper Config (.cfg)")
        appendLine("// Generated : $dateStr")
        appendLine("// Profile   : ${options.customProfileName.ifBlank { "PulseFPS_Config" }}")
        appendLine("// Tier      : ${tier.labelEn}")
        appendLine("// Safe Note : Reference & PulseFPS import config.")
        appendLine("//             Does not hack/modify game files.")
        appendLine("// ==============================================")
        appendLine()
        appendLine("[PERFORMANCE_PROFILE]")
        appendLine("mode=${options.targetMode.id}")
        appendLine("target_fps=$effectiveFps")
        appendLine("frame_time_budget_ms=${"%.1f".format(1000f / effectiveFps.coerceAtLeast(30))}")
        appendLine("recommended_graphics=${tier.recommendedGraphics}")
        appendLine("render_scale_pct=${tier.recommendedRenderScale}")
        appendLine("shadows=${tier.recommendedShadows}")
        appendLine("anti_aliasing=${tier.recommendedAa}")
        appendLine("thermal_cap_enabled=${options.applyThermalCap}")
        appendLine("auto_clear_cache=${preferences.autoClearCache}")
        appendLine("focus_dnd_recommended=true")
        appendLine()
        appendLine("[DISPLAY_HUD]")
        appendLine("hud_style=${preferences.fpsOverlayStyle.id}")
        appendLine("hud_opacity=${"%.2f".format(preferences.fpsOverlayOpacity)}")
        appendLine("hud_scale=${"%.2f".format(preferences.fpsOverlayScale)}")
        appendLine("hud_show_ram=${preferences.fpsOverlayShowRam}")
        appendLine("hud_show_temp=${preferences.fpsOverlayShowTemp}")
        if (options.includeHardwareSpecs) {
            appendLine()
            appendLine("[DEVICE_SNAPSHOT]")
            appendLine("model=${telemetry.deviceModel}")
            appendLine("os=${telemetry.androidVersion}")
            appendLine("cpu_cores=${telemetry.cpuCores}")
            appendLine("ram_total_mb=${telemetry.totalRamMb}")
            appendLine("ram_free_mb=${telemetry.availableRamMb}")
            appendLine("display_resolution=${telemetry.screenResolution}")
            appendLine("display_hz_current=${telemetry.currentRefreshRateHz.roundToInt()}")
            appendLine("display_hz_max=${telemetry.maxSupportedRefreshRateHz.roundToInt()}")
            appendLine("battery_temp_c=${"%.1f".format(telemetry.batteryTempCelsius)}")
            appendLine("readiness_score=${telemetry.readinessScore}")
        }
        if (options.includeGameProfiles && gameProfiles.isNotEmpty()) {
            appendLine()
            appendLine("[GAME_PROFILES]")
            gameProfiles.forEach { g ->
                appendLine("game.${g.packageName}=${g.targetFps}fps:${g.modeId}")
            }
        }
    }

    private fun generateGuideTxt(
        options: ConfigGenerationOptions,
        telemetry: DeviceTelemetry,
        preferences: UserPreferences,
        gameProfiles: List<GameProfileEntity>,
        tier: DeviceTier,
        effectiveFps: Int,
        dateStr: String
    ): String {
        val isKm = preferences.language == AppLanguage.KHMER
        return if (isKm) {
            buildString {
                appendLine("============================================")
                appendLine("ឯកសារជំនួយបង្កើន FPS ទូរស័ព្ទ (PulseFPS)")
                appendLine("============================================")
                appendLine("កាលបរិច្ឆេទ : $dateStr")
                appendLine("កម្រិតម៉ាស៊ីន : ${tier.labelKm}")
                appendLine("ទម្រង់ណែនាំ : ${options.targetMode.labelKm} ($effectiveFps FPS)")
                appendLine()
                appendLine("១. ការកំណត់ក្រាហ្វិកក្នុងហ្គេមដែលណែនាំ")
                appendLine("• Graphics Preset : ${tier.recommendedGraphics}")
                appendLine("• Target FPS      : $effectiveFps FPS")
                appendLine("• Render Scale    : ${tier.recommendedRenderScale}%")
                appendLine("• Shadows         : ${tier.recommendedShadows}")
                appendLine("• Anti-Aliasing   : ${tier.recommendedAa}")
                appendLine()
                appendLine("២. ការកំណត់ទូរស័ព្ទដើម្បីកាត់បន្ថយ Lag")
                appendLine("• បើកអេក្រង់ ${telemetry.maxSupportedRefreshRateHz.roundToInt()}Hz ក្នុង Settings -> Display")
                appendLine("• បិទ Power Saver / Battery Saver ពេលលេងហ្គេម")
                appendLine("• បើក Do Not Disturb (DND) កុំឱ្យការជូនដំណឹងរំខាន")
                appendLine("• ចុច Turbo Boost មុនពេលចូលលេង ដើម្បីបង្កើន RAM ទំនេរ")
                appendLine("• កុំសាកថ្មខណៈពេលលេងហ្គេមធ្ងន់ៗ ដើម្បីការពារកម្តៅ")
                if (options.includeHardwareSpecs) {
                    appendLine()
                    appendLine("៣. ព័ត៌មានទូរស័ព្ទរបស់អ្នក")
                    appendLine("• ម៉ូដែល : ${telemetry.deviceModel}")
                    appendLine("• ប្រព័ន្ធ : ${telemetry.androidVersion}")
                    appendLine("• CPU / RAM : ${telemetry.cpuCores} Cores • ${telemetry.totalRamMb} MB")
                    appendLine("• កម្តៅបច្ចុប្បន្ន : ${"%.1f".format(telemetry.batteryTempCelsius)}°C (${telemetry.thermalState.labelKm})")
                }
                if (options.includeGameProfiles && gameProfiles.isNotEmpty()) {
                    appendLine()
                    appendLine("៤. បញ្ជីហ្គេមរបស់អ្នក")
                    gameProfiles.forEach {
                        appendLine("• ${it.displayName} -> ${it.targetFps} FPS (${it.modeId})")
                    }
                }
                appendLine()
                appendLine("*សុវត្ថិភាព៖ ឯកសារនេះមិនកែប្រែឯកសារហ្គេម ឬ Root ម៉ាស៊ីនទេ។")
            }
        } else {
            buildString {
                appendLine("============================================")
                appendLine("PulseFPS Phone FPS Optimization Helper Guide")
                appendLine("============================================")
                appendLine("Generated   : $dateStr")
                appendLine("Device Tier : ${tier.labelEn}")
                appendLine("Target Mode : ${options.targetMode.labelEn} ($effectiveFps FPS)")
                appendLine()
                appendLine("1. Recommended In-Game Graphics Settings")
                appendLine("• Graphics Preset : ${tier.recommendedGraphics}")
                appendLine("• Target FPS      : $effectiveFps FPS")
                appendLine("• Render Scale    : ${tier.recommendedRenderScale}%")
                appendLine("• Shadows         : ${tier.recommendedShadows}")
                appendLine("• Anti-Aliasing   : ${tier.recommendedAa}")
                appendLine()
                appendLine("2. Android Performance Checklist (Zero-Root)")
                appendLine("• Set display refresh rate to ${telemetry.maxSupportedRefreshRateHz.roundToInt()}Hz in Display Settings")
                appendLine("• Disable Battery Saver while gaming to prevent CPU throttling")
                appendLine("• Enable Do Not Disturb (DND) to stop pop-up frame drops")
                appendLine("• Run PulseFPS Turbo Boost before launching heavy games")
                appendLine("• Avoid fast-charging during extended matches to reduce heat")
                if (options.includeHardwareSpecs) {
                    appendLine()
                    appendLine("3. Device Telemetry Snapshot")
                    appendLine("• Model     : ${telemetry.deviceModel}")
                    appendLine("• OS        : ${telemetry.androidVersion}")
                    appendLine("• CPU / RAM : ${telemetry.cpuCores} Cores • ${telemetry.totalRamMb} MB")
                    appendLine("• Temp      : ${"%.1f".format(telemetry.batteryTempCelsius)}°C (${telemetry.thermalState.labelEn})")
                }
                if (options.includeGameProfiles && gameProfiles.isNotEmpty()) {
                    appendLine()
                    appendLine("4. Saved Game Profiles")
                    gameProfiles.forEach {
                        appendLine("• ${it.displayName} -> ${it.targetFps} FPS (${it.modeId})")
                    }
                }
                appendLine()
                appendLine("*Safety: Safe reference helper file. No root or game APK modification.")
            }
        }
    }

    fun saveInternalConfig(fileName: String, content: String): SavedConfigFile {
        val file = File(configsDir, fileName)
        file.writeText(content, Charsets.UTF_8)
        return file.toSavedConfigFile()
    }

    fun listSavedConfigs(): List<SavedConfigFile> {
        return configsDir.listFiles()
            ?.filter { it.isFile }
            ?.sortedByDescending { it.lastModified() }
            ?.map { it.toSavedConfigFile() }
            .orEmpty()
    }

    fun deleteSavedConfig(file: File): Boolean {
        return try {
            file.exists() && file.delete()
        } catch (_: Exception) {
            false
        }
    }

    fun writeToDocumentUri(uri: Uri, content: String): Boolean {
        return try {
            context.contentResolver.openOutputStream(uri)?.use { stream ->
                stream.write(content.toByteArray(Charsets.UTF_8))
                stream.flush()
            } != null
        } catch (_: Exception) {
            false
        }
    }

    fun readFromDocumentUri(uri: Uri): String? {
        return try {
            context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use {
                it.readText()
            }
        } catch (_: Exception) {
            null
        }
    }

    fun parseImportedJson(rawContent: String): ImportedConfigProfile? {
        return try {
            val json = JSONObject(rawContent)
            val perf = json.optJSONObject("performance_target")
            val hud = json.optJSONObject("fps_hud_settings")
            val mode = perf?.optString("mode_id")?.takeIf { it.isNotBlank() }?.let {
                PerformanceMode.fromId(it)
            }
            val style = hud?.optString("style")?.takeIf { it.isNotBlank() }?.let {
                OverlayHudStyle.fromId(it)
            }
            val opacity = hud?.takeIf { it.has("opacity") }?.optDouble("opacity")?.toFloat()?.coerceIn(0.45f, 1f)
            val scale = hud?.takeIf { it.has("scale") }?.optDouble("scale")?.toFloat()?.coerceIn(0.85f, 1.25f)
            val showRam = hud?.takeIf { it.has("show_ram") }?.optBoolean("show_ram")
            val showTemp = hud?.takeIf { it.has("show_temp") }?.optBoolean("show_temp")
            val name = json.optString("profile_name").ifBlank { "Imported Profile" }
            if (mode == null && style == null) null else {
                ImportedConfigProfile(mode, style, opacity, scale, showRam, showTemp, name)
            }
        } catch (_: Exception) {
            null
        }
    }

    fun shareFile(file: File, format: ConfigFileFormat): Boolean {
        return try {
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = format.mimeType
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, file.name)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(shareIntent, "Share FPS Helper File").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
            true
        } catch (_: Exception) {
            false
        }
    }

    private fun File.toSavedConfigFile(): SavedConfigFile {
        val ext = extension.lowercase()
        val fmt = ConfigFileFormat.entries.firstOrNull { it.extension == ext } ?: ConfigFileFormat.TXT
        return SavedConfigFile(
            file = this,
            name = name,
            format = fmt,
            sizeBytes = length(),
            lastModified = lastModified()
        )
    }
}
