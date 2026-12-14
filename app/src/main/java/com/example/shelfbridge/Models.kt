package com.example.shelfbridge

import android.net.Uri

data class LibraryTarget(
    val id: String,
    val name: String,
    val urlTemplate: String,
    val isCustom: Boolean = false
) {
    fun buildSearchUrl(rawQuery: String): String {
        val cleanQuery = rawQuery.trim()
        // Build BiblioCommons URLs directly via Uri.Builder so the host & path never get mangled
        if (id in listOf("rcpl", "smcl", "sfpl")) {
            return Uri.Builder()
                .scheme("https")
                .authority(id + "." + "bibliocommons.com")
                .appendPath("v2")
                .appendPath("search")
                .appendQueryParameter("query", cleanQuery)
                .appendQueryParameter("searchType", "keyword")
                .build()
                .toString()
        }
        val encoded = Uri.encode(cleanQuery)
        return if (urlTemplate.contains("{QUERY}")) {
            urlTemplate.replace("{QUERY}", encoded)
        } else {
            urlTemplate.trim() + encoded
        }
    }
}


data class AiTarget(
    val name: String,
    val subdomain: String,
    val domain: String,
    val pathSegment: String,
    val queryParamName: String?
) {
    fun buildPromptUrl(prompt: String): String {
        val builder = Uri.Builder()
            .scheme("https")
            .authority("$subdomain.$domain")
        if (pathSegment.isNotBlank()) {
            builder.appendPath(pathSegment)
        }
        if (queryParamName != null) {
            builder.appendQueryParameter(queryParamName, prompt.take(280))
            if (subdomain == "www" && domain == "google.com") {
                builder.appendQueryParameter("udm", "50")
            } else if (domain == "duckduckgo.com") {
                builder.appendQueryParameter("ia", "chat")
                builder.appendQueryParameter("prompt", prompt.take(280))
            }
        }
        return builder.build().toString()
    }
}

data class BookItem(
    val id: String,
    val title: String,
    val metadata: String,
    val searchQuery: String
)

object AppDefaults {
    val BuiltInLibraries = listOf(
        LibraryTarget(
            id = "rcpl",
            name = "Redwood City Public Library",
            urlTemplate = "https://" + "rcpl." + "bibliocommons.com{QUERY}&searchType=keyword"
        ),
        LibraryTarget(
            id = "smcl",
            name = "San Mateo County Libraries",
            urlTemplate = "https://" + "smcl." + "bibliocommons.com{QUERY}&searchType=keyword"
        ),
        LibraryTarget(
            id = "sfpl",
            name = "San Francisco Public Library",
            urlTemplate = "https://" + "sfpl." + "bibliocommons.com{QUERY}&searchType=keyword"
        ),
        LibraryTarget(
            id = "openlib",
            name = "Open Library",
            urlTemplate = "https://" + "openlibrary.org/search?q={QUERY}"
        ),
        LibraryTarget(
            id = "gutenberg",
            name = "Project Gutenberg",
            urlTemplate = "https://" + "www." + "gutenberg.org/ebooks/search/?query={QUERY}"
        ),
        LibraryTarget(
            id = "archive",
            name = "Internet Archive",
            urlTemplate = "https://" + "archive.org/search?query={QUERY}"
        )
    )

    val AiTargets = listOf(
        AiTarget("Google AI", "www", "google.com", "search", "q"),
        AiTarget("Duck.ai", "www", "duckduckgo.com", "", "q")
    )

    val SampleBooks = listOf(
        BookItem("b1", "Numerical Recipes: The Art of Scientific Computing", "Press, Teukolsky, Vetterling • ISBN 0521880688", "0521880688"),
        BookItem("b2", "The Art of Computer Programming, Vol. 1", "Donald E. Knuth • ISBN 0201896834", "0201896834"),
        BookItem("b3", "Geometric Algebra for Computer Science", "Dorst, Fontijne, Mann • ISBN 0123749425", "Geometric Algebra for Computer Science"),
        BookItem("b4", "Obscure Out-of-Print Monograph Example", "A. N. Author • Test 'Not Found' Flow", "Nonexistent Book Title 99999")
    )
}

