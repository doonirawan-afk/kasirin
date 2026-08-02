package com.example.ui.screens

import androidx.compose.foundation.Canvas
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.DailySales
import com.example.ui.MonthlySales
import com.example.ui.SalesViewModel
import com.example.ui.theme.CosmicCyan
import com.example.ui.theme.CosmicMagenta
import com.example.ui.theme.CosmicOrange
import java.util.Locale

enum class ReportMode {
    DAILY, MONTHLY, HOURLY
}

fun Double.toShortRupiah(): String {
    return when {
        this >= 1_000_000_000 -> String.format(Locale.getDefault(), "%.1fM", this / 1_000_000_000)
        this >= 1_000_000 -> String.format(Locale.getDefault(), "%.1fJt", this / 1_000_000)
        this >= 1_000 -> String.format(Locale.getDefault(), "%.0frb", this / 1_000)
        else -> String.format(Locale.getDefault(), "%.0f", this)
    }
}

@Composable
fun ReportsScreen(
    viewModel: SalesViewModel,
    modifier: Modifier = Modifier
) {
    val stats by viewModel.salesStats.collectAsState(
        initial = com.example.ui.SalesStats()
    )

    var reportMode by remember { mutableStateOf(ReportMode.DAILY) }
    var selectedIndex by remember { mutableStateOf<Int?>(null) }

    // Reset selected bar index when mode changes
    LaunchedEffect(reportMode) {
        selectedIndex = null
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("reports_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Header Section
        item {
            Column {
                Text(
                    text = "Laporan & Analisis UMKM",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.padding(bottom = 2.dp)
                )
                Text(
                    text = "Pantau omset, keuntungan, dan tren penjualan harian & bulanan",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.outline
                )
            }
        }

        // 2. Report Mode Selector Tabs
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)),
                shape = RoundedCornerShape(16.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val modes = listOf(
                        ReportMode.DAILY to "Harian (7 Hari)",
                        ReportMode.MONTHLY to "Bulanan (12 Bulan)",
                        ReportMode.HOURLY to "Jam (Hari Ini)"
                    )
                    modes.forEach { (mode, label) ->
                        val isSelected = reportMode == mode
                        Button(
                            onClick = { reportMode = mode },
                            modifier = Modifier
                                .weight(1f)
                                .height(40.dp)
                                .testTag("report_mode_${mode.name.lowercase()}"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
                                contentColor = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 4.dp)
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // 3. Key Metrics Cards based on Selected Mode
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = when (reportMode) {
                        ReportMode.DAILY -> "Ringkasan Penjualan Hari Ini"
                        ReportMode.MONTHLY -> "Ringkasan Penjualan Bulan Ini"
                        ReportMode.HOURLY -> "Kinerja Jam Operasional Today"
                    },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.outline
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    val revenue = when (reportMode) {
                        ReportMode.MONTHLY -> stats.revenueThisMonth
                        else -> stats.revenueToday
                    }
                    val profit = when (reportMode) {
                        ReportMode.MONTHLY -> stats.profitThisMonth
                        else -> stats.profitToday
                    }
                    val transCount = when (reportMode) {
                        ReportMode.MONTHLY -> stats.transactionsThisMonth
                        else -> stats.transactionsToday
                    }

                    // Revenue Card
                    Card(
                        modifier = Modifier.weight(1f),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Icon(
                                imageVector = Icons.Default.TrendingUp,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = if (reportMode == ReportMode.MONTHLY) "Omset Bulan Ini" else "Omset Hari Ini",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.8f)
                            )
                            Text(
                                text = revenue.toRupiah(),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // Profit Card
                    Card(
                        modifier = Modifier.weight(1f),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Icon(
                                imageVector = Icons.Default.MonetizationOn,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.tertiary
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = if (reportMode == ReportMode.MONTHLY) "Untung Bulan Ini" else "Untung Hari Ini",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.8f)
                            )
                            Text(
                                text = profit.toRupiah(),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.tertiary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // Transactions Card
                    Card(
                        modifier = Modifier.weight(1f),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Icon(
                                imageVector = Icons.Default.Receipt,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Total Transaksi",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.8f)
                            )
                            Text(
                                text = "$transCount Trans",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.secondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // 4. Store Health & AOV Row
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)),
                border = RowBorder(1.dp, MaterialTheme.colorScheme.outlineVariant),
                shape = RoundedCornerShape(16.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceAround,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                        Text(
                            "Rata2/Transaksi (AOV)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.outline,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            stats.avgTransactionValue.toRupiah(),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            textAlign = TextAlign.Center
                        )
                    }

                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(36.dp)
                            .background(MaterialTheme.colorScheme.outlineVariant)
                    )

                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                        Text(
                            "Margin Keuntungan",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.outline,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            String.format(Locale.getDefault(), "%.1f%%", stats.profitMarginPercent),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.tertiary,
                            textAlign = TextAlign.Center
                        )
                    }

                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(36.dp)
                            .background(MaterialTheme.colorScheme.outlineVariant)
                    )

                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                        Text(
                            "Barang Terjual",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.outline,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            "${stats.totalItemsSold} Pcs",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }

        // 5. Visual Interactive Chart Card
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("sales_chart_card"),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = RowBorder(1.dp, MaterialTheme.colorScheme.outlineVariant),
                shape = RoundedCornerShape(20.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.BarChart,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = when (reportMode) {
                                    ReportMode.DAILY -> "Grafik Penjualan Harian (7 Hari)"
                                    ReportMode.MONTHLY -> "Grafik Penjualan Bulanan (12 Bulan)"
                                    ReportMode.HOURLY -> "Grafik Penjualan Per Jam (Hari Ini)"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        // Legend Indicator
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .background(MaterialTheme.colorScheme.primary, CircleShape)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Omset", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
                            }
                            if (reportMode != ReportMode.HOURLY) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .background(MaterialTheme.colorScheme.tertiary, CircleShape)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Untung", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Chart Rendering Component
                    when (reportMode) {
                        ReportMode.DAILY -> {
                            DailyBarChart(
                                data = stats.dailySalesLast7Days,
                                selectedIndex = selectedIndex,
                                onSelectIndex = { selectedIndex = it }
                            )
                        }
                        ReportMode.MONTHLY -> {
                            MonthlyBarChart(
                                data = stats.monthlySalesLast12Months,
                                selectedIndex = selectedIndex,
                                onSelectIndex = { selectedIndex = it }
                            )
                        }
                        ReportMode.HOURLY -> {
                            HourlyBarChart(
                                data = stats.hourlySalesToday,
                                selectedIndex = selectedIndex,
                                onSelectIndex = { selectedIndex = it }
                            )
                        }
                    }

                    // Interactive Selection Details Popup / Card
                    if (selectedIndex != null) {
                        Spacer(modifier = Modifier.height(12.dp))
                        when (reportMode) {
                            ReportMode.DAILY -> {
                                val itemData = stats.dailySalesLast7Days.getOrNull(selectedIndex!!)
                                if (itemData != null) {
                                    ChartDetailCard(
                                        title = itemData.dateLabel,
                                        revenue = itemData.revenue,
                                        profit = itemData.profit,
                                        transCount = itemData.transactionCount
                                    )
                                }
                            }
                            ReportMode.MONTHLY -> {
                                val itemData = stats.monthlySalesLast12Months.getOrNull(selectedIndex!!)
                                if (itemData != null) {
                                    ChartDetailCard(
                                        title = itemData.monthLabel,
                                        revenue = itemData.revenue,
                                        profit = itemData.profit,
                                        transCount = itemData.transactionCount
                                    )
                                }
                            }
                            ReportMode.HOURLY -> {
                                val itemData = stats.hourlySalesToday.getOrNull(selectedIndex!!)
                                if (itemData != null) {
                                    ChartDetailCard(
                                        title = "Jam ${itemData.hourLabel}",
                                        revenue = itemData.revenue,
                                        profit = null,
                                        transCount = itemData.transactionCount
                                    )
                                }
                            }
                        }
                    } else {
                        Text(
                            text = "💡 Ketuk batang grafik untuk melihat rincian angka lengkap.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.7f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }

        // 6. Detailed Table / Breakdown List
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = when (reportMode) {
                        ReportMode.DAILY -> "Rincian Transaksi Harian"
                        ReportMode.MONTHLY -> "Rincian Transaksi Bulanan"
                        ReportMode.HOURLY -> "Rincian Jam Sibuk Today"
                    },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.outline
                )

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = RowBorder(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        when (reportMode) {
                            ReportMode.DAILY -> {
                                val maxRev = stats.dailySalesLast7Days.maxOfOrNull { it.revenue } ?: 0.0
                                stats.dailySalesLast7Days.reversed().forEachIndexed { index, day ->
                                    val isPeak = maxRev > 0 && day.revenue == maxRev
                                    BreakdownRow(
                                        label = day.dateLabel,
                                        revenue = day.revenue,
                                        profit = day.profit,
                                        transCount = day.transactionCount,
                                        isPeak = isPeak
                                    )
                                    if (index < stats.dailySalesLast7Days.size - 1) {
                                        HorizontalDivider(
                                            modifier = Modifier.padding(vertical = 8.dp),
                                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                        )
                                    }
                                }
                            }
                            ReportMode.MONTHLY -> {
                                val maxRev = stats.monthlySalesLast12Months.maxOfOrNull { it.revenue } ?: 0.0
                                stats.monthlySalesLast12Months.reversed().forEachIndexed { index, m ->
                                    val isPeak = maxRev > 0 && m.revenue == maxRev
                                    BreakdownRow(
                                        label = m.monthLabel,
                                        revenue = m.revenue,
                                        profit = m.profit,
                                        transCount = m.transactionCount,
                                        isPeak = isPeak
                                    )
                                    if (index < stats.monthlySalesLast12Months.size - 1) {
                                        HorizontalDivider(
                                            modifier = Modifier.padding(vertical = 8.dp),
                                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                        )
                                    }
                                }
                            }
                            ReportMode.HOURLY -> {
                                val maxRev = stats.hourlySalesToday.maxOfOrNull { it.revenue } ?: 0.0
                                val activeHours = stats.hourlySalesToday.filter { it.revenue > 0 || it.transactionCount > 0 }
                                if (activeHours.isEmpty()) {
                                    Text(
                                        text = "Belum ada transaksi hari ini.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.outline,
                                        modifier = Modifier.padding(16.dp)
                                    )
                                } else {
                                    activeHours.reversed().forEachIndexed { index, h ->
                                        val isPeak = maxRev > 0 && h.revenue == maxRev
                                        BreakdownRow(
                                            label = "Jam ${h.hourLabel}",
                                            revenue = h.revenue,
                                            profit = null,
                                            transCount = h.transactionCount,
                                            isPeak = isPeak
                                        )
                                        if (index < activeHours.size - 1) {
                                            HorizontalDivider(
                                                modifier = Modifier.padding(vertical = 8.dp),
                                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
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

        // 7. Top-Selling Products Chart Section
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "5 Produk Terlaris Toko",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.outline
                )

                if (stats.topProducts.isEmpty()) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = RowBorder(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Default.Inbox,
                                contentDescription = null,
                                modifier = Modifier.size(48.dp),
                                tint = MaterialTheme.colorScheme.outline
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Belum Ada Data Produk Terlaris",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.outline
                            )
                        }
                    }
                } else {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = RowBorder(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Star, contentDescription = null, tint = Color(0xFFFBC02D))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Produk Paling Banyak Dibeli",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            Spacer(modifier = Modifier.height(16.dp))

                            val maxSoldQty = stats.topProducts.maxOf { it.quantity }.toFloat()

                            stats.topProducts.forEachIndexed { idx, top ->
                                val percentage = if (maxSoldQty > 0) (top.quantity / maxSoldQty) else 0f

                                Column(modifier = Modifier.padding(vertical = 6.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "${idx + 1}. ${top.name}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(
                                            text = "${top.quantity} Terjual",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    LinearProgressIndicator(
                                        progress = { percentage },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(8.dp)
                                            .clip(RoundedCornerShape(4.dp)),
                                        color = MaterialTheme.colorScheme.primary,
                                        trackColor = MaterialTheme.colorScheme.surfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 8. UMKM Business Health Tip Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f)),
                border = RowBorder(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.3f)),
                shape = RoundedCornerShape(16.dp)
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Lightbulb,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(32.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Rekomendasi Bisnis UMKM",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        val tipText = when {
                            stats.totalTransactions == 0 -> "Belum ada transaksi recorded. Gunakan Kasir Penjualan untuk memasukkan penjualan pertama Anda."
                            stats.profitMarginPercent >= 20.0 -> "Margin keuntungan toko Anda tergolong sangat sehat (${String.format(Locale.getDefault(), "%.1f%%", stats.profitMarginPercent)}). Pertahankan stok barang terlaris!"
                            else -> "Margin keuntungan toko Anda ${String.format(Locale.getDefault(), "%.1f%%", stats.profitMarginPercent)}. Pertimbangkan untuk meninjau harga beli stok atau menawarkan diskon terpaket."
                        }
                        Text(
                            text = tipText,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.9f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun DailyBarChart(
    data: List<DailySales>,
    selectedIndex: Int?,
    onSelectIndex: (Int?) -> Unit
) {
    val maxVal = (data.maxOfOrNull { maxOf(it.revenue, it.profit) } ?: 1.0).coerceAtLeast(1.0)
    val primaryColor = MaterialTheme.colorScheme.primary
    val tertiaryColor = MaterialTheme.colorScheme.tertiary
    val trackColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)

    Column {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(180.dp)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val width = size.width
                val height = size.height
                val bottomPadding = 30.dp.toPx()
                val chartHeight = height - bottomPadding

                if (data.isEmpty()) return@Canvas

                val barGroupWidth = width / data.size
                val singleBarWidth = (barGroupWidth * 0.3f).coerceAtMost(20.dp.toPx())

                // Draw horizontal grid lines
                val gridLines = 3
                for (i in 0..gridLines) {
                    val y = chartHeight * (1f - i.toFloat() / gridLines)
                    drawLine(
                        color = Color.Gray.copy(alpha = 0.15f),
                        start = Offset(0f, y),
                        end = Offset(width, y),
                        strokeWidth = 1.dp.toPx()
                    )
                }

                data.forEachIndexed { index, item ->
                    val centerX = barGroupWidth * index + barGroupWidth / 2f

                    val revHeight = ((item.revenue / maxVal) * chartHeight).toFloat()
                    val profitHeight = ((item.profit / maxVal) * chartHeight).toFloat()

                    val isSelected = selectedIndex == index

                    // Highlight background if selected
                    if (isSelected) {
                        drawRoundRect(
                            color = primaryColor.copy(alpha = 0.12f),
                            topLeft = Offset(barGroupWidth * index, 0f),
                            size = Size(barGroupWidth, chartHeight),
                            cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                        )
                    }

                    // Revenue Bar
                    val revLeft = centerX - singleBarWidth - 2.dp.toPx()
                    drawRoundRect(
                        color = if (isSelected) primaryColor else primaryColor.copy(alpha = 0.85f),
                        topLeft = Offset(revLeft, chartHeight - revHeight),
                        size = Size(singleBarWidth, revHeight.coerceAtLeast(4.dp.toPx())),
                        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                    )

                    // Profit Bar
                    val profitLeft = centerX + 2.dp.toPx()
                    drawRoundRect(
                        color = if (isSelected) tertiaryColor else tertiaryColor.copy(alpha = 0.85f),
                        topLeft = Offset(profitLeft, chartHeight - profitHeight),
                        size = Size(singleBarWidth, profitHeight.coerceAtLeast(4.dp.toPx())),
                        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                    )
                }
            }

            // Click overlays for each bar group
            Row(modifier = Modifier.fillMaxSize()) {
                data.forEachIndexed { index, _ ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clickable {
                                onSelectIndex(if (selectedIndex == index) null else index)
                            }
                    )
                }
            }
        }

        // X-Axis Labels
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp),
            horizontalArrangement = Arrangement.SpaceAround
        ) {
            data.forEachIndexed { index, day ->
                val isSelected = selectedIndex == index
                Text(
                    text = day.dateLabel.split(",").lastOrNull()?.trim() ?: day.dateLabel,
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 10.sp,
                    fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Normal,
                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
fun MonthlyBarChart(
    data: List<MonthlySales>,
    selectedIndex: Int?,
    onSelectIndex: (Int?) -> Unit
) {
    val maxVal = (data.maxOfOrNull { maxOf(it.revenue, it.profit) } ?: 1.0).coerceAtLeast(1.0)
    val primaryColor = MaterialTheme.colorScheme.primary
    val tertiaryColor = MaterialTheme.colorScheme.tertiary

    Column {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(180.dp)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val width = size.width
                val height = size.height
                val bottomPadding = 30.dp.toPx()
                val chartHeight = height - bottomPadding

                if (data.isEmpty()) return@Canvas

                val barGroupWidth = width / data.size
                val singleBarWidth = (barGroupWidth * 0.35f).coerceAtMost(14.dp.toPx())

                // Draw horizontal grid lines
                val gridLines = 3
                for (i in 0..gridLines) {
                    val y = chartHeight * (1f - i.toFloat() / gridLines)
                    drawLine(
                        color = Color.Gray.copy(alpha = 0.15f),
                        start = Offset(0f, y),
                        end = Offset(width, y),
                        strokeWidth = 1.dp.toPx()
                    )
                }

                data.forEachIndexed { index, item ->
                    val centerX = barGroupWidth * index + barGroupWidth / 2f

                    val revHeight = ((item.revenue / maxVal) * chartHeight).toFloat()
                    val profitHeight = ((item.profit / maxVal) * chartHeight).toFloat()

                    val isSelected = selectedIndex == index

                    if (isSelected) {
                        drawRoundRect(
                            color = primaryColor.copy(alpha = 0.12f),
                            topLeft = Offset(barGroupWidth * index, 0f),
                            size = Size(barGroupWidth, chartHeight),
                            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                        )
                    }

                    // Revenue Bar
                    val revLeft = centerX - singleBarWidth - 1.dp.toPx()
                    drawRoundRect(
                        color = if (isSelected) primaryColor else primaryColor.copy(alpha = 0.85f),
                        topLeft = Offset(revLeft, chartHeight - revHeight),
                        size = Size(singleBarWidth, revHeight.coerceAtLeast(3.dp.toPx())),
                        cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                    )

                    // Profit Bar
                    val profitLeft = centerX + 1.dp.toPx()
                    drawRoundRect(
                        color = if (isSelected) tertiaryColor else tertiaryColor.copy(alpha = 0.85f),
                        topLeft = Offset(profitLeft, chartHeight - profitHeight),
                        size = Size(singleBarWidth, profitHeight.coerceAtLeast(3.dp.toPx())),
                        cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                    )
                }
            }

            // Click overlays
            Row(modifier = Modifier.fillMaxSize()) {
                data.forEachIndexed { index, _ ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clickable {
                                onSelectIndex(if (selectedIndex == index) null else index)
                            }
                    )
                }
            }
        }

        // X-Axis Month Labels
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp),
            horizontalArrangement = Arrangement.SpaceAround
        ) {
            data.forEachIndexed { index, month ->
                val isSelected = selectedIndex == index
                // Short month name e.g. "Jul"
                val shortMonth = month.monthLabel.split(" ").firstOrNull() ?: month.monthLabel
                Text(
                    text = shortMonth,
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 9.sp,
                    fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Normal,
                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
fun HourlyBarChart(
    data: List<com.example.ui.HourlySales>,
    selectedIndex: Int?,
    onSelectIndex: (Int?) -> Unit
) {
    val maxVal = (data.maxOfOrNull { it.revenue } ?: 1.0).coerceAtLeast(1.0)
    val primaryColor = MaterialTheme.colorScheme.primary

    Column {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(180.dp)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val width = size.width
                val height = size.height
                val bottomPadding = 30.dp.toPx()
                val chartHeight = height - bottomPadding

                if (data.isEmpty()) return@Canvas

                val barWidth = width / data.size

                val gridLines = 3
                for (i in 0..gridLines) {
                    val y = chartHeight * (1f - i.toFloat() / gridLines)
                    drawLine(
                        color = Color.Gray.copy(alpha = 0.15f),
                        start = Offset(0f, y),
                        end = Offset(width, y),
                        strokeWidth = 1.dp.toPx()
                    )
                }

                data.forEachIndexed { index, item ->
                    val revHeight = ((item.revenue / maxVal) * chartHeight).toFloat()
                    val isSelected = selectedIndex == index

                    if (isSelected) {
                        drawRoundRect(
                            color = primaryColor.copy(alpha = 0.15f),
                            topLeft = Offset(barWidth * index, 0f),
                            size = Size(barWidth, chartHeight),
                            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                        )
                    }

                    val singleWidth = (barWidth * 0.6f).coerceAtLeast(2.dp.toPx())
                    val left = barWidth * index + (barWidth - singleWidth) / 2f

                    drawRoundRect(
                        color = if (isSelected) CosmicCyan else primaryColor.copy(alpha = 0.8f),
                        topLeft = Offset(left, chartHeight - revHeight),
                        size = Size(singleWidth, revHeight.coerceAtLeast(2.dp.toPx())),
                        cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                    )
                }
            }

            // Click overlays
            Row(modifier = Modifier.fillMaxSize()) {
                data.forEachIndexed { index, _ ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clickable {
                                onSelectIndex(if (selectedIndex == index) null else index)
                            }
                    )
                }
            }
        }

        // X-Axis Hour Labels (show every 4 hours to avoid clutter)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            val keyHours = listOf(0, 4, 8, 12, 16, 20, 23)
            keyHours.forEach { h ->
                Text(
                    text = String.format(Locale.getDefault(), "%02d:00", h),
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 9.sp,
                    color = MaterialTheme.colorScheme.outline
                )
            }
        }
    }
}

@Composable
fun ChartDetailCard(
    title: String,
    revenue: Double,
    profit: Double?,
    transCount: Int
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Detail: $title",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "$transCount Transaksi Penjualan",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.outline
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Column(horizontalAlignment = Alignment.End) {
                    Text("Omset", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
                    Text(
                        revenue.toRupiah(),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                if (profit != null) {
                    Column(horizontalAlignment = Alignment.End) {
                        Text("Untung", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
                        Text(
                            profit.toRupiah(),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.tertiary
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun BreakdownRow(
    label: String,
    revenue: Double,
    profit: Double?,
    transCount: Int,
    isPeak: Boolean
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1.2f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold
            )
            if (isPeak) {
                Spacer(modifier = Modifier.width(6.dp))
                Surface(
                    color = MaterialTheme.colorScheme.primary,
                    shape = RoundedCornerShape(4.dp)
                ) {
                    Text(
                        text = "Peak 🏆",
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 9.sp,
                        color = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                    )
                }
            }
        }

        Row(
            modifier = Modifier.weight(2f),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "$transCount Sales",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.outline,
                modifier = Modifier.width(60.dp)
            )

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = revenue.toRupiah(),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                if (profit != null) {
                    Text(
                        text = "Untung: ${profit.toRupiah()}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.tertiary
                    )
                }
            }
        }
    }
}
