package com.example.spycheck.ui.screens

import android.app.ActivityManager
import android.app.usage.UsageStatsManager
import android.content.Context
import android.os.Environment
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.*

data class AppUsageInfo(
    val name: String,
    val apkSizeMb: Long,
    val foregroundTimeMin: Long,
    val networkUsageMb: Long,
    val memoryUsageMb: Long
)

@Composable
fun ReportScreen(navController: NavHostController) {
    val context = LocalContext.current
    val scrollState = rememberScrollState()

    val appUsages = remember { fetchInstalledApps(context) }

    val totalApps = appUsages.size
    val totalSizeMb = appUsages.sumOf { it.apkSizeMb }
    val totalNetworkMb = appUsages.sumOf { it.networkUsageMb }
    val totalMemoryMb = appUsages.sumOf { it.memoryUsageMb }
    val topApp = appUsages.maxByOrNull { it.foregroundTimeMin }?.name ?: "N/A"
    val heavyApps = appUsages.filter { it.apkSizeMb > 100 || it.foregroundTimeMin > 60 || it.memoryUsageMb > 200 }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF5F5F5))
            .padding(16.dp)
            .verticalScroll(scrollState)
    ) {
        Text("Device Report", style = MaterialTheme.typography.titleLarge)
        Spacer(modifier = Modifier.height(16.dp))

        Text("Device Overview", style = MaterialTheme.typography.titleMedium)
        Spacer(modifier = Modifier.height(8.dp))
        Text("Total installed apps: $totalApps")
        Text("Total app storage: ${formatSize(totalSizeMb)}")
        Text("Total data usage (last 24h): ${formatSize(totalNetworkMb)}")
        Text("Most used app: $topApp")
        Spacer(modifier = Modifier.height(16.dp))

        Text("⚠ Resource Alerts", style = MaterialTheme.typography.titleMedium)
        Spacer(modifier = Modifier.height(8.dp))
        if (heavyApps.isNotEmpty()) {
            heavyApps.forEach { heavyApp ->
                Text("- ${heavyApp.name}: ${formatSize(heavyApp.apkSizeMb)}")
            }
        } else {
            Text("All apps are within normal usage limits.")
        }
        Spacer(modifier = Modifier.height(24.dp))
    }
}

// Format MB/GB
fun formatSize(sizeMb: Long): String {
    return if (sizeMb >= 1024) {
        String.format("%.2f GB", sizeMb.toDouble() / 1024)
    } else {
        "$sizeMb MB"
    }
}

// Fetch installed apps with actual usage stats
fun fetchInstalledApps(context: Context): List<AppUsageInfo> {
    val pm = context.packageManager
    val packages = pm.getInstalledApplications(0)

    val usageStatsManager = context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
    val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager

    val endTime = System.currentTimeMillis()
    val startTime = endTime - 24 * 60 * 60 * 1000L // last 24 hours

    val appUsages = mutableListOf<AppUsageInfo>()

    for (app in packages) {
        val appName = pm.getApplicationLabel(app).toString()

        // APK size
        val apkSizeMb = File(app.sourceDir).length() / (1024 * 1024)

        // Foreground time
        val stats = usageStatsManager.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, startTime, endTime)
        val appStat = stats.find { it.packageName == app.packageName }
        val foregroundTimeMin = (appStat?.totalTimeInForeground as? Long ?: 0L) / 60000L

        // Network usage (placeholder)
        val networkUsageMb = 0L // requires special permission

        // Memory usage
        val memInfoArray = activityManager.getProcessMemoryInfo(intArrayOf(app.uid))
        val memoryUsageMb = if (memInfoArray.isNotEmpty()) memInfoArray[0].totalPss / 1024L else 0L
        appUsages.add(AppUsageInfo(appName, apkSizeMb, foregroundTimeMin, networkUsageMb, memoryUsageMb))
    }
    return appUsages
}

// Generate PDF report dynamically
fun generatePdfReport(context: Context, appUsages: List<AppUsageInfo>) {
    val pdfDocument = android.graphics.pdf.PdfDocument()
    val pageInfo = android.graphics.pdf.PdfDocument.PageInfo.Builder(595, 842, 1).create() // A4
    val page = pdfDocument.startPage(pageInfo)
    val canvas = page.canvas
    val paint = android.graphics.Paint().apply { textSize = 14f }

    var y = 40f
    fun drawLine(text: String) {
        canvas.drawText(text, 20f, y, paint)
        y += 20f
    }

    val totalApps = appUsages.size
    val totalSizeMb = appUsages.sumOf { it.apkSizeMb }
    val totalNetworkMb = appUsages.sumOf { it.networkUsageMb }
    val totalMemoryMb = appUsages.sumOf { it.memoryUsageMb }
    val topApp = appUsages.maxByOrNull { it.foregroundTimeMin }?.name ?: "N/A"
    val heavyApps = appUsages.filter { it.apkSizeMb > 100 || it.foregroundTimeMin > 60 || it.memoryUsageMb > 200 }

    drawLine("Device Report")
    drawLine("")
    drawLine("Device Overview")
    drawLine("Total installed apps: $totalApps")
    drawLine("Total app storage: ${formatSize(totalSizeMb)}")
    drawLine("Total data usage (last 24h): ${formatSize(totalNetworkMb)}")
    drawLine("Total memory usage: ${formatSize(totalMemoryMb)}")
    drawLine("Most used app: $topApp")
    drawLine("")
    drawLine("Resource Alerts")
    if (heavyApps.isNotEmpty()) {
        heavyApps.forEach { heavyApp ->
            drawLine("- ${heavyApp.name}: ${formatSize(heavyApp.apkSizeMb)}, ${heavyApp.foregroundTimeMin} min foreground, ${formatSize(heavyApp.memoryUsageMb)} RAM")
        }
    } else {
        drawLine("All apps are within normal usage limits.")
    }

    pdfDocument.finishPage(page)

    val sdf = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault())
    val fileName = "SpyCheck_Report_${sdf.format(Date())}.pdf"
    val file = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), fileName)
    pdfDocument.writeTo(FileOutputStream(file))
    pdfDocument.close()
}
