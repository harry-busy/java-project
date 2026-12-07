# Load literal local values without evaluating configuration as PowerShell code.
$configurationFile = Join-Path (Split-Path $PSScriptRoot -Parent) '.env'
if (Test-Path -LiteralPath $configurationFile) {
    foreach ($configurationLine in Get-Content -LiteralPath $configurationFile) {
        if ($configurationLine -match '^\s*(#|$)') { continue }
        if ($configurationLine -notmatch '^\s*([A-Za-z_][A-Za-z0-9_]*)\s*=(.*)$') {
            throw 'Invalid .env entry. Use NAME=value, one per line.'
        }
        $configurationKey = $Matches[1]
        $configurationValue = $Matches[2].Trim()
        if ($configurationValue.Length -ge 2 -and (($configurationValue.StartsWith('"') -and $configurationValue.EndsWith('"')) -or ($configurationValue.StartsWith("'") -and $configurationValue.EndsWith("'")))) {
            $configurationValue = $configurationValue.Substring(1, $configurationValue.Length - 2)
        }
        if ([string]::IsNullOrEmpty([Environment]::GetEnvironmentVariable($configurationKey, 'Process'))) {
            [Environment]::SetEnvironmentVariable($configurationKey, $configurationValue, 'Process')
        }
    }
}
