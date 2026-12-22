# Compare CDS on/off across multiple OS memory metrics.
# Pure ASCII to avoid PowerShell 5.1 GBK parsing issues.
# Usage:
#   powershell.exe -NoProfile -ExecutionPolicy Bypass -File tools/perf-cds-compare.ps1 `
#       -ShareMode off -Seconds 15 -Label off_r1
param(
    [string]$ShareMode = 'off',
    [int]$Seconds = 15,
    [string]$Label = 'cds'
)
$ErrorActionPreference = 'Stop'
$java = 'D:\JDKs\Bellsoft\jdk-27.0.1.0.3\bin\java.exe'
$jcmd = 'D:\JDKs\Bellsoft\jdk-27.0.1.0.3\bin\jcmd.exe'
$jar = 'C:\Package\EasyShell\1.2.8\EasyShell\app\easyshell-1.2.8_clip_compact.jar'
$fx = 'C:\Package\EasyShell\1.2.8\EasyShell\app\javafx'
Get-Process -Name EasyShell,java -ErrorAction SilentlyContinue | Stop-Process -Force -ErrorAction SilentlyContinue
$shareArg = "-Xshare:$ShareMode"
$base = @(
    '-Xss256k', '-Xmx2G', $shareArg, '-XX:SoftMaxHeapSize=512m',
    '-XX:CompileThreshold=1000', '-XX:MinHeapFreeRatio=20', '-XX:MaxHeapFreeRatio=40',
    '-XX:MinMetaspaceFreeRatio=20', '-XX:MaxMetaspaceFreeRatio=40',
    '-XX:+UseStringDeduplication', '-XX:-UseLargePages', '-XX:ActiveProcessorCount=1',
    '-XX:TieredStopAtLevel=1', '-XX:+UseDynamicNumberOfGCThreads', '-XX:-ShrinkHeapInSteps',
    '--enable-native-access=ALL-UNNAMED', '-Dlogger.console.level=off', '-Dapp.env=prod',
    '-XX:+UseZGC', '-XX:+ZUncommit', '-XX:+ZProactive', '-XX:ZUncommitDelay=1',
    "-Djava.library.path=$fx", '-jar', $jar
)
$log = "tools/diag/cds_$Label.log"
$proc = Start-Process -FilePath $java -ArgumentList $base -PassThru -RedirectStandardError $log -RedirectStandardOutput "$log.out"
Start-Sleep -Seconds $Seconds
if ($proc.HasExited) {
    Write-Output "[$Label] EXITED early"
    Get-Content $log -Tail 10 -ErrorAction SilentlyContinue
    Get-Content "$log.out" -Tail 10 -ErrorAction SilentlyContinue
    exit 1
}
$p = Get-Process -Id $proc.Id
$wmi = Get-WmiObject Win32_PerfFormattedData_PerfProc_Process -Filter "IDProcess=$($proc.Id)"
$pws = [math]::Round($wmi.WorkingSetPrivate/1MB,2)
$ws = [math]::Round($p.WorkingSet64/1MB,2)
$priv = [math]::Round($p.PrivateMemorySize64/1MB,2)
$meta = (& $jcmd $proc.Id VM.metaspace 2>$null) -join "`n"
$metaUsed = ''; $classes = ''; $sharedKb = ''
if ($meta -match 'Metaspace\s+used (\d+)K') { $metaUsed = [math]::Round([int]$Matches[1]/1024,2) }
if ($meta -match '(\d+) classes:') { $classes = $Matches[1] }
if ($meta -match 'shared\s+class space.*') { $sharedKb = 'see VM.metaspace' }
Write-Output ("[{0}] Share={1} PWS={2} WS={3} Commit={4} Meta={5} Classes={6}" -f $Label,$ShareMode,$pws,$ws,$priv,$metaUsed,$classes)
Stop-Process -Id $proc.Id -Force -ErrorAction SilentlyContinue
Start-Sleep -Milliseconds 300
Get-Process -Name java,EasyShell -ErrorAction SilentlyContinue | Stop-Process -Force -ErrorAction SilentlyContinue
Remove-Item $log, "$log.out" -Force -ErrorAction SilentlyContinue
