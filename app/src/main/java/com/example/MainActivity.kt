package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Inventory
import androidx.compose.material.icons.filled.PointOfSale
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.SalesViewModel
import com.example.ui.screens.CheckoutScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LoginScreen
import com.example.ui.screens.OrdersScreen
import com.example.ui.screens.ProductScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.AssistantChatDialog
import com.example.ui.screens.ThermalPrinterDialog
import com.example.ui.theme.MyApplicationTheme
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Brush

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                val viewModel: SalesViewModel = viewModel()
                MainContent(viewModel = viewModel)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainContent(viewModel: SalesViewModel) {
    if (!viewModel.isLoggedIn) {
        LoginScreen(viewModel = viewModel)
    } else {
        var showAssistantChat by remember { mutableStateOf(false) }

        if (showAssistantChat) {
            AssistantChatDialog(
                viewModel = viewModel,
                onDismiss = { showAssistantChat = false }
            )
        }

        if (viewModel.showThermalPrinterDialog) {
            ThermalPrinterDialog(viewModel = viewModel)
        }

        com.example.ui.screens.CosmicBackground(modifier = Modifier.fillMaxSize()) {
            Scaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = Color.Transparent,
                topBar = {
                    CenterAlignedTopAppBar(
                        title = {
                            Text(
                                text = when (viewModel.currentTab) {
                                    "home" -> "Dashboard"
                                    "kasir" -> "Kasir POS"
                                    "produk" -> "Stok Produk"
                                    "transaksi" -> "Daftar Transaksi"
                                    "laporan" -> "Pengaturan Toko & Printer"
                                    else -> "Kasirin"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White
                            )
                        },
                        actions = {
                            // AI Assistant Button
                            IconButton(
                                onClick = { showAssistantChat = true },
                                modifier = Modifier.testTag("ai_chat_top_bar_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.SmartToy,
                                    contentDescription = "Tanya Asisten AI",
                                    tint = com.example.ui.theme.CosmicCyan
                                )
                            }

                            IconButton(
                                onClick = { viewModel.logout() },
                                modifier = Modifier.testTag("logout_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Logout,
                                    contentDescription = "Keluar",
                                    tint = com.example.ui.theme.CosmicMagenta
                                )
                            }
                        },
                        colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                            containerColor = Color.Transparent,
                            titleContentColor = Color.White
                        )
                    )
                },
                bottomBar = {
                    NavigationBar(
                        modifier = Modifier.testTag("bottom_nav_bar"),
                        containerColor = com.example.ui.theme.CosmicSurface.copy(alpha = 0.85f),
                        tonalElevation = 8.dp
                    ) {
                        // Tab 1: Home (Dashboard)
                        NavigationBarItem(
                            selected = viewModel.currentTab == "home",
                            onClick = { viewModel.setTab("home") },
                            icon = { Icon(Icons.Default.Dashboard, contentDescription = "Dashboard") },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = com.example.ui.theme.CosmicOrange,
                                indicatorColor = com.example.ui.theme.CosmicOrange.copy(alpha = 0.2f),
                                unselectedIconColor = Color.White.copy(alpha = 0.5f)
                            ),
                            modifier = Modifier.testTag("tab_home")
                        )

                        // Tab 2: Produk (Inventory)
                        NavigationBarItem(
                            selected = viewModel.currentTab == "produk",
                            onClick = { viewModel.setTab("produk") },
                            icon = { Icon(Icons.Default.Inventory, contentDescription = "Kelola Produk") },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = com.example.ui.theme.CosmicOrange,
                                indicatorColor = com.example.ui.theme.CosmicOrange.copy(alpha = 0.2f),
                                unselectedIconColor = Color.White.copy(alpha = 0.5f)
                            ),
                            modifier = Modifier.testTag("tab_produk")
                        )

                        // Tab 3: Kasir (POS Cashier) - Centered & Enlarged
                        NavigationBarItem(
                            selected = viewModel.currentTab == "kasir",
                            onClick = { viewModel.setTab("kasir") },
                            icon = {
                                Box(
                                    modifier = Modifier
                                        .size(if (viewModel.currentTab == "kasir") 48.dp else 40.dp)
                                        .background(
                                            if (viewModel.currentTab == "kasir") {
                                                Brush.linearGradient(
                                                    colors = listOf(
                                                        com.example.ui.theme.CosmicOrange,
                                                        com.example.ui.theme.CosmicMagenta
                                                    )
                                                )
                                            } else {
                                                Brush.linearGradient(
                                                    colors = listOf(
                                                        Color.White.copy(alpha = 0.12f),
                                                        Color.White.copy(alpha = 0.04f)
                                                    )
                                                )
                                            },
                                            shape = CircleShape
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.PointOfSale,
                                        contentDescription = "Kasir",
                                        tint = if (viewModel.currentTab == "kasir") Color(0xFF0C0D19) else Color.White,
                                        modifier = Modifier.size(if (viewModel.currentTab == "kasir") 26.dp else 22.dp)
                                    )
                                }
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = Color.Transparent,
                                indicatorColor = Color.Transparent,
                                unselectedIconColor = Color.White.copy(alpha = 0.5f)
                            ),
                            modifier = Modifier.testTag("tab_kasir")
                        )

                        // Tab 4: Transaksi (Transaction List)
                        NavigationBarItem(
                            selected = viewModel.currentTab == "transaksi",
                            onClick = { viewModel.setTab("transaksi") },
                            icon = { Icon(Icons.Default.ReceiptLong, contentDescription = "Transaksi") },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = com.example.ui.theme.CosmicOrange,
                                indicatorColor = com.example.ui.theme.CosmicOrange.copy(alpha = 0.2f),
                                unselectedIconColor = Color.White.copy(alpha = 0.5f)
                            ),
                            modifier = Modifier.testTag("tab_pesanan")
                        )

                        // Tab 5: Setting (Store Identity & Printer)
                        NavigationBarItem(
                            selected = viewModel.currentTab == "laporan",
                            onClick = { viewModel.setTab("laporan") },
                            icon = { Icon(Icons.Default.Settings, contentDescription = "Setting") },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = com.example.ui.theme.CosmicOrange,
                                indicatorColor = com.example.ui.theme.CosmicOrange.copy(alpha = 0.2f),
                                unselectedIconColor = Color.White.copy(alpha = 0.5f)
                            ),
                            modifier = Modifier.testTag("tab_laporan")
                        )
                    }
                }
            ) { innerPadding ->
                Surface(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    color = Color.Transparent
                ) {
                    when (viewModel.currentTab) {
                        "home" -> HomeScreen(viewModel = viewModel)
                        "kasir" -> CheckoutScreen(viewModel = viewModel)
                        "produk" -> ProductScreen(viewModel = viewModel)
                        "transaksi" -> OrdersScreen(viewModel = viewModel)
                        "laporan" -> SettingsScreen(viewModel = viewModel)
                    }
                }
            }
        }
    }
}
