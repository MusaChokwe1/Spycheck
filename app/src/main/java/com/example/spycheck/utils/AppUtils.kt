package com.csc.spycheck.utils

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager

fun Context.getInstalledApps(): List<AppInfo> {
    val pm: PackageManager = packageManager
    val apps = pm.getInstalledApplications(PackageManager.GET_META_DATA)

    return apps.filter { (it.flags and ApplicationInfo.FLAG_SYSTEM) == 0 } // only user apps
        .map {
            AppInfo(
                appName = it.loadLabel(pm).toString(),
                packageName = it.packageName,
                riskLevel = calculateRiskLevel(pm.getPackageInfo(it.packageName, PackageManager.GET_PERMISSIONS))
            )
        }
}

private fun calculateRiskLevel(pkgInfo: android.content.pm.PackageInfo): RiskLevel {
    val perms = pkgInfo.requestedPermissions ?: return RiskLevel.LOW

    return when {
        perms.any { it.contains("SMS") || it.contains("CALL") || it.contains("LOCATION") } -> RiskLevel.HIGH
        perms.any { it.contains("CAMERA") || it.contains("MICROPHONE") } -> RiskLevel.MEDIUM
        else -> RiskLevel.LOW
    }
}
