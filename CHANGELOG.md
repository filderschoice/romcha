# 変更履歴

このリポジトリの主要な変更は本ファイルに記録します。

## 2026-11-29

- Google アカウントの自動バックアップによる設定の復元を取りやめ、設定を端末内にのみ保持する元の方針（N-06）へ戻した
  （ユーザー判断。BL-095・BL-097 の一部を取り消し、BL-096 を終了）。Google Play で配布していないため、実機で、再インストール時に
  自動復元されないことを確認した（Google が復元を見送る）。設定画面の「設定をバックアップする」を削除し、再インストールや
  端末の乗り換えでの引き継ぎは、設定のファイル書き出し・読み込みで行う。README・site を更新した
- オーバーレイを終了しても常駐通知「Romcha を表示中」が残り、スワイプでも消せない不具合を直した（BL-127）。終了処理で通知を更新し直して
  いたのが原因で、通知を固定表示にしているかどうかに関係なく起きていた（BL-033 から）。実機（Pixel 8 Pro・Android 17）で、
  設定のファイル書き出し・読み込み（BL-126）と、通知の固定表示の Android 14 以降の挙動（BL-122）を確認した。BL-122 の
  Android 13 以下は実機で確認せず、利用者から問い合わせがあった場合に対応する（ユーザー判断）
- デバッグ版の applicationId に `.debug` を付けて署名版と併存できるようにした（BL-125）。アプリ名は「Romcha (debug)」で、
  デバッグ版はクラッシュ情報を送らない。リリース版の applicationId・署名・配布物は変えない。実機での併存の確認は BL-126
- 設定のファイルへの書き出しと読み込みを設定画面へ追加した（BL-123・BL-124）。ウィンドウの位置・不透明度・表示設定・NG ワードを
  版番号つきの JSON として保存・復元できる。読み込みは全体を検証してから適用し、不正なファイルでは設定を変えない。
  クラッシュ情報の送信の可否はファイルに含めない（同意はファイルを開くだけで切り替わらないようにするため）。
  実機確認は BL-126

## 2026-11-28

- 常駐通知をスワイプで外せなくする設定「通知を固定表示する」を表示設定へ追加した（既定オフ。BL-121）。実機確認は BL-122（人手検証）。

## 2026-10-24

- ガードレール・エージェント指示ルールを配布元 copilot-rules v0.29.0 へ追従した（スキル `guardrail-rules-sync`）。
  規範（禁止事項・git操作の範囲・品質ゲート・記録の更新）の追加・削除は無い。
  - そのままコピー: `CONTRIBUTING.md`（Copilot にも効かせる固有規約は `.github/copilot-instructions.md` へ追記する旨）、
    `docs/guidelines/ADOPTION.md`（`.github/copilot-instructions.md` を「マージする」区分へ移動、`CONTRIBUTING.local.md` の作成手順）
  - マージ: `.markdownlint-cli2.yaml` に `gitignore: true` を追加（Git 管理外の Markdown を検査対象から外し、
    品質ゲートの件数照合と同じ除外にそろえる）。既存の `ignores` は維持
  - 新規作成: `CONTRIBUTING.local.md` を雛形から作成した（2026-10-24 ユーザー判断）。規定ブランチ `main`、
    レビュー責任者は `.github/CODEOWNERS` と同じ `@filderschoice`、自律ループ実行モードは採用、例外の追跡先は BACKLOG、
    固有の文書（`docs/PLAN.md`・`REFERENCES.md`・`RELEASE.md`・`VERIFICATION.md`、`site/`）を記載。従来の暗黙の既定を明文化したもので、運用は変わらない
  - 取り込まない: `dependabot-alert-triage`（配布元版は汎用化したもの。本リポジトリ固有の Gradle 向け版を維持）、
    `.github/CODEOWNERS`、`.vscode/extensions.json`、`CLAUDE.md`（配布元に変更なし）。`.github/copilot-instructions.md` は
    配布元と同一で、固有の追記も無い
  - 常時読み込みの変化: なし（`CLAUDE.md`・`@import` 先・スキルは変更していない）

## 2026-10-16

- site（日本語・英語）を v1.2.0 の内容で `gh-pages`（`0ba6dc8`）へ公開した。公開先で版の表記「v1.2.0」と機能カード「再開」「Resume」が
  表示されることを確認し、DESIGN.md の配布欄に追記した。
- v1.2.0 を公開し、公開した Release の APK での実機確認が済んだ。BL-120（再開機能の 3 点の確認）を完了として BACKLOG から削除し、DESIGN.md の配布欄に v1.2.0 を追記した。
  GitHub Release は 2026-10-16 に公開（タグ `v1.2.0` は `main` の dec5f5e、署名済み `romcha-v1.2.0.apk` と `.sha256`。
  SHA-256 は `fb7fc676…5911b`）。README の機能一覧の「実機確認待ち」を外した。
- v1.2.0 のリリース準備として版を更新した（`versionName` 1.2.0・`versionCode` 10200。README・site の版表記も追従）。
  含まれる変更は YouTube の一時停止を再開するボタンと自動再開（BL-116〜BL-119）。署名ビルド・タグの push・Release の公開は未実施。
  あわせて site（日英）に「再開」の機能カードを、README の機能一覧に再開ボタンの行を追加し、README のヘッダーのボタンの並び
  （左から再開・設定・最小化・隠す）を実装に合わせた。

- 他アプリに音声を奪われて止まった YouTube の再生を再開する機能を追加した（BL-116〜BL-118）。フローティングウィンドウのヘッダーに「再開」ボタン
  （一時停止中だけ有効。MediaSession へ直接 `play()` を依頼し、前面アプリのウィンドウフォーカスを動かさない）と、表示設定の
  「一時停止したら自動で再開する」（既定オフ。2 秒待って再開、30 秒に 3 回まで）を追加。結果は診断情報の画面と Logcat に出す。
  常駐通知への「再開」は、通知シェードの操作がウィンドウフォーカスを動かすため追加しない。新しい権限・通信先は無い。

## 2026-10-13

- ガードレール・エージェント指示ルールを配布元 copilot-rules v0.28.0 へ追従した（スキル `guardrail-rules-sync`）。
  規範（禁止事項・git操作の範囲・品質ゲート・記録の更新）の追加・削除は無い。
  - そのままコピー: `rules/guardrails-unified.v1.md`（3.4 禁止カテゴリの列挙を1文の要約へ縮め、定義を
    `rules/guardrails-app.v1.md` 3.4 へ移設）、`rules/guardrails-app.v1.md`、`docs/guidelines/RULE.md`、
    `docs/guidelines/ADOPTION.md`、`.github/copilot-instructions.md`（「提示の仕方」を新設。編集できるエージェントは
    編集をもってコード・差分の提示に代える）
  - スキル: `autonomous-loop`・`docs-consistency-review`・`pr-create` を配布元の版へ置き換えた
    （`pr-create` の `model: haiku` は配布元も同じ指定）
  - マージ: `CLAUDE.md` から、共通規約と重複する行（指示参照の優先順位1位、記録ファイルの編集権限）と
    権限設定の節の冗長な記述を削除した。品質ゲートの具体コマンド、脆弱性チェックの判断は維持
  - 取り込まない: `dependabot-alert-triage`（本リポジトリ固有の Gradle 向け版を維持）、`.github/CODEOWNERS`、
    `.markdownlint-cli2.yaml`（コメントの差のみ）、`.vscode/extensions.json`
  - 常時読み込みの変化（バイト）: `CLAUDE.md` 5684 → 4780、`rules/guardrails-unified.v1.md` 8358 → 7702、
    `.github/copilot-instructions.md` 11489 → 11909（提示の仕方を新設したため増加）

## 2026-10-12

- リポジトリ内スキルの実行モデルの固定を棚卸しした（スキル `skill-model-pinning`）。`pr-create` だけ `model: haiku` を指定した
  （手順が定型で判断材料がリポジトリに揃い、`git push` とマージはユーザーが実行するため）。`autonomous-loop`（実装・判断そのものが成果物）、
  `dependabot-alert-triage`（アラートの切り分けと修正版の選定が判断）、`docs-consistency-review`（横断点検の判断が成果物）は指定しない。
  指定はスキルを実行したターンの間だけ効く。
- リポジトリ外の変更: ユーザー共通スキル（`~/.claude/skills/`）は変更なし。既存の指定（`backlog-summary`・`commit-changes` は haiku、
  `github-release-publish`・`prune-merged-branches` は sonnet）は分類基準に合致していた。残りは参照用または判断を伴うため指定しない。

## 2026-10-09

- v1.1.0 の公開後の実機の確認が済み、BL-110 を完了として BACKLOG から削除した（RELEASE.md の P2・P3・R3）。v1.0.3 の署名済み APK を入れた Pixel 8 Pro で、
  「更新を確認」が「新しい版 1.1.0 が公開されています。」と「ダウンロードページを開く」を出し（`releases/latest` を開く）、v1.1.0 の署名済み APK を
  上書きインストールでき、設定が引き継がれ、「更新を確認」が「最新の版です。」になった。

- v1.1.0 を公開した
  （タグ `v1.1.0` は `main` の 686b08f、署名済み `romcha-v1.1.0.apk` と `.sha256`。SHA-256 は `a8bf7df9…fba553`）。署名証明書は v1.0.3 と同じ鍵で、
  ダウンロードした APK のハッシュが `.sha256` と一致することを確認した。site（日本語・英語）も `gh-pages` へ公開した。
  公開後は Dependabot アラートが kotlin-gradle-plugin の 1 件（BL-113 で保留）だけになり（BL-114 完了）、依存グラフ（SBOM）に Gradle の依存が
  載っていることを API で確認した（BL-093 完了）。BL-110 は、残りの実機確認（P2・P3）だけにした。DESIGN の「配布」を実績に合わせた。

- Dependabot アラートが、BL-112 の対応のマージ後に 61 件から 2 件（medium）へ減ったことを確認した。残りは kotlin-gradle-plugin（BL-113 で保留）と、
  commons-compress の更新で引き込まれた commons-lang3 で、後者は `gradle/security-patches.txt` に 3.18.0 を追加して対応した（ビルドツール側のみ。
  実行時の依存は変わらない）。スキル `dependabot-alert-triage` に、この落とし穴を追記した。

- `docs/VERIFICATION.md` の S6（ライトテーマと大きい文字サイズでの見え方）が OK となり、BL-102（設定画面の再編の実機確認）を完了として BACKLOG から削除した。
  確認済みの S6 は VERIFICATION から削除した（BL-115 の修正後の再確認）。

- フローティングウィンドウのライトテーマで、暗い動画の上だと文字が背景と同化して読めない不具合を修正した（BL-115）。濃い文字が半透明の白の背景を
  通して沈むため、ライトだけ文字に白の縁取りを付け、補助の文字・アイコンの色を濃くした（ダークは変更なし）。実機で暗い壁紙と動画の上でも
  読めることを確認した。`docs/VERIFICATION.md` の S1〜S5（設定画面・言語・チャット未生成の案内）は OK のため削除し、BL-105 を完了とした。

- Dependabot アラート 61 件（critical 11・high 43・medium 6・low 1）を調べ、すべてビルドツール側の依存（AGP などのプラグインのクラスパスと、
  ktlint・lint の設定）で、APK に入る実行時の依存には無いことを確認した（BL-112）。netty・bouncycastle・logback・jose4j・jdom2・protobuf・
  commons-compress は `gradle/security-patches.txt` の修正版へ上げた（実行時の依存は変わらない）。`kotlin-gradle-plugin`（medium）は
  修正版がベータ版のみのため保留し（BL-113。要確認）、マージ後のアラートの再評価の確認は人手検証とした（BL-114）。

- v1.1.0 のリリースを準備した（BL-110 の準備分）。`app/build.gradle.kts` の版を 1.1.0（versionCode 10100）へ上げ、README の「状態」、`site/index.html`・
  `site/en/index.html` の版表記、`site/app.json` の version、DESIGN の配布を合わせた。署名ビルド・タグ・Release の作成は人が行う（docs/RELEASE.md）。
  v1.0.3 からの主な変更は、設定画面の再編（歯車・三点メニュー）、日本語と英語の切り替え、配信直後でチャットが未生成の動画の案内と自動再確認、
  チャットを出せない時の同期状態の更新、フローティングウィンドウの言語追従、設定のバックアップと初期化、site の英語対応。

- site を日本語と英語に対応した（BL-111）。日本語（既定）は `site/index.html`、英語は `site/en/index.html` で、ヘッダー右端のボタンで
  相手のページへ切り替える（JavaScript を使わない方針のため、ページを分けてリンクにした。`hreflang` も付けた）。図の中の文字も英語にした
  版を `site/assets/en/` に置いた。

- リリースに向けてドキュメントと site を最新化した（BL-109）。README の機能表と使い方に設定画面・言語の切り替え・配信直後のチャットの案内を追加し、
  DESIGN の古い記述（HOME のスイッチ・日本語のみ）を直し、VERIFICATION に BL-101〜108 の確認項目（S1〜S6）を追加した。PLAN.md は本文を
  書き換えず、冒頭に位置づけを、末尾に「現行実装との差異」を追加した。site は機能カード（言語・配信直後の案内）・使い方・プライバシーの
  設定画面の記述を現行にした。版の表記（v1.0.3）は、リリース時に人が更新する（BL-110）。

- 配信直後のアーカイブでチャットが読めない時の案内と自動再確認を追加した（BL-106）。YouTube が理由を示さない場合は「配信直後はリプレイの準備に
  時間がかかることがあります」と案内し、ライブ終了後と同じ間隔（30 秒〜10 分、合計約 18 分）で自動で確認する。使えるようになればそのまま表示する。
  チャット無効など YouTube が理由を示す場合は、従来どおり待たずに理由を表示する。

- 設定画面で言語を切り替えても、起動済みのフローティングウィンドウが前の言語のままだった不具合を修正した（BL-107）。
  言語の変更をウィンドウと通知へ伝え、表示中のまま切り替わるようにした。

- 動画は特定できたがチャットを出せない時（チャット無効・リプレイ未生成）に、フローティングウィンドウの同期状態が「未検出 0:00」のまま
  止まる不具合を修正した（BL-108）。公式アプリの再生中は「同期中」と再生位置を更新し続ける。

- 日本語と英語に対応し、設定画面の「言語」から切り替えられるようにした（BL-104）。既定は日本語。切り替えは OS のアプリ別言語を使い、
  フローティングウィンドウのお知らせ・同期状態も端末の言語で表示する。あわせて設定画面の「表示設定」の矢印を縦方向の中央にそろえ、
  補足説明を文章にした（BL-103 の追加調整）。

- 設定画面の「表示設定」を、行末の矢印とアイコンの背景色で、別の画面へ進む項目だと分かるようにした（BL-103）。

- 設定のメニュー構成を見直した（BL-101）。ホームは操作（権限・開始/終了・URL）だけにし、右上に歯車（設定）と三点メニュー
  （診断情報・ライセンス）を置いた。バックアップ・クラッシュ情報・キャッシュ消去・設定の初期化・アップデートは、新しい「設定」画面に
  アイコン付きのリスト形式でグループ化した。表示設定も項目をグループに整理し、説明文を短くした。設定の保存形式と既定値は変えていない。

## 2026-10-08

- BL-086（GitHub 統計を日次で蓄積する非公開リポジトリ app-pulse の導入。人手検証）が、app-pulse リポジトリ側で対応済みであることを
  ユーザーから受けて、未対応事項から削除した。本リポジトリ側の変更は無い。

- 画面端へ退避したつまみを、内側へのスワイプで戻せない不具合を修正した（BL-100）。つまみが画面端にあるため、OS の戻るジェスチャーに
  スワイプを奪われていた（タップでは戻せていた）。つまみに `systemGestureExclusion` を付けた。実機（Pixel 8 Pro）で、縦・横の画面の
  左右の端への退避と、内側へのスワイプ・タップでの復帰を確認した（BL-094 の確認が完了したため削除）。

- 設定のバックアップが実際には書き出されない不具合を修正した（BL-099）。バックアップエージェントを追加したことで、バックアップが
  キー値方式で呼ばれ、規則（`data_extraction_rules.xml`）の設定ファイルが書き出されていなかった。マニフェストへ
  `android:fullBackupOnly="true"` を付けた。実機（Pixel 8 Pro。端末内のローカル転送先）で、バックアップ → データ消去 → 復元により、
  設定（overlay・display）だけが戻り、動画の特定結果のキャッシュは戻らないこと、「設定のバックアップ」をオフにすると
  書き出されず復元もされないことを確認した。

- 動画を特定できない不具合を修正した（BL-098）。実機（Pixel 8 Pro）で、長い動画タイトル＋チャンネル名の検索語が YouTube の検索で 1 件も
  返らず（応答は `backgroundPromoRenderer` のみ）、「動画を特定できません」になっていた。メディア情報（タイトル・チャンネル・長さ）は
  取れていた。関連する候補が無い時は、タイトルだけで検索し直すようにした。実機で候補 19 件・最高 100 点で自動確定することを確認した。
  調査用に、検索の件数と点数、候補が無い時の応答の項目種別だけをログ（タグ `romcha.search` / `romcha.resolve`）へ出す。
  タイトル・チャンネル名は記録しない。

- アプリの設定（ウィンドウの位置・大きさ・不透明度、表示の絞り込み・NG ワード、クラッシュ情報の送信の可否）を Android の自動バックアップの
  対象にし、アンインストール・再インストール時に復元できるようにした（BL-095。ユーザー依頼）。`allowBackup=true` と
  `data_extraction_rules.xml` の `<include>` で設定の SharedPreferences だけを対象とし、動画の特定結果のキャッシュは対象外のまま。
  README・site のプライバシー欄・DESIGN を合わせた。実機での復元の確認は BL-096（人手検証）。
- 設定のバックアップを HOME 画面のスイッチで切り替えられるようにし（`RomchaBackupAgent` がオフの間は書き出さない）、
  設定を初期値へ戻す「設定を初期化する」（確認ダイアログ付き）を追加した（BL-097。ユーザー依頼）。

## 2026-10-05

- v1.0.3 の公開に向けて、site のプライバシー欄（クラッシュ情報の送信先・収集項目・既定オン・オフにする手順）と版表記、
  `site/app.json`、README の状態、DESIGN の配布と版を更新した（BL-092）。版を 1.0.3（versionCode 10003）へ上げた。
  タグと Release の作成・push は未実施（人が行う）。

- Crashlytics の実機確認（BL-091。人手検証）が完了した。リリース署名ビルド（v1.0.3）で、設定オン時にテストクラッシュが Firebase コンソールへ届き、
  オフ時には届かないことを確認した。検証用のテストクラッシュは未コミットの一時パッチで、元へ戻した。BL-092 の依存を外した
  （公開する版が決まるまで着手しない条件は残る）。

- Gradle の依存グラフを GitHub へ提出するワークフロー `.github/workflows/dependency-submission.yml` を追加した（BL-076。ユーザーが導入を承認）。
  取り込みと Dependency graph への表示の確認は BL-093（人手検証）。

## 2026-10-04

- クラッシュ情報の送信（Firebase Crashlytics。BL-088・BL-089）の要件変更を DESIGN・PLAN N-05・README のプライバシー欄へ反映した（BL-090）。
  外部通信を利用者の操作に限る方針の例外として、クラッシュ情報を既定オンで送り、設定でオフにできる。site は未公開の機能を載せない方針のため、
  公開する版が決まった時に反映する（BL-092）。

- アプリの動作状況の収集方針を決定した（ユーザー判断）。Firebase Crashlytics のみを採用し（Analytics は入れない）、送信は既定オン＋設定でオプトアウト、
  google-services.json は公開リポジトリへ含めない。BL-087 を閉じ、実装を BL-088（Gradle 組込み）・BL-089（設定とオプトアウト）・
  BL-090（ドキュメント反映）・BL-091（Firebase 準備と実機確認。人手検証）へ分解して `docs/records/managed/BACKLOG.md` へ登録した。
  これは外部通信を利用者の操作に限る従来方針の変更で、DESIGN.md は BL-090 で改める。BL-076（dependency submission）は
  Actions の利用コストをユーザーが確認してから判断するため、要確認のまま保留。

- アプリの利用状況・動作状況の把握について検討し、`docs/records/managed/BACKLOG.md` へ登録した。
  GitHub の統計を複数リポジトリ分まとめて蓄積する非公開リポジトリ app-pulse の導入（BL-086。人手検証。本リポジトリの変更は不要）と、
  アプリの動作状況の収集方針の判断（BL-087。要確認。自動送信の可否など）。配布・関心の指標は GitHub 側を正とし、アプリ側では取らない。
  開発者だけが閲覧し、公開する場合は Pages への手動の追記とする方針。費用は 0 円の範囲。

- v1.0.2 を公開した（タグ `v1.0.2` は `main` の 1c4049c、署名済み `romcha-v1.0.2.apk` と `.sha256`。
  SHA-256 は `1f87415c…8f2e3c`）。UI/UX 改善（BL-077〜BL-081）を含む。README の「状態」、`site/index.html` の
  版表記・機能カード・使い方、`site/app.json` の version、DESIGN の配布と版を v1.0.2 に合わせた（BL-085）。
  実機確認が済んだ BL-058（P3）・BL-073（C5）・BL-082 を BACKLOG から削除し、`docs/VERIFICATION.md` の結果を反映した。
  リリースノートの原本は GitHub Releases。

- `docs/VERIFICATION.md` に BL-082（UI/UX 改善の実機確認）の 3 章（U1〜U9）を追加し、結果の記録を 4 章へ繰り下げた（BL-084）。
  BL-082 のタスク内容は観点を手順書へ寄せて要約にした。BL-073 の完了条件が指していた章番号（3 章 → 1 章）の古い記述を直した。

- README の「使い方」を UI/UX 改善（BL-077〜BL-081）に合わせた（BL-083）。権限がすべて許可済みなら 1 行にまとまること、
  ウィンドウ上部のお知らせ帯の色の意味（灰色は案内、赤は失敗）と空の一覧の案内、表示設定の「ヘッダーのボタンを大きくする」を追記した。
  「状態」欄の版は v1.0.1 のまま。

- UI/UX 改善（BL-077〜BL-081）に対するドキュメントと site の反映漏れを点検し、`docs/records/managed/BACKLOG.md` へ登録した
  （自律ループ第1イテレーション）。README の使い方（BL-083）、VERIFICATION への BL-082 の章の追加（BL-084）、
  site の機能カードへの反映（BL-085。配布中の v1.0.1 に無い機能を載せないため、次の版の公開時まで保留。ユーザー判断）。
  site の画面イメージ（`site/assets/screen.svg`）はお知らせ帯・ヘッダーのボタンの大きさを描いていないため変更不要とした。

- アプリの UI/UX レビューを行い、改善施策を `docs/records/managed/BACKLOG.md` へ登録した（自律ループ第1イテレーション）。
  お知らせ帯の色分け（BL-077）、空の一覧の案内文（BL-078）、表示設定画面の行全体のタップ（BL-079）、HOME 画面の整理（BL-080）、
  ヘッダーのボタンの大きさの切り替え（BL-081。36dp と 48dp。ユーザー判断）。

- ドキュメントを最新化した（自律ループ）。アプリの作成背景（YouTube 公式アプリの小窓ではチャットが見えなくなるため、
  フローティングに対応したチャットビューワーが欲しかった）を、`README.md` の「作成の背景」、`site/index.html` の「作った理由」節と
  ヒーロー文・description、`site/README.md`、DESIGN の「作成の背景」へ追記した。`site/app.json` の `updated` を更新した。
  「作った理由」には、小窓ではチャットが見えない状態と Romcha で浮かべた状態を比べる図解
  `site/assets/floating.svg`（架空の名前・チャットのダミー）も載せた。
  他のドキュメントは実装・公開状況と整合していることを機械検査（リンク到達性・時点情報の抽出）で確認した。

- ポートフォリオ（`site/`）を GitHub Pages で公開した（<https://filderschoice.github.io/romcha/>）。`gh-pages` ブランチ（`/ (root)`）から配信され、
  トップ・CSS・`app.json`・画像の取得と、ページ内のリンクを確認した。BL-061 を完了として BACKLOG から削除し、
  `docs/VERIFICATION.md` から端末を使わない作業の章を除いた。
- BL-059 を閉じた。Dependabot alerts は有効だが、Dependency graph に Gradle の依存は検出されなかったため、
  dependency submission（GitHub Actions）を導入するかの判断を BL-076（要確認）へ切り出した。
- ポートフォリオ（`site/`）を GitHub Pages で公開する準備をした（sesami-wear と同じ `gh-pages` ブランチ方式。ユーザー判断）。
  `site/.nojekyll` の追加、`site/app.json` の `links.homepage`、`site/index.html` の `og:url`・`canonical`、
  `site/README.md` の公開手順、README・DESIGN・VERIFICATION を更新した。公開（`gh-pages` の push と Pages の設定）は
  `main` へのマージ後にユーザーが行う（BL-061）。
- Releases の公開の運用方針を改めた（ユーザー判断）。ユーザーが明示的に指示した場合に限り、エージェントが `gh release create --verify-tag` で
  公開してよい。鍵・署名ビルド・タグの push は引き続き人が行い、自律ループ実行モード内では公開しない。
  `docs/RELEASE.md` と DESIGN の記述を合わせ、BL-065 を完了として BACKLOG から削除した。
- ポートフォリオ（`site/`）の画面イメージ `site/assets/screen.svg` を、架空の動画とダミーのチャット（上位チャットを含む）による図解へ
  描き直した。実機では YouTube の動画とチャットの時刻を同期した画面を撮れないため、スクリーンショットへの差し替えはしない
  （ユーザー判断）。`site/index.html` の `alt` と `site/README.md` を合わせた。BL-061 は公開方法の決定だけに絞った。
  BL-058 は P2・P4・K1 の確認結果（OK）を反映し、残る P3（次の版の公開後）を `docs/VERIFICATION.md` に残した。
- リポジトリを公開（public）にし、公開時の設定を行った。About の説明・topics を設定し、main に ruleset（ブランチの削除・force push の禁止、
  Pull Request 必須。Repository admin は bypass）を設定し、Dependabot alerts を有効にした。BL-069 を完了として BACKLOG から削除し、
  BL-059（Dependency graph が Gradle の依存を検出するかは再確認待ち）と BL-058 の記述を更新した。
  README・RELEASE・DESIGN・VERIFICATION の「リポジトリが非公開」の記述を公開済みの内容へ改めた。
- 脆弱性の報告方法を示す `SECURITY.md` を追加した（窓口は GitHub Issues。悪用手順・個人情報を書かないお願いと対象外を記載）。
  `README.md` の「問題の報告」節から参照した（BL-074）。
- リポジトリの公開（public 化）前の再点検を行った。履歴全体に秘密情報（鍵・トークン・パスワード）が無いことを確認した。
  コミットに記録された作者のメールアドレスは履歴を書き換えずにそのまま公開することとした（ユーザー判断）。
  指摘を `docs/records/managed/BACKLOG.md` へ登録し（BL-074 SECURITY.md の追加、BL-075 実データの fixture に残る配信者の情報の置き換え）、
  BL-069 へ main の ruleset 設定を加えた（自律ループ第1イテレーション）。

## 2026-10-03

- 実機検証（`docs/VERIFICATION.md`）の結果を BACKLOG・DESIGN へ反映した。BL-071（同名のライブ配信でも今の配信のチャットが出る）、
  BL-072（動画切り替え直後に識別キーが混ざる状態は見られず、特定の待ち（デバウンス）は入れない）、BL-024（D6 終了後のリプレイ切り替え）を
  完了として BACKLOG から削除した。BL-073 は C1〜C3 を確認し、誤特定からの回復（C5）だけが未確認のため進行中で残した。
  VERIFICATION から確認済みの項目を除き、残りを BL-073（C5）・BL-058・BL-069・BL-059・BL-061 へ絞った。

## 2026-10-02

- v1.0.1 の GitHub Release を公開した（ユーザーの明示指示でエージェントが `gh release create --verify-tag` で公開。タグ `v1.0.1` は `main` の
  8fa99f3、署名済み APK と `.sha256`。公開した APK の SHA-256 の一致を確認）。ライブ中の誤特定の修正とキャッシュを消す操作を含む。
  `README.md` の状態表・`site/app.json`・`site/index.html`・`docs/RELEASE.md`・DESIGN・BL-058 へ反映した。

## 2026-09-29

- Google Play での公開を検討したが、非公式 API を使う非公式アプリであり Play の審査・ポリシーにそぐわないため、GitHub Releases のみで
  公開する方針を維持した（ユーザー判断）。判断理由を `docs/PLAN.md` 6章に追記した。

## 2026-09-28

- 履歴に残る検証端末のシリアル番号は、履歴を書き換えずにそのまま公開することとした（ユーザー判断）。BL-070 を閉じ、BL-069 の依存から外した。
- `README.md` に「問題の報告」節（GitHub Issues の窓口、報告に書く情報、個人情報を書かないお願い）を追加した（BL-068）。
- `.github/CODEOWNERS` の配布テンプレートのプレースホルダ（`@your-org/...`）を、リポジトリ所有者（`@filderschoice`）へ置き換えた（BL-067）。
- `docs/VERIFICATION.md` から検証端末のシリアル番号を除き、`<シリアル>`（`adb devices -l` で確認する値）へ置き換えた（BL-066）。
- リポジトリの公開（public 化）に向けた点検の指摘を `docs/records/managed/BACKLOG.md` へ登録した（BL-066〜BL-070。
  検証端末のシリアル番号・CODEOWNERS のプレースホルダ・README の問い合わせ窓口・公開の操作・履歴に残るシリアルの扱い。自律ループ第1イテレーション）。
- `docs/records/managed/BACKLOG.md` へ、v1.0.0 の GitHub Releases 公開をドキュメントへ反映するタスク（BL-064）と、
  Releases の公開を誰が行うかの規定の見直し（BL-065。要確認）を登録した（自律ループ第1イテレーション）。
- v1.0.0 の GitHub Release 作成を `README.md` の状態表・DESIGN・BACKLOG（BL-058 を残りの確認へ絞った）・`site/app.json`・`docs/RELEASE.md` 6章へ反映した（BL-064）。
  リポジトリが非公開の間は「更新を確認」が「公開されている版はまだありません。」になること（API が 404 を返す）を記載した。

## 2026-09-27

- `docs/records/managed/BACKLOG.md` へ、リリースビルドを簡易化するスクリプトの作成（BL-063。ユーザー指示）を登録した
  （自律ループ第1イテレーション）。
- `docs/records/managed/BACKLOG.md` へ、リリース署名の情報を `local.properties` から読むよう変える修正（BL-062。ユーザー指示）を
  登録した（自律ループ第1イテレーション）。
- `docs/records/managed/BACKLOG.md` へ、ユーザー指示のアプリ紹介ポートフォリオ（BL-060）と、その実機画像の差し替え・公開方法の
  決定（人手検証 BL-061）を登録した（自律ループ第1イテレーション）。
- 脆弱性チェックの代替手段を GitHub の Dependabot アラートとした（ユーザー判断）。`CLAUDE.md`「本リポジトリの品質ゲート定義」の
  説明と PLAN 9章を更新し、BL-057 を閉じて、リポジトリ設定での有効化と検出範囲の確認を人手検証 BL-059 として登録した。
- `docs/records/managed/BACKLOG.md` の BL-027（M5 配布）を、ユーザー回答（コード整備までを範囲とし、更新確認は手動のみ）に
  基づいて BL-054〜BL-058 へ分割した（自律ループ第1イテレーション）。
- 実機検証 BL-053（`docs/VERIFICATION.md` の G1。フローティングからアプリ本体を開く）が OK だったため完了とし、
  BACKLOG と `docs/VERIFICATION.md` から削除した。DESIGN に確認済みを反映した。
- `docs/records/managed/BACKLOG.md` へ、フローティングの設定メニューからアプリ本体を起動する機能（BL-052）と、その人手検証（BL-053）を
  登録した（自律ループ第1イテレーション）。
- 実機検証 BL-048（`docs/VERIFICATION.md` の F1〜F15。M3・M4 と BL-034〜BL-051 の表示・操作）がすべて OK だったため完了とし、
  BACKLOG と `docs/VERIFICATION.md` から削除した。README の状態表から確認済みの「実機確認待ち」を外し、DESIGN に確認済みを反映した。
- `docs/records/managed/BACKLOG.md` へ、実機確認での指摘（退避中のつまみの横幅を広げる）を BL-051 として登録した
  （自律ループ第1イテレーション）。
- `docs/records/managed/BACKLOG.md` へ、実機確認での指摘（退避のドラッグが画面幅で止まる）を BL-050 として登録した
  （自律ループ第1イテレーション）。
- `docs/records/managed/BACKLOG.md` へ、ユーザー指示のフローティングウィンドウの画面端への退避と復帰（BL-049）を登録し、
  人手検証 BL-048 の確認対象に加えた（自律ループ第1イテレーション）。
- `docs/VERIFICATION.md` から確認済みの項目（BL-021・BL-022・BL-023 の全項目、BL-024 の D1〜D5）を削除し、未確認の
  BL-024 の D6 と BL-048 だけを残した（ユーザー指示）。章番号を詰め、BACKLOG・PLAN の参照を合わせた。
- `README.md` の状態表と使い方を M3・M4 の実装（BL-034〜BL-047）に合わせて更新し、`docs/VERIFICATION.md` に
  BL-048（表示の調整と操作）の確認表（5 章）を追加した。以降の章番号を 1 つずつ繰り下げた。
- `docs/records/managed/BACKLOG.md` へ、ユーザー指示の2件（チャットの文字サイズ、ヘッダーの配色）と M3・M4 を要件単位に分解して登録した
  （BL-034〜BL-048。BL-025 / BL-026 は分割により削除。自律ループ第1イテレーション）。
- `docs/records/managed/BACKLOG.md` へ PLAN.md（M0〜M5）をタスク分解して登録した（自律ループ第1イテレーション）。
- `docs/records/managed/BACKLOG.md` の先頭へ `markdownlint-disable-file MD041` を追加し、DESIGN.md / EXECUTE.md と体裁を揃えた（ユーザー承認済み）。
- `CLAUDE.md`「本リポジトリの品質ゲート定義」の `replace-me` を Gradle のコマンド（ktlint・detekt・Android lint、
  compileDebugKotlin、単体テスト）へ置き換えた。脆弱性チェックはコストに見合わないため導入しない（ユーザー判断）。
  導入完了に伴い、同節の記入方法コメントを削除した。
- `README.md` を追加した（概要・免責・使い方と権限の用途・動作環境・ビルドと品質ゲート・構成・プライバシー・ライセンス）。
- `README.md` の状態表と使い方を M2（ライブ・プレミア対応）の実装に合わせて更新した。
- 実機検証手順書 `docs/VERIFICATION.md`（BL-021〜BL-024）を追加し、README からリンクした。各確認表に結果欄と記入値の凡例を設け、
  最新の結果だけを上書きで保持する（履歴は残さない）運用とした（BL-030）。
- 実機検証（`docs/VERIFICATION.md`、Premium 有り／無しの両環境）の結果を反映した。BL-021（MediaSession）と BL-023（リプレイ同期）は
  完了し BACKLOG から削除した。BL-022 は実応答からの fixture の作り直し、BL-024 は D6（終了後のリプレイ切り替え）を残して進行中とした。
  PLAN の Q-01 / Q-02 を決定済みにし、4.2・4.3・K-01 / K-02 / K-05 を検証結果で更新した。
  広告中の扱いを確認する人手検証 BL-031 を起票した。DESIGN に検証結果を追記した。
- 広告中の同期ずれを既知の制約として `README.md` に追記し、動作環境とテストの説明を検証結果に合わせて更新した（BL-031 の決定）。
- 常駐通知の動画タイトルが動画の切り替えに追従することを実機で確認し、BL-033 を完了とした。
