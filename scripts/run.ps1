param([switch]$Console)
$ErrorActionPreference = 'Stop'
$repoPath = Split-Path $PSScriptRoot -Parent
. (Join-Path $PSScriptRoot 'environment.ps1')
Push-Location $repoPath
try {
  & (Join-Path $PSScriptRoot 'build.ps1')
  $runtime = if ($env:JAVA_HOME) { Join-Path $env:JAVA_HOME 'bin\java.exe' } else { 'java' }
  $entry = if ($Console) { 'edu.campus.ConsoleApp' } else { 'edu.campus.ApiServer' }
  & $runtime -cp 'build/classes;lib/*' $entry
  if ($LASTEXITCODE -ne 0) { throw 'Java application failed' }
} finally { Pop-Location }
