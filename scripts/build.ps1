param([switch]$WithPostgres)
$ErrorActionPreference = 'Stop'
$repoPath = Split-Path $PSScriptRoot -Parent
Push-Location $repoPath
try {
  $compiler = if ($env:JAVA_HOME) { Join-Path $env:JAVA_HOME 'bin\javac.exe' } else { 'javac' }
  New-Item -ItemType Directory -Force build/classes, lib | Out-Null
  $sources = @(Get-ChildItem -Recurse backend/src/main/java -Filter '*.java' | ForEach-Object FullName)
  & $compiler --release 21 -encoding UTF-8 -d build/classes @sources
  if ($LASTEXITCODE -ne 0) { throw 'Java compilation failed' }
  if ($WithPostgres) {
    Invoke-WebRequest -Uri 'https://repo.maven.apache.org/maven2/org/postgresql/postgresql/42.7.15/postgresql-42.7.15.jar' -OutFile lib/postgresql-42.7.15.jar
  }
  Write-Host 'Compiled Java application.'
} finally { Pop-Location }

