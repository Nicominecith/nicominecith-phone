$ErrorActionPreference = "Stop"
Set-Location $PSScriptRoot
function Check { if ($LASTEXITCODE -ne 0) { throw "Ein Befehl ist fehlgeschlagen, siehe Meldung oben." } }
foreach ($tool in "git", "gh") {
  if (-not (Get-Command $tool -ErrorAction SilentlyContinue)) { throw "$tool fehlt. Installiere: winget install Git.Git GitHub.cli" }
}
$ErrorActionPreference = "Continue"
gh auth status *> $null
if ($LASTEXITCODE -ne 0) { gh auth login --web --git-protocol https --scopes workflow; Check }
gh auth setup-git; Check
if (-not (Test-Path .git)) { git init -b main; Check }
git add -A; Check
$user = gh api user -q .login; Check
if (-not (git config user.name)) { git config user.name $user }
if (-not (git config user.email)) { git config user.email "$user@users.noreply.github.com" }
git commit -m "Nicominecith Phone"
gh repo create nicominecith-phone --private --source . --push; Check
gh repo view --web
