package com.susobhandash.boringlauncher.data.icons

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AppFilterParserTest {

    @Test
    fun parse_extractsComponentMappingsAndUniqueDrawables() {
        val xml = """
            <?xml version="1.0" encoding="utf-8"?>
            <resources>
                <item component="ComponentInfo{com.example.cam/com.example.cam.Main}" drawable="@drawable/camera_minimal" />
                <item component="ComponentInfo{com.example.mail/com.example.mail.Home}" drawable="mail_minimal.png" />
                <item component="ComponentInfo{com.example.mail2/com.example.mail2.Main}" drawable="mail_minimal" />
                <item component="" drawable="ignored_empty" />
            </resources>
        """.trimIndent()

        val mapping = AppFilterParser.parse(xml.byteInputStream())

        assertEquals(
            "camera_minimal",
            mapping.componentToDrawable[AppFilterParser.componentKey("com.example.cam", "com.example.cam.Main")]
        )
        assertEquals("mail_minimal", mapping.componentToDrawable["ComponentInfo{com.example.mail/com.example.mail.Home}"])
        assertNull(mapping.componentToDrawable[""])
        assertEquals(listOf("camera_minimal", "mail_minimal"), mapping.orderedDrawables)
    }
}
