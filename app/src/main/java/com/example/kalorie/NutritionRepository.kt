
package com.example.kalorie

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.ensureActive
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.io.IOException
import kotlin.coroutines.coroutineContext
import android.util.Log
class NutritionRepository {

    suspend fun searchProducts(query: String, page: Int): ProductPage =
        withContext(Dispatchers.IO) {

            val encoded = URLEncoder.encode(query.trim(), "UTF-8")

            val url = URL(
                "https://world.openfoodfacts.org/cgi/search.pl" +
                        "?search_terms=$encoded" +
                        "&search_simple=1" +
                        "&action=process" +
                        "&json=1" +
                        "&page=$page&page_size=$PAGE_SIZE" +
                        "&fields=code,product_name,nutriments"
            )

            var attempt = 0
            val maxAttempts = 4

            while (true) {
                coroutineContext.ensureActive()
                attempt++

                val connection =
                    url.openConnection() as HttpURLConnection

                try {
                    connection.requestMethod = "GET"
                    connection.connectTimeout = 10000
                    connection.readTimeout = 10000

                    connection.setRequestProperty(
                        "User-Agent",
                        "Kalorie/1.0 (kontakt@example.com)"
                    )

                    connection.setRequestProperty(
                        "Accept",
                        "application/json"
                    )

                    val status = connection.responseCode

                    if (status !in 200..299) {
                        Log.e(
                            "NutritionAPI",
                            "HTTP $status, URL: ${url}"
                        )

                        val errorBody = connection.errorStream
                            ?.bufferedReader()
                            ?.use { it.readText() }

                        Log.e(
                            "NutritionAPI",
                            "Odpowiedź serwera: $errorBody"
                        )
                        throw ApiException(status)
                    }

                    val response = connection.inputStream
                        .bufferedReader(Charsets.UTF_8)
                        .use { it.readText() }

                    val root = JSONObject(response)
                    val products = root.getJSONArray("products")

                    val result = mutableListOf<FoodProduct>()

                    for (i in 0 until products.length()) {
                        val product = products.getJSONObject(i)

                        val name = product.optString("product_name")
                        val code = product.optString("code")

                        if (name.isBlank() || code.isBlank()) {
                            continue
                        }

                        val nutrients =
                            product.optJSONObject("nutriments")
                                ?: continue

                        if (!nutrients.has("energy-kcal_100g")) {
                            continue
                        }

                        result.add(
                            FoodProduct(
                                code = code,
                                name = name,
                                nutritionPer100g = Nutrition(
                                    calories = nutrients.optDouble(
                                        "energy-kcal_100g", 0.0
                                    ),
                                    protein = nutrients.optDouble(
                                        "proteins_100g", 0.0
                                    ),
                                    fat = nutrients.optDouble(
                                        "fat_100g", 0.0
                                    ),
                                    carbs = nutrients.optDouble(
                                        "carbohydrates_100g", 0.0
                                    ),
                                    fiber = nutrients.optDouble(
                                        "fiber_100g", 0.0
                                    )
                                )
                            )
                        )
                    }

                    return@withContext ProductPage(result, hasNextPage(page, products.length(), root.optLong("count", -1)))

                } catch (e: ApiException) {
                    val retryable = e.statusCode in listOf(
                        429, 502, 503, 504
                    )

                    if (!retryable || attempt >= maxAttempts) {
                        throw e
                    }

                } catch (e: IOException) {
                    if (attempt >= maxAttempts) {
                        throw e
                    }

                } finally {
                    connection.disconnect()
                }

                delay(attempt * 1000L)
            }

            @Suppress("UNREACHABLE_CODE")
            error("Unreachable")
        }
}

class ApiException(val statusCode: Int) :
    Exception("Błąd HTTP: $statusCode")
