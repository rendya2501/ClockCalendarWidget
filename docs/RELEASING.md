# リリース手順

リリースはGitHub Actionsの手動実行で行います。タグの作成、APKのビルド、Releaseへの添付まで自動です。

ワークフローは、バージョンを計算する `preview` と、承認のあとに署名付きAPKをビルドして公開する `release` の、2つのジョブです。

1. GitHubの Actions → **Build and Release APK** → **Run workflow**
2. バージョンアップの種類を選んで実行
    - `patch`: 不具合修正・見た目の微調整 (1.0.2 → 1.0.3)
    - `minor`: 機能追加 (1.0.2 → 1.1.0)
    - `major`: 大きな作り直し (1.0.2 → 2.0.0)
3. 実行画面の Summary で、現在のバージョンと更新後のバージョンを確認
4. 問題なければ **Review deployments** → `release` にチェック → **Approve and deploy**
   (違っていれば **Reject** してやり直す)

## バージョンの決まり方

- `versionName`: 最新の `vX.Y.Z` タグから自動で計算(タグがなければ 1.0.0 が起点)
- `versionCode`: Actionsの実行番号 + 1(自動)
- 一度出したタグやAPKは作り直さない。直したいときは新しいバージョンを切る
- 失敗したときは、**Re-run** ではなく、新しい実行を開始する(承認済みのバージョンを使い回さないため、再実行はエラーになります)

## リリース後に確認すること

- [ ] Actionsの実行が緑で、Summaryのバージョンが、承認する前に確認した値と同じ
- [ ] GitHubの Releases に、`vX.Y.Z` のタグと、`clock-calendar-widget-vX.Y.Z.apk` が付いている。リリースノートが自動で作られている
- [ ] APKを端末に入れて、前のバージョンに上書きインストールできる(署名が同じなら、できます)
- [ ] 起動して、既存のウィジェットがそのまま動く(設定が残っている)。ほかの確認は [開発メモ](DEVELOPMENT.md) の「実機での確認」

## 初回設定(最初の1回だけ)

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
