package com.example.spycheck.ui.screens

import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas as CanvasBmp
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import androidx.compose.foundation.Canvas
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import kotlin.math.min
import java.io.File

// Use the existing RiskLevel enum from your project

data class AppUsageDetails(
    val name: String,
    val packageName: String,
    val apkSizeMb: Int = 0,
    val foregroundTimeMin: Long = 0,
    val networkUsageMb: Long = 0,
    val riskLevel: RiskLevel = RiskLevel.SAFE
)

// Example high and medium risk permissions
val HIGH_RISK_PERMS = listOf(
    android.Manifest.permission.READ_SMS,
    android.Manifest.permission.SEND_SMS,
    android.Manifest.permission.READ_CONTACTS,
    android.Manifest.permission.WRITE_CONTACTS,
    android.Manifest.permission.ACCESS_FINE_LOCATION
)

val MEDIUM_RISK_PERMS = listOf(
    android.Manifest.permission.CAMERA,
    android.Manifest.permission.RECORD_AUDIO,
    android.Manifest.permission.READ_CALL_LOG,
    android.Manifest.permission.WRITE_CALL_LOG
)

@Composable
fun SummaryScreenDynamic(navController: NavHostController) {
    val context = LocalContext.current

    // Fetch apps and calculate risk
    val apps by remember { mutableStateOf(getUserApps(context)) }

    // Count apps by risk level
    val safeApps = apps.count { it.riskLevel == RiskLevel.SAFE }
    val mediumApps = apps.count { it.riskLevel == RiskLevel.MEDIUM }
    val highApps = apps.count { it.riskLevel == RiskLevel.HIGH }

    val totalAppSizeMb = apps.sumOf { it.apkSizeMb }
    val totalAppSizeStr = formatSize(totalAppSizeMb)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF5F5F5))
            .padding(16.dp)
    ) {
        item {
            // Dashboard
            Text("Risk Dashboard", style = MaterialTheme.typography.titleLarge, color = Color(0xFF333333))
            Spacer(modifier = Modifier.height(16.dp))
            Box(modifier = Modifier.fillMaxWidth().height(200.dp), contentAlignment = Alignment.Center) {
                PieChart(safeApps, mediumApps, highApps)
            }
            Spacer(modifier = Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.SpaceEvenly, modifier = Modifier.fillMaxWidth()) {
                ColorLegend(Color(0xFFC8E6C9), "Safe ($safeApps)")
                ColorLegend(Color(0xFFFFF9C4), "Medium ($mediumApps)")
                ColorLegend(Color(0xFFFFCDD2), "High ($highApps)")
            }
            Spacer(modifier = Modifier.height(32.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Total App Size: $totalAppSizeStr", style = MaterialTheme.typography.titleMedium)
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            Text("Installed Apps Usage", style = MaterialTheme.typography.titleLarge, color = Color(0xFF333333))
            Spacer(modifier = Modifier.height(16.dp))
        }

        items(apps) { app ->
            Card(
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                     Text(app.name, style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("APK Size: ${formatSize(app.apkSizeMb)}", style = MaterialTheme.typography.bodyMedium)
                    Text("Risk: ${app.riskLevel}", style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}

// Helper: calculate risk per app dynamically based on permissions
fun getUserApps(context: Context): List<AppUsageDetails> {
    val pm = context.packageManager
    val apps = pm.getInstalledApplications(PackageManager.GET_META_DATA)
        .filter { it.flags and ApplicationInfo.FLAG_SYSTEM == 0 }

    return apps.map { app ->
        val permissions = try {
            pm.getPackageInfo(app.packageName, PackageManager.GET_PERMISSIONS).requestedPermissions?.toList() ?: emptyList()
        } catch (e: Exception) { emptyList() }

        val risk = when {
            permissions.any { it in HIGH_RISK_PERMS } -> RiskLevel.HIGH
            permissions.any { it in MEDIUM_RISK_PERMS } -> RiskLevel.MEDIUM
            else -> RiskLevel.SAFE
        }

        val apkSizeMb = app.sourceDir?.let { File(it).length() / (1024 * 1024) }?.toInt() ?: 0

        AppUsageDetails(
            name = app.loadLabel(pm).toString(),
            packageName = app.packageName,
            apkSizeMb = apkSizeMb,
            riskLevel = risk
        )
    }
}

// Pie chart
@Composable
fun PieChart(safe: Int, medium: Int, high: Int) {
    val total = safe + medium + high
    if (total == 0) return

    val safeAngle = 360f * safe / total
    val mediumAngle = 360f * medium / total
    val highAngle = 360f * high / total

    Canvas(modifier = Modifier.fillMaxSize()) {
        val diameter = min(size.width, size.height)
        val pieSize = Size(diameter, diameter)

        drawArc(
            color = Color(0xFFC8E6C9),
            startAngle = 0f,
            sweepAngle = safeAngle,
            useCenter = true,
            topLeft = Offset(0f, 0f),
            size = pieSize
        )

        drawArc(
            color = Color(0xFFFFF9C4),
            startAngle = safeAngle,
            sweepAngle = mediumAngle,
            useCenter = true,
            topLeft = Offset(0f, 0f),
            size = pieSize
        )

        drawArc(
            color = Color(0xFFFFCDD2),
            startAngle = safeAngle + mediumAngle,
            sweepAngle = highAngle,
            useCenter = true,
            topLeft = Offset(0f, 0f),
            size = pieSize
        )
    }
}

// Legend
@Composable
fun ColorLegend(color: Color, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(modifier = Modifier.size(16.dp).background(color, shape = RoundedCornerShape(4.dp)))
        Spacer(modifier = Modifier.width(8.dp))
        Text(text)
    }
}

// Format size
fun formatSize(sizeMb: Int) = if (sizeMb >= 1024) String.format("%.2f GB", sizeMb / 1024.0) else "$sizeMb MB"
