package com.msajed.tv.domain

import java.nio.ByteBuffer
import java.util.zip.CRC32

/**
 * Carries the settings inside a PNG picture, in a chunk of its own that other programs skip.
 * TVs have no file picker and an app may not read other files on a USB stick, but it may read pictures.
 */
object SettingsPicture {
    private const val CHUNK = "msAj"
    private const val SIGNATURE_BYTES = 8
    private const val END_BYTES = 12 // the closing chunk, always the last one

    fun embed(png: ByteArray, text: String): ByteArray {
        val body = CHUNK.toByteArray(Charsets.US_ASCII) + text.toByteArray()
        val chunk = ByteBuffer.allocate(body.size + 8).putInt(body.size - 4).put(body).putInt(crc(body)).array()
        val end = png.size - END_BYTES
        return png.copyOfRange(0, end) + chunk + png.copyOfRange(end, png.size)
    }

    /** Null when there are no settings in it, or they were damaged on the way. */
    fun extract(png: ByteArray): String? {
        val data = ByteBuffer.wrap(png)
        var at = SIGNATURE_BYTES
        while (at + 12 <= png.size) {
            val length = data.getInt(at)
            if (length < 0 || length > png.size - at - 12) return null
            val body = png.copyOfRange(at + 4, at + 8 + length)
            if (String(body, 0, 4, Charsets.US_ASCII) == CHUNK) {
                return if (data.getInt(at + 8 + length) == crc(body)) String(body, 4, length, Charsets.UTF_8) else null
            }
            at += length + 12
        }
        return null
    }

    private fun crc(body: ByteArray) = CRC32().apply { update(body) }.value.toInt()
}
