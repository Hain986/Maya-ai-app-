package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BatteryAlert
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Cast
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.ScreenShare
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.StopScreenShare
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.BatteryTelemetry
import com.example.model.DevicePermissionStatus
import com.example.model.LiveLocationState
import com.example.model.NetworkTelemetry
import com.example.service.ScreenShareUiState
import com.example.service.WhatsAppInboxBus
import com.example.service.WhatsAppIncomingMessage
import com.example.system.GestureScrollDirection
import com.example.ui.components.HudGlassCard
import com.example.ui.components.HudSectionHeader
import com.example.ui.components.MayaScreenBackdrop
import com.example.ui.components.ObserveGestureScroll
import com.example.ui.components.StatusPillBadge
import com.example.ui.theme.LocalMayaTheme
import kotlinx.coroutines.flow.SharedFlow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SystemsHubScreen(
    whatsappMessages: List<WhatsAppIncomingMessage>,
    whatsappConnected: Boolean,
    quickRepliesMap: Map<String, List<String>>,
    network: NetworkTelemetry,
    location: LiveLocationState,
    screenShare: ScreenShareUiState,
    permissions: DevicePermissionStatus,
    onRefreshNetwork: () -> Unit,
    onRefreshLocation: () -> Unit,
    onRequestLocationPermission: () -> Unit,
    onRequestMicPermission: () -> Unit,
    onRequestNotifPermission: () -> Unit,
    onOpenNotificationListenerSettings: () -> Unit,
    onMarkWhatsAppSeen: (String) -> Unit,
    onGenerateQuickReplies: (WhatsAppIncomingMessage) -> Unit,
    onReplySentResult: (Boolean, String?) -> Unit,
    onOpenWhatsAppNewChat: (String, String) -> Unit,
    onStartScreenShare: () -> Unit,
    onStopScreenShare: () -> Unit,
    onOpenCastSettings: () -> Unit,
    onOpenMaps: (Double, Double) -> Unit,
    onShareLocationWhatsApp: (Double, Double) -> Unit,
    onOpenYouTube: (String) -> Unit,
    onOpenInstagram: (String) -> Unit,
    onToggleTorch: () -> Unit,
    onSetAlarm: () -> Unit,
    onSetTimer: () -> Unit,
    onOpenCamera: () -> Unit,
    onOpenDialer: () -> Unit,
    onOpenWifi: () -> Unit,
    onOpenBluetooth: () -> Unit,
    onOpenAppSettings: () -> Unit,
    onOpenAccessibilitySettings: () -> Unit,
    onScrollUp: () -> Unit,
    onScrollDown: () -> Unit,
    onRequestCameraPermission: () -> Unit,
    cameraGestureActive: Boolean,
    onToggleCameraGesture: () -> Unit,
    battery: BatteryTelemetry,
    onRefreshBattery: () -> Unit,
    onApplyPowerSaver: () -> Unit,
    onOpenBatterySaverSettings: () -> Unit,
    scrollSignal: SharedFlow<GestureScrollDirection>? = null,
    modifier: Modifier = Modifier
) {
    val mayaTheme = LocalMayaTheme.current
    val context = LocalContext.current
    var waPhone by remember { mutableStateOf("") }
    var waMessage by remember { mutableStateOf("") }
    var ytQuery by remember { mutableStateOf("") }
    var igHandle by remember { mutableStateOf("") }
    val replyDrafts = remember { mutableStateMapOf<String, String>() }
    val listState = rememberLazyListState()

    ObserveGestureScroll(listState = listState, scrollSignal = scrollSignal)

    MayaScreenBackdrop(modifier = modifier) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Column {
                    Text(
                        text = "SYSTEMS & DEVICE CONTROL",
                        style = MaterialTheme.typography.labelMedium,
                        color = mayaTheme.primary
                    )
                    Text(
                        text = "Comms, Location, IP & Touchless HUD",
                        style = MaterialTheme.typography.headlineSmall,
                        color = mayaTheme.onBackground
                    )
                }
            }

            // 1. WhatsApp Smart Hub (Message Seen, Incoming Listener, Direct Reply & Send Chat)
            item {
                HudGlassCard(accentColor = mayaTheme.tertiary) {
                    HudSectionHeader(
                        title = "WhatsApp Smart Hub",
                        subtitle = if (permissions.notificationListenerEnabled) {
                            "Listener active • Read incoming & Direct Reply"
                        } else {
                            "Enable Notification Access to read & reply to incoming WhatsApp"
                        },
                        icon = Icons.AutoMirrored.Filled.Chat,
                        trailing = {
                            StatusPillBadge(
                                label = if (permissions.notificationListenerEnabled || whatsappConnected) "LINKED" else "SETUP",
                                active = permissions.notificationListenerEnabled || whatsappConnected
                            )
                        }
                    )

                    if (!permissions.notificationListenerEnabled) {
                        Button(
                            onClick = onOpenNotificationListenerSettings,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("enable_whatsapp_listener_button")
                        ) {
                            Text("Grant Notification Access for WhatsApp")
                        }
                    }

                    if (whatsappMessages.isEmpty()) {
                        Text(
                            text = "No incoming WhatsApp notifications captured yet. When messages arrive, they appear here with Seen tracking, AI quick replies, and Direct Reply.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = mayaTheme.onSurfaceVariant
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            whatsappMessages.take(8).forEach { msg ->
                                Surface(
                                    shape = MaterialTheme.shapes.medium,
                                    color = mayaTheme.surface.copy(alpha = 0.85f),
                                    border = BorderStroke(
                                        1.dp,
                                        if (msg.seenInMaya) mayaTheme.primary.copy(alpha = 0.16f)
                                        else mayaTheme.tertiary.copy(alpha = 0.5f)
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = msg.sender,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = mayaTheme.onBackground
                                            )
                                            val timeText = remember(msg.timestampMillis) {
                                                SimpleDateFormat("HH:mm", Locale.getDefault())
                                                    .format(Date(msg.timestampMillis))
                                            }
                                            Text(
                                                text = if (msg.seenInMaya) "Seen • $timeText" else "Unread • $timeText",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (msg.seenInMaya) mayaTheme.onSurfaceVariant else mayaTheme.tertiary
                                            )
                                        }

                                        Text(
                                            text = msg.text,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = mayaTheme.onBackground
                                        )

                                        if (msg.repliedText != null) {
                                            Text(
                                                text = "Replied: ${msg.repliedText}",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = mayaTheme.tertiary
                                            )
                                        }

                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            if (!msg.seenInMaya) {
                                                AssistChip(
                                                    onClick = { onMarkWhatsAppSeen(msg.id) },
                                                    label = { Text("Mark Seen") },
                                                    leadingIcon = {
                                                        Icon(
                                                            Icons.Default.CheckCircle,
                                                            contentDescription = null,
                                                            modifier = Modifier.size(16.dp)
                                                        )
                                                    }
                                                )
                                            }
                                            AssistChip(
                                                onClick = { onGenerateQuickReplies(msg) },
                                                label = { Text("AI Reply Ideas") },
                                                leadingIcon = {
                                                    Icon(
                                                        Icons.Default.AutoAwesome,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                }
                                            )
                                        }

                                        val suggestions = quickRepliesMap[msg.id].orEmpty()
                                        if (suggestions.isNotEmpty()) {
                                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                suggestions.forEach { suggestion ->
                                                    AssistChip(
                                                        onClick = { replyDrafts[msg.id] = suggestion },
                                                        label = { Text(suggestion, style = MaterialTheme.typography.labelSmall) }
                                                    )
                                                }
                                            }
                                        }

                                        if (msg.canDirectReply) {
                                            val draft = replyDrafts[msg.id].orEmpty()
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                OutlinedTextField(
                                                    value = draft,
                                                    onValueChange = { replyDrafts[msg.id] = it },
                                                    placeholder = { Text("Direct reply…") },
                                                    singleLine = true,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                Button(
                                                    onClick = {
                                                        val res = WhatsAppInboxBus.sendDirectReply(context, msg.id, draft)
                                                        if (res.isSuccess) {
                                                            replyDrafts[msg.id] = ""
                                                            onReplySentResult(true, null)
                                                        } else {
                                                            onReplySentResult(false, res.exceptionOrNull()?.localizedMessage)
                                                        }
                                                    },
                                                    enabled = draft.isNotBlank()
                                                ) {
                                                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send Reply")
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Send New WhatsApp Message
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "SEND NEW WHATSAPP MESSAGE",
                        style = MaterialTheme.typography.labelMedium,
                        color = mayaTheme.primary
                    )
                    OutlinedTextField(
                        value = waPhone,
                        onValueChange = { waPhone = it },
                        label = { Text("Phone number with country code (optional)") },
                        placeholder = { Text("e.g. +919876543210") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("whatsapp_phone_input")
                    )
                    OutlinedTextField(
                        value = waMessage,
                        onValueChange = { waMessage = it },
                        label = { Text("Message text") },
                        placeholder = { Text("Type your WhatsApp message…") },
                        maxLines = 3,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("whatsapp_message_input")
                    )
                    Button(
                        onClick = { onOpenWhatsAppNewChat(waPhone, waMessage) },
                        enabled = waMessage.isNotBlank() || waPhone.isNotBlank(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("whatsapp_send_chat_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Send via WhatsApp")
                    }
                }
            }

            // 2. Live Location & IP Address Telemetry
            item {
                HudGlassCard {
                    HudSectionHeader(
                        title = "Live Location & IP Telemetry",
                        subtitle = "${network.transportType} • ${location.statusMessage}",
                        icon = Icons.Default.LocationOn,
                        trailing = {
                            IconButton(onClick = {
                                onRefreshNetwork()
                                onRefreshLocation()
                            }) {
                                Icon(Icons.Default.Refresh, contentDescription = "Refresh Telemetry", tint = mayaTheme.primary)
                            }
                        }
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        InfoBox(
                            title = "LOCAL IPv4",
                            value = network.localIpv4,
                            onCopy = {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                cm.setPrimaryClip(ClipData.newPlainText("Local IP", network.localIpv4))
                            },
                            modifier = Modifier.weight(1f)
                        )
                        InfoBox(
                            title = "PUBLIC IP",
                            value = network.publicIp,
                            onCopy = {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                cm.setPrimaryClip(ClipData.newPlainText("Public IP", network.publicIp))
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    if (network.localIpv6 != "Unavailable") {
                        InfoBox(
                            title = "LOCAL IPv6",
                            value = network.localIpv6,
                            onCopy = {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                cm.setPrimaryClip(ClipData.newPlainText("Local IPv6", network.localIpv6))
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    if (!permissions.locationGranted) {
                        Button(
                            onClick = onRequestLocationPermission,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("grant_location_button")
                        ) {
                            Icon(Icons.Default.LocationOn, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Enable Live GPS Location")
                        }
                    } else {
                        val lat = location.latitude
                        val lng = location.longitude
                        if (lat != null && lng != null) {
                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                color = mayaTheme.surface.copy(alpha = 0.8f),
                                border = BorderStroke(1.dp, mayaTheme.primary.copy(alpha = 0.25f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "LAT: ${String.format(Locale.US, "%.6f", lat)}   LNG: ${String.format(Locale.US, "%.6f", lng)}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = mayaTheme.primary
                                    )
                                    Text(
                                        text = "Accuracy: ±${location.accuracyMeters?.toInt() ?: 0}m • Provider: ${location.provider}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = mayaTheme.onSurfaceVariant
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { onOpenMaps(lat, lng) },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Default.Map, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Open Maps")
                                }
                                Button(
                                    onClick = { onShareLocationWhatsApp(lat, lng) },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Share Pin")
                                }
                            }
                        } else {
                            Button(
                                onClick = onRefreshLocation,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Fetch Live GPS Coordinates")
                            }
                        }
                    }
                }
            }

            // 2b. System Battery Monitor & Power-Saving Modes
            item {
                HudGlassCard(
                    accentColor = if (battery.isLowPower) MaterialTheme.colorScheme.error else mayaTheme.tertiary
                ) {
                    HudSectionHeader(
                        title = "System Battery Monitor",
                        subtitle = when {
                            battery.isCharging -> "Charging • ${battery.levelPercent}% • ${String.format(Locale.US, "%.1f", battery.temperatureCelsius)}°C"
                            battery.isLowPower -> "LOW POWER ALERT • ${battery.levelPercent}% remaining"
                            else -> "Power Optimal • ${battery.levelPercent}%"
                        },
                        icon = if (battery.isLowPower) Icons.Default.BatteryAlert else Icons.Default.BatteryChargingFull,
                        trailing = {
                            IconButton(onClick = onRefreshBattery) {
                                Icon(Icons.Default.Refresh, contentDescription = "Refresh Battery", tint = mayaTheme.primary)
                            }
                        }
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = onApplyPowerSaver,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("systems_apply_power_saver_button")
                        ) {
                            Text("Maya Power Saver")
                        }
                        OutlinedButton(
                            onClick = onOpenBatterySaverSettings,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Android Saver")
                        }
                    }
                }
            }

            // 3. Touchless Screen Sharing
            item {
                HudGlassCard(accentColor = mayaTheme.secondary) {
                    HudSectionHeader(
                        title = "Touchless Screen Sharing",
                        subtitle = screenShare.statusText,
                        icon = Icons.Default.ScreenShare,
                        trailing = {
                            StatusPillBadge(
                                label = if (screenShare.active) "LIVE" else "OFF",
                                active = screenShare.active
                            )
                        }
                    )

                    if (screenShare.latestFrame != null && screenShare.active) {
                        Image(
                            bitmap = screenShare.latestFrame.asImageBitmap(),
                            contentDescription = "Live Screen Share Mirror",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(190.dp)
                                .clip(MaterialTheme.shapes.medium)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                if (screenShare.active) onStopScreenShare() else onStartScreenShare()
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (screenShare.active) MaterialTheme.colorScheme.error else mayaTheme.secondary
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("screen_share_toggle_button")
                        ) {
                            Icon(
                                imageVector = if (screenShare.active) Icons.Default.StopScreenShare else Icons.Default.ScreenShare,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (screenShare.active) "Stop Share" else "Start Mirror")
                        }
                        OutlinedButton(
                            onClick = onOpenCastSettings,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Cast, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Wireless Cast")
                        }
                    }
                }
            }

            // 4. YouTube, Instagram & Daily Phone Utilities
            item {
                HudGlassCard {
                    HudSectionHeader(
                        title = "YouTube, Instagram & Phone Tasks",
                        subtitle = "One-tap launches & everyday Android controls",
                        icon = Icons.Default.PlayArrow
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = ytQuery,
                            onValueChange = { ytQuery = it },
                            label = { Text("Search YouTube video / song") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Button(onClick = { onOpenYouTube(ytQuery.ifBlank { "Trending Music" }) }) {
                            Text("Play")
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = igHandle,
                            onValueChange = { igHandle = it },
                            label = { Text("Instagram username or URL") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Button(onClick = { onOpenInstagram(igHandle) }) {
                            Text("Open")
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(onClick = onToggleTorch, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Default.FlashlightOn, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(if (permissions.torchEnabled) "Torch Off" else "Torch On")
                        }
                        OutlinedButton(onClick = onSetAlarm, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Default.Alarm, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Alarm")
                        }
                        OutlinedButton(onClick = onSetTimer, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Default.Timer, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("5m Timer")
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(onClick = onOpenCamera, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Camera")
                        }
                        OutlinedButton(onClick = onOpenDialer, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Default.Phone, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Dialer")
                        }
                        OutlinedButton(onClick = onOpenWifi, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Default.Wifi, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Wi-Fi")
                        }
                        OutlinedButton(onClick = onOpenBluetooth, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Default.Bluetooth, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("BT")
                        }
                    }
                }
            }

            // 5. Full Access Control Device Permissions Matrix
            item {
                HudGlassCard(accentColor = mayaTheme.primary) {
                    HudSectionHeader(
                        title = "Device Access & Permissions",
                        subtitle = "Grant hardware & system capabilities for full control",
                        icon = Icons.Default.Security
                    )

                    PermissionRow(
                        title = "Microphone (Voice & Touchless)",
                        granted = permissions.micGranted,
                        onGrant = onRequestMicPermission
                    )
                    PermissionRow(
                        title = "Camera (Hand-Gesture Scroll)",
                        granted = permissions.cameraGranted,
                        onGrant = onRequestCameraPermission
                    )
                    PermissionRow(
                        title = "Live GPS Location",
                        granted = permissions.locationGranted,
                        onGrant = onRequestLocationPermission
                    )
                    PermissionRow(
                        title = "System Notifications",
                        granted = permissions.notificationsGranted,
                        onGrant = onRequestNotifPermission
                    )
                    PermissionRow(
                        title = "Notification Listener (WhatsApp Bridge)",
                        granted = permissions.notificationListenerEnabled,
                        onGrant = onOpenNotificationListenerSettings
                    )
                    PermissionRow(
                        title = "Touchless Scroll Service (Up / Down)",
                        granted = permissions.accessibilityScrollEnabled,
                        onGrant = onOpenAccessibilitySettings
                    )
                    PermissionRow(
                        title = "Screen Capture (MediaProjection)",
                        granted = permissions.screenShareActive,
                        actionLabel = if (permissions.screenShareActive) "Active" else "Start",
                        onGrant = onStartScreenShare
                    )

                    Button(
                        onClick = onToggleCameraGesture,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (cameraGestureActive) mayaTheme.tertiary else mayaTheme.primary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("camera_gesture_toggle_button")
                    ) {
                        Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            if (cameraGestureActive) "Camera Hand-Gesture Scroll: ON (Tap to Stop)"
                            else "Start Camera Hand-Gesture Scroll"
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onScrollUp,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Scroll Screen Up")
                        }
                        OutlinedButton(
                            onClick = onScrollDown,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Scroll Screen Down")
                        }
                    }

                    OutlinedButton(
                        onClick = onOpenAppSettings,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Open Full System App Permissions")
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun InfoBox(
    title: String,
    value: String,
    onCopy: () -> Unit,
    modifier: Modifier = Modifier
) {
    val mayaTheme = LocalMayaTheme.current
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        color = mayaTheme.surface.copy(alpha = 0.8f),
        border = BorderStroke(1.dp, mayaTheme.primary.copy(alpha = 0.18f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelSmall,
                    color = mayaTheme.onSurfaceVariant
                )
                Text(
                    text = value,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = mayaTheme.onBackground
                )
            }
            IconButton(onClick = onCopy, modifier = Modifier.size(30.dp)) {
                Icon(
                    imageVector = Icons.Default.ContentCopy,
                    contentDescription = "Copy $title",
                    tint = mayaTheme.primary,
                    modifier = Modifier.size(15.dp)
                )
            }
        }
    }
}

@Composable
private fun PermissionRow(
    title: String,
    granted: Boolean,
    actionLabel: String = "Grant",
    onGrant: () -> Unit
) {
    val mayaTheme = LocalMayaTheme.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium,
            color = mayaTheme.onBackground,
            modifier = Modifier.weight(1f)
        )
        Spacer(modifier = Modifier.width(8.dp))
        if (granted) {
            StatusPillBadge(label = "GRANTED", active = true)
        } else {
            AssistChip(
                onClick = onGrant,
                label = { Text(actionLabel, style = MaterialTheme.typography.labelSmall) }
            )
        }
    }
}
