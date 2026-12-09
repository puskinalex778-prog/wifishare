package com.wifidrop.app.network

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.net.wifi.WifiManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import com.wifidrop.app.model.HotspotInfo

class HotspotController(private val context: Context) {

    private var reservation: WifiManager.LocalOnlyHotspotReservation? = null

    @SuppressLint("MissingPermission")
    fun startHotspot(
        onStarted: (HotspotInfo) -> Unit,
        onError: (String) -> Unit
    ) {
        val wifiManager = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
        if (wifiManager == null) {
            onError("Wi-Fi модуль недоступен на этом устройстве")
            return
        }

        stopHotspot()

        try {
            wifiManager.startLocalOnlyHotspot(
                object : WifiManager.LocalOnlyHotspotCallback() {
                    override fun onStarted(res: WifiManager.LocalOnlyHotspotReservation?) {
                        super.onStarted(res)
                        reservation = res
                        val ssid: String
                        val password: String
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                            val softAp = res?.softApConfiguration
                            @Suppress("DEPRECATION")
                            ssid = softAp?.wifiSsid?.toString()?.removeSurrounding("\"")
                                ?: softAp?.ssid
                                ?: "WiFiDrop"
                            password = softAp?.passphrase.orEmpty()
                        } else {
                            @Suppress("DEPRECATION")
                            val cfg = res?.wifiConfiguration
                            @Suppress("DEPRECATION")
                            ssid = cfg?.SSID?.removeSurrounding("\"") ?: "WiFiDrop"
                            @Suppress("DEPRECATION")
                            password = cfg?.preSharedKey.orEmpty()
                        }
                        onStarted(HotspotInfo(ssid = ssid, password = password, isActive = true))
                    }

                    override fun onStopped() {
                        super.onStopped()
                        reservation = null
                    }

                    override fun onFailed(reason: Int) {
                        super.onFailed(reason)
                        val msg = when (reason) {
                            ERROR_NO_CHANNEL -> "Не удалось выбрать канал Wi-Fi. Попробуйте включить системную точку доступа."
                            ERROR_GENERIC -> "Прошивка запретила создание временной сети. Включите системную точку доступа кнопкой ниже."
                            ERROR_INCOMPATIBLE_MODE -> "Сначала отключите текущую точку доступа или Wi-Fi Direct."
                            ERROR_TETHERING_DISALLOWED -> "Точка доступа запрещена политикой устройства."
                            else -> "Не удалось создать Wi-Fi сеть (код $reason)."
                        }
                        onError(msg)
                    }
                },
                Handler(Looper.getMainLooper())
            )
        } catch (se: SecurityException) {
            onError("Нет разрешения на управление Wi-Fi / геолокацией. Выдайте разрешение и попробуйте снова.")
        } catch (e: Exception) {
            onError(e.message ?: "Ошибка запуска точки доступа")
        }
    }

    fun stopHotspot() {
        runCatching { reservation?.close() }
        reservation = null
    }

    fun openSystemHotspotSettings() {
        val intent = Intent(Settings.ACTION_WIRELESS_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }
}
