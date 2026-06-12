package com.example

import android.Manifest
import android.content.Context
import android.os.Bundle
import android.telephony.SmsManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.theme.*
import org.osmdroid.config.Configuration
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polyline

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Configuration.getInstance().userAgentValue = BuildConfig.APPLICATION_ID
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    FrostedGlassScreen(modifier = Modifier.padding(innerPadding))
                }
            }
        }
    }
}

@Composable
fun FrostedGlassScreen(modifier: Modifier = Modifier) {
    val viewModel: ProboxViewModel = viewModel()
    val isLiveView by viewModel.isLiveView.collectAsState()
    val isTrackerOnline by viewModel.isTrackerOnline.collectAsState()
    val speed by viewModel.speed.collectAsState()
    val mainBattery by viewModel.mainBattery.collectAsState()
    val trackerBackup by viewModel.trackerBackup.collectAsState()
    val location by viewModel.location.collectAsState()
    val isEngineOn by viewModel.isEngineOn.collectAsState()
    val historicalRoute by viewModel.historicalRoute.collectAsState()
    val isSmsMode by viewModel.isSmsMode.collectAsState()
    val flashMessage by viewModel.flashMessage.collectAsState()
    val smsMessages by SmsHardwareController.messages.collectAsState()
    val parsedConfig by SmsHardwareController.parsedConfig.collectAsState()
    val parsedLocation by SmsHardwareController.parsedLocation.collectAsState()
    val isEngineCut by viewModel.isEngineCut.collectAsState()

    var showSetupDialog by remember { mutableStateOf(false) }

    val context = androidx.compose.ui.platform.LocalContext.current
    
    val permissionsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { }

    LaunchedEffect(Unit) {
        permissionsLauncher.launch(arrayOf(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION,
            Manifest.permission.SEND_SMS,
            Manifest.permission.RECEIVE_SMS,
            Manifest.permission.READ_SMS
        ))
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(MidnightBlue, SlateCharcoal)
                )
            )
    ) {
        Column(
            modifier = Modifier.fillMaxSize()
        ) {
            // Status Bar Mock
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isTrackerOnline) "FLESPI GATEWAY: CONNECTED" else "FLESPI GATEWAY: DISCONNECTED",
                    color = if (isTrackerOnline) PureWhite.copy(alpha = 0.6f) else NeonRed,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 1.sp
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .background(if (isTrackerOnline) NeonGreen else NeonRed, CircleShape)
                            // Simulate shadow via a slightly larger transparent box behind it if needed
                    )
                    Text(
                        text = if (isLiveView) (if (isTrackerOnline) "LIVE DATA STREAM" else "OFFLINE") else "HISTORICAL DATA",
                        color = PureWhite.copy(alpha = 0.6f),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = 1.sp
                    )
                }
            }

            // Header Navigation
            Box(
                modifier = Modifier
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(WhiteAlpha)
                    .border(1.dp, FrostedBorder, RoundedCornerShape(16.dp))
                    .padding(4.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth()) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isLiveView) WhiteAlpha.copy(alpha = 0.2f) else Color.Transparent)
                            .border(1.dp, if (isLiveView) WhiteAlpha.copy(alpha = 0.1f) else Color.Transparent, RoundedCornerShape(12.dp))
                            .clickable { viewModel.toggleViewMode(true) }
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "LIVE TRACKER",
                            color = if (isLiveView) PureWhite else AshGray,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .background(if (!isLiveView) WhiteAlpha.copy(alpha = 0.2f) else Color.Transparent)
                            .border(1.dp, if (!isLiveView) WhiteAlpha.copy(alpha = 0.1f) else Color.Transparent, RoundedCornerShape(12.dp))
                            .clickable { viewModel.toggleViewMode(false) }
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "ROUTE HISTORY",
                            color = if (!isLiveView) PureWhite else AshGray,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            // Map Interface
            Box(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(Color(0xFF141B2D))
                    .border(1.dp, WhiteAlpha.copy(alpha = 0.1f), RoundedCornerShape(24.dp))
            ) {
                var mapViewRef by remember { mutableStateOf<MapView?>(null) }
                val context = androidx.compose.ui.platform.LocalContext.current

                val googleNormal = remember {
                    object : org.osmdroid.tileprovider.tilesource.OnlineTileSourceBase("Google-Normal", 1, 20, 256, "", arrayOf("https://mt0.google.com/vt/lyrs=m&hl=en&x={x}&y={y}&z={z}")) {
                        override fun getTileURLString(pMapTileIndex: Long): String = baseUrl.replace("{x}", org.osmdroid.util.MapTileIndex.getX(pMapTileIndex).toString()).replace("{y}", org.osmdroid.util.MapTileIndex.getY(pMapTileIndex).toString()).replace("{z}", org.osmdroid.util.MapTileIndex.getZoom(pMapTileIndex).toString())
                    }
                }
                val googleSat = remember {
                    object : org.osmdroid.tileprovider.tilesource.OnlineTileSourceBase("Google-Sat", 1, 20, 256, "", arrayOf("https://mt0.google.com/vt/lyrs=s&hl=en&x={x}&y={y}&z={z}")) {
                        override fun getTileURLString(pMapTileIndex: Long): String = baseUrl.replace("{x}", org.osmdroid.util.MapTileIndex.getX(pMapTileIndex).toString()).replace("{y}", org.osmdroid.util.MapTileIndex.getY(pMapTileIndex).toString()).replace("{z}", org.osmdroid.util.MapTileIndex.getZoom(pMapTileIndex).toString())
                    }
                }
                val googleHybrid = remember {
                    object : org.osmdroid.tileprovider.tilesource.OnlineTileSourceBase("Google-Hybrid", 1, 20, 256, "", arrayOf("https://mt0.google.com/vt/lyrs=y&hl=en&x={x}&y={y}&z={z}")) {
                        override fun getTileURLString(pMapTileIndex: Long): String = baseUrl.replace("{x}", org.osmdroid.util.MapTileIndex.getX(pMapTileIndex).toString()).replace("{y}", org.osmdroid.util.MapTileIndex.getY(pMapTileIndex).toString()).replace("{z}", org.osmdroid.util.MapTileIndex.getZoom(pMapTileIndex).toString())
                    }
                }

                val tileSources = listOf(googleNormal, googleSat, googleHybrid)
                val tileSourceNames = listOf("MAP", "SAT", "HYBRD")
                var currentTileSourceIdx by remember { mutableStateOf(0) }

                // Real Osmdroid Map
                AndroidView(
                    factory = { ctx ->
                        org.osmdroid.config.Configuration.getInstance().userAgentValue = ctx.packageName
                        org.osmdroid.config.Configuration.getInstance().osmdroidTileCache = java.io.File(ctx.cacheDir, "osmdroid").also { it.mkdirs() }
                        org.osmdroid.config.Configuration.getInstance().osmdroidBasePath = ctx.filesDir
                        MapView(ctx).apply {
                            setTileSource(googleNormal)
                            setMultiTouchControls(true)
                            controller.setZoom(14.0)
                            // Default location to Kampala to avoid blue ocean
                            controller.setCenter(GeoPoint(0.3476, 32.5825))
                            mapViewRef = this
                        }
                    },
                    update = { mapView ->
                        mapView.setTileSource(tileSources[currentTileSourceIdx])
                        mapView.overlays.clear()
                        if (isLiveView) {
                            location?.let { loc ->
                                // Using Compose Center Overlay for Marker
                                mapView.controller.setCenter(loc)
                            }
                            parsedLocation?.let { pLoc ->
                                val marker = org.osmdroid.views.overlay.Marker(mapView)
                                marker.position = pLoc
                                marker.setAnchor(org.osmdroid.views.overlay.Marker.ANCHOR_CENTER, org.osmdroid.views.overlay.Marker.ANCHOR_BOTTOM)
                                marker.title = "SMS Target"
                                mapView.overlays.add(marker)
                                mapView.controller.setCenter(pLoc)
                            }
                        } else {
                            if (historicalRoute.isNotEmpty()) {
                                val glowPolyline = Polyline(mapView)
                                glowPolyline.setPoints(historicalRoute)
                                glowPolyline.color = android.graphics.Color.parseColor("#4DB026FF")
                                glowPolyline.width = 24f
                                mapView.overlays.add(glowPolyline)

                                val polyline = Polyline(mapView)
                                polyline.setPoints(historicalRoute)
                                polyline.color = android.graphics.Color.parseColor("#B026FF")
                                polyline.width = 8f
                                mapView.overlays.add(polyline)
                                
                                mapView.controller.setCenter(historicalRoute.first())
                                // Optionally adjust zoom to fit bounds, but for now set center
                                mapView.controller.setZoom(13.0)
                            }
                        }
                        mapView.invalidate()
                    },
                    modifier = Modifier.fillMaxSize()
                )

                // Mock Vehicle Marker Overlay Info
                if (isLiveView && location != null) {
                    Column(
                        modifier = Modifier.align(Alignment.Center),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        val markerColor = if (isEngineOn) NeonGreen else NeonRed
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .background(markerColor, CircleShape)
                                .border(4.dp, PureWhite, CircleShape)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(markerColor.copy(alpha = 0.2f))
                                .border(1.dp, markerColor.copy(alpha = 0.4f), RoundedCornerShape(4.dp))
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "ID: 8389024",
                                color = markerColor,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                // Map Control Overlays
                Column(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .height(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(WhiteAlpha)
                            .border(1.dp, FrostedBorder, RoundedCornerShape(12.dp))
                            .clickable { currentTileSourceIdx = (currentTileSourceIdx + 1) % tileSources.size }
                            .padding(horizontal = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(text = tileSourceNames[currentTileSourceIdx], color = PureWhite, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(WhiteAlpha)
                            .border(1.dp, FrostedBorder, RoundedCornerShape(12.dp))
                            .clickable { mapViewRef?.controller?.zoomIn() },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(text = "+", color = PureWhite, fontSize = 24.sp)
                    }
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(WhiteAlpha)
                            .border(1.dp, FrostedBorder, RoundedCornerShape(12.dp))
                            .clickable { mapViewRef?.controller?.zoomOut() },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(text = "-", color = PureWhite, fontSize = 24.sp)
                    }
                }

                // Connection Status Badge
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(16.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.Black.copy(alpha = 0.4f))
                        .border(1.dp, WhiteAlpha.copy(alpha = 0.1f), RoundedCornerShape(16.dp))
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .background(GlowingCyan, CircleShape)
                        )
                        Text(
                            text = "JIMI GT06N PROTOCOL",
                            color = PureWhite,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.5).sp
                        )
                    }
                }
            }

            // Tracker Intel Dashboard
            Column(
                modifier = Modifier
                    .padding(16.dp)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(32.dp))
                        .background(WhiteAlpha)
                        .border(1.dp, FrostedBorder, RoundedCornerShape(32.dp))
                        .padding(20.dp)
                ) {
                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 24.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Bottom
                        ) {
                            Column {
                                Text(
                                    text = "LIVE SPEED",
                                    color = AshGray,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.sp,
                                    modifier = Modifier.padding(bottom = 4.dp)
                                )
                                Row(verticalAlignment = Alignment.Bottom) {
                                    Text(
                                        text = "%.1f".format(speed),
                                        color = PureWhite,
                                        fontSize = 36.sp,
                                        fontWeight = FontWeight.Light
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "KM/H",
                                        color = AshGray,
                                        fontSize = 12.sp
                                    )
                                }
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = if (speed > 0) "STATUS: MOVING" else "STATUS: PARKED",
                                    color = if (speed > 0) NeonGreen else AshGray,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.sp,
                                    modifier = Modifier.padding(bottom = 4.dp)
                                )
                                Text(
                                    text = if (isTrackerOnline) "LAST POLL: LIVE" else "OFFLINE",
                                    color = AshGray,
                                    fontSize = 10.sp
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            // Main Battery
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(WhiteAlpha.copy(alpha = 0.05f))
                                    .border(1.dp, WhiteAlpha.copy(alpha = 0.1f), RoundedCornerShape(16.dp))
                                    .padding(12.dp)
                            ) {
                                Column {
                                    Text(
                                        text = "MAIN BATTERY",
                                        color = AshGray,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(bottom = 4.dp)
                                    )
                                    Row(verticalAlignment = Alignment.Bottom) {
                                        Text(
                                            text = "%.2f".format(mainBattery),
                                            color = PureWhite,
                                            fontSize = 20.sp,
                                            fontWeight = FontWeight.Medium
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "V",
                                            color = AshGray,
                                            fontSize = 10.sp
                                        )
                                    }
                                }
                            }

                            // Tracker Backup
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(WhiteAlpha.copy(alpha = 0.05f))
                                    .border(1.dp, WhiteAlpha.copy(alpha = 0.1f), RoundedCornerShape(16.dp))
                                    .padding(12.dp)
                            ) {
                                Column {
                                    Text(
                                        text = "TRACKER BACKUP",
                                        color = AshGray,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(bottom = 4.dp)
                                    )
                                    Row(verticalAlignment = Alignment.Bottom) {
                                        Text(
                                            text = trackerBackup.toInt().toString(),
                                            color = PureWhite,
                                            fontSize = 20.sp,
                                            fontWeight = FontWeight.Medium
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "%",
                                            color = AshGray,
                                            fontSize = 10.sp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Action Area
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val smsManager = if (androidx.core.content.ContextCompat.checkSelfPermission(context, Manifest.permission.SEND_SMS) == android.content.pm.PackageManager.PERMISSION_GRANTED) android.telephony.SmsManager.getDefault() else null

                    if (isSmsMode) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Button(onClick = { SmsHardwareController.sendCommand(smsManager, "RESET#") }, modifier = Modifier.weight(1f).height(30.dp), shape = RoundedCornerShape(8.dp), colors = ButtonDefaults.buttonColors(containerColor = WhiteAlpha, contentColor = PureWhite), contentPadding = PaddingValues(0.dp)) {
                                    Text("RESTART", fontSize = 8.sp, fontWeight = FontWeight.Bold)
                                }
                                Button(onClick = { SmsHardwareController.sendCommand(smsManager, "STATUS#") }, modifier = Modifier.weight(1f).height(30.dp), shape = RoundedCornerShape(8.dp), colors = ButtonDefaults.buttonColors(containerColor = WhiteAlpha, contentColor = PureWhite), contentPadding = PaddingValues(0.dp)) {
                                    Text("STATUS", fontSize = 8.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Button(onClick = { SmsHardwareController.sendCommand(smsManager, "PARAM#") }, modifier = Modifier.weight(1.2f).height(30.dp), shape = RoundedCornerShape(8.dp), colors = ButtonDefaults.buttonColors(containerColor = WhiteAlpha, contentColor = PureWhite), contentPadding = PaddingValues(0.dp)) {
                                    Text("PARAM", fontSize = 8.sp, fontWeight = FontWeight.Bold)
                                }
                                Button(onClick = { SmsHardwareController.sendCommand(smsManager, "WHERE#") }, modifier = Modifier.weight(1.2f).height(30.dp), shape = RoundedCornerShape(8.dp), colors = ButtonDefaults.buttonColors(containerColor = WhiteAlpha, contentColor = PureWhite), contentPadding = PaddingValues(0.dp)) {
                                    Text("REFRESH", fontSize = 8.sp, fontWeight = FontWeight.Bold)
                                }
                                Button(onClick = { showSetupDialog = true }, modifier = Modifier.weight(1f).height(30.dp), shape = RoundedCornerShape(8.dp), colors = ButtonDefaults.buttonColors(containerColor = NeonGreen.copy(alpha=0.2f), contentColor = NeonGreen), contentPadding = PaddingValues(0.dp)) {
                                    Text("SETUP", fontSize = 8.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    } else {
                        Button(
                            onClick = { if (isEngineCut) viewModel.restoreEngine(smsManager) else viewModel.killEngine(smsManager) },
                            modifier = Modifier
                                .weight(1f)
                                .height(64.dp)
                                .border(1.dp, if (isEngineCut) NeonGreen.copy(alpha=0.5f) else NeonRed.copy(alpha = 0.5f), RoundedCornerShape(16.dp)),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isEngineCut) NeonGreen.copy(alpha=0.2f) else NeonRed.copy(alpha = 0.2f),
                                contentColor = if (isEngineCut) NeonGreen else NeonRed
                            ),
                            contentPadding = PaddingValues(0.dp)
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = if (isEngineCut) "RESTORE ENGINE" else "KILL ENGINE",
                                    fontWeight = FontWeight.Black,
                                    fontSize = 14.sp,
                                    letterSpacing = 1.sp
                                )
                                if (!isEngineCut) {
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "SAFETY GATE: 20KM/H ACTIVE",
                                        color = NeonRed.copy(alpha = 0.7f),
                                        fontSize = 8.sp,
                                        fontWeight = FontWeight.Medium,
                                        letterSpacing = (-0.5).sp
                                    )
                                }
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (isSmsMode) WhiteAlpha.copy(alpha=0.2f) else WhiteAlpha)
                            .border(1.dp, if (isSmsMode) PureWhite else FrostedBorder, RoundedCornerShape(16.dp))
                            .clickable { viewModel.toggleSmsMode() },
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = "SMS\nMODE",
                                color = if (isSmsMode) PureWhite else AshGray,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                                lineHeight = 10.sp
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Box(
                                modifier = Modifier
                                    .width(24.dp)
                                    .height(12.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(WhiteAlpha.copy(alpha = 0.2f))
                            ) {
                                Box(
                                    modifier = Modifier
                                        .padding(2.dp)
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(if (isSmsMode) NeonGreen else AshGray)
                                        .align(if (isSmsMode) Alignment.CenterEnd else Alignment.CenterStart)
                                )
                            }
                        }
                    }
                }

                if (flashMessage != null) {
                    Box(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color.Black.copy(0.7f)).border(1.dp, FrostedBorder, RoundedCornerShape(12.dp)).padding(16.dp)) {
                        Text(text = flashMessage!!, color = PureWhite, fontSize = 10.sp)
                    }
                }
            }

            // Dialogs
            if (showSetupDialog) {
                var apn by remember { mutableStateOf("internet") }
                var host by remember { mutableStateOf("ch1395988.flespi.gw") }
                var port by remember { mutableStateOf("36377") }
                androidx.compose.material3.AlertDialog(
                    onDismissRequest = { showSetupDialog = false },
                    title = { Text("Tracker Payload Config", color = PureWhite, fontSize = 16.sp) },
                    containerColor = Color(0xFF141B2D),
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = apn, onValueChange = { apn = it },
                                label = { Text("APN", color = AshGray, fontSize = 10.sp) },
                                textStyle = androidx.compose.ui.text.TextStyle(color = PureWhite),
                                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = NeonGreen)
                            )
                            OutlinedTextField(
                                value = host, onValueChange = { host = it },
                                label = { Text("Host", color = AshGray, fontSize = 10.sp) },
                                textStyle = androidx.compose.ui.text.TextStyle(color = PureWhite),
                                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = NeonGreen)
                            )
                            OutlinedTextField(
                                value = port, onValueChange = { port = it },
                                label = { Text("Port", color = AshGray, fontSize = 10.sp) },
                                textStyle = androidx.compose.ui.text.TextStyle(color = PureWhite),
                                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = NeonGreen)
                            )
                        }
                    },
                    confirmButton = {
                        Button(
                            onClick = {
                                val smsManager = if (androidx.core.content.ContextCompat.checkSelfPermission(context, Manifest.permission.SEND_SMS) == android.content.pm.PackageManager.PERMISSION_GRANTED) android.telephony.SmsManager.getDefault() else null
                                SmsHardwareController.initializeTracker(smsManager, apn, host, port)
                                showSetupDialog = false
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = NeonGreen, contentColor = Color.Black)
                        ) {
                            Text("INITIALIZE", fontWeight = FontWeight.Bold)
                        }
                    },
                    dismissButton = {
                        androidx.compose.material3.TextButton(onClick = { showSetupDialog = false }) {
                            Text("CANCEL", color = AshGray)
                        }
                    }
                )
            }

            if (parsedConfig != null) {
                androidx.compose.material3.AlertDialog(
                    onDismissRequest = { SmsHardwareController.parsedConfig.value = null },
                    title = { Text("Tracker Configuration", color = PureWhite, fontSize = 16.sp, fontWeight = FontWeight.Bold) },
                    containerColor = Color(0xFF141B2D),
                    text = {
                        androidx.compose.foundation.lazy.LazyColumn {
                            item {
                                Text("Decoded Attributes:", color = NeonGreen, fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 8.dp))
                                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) { Text("GSM Signal:", color = AshGray, fontSize = 11.sp); Text("${parsedConfig!!.gsmSignalLevel ?: "N/A"}", color = PureWhite, fontSize = 11.sp) }
                                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) { Text("GPS Status:", color = AshGray, fontSize = 11.sp); Text("${parsedConfig!!.gpsStatus}", color = PureWhite, fontSize = 11.sp) }
                                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) { Text("Moving Interval:", color = AshGray, fontSize = 11.sp); Text("${parsedConfig!!.uploadIntervalMovingSeconds ?: "N/A"}s", color = PureWhite, fontSize = 11.sp) }
                                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) { Text("Static Interval:", color = AshGray, fontSize = 11.sp); Text("${parsedConfig!!.uploadIntervalStaticSeconds ?: "N/A"}s", color = PureWhite, fontSize = 11.sp) }
                                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) { Text("Overspeed Alarm:", color = AshGray, fontSize = 11.sp); Text(if(parsedConfig!!.overspeedAlarmEnabled) "ON" else "OFF", color = PureWhite, fontSize = 11.sp) }
                                Spacer(modifier = Modifier.height(16.dp))
                                Text("Raw Parameters Map:", color = AshGray, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 4.dp))
                            }
                            items(parsedConfig!!.parsedMap.entries.toList().size) { idx ->
                                val entry = parsedConfig!!.parsedMap.entries.toList()[idx]
                                Row(modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(entry.key, color = GlowingCyan, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                    Text(entry.value, color = PureWhite, fontSize = 10.sp)
                                }
                            }
                        }
                    },
                    confirmButton = {
                        Button(onClick = { SmsHardwareController.parsedConfig.value = null }, colors = ButtonDefaults.buttonColors(containerColor = NeonGreen, contentColor = Color.Black)) {
                            Text("CLOSE", fontWeight = FontWeight.Bold)
                        }
                    }
                )
            }

            // Bottom Nav Identifier
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 32.dp, vertical = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "ASSET: PROBOX-UG-8389",
                    color = PureWhite.copy(alpha = 0.4f),
                    fontSize = 9.sp,
                    letterSpacing = 1.sp
                )
                Text(
                    text = "v4.0.1 STABLE",
                    color = PureWhite.copy(alpha = 0.4f),
                    fontSize = 9.sp
                )
            }
        }
    }
}

