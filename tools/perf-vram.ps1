# Focused repeatability test for Prism VRAM cache caps and code cache size.
param(
    [string]$Config = 'tools/diag/vram-matrix.txt',
    [int]$Seconds = 30
)

$ErrorActionPreference = 'Stop'
$java = 'D:\JDKs\Bellsoft\jdk-27.0.1.0.3\bin\java.exe'
$jcmd = 'D:\JDKs\Bellsoft\jdk-27.0.1.0.3\bin\jcmd.exe'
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

$lines = Get-Content $Config | Where-Object { $_.Trim() -and -not $_.StartsWith('#') }
foreach ($line in $lines) {
    $parts = $line -split '\|', 2
    $label = $parts[0].Trim()
    $extraStr = if ($parts.Count -gt 1) { $parts[1].Trim() } else { '' }
    $extra = if ($extraStr) { $extraStr -split '\s+' } else { @() }

    Get-Process -Name java,EasyShell -ErrorAction SilentlyContinue | Stop-Process -Force -ErrorAction SilentlyContinue
    $all = $base + $extra + @('-jar', $jar)
    $proc = Start-Process -FilePath $java -ArgumentList $all -PassThru -RedirectStandardError 'tools/diag/mx.log' -RedirectStandardOutput 'tools/diag/mx.out'
    Start-Sleep -Seconds $Seconds
    if ($proc.HasExited) {
        Write-Output "[$label] EXITED: $((Get-Content 'tools/diag/mx.log' -Tail 2) -join ' ')"
        continue
    }
    $p = Get-Process -Id $proc.Id
    $wmi = Get-WmiObject Win32_PerfFormattedData_PerfProc_Process -Filter "IDProcess=$($proc.Id)"
    $pws = [math]::Round($wmi.WorkingSetPrivate / 1MB, 2)
    $ws = [math]::Round($p.WorkingSet64 / 1MB, 2)
    $priv = [math]::Round($p.PrivateMemorySize64 / 1MB, 2)
    $cpu = [math]::Round($p.CPU, 2)
    $heap = (& $jcmd $proc.Id GC.heap_info 2>$null) -join "`n"
    $meta = (& $jcmd $proc.Id VM.metaspace 2>$null) -join "`n"
    $hu = ''; $hc = ''
    if ($heap -match 'used (\d+)M, capacity (\d+)M') { $hu = $Matches[1]; $hc = $Matches[2] }
    $mu = ''; $cl = ''
    if ($meta -match 'Metaspace\s+used (\d+)K') { $mu = [math]::Round([int]$Matches[1]/1024, 2) }
    if ($meta -match '(\d+) classes:') { $cl = $Matches[1] }
    Write-Output "[$label] PWS=$pws WS=$ws Priv=$priv Heap=$hu/$hc Meta=$mu Classes=$cl CPU=$cpu"
}
Get-Process -Name java,EasyShell -ErrorAction SilentlyContinue | Stop-Process -Force -ErrorAction SilentlyContinue
Remove-Item 'tools/diag/mx.log', 'tools/diag/mx.out' -Force -ErrorAction SilentlyContinue
