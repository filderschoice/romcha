package io.github.filderschoice.romcha.backup

import android.annotation.SuppressLint
import android.content.Context

/** 設定の保存先（SharedPreferences のファイル）への読み書き。テストでは差し替える。 */
interface PrefsFiles {
    fun read(name: String): Map<String, Any?>

    /** [name] の保存値を [values] へ置き換える（元の値は消す）。書き込めたかを返す。 */
    fun replace(
        name: String,
        values: Map<String, Any>,
    ): Boolean
}

sealed interface ImportResult {
    data object Applied : ImportResult

    /** 検証で拒否した。保存値は何も変えていない。 */
    data class Rejected(
        val reason: RejectReason,
    ) : ImportResult

    /** 検証は通ったが、保存に失敗した。 */
    data object WriteFailed : ImportResult
}

/**
 * 設定のファイルへの書き出しと、ファイルからの読み込み（BL-123）。
 *
 * 読み込みは [SettingsFileCodec.decode] で全体を検証してから書き込む。ファイルに含まれない保存先は変えない。
 * 呼び出し側は、オーバーレイを止めてから [import] を呼び、表示設定は読み込み後に読み直す。
 */
class SettingsTransfer(
    private val files: PrefsFiles,
) {
    fun export(): String = SettingsFileCodec.encode(SettingsFileCodec.TARGETS.associateWith { files.read(it) })

    fun import(text: String): ImportResult =
        when (val decoded = SettingsFileCodec.decode(text)) {
            is DecodeResult.Rejected -> ImportResult.Rejected(decoded.reason)
            is DecodeResult.Ok ->
                if (decoded.files.all { (name, values) -> files.replace(name, values) }) {
                    ImportResult.Applied
                } else {
                    ImportResult.WriteFailed
                }
        }
}

/** 実機の SharedPreferences を使う [PrefsFiles]。 */
class SharedPrefsFiles(
    context: Context,
) : PrefsFiles {
    private val app = context.applicationContext

    override fun read(name: String): Map<String, Any?> = app.getSharedPreferences(name, Context.MODE_PRIVATE).all

    // KTX の edit は commit の成否を返さない。保存に失敗したことを利用者へ伝えるため、あえて commit() の結果を使う
    @SuppressLint("UseKtx")
    override fun replace(
        name: String,
        values: Map<String, Any>,
    ): Boolean =
        app.getSharedPreferences(name, Context.MODE_PRIVATE).let { prefs ->
            val editor = prefs.edit().clear()
            values.forEach { (key, value) ->
                when (value) {
                    is Boolean -> editor.putBoolean(key, value)
                    is Int -> editor.putInt(key, value)
                    is Long -> editor.putLong(key, value)
                    is Float -> editor.putFloat(key, value)
                    is String -> editor.putString(key, value)
                }
            }
            editor.commit()
        }
}
