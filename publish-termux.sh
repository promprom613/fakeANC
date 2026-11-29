#!/data/data/com.termux/files/usr/bin/bash
set -euo pipefail
REPO="promprom613/fakeANC"

pkg install -y git gh
gh auth login --hostname github.com --git-protocol https --web

if gh repo view "$REPO" >/dev/null 2>&1; then
  TMP_DIR="$(mktemp -d)"
  gh repo clone "$REPO" "$TMP_DIR/repo"
  tar --exclude='./.git' -cf - . | tar -xf - -C "$TMP_DIR/repo"
  cd "$TMP_DIR/repo"
  git add -A
  if ! git diff --cached --quiet; then
    git commit -m "Add FakeANC Android prototype"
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
echo "Source uploaded. Open https://github.com/$REPO/actions"
echo "When the workflow finishes, open its run and download the FakeANC-debug artifact."
