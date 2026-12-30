package com.example.data.system

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.os.Build
import com.example.data.model.InstalledAppInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class GameScanner(private val context: Context) {

    private val gameKeywords = listOf(
        "game", "pubg", "freefire", "free fire", "mobile legends", "mlbb",
        "genshin", "honkai", "cod", "call of duty", "fortnite", "roblox",
        "minecraft", "clash", "brawl", "valorant", "arena", "racing",
        "asphalt", "efootball", "fifa", "fc mobile", "shoot", "battle",
        "chess", "delta force", "blood strike", "wild rift", "honor of kings"
    )

    suspend fun scanLaunchableApps(): List<InstalledAppInfo> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val resolved = try {
            pm.queryIntentActivities(intent, 0)
        } catch (_: Exception) {
            emptyList()
        }

        val selfPkg = context.packageName
        val seen = mutableSetOf<String>()
        val results = mutableListOf<InstalledAppInfo>()

        for (ri in resolved) {
            val activityInfo = ri.activityInfo ?: continue
            val pkg = activityInfo.packageName ?: continue
            if (pkg == selfPkg || !seen.add(pkg)) continue

            val appInfo = activityInfo.applicationInfo
            val label = try {
                ri.loadLabel(pm).toString().ifBlank { pkg }
            } catch (_: Exception) {
                pkg
            }
            val icon = try {
                ri.loadIcon(pm)
            } catch (_: Exception) {
                null
            }

            val isGameCategory = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
                appInfo?.category == ApplicationInfo.CATEGORY_GAME
            val matchesKeyword = gameKeywords.any { kw ->
                label.lowercase().contains(kw) || pkg.lowercase().contains(kw)
            }

            results.add(
                InstalledAppInfo(
                    packageName = pkg,
                    appName = label,
                    isDetectedGame = isGameCategory || matchesKeyword,
                    icon = icon
                )
            )
        }

        results.sortedWith(
            compareByDescending<InstalledAppInfo> { it.isDetectedGame }
                .thenBy { it.appName.lowercase() }
        )
    }

    fun launchApp(packageName: String): Boolean {
        return try {
            val launchIntent = context.packageManager.getLaunchIntentForPackage(packageName)
            if (launchIntent != null) {
                launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(launchIntent)
                true
            } else {
                false
            }
        } catch (_: Exception) {
            false
        }
    }
}
