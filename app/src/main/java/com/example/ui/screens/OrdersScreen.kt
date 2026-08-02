package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.TransactionWithItems
import com.example.ui.SalesViewModel
import com.example.ui.theme.*
import java.text.SimpleDateFormat
import java.util.*

enum class TimeFilter(val displayName: String) {
    SEMUA("Semua"),
    HARI("Hari"),
    MINGGU("Minggu"),
    BULAN("Bulan")
}

@Composable
fun OrdersScreen(
    viewModel: SalesViewModel,
    modifier: Modifier = Modifier
) {
    val transactions by viewModel.transactions.collectAsState()
    var orderSearchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf(TimeFilter.SEMUA) }

    val filteredTransactions = remember(transactions, orderSearchQuery, selectedFilter) {
        val now = System.currentTimeMillis()
        
        val calendarToday = Calendar.getInstance()
        calendarToday.set(Calendar.HOUR_OF_DAY, 0)
        calendarToday.set(Calendar.MINUTE, 0)
        calendarToday.set(Calendar.SECOND, 0)
        calendarToday.set(Calendar.MILLISECOND, 0)
        val startOfToday = calendarToday.timeInMillis

        val calendarWeek = Calendar.getInstance()
        calendarWeek.set(Calendar.DAY_OF_WEEK, calendarWeek.firstDayOfWeek)
        calendarWeek.set(Calendar.HOUR_OF_DAY, 0)
        calendarWeek.set(Calendar.MINUTE, 0)
        calendarWeek.set(Calendar.SECOND, 0)
        calendarWeek.set(Calendar.MILLISECOND, 0)
        val startOfThisWeek = calendarWeek.timeInMillis

        val calendarMonth = Calendar.getInstance()
        calendarMonth.set(Calendar.DAY_OF_MONTH, 1)
        calendarMonth.set(Calendar.HOUR_OF_DAY, 0)
        calendarMonth.set(Calendar.MINUTE, 0)
        calendarMonth.set(Calendar.SECOND, 0)
        calendarMonth.set(Calendar.MILLISECOND, 0)
        val startOfThisMonth = calendarMonth.timeInMillis

        transactions.filter { tWithItems ->
            val matchesSearch = if (orderSearchQuery.isBlank()) {
                true
            } else {
                tWithItems.transaction.customerName.contains(orderSearchQuery, ignoreCase = true) ||
                "TX-${tWithItems.transaction.id}".contains(orderSearchQuery, ignoreCase = true)
            }

            val matchesTime = when (selectedFilter) {
                TimeFilter.SEMUA -> true
                TimeFilter.HARI -> tWithItems.transaction.timestamp >= startOfToday
                TimeFilter.MINGGU -> tWithItems.transaction.timestamp >= startOfThisWeek
                TimeFilter.BULAN -> tWithItems.transaction.timestamp >= startOfThisMonth
            }

            matchesSearch && matchesTime
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .testTag("orders_screen")
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header: matching other screens
        Column(
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = "Transaksi",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.ExtraBold,
                color = Color.White
            )
            Text(
                text = "Daftar Transaksi & Riwayat",
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.6f)
            )
        }

        // Search Bar for Orders
        OutlinedTextField(
            value = orderSearchQuery,
            onValueChange = { orderSearchQuery = it },
            placeholder = { Text("Cari pelanggan atau ID transaksi (TX-...)", color = Color.White.copy(alpha = 0.4f)) },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Cari", tint = CosmicCyan) },
            trailingIcon = {
                if (orderSearchQuery.isNotEmpty()) {
                    IconButton(onClick = { orderSearchQuery = "" }) {
                        Icon(Icons.Default.Close, contentDescription = "Clear", tint = Color.White)
                    }
                }
            },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("order_search_input"),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = CosmicCard.copy(alpha = 0.6f),
                unfocusedContainerColor = CosmicCard.copy(alpha = 0.4f),
                focusedBorderColor = CosmicCyan,
                unfocusedBorderColor = CosmicCyan.copy(alpha = 0.2f),
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White
            )
        )

        // Time Filters Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TimeFilter.values().forEach { filter ->
                val isSelected = selectedFilter == filter
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .background(
                            if (isSelected) CosmicOrange.copy(alpha = 0.25f) else CosmicCard.copy(alpha = 0.4f),
                            shape = RoundedCornerShape(12.dp)
                        )
                        .border(
                            width = 1.dp,
                            color = if (isSelected) CosmicOrange else CosmicCyan.copy(alpha = 0.15f),
                            shape = RoundedCornerShape(12.dp)
                        )
                        .clickable { selectedFilter = filter }
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = filter.displayName,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium,
                        color = if (isSelected) CosmicOrange else Color.White.copy(alpha = 0.7f)
                    )
                }
            }
        }

        // Summary Card: Total Omzet & Total Transaksi
        val totalRevenue = remember(filteredTransactions) {
            filteredTransactions.sumOf { it.transaction.totalAmount }
        }
        val totalCount = filteredTransactions.size

        Card(
            modifier = Modifier
                .fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = CosmicCard.copy(alpha = 0.6f)),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, CosmicCyan.copy(alpha = 0.2f))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    androidx.compose.foundation.shape.CircleShape
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .background(CosmicCyan.copy(alpha = 0.15f), shape = androidx.compose.foundation.shape.CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.TrendingUp,
                            contentDescription = "Omzet",
                            tint = CosmicCyan,
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    Column {
                        Text(
                            text = "Omzet ${selectedFilter.displayName}",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.6f),
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = totalRevenue.toRupiah(),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White
                        )
                    }
                }

                Column(
                    horizontalAlignment = Alignment.End
                ) {
                    Text(
                        text = "Total Transaksi",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.5f)
                    )
                    Text(
                        text = "$totalCount penjualan",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = CosmicOrange
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (filteredTransactions.isEmpty()) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 48.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.ReceiptLong,
                            contentDescription = "No Sales",
                            modifier = Modifier.size(64.dp),
                            tint = Color.White.copy(alpha = 0.3f)
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "Transaksi Tidak Ditemukan",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White
                        )
                        Text(
                            text = "Belum ada transaksi yang sesuai dengan kriteria pencarian atau filter Anda.",
                            style = MaterialTheme.typography.bodyMedium,
                            textAlign = TextAlign.Center,
                            color = Color.White.copy(alpha = 0.6f),
                            modifier = Modifier.padding(horizontal = 24.dp)
                        )
                    }
                }
            } else {
                items(filteredTransactions, key = { it.transaction.id }) { tWithItems ->
                    TransactionCard(
                        transactionWithItems = tWithItems,
                        onPrintClick = { viewModel.openThermalPrinter(tWithItems) }
                    )
                }
            }
        }
    }
}

@Composable
fun TransactionCard(
    transactionWithItems: TransactionWithItems,
    onPrintClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    val trans = transactionWithItems.transaction

    val sdf = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale("id", "ID"))
    val dateStr = sdf.format(Date(trans.timestamp))

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable { expanded = !expanded }
            .testTag("transaction_item_${trans.id}"),
        colors = CardDefaults.cardColors(containerColor = CosmicCard.copy(alpha = 0.6f)),
        border = BorderStroke(1.dp, CosmicCyan.copy(alpha = 0.2f)),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.AccountCircle,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = CosmicCyan
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = trans.customerName.ifEmpty { "Pelanggan" },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = dateStr,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.6f)
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = trans.totalAmount.toRupiah(),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = CosmicCyan
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "${transactionWithItems.items.sumOf { it.quantity }} item",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.6f)
                        )
                        Icon(
                            imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = "Lihat Detail",
                            tint = Color.White.copy(alpha = 0.6f),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            // Expanded detail view
            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically(),
                exit = shrinkVertically()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp)
                        .background(CosmicSurface, RoundedCornerShape(8.dp))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Rincian Belanja:",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = CosmicCyan
                    )

                    for (item in transactionWithItems.items) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "${item.productName} (x${item.quantity})",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = (item.quantity * item.productPrice).toRupiah(),
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp), color = Color.White.copy(alpha = 0.15f))

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Uang Bayar Tunai", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.6f))
                        Text(trans.cashPaid.toRupiah(), style = MaterialTheme.typography.bodySmall, color = Color.White)
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Uang Kembalian", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = Color.White.copy(alpha = 0.6f))
                        Text(trans.changeAmount.toRupiah(), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = CosmicOrange)
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp), color = Color.White.copy(alpha = 0.15f))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        OutlinedButton(
                            onClick = { onPrintClick() },
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = CosmicCyan
                            ),
                            border = BorderStroke(1.dp, CosmicCyan),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier.testTag("print_thermal_history_button_${trans.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Print,
                                contentDescription = null,
                                tint = CosmicCyan,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Print Thermal", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}
