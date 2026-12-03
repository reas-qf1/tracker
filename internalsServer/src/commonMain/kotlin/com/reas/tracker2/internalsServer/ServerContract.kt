package com.reas.tracker2.internalsServer

import com.reas.tracker2.shared.RawEvent
import com.reas.tracker2.shared.RawScrobble
import com.reas.tracker2.shared.Scrobble

interface ServerContract {
    suspend fun submit(events: List<RawEvent>): List<Scrobble>

    suspend fun submitManual(scrobbles: List<RawScrobble>): List<Scrobble>
}
