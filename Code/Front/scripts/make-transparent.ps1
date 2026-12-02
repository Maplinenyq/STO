param(
    [string]$InputPath,
    [string]$OutputPath,
    [int]$WhiteThreshold = 245,
    [int]$EdgeThreshold = 220
)

Add-Type -AssemblyName System.Drawing

$img = [System.Drawing.Image]::FromFile($InputPath)
$w = $img.Width
$h = $img.Height

$bmp = New-Object System.Drawing.Bitmap($w, $h, [System.Drawing.Imaging.PixelFormat]::Format32bppArgb)

$srcRect = New-Object System.Drawing.Rectangle(0, 0, $w, $h)
$srcData = $img.LockBits($srcRect, [System.Drawing.Imaging.ImageLockMode]::ReadOnly, [System.Drawing.Imaging.PixelFormat]::Format24bppRgb)
$dstData = $bmp.LockBits($srcRect, [System.Drawing.Imaging.ImageLockMode]::WriteOnly, [System.Drawing.Imaging.PixelFormat]::Format32bppArgb)

$srcStride = $srcData.Stride
$dstStride = $dstData.Stride
$srcBytes = [byte[]]::new($srcStride * $h)
$dstBytes = [byte[]]::new($dstStride * $h)

[System.Runtime.InteropServices.Marshal]::Copy($srcData.Scan0, $srcBytes, 0, $srcBytes.Length)

$white = $WhiteThreshold
$edge  = $EdgeThreshold

for ($y = 0; $y -lt $h; $y++) {
    for ($x = 0; $x -lt $w; $x++) {
        $si = $y * $srcStride + $x * 3
        $di = $y * $dstStride + $x * 4

        $b = $srcBytes[$si]
        $g = $srcBytes[$si + 1]
        $r = $srcBytes[$si + 2]

        $min = [Math]::Min([Math]::Min($r, $g), $b)

        if ($min -ge $white) {
            $dstBytes[$di]     = $b
            $dstBytes[$di + 1] = $g
            $dstBytes[$di + 2] = $r
            $dstBytes[$di + 3] = 0
        } elseif ($min -le $edge) {
            $dstBytes[$di]     = $b
            $dstBytes[$di + 1] = $g
            $dstBytes[$di + 2] = $r
            $dstBytes[$di + 3] = 255
        } else {
            $t = ($min - $edge) / ($white - $edge)
            $alpha = [int](255 * (1 - $t))
            if ($alpha -lt 0) { $alpha = 0 }
            if ($alpha -gt 255) { $alpha = 255 }
            if ($alpha -gt 0) {
                $inv = 255.0 / $alpha
                $br = [int](($r - 255 * $t) * $inv)
                $bg2 = [int](($g - 255 * $t) * $inv)
                $bb = [int](($b - 255 * $t) * $inv)
                if ($br -lt 0) { $br = 0 }; if ($br -gt 255) { $br = 255 }
                if ($bg2 -lt 0) { $bg2 = 0 }; if ($bg2 -gt 255) { $bg2 = 255 }
                if ($bb -lt 0) { $bb = 0 }; if ($bb -gt 255) { $bb = 255 }
                $dstBytes[$di]     = $bb
                $dstBytes[$di + 1] = $bg2
                $dstBytes[$di + 2] = $br
                $dstBytes[$di + 3] = $alpha
            } else {
                $dstBytes[$di]     = 0
                $dstBytes[$di + 1] = 0
                $dstBytes[$di + 2] = 0
                $dstBytes[$di + 3] = 0
            }
        }
    }
}

[System.Runtime.InteropServices.Marshal]::Copy($dstBytes, 0, $dstData.Scan0, $dstBytes.Length)
$bmp.UnlockBits($dstData)
$img.UnlockBits($srcData)

$bmp.Save($OutputPath, [System.Drawing.Imaging.ImageFormat]::Png)

$srcData.Dispose()
$dstData.Dispose()
$bmp.Dispose()
$img.Dispose()

Write-Host "Done: $OutputPath"
