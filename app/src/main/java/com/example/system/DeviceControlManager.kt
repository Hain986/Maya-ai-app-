package com.example.system

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Build
import android.provider.AlarmClock
import android.provider.MediaStore
import android.provider.Settings
import android.speech.SpeechRecognizer
import android.util.Log
import androidx.core.content.ContextCompat
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import com.example.MainActivity
import com.example.R
import com.example.model.DevicePermissionStatus
import com.example.model.LiveLocationState
import com.example.model.NetworkTelemetry
import com.example.service.MayaNotificationListenerService
import com.example.service.ScreenShareBus
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.Inet4Address
import java.net.Inet6Address
import java.net.NetworkInterface
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume

import android.app.KeyguardManager
import android.hardware.biometrics.BiometricManager
import android.hardware.biometrics.BiometricPrompt
import android.os.CancellationSignal
import com.example.service.MayaAccessibilityService

private const val TAG = "DeviceControlManager"

class DeviceControlManager(private val context: Context) {

    private val httpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(6, TimeUnit.SECONDS)
            .readTimeout(6, TimeUnit.SECONDS)
            .build()
    }

    private val fusedLocationClient by lazy {
        LocationServices.getFusedLocationProviderClient(context)
    }

    private var rearCameraId: String? = null
    private var torchCurrentlyOn = false

    init {
        rearCameraId = findFlashCameraId()
    }

    private fun findFlashCameraId(): String? {
        return try {
            val cm = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
            cm.cameraIdList.firstOrNull { id ->
                val chars = cm.getCameraCharacteristics(id)
                val hasFlash = chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
                val lens = chars.get(CameraCharacteristics.LENS_FACING)
                hasFlash && lens == CameraCharacteristics.LENS_FACING_BACK
            }
        } catch (e: Exception) {
            Log.w(TAG, "Unable to inspect camera flash", e)
            null
        }
    }

    fun checkPermissionsStatus(): DevicePermissionStatus {
        val mic = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED

        val cam = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED

        val fine = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        val notif = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else true

        return DevicePermissionStatus(
            micGranted = mic,
            cameraGranted = cam,
            locationGranted = fine || coarse,
            notificationsGranted = notif,
            notificationListenerEnabled = MayaNotificationListenerService.isEnabled(context),
            accessibilityScrollEnabled = MayaAccessibilityService.isEnabled(context),
            screenShareActive = ScreenShareBus.state.value.active,
            torchAvailable = rearCameraId != null,
            torchEnabled = torchCurrentlyOn
        )
    }

    fun openAccessibilitySettings(): Boolean =
        launchIntent(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))

    fun triggerSystemScrollDown(): Boolean = MayaAccessibilityService.scrollDown()

    fun triggerSystemScrollUp(): Boolean = MayaAccessibilityService.scrollUp()

    fun createBatteryMonitor(onLowBatteryAlert: (com.example.model.BatteryTelemetry) -> Unit): BatteryMonitor =
        BatteryMonitor(context.applicationContext, onLowBatteryAlert)

    fun authenticateFaceOrBiometric(
        hostContext: Context = context,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            try {
                val prompt = BiometricPrompt.Builder(hostContext)
                    .setTitle("Maya Face Scan Lock")
                    .setSubtitle("Verify Face or Device Biometric to unlock Maya Core")
                    .apply {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                            setAllowedAuthenticators(
                                BiometricManager.Authenticators.BIOMETRIC_WEAK or
                                    BiometricManager.Authenticators.DEVICE_CREDENTIAL
                            )
                        } else {
                            setNegativeButton(
                                "Cancel",
                                ContextCompat.getMainExecutor(hostContext)
                            ) { _, _ -> onError("Face scan cancelled.") }
                        }
                    }
                    .build()

                prompt.authenticate(
                    CancellationSignal(),
                    ContextCompat.getMainExecutor(hostContext),
                    object : BiometricPrompt.AuthenticationCallback() {
                        override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult?) {
                            onSuccess()
                        }

                        override fun onAuthenticationError(errorCode: Int, errString: CharSequence?) {
                            onError(errString?.toString() ?: "Biometric authentication failed.")
                        }

                        override fun onAuthenticationFailed() {
                            onError("Face/biometric not recognized. Try again.")
                        }
                    }
                )
            } catch (e: Exception) {
                Log.w(TAG, "BiometricPrompt fallback triggered", e)
                val km = hostContext.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
                if (km?.isDeviceSecure == false) {
                    onSuccess()
                } else {
                    onError(e.localizedMessage ?: "Biometric prompt unavailable on this device.")
                }
            }
        } else {
            onSuccess()
        }
    }

    fun toggleFlashlight(enable: Boolean): Result<Boolean> {
        val camId = rearCameraId ?: return Result.failure(IllegalStateException("Flashlight hardware unavailable"))
        return try {
            val cm = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
            cm.setTorchMode(camId, enable)
            torchCurrentlyOn = enable
            Result.success(enable)
        } catch (e: Exception) {
            Log.e(TAG, "Torch toggle failed", e)
            Result.failure(e)
        }
    }

    fun isOnDeviceSpeechAvailable(): Boolean {
        return Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            SpeechRecognizer.isOnDeviceRecognitionAvailable(context)
    }

    fun isNetworkConnectedNow(): Boolean {
        return try {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
            val activeNet = cm.activeNetwork
            val caps = if (activeNet != null) cm.getNetworkCapabilities(activeNet) else null
            caps != null && caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        } catch (_: Exception) {
            false
        }
    }

    fun observeNetworkConnected(onChanged: (Boolean) -> Unit): () -> Unit {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                onChanged(true)
            }

            override fun onLost(network: Network) {
                onChanged(isNetworkConnectedNow())
            }

            override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) {
                onChanged(networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET))
            }
        }
        return try {
            cm.registerDefaultNetworkCallback(callback)
            val cleanup: () -> Unit = {
                try {
                    cm.unregisterNetworkCallback(callback)
                } catch (_: Exception) {
                }
            }
            cleanup
        } catch (e: Exception) {
            Log.w(TAG, "Unable to register default network callback", e)
            val noOp: () -> Unit = {}
            noOp
        }
    }

    fun readLocalNetworkTelemetrySync(): NetworkTelemetry {
        var ipv4 = "Unavailable"
        var ipv6 = "Unavailable"
        try {
            val interfaces = NetworkInterface.getNetworkInterfaces()
            while (interfaces != null && interfaces.hasMoreElements()) {
                val intf = interfaces.nextElement()
                if (!intf.isUp || intf.isLoopback) continue
                val addrs = intf.inetAddresses
                while (addrs.hasMoreElements()) {
                    val addr = addrs.nextElement()
                    if (addr.isLoopbackAddress) continue
                    val host = addr.hostAddress ?: continue
                    if (addr is Inet4Address && ipv4 == "Unavailable") {
                        ipv4 = host
                    } else if (addr is Inet6Address && !addr.isLinkLocalAddress && ipv6 == "Unavailable") {
                        ipv6 = host.substringBefore('%')
                    }
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Failed enumerating local interfaces", e)
        }

        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val activeNet = cm.activeNetwork
        val caps = if (activeNet != null) cm.getNetworkCapabilities(activeNet) else null
        val connected = caps != null && caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        val transport = when {
            caps == null -> "Offline"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "Cellular (4G/5G)"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN) -> "VPN Tunnel"
            else -> "Active Network"
        }

        return NetworkTelemetry(
            localIpv4 = ipv4,
            localIpv6 = ipv6,
            publicIp = if (connected) "Checking…" else "Offline",
            transportType = transport,
            isConnected = connected
        )
    }

    suspend fun fetchNetworkTelemetry(): NetworkTelemetry = withContext(Dispatchers.IO) {
        val local = readLocalNetworkTelemetrySync()
        var publicIp = if (local.isConnected) "Unavailable" else "Offline"
        if (local.isConnected) {
            try {
                val req = Request.Builder()
                    .url("https://api.ipify.org?format=json")
                    .build()
                httpClient.newCall(req).execute().use { resp ->
                    if (resp.isSuccessful) {
                        val body = resp.body?.string().orEmpty()
                        val parsed = JSONObject(body).optString("ip", "")
                        if (parsed.isNotBlank()) publicIp = parsed
                    }
                }
            } catch (e: Exception) {
                Log.w(TAG, "Public IP lookup failed", e)
            }
        }

        local.copy(publicIp = publicIp)
    }

    @SuppressLint("MissingPermission")
    suspend fun fetchLiveLocation(): LiveLocationState {
        val hasFine = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val hasCoarse = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        if (!hasFine && !hasCoarse) {
            return LiveLocationState(statusMessage = "Location permission required")
        }

        val priority = if (hasFine) Priority.PRIORITY_HIGH_ACCURACY else Priority.PRIORITY_BALANCED_POWER_ACCURACY
        return suspendCancellableCoroutine { cont ->
            val cts = CancellationTokenSource()
            cont.invokeOnCancellation { cts.cancel() }

            fusedLocationClient.getCurrentLocation(priority, cts.token)
                .addOnSuccessListener { loc ->
                    if (loc != null) {
                        cont.resume(
                            LiveLocationState(
                                latitude = loc.latitude,
                                longitude = loc.longitude,
                                accuracyMeters = loc.accuracy,
                                altitudeMeters = if (loc.hasAltitude()) loc.altitude else null,
                                provider = loc.provider ?: "Fused",
                                statusMessage = "GPS Lock Active",
                                updatedAtMillis = System.currentTimeMillis()
                            )
                        )
                    } else {
                        fusedLocationClient.lastLocation
                            .addOnSuccessListener { last ->
                                if (last != null) {
                                    cont.resume(
                                        LiveLocationState(
                                            latitude = last.latitude,
                                            longitude = last.longitude,
                                            accuracyMeters = last.accuracy,
                                            altitudeMeters = if (last.hasAltitude()) last.altitude else null,
                                            provider = last.provider ?: "LastKnown",
                                            statusMessage = "Last Known Fix",
                                            updatedAtMillis = last.time
                                        )
                                    )
                                } else {
                                    cont.resume(
                                        LiveLocationState(statusMessage = "No GPS fix yet — ensure Location is enabled on device")
                                    )
                                }
                            }
                            .addOnFailureListener { err ->
                                cont.resume(
                                    LiveLocationState(statusMessage = err.localizedMessage ?: "Location unavailable")
                                )
                            }
                    }
                }
                .addOnFailureListener { err ->
                    cont.resume(
                        LiveLocationState(statusMessage = err.localizedMessage ?: "Location fetch failed")
                    )
                }
        }
    }

    fun openYouTubeQuery(query: String): Boolean {
        val encoded = Uri.encode(query.trim())
        val webUri = Uri.parse("https://www.youtube.com/results?search_query=$encoded")
        return launchUrl(webUri.toString())
    }

    fun playFavouriteSong(song: String, artist: String, songUrl: String): Boolean {
        if (songUrl.isNotBlank() && (songUrl.startsWith("http://") || songUrl.startsWith("https://"))) {
            return launchUrl(songUrl)
        }
        val query = listOf(song, artist).filter { it.isNotBlank() }.joinToString(" ").ifBlank { "Top Trending Music" }
        return openYouTubeQuery(query)
    }

    fun openInstagram(handleOrUrl: String): Boolean {
        val clean = handleOrUrl.trim()
        val url = when {
            clean.isBlank() -> "https://www.instagram.com/"
            clean.startsWith("http://") || clean.startsWith("https://") -> clean
            else -> "https://www.instagram.com/${clean.removePrefix("@")}/"
        }
        return launchUrl(url)
    }

    fun openWhatsAppChat(phoneNumber: String, message: String): Boolean {
        val digits = phoneNumber.filter { it.isDigit() }
        val encodedMsg = Uri.encode(message)
        val url = if (digits.isNotBlank()) {
            "https://wa.me/$digits?text=$encodedMsg"
        } else {
            "https://api.whatsapp.com/send?text=$encodedMsg"
        }
        return launchUrl(url)
    }

    fun openMapsCoordinates(lat: Double, lng: Double): Boolean {
        val uri = Uri.parse("geo:$lat,$lng?q=$lat,$lng(My+Live+Location)")
        return launchIntent(Intent(Intent.ACTION_VIEW, uri))
    }

    fun shareText(title: String, text: String): Boolean {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, title)
            putExtra(Intent.EXTRA_TEXT, text)
        }
        return launchIntent(Intent.createChooser(sendIntent, title))
    }

    fun getAppShareUrl(): String = context.getString(R.string.maya_app_share_url)

    fun shareAppLink(customUrl: String = getAppShareUrl()): Boolean {
        val cleanUrl = customUrl.trim().ifBlank { getAppShareUrl() }
        val message = "Try Maya AI — Voice HUD, 15 Languages & Gemini Assistant!\n" +
            "Open or install shortcut in any browser:\n$cleanUrl"
        return shareText("Share Maya AI App Link", message)
    }

    fun pinAppHomeShortcut(): Result<String> {
        return try {
            if (!ShortcutManagerCompat.isRequestPinShortcutSupported(context)) {
                return Result.failure(IllegalStateException("Launcher does not support pinned shortcuts on this device."))
            }
            val launchIntent = Intent(context, MainActivity::class.java).apply {
                action = Intent.ACTION_MAIN
                addCategory(Intent.CATEGORY_LAUNCHER)
            }
            val shortcut = ShortcutInfoCompat.Builder(context, "maya_ai_home_shortcut")
                .setShortLabel("Maya AI")
                .setLongLabel("Maya AI Voice & HUD")
                .setIcon(IconCompat.createWithResource(context, R.mipmap.ic_launcher))
                .setIntent(launchIntent)
                .build()
            val requested = ShortcutManagerCompat.requestPinShortcut(context, shortcut, null)
            if (requested) {
                Result.success("Maya AI Home Screen shortcut prompt sent! Tap Add to pin.")
            } else {
                Result.failure(IllegalStateException("Unable to request pinned shortcut from launcher."))
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed pinning app shortcut", e)
            Result.failure(e)
        }
    }

    fun pinBrowserWebShortcut(rawUrl: String = getAppShareUrl()): Result<String> {
        return try {
            if (!ShortcutManagerCompat.isRequestPinShortcutSupported(context)) {
                return Result.failure(IllegalStateException("Launcher does not support pinned shortcuts on this device."))
            }
            val cleanUrl = rawUrl.trim().ifBlank { getAppShareUrl() }
            val normalized = if (cleanUrl.startsWith("http://") || cleanUrl.startsWith("https://")) {
                cleanUrl
            } else {
                "https://$cleanUrl"
            }
            val webIntent = Intent(Intent.ACTION_VIEW, Uri.parse(normalized))
            val shortcut = ShortcutInfoCompat.Builder(context, "maya_ai_browser_shortcut")
                .setShortLabel("Maya Web")
                .setLongLabel("Maya AI (Any Browser)")
                .setIcon(IconCompat.createWithResource(context, R.mipmap.ic_launcher_round))
                .setIntent(webIntent)
                .build()
            val requested = ShortcutManagerCompat.requestPinShortcut(context, shortcut, null)
            if (requested) {
                Result.success("Browser shortcut prompt sent! Tap Add to install on Home Screen.")
            } else {
                Result.failure(IllegalStateException("Unable to pin browser shortcut."))
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed pinning browser shortcut", e)
            Result.failure(e)
        }
    }

    fun buildBrowserShortcutHtml(rawUrl: String = getAppShareUrl()): String {
        val cleanUrl = rawUrl.trim().ifBlank { getAppShareUrl() }
        val normalized = if (cleanUrl.startsWith("http://") || cleanUrl.startsWith("https://")) {
            cleanUrl
        } else {
            "https://$cleanUrl"
        }
        val escapedUrl = normalized
            .replace("&", "&amp;")
            .replace("\"", "&quot;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
        return """
            <!DOCTYPE html>
            <html lang="en">
            <head>
              <meta charset="UTF-8" />
              <meta name="viewport" content="width=device-width, initial-scale=1.0" />
              <meta name="apple-mobile-web-app-capable" content="yes" />
              <meta name="mobile-web-app-capable" content="yes" />
              <title>Maya AI • Quick Launch Shortcut</title>
              <meta http-equiv="refresh" content="1;url=$escapedUrl" />
              <style>
                body {
                  margin: 0;
                  min-height: 100vh;
                  display: flex;
                  align-items: center;
                  justify-content: center;
                  background: radial-gradient(circle at top, #3b0764, #060b18 70%);
                  color: #f8fafc;
                  font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, sans-serif;
                  padding: 24px;
                }
                .card {
                  max-width: 420px;
                  width: 100%;
                  background: rgba(15, 23, 42, 0.85);
                  border: 1px solid rgba(0, 229, 255, 0.45);
                  border-radius: 24px;
                  padding: 28px;
                  text-align: center;
                  box-shadow: 0 20px 50px rgba(0, 0, 0, 0.45);
                }
                h1 { margin: 0 0 8px; color: #00e5ff; font-size: 24px; }
                p { margin: 0 0 20px; color: #cbd5e1; font-size: 14px; line-height: 1.5; }
                a.btn {
                  display: inline-block;
                  padding: 14px 24px;
                  border-radius: 999px;
                  background: linear-gradient(90deg, #00e5ff, #a855f7);
                  color: #040a14;
                  font-weight: 700;
                  text-decoration: none;
                }
              </style>
            </head>
            <body>
              <div class="card">
                <h1>Maya AI</h1>
                <p>Launching Maya AI in your browser. Tap below if it does not open automatically, or use your browser menu &rarr; Add to Home Screen / Install.</p>
                <a class="btn" href="$escapedUrl">Launch Maya AI</a>
              </div>
              <script>setTimeout(function(){ window.location.href = "$escapedUrl"; }, 600);</script>
            </body>
            </html>
        """.trimIndent()
    }

    fun setAlarm(hour: Int, minute: Int, message: String): Boolean {
        val intent = Intent(AlarmClock.ACTION_SET_ALARM).apply {
            putExtra(AlarmClock.EXTRA_HOUR, hour.coerceIn(0, 23))
            putExtra(AlarmClock.EXTRA_MINUTES, minute.coerceIn(0, 59))
            putExtra(AlarmClock.EXTRA_MESSAGE, message.ifBlank { "Maya AI Alarm" })
            putExtra(AlarmClock.EXTRA_SKIP_UI, false)
        }
        return launchIntent(intent)
    }

    fun setTimer(seconds: Int, message: String): Boolean {
        val intent = Intent(AlarmClock.ACTION_SET_TIMER).apply {
            putExtra(AlarmClock.EXTRA_LENGTH, seconds.coerceAtLeast(5))
            putExtra(AlarmClock.EXTRA_MESSAGE, message.ifBlank { "Maya AI Timer" })
            putExtra(AlarmClock.EXTRA_SKIP_UI, false)
        }
        return launchIntent(intent)
    }

    fun openDialer(phone: String = ""): Boolean {
        val uri = if (phone.isBlank()) Uri.parse("tel:") else Uri.parse("tel:${Uri.encode(phone)}")
        return launchIntent(Intent(Intent.ACTION_DIAL, uri))
    }

    fun openCamera(): Boolean = launchIntent(Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA))

    fun openNotificationListenerSettings(): Boolean =
        launchIntent(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))

    fun openCastSettings(): Boolean =
        launchIntent(Intent(Settings.ACTION_CAST_SETTINGS))

    fun openWifiSettings(): Boolean =
        launchIntent(Intent(Settings.ACTION_WIFI_SETTINGS))

    fun openBluetoothSettings(): Boolean =
        launchIntent(Intent(Settings.ACTION_BLUETOOTH_SETTINGS))

    fun openBatterySaverSettings(): Boolean =
        launchIntent(Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS))

    fun openAppDetailsSettings(): Boolean {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", context.packageName, null)
        }
        return launchIntent(intent)
    }

    fun launchUrl(rawUrl: String): Boolean {
        val normalized = if (rawUrl.startsWith("http://") || rawUrl.startsWith("https://")) {
            rawUrl
        } else {
            "https://$rawUrl"
        }
        return launchIntent(Intent(Intent.ACTION_VIEW, Uri.parse(normalized)))
    }

    private fun launchIntent(intent: Intent): Boolean {
        return try {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            true
        } catch (e: Exception) {
            Log.w(TAG, "Unable to launch intent: ${intent.action}", e)
            false
        }
    }
}
