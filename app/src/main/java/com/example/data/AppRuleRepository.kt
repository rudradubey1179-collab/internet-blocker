package com.example.data

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class AppRuleRepository(
    private val context: Context,
    private val dao: AppRuleDao
) {
    val allRules: Flow<List<AppRuleEntity>> = dao.observeAllRules()

    val appBlockedPackages: Flow<Set<String>> = dao.observeAppBlockedPackages().map { it.toSet() }

    val internetBlockedPackages: Flow<Set<String>> =
        dao.observeInternetBlockedPackages().map { it.toSet() }

    suspend fun getAppBlockedPackagesOnce(): Set<String> =
        dao.getAppBlockedPackagesOnce().toSet()

    suspend fun getInternetBlockedPackagesOnce(): Set<String> =
        dao.getInternetBlockedPackagesOnce().toSet()

    suspend fun setAppBlocked(packageName: String, blocked: Boolean) {
        if (packageName == context.packageName) return
        val existing = dao.getRule(packageName)
        val updated = (existing ?: AppRuleEntity(packageName)).copy(isAppBlocked = blocked)
        if (!updated.isAppBlocked && !updated.isInternetBlocked) {
            dao.delete(packageName)
        } else {
            dao.upsert(updated)
        }
    }

    suspend fun setInternetBlocked(packageName: String, blocked: Boolean) {
        if (packageName == context.packageName) return
        val existing = dao.getRule(packageName)
        val updated = (existing ?: AppRuleEntity(packageName)).copy(isInternetBlocked = blocked)
        if (!updated.isAppBlocked && !updated.isInternetBlocked) {
            dao.delete(packageName)
        } else {
            dao.upsert(updated)
        }
    }

    suspend fun loadLaunchableApps(): List<InstalledAppMetadata> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val selfPkg = context.packageName
        val launcherIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val resolved = pm.queryIntentActivities(launcherIntent, PackageManager.MATCH_ALL)
        val seen = LinkedHashSet<String>()
        val result = ArrayList<InstalledAppMetadata>(resolved.size)

        for (info in resolved) {
            val pkg = info.activityInfo?.packageName ?: continue
            if (pkg == selfPkg || !seen.add(pkg)) continue
            val label = runCatching { info.loadLabel(pm).toString() }.getOrDefault(pkg)
            val icon = runCatching { info.loadIcon(pm) }.getOrNull()
            result.add(InstalledAppMetadata(packageName = pkg, label = label, icon = icon))
        }

        result.sortWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.label })
        result
    }
}

data class InstalledAppMetadata(
    val packageName: String,
    val label: String,
    val icon: android.graphics.drawable.Drawable?
)
