package com.example.aicontactassistant.utils

/**
 * Pure Kotlin implementation of Levenshtein edit distance and similarity scoring.
 */
object LevenshteinUtil {

    /**
     * Computes the Levenshtein edit distance between two strings.
     */
    fun distance(a: String, b: String): Int {
        val la = a.length
        val lb = b.length
        if (la == 0) return lb
        if (lb == 0) return la

        val dp = Array(la + 1) { IntArray(lb + 1) }
        for (i in 0..la) dp[i][0] = i
        for (j in 0..lb) dp[0][j] = j

        for (i in 1..la) {
            for (j in 1..lb) {
                val cost = if (a[i - 1].lowercaseChar() == b[j - 1].lowercaseChar()) 0 else 1
                dp[i][j] = minOf(
                    dp[i - 1][j] + 1,       // deletion
                    dp[i][j - 1] + 1,       // insertion
                    dp[i - 1][j - 1] + cost // substitution
                )
            }
        }
        return dp[la][lb]
    }

    /**
     * Returns a similarity ratio in [0.0, 1.0].
     * 1.0 = identical strings, 0.0 = completely different.
     */
    fun similarity(a: String, b: String): Double {
        if (a.isEmpty() && b.isEmpty()) return 1.0
        val maxLen = maxOf(a.length, b.length)
        return 1.0 - distance(a, b).toDouble() / maxLen
    }
}
