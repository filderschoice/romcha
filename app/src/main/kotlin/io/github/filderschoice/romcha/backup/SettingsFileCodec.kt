package io.github.filderschoice.romcha.backup

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonObjectBuilder
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.floatOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put

/** 設定ファイルを読み込めなかった理由（BL-123）。画面の文言を選ぶのに使う。 */
enum class RejectReason {
    /** 大きすぎる（設定ファイルではない） */
    TOO_LARGE,

    /** JSON として読めない */
    NOT_JSON,

    /** Romcha の設定ファイルではない */
    NOT_ROMCHA,

    /** 対応していない版（新しい版のアプリで書き出したファイルなど） */
    UNSUPPORTED_VERSION,

    /** 対象外の名前・キー・型の値が含まれている */
    BAD_CONTENT,
}

sealed interface DecodeResult {
    /** 検証を通った内容（保存先の名前 → キーと値。値は Boolean・Int・Long・Float・String のいずれか） */
    data class Ok(
        val files: Map<String, Map<String, Any>>,
    ) : DecodeResult

    data class Rejected(
        val reason: RejectReason,
    ) : DecodeResult
}

/**
 * 設定ファイル（JSON）の書き出しと検証つきの読み込み（BL-123）。Android に依存しない。
 *
 * 形式は `{"format":"romcha-settings","version":1,"prefs":{"<保存先>":{"<キー>":{"type":"float","value":0.8}}}}`。
 * 値に型を持たせるのは、SharedPreferences が Int・Long・Float を区別するため（型が違うと読み出しで例外になる）。
 * 読み込みは全体を検証してから結果を返し、1 つでも不正があれば何も返さない。
 */
object SettingsFileCodec {
    const val FORMAT = "romcha-settings"
    const val VERSION = 1

    /**
     * 対象の保存先。自動バックアップの対象（`data_extraction_rules.xml`）から、クラッシュ情報の送信の同意
     * （`crash_reporting`）を除いたもの。同意はファイルを開くだけで切り替わらないよう、端末ごとに本人が選ぶ。
     */
    val TARGETS: List<String> = listOf("overlay", "display")

    /** これを超える文字数のファイルは読まない（NG ワードを含めても数 KB なので十分に大きい上限） */
    const val MAX_CHARS = 1_000_000

    private val keyPattern = Regex("[A-Za-z0-9_.]{1,64}")
    private val json = Json { prettyPrint = true }

    fun encode(files: Map<String, Map<String, Any?>>): String {
        val prefs =
            buildJsonObject {
                for (name in TARGETS) {
                    val values = files[name] ?: continue
                    put(
                        name,
                        buildJsonObject {
                            for ((key, value) in values.toSortedMap()) {
                                typed(value)?.let { put(key, it) }
                            }
                        },
                    )
                }
            }
        val root =
            buildJsonObject {
                put("format", FORMAT)
                put("version", VERSION)
                put("prefs", prefs)
            }
        return json.encodeToString(JsonObject.serializer(), root)
    }

    fun decode(text: String): DecodeResult {
        if (text.length > MAX_CHARS) return DecodeResult.Rejected(RejectReason.TOO_LARGE)
        val root =
            runCatching { Json.parseToJsonElement(text) }.getOrNull() as? JsonObject
                ?: return DecodeResult.Rejected(RejectReason.NOT_JSON)
        if (root.string("format") != FORMAT) return DecodeResult.Rejected(RejectReason.NOT_ROMCHA)
        if ((root["version"] as? JsonPrimitive)?.intOrNull != VERSION) {
            return DecodeResult.Rejected(RejectReason.UNSUPPORTED_VERSION)
        }
        val prefs = root["prefs"] as? JsonObject ?: return DecodeResult.Rejected(RejectReason.BAD_CONTENT)
        val files = LinkedHashMap<String, Map<String, Any>>()
        for ((name, element) in prefs) {
            files[name] = parseFile(name, element) ?: return DecodeResult.Rejected(RejectReason.BAD_CONTENT)
        }
        return DecodeResult.Ok(files)
    }

    private fun parseFile(
        name: String,
        element: JsonElement,
    ): Map<String, Any>? {
        if (name !in TARGETS || element !is JsonObject) return null
        val values = LinkedHashMap<String, Any>()
        for ((key, entry) in element) {
            if (!keyPattern.matches(key)) return null
            values[key] = parseValue(entry) ?: return null
        }
        return values
    }

    private fun parseValue(entry: JsonElement): Any? {
        val obj = entry as? JsonObject ?: return null
        val value = obj["value"] as? JsonPrimitive ?: return null
        return when (obj.string("type")) {
            "bool" -> value.takeUnless { it.isString }?.booleanOrNull
            "int" -> value.takeUnless { it.isString }?.intOrNull
            "long" -> value.takeUnless { it.isString }?.longOrNull
            "float" -> value.takeUnless { it.isString }?.floatOrNull?.takeIf { it.isFinite() }
            "string" -> value.takeIf { it.isString }?.content
            else -> null
        }
    }

    private fun JsonObject.string(key: String): String? = (this[key] as? JsonPrimitive)?.takeIf { it.isString }?.content

    /** 対応する型だけを書き出す（Set など、このアプリが使わない型は書き出さない）。 */
    private fun typed(value: Any?): JsonObject? =
        when (value) {
            is Boolean -> entry("bool") { put("value", value) }
            is Int -> entry("int") { put("value", value) }
            is Long -> entry("long") { put("value", value) }
            is Float -> if (value.isFinite()) entry("float") { put("value", value) } else null
            is String -> entry("string") { put("value", value) }
            else -> null
        }

    private fun entry(
        type: String,
        body: JsonObjectBuilder.() -> Unit,
    ): JsonObject =
        buildJsonObject {
            put("type", type)
            body()
        }
}
