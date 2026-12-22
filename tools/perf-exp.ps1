# Run compact jar with custom JVM args and sample memory metrics.
# Usage:
#   powershell.exe -NoProfile -ExecutionPolicy Bypass -File tools/perf-exp.ps1 `
#       -Java 'D:\JDKs\Bellsoft\jdk-27.0.1.0.3\bin\java.exe' `
#       -Jcmd 'D:\JDKs\Bellsoft\jdk-27.0.1.0.3\bin\jcmd.exe' `
#       -Jar 'C:\Package\EasyShell\1.2.8\EasyShell\app\easyshell-1.2.8_clip_compact.jar' `
#       -JavafxDir 'C:\Package\EasyShell\1.2.8\EasyShell\app\javafx' `
#       -ExtraArgs '-XX:+UseZGC' -Label 'baseline' -Seconds 12

param(
    [Parameter(Mandatory = $true)][string]$Java,
    [Parameter(Mandatory = $true)][string]$Jcmd,
    [Parameter(Mandatory = $true)][string]$Jar,
    [Parameter(Mandatory = $true)][string]$JavafxDir,
    [string]$ExtraArgs = '',
    [string]$Label = 'exp',
    [int]$Seconds = 12
)

$ErrorActionPreference = 'Stop'
# Allow passing extra args via env var to avoid PowerShell parsing of leading '-' values
if ($env:PERF_EXTRA_ARGS) { $ExtraArgs = $env:PERF_EXTRA_ARGS }
Get-Process -Name EasyShell -ErrorAction SilentlyContinue | Stop-Process -Force -ErrorAction SilentlyContinue

# Base args mirror EasyShell.cfg (prod). ExtraArgs appended so experiments can override/add.
$base = @(
    '-Xss256k', '-Xmx2G', '-Xshare:off', '-XX:SoftMaxHeapSize=512m',
    '-XX:CompileThreshold=1000', '-XX:MinHeapFreeRatio=20', '-XX:MaxHeapFreeRatio=40',
    '-XX:MinMetaspaceFreeRatio=20', '-XX:MaxMetaspaceFreeRatio=40',
    '-XX:+UseStringDeduplication', '-XX:-UseLargePages', '-XX:ActiveProcessorCount=1',
    '-XX:TieredStopAtLevel=1', '-XX:+HeapDumpOnOutOfMemoryError',
    '-XX:+UseDynamicNumberOfGCThreads', '-XX:-ShrinkHeapInSteps',
    '--enable-native-access=ALL-UNNAMED', '-Dlogger.console.level=off', '-Dapp.env=prod',
    '-XX:+UseZGC', '-XX:+ZUncommit', '-XX:+ZProactive', '-XX:ZUncommitDelay=1',
    "-Djava.library.path=$JavafxDir"
)
$extra = @()
if ($ExtraArgs.Trim()) { $extra = $ExtraArgs -split '\s+' }
$allArgs = $base + $extra + @('-jar', $Jar)

# java.exe with -jar is itself the app process (no launcher child for direct java)
$log = "tools/diag/exp_$Label.log"
$proc = Start-Process -FilePath $Java -ArgumentList $allArgs -PassThru -RedirectStandardError $log -RedirectStandardOutput "$log.out"
$appPid = $proc.Id
Start-Sleep -Seconds $Seconds

if ($proc.HasExited) {
    Write-Output "[$Label] process EXITED early. log:"
    Get-Content $log -Tail 20 -ErrorAction SilentlyContinue
    Get-Content "$log.out" -Tail 20 -ErrorAction SilentlyContinue
    exit 1
}

$p = Get-Process -Id $appPid
$wmi = Get-WmiObject Win32_PerfFormattedData_PerfProc_Process -Filter "IDProcess=$appPid"
$pws = [math]::Round($wmi.WorkingSetPrivate/1MB,2)
$priv = [math]::Round($p.PrivateMemorySize64/1MB,2)

$heap = (& $Jcmd $appPid GC.heap_info 2>$null) -join "`n"
$meta = (& $Jcmd $appPid VM.metaspace 2>$null) -join "`n"
$heapUsed = ''; $heapCap = ''
if ($heap -match 'used (\d+)M, capacity (\d+)M') { $heapUsed = $Matches[1]; $heapCap = $Matches[2] }
$metaUsed = ''; $classes = ''
if ($meta -match 'Metaspace\s+used (\d+)K') { $metaUsed = [math]::Round([int]$Matches[1]/1024,2) }
if ($meta -match '(\d+) classes:') { $classes = $Matches[1] }

$flags = (& $Jcmd $appPid VM.flags 2>$null) -join "`n"
$oop = if ($flags -match '-XX:\+UseCompressedOops') { 'ON' } elseif ($flags -match '-XX:-UseCompressedOops') { 'OFF' } else { '?' }

Write-Output "[$Label] PWS=$pws MB Private=$priv MB HeapUsed=$heapUsed M HeapCap=$heapCap M Meta=$metaUsed MB Classes=$classes Oops=$oop"

Stop-Process -Id $appPid -Force -ErrorAction SilentlyContinue
Start-Sleep -Milliseconds 300
Remove-Item $log, "$log.out" -Force -ErrorAction SilentlyContinue
