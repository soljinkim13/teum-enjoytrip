# Run from TEUM root: .\scripts\setup-keys.ps1
$ErrorActionPreference = 'Stop'
$root = (Resolve-Path (Join-Path $PSScriptRoot '..')).Path
$envPath = Join-Path $root '.env.local'
if (Test-Path $envPath) {
  Write-Host '.env.local already exists. Edit it directly in VS Code (do not share it).' -ForegroundColor Yellow
  exit 0
}
@'
KAKAO_JS_KEY=
KAKAO_REST_API_KEY=
TOUR_API_KEY=
TEUM_STORAGE=memory
'@ | Set-Content -Path $envPath -Encoding utf8
Write-Host 'Created .env.local. Fill all three keys and then restart the server.' -ForegroundColor Green
