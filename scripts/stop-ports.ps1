[CmdletBinding()]
param(
    [Parameter(ValueFromRemainingArguments = $true)]
    [string[]]$Ports
)

$ErrorActionPreference = 'SilentlyContinue'

$Root        = Split-Path -Parent $PSScriptRoot
$NginxDir    = Join-Path $Root 'Nginx'
$NginxExe    = Join-Path $NginxDir 'nginx.exe'
$ComposeFile = Join-Path $Root 'Code\Back\docker-compose.yml'

function Ok($m)   { Write-Host "    [OK]  $m" -ForegroundColor DarkGreen }
function Info($m) { Write-Host "    [..]  $m" -ForegroundColor DarkGray }
function Warn($m) { Write-Host "    [!]   $m" -ForegroundColor DarkYellow }

function Get-Listeners([int]$Port) {
    return @(Get-NetTCPConnection -LocalPort $Port -State Listen -ErrorAction SilentlyContinue)
}

# 结束占用指定端口的进程；Nginx 先优雅退出避免残留 worker
function Stop-PortProcesses([int]$Port) {
    $listeners = Get-Listeners $Port
    if ($listeners.Count -eq 0) {
        Ok "端口 $Port 本就空闲"
        return 0
    }
    $pidList = $listeners | Select-Object -ExpandProperty OwningProcess -Unique

    $hasNginx = $false
    foreach ($procId in $pidList) {
        $p = Get-Process -Id $procId -ErrorAction SilentlyContinue
        if ($p -and $p.ProcessName -eq 'nginx' -and (Test-Path $NginxExe)) { $hasNginx = $true }
    }
    if ($hasNginx) {
        Push-Location $NginxDir
        & $NginxExe -p '.' -s stop 2>&1 | Out-Null
        Pop-Location
        Start-Sleep -Milliseconds 900
    }

    $stopped = 0
    foreach ($procId in $pidList) {
        $p = Get-Process -Id $procId -ErrorAction SilentlyContinue
        if (-not $p) { continue }
        try {
            Stop-Process -Id $procId -Force -ErrorAction Stop
            $stopped++
        }
        catch { }
    }

    Start-Sleep -Milliseconds 300
    if ((Get-Listeners $Port).Count -eq 0) {
        Ok "端口 $Port 已释放（结束 $stopped 个进程）"
    }
    else {
        Warn "端口 $Port 仍被占用，可能需要管理员权限"
    }
    return $stopped
}

Write-Host ''
Write-Host '  ──────────────────────────────────────────────' -ForegroundColor DarkGray
Write-Host '   STO · 服务关闭' -ForegroundColor Gray
Write-Host '  ──────────────────────────────────────────────' -ForegroundColor DarkGray
Write-Host ''

# ===== 指定端口模式：只关端口进程（调试用），不动 Docker =====
if ($Ports -and $Ports.Count -gt 0) {
    foreach ($raw in $Ports) {
        $port = 0
        if (-not [int]::TryParse($raw, [ref]$port)) {
            Warn "$raw 不是合法端口，跳过"
            continue
        }
        Info "关闭端口 $port"
        $null = Stop-PortProcesses $port
    }
    Write-Host ''
    Read-Host '按回车键退出'
    exit
}

# ===== 全量关闭：前端 + 后端 + 中间件 + Docker Desktop =====
Info '停止前端 Nginx（80）与后端（8081）…'
$null = Stop-PortProcesses 80
$null = Stop-PortProcesses 8081

if (Test-Path $ComposeFile) {
    Info '停止 Docker 中间件（compose down）…'
    & docker compose -f $ComposeFile down 2>&1 | Out-Null
    if ($LASTEXITCODE -eq 0) {
        Ok '中间件容器已停止并移除（数据保留在 Docker 卷中）'
    }
    else {
        Warn 'docker compose down 未成功（Docker 可能未运行，跳过）'
    }
}
else {
    Warn "未找到 $ComposeFile，跳过中间件"
}

if (Get-Process 'Docker Desktop' -ErrorAction SilentlyContinue) {
    Info '退出 Docker Desktop…'
    Get-Process 'Docker Desktop', 'com.docker.backend' -ErrorAction SilentlyContinue |
        Stop-Process -Force -ErrorAction SilentlyContinue
    Start-Sleep -Seconds 2
    if (Get-Process 'Docker Desktop' -ErrorAction SilentlyContinue) {
        Warn 'Docker Desktop 仍在退出中，可稍后查看托盘'
    }
    else {
        Ok 'Docker Desktop 已退出'
    }
}
else {
    Info 'Docker Desktop 未在运行'
}

Write-Host ''
Write-Host '  全部已关闭，下次双击「启动 STO」一键重启。' -ForegroundColor Gray
Write-Host ''
Read-Host '按回车键退出'
