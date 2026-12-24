# Compare GC algorithms at 12s. Rows: mode|label|extra args
param(
    [string]$Config = 'tools/diag/gc-matrix.txt',
    [int]$Seconds = 12
)
$ErrorActionPreference = 'Stop'
$java = 'D:\JDKs\Bellsoft\jdk-27.0.1.0.3\bin\java.exe'
$jcmd = 'D:\JDKs\Bellsoft\jdk-27.0.1.0.3\bin\jcmd.exe'
$jar = 'C:\Package\EasyShell\1.2.8\EasyShell\app\easyshell-1.2.8_clip_compact.jar'
$fx = 'C:\Package\EasyShell\1.2.8\EasyShell\app\javafx'
$common = @(
    '-Xss256k', '-Xmx2G', '-Xshare:off', '-XX:SoftMaxHeapSize=512m',
    '-XX:CompileThreshold=1000', '-XX:MinHeapFreeRatio=20', '-XX:MaxHeapFreeRatio=40',
    '-XX:MinMetaspaceFreeRatio=20', '-XX:MaxMetaspaceFreeRatio=40',
    '-XX:-UseStringDeduplication', '-XX:-UseLargePages', '-XX:ActiveProcessorCount=1',
    '-XX:TieredStopAtLevel=1', '-XX:+UseDynamicNumberOfGCThreads',
    '--enable-native-access=ALL-UNNAMED', '-Dlogger.console.level=off', '-Dapp.env=prod',
    "-Djava.library.path=$fx"
)
$gcArgs = @{
    'zgc' = @('-XX:+UseZGC', '-XX:+ZUncommit', '-XX:+ZProactive', '-XX:ZUncommitDelay=1', '-XX:-ShrinkHeapInSteps')
    'g1' = @('-XX:+UseG1GC', '-XX:-ShrinkHeapInSteps')
    'serial' = @('-XX:+UseSerialGC')
    'parallel' = @('-XX:+UseParallelGC')
    'shen' = @('-XX:+UseShenandoahGC')
}
$lines = Get-Content $Config | Where-Object { $_.Trim() -and -not $_.StartsWith('#') }
foreach ($line in $lines) {
    $parts = $line -split '\|', 3
    $mode = $parts[0].Trim()
    $label = $parts[1].Trim()
    $extraStr = if ($parts.Count -gt 2) { $parts[2].Trim() } else { '' }
    $extra = if ($extraStr) { $extraStr -split '\s+' } else { @() }
    Get-Process -Name java,EasyShell -ErrorAction SilentlyContinue | Stop-Process -Force -ErrorAction SilentlyContinue
    $all = $common + $gcArgs[$mode] + $extra + @('-jar', $jar)
    $proc = Start-Process -FilePath $java -ArgumentList $all -PassThru -RedirectStandardError 'tools/diag/gc.log' -RedirectStandardOutput 'tools/diag/gc.out'
    Start-Sleep -Seconds $Seconds
    if ($proc.HasExited) {
        Write-Output "[$label] EXITED: $((Get-Content 'tools/diag/gc.log' -Tail 2) -join ' ')"
        continue
    }
    $p = Get-Process -Id $proc.Id
    $wmi = Get-WmiObject Win32_PerfFormattedData_PerfProc_Process -Filter "IDProcess=$($proc.Id)"
    $pws = [math]::Round($wmi.WorkingSetPrivate / 1MB, 2)
    $priv = [math]::Round($p.PrivateMemorySize64 / 1MB, 2)
    $heap = (& $jcmd $proc.Id GC.heap_info 2>$null) -join "`n"
    $meta = (& $jcmd $proc.Id VM.metaspace 2>$null) -join "`n"
    $hu = ''; $hc = ''
    if ($heap -match 'used (\d+)M, capacity (\d+)M') { $hu = $Matches[1]; $hc = $Matches[2] }
    elseif ($heap -match 'used (\d+)M') { $hu = $Matches[1] }
    $mu = ''; $cl = ''
    if ($meta -match 'Metaspace\s+used (\d+)K') { $mu = [math]::Round([int]$Matches[1]/1024, 2) }
    if ($meta -match '(\d+) classes:') { $cl = $Matches[1] }
    $th = $p.Threads.Count
    Write-Output "[$label] PWS=$pws Priv=$priv Heap=$hu/$hc Meta=$mu Classes=$cl Threads=$th"
    Stop-Process -Id $proc.Id -Force -ErrorAction SilentlyContinue
}
Get-Process -Name java,EasyShell -ErrorAction SilentlyContinue | Stop-Process -Force -ErrorAction SilentlyContinue
Remove-Item 'tools/diag/gc.log', 'tools/diag/gc.out' -Force -ErrorAction SilentlyContinue
