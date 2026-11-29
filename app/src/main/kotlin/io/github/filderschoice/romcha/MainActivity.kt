package io.github.filderschoice.romcha

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.mutableStateOf
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import androidx.lifecycle.lifecycleScope
import io.github.filderschoice.romcha.backup.DecodeResult
import io.github.filderschoice.romcha.backup.ImportResult
import io.github.filderschoice.romcha.backup.SettingsFileCodec
import io.github.filderschoice.romcha.backup.SettingsFileIo
import io.github.filderschoice.romcha.backup.SettingsTransfer
import io.github.filderschoice.romcha.backup.SharedPrefsFiles
import io.github.filderschoice.romcha.core.media.MediaListenerService
import io.github.filderschoice.romcha.core.media.PlaybackMonitor
import io.github.filderschoice.romcha.feature.overlay.DisplaySettingsStore
import io.github.filderschoice.romcha.feature.overlay.OverlayChannel
import io.github.filderschoice.romcha.feature.overlay.OverlayEvent
import io.github.filderschoice.romcha.feature.overlay.OverlayService
import io.github.filderschoice.romcha.feature.overlay.OverlaySettingsReset
import io.github.filderschoice.romcha.feature.overlay.session.PersistentResolutionCache
import io.github.filderschoice.romcha.ui.HomeActions
import io.github.filderschoice.romcha.ui.PermissionActions
import io.github.filderschoice.romcha.ui.RomchaApp
import io.github.filderschoice.romcha.ui.SettingsFileActions
import io.github.filderschoice.romcha.ui.UpdateState
import io.github.filderschoice.romcha.ui.UpdateUiModel
import io.github.filderschoice.romcha.update.UpdateChecker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * 起動画面。権限案内（F-APP-01）、URL 入力（F-VID-05）、共有の受信（F-VID-04）、免責表示（F-APP-04）、
 * OSS ライセンス（F-APP-03）、更新の確認（F-APP-02）、MediaSession の診断表示（M0 の Q-02 確認用）を持つ。
 */
class MainActivity : ComponentActivity() {
    private val status =
        mutableStateOf(PermissionStatus(overlay = false, notificationAccess = false, postNotifications = false))
    private lateinit var monitor: PlaybackMonitor
    private val updateState = mutableStateOf<UpdateState>(UpdateState.Idle)
    private val updateChecker by lazy { UpdateChecker(userAgent = "Romcha/${BuildConfig.VERSION_NAME}") }

    private val notificationPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { refreshStatus() }

    private val exportSettingsFile =
        registerForActivityResult(ActivityResultContracts.CreateDocument(SettingsFileIo.MIME)) { uri ->
            if (uri != null) {
                lifecycleScope.launch {
                    val done = SettingsFileIo.write(this@MainActivity, uri)
                    toast(if (done) R.string.settings_export_done else R.string.settings_export_failed)
                }
            }
        }

    private val importSettingsFile =
        registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null) lifecycleScope.launch { toast(loadSettings(uri)) }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        monitor = PlaybackMonitor(this)
        DisplaySettingsStore.init(this)
        refreshStatus()
        setContent {
            RomchaApp(
                status = status.value,
                nowPlaying = monitor.state,
                update = UpdateUiModel(BuildConfig.VERSION_NAME, updateState.value),
                actions = actions,
            )
        }
        if (savedInstanceState == null) handleShare(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleShare(intent)
    }

    override fun onResume() {
        super.onResume()
        refreshStatus()
        monitor.start()
    }

    override fun onPause() {
        monitor.stop()
        super.onPause()
    }

    private fun refreshStatus() {
        status.value =
            PermissionStatus(
                overlay = Settings.canDrawOverlays(this),
                notificationAccess = packageName in NotificationManagerCompat.getEnabledListenerPackages(this),
                postNotifications =
                    ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) ==
                        PackageManager.PERMISSION_GRANTED,
            )
    }

    private fun toast(message: Int) = Toast.makeText(this, message, Toast.LENGTH_LONG).show()

    /**
     * 選ばれたファイルの設定を読み込む（BL-124）。先に全体を検証し、通ったものだけオーバーレイを止めて適用する。
     * 拒否した時は設定を何も変えない。利用者へ伝える文言を返す。
     */
    private suspend fun loadSettings(uri: Uri): Int {
        val text = SettingsFileIo.read(this, uri) ?: return R.string.settings_import_unreadable
        val rejected = SettingsFileCodec.decode(text) as? DecodeResult.Rejected
        if (rejected != null) return SettingsFileIo.messageFor(rejected.reason)
        actions.stopOverlay()
        val result = withContext(Dispatchers.IO) { SettingsTransfer(SharedPrefsFiles(this@MainActivity)).import(text) }
        // 保存に失敗しても一部は書き換わっているため、結果によらず保存値を読み直して表示と揃える
        DisplaySettingsStore.reload(this)
        return when (result) {
            ImportResult.Applied -> R.string.settings_import_done
            ImportResult.WriteFailed -> R.string.settings_import_write_failed
            is ImportResult.Rejected -> SettingsFileIo.messageFor(result.reason)
        }
    }

    /** 公式アプリの「共有」から URL を受け取り、オーバーレイで開いて公式アプリへ戻る（F-VID-04）。 */
    private fun handleShare(intent: Intent?) {
        if (intent?.action != Intent.ACTION_SEND) return
        val videoId =
            SharedTextHandler.videoIdFrom(
                intent.getStringExtra(Intent.EXTRA_TEXT),
                intent.getStringExtra(Intent.EXTRA_SUBJECT),
            )
        if (videoId == null) {
            Toast.makeText(this, R.string.share_no_video, Toast.LENGTH_LONG).show()
            return
        }
        if (openVideo(videoId)) finish()
    }

    private fun openVideo(videoId: String): Boolean {
        OverlayChannel.requestVideo(videoId)
        val started = OverlayService.start(this)
        if (!started) Toast.makeText(this, R.string.overlay_permission_required, Toast.LENGTH_LONG).show()
        return started
    }

    private fun openSettings(
        primary: Intent,
        fallback: Intent,
    ) {
        try {
            startActivity(primary)
        } catch (ignored: ActivityNotFoundException) {
            startActivity(fallback)
        }
    }

    private val settingsFileActions =
        object : SettingsFileActions {
            override fun exportSettings() {
                exportSettingsFile.launch(SettingsFileIo.DEFAULT_NAME)
            }

            override fun importSettings() {
                importSettingsFile.launch(arrayOf("*/*"))
            }
        }

    private val permissionActions =
        object : PermissionActions {
            override fun requestOverlay() =
                openSettings(
                    Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, "package:$packageName".toUri()),
                    Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION),
                )

            override fun requestNotificationAccess() {
                val component = ComponentName(this@MainActivity, MediaListenerService::class.java).flattenToString()
                openSettings(
                    Intent(Settings.ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS)
                        .putExtra(Settings.EXTRA_NOTIFICATION_LISTENER_COMPONENT_NAME, component),
                    Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS),
                )
            }

            override fun openAppInfo() =
                openSettings(
                    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, "package:$packageName".toUri()),
                    Intent(Settings.ACTION_SETTINGS),
                )

            override fun requestPostNotifications() =
                notificationPermission.launch(
                    Manifest.permission.POST_NOTIFICATIONS,
                )
        }

    private val actions =
        object : HomeActions, SettingsFileActions by settingsFileActions, PermissionActions by permissionActions {
            override fun startOverlay() {
                if (!OverlayService.start(this@MainActivity)) {
                    Toast.makeText(this@MainActivity, R.string.overlay_permission_required, Toast.LENGTH_LONG).show()
                }
            }

            override fun stopOverlay() {
                OverlayChannel.send(OverlayEvent.StopRequested)
                OverlayService.stop(this@MainActivity)
            }

            override fun openVideo(videoId: String) {
                this@MainActivity.openVideo(videoId)
            }

            override fun checkForUpdate() {
                if (updateState.value == UpdateState.Checking) return
                updateState.value = UpdateState.Checking
                lifecycleScope.launch {
                    updateState.value = UpdateState.Done(updateChecker.check(BuildConfig.VERSION_NAME))
                }
            }

            override fun clearResolutionCache() {
                PersistentResolutionCache.shared(this@MainActivity).clear()
                OverlayChannel.send(OverlayEvent.ResolutionCacheCleared)
                Toast.makeText(this@MainActivity, R.string.cache_cleared, Toast.LENGTH_LONG).show()
            }

            override fun resetSettings() {
                stopOverlay()
                OverlaySettingsReset.resetAll(this@MainActivity)
                Toast.makeText(this@MainActivity, R.string.reset_done, Toast.LENGTH_LONG).show()
            }

            override fun openReleasePage() {
                try {
                    startActivity(Intent(Intent.ACTION_VIEW, UpdateChecker.RELEASES_PAGE.toUri()))
                } catch (ignored: ActivityNotFoundException) {
                    Toast.makeText(this@MainActivity, R.string.update_no_browser, Toast.LENGTH_LONG).show()
                }
            }
        }
}
