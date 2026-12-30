#!/usr/bin/env bash
set -e
cd "$(dirname "$0")"
command -v git >/dev/null || { echo "Bitte Git installieren: https://git-scm.com"; exit 1; }
command -v gh >/dev/null || { echo "Bitte GitHub CLI installieren: https://cli.github.com"; exit 1; }
gh auth status >/dev/null 2>&1 || gh auth login --web --git-protocol https --scopes workflow
gh auth setup-git
[ -d .git ] || git init -b main
git add -A
git config user.name >/dev/null || git config user.name "$(gh api user -q .login)"
git config user.email >/dev/null || git config user.email "$(gh api user -q .login)@users.noreply.github.com"
git commit -m "Nicominecith Phone" || true
NAME="${1:-nicominecith-phone}"
gh repo create "$NAME" --private --source . --push
echo "Fertig. Actions werden geoeffnet..."
gh repo view --web || true
