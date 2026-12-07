$ErrorActionPreference = 'Stop'
Push-Location (Split-Path $PSScriptRoot -Parent)
try {
  & (Join-Path $PSScriptRoot 'build.ps1')
  $compiler = if ($env:JAVA_HOME) { Join-Path $env:JAVA_HOME 'bin\javac.exe' } else { 'javac' }
  $runtime = if ($env:JAVA_HOME) { Join-Path $env:JAVA_HOME 'bin\java.exe' } else { 'java' }
  $sources = @(Get-ChildItem -Recurse backend/src/test/java -Filter '*.java' | ForEach-Object FullName)
  & $compiler --release 21 -encoding UTF-8 -cp build/classes -d build/classes @sources
  if ($LASTEXITCODE -ne 0) { throw 'Test compilation failed' }
  foreach ($entry in @('edu.campus.DomainTest','edu.campus.HttpTest','edu.campus.AuthTest')) {
    & $runtime -cp 'build/classes;lib/*' $entry
    if ($LASTEXITCODE -ne 0) { throw "Failed: $entry" }
  }
} finally { Pop-Location }

