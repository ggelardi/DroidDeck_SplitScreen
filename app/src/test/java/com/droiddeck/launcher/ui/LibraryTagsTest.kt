package com.droiddeck.launcher.ui

import com.droiddeck.launcher.frontend.Library
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LibraryTagsTest {
    private fun game(id: Int, source: String = Library.ADDED) =
        LibraryEntry("app:$id", source, "Game $id", Library.SteamGame(id, "Game $id", null, Library.ADDED, source = source), null, true)

    @Test fun tagsSurviveSaving() {
        val tags = mapOf("app:-5" to setOf("RPG", "Co-op"), "app:-6" to setOf("RPG"))
        assertEquals(tags, decodeTags(encodeTags(tags)))
        assertEquals(emptyMap<String, Set<String>>(), decodeTags(setOf("broken")))
    }

    @Test fun aTypedTagIsTidiedAndJoinsTheOneInUse() {
        assertEquals("To finish", tagFor("  To   finish ", emptyList()))
        assertEquals("RPG", tagFor("rpg", listOf("RPG")))
        assertEquals("a b", tagFor("a\tb", emptyList()))
        assertNull(tagFor("   ", emptyList()))
        assertEquals(30, tagFor("x".repeat(80), emptyList())?.length)
    }

    @Test fun namesAreListedOnceInAlphabeticalOrder() {
        assertEquals(listOf("Action", "co-op", "RPG"), sortedTags(listOf("RPG", "co-op", "RPG", "rpg", "Action")))
        assertEquals(COMMON_TAGS, sortedTags(COMMON_TAGS))
    }

    @Test fun renamingMovesEveryGameAndJoinsATagThatExists() {
        val tags = mapOf("a" to setOf("RPG", "Action"), "b" to setOf("JRPG"), "c" to setOf("Horror"))
        assertEquals(
            mapOf("a" to setOf("Action", "JRPG"), "b" to setOf("JRPG"), "c" to setOf("Horror")), renamedTag(tags, "RPG", "JRPG"),
        )
    }

    @Test fun deletingTakesTheTagOffEveryGame() {
        assertEquals(mapOf("a" to setOf("Action")), withoutTag(mapOf("a" to setOf("RPG", "Action"), "b" to setOf("RPG")), "RPG"))
    }

    @Test fun searchingPutsWordsThatStartWithTheQueryFirst() {
        assertEquals(listOf("RPG", "JRPG"), searchTags(listOf("Action", "JRPG", "RPG"), "rp"))
        assertEquals(listOf("Visual novel"), searchTags(COMMON_TAGS, "nov"))
        assertEquals(COMMON_TAGS, searchTags(COMMON_TAGS, " "))
        assertEquals(emptyList<String>(), searchTags(COMMON_TAGS, "zzz"))
    }

    @Test fun theFilterCountsOnlyCustomGamesThatAreStillListed() {
        val tags = mapOf("app:-5" to setOf("RPG", "Co-op"), "app:-6" to setOf("RPG"), "app:-7" to setOf("Gone"), "app:-8" to setOf("Store"))
        val listed = listOf(game(-5), game(-6), game(-8, source = "gog"))
        assertEquals(listOf("Co-op" to 1, "RPG" to 2), tagCounts(listed, tags))
    }
}
