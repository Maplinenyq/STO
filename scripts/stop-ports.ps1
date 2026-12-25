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

# ---------- 控制台图案（关闭版） ----------
function Enable-VtConsole {
    try {
        if (-not ('StoStopBannerNative' -as [type])) {
            Add-Type -TypeDefinition @'
using System;
using System.Runtime.InteropServices;
public static class StoStopBannerNative {
    [DllImport("kernel32.dll", SetLastError = true)]
    public static extern IntPtr GetStdHandle(int nStdHandle);
    [DllImport("kernel32.dll", SetLastError = true)]
    public static extern bool GetConsoleMode(IntPtr hConsoleHandle, out uint lpMode);
    [DllImport("kernel32.dll", SetLastError = true)]
    public static extern bool SetConsoleMode(IntPtr hConsoleHandle, uint dwMode);
}
'@
        }
        $handle = [StoStopBannerNative]::GetStdHandle(-11)
        [uint32]$mode = 0
        if ([StoStopBannerNative]::GetConsoleMode($handle, [ref]$mode)) {
            [void][StoStopBannerNative]::SetConsoleMode($handle, $mode -bor 0x0004)
        }
    }
    catch { }
}

function Show-StoStopBanner([string]$Line1, [string]$Line2) {
    $esc   = [char]27
    $reset = $esc + '[0m'
    $bold  = $esc + '[1m'
    $gray  = $esc + '[90m'
    $light = $esc + '[97m'
    $cyan  = $esc + '[38;5;117m'

    # 与启动器同款渐变：浅蓝 → 深蓝，6 行 6 色逐行过渡
    $palette = @(
        ($esc + '[38;5;117m'),
        ($esc + '[38;5;75m'),
        ($esc + '[38;5;39m'),
        ($esc + '[38;5;33m'),
        ($esc + '[38;5;27m'),
        ($esc + '[38;5;25m')
    )
    $art = @(
        '███████╗████████╗ ██████╗ ',
        '██╔════╝╚══██╔══╝██╔═══██╗',
        '███████╗   ██║   ██║   ██║',
        '╚════██║   ██║   ██║   ██║',
        '███████║   ██║   ╚██████╔╝',
        '╚══════╝   ╚═╝    ╚═════╝ '
    )
    $desc = @(
        @('', ''),
        @('STO 服务已安全关闭', $light + $bold),
        @('SEE YOU NEXT TIME', $cyan),
        @($Line1, $gray),
        @($Line2, $gray),
        @('', '')
    )

    $width = 70
    $artWidth = 29
    $line = $gray + ('=' * $width) + $reset

    Write-Host ''
    Write-Host $line
    Write-Host ''
    for ($i = 0; $i -lt $art.Count; $i++) {
        $color = $palette[$i % $palette.Count]
        $artPart = $color + $bold + $art[$i].PadRight($artWidth) + $reset
        $descPart = $desc[$i][1] + $desc[$i][0] + $reset
        Write-Host ('  ' + $artPart + $descPart)
        Start-Sleep -Milliseconds 45
    }
    Write-Host ''
    Write-Host $line
    Write-Host ''
}

function Write-StoLog([string]$Tag, [string]$TagColor, [string]$Msg) {
    $esc = [char]27
    $now = Get-Date -Format 'HH:mm:ss'
    Write-Host ('  ' + $esc + '[90m[' + $now + ']' + $esc + '[0m ' + $TagColor + $Tag.PadRight(5) + $esc + '[0m ' + $Msg)
    Start-Sleep -Milliseconds 90
}

# 倒计时自动退出；期间按任意键取消自动退出，改为按回车退出
function Wait-ExitCountdown {
    param([int]$Seconds = 15, [string]$Hint = '')
    $esc = [char]27
    $hintPart = if ($Hint) { '（' + $Hint + '）' } else { '' }
    # 非交互环境（输入被重定向）读不到按键，直接等待回车
    try {
        $null = [Console]::KeyAvailable
    }
    catch {
        try { Read-Host '按回车键退出' } catch { }
        return
    }
    $deadline = (Get-Date).AddSeconds($Seconds)
    while ($true) {
        $remain = [int][Math]::Ceiling(($deadline - (Get-Date)).TotalSeconds)
        if ($remain -le 0) { break }
        [Console]::Write("`r    " + $esc + '[93m' + $remain + $esc + '[0m' + ' 秒后自动关闭窗口' + $hintPart + '，按任意键取消   ')
        if ([Console]::KeyAvailable) {
            $null = [Console]::ReadKey($true)
            [Console]::Write("`r" + (' ' * 100) + "`r")
            try { Read-Host '已取消自动退出，按回车键退出' } catch { }
            return
        }
        Start-Sleep -Milliseconds 100
    }
    [Console]::Write("`r" + (' ' * 100) + "`r")
}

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
Write-Host '     ███████     █████████     ███████' -ForegroundColor DarkMagenta
Write-Host '     ██              ██       ██     ██' -ForegroundColor DarkMagenta
Write-Host '     ██████          ██       ██     ██' -ForegroundColor DarkMagenta
Write-Host '          ██         ██       ██     ██' -ForegroundColor DarkMagenta
Write-Host '     ███████         ██        ███████' -ForegroundColor DarkMagenta
Write-Host ''
Write-Host '   AI 数字虚拟教师在线教学平台 · 一键关闭' -ForegroundColor Gray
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
    Enable-VtConsole
    Show-StoStopBanner '指定端口已释放' '中间件保持运行'
    $esc = [char]27
    Write-StoLog 'OK'   ($esc + '[92m') '指定端口已关闭'
    Write-StoLog 'TIP'  ($esc + '[93m') '15 秒后自动关闭本窗口，按任意键取消'
    Write-Host ''
    Wait-ExitCountdown -Seconds 15 -Hint '中间件保持运行'
    exit
}

# ===== 全量关闭：前端 + 后端 + 中间件 + Docker Desktop =====
Info '停止前端 Nginx（80）与后端（8081）…'
$null = Stop-PortProcesses 80
$null = Stop-PortProcesses 8081

if (Test-Path $ComposeFile) {
    Info '停止 Docker 中间件（compose stop，仅停止不删除）…'
    & docker compose -f $ComposeFile stop 2>&1 | Out-Null
    if ($LASTEXITCODE -eq 0) {
        Ok '中间件容器已停止（容器与数据均保留，下次启动秒级恢复）'
    }
    else {
        Warn 'docker compose stop 未成功（Docker 可能未运行，跳过）'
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
Enable-VtConsole
Show-StoStopBanner '前端 / 后端 / 中间件已关闭' '双击「启动 STO」可重新启动'
$esc = [char]27
Write-StoLog 'OK'   ($esc + '[92m') '前端 Nginx 与后端服务已停止'
Write-StoLog 'OK'   ($esc + '[92m') 'Docker 中间件已停止（容器与数据保留）'
Write-StoLog 'INFO' ($esc + '[94m') '全部服务已关闭'
Write-StoLog 'TIP'  ($esc + '[93m') '15 秒后自动关闭本窗口，按任意键取消'
Write-Host ''
Wait-ExitCountdown -Seconds 15 -Hint '容器与数据均保留'
