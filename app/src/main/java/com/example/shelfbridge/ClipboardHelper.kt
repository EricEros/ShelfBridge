package com.example.shelfbridge

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context

object ClipboardHelper {
    private val isbnRegex = Regex("""\b(?:97[89][-\s]?)?\d{9}[\dXx]\b""")
    private val bulletRegex = Regex("""^([-*•]|\d+[.)])\s+""")

    fun copyText(context: Context, label: String, text: String) {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText(label, text))
    }

    fun readText(context: Context): String {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        return cm.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString().orEmpty()
    }

    fun parseBooksFromClipboard(raw: String): List<BookItem> {
        val lines = raw.lines().map { it.trim() }.filter { it.isNotBlank() }
        if (lines.isEmpty()) return emptyList()

        val candidateLines = if (lines.size > 1) {
            lines.filter { line ->
                bulletRegex.containsMatchIn(line) || line.contains("**") || isbnRegex.containsMatchIn(line)
            }
        } else {
            lines
        }

        val effectiveLines = candidateLines.ifEmpty { listOf(lines.first()) }

        return effectiveLines.mapIndexedNotNull { idx, rawLine ->
            val isbn = isbnRegex.find(rawLine)?.value?.replace("-", "")?.replace(" ", "").orEmpty()
            val cleaned = rawLine
                .replace(bulletRegex, "")
                .replace("**", "")
                .replace("*", "")
                .trim()

            if (cleaned.length < 3) return@mapIndexedNotNull null

            val titleOnly = cleaned
                .replace(Regex("""\(?ISBN[:\s-]*[0-9Xx-]+\)?.*$""", RegexOption.IGNORE_CASE), "")
                .split(Regex("""\s+[—–-]\s+|\s+by\s+"""), limit = 2)
                .first()
                .trim()
                .trim('"', '\'', '“', '”')
                .ifBlank { cleaned }

            BookItem(
                id = "ai_${System.nanoTime()}_$idx",
                title = titleOnly,
                metadata = if (isbn.isNotBlank()) "From AI • ISBN $isbn" else "From AI • Tap to check library",
                searchQuery = isbn.ifBlank { titleOnly }
            )
        }
    }
}
