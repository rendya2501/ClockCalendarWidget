#!/usr/bin/env bash
# リリースするバージョンを計算する(.github/workflows/release.yml の preview ジョブから呼ばれる)。
#
# 入力(環境変数)
#   VERSION_BUMP  patch / minor / major
#   RUN_NUMBER    Actionsの実行番号(versionCode = RUN_NUMBER + 1)
#   RUN_ATTEMPT   実行の試行回数(2回目以降の再実行は禁止)
# 出力
#   $GITHUB_OUTPUT        version_name, version_code
#   $GITHUB_STEP_SUMMARY  承認画面に出す、現在のバージョンと更新後の候補の表
#
# 実行場所のgitリポジトリのタグ(vX.Y.Z)から、最新のバージョンを求める。
# テストは scripts/test-calc-version.sh(CIで毎回実行される)。
set -euo pipefail

# 再実行では同じversionCodeになるため、再実行を禁止
if [[ "$RUN_ATTEMPT" -ne 1 ]]; then
  echo "::error::このワークフローは再実行できません。新しい実行を開始してください。"
  exit 1
fi

# 最新のバージョンタグを取得
LATEST_TAG=$(git tag --list 'v*' --sort=-v:refname \
  | grep -E '^v[0-9]+\.[0-9]+\.[0-9]+$' \
  | sed -n '1p' || true)

# タグがない場合の初期バージョン
if [[ -z "$LATEST_TAG" ]]; then
  BASE_VERSION="1.0.0"
else
  BASE_VERSION="${LATEST_TAG#v}"
fi

IFS='.' read -r MAJOR MINOR PATCH <<< "$BASE_VERSION"

# バージョンアップ候補を計算
PATCH_VERSION="${MAJOR}.${MINOR}.$((PATCH + 1))"
MINOR_VERSION="${MAJOR}.$((MINOR + 1)).0"
MAJOR_VERSION="$((MAJOR + 1)).0.0"

# 選択された種類に応じてバージョンを決定
case "$VERSION_BUMP" in
  patch)
    VERSION_NAME="$PATCH_VERSION"
    ;;
  minor)
    VERSION_NAME="$MINOR_VERSION"
    ;;
  major)
    VERSION_NAME="$MAJOR_VERSION"
    ;;
  *)
    echo "::error::不正なversion_bumpです"
    exit 1
    ;;
esac

# versionCodeはActionsの実行番号から自動採番
VERSION_CODE=$((RUN_NUMBER + 1))

# 既存タグとの重複を確認
if git rev-parse -q --verify "refs/tags/v$VERSION_NAME" >/dev/null; then
  echo "::error::タグ v$VERSION_NAME は既に存在します"
  exit 1
fi

# release ジョブに値を渡す
echo "version_name=$VERSION_NAME" >> "$GITHUB_OUTPUT"
echo "version_code=$VERSION_CODE" >> "$GITHUB_OUTPUT"

# 承認画面(実行のサマリー)に表示
{
  echo "## 現在のバージョン: **$BASE_VERSION**"
  echo ""
  echo "| 選択 | 更新後のバージョン |"
  echo "|---|---|"
  echo "| patch | \`$BASE_VERSION → $PATCH_VERSION\` |"
  echo "| minor | \`$BASE_VERSION → $MINOR_VERSION\` |"
  echo "| major | \`$BASE_VERSION → $MAJOR_VERSION\` |"
  echo ""
  echo "今回の選択: **$VERSION_BUMP**"
  echo ""
  echo "リリースされるバージョン: **v$VERSION_NAME** (versionCode: $VERSION_CODE)"
  echo ""
  echo "問題なければ **Review deployments** から承認してください。違っていれば Reject してやり直します。"
} >> "$GITHUB_STEP_SUMMARY"

echo "Base version: $BASE_VERSION"
echo "Release version: $VERSION_NAME"
echo "Version code: $VERSION_CODE"
