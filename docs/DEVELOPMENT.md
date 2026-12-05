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

## 実機での確認

画面や RemoteViews は、単体テストでは確かめられません。描画や設定画面を変えたとき、リリースの前には、実機で次を確かめます。

**配置と設定**

- [ ] ウィジェットを置くと設定画面が開き、保存すると配置される
- [ ] 設定を変えて保存すると、見た目に反映される(テーマ、デジタル時計、秒針、都市コード、週の始まり、左右の入れ替え、背景の濃さ、祝日、アラームのベル)
- [ ] 設定画面を開き直すと、保存した値が出る。画面を回転しても、選びかけの値が残る
- [ ] ウィジェットを2つ置くと、別々の設定を持てる。削除すると、そのウィジェットの設定も消える
- [ ] ウィジェットの大きさを変えても、表示が崩れない

**時計と日付**

- [ ] 都市を選ぶと、針・デジタル時計・都市コード・日付が、その都市のものになる。「端末に従う」へ戻せる
- [ ] 0時を過ぎると、カレンダーの日付が変わる。端末の日付・時刻・タイムゾーンを変えたときも追従する
- [ ] 端末を再起動しても、表示と0時の更新が続く
- [ ] 次のアラームを設定するとベルが出て、消すと消える

**タップと見た目**

- [ ] 時計の部分で時計アプリ、カレンダーの部分でカレンダーアプリが開く。「何もしない」や、指定したアプリも動く
- [ ] ダーク・ライト・端末に従う、のどれでも、ウィジェットと設定画面の色が合う

## CI

pushとプルリクエストのたびに、`.github/workflows/ci.yml` が次の順で走ります。

1. リリース用スクリプトのテスト(`scripts/test-calc-version.sh`)
2. 単体テスト
3. デバッグAPKのビルド
4. Lint(結果は参考です。失敗しても全体は止めません。品質の関門にしたくなったら、`continue-on-error: true` を外します)

CIは、リリースのビルド(`assembleRelease`)を走らせません。リリースのビルドは、リリースのワークフローで初めて動きます。手元では `./gradlew assembleRelease` で確かめられます。

Actionsの成果物の `debug-apk` から、デバッグAPKをダウンロードして試せます。`reports` にはテストとLintのレポートが入ります。READMEのバッジで、masterのCIの成否が分かります。

## 依存の更新

Dependabotが、GitHub ActionsとGradleの更新を、毎週プルリクエストにします(`.github/dependabot.yml`)。CIが通ってからマージします。

## 祝日の計算と、毎年の更新

- 計算は `JapaneseHolidays.kt` です。対象は2000〜2099年で、範囲の外は「祝日ではない」として扱います。
- 内閣府の公式データと全日付が一致することを、`JapaneseHolidaysTest` で確認しています。データは `app/src/test/resources/japanese_holidays.txt` で、2000年から公開されている最新の年まで入っています。
- 春分の日・秋分の日は、1980〜2099年で使える近似式です。実際の日付は国立天文台が毎年2月に翌年分を発表します。

毎年2月ごろ、内閣府のCSVに翌年分が載ったら、次の手順で確かめます。コードの変更は要りません。

1. `japanese_holidays.txt` の最後の空行に、翌年の1行(`2028 1/1 1/10 ...` の形)を足す(ファイルの最後は改行で終わっています)
2. `./gradlew :app:testDebugUnitTest` を実行する
3. 落ちたら、春分・秋分の近似式が公式の日付とずれたか、祝日法が変わったということです。`JapaneseHolidays.kt` を直します

年は、2000年から途中の抜けなく並んでいる必要があります(抜けるとテストが落ちます)。

## 画像・アイコンの更新

見た目を変えたときは、次の3つの画像を撮り直して差し替えます。

- `app/src/main/res/drawable-nodpi/widget_preview.png`: ウィジェットを選ぶ画面のプレビュー。スクリーンショットからウィジェットの部分を切り出し、角を丸くして外側を透明にした画像です
- `docs/images/widget_homescreen.png`: READMEの画像(ホーム画面にウィジェットを置いた様子)
- `docs/images/widget_menu.png`: READMEの画像(ウィジェットを選ぶ画面。アプリのアイコンとプレビューが写っています)

アプリのアイコンは、`app/src/main/res/drawable/` の次の2つのベクターです。背景色は `values/colors.xml` の `ic_launcher_background` です。

- `ic_launcher_foreground.xml`: 通常のアイコン(文字盤とカレンダー)
- `ic_launcher_monochrome.xml`: テーマアイコン用の単色版

アダプティブアイコンは、端末によって外側が切り取られるので、図柄は中央の直径66dpの中に収めます。

## ローカルビルド

Android Studioの Build メニュー、または `./gradlew assembleRelease` でAPKを作れます。
署名キーを設定していないときはデバッグ署名、バージョンは `1.0.0` になります。動作確認用で、配布には使いません。
デバッグ署名のアプリの上に、ReleaseのAPKは上書きインストールできません(署名が違うため)。

## ビルドの構成

- AGP 9 の新しいDSLと、組み込みのKotlinを使っています。`org.jetbrains.kotlin.android` プラグインは使いません。AGP 9 へ上げたときに残る古い設定(`android.newDsl=false` など)は、`gradle.properties` に残していません。
- Kotlinのバージョンは、AGPが決めます(AGP 9.5まで2.2.10、9.6からは既定が2.4.20)。
- `gradle/gradle-daemon-jvm.properties` で、Gradleを動かすJDKに21(JetBrains)を指定しています。CIは Temurin 17 をセットアップし、実行ログにJDKを取得する様子はありません。アプリのコードのJavaは17を指定しています。
- すべてのテキストファイルは、最後を改行1つで終えます(`.editorconfig`)。

## 今後の課題

- Gradleを実行するたびに「Deprecated Gradle features were used in this build, making it incompatible with Gradle 10」と出ます。中身は「`Configuration.setVisible(boolean)` が非推奨で、Gradle 11 で削除予定」の1件だけです。呼んでいるのは、AGPに組み込まれたKotlin Gradleプラグイン(AGP 9.5の既定は2.2.10)で、このプロジェクトのスクリプトではありません(`--warning-mode all` と `"-Dorg.gradle.deprecation.trace=true"` で確認しました。PowerShellでは、`-D` で始まる指定を引用符で囲みます)。動作には影響しません。AGPを上げてKotlinが新しくなったときに、消えるかを確かめます。
- CIの `sdkmanager` が「非推奨(Android CLI を使う)」と警告します。いまは動いています。
