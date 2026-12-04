[CmdletBinding()]
param(
    [Parameter(ValueFromRemainingArguments = $true)]
    [string[]]$Ports
)

$ErrorActionPreference = 'SilentlyContinue'

$Root     = Split-Path -Parent $PSScriptRoot
$NginxDir = Join-Path $Root 'Nginx'
$NginxExe = Join-Path $NginxDir 'nginx.exe'

# 不传参数时默认关闭这三个端口
if (-not $Ports -or $Ports.Count -eq 0) {
    $Ports = @('80', '8080', '5173')
}

function Get-Listeners([int]$Port) {
    return @(Get-NetTCPConnection -LocalPort $Port -State Listen -ErrorAction SilentlyContinue)
}

Write-Host '==============================================' -ForegroundColor Magenta
Write-Host '   STO 服务关闭器' -ForegroundColor Magenta
Write-Host '==============================================' -ForegroundColor Magenta
Write-Host "   目标端口：$($Ports -join ' / ')" -ForegroundColor DarkGray

$total = 0

foreach ($raw in $Ports) {
    $port = 0
    if (-not [int]::TryParse($raw, [ref]$port)) {
        Write-Host ''
        Write-Host "端口 $raw 不是合法数字，跳过" -ForegroundColor Yellow
        continue
    }

    Write-Host ''
    Write-Host "[$port]" -ForegroundColor Cyan

    $listeners = Get-Listeners $port
    if ($listeners.Count -eq 0) {
        Write-Host '    未被占用，无需处理' -ForegroundColor DarkGray
        continue
    }

    $pidList = $listeners | Select-Object -ExpandProperty OwningProcess -Unique

    # Nginx 优先走优雅退出，避免残留 worker 进程
    $hasNginx = $false
    foreach ($procId in $pidList) {
        $p = Get-Process -Id $procId -ErrorAction SilentlyContinue
        if ($p -and $p.ProcessName -eq 'nginx' -and (Test-Path $NginxExe)) {
            $hasNginx = $true
        }
    }
    if ($hasNginx) {
        Write-Host '    检测到 Nginx，执行优雅停止…' -ForegroundColor DarkGray
        Push-Location $NginxDir
        & $NginxExe -p '.' -s stop 2>&1 | Out-Null
        Pop-Location
        Start-Sleep -Milliseconds 900
    }

    # 仍未释放的进程强制结束
    foreach ($procId in $pidList) {
        $p = Get-Process -Id $procId -ErrorAction SilentlyContinue
        if (-not $p) { continue }
        $name = $p.ProcessName
        try {
            Stop-Process -Id $procId -Force -ErrorAction Stop
            Write-Host "    已结束 $name (PID $procId)" -ForegroundColor Green
            $total++
        }
        catch {
            Write-Host "    结束 $name (PID $procId) 失败：$($_.Exception.Message)" -ForegroundColor Red
        }
    }

    # 复检
    Start-Sleep -Milliseconds 300
    if ((Get-Listeners $port).Count -eq 0) {
        Write-Host "    端口 $port 已释放" -ForegroundColor Green
    }
    else {
        Write-Host "    端口 $port 仍被占用，可能需要管理员权限" -ForegroundColor Yellow
    }
}

Write-Host ''
if ($total -eq 0) {
    Write-Host '没有需要关闭的服务。' -ForegroundColor DarkGray
}
else {
    Write-Host "已结束 $total 个进程。" -ForegroundColor Green
}
Write-Host ''
Read-Host '按回车键退出'
