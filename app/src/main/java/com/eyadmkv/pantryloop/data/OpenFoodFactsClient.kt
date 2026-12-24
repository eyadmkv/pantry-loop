package com.eyadmkv.pantryloop.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/** A product found in Open Food Facts. Barcode entry is a shortcut, never a requirement. */
data class OffProduct(
    val barcode: String,
    val name: String,
    val brand: String?,
    val quantityText: String?,
)

sealed interface OffResult {
    data class Found(val product: OffProduct) : OffResult
    data object NotFound : OffResult
    data class Failed(val reason: String) : OffResult
}

/**
 * Open Food Facts lookup. Free and open data, no API key (DEC-005, DEC-020).
 * The caller treats any failure as "type it in instead".
 */
class OpenFoodFactsClient(
    private val fetch: suspend (String) -> String = ::httpGet,
) {
    suspend fun lookup(barcode: String): OffResult {
        val trimmed = barcode.trim()
        if (trimmed.isEmpty() || trimmed.any { !it.isDigit() }) {
            return OffResult.Failed("barcode_invalid")
        }
        val url = "https://world.openfoodfacts.org/api/v2/product/$trimmed.json" +
            "?fields=product_name,product_name_ar,brands,quantity,status"
        return try {
            val body = fetch(url)
            val root = JSONObject(body)
            if (root.optInt("status", 0) != 1) return OffResult.NotFound
            val product = root.optJSONObject("product") ?: return OffResult.NotFound
            val name = product.optString("product_name_ar").ifBlank { product.optString("product_name") }
            if (name.isBlank()) return OffResult.NotFound
            OffResult.Found(
                OffProduct(
                    barcode = trimmed,
                    name = name,
                    brand = product.optString("brands").ifBlank { null },
                    quantityText = product.optString("quantity").ifBlank { null },
                ),
            )
        } catch (e: Exception) {
            // No connection is its own answer: nothing is wrong with the app, and
            // the person can still add the item by name.
            val offline = e is java.net.UnknownHostException ||
                e is java.net.ConnectException ||
                e is java.net.SocketTimeoutException ||
                e is javax.net.ssl.SSLException
            OffResult.Failed(if (offline) "offline" else (e.message ?: "network"))
        }
    }

    private companion object {
        suspend fun httpGet(url: String): String = withContext(Dispatchers.IO) {
            val connection = (URL(url).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 8000
                readTimeout = 8000
                setRequestProperty("User-Agent", "PantryLoop/0.1 (local-first pantry app)")
                setRequestProperty("Accept", "application/json")
            }
            try {
                val code = connection.responseCode
                if (code !in 200..299) throw IllegalStateException("http_$code")
                connection.inputStream.bufferedReader().use { it.readText() }
            } finally {
                connection.disconnect()
            }
        }
    }
}
