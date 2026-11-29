package io.github.filderschoice.romcha.ui

/** 設定のファイルへの書き出しと読み込み（BL-124）。ファイルは利用者がファイル選択画面で選ぶ。 */
interface SettingsFileActions {
    /** 設定をファイルへ書き出す。保存先は利用者が選ぶ。 */
    fun exportSettings()

    /** 設定をファイルから読み込む。現在の設定は置き換わり、オーバーレイは止める。 */
    fun importSettings()
}

/** アプリ画面の操作。 */
interface HomeActions : SettingsFileActions {
    fun requestOverlay()

    fun requestNotificationAccess()

    fun requestPostNotifications()

    fun startOverlay()

    fun stopOverlay()

    fun openVideo(videoId: String)

    /** 更新を確認する（F-APP-02。押した時だけ通信する） */
    fun checkForUpdate()

    /** 動画特定のキャッシュ（タイトル・チャンネル名・長さ → 動画ID）を消す。別の動画のチャットが出る時の対処 */
    fun clearResolutionCache()

    /** ウィンドウと表示の設定（NG ワードを含む）を初期値へ戻す。オーバーレイは止める。バックアップ・クラッシュ情報のスイッチは変えない */
    fun resetSettings()

    /** 最新リリースのダウンロードページを開く */
    fun openReleasePage()
}
