param(
  [Parameter(Mandatory=$true)][string]$TomcatHome,
  [switch]$SkipBuild
)
$ErrorActionPreference = 'Stop'
$root = (Resolve-Path (Join-Path $PSScriptRoot '..')).Path
$envFile = Join-Path $root '.env.local'
if (-not (Test-Path $envFile)) { throw 'Missing .env.local. Run 04-scripts/setup-keys.ps1 first.' }
foreach ($line in Get-Content $envFile -Encoding utf8) {
  $line = $line.Trim().TrimStart([char]0xFEFF)
  if (-not $line -or $line.StartsWith('#') -or -not $line.Contains('=')) { continue }
  $i = $line.IndexOf('=')
  $name = $line.Substring(0,$i).Trim()
  $val = $line.Substring($i+1).Trim()
  if ($val.Length -ge 2 -and (($val.StartsWith('"') -and $val.EndsWith('"')) -or ($val.StartsWith("'") -and $val.EndsWith("'")))) { $val = $val.Substring(1,$val.Length-2) }
  [System.Environment]::SetEnvironmentVariable($name, $val, 'Process')
}
if (-not (Test-Path (Join-Path $TomcatHome 'bin/catalina.bat'))) { throw "Not a Tomcat home: $TomcatHome" }
if (-not $SkipBuild) {
  if (Get-Command mvn -ErrorAction SilentlyContinue) {
    & mvn -f (Join-Path $root '01-backend/pom.xml') clean package
  } else {
    throw 'Maven 3.9+ is required for the Spring/MyBatis WAR build. Install Maven and retry.'
  }
  if ($LASTEXITCODE -ne 0) { throw 'WAR build failed' }
}
$war = Join-Path $root '01-backend/target/ROOT.war'
if (-not (Test-Path $war)) { throw "Missing WAR: $war" }
$webapps = Join-Path $TomcatHome 'webapps'
if (-not (Test-Path $webapps)) { throw "Missing webapps: $webapps" }
# ROOT.war deploys at http://localhost:8080/; avoid accidental overwrite.
$target = Join-Path $webapps 'teum.war'
Copy-Item $war $target -Force
Write-Host 'Deployed teum.war. Open http://localhost:8080/teum/index.html' -ForegroundColor Green
Write-Host "Storage: MyBatis / MySQL. DB URL must be configured."
& (Join-Path $TomcatHome 'bin/catalina.bat') run
