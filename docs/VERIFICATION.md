# 実機検証手順書（人手検証）

BACKLOG の人手検証タスクがある時に、実機で確認するための手順です。確認結果は各表の「結果」欄へ記入し、最後の
「結果の記録」に沿ってエージェントへ伝えてください。結果は BACKLOG へ反映します。
**現在、未確認の項目はありません。** 確認済みの項目は本書から削除しています（結果は `docs/records/managed/EXECUTE.md`・
`CHANGELOG.md` と PLAN 4.2 に反映済み）。新しい人手検証タスクが起票されたら、その章を 0 章の後ろへ足します。

| 項目 | 内容 |
| --- | --- |
| 対象端末 | Pixel 8 Pro（Android 17）。USB 接続（以下の `<シリアル>` は `adb devices -l` で表示される端末のシリアル番号に置き換える） |
| 対象アプリ | デバッグ版（`io.github.filderschoice.romcha.debug`。アプリ名は「Romcha (debug)」）または署名済み APK（`io.github.filderschoice.romcha`）。デバッグ版は署名版と併存する |
| 公式アプリ | YouTube（2026-09-27 時点の端末の版は 21.38.130。検証の時点の版を結果へ控える） |
| 最終実施日 | 2026/11/29（設定のファイル書き出し・読み込み、デバッグ版の併存、通知の固定表示を確認済み。確認済みのため削除） |

「結果」欄の記入値:

| 記入値 | 意味 |
| --- | --- |
| `OK` | 確認内容を満たした |
| `NG：<内容>` | 満たさなかった。起きたこと・表示された文言・操作の直前の状態を書く |
| `未実施` | まだ行っていない（初期値） |
| `対象外：<理由>` | 条件が合わず行えない（例 誤特定が再現せず C5 は対象外） |

本書は常に最新の状態だけを持ちます。確認し直した項目は結果欄を上書きし、過去の結果や経緯は残しません
（修正の経緯は `docs/records/managed/EXECUTE.md`、未解決の NG は `docs/records/managed/BACKLOG.md` で追います）。
アプリを修正して再インストールした場合、その修正に関わる項目は `未実施` に戻して確認し直します。

## 0. 準備

### 0.1 インストール（済みの場合は不要）

```sh
# 端末が複数見える場合（USB と Wi-Fi の二重表示を含む）はシリアルを必ず指定する
adb devices -l
# PowerShell
$env:ANDROID_SERIAL = "<シリアル>"; .\gradlew.bat :app:installDebug
# 確認: versionName がインストールした版、lastUpdateTime がインストールした時刻になっていること
adb -s <シリアル> shell dumpsys package io.github.filderschoice.romcha.debug | findstr "versionName lastUpdateTime"
```

デバッグ版の applicationId は `io.github.filderschoice.romcha.debug`（アプリ名は「Romcha (debug)」）で、署名版と併存します（BL-125）。
本書のコマンドは、デバッグ版を対象にしています。署名版を対象にする時は `.debug` を外してください。
権限の許可（0.2）はアプリごとに必要です。BL-125 より前のデバッグ版（署名版と同じ applicationId で、デバッグ署名のもの）が端末に残っている場合だけ、
署名が違うため署名版を上書きできません。その時は `adb -s <シリアル> uninstall io.github.filderschoice.romcha` で消してください
（設定も権限の許可も消えるので、0.2 をやり直す）。

### 0.2 権限の許可（許可済みの場合は不要）

1. Romcha を起動する。「必要な権限」に 3 項目が並び、未許可の最初の項目が強調されていることを確認する。
2. 「他のアプリの上に重ねて表示」の「設定を開く」→ Romcha を許可 → 戻る。
3. 「通知へのアクセス」の「設定を開く」→ Romcha を許可 → 戻る。
   - 許可のスイッチが押せず「制限付き設定」と表示された場合は、設定 → アプリ → Romcha → 右上のメニュー →
     「制限付き設定を許可」を行ってから再度許可する（adb で入れた場合は通常出ないが、APK を手動で入れた場合に出る）。
     出た場合は結果の記録に書く（配布時の README へ案内を追加するため）。
4. 「通知の表示」の「設定を開く」→ 許可する。
5. 3 項目すべてが「許可済み」になることを確認する。

確認コマンド（任意）:

```sh
# 通知へのアクセス: 出力に io.github.filderschoice.romcha.debug/...MediaListenerService が含まれれば許可済み
adb -s <シリアル> shell settings get secure enabled_notification_listeners
# オーバーレイ: SYSTEM_ALERT_WINDOW: allow なら許可済み
adb -s <シリアル> shell appops get io.github.filderschoice.romcha.debug SYSTEM_ALERT_WINDOW
```

### 0.3 記録の取り方

- 画面の記録: `adb -s <シリアル> shell screencap -p /sdcard/shot.png` の後に
  `adb -s <シリアル> pull /sdcard/shot.png shot-<番号>.png`（手元の端末でスクリーンショットでもよい。
  PowerShell で `exec-out ... >` とリダイレクトすると版によって画像が壊れるため使わない）
- 診断情報: Romcha の三点メニュー →「診断情報」（公式アプリの再生情報）の文字列は長押しで選択・コピーできる。
  メモアプリ等に貼って保存する。表示される `title` / `channel` / `duration` が、動画の特定に使う 3 つの値（識別キー）。
- 動画のタイトル・チャンネル名・URL は、検証に使った動画を後から特定できるように控える。
- 配信者名・チャット本文など第三者の情報が写った画像は、共有の前にその部分を隠す。

## 1. 結果の記録

各表の「結果」欄と、冒頭の「最終実施日」を記入して保存し、エージェントへ「VERIFICATION の結果を記入した」と
伝えてください（途中までの記入でも構いません。`未実施` の項目は次回に回します）。スクリーンショット・診断情報・
`verification-bl072.txt` はファイル名または貼り付けで添えると判定が速くなります。表に収まらない気付き
（操作しにくい点・見えにくい配色など）は、次の「その他」へ書きます。

| その他の気付き |
| --- |
| （未記入） |

エージェントは記入内容を BACKLOG（対象タスクの完了判定、NG の起票）へ反映します。

## 2. 不具合時に取得すると調査が速い情報

アプリはチャットの内容や個人に関わる情報をログへ出しません（N-07）。落ちた場合は次で原因を取れます。

```sh
# 直前のクラッシュ（アプリが落ちた場合）
adb -s <シリアル> logcat -d -b crash | findstr /i romcha
# オーバーレイ・通知アクセスの状態
adb -s <シリアル> shell dumpsys activity services io.github.filderschoice.romcha.debug | findstr /i "ServiceRecord isForeground"
```
