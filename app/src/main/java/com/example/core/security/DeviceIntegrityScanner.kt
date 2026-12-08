package com.example.core.security

import android.annotation.SuppressLint
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import android.provider.Settings
import java.io.File
import java.net.NetworkInterface

enum class RiskLevel {
    LOW, MEDIUM, HIGH, CRITICAL
}

data class DeviceIntegrityReport(
    val fingerprintHash: String,
    val shortFingerprint: String,
    val deviceModel: String,
    val osVersion: String,
    val vpnActive: Boolean,
    val rootDetected: Boolean,
    val emulatorDetected: Boolean,
    val debugBuild: Boolean,
    val networkTransport: String,
    val riskScore: Int,
    val riskLevel: RiskLevel,
    val scannedAtMillis: Long
)

/**
 * Performs real on-device anti-fraud telemetry checks using Android SDK APIs:
 * - Active VPN transport / tun interface detection
 * - Root binary & test-keys checks
 * - Emulator hardware / fingerprint checks
 * - Stable SHA-256 device fingerprint for single-account-per-device binding
 */
object DeviceIntegrityScanner {

    private val rootBinaryPaths = listOf(
        "/system/app/Superuser.apk",
        "/sbin/su",
        "/system/bin/su",
        "/system/xbin/su",
        "/data/local/xbin/su",
        "/data/local/bin/su",
        "/system/sd/xbin/su",
        "/system/bin/failsafe/su",
        "/data/local/su",
        "/su/bin/su",
        "/system/xbin/magisk"
    )

    @SuppressLint("HardwareIds")
    fun scan(context: Context): DeviceIntegrityReport {
        val androidId = runCatching {
            Settings.Secure.getString(context.contentResolver, Settings.Secure.ANDROID_ID)
        }.getOrNull().orEmpty()

        val rawIdentity = listOf(
            androidId,
            Build.BRAND,
            Build.MANUFACTURER,
            Build.MODEL,
            Build.BOARD,
            Build.HARDWARE,
            Build.SUPPORTED_ABIS.joinToString(",")
        ).joinToString("|")

        val fingerprint = KeystoreCryptoManager.sha256Hex(rawIdentity)
        val vpnActive = detectVpn(context)
        val rootDetected = detectRoot()
        val emulatorDetected = detectEmulator()
        val transport = detectNetworkTransport(context)

        var risk = 0
        if (vpnActive) risk += 35
        if (rootDetected) risk += 45
        if (emulatorDetected) risk += 25
        risk = risk.coerceIn(0, 100)

        val level = when {
            risk >= 70 -> RiskLevel.CRITICAL
            risk >= 45 -> RiskLevel.HIGH
            risk >= 20 -> RiskLevel.MEDIUM
            else -> RiskLevel.LOW
        }

        val modelLabel = listOf(Build.MANUFACTURER, Build.MODEL)
            .filter { it.isNotBlank() }
            .distinct()
            .joinToString(" ")

        return DeviceIntegrityReport(
            fingerprintHash = fingerprint,
            shortFingerprint = "${fingerprint.take(8)}…${fingerprint.takeLast(8)}".uppercase(),
            deviceModel = modelLabel.ifBlank { "Android Device" },
            osVersion = "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})",
            vpnActive = vpnActive,
            rootDetected = rootDetected,
            emulatorDetected = emulatorDetected,
            debugBuild = (context.applicationInfo.flags and android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE) != 0,
            networkTransport = transport,
            riskScore = risk,
            riskLevel = level,
            scannedAtMillis = System.currentTimeMillis()
        )
    }

    private fun detectVpn(context: Context): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        val activeCaps = cm?.getNetworkCapabilities(cm.activeNetwork)
        if (activeCaps?.hasTransport(NetworkCapabilities.TRANSPORT_VPN) == true) {
            return true
        }
        return runCatching {
            val interfaces = NetworkInterface.getNetworkInterfaces()?.toList().orEmpty()
            interfaces.any { iface ->
                iface.isUp && (
                    iface.name.startsWith("tun", ignoreCase = true) ||
                        iface.name.startsWith("ppp", ignoreCase = true) ||
                        iface.name.startsWith("pptp", ignoreCase = true) ||
                        iface.name.startsWith("wg", ignoreCase = true)
                    )
            }
        }.getOrDefault(false)
    }

    private fun detectRoot(): Boolean {
        val testKeys = Build.TAGS?.contains("test-keys", ignoreCase = true) == true
        if (testKeys) return true
        return rootBinaryPaths.any { path -> runCatching { File(path).exists() }.getOrDefault(false) }
    }

    private fun detectEmulator(): Boolean {
        return Build.FINGERPRINT.startsWith("generic") ||
            Build.FINGERPRINT.startsWith("unknown") ||
            Build.FINGERPRINT.contains("emulator", ignoreCase = true) ||
            Build.MODEL.contains("google_sdk", ignoreCase = true) ||
            Build.MODEL.contains("Emulator", ignoreCase = true) ||
            Build.MODEL.contains("Android SDK built for x86", ignoreCase = true) ||
            Build.MANUFACTURER.contains("Genymotion", ignoreCase = true) ||
            Build.HARDWARE.contains("goldfish", ignoreCase = true) ||
            Build.HARDWARE.contains("ranchu", ignoreCase = true) ||
            Build.PRODUCT.contains("sdk_gphone", ignoreCase = true) ||
            Build.PRODUCT.contains("emulator", ignoreCase = true) ||
            (Build.BRAND.startsWith("generic") && Build.DEVICE.startsWith("generic"))
    }

    private fun detectNetworkTransport(context: Context): String {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return "UNKNOWN"
        val caps = cm.getNetworkCapabilities(cm.activeNetwork) ?: return "OFFLINE"
        return when {
            caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN) -> "VPN"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "WIFI"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "CELLULAR"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "ETHERNET"
            else -> "OTHER"
        }
    }
}
