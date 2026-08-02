package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.BuildConfig
import com.example.ui.SalesViewModel
import com.example.ui.theme.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class ChatMessage(
    val role: String, // "user" or "model"
    val text: String,
    val timestamp: Long = System.currentTimeMillis()
)

object GeminiChatClient {
    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    suspend fun sendMessage(
        history: List<ChatMessage>,
        systemPrompt: String
    ): String = withContext(Dispatchers.IO) {
        val apiKey = BuildConfig.GEMINI_API_KEY
        if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY") {
            return@withContext "Error: API Key Gemini belum diatur. Silakan masukkan kunci API Anda di panel Secrets AI Studio."
        }

        try {
            val url = "https://generativelanguage.googleapis.com/v1beta/models/gemini-3.5-flash:generateContent?key=$apiKey"
            
            val requestJson = JSONObject()
            
            // Build historical contents array
            val contentsArray = JSONArray()
            for (msg in history) {
                val msgObj = JSONObject().apply {
                    put("role", msg.role)
                    val partsArray = JSONArray().apply {
                        put(JSONObject().apply { put("text", msg.text) })
                    }
                    put("parts", partsArray)
                }
                contentsArray.put(msgObj)
            }
            requestJson.put("contents", contentsArray)

            // Include role/instructions
            val systemInstructionObj = JSONObject().apply {
                val partsArray = JSONArray().apply {
                    put(JSONObject().apply { put("text", systemPrompt) })
                }
                put("parts", partsArray)
            }
            requestJson.put("systemInstruction", systemInstructionObj)

            val requestBody = requestJson.toString().toRequestBody("application/json".toMediaType())
            val request = Request.Builder()
                .url(url)
                .post(requestBody)
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    val errBody = response.body?.string() ?: ""
                    return@withContext "Error: ${response.code} - Hubungi administrator atau pastikan API Key Anda aktif."
                }
                val responseBody = response.body?.string() ?: ""
                val responseObj = JSONObject(responseBody)
                val candidates = responseObj.getJSONArray("candidates")
                val firstCandidate = candidates.getJSONObject(0)
                val content = firstCandidate.getJSONObject("content")
                val parts = content.getJSONArray("parts")
                val firstPart = parts.getJSONObject(0)
                return@withContext firstPart.getString("text")
            }
        } catch (e: Exception) {
            return@withContext "Error: Terjadi kesalahan koneksi. Silakan coba lagi."
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AssistantChatDialog(
    viewModel: SalesViewModel,
    onDismiss: () -> Unit
) {
    val coroutineScope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    
    // Core chat list
    var chatHistory by remember {
        mutableStateOf(
            listOf(
                ChatMessage(
                    role = "model",
                    text = "Halo! Saya adalah Asisten Kasir AI Kasirin Anda. Ada yang bisa saya bantu seputar transaksi, stok produk, atau laporan toko hari ini?"
                )
            )
        )
    }
    
    var inputText by remember { mutableStateOf("") }
    var isSending by remember { mutableStateOf(false) }

    // Dynamic Context details for system prompt
    val currentStoreName = viewModel.storeName
    val currentStoreAddress = viewModel.storeAddress
    val currentStorePhone = viewModel.storePhone
    val productsList by viewModel.products.collectAsState()
    val statsState by viewModel.salesStats.collectAsState(initial = null)

    val systemPrompt = remember(currentStoreName, currentStoreAddress, currentStorePhone, productsList, statsState) {
        val todayRevenueStr = statsState?.revenueToday?.let { "Rp $it" } ?: "Rp 0"
        val todayCount = statsState?.transactionsToday ?: 0
        val totalProducts = productsList.size
        
        buildString {
            appendLine("Anda adalah Asisten Kasir AI Kasirin untuk aplikasi kasir modern bernama '$currentStoreName'.")
            appendLine("Informasi Toko Saat Ini:")
            appendLine("- Nama Toko: $currentStoreName")
            appendLine("- Alamat: $currentStoreAddress")
            appendLine("- Telepon: $currentStorePhone")
            appendLine("- Total Jenis Produk: $totalProducts produk")
            appendLine("- Ringkasan Penjualan Hari Ini: $todayCount transaksi dengan total omzet $todayRevenueStr")
            appendLine()
            appendLine("Peran & Cara Menjawab:")
            appendLine("1. Jawab pertanyaan pengguna mengenai cara operasional kasir, penambahan produk, diskon, kembalian, cetak thermal, scan barcode, pencarian produk, atau rekap laporan.")
            appendLine("2. Anda dapat membantu menganalisis hasil omzet harian toko saat ini sesuai data ringkasan di atas.")
            appendLine("3. Berikan saran bisnis atau strategi penjualan ritel ritel yang ramah, sopan, solutif, dan ringkas dalam Bahasa Indonesia.")
            appendLine("4. Batasi jawaban agar tidak terlalu panjang, gunakan poin-poin tebal agar mudah dibaca di layar HP kasir.")
        }
    }

    // Auto scroll to bottom when history size increases
    LaunchedEffect(chatHistory.size) {
        if (chatHistory.isNotEmpty()) {
            listState.animateScrollToItem(chatHistory.size - 1)
        }
    }

    val handleSendMessage: (String) -> Unit = { text ->
        if (text.isNotBlank() && !isSending) {
            val userMsg = ChatMessage(role = "user", text = text)
            chatHistory = chatHistory + userMsg
            inputText = ""
            isSending = true

            coroutineScope.launch {
                val reply = GeminiChatClient.sendMessage(chatHistory, systemPrompt)
                chatHistory = chatHistory + ChatMessage(role = "model", text = reply)
                isSending = false
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.85f)
                .testTag("assistant_chat_dialog"),
            shape = RoundedCornerShape(24.dp),
            color = CosmicSurface,
            border = BorderStroke(1.5.dp, CosmicCyan.copy(alpha = 0.3f))
        ) {
            Column(
                modifier = Modifier.fillMaxSize()
            ) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(CosmicCard.copy(alpha = 0.7f))
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .background(
                                    Brush.linearGradient(
                                        colors = listOf(CosmicCyan, CosmicOrange)
                                    ),
                                    shape = RoundedCornerShape(10.dp)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.SmartToy,
                                contentDescription = null,
                                tint = CosmicSurface,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "Asisten Kasir AI",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Text(
                                text = "Tanya apa saja seputar POS & Kasir",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.6f)
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Clear Chat Button
                        IconButton(
                            onClick = {
                                chatHistory = listOf(
                                    ChatMessage(
                                        role = "model",
                                        text = "Riwayat percakapan telah dibersihkan. Ada lagi yang bisa saya bantu?"
                                    )
                                )
                            },
                            modifier = Modifier.testTag("clear_chat_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.DeleteSweep,
                                contentDescription = "Clear Chat",
                                tint = Color.White.copy(alpha = 0.6f)
                            )
                        }

                        // Close Dialog Button
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("close_chat_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Tutup",
                                tint = Color.White
                            )
                        }
                    }
                }

                HorizontalDivider(color = CosmicCyan.copy(alpha = 0.15f))

                // Chat Messages Thread
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(vertical = 16.dp)
                ) {
                    items(chatHistory) { msg ->
                        val isUser = msg.role == "user"
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = if (isUser) Alignment.End else Alignment.Start
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(0.85f)
                                    .wrapContentWidth(align = if (isUser) Alignment.End else Alignment.Start)
                                    .background(
                                        color = if (isUser) CosmicOrange.copy(alpha = 0.25f) else CosmicCard.copy(alpha = 0.7f),
                                        shape = RoundedCornerShape(
                                            topStart = 16.dp,
                                            topEnd = 16.dp,
                                            bottomStart = if (isUser) 16.dp else 2.dp,
                                            bottomEnd = if (isUser) 2.dp else 16.dp
                                        )
                                    )
                                    .border(
                                        width = 1.dp,
                                        color = if (isUser) CosmicOrange.copy(alpha = 0.5f) else CosmicCyan.copy(alpha = 0.2f),
                                        shape = RoundedCornerShape(
                                            topStart = 16.dp,
                                            topEnd = 16.dp,
                                            bottomStart = if (isUser) 16.dp else 2.dp,
                                            bottomEnd = if (isUser) 2.dp else 16.dp
                                        )
                                    )
                                    .padding(12.dp)
                            ) {
                                Text(
                                    text = msg.text,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color.White,
                                    lineHeight = 20.sp
                                )
                            }
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = if (isUser) "Anda" else "Asisten Kasir AI",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.4f),
                                modifier = Modifier.padding(horizontal = 4.dp)
                            )
                        }
                    }

                    if (isSending) {
                        item {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.Start,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .background(CosmicCard.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                                        .border(1.dp, CosmicCyan.copy(alpha = 0.1f), RoundedCornerShape(12.dp))
                                        .padding(horizontal = 12.dp, vertical = 8.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(12.dp),
                                            color = CosmicCyan,
                                            strokeWidth = 1.5.dp
                                        )
                                        Text(
                                            text = "Asisten sedang menganalisis...",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = CosmicCyan,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Quick Prompt suggestion chips
                val suggestions = listOf(
                    "Berapa omzet & penjualan hari ini?",
                    "Bagaimana cara melakukan transaksi kasir?",
                    "Tips meningkatkan penjualan toko?",
                    "Cara kelola stok produk?"
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                        .background(Color.Transparent),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().heightIn(max = 44.dp),
                        userScrollEnabled = true
                    ) {
                        item {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                suggestions.forEach { suggestion ->
                                    Box(
                                        modifier = Modifier
                                            .background(CosmicCard.copy(alpha = 0.3f), shape = RoundedCornerShape(12.dp))
                                            .border(1.dp, CosmicCyan.copy(alpha = 0.1f), shape = RoundedCornerShape(12.dp))
                                            .clickable { handleSendMessage(suggestion) }
                                            .padding(horizontal = 12.dp, vertical = 6.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = suggestion,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = CosmicCyan,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Input Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(CosmicSurface)
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = inputText,
                        onValueChange = { inputText = it },
                        placeholder = { Text("Tanyakan apa saja...", color = Color.White.copy(alpha = 0.4f)) },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("chat_input_field"),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(onSend = {
                            if (inputText.isNotBlank()) {
                                handleSendMessage(inputText)
                            }
                        }),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = CosmicCard.copy(alpha = 0.4f),
                            unfocusedContainerColor = CosmicCard.copy(alpha = 0.2f),
                            focusedBorderColor = CosmicCyan,
                            unfocusedBorderColor = CosmicCyan.copy(alpha = 0.15f),
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White
                        ),
                        shape = RoundedCornerShape(14.dp)
                    )

                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .background(
                                Brush.linearGradient(
                                    colors = if (inputText.isNotBlank()) listOf(CosmicCyan, CosmicOrange) else listOf(Color.White.copy(alpha = 0.1f), Color.White.copy(alpha = 0.05f))
                                ),
                                shape = RoundedCornerShape(14.dp)
                            )
                            .clickable(enabled = inputText.isNotBlank()) {
                                handleSendMessage(inputText)
                            }
                            .testTag("chat_send_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Send,
                            contentDescription = "Kirim",
                            tint = if (inputText.isNotBlank()) CosmicSurface else Color.White.copy(alpha = 0.3f),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}
