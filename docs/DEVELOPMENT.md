# 開発メモ

## コードの構成

`app/src/main/java/io/github/rendya2501/clockcalendarwidget/` の中身です。1つのファイルに1つの役割を置いています。

| ファイル | 役割 | 対応するテスト |
|---|---|---|
| `ClockCalendarWidget.kt` | ウィジェット本体。描き直し、0時の更新の予約、タップしたときの動き | |
| `ClockFace.kt` | 文字盤(数字・目盛り・都市コード)をCanvasで描く | |
| `CalendarRenderer.kt` | カレンダーをCanvasで描く | |
| `JapaneseHolidays.kt` | 祝日の計算(国民の祝日・振替休日・国民の休日) | `JapaneseHolidaysTest` |
| `WidgetConfig.kt` | ウィジェット1つぶんの設定の値(`ThemeMode`、`TapTarget` もここ) | `WidgetConfigTest` |
| `WidgetPrefs.kt` | 設定をウィジェットごとにSharedPreferencesへ保存・読み込み・削除 | |
| `Palette.kt` | ダーク/ライトの色 | |
| `WeekLayout.kt` | 週の並び(日曜始まり/月曜始まり) | `WeekLayoutTest` |
| `MidnightClock.kt` | 次に日付が変わる時刻の計算 | `MidnightClockTest` |
| `ZoneLabels.kt` | 都市名と3文字の都市コード(TYOなど) | `ZoneLabelsTest` |
| `ZoneCatalog.kt` | 設定画面の都市一覧に出すタイムゾーンID | `ZoneCatalogTest` |
| `SettingsActivity.kt` | 設定画面 | |
| `PickerDialog.kt` | 都市・アプリで共通の選択画面(検索欄つき) | |

テストは `app/src/test/java/` にあります。画面や描画の部分は端末がないと確かめにくいので、計算だけのクラスを分けて、テストできるようにしています。

## テスト

```
./gradlew :app:testDebugUnitTest
```

結果のレポートは `app/build/reports/tests/testDebugUnitTest/index.html` にできます。

## CI

pushとプルリクエストのたびに、`.github/workflows/ci.yml` が次の順で走ります。

1. リリース用スクリプトのテスト(`scripts/test-calc-version.sh`)
2. 単体テスト
3. デバッグAPKのビルド
4. Lint(結果は参考です。失敗しても全体は止めません。品質の関門にしたくなったら、`continue-on-error: true` を外します)

Actionsの成果物の `debug-apk` から、デバッグAPKをダウンロードして試せます。`reports` にはテストとLintのレポートが入ります。READMEのバッジで、masterのCIの成否が分かります。

## 依存の更新

Dependabotが、GitHub ActionsとGradleの更新を、毎週プルリクエストにします(`.github/dependabot.yml`)。CIが通ってからマージします。

## 祝日の計算と、毎年の更新

- 計算は `JapaneseHolidays.kt` です。対象は2000〜2099年で、範囲の外は「祝日ではない」として扱います。
- 内閣府の公式データと全日付が一致することを、`JapaneseHolidaysTest` で確認しています。データは `app/src/test/resources/japanese_holidays.txt` で、2000年から公開されている最新の年まで入っています。
- 春分の日・秋分の日は、1980〜2099年で使える近似式です。実際の日付は国立天文台が毎年2月に翌年分を発表します。

毎年2月ごろ、内閣府のCSVに翌年分が載ったら、次の手順で確かめます。コードの変更は要りません。

1. `japanese_holidays.txt` の最後の行の後ろで改行して、翌年の1行(`2028 1/1 1/10 ...` の形)を足す
2. `./gradlew :app:testDebugUnitTest` を実行する
3. 落ちたら、春分・秋分の近似式が公式の日付とずれたか、祝日法が変わったということです。`JapaneseHolidays.kt` を直します

年は、2000年から途中の抜けなく並んでいる必要があります(抜けるとテストが落ちます)。

## 画像・アイコンの更新

見た目を変えたときは、次の2つを差し替えます。どちらも、実機のスクリーンショットからウィジェットの部分を切り出し、角を丸くして外側を透明にした画像です。

- `app/src/main/res/drawable-nodpi/widget_preview.png`: ウィジェットを選ぶ画面のプレビュー
- `docs/images/widget.png`: READMEの画像

アプリのアイコンは、`app/src/main/res/drawable/` の次の2つのベクターです。背景色は `values/colors.xml` の `ic_launcher_background` です。

- `ic_launcher_foreground.xml`: 通常のアイコン(文字盤とカレンダー)
- `ic_launcher_monochrome.xml`: テーマアイコン用の単色版

アダプティブアイコンは、端末によって外側が切り取られるので、図柄は中央の直径66dpの中に収めます。

## ローカルビルド

Android Studioの Build メニュー、または `./gradlew assembleRelease` でAPKを作れます。
署名キーを設定していないときはデバッグ署名、バージョンは `1.0.0` になります。動作確認用で、配布には使いません。
デバッグ署名のアプリの上に、ReleaseのAPKは上書きインストールできません(署名が違うため)。

## 今後の課題

- `gradle.properties` に、AGP 9 への移行用の古い設定(`android.newDsl=false`、`android.builtInKotlin=false` など)が残っています。ビルドのたびに「AGP 10 で廃止予定」と警告が出ます。AGP 10 に上げるときに整理します。
