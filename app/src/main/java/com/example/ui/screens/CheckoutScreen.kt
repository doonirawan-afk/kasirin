package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import kotlin.random.Random
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import android.content.Context
import android.graphics.Bitmap
import android.print.PrintAttributes
import coil.compose.AsyncImage
import android.print.PrintManager
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.ui.text.font.FontFamily
import com.example.data.Product
import com.example.ui.SalesViewModel
import android.widget.Toast
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.SimpleDateFormat
import java.util.*

fun Double.toRupiah(): String {
    return try {
        val formatter = DecimalFormat.getCurrencyInstance(Locale("in", "ID")) as DecimalFormat
        val symbols = formatter.decimalFormatSymbols
        symbols.currencySymbol = "Rp "
        formatter.decimalFormatSymbols = symbols
        formatter.maximumFractionDigits = 0
        formatter.format(this)
    } catch (e: Exception) {
        "Rp ${this.toInt()}"
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CheckoutScreen(
    viewModel: SalesViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scanner = remember { GmsBarcodeScanning.getClient(context) }

    val speechRecognizerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == android.app.Activity.RESULT_OK) {
            val spokenText = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
            if (!spokenText.isNullOrBlank()) {
                viewModel.searchQuery = spokenText
                Toast.makeText(context, "Mencari: \"$spokenText\"", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val photoSearchLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: android.net.Uri? ->
        uri?.let {
            try {
                val inputStream = context.contentResolver.openInputStream(it)
                val tempFile = java.io.File.createTempFile("search_photo_", ".jpg", context.cacheDir)
                inputStream?.use { input ->
                    tempFile.outputStream().use { output ->
                        input.copyTo(output)
                    }
                }
                viewModel.searchProductByPhoto(tempFile)
            } catch (e: Exception) {
                Toast.makeText(context, "Gagal memuat gambar: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val cameraSearchLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bitmap: Bitmap? ->
        bitmap?.let {
            try {
                val tempFile = java.io.File.createTempFile("search_camera_", ".jpg", context.cacheDir)
                tempFile.outputStream().use { out ->
                    it.compress(Bitmap.CompressFormat.JPEG, 85, out)
                }
                viewModel.searchProductByPhoto(tempFile)
            } catch (e: Exception) {
                Toast.makeText(context, "Gagal mengambil gambar kamera: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val products by viewModel.products.collectAsState()
    val cart by viewModel.cart.collectAsState()
    val cartTotal by viewModel.cartTotal.collectAsState(0.0)
    val cartItemCount by viewModel.cartItemCount.collectAsState(0)

    var showCartSheet by remember { mutableStateOf(false) }

    // Filter products
    val filteredProducts = products.filter { product ->
        val matchesSearch = product.name.contains(viewModel.searchQuery, ignoreCase = true) ||
                product.sku.contains(viewModel.searchQuery, ignoreCase = true)
        val matchesCategory = viewModel.selectedCategoryFilter == "Semua" ||
                product.category == viewModel.selectedCategoryFilter
        matchesSearch && matchesCategory
    }

    val categories = listOf("Semua", "Makanan", "Minuman", "Snack", "Lainnya")

    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = if (cartItemCount > 0) 80.dp else 0.dp)
        ) {
            // Header Search & Filters
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                colors = CardDefaults.cardColors(containerColor = com.example.ui.theme.CosmicCard.copy(alpha = 0.6f)),
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Kasir Penjualan",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    // Top Row: Search input & Barcode Scanner Button
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = viewModel.searchQuery,
                            onValueChange = { viewModel.searchQuery = it },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("search_input"),
                            shape = RoundedCornerShape(16.dp),
                            placeholder = { Text("Cari produk atau SKU...", color = Color.White.copy(alpha = 0.4f)) },
                            leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Cari", tint = com.example.ui.theme.CosmicCyan) },
                            trailingIcon = {
                                if (viewModel.searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { viewModel.searchQuery = "" }) {
                                        Icon(Icons.Default.Close, contentDescription = "Clear", tint = Color.White)
                                    }
                                }
                            },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = Color.Transparent,
                                unfocusedContainerColor = Color.Transparent,
                                focusedBorderColor = com.example.ui.theme.CosmicCyan,
                                unfocusedBorderColor = Color.White.copy(alpha = 0.2f),
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White
                            )
                        )

                        // Barcode Scanner Button (disamping searchbox)
                        Box(
                            modifier = Modifier
                                .size(52.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(
                                    androidx.compose.ui.graphics.Brush.linearGradient(
                                        colors = listOf(
                                            com.example.ui.theme.CosmicCyan,
                                            com.example.ui.theme.CosmicBlue
                                        )
                                    )
                                )
                                .clickable {
                                    viewModel.barcodeScannerMessage = null
                                    scanner.startScan()
                                        .addOnSuccessListener { barcode ->
                                            val rawValue = barcode.rawValue
                                            if (!rawValue.isNullOrBlank()) {
                                                val success = viewModel.scanSku(rawValue)
                                                if (success) {
                                                    Toast.makeText(context, "Berhasil scan SKU: $rawValue", Toast.LENGTH_SHORT).show()
                                                } else {
                                                    Toast.makeText(context, viewModel.barcodeScannerMessage ?: "Gagal memindai SKU", Toast.LENGTH_LONG).show()
                                                }
                                            }
                                        }
                                        .addOnFailureListener { e ->
                                            viewModel.showBarcodeScanner = true
                                            Toast.makeText(context, "Masukkan SKU secara manual", Toast.LENGTH_SHORT).show()
                                        }
                                }
                                .testTag("barcode_scanner_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.QrCodeScanner,
                                contentDescription = "Scan Barcode",
                                tint = Color.White,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Bottom Row (dibawah searchbox): Photo Search & Voice Search Buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // 1. Camera Search AI Button
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { cameraSearchLauncher.launch(null) }
                                .testTag("camera_search_button"),
                            color = com.example.ui.theme.CosmicPurple.copy(alpha = 0.25f),
                            border = BorderStroke(1.dp, com.example.ui.theme.CosmicPurple.copy(alpha = 0.5f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 10.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (viewModel.isPhotoSearching) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        color = com.example.ui.theme.CosmicCyan,
                                        strokeWidth = 2.dp
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Analisis...", fontSize = 12.sp, color = Color.White, fontWeight = FontWeight.Bold)
                                } else {
                                    Icon(
                                        imageVector = Icons.Default.PhotoCamera,
                                        contentDescription = "Pencarian Kamera AI",
                                        tint = com.example.ui.theme.CosmicCyan,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Cari via Kamera AI", fontSize = 12.sp, color = Color.White, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }

                        // 2. Voice Search Button
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                                        putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale("id", "ID"))
                                        putExtra(RecognizerIntent.EXTRA_PROMPT, "Sebutkan nama produk...")
                                    }
                                    try {
                                        speechRecognizerLauncher.launch(intent)
                                    } catch (e: Exception) {
                                        Toast.makeText(context, "Voice Search tidak tersedia", Toast.LENGTH_SHORT).show()
                                    }
                                }
                                .testTag("voice_search_button"),
                            color = com.example.ui.theme.CosmicOrange.copy(alpha = 0.25f),
                            border = BorderStroke(1.dp, com.example.ui.theme.CosmicOrange.copy(alpha = 0.5f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 10.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Mic,
                                    contentDescription = "Voice Search",
                                    tint = com.example.ui.theme.CosmicOrange,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Cari via Suara", fontSize = 12.sp, color = Color.White, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }

                    // Status Message for Photo Search / AI
                    val statusMsg = viewModel.photoSearchStatusMessage
                    if (viewModel.isPhotoSearching || !statusMsg.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = com.example.ui.theme.CosmicPurple.copy(alpha = 0.2f),
                            border = BorderStroke(1.dp, com.example.ui.theme.CosmicPurple.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    if (viewModel.isPhotoSearching) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(14.dp),
                                            color = com.example.ui.theme.CosmicCyan,
                                            strokeWidth = 2.dp
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Default.AutoAwesome,
                                            contentDescription = null,
                                            tint = com.example.ui.theme.CosmicCyan,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                    Text(
                                        text = statusMsg ?: "Menganalisis foto via AI...",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        fontSize = 11.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (!viewModel.isPhotoSearching) {
                                    IconButton(
                                        onClick = { viewModel.photoSearchStatusMessage = null },
                                        modifier = Modifier.size(20.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = "Hapus",
                                            tint = Color.White.copy(alpha = 0.6f),
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Categories Selector
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(horizontal = 2.dp)
                    ) {
                        items(categories) { category ->
                            val isSelected = viewModel.selectedCategoryFilter == category
                            FilterChip(
                                selected = isSelected,
                                onClick = { viewModel.selectedCategoryFilter = category },
                                label = { Text(category, fontWeight = FontWeight.Bold) },
                                shape = RoundedCornerShape(12.dp),
                                leadingIcon = if (isSelected) {
                                    { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                } else null,
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = isSelected,
                                    borderColor = Color.White.copy(alpha = 0.15f),
                                    selectedBorderColor = com.example.ui.theme.CosmicCyan
                                ),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = com.example.ui.theme.CosmicCyan,
                                    selectedLabelColor = Color(0xFF0C0D19),
                                    selectedLeadingIconColor = Color(0xFF0C0D19),
                                    containerColor = com.example.ui.theme.CosmicSurfaceVariant,
                                    labelColor = Color.White.copy(alpha = 0.7f)
                                )
                            )
                        }
                    }
                }
            }

            // Products Grid
            if (filteredProducts.isEmpty()) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Inbox,
                        contentDescription = "Produk Kosong",
                        modifier = Modifier.size(64.dp),
                        tint = MaterialTheme.colorScheme.outline
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "Tidak ada produk ditemukan",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Tambahkan produk baru di tab 'Produk' atau ubah filter pencarian Anda.",
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.outline
                    )
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 150.dp),
                    contentPadding = PaddingValues(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    items(filteredProducts) { product ->
                        ProductGridItem(
                            product = product,
                            quantityInCart = cart[product] ?: 0,
                            onAdd = { viewModel.addToCart(product) },
                            onRemove = { viewModel.removeFromCart(product) }
                        )
                    }
                }
            }
        }

        // Floating Cart Summary Bar
        AnimatedVisibility(
            visible = cartItemCount > 0,
            enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
                    .height(64.dp)
                    .clickable { viewModel.startCheckout() }
                    .testTag("floating_cart_bar"),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
                shape = RoundedCornerShape(32.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 24.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .background(MaterialTheme.colorScheme.primary, shape = CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = cartItemCount.toString(),
                                color = MaterialTheme.colorScheme.onPrimary,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Keranjang Belanja",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f)
                            )
                            Text(
                                text = cartTotal.toRupiah(),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "Bayar",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.Default.ArrowForward,
                            contentDescription = "Buka Keranjang",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        // Cart Detail Bottom Sheet
        if (showCartSheet) {
            ModalBottomSheet(
                onDismissRequest = { showCartSheet = false },
                sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
            ) {
                CartSheetContent(
                    viewModel = viewModel,
                    cart = cart,
                    cartTotal = cartTotal,
                    onCheckout = {
                        showCartSheet = false
                        viewModel.startCheckout()
                    },
                    onClose = { showCartSheet = false }
                )
            }
        }

        // Checkout Input Form Dialog
        if (viewModel.showCheckoutDialog) {
            CheckoutDialog(viewModel = viewModel, cartTotal = cartTotal)
        }

        // Receipt Printable Invoice Dialog
        if (viewModel.showReceiptDialog) {
            ReceiptDialog(viewModel = viewModel)
        }

        // Barcode Scanner Dialog
        if (viewModel.showBarcodeScanner) {
            BarcodeScannerDialog(viewModel = viewModel)
        }
    }
}

@Composable
fun ProductGridItem(
    product: Product,
    quantityInCart: Int,
    onAdd: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier
) {
    val outOfStock = product.stock <= 0
    val isSelected = quantityInCart > 0
    var isFavorite by remember { mutableStateOf(false) }

    // Choose icon based on category to represent the item beautifully
    val categoryIcon = when (product.category.lowercase()) {
        "makanan" -> Icons.Default.Fastfood
        "minuman" -> Icons.Default.LocalCafe
        "snack" -> Icons.Default.Fastfood
        else -> Icons.Default.Category
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("product_card_${product.id}")
            .clickable(enabled = !outOfStock) { onAdd() },
        colors = CardDefaults.cardColors(
            containerColor = com.example.ui.theme.CosmicCard.copy(alpha = 0.85f),
            disabledContainerColor = com.example.ui.theme.CosmicCard.copy(alpha = 0.2f)
        ),
        border = if (isSelected) {
            RowBorder(1.5.dp, com.example.ui.theme.CosmicCyan)
        } else {
            RowBorder(1.dp, Color.White.copy(alpha = 0.1f))
        },
        shape = RoundedCornerShape(24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp)
        ) {
            // Lighter grey/cream container exactly like the mockup shoe image area
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color(0xFFEEEEF2)),
                contentAlignment = Alignment.Center
            ) {
                if (!product.imageUri.isNullOrBlank()) {
                    AsyncImage(
                        model = product.imageUri,
                        contentDescription = product.name,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = androidx.compose.ui.layout.ContentScale.Crop
                    )
                } else {
                    // Large styled category/product placeholder icon
                    Icon(
                        imageVector = categoryIcon,
                        contentDescription = product.category,
                        tint = Color(0xFF1E213E),
                        modifier = Modifier.size(48.dp)
                    )
                }

                // Top Left: Cart Quantity Badge if selected
                if (isSelected) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp)
                            .background(com.example.ui.theme.CosmicCyan, shape = RoundedCornerShape(8.dp))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "${quantityInCart}x",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Black,
                            color = Color(0xFF0C0D19)
                        )
                    }
                }

                // Top Right: Circular Dark Favorite Button (like the heart contour button)
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                        .size(32.dp)
                        .background(Color(0xFF0C0D19).copy(alpha = 0.7f), shape = CircleShape)
                        .clickable { isFavorite = !isFavorite },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        contentDescription = "Favorit",
                        tint = if (isFavorite) Color.Red else Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Name (Like "Air Force 1 Low Supr...")
            Text(
                text = product.name,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = if (outOfStock) Color.White.copy(alpha = 0.4f) else Color.White
            )

            // Category (Like "Nike" subtitle)
            Text(
                text = product.category,
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.5f),
                fontWeight = FontWeight.Medium
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Bottom row: Price and white action button
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Price & Stock
                Column {
                    Text(
                        text = product.price.toRupiah(),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Black,
                        color = Color.White,
                        fontSize = 14.sp
                    )
                    Text(
                        text = if (outOfStock) "Habis" else "Stok: ${product.stock - quantityInCart}",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (outOfStock) com.example.ui.theme.CosmicMagenta
                        else if (product.stock - quantityInCart <= 5) com.example.ui.theme.CosmicMagenta
                        else Color.White.copy(alpha = 0.4f),
                        fontWeight = FontWeight.Bold
                    )
                }

                // Plus or increment controls
                if (isSelected) {
                    // Sleek white capsule with black controls
                    Row(
                        modifier = Modifier
                            .height(36.dp)
                            .background(Color.White, shape = RoundedCornerShape(18.dp))
                            .padding(horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        IconButton(
                            onClick = onRemove,
                            modifier = Modifier.size(26.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Remove,
                                contentDescription = "Kurang",
                                modifier = Modifier.size(14.dp),
                                tint = Color.Black
                            )
                        }

                        Text(
                            text = quantityInCart.toString(),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.Black
                        )

                        IconButton(
                            onClick = onAdd,
                            enabled = quantityInCart < product.stock,
                            modifier = Modifier.size(26.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = "Tambah",
                                modifier = Modifier.size(14.dp),
                                tint = if (quantityInCart < product.stock) Color.Black else Color.Black.copy(alpha = 0.3f)
                            )
                        }
                    }
                } else {
                    // White circular button with shopping bag exactly like the mockup image
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .background(
                                color = if (outOfStock) Color.White.copy(alpha = 0.3f) else Color.White,
                                shape = CircleShape
                            )
                            .clickable(enabled = !outOfStock) { onAdd() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.ShoppingBag,
                            contentDescription = "Tambah Ke Keranjang",
                            modifier = Modifier.size(18.dp),
                            tint = Color.Black
                        )
                    }
                }
            }
        }
    }
}

// Helper to make borders easy on Compose cards
@Composable
fun RowBorder(width: androidx.compose.ui.unit.Dp, color: Color) =
    androidx.compose.foundation.BorderStroke(width, color)

@Composable
fun CartSheetContent(
    viewModel: SalesViewModel,
    cart: Map<Product, Int>,
    cartTotal: Double,
    onCheckout: () -> Unit,
    onClose: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .fillMaxHeight(0.85f)
            .padding(horizontal = 24.dp)
    ) {
        // Sheet Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.ShoppingCart, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Keranjang Penjualan",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            }
            IconButton(
                onClick = { viewModel.clearCart() }
            ) {
                Icon(Icons.Default.DeleteSweep, contentDescription = "Kosongkan Keranjang", tint = MaterialTheme.colorScheme.error)
            }
        }

        HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))

        // Cart items list
        androidx.compose.foundation.lazy.LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(cart.entries.toList()) { (product, quantity) ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f), RoundedCornerShape(12.dp))
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = product.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "${product.price.toRupiah()} x $quantity",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.outline
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        IconButton(
                            onClick = { viewModel.removeFromCart(product) },
                            modifier = Modifier
                                .size(32.dp)
                                .background(MaterialTheme.colorScheme.secondaryContainer, shape = CircleShape)
                        ) {
                            Icon(Icons.Default.Remove, contentDescription = "Kurang", modifier = Modifier.size(16.dp))
                        }

                        Text(
                            text = quantity.toString(),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )

                        IconButton(
                            onClick = { viewModel.addToCart(product) },
                            enabled = quantity < product.stock,
                            modifier = Modifier
                                .size(32.dp)
                                .background(
                                    color = if (quantity < product.stock) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.outlineVariant,
                                    shape = CircleShape
                                )
                        ) {
                            Icon(Icons.Default.Add, contentDescription = "Tambah", modifier = Modifier.size(16.dp))
                        }

                        Spacer(modifier = Modifier.width(4.dp))

                        IconButton(
                            onClick = { viewModel.deleteFromCart(product) }
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = "Hapus", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Total details
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Subtotal",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = cartTotal.toRupiah(),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Actions
        Button(
            onClick = onCheckout,
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .testTag("checkout_button")
                .navigationBarsPadding(),
            shape = RoundedCornerShape(28.dp)
        ) {
            Icon(Icons.Default.Payment, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Proses Pembayaran",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CheckoutDialog(
    viewModel: SalesViewModel,
    cartTotal: Double
) {
    val discount = viewModel.checkoutDiscountInput.toDoubleOrNull() ?: 0.0
    val finalTotal = (cartTotal - discount).coerceAtLeast(0.0)
    val cashPaid = viewModel.checkoutCashPaidInput.toDoubleOrNull() ?: 0.0
    val change = if (cashPaid >= finalTotal) cashPaid - finalTotal else 0.0
    val cart by viewModel.cart.collectAsState()

    AlertDialog(
        onDismissRequest = { viewModel.showCheckoutDialog = false },
        title = {
            Text(
                text = "Pembayaran Satu Langkah",
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(top = 8.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Cart Items Section
                if (cart.isNotEmpty()) {
                    Text(
                        text = "Review & Sesuaikan Belanjaan",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f), RoundedCornerShape(12.dp))
                            .padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        cart.entries.forEach { (product, quantity) ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(8.dp))
                                    .padding(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = product.name,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${product.price.toRupiah()} x $quantity",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.outline
                                    )
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    IconButton(
                                        onClick = { viewModel.removeFromCart(product) },
                                        modifier = Modifier.size(24.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Remove,
                                            contentDescription = "Kurang",
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }

                                    Text(
                                        text = quantity.toString(),
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Bold
                                    )

                                    IconButton(
                                        onClick = { viewModel.addToCart(product) },
                                        enabled = quantity < product.stock,
                                        modifier = Modifier.size(24.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Add,
                                            contentDescription = "Tambah",
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Divider
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                // Customer Name input
                OutlinedTextField(
                    value = viewModel.checkoutCustomerName,
                    onValueChange = { viewModel.checkoutCustomerName = it },
                    label = { Text("Nama Pelanggan (Opsional)") },
                    leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                // Discount Input
                OutlinedTextField(
                    value = viewModel.checkoutDiscountInput,
                    onValueChange = { 
                        viewModel.checkoutDiscountInput = it
                        // Recalculate cash paid if they want exact amount
                        val newDiscount = it.toDoubleOrNull() ?: 0.0
                        val newTotal = (cartTotal - newDiscount).coerceAtLeast(0.0)
                        viewModel.checkoutCashPaidInput = newTotal.toInt().toString()
                    },
                    label = { Text("Diskon/Potongan Harga (Rp)") },
                    leadingIcon = { Icon(Icons.Default.Discount, contentDescription = null) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                // Billing Card
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f))
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Total Belanja:", style = MaterialTheme.typography.bodyMedium)
                            Text(cartTotal.toRupiah(), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                        }
                        if (discount > 0) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Potongan/Diskon:", style = MaterialTheme.typography.bodyMedium)
                                Text("- ${discount.toRupiah()}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
                            }
                        }
                        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Total Tagihan:", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(finalTotal.toRupiah(), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }

                // Cash paid input
                OutlinedTextField(
                    value = viewModel.checkoutCashPaidInput,
                    onValueChange = { viewModel.checkoutCashPaidInput = it },
                    label = { Text("Uang Tunai Bayar (Rp)") },
                    leadingIcon = { Icon(Icons.Default.Money, contentDescription = null) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    isError = viewModel.checkoutMessage != null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("cash_paid_input"),
                    trailingIcon = {
                        // Quick pay suggestions
                        TextButton(
                            onClick = { viewModel.checkoutCashPaidInput = finalTotal.toInt().toString() }
                        ) {
                            Text("Uang Pas")
                        }
                    }
                )

                // Quick cash shortcuts
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val shortcuts = listOf(20000, 50000, 100000)
                    for (cash in shortcuts) {
                        if (cash >= finalTotal) {
                            ElevatedButton(
                                onClick = { viewModel.checkoutCashPaidInput = cash.toString() },
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp)
                            ) {
                                Text(cash.toDouble().toRupiah(), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                // Change display
                if (cashPaid >= finalTotal && finalTotal > 0) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFE8F5E9)) // light green
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Uang Kembali:", style = MaterialTheme.typography.bodyMedium, color = Color(0xFF2E7D32), fontWeight = FontWeight.Bold)
                            Text(change.toRupiah(), style = MaterialTheme.typography.titleLarge, color = Color(0xFF2E7D32), fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }

                // Error message
                viewModel.checkoutMessage?.let { msg ->
                    Text(
                        text = msg,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { viewModel.executeCheckout() },
                enabled = cashPaid >= finalTotal && finalTotal > 0,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("confirm_checkout_button")
            ) {
                Text("Selesaikan Transaksi", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(
                onClick = { viewModel.showCheckoutDialog = false },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Batal")
            }
        }
    )
}

private data class ConfettiParticle(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    var color: Color,
    var size: Float,
    var alpha: Float
)

@Composable
fun ConfettiBurstCanvas(modifier: Modifier = Modifier) {
    val particles = remember {
        val colors = listOf(
            Color(0xFF4CAF50), Color(0xFF2196F3), Color(0xFFFF9800),
            Color(0xFFE91E63), Color(0xFF00BCD4), Color(0xFFFFEB3B)
        )
        List(30) {
            val angle = Random.nextFloat() * 2f * Math.PI.toFloat()
            val speed = Random.nextFloat() * 6f + 2f
            ConfettiParticle(
                x = 0.5f,
                y = 0.4f,
                vx = kotlin.math.cos(angle.toDouble()).toFloat() * speed,
                vy = kotlin.math.sin(angle.toDouble()).toFloat() * speed - 1.5f,
                color = colors[Random.nextInt(colors.size)],
                size = Random.nextFloat() * 8f + 5f,
                alpha = 1f
            )
        }
    }

    var frame by remember { mutableStateOf(0) }
    LaunchedEffect(Unit) {
        val startTime = System.currentTimeMillis()
        while (System.currentTimeMillis() - startTime < 1800) {
            withFrameNanos {
                frame++
                particles.forEach { p ->
                    p.x += p.vx * 0.002f
                    p.y += p.vy * 0.002f
                    p.vy += 0.12f
                    p.alpha = (p.alpha - 0.015f).coerceAtLeast(0f)
                }
            }
        }
    }

    androidx.compose.foundation.Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        particles.forEach { p ->
            if (p.alpha > 0f) {
                drawCircle(
                    color = p.color.copy(alpha = p.alpha),
                    radius = p.size,
                    center = Offset(p.x * w, p.y * h)
                )
            }
        }
    }
}

@Composable
fun ReceiptDialog(
    viewModel: SalesViewModel
) {
    val receipt = viewModel.lastCreatedReceipt ?: return

    // Scale animation for success icon with bouncy spring
    val iconScale = remember { Animatable(0f) }
    LaunchedEffect(receipt.transaction.id) {
        iconScale.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessLow
            )
        )
    }

    // Receipt paper slide-down print animation
    val paperOffsetY = remember { Animatable(-35f) }
    val paperAlpha = remember { Animatable(0f) }
    LaunchedEffect(receipt.transaction.id) {
        paperOffsetY.animateTo(0f, animationSpec = tween(500, easing = FastOutSlowInEasing))
    }
    LaunchedEffect(receipt.transaction.id) {
        paperAlpha.animateTo(1f, animationSpec = tween(400))
    }

    // Animated change counter
    val animatedChange by animateFloatAsState(
        targetValue = receipt.transaction.changeAmount.toFloat(),
        animationSpec = tween(durationMillis = 800, easing = FastOutSlowInEasing),
        label = "change_counter"
    )

    AlertDialog(
        onDismissRequest = { viewModel.showReceiptDialog = false },
        title = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(95.dp),
                contentAlignment = Alignment.Center
            ) {
                // Confetti particle burst
                ConfettiBurstCanvas(modifier = Modifier.fillMaxSize())

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        // Pulsing outer ring
                        val infiniteTransition = rememberInfiniteTransition(label = "pulse")
                        val pulseScale by infiniteTransition.animateFloat(
                            initialValue = 1f,
                            targetValue = 1.25f,
                            animationSpec = infiniteRepeatable(
                                animation = tween(1000, easing = FastOutSlowInEasing),
                                repeatMode = RepeatMode.Reverse
                            ),
                            label = "pulse_scale"
                        )
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .scale(pulseScale)
                                .background(Color(0xFF4CAF50).copy(alpha = 0.2f), CircleShape)
                        )

                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = "Sukses",
                            tint = Color(0xFF2E7D32),
                            modifier = Modifier
                                .size(52.dp)
                                .scale(iconScale.value)
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Transaksi Berhasil!",
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFF2E7D32),
                        style = MaterialTheme.typography.titleLarge
                    )
                }
            }
        },
        text = {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        translationY = paperOffsetY.value
                        alpha = paperAlpha.value
                    }
                    .padding(top = 4.dp),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                border = RowBorder(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Receipt Header/Brand
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = viewModel.storeName.uppercase(),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(
                            text = viewModel.storeAddress,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.outline,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(
                            text = "Telp: ${viewModel.storePhone}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.outline,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    // Invoice number & date
                    val sdf = SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale.getDefault())
                    val dateStr = sdf.format(Date(receipt.transaction.timestamp))

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Tanggal:", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
                        Text(dateStr, style = MaterialTheme.typography.bodySmall)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Pelanggan:", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
                        Text(receipt.transaction.customerName, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                    // Items
                    for (item in receipt.items) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.productName, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                                Text("${item.quantity} x ${item.productPrice.toRupiah()}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
                            }
                            Text((item.quantity * item.productPrice).toRupiah(), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        }
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                    // Totals
                    val subtotal = receipt.items.sumOf { it.productPrice * it.quantity }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Subtotal", style = MaterialTheme.typography.bodyMedium)
                        Text(subtotal.toRupiah(), style = MaterialTheme.typography.bodyMedium)
                    }
                    if (receipt.transaction.discountAmount > 0) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Diskon", style = MaterialTheme.typography.bodyMedium)
                            Text("- ${receipt.transaction.discountAmount.toRupiah()}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Total Tagihan", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(receipt.transaction.totalAmount.toRupiah(), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                    // Pay info
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Tunai Bayar", style = MaterialTheme.typography.bodySmall)
                        Text(receipt.transaction.cashPaid.toRupiah(), style = MaterialTheme.typography.bodySmall)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Kembalian", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                        Text(animatedChange.toDouble().toRupiah(), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold, color = Color(0xFF2E7D32))
                    }

                    Text(
                        text = "Terima Kasih Atas Kunjungan Anda!",
                        style = MaterialTheme.typography.bodySmall,
                        textAlign = TextAlign.Center,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.outline,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp)
                    )
                }
            }
        },
        confirmButton = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { viewModel.openThermalPrinter(receipt) },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.Print,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Print Thermal", style = MaterialTheme.typography.labelLarge)
                }
                Button(
                    onClick = { viewModel.showReceiptDialog = false },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Selesai")
                }
            }
        }
    )
}

@Composable
fun BarcodeScannerDialog(viewModel: SalesViewModel) {
    val context = LocalContext.current
    val scanner = remember { GmsBarcodeScanning.getClient(context) }
    var manualSkuInput by remember { mutableStateOf("") }
    val products by viewModel.products.collectAsState()

    // Filter products that actually have SKUs to show under Simulation Quick Select
    val productsWithSku = remember(products) {
        products.filter { !it.sku.isNullOrBlank() }
    }

    AlertDialog(
        onDismissRequest = { viewModel.showBarcodeScanner = false },
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.QrCodeScanner,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Barcode Scanner POS",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Animated Scanner Viewfinder Box
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                        .background(Color.Black, shape = RoundedCornerShape(12.dp))
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                            viewModel.barcodeScannerMessage = null
                            scanner.startScan()
                                .addOnSuccessListener { barcode ->
                                    val rawValue = barcode.rawValue
                                    if (!rawValue.isNullOrBlank()) {
                                        val success = viewModel.scanSku(rawValue)
                                        if (success) {
                                            Toast.makeText(context, "Berhasil scan SKU: $rawValue", Toast.LENGTH_SHORT).show()
                                        } else {
                                            Toast.makeText(context, viewModel.barcodeScannerMessage ?: "Gagal memindai SKU", Toast.LENGTH_LONG).show()
                                        }
                                    }
                                }
                                .addOnFailureListener { e ->
                                    Toast.makeText(context, "Scanning failed: ${e.message}", Toast.LENGTH_SHORT).show()
                                }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    // Scanning laser lines simulation
                    val infiniteTransition = rememberInfiniteTransition(label = "laser")
                    val laserOffset by infiniteTransition.animateFloat(
                        initialValue = 0.1f,
                        targetValue = 0.9f,
                        animationSpec = infiniteRepeatable(
                            animation = tween(2000, easing = LinearEasing),
                            repeatMode = RepeatMode.Reverse
                        ),
                        label = "laserOffset"
                    )

                    // Target scanner frame
                    Box(
                        modifier = Modifier
                            .size(width = 240.dp, height = 120.dp)
                            .background(Color.Transparent)
                    ) {
                        // Four corner design
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                // Top Left Corner
                                Box(modifier = Modifier.size(20.dp).background(Color.Transparent)) {
                                    Box(modifier = Modifier.size(16.dp, 3.dp).background(Color.Green).align(Alignment.TopStart))
                                    Box(modifier = Modifier.size(3.dp, 16.dp).background(Color.Green).align(Alignment.TopStart))
                                }
                                // Top Right Corner
                                Box(modifier = Modifier.size(20.dp).background(Color.Transparent)) {
                                    Box(modifier = Modifier.size(16.dp, 3.dp).background(Color.Green).align(Alignment.TopEnd))
                                    Box(modifier = Modifier.size(3.dp, 16.dp).background(Color.Green).align(Alignment.TopEnd))
                                }
                            }

                            // Simulated barcode graphic lines
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(40.dp)
                                    .padding(horizontal = 24.dp)
                                    .align(Alignment.CenterHorizontally),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val barcodeLines = listOf(3, 1, 4, 2, 1, 3, 2, 4, 1, 3, 2, 1, 4, 2)
                                barcodeLines.forEach { width ->
                                    Spacer(modifier = Modifier.width(width.dp).fillMaxHeight().background(Color.White.copy(alpha = 0.8f)))
                                    Spacer(modifier = Modifier.width(2.dp))
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                // Bottom Left Corner
                                Box(modifier = Modifier.size(20.dp).background(Color.Transparent)) {
                                    Box(modifier = Modifier.size(16.dp, 3.dp).background(Color.Green).align(Alignment.BottomStart))
                                    Box(modifier = Modifier.size(3.dp, 16.dp).background(Color.Green).align(Alignment.BottomStart))
                                }
                                // Bottom Right Corner
                                Box(modifier = Modifier.size(20.dp).background(Color.Transparent)) {
                                    Box(modifier = Modifier.size(16.dp, 3.dp).background(Color.Green).align(Alignment.BottomEnd))
                                    Box(modifier = Modifier.size(3.dp, 16.dp).background(Color.Green).align(Alignment.BottomEnd))
                                }
                            }
                        }

                        // Moving Laser line
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .fillMaxHeight(laserOffset)
                                .background(Color.Transparent)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(2.dp)
                                    .background(Color.Red)
                                    .align(Alignment.BottomCenter)
                            )
                        }
                    }

                    Text(
                        text = "TAP UNTUK SCAN DENGAN KAMERA",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.LightGray.copy(alpha = 0.9f),
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 8.dp)
                    )
                }

                // Feedback Message (Error / Success)
                viewModel.barcodeScannerMessage?.let { msg ->
                    val isSuccess = msg.startsWith("Berhasil")
                    Surface(
                        color = if (isSuccess) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = if (isSuccess) Icons.Default.CheckCircle else Icons.Default.Error,
                                contentDescription = null,
                                tint = if (isSuccess) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                            )
                            Text(
                                text = msg,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (isSuccess) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onErrorContainer,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }

                // Manual Input
                OutlinedTextField(
                    value = manualSkuInput,
                    onValueChange = { manualSkuInput = it },
                    label = { Text("Ketik Kode SKU") },
                    placeholder = { Text("Contoh: MIN-001") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                    modifier = Modifier.fillMaxWidth().testTag("scanner_manual_input"),
                    trailingIcon = {
                        IconButton(
                            onClick = {
                                if (manualSkuInput.isNotBlank()) {
                                    viewModel.scanSku(manualSkuInput)
                                    manualSkuInput = ""
                                }
                            }
                        ) {
                            Icon(Icons.Default.ArrowForward, contentDescription = "Scan")
                        }
                    }
                )

                // Simulation: Tap to scan product list
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Simulasi Tap Scanner (Klik SKU untuk scan):",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.outline
                    )

                    if (productsWithSku.isEmpty()) {
                        Text(
                            text = "Tidak ada produk dengan SKU terdaftar.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.outline
                        )
                    } else {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            contentPadding = PaddingValues(vertical = 4.dp)
                        ) {
                            items(productsWithSku) { product ->
                                Surface(
                                    modifier = Modifier
                                        .clickable {
                                            viewModel.scanSku(product.sku)
                                        }
                                        .testTag("simulate_scan_${product.sku}"),
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.QrCode,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp),
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                        Column {
                                            Text(
                                                text = product.sku,
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            Text(
                                                text = product.name,
                                                style = MaterialTheme.typography.bodySmall,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { viewModel.showBarcodeScanner = false }) {
                Text("Tutup")
            }
        }
    )
}
