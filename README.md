# ClockCalendarWidget

[![CI](https://github.com/rendya2501/ClockCalendarWidget/actions/workflows/ci.yml/badge.svg)](https://github.com/rendya2501/ClockCalendarWidget/actions/workflows/ci.yml)  
アナログ時計(秒針あり)と月カレンダーを1枚にしたAndroidホーム画面ウィジェット。広告・課金・権限なし。

- 最低Android 12 (API 31)
- 時計の部分をタップすると時計アプリ、カレンダーの部分をタップするとカレンダーアプリを起動(開くアプリは設定で変更可)
- ウィジェットを長押しして、タイムゾーン、テーマ、デジタル時計の有無などを変更可
- カレンダーは常に6週表示。前月末・翌月初は薄く表示

## インストール

1. [Releases](../../releases) から最新の `clock-calendar-widget-vX.Y.Z.apk` をスマホでダウンロードして開く
   (ブラウザに「提供元不明のアプリ」のインストールを許可する必要があります)
2. ホーム画面の空きを長押し → ウィジェット → Clock Calendar Widget から追加

アップデートも同じ手順で、新しいAPKを開いて上書きインストールします。

## 設定(ウィジェットを長押し)

ウィジェットを長押しして「設定」を開くと、次の項目を変えられます。

- **タイムゾーン**: 「都市」の行をタップして一覧から選びます(都市名は端末の言語で表示され、日本語でも英語でも検索できます)。初めは「端末の設定に従う」になっていて、選ぶと針・デジタル時計・カレンダーの日付がその都市の時刻になります
- **表示**: 次の項目を切り替えられます
    - テーマ(ダーク / ライト / 端末に従う)。設定画面の色もこのテーマに合わせて変わります。「端末に従う」は、端末のダーク設定を切り替えたあと、次の更新(最大30分)で反映されます
    - 文字盤の中のデジタル時計(HH:mm)の表示/非表示。針はデジタル時計の下を通ります
    - 次のアラームが設定されているときに出るベルの表示/非表示
    - 文字盤の都市コード(Tokyo → TYO など)の表示/非表示
    - 秒針の表示/非表示
    - カレンダーの週の始まり(日曜/月曜)
    - 日本の祝日を赤く表示(日本のタイムゾーンのときだけ。祝日は、ネットや権限なしで、アプリの中で計算しています)
    - 時計とカレンダーの左右の入れ替え(初めは時計が左)
    - 背景の濃さ(0〜100%。下げると壁紙が透けます)
- **タップしたときに開くアプリ**: 時計の部分とカレンダーの部分で、それぞれ別のアプリを選べます(「何もしない」も選べます)。都市の選択と同じ画面で、アプリ名で検索でき、いま選んでいるものにはチェックが付きます。「既定」「何もしない」は一覧の上に固定されます(キーボードを出している間は隠れます)。初めは端末の時計アプリと既定のカレンダーアプリです

日付が変わると、カレンダーは数分以内に切り替わります(別のタイムゾーンを選んだ場合は、その地域の0時に切り替わります)。省電力のため、正確な時刻のアラームは使っていないので、数分ずれることがあります。

## リリース手順(開発者向け)

リリースはGitHub Actionsの手動実行で行います。タグの作成、APKのビルド、Releaseへの添付まで自動です。

1. GitHubの Actions → **Build and Release APK** → **Run workflow**
2. バージョンアップの種類を選んで実行
    - `patch`: 不具合修正・見た目の微調整 (1.0.2 → 1.0.3)
    - `minor`: 機能追加 (1.0.2 → 1.1.0)
    - `major`: 大きな作り直し (1.0.2 → 2.0.0)
3. 実行画面の Summary で、現在のバージョンと更新後のバージョンを確認
4. 問題なければ **Review deployments** → `release` にチェック → **Approve and deploy**
   (違っていれば **Reject** してやり直す)

### バージョンの決まり方

- `versionName`: 最新の `vX.Y.Z` タグから自動で計算(タグがなければ 1.0.0 が起点)
- `versionCode`: Actionsの実行番号 + 1(自動)
- 一度出したタグやAPKは作り直さない。直したいときは新しいバージョンを切る

### 初回設定(最初の1回だけ)

**1. 署名キーをSecretsに登録する**

Settings → Secrets and variables → Actions に次の4つを登録します。未登録だとワークフローは失敗します。

| 名前 | 内容 |
|---|---|
| `KEYSTORE_BASE64` | keystoreファイルをBase64にした文字列 |
| `KEYSTORE_PASSWORD` | keystoreのパスワード |
| `KEY_ALIAS` | キーのエイリアス |
| `KEY_PASSWORD` | キーのパスワード |

Base64への変換:

```powershell
# Windows (PowerShell)
[Convert]::ToBase64String([IO.File]::ReadAllBytes("release.jks")) | Set-Clipboard
```

```bash
# Linux
base64 -w0 release.jks
```

署名キーを変えると、入れ替え前のアプリに上書きインストールできなくなります(アンインストールが必要)。
同じキーを使い続け、バックアップを必ず取ってください。keystoreファイルはリポジトリに入れないこと。

**2. Environment `release` を作る**

Settings → Environments → New environment → 名前を `release` にして作成 →
**Required reviewers** に自分を追加します。「Prevent self-review」はオフのままにします(自分で承認するため)。

## 開発

- **テスト**: `./gradlew :app:testDebugUnitTest`(週の並び、0時の計算、祝日、都市コードなど、純粋な計算が対象)
- **CI**: pushとプルリクエストのたびに、テストとデバッグAPKのビルドが走ります(`.github/workflows/ci.yml`)。Actionsの成果物から、デバッグAPKをダウンロードして試せます
- **依存の更新**: Dependabotが、GitHub ActionsとGradleの更新を、毎週プルリクエストにします(`.github/dependabot.yml`)
- **祝日の計算**: `JapaneseHolidays.kt`。内閣府の公式データ(2000〜2027年)と全日付が一致することを、単体テストで確認しています。毎年2月に翌年分が発表されたら、`app/src/test/resources/japanese_holidays_2000_2027.txt` を更新して、テストが通るか確かめてください

## ローカルビルド

Android Studioの Build メニュー、または `./gradlew assembleRelease` でAPKを作れます。
署名キーを設定していないときはデバッグ署名、バージョンは `1.0.0` になります。動作確認用で、配布には使いません。
デバッグ署名のアプリの上に、ReleaseのAPKは上書きインストールできません(署名が違うため)。
