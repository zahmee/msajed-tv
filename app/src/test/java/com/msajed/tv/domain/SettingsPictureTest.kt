package com.msajed.tv.domain

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.awt.image.BufferedImage
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import javax.imageio.ImageIO

class SettingsPictureTest {
    private val image = BufferedImage(40, 20, BufferedImage.TYPE_INT_RGB).apply { setRGB(3, 4, 0x123456) }
    private val png = ByteArrayOutputStream().also { ImageIO.write(image, "png", it) }.toByteArray()
    private val text = "sname=جامع الهدى\nilat=21"

    @Test fun settingsComeBackAndThePictureStaysAPicture() {
        val carrier = SettingsPicture.embed(png, text)
        assertEquals(text, SettingsPicture.extract(carrier))
        val shown = ImageIO.read(ByteArrayInputStream(carrier))
        assertNotNull(shown)
        assertEquals(0x123456, shown.getRGB(3, 4) and 0xFFFFFF)
        assertArrayEquals(png.takeLast(12).toByteArray(), carrier.takeLast(12).toByteArray())
    }

    @Test fun ordinaryDamagedAndCutPicturesGiveNothing() {
        assertNull(SettingsPicture.extract(png))
        assertNull(SettingsPicture.extract(ByteArray(0)))
        assertNull(SettingsPicture.extract(ByteArray(500) { -1 }))
        val carrier = SettingsPicture.embed(png, text)
        assertNull(SettingsPicture.extract(carrier.copyOf().also { it[it.size - 20]++ })) // inside the text
        for (size in 0 until carrier.size - 12) assertNull(SettingsPicture.extract(carrier.copyOf(size)))
    }
}
