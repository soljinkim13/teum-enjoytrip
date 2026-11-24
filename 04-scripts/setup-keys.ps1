# Run from TEUM root: .\04-scripts\setup-keys.ps1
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
TEUM_STORAGE=mybatis
TEUM_DB_URL=jdbc:mysql://127.0.0.1:3306/ssafy_trip?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Seoul
TEUM_DB_USER=
TEUM_DB_PASSWORD=
'@ | Set-Content -Path $envPath -Encoding utf8
Write-Host 'Created .env.local. Set database credentials and optional API keys before starting Tomcat.' -ForegroundColor Green
