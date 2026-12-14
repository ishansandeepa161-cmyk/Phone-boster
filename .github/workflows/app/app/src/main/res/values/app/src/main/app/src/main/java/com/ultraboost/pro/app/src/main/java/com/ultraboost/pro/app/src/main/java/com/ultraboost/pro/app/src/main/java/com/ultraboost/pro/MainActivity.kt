package com.ultraboost.pro

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.net.VpnService
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            UltraBoostApp()
        }
    }
}

@Composable
fun UltraBoostApp() {
    val context = LocalContext.current
    val activity = context as Activity
    val optimizer = remember { SystemOptimizer(context) }
    val scope = rememberCoroutineScope()

    var stats by remember { mutableStateOf(optimizer.getSystemStats()) }
    var isBoosting by remember { mutableStateOf(false) }
    var dnsActive by remember { mutableStateOf(DnsBoostVpnService.isRunning) }
    var hudActive by remember { mutableStateOf(FloatingHudService.isRunning) }
    val installedApps = remember { optimizer.getInstalledApps() }

    val vpnLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val intent = Intent(context, DnsBoostVpnService::class.java).apply {
                action = DnsBoostVpnService.ACTION_START
            }
            context.startService(intent)
            dnsActive = true
            Toast.makeText(context, "Gaming DNS (1.1.1.1) Activated!", Toast.LENGTH_SHORT).show()
        }
    }

    LaunchedEffect(Unit) {
        while (true) {
            stats = optimizer.getSystemStats()
            delay(2000)
        }
    }

    val bgDark = Color(0xFF0A0E17)
    val cardDark = Color(0xFF131A2A)
    val neonCyan = Color(0xFF00F5D4)
    val neonPurple = Color(0xFF9B5DE5)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(bgDark)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        "ULTRABOOST PRO",
                        color = neonCyan,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.5.sp
                    )
                    Text(
                        "System Optimizer & Game Engine",
                        color = Color.Gray,
                        fontSize = 12.sp
                    )
                }
                Surface(
                    color = neonCyan.copy(alpha = 0.15f),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        "PRO EDITION",
                        color = neonCyan,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = cardDark),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp).fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    val animatedProgress by animateFloatAsState(
                        targetValue = stats.ramPercent / 100f,
                        animationSpec = tween(800),
                        label = "ram_arc"
                    )

                    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(170.dp)) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawArc(
                                color = Color(0xFF1F293D),
                                startAngle = 140f,
                                sweepAngle = 260f,
                                useCenter = false,
                                style = Stroke(width = 16.dp.toPx(), cap = StrokeCap.Round)
                            )
                            drawArc(
                                brush = Brush.horizontalGradient(listOf(neonCyan, neonPurple)),
                                startAngle = 140f,
                                sweepAngle = 260f * animatedProgress,
                                useCenter = false,
                                style = Stroke(width = 16.dp.toPx(), cap = StrokeCap.Round)
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                "${stats.ramPercent}%",
                                color = Color.White,
                                fontSize = 34.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text("RAM USED", color = neonCyan, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                            Text(
                                "${stats.usedRamMb} / ${stats.totalRamMb} MB",
                                color = Color.Gray,
                                fontSize = 11.sp
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Button(
                        onClick = {
                            if (!isBoosting) {
                                scope.launch {
                                    isBoosting = true
                                    val (killed, freed) = optimizer.boostRam()
                                    delay(900)
                                    stats = optimizer.getSystemStats()
                                    isBoosting = false
                                    Toast.makeText(
                                        context,
                                        "🚀 Boosted! Freed ${freed}MB RAM ($killed apps stopped)",
                                        Toast.LENGTH_LONG
                                    ).show()
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = neonCyan),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().height(50.dp)
                    ) {
                        Icon(Icons.Default.Bolt, contentDescription = null, tint = Color.Black)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            if (isBoosting) "OPTIMIZING MEMORY..." else "TURBO RAM BOOST",
                            color = Color.Black,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 15.sp
                        )
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                StatMiniCard(
                    modifier = Modifier.weight(1f),
                    title = "FREE STORAGE",
                    value = String.format("%.1f GB", stats.freeStorageGb),
                    subtitle = String.format("of %.0f GB Total", stats.totalStorageGb),
                    icon = Icons.Default.Storage,
                    accent = neonCyan
                )
                StatMiniCard(
                    modifier = Modifier.weight(1f),
                    title = "BATTERY TEMP",
                    value = "${stats.batteryTemp}°C",
                    subtitle = if (stats.batteryTemp > 40f) "Warm - Cool Down" else "Optimal Temp",
                    icon = Icons.Default.Thermostat,
                    accent = if (stats.batteryTemp > 40f) Color(0xFFFF595E) else Color(0xFF8AC926)
                )
            }
        }

        item {
            Text(
                "PRO OPTIMIZATION TOOLS",
                color = Color.White,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(8.dp))

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                ToolActionRow(
                    title = "Deep Cache & Junk Cleaner",
                    subtitle = "Clear app cache & temp junk files",
                    icon = Icons.Default.CleaningServices,
                    accent = Color(0xFFFFCA3A),
                    isActive = false,
                    buttonText = "CLEAN"
                ) {
                    val freedKb = optimizer.cleanAppJunk()
                    Toast.makeText(context, "Cleaned ${freedKb}KB Junk! Opening System Cache...", Toast.LENGTH_SHORT).show()
                    optimizer.triggerSystemCacheClean(activity)
                }

                ToolActionRow(
                    title = "Gaming DNS Ping Stabilizer",
                    subtitle = "Route DNS via 1.1.1.1 for lower ping",
                    icon = Icons.Default.NetworkCheck,
                    accent = neonCyan,
                    isActive = dnsActive,
                    buttonText = if (dnsActive) "ACTIVE" else "ENABLE"
                ) {
                    if (dnsActive) {
                        val intent = Intent(context, DnsBoostVpnService::class.java).apply {
                            action = DnsBoostVpnService.ACTION_STOP
                        }
                        context.startService(intent)
                        dnsActive = false
                    } else {
                        val vpnIntent = VpnService.prepare(context)
                        if (vpnIntent != null) {
                            vpnLauncher.launch(vpnIntent)
                        } else {
                            val intent = Intent(context, DnsBoostVpnService::class.java).apply {
                                action = DnsBoostVpnService.ACTION_START
                            }
                            context.startService(intent)
                            dnsActive = true
                        }
                    }
                }

                ToolActionRow(
                    title = "Floating FPS & Temp HUD",
                    subtitle = "Show live FPS, RAM & Temp over games",
                    icon = Icons.Default.Speed,
                    accent = neonPurple,
                    isActive = hudActive,
                    buttonText = if (hudActive) "ON" else "START"
                ) {
                    if (!Settings.canDrawOverlays(context)) {
                        val intent = Intent(
                            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                            Uri.parse("package:${context.packageName}")
                        )
                        context.startActivity(intent)
                        Toast.makeText(context, "Allow 'Display over other apps' first!", Toast.LENGTH_LONG).show()
                    } else {
                        val serviceIntent = Intent(context, FloatingHudService::class.java)
                        if (hudActive) {
                            context.stopService(serviceIntent)
                            hudActive = false
                        } else {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                context.startForegroundService(serviceIntent)
                            } else {
                                context.startService(serviceIntent)
                            }
                            hudActive = true
                        }
                    }
                }
            }
        }

        item {
            Text(
                "BOOST & LAUNCH APPS (${installedApps.size})",
                color = Color.White,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
        }

        items(installedApps.take(15)) { app ->
            Card(
                colors = CardDefaults.cardColors(containerColor = cardDark),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        scope.launch {
                            val (_, freed) = optimizer.boostRam()
                            Toast.makeText(context, "⚡ Boosted ${app.name} (+${freed}MB RAM)", Toast.LENGTH_SHORT).show()
                            delay(400)
                            val launchIntent = context.packageManager.getLaunchIntentForPackage(app.packageName)
                            if (launchIntent != null) context.startActivity(launchIntent)
                        }
                    }
            ) {
                Row(
                    modifier = Modifier.padding(14.dp).fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(if (app.isGame) neonPurple.copy(alpha = 0.2f) else neonCyan.copy(alpha = 0.15f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                if (app.isGame) Icons.Default.SportsEsports else Icons.Default.Apps,
                                contentDescription = null,
                                tint = if (app.isGame) neonPurple else neonCyan
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(app.name, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                            Text(
                                if (app.isGame) "GAME • Auto-Turbo Ready" else "APP • Background Optimize",
                                color = if (app.isGame) neonPurple else Color.Gray,
                                fontSize = 11.sp
                            )
                        }
                    }
                    Text("LAUNCH ▶", color = neonCyan, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
fun StatMiniCard(
    modifier: Modifier,
    title: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFF131A2A)),
        shape = RoundedCornerShape(16.dp),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(title, color = Color.Gray, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(8.dp))
            Text(value, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
            Text(subtitle, color = accent, fontSize = 11.sp)
        }
    }
}

@Composable
fun ToolActionRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    isActive: Boolean,
    buttonText: String,
    onClick: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFF131A2A)),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp).fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(26.dp))
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Text(subtitle, color = Color.Gray, fontSize = 11.sp)
                }
            }
            Button(
                onClick = onClick,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isActive) accent else accent.copy(alpha = 0.2f)
                ),
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
            ) {
                Text(
                    buttonText,
                    color = if (isActive) Color.Black else accent,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp
                )
            }
        }
    }
}
