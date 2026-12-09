package com.wifidrop.app.network

import android.os.Build
import com.wifidrop.app.model.NearbyDevice
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.nio.charset.StandardCharsets
import java.util.UUID

class DeviceDiscovery(
    private val scope: CoroutineScope,
    private val getServerPort: () -> Int,
    private val onDevicesChanged: (List<NearbyDevice>) -> Unit
) {
    private val selfId = UUID.randomUUID().toString().take(8)
    private val selfName = "${Build.MANUFACTURER} ${Build.MODEL}".trim()
    private val devices = mutableMapOf<String, NearbyDevice>()
    private var listenJob: Job? = null
    private var beaconJob: Job? = null
    private var socket: DatagramSocket? = null

    fun start() {
        stop()
        listenJob = scope.launch(Dispatchers.IO) {
            try {
                val ds = DatagramSocket(null).apply {
                    reuseAddress = true
                    broadcast = true
                    bind(java.net.InetSocketAddress(DISCOVERY_PORT))
                    soTimeout = 2000
                }
                socket = ds
                val buf = ByteArray(1024)
                while (isActive && !ds.isClosed) {
                    try {
                        val packet = DatagramPacket(buf, buf.size)
                        ds.receive(packet)
                        val text = String(packet.data, 0, packet.length, StandardCharsets.UTF_8)
                        val json = JSONObject(text)
                        if (json.optString("app") != "WiFiDrop") continue
                        val id = json.optString("id")
                        if (id.isBlank() || id == selfId) continue
                        val name = json.optString("name", "Android")
                        val port = json.optInt("port", 8080)
                        val ip = packet.address.hostAddress ?: continue
                        synchronized(devices) {
                            devices[id] = NearbyDevice(
                                id = id,
                                name = name,
                                ip = ip,
                                port = port,
                                lastSeenMs = System.currentTimeMillis()
                            )
                        }
                        publishDevices()
                    } catch (_: Exception) {
                        pruneStale()
                    }
                }
            } catch (_: Exception) {
                // Порт может быть занят или сеть недоступна
            }
        }

        beaconJob = scope.launch(Dispatchers.IO) {
            val payload = JSONObject().apply {
                put("app", "WiFiDrop")
                put("id", selfId)
                put("name", selfName)
            }
            while (isActive) {
                try {
                    payload.put("port", getServerPort())
                    val bytes = payload.toString().toByteArray(StandardCharsets.UTF_8)
                    val targets = NetworkUtils.getBroadcastAddresses()
                    DatagramSocket().use { sender ->
                        sender.broadcast = true
                        for (ip in targets) {
                            runCatching {
                                val packet = DatagramPacket(
                                    bytes,
                                    bytes.size,
                                    InetAddress.getByName(ip),
                                    DISCOVERY_PORT
                                )
                                sender.send(packet)
                            }
                        }
                    }
                } catch (_: Exception) {
                    // ignore
                }
                pruneStale()
                delay(2500)
            }
        }
    }

    fun stop() {
        beaconJob?.cancel()
        listenJob?.cancel()
        beaconJob = null
        listenJob = null
        runCatching { socket?.close() }
        socket = null
        synchronized(devices) { devices.clear() }
    }

    private fun pruneStale() {
        val now = System.currentTimeMillis()
        var changed = false
        synchronized(devices) {
            val it = devices.entries.iterator()
            while (it.hasNext()) {
                if (now - it.next().value.lastSeenMs > 9000L) {
                    it.remove()
                    changed = true
                }
            }
        }
        if (changed) publishDevices()
    }

    private fun publishDevices() {
        val list = synchronized(devices) {
            devices.values.sortedBy { it.name }
        }
        onDevicesChanged(list)
    }

    companion object {
        const val DISCOVERY_PORT = 45678
    }
}
