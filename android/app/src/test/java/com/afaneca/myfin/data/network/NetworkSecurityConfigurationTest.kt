package com.afaneca.myfin.data.network

import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import org.junit.Assert.*
import org.junit.Test
import org.w3c.dom.Element

class NetworkSecurityConfigurationTest {
    private fun xml(path: String) = DocumentBuilderFactory.newInstance().apply {
        isNamespaceAware = true
    }.newDocumentBuilder().parse(File("src/$path"))

    @Test fun manifestActivatesPlatformCertificateTrust() {
        val application = xml("main/AndroidManifest.xml").getElementsByTagName("application").item(0) as Element
        assertEquals("@xml/network_security_config", application.getAttributeNS(
            "http://schemas.android.com/apk/res/android", "networkSecurityConfig"))
    }

    @Test fun everyFlavorTrustsSystemAndUserCasWithHttpsRequiredInProduction() {
        for ((flavor, cleartext) in listOf("main" to "false", "dev" to "true")) {
            val document = xml("$flavor/res/xml/network_security_config.xml")
            val config = document.getElementsByTagName("base-config").item(0) as Element
            assertEquals(cleartext, config.getAttribute("cleartextTrafficPermitted"))
            val anchors = config.getElementsByTagName("certificates")
            assertEquals(setOf("system", "user"), (0 until anchors.length).map {
                (anchors.item(it) as Element).getAttribute("src")
            }.toSet())
            assertEquals(0, document.getElementsByTagName("debug-overrides").length)
        }
    }
}
