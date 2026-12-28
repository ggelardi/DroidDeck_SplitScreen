package com.droiddeck.launcher.session

import android.content.Context
import android.icu.text.MeasureFormat
import android.icu.util.Measure
import android.icu.util.MeasureUnit
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import com.droiddeck.launcher.frontend.Library
import com.droiddeck.launcher.stores.Store
import java.util.Locale

/** How long added games and non-Steam shortcuts ran in DroidDeck. Steam counts the games it runs under their own app id. */
object PlayTime {
    private const val FILE = "play_time"
    private const val MINUTE_MS = 60_000L
    private const val SHORTCUT_BIT = 0x80000000uL

    /** Changes with every saved stretch of time. */
    var revision by mutableIntStateOf(0)
        private set
    private var format: Pair<Locale, MeasureFormat>? = null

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

    /** Battle.net titles all run under their launcher's id, so none has a time of its own. */
    fun of(context: Context, game: Library.SteamGame): Long? {
        if (game.library != Library.ADDED && game.library != Library.STEAM_SHORTCUT) return null
        if (game.source == Store.BATTLENET.id) return null
        return key(game.profileKey)?.let { context.getSharedPreferences(FILE, Context.MODE_PRIVATE).getLong(it, 0L) }
    }

    internal fun split(ms: Long): Pair<Long, Long>? = (ms / MINUTE_MS).takeIf { it > 0 }?.let { it / 60 to it % 60 }

    fun label(ms: Long, locale: Locale = Locale.getDefault()): String? {
        val (hours, minutes) = split(ms) ?: return null
        val parts = listOfNotNull(
            Measure(hours, MeasureUnit.HOUR).takeIf { hours > 0 },
            Measure(minutes, MeasureUnit.MINUTE).takeIf { minutes > 0 },
        )
        val measures = format?.takeIf { it.first == locale }?.second
            ?: MeasureFormat.getInstance(locale, MeasureFormat.FormatWidth.SHORT).also { format = locale to it }
        return measures.formatMeasures(*parts.toTypedArray())
    }
}
