package io.github.filderschoice.romcha

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

/** 設定・閲覧履歴を端末内にのみ保持する（N-06）ため、クラウドバックアップと端末間移行の対象にしていないことを確かめる。 */
class BackupRulesTest {
    private val rules = File("src/main/res/xml/data_extraction_rules.xml")

    private fun excludes(section: String): List<String> {
        val doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(rules)
        val node = doc.getElementsByTagName(section).item(0) as org.w3c.dom.Element
        val items = node.getElementsByTagName("exclude")
        return (0 until items.length).map { (items.item(it) as org.w3c.dom.Element).getAttribute("domain") }
    }

    @Test
    fun クラウドバックアップと端末間移行はすべての保存先を対象外にする() {
        val expected = listOf("root", "file", "database", "sharedpref")
        assertEquals(expected, excludes("cloud-backup"))
        assertEquals(expected, excludes("device-transfer"))
        assertFalse(rules.readText().contains("<include"))
    }

    @Test
    fun マニフェストは自動バックアップを許可せずバックアップエージェントも持たない() {
        val manifest = File("src/main/AndroidManifest.xml").readText()
        assertTrue(manifest.contains("android:allowBackup=\"false\""))
        assertFalse(manifest.contains("backupAgent"))
        assertTrue(manifest.contains("android:dataExtractionRules=\"@xml/data_extraction_rules\""))
    }
}
