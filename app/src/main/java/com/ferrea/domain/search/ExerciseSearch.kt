package com.ferrea.domain.search

import java.text.Normalizer

/**
 * Forgiving exercise-name search, shared by the library, the picker and the archive. Pure Kotlin.
 *
 * A query is split into words, and every word must be found in the name. A word is found when it
 * appears inside the name (so "bench" finds "Barbell Bench Press", with or without capitals,
 * accents or extra spaces) or, for words of four letters or more, when it is a small typo of the
 * start of a name word ("benhc", "romainan", "dumbel"). Short words must match exactly, so "ez"
 * does not turn into every three-letter name.
 */
object ExerciseSearch {

    /** Words of at least this many letters may contain one typo; [LONG_WORD_LETTERS] or more, two. */
    private const val TYPO_MIN_LETTERS = 4
    private const val LONG_WORD_LETTERS = 8

    /** True when [name] matches [query]. A blank query matches everything. */
    fun matches(name: String, query: String): Boolean {
        val queryWords = words(query)
        if (queryWords.isEmpty()) return true
        val normalizedName = normalize(name)
        val nameWords = words(name)
        return queryWords.all { word ->
            normalizedName.contains(word) || nameWords.any { isTypoOfStart(word, it) }
        }
    }

    private fun isTypoOfStart(word: String, nameWord: String): Boolean {
        if (word.length < TYPO_MIN_LETTERS) return false
        val allowed = if (word.length >= LONG_WORD_LETTERS) 2 else 1
        // Against the whole word, and against the same number of letters from its start, so a
        // half-typed word with a typo still matches.
        return distance(word, nameWord) <= allowed ||
            distance(word, nameWord.take(word.length)) <= allowed
    }

    private fun words(text: String): List<String> =
        normalize(text).split(' ').filter { it.isNotEmpty() }

    /** Lowercase, accents removed, anything that is not a letter or digit becomes a single space. */
    internal fun normalize(text: String): String =
        Normalizer.normalize(text, Normalizer.Form.NFD)
            .replace(Regex("\\p{M}"), "")
            .lowercase()
            .map { if (it.isLetterOrDigit()) it else ' ' }
            .joinToString("")
            .trim()
            .replace(Regex(" +"), " ")

    /** Edit distance where swapping two neighbouring letters counts as one edit. */
    internal fun distance(a: String, b: String): Int {
        if (a == b) return 0
        val d = Array(a.length + 1) { IntArray(b.length + 1) }
        for (i in 0..a.length) d[i][0] = i
        for (j in 0..b.length) d[0][j] = j
        for (i in 1..a.length) {
            for (j in 1..b.length) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                var best = minOf(d[i - 1][j] + 1, d[i][j - 1] + 1, d[i - 1][j - 1] + cost)
                if (i > 1 && j > 1 && a[i - 1] == b[j - 2] && a[i - 2] == b[j - 1]) {
                    best = minOf(best, d[i - 2][j - 2] + 1)
                }
                d[i][j] = best
            }
        }
        return d[a.length][b.length]
    }
}
