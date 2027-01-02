package com.droiddeck.launcher.session

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import com.droiddeck.launcher.frontend.Library
import com.droiddeck.launcher.stores.Store

/** How long added games and non-Steam shortcuts ran in DroidDeck. Steam counts the games it runs under their own app id. */
object PlayTime {
    private const val FILE = "play_time"
    private const val MINUTE_MS = 60_000L
    private const val SHORTCUT_BIT = 0x80000000uL

    /** Changes with every saved stretch of time. */
    var revision by mutableIntStateOf(0)
        private set

    /** The 32-bit id of a shortcut, which a Steam session carries in the upper half of a 64-bit one. Null for Steam's own games. */
    internal fun key(id: String?): String? {
        val value = id?.toULongOrNull() ?: return null
        val app = if (value > UInt.MAX_VALUE.toULong()) value shr 32 else value
        return app.takeIf { it and SHORTCUT_BIT != 0uL }?.toString()
    }

    internal fun playing(mode: String, suspended: Boolean, firstFrame: Boolean, gameId: String?, focusedApp: Long?): String? = when {
        suspended || !firstFrame -> null
        mode == SessionService.MODE_RUN -> key(gameId)
        mode == SessionService.MODE_STEAM -> key(focusedApp?.toString())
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
