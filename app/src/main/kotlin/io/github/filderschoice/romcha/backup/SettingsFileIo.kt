package io.github.filderschoice.romcha.backup

import android.content.Context
import android.net.Uri
import io.github.filderschoice.romcha.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * 設定ファイルの読み書き（BL-124）。保存先と読み込むファイルは、利用者がファイル選択画面（SAF）で選んだ URI だけを使い、
 * ストレージの権限は要らない。入出力は端末外のストレージ（クラウドのドライブなど）で遅くなりうるため、IO スレッドで行う。
 */
internal object SettingsFileIo {
    const val MIME = "application/json"
    const val DEFAULT_NAME = "romcha-settings.json"

    /** 上限の文字数を UTF-8 の最大幅（1 文字 4 バイト）で換算し、超えた分は読まない（巨大なファイルで落ちないように） */
    private const val MAX_BYTES = SettingsFileCodec.MAX_CHARS * 4 + 1

    /** 設定を [uri] へ書き出す。書けたかを返す。 */
    suspend fun write(
        context: Context,
        uri: Uri,
    ): Boolean =
        withContext(Dispatchers.IO) {
            runCatching {
                val text = SettingsTransfer(SharedPrefsFiles(context)).export()
                context.contentResolver.openOutputStream(uri, "wt")?.use {
                    it.write(text.toByteArray(Charsets.UTF_8))
                    true
                } ?: false
            }.getOrDefault(false)
        }

    /** [uri] の内容を文字列で返す。読めなければ null。 */
    suspend fun read(
        context: Context,
        uri: Uri,
    ): String? =
        withContext(Dispatchers.IO) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.use { String(it.readNBytes(MAX_BYTES), Charsets.UTF_8) }
            }.getOrNull()
        }

    /** 検証で拒否した理由に対応する、利用者向けの文言。 */
    fun messageFor(reason: RejectReason): Int =
        when (reason) {
            RejectReason.NOT_JSON,
            RejectReason.NOT_ROMCHA,
            RejectReason.TOO_LARGE,
            -> R.string.settings_import_not_settings
            RejectReason.UNSUPPORTED_VERSION -> R.string.settings_import_unsupported
            RejectReason.BAD_CONTENT -> R.string.settings_import_invalid
        }
}
