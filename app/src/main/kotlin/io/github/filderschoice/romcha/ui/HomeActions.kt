package io.github.filderschoice.romcha.ui

/** 設定のファイルへの書き出しと読み込み（BL-124）。ファイルは利用者がファイル選択画面で選ぶ。 */
interface SettingsFileActions {
    /** 設定をファイルへ書き出す。保存先は利用者が選ぶ。 */
    fun exportSettings()

    /** 設定をファイルから読み込む。現在の設定は置き換わり、オーバーレイは止める。 */
    fun importSettings()
}

/** 権限の案内の操作（F-APP-01）。 */
interface PermissionActions {
    fun requestOverlay()

    fun requestNotificationAccess()

    fun requestPostNotifications()

    /** このアプリの情報画面を開く。APK を手動で入れた場合の「制限付き設定を許可」はここのメニューにある */
    fun openAppInfo()
}

/** アプリ画面の操作。 */
interface HomeActions : SettingsFileActions, PermissionActions {
    fun startOverlay()

    fun stopOverlay()

    fun openVideo(videoId: String)

    /** 更新を確認する（F-APP-02。押した時だけ通信する） */
    fun checkForUpdate()

    /** 動画特定のキャッシュ（タイトル・チャンネル名・長さ → 動画ID）を消す。別の動画のチャットが出る時の対処 */
    fun clearResolutionCache()

    /** ウィンドウと表示の設定（NG ワードを含む）を初期値へ戻す。オーバーレイは止める。クラッシュ情報のスイッチは変えない */
    fun resetSettings()

    /** 最新リリースのダウンロードページを開く */
    fun openReleasePage()
}
