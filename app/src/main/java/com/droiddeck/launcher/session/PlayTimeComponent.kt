package com.droiddeck.launcher.session

import android.os.SystemClock
import com.droiddeck.launcher.agent.AgentGuest
import com.droiddeck.launcher.core.SessionPart

class PlayTimeComponent : SessionPart() {
    private val clock = PlayClock(SAVE_MS) { game, ms -> PlayTime.add(app(), game, ms) }
    private var running = false
    private var stopped = false

    override fun start() {
        // A cancelled start can stop this part before starting it.
        synchronized(clock) { running = !stopped }
    }

    /** Called on the battery files' own beat, so counting wakes nothing up by itself. */
    fun look() = synchronized(clock) { if (running) clock.look(playing(), SystemClock.uptimeMillis()) }

    override fun stop() = synchronized(clock) {
        stopped = true
        if (!running) return@synchronized
        running = false
        if (SessionState.suspended) clock.look(null, SystemClock.uptimeMillis()) else clock.finish(SystemClock.uptimeMillis())
    }

    private fun playing() = PlayTime.playing(
        SessionState.mode, SessionState.suspended, SessionState.firstFrameSeen, SessionState.gameId, AgentGuest.focusedApp,
    )

    private companion object {
        const val SAVE_MS = 5 * 60_000L
    }
}
