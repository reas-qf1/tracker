package com.reas.tracker2.internalsServer.mbid

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class SuspendLazy<T>(
    private val initializer: suspend () -> T,
) {
    private val mutex = Mutex()

    @Volatile private var initialized = false
    private var value: Any? = null

    @Suppress("UNCHECKED_CAST")
    suspend operator fun invoke(): T {
        if (initialized) return value as T
        return mutex.withLock {
            if (!initialized) {
                value = initializer()
                initialized = true
            }
            value as T
        }
    }
}
