package com.example.spycheck.ui.screens

import android.content.Context
import androidx.compose.ui.platform.LocalClipboardManager
import android.app.Activity
import androidx.compose.ui.text.AnnotatedString
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.net.Uri
import android.os.Environment
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import java.io.File
import java.io.FileOutputStream
import androidx.compose.material.icons.Icons

data class AppInfo(
    val name: String,
    val packageName: String,
    val riskLevel: RiskLevel,
    val permissions: List<String>,
    val iconBitmap: Bitmap?
)

enum class RiskLevel { SAFE, MEDIUM, HIGH }

// Permission mapping to human-friendly names
val PERMISSION_NAMES = mapOf(
    android.Manifest.permission.READ_SMS to "Read SMS",
    android.Manifest.permission.SEND_SMS to "Send SMS",
    android.Manifest.permission.READ_CONTACTS to "Read Contacts",
    android.Manifest.permission.WRITE_CONTACTS to "Write Contacts",
    android.Manifest.permission.ACCESS_FINE_LOCATION to "Fine Location",
    android.Manifest.permission.ACCESS_COARSE_LOCATION to "Coarse Location",
    android.Manifest.permission.CAMERA to "Camera",
    android.Manifest.permission.RECORD_AUDIO to "Record Audio",
    android.Manifest.permission.READ_CALL_LOG to "Read Call Log",
    android.Manifest.permission.WRITE_CALL_LOG to "Write Call Log",
    android.Manifest.permission.INTERNET to "Internet",
    android.Manifest.permission.READ_EXTERNAL_STORAGE to "Read Storage",
    android.Manifest.permission.WRITE_EXTERNAL_STORAGE to "Write Storage"
)

val HIGH_RISK_PERMISSIONS = PERMISSION_NAMES.keys.take(10).toList()
val MEDIUM_RISK_PERMISSIONS = PERMISSION_NAMES.keys.drop(10).toList()

@Composable
fun InstalledAppsScreen(navController: NavHostController) {
    val context = LocalContext.current
    val allApps = remember { getUserInstalledApps(context) }
    var searchQuery by remember { mutableStateOf("") }

    // Filter apps by search query
    val filteredApps = allApps.filter { it.name.contains(searchQuery, ignoreCase = true) }

    // Define known apps
    val knownAppsNames = setOf(
        "WhatsApp",
        "Facebook",
        "Instagram",
        "Twitter",
        "Telegram",
        "Snapchat",
        "TikTok",
        "YouTube",
        "Messenger",
        "Gmail",
        "ChatGpt",
        "Opera Mini",
        "Drive",
        "Google TV",
        "Photos",
        "lite",
        "WPS Office",
        "Instagram Lite",
        "ChatGPT",
        "Voice Recorder",
        "My Airtel",
        "Zoom",
        "Bible"
    )

    // Divide apps into known and unknown
    val knownApps = filteredApps.filter { it.name in knownAppsNames }
    val unknownApps = filteredApps.filter { it.name !in knownAppsNames }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        // Search bar
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            label = { Text("Search apps") },
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(16.dp))

        LazyColumn(modifier = Modifier.fillMaxSize()) {
            if (knownApps.isNotEmpty()) {
                item {
                    Text("Known Apps", style = MaterialTheme.typography.titleMedium, color = Color(0xFF64B5F6))
                    Spacer(modifier = Modifier.height(8.dp))
                }
                items(knownApps) { app ->
                    AppItem(app, context)
                }
                item { Spacer(modifier = Modifier.height(16.dp)) }
            }

            if (unknownApps.isNotEmpty()) {
                item {
                    Text("Unknown Apps", style = MaterialTheme.typography.titleMedium, color = Color.Red)
                    Spacer(modifier = Modifier.height(8.dp))
                }
                items(unknownApps) { app ->
                    AppItem(app, context)
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

    }
}

@Composable
fun AppItem(app: AppInfo, context: Context) {
    var expanded by remember { mutableStateOf(false) }
    val clipboardManager = LocalClipboardManager.current

    val backgroundColor = when (app.riskLevel) {
        RiskLevel.HIGH -> Color(0xFFFFCDD2)
        RiskLevel.MEDIUM -> Color(0xFFFFF9C4)
        RiskLevel.SAFE -> Color(0xFFC8E6C9)
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(8.dp)
            .clickable { expanded = !expanded },
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(containerColor = backgroundColor)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                app.iconBitmap?.let {
                    Image(bitmap = it.asImageBitmap(), contentDescription = app.name, modifier = Modifier.size(40.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text(text = app.name, style = MaterialTheme.typography.titleMedium)
            }

            Spacer(modifier = Modifier.height(4.dp))

            if (expanded) {
                Text("Permissions:", style = MaterialTheme.typography.labelMedium)
                app.permissions.forEach { perm ->
                    val readable = PERMISSION_NAMES[perm] ?: perm
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)
                    ) {
                        Text(
                            text = "- $readable",
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = { reviewPermissions(context, app.packageName) },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF64B5F6)),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text("Review Permissions", style = MaterialTheme.typography.labelSmall)
                    }
                    Button(
                        onClick = { uninstallApp(context, app.packageName) },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF64B5F6)),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text("Uninstall", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }
}
fun getUserInstalledApps(context: Context): List<AppInfo> {
    val pm = context.packageManager
    val apps = pm.getInstalledApplications(PackageManager.GET_META_DATA)
        .filter { it.flags and ApplicationInfo.FLAG_SYSTEM == 0 }

    return apps.map { app ->
        val permissions = try {
            pm.getPackageInfo(app.packageName, PackageManager.GET_PERMISSIONS).requestedPermissions?.toList() ?: emptyList()
        } catch (e: Exception) {
            emptyList()
        }

        val riskLevel = when {
            permissions.any { it in HIGH_RISK_PERMISSIONS } -> RiskLevel.HIGH
            permissions.any { it in MEDIUM_RISK_PERMISSIONS } -> RiskLevel.MEDIUM
            else -> RiskLevel.SAFE
        }

        val iconBitmap = try {
            val drawable = pm.getApplicationIcon(app.packageName)
            val bmp = Bitmap.createBitmap(drawable.intrinsicWidth, drawable.intrinsicHeight, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            drawable.setBounds(0, 0, canvas.width, canvas.height)
            drawable.draw(canvas)
            bmp
        } catch (e: Exception) { null }

        AppInfo(app.loadLabel(pm).toString(), app.packageName, riskLevel, permissions, iconBitmap)
    }
}

fun reviewPermissions(context: Context, packageName: String) {
    val intent = Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
        data = Uri.parse("package:$packageName")
    }
    context.startActivity(intent)
}

fun uninstallApp(context: Context, packageName: String) {
    val intent = Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
        data = Uri.fromParts("package", packageName, null)
        flags = Intent.FLAG_ACTIVITY_NEW_TASK
    }
    context.startActivity(intent)
}