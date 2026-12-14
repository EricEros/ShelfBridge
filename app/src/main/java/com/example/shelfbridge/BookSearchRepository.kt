package com.example.shelfbridge

import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

class BookSearchRepository {
    suspend fun searchBooks(query: String): Result<List<BookItem>> = withContext(Dispatchers.IO) {
        if (query.isBlank()) return@withContext Result.success(AppDefaults.SampleBooks)

        val uri = Uri.Builder()
            .scheme("https")
            .authority("openlibrary.org")
            .appendPath("search.json")
            .appendQueryParameter("q", query.trim())
            .appendQueryParameter("limit", "12")
            .build()

        val connection = (URL(uri.toString()).openConnection() as HttpURLConnection).apply {
            connectTimeout = 10000
            readTimeout = 10000
            setRequestProperty("User-Agent", "ShelfBridge/1.0 (Android; LibraryDiscovery)")
        }

        try {
            val code = connection.responseCode
            if (code != HttpURLConnection.HTTP_OK) {
                return@withContext Result.failure(RuntimeException("HTTP $code"))
            }
            val rawResponse = connection.inputStream.bufferedReader().use { it.readText() }
            val docs = JSONObject(rawResponse).optJSONArray("docs")
                ?: return@withContext Result.success(emptyList())

            val results = buildList {
                for (i in 0 until docs.length()) {
                    val doc = docs.optJSONObject(i) ?: continue
                    val title = doc.optString("title").takeIf { it.isNotBlank() } ?: continue
                    val author = doc.optJSONArray("author_name")?.optString(0)?.takeIf { it.isNotBlank() }
                        ?: "Unknown Author"
                    val isbn = doc.optJSONArray("isbn")?.optString(0).orEmpty()
                    val year = doc.optInt("first_publish_year", 0)

                    val yearText = if (year > 0) " ($year)" else ""
                    val isbnText = if (isbn.isNotBlank()) " • ISBN $isbn" else ""

                    add(
                        BookItem(
                            id = "ol_${i}_${title.hashCode()}",
                            title = title,
                            metadata = "$author$yearText$isbnText",
                            searchQuery = isbn.ifBlank { title }
                        )
                    )
                }
            }
            Result.success(results)
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            connection.disconnect()
        }
    }
}
