package com.wifidrop.app.model

import android.net.Uri

data class SharedFile(
    val id: String,
    val uri: Uri,
    val name: String,
    val size: Long,
    val mimeType: String
)

data class ReceivedFile(
    val id: String,
    val name: String,
    val size: Long,
    val mimeType: String,
    val savedUri: Uri,
    val timestamp: Long = System.currentTimeMillis()
)

data class TransferProgress(
    val fileName: String,
    val bytesTransferred: Long,
    val totalBytes: Long,
    val isReceiving: Boolean
) {
    val fraction: Float
        get() = if (totalBytes > 0L) (bytesTransferred.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f) else 0f
}

data class NearbyDevice(
    val id: String,
    val name: String,
    val ip: String,
    val port: Int,
    val lastSeenMs: Long
)

data class HotspotInfo(
    val ssid: String,
    val password: String,
    val isActive: Boolean
)
