[CmdletBinding()]
param(
    [switch]$ForceBuild,   # 强制重新构建前端与后端
    [switch]$NoBrowser     # 不自动打开浏览器
)

$ErrorActionPreference = 'Stop'

# ---------- 路径 ----------
$ScriptDir = $PSScriptRoot
$Root      = Split-Path -Parent $ScriptDir
$FrontDir  = Join-Path $Root 'Code\Front'
$DistDir   = Join-Path $FrontDir 'dist'
$NginxDir  = Join-Path $Root 'Nginx'
$NginxExe  = Join-Path $NginxDir 'nginx.exe'
$NginxConf = Join-Path $NginxDir 'conf\nginx.conf'
$BackDir   = Join-Path $Root 'Code\Back'
$LogDir    = Join-Path $Root 'logs'

$FrontPort = 80
$BackPort  = 8081

# ---------- 输出辅助 ----------
function Step($n, $msg) {
    Write-Host ''
    Write-Host "[$n] $msg" -ForegroundColor Gray
}
function Ok($msg)   { Write-Host "    [OK]  $msg" -ForegroundColor DarkGreen }
function Info($msg) { Write-Host "    [..]  $msg" -ForegroundColor DarkGray }
function Warn($msg) { Write-Host "    [!]   $msg" -ForegroundColor DarkYellow }
function Die($msg) {
    [Console]::Write("`r" + (' ' * 100) + "`r")
    Write-Host "    [X]   $msg" -ForegroundColor Red
    Write-Host ''
    Read-Host '按回车键退出'
    exit 1
}

# ---------- 控制台图案（3D 阴影版） ----------
function Enable-VtConsole {
    try {
        if (-not ('StoBannerNative' -as [type])) {
            Add-Type -TypeDefinition @'
using System;
using System.Runtime.InteropServices;
public static class StoBannerNative {
    [DllImport("kernel32.dll", SetLastError = true)]
    public static extern IntPtr GetStdHandle(int nStdHandle);
    [DllImport("kernel32.dll", SetLastError = true)]
    public static extern bool GetConsoleMode(IntPtr hConsoleHandle, out uint lpMode);
    [DllImport("kernel32.dll", SetLastError = true)]
    public static extern bool SetConsoleMode(IntPtr hConsoleHandle, uint dwMode);
}
'@
        }
        $handle = [StoBannerNative]::GetStdHandle(-11)
        [uint32]$mode = 0
        if ([StoBannerNative]::GetConsoleMode($handle, [ref]$mode)) {
            [void][StoBannerNative]::SetConsoleMode($handle, $mode -bor 0x0004)
        }
    }
    catch { }
}

function Show-StoBanner {
    $esc   = [char]27
    $reset = $esc + '[0m'
    $bold  = $esc + '[1m'
    $gray  = $esc + '[90m'
    $light = $esc + '[97m'
    $cyan  = $esc + '[38;5;117m'

    # 大字纵向渐变：浅蓝 → 深蓝，6 行 6 色逐行过渡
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
        @('AI 虚拟教师在线网课平台', $light + $bold),
        @('SMART TEACHER ONLINE', $cyan),
        @('Frontend  →  http://localhost/', $gray),
        @('Backend   →  http://localhost/api/', $gray),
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
    }
    Write-Host ''
    Write-Host $line
    Write-Host ''
}

function Write-StoLog([string]$Tag, [string]$TagColor, [string]$Msg) {
    $esc = [char]27
    $now = Get-Date -Format 'HH:mm:ss'
    Write-Host ('  ' + $esc + '[90m[' + $now + ']' + $esc + '[0m ' + $TagColor + $Tag.PadRight(5) + $esc + '[0m ' + $Msg)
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

$script:SpinFrames = @('|', '/', '-', '\')

# 行内加载动画：每 150ms 换帧，Test 每 2 秒实际探测一次；就绪返回 $true，超时返回 $false
function Wait-Spin {
    param([scriptblock]$Test, [int]$TimeoutSec, [string]$What)
    $sw = New-Object System.Diagnostics.Stopwatch
    $sw.Start()
    $frame = 0
    $nextCheck = Get-Date
    while ($sw.Elapsed.TotalSeconds -lt $TimeoutSec) {
        if ((Get-Date) -ge $nextCheck) {
            $nextCheck = (Get-Date).AddSeconds(2)
            if (& $Test) {
                [Console]::Write("`r" + (' ' * 100) + "`r")
                return $true
            }
        }
        [Console]::Write("`r    {0} {1} · 已等待 {2:N0}s   ", $script:SpinFrames[$frame % $script:SpinFrames.Count], $What, $sw.Elapsed.TotalSeconds)
        $frame++
        Start-Sleep -Milliseconds 150
    }
    [Console]::Write("`r" + (' ' * 100) + "`r")
    return $false
}

function Get-PortOwner([int]$Port) {
    $c = Get-NetTCPConnection -LocalPort $Port -State Listen -ErrorAction SilentlyContinue | Select-Object -First 1
    if (-not $c) { return $null }
    $p = Get-Process -Id $c.OwningProcess -ErrorAction SilentlyContinue
    return [pscustomobject]@{
        Pid  = $c.OwningProcess
        Name = if ($p) { $p.ProcessName } else { 'unknown' }
    }
}

function Wait-Port([int]$Port, [int]$TimeoutSec = 15, [string]$What = '等待服务就绪') {
    return (Wait-Spin -Test { (Get-PortOwner $Port) }.GetNewClosure() -TimeoutSec $TimeoutSec -What $What)
}

function Wait-ContainerReady([string]$Name, [int]$TimeoutSec = 180) {
    # 有 healthcheck 的容器等 healthy；没有的（xxl-job-admin）等 running 即可
    $test = {
        $prevEap = $ErrorActionPreference
        $ErrorActionPreference = 'Continue'
        try {
            $_spinStatus = & docker inspect -f '{{if and .State.Health .State.Health.Status}}{{.State.Health.Status}}{{else}}{{.State.Status}}{{end}}' $Name 2>$null
            $exit = $LASTEXITCODE
        }
        finally {
            $ErrorActionPreference = $prevEap
        }
        if ($exit -eq 0 -and @($_spinStatus)[0] -in @('healthy', 'running')) { return $true }
        return $false
    }.GetNewClosure()
    return (Wait-Spin -Test $test -TimeoutSec $TimeoutSec -What "等待 $Name")
}

function Get-JavaHome {
    $candidates = @()
    if ($env:JAVA_HOME) { $candidates += $env:JAVA_HOME }
    $javaCmd = Get-Command java -ErrorAction SilentlyContinue
    if ($javaCmd) { $candidates += (Split-Path -Parent (Split-Path -Parent $javaCmd.Source)) }

    # 常见安装目录 + IDEA 下载的 JDK（~\.jdks）与自带 JBR
    $roots = @(
        (Join-Path $env:USERPROFILE '.jdks'),
        (Join-Path $env:ProgramFiles 'Java'),
        (Join-Path $env:ProgramFiles 'Eclipse Adoptium'),
        (Join-Path $env:ProgramFiles 'Microsoft'),
        (Join-Path $env:LOCALAPPDATA 'Programs\Eclipse Adoptium')
    )
    foreach ($root in $roots) {
        if (-not $root -or -not (Test-Path $root)) { continue }
        foreach ($dir in (Get-ChildItem $root -Directory -ErrorAction SilentlyContinue)) {
            $candidates += $dir.FullName
            $jbr = Join-Path $dir.FullName 'jbr'
            if (Test-Path (Join-Path $jbr 'bin\java.exe')) { $candidates += $jbr }
        }
    }

    $valid = @()
    foreach ($c in $candidates) {
        if (-not $c) { continue }
        if ((Test-Path (Join-Path $c 'bin\java.exe')) -and (Test-Path (Join-Path $c 'bin\javac.exe'))) {
            $valid += $c
        }
    }
    if (-not $valid) { return $null }

    # 项目要求 JDK 17，优先 17，其次 21（避免 JDK 25 等过新版本与 Lombok 冲突）
    foreach ($pattern in @('jdk-?17', 'ms-17', 'temurin-17', 'jdk-?21', 'ms-21', 'temurin-21')) {
        $hit = $valid | Where-Object { $_ -match $pattern } | Select-Object -First 1
        if ($hit) { return $hit }
    }
    return ($valid | Select-Object -First 1)
}

Write-Host ''
Write-Host '     ███████     █████████     ███████' -ForegroundColor DarkMagenta
Write-Host '     ██              ██       ██     ██' -ForegroundColor DarkMagenta
Write-Host '     ██████          ██       ██     ██' -ForegroundColor DarkMagenta
Write-Host '          ██         ██       ██     ██' -ForegroundColor DarkMagenta
Write-Host '     ███████         ██        ███████' -ForegroundColor DarkMagenta
Write-Host ''
Write-Host '   AI 数字虚拟教师在线教学平台 · 一键启动' -ForegroundColor Gray
Write-Host '  ──────────────────────────────────────────────' -ForegroundColor DarkGray

try {
    # ---------- 1. 环境检查 ----------
    Step 1 '环境检查'

    if (-not (Test-Path $NginxExe)) {
        Die "找不到 Nginx：$NginxExe`n        请先把 nginx 解压到项目的 Nginx 目录。"
    }
    Ok 'Nginx 就绪'

    if (-not (Test-Path $FrontDir)) {
        Die "找不到前端工程：$FrontDir"
    }

    $npmCmd = Get-Command npm -ErrorAction SilentlyContinue
    if (-not $npmCmd) {
        Die '找不到 npm，请确认已安装 Node.js 并加入 PATH。'
    }
    Ok "npm $((& npm --version) 2>$null)"

    # ---------- 2. 端口占用检查 ----------
    Step 2 "端口检查（前端 $FrontPort）"

    $owner = Get-PortOwner $FrontPort
    if ($owner) {
        Die "端口 $FrontPort 已被占用：$($owner.Name) (PID $($owner.Pid))`n        先运行 stop.bat $FrontPort 关闭它，再重新启动。"
    }
    Ok "端口 $FrontPort 空闲"

    # ---------- 3. 前端构建 ----------
    Step 3 '前端构建'

    $indexHtml = Join-Path $DistDir 'index.html'
    $needBuild = $ForceBuild -or -not (Test-Path $indexHtml)

    if (-not $needBuild) {
        $distTime = (Get-Item $indexHtml).LastWriteTime
        $newest = Get-ChildItem -Path $FrontDir -Recurse -File -Include *.vue, *.js, *.css, *.json, *.html -ErrorAction SilentlyContinue |
            Where-Object { $_.FullName -notmatch '\\node_modules\\' -and $_.FullName -notmatch '\\dist\\' } |
            Sort-Object LastWriteTime -Descending |
            Select-Object -First 1
        if ($newest -and $newest.LastWriteTime -gt $distTime) {
            $needBuild = $true
            Info "检测到源码更新（$($newest.Name)），需要重新构建"
        }
    }

    if ($needBuild) {
        Info '执行 npm run build…'
        # npm/vite 会把告警写到 stderr，这里临时放宽错误策略，改用退出码判断
        $prevEap = $ErrorActionPreference
        $ErrorActionPreference = 'Continue'
        Push-Location $FrontDir
        try {
            & cmd /c 'npm run build'
            $buildExit = $LASTEXITCODE
        }
        finally {
            Pop-Location
            $ErrorActionPreference = $prevEap
        }
        if ($buildExit -ne 0) { Die '前端构建失败，请检查上面的报错。' }
        Ok '构建完成'
    }
    else {
        Ok 'dist 已是最新，跳过构建（加 -ForceBuild 可强制重建）'
    }

    # ---------- 4. 启动 Nginx ----------
    Step 4 "启动 Nginx（端口 $FrontPort）"

    if (Test-Path $NginxConf) {
        # nginx 把校验结果写到 stderr，同样临时放宽策略，只看退出码
        $prevEap = $ErrorActionPreference
        $ErrorActionPreference = 'Continue'
        $test = & $NginxExe -p $NginxDir -c $NginxConf -t 2>&1 | Out-String
        $testExit = $LASTEXITCODE
        $ErrorActionPreference = $prevEap

        if ($testExit -ne 0) {
            Die "Nginx 配置校验失败：`n$test"
        }
        Ok 'Nginx 配置校验通过'
    }

    Start-Process -FilePath $NginxExe `
        -WorkingDirectory $NginxDir `
        -ArgumentList '-p', '.', '-c', 'conf/nginx.conf' `
        -WindowStyle Hidden

    if (Wait-Port $FrontPort 10 '等待 Nginx 监听') {
        Ok "Nginx 已启动，监听 0.0.0.0:$FrontPort"
    }
    else {
        Die "Nginx 启动后端口 $FrontPort 未就绪，请查看 Nginx\logs\error.log"
    }

    # ---------- 5. 启动 Docker 中间件 ----------
    Step 5 '启动 Docker 中间件（MySQL / Redis / RabbitMQ / ES / Mongo / XXL-JOB）'

    $ComposeFile = Join-Path $BackDir 'docker-compose.yml'
    if (-not (Test-Path $ComposeFile)) {
        Die "找不到 docker-compose.yml：$ComposeFile"
    }

    $prevEap = $ErrorActionPreference
    $ErrorActionPreference = 'Continue'
    try {
        $null = & docker ps 2>&1
        $daemonOk = ($LASTEXITCODE -eq 0)
    }
    finally {
        $ErrorActionPreference = $prevEap
    }

    if (-not $daemonOk) {
        # Docker 没开时自动拉起 Docker Desktop，等引擎就绪后继续，无需用户手动启动
        $dockerDesktop = @(
            (Join-Path $env:ProgramFiles 'Docker\Docker\Docker Desktop.exe'),
            (Join-Path ${env:ProgramFiles(x86)} 'Docker\Docker\Docker Desktop.exe'),
            (Join-Path $env:LOCALAPPDATA 'Docker\Docker Desktop.exe')
        ) | Where-Object { $_ -and (Test-Path $_) } | Select-Object -First 1
        if (-not $dockerDesktop) {
            Die 'Docker 未运行，且未找到 Docker Desktop，请先手动启动 Docker 后重试。'
        }
        Info 'Docker 未运行，正在自动启动 Docker Desktop（首次启动较慢，耐心等待）…'
        Start-Process -FilePath $dockerDesktop -WindowStyle Hidden
        $engineTest = {
            $prevEap = $ErrorActionPreference
            $ErrorActionPreference = 'Continue'
            try {
                $null = & docker ps 2>&1
                return ($LASTEXITCODE -eq 0)
            }
            finally {
                $ErrorActionPreference = $prevEap
            }
        }
        if (-not (Wait-Spin -Test $engineTest -TimeoutSec 150 -What '等待 Docker 引擎就绪')) {
            Die 'Docker Desktop 已启动，但引擎 150 秒内未就绪，请手动打开 Docker Desktop 查看状态后重试。'
        }
    }
    Ok 'Docker 已就绪'

    # 后端以宿主机 java -jar 方式运行：若上次以全容器方式启动过，先停掉 backend 容器避免占用 8081
    $prevEap = $ErrorActionPreference
    $ErrorActionPreference = 'Continue'
    try {
        & docker compose -f $ComposeFile stop backend 2>$null | Out-Null
    }
    finally {
        $ErrorActionPreference = $prevEap
    }

    $services = @('mysql', 'redis', 'rabbitmq', 'elasticsearch', 'mongo', 'xxl-job-admin')
    Info 'docker compose up -d（首次运行需拉取镜像，可能需要几分钟）…'
    $prevEap = $ErrorActionPreference
    $ErrorActionPreference = 'Continue'
    try {
        & docker compose -f $ComposeFile up -d @services
        $upExit = $LASTEXITCODE
    }
    finally {
        $ErrorActionPreference = $prevEap
    }
    if ($upExit -ne 0) {
        Die 'docker compose 启动失败，请查看上方报错。'
    }

    $notReady = @()
    foreach ($svc in $services) {
        $container = "sto-$svc"
        if (Wait-ContainerReady $container 180) {
            Ok "$container 已就绪"
        }
        else {
            $notReady += $container
            Warn "$container 未在限时内就绪"
        }
    }
    if ($notReady.Count -gt 0) {
        Die "以下容器未就绪：$($notReady -join '、')`n        可用 docker logs <容器名> 查看日志，处理后重新运行本脚本。"
    }

    # ---------- 6. 后端：没有 jar 就先打包，再启动 ----------
    Step 6 "启动后端（端口 $BackPort）"

    function Find-BackendJar {
        $targetDir = Join-Path $BackDir 'target'
        if (-not (Test-Path $targetDir)) { return $null }
        Get-ChildItem -Path $targetDir -Filter *.jar -File -ErrorAction SilentlyContinue |
            Where-Object { $_.Name -notmatch 'sources|javadoc|original' } |
            Sort-Object LastWriteTime -Descending |
            Select-Object -First 1
    }

    # 中间件就绪后重新检查后端端口（此前若有 sto-backend 容器占用，已在上一节停掉）
    $backOwner = Get-PortOwner $BackPort
    if ($backOwner) {
        Warn "端口 $BackPort 已被占用：$($backOwner.Name) (PID $($backOwner.Pid))，跳过后端启动。"
    }
    elseif (-not (Test-Path $BackDir)) {
        Warn "找不到后端工程：$BackDir，跳过后端启动。"
    }
    else {
        $javaHome = Get-JavaHome
        if (-not $javaHome) {
            Die "未检测到 JDK（java/javac）。`n        请安装 JDK 17 或 21，或设置 JAVA_HOME 后重试。"
        }
        $javaExe = Join-Path $javaHome 'bin\java.exe'
        Ok "JDK 就绪：$javaHome"

        # 让 mvnw 与 java 都使用探测到的 JDK
        $env:JAVA_HOME = $javaHome
        $env:Path = "$javaHome\bin;$env:Path"

        # 判断是否需要打包：无 jar、或源码/pom 比 jar 新、或强制构建
        $jar = Find-BackendJar
        $needBackendBuild = $ForceBuild -or (-not $jar)
        if (-not $needBackendBuild) {
            $latestSrc = @(Get-Item (Join-Path $BackDir 'pom.xml') -ErrorAction SilentlyContinue)
            $srcDir = Join-Path $BackDir 'src'
            if (Test-Path $srcDir) {
                $latestSrc += Get-ChildItem $srcDir -Recurse -File -ErrorAction SilentlyContinue
            }
            $newest = $latestSrc | Sort-Object LastWriteTime -Descending | Select-Object -First 1
            if ($newest -and $newest.LastWriteTime -gt $jar.LastWriteTime) {
                $needBackendBuild = $true
                Info "检测到后端源码更新（$($newest.Name)），需要重新打包"
            }
        }

        if ($needBackendBuild) {
            $mvnw = Join-Path $BackDir 'mvnw.cmd'
            if (Test-Path $mvnw) {
                $mvnFile = $mvnw
            }
            elseif (Get-Command mvn -ErrorAction SilentlyContinue) {
                $mvnFile = 'mvn'
            }
            else {
                Die '找不到 mvnw.cmd 或 mvn，无法打包后端。'
            }

            Info '开始打包后端（mvnw -DskipTests package）…'
            $prevEap = $ErrorActionPreference
            $ErrorActionPreference = 'Continue'
            Push-Location $BackDir
            try {
                & $mvnFile -DskipTests -q package
                $buildExit = $LASTEXITCODE
            }
            finally {
                Pop-Location
                $ErrorActionPreference = $prevEap
            }
            if ($buildExit -ne 0) {
                Die '后端打包失败，请查看上方 Maven 报错；也可在 Code\Back 下手动执行：mvnw.cmd -DskipTests package'
            }

            $jar = Find-BackendJar
            if (-not $jar) { Die '打包完成但未找到 jar，请检查 pom.xml 的打包配置。' }
            Ok "打包完成：$($jar.Name)"
        }
        else {
            Ok "使用已有 jar（源码无变化）：$($jar.Name)"
        }

        # 本地运行需对齐 docker 中间件的端口与资源路径
        $env:MYSQL_HOST = '127.0.0.1'
        $env:MYSQL_PORT = '3307'
        $env:MYSQL_USER = 'sto'
        $env:MYSQL_PASSWORD = 'sto123456'
        # 数据目录固定到 Code\Back，避免以 target 为工作目录时找不到已有课件文件和页图
        $env:STORAGE_ROOT = Join-Path $BackDir 'data\uploads'
        $env:COURSEWARE_IMPORT_DIR = Join-Path $Root 'Class'
        $env:XXL_JOB_ENABLED = 'true'
        $env:XXL_JOB_ADMIN = 'http://127.0.0.1:8088/xxl-job-admin'
        $soffice = 'C:\Program Files\LibreOffice\program\soffice.com'
        if (Test-Path $soffice) { $env:SOFFICE_PATH = $soffice }

        Info "启动 $($jar.Name) …"
        $outLog = Join-Path $LogDir 'backend.out.log'
        $errLog = Join-Path $LogDir 'backend.err.log'

        Start-Process -FilePath $javaExe `
            -ArgumentList '-jar', "`"$($jar.FullName)`"" `
            -WorkingDirectory $BackDir `
            -RedirectStandardOutput $outLog `
            -RedirectStandardError $errLog `
            -WindowStyle Hidden

        if (Wait-Port $BackPort 60 '等待后端启动') {
            Ok "后端已启动，监听 $BackPort，日志：logs\backend.*.log"
        }
        else {
            Warn "后端 60 秒内未监听 $BackPort，请查看 logs\backend.err.log"
        }
    }

    # ---------- 完成 ----------
    Enable-VtConsole
    Show-StoBanner

    $esc = [char]27
    Write-StoLog 'INFO' ($esc + '[94m') '全部服务已启动'
    Write-StoLog 'TIP'  ($esc + '[93m') '15 秒后自动关闭本窗口，按任意键取消'
    Write-Host ''
    Write-Host '   中间件     Docker：MySQL(3307) / Redis / RabbitMQ / Mongo / ES / XXL-JOB(8088)' -ForegroundColor Gray
    Write-Host '   关闭服务：双击「关闭 STO」（同时停止 Docker 中间件与 Docker Desktop）' -ForegroundColor DarkGray
    Write-Host '   仅停前后端：stop.bat 80 8081（中间件保持运行）' -ForegroundColor DarkGray
    Write-Host ''

    if (-not $NoBrowser) {
        Start-Process 'http://localhost/'
    }

    Wait-ExitCountdown -Seconds 15 -Hint '服务继续在后台运行'
}
catch {
    Die "启动过程出现异常：$($_.Exception.Message)"
}
