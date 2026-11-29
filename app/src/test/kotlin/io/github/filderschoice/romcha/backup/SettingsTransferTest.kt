package io.github.filderschoice.romcha.backup

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** 設定のファイルへの書き出しと、検証つきの読み込み（BL-123）。 */
class SettingsTransferTest {
    private class FakePrefs(
        initial: Map<String, Map<String, Any?>> = emptyMap(),
        private val failOn: String? = null,
    ) : PrefsFiles {
        val data = initial.mapValues { it.value.toMutableMap() }.toMutableMap()

        override fun read(name: String): Map<String, Any?> = data[name].orEmpty()

        override fun replace(
            name: String,
            values: Map<String, Any>,
        ): Boolean {
            if (name == failOn) return false
            data[name] = values.toMutableMap()
            return true
        }
    }

    private val sample =
        mapOf(
            "overlay" to
                mapOf<String, Any?>(
                    "opacity" to 0.8f,
                    "x" to 12,
                    "syncOffsetMs" to -1500L,
                    "landscape.width" to 640,
                ),
            "display" to
                mapOf<String, Any?>(
                    "showTime" to true,
                    "ngWords" to "あ\nb\"c\\d",
                    "theme" to "DARK",
                ),
            // 同意の設定は書き出さない
            "crash_reporting" to mapOf<String, Any?>("enabled" to true),
        )

    @Test
    fun 書き出して読み込むと保存値が一致する() {
        val text = SettingsTransfer(FakePrefs(sample)).export()
        val target = FakePrefs()

        assertEquals(ImportResult.Applied, SettingsTransfer(target).import(text))

        assertEquals(sample["overlay"], target.data["overlay"])
        assertEquals(sample["display"], target.data["display"])
    }

    @Test
    fun 同意の設定は書き出さず読み込んでも変えない() {
        val text = SettingsTransfer(FakePrefs(sample)).export()
        assertFalse(text.contains("crash_reporting"))

        val withConsent = text.replace("\"prefs\": {", "\"prefs\": {\n \"crash_reporting\": {},")
        val target = FakePrefs(mapOf("crash_reporting" to mapOf<String, Any?>("enabled" to false)))
        assertEquals(ImportResult.Rejected(RejectReason.BAD_CONTENT), SettingsTransfer(target).import(withConsent))
        assertEquals(false, target.data["crash_reporting"]?.get("enabled"))
    }

    @Test
    fun 読み込みは元の値を置き換え対象外の保存先は変えない() {
        val target =
            FakePrefs(
                mapOf(
                    "overlay" to mapOf<String, Any?>("old" to 1),
                    "display" to mapOf<String, Any?>("showTime" to false),
                ),
            )
        val text = """{"format":"romcha-settings","version":1,"prefs":{"overlay":{"x":{"type":"int","value":5}}}}"""

        assertEquals(ImportResult.Applied, SettingsTransfer(target).import(text))

        assertEquals(mapOf<String, Any?>("x" to 5), target.data["overlay"])
        assertEquals(mapOf<String, Any?>("showTime" to false), target.data["display"])
    }

    @Test
    fun 値の型を区別して復元する() {
        val text =
            SettingsTransfer(
                FakePrefs(
                    mapOf(
                        "overlay" to
                            mapOf<String, Any?>("i" to 1, "l" to 1L, "f" to 1f, "b" to true, "s" to "1"),
                    ),
                ),
            ).export()
        val target = FakePrefs()
        SettingsTransfer(target).import(text)

        val got = target.data.getValue("overlay")
        assertTrue(got["i"] is Int)
        assertTrue(got["l"] is Long)
        assertTrue(got["f"] is Float)
        assertTrue(got["b"] is Boolean)
        assertTrue(got["s"] is String)
    }

    @Test
    fun 対応しない型の値は書き出さない() {
        val text =
            SettingsTransfer(
                FakePrefs(mapOf("overlay" to mapOf<String, Any?>("set" to setOf("a"), "nan" to Float.NaN, "ok" to 1))),
            ).export()

        assertFalse(text.contains("\"set\""))
        assertFalse(text.contains("\"nan\""))
        assertTrue(text.contains("\"ok\""))
    }

    private fun rejects(
        text: String,
        reason: RejectReason,
    ) {
        val target = FakePrefs(mapOf("overlay" to mapOf<String, Any?>("x" to 1)))
        assertEquals(ImportResult.Rejected(reason), SettingsTransfer(target).import(text))
        assertEquals(mapOf<String, Any?>("x" to 1), target.data["overlay"])
    }

    @Test
    fun JSONではない内容は拒否する() {
        rejects("これは設定ファイルではありません", RejectReason.NOT_JSON)
        rejects("[1,2]", RejectReason.NOT_JSON)
        rejects("", RejectReason.NOT_JSON)
    }

    @Test
    fun 別形式のJSONは拒否する() {
        rejects("""{"version":1,"prefs":{}}""", RejectReason.NOT_ROMCHA)
        rejects("""{"format":"other","version":1,"prefs":{}}""", RejectReason.NOT_ROMCHA)
    }

    @Test
    fun 版の違うファイルは拒否する() {
        rejects("""{"format":"romcha-settings","version":2,"prefs":{}}""", RejectReason.UNSUPPORTED_VERSION)
        rejects("""{"format":"romcha-settings","prefs":{}}""", RejectReason.UNSUPPORTED_VERSION)
    }

    @Test
    fun 大きすぎるファイルは拒否する() {
        rejects("x".repeat(SettingsFileCodec.MAX_CHARS + 1), RejectReason.TOO_LARGE)
    }

    @Test
    fun 対象外の名前や不正な値を含むファイルは何も適用せず拒否する() {
        val head = """{"format":"romcha-settings","version":1,"prefs":"""
        rejects(head + """{"language":{}}}""", RejectReason.BAD_CONTENT)
        rejects(head + """{"backup_control":{}}}""", RejectReason.BAD_CONTENT)
        rejects(head + """{"overlay":[]}}""", RejectReason.BAD_CONTENT)
        rejects(head + """{"overlay":{"bad key":{"type":"int","value":1}}}}""", RejectReason.BAD_CONTENT)
        rejects(head + """{"overlay":{"x":{"type":"int","value":"1"}}}}""", RejectReason.BAD_CONTENT)
        rejects(head + """{"overlay":{"x":{"type":"int","value":1.5}}}}""", RejectReason.BAD_CONTENT)
        rejects(head + """{"overlay":{"x":{"type":"string","value":1}}}}""", RejectReason.BAD_CONTENT)
        rejects(head + """{"overlay":{"x":{"type":"bool","value":"true"}}}}""", RejectReason.BAD_CONTENT)
        rejects(head + """{"overlay":{"x":{"type":"set","value":1}}}}""", RejectReason.BAD_CONTENT)
        rejects(head + """{"overlay":{"x":{"value":1}}}}""", RejectReason.BAD_CONTENT)
        rejects(head + """{"overlay":{"x":7}}}""", RejectReason.BAD_CONTENT)
        rejects("""{"format":"romcha-settings","version":1}""", RejectReason.BAD_CONTENT)
        // 先頭の保存先が正しくても、後ろに不正があれば先頭も適用しない
        rejects(
            head + """{"display":{"a":{"type":"int","value":1}},"overlay":{"x":{"type":"int","value":"1"}}}}""",
            RejectReason.BAD_CONTENT,
        )
    }

    @Test
    fun 保存に失敗したら失敗を返す() {
        val text = SettingsTransfer(FakePrefs(sample)).export()
        assertEquals(ImportResult.WriteFailed, SettingsTransfer(FakePrefs(failOn = "overlay")).import(text))
    }
}
