param([string]$ConnectorJar = "$env:USERPROFILE/.m2/repository/com/mysql/mysql-connector-j/8.4.0/mysql-connector-j-8.4.0.jar")
$ErrorActionPreference = 'Stop'
$root = Split-Path $PSScriptRoot -Parent
$configPath = Join-Path $root '.env.local'
if (Test-Path -LiteralPath $configPath) {
  foreach ($line in Get-Content -LiteralPath $configPath -Encoding UTF8) {
    if ($line.Trim() -match '^(TEUM_DB_[A-Z_]+)=(.*)$') {
      $key = $Matches[1]; $value = $Matches[2].Trim()
      if ($value.Length -ge 2 -and (($value.StartsWith('"') -and $value.EndsWith('"')) -or ($value.StartsWith("'") -and $value.EndsWith("'")))) { $value = $value.Substring(1, $value.Length - 2) }
      if (-not [Environment]::GetEnvironmentVariable($key)) { [Environment]::SetEnvironmentVariable($key, $value, 'Process') }
    }
  }
}
if (-not (Test-Path -LiteralPath $ConnectorJar)) { throw 'MySQL Connector/J jar is missing. Build the Maven project or provide -ConnectorJar.' }
if (-not $env:TEUM_DB_URL -or -not $env:TEUM_DB_USER) { throw 'Configure TEUM_DB_URL and TEUM_DB_USER in .env.local.' }
$out = Join-Path $root '01-backend/target/db-test-classes'
New-Item -ItemType Directory -Path $out -Force | Out-Null
$sources = Get-ChildItem (Join-Path $root '01-backend/src/main/java') -Recurse -Filter '*.java' | Where-Object FullName -NotMatch '\\(controller|config|spring|mapper|repository\\mybatis)\\' | ForEach-Object FullName
& javac -encoding UTF-8 -d $out $sources (Join-Path $root '01-backend/src/test/java/com/teum/DatabaseIntegrationTest.java')
if ($LASTEXITCODE -ne 0) { throw 'Java compilation failed.' }
& java -cp "$out;$ConnectorJar" com.teum.DatabaseIntegrationTest
if ($LASTEXITCODE -ne 0) { throw 'MySQL integration tests failed.' }
