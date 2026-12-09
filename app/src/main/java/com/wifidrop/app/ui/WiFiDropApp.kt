package com.wifidrop.app.ui

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.InsertDriveFile
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.WifiTethering
import androidx.compose.material.icons.filled.WifiTetheringOff
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.wifidrop.app.model.HotspotInfo
import com.wifidrop.app.model.NearbyDevice
import com.wifidrop.app.model.ReceivedFile
import com.wifidrop.app.model.SharedFile
import com.wifidrop.app.model.TransferProgress
import com.wifidrop.app.util.FileStorageHelper
import com.wifidrop.app.util.QrCodeGenerator

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WiFiDropScreen(
    serverUrl: String?,
    hotspotInfo: HotspotInfo?,
    hotspotError: String?,
    sharedFiles: List<SharedFile>,
    receivedFiles: List<ReceivedFile>,
    nearbyDevices: List<NearbyDevice>,
    transferProgress: TransferProgress?,
    snackbarHostState: SnackbarHostState,
    onPickFiles: () -> Unit,
    onRemoveSharedFile: (String) -> Unit,
    onClearSharedFiles: () -> Unit,
    onToggleHotspot: () -> Unit,
    onOpenHotspotSettings: () -> Unit,
    onRefreshNetwork: () -> Unit,
    onCopyUrl: (String) -> Unit,
    onSendToDevice: (NearbyDevice) -> Unit,
    onOpenReceivedFile: (ReceivedFile) -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Wifi,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "WiFiDrop",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = serverUrl ?: "Подключитесь к Wi-Fi или создайте сеть",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                },
                actions = {
                    IconButton(onClick = onRefreshNetwork) {
                        Icon(Icons.Default.Refresh, contentDescription = "Обновить сеть")
                    }
                }
            )
        },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = { Icon(Icons.Default.Send, contentDescription = null) },
                    label = { Text("Передача") }
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = {
                        BadgedBox(
                            badge = {
                                if (receivedFiles.isNotEmpty()) {
                                    Badge { Text("${receivedFiles.size}") }
                                }
                            }
                        ) {
                            Icon(Icons.Default.DownloadDone, contentDescription = null)
                        }
                    },
                    label = { Text("Полученные") }
                )
                NavigationBarItem(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    icon = { Icon(Icons.Default.HelpOutline, contentDescription = null) },
                    label = { Text("Инструкция") }
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (transferProgress != null) {
                TransferProgressBanner(transferProgress)
            }

            when (selectedTab) {
                0 -> TransferTab(
                    serverUrl = serverUrl,
                    hotspotInfo = hotspotInfo,
                    hotspotError = hotspotError,
                    sharedFiles = sharedFiles,
                    nearbyDevices = nearbyDevices,
                    onPickFiles = onPickFiles,
                    onRemoveSharedFile = onRemoveSharedFile,
                    onClearSharedFiles = onClearSharedFiles,
                    onToggleHotspot = onToggleHotspot,
                    onOpenHotspotSettings = onOpenHotspotSettings,
                    onRefreshNetwork = onRefreshNetwork,
                    onCopyUrl = onCopyUrl,
                    onSendToDevice = onSendToDevice
                )
                1 -> ReceivedTab(
                    receivedFiles = receivedFiles,
                    onOpenFile = onOpenReceivedFile,
                    onGoToTransfer = { selectedTab = 0 }
                )
                2 -> HelpTab()
            }
        }
    }
}

@Composable
private fun TransferProgressBanner(progress: TransferProgress) {
    Surface(
        color = MaterialTheme.colorScheme.primaryContainer,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            val label = if (progress.isReceiving) "Приём файла" else "Отправка файла"
            Text(
                text = "$label: ${progress.fileName}",
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(6.dp))
            LinearProgressIndicator(
                progress = { progress.fraction },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(99.dp))
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "${FileStorageHelper.formatSize(progress.bytesTransferred)} / ${FileStorageHelper.formatSize(progress.totalBytes)}",
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

@Composable
private fun TransferTab(
    serverUrl: String?,
    hotspotInfo: HotspotInfo?,
    hotspotError: String?,
    sharedFiles: List<SharedFile>,
    nearbyDevices: List<NearbyDevice>,
    onPickFiles: () -> Unit,
    onRemoveSharedFile: (String) -> Unit,
    onClearSharedFiles: () -> Unit,
    onToggleHotspot: () -> Unit,
    onOpenHotspotSettings: () -> Unit,
    onRefreshNetwork: () -> Unit,
    onCopyUrl: (String) -> Unit,
    onSendToDevice: (NearbyDevice) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Выбор файлов
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Файлы для отправки (${sharedFiles.size})",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        if (sharedFiles.isNotEmpty()) {
                            TextButton(onClick = onClearSharedFiles) {
                                Icon(Icons.Default.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Очистить")
                            }
                        }
                    }

                    Spacer(Modifier.height(8.dp))

                    Button(
                        onClick = onPickFiles,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(if (sharedFiles.isEmpty()) "Выбрать файлы" else "Добавить ещё файлы")
                    }

                    if (sharedFiles.isNotEmpty()) {
                        Spacer(Modifier.height(12.dp))
                        sharedFiles.forEachIndexed { idx, file ->
                            if (idx > 0) HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Default.InsertDriveFile,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = file.name,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = FileStorageHelper.formatSize(file.size),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(onClick = { onRemoveSharedFile(file.id) }) {
                                    Icon(Icons.Default.Close, contentDescription = "Убрать")
                                }
                            }
                        }
                    }
                }
            }
        }

        // 2. Без роутера: точка доступа Wi-Fi
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Шаг 1. Связь без роутера (Wi-Fi телефона)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Если рядом нет общего Wi-Fi, создайте временную Wi-Fi сеть прямо здесь. Если оба телефона уже в одном Wi-Fi — этот шаг можно пропустить.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(12.dp))

                    val isHotspotOn = hotspotInfo?.isActive == true
                    Button(
                        onClick = onToggleHotspot,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = if (isHotspotOn) {
                            ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                        } else {
                            ButtonDefaults.buttonColors()
                        }
                    ) {
                        Icon(
                            if (isHotspotOn) Icons.Default.WifiTetheringOff else Icons.Default.WifiTethering,
                            contentDescription = null
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(if (isHotspotOn) "Выключить Wi-Fi сеть" else "Создать Wi-Fi сеть")
                    }

                    if (hotspotError != null) {
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = hotspotError,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = onOpenHotspotSettings,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.Settings, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Открыть настройки точки доступа")
                        }
                    }

                    if (hotspotInfo != null && hotspotInfo.isActive) {
                        Spacer(Modifier.height(14.dp))
                        val wifiQr = remember(hotspotInfo.ssid, hotspotInfo.password) {
                            QrCodeGenerator.generateBitmap(
                                QrCodeGenerator.buildWifiQrPayload(hotspotInfo.ssid, hotspotInfo.password),
                                460
                            )
                        }
                        QrCodeCard(
                            bitmap = wifiQr,
                            title = "Наведите камеру второго телефона для подключения к Wi-Fi",
                            subtitle = "Сеть: ${hotspotInfo.ssid}\nПароль: ${hotspotInfo.password}"
                        )
                    }
                }
            }
        }

        // 3. QR-код ссылки для браузера
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Шаг 2. Скачивание и отправка через браузер",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Второй телефон сканирует этот QR-код (или открывает адрес в браузере) и сразу скачивает файлы или отправляет свои обратно — без установки приложения.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(12.dp))

                    if (serverUrl != null) {
                        val urlQr = remember(serverUrl) {
                            QrCodeGenerator.generateBitmap(serverUrl, 480)
                        }
                        QrCodeCard(
                            bitmap = urlQr,
                            title = "Отсканируйте, чтобы открыть страницу передачи",
                            subtitle = serverUrl,
                            isMonospace = true
                        )
                        Spacer(Modifier.height(10.dp))
                        FilledTonalButton(
                            onClick = { onCopyUrl(serverUrl) },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Скопировать адрес")
                        }
                    } else {
                        Text(
                            text = "Локальный IP не найден. Подключитесь к Wi-Fi или включите точку доступа и нажмите «Обновить».",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error
                        )
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = onRefreshNetwork,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Обновить сетевой адрес")
                        }
                    }
                }
            }
        }

        // 4. Устройства рядом (если WiFiDrop открыт на обоих телефонах)
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Устройства рядом с WiFiDrop (${nearbyDevices.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(Modifier.height(6.dp))

                    if (nearbyDevices.isEmpty()) {
                        Text(
                            text = "Если на втором телефоне тоже открыт WiFiDrop в этой сети, он появится здесь автоматически.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        nearbyDevices.forEach { device ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primaryContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Default.PhoneAndroid,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = device.name,
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.Medium
                                    )
                                    Text(
                                        text = "${device.ip}:${device.port}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Button(
                                    onClick = { onSendToDevice(device) },
                                    enabled = sharedFiles.isNotEmpty(),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text("Отправить")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QrCodeCard(
    bitmap: Bitmap?,
    title: String,
    subtitle: String,
    isMonospace: Boolean = false
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (bitmap != null) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.White)
                    .padding(12.dp)
            ) {
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = "QR-код",
                    modifier = Modifier.size(210.dp)
                )
            }
            Spacer(Modifier.height(10.dp))
        }
        Text(
            text = title,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            fontFamily = if (isMonospace) FontFamily.Monospace else FontFamily.Default,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun ReceivedTab(
    receivedFiles: List<ReceivedFile>,
    onOpenFile: (ReceivedFile) -> Unit,
    onGoToTransfer: () -> Unit
) {
    if (receivedFiles.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    Icons.Default.FolderOpen,
                    contentDescription = null,
                    modifier = Modifier.size(64.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    text = "Полученных файлов пока нет",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Все принятые файлы автоматически сохраняются в папку Загрузки / WiFiDrop.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(16.dp))
                FilledTonalButton(onClick = onGoToTransfer) {
                    Text("Показать QR-код для приёма")
                }
            }
        }
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text(
                text = "Сохранено в Загрузки / WiFiDrop",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        items(receivedFiles, key = { it.id }) { file ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.InsertDriveFile,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = file.name,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = FileStorageHelper.formatSize(file.size),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    FilledTonalButton(onClick = { onOpenFile(file) }) {
                        Text("Открыть")
                    }
                }
            }
        }
    }
}

@Composable
private fun HelpTab() {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            HelpCard(
                title = "Вариант 1: Без роутера (только 2 телефона)",
                body = "1. На первом телефоне выберите файлы.\n" +
                    "2. Нажмите «Создать Wi-Fi сеть» (или включите системную точку доступа).\n" +
                    "3. Вторым телефоном отсканируйте первый QR-код, чтобы подключиться к Wi-Fi.\n" +
                    "4. Отсканируйте второй QR-код — откроется браузер с кнопками скачивания и отправки файлов обратно."
            )
        }
        item {
            HelpCard(
                title = "Вариант 2: Оба телефона в одном Wi-Fi",
                body = "1. Просто выберите файлы на первом телефоне.\n" +
                    "2. Вторым телефоном отсканируйте QR-код ссылки (Шаг 2).\n" +
                    "3. Приложение на второй телефон устанавливать не нужно — всё работает прямо в браузере (подходит и для iPhone, и для компьютера!)."
            )
        }
        item {
            HelpCard(
                title = "Вариант 3: Приложение на обоих телефонах",
                body = "Если открыть WiFiDrop на обоих устройствах в одной сети, они автоматически увидят друг друга в блоке «Устройства рядом». Достаточно выбрать файлы и нажать «Отправить»."
            )
        }
        item {
            HelpCard(
                title = "Куда сохраняются принятые файлы?",
                body = "Все входящие файлы сохраняются в стандартную папку Загрузки / WiFiDrop и сразу доступны во вкладке «Полученные»."
            )
        }
    }
}

@Composable
private fun HelpCard(title: String, body: String) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
