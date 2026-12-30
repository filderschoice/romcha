<!-- markdownlint-disable-file MD041 -->
<!-- AIエージェント専用設計記録ファイル（ユーザ編集禁止） -->
<!-- このファイルはAIエージェントがプロンプト指示の処理実行時のみ自動更新します。 -->
<!-- schema: records.design.v1 -->

<!-- COPILOT_RECORDS:BEGIN -->

# 実装用プロンプト設計書（Romcha）

## 目的

- YouTube 公式アプリと並べて使う、閲覧専用のフローティングチャットビューワー「Romcha」を、
  同一要件で AI エージェントに再実装させるための設計書。
- 要件の原本は `docs/PLAN.md`。本書は実装済みの内容と、実装上の決定事項を統合したもの。

## 作成の背景

- YouTube 公式アプリは動画を小窓（フローティング／PiP）にできるが、小窓の状態ではチャットが見えなくなる。
  小窓で動画を流したままチャットも追えるよう、フローティングに対応したチャットビューワーとして作った
  （2026-10-04 ユーザー指示。README・`site/index.html` の「作った理由」に同内容を載せる）。

## 対象システム概要

- 対象: Android アプリ（applicationId `io.github.filderschoice.romcha`。デバッグ版は末尾に `.debug` を付けて併存する。ライセンス MIT）
- 前提環境: minSdk 34 / targetSdk 36 / compileSdk 36、JDK 17、Gradle 8.13、AGP 8.13.0、Kotlin 2.0.21
- 動作確認端末: Pixel 8 Pro（実機確認は人手検証。手順は `docs/VERIFICATION.md`）。MediaSession の取得（Q-01。Premium 有り／無し）、
  リプレイ同期（N-02）、ライブ・プレミアの最新追従、M3・M4 と BL-034〜BL-052 の表示・操作、ライブ終了後のリプレイ切り替え（D6）、同名のライブ配信でも今の配信のチャットが出ること（BL-071）、
  「キャッシュを消す」の表示と再取得・誤特定からの回復（BL-073 の C1〜C5）、UI/UX 改善（BL-077〜BL-081。BL-082 の U1〜U9）は確認済み。動画切り替え直後に識別キー（タイトル・チャンネル）が
  混ざる状態は見られず（BL-072。MediaSession は切り替え時に一瞬 `metadata = null` で BUFFERING になり、次の取得で新しい値が揃う。
  1 秒間隔の記録で長さは確認できていない）、特定を遅らせる待ち（デバウンス）は入れない
- 配布: v1.2.0（versionCode 10200。止まった YouTube の再生を再開するボタンと自動再開。BL-116〜BL-119。2026-10-16 に GitHub Release を公開済み。
  タグ `v1.2.0` は `main` の dec5f5e（注釈付き）、署名済み `romcha-v1.2.0.apk` と `.sha256`。APK の SHA-256 は `fb7fc676…5911b` で、
  ビルドした値と `.sha256` が一致。署名の検証（`apksigner verify`）は通り、`releases/latest` は v1.2.0。公開した Release の APK を入れた実機で、
  RELEASE.md の確認（R1〜R3・P1〜P3）と再開機能の 3 点（前面アプリのフォーカスを動かさない手動再開・自動再開と 30 秒 3 回の制限と診断への表示・
  利用者自身の一時停止の再開）の確認が済んだ〈BL-120。ユーザーの報告。機種・版などの詳細は記録していない〉）。
  site（日本語・英語）は v1.2.0 の内容（版の表記と機能カード「再開」）で `gh-pages`（`0ba6dc8`）へ公開済み。公開先の
  <https://filderschoice.github.io/romcha/> と `en/` が「v1.2.0」と「再開」「Resume」のカードを返すことを確認した。
  直前の版は v1.1.0（versionCode 10100。設定画面の再編・日本語と英語の切り替え・配信直後のチャットの案内・site の英語対応・設定のバックアップと初期化。
  BL-094〜BL-115。2026-10-09 に GitHub Release を公開済み。タグ `v1.1.0` は `main` の 686b08f（注釈付き）、署名済み `romcha-v1.1.0.apk` と `.sha256`。
  APK の SHA-256 は `a8bf7df9…fba553` で、ダウンロードした値が `.sha256` と一致し、署名証明書は v1.0.3 と同じ鍵。`releases/latest` は v1.1.0。
  site（日本語・英語）は `gh-pages` へ公開済み。公開後の実機の確認（RELEASE.md の P1〜P3 と R3）は 2026-10-10 に済み。v1.0.3（リリース署名）を入れた Pixel 8 Pro で「更新を確認」が
  「新しい版 1.1.0 が公開されています。」と「ダウンロードページを開く」（`releases/latest` を Chrome で開く）を出し、v1.1.0 の APK を上書きインストールでき、
  設定が残り、「更新を確認」が「最新の版です。」になった）。
  直前の版は v1.0.3（versionCode 10003。クラッシュ情報の送信を追加。BL-088・BL-089・BL-092。署名ビルドの実機で、設定オン時の送信とオフ時の
  非送信を確認済み〈BL-091〉。GitHub Release は 2026-10-04 に作成済み）。直前の版は v1.0.2
  （versionCode 10002。お知らせ帯の色分け・空の一覧の案内文・表示設定の行全体のタップ・HOME 画面の整理・ヘッダーのボタンの大きさの切り替え）の
  GitHub Release を 2026-10-04 に作成済み（タグ `v1.0.2` は `main` の 1c4049c、署名済み `romcha-v1.0.2.apk` と `.sha256`。
  Release の APK の SHA-256 がビルド時の値と一致することを確認済み）。v1.0.1 は 2026-10-02（タグは 8fa99f3）、初版は v1.0.0（2026-09-28）。
  v1.0.1 を入れた端末で新版の通知が出てリリースのページが開くこと（BL-058 の P3）は確認済み。
  リポジトリが非公開（private）の間は、認証なしの `releases/latest` が 404 を返すため「更新を確認」は `NoRelease`
  （「公開されている版はまだありません。」）になり、一般の利用者は Releases も開けなかった（2026-09-28 実機・API で確認）。
  リポジトリは 2026-10-04 に公開（public）済みで、`releases/latest` は認証なしで 200 を返す（API で確認）。
  About の説明・topics を設定し、main に ruleset（ブランチの削除・force push の禁止、Pull Request 必須。Repository admin は bypass）を
  設定し、Dependabot alerts を有効にした（公開直後は Gradle の依存が Dependency graph に未検出。
  dependency submission は .github/workflows/dependency-submission.yml で提出する。
  取り込みと表示は 2026-10-09 に API で確認済み。依存グラフ（SBOM）に 497 パッケージ（okhttp・material3・coil・crashlytics など）が載り、
  Dependabot アラートも出ている。BL-093）。
  公開後の「更新を確認」が最新と判定するかは実機では未確認（BL-058）

## 実装済み機能要件

- プロジェクト雛形と品質ゲート（静的解析・型検査・単体テスト）
- F-CHAT-01/08、N-08: メッセージモデルとチャット応答の解析（`core:chat` の `ChatResponseParser`）
- F-CHAT-10、F-VID-07: InnerTube クライアント（`next` からの continuation 取得・チャット無効の判定、リプレイ／ライブ取得、指数バックオフ）
- F-VID-04/05: YouTube URL からの動画ID抽出（`core:chat` の `VideoUrlParser`）
- F-VID-01/02: 動画の自動特定パイプライン手順1〜4（`core:chat` の `resolve.VideoResolver`）
- F-SYNC-01/02: 公式アプリの MediaSession からの再生状態・メタデータ取得（`core:media` の `PlaybackMonitor`）
- F-OVL-01〜08、F-VIEW-02、F-VID-07: フローティングウィンドウ（`feature:overlay` の `OverlayService`。画面端への退避 BL-049 を含む）
- F-OVL-10/11（BL-116〜BL-118）: 一時停止した公式アプリの再開（ヘッダーの「再開」ボタンと、設定でオンにする自動再開）
- F-APP-01/03/04、F-VID-04/05: アプリ画面（権限案内・共有受信・URL 入力・免責・OSS ライセンス・MediaSession 診断表示）
- F-CHAT-04/05: ライブ・プレミア（公開中・待機中）のチャットのポーリング取得（`core:sync` の `LiveChatSession`）
- F-SYNC-08: ライブ・プレミア中の最新追従表示と表示遅延の設定（`core:sync` の `LiveTimeline`、オーバーレイの設定パネル）
- F-CHAT-06: ライブ・プレミア終了の検知とリプレイへの切り替え待ち（`core:sync` の `LiveChatSession.ended` と `ReplaySwitcher`）
- F-VID-03、N-03: セッション統合（再生検出 → 動画特定 → リプレイ／ライブ取得 → 同期 → オーバーレイ表示。`feature:overlay` の `session` パッケージ）
- F-SYNC-03/04/05: 位置推定・一時停止・シーク判定・速度追従（`core:sync` の `SyncEngine`）
- F-SYNC-06: 同期オフセットの手動補正（`core:sync` の `SyncOffset`。±10 秒・0.5 秒刻み。正の値でチャットを早く表示）。
  `ChatPlayer` がリプレイの同期に使う再生状態の位置へ補正を足す（PLAN 4.5 の「推定位置 + 手動補正」）。
  補正は SharedPreferences `overlay` の `syncOffsetMs` に保存して引き継ぐ。ライブ・プレミアには効かない（表示遅延を使う）
- F-SYNC-07、F-OVL-09: 手動タイマーモード（`core:sync` の `ManualTimer`。再生状態 `PlaybackSnapshot` を開始・停止・位置入力で作る。等速）。
  設定パネル（リプレイ時）の「手動タイマー」でオンにすると、表示中の位置（補正を除く）で停止した状態から始める。
  手動中は `SessionEnvironment.manualTimer` を公式アプリの再生状態の代わりにリプレイの同期へ使い、同期状態を「手動」と表示する。
  ライブ・プレミアは対象外。位置入力（`OverlayFormat.parsePosition`。`h:mm:ss`・`m:ss`・秒数、全角コロン可）の間だけ
  ウィンドウの `FLAG_NOT_FOCUSABLE` を外し（`OverlayWindow.focusable`）、確定・取消で戻す。手動タイマーの状態は保存しない
- F-CHAT-02/03: リプレイの先読み取得とシーク時の再取得（`core:sync` の `ReplaySession`）
- F-CHAT-07: 「上位のチャットのみ」と「すべてのチャット」（既定）の切り替え（アプリの表示設定画面。切り替えると取得をやり直す）
- F-VID-06: URL 入力欄の「クリップボードから貼り付け」（押した時だけクリップボードを読む。自動検出はしない。ユーザー判断）
- F-VIEW-01: 文字サイズ（フローティングの設定パネル）と、投稿者名・アイコン・時刻の表示有無（アプリの表示設定画面）
- F-VIEW-03: NG ワードと種別（スパチャ・メンバー・モデレーター／配信者）の絞り込み（`feature:overlay` の `ChatFilter`）
- F-VIEW-04: 表示保持件数の上限（100〜1000、100 刻み、既定 500。アプリの表示設定画面）
- F-VIEW-05: ライト／ダーク／システム追従のテーマ（アプリの表示設定画面。システム追従ではフローティングは従来どおり暗色）
- F-CHAT-09: カスタム絵文字・メンバースタンプ・スーパーステッカーの画像表示（`feature:overlay` の `MessageText`・`ImagePolicy`）
- F-APP-05（BL-101・BL-103・BL-104）: 設定画面（歯車）と三点メニュー、日本語・英語の切り替え（アプリ画面とフローティングウィンドウ。既定は日本語）
- F-APP-02: 更新の確認（`app` の `update` パッケージ。「更新を確認」を押した時だけ GitHub Releases API へ問い合わせる）
- R-08: リリース署名と配布物の出力（`:app:releaseDist`。実装制約を参照）

## 設計方針

### モジュール構成

| モジュール | 種別 | 役割 |
| --- | --- | --- |
| `app` | Android アプリ | 起動・権限案内・設定画面・共有インテント受信 |
| `core:chat` | Kotlin/JVM | InnerTube クライアント・応答解析・メッセージモデル（非公式 API 依存をここへ閉じ込める。N-09） |
| `core:sync` | Kotlin/JVM | SyncEngine（位置推定・シーク判定・バッファ管理）。Android 非依存 |
| `core:media` | Android ライブラリ | PlaybackMonitor（NotificationListener + MediaSession） |
| `feature:overlay` | Android ライブラリ | OverlayService・フローティング UI（Compose） |

- 依存の向き: `app` → `feature:overlay` / `core:media` → `core:sync` → `core:chat`。
- 依存バージョンは `gradle/libs.versions.toml` に集約する。

### チャット応答の解析（`core:chat`）

- モデル: `ChatMessage`（id・種別・投稿者・本文 runs・投稿時刻 μs・動画内オフセット ms（リプレイのみ）・金額と色・見出し）。
  種別は TEXT / SUPER_CHAT / SUPER_STICKER / MEMBERSHIP / GIFT_PURCHASE / GIFT_REDEMPTION。
  投稿者の役割は OWNER / MODERATOR / MEMBER（バッジに customThumbnail）/ VERIFIED。
  本文は `MessageRun.Text` と `MessageRun.Emoji`（カスタム絵文字はショートカット、標準絵文字は絵文字そのものを代替テキストに）。
- 解析対象の応答: `continuationContents.liveChatContinuation`。リプレイは `replayChatItemAction`（`videoOffsetTimeMsec`）の中の
  `addChatItemAction.item`、ライブは直下の `addChatItemAction.item`。項目は renderer 名で種別を判定する。
  - `liveChatTextMessageRenderer` / `liveChatPaidMessageRenderer` / `liveChatPaidStickerRenderer` /
    `liveChatMembershipItemRenderer` / `liveChatSponsorshipsGiftPurchaseAnnouncementRenderer`（投稿者は `header` 内）/
    `liveChatSponsorshipsGiftRedemptionAnnouncementRenderer`
  - 色（`bodyBackgroundColor` / `headerBackgroundColor` / `backgroundColor`）は符号なし整数の ARGB を Int へ変換する。
  - それ以外の renderer と id の無い項目は読み飛ばして `skipped` に数える。チャット項目以外のアクション（ティッカー等）は数えない。
- 継続トークン: `continuations` から `liveChatReplayContinuationData` → `timedContinuationData` → `invalidationContinuationData`
  → `reloadContinuationData` の順で最初に見つかったもの。`timeoutMs` を推奨間隔として持つ。無ければ終端・終了。
- すべてのチャットの continuation（`allChatToken`）: 見出し `header.liveChatHeaderRenderer.viewSelector.sortFilterSubMenuRenderer`
  の `subMenuItems[1]`（0 = 上位チャット、1 = すべてのチャット）の `reloadContinuationData`。見出しは最初の取得応答にだけ含まれ、
  2 回目以降は null。
- JSON は `kotlinx.serialization` の `JsonElement` を必要箇所だけ辿る（`internal/JsonNav.kt`）。型不一致・欠落は null とし、
  `liveChatContinuation` が無い・JSON でない場合は `ChatParseResult.Failure` を返す（例外を投げない）。
- `InnerTubeClient`（通信先は `https://www.youtube.com/` のみ。Cookie を保持しない）:
  - 共通: `POST youtubei/v1/<path>?prettyPrint=false`、本文に `context.client`（`clientName=WEB`・`clientVersion`・`hl=ja`・`gl=JP`）。
    `clientVersion` の既定値は定数で持ち、実応答での有効性は人手検証で確認する。
  - `fetchVideoChatInfo(videoId)`: `next` 応答の `twoColumnWatchNextResults` から、タイトル（`videoPrimaryInfoRenderer.title`）、
    チャンネル名（`videoSecondaryInfoRenderer.owner.videoOwnerRenderer.title`）、`conversationBar.liveChatRenderer` の
    `isReplay` と、チャット欄本体の `continuations` の `reloadContinuationData`（上位チャットの表示。`topChatToken`）を読む。
    `next` 応答の見出しの切り替えメニューのトークンは動画IDを含まない雛形で、送ると HTTP 400 になるため使わない
    （2026-09-27 実機検証。アーカイブ・ライブとも同じ）。
    `liveChatRenderer` が無ければ `VideoChatInfo.Unavailable`（`conversationBarRenderer.availabilityMessage` の説明文付き）。
  - `fetchReplay(continuation, playerOffsetMs)`: `live_chat/get_live_chat_replay`。初回・シーク後のみ
    `currentPlayerState.playerOffsetMs`（文字列）を付ける。`fetchLive(continuation)`: `live_chat/get_live_chat`。
  - 結果は `FetchResult`（成功／`FetchFailure.Network`・`Http(code)`・`Parse(reason)`）。
  - 再試行（F-CHAT-10）: 通信断・429・5xx のみ。待ち時間 1 秒から倍々で最大 30 秒、既定 5 回。`RetryListener` で UI へ通知する。
    解析失敗と 4xx（429 以外）は再試行しない。
- `VideoUrlParser.extractVideoId(text)`: 文中の最初の YouTube 動画 URL から 11 桁の動画IDを取り出す。
  受理するのは `youtu.be/ID`、`(www.|m.)youtube.com/watch?v=ID`、`/live/ID`、`/shorts/ID`（http/https・スキーム省略可）。
  ホストは完全一致で判定し、ID は `[A-Za-z0-9_-]{11}` のみ受理する。ID 単体の入力は受理しない。
- `resolve.VideoResolver.resolve(TrackMetadata)`（PLAN 4.3）: 次の順に試し、確定した時点で打ち切る。
  1. `videoIdHints` の先頭 → `Confirmed(METADATA)`（キャッシュにも登録）。公式アプリは動画IDを公開しないため（Q-02）、
     現状は常に手順2以降で特定する。公式アプリの変化に備えて残す
  2. `ResolutionCache`（キーは `TrackMetadata.identity`）→ `Confirmed(CACHE)`。長さが 0 以下（ライブ・プレミア中）はキーが同名の
     別配信と衝突するため、キャッシュの読み出しも保存（自動確定・`remember`・動画 ID 由来）もしない
  3. 長さが 0 以下（ライブ・プレミア中）でチャンネル名があれば、`search(チャンネル名, liveOnly = true)`（検索の絞り込み
     「ライブ」`params`）の結果のうちライブ表示のあるものを同じ規則で採点し、確定すれば `Confirmed(LIVE)`。
     確定しなければ（確度不足・0 件・通信失敗）手順4へ進む。
  4. `InnerTubeClient.search("タイトル チャンネル名")` の結果を採点。タイトル完全一致 50・部分一致 25、チャンネル名一致 30、
     長さ ±2 秒一致 20。比較は NFKC 正規化・小文字化・空白除去後。1 位が 80 点以上かつ 2 位との差 10 点以上なら
     `Confirmed(SEARCH, alternatives=他の候補)`、それ以外で 1 点以上の候補があれば `Ambiguous`（上位 5 件）、無ければ `NotFound`。
     通信失敗は `Failed`。
     タイトル＋チャンネル名の検索で 1 点以上の候補が無い時（長い検索語は YouTube の検索で 0 件になることがある。BL-098）は、
     `search(タイトル)` だけで検索し直して採点する（再検索の通信失敗は無視して最初の結果を使う）。
     調査用に件数と点数だけを `java.util.logging`（`romcha.resolve`・`romcha.search`）へ出す（タイトル・チャンネル名は出さない）。
  - ユーザーが候補を選んだら `remember()` でキャッシュへ登録する（`ResolutionSource.USER`）。
  - `InMemoryResolutionCache`: 最大 200 件の LRU。`snapshot()` で永続化用に取り出せる（端末内にのみ保存。N-06）。
- 検索元 `VideoSearchSource.search(query, liveOnly)`。本番は `InnerTubeClient.search`（`liveOnly` で `params = SEARCH_PARAMS_LIVE`。
  値の有効性は人手検証で確認する）。
- `resolve.SearchResultParser`: `twoColumnSearchResultsRenderer…sectionListRenderer.contents[].itemSectionRenderer.contents[].videoRenderer`
  から videoId・タイトル・チャンネル名（`ownerText` → `longBylineText` → `shortBylineText`）・長さ（`lengthText` の `h:mm:ss`）・
  ライブ表示（`BADGE_STYLE_TYPE_LIVE_NOW`）を読む。
- テストの fixture（`core/chat/src/test/resources/fixtures/`）は既知の応答構造に基づく合成データで、値まで検証する。
  実応答由来の fixture は `fixtures/real/` に置き、`RealResponseFixtureTest` が構造（解析できること・必要な値があること）だけを検証する
  （無ければスキップ。現在はアーカイブ・配信中の動画・検索の実応答を置いている）。
  `fixtures/real/` は `scripts/fetch-real-fixtures.py` が作る。アプリと同じリクエスト（`clientVersion` は
  `InnerTubeClient.kt` から読む）で next・リプレイ・ライブ・検索の応答を取得し、解析に使わない部分木と追跡用の値を削り、
  投稿者名・投稿者のチャンネルID・画像 URL・コメント本文を仮の値へ置き換える。続けて配信者・動画に関わる情報（配信者名・
  動画タイトル・チャンネルID・ハンドル・動画ID、それらを内部に符号化した継続トークン・メッセージID 等の不透明な値、URL の `pp` クエリ）も
  仮の値へ置き換え（リポジトリの公開に備えて。BL-075）、元の値と動画配信サーバーの URL（取得した端末の IP アドレスを含む）が
  残っていないことを検査してから保存する。解析は不透明な値の中身を読まないため、置き換えても検証の意味は変わらない。
  元の応答は保存しない。`--raw-dir` で通信せずに置き換えだけを行える（置き換え済みの fixture を指定しても同じ結果になる）。
  実通信を伴う実行は人が行う（guardrails 12.5）。

### ライブチャットの取得（`core:sync` の `LiveChatSession`）

- 取得元 `LiveChatSource`（本番は `InnerTubeClient.fetchLive`）を、応答の継続トークンを更新しながら繰り返し呼ぶ。
  次の取得までの待ち時間は応答の `timeoutMs`（無ければ 5 秒）を 1〜10 秒に収めた値（`LivePolling`）。
- 受信したメッセージは ID で重複を除き、受信時刻（`clock` 基準）を付けて `LiveState.received` に受信順で保持する（上限 500 件。
  重複判定の ID は上限の 4 倍まで覚える）。受信時刻は表示遅延（F-SYNC-08）の起点に使う。
- 継続トークンが無い応答で終了（`ended = true`）とし、ループを抜ける（F-CHAT-06）。
- 公式アプリが一時停止（`PAUSED`）の間は取得せず、1 秒ごとに再開を確かめる（N-03）。プレミアの待機中は公式アプリが再生状態に
  ならないため、一時停止以外の状態（再生中・未検出・停止・バッファ中）では取得を続ける（F-CHAT-05）。
- 失敗（クライアントの再試行後）は `FetchStatus.Failed` とし、10 秒後に同じトークンで取り直す。

### ライブの最新追従表示（`core:sync` の `LiveTimeline`）

- `LiveTimeline.visible(received, now, delayMs)`: 受信時刻 + 表示遅延 ≦ 現在時刻 のメッセージを受信順に返す（上限 500 件、新しい方を残す）。
- 表示遅延は 0〜30 秒（既定 0 秒）。公式アプリの映像は配信より遅れて届くため、チャットが映像より先に流れる場合に利用者が遅らせる。
- 設定はオーバーレイの設定パネル（同期状態が LIVE の時だけ表示するスライダー、1 秒刻み）で変え、SharedPreferences `overlay` の
  `liveDelaySeconds` に保存する。`OverlayService` が `StateFlow` で保持し、セッションへ渡す。

### ライブ終了後のリプレイへの切り替え（`core:sync` の `ReplaySwitcher`）

- `LiveChatSession` が終了（継続トークン無し）したら、`ReplaySwitcher.await(videoId)` で動画の情報を取り直し、
  リプレイが使えるようになるのを待つ（終了直後はリプレイが準備されていないことがあるため）。
- 確認の間隔は 30 秒・1 分・2 分・5 分・10 分（合計約 18 分）。各待ちの前に `onWaiting(回数, 待ち時間)` で UI へ知らせる。
- 結果: リプレイになっていれば `Ready(continuation)`（`topChatToken`。すべてのチャットへの切り替えは `ChatPlayer` が行う）、まだライブなら `StillLive(continuation)`
  （終了判定が早すぎた場合。ライブの取得へ戻る）、最後まで準備されなければ `Unavailable`。
  チャット無効（`Unavailable`）と通信失敗は準備中の可能性があるため、諦めずに次の確認まで待つ。

### 再生状態の取得（`core:media`）

- `MediaListenerService`（`NotificationListenerService`）は「通知へのアクセス」の許可を受けるためだけに置き、通知内容は読まない。
  manifest は `exported=true`・`permission=BIND_NOTIFICATION_LISTENER_SERVICE`。
- `PlaybackMonitor`: `MediaSessionManager.getActiveSessions(リスナーのコンポーネント)` と `addOnActiveSessionsChangedListener` で
  パッケージ `com.google.android.youtube` の `MediaController` を追跡し、`MediaController.Callback` で状態・メタデータの変化を
  `state: StateFlow<NowPlaying>`（スナップショット・`TrackMetadata`・セッション有無・デバッグ用の全キー一覧）へ反映する。
  コールバックはメインスレッド。許可が無い・`SecurityException` の場合は開始しない。
  MediaMetadata の各キーは `MediaMapping.metadataValueType` の型表（標準キーと実機で確かめた公式アプリ独自キー）に従い、
  型に合った取得メソッドだけで読む（型違いの取得は Bundle が警告のスタックトレースを logcat へ出すため）。画像・評価は文字列化しない。
  型表に無いキーは文字列 → 数値の順に試し、読めた型を覚えて次回からはその型だけで読む。
- `MediaMapping`（純粋関数。JVM テスト可能）:
  - 状態: PLAYING / FAST_FORWARDING / REWINDING → PLAYING、PAUSED → PAUSED、BUFFERING / CONNECTING / SKIPPING_* → BUFFERING、
    STOPPED / ERROR → STOPPED、その他 → NONE。速度が 0 以下なら 1.0 とみなす。負の位置は 0。
  - `TrackMetadata`（`core:chat` の `resolve` パッケージ）: タイトル（無ければメタデータ無し）、ARTIST をチャンネル名、DURATION を長さ、
    `videoIdHints`。`identity`（タイトル・チャンネル名・長さ）の変化で動画の切り替えとみなす（F-VID-03）。
  - `videoIdHints`（PLAN 4.3 手順1）: MediaMetadata の全キー、MediaDescription の mediaId / mediaUri / extras、controller と
    PlaybackState の extras、キューの mediaId / mediaUri を集め、値に YouTube URL があればその ID、キー名の末尾要素に `id` を含み
    値が 11 桁 ID 形式ならその値を候補にする。実機（YouTube 21.38.130）では候補は常に空（Q-02）。
  - 広告再生中もタイトル・チャンネル名・長さは本編の値のままで、メタデータでは広告を区別できない（PLAN K-05。
    広告中の position は広告自体の再生位置で、状態・actions も本編と同じため区別できない。広告の検知はせず、
    既知の制約として README で案内する。広告明けは位置の変化をシークとして扱い、表示し直す）。
  - デバッグ一覧（Q-02 の実機確認用）は画面表示のみで、ログへ出さない（N-07）。
- 一時停止からの再開（BL-116〜BL-118。権限・通信先は増やさない）:
  - 背景（実機で確認済み）: 別アプリが `AUDIOFOCUS_GAIN` で音声を取ると、YouTube はフォーカスの恒久的な喪失で一時停止し自動では戻らない。
    このとき MediaSession は active・PAUSED で actions に PLAY を含む。YouTube の通知の再生ボタン（セッションへの直接の `play()`）では
    再開できるが、`adb shell input keyevent` などのメディアキーでは再開しない。
  - `NowPlaying.canResume` = PAUSED かつ actions に `ACTION_PLAY`（`MediaMapping.canResume`）。`PlaybackMonitor.resume()` が
    `MediaController.transportControls.play()` を呼ぶ（`AudioManager.dispatchMediaKeyEvent` 系は使わない）。
  - `ResumeLimiter`（純粋関数的。時計を注入）: 30 秒に 3 回まで。超えた呼び出しは `LIMIT_REACHED` を返して 60 秒の停止期間に入り、その間は `COOLING_DOWN`。
  - `AutoResumer`: `combine(nowPlaying, active)` が「設定オン・画面オン・セッション有り・canResume」になった時点から 2 秒（`DEFAULT_WAIT_MS`）
    待って `resume()` を呼ぶ。`collectLatest` のため、待機中に状態が変われば取り消す。同じ停止の間は 1 回だけ試す（再開しても止まったままなら再試行しない）。
    画面オフ・セッション無し・非アクティブ（canResume が偽）では何もしない。ログ（タグ `Romcha.AutoResume`）には検知・待機・`play()` 呼び出し・
    結果だけを出し、タイトルなどは出さない。
  - `ResumeDiagnostics`（プロセス内の共有 `StateFlow<ResumeStats>`）: 再開を依頼した回数・回数制限で止めた回数・最後の出来事と時刻。
    診断情報の画面の先頭に出す（まだ何も無ければ出さない）。
  - 設定: `DisplaySettings.autoResume`（既定 false。保存キー `autoResume`。表示設定画面の「フローティングウィンドウ」のスイッチ）。
    説明文で、利用者自身の一時停止と区別できず再開されることを明示する。「設定を初期化する」で既定のオフへ戻る。
  - 手動再開: ヘッダーに「再開」ボタン（`PlayArrow`）。`canResume` のときだけ有効。ウィンドウは文字入力中以外 `FLAG_NOT_FOCUSABLE`
    のため、タップしても前面アプリのウィンドウフォーカスは動かない（フラグの変更は不要）。
  - 通知の固定表示（BL-121）: `DisplaySettings.pinNotification`（既定 false。保存キー `pinNotification`。表示設定の「フローティングウィンドウ」の
    スイッチ）。オンの間、`OverlayNotifications.build` が `deleteIntent`（`ACTION_REPOST`）を付け、Android 14 以降でスワイプされても
    `OverlayService` が `startForeground` で出し直す。通知は従来から `setOngoing(true)` で、13 以下はスワイプで消えない。設定の切り替え時は通知を作り直す。
    「終了」の操作は常に使える。終了処理に入った後は通知を更新しない（`OverlayService.destroyed`。BL-127。終了時に状態を空にすると
    通知のタイトル監視（BL-033）が、システムが取り下げた後の通知を出し直して残していた。`lifecycleScope` は `super.onDestroy` の後も
    Handler 経由で遅れて止まるため、順序の入れ替えでは防げない）。実機（Pixel 8 Pro・Android 17）で、オンはスワイプで出し直され、
    オフは消え、「終了」（アプリのボタン・通知）で通知もサービスも残らないことを確認済み（BL-122）。Android 13 以下の実機では確認しておらず、利用者から問い合わせがあった場合に対応する（2026-11-29 ユーザー判断）。
  - 常駐通知に「再開」は追加しない（判断）: 通知シェードを引き下ろす操作はウィンドウフォーカスを動かし、相手アプリが音声を取り直して
    再び止める恐れがある（実機の仮説）。フォーカスを動かさないウィンドウ内のボタンと自動再開で足りる。クイック設定タイルも同じ理由で採らない。
  - 実機確認（BL-120）: v1.2.0 の Release 版で、手動再開（前面アプリのフォーカスが動かない）・自動再開（2 秒後に再開、止まり続ける場合は
    30 秒に 3 回で止まり診断に出る）・利用者自身の一時停止も再開される、の 3 点の確認が済んだ（ユーザーの報告）。
  - 制約と今後の手がかり: MediaSession だけでは、他アプリによる停止と利用者自身の一時停止は区別できない。手がかりの案は、
    停止の直前に他アプリの MediaSession（`getActiveSessions` で既に取得できる）が再生を始めたかどうかを見ること。新しい権限は要らないが、
    音声を MediaSession なしで出すアプリ（ゲームなど）には効かないため、現状は実装していない。

### 同期エンジン（`core:sync`）

- `PlaybackSnapshot`（状態・位置・位置の報告時刻・速度）を入力とし、
  `推定位置 = position + (now - updatedAt) × speed`（再生中のみ加算）で現在位置を求める（`PositionEstimator`）。
- `SeekDetector`: 前回推定位置＋経過時間×前回速度 を期待値とし、±2 秒を超えたらシーク。初回は false。
- `SyncEngine<T>` はメッセージ型に依存しない（オフセットとキーの取り出し関数を受け取る）。通信はせず、
  `tick()`（250ms 間隔）の戻り値 `SyncFrame.fetchRequest` で取得を要求し、結果を `onFetched` / `onFetchFailed` で受ける。
  - 初回・シーク時: 表示をクリアし、`推定位置 - 30 秒` から `restart = true` で取り直す。世代番号を進め、古い世代の応答は捨てる。
  - 先読み: 取得済み範囲の終端が `推定位置 + 60 秒` 未満なら続きを要求する。一時停止中は先読みしない（N-03）。
    応答待ちの間は重ねて要求しない。`hasMore = false` で終端とみなし要求を止める。
  - 表示: 未表示バッファ（オフセット昇順）から推定位置以下のものを表示へ移す。表示位置より前に遅れて届いたものは時刻順に差し込む。
    キーで重複を除く。表示保持は既定 500 件で、超えたら古いものから捨てる（N-04）。
  - `changed = false` の時は `visible` を空で返し、呼び出し側は前回表示を維持する（毎回のリストコピーを避ける）。
  - スレッドセーフではない。単一のコルーチン（単一スレッド）から呼ぶ。
- `ReplaySession`: `SyncEngine` と取得元 `ReplayChatSource`（本番は `InnerTubeClient.fetchReplay`）をつなぐ。
  - `run()` はキャンセルまで 250ms ごとに tick し、`state: StateFlow<ReplayState>`（位置・再生状態・表示メッセージ・取得状態・終端）を更新する。
    単一スレッドのディスパッチャーで実行する（取得結果の反映も同じスレッドで行うため）。
  - 取り直し（初回・シーク）は `initialContinuation` と `playerOffsetMs = 推定位置 - 30 秒` で取得し、実行中の取得を取り消す。
    続きは直前の応答の継続トークンで、位置を指定せずに取得する。継続トークンが無ければ終端（`ended`）。
  - 取得済み範囲の終端は応答内の最大オフセット。空の応答は要求位置 + 10 秒を取得済みとみなす。
  - 通信量の抑制（K-04）: 続きの取得は最小 1 秒間隔。再試行しても失敗した後は 10 秒の冷却期間を置く（取り直しも含む）。
  - 取得状態 `FetchStatus`（Idle / Loading / Retrying(attempt) / Failed(failure)）を UI へ出す（F-CHAT-10）。
  - 間隔は `SessionTiming`（tick 250ms・冷却 10 秒・最小間隔 1 秒）でまとめて渡す。

### フローティングウィンドウ（`feature:overlay`）

- `OverlayService`（`LifecycleService` + `SavedStateRegistryOwner`）: `foregroundServiceType="specialUse"`（用途を
  `PROPERTY_SPECIAL_USE_FGS_SUBTYPE` に記載）で常駐し、`WindowManager.addView`（`TYPE_APPLICATION_OVERLAY`、
  `FLAG_NOT_FOCUSABLE | FLAG_NOT_TOUCH_MODAL`、`TOP|START`）で `ComposeView` を表示する。
  `ComposeView` にはサービス自身を `ViewTreeLifecycleOwner` / `ViewTreeSavedStateRegistryOwner` として設定する。
  - 起動は `OverlayService.start(context)`（オーバーレイ権限が無ければ false）。前面のアクティビティから呼ぶ。
  - 常駐通知（チャンネル `overlay`、重要度 LOW）に「表示／非表示」「終了」の操作を付け、本文タップでアプリを開く（F-OVL-08）。
  - 常駐通知の本文は表示中の動画タイトル。`OverlayNotifications.titleChanges(OverlayChannel.state)`（タイトルの変化だけを流す）を
    購読し、変わったときだけ通知を出し直す（BL-033。状態は表示の更新ごとに発行されるため、同じタイトルでは出し直さない）。
  - ウィンドウの位置・大きさ・不透明度・文字サイズは SharedPreferences `overlay` に保存し、表示時に画面内へ収める（`WindowBounds.clampTo`）。
    既定 280×360dp、最小 160dp。ヘッダーのドラッグで移動、右下のハンドルのドラッグでサイズ変更（F-OVL-02）。
  - ウィンドウの追加・削除と `LayoutParams` の反映は `OverlayWindow`、位置・大きさの計算と保存は `WindowPlacement` に置く。
    位置・大きさは画面の向き（`ScreenOrientation`。
    幅＞高さで横）ごとに保存し、縦は従来のキー、横は `landscape.` を前置したキーを使う。`onConfigurationChanged` で向きの変化を
    検知したら、その向きの保存値へ切り替える（F-OVL-06）。
  - 不透明度は 0.2〜1.0（既定 0.6）。ヘッダーの設定ボタンでスライダーを出す（F-OVL-03）。
    ヘッダー（ドラッグ領域）は青みの灰色 #37474F、チャット欄は黒（暗色の配色の場合）で塗り分け、不透明度は両方の背景に同じ値を掛ける（BL-035）。
  - タッチ透過モード（F-OVL-05）: 設定パネルから入り、`FLAG_NOT_TOUCHABLE` を付けてウィンドウの `LayoutParams.alpha` を 0.8 に
    下げる（0.8 を超える他アプリのオーバーレイ越しのタッチは OS に遮断される）。透過中はウィンドウを触れないため、解除は常駐通知の
    「タッチ透過を解除」で行い、ヘッダーに「タッチ透過中」と出す。透過モードは保存しない（起動ごとに解除状態から始める）。
  - 最小化（F-OVL-04）: ヘッダーの最小化ボタンで 48dp の丸いバブル（`ui/Bubble.kt`）にする。タップで復帰、ドラッグで移動。
    バブルは通常表示の左上に出し、バブル自身の大きさで画面内へ収める（移動は通常表示の位置にも反映し、復帰時に収め直す）。
    縁の色で同期状態を示し（同期中・ライブは緑）、不透明度には下限 0.7 を置く。最小化状態は保存しない。
  - 画面端への退避（BL-049/050。YouTube 公式アプリの PiP と同じ操作）: ウィンドウに `FLAG_LAYOUT_NO_LIMITS` を付け、
    ヘッダーのドラッグ中は画面の左右の外へのはみ出しを許す（画面内に 48dp は残す。縦は画面内に収める。`StashRule.dragX`）。
    離した時に「48dp とウィンドウ幅の 3 分の 1 の大きい方」（`threshold`）以上はみ出していれば（`overshoot`・`sideFor`）その側の
    端へ退避して 28×72dp のつまみ（`ui/StashTab.kt`）だけを残し、そうでなければ画面内へ戻す（`WindowPlacement.endGesture`）。
    つまみを内側へ 24dp 以上スワイプするかタップすると、退避した側の端に寄せた通常表示で復帰する。つまみは画面端にあり OS の戻る
    ジェスチャーの領域に入るため、`systemGestureExclusion` でスワイプを奪われないようにする（BL-100）。つまみは上下にドラッグで動かせる。
    表示状態は `WindowMode`（Normal・Minimized・Stashed(side)）で表し、`OverlayActions.onWindowModeChange` で切り替える。
    退避の向きは左右のみ、状態は保存しない。
    横画面では切り欠き・ナビゲーションバーが左右に来て窓が避けられるため、`LayoutParams` に
    `layoutInDisplayCutoutMode=ALWAYS` と `fitInsetsTypes=0` を設定し、つまみを画面の端まで描画する。
  - 設定パネル（`ui/SettingsPanel.kt`。高さ 200dp を上限にスクロール）: 不透明度・文字サイズ・表示遅延（LIVE の時）または
    同期の補正と手動タイマー（それ以外）・アプリを開く・タッチ透過。
  - アプリを開く（BL-052）: 設定パネルの「アプリを開く」で、サービスがアプリの起動用インテント（`FLAG_ACTIVITY_NEW_TASK`）を
    `startActivity` する。ウィンドウは表示したまま。オーバーレイを表示中のため、バックグラウンドからの起動制限の例外に当たる。
    ウィンドウからの単発の操作（タッチ透過・隠す・アプリを開く）は `OverlayActions.onCommand(OverlayCommand)` で受け取る。
    値は `OverlaySettings`（不透明度・文字サイズ・表示遅延・補正）にまとめ、`OverlayActions.onSettingsChange` で受け取り、
    操作の終わり（`onGestureEnd`）に `OverlayPrefs.settings` へ保存する。セッションへは表示遅延と補正を `StateFlow` で渡す。
  - チャットの文字サイズは倍率 0.8〜1.5（0.1 刻み、既定 1.0＝中）。設定パネルのスライダーで変え、`fontScale` に保存する。
    チャット欄だけ `LocalDensity` の `fontScale` に倍率を掛けて反映する（各 `Text` の sp は変えない。F-VIEW-01 の文字サイズ）。
- 表示内容の受け渡し: プロセス内オブジェクト `OverlayChannel` の `state: StateFlow<OverlayUiState>`（タイトル・メッセージ・
  再生位置・同期状態・お知らせ文・候補）へセッション側が書き込み、ウィンドウが購読する。利用者の操作は
  `events: SharedFlow<OverlayEvent>`（候補の選択・終了）でセッション側へ返す。
- 一覧（F-OVL-07）: `AutoScrollPolicy` で、利用者が遡ってドラッグを終えた時点で最下部でなければ追従を止めて「最新へ」ボタンを出し、
  最下部に戻るかボタン押下で追従を再開する。追従中は新着ごとに最下部へスクロールする。
- 表示: 通常メッセージは投稿者名（所有者＝黄・モデレーター＝青・メンバー＝緑）と本文。
  スーパーチャット・スーパーステッカーは見出し帯（投稿者名・金額）と本文帯を応答の色で塗り、輝度で黒／白文字を選ぶ（F-VIEW-02）。
  メンバー加入・ギフトは緑の帯。お知らせ文は `OverlayNotice`（文と `NoticeLevel`）で、種類は `SessionMessages` が決める。
  案内（INFO。読み込み中・特定中・未検出・候補の選択・画面オフで停止中・リプレイの準備待ち・再接続中）は中立色の帯
  （`OverlayColors.infoBand`）、失敗（ERROR。通信失敗・HTTP エラー・解析失敗・特定できない・チャット無効 F-VID-07・リプレイ無し）は
  赤帯で表示する（BL-077。正常な待ち状態がエラーに見えないようにするため）。
- 空の一覧の案内（BL-078）: 表示直前の絞り込み・切り詰め後の一覧が空で、動画を開いており（タイトルあり）お知らせ帯が無い時に
  一覧の中央へ副文字色で出す（`EmptyHint.of`）。取得済みのメッセージがあれば「絞り込みの条件に合うチャットはありません」、
  無ければ「まだ表示するチャットはありません」。
- 表示設定（F-VIEW-01）: `DisplaySettings`（投稿者名・アイコン・時刻の表示有無。既定は名前のみで従来と同じ）を
  `DisplaySettingsStore`（SharedPreferences `display`。`init(context)` 後に `state: StateFlow` を購読、`update` で保存）で共有する。
  アプリ画面の「表示設定」（`DisplaySettingsScreen`）で変え、表示中のウィンドウへすぐ反映する。時刻はリプレイなら動画内の位置、
  ライブ・プレミアなら投稿時刻 `H:mm`（`OverlayFormat.messageTime`）。アイコンは `ImagePolicy` を通した URL だけ 18dp の丸で出す。
  スーパーチャットの帯の投稿者名は設定によらず出す。
- ヘッダーのボタンの大きさ（BL-081）: `DisplaySettings.largeHeaderButtons`（既定 false。保存キー `largeHeaderButtons`）で、
  ヘッダーの設定・最小化・隠すのボタンを従来の 36dp（小さいウィンドウでもタイトル欄の幅を残す）か推奨の 48dp（押しやすい）に
  する（`headerButtonSize`）。アプリの表示設定画面の「フローティングウィンドウ」の「ヘッダーのボタンを大きくする」で切り替え、
  表示中のウィンドウへすぐ反映する（2026-10-04 ユーザー判断で、既定は変えず設定で選べるようにした）。
- 絞り込み（F-VIEW-03）: `ChatFilter.apply` でウィンドウの表示直前に絞る。「スパチャのみ」（`paid` あり）・「メンバーのみ」
  （MEMBER の役割、またはメンバー加入・ギフト）・「モデレーター・配信者のみ」（MODERATOR / OWNER）はオンにしたもののいずれかに
  当てはまれば出す（すべてオフなら絞らない）。NG ワードを本文（`plainText`）に含むものは大文字・小文字を区別せず常に除く。
  NG ワードは表示設定画面で 1 行 1 語で入力し「保存」で取り込む（`parseNgWords`。空行・重複を除き最大 100 語・1 語 50 字）。
- 表示保持件数（F-VIEW-04、N-04）: `DisplaySettings.maxVisible` をセッションの開始時にリプレイの `SyncConfig.maxVisible`・
  ライブの `LivePolling.maxMessages` と `LiveTimeline.visible` へ渡す。上限を下げた時はウィンドウの表示直前でも `takeLast` で
  切り詰めてすぐ反映する（増やした分は次に動画を開いた時から）。
- テーマ（F-VIEW-05）: `DisplaySettings.theme`（`ThemeMode`。既定 SYSTEM＝従来の見た目）。アプリ画面は SYSTEM ならシステムの設定、
  LIGHT / DARK なら固定（`RomchaApp` の動的配色）。フローティングは `OverlayColors`（Dark / Light）を `LocalOverlayColors` で渡し、
  SYSTEM・DARK は暗色、LIGHT は明るい配色（文字 #212121、補助の文字 #37474F、ヘッダー #B0BEC5、背景 白、役割の色も読める濃さに変える）。
  LIGHT は濃い文字が半透明の白の背景（既定の不透明度 0.6）を通して暗い動画に沈むため、`OverlayColors.textShadow`（白の縁取り。ダークは無し）を
  `ChatOverlay` の `ProvideTextStyle` で全ての文字へ適用する（BL-115。2026-10-09 の実機で S6 が NG だった）。
  `OverlayTextColor`・`SubTextColor`・`HeaderColor` は `LocalOverlayColors` を読む `@Composable` プロパティ。
- 画像（F-CHAT-09）: Coil（`coil-compose`）で読み込む。本文は `MessageText` で描き、カスタム絵文字・メンバースタンプを
  `InlineTextContent`（1.4em）で文中に差し込む。URL が無い・許可外・読み込み失敗なら代替テキスト、Unicode の絵文字は文字のまま。
  スーパーステッカーは 56dp の画像（失敗時は「（スーパーステッカー）」）。応答の URL は `ImagePolicy` で HTTPS かつ
  `*.ggpht.com`・`*.ytimg.com`・`*.googleusercontent.com` に限る（N-05）。

### アプリ画面（`app`）

- `MainActivity`（`singleTop`）1 画面構成。Compose で `HOME`・`SETTINGS`（設定）・`DISPLAY`（表示設定）・`DIAGNOSTICS`（診断情報）・`LICENSES` を切り替える（ナビゲーションライブラリは使わない）。
  テーマは端末の壁紙色（dynamic color）とシステムのライト／ダーク設定に従う。
- HOME の構成（BL-101。操作だけに絞る）: トップバー（アプリ名、右に歯車＝設定、三点メニュー＝診断情報・OSS ライセンス）、副題、
  権限案内（F-APP-01）、フローティング表示の開始／終了、URL 入力（F-VID-05。「クリップボードから貼り付け」ボタン付き F-VID-06）、
  免責表示（F-APP-04）。
- 設定画面 `SettingsScreen` の構成（リスト形式。`ListItem` のアイコン・タイトル・短い説明、グループ見出し付き）:
  表示設定（`DISPLAY` へ遷移。行末の矢印で、その場で動作する項目と見分ける。BL-103）→
  言語（ダイアログで日本語／English を選ぶ。BL-104）→「プライバシー」（クラッシュ情報の送信。Firebase が有効なビルドのみで、無いビルドでは見出しも出さない）→
  「データ」（動画特定のキャッシュを消す。押すと端末内の対応を消し、`OverlayEvent.ResolutionCacheCleared` を送って見ている動画の特定を
  やり直させる。設定を初期化する＝確認ダイアログ付き）→「アップデート」（F-APP-02）。戻るは HOME へ（`DISPLAY` からは `SETTINGS` へ）。
  各項目の補足文は原則 1 行（長くても 2 行）にし、詳細や副作用は README へ任せる（BL-128。2026-11-29 に設定画面だけで 17 行あった説明を短くした）。
  ただし同意や安全に関わる説明（クラッシュ情報の送信先と送らないもの、読み込みで現在の設定が置き換わること、自動再開が自分の一時停止も
  再開すること）は残す。
- 表示設定画面は「表示する項目」「チャットの絞り込み」「フローティングウィンドウ」「テーマ」のグループに分け、補足は項目の直下に短く添える。
- 権限案内: `PermissionStatus` で「オーバーレイ → 通知へのアクセス → 通知の表示」の順に次の未許可を強調し、各行の「設定を開く」で
  それぞれの設定画面（通知へのアクセスは `ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS` にコンポーネント名を付け、無ければ一覧画面）
  または実行時許可を出す。状態は `onResume` で読み直す。通知へのアクセスは「通知の内容を読まない」旨を説明文に書く（PLAN 4.9）。
  フローティング表示の開始にはオーバーレイ権限だけを必須とする。すべて許可済みなら「すべて許可済みです」の 1 行にたたみ、
  見出し横の「詳細を表示」で 3 項目を開く（BL-080。開閉は保存しない）。
  通知へのアクセスが未許可の間は、その行に「制限付き設定」の案内文と「アプリ情報を開く」ボタン（`PermissionActions.openAppInfo`。
  `ACTION_APPLICATION_DETAILS_SETTINGS`、無ければ設定の最上位）を出す。APK を手動で入れた（GitHub のリリースから入れた等の）場合、Android 13 以降の
  「制限付き設定」でスイッチが押せないことがあり、アプリ情報の右上のメニューの「制限付き設定を許可」で解除する（解除はアプリからはできない。
  制限の有無を判定する公開 API は無いため、未許可の間は常に案内する）。
- フローティング表示の開始／終了は「フローティング表示を開始」「フローティング表示を終了」の全幅ボタンを縦に並べる（BL-080）。
  ウィンドウの歯車ボタンの名前は「ウィンドウの設定」とし、アプリの「表示設定」画面と区別する。
- 動画の指定（F-VID-04/05）: 共有（`ACTION_SEND` / `text/plain`）の本文・件名、または URL 入力欄から `VideoUrlParser` で ID を取り出し、
  `OverlayChannel.requestVideo(id)` で保持してから `OverlayService.start` する（セッション開始前でも失われないよう StateFlow で保持）。
  共有から開いた場合は画面を閉じて公式アプリへ戻る。URL が無い場合はトーストで知らせる。
- 診断情報: アクティビティ表示中だけ `PlaybackMonitor` を動かし、先頭に自動再開の実績（`ResumeDiagnostics`。BL-118）、続けて状態・位置・速度・タイトル・チャンネル名・長さ・動画ID候補と
  MediaSession の全キーを等幅で表示する（選択してコピー可能。送信しない）。M0（Q-01 / Q-02）の実機確認に使う。
- クラッシュ情報の送信（BL-088・BL-089。2026-10-04 ユーザー判断。外部通信を利用者の操作に限る従来方針の例外）: Firebase Crashlytics のみを使い、
  Analytics は入れない。送信は既定オンで、設定画面の「クラッシュ情報を送信する」のスイッチでオフにできる（`CrashReportingSettings`。
  `SharedPreferences` の `crash_reporting` の `enabled`、既定 true）。Manifest の
  `firebase_crashlytics_collection_enabled=false` で自動収集を止め、
  `RomchaApplication` が起動時に設定値を `FirebaseCrashlytics.isCrashlyticsCollectionEnabled` へ反映する。
  送る内容はクラッシュ時のスタックトレース・アプリの版・OS の版・端末の機種・匿名のインストール識別子で、チャット内容・動画 URL は送らない。
  `app/google-services.json` は公開リポジトリへ含めず（`.gitignore`）、無いビルドではプラグインを適用せず（`BuildConfig.FIREBASE_ENABLED`=false）
  初期化も設定項目の表示もしない。`androidx.fragment` は Firebase が古い版を引き込み lint が失敗するため明示している。
  動作状況の把握はこの手段に限り、配布・関心の指標は GitHub 側の統計（app-pulse。BL-086）を正とする。
- 更新の確認（F-APP-02。PLAN 6章）: 設定画面の「アップデート」欄に現在の版（`BuildConfig.VERSION_NAME`）と
  「更新を確認」を置く。押した時だけ `UpdateChecker.check` が `GET https://api.github.com/repos/filderschoice/romcha/releases/latest`
  （`Accept: application/vnd.github+json`・`X-GitHub-Api-Version: 2022-11-28`・`User-Agent: Romcha/<版>`。認証なし）を呼ぶ。
  更新の確認は起動時に自動では行わない（利用者の操作に限るため。2026-09-27 ユーザー判断）。
  - 応答の `tag_name` を `AppVersion`（SemVer。先頭 `v` 可、`+` 以降は無視、プレリリースは同番号の正式版より古い）で読み、
    現在の版より新しければ `Available`、そうでなければ `UpToDate`。404 は `NoRelease`（未公開）、その他の HTTP エラー（回数制限の
    403・429 を含む）は `HttpError`、通信断は `NetworkError`、形式違いは `InvalidResponse`。現在の版を読めなければ通信しない。
  - 新しい版があれば「ダウンロードページを開く」で固定の `https://github.com/filderschoice/romcha/releases/latest` をブラウザーで開く。
    応答内の URL（`html_url` 等）は開かない。自動インストールはしない。
  - 画面の状態は `UpdateState`（Idle・Checking・Done(result)）を `MainActivity` が持ち、`lifecycleScope` で確認する（確認中は再押下を無視）。
    状態は保存しない。解析は `kotlinx-serialization-json` の `JsonElement` を使い、`app` の単体テスト（MockWebServer）で検証する
    （品質ゲートの `testDebugUnitTest` に含めるため、独立モジュールにはしない）。
- 表示設定画面のスイッチ・テーマの行は、行全体を `toggleable`（`Role.Switch`）・`selectable`（`Role.RadioButton`、親に
  `selectableGroup`）にし、部品側の操作は null にする。行の高さは 48dp 以上（BL-079。タップ領域とスクリーンリーダーのため）。
- OSS ライセンス（F-APP-03）: AboutLibraries（Gradle プラグインがビルド時に依存一覧を生成し、`LibrariesContainer` で表示）。
- 文言は日本語（既定）と英語（BL-104。「多言語対応」の節を参照。N-11 は SHOULD）。

### 多言語対応（BL-104）

- 対応言語は日本語と英語のみ。**既定は日本語**（2026-10-09 ユーザー指示）。文字列の既定（`values`）を日本語、英語を `values-en` に置く
  （`app`・`feature:overlay`・`core:media` の 3 モジュール）。キーは両方で同じにそろえ、lint（MissingTranslation）で欠けを検出する。
- 言語の切り替えは OS のアプリ別言語（`LocaleManager`。`AppLanguageSettings`）。`locales_config.xml` で `ja`・`en` を宣言する。
  独自の保存値は持たず、設定のバックアップ・初期化の対象外。変更すると OS が画面を作り直す。フローティングウィンドウは OS が設定の変更を伝えないため、
  `OverlayService.onConfigurationChanged` が `OverlayWindow.onConfigurationChanged` で
  `ComposeView.dispatchConfigurationChanged` を呼んで文言を引き直し、通知も作り直す（BL-107）。
- 初回の起動時だけ、アプリ別言語が未設定なら日本語にする（`initializeDefault`。英語の端末でも最初は日本語）。選択肢は日本語と English の
  2 つで「システムに合わせる」は設けない。
- フローティングウィンドウのお知らせは、文字列リソースの ID と引数（`NoticeMessage.Res`）で持ち、表示する時に解決する
  （`SessionMessages`）。YouTube の応答に含まれるチャット無効の文言だけは翻訳できないため `NoticeMessage.Raw` でそのまま出す。
  同期状態の表示は `OverlayFormat.indicatorLabel` が文字列リソース ID を返す。
- ログ・診断情報・開発者向けの失敗理由（`InvalidResponse` など）は翻訳しない。

### セッション統合（`feature:overlay` の `session` パッケージ）

- チャットを出せない動画（`VideoChatInfo.Unavailable`）でも、`PlaybackHold` が `tickIntervalMs` ごとに同期状態と再生位置を
  更新し続ける（BL-108。動画を特定できない状態は「未検出」のまま）。
- チャットを出せない理由を YouTube が示さない時（`message == null`。配信直後でリプレイが未生成の可能性）は、`ChatPlayer.awaitChat` が
  「準備中」の案内（`SessionMessages.CHAT_PENDING`）を出し、`ReplaySwitcher`（30 秒・1 分・2 分・5 分・10 分後）で自動で再確認する
  （BL-106）。使えるようになればリプレイ（またはライブ）をそのまま始め、準備されなければ「利用できません」にする。
  理由が示される時（チャット無効など）は待たずに表示する。

- `OverlayService` が `onCreate` で `PlaybackMonitor` を開始し、`WatchCoordinator.run()` を `lifecycleScope`（メインスレッド）で動かす。
  画面のオン・オフは `ACTION_SCREEN_ON/OFF` のレシーバー（`RECEIVER_NOT_EXPORTED`）と `PowerManager.isInteractive` で追う。
  `onStartCommand` のたびに `PlaybackMonitor.start()` を試す（通知へのアクセスが後から許可された場合に備える）。
  終了時はモニター・レシーバーを止め、表示内容を初期化する。
- 構成: `WatchCoordinator`（入力の命令化・動画の特定）、`ChatPlayer`（1 本の動画の取得・同期・表示）、`OverlayPublisher`
  （表示の土台＝タイトル・候補を保持して `io.publish` する）、`SessionEnvironment(nowPlaying, screenOn, settings, clock, manualTimer)`
  （`settings` は `SessionSettings(liveDelaySeconds, syncOffsetMs, maxVisible, topChatOnly)`）、
  `SessionIo(requestedVideo, takeRequestedVideo, events, publish)`、`ChatBackend`（videoInfo・replay・live・search）。
- `WatchCoordinator`: 入力（再生中の動画の識別キーの変化、共有・URL 入力の指定、候補の選択、キャッシュの消去 `ResolutionCacheCleared`）を命令のキューへ入れ、命令ごとに
  実行中の処理を取り消して新しい処理を始める。
  - 再生中の動画の変化（F-VID-03）: 識別キー（タイトル・チャンネル名・長さ）が変わったら `VideoResolver` で特定し直す。
    再生を検出していなければ「公式アプリの再生を検出していません」。確定なら開く（他の候補は切り替え候補として表示）、
    候補ありなら候補を表示、見つからなければ共有・URL 入力を案内、通信失敗なら失敗の説明。
  - 手動指定（F-VID-04/05）: 最優先で開き、「指定中」とする。指定中は再生中の動画が変わるまで自動特定しない
    （指定時に再生を検出していなければ、最初に検出した動画を指定した動画とみなす）。
  - 候補の選択（F-VID-02）: `VideoResolver.remember` でキャッシュへ覚えてから開く。
- `ChatPlayer.open(videoId, alternatives)`: `next` で情報を取り、チャット無効なら説明文（応答の文言、無ければ既定文。F-VID-07）。
  チャットがあれば、アーカイブならリプレイ、ライブ・プレミア中（待機中を含む）ならライブを表示する。表示の開始時（画面オンのたび）に
  `topChatToken` で 1 回取得し、応答の `allChatToken` があれば「すべてのチャット」へ切り替える（取得失敗・見出し無しなら上位チャットのまま）。
  既定を「すべてのチャット」にしたのは、閲覧専用ビューワーとして取りこぼしの無い表示を優先するため。表示設定の「上位のチャットのみ」
  （`SessionSettings.topChatOnly`。F-CHAT-07）がオンなら切り替えの取得をせず `topChatToken` のまま使う。`whileScreenOn` は
  画面のオン・オフと同設定の組で `transformLatest` し、どちらが変わっても取得をやり直す。
  - リプレイ: `ReplaySession` の状態から、メッセージ・位置・同期状態（再生中＝同期中、一時停止・バッファ中＝一時停止、
    MediaSession 無し＝未検出）・お知らせ（再接続中 n 回目・失敗の説明・未検出）を表示する。
  - ライブ（F-CHAT-04/05、F-SYNC-08）: `LiveChatSession` を動かし、250ms ごとに `LiveTimeline.visible`（表示遅延は
    `liveDelaySeconds`）で表示を更新する。同期状態は LIVE（公式アプリが一時停止なら一時停止）。
  - ライブの終了（F-CHAT-06）: `ReplaySwitcher` でリプレイの準備を待ち（待機中は「配信は終了しました。リプレイの準備を待っています
    （n 回目）」）、準備できればリプレイへ、まだ配信中ならライブへ戻り、準備されなければ「リプレイは利用できません」。
  - 画面オフ（N-03）: 画面が消えたら取得を止めて「画面オフのため停止中」を表示し、点いたら取得をやり直す（`transformLatest`）。
  - 表示文は `SessionMessages` に集約する。文字列リソースの ID と引数で持ち、表示時に端末の言語で解決する（BL-104）。
- `PersistentResolutionCache`: 特定のキャッシュを `filesDir/resolution-cache.json`（`[{identity, videoId}]`）へ `AtomicFile` で保存し、
  起動時に読み込む。壊れていれば空から始める（端末内のみ。N-06）。`shared(context)` でプロセス内の 1 インスタンスを共有し、
  `OverlayService` と設定画面が同じものを使う。`ResolutionCache.clear()` はメモリとファイルの両方を消す。
- `core:chat` は `InnerTubeClient` のコンストラクターが OkHttp の型を公開するため、OkHttp を `api` 依存にする。
- `feature:overlay` は画像読み込みに Coil 2.7.0（`io.coil-kt:coil-compose`）を使う。既定の `ImageLoader`（シングルトン）で足りるため設定しない。

### アプリ紹介ポートフォリオ（`site/`）

- 静的なページ（日本語 `index.html`・英語 `en/index.html`・`style.css`・`assets/*.svg`・英語版の図 `assets/en/*.svg`）。
  ビルド不要。JavaScript・外部フォント・外部 CDN を読み込まない。
  リンクは相対パスで、公開先を選ばない。公開は GitHub Pages の `gh-pages` ブランチ（`git subtree push --prefix site origin gh-pages`。
  Actions は使わず、`site/.nojekyll` を置く）。公開URLは <https://filderschoice.github.io/romcha/>（2026-10-04 ユーザー判断。sesami-wear と同じ方式）。
- 多言語（BL-111。日本語が既定）: JavaScript を使わない方針のため、言語の切り替えはもう一方のページへのリンク（ヘッダー右端の
  「English」「日本語」）にする。両ページに `hreflang` の `alternate`（`x-default` は日本語）を付け、2 ページは同じ内容に保つ。
  英語版の図は文字だけを英語にした SVG を `assets/en/` に置く。
- 構成: ヘッダー（ページ内ナビ・言語の切り替え）→ ヒーロー（分類・名前・一言説明・入手ボタン・版と動作環境・画面イメージ）→ 機能カード →
  仕組みの図 → 使い方の手順 → プライバシーと免責 → 入手（仕様表）→ フッター。
- 他アプリのテンプレートを兼ねる: 差し替え箇所に `TEMPLATE:` のコメント、アプリごとの色は `style.css` の `:root` の
  `--accent`・`--accent-strong`・`--accent-soft`（ライト・ダーク）だけ。ライト／ダークは `prefers-color-scheme`、760px 以下で 1 列。
- 将来の repo 横断の一覧ページ向けに、概要を `site/app.json`（`schema: app-portfolio.v1`。キーは `site/README.md`）に置く。
- 画像は SVG の図解（アイコンはランチャーアイコンと同じ意匠）。図解であることを `alt` に書く。画面イメージ（`assets/screen.svg`）は
  架空の動画とダミーのチャット（「視聴者A」等。上位チャットを含む）で描く。実機では YouTube の動画とチャットの時刻を同期した画面を
  撮れず、実画面には第三者の情報も写るため、スクリーンショットへは差し替えない（2026-10-04 ユーザー判断）。公開方法は BL-061。
- 機能・版・動作環境を変えたら、README とあわせて `index.html`・`en/index.html`・`app.json` も更新する。

## 非機能要件

- PLAN.md 3章（N-01〜N-11）に従う。
- バックアップ（2026-11-29 ユーザー判断で、BL-095 の自動バックアップを取りやめ、N-06 の元の方針へ戻した）: `allowBackup=false` とし、
  `data_extraction_rules.xml` でクラウドバックアップ・端末間移行のすべての保存先（`root`・`file`・`database`・`sharedpref`）を対象外にする
  （`BackupRulesTest` が固定している）。`backupAgent`・`fullBackupOnly` は持たない。取りやめた理由は、Google Play で配布しておらず
  （GitHub Releases の APK を手で入れる配布）、実機（Pixel 8 Pro・Android 17）で、バックアップ自体は Google アカウントへ保存できるものの、
  再インストール時の自動復元は Google が「Skipping app with no doc url or kv pairs」として見送り、復元されなかったため（`adb install` と
  インストール元をパッケージインストーラーにした場合のどちらも。`bmgr restore` を adb から実行すると復元できるが、利用者の手段にならない）。
  アプリ自身が復元を要求する `BackupManager.requestRestore` は API 28 で非推奨になり、実機でも `rc=-1` で何も復元されなかった
  （`beginRestoreSession` は非公開 API）。再インストールや端末の乗り換えで設定を引き継ぐ手段は、設定画面の
  「設定をファイルへ書き出す」「設定をファイルから読み込む」（BL-123・BL-124。`backup/SettingsFileCodec.kt`）。
  - 初期化（BL-097）: 設定画面の「設定を初期化する」（`ui/ResetSection.kt`。確認ダイアログ付き）。オーバーレイを止めてから
    `OverlaySettingsReset.resetAll` で `overlay` の保存値を消し、表示設定（NG ワード含む）を初期値へ戻す。
    クラッシュ情報のスイッチとキャッシュは変えない。
  - ファイルへの書き出し・読み込み（BL-123・BL-124）: 設定画面の「データ」の「設定をファイルへ書き出す」「設定をファイルから読み込む」
    （`ui/SettingsScreen.kt` の `SettingsFileSection`。操作は `SettingsFileActions`）。ファイルの選択は SAF の `CreateDocument` と
    `OpenDocument` だけで、ストレージの権限を持たない。対象は SharedPreferences の `overlay` と `display` で、`crash_reporting`
    （クラッシュ情報の送信の同意。ファイルを開くだけで切り替わらないようにする）・`backup_control`・`language`・キャッシュは含めない。
    形式は `{"format":"romcha-settings","version":1,"prefs":{"<保存先>":{"<キー>":{"type":"bool|int|long|float|string","value":…}}}}`
    （`backup/SettingsFileCodec.kt`。Android 非依存）。値に型を持たせるのは SharedPreferences が Int・Long・Float を区別するため。
    読み込みは全体を検証してから適用し（形式・版・保存先の名前・キー（英数字と `_` `.` の 64 文字以内）・値の型・大きさ（100 万文字以内））、
    1 つでも不正なら何も変えない（`RejectReason`）。ファイルに含まれる保存先は元の値を消して置き換え、含まれない保存先は変えない。
    適用の前にオーバーレイを止め、適用後は `DisplaySettingsStore.reload` で表示設定の保存値を読み直す。保存先の読み書きは
    `PrefsFiles` で抽象化し、`SettingsTransferTest` が差し替えて検証する。書き込みの成否が要るため `commit()` を使う（lint の
    `UseKtx` は理由つきで抑制）。入出力は IO スレッドで行う（`backup/SettingsFileIo.kt`）。

## 実装制約

- ビルド環境のメモリ: 開発機（8GB）に合わせ `org.gradle.jvmargs=-Xmx2g`、`workers.max=2`、
  Kotlin コンパイラは Gradle デーモン内で実行する（`kotlin.compiler.execution.strategy=in-process`）。
- デバッグ版（BL-125）: `debug` ビルドタイプの `applicationIdSuffix = ".debug"`（`io.github.filderschoice.romcha.debug`）で署名版と併存させる。
  アプリ名は `src/debug/res` で「Romcha (debug)」に上書きする（`values` と `values-en` の両方）。デバッグ版は `FIREBASE_ENABLED=false` とし
  （クラッシュ情報を送らない）、google-services.json の client が署名版の applicationId のため `processDebugGoogleServices` を止める。
  リリース版の applicationId・署名・配布物は変えない。名前空間（`namespace`）とコードのパッケージは変えない。
- detekt の `ReturnCount` はガード節を数えず上限 3 とする（JSON 解析の `?: return null` が多いため）。
- テスト名は日本語で振る舞いを書く。ktlint の関数命名規則はテストソースのみ無効化する（`.editorconfig`）。
- 静的解析: ktlint（`ktlint_official`、`@Composable` 関数は命名規則の対象外）、detekt（既定設定＋`config/detekt/detekt.yml` の差分）、
  Android lint（`warningsAsErrors = true`。依存の新版警告のみ `lint.xml` で無効化）。
- 署名鍵（`*.jks` / `*.keystore`）と、移行前の署名情報を書く `local.properties` は `.gitignore` で除外する
  （旧方式の `keystore.properties` も誤コミット防止のため除外を残す）。
- リリース署名（PLAN 6章）: `app/build.gradle.kts` は `RELEASE_STORE_FILE`（相対パスはルート基準）・`RELEASE_STORE_PASSWORD`・
  `RELEASE_KEY_ALIAS`・`RELEASE_KEY_PASSWORD` を、Gradle プロパティ優先、無ければルートの `local.properties`（移行が終わるまで）から
  項目ごとに読み、`RELEASE_STORE_FILE` があれば release を署名する。無ければ未署名でビルドする（鍵が無くても品質ゲート・ビルドが
  通るようにするため）。
- 署名情報の保管: `scripts/register-signing-secrets.ps1` が `local.properties` の値（無い項目は入力）を SecureString にし、
  `Export-Clixml` で `%USERPROFILE%\.secrets\android\romcha.xml` へ保存する（DPAPI。`-Force` 無しでは上書きしない。
  鍵ストアは実在する絶対パスだけ受け付ける）。他の自作リポジトリと同じ方式。
  `:app:releaseDist` がリリース APK を `app/build/dist/romcha-vX.Y.Z.apk`（未署名なら `-unsigned` を付ける。公開事故の防止）へ置き、
  SHA-256 を `sha256sum` 形式の `.sha256` へ書き出す。アセット名の固定は GitHub 追従インストーラ（Obtainium 等）のため。
  R8（`isMinifyEnabled`）は無効のまま（有効化は動作確認の範囲が広がるため別途判断）。
- 版: `versionName` は SemVer でタグ `vX.Y.Z` と一致させ、`versionCode` は `MAJOR × 10000 + MINOR × 100 + PATCH`（現在 1.0.3 / 10003）。
  鍵の作成・署名ビルド・タグ・Releases 公開・ロールバックの手順は `docs/RELEASE.md`。鍵・署名ビルド・タグの push は人が実行し、
  Releases の公開はユーザーの明示指示があればエージェントが実行してよい（自律ループ内では実行しない。2026-10-04 ユーザー判断）。
- リリースビルドのスクリプト（BL-063）: `scripts/release-build.bat` が `scripts/release-build.ps1`（UTF-8 BOM 付き・CRLF。
  Windows PowerShell 5.1 でも日本語を読めるように）を pwsh 優先で呼ぶ（`.bat` のコメントは英数字、改行は CRLF）。
  署名情報は暗号化ファイル（`-SecretsFile`）があればそれ、無ければ `local.properties`。暗号化ファイルの値は `:app:releaseDist` の
  間だけ `ORG_GRADLE_PROJECT_RELEASE_*` で渡し（`--no-daemon`）、`finally` で消す。品質ゲートの実行には渡さない。
  署名情報の事前確認（値は表示しない。ドライブ文字の `:` の
  エスケープは lint の判定に任せ、スクリプトでは確かめない）→ `-VersionName` 指定時の版の書き換え（失敗時は戻す）
  → 品質ゲートの Gradle 分（`:app:lintAnalyzeDebug --rerun` を含む。`local.properties` は lint の解析の入力に含まれず、ビルド
  キャッシュの古い結果が使われることがあるため）→ `:app:releaseDist` → `apksigner` の検証 → 次の手順の表示。版は
  `app/build.gradle.kts` を唯一の正本とし、参考にした sesami-wear の `version.properties` 方式は採らない。push・タグ・公開はしない。
- 依存の脆弱性（BL-112。2026-10-09）: Dependabot アラートの 61 件は、すべてビルドツール側（AGP などのプラグインのクラスパスと、ktlint・lint の設定）で、
  APK に入る実行時の依存（`releaseRuntimeClasspath`）には無い。修正版を `gradle/security-patches.txt`（`group:name:version`）に列挙し、
  ルートの `build.gradle.kts` が buildscript のクラスパスには依存の制約（この版以上）として、全モジュールの設定には `eachDependency`
  （要求された版が修正版より古い時だけ上げる。下げない）として適用する。対象は netty・bouncycastle（署名に使う）・logback（ktlint）・
  jose4j・jdom2・protobuf・commons-compress・commons-lang3（commons-compress の更新で
  引き込まれた）。AGP・Kotlin 自体は上げない（`kotlin-gradle-plugin` の medium は修正版がベータ版のみのため BL-113 で保留）。
  実行時の依存は変わらないことを `releaseRuntimeClasspath` の前後の比較で確認した。マージ後に dependency submission が再実行され、
  アラートは 61 件から 2 件（kotlin-gradle-plugin と commons-lang3）へ減り、commons-lang3 も追加で対応して、
  2026-10-09 の公開後は kotlin-gradle-plugin の 1 件（BL-113 で保留）だけになった（BL-114）。新しいアラートが出たら、まず出どころが APK か
  ビルドツールかを `buildEnvironment`・`:app:dependencies` で調べ、ビルドツール側なら同じファイルへ追記する。
- アプリ名・アイコンに YouTube のロゴ・名称を使わない（PLAN 5.5）。

## エージェント実装指示

- 品質ゲートは `CLAUDE.md`「本リポジトリの品質ゲート定義」のコマンドを使う。
- 外部 API（YouTube・GitHub）への実通信はテストで行わない。MockWebServer と保存済み JSON fixture を使う（guardrails 12.5）。
- 参考にした外部実装は `docs/REFERENCES.md` へ記録し（現状は chat-downloader・pytchat・yt-dlp の方式のみ）、GPL・ライセンス無しのコードは流用しない（PLAN 5章）。
- 要件トレーサビリティ: 実装時は PLAN.md の要件ID（F-*/N-*）をコミット・EXECUTE.md の変更内容へ記載する。

<!-- COPILOT_RECORDS:END -->
