package com.example.shelfbridge

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

class DiscoveryController(
    private val context: Context,
    private val scope: CoroutineScope
) {
    private val storage = LibraryStorage(context)
    private val repository = BookSearchRepository()

    val libraries = mutableStateListOf<LibraryTarget>().apply {
        addAll(AppDefaults.BuiltInLibraries)
        addAll(storage.loadCustomLibraries())
    }

    var selectedLibrary by mutableStateOf(libraries.first())
    var searchText by mutableStateOf("")
    var isSearching by mutableStateOf(false)
    var showAddLibraryDialog by mutableStateOf(false)

    val books = mutableStateListOf<BookItem>().apply { addAll(AppDefaults.SampleBooks) }
    val checkedBookIds = mutableStateListOf<String>()

    fun runKeywordSearch() {
        if (isSearching) return
        scope.launch {
            isSearching = true
            val result = repository.searchBooks(searchText)
            isSearching = false
            result.onSuccess { fetched ->
                if (fetched.isEmpty() && searchText.isNotBlank()) {
                    Toast.makeText(context, "No matching books found", Toast.LENGTH_SHORT).show()
                } else {
                    books.clear()
                    books.addAll(fetched)
                }
            }.onFailure { err ->
                Toast.makeText(context, "Search error: ${err.message}", Toast.LENGTH_LONG).show()
            }
        }
    }

    fun launchAiBookFinder(aiTarget: AiTarget) {
        val query = searchText.trim()
        if (query.isBlank()) {
            Toast.makeText(context, "Enter a topic or partial title first", Toast.LENGTH_SHORT).show()
            return
        }
        val prompt = buildFuzzyBookPrompt(query)
       // ClipboardHelper.copyText(context, "ShelfBridge AI Prompt", prompt)

        val hint = if (aiTarget.domain == "duckduckgo.com") {
            "Opening Duck.ai — tap the up-arrow (↑) to send!"
        } else {
            "Opening ${aiTarget.name}..."
        }
        Toast.makeText(context, hint, Toast.LENGTH_SHORT).show()
        openBrowserTab(aiTarget.buildPromptUrl(prompt))
    }

    fun copyPromptForExternalAi() {
        val query = searchText.trim()
        if (query.isBlank()) {
            Toast.makeText(context, "Enter a topic or partial title first", Toast.LENGTH_SHORT).show()
            return
        }
        val prompt = "Find exact book titles, authors, and ISBNs matching: \"$query\""
        ClipboardHelper.copyText(context, "ShelfBridge AI Prompt", prompt)
        Toast.makeText(context, "Copied prompt for Firefox / Comet AI", Toast.LENGTH_SHORT).show()
    }

    fun pasteBooksFromClipboard() {
        val parsed = ClipboardHelper.parseBooksFromClipboard(ClipboardHelper.readText(context))
        if (parsed.isEmpty()) {
            Toast.makeText(context, "Clipboard is empty", Toast.LENGTH_SHORT).show()
            return
        }
        books.addAll(0, parsed)
        Toast.makeText(context, "Added ${parsed.size} book(s) from clipboard", Toast.LENGTH_SHORT).show()
    }

    fun openBookInLibrary(book: BookItem) {
        if (!checkedBookIds.contains(book.id)) {
            checkedBookIds.add(book.id)
        }
        openBrowserTab(selectedLibrary.buildSearchUrl(book.searchQuery))
    }

    fun addCustomLibrary(name: String, urlTemplate: String) {
        val cleanName = name.trim()
        val cleanUrl = urlTemplate.trim()
        if (cleanName.isBlank() || !cleanUrl.startsWith("http")) {
            Toast.makeText(context, "Enter a valid name and https:// URL", Toast.LENGTH_SHORT).show()
            return
        }
        val newTarget = LibraryTarget(
            id = "custom_${System.nanoTime()}",
            name = cleanName,
            urlTemplate = cleanUrl,
            isCustom = true
        )
        libraries.add(newTarget)
        storage.saveCustomLibraries(libraries)
        selectedLibrary = newTarget
        showAddLibraryDialog = false
        Toast.makeText(context, "Saved $cleanName", Toast.LENGTH_SHORT).show()
    }

    fun removeCustomLibrary(target: LibraryTarget) {
        if (!target.isCustom) return
        libraries.remove(target)
        storage.saveCustomLibraries(libraries)
        if (selectedLibrary.id == target.id) {
            selectedLibrary = libraries.first()
        }
    }

fun findLibraryUrlWithAi(libraryName: String) {
    val queryName = libraryName.trim().ifBlank { "Project Gutenberg" }
    val prompt = "What is the exact website search results URL for $queryName, replacing the search term with {QUERY}?"
    ClipboardHelper.copyText(context, "Library URL Prompt", prompt)
    openBrowserTab(AppDefaults.AiTargets.first().buildPromptUrl(prompt))
}

    fun removeBook(book: BookItem) {
        books.remove(book)
        checkedBookIds.remove(book.id)
    }

    fun clearAllBooks() {
        books.clear()
        checkedBookIds.clear()
    }

    private fun openBrowserTab(url: String) {
        val uri = Uri.parse(url)
        try {
            val intent = CustomTabsIntent.Builder().setShowTitle(true).build()
            intent.intent.putExtra(
                Intent.EXTRA_REFERRER,
                Uri.parse("https://${uri.host ?: "google.com"}/")
            )
            intent.launchUrl(context, uri)
        } catch (e: ActivityNotFoundException) {
            context.startActivity(Intent(Intent.ACTION_VIEW, uri))
        }
    }
}
private fun buildFuzzyBookPrompt(query: String): String {
    return "A library patron may have misremembered, misspelled, or loosely described a book: \"$query\". " +
            "List the most likely real books (including phonetic or close title matches) with full title, author, and ISBN."
}