[CmdletBinding(DefaultParameterSetName = 'Start')]
param(
    [Parameter(ParameterSetName = 'Check')][switch]$Check,
    [Parameter(ParameterSetName = 'Stop')][switch]$Stop,
    [Parameter(ParameterSetName = 'Docker')][switch]$DockerOnly
)
$ErrorActionPreference = 'Stop'
Set-Location -LiteralPath $PSScriptRoot
$env:PYTHONIOENCODING = 'utf-8'

if ($Check) {
    & py -3 -B -u scripts/stack.py check
    exit $LASTEXITCODE
}
if ($DockerOnly) {
    & py -3 -B scripts/dev.py compose up -d
    exit $LASTEXITCODE
}

[void][System.IO.Directory]::CreateDirectory((Join-Path $PSScriptRoot 'logs'))
$lock = [System.IO.File]::Open((Join-Path $PSScriptRoot 'logs/dev.lock'),
    'OpenOrCreate', 'ReadWrite', 'None')
try {
    if ($Stop) {
        $backend = [regex]::Escape((Join-Path $PSScriptRoot 'backend\'))
        $vite = [regex]::Escape((Join-Path $PSScriptRoot 'frontend\node_modules\vite\bin\vite.js'))
        $apps = Get-CimInstance Win32_Process -Filter "Name='java.exe' OR Name='node.exe'" |
            Where-Object {
                ($_.Name -eq 'java.exe' -and $_.CommandLine -match "-jar `"?$backend" -and
                    $_.CommandLine.Contains('--xhs.dev.readiness=true')) -or
                ($_.Name -eq 'node.exe' -and $_.CommandLine -match "$vite`"? --host 127\.0\.0\.1 --port 5173 --strictPort$")
            }
        foreach ($app in $apps) {
            Write-Host "Stopping $($app.Name) PID $($app.ProcessId)"
            Stop-Process -Id $app.ProcessId -ErrorAction Stop
        }
        exit 0
    }
    & py -3 -B -u scripts/stack.py start
    exit $LASTEXITCODE
}
finally {
    $lock.Dispose()
}
