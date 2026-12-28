package com.droiddeck.launcher.session

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PlayTimeTest {
    private val shortcut = 0x80000005L
    private val other = 0x80000006L

    private fun playing(
        mode: String, suspended: Boolean = false, firstFrame: Boolean = true, gameId: String? = null, focused: Long? = null,
    ) = PlayTime.playing(mode, suspended, firstFrame, gameId, focused)

    @Test fun bothFormsOfAShortcutIdNameTheSameGame() {
        val long = java.lang.Long.toUnsignedString((shortcut shl 32) or 0x02000000L)
        assertEquals(shortcut.toString(), PlayTime.key(long))
        assertEquals(shortcut.toString(), PlayTime.key(shortcut.toString()))
        assertNull(PlayTime.key(null))
        assertNull(PlayTime.key("0"))
    }

    @Test fun steamsOwnGamesAreLeftToSteam() {
        assertNull(PlayTime.key("769"))
        assertNull(PlayTime.key("1091500"))
        assertNull(playing(SessionService.MODE_STEAM, focused = 1091500))
        assertNull(playing(SessionService.MODE_RUN, gameId = "1091500"))
    }

    @Test fun aGameWithoutSteamIsTheOneTheSessionStarted() {
        assertEquals("$shortcut", playing(SessionService.MODE_RUN, gameId = "$shortcut", focused = other))
    }

    @Test fun withSteamOnlyTheGameInFrontCounts() {
        assertEquals("$other", playing(SessionService.MODE_STEAM, gameId = "$shortcut", focused = other))
        assertNull(playing(SessionService.MODE_STEAM, gameId = "$shortcut", focused = 769))
        assertNull(playing(SessionService.MODE_STEAM, gameId = "$shortcut", focused = null))
    }

    @Test fun aSuspendedOrStartingSessionIsNotPlaying() {
        assertNull(playing(SessionService.MODE_RUN, suspended = true, gameId = "$shortcut"))
        assertNull(playing(SessionService.MODE_RUN, firstFrame = false, gameId = "$shortcut"))
    }

    @Test fun timeIsSplitIntoHoursAndMinutes() {
        assertNull(PlayTime.split(59_999))
        assertEquals(0L to 1L, PlayTime.split(60_000))
        assertEquals(2L to 5L, PlayTime.split(125 * 60_000L))
    }
}
