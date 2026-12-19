package tech.messagelab.agent.ui.home

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import kotlinx.coroutines.delay
import tech.messagelab.agent.ui.components.Logo
import tech.messagelab.agent.ui.components.MeshBackground
import tech.messagelab.agent.ui.components.shimmerEffect
import tech.messagelab.agent.ui.theme.*
import kotlin.time.Duration.Companion.milliseconds

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onNavigateToSettings: () -> Unit,
    onNavigateToPairing: () -> Unit,
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsState()
    val pullRefreshState = rememberPullToRefreshState()
    val context = LocalContext.current
    
    LaunchedEffect(state.errorMessage) {
        state.errorMessage?.let {
            Toast.makeText(context, it, Toast.LENGTH_LONG).show()
            viewModel.clearError()
        }
    }

    if (state.showReconnectDialog) {
        AlertDialog(
            onDismissRequest = { viewModel.onReconnectHandled() },
            containerColor = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(24.dp),
            title = { 
                Text(
                    text = "Authorization Expired", 
                    style = MaterialTheme.typography.titleLarge, 
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.5).sp
                ) 
            },
            text = { 
                Text(
                    text = state.errorMessage ?: "This node instance is no longer synchronized. Please re-pair to resume operations.",
                    style = MaterialTheme.typography.bodyMedium
                ) 
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.onReconnectHandled()
                        onNavigateToPairing()
                    }
                ) {
                    Text("Begin Re-pairing", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                }
            }
        )
    }

    Box(modifier = Modifier.fillMaxSize()) {
        MeshBackground()
        
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 24.dp, vertical = 20.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Logo(tileSize = 42.dp, fontSize = 22)
                        
                        IconButton(
                            onClick = onNavigateToSettings,
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.6f))
                                .border(1.dp, GlassStroke, CircleShape),
                        ) {
                            Icon(
                                Icons.Default.Settings,
                                contentDescription = "Settings",
                                tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        ) { paddingValues ->
            PullToRefreshBox(
                isRefreshing = state.isRefreshing,
                onRefresh = { viewModel.refresh() },
                state = pullRefreshState,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
            ) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 24.dp, end = 24.dp, bottom = 120.dp, top = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    item {
                        EntranceAnimation(delay = 100) {
                            GatewayStatusHeroCard(
                                status = state.gatewayStatus,
                                deviceName = state.deviceName,
                                isEnabled = state.isGatewayEnabled,
                                onToggle = { enabled ->
                                    viewModel.toggleGateway(enabled)
                                },
                                isRefreshing = state.isRefreshing
                            )
                        }
                    }
                    
                    item {
                        EntranceAnimation(delay = 200) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                StatCard(
                                    title = "Queue",
                                    value = state.queueLength.toString(),
                                    icon = Icons.Default.Queue,
                                    isRefreshing = state.isRefreshing,
                                    modifier = Modifier.weight(1f)
                                )
                                StatCard(
                                    title = "Battery",
                                    value = "${state.batteryLevel}%",
                                    icon = if (state.isCharging) Icons.Default.BatteryChargingFull
                                           else Icons.Default.Battery5Bar,
                                    iconTint = if (state.batteryLevel < 20) MaterialTheme.colorScheme.error
                                              else MaterialTheme.colorScheme.primary,
                                    isRefreshing = state.isRefreshing,
                                    modifier = Modifier.weight(1f)
                                )
                                StatCard(
                                    title = "Signal",
                                    value = state.networkType.uppercase(),
                                    icon = when (state.networkType.lowercase()) {
                                        "wifi" -> Icons.Default.Wifi
                                        "mobile" -> Icons.Default.SignalCellular4Bar
                                        else -> Icons.Default.SignalWifiOff
                                    },
                                    isRefreshing = state.isRefreshing,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                    
                    item {
                        EntranceAnimation(delay = 300) {
                            DeviceHealthCard(
                                simStatus = state.simStatus,
                                smsPermission = state.smsPermissionGranted,
                                uptime = state.uptime,
                                appVersion = state.appVersion,
                                isRefreshing = state.isRefreshing
                            )
                        }
                    }

                    if (state.gatewayStatus == GatewayStatus.DISABLED) {
                        item {
                            EntranceAnimation(delay = 400) {
                                ReconnectBanner(onReconnect = onNavigateToPairing)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun GatewayStatusHeroCard(
    status: GatewayStatus,
    deviceName: String,
    isEnabled: Boolean,
    onToggle: (Boolean) -> Unit,
    isRefreshing: Boolean,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.8f))
            .border(1.dp, GlassStroke, RoundedCornerShape(24.dp))
            .then(if (isRefreshing) Modifier.shimmerEffect() else Modifier)
            .padding(24.dp)
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                StatusBadge(status = status)
                
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "Relay",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                        modifier = Modifier.padding(end = 12.dp)
                    )
                    Switch(
                        checked = isEnabled,
                        onCheckedChange = onToggle,
                        enabled = status != GatewayStatus.DISABLED,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = MaterialTheme.colorScheme.primary,
                            uncheckedThumbColor = MaterialTheme.colorScheme.outline,
                            uncheckedTrackColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
                        )
                    )
                }
            }
            
            Spacer(modifier = Modifier.height(28.dp))
            
            Text(
                text = deviceName,
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onSurface,
                letterSpacing = (-0.5).sp
            )
            
            Spacer(modifier = Modifier.height(4.dp))
            
            Text(
                text = if (isEnabled) "NODE SYNCHRONIZED" else "NODE STANDBY",
                style = MaterialTheme.typography.labelSmall,
                color = if (isEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.5.sp
            )
        }
    }
}

@Composable
fun ReconnectBanner(onReconnect: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.9f))
            .border(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.1f), RoundedCornerShape(20.dp))
            .padding(20.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Authorization Revoked", 
                    style = MaterialTheme.typography.bodyLarge, 
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onErrorContainer
                )
                Text(
                    text = "Re-pair required.", 
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.7f)
                )
            }
            Button(
                onClick = onReconnect,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                shape = RoundedCornerShape(8.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Text("RESET NODE", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun EntranceAnimation(delay: Int, content: @Composable () -> Unit) {
    var visible by remember { mutableStateOf(value = false) }
    LaunchedEffect(Unit) {
        delay(delay.milliseconds)
        visible = true
    }
    AnimatedVisibility(
        visible = visible,
        enter = slideInVertically(
            initialOffsetY = { 20 },
            animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessLow)
        ) + fadeIn(animationSpec = tween(600)),
    ) {
        content()
    }
}

@Composable
fun StatusBadge(status: GatewayStatus) {
    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.6f,
        animationSpec = infiniteRepeatable(
            animation = tween(2000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulseScale"
    )
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.4f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(2000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulseAlpha"
    )
    
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.size(14.dp)) {
                drawCircle(color = status.color.copy(alpha = pulseAlpha), radius = (size.minDimension / 2) * pulseScale)
            }
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(status.color)
                    .border(1.dp, Color.White.copy(alpha = 0.4f), CircleShape)
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = status.label.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = status.color,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.sp
        )
    }
}

@Composable
fun StatCard(
    title: String,
    value: String,
    icon: ImageVector,
    isRefreshing: Boolean,
    modifier: Modifier = Modifier,
    iconTint: Color = MaterialTheme.colorScheme.primary,
) {
    Box(
        modifier = modifier
            .height(105.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.7f))
            .border(1.dp, GlassStroke, RoundedCornerShape(20.dp))
            .then(if (isRefreshing) Modifier.shimmerEffect() else Modifier)
            .padding(16.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(iconTint.copy(alpha = 0.1f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(16.dp)
                )
            }
            
            Column {
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                )
                Text(
                    text = title.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                    letterSpacing = 0.5.sp,
                    fontSize = 8.sp
                )
            }
        }
    }
}

@Composable
fun DeviceHealthCard(
    simStatus: Boolean,
    smsPermission: Boolean,
    uptime: String,
    appVersion: String,
    isRefreshing: Boolean
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.7f))
            .border(1.dp, GlassStroke, RoundedCornerShape(24.dp))
            .then(if (isRefreshing) Modifier.shimmerEffect() else Modifier)
            .padding(24.dp)
    ) {
        Column {
            Text(
                text = "DIAGNOSTICS",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.2.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
            )
            Spacer(modifier = Modifier.height(20.dp))
            
            HealthItem("Telephony Interface", simStatus)
            HealthItem("Gateway Permissions", smsPermission)
            
            Spacer(modifier = Modifier.height(4.dp))
            HorizontalDivider(
                modifier = Modifier.padding(vertical = 16.dp),
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
            )
            
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column {
                    Text("UPTIME", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f), fontSize = 8.sp)
                    Text(uptime.uppercase(), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, fontSize = 10.sp)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("BUILD", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f), fontSize = 8.sp)
                    Text("v$appVersion".uppercase(), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, fontSize = 10.sp)
                }
            }
        }
    }
}

@Composable
fun HealthItem(label: String, active: Boolean) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label, 
            style = MaterialTheme.typography.bodyMedium, 
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f), 
            fontWeight = FontWeight.Medium
        )
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .background(if (active) Green600.copy(alpha = 0.1f) else Red600.copy(alpha = 0.1f))
                .border(1.dp, if (active) Green600.copy(alpha = 0.2f) else Red600.copy(alpha = 0.2f), RoundedCornerShape(6.dp))
                .padding(horizontal = 8.dp, vertical = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(5.dp)
                        .clip(CircleShape)
                        .background(if (active) Green600 else Red600)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (active) "SECURE" else "ISSUE",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (active) Green600 else Red600,
                    fontWeight = FontWeight.Bold,
                    fontSize = 9.sp
                )
            }
        }
    }
}
