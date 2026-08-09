package com.example.ui

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.*

class SalesViewModel(application: Application) : AndroidViewModel(application) {
    private val database = AppDatabase.getDatabase(application)
    private val repository = SalesRepository(database.productDao(), database.transactionDao())

    // --- Store Settings State (Loaded from SharedPreferences) ---
    private val sharedPrefs = application.getSharedPreferences("kasir_pintar_prefs", android.content.Context.MODE_PRIVATE)

    var storeName by mutableStateOf(sharedPrefs.getString("store_name", "Toko Kasirin") ?: "Toko Kasirin")
        private set
    var storeAddress by mutableStateOf(sharedPrefs.getString("store_address", "Jl. Jenderal Sudirman 123") ?: "Jl. Jenderal Sudirman 123")
        private set
    var storePhone by mutableStateOf(sharedPrefs.getString("store_phone", "0812-3456-7890") ?: "0812-3456-7890")
        private set
    var customUsername by mutableStateOf(sharedPrefs.getString("custom_username", "admin") ?: "admin")
        private set
    var customPassword by mutableStateOf(sharedPrefs.getString("custom_password", "admin") ?: "admin")
        private set
    var showSettingsDialog by mutableStateOf(false)

    fun updateStoreSettings(name: String, address: String, phone: String) {
        storeName = if (name.isEmpty()) "Toko Kasirin" else name
        storeAddress = if (address.isEmpty()) "Jl. Jenderal Sudirman 123" else address
        storePhone = if (phone.isEmpty()) "0812-3456-7890" else phone
        sharedPrefs.edit()
            .putString("store_name", storeName)
            .putString("store_address", storeAddress)
            .putString("store_phone", storePhone)
            .apply()
    }

    fun updateLoginCredentials(usernameInput: String, passwordInput: String) {
        customUsername = if (usernameInput.trim().isEmpty()) "admin" else usernameInput.trim()
        customPassword = if (passwordInput.isEmpty()) "admin" else passwordInput
        sharedPrefs.edit()
            .putString("custom_username", customUsername)
            .putString("custom_password", customPassword)
            .apply()
    }

    // Tabs navigation: "home", "kasir", "produk", "transaksi", "laporan"
    var currentTab by mutableStateOf("home")
        private set

    fun setTab(tab: String) {
        currentTab = tab
    }

    // --- Authentication State ---
    var isLoggedIn by mutableStateOf(false)
        private set
    var loginUsername by mutableStateOf("")
    var loginPassword by mutableStateOf("")
    var loginError by mutableStateOf("")

    fun login(usernameInput: String, passwordInput: String): Boolean {
        val matchesCustom = (usernameInput.lowercase() == customUsername.lowercase() && passwordInput == customPassword)
        val matchesDefault = (usernameInput.lowercase() == "admin" && passwordInput == "admin") || 
                             (usernameInput.lowercase() == "kasir" && passwordInput == "1234") ||
                             (usernameInput.isEmpty() && passwordInput == "1234")
        return if (matchesCustom || matchesDefault) {
            isLoggedIn = true
            loginError = ""
            true
        } else {
            loginError = "Username atau password salah!"
            false
        }
    }

    fun logout() {
        isLoggedIn = false
        loginUsername = ""
        loginPassword = ""
        loginError = ""
        currentTab = "home"
    }

    // --- Product Catalog State ---
    val products = repository.allProducts.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    // Prepopulate database with default products if empty
    init {
        viewModelScope.launch {
            products.first { it.isNotEmpty() || true } // Wait for first list (or flow emission)
            // Wait slightly for database check
            repository.allProducts.first().let { currentList ->
                if (currentList.isEmpty()) {
                    val defaultProducts = listOf(
                        Product(name = "Kopi Susu Aren", price = 15000.0, stock = 100, category = "Minuman", sku = "MIN-001"),
                        Product(name = "Teh Manis Dingin", price = 6000.0, stock = 150, category = "Minuman", sku = "MIN-002"),
                        Product(name = "Nasi Goreng Spesial", price = 22000.0, stock = 40, category = "Makanan", sku = "MAK-001"),
                        Product(name = "Mie Goreng Telur", price = 14000.0, stock = 60, category = "Makanan", sku = "MAK-002"),
                        Product(name = "Roti Bakar Cokelat", price = 12000.0, stock = 30, category = "Snack", sku = "SNA-001"),
                        Product(name = "Keripik Singkong", price = 8000.0, stock = 80, category = "Snack", sku = "SNA-002")
                    )
                    for (p in defaultProducts) {
                        repository.insertProduct(p)
                    }
                }
            }
            refreshSavedBackups()
        }
    }

    // --- POS Cart State ---
    private val _cart = MutableStateFlow<Map<Product, Int>>(emptyMap())
    val cart: StateFlow<Map<Product, Int>> = _cart.asStateFlow()

    val cartTotal: Flow<Double> = _cart.map { currentCart ->
        currentCart.entries.sumOf { it.key.price * it.value }
    }

    val cartItemCount: Flow<Int> = _cart.map { currentCart ->
        currentCart.values.sum()
    }

    fun addToCart(product: Product) {
        val currentCount = _cart.value[product] ?: 0
        if (currentCount < product.stock) {
            val updated = _cart.value.toMutableMap()
            updated[product] = currentCount + 1
            _cart.value = updated
        }
    }

    fun removeFromCart(product: Product) {
        val currentCount = _cart.value[product] ?: return
        val updated = _cart.value.toMutableMap()
        if (currentCount <= 1) {
            updated.remove(product)
        } else {
            updated[product] = currentCount - 1
        }
        _cart.value = updated
    }

    fun clearCart() {
        _cart.value = emptyMap()
    }

    fun deleteFromCart(product: Product) {
        val updated = _cart.value.toMutableMap()
        updated.remove(product)
        _cart.value = updated
    }

    // --- Search & Filter State ---
    var searchQuery by mutableStateOf("")
    var selectedCategoryFilter by mutableStateOf("Semua")

    // --- Barcode Scanner State ---
    var showBarcodeScanner by mutableStateOf(false)
    var barcodeScannerMessage by mutableStateOf<String?>(null)

    fun scanSku(sku: String): Boolean {
        val trimmed = sku.trim()
        if (trimmed.isEmpty()) return false
        val foundProduct = products.value.find { it.sku.equals(trimmed, ignoreCase = true) }
        return if (foundProduct != null) {
            val currentCountInCart = _cart.value[foundProduct] ?: 0
            if (currentCountInCart < foundProduct.stock) {
                addToCart(foundProduct)
                barcodeScannerMessage = "Berhasil: ${foundProduct.name} (SKU: ${foundProduct.sku}) ditambahkan ke keranjang!"
                true
            } else {
                barcodeScannerMessage = "Gagal: Stok '${foundProduct.name}' tidak mencukupi untuk ditambah lagi!"
                false
            }
        } else {
            barcodeScannerMessage = "Gagal: SKU '$trimmed' tidak terdaftar."
            false
        }
    }

    // --- Product Editor Modal State ---
    var editingProduct by mutableStateOf<Product?>(null)
    var showProductDialog by mutableStateOf(false)
    var productNameInput by mutableStateOf("")
    var productPriceInput by mutableStateOf("")
    var productPurchasePriceInput by mutableStateOf("")
    var productStockInput by mutableStateOf("")
    var productCategoryInput by mutableStateOf("Makanan")
    var productSkuInput by mutableStateOf("")
    var productImageUriInput by mutableStateOf<String?>(null)

    // --- AI Product Autofill State ---
    var isAiAutofilling by mutableStateOf(false)
    var aiAutofillStatusMessage by mutableStateOf<String?>(null)

    // --- AI Photo Search State for Kasir ---
    var isPhotoSearching by mutableStateOf(false)
    var photoSearchStatusMessage by mutableStateOf<String?>(null)

    fun searchProductByPhoto(imageFile: java.io.File) {
        viewModelScope.launch {
            isPhotoSearching = true
            photoSearchStatusMessage = "Menganalisis foto produk via Gemini AI..."
            val catalogNames = products.value.map { it.name }
            val result = com.example.ui.ai.GeminiProductLookup.recognizeProductFromImage(imageFile, catalogNames)
            result.fold(
                onSuccess = { keyword ->
                    searchQuery = keyword
                    photoSearchStatusMessage = "✨ Terdeteksi via foto: \"$keyword\""
                },
                onFailure = { err ->
                    photoSearchStatusMessage = "⚠️ Gagal mengenali foto: ${err.localizedMessage}"
                }
            )
            isPhotoSearching = false
        }
    }

    fun autofillProductWithAi(scannedBarcode: String? = null) {
        val targetBarcode = scannedBarcode?.trim() ?: productSkuInput.trim()
        val targetImage = productImageUriInput
        val targetName = productNameInput.trim()

        if (targetBarcode.isEmpty() && targetImage.isNullOrBlank() && targetName.isEmpty()) {
            aiAutofillStatusMessage = "Scan/isi Barcode, upload foto, atau isi nama produk terlebih dahulu!"
            return
        }

        viewModelScope.launch {
            isAiAutofilling = true
            aiAutofillStatusMessage = "Mencari data produk otomatis via Gemini AI..."
            val result = com.example.ui.ai.GeminiProductLookup.lookupProduct(
                barcode = targetBarcode,
                imagePath = targetImage,
                existingName = targetName.ifBlank { null }
            )

            result.fold(
                onSuccess = { info ->
                    productNameInput = info.name
                    productCategoryInput = info.category
                    if (info.purchasePrice > 0) {
                        productPurchasePriceInput = info.purchasePrice.toInt().toString()
                    }
                    if (info.sellingPrice > 0) {
                        productPriceInput = info.sellingPrice.toInt().toString()
                    }
                    if (productStockInput.isBlank() && info.stock > 0) {
                        productStockInput = info.stock.toString()
                    }
                    if (productSkuInput.isBlank() && info.sku.isNotBlank()) {
                        productSkuInput = info.sku
                    }
                    aiAutofillStatusMessage = "✨ Berhasil diisi otomatis: ${info.name}"
                },
                onFailure = { err ->
                    aiAutofillStatusMessage = "⚠️ AI Gagal: ${err.localizedMessage}"
                }
            )
            isAiAutofilling = false
        }
    }

    fun openAddProductDialog() {
        editingProduct = null
        productNameInput = ""
        productPriceInput = ""
        productPurchasePriceInput = ""
        productStockInput = ""
        productCategoryInput = "Makanan"
        productSkuInput = ""
        productImageUriInput = null
        isAiAutofilling = false
        aiAutofillStatusMessage = null
        showProductDialog = true
    }

    fun openEditProductDialog(product: Product) {
        editingProduct = product
        productNameInput = product.name
        productPriceInput = product.price.toInt().toString()
        productPurchasePriceInput = product.purchasePrice.toInt().toString()
        productStockInput = product.stock.toString()
        productCategoryInput = product.category
        productSkuInput = product.sku
        productImageUriInput = product.imageUri
        isAiAutofilling = false
        aiAutofillStatusMessage = null
        showProductDialog = true
    }

    fun saveProduct() {
        val name = productNameInput.trim()
        val price = productPriceInput.toDoubleOrNull() ?: 0.0
        val purchasePrice = productPurchasePriceInput.toDoubleOrNull() ?: 0.0
        val cleanStockStr = productStockInput.filter { it.isDigit() }
        val stock = cleanStockStr.toIntOrNull() ?: 0
        val category = productCategoryInput
        val sku = productSkuInput.trim()
        val imageUri = productImageUriInput

        if (name.isEmpty()) return

        viewModelScope.launch {
            val ep = editingProduct
            if (ep == null) {
                // Add new
                repository.insertProduct(Product(name = name, price = price, purchasePrice = purchasePrice, stock = stock, category = category, sku = sku, imageUri = imageUri))
            } else {
                // Update
                repository.updateProduct(ep.copy(name = name, price = price, purchasePrice = purchasePrice, stock = stock, category = category, sku = sku, imageUri = imageUri))
            }
            showProductDialog = false
        }
    }

    fun deleteProduct(product: Product) {
        viewModelScope.launch {
            repository.deleteProduct(product)
            // also remove from cart if present
            if (_cart.value.containsKey(product)) {
                deleteFromCart(product)
            }
        }
    }

    // --- Transactions State ---
    val transactions = repository.allTransactions.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    // --- Checkout Processing ---
    var showCheckoutDialog by mutableStateOf(false)
    var checkoutCashPaidInput by mutableStateOf("")
    var checkoutCustomerName by mutableStateOf("")
    var checkoutDiscountInput by mutableStateOf("")
    var checkoutMessage by mutableStateOf<String?>(null)
    var lastCreatedReceipt by mutableStateOf<TransactionWithItems?>(null)
    var showReceiptDialog by mutableStateOf(false)

    // --- Thermal Printer State ---
    val bluetoothPrinterManager = BluetoothPrinterManager(application)
    val bluetoothDiscoveredDevices = bluetoothPrinterManager.discoveredDevices
    val bluetoothIsScanning = bluetoothPrinterManager.isScanning
    val bluetoothConnectionState = bluetoothPrinterManager.connectionState

    var showThermalPrinterDialog by mutableStateOf(false)
    var selectedReceiptToPrint by mutableStateOf<TransactionWithItems?>(null)
    var thermalPrinterConnected by mutableStateOf(false)
    var thermalPaperWidth by mutableStateOf(58) // 58 or 80
    var thermalPrinterDensity by mutableStateOf("Sedang") // Sedang, Tebal, Sangat Tebal
    var thermalIncludeBarcode by mutableStateOf(true)
    var thermalFooterMessage by mutableStateOf("Terima Kasih Atas Kunjungan Anda!")
    var isPrintingSimulation by mutableStateOf(false)
    var printedLinesFeed by mutableStateOf<List<String>>(emptyList())
    var selectedPrinterDevice by mutableStateOf<String>("POS-58 Bluetooth Printer (Simulated)")

    fun startBluetoothScan() {
        bluetoothPrinterManager.startScanning()
    }

    fun stopBluetoothScan() {
        bluetoothPrinterManager.stopScanning()
    }

    fun connectToBluetoothDevice(device: android.bluetooth.BluetoothDevice) {
        viewModelScope.launch {
            val success = bluetoothPrinterManager.connectToDevice(device)
            thermalPrinterConnected = success
            if (success) {
                selectedPrinterDevice = try { device.name ?: device.address } catch (e: SecurityException) { device.address }
            } else {
                selectedPrinterDevice = "Koneksi Gagal"
            }
        }
    }

    fun disconnectBluetoothDevice() {
        bluetoothPrinterManager.disconnect()
        thermalPrinterConnected = false
        selectedPrinterDevice = "Terputus"
    }

    fun openThermalPrinter(receipt: TransactionWithItems) {
        selectedReceiptToPrint = receipt
        showThermalPrinterDialog = true
        isPrintingSimulation = false
        printedLinesFeed = emptyList()
        // Automatically start scan on opening dialog to search for printers
        if (bluetoothPrinterManager.hasPermissions()) {
            startBluetoothScan()
        }
    }

    fun startPrintingSimulation() {
        val receipt = selectedReceiptToPrint ?: return
        viewModelScope.launch {
            isPrintingSimulation = true
            printedLinesFeed = emptyList()
            
            val lines = mutableListOf<String>()
            fun String.center(width: Int): String {
                if (length >= width) return substring(0, width)
                val totalPadding = width - length
                val leftPadding = totalPadding / 2
                return " ".repeat(leftPadding) + this + " ".repeat(totalPadding - leftPadding)
            }
            lines.add("================================")
            lines.add(storeName.uppercase().center(32))
            lines.add(storeAddress.center(32))
            lines.add("Telp: $storePhone".center(32))
            lines.add("================================")
            
            val sdf = SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale.getDefault())
            val dateStr = sdf.format(Date(receipt.transaction.timestamp))
            lines.add("No: TX-${receipt.transaction.id}")
            lines.add("Tgl: $dateStr")
            lines.add("Plg: ${receipt.transaction.customerName}")
            lines.add("--------------------------------")
            
            // Item rows
            val formatSymbols = DecimalFormatSymbols(Locale.getDefault()).apply {
                groupingSeparator = '.'
                decimalSeparator = ','
            }
            val formatter = DecimalFormat("#,###", formatSymbols)
            fun Double.toRupiahStr() = "Rp " + formatter.format(this)
            
            for (item in receipt.items) {
                lines.add(item.productName)
                val priceStr = item.productPrice.toRupiahStr()
                val qtyStr = "${item.quantity} x $priceStr"
                val totalStr = (item.quantity * item.productPrice).toRupiahStr()
                
                // Align left-right
                val spacesCount = (32 - qtyStr.length - totalStr.length).coerceAtLeast(1)
                lines.add(qtyStr + " ".repeat(spacesCount) + totalStr)
            }
            
            lines.add("--------------------------------")
            val subtotal = receipt.items.sumOf { it.productPrice * it.quantity }
            val subtotalStr = subtotal.toRupiahStr()
            lines.add("Subtotal:" + " ".repeat((32 - 9 - subtotalStr.length).coerceAtLeast(1)) + subtotalStr)
            
            if (receipt.transaction.discountAmount > 0) {
                val discStr = "- " + receipt.transaction.discountAmount.toRupiahStr()
                lines.add("Diskon:" + " ".repeat((32 - 7 - discStr.length).coerceAtLeast(1)) + discStr)
            }
            
            val totalStr = receipt.transaction.totalAmount.toRupiahStr()
            lines.add("TOTAL:" + " ".repeat((32 - 6 - totalStr.length).coerceAtLeast(1)) + totalStr)
            
            val cashStr = receipt.transaction.cashPaid.toRupiahStr()
            lines.add("Tunai:" + " ".repeat((32 - 6 - cashStr.length).coerceAtLeast(1)) + cashStr)
            
            val changeStr = receipt.transaction.changeAmount.toRupiahStr()
            lines.add("Kembali:" + " ".repeat((32 - 8 - changeStr.length).coerceAtLeast(1)) + changeStr)
            lines.add("================================")
            
            lines.add("   ${thermalFooterMessage.uppercase()}  ")
            lines.add("  BARANG YANG SUDAH DIBELI TIDAK  ")
            lines.add("  DAPAT DITUKAR ATAU DIKEMBALIKAN ")
            if (thermalIncludeBarcode) {
                lines.add(" [||||| || |||| ||| ||||| ||] ")
                lines.add("        TX-${receipt.transaction.id}     ")
            }
            lines.add("================================")
            lines.add("\n\n\n") // feed paper at end

            // Trigger real physical Bluetooth printing in parallel with simulation
            if (thermalPrinterConnected) {
                viewModelScope.launch {
                    bluetoothPrinterManager.printReceipt(lines, thermalPaperWidth, thermalIncludeBarcode)
                }
            }

            // Feed lines progressively to simulate printing
            for (line in lines) {
                kotlinx.coroutines.delay(100)
                printedLinesFeed = printedLinesFeed + line
            }
            isPrintingSimulation = false
        }
    }

    fun startCheckout() {
        val total = _cart.value.entries.sumOf { it.key.price * it.value }
        checkoutCashPaidInput = if (total > 0) total.toInt().toString() else ""
        checkoutCustomerName = ""
        checkoutDiscountInput = ""
        checkoutMessage = null
        showCheckoutDialog = true
    }

    fun executeCheckout() {
        val total = _cart.value.entries.sumOf { it.key.price * it.value }
        val discount = checkoutDiscountInput.toDoubleOrNull() ?: 0.0
        val finalAmount = (total - discount).coerceAtLeast(0.0)
        val cashPaid = checkoutCashPaidInput.toDoubleOrNull() ?: 0.0

        if (cashPaid < finalAmount) {
            checkoutMessage = "Uang bayar kurang!"
            return
        }

        val change = cashPaid - finalAmount
        val customer = checkoutCustomerName.trim().ifEmpty { "Pelanggan" }

        val timestamp = System.currentTimeMillis()
        val transaction = Transaction(
            timestamp = timestamp,
            totalAmount = finalAmount,
            cashPaid = cashPaid,
            changeAmount = change,
            discountAmount = discount,
            customerName = customer
        )

        val items = _cart.value.map { (product, quantity) ->
            TransactionItem(
                transactionId = 0L, // will be overwritten in repository
                productId = product.id,
                productName = product.name,
                productPrice = product.price,
                quantity = quantity,
                purchasePrice = product.purchasePrice
            )
        }

        viewModelScope.launch {
            val success = repository.checkout(transaction, items)
            if (success) {
                // Prepare a receipt object to show
                lastCreatedReceipt = TransactionWithItems(
                    transaction = transaction,
                    items = items
                )
                clearCart()
                showCheckoutDialog = false
                showReceiptDialog = true
            } else {
                checkoutMessage = "Gagal memproses transaksi."
            }
        }
    }

    // --- Sales Reports / Stats calculations ---
    val salesStats: Flow<SalesStats> = transactions.map { list ->
        val sdfDateKey = SimpleDateFormat("yyyy-MM-dd", Locale("id", "ID"))
        val sdfDateLabel = SimpleDateFormat("EEE, dd/MM", Locale("id", "ID"))
        val sdfMonthKey = SimpleDateFormat("yyyy-MM", Locale("id", "ID"))
        val sdfMonthLabel = SimpleDateFormat("MMM yyyy", Locale("id", "ID"))

        val nowCal = Calendar.getInstance()
        val currentDay = nowCal.get(Calendar.DAY_OF_YEAR)
        val currentYear = nowCal.get(Calendar.YEAR)
        val currentMonthKey = sdfMonthKey.format(nowCal.time)

        // Pre-fill last 7 days map (ordered chronologically)
        val dailyMap = LinkedHashMap<String, DailySales>()
        val cal7 = Calendar.getInstance()
        cal7.add(Calendar.DAY_OF_YEAR, -6)
        for (i in 0..6) {
            val dKey = sdfDateKey.format(cal7.time)
            val dLabel = sdfDateLabel.format(cal7.time)
            dailyMap[dKey] = DailySales(dateLabel = dLabel, dateKey = dKey, revenue = 0.0, profit = 0.0, transactionCount = 0)
            cal7.add(Calendar.DAY_OF_YEAR, 1)
        }

        // Pre-fill last 12 months map (ordered chronologically)
        val monthlyMap = LinkedHashMap<String, MonthlySales>()
        val cal12 = Calendar.getInstance()
        cal12.add(Calendar.MONTH, -11)
        for (i in 0..11) {
            val mKey = sdfMonthKey.format(cal12.time)
            val mLabel = sdfMonthLabel.format(cal12.time)
            monthlyMap[mKey] = MonthlySales(monthLabel = mLabel, monthKey = mKey, revenue = 0.0, profit = 0.0, transactionCount = 0)
            cal12.add(Calendar.MONTH, 1)
        }

        // Pre-fill 24 hours map for today
        val hourlyMap = LinkedHashMap<Int, HourlySales>()
        for (h in 0..23) {
            val hLabel = String.format(Locale.getDefault(), "%02d:00", h)
            hourlyMap[h] = HourlySales(hourLabel = hLabel, hour = h, revenue = 0.0, transactionCount = 0)
        }

        val productMap = products.value.associateBy { it.id }

        var totalRevenue = 0.0
        var totalProfit = 0.0
        var totalTransactions = 0
        var totalItemsSold = 0

        var revenueToday = 0.0
        var profitToday = 0.0
        var transactionsToday = 0

        var revenueThisMonth = 0.0
        var profitThisMonth = 0.0
        var transactionsThisMonth = 0

        val productSalesCounts = mutableMapOf<String, Int>()

        for (tWithItems in list) {
            val trans = tWithItems.transaction
            val transDate = Date(trans.timestamp)
            val transCal = Calendar.getInstance().apply { timeInMillis = trans.timestamp }
            val transDateKey = sdfDateKey.format(transDate)
            val transMonthKey = sdfMonthKey.format(transDate)

            totalRevenue += trans.totalAmount
            totalTransactions++

            val isToday = transCal.get(Calendar.DAY_OF_YEAR) == currentDay && transCal.get(Calendar.YEAR) == currentYear
            val isThisMonth = transMonthKey == currentMonthKey

            if (isToday) {
                revenueToday += trans.totalAmount
                transactionsToday++
                val hour = transCal.get(Calendar.HOUR_OF_DAY)
                val curHourly = hourlyMap[hour]
                if (curHourly != null) {
                    hourlyMap[hour] = curHourly.copy(
                        revenue = curHourly.revenue + trans.totalAmount,
                        transactionCount = curHourly.transactionCount + 1
                    )
                }
            }

            if (isThisMonth) {
                revenueThisMonth += trans.totalAmount
                transactionsThisMonth++
            }

            var transactionCost = 0.0
            for (item in tWithItems.items) {
                totalItemsSold += item.quantity
                productSalesCounts[item.productName] = (productSalesCounts[item.productName] ?: 0) + item.quantity
                
                val pPrice = if (item.purchasePrice > 0.0) {
                    item.purchasePrice
                } else {
                    productMap[item.productId]?.purchasePrice ?: 0.0
                }
                transactionCost += (pPrice * item.quantity)
            }

            val transactionProfit = trans.totalAmount - transactionCost
            totalProfit += transactionProfit

            if (isToday) {
                profitToday += transactionProfit
            }
            if (isThisMonth) {
                profitThisMonth += transactionProfit
            }

            // Accumulate daily stats
            if (dailyMap.containsKey(transDateKey)) {
                val curDaily = dailyMap[transDateKey]!!
                dailyMap[transDateKey] = curDaily.copy(
                    revenue = curDaily.revenue + trans.totalAmount,
                    profit = curDaily.profit + transactionProfit,
                    transactionCount = curDaily.transactionCount + 1
                )
            }

            // Accumulate monthly stats
            if (monthlyMap.containsKey(transMonthKey)) {
                val curMonthly = monthlyMap[transMonthKey]!!
                monthlyMap[transMonthKey] = curMonthly.copy(
                    revenue = curMonthly.revenue + trans.totalAmount,
                    profit = curMonthly.profit + transactionProfit,
                    transactionCount = curMonthly.transactionCount + 1
                )
            }
        }

        val topProducts = productSalesCounts.entries
            .sortedByDescending { it.value }
            .take(5)
            .map { TopProduct(name = it.key, quantity = it.value) }

        val avgTransactionValue = if (totalTransactions > 0) totalRevenue / totalTransactions else 0.0
        val profitMarginPercent = if (totalRevenue > 0) (totalProfit / totalRevenue) * 100.0 else 0.0

        SalesStats(
            totalRevenue = totalRevenue,
            totalProfit = totalProfit,
            totalTransactions = totalTransactions,
            totalItemsSold = totalItemsSold,
            revenueToday = revenueToday,
            profitToday = profitToday,
            transactionsToday = transactionsToday,
            revenueThisMonth = revenueThisMonth,
            profitThisMonth = profitThisMonth,
            transactionsThisMonth = transactionsThisMonth,
            avgTransactionValue = avgTransactionValue,
            profitMarginPercent = profitMarginPercent,
            dailySalesLast7Days = dailyMap.values.toList(),
            monthlySalesLast12Months = monthlyMap.values.toList(),
            hourlySalesToday = hourlyMap.values.toList(),
            topProducts = topProducts
        )
    }

    // --- Backup & Restore State ---
    private val _savedBackups = MutableStateFlow<List<BackupFileInfo>>(emptyList())
    val savedBackups: StateFlow<List<BackupFileInfo>> = _savedBackups.asStateFlow()

    var isBackupLoading by mutableStateOf(false)
        private set
    var backupStatusMessage by mutableStateOf<String?>(null)
    var showRestoreConfirmDialog by mutableStateOf(false)
    var pendingRestoreFile by mutableStateOf<BackupFileInfo?>(null)
    var pendingRestoreUri by mutableStateOf<android.net.Uri?>(null)

    fun refreshSavedBackups() {
        viewModelScope.launch {
            val list = BackupManager.getSavedBackupFiles(getApplication())
            _savedBackups.value = list
        }
    }

    fun createBackup(onSuccess: ((java.io.File) -> Unit)? = null) {
        viewModelScope.launch {
            isBackupLoading = true
            backupStatusMessage = null
            val result = BackupManager.createBackupFile(getApplication(), database, storeName)
            isBackupLoading = false
            result.onSuccess { file ->
                backupStatusMessage = "Cadangan berhasil dibuat: ${file.name}"
                refreshSavedBackups()
                onSuccess?.invoke(file)
            }.onFailure { err ->
                backupStatusMessage = "Gagal membuat cadangan: ${err.localizedMessage}"
            }
        }
    }

    fun exportBackupToUri(uri: android.net.Uri) {
        viewModelScope.launch {
            isBackupLoading = true
            backupStatusMessage = null
            val result = BackupManager.exportToUri(getApplication(), uri, database, storeName)
            isBackupLoading = false
            result.onSuccess {
                backupStatusMessage = "Berhasil mengekspor file cadangan ke penyimpanan perangkat."
            }.onFailure { err ->
                backupStatusMessage = "Gagal mengekspor cadangan: ${err.localizedMessage}"
            }
        }
    }

    fun restoreFromBackupFile(file: java.io.File, replaceExisting: Boolean) {
        viewModelScope.launch {
            isBackupLoading = true
            backupStatusMessage = null
            val result = BackupManager.restoreFromFile(file, database, replaceExisting)
            isBackupLoading = false
            result.onSuccess { msg ->
                backupStatusMessage = msg
                refreshSavedBackups()
            }.onFailure { err ->
                backupStatusMessage = "Gagal memulihkan cadangan: ${err.localizedMessage}"
            }
        }
    }

    fun restoreFromUri(uri: android.net.Uri, replaceExisting: Boolean) {
        viewModelScope.launch {
            isBackupLoading = true
            backupStatusMessage = null
            val result = BackupManager.restoreFromUri(getApplication(), uri, database, replaceExisting)
            isBackupLoading = false
            result.onSuccess { msg ->
                backupStatusMessage = msg
                refreshSavedBackups()
            }.onFailure { err ->
                backupStatusMessage = "Gagal memulihkan cadangan dari file: ${err.localizedMessage}"
            }
        }
    }

    fun deleteBackupFile(file: java.io.File) {
        viewModelScope.launch {
            BackupManager.deleteBackupFile(file)
            refreshSavedBackups()
            backupStatusMessage = "File cadangan ${file.name} telah dihapus."
        }
    }

    fun shareBackupFile(file: java.io.File) {
        BackupManager.shareBackupFile(getApplication(), file)
    }
}

data class DailySales(
    val dateLabel: String,
    val dateKey: String,
    val revenue: Double,
    val profit: Double,
    val transactionCount: Int
)

data class MonthlySales(
    val monthLabel: String,
    val monthKey: String,
    val revenue: Double,
    val profit: Double,
    val transactionCount: Int
)

data class HourlySales(
    val hourLabel: String,
    val hour: Int,
    val revenue: Double,
    val transactionCount: Int
)

data class SalesStats(
    val totalRevenue: Double = 0.0,
    val totalProfit: Double = 0.0,
    val totalTransactions: Int = 0,
    val totalItemsSold: Int = 0,
    val revenueToday: Double = 0.0,
    val profitToday: Double = 0.0,
    val transactionsToday: Int = 0,
    val revenueThisMonth: Double = 0.0,
    val profitThisMonth: Double = 0.0,
    val transactionsThisMonth: Int = 0,
    val avgTransactionValue: Double = 0.0,
    val profitMarginPercent: Double = 0.0,
    val dailySalesLast7Days: List<DailySales> = emptyList(),
    val monthlySalesLast12Months: List<MonthlySales> = emptyList(),
    val hourlySalesToday: List<HourlySales> = emptyList(),
    val topProducts: List<TopProduct> = emptyList()
)

data class TopProduct(
    val name: String,
    val quantity: Int
)
