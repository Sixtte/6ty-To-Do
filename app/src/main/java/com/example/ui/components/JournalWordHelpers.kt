package com.example.ui.components

import com.example.data.JournalEntryEntity
import java.util.Locale

data class WeightedWord(
    val text: String,
    val count: Int
)

private val STOP_WORDS = setOf(
    "the", "and", "for", "with", "that", "this", "from", "have", "has", "had",
    "was", "were", "are", "but", "not", "you", "your", "our", "out", "all",
    "very", "just", "got", "get", "day", "today", "into", "over", "about",
    "some", "they", "them", "then", "than", "when", "what", "who", "how",
    "can", "will", "would", "could", "should", "been", "being", "also",
    "really", "felt", "feel", "feeling", "made", "make", "good", "nice",
    "great", "had", "did", "does", "its", "it's", "she", "her", "his", "him"
)

private val TOKEN_REGEX = Regex("[A-Za-z][A-Za-z'-]{2,}")

fun extractWeightedWords(entries: List<JournalEntryEntity>): List<WeightedWord> {
    val counts = LinkedHashMap<String, Int>()
    for (entry in entries) {
        val combined = "${entry.itemOne} ${entry.itemTwo}"
        TOKEN_REGEX.findAll(combined).forEach { match ->
            val raw = match.value.trim('-', '\'')
            val lower = raw.lowercase(Locale.ROOT)
            if (lower.length < 3 || lower in STOP_WORDS) return@forEach
            val display = lower.replaceFirstChar { it.titlecase(Locale.ROOT) }
            counts[display] = (counts[display] ?: 0) + 1
        }
    }
    return counts.entries
        .map { WeightedWord(text = it.key, count = it.value) }
        .sortedByDescending { it.count }
}

fun extractHighlightWords(
    itemOne: String,
    itemTwo: String,
    maxWords: Int = 6
): List<String> {
    val seen = LinkedHashSet<String>()
    val combined = "$itemOne $itemTwo"
    TOKEN_REGEX.findAll(combined).forEach { match ->
        if (seen.size >= maxWords) return@forEach
        val raw = match.value.trim('-', '\'')
        val lower = raw.lowercase(Locale.ROOT)
        if (lower.length < 3 || lower in STOP_WORDS) return@forEach
        seen.add(lower.replaceFirstChar { it.titlecase(Locale.ROOT) })
    }
    return seen.toList()
}
