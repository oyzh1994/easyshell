# Capture the main window of the freshly launched EasyShell java process.
param(
    [string]$Out = 'tools/diag/shot.png',
    [string]$Extra = '',
    [int]$Seconds = 12
)

$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.Drawing
Add-Type @"
using System;
using System.Runtime.InteropServices;
public class WinRect {
    [DllImport("user32.dll")] public static extern bool GetWindowRect(IntPtr hWnd, out RECT lpRect);
    [StructLayout(LayoutKind.Sequential)] public struct RECT { public int Left, Top, Right, Bottom; }
}
"@
$java = 'D:\JDKs\Bellsoft\jdk-27.0.1.0.3\bin\java.exe'
$jar = 'C:\Package\EasyShell\1.2.8\EasyShell\app\easyshell-1.2.8_clip_compact.jar'
$fx = 'C:\Package\EasyShell\1.2.8\EasyShell\app\javafx'
$base = @(
    '-Xss256k', '-Xmx2G', '-Xshare:off', '-XX:SoftMaxHeapSize=512m',
    '-XX:CompileThreshold=1000', '-XX:MinHeapFreeRatio=20', '-XX:MaxHeapFreeRatio=40',
    '-XX:MinMetaspaceFreeRatio=20', '-XX:MaxMetaspaceFreeRatio=40',
    '-XX:-UseStringDeduplication', '-XX:-UseLargePages', '-XX:ActiveProcessorCount=1',
    '-XX:TieredStopAtLevel=1', '-XX:+UseDynamicNumberOfGCThreads', '-XX:-ShrinkHeapInSteps',
    '--enable-native-access=ALL-UNNAMED', '-Dlogger.console.level=off', '-Dapp.env=prod',
    '-XX:+UseZGC', '-XX:+ZUncommit', '-XX:+ZProactive', '-XX:ZUncommitDelay=1',
    "-Djava.library.path=$fx"
)
Get-Process -Name java,EasyShell -ErrorAction SilentlyContinue | Stop-Process -Force -ErrorAction SilentlyContinue
$all = $base + @('-jar', $jar)
if ($Extra) { $all = $base + ($Extra -split '\s+') + @('-jar', $jar) }
$proc = Start-Process -FilePath $java -ArgumentList $all -PassThru -RedirectStandardError 'tools/diag/shot.err' -RedirectStandardOutput 'tools/diag/shot.out'
Start-Sleep -Seconds $Seconds
$p = Get-Process -Id $proc.Id
$h = $p.MainWindowHandle
if ($h -eq [IntPtr]::Zero) { Write-Output "NO_WINDOW"; Stop-Process -Id $proc.Id -Force; exit 1 }
$r = New-Object WinRect+RECT
[void][WinRect]::GetWindowRect($h, [ref]$r)
$w = $r.Right - $r.Left; $ht = $r.Bottom - $r.Top
Write-Output "RECT=$($r.Left),$($r.Top),$w,$ht"
$bmp = New-Object System.Drawing.Bitmap($w, $ht)
$g = [System.Drawing.Graphics]::FromImage($bmp)
$g.CopyFromScreen($r.Left, $r.Top, 0, 0, $bmp.Size)
$bmp.Save((Join-Path (Get-Location) $Out), [System.Drawing.Imaging.ImageFormat]::Png)
$g.Dispose(); $bmp.Dispose()
Stop-Process -Id $proc.Id -Force
