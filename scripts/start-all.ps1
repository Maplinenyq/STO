[CmdletBinding()]
param(
    [switch]$ForceBuild,   # 强制重新构建前端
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

$FrontPort = 80
$BackPort  = 8080

# ---------- 输出辅助 ----------
function Step($n, $msg) {
    Write-Host ''
    Write-Host "[$n] $msg" -ForegroundColor Cyan
}
function Ok($msg)   { Write-Host "    [OK]  $msg" -ForegroundColor Green }
function Info($msg) { Write-Host "    [..]  $msg" -ForegroundColor DarkGray }
function Warn($msg) { Write-Host "    [!]   $msg" -ForegroundColor Yellow }
function Die($msg) {
    Write-Host "    [X]   $msg" -ForegroundColor Red
    Write-Host ''
    Read-Host '按回车键退出'
    exit 1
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

function Wait-Port([int]$Port, [int]$TimeoutSec = 15) {
    $deadline = (Get-Date).AddSeconds($TimeoutSec)
    while ((Get-Date) -lt $deadline) {
        if (Get-PortOwner $Port) { return $true }
        Start-Sleep -Milliseconds 400
    }
    return $false
}

Write-Host '==============================================' -ForegroundColor Magenta
Write-Host '   STO · AI 数字虚拟教师在线教学平台 启动器' -ForegroundColor Magenta
Write-Host '==============================================' -ForegroundColor Magenta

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
Step 2 "端口检查（前端 $FrontPort / 后端 $BackPort）"

$owner = Get-PortOwner $FrontPort
if ($owner) {
    Die "端口 $FrontPort 已被占用：$($owner.Name) (PID $($owner.Pid))`n        先运行 stop.bat $FrontPort 关闭它，再重新启动。"
}
Ok "端口 $FrontPort 空闲"

$backOwner = Get-PortOwner $BackPort
if ($backOwner) {
    Warn "端口 $BackPort 已占用：$($backOwner.Name) (PID $($backOwner.Pid))，将跳过后端启动。"
}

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
    Info '执行 npm run build（约 20-40 秒）…'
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

if (Wait-Port $FrontPort 10) {
    Ok "Nginx 已启动，监听 0.0.0.0:$FrontPort"
}
else {
    Die "Nginx 启动后端口 $FrontPort 未就绪，请查看 Nginx\logs\error.log"
}

# ---------- 5. 启动后端（预留，找到 jar 才启动） ----------
Step 5 '启动后端（当前为预留步骤）'

$jar = $null
if (Test-Path $BackDir) {
    $jar = Get-ChildItem -Path $BackDir -Recurse -Filter *.jar -ErrorAction SilentlyContinue |
        Where-Object { $_.Name -notmatch 'sources|javadoc' } |
        Select-Object -First 1
}

if (-not $jar) {
    Info '未找到后端 jar，跳过（后端完成后放进 Code\Back 即可自动识别）'
}
elseif (-not (Get-Command java -ErrorAction SilentlyContinue)) {
    Warn "找到 $($jar.Name)，但 java 不在 PATH 中，跳过后端启动。"
}
elseif ($backOwner) {
    Warn "端口 $BackPort 已被占用，跳过后端启动。"
}
else {
    Info "启动 $($jar.Name) …"
    $logDir = Join-Path $Root 'logs'
    if (-not (Test-Path $logDir)) { New-Item -ItemType Directory -Path $logDir | Out-Null }
    $outLog = Join-Path $logDir 'backend.out.log'
    $errLog = Join-Path $logDir 'backend.err.log'

    Start-Process -FilePath 'java' `
        -ArgumentList '-jar', "`"$($jar.FullName)`"" `
        -WorkingDirectory (Split-Path -Parent $jar.FullName) `
        -RedirectStandardOutput $outLog `
        -RedirectStandardError $errLog `
        -WindowStyle Hidden

    if (Wait-Port $BackPort 60) {
        Ok "后端已启动，监听 $BackPort，日志：logs\backend.*.log"
    }
    else {
        Warn "后端 60 秒内未监听 $BackPort，请查看 logs\backend.err.log"
    }
}

# ---------- 完成 ----------
Write-Host ''
Write-Host '==============================================' -ForegroundColor Green
Write-Host '   全部服务已启动' -ForegroundColor Green
Write-Host '==============================================' -ForegroundColor Green
Write-Host "   前端主页   http://localhost/" -ForegroundColor White
Write-Host "   后端接口   http://localhost/api/" -ForegroundColor White
Write-Host ''
Write-Host '   关闭服务：双击 stop.bat，或 stop.bat 80 8080' -ForegroundColor DarkGray
Write-Host ''

if (-not $NoBrowser) {
    Start-Process 'http://localhost/'
}

Read-Host '按回车键关闭本窗口（服务继续在后台运行）'
