#!/usr/bin/env bash
# scripts/calc-version.sh のテスト。使い捨てのgitリポジトリにタグを作って、バージョンの計算を確かめる。
set -euo pipefail

SCRIPT="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/calc-version.sh"
WORK="$(mktemp -d)"
trap 'rm -rf "$WORK"' EXIT
cd "$WORK"
git init -q .
git -c user.email=t@example.com -c user.name=test commit -q --allow-empty -m init
for tag in v1.0.0 v1.0.1 v1.0.2 v1.0.3 v1.1.0-beta; do git tag "$tag"; done

failures=0

# run <bump> <run_number> <attempt>  →  結果を OUT / SUMMARY / STATUS に入れる
run() {
  OUT="$WORK/out.txt"; SUMMARY="$WORK/summary.md"
  : > "$OUT"; : > "$SUMMARY"
  set +e
  VERSION_BUMP="$1" RUN_NUMBER="$2" RUN_ATTEMPT="$3" GITHUB_OUTPUT="$OUT" GITHUB_STEP_SUMMARY="$SUMMARY" \
    bash "$SCRIPT" > "$WORK/log.txt" 2>&1
  STATUS=$?
  set -e
}

expect() { # <説明> <期待する値> <実際の値>
  if [[ "$2" == "$3" ]]; then echo "ok   - $1"; else echo "FAIL - $1 (期待: $2 / 実際: $3)"; failures=$((failures + 1)); fi
}

run patch 9 1; expect "patch: 終了コード" 0 "$STATUS"
expect "patch: バージョン" "1.0.4" "$(grep '^version_name=' "$OUT" | cut -d= -f2)"
expect "patch: versionCode(実行番号+1)" "10" "$(grep '^version_code=' "$OUT" | cut -d= -f2)"

run minor 9 1; expect "minor: バージョン" "1.1.0" "$(grep '^version_name=' "$OUT" | cut -d= -f2)"
run major 9 1; expect "major: バージョン" "2.0.0" "$(grep '^version_name=' "$OUT" | cut -d= -f2)"

run patch 9 1
expect "サマリーに現在のバージョンが出る" "yes" "$(grep -q '現在のバージョン: \*\*1.0.3\*\*' "$SUMMARY" && echo yes || echo no)"
expect "サマリーにリリースされるバージョンが出る" "yes" "$(grep -q 'v1.0.4' "$SUMMARY" && echo yes || echo no)"

run patch 9 2; expect "再実行(2回目)は失敗する" "1" "$STATUS"
run bogus 9 1; expect "不正な種類は失敗する" "1" "$STATUS"

# タグがないリポジトリでは 1.0.0 が起点になる
rm -rf "$WORK/empty" && mkdir "$WORK/empty" && cd "$WORK/empty" && git init -q .
git -c user.email=t@example.com -c user.name=test commit -q --allow-empty -m init
run patch 1 1; expect "タグなし: patch → 1.0.1" "1.0.1" "$(grep '^version_name=' "$OUT" | cut -d= -f2)"

if [[ "$failures" -ne 0 ]]; then echo "$failures 件のテストが失敗しました"; exit 1; fi
echo "すべて成功"
