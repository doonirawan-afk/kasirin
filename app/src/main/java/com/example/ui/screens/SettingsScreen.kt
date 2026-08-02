package com.example.ui.screens

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import com.example.data.BackupFileInfo
import com.example.ui.BluetoothPrinterManager
import com.example.ui.SalesViewModel
import com.example.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: SalesViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scrollState = rememberScrollState()

    // Load store values
    var nameInput by remember { mutableStateOf(viewModel.storeName) }
    var addressInput by remember { mutableStateOf(viewModel.storeAddress) }
    var phoneInput by remember { mutableStateOf(viewModel.storePhone) }

    // Load credentials values
    var usernameInput by remember { mutableStateOf(viewModel.customUsername) }
    var passwordInput by remember { mutableStateOf(viewModel.customPassword) }
    var passwordVisible by remember { mutableStateOf(false) }

    // List item expanded states
    var expandedStore by remember { mutableStateOf(true) }
    var expandedAccount by remember { mutableStateOf(false) }
    var expandedPrinter by remember { mutableStateOf(false) }
    var expandedBackup by remember { mutableStateOf(false) }

    // Collect Bluetooth manager states
    val discoveredDevices by viewModel.bluetoothDiscoveredDevices.collectAsState()
    val isScanning by viewModel.bluetoothIsScanning.collectAsState()
    val connectionState by viewModel.bluetoothConnectionState.collectAsState()

    // Collect backup list
    val savedBackups by viewModel.savedBackups.collectAsState()

    // SAF Launchers for Backup Export & Import
    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            viewModel.exportBackupToUri(uri)
        }
    }

    val importBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.pendingRestoreUri = uri
            viewModel.pendingRestoreFile = null
            viewModel.showRestoreConfirmDialog = true
        }
    }

    // Permission launcher for Bluetooth
    val permissionLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        val granted = results.values.all { it }
        if (granted) {
            viewModel.startBluetoothScan()
        }
    }

    // Auto-start scanning if permissions are already granted and refresh backups
    LaunchedEffect(Unit) {
        viewModel.refreshSavedBackups()
        if (viewModel.bluetoothPrinterManager.hasPermissions()) {
            viewModel.startBluetoothScan()
        }
    }

    // Stop scanning on dispose
    DisposableEffect(Unit) {
        onDispose {
            viewModel.stopBluetoothScan()
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Top Title Header
        Text(
            text = "DAFTAR PENGATURAN",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold,
            color = CosmicOrange,
            letterSpacing = 1.sp,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
        )

        // LIST ITEM 1: IDENTITAS TOKO
        SettingsListItemCard(
            title = "Identitas Toko",
            subtitle = if (viewModel.storeName.isNotBlank()) "${viewModel.storeName} • ${viewModel.storePhone}" else "Atur nama toko, alamat, dan telepon",
            icon = Icons.Default.Store,
            iconTint = CosmicOrange,
            isExpanded = expandedStore,
            onToggleExpand = { expandedStore = !expandedStore }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Store Name Field
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Nama Toko",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.8f),
                        fontWeight = FontWeight.Bold
                    )
                    OutlinedTextField(
                        value = nameInput,
                        onValueChange = { nameInput = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_screen_store_name_input"),
                        shape = RoundedCornerShape(12.dp),
                        placeholder = { Text("Masukkan nama tokomu...", color = Color.White.copy(alpha = 0.3f)) },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = CosmicOrange,
                            unfocusedBorderColor = Color.White.copy(alpha = 0.15f),
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedContainerColor = Color.White.copy(alpha = 0.02f),
                            unfocusedContainerColor = Color.Transparent
                        ),
                        leadingIcon = {
                            Icon(Icons.Default.Store, contentDescription = null, tint = CosmicOrange.copy(alpha = 0.8f))
                        },
                        singleLine = true
                    )
                }

                // Store Address Field
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Alamat Toko",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.8f),
                        fontWeight = FontWeight.Bold
                    )
                    OutlinedTextField(
                        value = addressInput,
                        onValueChange = { addressInput = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_screen_store_address_input"),
                        shape = RoundedCornerShape(12.dp),
                        placeholder = { Text("Masukkan alamat tokomu...", color = Color.White.copy(alpha = 0.3f)) },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = CosmicOrange,
                            unfocusedBorderColor = Color.White.copy(alpha = 0.15f),
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedContainerColor = Color.White.copy(alpha = 0.02f),
                            unfocusedContainerColor = Color.Transparent
                        ),
                        leadingIcon = {
                            Icon(Icons.Default.LocationOn, contentDescription = null, tint = CosmicOrange.copy(alpha = 0.8f))
                        }
                    )
                }

                // Store Phone Field
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Nomor Telepon Toko",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.8f),
                        fontWeight = FontWeight.Bold
                    )
                    OutlinedTextField(
                        value = phoneInput,
                        onValueChange = { phoneInput = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_screen_store_phone_input"),
                        shape = RoundedCornerShape(12.dp),
                        placeholder = { Text("Masukkan nomor telepon...", color = Color.White.copy(alpha = 0.3f)) },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = CosmicOrange,
                            unfocusedBorderColor = Color.White.copy(alpha = 0.15f),
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedContainerColor = Color.White.copy(alpha = 0.02f),
                            unfocusedContainerColor = Color.Transparent
                        ),
                        leadingIcon = {
                            Icon(Icons.Default.Phone, contentDescription = null, tint = CosmicOrange.copy(alpha = 0.8f))
                        },
                        singleLine = true
                    )
                }

                // Save Identity Button
                Button(
                    onClick = {
                        viewModel.updateStoreSettings(
                            name = nameInput.trim(),
                            address = addressInput.trim(),
                            phone = phoneInput.trim()
                        )
                        Toast.makeText(context, "Informasi Toko berhasil disimpan!", Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("settings_screen_save_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CosmicOrange,
                        contentColor = Color(0xFF0C0D19)
                    )
                ) {
                    Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Simpan Informasi Toko", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                }
            }
        }

        // LIST ITEM 2: AKUN KASIR
        SettingsListItemCard(
            title = "Pengaturan Akun Kasir",
            subtitle = "Username: ${viewModel.customUsername.ifEmpty { "admin" }}",
            icon = Icons.Default.Security,
            iconTint = CosmicCyan,
            isExpanded = expandedAccount,
            onToggleExpand = { expandedAccount = !expandedAccount }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Username Field
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Username Baru",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.8f),
                        fontWeight = FontWeight.Bold
                    )
                    OutlinedTextField(
                        value = usernameInput,
                        onValueChange = { usernameInput = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_screen_username_input"),
                        shape = RoundedCornerShape(12.dp),
                        placeholder = { Text("Masukkan username baru...", color = Color.White.copy(alpha = 0.3f)) },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = CosmicOrange,
                            unfocusedBorderColor = Color.White.copy(alpha = 0.15f),
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedContainerColor = Color.White.copy(alpha = 0.02f),
                            unfocusedContainerColor = Color.Transparent
                        ),
                        leadingIcon = {
                            Icon(Icons.Default.Person, contentDescription = null, tint = CosmicOrange.copy(alpha = 0.8f))
                        },
                        singleLine = true
                    )
                }

                // Password Field
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Kata Sandi Baru",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.8f),
                        fontWeight = FontWeight.Bold
                    )
                    OutlinedTextField(
                        value = passwordInput,
                        onValueChange = { passwordInput = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_screen_password_input"),
                        shape = RoundedCornerShape(12.dp),
                        placeholder = { Text("Masukkan kata sandi baru...", color = Color.White.copy(alpha = 0.3f)) },
                        visualTransformation = if (passwordVisible) androidx.compose.ui.text.input.VisualTransformation.None else androidx.compose.ui.text.input.PasswordVisualTransformation(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = CosmicOrange,
                            unfocusedBorderColor = Color.White.copy(alpha = 0.15f),
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedContainerColor = Color.White.copy(alpha = 0.02f),
                            unfocusedContainerColor = Color.Transparent
                        ),
                        leadingIcon = {
                            Icon(Icons.Default.Lock, contentDescription = null, tint = CosmicOrange.copy(alpha = 0.8f))
                        },
                        trailingIcon = {
                            val icon = if (passwordVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff
                            val desc = if (passwordVisible) "Sembunyikan sandi" else "Tampilkan sandi"
                            IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                Icon(imageVector = icon, contentDescription = desc, tint = Color.White.copy(alpha = 0.6f))
                            }
                        },
                        singleLine = true
                    )
                }

                // Save Credentials Button
                Button(
                    onClick = {
                        if (usernameInput.trim().isEmpty() || passwordInput.isEmpty()) {
                            Toast.makeText(context, "Username dan password tidak boleh kosong!", Toast.LENGTH_SHORT).show()
                        } else {
                            viewModel.updateLoginCredentials(
                                usernameInput = usernameInput.trim(),
                                passwordInput = passwordInput
                            )
                            Toast.makeText(context, "Akun Kasir berhasil diperbarui!", Toast.LENGTH_SHORT).show()
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("settings_screen_save_credentials_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CosmicCyan,
                        contentColor = Color(0xFF0C0D19)
                    )
                ) {
                    Icon(Icons.Default.Security, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Simpan Akun Kasir", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                }
            }
        }

        // LIST ITEM 3: PRINTER BLUETOOTH
        val printerSubtitle = when (val state = connectionState) {
            is BluetoothPrinterManager.ConnectionState.Connected -> "Terhubung: ${state.deviceName}"
            is BluetoothPrinterManager.ConnectionState.Connecting -> "Menghubungkan..."
            is BluetoothPrinterManager.ConnectionState.Error -> "Koneksi Gagal"
            else -> "Belum Terhubung"
        }

        SettingsListItemCard(
            title = "Printer Thermal Bluetooth",
            subtitle = printerSubtitle,
            icon = Icons.Default.Print,
            iconTint = CosmicMagenta,
            isExpanded = expandedPrinter,
            onToggleExpand = { expandedPrinter = !expandedPrinter }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Connection Status Card
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = when (connectionState) {
                            is BluetoothPrinterManager.ConnectionState.Connected -> CosmicGreen.copy(alpha = 0.12f)
                            is BluetoothPrinterManager.ConnectionState.Connecting -> CosmicOrange.copy(alpha = 0.12f)
                            is BluetoothPrinterManager.ConnectionState.Error -> CosmicMagenta.copy(alpha = 0.12f)
                            else -> CosmicSurfaceVariant.copy(alpha = 0.5f)
                        }
                    ),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(
                        width = 1.dp,
                        color = when (connectionState) {
                            is BluetoothPrinterManager.ConnectionState.Connected -> CosmicGreen.copy(alpha = 0.35f)
                            is BluetoothPrinterManager.ConnectionState.Connecting -> CosmicOrange.copy(alpha = 0.35f)
                            is BluetoothPrinterManager.ConnectionState.Error -> CosmicMagenta.copy(alpha = 0.35f)
                            else -> Color.White.copy(alpha = 0.08f)
                        }
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            val statusText = when (val state = connectionState) {
                                is BluetoothPrinterManager.ConnectionState.Connected -> "Terhubung: ${state.deviceName}"
                                is BluetoothPrinterManager.ConnectionState.Connecting -> "Menghubungkan ke Printer..."
                                is BluetoothPrinterManager.ConnectionState.Error -> "Koneksi Printer Gagal!"
                                else -> "Printer Belum Terhubung"
                            }

                            Text(
                                text = statusText,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White
                            )

                            Spacer(modifier = Modifier.height(4.dp))

                            if (connectionState is BluetoothPrinterManager.ConnectionState.Connected) {
                                Text(
                                    text = (connectionState as BluetoothPrinterManager.ConnectionState.Connected).deviceAddress,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.6f)
                                )
                            } else if (connectionState is BluetoothPrinterManager.ConnectionState.Error) {
                                Text(
                                    text = (connectionState as BluetoothPrinterManager.ConnectionState.Error).message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = CosmicMagenta
                                )
                            } else {
                                Text(
                                    text = "Silakan pilih printer POS Bluetooth dari daftar.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.6f)
                                )
                            }
                        }

                        if (connectionState is BluetoothPrinterManager.ConnectionState.Connected) {
                            IconButton(
                                onClick = { viewModel.disconnectBluetoothDevice() },
                                modifier = Modifier
                                    .background(CosmicMagenta.copy(alpha = 0.15f), CircleShape)
                                    .size(36.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.BluetoothDisabled,
                                    contentDescription = "Putuskan Koneksi",
                                    tint = CosmicMagenta,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        } else if (viewModel.bluetoothPrinterManager.hasPermissions()) {
                            IconButton(
                                onClick = {
                                    if (isScanning) viewModel.stopBluetoothScan() else viewModel.startBluetoothScan()
                                }
                            ) {
                                if (isScanning) {
                                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = CosmicOrange)
                                } else {
                                    Icon(Icons.Default.Refresh, contentDescription = "Pindai", tint = CosmicOrange, modifier = Modifier.size(20.dp))
                                }
                            }
                        }
                    }
                }

                // Bluetooth Devices List / Permission
                if (!viewModel.bluetoothPrinterManager.hasPermissions()) {
                    OutlinedCard(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = CosmicMagenta.copy(alpha = 0.08f)),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, CosmicMagenta.copy(alpha = 0.25f))
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.Bluetooth, contentDescription = null, tint = CosmicMagenta, modifier = Modifier.size(28.dp))
                            Text("Izin Bluetooth Diperlukan", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = Color.White)
                            Button(
                                onClick = { permissionLauncher.launch(viewModel.bluetoothPrinterManager.getRequiredPermissions()) },
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = CosmicMagenta)
                            ) {
                                Text("Berikan Izin Bluetooth", color = Color.White, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                } else {
                    if (discoveredDevices.isEmpty()) {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(80.dp)
                                .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(16.dp)),
                            shape = RoundedCornerShape(16.dp),
                            color = CosmicSurfaceVariant.copy(alpha = 0.3f)
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = if (isScanning) "Mencari printer thermal Bluetooth terdekat..." else "Tidak ada perangkat Bluetooth POS ditemukan.\nKetuk ikon refresh di atas untuk memindai ulang.",
                                    style = MaterialTheme.typography.bodySmall,
                                    textAlign = TextAlign.Center,
                                    color = Color.White.copy(alpha = 0.5f)
                                )
                            }
                        }
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(16.dp))
                                .clip(RoundedCornerShape(16.dp))
                                .background(CosmicSurfaceVariant.copy(alpha = 0.3f))
                        ) {
                            discoveredDevices.forEach { wrapper ->
                                val isCurrentConnected = when (val state = connectionState) {
                                    is BluetoothPrinterManager.ConnectionState.Connected -> state.deviceAddress == wrapper.address
                                    else -> false
                                }

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            if (!isCurrentConnected) {
                                                viewModel.connectToBluetoothDevice(wrapper.device)
                                            }
                                        }
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(
                                            imageVector = if (isCurrentConnected) Icons.Default.BluetoothConnected else Icons.Default.Print,
                                            contentDescription = null,
                                            tint = if (isCurrentConnected) CosmicOrange else Color.White.copy(alpha = 0.4f)
                                        )
                                        Column {
                                            Text(
                                                text = wrapper.name,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = if (isCurrentConnected) FontWeight.ExtraBold else FontWeight.Bold,
                                                color = Color.White
                                            )
                                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                Text(
                                                    text = wrapper.address,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = Color.White.copy(alpha = 0.5f)
                                                )
                                                if (wrapper.isPaired) {
                                                    Text("(Berpasangan)", style = MaterialTheme.typography.bodySmall, color = CosmicOrange)
                                                }
                                            }
                                        }
                                    }

                                    if (isCurrentConnected) {
                                        Icon(Icons.Default.CheckCircle, contentDescription = "Terhubung", tint = CosmicOrange, modifier = Modifier.size(20.dp))
                                    }
                                }
                                HorizontalDivider(color = Color.White.copy(alpha = 0.05f))
                            }
                        }
                    }
                }
            }
        }

        // LIST ITEM 4: CADANGAN & PEMULIHAN
        SettingsListItemCard(
            title = "Cadangan & Pemulihan Database",
            subtitle = "${savedBackups.size} Berkas Cadangan Tersimpan",
            icon = Icons.Default.Backup,
            iconTint = CosmicGreen,
            isExpanded = expandedBackup,
            onToggleExpand = { expandedBackup = !expandedBackup }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = "Simpan seluruh data produk, stok, & transaksi ke file lokal agar data aman saat instal ulang aplikasi.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.7f)
                )

                // Action Buttons
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    // Button 1: Buat Cadangan Baru
                    Button(
                        onClick = { viewModel.createBackup() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("btn_create_backup"),
                        enabled = !viewModel.isBackupLoading,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = CosmicGreen)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                            Text(
                                if (viewModel.isBackupLoading) "Memproses Cadangan..." else "Buat Cadangan Baru",
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Button 2: Ekspor ke File HP
                        OutlinedButton(
                            onClick = {
                                val timeStamp = java.text.SimpleDateFormat("yyyyMMdd_HHmmss", java.util.Locale.getDefault()).format(java.util.Date())
                                exportBackupLauncher.launch("kasir_backup_$timeStamp.json")
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f))
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.FileDownload, contentDescription = null, modifier = Modifier.size(16.dp), tint = CosmicOrange)
                                Text("Ekspor File", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                        }

                        // Button 3: Impor dari File HP
                        OutlinedButton(
                            onClick = {
                                importBackupLauncher.launch(arrayOf("*/*", "application/json"))
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f))
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.FileUpload, contentDescription = null, modifier = Modifier.size(16.dp), tint = CosmicCyan)
                                Text("Impor File", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                        }
                    }
                }

                // Backup Status Banner Message
                viewModel.backupStatusMessage?.let { statusMsg ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = CosmicOrange.copy(alpha = 0.15f),
                        border = BorderStroke(1.dp, CosmicOrange.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Info, contentDescription = null, tint = CosmicOrange, modifier = Modifier.size(18.dp))
                                Text(
                                    text = statusMsg,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                            IconButton(
                                onClick = { viewModel.backupStatusMessage = null },
                                modifier = Modifier.size(20.dp)
                            ) {
                                Icon(Icons.Default.Close, contentDescription = "Tutup", tint = Color.White.copy(alpha = 0.7f), modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }

                // Saved Backups Sub-list
                if (savedBackups.isNotEmpty()) {
                    HorizontalDivider(color = Color.White.copy(alpha = 0.08f))

                    Text(
                        text = "DAFTAR CADANGAN TERSIMPAN",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White.copy(alpha = 0.6f)
                    )

                    savedBackups.forEach { item ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = Color.White.copy(alpha = 0.04f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f))
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .background(CosmicOrange.copy(alpha = 0.15f), CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.FolderZip,
                                            contentDescription = null,
                                            tint = CosmicOrange,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }

                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = item.fileName,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White
                                        )
                                        Text(
                                            text = "${item.formattedDate} • ${item.formattedSize}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Color.White.copy(alpha = 0.5f)
                                        )
                                    }

                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = CosmicCyan.copy(alpha = 0.15f)
                                    ) {
                                        Text(
                                            text = "${item.productCount} Prod • ${item.transactionCount} Trans",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = CosmicCyan,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    // Share button
                                    TextButton(
                                        onClick = { viewModel.shareBackupFile(item.file) },
                                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Icon(Icons.Default.Share, contentDescription = "Bagikan", tint = CosmicCyan, modifier = Modifier.size(14.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Bagikan", color = CosmicCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }

                                    // Restore button
                                    TextButton(
                                        onClick = {
                                            viewModel.pendingRestoreFile = item
                                            viewModel.pendingRestoreUri = null
                                            viewModel.showRestoreConfirmDialog = true
                                        },
                                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Icon(Icons.Default.Restore, contentDescription = "Pulihkan", tint = CosmicOrange, modifier = Modifier.size(14.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Pulihkan", color = CosmicOrange, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }

                                    // Delete button
                                    IconButton(
                                        onClick = { viewModel.deleteBackupFile(item.file) },
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(Icons.Default.Delete, contentDescription = "Hapus", tint = Color.White.copy(alpha = 0.4f), modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Restore Confirmation Dialog
        if (viewModel.showRestoreConfirmDialog) {
            var replaceOption by remember { mutableStateOf(false) }

            AlertDialog(
                onDismissRequest = { viewModel.showRestoreConfirmDialog = false },
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.Restore, contentDescription = null, tint = CosmicOrange)
                        Text("Konfirmasi Pulihkan Data", fontWeight = FontWeight.ExtraBold)
                    }
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = "Pilih metode pemulihan database dari file cadangan:",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.8f)
                        )

                        Card(
                            onClick = { replaceOption = false },
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (!replaceOption) CosmicOrange.copy(alpha = 0.2f) else Color.White.copy(alpha = 0.05f)
                            ),
                            border = BorderStroke(1.dp, if (!replaceOption) CosmicOrange else Color.White.copy(alpha = 0.1f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                RadioButton(
                                    selected = !replaceOption,
                                    onClick = { replaceOption = false },
                                    colors = RadioButtonDefaults.colors(selectedColor = CosmicOrange)
                                )
                                Column {
                                    Text("Gabungkan Data (Merge)", fontWeight = FontWeight.Bold, color = Color.White)
                                    Text("Menambahkan produk & transaksi baru tanpa menghapus data saat ini.", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.6f))
                                }
                            }
                        }

                        Card(
                            onClick = { replaceOption = true },
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (replaceOption) Color(0xFFFF5252).copy(alpha = 0.2f) else Color.White.copy(alpha = 0.05f)
                            ),
                            border = BorderStroke(1.dp, if (replaceOption) Color(0xFFFF5252) else Color.White.copy(alpha = 0.1f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                RadioButton(
                                    selected = replaceOption,
                                    onClick = { replaceOption = true },
                                    colors = RadioButtonDefaults.colors(selectedColor = Color(0xFFFF5252))
                                )
                                Column {
                                    Text("Gantikan Seluruh Data (Overwrite)", fontWeight = FontWeight.Bold, color = Color(0xFFFF5252))
                                    Text("Menghapus seluruh database lama dan ganti penuh dengan file cadangan.", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.6f))
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            viewModel.showRestoreConfirmDialog = false
                            val file = viewModel.pendingRestoreFile
                            val uri = viewModel.pendingRestoreUri
                            if (file != null) {
                                viewModel.restoreFromBackupFile(file.file, replaceOption)
                            } else if (uri != null) {
                                viewModel.restoreFromUri(uri, replaceOption)
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = CosmicOrange)
                    ) {
                        Text("Pulihkan Sekarang", fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { viewModel.showRestoreConfirmDialog = false }) {
                        Text("Batal", color = Color.White.copy(alpha = 0.7f))
                    }
                }
            )
        }

        Spacer(modifier = Modifier.height(20.dp))
    }
}

@Composable
fun SettingsListItemCard(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconTint: Color,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    content: @Composable () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = CosmicSurfaceVariant.copy(alpha = 0.5f)),
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f))
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Header List Item Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onToggleExpand() }
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .background(iconTint.copy(alpha = 0.15f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(22.dp)
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.6f),
                        maxLines = 1
                    )
                }

                Icon(
                    imageVector = if (isExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                    contentDescription = if (isExpanded) "Tutup" else "Buka",
                    tint = Color.White.copy(alpha = 0.6f),
                    modifier = Modifier.size(24.dp)
                )
            }

            AnimatedVisibility(
                visible = isExpanded,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                    content()
                }
            }
        }
    }
}
