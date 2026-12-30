#!/usr/bin/env bash
# Lädt diese Version 1.14.0 in das vorhandene Repo "nicominecith-phone" hoch.
set -e
SRC="$(cd "$(dirname "$0")" && pwd)"
TMP="$(mktemp -d)"
gh auth status >/dev/null 2>&1 || gh auth login --web --git-protocol https --scopes workflow
gh auth setup-git
gh repo clone Nicominecith/nicominecith-phone "$TMP"
rm -rf "$TMP/src"  # gelöschte Dateien auch im Repo löschen
tar -C "$SRC" --exclude=.git -cf - . | tar -C "$TMP" -xf -
cd "$TMP"
git config user.name >/dev/null || git config user.name "$(gh api user -q .login)"
git config user.email >/dev/null || git config user.email "$(gh api user -q .login)@users.noreply.github.com"
git add -A
git commit -m "Nicominecith Phone 1.14.0"
git push
echo "Hochgeladen. In etwa ein paar Minuten steht das Release unter:"
echo "$(gh repo view --json url -q .url)/releases"
