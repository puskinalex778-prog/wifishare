package com.wifidrop.app

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.wifidrop.app.model.HotspotInfo
import com.wifidrop.app.model.NearbyDevice
import com.wifidrop.app.model.ReceivedFile
import com.wifidrop.app.model.SharedFile
import com.wifidrop.app.model.TransferProgress
import com.wifidrop.app.network.DeviceDiscovery
import com.wifidrop.app.network.DirectTransferClient
import com.wifidrop.app.network.HotspotController
import com.wifidrop.app.network.LocalHttpServer
import com.wifidrop.app.network.NetworkUtils
import com.wifidrop.app.ui.WiFiDropScreen
import com.wifidrop.app.ui.theme.WiFiDropTheme
import com.wifidrop.app.util.FileStorageHelper
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private val sharedFiles = mutableStateListOf<SharedFile>()
    private val receivedFiles = mutableStateListOf<ReceivedFile>()
    private val nearbyDevices = mutableStateListOf<NearbyDevice>()

    private val serverUrl = mutableStateOf<String?>(null)
    private val hotspotInfo = mutableStateOf<HotspotInfo?>(null)
    private val hotspotError = mutableStateOf<String?>(null)
    private val transferProgress = mutableStateOf<TransferProgress?>(null)

    private val snackbarHostState = SnackbarHostState()

    private lateinit var httpServer: LocalHttpServer
    private lateinit var hotspotController: HotspotController
    private lateinit var deviceDiscovery: DeviceDiscovery

    private val pickFilesLauncher = registerForActivityResult(
        ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        addUrisToShared(uris)
    }

    private val hotspotPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        startHotspotInternal()
    }

    private val storagePermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        hotspotController = HotspotController(this)
        httpServer = LocalHttpServer(
            context = applicationContext,
            scope = lifecycleScope,
            getSharedFiles = { sharedFiles.toList() },
            onProgress = { progress ->
                runOnUiThread { transferProgress.value = progress }
            },
            onFileReceived = { received ->
                runOnUiThread {
                    receivedFiles.add(0, received)
                    showToast("Получен файл: ${received.name}")
                }
            }
        )

        deviceDiscovery = DeviceDiscovery(
            scope = lifecycleScope,
            getServerPort = { httpServer.port },
            onDevicesChanged = { devices ->
                runOnUiThread {
                    nearbyDevices.clear()
                    nearbyDevices.addAll(devices)
                }
            }
        )

        startServerAndDiscovery()
        handleIncomingShareIntent(intent)

        // Для Android 8-9 запросим разрешение на запись в Downloads заранее
        if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.P) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.WRITE_EXTERNAL_STORAGE)
                != PackageManager.PERMISSION_GRANTED
            ) {
                storagePermissionLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
            }
        }

        setContent {
            WiFiDropTheme {
                WiFiDropScreen(
                    serverUrl = serverUrl.value,
                    hotspotInfo = hotspotInfo.value,
                    hotspotError = hotspotError.value,
                    sharedFiles = sharedFiles,
                    receivedFiles = receivedFiles,
                    nearbyDevices = nearbyDevices,
                    transferProgress = transferProgress.value,
                    snackbarHostState = snackbarHostState,
                    onPickFiles = { pickFilesLauncher.launch(arrayOf("*/*")) },
                    onRemoveSharedFile = { id -> sharedFiles.removeAll { it.id == id } },
                    onClearSharedFiles = { sharedFiles.clear() },
                    onToggleHotspot = { toggleHotspot() },
                    onOpenHotspotSettings = { hotspotController.openSystemHotspotSettings() },
                    onRefreshNetwork = { refreshServerUrl() },
                    onCopyUrl = { url -> copyToClipboard(url) },
                    onSendToDevice = { device -> sendToDevice(device) },
                    onOpenReceivedFile = { file -> FileStorageHelper.openFile(this, file.savedUri, file.mimeType) }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIncomingShareIntent(intent)
    }

    override fun onResume() {
        super.onResume()
        refreshServerUrl()
    }

    override fun onDestroy() {
        super.onDestroy()
        deviceDiscovery.stop()
        httpServer.stop()
        hotspotController.stopHotspot()
    }

    private fun startServerAndDiscovery() {
        runCatching {
            httpServer.start(8080)
            deviceDiscovery.start()
            refreshServerUrl()
        }.onFailure {
            showToast("Ошибка запуска локального сервера: ${it.message}")
        }
    }

    private fun refreshServerUrl() {
        val preferHotspot = hotspotInfo.value?.isActive == true
        val ip = NetworkUtils.getBestLocalIpAddress(preferHotspot = preferHotspot)
        serverUrl.value = ip?.let { "http://$it:${httpServer.port}" }
    }

    private fun toggleHotspot() {
        if (hotspotInfo.value?.isActive == true) {
            hotspotController.stopHotspot()
            hotspotInfo.value = null
            hotspotError.value = null
            lifecycleScope.launch {
                delay(600)
                refreshServerUrl()
            }
            return
        }

        val needed = mutableListOf<String>()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.NEARBY_WIFI_DEVICES)
                != PackageManager.PERMISSION_GRANTED
            ) {
                needed.add(Manifest.permission.NEARBY_WIFI_DEVICES)
            }
        }
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
            != PackageManager.PERMISSION_GRANTED
        ) {
            needed.add(Manifest.permission.ACCESS_FINE_LOCATION)
        }

        if (needed.isNotEmpty()) {
            hotspotPermissionLauncher.launch(needed.toTypedArray())
        } else {
            startHotspotInternal()
        }
    }

    private fun startHotspotInternal() {
        hotspotError.value = null
        hotspotController.startHotspot(
            onStarted = { info ->
                hotspotInfo.value = info
                hotspotError.value = null
                lifecycleScope.launch {
                    // Даём интерфейсу точки доступа 1-2 секунды на получение IP
                    repeat(4) {
                        delay(500)
                        refreshServerUrl()
                    }
                }
            },
            onError = { err ->
                hotspotInfo.value = null
                hotspotError.value = err
            }
        )
    }

    private fun addUrisToShared(uris: List<Uri>) {
        var added = 0
        for (uri in uris) {
            runCatching {
                contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val resolved = FileStorageHelper.resolveSharedFile(this, uri)
            if (resolved != null) {
                sharedFiles.add(resolved)
                added++
            }
        }
        if (added > 0) {
            showToast("Добавлено файлов: $added")
        }
    }

    private fun handleIncomingShareIntent(intent: Intent?) {
        if (intent == null) return
        when (intent.action) {
            Intent.ACTION_SEND -> {
                @Suppress("DEPRECATION")
                val uri = intent.getParcelableExtra<Uri>(Intent.EXTRA_STREAM)
                if (uri != null) addUrisToShared(listOf(uri))
            }
            Intent.ACTION_SEND_MULTIPLE -> {
                @Suppress("DEPRECATION")
                val uris = intent.getParcelableArrayListExtra<Uri>(Intent.EXTRA_STREAM)
                if (!uris.isNullOrEmpty()) addUrisToShared(uris)
            }
        }
    }

    private fun sendToDevice(device: NearbyDevice) {
        val files = sharedFiles.toList()
        if (files.isEmpty()) {
            showToast("Сначала выберите файлы")
            return
        }
        lifecycleScope.launch {
            showToast("Отправка на ${device.name}...")
            val result = DirectTransferClient.sendFilesToDevice(
                context = applicationContext,
                targetIp = device.ip,
                targetPort = device.port,
                files = files,
                onProgress = { progress ->
                    runOnUiThread { transferProgress.value = progress }
                }
            )
            result.onSuccess { count ->
                showToast("Отправлено файлов: $count на ${device.name}")
            }.onFailure { err ->
                showToast("Ошибка отправки: ${err.message}")
            }
        }
    }

    private fun copyToClipboard(text: String) {
        val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText("WiFiDrop URL", text))
        showToast("Адрес скопирован: $text")
    }

    private fun showToast(message: String) {
        lifecycleScope.launch {
            snackbarHostState.showSnackbar(message)
        }
    }
}
