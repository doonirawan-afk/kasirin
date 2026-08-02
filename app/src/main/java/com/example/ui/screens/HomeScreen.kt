package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.Product
import com.example.ui.SalesViewModel
import com.example.ui.theme.*
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun HomeScreen(
    viewModel: SalesViewModel,
    modifier: Modifier = Modifier
) {
    val products by viewModel.products.collectAsState()
    val stats by viewModel.salesStats.collectAsState(
        initial = com.example.ui.SalesStats()
    )

    // Low stock filter (threshold <= 10)
    val lowStockProducts = remember(products) {
        products.filter { it.stock <= 10 }
    }

    // Time-based Indonesian Greeting
    val greeting = remember {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        when (hour) {
            in 0..10 -> "Selamat Pagi"
            in 11..14 -> "Selamat Siang"
            in 15..18 -> "Selamat Sore"
            else -> "Selamat Malam"
        }
    }

    val currentDateStr = remember {
        val sdf = SimpleDateFormat("EEEE, dd MMMM yyyy", Locale("id", "ID"))
        sdf.format(Date())
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("home_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // 1. Hero Welcoming Header Banner (Vibrant Cosmic Gradient)
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("home_hero_card"),
                shape = RoundedCornerShape(28.dp),
                colors = CardDefaults.cardColors(containerColor = Color.Transparent)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    CosmicCyan,
                                    CosmicBlue,
                                    CosmicPurple
                                )
                            )
                        )
                        .padding(24.dp)
                ) {
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column {
                                Text(
                                    text = greeting,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White.copy(alpha = 0.9f),
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    text = viewModel.storeName,
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = Color.White,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 0.5.sp
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = Color.White.copy(alpha = 0.25f),
                                    modifier = Modifier.size(52.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.Storefront,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(26.dp)
                                        )
                                    }
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                        
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .background(Color.White.copy(alpha = 0.15f), RoundedCornerShape(50.dp))
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.CalendarToday,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = currentDateStr,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        // 2. Overview Statistics Summary Dashboard List with 7-Day Infographics
        item {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text(
                    text = "Ringkasan Toko & Infografik 7 Hari",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                    letterSpacing = 0.5.sp
                )

                val dailyList = stats.dailySalesLast7Days

                // 1. Omset Card + Infographic
                val totalRevenue7Days = remember(dailyList) { dailyList.sumOf { it.revenue } }
                val avgRevenue7Days = remember(totalRevenue7Days) { if (dailyList.isNotEmpty()) totalRevenue7Days / dailyList.size else 0.0 }

                MetricInfographicCard(
                    title = "Omset Penjualan",
                    todayLabel = "Hari Ini",
                    todayValue = stats.revenueToday.toRupiah(),
                    weeklyTotalLabel = "Total 7 Hari",
                    weeklyTotalValue = totalRevenue7Days.toRupiah(),
                    weeklyAverageValue = avgRevenue7Days.toShortRupiah(),
                    icon = Icons.Default.TrendingUp,
                    color = CosmicCyan,
                    dataList = dailyList,
                    valueExtractor = { it.revenue },
                    valueFormatter = { it.toShortRupiah() },
                    isCurrency = true,
                    testTagStr = "metric_card_omset"
                )

                // 2. Keuntungan Card + Infographic
                val totalProfit7Days = remember(dailyList) { dailyList.sumOf { it.profit } }
                val avgProfit7Days = remember(totalProfit7Days) { if (dailyList.isNotEmpty()) totalProfit7Days / dailyList.size else 0.0 }

                MetricInfographicCard(
                    title = "Keuntungan Bersih",
                    todayLabel = "Hari Ini",
                    todayValue = stats.profitToday.toRupiah(),
                    weeklyTotalLabel = "Total 7 Hari",
                    weeklyTotalValue = totalProfit7Days.toRupiah(),
                    weeklyAverageValue = avgProfit7Days.toShortRupiah(),
                    icon = Icons.Default.MonetizationOn,
                    color = CosmicGreen,
                    dataList = dailyList,
                    valueExtractor = { it.profit },
                    valueFormatter = { it.toShortRupiah() },
                    isCurrency = true,
                    testTagStr = "metric_card_keuntungan"
                )

                // 3. Transaksi Card + Infographic
                val totalTrans7Days = remember(dailyList) { dailyList.sumOf { it.transactionCount } }
                val avgTrans7Days = remember(totalTrans7Days) { if (dailyList.isNotEmpty()) totalTrans7Days.toDouble() / dailyList.size else 0.0 }

                MetricInfographicCard(
                    title = "Jumlah Transaksi",
                    todayLabel = "Hari Ini",
                    todayValue = "${stats.transactionsToday} Transaksi",
                    weeklyTotalLabel = "Total 7 Hari",
                    weeklyTotalValue = "$totalTrans7Days Trans",
                    weeklyAverageValue = String.format(Locale.getDefault(), "%.1f Trans", avgTrans7Days),
                    icon = Icons.Default.ReceiptLong,
                    color = CosmicOrange,
                    dataList = dailyList,
                    valueExtractor = { it.transactionCount.toDouble() },
                    valueFormatter = { it.toInt().toString() },
                    isCurrency = false,
                    testTagStr = "metric_card_transaksi"
                )
            }
        }

        // 3. Warning Alert Panel for Low Stock Products (Vibrant glowing alert)
        if (lowStockProducts.isNotEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.Transparent)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                brush = Brush.linearGradient(
                                    colors = listOf(
                                        CosmicOrange,
                                        CosmicYellow
                                    )
                                )
                            )
                            .padding(18.dp)
                    ) {
                        Column {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Warning,
                                    contentDescription = "Peringatan",
                                    tint = CosmicBackground,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = "Stok Menipis (${lowStockProducts.size})",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = CosmicBackground
                                )
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                contentPadding = PaddingValues(bottom = 2.dp)
                            ) {
                                items(lowStockProducts) { product ->
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = CosmicBackground.copy(alpha = 0.85f),
                                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.15f)),
                                        modifier = Modifier
                                            .width(170.dp)
                                            .clickable {
                                                viewModel.editingProduct = product
                                                viewModel.productNameInput = product.name
                                                viewModel.productPriceInput = product.price.toString()
                                                viewModel.productStockInput = product.stock.toString()
                                                viewModel.productCategoryInput = product.category
                                                viewModel.productSkuInput = product.sku ?: ""
                                                viewModel.showProductDialog = true
                                                viewModel.setTab("produk")
                                            }
                                    ) {
                                        Column(modifier = Modifier.padding(12.dp)) {
                                            Text(
                                                text = product.name,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = Color.White,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(6.dp)
                                                        .background(
                                                            if (product.stock == 0) CosmicMagenta else CosmicOrange,
                                                            CircleShape
                                                        )
                                                )
                                                Text(
                                                    text = "Tersisa: ${product.stock} Pcs",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (product.stock == 0) CosmicMagenta else CosmicOrange
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 4. Quick Shortcuts Panel (Vibrant Rounded Gradient Buttons matching the mockup)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Pintasan Aplikasi",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                    letterSpacing = 0.5.sp
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    ShortcutButton(
                        title = "Kasir POS",
                        subtitle = "Transaksi Baru",
                        icon = Icons.Default.PointOfSale,
                        backgroundBrush = Brush.linearGradient(
                            colors = listOf(
                                CosmicCyan,
                                CosmicBlue
                            )
                        ),
                        modifier = Modifier.weight(1f),
                        onClick = { viewModel.setTab("kasir") }
                    )

                    ShortcutButton(
                        title = "Kelola Stok",
                        subtitle = "Update Produk",
                        icon = Icons.Default.Inventory,
                        backgroundBrush = Brush.linearGradient(
                            colors = listOf(
                                CosmicOrange,
                                CosmicMagenta
                            )
                        ),
                        modifier = Modifier.weight(1f),
                        onClick = { viewModel.setTab("produk") }
                    )
                }

                Spacer(modifier = Modifier.height(2.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    ShortcutButton(
                        title = "Daftar Transaksi",
                        subtitle = "Riwayat Transaksi",
                        icon = Icons.Default.ReceiptLong,
                        backgroundBrush = Brush.linearGradient(
                            colors = listOf(
                                CosmicPurple,
                                CosmicBlue
                            )
                        ),
                        modifier = Modifier.weight(1f),
                        onClick = { viewModel.setTab("transaksi") }
                    )

                    ShortcutButton(
                        title = "Pengaturan",
                        subtitle = "Identitas & Printer",
                        icon = Icons.Default.Settings,
                        backgroundBrush = Brush.linearGradient(
                            colors = listOf(
                                CosmicMagenta,
                                CosmicPurple
                            )
                        ),
                        modifier = Modifier.weight(1f),
                        onClick = { viewModel.setTab("laporan") }
                    )
                }
            }
        }

        // 5. Best Selling Products (Produk Terlaris) Section
        item {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Whatshot,
                        contentDescription = "Terlaris",
                        tint = CosmicOrange,
                        modifier = Modifier.size(24.dp)
                    )
                    Text(
                        text = "Urutan Produk Terlaris",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                        letterSpacing = 0.5.sp
                    )
                }

                if (stats.topProducts.isEmpty()) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = CosmicCard.copy(alpha = 0.6f)),
                        shape = RoundedCornerShape(20.dp),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.1f))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.TrendingUp,
                                contentDescription = null,
                                tint = Color.White.copy(alpha = 0.3f),
                                modifier = Modifier.size(40.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Belum Ada Data Penjualan",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White.copy(alpha = 0.8f)
                            )
                            Text(
                                text = "Lakukan transaksi penjualan di kasir untuk melihat produk terlaris Anda.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.5f),
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                } else {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = CosmicCard.copy(alpha = 0.6f)),
                        shape = RoundedCornerShape(24.dp),
                        border = BorderStroke(1.dp, CosmicCyan.copy(alpha = 0.2f))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            stats.topProducts.take(5).forEachIndexed { index, topProd ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    // Rank Number Badge
                                    val rank = index + 1
                                    val badgeColor = when (rank) {
                                        1 -> Color(0xFFFFD700) // Gold
                                        2 -> Color(0xFFC0C0C0) // Silver
                                        3 -> Color(0xFFCD7F32) // Bronze
                                        else -> Color.White.copy(alpha = 0.2f)
                                    }
                                    val textColor = when (rank) {
                                        1, 2, 3 -> CosmicBackground
                                        else -> Color.White
                                    }

                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .background(badgeColor, CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = rank.toString(),
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Black,
                                            color = textColor
                                        )
                                    }

                                    Spacer(modifier = Modifier.width(12.dp))

                                    // Product Name
                                    Text(
                                        text = topProd.name,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        modifier = Modifier.weight(1f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )

                                    // Total Sold Badge
                                    Box(
                                        modifier = Modifier
                                            .background(
                                                color = CosmicCyan.copy(alpha = 0.15f),
                                                shape = RoundedCornerShape(8.dp)
                                            )
                                            .padding(horizontal = 10.dp, vertical = 4.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Check,
                                                contentDescription = null,
                                                tint = CosmicCyan,
                                                modifier = Modifier.size(12.dp)
                                            )
                                            Text(
                                                text = "${topProd.quantity} Terjual",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = CosmicCyan
                                            )
                                        }
                                    }
                                }
                                if (index < stats.topProducts.take(5).size - 1) {
                                    HorizontalDivider(
                                        modifier = Modifier.padding(vertical = 4.dp),
                                        color = Color.White.copy(alpha = 0.08f)
                                    )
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
fun ShortcutButton(
    title: String,
    subtitle: String,
    icon: ImageVector,
    backgroundBrush: Brush,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .height(115.dp)
            .clickable { onClick() },
        shape = RoundedCornerShape(26.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(backgroundBrush)
                .padding(16.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.22f),
                    modifier = Modifier.size(38.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = title,
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Column {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                        fontSize = 15.sp,
                        letterSpacing = 0.2.sp
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.85f),
                        fontWeight = FontWeight.Medium,
                        fontSize = 11.sp
                    )
                }
            }
        }
    }
}

@Composable
fun MetricInfographicCard(
    title: String,
    todayLabel: String,
    todayValue: String,
    weeklyTotalLabel: String,
    weeklyTotalValue: String,
    weeklyAverageValue: String,
    icon: ImageVector,
    color: Color,
    dataList: List<com.example.ui.DailySales>,
    valueExtractor: (com.example.ui.DailySales) -> Double,
    valueFormatter: (Double) -> String,
    isCurrency: Boolean = true,
    testTagStr: String
) {
    var selectedBarIndex by remember { mutableStateOf<Int?>(null) }
    val maxValue = remember(dataList) {
        val max = dataList.maxOfOrNull { valueExtractor(it) } ?: 0.0
        if (max > 0.0) max else 1.0
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTagStr),
        colors = CardDefaults.cardColors(containerColor = CosmicCard.copy(alpha = 0.75f)),
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.dp, color.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Card Header: Icon, Title, Today Value, and Weekly Badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = color.copy(alpha = 0.15f),
                        modifier = Modifier.size(42.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = color,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    Column {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "$todayLabel:",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.6f)
                            )
                            Text(
                                text = todayValue,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = color
                            )
                        }
                    }
                }

                // Weekly total badge
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = color.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, color.copy(alpha = 0.25f))
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalAlignment = Alignment.End
                    ) {
                        Text(
                            text = weeklyTotalLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.6f),
                            fontSize = 10.sp
                        )
                        Text(
                            text = weeklyTotalValue,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
            }

            HorizontalDivider(color = Color.White.copy(alpha = 0.08f))

            // Infographic Chart Subheader
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.BarChart,
                        contentDescription = null,
                        tint = color.copy(alpha = 0.8f),
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "INFOGRAFIK TREN 7 HARI",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White.copy(alpha = 0.7f),
                        letterSpacing = 0.8.sp,
                        fontSize = 10.sp
                    )
                }
                Text(
                    text = "Rata-rata: $weeklyAverageValue",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.6f),
                    fontSize = 10.sp
                )
            }

            // Infographic 7-Day Bar Chart
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(115.dp)
                    .background(Color.Black.copy(alpha = 0.25f), RoundedCornerShape(14.dp))
                    .padding(horizontal = 8.dp, vertical = 8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.Bottom
                ) {
                    dataList.forEachIndexed { index, daily ->
                        val valDouble = valueExtractor(daily)
                        val fraction = (valDouble / maxValue).toFloat().coerceIn(0.06f, 1f)
                        val isSelected = selectedBarIndex == index
                        val dayLabelStr = daily.dateLabel.split(",").firstOrNull()?.trim() ?: daily.dateLabel

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Bottom,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clickable {
                                    selectedBarIndex = if (selectedBarIndex == index) null else index
                                }
                        ) {
                            // Value text at top of bar
                            Text(
                                text = if (valDouble > 0) valueFormatter(valDouble) else "-",
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 9.sp,
                                fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium,
                                color = if (isSelected) color else Color.White.copy(alpha = 0.7f),
                                maxLines = 1,
                                overflow = TextOverflow.Clip
                            )
                            Spacer(modifier = Modifier.height(3.dp))

                            // Vertical bar with gradient & rounded top
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(0.6f)
                                    .fillMaxHeight(fraction * 0.66f)
                                    .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp))
                                    .background(
                                        brush = Brush.verticalGradient(
                                            colors = if (isSelected) {
                                                listOf(Color.White, color)
                                            } else {
                                                listOf(color, color.copy(alpha = 0.35f))
                                            }
                                        )
                                    )
                                    .then(
                                        if (isSelected) Modifier.border(
                                            1.dp,
                                            Color.White,
                                            RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp)
                                        ) else Modifier
                                    )
                            )
                            Spacer(modifier = Modifier.height(4.dp))

                            // Day label below bar
                            Text(
                                text = dayLabelStr,
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 10.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                color = if (isSelected) Color.White else Color.White.copy(alpha = 0.5f)
                            )
                        }
                    }
                }
            }

            // Interactive Tooltip Card on Bar Selection
            selectedBarIndex?.let { idx ->
                if (idx in dataList.indices) {
                    val item = dataList[idx]
                    val itemVal = valueExtractor(item)
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = color.copy(alpha = 0.18f),
                        border = BorderStroke(1.dp, color.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Detail Tanggal ${item.dateLabel}",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White
                            )
                            Text(
                                text = if (isCurrency) itemVal.toRupiah() else "${itemVal.toInt()} Transaksi",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = color
                            )
                        }
                    }
                }
            }
        }
    }
}
