$ErrorActionPreference = 'Stop'

Set-Location -LiteralPath $PSScriptRoot

function Invoke-Docker {
    param([Parameter(Mandatory = $true)][string[]]$Arguments)

    & docker @Arguments
    if ($LASTEXITCODE -ne 0) {
        throw "Docker 命令失败：docker $($Arguments -join ' ')"
    }
}

try {
    Invoke-Docker -Arguments @('info', '--format', '{{.ServerVersion}}')

    Write-Host '启动小红书开发依赖...'
    & py -3 (Join-Path $PSScriptRoot 'scripts/dev.py') compose up -d
    if ($LASTEXITCODE -ne 0) {
        throw '启动 Docker Compose 失败。'
    }

    Write-Host ''
    Write-Host '小红书本地开发依赖已启动：'
    Invoke-Docker -Arguments @('ps', '--filter', 'name=xiaohongshu-')
}
catch {
    Write-Error $_
    exit 1
}
