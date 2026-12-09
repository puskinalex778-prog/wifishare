package com.wifidrop.app.network

import java.net.Inet4Address
import java.net.NetworkInterface

object NetworkUtils {

    /**
     * Возвращает лучший локальный IPv4 адрес телефона.
     * Если активна точка доступа (ap0/swlan0/wlan1/softap), отдаёт приоритет ей.
     */
    fun getBestLocalIpAddress(preferHotspot: Boolean = false): String? {
        val candidates = mutableListOf<Pair<Int, String>>()
        try {
            val interfaces = NetworkInterface.getNetworkInterfaces()?.toList().orEmpty()
            for (ni in interfaces) {
                if (!ni.isUp || ni.isLoopback || ni.isVirtual) continue
                val name = ni.name.lowercase()
                val addrs = ni.inetAddresses.toList()
                for (addr in addrs) {
                    if (addr !is Inet4Address || addr.isLoopbackAddress) continue
                    val ip = addr.hostAddress ?: continue
                    val priority = when {
                        preferHotspot && (name.contains("ap") || name.contains("swlan") || name.contains("wlan1") || ip.startsWith("192.168.43.") || ip.startsWith("192.168.49.")) -> 100
                        name.startsWith("wlan") -> 80
                        name.contains("ap") || name.contains("swlan") -> 75
                        name.startsWith("eth") || name.startsWith("rndis") -> 50
                        else -> 10
                    }
                    candidates.add(priority to ip)
                }
            }
        } catch (_: Exception) {
            // ignore
        }
        return candidates.maxByOrNull { it.first }?.second
    }

    fun getBroadcastAddresses(): List<String> {
        val result = mutableSetOf("255.255.255.255")
        try {
            val interfaces = NetworkInterface.getNetworkInterfaces()?.toList().orEmpty()
            for (ni in interfaces) {
                if (!ni.isUp || ni.isLoopback) continue
                for (ifaceAddr in ni.interfaceAddresses) {
                    val bcast = ifaceAddr.broadcast
                    if (bcast is Inet4Address) {
                        bcast.hostAddress?.let { result.add(it) }
                    }
                }
            }
        } catch (_: Exception) {
            // ignore
        }
        return result.toList()
    }
}
