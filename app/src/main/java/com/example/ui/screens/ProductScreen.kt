package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.Product
import com.example.ui.SalesViewModel
import com.example.ui.theme.*
import android.widget.Toast
import androidx.compose.ui.platform.LocalContext
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.FileProvider
import android.net.Uri
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import coil.compose.AsyncImage
import android.Manifest
import android.content.Intent
import android.speech.RecognizerIntent
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProductScreen(
    viewModel: SalesViewModel,
    modifier: Modifier = Modifier
) {
    val products by viewModel.products.collectAsState()
    var showDeleteConfirmProduct by remember { mutableStateOf<Product?>(null) }

    // Search and filter states
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("Semua Kategori") }
    var selectedStatus by remember { mutableStateOf("Semua Status") }

    val context = LocalContext.current
    val speechRecognizerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == android.app.Activity.RESULT_OK) {
            val spokenText = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
            if (!spokenText.isNullOrBlank()) {
                searchQuery = spokenText
                Toast.makeText(context, "Mencari: \"$spokenText\"", Toast.LENGTH_SHORT).show()
            }
        }
    }

    // Filter products dynamically
    val filteredProducts = remember(products, searchQuery, selectedCategory, selectedStatus) {
        products.filter { product ->
            val matchesSearch = product.name.contains(searchQuery, ignoreCase = true) ||
                    product.sku.contains(searchQuery, ignoreCase = true)
            val matchesCategory = selectedCategory == "Semua Kategori" ||
                    product.category.lowercase() == selectedCategory.lowercase()
            val matchesStatus = when (selectedStatus) {
                "Semua Status" -> true
                "Aktif" -> product.stock > 0
                "Habis" -> product.stock <= 0
                "Stok Rendah" -> product.stock <= 5 && product.stock > 0
                else -> true
            }
            matchesSearch && matchesCategory && matchesStatus
        }
    }

    val totalProductsCount = products.size
    val lowStockProductsCount = products.count { it.stock <= 5 }

    Box(
        modifier = modifier
            .fillMaxSize()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Header: Title, Subtitle & Add Product Button
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Produk",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White
                    )
                    Text(
                        text = "Kelola produk toko Anda",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.6f)
                    )
                }

                // Add button top-right (solid orange rounded block to match nav selection)
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .background(CosmicOrange, shape = RoundedCornerShape(12.dp))
                        .clickable { viewModel.openAddProductDialog() }
                        .testTag("add_product_top_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "Tambah Produk",
                        tint = CosmicBackground,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            // Search Bar & Filter Button
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Cari produk...", color = Color.White.copy(alpha = 0.4f)) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = CosmicCyan) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("product_search_input"),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = CosmicCard.copy(alpha = 0.6f),
                        unfocusedContainerColor = CosmicCard.copy(alpha = 0.4f),
                        focusedBorderColor = CosmicCyan,
                        unfocusedBorderColor = CosmicCyan.copy(alpha = 0.2f),
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White
                    ),
                    singleLine = true
                )

                // Voice Search Button
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .background(CosmicCard.copy(alpha = 0.6f), shape = RoundedCornerShape(12.dp))
                        .border(1.dp, CosmicCyan.copy(alpha = 0.2f), shape = RoundedCornerShape(12.dp))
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
                        .testTag("product_voice_search_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Mic,
                        contentDescription = "Voice Search",
                        tint = CosmicCyan,
                        modifier = Modifier.size(20.dp)
                    )
                }

                // Filter icon button
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .background(CosmicCard.copy(alpha = 0.6f), shape = RoundedCornerShape(12.dp))
                        .border(1.dp, CosmicCyan.copy(alpha = 0.2f), shape = RoundedCornerShape(12.dp))
                        .clickable {
                            searchQuery = ""
                            selectedCategory = "Semua Kategori"
                            selectedStatus = "Semua Status"
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.FilterList,
                        contentDescription = "Reset Filter",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // Dropdowns row: Category & Status
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Category dropdown selector
                var categoryExpanded by remember { mutableStateOf(false) }
                Box(modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .background(CosmicCard.copy(alpha = 0.6f), shape = RoundedCornerShape(12.dp))
                            .border(1.dp, CosmicCyan.copy(alpha = 0.2f), shape = RoundedCornerShape(12.dp))
                            .clickable { categoryExpanded = true }
                            .padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = selectedCategory,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White,
                            fontWeight = FontWeight.Medium
                        )
                        Icon(
                            imageVector = Icons.Default.ArrowDropDown,
                            contentDescription = null,
                            tint = Color.White
                        )
                    }
                    DropdownMenu(
                        expanded = categoryExpanded,
                        onDismissRequest = { categoryExpanded = false },
                        modifier = Modifier.background(CosmicSurface)
                    ) {
                        val allCats = listOf("Semua Kategori", "Makanan", "Minuman", "Snack", "Lainnya")
                        allCats.forEach { cat ->
                            DropdownMenuItem(
                                text = { Text(cat, color = Color.White) },
                                onClick = {
                                    selectedCategory = cat
                                    categoryExpanded = false
                                }
                            )
                        }
                    }
                }

                // Status dropdown selector
                var statusExpanded by remember { mutableStateOf(false) }
                Box(modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .background(CosmicCard.copy(alpha = 0.6f), shape = RoundedCornerShape(12.dp))
                            .border(1.dp, CosmicCyan.copy(alpha = 0.2f), shape = RoundedCornerShape(12.dp))
                            .clickable { statusExpanded = true }
                            .padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = selectedStatus,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White,
                            fontWeight = FontWeight.Medium
                        )
                        Icon(
                            imageVector = Icons.Default.ArrowDropDown,
                            contentDescription = null,
                            tint = Color.White
                        )
                    }
                    DropdownMenu(
                        expanded = statusExpanded,
                        onDismissRequest = { statusExpanded = false },
                        modifier = Modifier.background(CosmicSurface)
                    ) {
                        val allStatuses = listOf("Semua Status", "Aktif", "Habis", "Stok Rendah")
                        allStatuses.forEach { status ->
                            DropdownMenuItem(
                                text = { Text(status, color = Color.White) },
                                onClick = {
                                    selectedStatus = status
                                    statusExpanded = false
                                }
                            )
                        }
                    }
                }
            }

            // Stat Row
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                colors = CardDefaults.cardColors(containerColor = CosmicCard.copy(alpha = 0.6f)),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, CosmicCyan.copy(alpha = 0.2f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Total Produk Area
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .background(CosmicCyan.copy(alpha = 0.15f), shape = CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.ShoppingBag,
                                contentDescription = null,
                                tint = CosmicCyan,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "Total Produk",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.6f),
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = totalProductsCount.toString(),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }

                    // Vertical Divider
                    Spacer(
                        modifier = Modifier
                            .width(1.dp)
                            .height(36.dp)
                            .background(CosmicCyan.copy(alpha = 0.2f))
                    )

                    // Stok Rendah Area
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .padding(start = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Column {
                            Text(
                                text = "Stok Rendah",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.6f),
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = lowStockProductsCount.toString(),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = CosmicOrange
                            )
                        }
                    }
                }
            }

            // Products list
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
                        imageVector = Icons.Default.Category,
                        contentDescription = "No Products",
                        modifier = Modifier.size(64.dp),
                        tint = Color.White.copy(alpha = 0.3f)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "Katalog Produk Kosong",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White
                    )
                    Text(
                        text = "Tidak ada produk yang sesuai dengan pencarian atau filter Anda.",
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center,
                        color = Color.White.copy(alpha = 0.6f)
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 80.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(filteredProducts, key = { it.id }) { product ->
                        ProductListItem(
                            product = product,
                            onEdit = { viewModel.openEditProductDialog(product) },
                            onDelete = { showDeleteConfirmProduct = product }
                        )
                    }
                }
            }
        }

        // Floating Action Button (FAB) at bottom-right corner of list
        FloatingActionButton(
            onClick = { viewModel.openAddProductDialog() },
            containerColor = CosmicOrange,
            contentColor = CosmicBackground,
            shape = CircleShape,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(20.dp)
                .testTag("fab_add_product")
        ) {
            Icon(Icons.Default.Add, contentDescription = "Tambah Produk", modifier = Modifier.size(24.dp))
        }

        // Add / Edit Product Dialog Modal
        if (viewModel.showProductDialog) {
            ProductDialog(viewModel = viewModel)
        }

        // Delete confirmation dialog
        if (showDeleteConfirmProduct != null) {
            val productToDelete = showDeleteConfirmProduct!!
            AlertDialog(
                onDismissRequest = { showDeleteConfirmProduct = null },
                title = { Text("Hapus Produk?", fontWeight = FontWeight.Bold) },
                text = {
                    Text(
                        "Apakah Anda yakin ingin menghapus '${productToDelete.name}' dari sistem? Tindakan ini tidak dapat dibatalkan."
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            viewModel.deleteProduct(productToDelete)
                            showDeleteConfirmProduct = null
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                    ) {
                        Text("Hapus", fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showDeleteConfirmProduct = null }) {
                        Text("Batal")
                    }
                }
            )
        }
    }
}

@Composable
fun ProductListItem(
    product: Product,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val lowStock = product.stock <= 5
    val outOfStock = product.stock <= 0
    var menuExpanded by remember { mutableStateOf(false) }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("product_list_item_${product.id}"),
        colors = CardDefaults.cardColors(containerColor = CosmicCard.copy(alpha = 0.6f)),
        border = BorderStroke(1.dp, CosmicCyan.copy(alpha = 0.2f)),
        shape = RoundedCornerShape(16.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Product Image (Square grey/cream background container)
            val categoryIcon = when (product.category.lowercase()) {
                "makanan" -> Icons.Default.Fastfood
                "minuman" -> Icons.Default.LocalCafe
                "snack" -> Icons.Default.Fastfood
                else -> Icons.Default.Category
            }
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(CosmicSurface),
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
                    Icon(
                        imageVector = categoryIcon,
                        contentDescription = product.category,
                        tint = CosmicCyan,
                        modifier = Modifier.size(32.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(14.dp))

            // Info column
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Status badge: "Aktif", "Habis" or "Stok Rendah"
                    val (statusText, badgeBg, badgeTxt) = when {
                        outOfStock -> Triple("Habis", CosmicMagenta.copy(alpha = 0.15f), CosmicMagenta)
                        lowStock -> Triple("Stok Rendah", CosmicOrange.copy(alpha = 0.15f), CosmicOrange)
                        else -> Triple("Aktif", CosmicGreen.copy(alpha = 0.15f), CosmicGreen)
                    }

                    Box(
                        modifier = Modifier
                            .background(badgeBg, shape = RoundedCornerShape(8.dp))
                            .padding(horizontal = 10.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = statusText,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = badgeTxt,
                            fontSize = 10.sp
                        )
                    }

                    // Category (Minuman, Makanan, etc)
                    Text(
                        text = product.category,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.6f),
                        fontWeight = FontWeight.Medium
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                // Product Name
                Text(
                    text = product.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(2.dp))

                // Price tag
                Text(
                    text = product.price.toRupiah(),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Black,
                    color = CosmicCyan
                )

                Spacer(modifier = Modifier.height(4.dp))

                // Stock Info with box/inventory icon
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Inventory,
                        contentDescription = "Stock",
                        tint = Color.White.copy(alpha = 0.5f),
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "Stok ",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.5f)
                    )
                    Text(
                        text = product.stock.toString(),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        color = when {
                            outOfStock -> CosmicMagenta
                            lowStock -> CosmicOrange
                            else -> CosmicGreen
                        }
                    )
                }
            }

            // Options Action Menu (vertical three dots)
            Box {
                IconButton(onClick = { menuExpanded = true }) {
                    Icon(
                        imageVector = Icons.Default.MoreVert,
                        contentDescription = "Menu",
                        tint = Color.White.copy(alpha = 0.6f)
                    )
                }
                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false },
                    modifier = Modifier.background(CosmicSurface)
                ) {
                    DropdownMenuItem(
                        text = { Text("Edit", color = Color.White) },
                        leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null, tint = CosmicCyan) },
                        onClick = {
                            menuExpanded = false
                            onEdit()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Hapus", color = CosmicMagenta) },
                        leadingIcon = { Icon(Icons.Default.Delete, contentDescription = null, tint = CosmicMagenta) },
                        onClick = {
                            menuExpanded = false
                            onDelete()
                        }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProductDialog(
    viewModel: SalesViewModel
) {
    val context = LocalContext.current
    val scanner = remember { GmsBarcodeScanning.getClient(context) }
    val isEditMode = viewModel.editingProduct != null
    val categories = listOf("Makanan", "Minuman", "Snack", "Lainnya")

    var tempCameraFile by remember { mutableStateOf<File?>(null) }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            val localPath = copyUriToLocalFile(context, it)
            if (localPath != null) {
                viewModel.productImageUriInput = localPath
            } else {
                Toast.makeText(context, "Gagal memproses gambar dari galeri", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success: Boolean ->
        if (success) {
            tempCameraFile?.let { file ->
                viewModel.productImageUriInput = file.absolutePath
            }
        } else {
            Toast.makeText(context, "Gagal mengambil foto", Toast.LENGTH_SHORT).show()
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            try {
                val tempFile = File(context.cacheDir, "temp_camera_${System.currentTimeMillis()}.jpg")
                tempCameraFile = tempFile
                val cameraUri = FileProvider.getUriForFile(
                    context,
                    "com.example.fileprovider",
                    tempFile
                )
                cameraLauncher.launch(cameraUri)
            } catch (e: Exception) {
                Toast.makeText(context, "Gagal menyiapkan kamera: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        } else {
            Toast.makeText(context, "Izin kamera ditolak. Tidak dapat mengambil gambar.", Toast.LENGTH_SHORT).show()
        }
    }

    val checkAndLaunchCamera = {
        val hasPermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED

        if (hasPermission) {
            try {
                val tempFile = File(context.cacheDir, "temp_camera_${System.currentTimeMillis()}.jpg")
                tempCameraFile = tempFile
                val cameraUri = FileProvider.getUriForFile(
                    context,
                    "com.example.fileprovider",
                    tempFile
                )
                cameraLauncher.launch(cameraUri)
            } catch (e: Exception) {
                Toast.makeText(context, "Gagal menyiapkan kamera: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    AlertDialog(
        onDismissRequest = { viewModel.showProductDialog = false },
        title = {
            Text(
                text = if (isEditMode) "Edit Produk" else "Tambah Produk Baru",
                fontWeight = FontWeight.Bold,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Product Image Selector Area
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Foto Produk",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.outline,
                        modifier = Modifier.align(Alignment.Start)
                    )

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(130.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                            .clickable {
                                galleryLauncher.launch("image/*")
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        if (!viewModel.productImageUriInput.isNullOrBlank()) {
                            Box(modifier = Modifier.fillMaxSize()) {
                                AsyncImage(
                                    model = viewModel.productImageUriInput,
                                    contentDescription = "Selected image",
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = androidx.compose.ui.layout.ContentScale.Crop
                                )
                                // Delete Overlay Button
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(8.dp)
                                        .size(32.dp)
                                        .background(Color.Black.copy(alpha = 0.6f), shape = CircleShape)
                                        .clickable { viewModel.productImageUriInput = null },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Delete,
                                        contentDescription = "Hapus foto",
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        } else {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AddAPhoto,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(32.dp)
                                )
                                Text(
                                    text = "Tambah Foto Produk",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.outline
                                )
                            }
                        }
                    }

                    // Camera and Gallery Actions Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { checkAndLaunchCamera() },
                            modifier = Modifier.weight(1.5f),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp)
                        ) {
                            Icon(Icons.Default.PhotoCamera, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Kamera", fontSize = 11.sp, maxLines = 1)
                        }

                        OutlinedButton(
                            onClick = { galleryLauncher.launch("image/*") },
                            modifier = Modifier.weight(1.5f),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp)
                        ) {
                            Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Galeri", fontSize = 11.sp, maxLines = 1)
                        }
                    }
                }

                // AI Auto-fill Card & Button
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = CosmicCyan.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, CosmicCyan.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AutoAwesome,
                                    contentDescription = null,
                                    tint = CosmicCyan,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Auto-Isi Data Produk AI",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White
                                )
                            }
                            Button(
                                onClick = { viewModel.autofillProductWithAi() },
                                enabled = !viewModel.isAiAutofilling,
                                colors = ButtonDefaults.buttonColors(containerColor = CosmicCyan),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.testTag("ai_autofill_button")
                            ) {
                                if (viewModel.isAiAutofilling) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(14.dp),
                                        color = CosmicBackground,
                                        strokeWidth = 2.dp
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Analisis...", fontSize = 11.sp, color = CosmicBackground, fontWeight = FontWeight.Bold)
                                } else {
                                    Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = CosmicBackground, modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Isi via AI", fontSize = 11.sp, color = CosmicBackground, fontWeight = FontWeight.ExtraBold)
                                }
                            }
                        }

                        val statusMsg = viewModel.aiAutofillStatusMessage
                        if (!statusMsg.isNullOrBlank()) {
                            Text(
                                text = statusMsg,
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 11.sp,
                                color = if (statusMsg.startsWith("✨")) CosmicGreen else if (statusMsg.startsWith("⚠️")) CosmicMagenta else Color.White.copy(alpha = 0.85f)
                            )
                        } else {
                            Text(
                                text = "Cukup scan barcode atau foto produk, AI akan otomatis mendeteksi nama, kategori, HPP & harga jual.",
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 10.sp,
                                color = Color.White.copy(alpha = 0.6f)
                            )
                        }
                    }
                }

                // Name
                OutlinedTextField(
                    value = viewModel.productNameInput,
                    onValueChange = { viewModel.productNameInput = it },
                    label = { Text("Nama Barang") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("product_name_input"),
                    leadingIcon = { Icon(Icons.Default.DriveFileRenameOutline, contentDescription = null) }
                )

                // SKU (Barcode)
                OutlinedTextField(
                    value = viewModel.productSkuInput,
                    onValueChange = { viewModel.productSkuInput = it },
                    label = { Text("SKU / Barcode (Opsional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("product_sku_input"),
                    leadingIcon = { Icon(Icons.Default.QrCode, contentDescription = null) },
                    trailingIcon = {
                        IconButton(
                            onClick = {
                                scanner.startScan()
                                    .addOnSuccessListener { barcode ->
                                        val rawValue = barcode.rawValue
                                        if (!rawValue.isNullOrBlank()) {
                                            viewModel.productSkuInput = rawValue
                                            Toast.makeText(context, "Barcode $rawValue terdeteksi. Mengambil data AI...", Toast.LENGTH_SHORT).show()
                                            viewModel.autofillProductWithAi(rawValue)
                                        }
                                    }
                                    .addOnFailureListener { e ->
                                        Toast.makeText(context, "Gagal memindai: ${e.message}", Toast.LENGTH_SHORT).show()
                                    }
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Default.QrCodeScanner,
                                contentDescription = "Scan Barcode",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Harga Beli
                    OutlinedTextField(
                        value = viewModel.productPurchasePriceInput,
                        onValueChange = { viewModel.productPurchasePriceInput = it },
                        label = { Text("Harga Beli (Rp)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("product_purchase_price_input"),
                        leadingIcon = { Icon(Icons.Default.AttachMoney, contentDescription = null) }
                    )

                    // Harga Jual
                    OutlinedTextField(
                        value = viewModel.productPriceInput,
                        onValueChange = { viewModel.productPriceInput = it },
                        label = { Text("Harga Jual (Rp)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("product_price_input"),
                        leadingIcon = { Icon(Icons.Default.AttachMoney, contentDescription = null) }
                    )
                }

                // Stock
                OutlinedTextField(
                    value = viewModel.productStockInput,
                    onValueChange = { viewModel.productStockInput = it },
                    label = { Text("Stok Barang") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("product_stock_input"),
                    leadingIcon = { Icon(Icons.Default.Inventory, contentDescription = null) }
                )

                // Category Selection Dropdown/Chips
                Column {
                    Text(
                        text = "Kategori",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.outline
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        for (cat in categories) {
                            val isSelected = viewModel.productCategoryInput == cat
                            FilterChip(
                                selected = isSelected,
                                onClick = { viewModel.productCategoryInput = cat },
                                label = { Text(cat, fontSize = 12.sp) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { viewModel.saveProduct() },
                enabled = viewModel.productNameInput.trim().isNotEmpty() &&
                        (viewModel.productPriceInput.toDoubleOrNull() ?: 0.0) >= 0.0 &&
                        (viewModel.productPurchasePriceInput.isEmpty() || (viewModel.productPurchasePriceInput.toDoubleOrNull() ?: 0.0) >= 0.0) &&
                        (viewModel.productStockInput.toIntOrNull() ?: 0) >= 0,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("save_product_button")
            ) {
                Text(if (isEditMode) "Simpan Perubahan" else "Daftarkan Produk", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(
                onClick = { viewModel.showProductDialog = false },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Batal")
            }
        }
    )
}

fun copyUriToLocalFile(context: android.content.Context, uri: Uri): String? {
    return try {
        val inputStream = context.contentResolver.openInputStream(uri) ?: return null
        val fileName = "product_${System.currentTimeMillis()}.jpg"
        val localFile = File(context.filesDir, fileName)
        val outputStream = FileOutputStream(localFile)
        inputStream.use { input ->
            outputStream.use { output ->
                input.copyTo(output)
            }
        }
        localFile.absolutePath
    } catch (e: Exception) {
        e.printStackTrace()
        null
    }
}
