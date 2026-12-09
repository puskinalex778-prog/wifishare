package com.wifidrop.app.network

import android.content.Context
import com.wifidrop.app.model.SharedFile
import com.wifidrop.app.model.TransferProgress
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

object DirectTransferClient {

    suspend fun sendFilesToDevice(
        context: Context,
        targetIp: String,
        targetPort: Int,
        files: List<SharedFile>,
        onProgress: (TransferProgress?) -> Unit
    ): Result<Int> = withContext(Dispatchers.IO) {
        var sentCount = 0
        try {
            for (file in files) {
                val inputStream = context.contentResolver.openInputStream(file.uri)
                    ?: continue
                val url = URL("http://$targetIp:$targetPort/api/upload")
                val conn = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    doOutput = true
                    connectTimeout = 10_000
                    readTimeout = 60_000
                    setRequestProperty("X-File-Name", URLEncoder.encode(file.name, "UTF-8").replace("+", "%20"))
                    setRequestProperty("Content-Type", file.mimeType)
                    if (file.size > 0L) {
                        setFixedLengthStreamingMode(file.size)
                    } else {
                        setChunkedStreamingMode(65536)
                    }
                }

                inputStream.use { stream ->
                    conn.outputStream.use { out ->
                        val buffer = ByteArray(65536)
                        var sent = 0L
                        var lastNotify = 0L
                        while (true) {
                            val read = stream.read(buffer)
                            if (read <= 0) break
                            out.write(buffer, 0, read)
                            sent += read
                            val now = System.currentTimeMillis()
                            if (now - lastNotify > 120) {
                                onProgress(TransferProgress(file.name, sent, file.size, isReceiving = false))
                                lastNotify = now
                            }
                        }
                        out.flush()
                    }
                }

                val code = conn.responseCode
                conn.disconnect()
                if (code in 200..299) {
                    sentCount++
                } else {
                    throw IllegalStateException("Устройство вернуло код $code для ${file.name}")
                }
            }
            onProgress(null)
            Result.success(sentCount)
        } catch (e: Exception) {
            onProgress(null)
            Result.failure(e)
        }
    }
}
