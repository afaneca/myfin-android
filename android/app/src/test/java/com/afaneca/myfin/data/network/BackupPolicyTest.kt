package com.afaneca.myfin.data.network

import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import org.junit.Assert.*
import org.junit.Test
import org.w3c.dom.Element

class BackupPolicyTest {
    private fun xml(path: String) = DocumentBuilderFactory.newInstance().apply { isNamespaceAware = true }
        .newDocumentBuilder().parse(File("src/main/$path"))

    @Test fun legacyAndModernBackupRulesExcludeTheActualCredentialDataStore() {
        val legacy = xml("res/xml/backup_rules.xml").documentElement
        assertExcluded(legacy)
        val modern = xml("res/xml/data_extraction_rules.xml")
        for (section in listOf("cloud-backup", "device-transfer")) {
            assertExcluded(modern.getElementsByTagName(section).item(0) as Element)
        }
        val application = xml("AndroidManifest.xml").getElementsByTagName("application").item(0) as Element
        val ns = "http://schemas.android.com/apk/res/android"
        assertEquals("@xml/backup_rules", application.getAttributeNS(ns, "fullBackupContent"))
        assertEquals("@xml/data_extraction_rules", application.getAttributeNS(ns, "dataExtractionRules"))
    }

    private fun assertExcluded(section: Element) {
        val exclusions = section.getElementsByTagName("exclude")
        assertTrue((0 until exclusions.length).any { index ->
            val element = exclusions.item(index) as Element
            element.getAttribute("domain") == "file" && element.getAttribute("path") == "datastore/settings.preferences_pb"
        })
    }
}
