package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.BluetoothPrinterManager
import com.example.ui.SalesViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ThermalPrinterDialog(viewModel: SalesViewModel) {
    val context = LocalContext.current
    val scrollState = rememberScrollState()
    
    // Collect states from the Bluetooth Printer Manager
    val discoveredDevices by viewModel.bluetoothDiscoveredDevices.collectAsState()
    val isScanning by viewModel.bluetoothIsScanning.collectAsState()
    val connectionState by viewModel.bluetoothConnectionState.collectAsState()

    // Permission launcher for Bluetooth
    val permissionLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        val granted = results.values.all { it }
        if (granted) {
            viewModel.startBluetoothScan()
        }
    }

    AlertDialog(
        onDismissRequest = { 
            viewModel.stopBluetoothScan()
            viewModel.showThermalPrinterDialog = false 
        },
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Bluetooth,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Printer Thermal Real",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
                
                // Active Scan Loader / Button
                if (viewModel.bluetoothPrinterManager.hasPermissions()) {
                    IconButton(
                        onClick = { 
                            if (isScanning) {
                                viewModel.stopBluetoothScan()
                            } else {
                                viewModel.startBluetoothScan()
                            }
                        }
                    ) {
                        if (isScanning) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.primary
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "Scan Ulang",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 450.dp)
                    .verticalScroll(scrollState),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Connection Status Card
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = when (connectionState) {
                            is BluetoothPrinterManager.ConnectionState.Connected -> 
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
                            is BluetoothPrinterManager.ConnectionState.Connecting -> 
                                MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f)
                            is BluetoothPrinterManager.ConnectionState.Error -> 
                                MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.2f)
                            else -> 
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                        }
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Koneksi Printer Bluetooth",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.outline
                            )
                            
                            val statusText = when (val state = connectionState) {
                                is BluetoothPrinterManager.ConnectionState.Connected -> "Terhubung: ${state.deviceName}"
                                is BluetoothPrinterManager.ConnectionState.Connecting -> "Menghubungkan..."
                                is BluetoothPrinterManager.ConnectionState.Error -> "Koneksi Gagal!"
                                else -> "Belum Terhubung"
                            }
                            
                            Text(
                                text = statusText,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = when (connectionState) {
                                    is BluetoothPrinterManager.ConnectionState.Connected -> MaterialTheme.colorScheme.primary
                                    is BluetoothPrinterManager.ConnectionState.Connecting -> MaterialTheme.colorScheme.secondary
                                    is BluetoothPrinterManager.ConnectionState.Error -> MaterialTheme.colorScheme.error
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                            
                            if (connectionState is BluetoothPrinterManager.ConnectionState.Connected) {
                                Text(
                                    text = (connectionState as BluetoothPrinterManager.ConnectionState.Connected).deviceAddress,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.outline
                                )
                            } else if (connectionState is BluetoothPrinterManager.ConnectionState.Error) {
                                Text(
                                    text = (connectionState as BluetoothPrinterManager.ConnectionState.Error).message,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            } else {
                                Text(
                                    text = "Pilih atau pasangkan printer di sekitar.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.outline
                                )
                            }
                        }
                        
                        if (connectionState is BluetoothPrinterManager.ConnectionState.Connected) {
                            IconButton(onClick = { viewModel.disconnectBluetoothDevice() }) {
                                Icon(
                                    imageVector = Icons.Default.BluetoothDisabled,
                                    contentDescription = "Putuskan Koneksi",
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }

                // Bluetooth Devices Scanning Panel
                Text(
                    text = "Daftar Printer Bluetooth:",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.outline
                )

                if (!viewModel.bluetoothPrinterManager.hasPermissions()) {
                    // Show Request Permission Button
                    OutlinedCard(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.1f)),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Bluetooth,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error
                            )
                            Text(
                                text = "Izin Bluetooth Diperlukan",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                            Text(
                                text = "Aplikasi memerlukan izin Bluetooth untuk mencari dan menghubungkan printer thermal POS fisik.",
                                style = MaterialTheme.typography.bodySmall,
                                textAlign = TextAlign.Center,
                                color = MaterialTheme.colorScheme.outline
                            )
                            Button(
                                onClick = { 
                                    permissionLauncher.launch(viewModel.bluetoothPrinterManager.getRequiredPermissions())
                                },
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text("Berikan Izin")
                            }
                        }
                    }
                } else {
                    // List Devices
                    if (discoveredDevices.isEmpty()) {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(80.dp)
                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(8.dp)),
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = if (isScanning) "Sedang memindai printer..." else "Tidak ada printer Bluetooth ditemukan.\nPastikan printer aktif dan Bluetooth menyala.",
                                    style = MaterialTheme.typography.bodySmall,
                                    textAlign = TextAlign.Center,
                                    color = MaterialTheme.colorScheme.outline
                                )
                            }
                        }
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(10.dp))
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.surface)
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
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(
                                            imageVector = if (isCurrentConnected) Icons.Default.BluetoothConnected else Icons.Default.Print,
                                            contentDescription = null,
                                            tint = if (isCurrentConnected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                                        )
                                        Column {
                                            Text(
                                                text = wrapper.name,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = if (isCurrentConnected) FontWeight.Bold else FontWeight.Normal
                                            )
                                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                Text(
                                                    text = wrapper.address,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.outline
                                                )
                                                if (wrapper.isPaired) {
                                                    Text(
                                                        text = "(Berpasangan)",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.primary
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    
                                    if (isCurrentConnected) {
                                        Icon(
                                            imageVector = Icons.Default.CheckCircle,
                                            contentDescription = "Terhubung",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                            }
                        }
                    }
                }

                // Configuration Settings Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedCard(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(8.dp),
                        onClick = { 
                            viewModel.thermalPaperWidth = if (viewModel.thermalPaperWidth == 58) 80 else 58 
                        }
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("Lebar Kertas", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text("${viewModel.thermalPaperWidth}mm", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                    }

                    OutlinedCard(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(8.dp),
                        onClick = { viewModel.thermalIncludeBarcode = !viewModel.thermalIncludeBarcode }
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("Barcode", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(if (viewModel.thermalIncludeBarcode) "Ya" else "Tidak", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                // Footer custom message
                OutlinedTextField(
                    value = viewModel.thermalFooterMessage,
                    onValueChange = { viewModel.thermalFooterMessage = it },
                    label = { Text("Pesan Kaki Struk") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                // Virtual Paper Roll Output Box
                Text(
                    text = "Kertas Struk Virtual:",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.outline
                )

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(8.dp))
                        .clip(RoundedCornerShape(8.dp)),
                    color = Color(0xFFF9F9F6) // Off-white receipts paper color
                ) {
                    val listState = rememberLazyListState()

                    LaunchedEffect(viewModel.printedLinesFeed.size) {
                        if (viewModel.printedLinesFeed.isNotEmpty()) {
                            listState.animateScrollToItem(viewModel.printedLinesFeed.size - 1)
                        }
                    }

                    Box(modifier = Modifier.fillMaxSize()) {
                        if (viewModel.printedLinesFeed.isEmpty()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.Center,
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Receipt,
                                    contentDescription = null,
                                    tint = Color.LightGray,
                                    modifier = Modifier.size(36.dp)
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "Kertas struk kosong.\nKlik 'Cetak Struk' di bawah.",
                                    style = MaterialTheme.typography.bodySmall,
                                    textAlign = TextAlign.Center,
                                    color = Color.Gray
                                )
                            }
                        } else {
                            LazyColumn(
                                state = listState,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(12.dp)
                            ) {
                                items(viewModel.printedLinesFeed) { line ->
                                    Text(
                                        text = line,
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.Black,
                                        lineHeight = 14.sp
                                    )
                                }
                            }
                        }

                        // Printing Loader overlay
                        if (viewModel.isPrintingSimulation) {
                            Surface(
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .align(Alignment.BottomCenter)
                            ) {
                                Row(
                                    modifier = Modifier.padding(6.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(14.dp),
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        strokeWidth = 2.dp
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Sedang Mencetak Struk POS...",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { 
                        viewModel.stopBluetoothScan()
                        viewModel.showThermalPrinterDialog = false 
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Tutup")
                }
                Button(
                    onClick = { viewModel.startPrintingSimulation() },
                    enabled = !viewModel.isPrintingSimulation,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("thermal_print_start_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(if (viewModel.thermalPrinterConnected) "Cetak Real" else "Cetak Demo")
                }
            }
        }
    )
}
