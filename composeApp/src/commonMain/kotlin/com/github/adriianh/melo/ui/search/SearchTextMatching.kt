package com.github.adriianh.melo.ui.search

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight

private const val SEARCH_HIGHLIGHT_BG_ALPHA = 0.16f
private val WHITESPACE_REGEX = Regex("\\s+")

/**
 * Maps a single character to lowercase folded ASCII (1-to-1) so highlight indices
 * align directly with the original string.
 */
private fun foldSearchChar(ch: Char): Char =
    when (ch.lowercaseChar()) {
        'á', 'à', 'â', 'ä', 'ã', 'å' -> 'a'
        'é', 'è', 'ê', 'ë' -> 'e'
        'í', 'ì', 'î', 'ï' -> 'i'
        'ó', 'ò', 'ô', 'ö', 'õ', 'ø' -> 'o'
        'ú', 'ù', 'û', 'ü' -> 'u'
        'ñ' -> 'n'
        'ç' -> 'c'
        'ý', 'ÿ' -> 'y'
        else -> ch.lowercaseChar()
    }

internal fun foldForSearch(input: String): String =
    buildString(input.length) {
        input.forEach { ch -> append(foldSearchChar(ch)) }
    }

internal fun tokenizeSearchQuery(query: String): List<String> =
    foldForSearch(query)
        .trim()
        .split(WHITESPACE_REGEX)
        .filter { it.isNotBlank() }
        .distinct()

internal fun buildHighlightedTitle(
    title: String,
    query: String,
    highlightColor: Color,
): AnnotatedString {
    val tokens = tokenizeSearchQuery(query)
    val foldedTitle = if (tokens.isEmpty()) "" else foldForSearch(title)
    val rawRanges = if (tokens.isEmpty()) emptyList() else collectMatchedRanges(foldedTitle, tokens)
    if (rawRanges.isEmpty()) return AnnotatedString(title)

    val mergedRanges = mutableListOf<IntRange>()
    rawRanges.sortedBy { it.first }.forEach { range ->
        val previous = mergedRanges.lastOrNull()
        if (previous != null && range.first <= previous.last + 1) {
            mergedRanges[mergedRanges.lastIndex] = previous.first..maxOf(previous.last, range.last)
        } else {
            mergedRanges.add(range)
        }
    }

    val highlightStyle =
        SpanStyle(
            color = highlightColor,
            background = highlightColor.copy(alpha = SEARCH_HIGHLIGHT_BG_ALPHA),
            fontWeight = FontWeight.SemiBold,
        )

    return buildAnnotatedString {
        append(title)
        mergedRanges.forEach { range ->
            addStyle(highlightStyle, start = range.first, end = range.last + 1)
        }
    }
}

private fun collectMatchedRanges(
    foldedTitle: String,
    tokens: List<String>,
): List<IntRange> =
    buildList {
        tokens.forEach { token ->
            var startIndex = 0
            while (startIndex <= foldedTitle.length - token.length) {
                val matchIndex = foldedTitle.indexOf(token, startIndex = startIndex)
                if (matchIndex < 0) break
                add(matchIndex until (matchIndex + token.length))
                startIndex = matchIndex + token.length
            }
        }
    }
