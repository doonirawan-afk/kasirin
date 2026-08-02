package com.example.ui.ai

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.concurrent.TimeUnit

data class AiProductInfo(
    val name: String,
    val category: String, // "Makanan", "Minuman", "Snack", "Lainnya"
    val purchasePrice: Double,
    val sellingPrice: Double,
    val stock: Int,
    val sku: String
)

object GeminiProductLookup {
    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    suspend fun lookupProduct(
        barcode: String,
        imagePath: String? = null,
        existingName: String? = null
    ): Result<AiProductInfo> = withContext(Dispatchers.IO) {
        val apiKey = BuildConfig.GEMINI_API_KEY
        if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY") {
            return@withContext Result.failure(Exception("Kunci API Gemini belum dikonfigurasi di Secrets AI Studio."))
        }

        try {
            val url = "https://generativelanguage.googleapis.com/v1beta/models/gemini-3.5-flash:generateContent?key=$apiKey"

            val promptText = buildString {
                append("Anda adalah asisten POS toko minimarket/retail Indonesia yang sangat cerdas.\n")
                append("Tugas Anda: Analisis data barcode/foto/nama berikut dan kembalikan data spesifikasi produk dalam format JSON murni.\n\n")
                if (barcode.isNotBlank()) {
                    append("- Barcode/SKU/Kode EAN: \"$barcode\"\n")
                }
                if (!existingName.isNullOrBlank()) {
                    append("- Petunjuk/Nama Produk: \"$existingName\"\n")
                }
                if (!imagePath.isNullOrBlank()) {
                    append("- Foto kemasan produk juga disertakan untuk analisis visual.\n")
                }
                append("\nPANDUAN PROSES:\n")
                append("1. Jika barcode adalah kode EAN-13/UPC produk FMCG Indonesia/Global (misal Indomie, Pocari Sweat, Aqua, Teh Botol, Chitato, Unilever, Mayora, dll), identifikasi nama produk lengkap beserta ukurannya.\n")
                append("2. Jika foto disertakan, baca teks brand dan jenis barang dari gambar.\n")
                append("3. Tentukan kategori yang paling tepat hanya dari pilihan: 'Makanan', 'Minuman', 'Snack', atau 'Lainnya'.\n")
                append("4. Tentukan estimasi harga beli grosir HPP (purchasePrice) dan harga jual eceran (sellingPrice) yang akurat dalam mata uang Rupiah (IDR).\n")
                append("5. Tentukan stok awal standar (misal 12, 24, atau 50).\n\n")
                append("KEMBALIKAN HANYA OBJEK JSON MURNI DENGAN FORMAT TEPAT SEPERTI INI:\n")
                append("{\n")
                append("  \"name\": \"Indomie Goreng Original 85g\",\n")
                append("  \"category\": \"Makanan\",\n")
                append("  \"purchasePrice\": 3100,\n")
                append("  \"sellingPrice\": 3500,\n")
                append("  \"stock\": 24,\n")
                append("  \"sku\": \"$barcode\"\n")
                append("}")
            }

            val partsArray = JSONArray()
            partsArray.put(JSONObject().apply { put("text", promptText) })

            // Add image inlineData if imagePath is valid and exists
            if (!imagePath.isNullOrBlank()) {
                val file = File(imagePath)
                if (file.exists()) {
                    val base64Image = encodeImageToBase64(file)
                    if (base64Image != null) {
                        val inlineDataObj = JSONObject().apply {
                            put("mimeType", "image/jpeg")
                            put("data", base64Image)
                        }
                        partsArray.put(JSONObject().apply { put("inlineData", inlineDataObj) })
                    }
                }
            }

            val contentsArray = JSONArray().apply {
                put(JSONObject().apply {
                    put("role", "user")
                    put("parts", partsArray)
                })
            }

            val requestJson = JSONObject().apply {
                put("contents", contentsArray)
                val generationConfig = JSONObject().apply {
                    put("responseMimeType", "application/json")
                }
                put("generationConfig", generationConfig)
            }

            val requestBody = requestJson.toString().toRequestBody("application/json".toMediaType())
            val request = Request.Builder()
                .url(url)
                .post(requestBody)
                .build()

            val response = client.newCall(request).execute()
            val responseString = response.body?.string()

            if (!response.isSuccessful || responseString.isNullOrBlank()) {
                return@withContext Result.failure(Exception("Gagal menghubungi Gemini AI (HTTP ${response.code})"))
            }

            val jsonResp = JSONObject(responseString)
            val candidates = jsonResp.optJSONArray("candidates")
            val firstCandidate = candidates?.optJSONObject(0)
            val content = firstCandidate?.optJSONObject("content")
            val parts = content?.optJSONArray("parts")
            val responseText = parts?.optJSONObject(0)?.optString("text") ?: ""

            // Clean json text if wrapped in markdown code blocks
            val cleanJson = responseText.trim()
                .removePrefix("```json")
                .removePrefix("```")
                .removeSuffix("```")
                .trim()

            val productJson = JSONObject(cleanJson)
            val name = productJson.optString("name", if (barcode.isNotBlank()) "Produk Barcode $barcode" else "Produk AI Baru")
            val categoryRaw = productJson.optString("category", "Lainnya")
            val category = when {
                categoryRaw.contains("Makan", ignoreCase = true) -> "Makanan"
                categoryRaw.contains("Minum", ignoreCase = true) -> "Minuman"
                categoryRaw.contains("Snack", ignoreCase = true) || categoryRaw.contains("Cemilan", ignoreCase = true) -> "Snack"
                else -> "Lainnya"
            }
            val purchasePrice = productJson.optDouble("purchasePrice", 0.0)
            val sellingPrice = productJson.optDouble("sellingPrice", 0.0)
            val stock = productJson.optInt("stock", 10)
            val resSku = productJson.optString("sku", barcode)

            Result.success(
                AiProductInfo(
                    name = name,
                    category = category,
                    purchasePrice = purchasePrice,
                    sellingPrice = sellingPrice,
                    stock = stock,
                    sku = resSku
                )
            )
        } catch (e: Exception) {
            e.printStackTrace()
            Result.failure(e)
        }
    }

    suspend fun recognizeProductFromImage(
        imageFile: File,
        catalogNames: List<String> = emptyList()
    ): Result<String> = withContext(Dispatchers.IO) {
        val apiKey = BuildConfig.GEMINI_API_KEY
        if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY") {
            return@withContext Result.failure(Exception("Kunci API Gemini belum dikonfigurasi di Secrets AI Studio."))
        }

        try {
            val url = "https://generativelanguage.googleapis.com/v1beta/models/gemini-3.5-flash:generateContent?key=$apiKey"

            val promptText = buildString {
                append("Anda adalah sistem pengenal visual produk kasir retail/minimarket.\n")
                append("Tugas Anda: Analisis foto produk yang disertakan dan sebutkan nama/merek/jenis barang tersebut secara ringkas dan spesifik (contoh: 'Indomie Goreng', 'Pocari Sweat 500ml', 'Aqua 600ml', 'Chitato').\n")
                if (catalogNames.isNotEmpty()) {
                    append("\nDaftar produk yang tersedia di katalog toko saat ini:\n")
                    catalogNames.take(50).forEach { append("- $it\n") }
                    append("\nJika produk pada foto cocok atau sangat mirip dengan salah satu nama di katalog di atas, utamakan mengembalikan nama produk persis sesuai katalog.\n")
                }
                append("\nKEMBALIKAN HANYA OBJEK JSON MURNI DENGAN FORMAT TEPAT:\n")
                append("{\n  \"keyword\": \"Indomie Goreng\"\n}")
            }

            val partsArray = JSONArray()
            partsArray.put(JSONObject().apply { put("text", promptText) })

            val base64Image = encodeImageToBase64(imageFile)
            if (base64Image == null) {
                return@withContext Result.failure(Exception("Gagal memproses gambar foto produk."))
            }

            val inlineDataObj = JSONObject().apply {
                put("mimeType", "image/jpeg")
                put("data", base64Image)
            }
            partsArray.put(JSONObject().apply { put("inlineData", inlineDataObj) })

            val contentsArray = JSONArray().apply {
                put(JSONObject().apply {
                    put("role", "user")
                    put("parts", partsArray)
                })
            }

            val requestJson = JSONObject().apply {
                put("contents", contentsArray)
                put("generationConfig", JSONObject().apply {
                    put("responseMimeType", "application/json")
                })
            }

            val requestBody = requestJson.toString().toRequestBody("application/json".toMediaType())
            val request = Request.Builder()
                .url(url)
                .post(requestBody)
                .build()

            val response = client.newCall(request).execute()
            val responseString = response.body?.string()

            if (!response.isSuccessful || responseString.isNullOrBlank()) {
                return@withContext Result.failure(Exception("Gagal menganalisis foto via AI (HTTP ${response.code})"))
            }

            val jsonResp = JSONObject(responseString)
            val candidates = jsonResp.optJSONArray("candidates")
            val firstCandidate = candidates?.optJSONObject(0)
            val content = firstCandidate?.optJSONObject("content")
            val parts = content?.optJSONArray("parts")
            val responseText = parts?.optJSONObject(0)?.optString("text") ?: ""

            val cleanJson = responseText.trim()
                .removePrefix("```json")
                .removePrefix("```")
                .removeSuffix("```")
                .trim()

            val resObj = JSONObject(cleanJson)
            val keyword = resObj.optString("keyword", "").trim()

            if (keyword.isNotBlank()) {
                Result.success(keyword)
            } else {
                Result.failure(Exception("Produk tidak dikenali dari foto."))
            }
        } catch (e: Exception) {
            e.printStackTrace()
            Result.failure(e)
        }
    }

    private fun encodeImageToBase64(file: File): String? {
        return try {
            val bitmap = BitmapFactory.decodeFile(file.absolutePath) ?: return null
            val maxDim = 800
            val width = bitmap.width
            val height = bitmap.height
            val scaledBitmap = if (width > maxDim || height > maxDim) {
                val ratio = Math.min(maxDim.toFloat() / width, maxDim.toFloat() / height)
                Bitmap.createScaledBitmap(bitmap, (width * ratio).toInt(), (height * ratio).toInt(), true)
            } else {
                bitmap
            }
            val baos = ByteArrayOutputStream()
            scaledBitmap.compress(Bitmap.CompressFormat.JPEG, 80, baos)
            Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
        } catch (e: Exception) {
            null
        }
    }
}
