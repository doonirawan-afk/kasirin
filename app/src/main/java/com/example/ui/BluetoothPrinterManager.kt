package com.example.ui

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothSocket
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.IOException
import java.io.OutputStream
import java.util.UUID

class BluetoothPrinterManager(private val context: Context) {

    private val bluetoothManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
    private val bluetoothAdapter: BluetoothAdapter? = bluetoothManager?.adapter

    private val SPP_UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")
    private var bluetoothSocket: BluetoothSocket? = null
    private var outputStream: OutputStream? = null

    private val _discoveredDevices = MutableStateFlow<List<BluetoothDeviceWrapper>>(emptyList())
    val discoveredDevices = _discoveredDevices.asStateFlow()

    private val _isScanning = MutableStateFlow(false)
    val isScanning = _isScanning.asStateFlow()

    private val _connectionState = MutableStateFlow<ConnectionState>(ConnectionState.Disconnected)
    val connectionState = _connectionState.asStateFlow()

    sealed class ConnectionState {
        object Disconnected : ConnectionState()
        object Connecting : ConnectionState()
        class Connected(val deviceName: String, val deviceAddress: String) : ConnectionState()
        class Error(val message: String) : ConnectionState()
    }

    data class BluetoothDeviceWrapper(
        val name: String,
        val address: String,
        val isPaired: Boolean,
        val device: BluetoothDevice
    )

    fun hasPermissions(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED &&
                    ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_SCAN) == PackageManager.PERMISSION_GRANTED
        } else {
            ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH) == PackageManager.PERMISSION_GRANTED &&
                    ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        }
    }

    fun getRequiredPermissions(): Array<String> {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            arrayOf(
                Manifest.permission.BLUETOOTH_CONNECT,
                Manifest.permission.BLUETOOTH_SCAN
            )
        } else {
            arrayOf(
                Manifest.permission.BLUETOOTH,
                Manifest.permission.BLUETOOTH_ADMIN,
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION
            )
        }
    }

    @SuppressLint("MissingPermission")
    fun getPairedDevices(): List<BluetoothDeviceWrapper> {
        if (!hasPermissions() || bluetoothAdapter == null) return emptyList()
        return try {
            bluetoothAdapter.bondedDevices.map { device ->
                BluetoothDeviceWrapper(
                    name = device.name ?: "Unknown Device",
                    address = device.address,
                    isPaired = true,
                    device = device
                )
            }
        } catch (e: SecurityException) {
            Log.e("BluetoothPrinter", "Security exception getting paired devices", e)
            emptyList()
        }
    }

    private val bluetoothReceiver = object : BroadcastReceiver() {
        @SuppressLint("MissingPermission")
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                BluetoothDevice.ACTION_FOUND -> {
                    val device = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
                    } else {
                        @Suppress("DEPRECATION")
                        intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
                    }
                    if (device != null) {
                        try {
                            val name = device.name ?: "Unknown Device"
                            val address = device.address
                            val isPaired = device.bondState == BluetoothDevice.BOND_BONDED
                            
                            val wrapper = BluetoothDeviceWrapper(
                                name = name,
                                address = address,
                                isPaired = isPaired,
                                device = device
                            )
                            
                            val currentList = _discoveredDevices.value
                            if (currentList.none { it.address == address }) {
                                _discoveredDevices.value = currentList + wrapper
                            }
                        } catch (e: SecurityException) {
                            Log.e("BluetoothPrinter", "SecurityException reading device name", e)
                        }
                    }
                }
                BluetoothAdapter.ACTION_DISCOVERY_FINISHED -> {
                    _isScanning.value = false
                    try {
                        context?.unregisterReceiver(this)
                    } catch (e: IllegalArgumentException) {
                        // ignore if already unregistered
                    }
                }
            }
        }
    }

    @SuppressLint("MissingPermission")
    fun startScanning() {
        if (!hasPermissions() || bluetoothAdapter == null) return
        if (_isScanning.value) return

        _discoveredDevices.value = getPairedDevices() // Start with paired devices
        _isScanning.value = true

        try {
            val filter = IntentFilter().apply {
                addAction(BluetoothDevice.ACTION_FOUND)
                addAction(BluetoothAdapter.ACTION_DISCOVERY_FINISHED)
            }
            context.registerReceiver(bluetoothReceiver, filter)
            bluetoothAdapter.startDiscovery()
        } catch (e: SecurityException) {
            Log.e("BluetoothPrinter", "SecurityException starting scan", e)
            _isScanning.value = false
        } catch (e: Exception) {
            Log.e("BluetoothPrinter", "Exception starting scan", e)
            _isScanning.value = false
        }
    }

    @SuppressLint("MissingPermission")
    fun stopScanning() {
        if (bluetoothAdapter == null || !_isScanning.value) return
        _isScanning.value = false
        try {
            bluetoothAdapter.cancelDiscovery()
            context.unregisterReceiver(bluetoothReceiver)
        } catch (e: SecurityException) {
            Log.e("BluetoothPrinter", "SecurityException stopping scan", e)
        } catch (e: Exception) {
            // ignore
        }
    }

    @SuppressLint("MissingPermission")
    suspend fun connectToDevice(device: BluetoothDevice): Boolean = withContext(Dispatchers.IO) {
        _connectionState.value = ConnectionState.Connecting
        try {
            disconnect() // Close existing connection if any

            bluetoothSocket = device.createRfcommSocketToServiceRecord(SPP_UUID)
            // Cancel discovery as it slows down connection
            try {
                if (bluetoothAdapter?.isDiscovering == true) {
                    bluetoothAdapter.cancelDiscovery()
                }
            } catch (e: SecurityException) {
                // ignore
            }

            bluetoothSocket?.connect()
            outputStream = bluetoothSocket?.outputStream
            
            val deviceName = try { device.name ?: "Bluetooth Printer" } catch (se: SecurityException) { "Bluetooth Printer" }
            _connectionState.value = ConnectionState.Connected(deviceName, device.address)
            true
        } catch (e: Exception) {
            Log.e("BluetoothPrinter", "Error connecting to printer", e)
            _connectionState.value = ConnectionState.Error("Koneksi gagal: ${e.localizedMessage ?: "Unknown Error"}")
            false
        }
    }

    fun disconnect() {
        try {
            outputStream?.close()
            bluetoothSocket?.close()
        } catch (e: IOException) {
            Log.e("BluetoothPrinter", "Error closing socket", e)
        } finally {
            outputStream = null
            bluetoothSocket = null
            _connectionState.value = ConnectionState.Disconnected
        }
    }

    suspend fun printReceipt(lines: List<String>, paperWidth: Int, includeBarcode: Boolean): Boolean = withContext(Dispatchers.IO) {
        val out = outputStream ?: return@withContext false
        try {
            // ESC/POS Commands:
            // ESC @ (Initialize printer)
            out.write(byteArrayOf(0x1B, 0x40))
            
            for (line in lines) {
                when {
                    line.startsWith("===") || line.startsWith("---") -> {
                        // Print divider
                        val divider = if (paperWidth == 58) {
                            "-".repeat(32)
                        } else {
                            "-".repeat(48)
                        }
                        out.write((divider + "\n").toByteArray(charset("GBK")))
                    }
                    line.contains("KASIR PINTAR") || line.contains("TOTAL:") -> {
                        // Bold + Center
                        out.write(byteArrayOf(0x1B, 0x61, 0x01)) // Center align
                        out.write(byteArrayOf(0x1B, 0x45, 0x01)) // Bold ON
                        out.write((line.trim() + "\n").toByteArray(charset("GBK")))
                        out.write(byteArrayOf(0x1B, 0x45, 0x00)) // Bold OFF
                    }
                    line.contains("Jl. Jenderal") || line.contains("Telp:") || line.contains("TERIMA KASIH") || line.contains("BARANG YANG SUDAH DIBELI") || line.contains("DAPAT DITUKAR") || line.contains("No:") || line.contains("Tgl:") -> {
                        out.write(byteArrayOf(0x1B, 0x61, 0x01)) // Center align
                        out.write((line.trim() + "\n").toByteArray(charset("GBK")))
                    }
                    line.startsWith(" [|||||") -> {
                        if (includeBarcode) {
                            out.write(byteArrayOf(0x1B, 0x61, 0x01)) // Center
                            out.write((line.trim() + "\n").toByteArray(charset("GBK")))
                        }
                    }
                    else -> {
                        out.write(byteArrayOf(0x1B, 0x61, 0x00)) // Left align
                        // Normal text line
                        out.write((line + "\n").toByteArray(charset("GBK")))
                    }
                }
            }
            
            // Feed paper and cut
            out.write(byteArrayOf(0x1B, 0x64, 0x05)) // Feed 5 lines
            out.write(byteArrayOf(0x1D, 0x56, 0x42, 0x00)) // Cut paper
            out.flush()
            true
        } catch (e: Exception) {
            Log.e("BluetoothPrinter", "Error writing to printer stream", e)
            false
        }
    }
}
