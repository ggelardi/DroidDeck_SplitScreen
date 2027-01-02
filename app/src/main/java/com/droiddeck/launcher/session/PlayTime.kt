package com.droiddeck.launcher.session

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import com.droiddeck.launcher.frontend.Library
import com.droiddeck.launcher.stores.Store

/** How long games ran in DroidDeck while Steam kept no total for them. */
object PlayTime {
    private const val FILE = "play_time"
    private const val MINUTE_MS = 60_000L
    private const val SHORTCUT_BIT = 0x80000000uL

    /** Changes with every saved stretch of time. */
    var revision by mutableIntStateOf(0)
        private set

    /** The 32-bit app id both launch paths share: Steam runs a shortcut by a 64-bit id that carries it in its upper half. */
    internal fun key(id: String?): String? {
        val value = id?.toULongOrNull()?.takeIf { it > 0uL } ?: return null
        return (if (value > UInt.MAX_VALUE.toULong()) value shr 32 else value).toString()
    }

    internal fun playing(mode: String, suspended: Boolean, firstFrame: Boolean, gameId: String?, focusedApp: Long?): String? = when {
        suspended || !firstFrame -> null
        mode == SessionService.MODE_RUN -> key(gameId)
        // Steam counts the games it runs under their own app id, so only its shortcuts are left.
        mode == SessionService.MODE_STEAM -> key(focusedApp?.toString())?.takeIf { it.toULong() and SHORTCUT_BIT != 0uL }
        else -> null
    }

    fun add(context: Context, key: String, ms: Long) {
        if (ms <= 0) return
        val prefs = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
        prefs.edit().putLong(key, prefs.getLong(key, 0L) + ms).apply()
        revision++
    }

    /** Null for the games Steam counts itself, and for Battle.net titles, which all run under their launcher's id. */
    fun minutes(context: Context, game: Library.SteamGame): Int? {
        if (game.library != Library.ADDED && game.library != Library.STEAM_SHORTCUT) return null
        if (game.source == Store.BATTLENET.id) return null
        return key(game.profileKey)?.let { context.getSharedPreferences(FILE, Context.MODE_PRIVATE).getLong(it, 0L) }?.let { (it / MINUTE_MS).toInt() }?.takeIf { it > 0 }
    }
}
