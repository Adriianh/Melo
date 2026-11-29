package com.github.adriianh.melo.ui.palette

import com.github.adriianh.melo.ui.search.foldForSearch
import com.github.adriianh.melo.ui.search.tokenizeSearchQuery
import kotlin.math.ln

private const val SCORE_EXACT_TITLE = 120f
private const val SCORE_TITLE_PREFIX = 90f
private const val SCORE_TITLE_WORD_PREFIX = 70f
private const val SCORE_TITLE_CONTAINS = 50f
private const val SCORE_SUBTITLE_OR_KEYWORD = 30f
private const val SCORE_TOKEN_COVERAGE_BONUS = 15f

private const val HOUR_MS = 3_600_000L
private const val DAY_MS = 24 * HOUR_MS
private const val RECENCY_BOOST_1H = 24f
private const val RECENCY_BOOST_24H = 16f
private const val RECENCY_BOOST_7D = 8f
private const val RECENCY_BOOST_OLDER = 3f
private const val FREQUENCY_SCALE = 8f
private const val MAX_FRECENCY_BOOST = 40f

internal object PaletteMatcher {
    /**
     * Scores a candidate using accent/case-insensitive AND-token matching.
     * Returns null when not all query tokens match across title, subtitle, and keywords.
     */
    fun scoreMatch(
        query: String,
        title: String,
        subtitle: String? = null,
        keywords: List<String> = emptyList(),
        prefixBoost: Float = 0f,
        frecencyBoost: Float = 0f,
    ): Float? {
        val tokens = tokenizeSearchQuery(query)
        if (tokens.isEmpty()) return null

        val foldedQuery = foldForSearch(query).trim()
        val foldedTitle = foldForSearch(title)
        val foldedSubtitle = subtitle?.let(::foldForSearch).orEmpty()
        val foldedKeywords = keywords.map(::foldForSearch)

        val haystack =
            buildString {
                append(foldedTitle)
                if (foldedSubtitle.isNotEmpty()) {
                    append(' ')
                    append(foldedSubtitle)
                }
                foldedKeywords.forEach { kw ->
                    if (kw.isNotEmpty()) {
                        append(' ')
                        append(kw)
                    }
                }
            }

        return if (!tokens.all { token -> haystack.contains(token) }) {
            null
        } else {
            val titleWords = foldedTitle.split(' ', '-', '_', '/').filter { it.isNotEmpty() }
            val baseScore =
                when {
                    foldedTitle == foldedQuery -> SCORE_EXACT_TITLE
                    foldedTitle.startsWith(foldedQuery) -> SCORE_TITLE_PREFIX
                    tokens.all { token -> titleWords.any { word -> word.startsWith(token) } } ->
                        SCORE_TITLE_WORD_PREFIX
                    tokens.all { token -> foldedTitle.contains(token) } -> SCORE_TITLE_CONTAINS
                    else -> SCORE_SUBTITLE_OR_KEYWORD
                }
            val titleTokenMatches = tokens.count { token -> foldedTitle.contains(token) }
            val coverageBonus = (titleTokenMatches.toFloat() / tokens.size) * SCORE_TOKEN_COVERAGE_BONUS
            baseScore + coverageBonus + prefixBoost + frecencyBoost
        }
    }

    fun computeFrecencyBoost(
        useCount: Int,
        lastUsedEpochMs: Long,
        nowEpochMs: Long,
    ): Float {
        if (useCount <= 0) return 0f
        val ageMs = (nowEpochMs - lastUsedEpochMs).coerceAtLeast(0L)
        val recency =
            when {
                ageMs <= HOUR_MS -> RECENCY_BOOST_1H
                ageMs <= DAY_MS -> RECENCY_BOOST_24H
                ageMs <= 7 * DAY_MS -> RECENCY_BOOST_7D
                else -> RECENCY_BOOST_OLDER
            }
        val frequency = ln((useCount + 1).toDouble()).toFloat() * FREQUENCY_SCALE
        return (recency + frequency).coerceAtMost(MAX_FRECENCY_BOOST)
    }
}
