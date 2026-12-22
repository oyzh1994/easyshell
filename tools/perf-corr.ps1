# Observe PWS vs HeapCap correlation in a single process over time.
param(
    [string]$Java = 'D:\JDKs\Bellsoft\jdk-27.0.1.0.3\bin\java.exe',
    [string]$Jcmd = 'D:\JDKs\Bellsoft\jdk-27.0.1.0.3\bin\jcmd.exe',
    [string]$Jar = 'C:\Package\EasyShell\1.2.8\EasyShell\app\easyshell-1.2.8_clip_compact.jar',
    [string]$Fx = 'C:\Package\EasyShell\1.2.8\EasyShell\app\javafx',
    [string]$Extra = '',
    [int]$Seconds = 25
)

$ErrorActionPreference = 'Stop'
if ($env:PERF_EXTRA_ARGS) { $Extra = $env:PERF_EXTRA_ARGS }
Get-Process -Name java,EasyShell -ErrorAction SilentlyContinue | Stop-Process -Force -ErrorAction SilentlyContinue
if ($Extra) { $Extra = $Extra -split '\s+' } else { $Extra = @() }

$base = @(
    '-Xss256k', '-Xmx2G', '-Xshare:off', '-XX:SoftMaxHeapSize=512m',
    '-XX:CompileThreshold=1000', '-XX:MinHeapFreeRatio=20', '-XX:MaxHeapFreeRatio=40',
    '-XX:MinMetaspaceFreeRatio=20', '-XX:MaxMetaspaceFreeRatio=40',
    '-XX:+UseStringDeduplication', '-XX:-UseLargePages', '-XX:ActiveProcessorCount=1',
    '-XX:TieredStopAtLevel=1', '-XX:+UseDynamicNumberOfGCThreads', '-XX:-ShrinkHeapInSteps',
    '--enable-native-access=ALL-UNNAMED', '-Dlogger.console.level=off', '-Dapp.env=prod',
    '-XX:+UseZGC', '-XX:+ZUncommit', '-XX:+ZProactive', '-XX:ZUncommitDelay=1',
    "-Djava.library.path=$Fx"
)
$all = $base + $Extra + @('-jar', $Jar)
$proc = Start-Process -FilePath $Java -ArgumentList $all -PassThru -RedirectStandardError 'tools/diag/corr.log' -RedirectStandardOutput 'tools/diag/corr.out'

for ($i = 1; $i -le $Seconds; $i++) {
    Start-Sleep -Seconds 1
    $p = Get-Process -Id $proc.Id -ErrorAction SilentlyContinue
    if (-not $p) { Write-Output "proc exited at sec=$i"; break }
    $wmi = Get-WmiObject Win32_PerfFormattedData_PerfProc_Process -Filter "IDProcess=$($proc.Id)"
    $pws = [math]::Round($wmi.WorkingSetPrivate / 1MB, 1)
    $heap = (& $Jcmd $proc.Id GC.heap_info 2>$null) -join "`n"
    $hc = ''; if ($heap -match 'used (\d+)M, capacity (\d+)M') { $hc = $Matches[2] }
    Write-Output "sec=$i PWS=$pws HeapCap=$hc"
}

Stop-Process -Id $proc.Id -Force -ErrorAction SilentlyContinue
Get-Process -Name java,EasyShell -ErrorAction SilentlyContinue | Stop-Process -Force -ErrorAction SilentlyContinue
Remove-Item 'tools/diag/corr.log', 'tools/diag/corr.out' -Force -ErrorAction SilentlyContinue
