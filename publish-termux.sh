#!/data/data/com.termux/files/usr/bin/bash
set -euo pipefail
REPO="promprom613/fakeANC"

pkg install -y git gh

TMP_DIR="$(mktemp -d)"
if gh repo view "$REPO" >/dev/null 2>&1; then
  gh repo clone "$REPO" "$TMP_DIR/repo"
  cp -a . "$TMP_DIR/repo/"
  cd "$TMP_DIR/repo"
  git add -A
  if ! git diff --cached --quiet; then
    git commit -m "Fix Kotlin Android build configuration"
    git push
  else
    echo "No changes to push."
  fi
else
  git init -b main
  git add .
  git commit -m "Add FakeANC Android prototype"
  gh repo create "$REPO" --private --source=. --remote=origin --push
fi

echo
echo "Updated source uploaded. Open https://github.com/$REPO/actions"
echo "Download artifact FakeANC-debug-v0.2 when the workflow succeeds."
