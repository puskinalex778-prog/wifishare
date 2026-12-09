package com.wifidrop.app.network

import android.content.Context
import android.os.Build
import com.wifidrop.app.model.ReceivedFile
import com.wifidrop.app.model.SharedFile
import com.wifidrop.app.model.TransferProgress
import com.wifidrop.app.util.FileStorageHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.Socket
import java.net.URLDecoder
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.util.UUID

class LocalHttpServer(
    private val context: Context,
    private val scope: CoroutineScope,
    private val getSharedFiles: () -> List<SharedFile>,
    private val onProgress: (TransferProgress?) -> Unit,
    private val onFileReceived: (ReceivedFile) -> Unit
) {
    private var serverSocket: ServerSocket? = null
    private var acceptJob: Job? = null

    var port: Int = 8080
        private set

    val isRunning: Boolean
        get() = serverSocket?.isClosed == false

    fun start(preferredPort: Int = 8080): Int {
        if (isRunning) return port

        var bound: ServerSocket? = null
        for (p in preferredPort..(preferredPort + 15)) {
            try {
                val ss = ServerSocket()
                ss.reuseAddress = true
                ss.bind(InetSocketAddress(p))
                bound = ss
                port = p
                break
            } catch (_: Exception) {
                // Пробуем следующий порт
            }
        }
        val socket = bound ?: throw IllegalStateException("Не удалось запустить локальный сервер")
        serverSocket = socket

        acceptJob = scope.launch(Dispatchers.IO) {
            while (isActive && !socket.isClosed) {
                try {
                    val client = socket.accept()
                    launch(Dispatchers.IO) {
                        handleClient(client)
                    }
                } catch (_: Exception) {
                    if (socket.isClosed) break
                }
            }
        }
        return port
    }

    fun stop() {
        acceptJob?.cancel()
        acceptJob = null
        runCatching { serverSocket?.close() }
        serverSocket = null
    }

    private fun handleClient(socket: Socket) {
        socket.use { client ->
            client.soTimeout = 60_000
            val input = BufferedInputStream(client.getInputStream(), 65536)
            val output = BufferedOutputStream(client.getOutputStream(), 65536)

            val requestLine = readLineAscii(input) ?: return
            val parts = requestLine.split(" ")
            if (parts.size < 2) return
            val method = parts[0].uppercase()
            val rawPath = parts[1]
            val path = rawPath.substringBefore('?')

            val headers = mutableMapOf<String, String>()
            while (true) {
                val line = readLineAscii(input) ?: break
                if (line.isEmpty()) break
                val colon = line.indexOf(':')
                if (colon > 0) {
                    val key = line.substring(0, colon).trim().lowercase()
                    val value = line.substring(colon + 1).trim()
                    headers[key] = value
                }
            }

            when {
                method == "OPTIONS" -> {
                    writeTextResponse(output, 204, "No Content", "text/plain", "")
                }
                method == "GET" && (path == "/" || path == "/index.html") -> {
                    val html = buildWebPageHtml()
                    writeTextResponse(output, 200, "OK", "text/html; charset=utf-8", html)
                }
                method == "GET" && path == "/api/info" -> {
                    val json = buildInfoJson()
                    writeTextResponse(output, 200, "OK", "application/json; charset=utf-8", json)
                }
                method == "GET" && path.startsWith("/download/") -> {
                    val id = path.removePrefix("/download/").trim()
                    handleDownload(id, output)
                }
                method == "POST" && path == "/api/upload" -> {
                    handleUpload(input, headers, output)
                }
                else -> {
                    writeTextResponse(output, 404, "Not Found", "text/plain; charset=utf-8", "Не найдено")
                }
            }
        }
    }

    private fun handleDownload(id: String, output: OutputStream) {
        val file = getSharedFiles().firstOrNull { it.id == id }
        if (file == null) {
            writeTextResponse(output, 404, "Not Found", "text/plain; charset=utf-8", "Файл не найден")
            return
        }

        val inputStream = context.contentResolver.openInputStream(file.uri)
        if (inputStream == null) {
            writeTextResponse(output, 500, "Internal Server Error", "text/plain; charset=utf-8", "Не удалось открыть файл")
            return
        }

        inputStream.use { stream ->
            val encodedName = URLEncoder.encode(file.name, "UTF-8").replace("+", "%20")
            val asciiFallback = file.name.replace(Regex("[^\\x20-\\x7E]"), "_").replace("\"", "_")
            val headerBuilder = StringBuilder()
            headerBuilder.append("HTTP/1.1 200 OK\r\n")
            headerBuilder.append("Content-Type: ${file.mimeType}\r\n")
            if (file.size >= 0) {
                headerBuilder.append("Content-Length: ${file.size}\r\n")
            }
            headerBuilder.append("Content-Disposition: attachment; filename=\"$asciiFallback\"; filename*=UTF-8''$encodedName\r\n")
            headerBuilder.append("Access-Control-Allow-Origin: *\r\n")
            headerBuilder.append("Connection: close\r\n\r\n")
            output.write(headerBuilder.toString().toByteArray(StandardCharsets.UTF_8))
            output.flush()

            val buffer = ByteArray(65536)
            var sent = 0L
            var lastNotify = 0L
            try {
                while (true) {
                    val read = stream.read(buffer)
                    if (read <= 0) break
                    output.write(buffer, 0, read)
                    sent += read
                    val now = System.currentTimeMillis()
                    if (now - lastNotify > 120) {
                        onProgress(TransferProgress(file.name, sent, file.size, isReceiving = false))
                        lastNotify = now
                    }
                }
                output.flush()
            } finally {
                onProgress(null)
            }
        }
    }

    private fun handleUpload(
        input: InputStream,
        headers: Map<String, String>,
        output: OutputStream
    ) {
        val contentLength = headers["content-length"]?.toLongOrNull() ?: -1L
        if (contentLength <= 0L) {
            writeTextResponse(output, 400, "Bad Request", "application/json; charset=utf-8", """{"ok":false,"error":"Empty body"}""")
            return
        }

        val rawNameHeader = headers["x-file-name"] ?: "received_${System.currentTimeMillis()}"
        val decodedName = runCatching {
            URLDecoder.decode(rawNameHeader, "UTF-8")
        }.getOrDefault(rawNameHeader)
        val mimeType = headers["content-type"]?.substringBefore(';')?.trim().orEmpty()
            .ifBlank { FileStorageHelper.guessMimeType(decodedName) }

        try {
            val savedTarget = FileStorageHelper.openDownloadOutputStream(context, decodedName, mimeType)
            var received = 0L
            var lastNotify = 0L

            savedTarget.outputStream.use { fileOut ->
                val buffer = ByteArray(65536)
                var remaining = contentLength
                while (remaining > 0L) {
                    val toRead = minOf(buffer.size.toLong(), remaining).toInt()
                    val read = input.read(buffer, 0, toRead)
                    if (read == -1) break
                    fileOut.write(buffer, 0, read)
                    remaining -= read
                    received += read
                    val now = System.currentTimeMillis()
                    if (now - lastNotify > 120) {
                        onProgress(TransferProgress(savedTarget.finalName, received, contentLength, isReceiving = true))
                        lastNotify = now
                    }
                }
                fileOut.flush()
            }
            FileStorageHelper.finalizeDownload(context, savedTarget.uri)
            onProgress(null)

            onFileReceived(
                ReceivedFile(
                    id = UUID.randomUUID().toString(),
                    name = savedTarget.finalName,
                    size = received,
                    mimeType = mimeType,
                    savedUri = savedTarget.uri
                )
            )

            val responseJson = JSONObject().apply {
                put("ok", true)
                put("name", savedTarget.finalName)
                put("size", received)
            }.toString()
            writeTextResponse(output, 200, "OK", "application/json; charset=utf-8", responseJson)
        } catch (e: Exception) {
            onProgress(null)
            val errJson = JSONObject().apply {
                put("ok", false)
                put("error", e.message ?: "Ошибка сохранения файла")
            }.toString()
            writeTextResponse(output, 500, "Internal Server Error", "application/json; charset=utf-8", errJson)
        }
    }

    private fun buildInfoJson(): String {
        val files = getSharedFiles()
        val arr = JSONArray()
        for (f in files) {
            arr.put(JSONObject().apply {
                put("id", f.id)
                put("name", f.name)
                put("size", f.size)
                put("sizeFormatted", FileStorageHelper.formatSize(f.size))
                put("mimeType", f.mimeType)
            })
        }
        return JSONObject().apply {
            put("device", "${Build.MANUFACTURER} ${Build.MODEL}".trim())
            put("files", arr)
        }.toString()
    }

    private fun buildWebPageHtml(): String {
        val deviceName = "${Build.MANUFACTURER} ${Build.MODEL}".trim()
        return """
<!DOCTYPE html>
<html lang="ru">
<head>
<meta charset="UTF-8">
<meta name="viewport" content="width=device-width, initial-scale=1.0">
<title>WiFiDrop — $deviceName</title>
<style>
  :root {
    --bg: #0f172a;
    --card: #1e293b;
    --accent: #3b82f6;
    --accent2: #10b981;
    --text: #f8fafc;
    --muted: #94a3b8;
    --border: #334155;
  }
  * { box-sizing: border-box; font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, sans-serif; }
  body { margin: 0; padding: 16px; background: var(--bg); color: var(--text); }
  .wrap { max-width: 640px; margin: 0 auto; }
  .header { text-align: center; margin-bottom: 20px; }
  .header h1 { margin: 0 0 6px; font-size: 24px; }
  .header p { margin: 0; color: var(--muted); font-size: 14px; }
  .card { background: var(--card); border: 1px solid var(--border); border-radius: 16px; padding: 16px; margin-bottom: 16px; }
  .card h2 { margin: 0 0 12px; font-size: 18px; display: flex; justify-content: space-between; align-items: center; }
  .file-item { display: flex; justify-content: space-between; align-items: center; gap: 12px; padding: 12px 0; border-bottom: 1px solid var(--border); }
  .file-item:last-child { border-bottom: none; }
  .file-info { min-width: 0; flex: 1; }
  .file-name { font-weight: 600; word-break: break-word; font-size: 15px; }
  .file-size { color: var(--muted); font-size: 12px; margin-top: 2px; }
  .btn { display: inline-block; background: var(--accent); color: #fff; border: none; border-radius: 10px; padding: 10px 16px; font-size: 14px; font-weight: 600; text-decoration: none; cursor: pointer; }
  .btn-green { background: var(--accent2); width: 100%; padding: 14px; font-size: 16px; margin-top: 10px; }
  .btn-all { background: #6366f1; padding: 8px 12px; font-size: 13px; }
  .empty { color: var(--muted); text-align: center; padding: 14px 0; font-size: 14px; }
  .drop-box { border: 2px dashed var(--border); border-radius: 12px; padding: 20px; text-align: center; cursor: pointer; }
  .drop-box input { display: none; }
  .progress-wrap { margin-top: 12px; display: none; }
  .progress-bar-bg { width: 100%; height: 10px; background: #0f172a; border-radius: 99px; overflow: hidden; margin-top: 6px; }
  .progress-bar { height: 100%; width: 0%; background: var(--accent2); transition: width 0.1s; }
  .status { margin-top: 10px; font-size: 13px; color: var(--muted); }
</style>
</head>
<body>
<div class="wrap">
  <div class="header">
    <h1>WiFiDrop</h1>
    <p>Подключено к: <b>$deviceName</b></p>
  </div>

  <div class="card">
    <h2>
      <span>Файлы для скачивания</span>
      <button id="downloadAllBtn" class="btn btn-all" style="display:none" onclick="downloadAll()">Скачать все</button>
    </h2>
    <div id="fileList" class="empty">Загрузка списка...</div>
  </div>

  <div class="card">
    <h2>Отправить файлы на этот телефон</h2>
    <label class="drop-box">
      <div style="font-size:15px;font-weight:600;margin-bottom:4px;">Нажмите, чтобы выбрать файлы</div>
      <div style="font-size:13px;color:var(--muted);">Фото, видео, документы, APK — сразу несколько</div>
      <input id="fileInput" type="file" multiple>
    </label>
    <div id="selectedHint" class="status"></div>
    <button id="uploadBtn" class="btn btn-green" style="display:none" onclick="uploadSelected()">Отправить выбранные</button>
    <div id="progressWrap" class="progress-wrap">
      <div id="progressText" style="font-size:13px;"></div>
      <div class="progress-bar-bg"><div id="progressBar" class="progress-bar"></div></div>
    </div>
    <div id="uploadStatus" class="status"></div>
  </div>
</div>

<script>
let currentFiles = [];
const fileInput = document.getElementById('fileInput');
const uploadBtn = document.getElementById('uploadBtn');
const selectedHint = document.getElementById('selectedHint');

async function loadFiles() {
  try {
    const res = await fetch('/api/info');
    const data = await res.json();
    currentFiles = data.files || [];
    const list = document.getElementById('fileList');
    const allBtn = document.getElementById('downloadAllBtn');
    if (currentFiles.length === 0) {
      list.className = 'empty';
      list.innerText = 'На телефоне пока не выбраны файлы для отправки. Вы можете отправить свои файлы ниже!';
      allBtn.style.display = 'none';
      return;
    }
    list.className = '';
    allBtn.style.display = currentFiles.length > 1 ? 'inline-block' : 'none';
    list.innerHTML = currentFiles.map(f =>
      '<div class="file-item">' +
        '<div class="file-info">' +
          '<div class="file-name">' + escapeHtml(f.name) + '</div>' +
          '<div class="file-size">' + escapeHtml(f.sizeFormatted) + '</div>' +
        '</div>' +
        '<a class="btn" href="/download/' + encodeURIComponent(f.id) + '" download>Скачать</a>' +
      '</div>'
    ).join('');
  } catch (e) {
    document.getElementById('fileList').innerText = 'Ошибка загрузки списка';
  }
}

function downloadAll() {
  currentFiles.forEach((f, idx) => {
    setTimeout(() => {
      const a = document.createElement('a');
      a.href = '/download/' + encodeURIComponent(f.id);
      a.download = f.name;
      document.body.appendChild(a);
      a.click();
      a.remove();
    }, idx * 450);
  });
}

fileInput.addEventListener('change', () => {
  const count = fileInput.files.length;
  if (count > 0) {
    selectedHint.innerText = 'Выбрано файлов: ' + count;
    uploadBtn.style.display = 'block';
  } else {
    selectedHint.innerText = '';
    uploadBtn.style.display = 'none';
  }
});

async function uploadSelected() {
  const files = Array.from(fileInput.files);
  if (!files.length) return;
  uploadBtn.disabled = true;
  const wrap = document.getElementById('progressWrap');
  const bar = document.getElementById('progressBar');
  const text = document.getElementById('progressText');
  const status = document.getElementById('uploadStatus');
  wrap.style.display = 'block';
  status.innerText = '';

  let okCount = 0;
  for (let i = 0; i < files.length; i++) {
    const file = files[i];
    text.innerText = 'Отправка (' + (i + 1) + '/' + files.length + '): ' + file.name;
    bar.style.width = '0%';
    try {
      await uploadSingle(file, (pct) => { bar.style.width = pct + '%'; });
      okCount++;
    } catch (e) {
      status.innerText = 'Ошибка при отправке ' + file.name;
    }
  }
  wrap.style.display = 'none';
  uploadBtn.disabled = false;
  fileInput.value = '';
  selectedHint.innerText = '';
  uploadBtn.style.display = 'none';
  status.innerText = 'Готово! Отправлено файлов: ' + okCount + ' из ' + files.length;
}

function uploadSingle(file, onPct) {
  return new Promise((resolve, reject) => {
    const xhr = new XMLHttpRequest();
    xhr.open('POST', '/api/upload', true);
    xhr.setRequestHeader('X-File-Name', encodeURIComponent(file.name));
    xhr.setRequestHeader('Content-Type', file.type || 'application/octet-stream');
    xhr.upload.onprogress = (e) => {
      if (e.lengthComputable) onPct(Math.round((e.loaded / e.total) * 100));
    };
    xhr.onload = () => (xhr.status >= 200 && xhr.status < 300) ? resolve() : reject(new Error(xhr.status));
    xhr.onerror = () => reject(new Error('network'));
    xhr.send(file);
  });
}

function escapeHtml(s) {
  return String(s).replace(/[&<>"']/g, c => ({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c]));
}

loadFiles();
setInterval(loadFiles, 4000);
</script>
</body>
</html>
        """.trimIndent()
    }

    private fun writeTextResponse(
        output: OutputStream,
        code: Int,
        status: String,
        contentType: String,
        body: String
    ) {
        val bytes = body.toByteArray(StandardCharsets.UTF_8)
        val header = buildString {
            append("HTTP/1.1 $code $status\r\n")
            append("Content-Type: $contentType\r\n")
            append("Content-Length: ${bytes.size}\r\n")
            append("Access-Control-Allow-Origin: *\r\n")
            append("Access-Control-Allow-Headers: X-File-Name, Content-Type\r\n")
            append("Access-Control-Allow-Methods: GET, POST, OPTIONS\r\n")
            append("Connection: close\r\n\r\n")
        }
        output.write(header.toByteArray(StandardCharsets.UTF_8))
        output.write(bytes)
        output.flush()
    }

    private fun readLineAscii(input: InputStream): String? {
        val out = ByteArrayOutputStream()
        var prev = -1
        while (true) {
            val b = input.read()
            if (b == -1) {
                return if (out.size() == 0) null else out.toString("UTF-8")
            }
            if (b == '\n'.code) {
                val bytes = out.toByteArray()
                val len = if (prev == '\r'.code && bytes.isNotEmpty()) bytes.size - 1 else bytes.size
                return String(bytes, 0, len, StandardCharsets.UTF_8)
            }
            out.write(b)
            prev = b
        }
    }
}
