# AGENTS.md

AIコーディングエージェント向けの、このリポジトリでの作業ルールです。人が読んでも構いません。

## このプロジェクト

- アナログ時計とカレンダーを1枚にしたAndroidホーム画面ウィジェット(Kotlin、minSdk 31、compileSdk 35、Javaは17)。モジュールは `app` だけです。
- 設定はウィジェットごとに保存します(SharedPreferences)。
- 日本の祝日は、ネットも権限も使わず、アプリの中で計算します。READMEで「広告・課金・権限なし」としているので、`uses-permission` を足しません。
- コードの構成は [docs/DEVELOPMENT.md](docs/DEVELOPMENT.md) の表を見てください。

## コマンド

```
./gradlew :app:testDebugUnitTest   # 単体テスト。変更したら必ず通す
./gradlew assembleDebug            # ビルド
./gradlew lintDebug                # Lint(結果は参考。CIでは、失敗しても止めない設定)
bash scripts/test-calc-version.sh  # リリース用スクリプトのテスト
```

CI(`.github/workflows/ci.yml`)も、同じ内容を走らせます。実機がない環境では、ホーム画面での表示は確かめられません。確かめていないことは、確かめたと書かないでください。実機での確認項目は、[docs/DEVELOPMENT.md](docs/DEVELOPMENT.md) の「実機での確認」にあります。

## 進め方

- 今の構成を尊重します。大きなリファクタリングや、パッケージの再編成は、頼まれたときだけ行います。
- 1つのファイルに1つの役割を置きます。新しい種類のクラスは、新しいファイルにします。
- 頼まれていない機能の追加、依存の追加、設定の変更はしません。
- 変更は小さくします。ロジックを変えたら、テストを足すか直します。既存のテストを弱めたり、消したりしません。

## 設定項目を足すとき

1つでも漏れると、保存・削除・画面のどれかが壊れます。次を順に見てください。

1. `WidgetConfig.kt`: 項目を足す
2. `WidgetPrefs.kt`: キーの定数、`ALL_KEYS`(ウィジェットを削除したときの消し忘れを防ぐ一覧)、`load`、`save`
3. `SettingsActivity.kt`: `bindViews`、`setUpDisplay` など、`save()`
4. `res/layout/activity_settings.xml` と `res/values/strings.xml`
5. `ClockCalendarWidget.kt`: 反映する処理(`applyXxx`)
6. テストと、READMEの設定の説明

## 注意すること

- **描画**: 文字盤とカレンダーは、Canvasで描いた画像を RemoteViews で渡しています(`ClockFace.kt`、`CalendarRenderer.kt`)。RemoteViews で使えるViewと呼べるメソッドは限られるので、Viewを足すときは先に確かめてください。
- **祝日**: 計算は `JapaneseHolidays.kt` です。毎年2月に、内閣府のCSVから翌年の1行をテストデータに足します(手順は [docs/DEVELOPMENT.md](docs/DEVELOPMENT.md))。法律が変わったときは、計算を直します。
- **改行**: リポジトリの中身はLFです。`scripts/*.sh` と `gradlew` をCRLFにしないでください(LinuxのCIで動かなくなります)。
- **コミットしないもの**: APK、署名キー(`*.jks`、`*.keystore`)、`local.properties`、`.kotlin/`、`build/`。
- **リリース**: GitHub Actionsの手動実行で行います([docs/RELEASING.md](docs/RELEASING.md))。タグやバージョンは手で作りません。`versionName` は最新のタグから自動で決まります。
- **ビルド設定**: AGP 9 の新しいDSLと、組み込みのKotlinを使っています。`org.jetbrains.kotlin.android` プラグインや、古い設定(`android.newDsl=false`、`android.builtInKotlin=false` など)を足し直さないでください。Kotlinのバージョンは、AGPが決めます。`build.gradle.kts` や `gradle.properties` を変えたら、上のGradleコマンドを3つとも通してください。CIは `assembleRelease` を走らせないので、リリースのビルドは `./gradlew assembleRelease` でも確かめます。ビルドのたびに出る「Gradle 10 と互換でない」という警告は、組み込みのKotlinが原因で、動作に影響しません。消そうとして設定を変えないでください。
- **ファイルの末尾**: すべてのテキストファイルは、最後を改行1つで終えます(`.editorconfig` で指定しています)。
- **見た目を変えたとき**: `app/src/main/res/drawable-nodpi/widget_preview.png` と、READMEの画像(`docs/images/widget_homescreen.png`、`docs/images/widget_menu.png`)も撮り直して差し替えます。
- **言葉**: コードのコメントとドキュメントは日本語、識別子は英語です。READMEは使う人向け、開発者向けの内容は `docs/` に書きます。
