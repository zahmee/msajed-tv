package com.msajed.tv.data

import android.content.Context
import com.msajed.tv.domain.Places
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException

/** Reads the bundled places list once, off the main thread. */
object PlacesSource {
    private const val ASSET = "places_sa.tsv"

    @Volatile private var cached: Places? = null

    suspend fun load(context: Context): Places = cached ?: withContext(Dispatchers.IO) {
        try {
            context.applicationContext.assets.open(ASSET).bufferedReader(Charsets.UTF_8)
                .useLines { Places.parse(it) }.also { cached = it }
        } catch (_: IOException) {
            Places(emptyList()) // coordinates can still be typed
        }
    }
}
