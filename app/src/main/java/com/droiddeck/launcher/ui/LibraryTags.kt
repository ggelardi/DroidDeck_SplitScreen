package com.droiddeck.launcher.ui

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.droiddeck.launcher.frontend.Library
import com.droiddeck.launcher.session.SessionPrefs

internal object LibraryTags {
    var byGame by mutableStateOf<Map<String, Set<String>>>(emptyMap())
        private set
    var filter by mutableStateOf<String?>(null)
    private var loaded = false

    fun load(context: Context) {
        if (loaded) return
        loaded = true
        byGame = decodeTags(SessionPrefs.libraryTags(context))
    }

    fun toggle(context: Context, key: String, tag: String) = save(context, key, toggled(byGame[key].orEmpty(), tag))

    fun add(context: Context, key: String, typed: String) {
        val tag = tagFor(typed, tagNames(byGame)) ?: return
        save(context, key, byGame[key].orEmpty() + tag)
    }

    private fun save(context: Context, key: String, tags: Set<String>) {
        load(context)
        byGame = if (tags.isEmpty()) byGame - key else byGame + (key to tags)
        SessionPrefs.setLibraryTags(context, encodeTags(byGame))
    }
}

private const val SEPARATOR = '\t'
private const val TAG_LENGTH = 30

internal fun encodeTags(byGame: Map<String, Set<String>>): Set<String> =
    byGame.flatMap { (key, tags) -> tags.map { "$key$SEPARATOR$it" } }.toSet()

internal fun decodeTags(saved: Set<String>): Map<String, Set<String>> =
    saved.filter { SEPARATOR in it }.groupBy({ it.substringBefore(SEPARATOR) }, { it.substringAfter(SEPARATOR) }).mapValues { it.value.toSet() }

internal fun tagNames(byGame: Map<String, Set<String>>): List<String> =
    byGame.values.flatten().distinct().sortedWith(String.CASE_INSENSITIVE_ORDER)

/** The tag [typed] stands for: one in use keeps its spelling, so "rpg" joins "RPG". */
internal fun tagFor(typed: String, known: List<String>): String? {
    val tag = typed.trim().replace(Regex("\\s+"), " ").take(TAG_LENGTH).trim()
    return if (tag.isEmpty()) null else known.firstOrNull { it.equals(tag, ignoreCase = true) } ?: tag
}

internal fun taggable(entry: LibraryEntry): Boolean = entry.source == Library.ADDED && entry.game != null

/** How many of [entries] carry each tag, in the order the filter lists them. */
internal fun tagCounts(entries: List<LibraryEntry>, byGame: Map<String, Set<String>>): List<Pair<String, Int>> {
    val used = entries.filter(::taggable).associate { it.favoriteKey to byGame[it.favoriteKey].orEmpty() }
    return tagNames(used).map { tag -> tag to used.values.count { tag in it } }
}
