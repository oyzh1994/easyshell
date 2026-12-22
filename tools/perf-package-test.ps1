# Test JVM options on a COPY of the packaged app (does not touch original).
param(
    [string]$SrcPkg = 'C:\Package\EasyShell\1.2.8\EasyShell',
    [string]$Jcmd = 'D:\JDKs\Bellsoft\jdk-27.0.1.0.3\bin\jcmd.exe',
    [string]$Mode = 'nodedup',
    [int]$Seconds = 18
)

$ErrorActionPreference = 'Stop'
Get-Process -Name EasyShell -ErrorAction SilentlyContinue | Stop-Process -Force -ErrorAction SilentlyContinue

$tmp = Join-Path $env:TEMP "es_pkg_$Mode"
if (Test-Path $tmp) { Remove-Item $tmp -Recurse -Force }
Copy-Item -Path $SrcPkg -Destination $tmp -Recurse -Force
$cfg = Join-Path $tmp 'app\EasyShell.cfg'
$exe = Join-Path $tmp 'EasyShell.exe'

$lines = Get-Content $cfg
$new = @()
foreach ($ln in $lines) {
    if ($ln -match '\+UseStringDeduplication' -and ($Mode -eq 'nodedup' -or $Mode -eq 'nodedup_cds')) {
        $new += 'java-options=-XX:-UseStringDeduplication'
    } elseif ($ln -match '\-Xshare:off' -and ($Mode -eq 'cds' -or $Mode -eq 'nodedup_cds')) {
        $new += 'java-options=-Xshare:auto'
    } else { $new += $ln }
}
$new | Set-Content $cfg -Encoding UTF8

$launcher = Start-Process -FilePath $exe -PassThru
$appPid = $null
for ($i = 0; $i -lt 150; $i++) {
    Start-Sleep -Milliseconds 100
    $c = Get-CimInstance Win32_Process -Filter "ParentProcessId=$($launcher.Id)" | Where-Object { $_.Name -like '*EasyShell*' }
    if ($c) {
        $pp = Get-Process -Id $c.ProcessId -ErrorAction SilentlyContinue
        if ($pp -and $pp.Threads.Count -gt 10) { $appPid = $c.ProcessId; break }
    }
}
if (-not $appPid) {
    Stop-Process -Id $launcher.Id -Force -ErrorAction SilentlyContinue
    throw "Java child with >20 threads not found"
}
Start-Sleep -Seconds $Seconds

$p = Get-Process -Id $appPid -ErrorAction SilentlyContinue
if (-not $p) { throw "app process exited during sampling" }
$wmi = Get-WmiObject Win32_PerfFormattedData_PerfProc_Process -Filter "IDProcess=$appPid"
$pws = [math]::Round($wmi.WorkingSetPrivate / 1MB, 2)
$priv = [math]::Round($p.PrivateMemorySize64 / 1MB, 2)
$ws = [math]::Round($p.WorkingSet64 / 1MB, 2)
$meta = (& $Jcmd $appPid VM.metaspace 2>$null) -join "`n"
$heap = (& $Jcmd $appPid GC.heap_info 2>$null) -join "`n"
$mu = ''; $cl = ''
if ($meta -match 'Metaspace\s+used (\d+)K') { $mu = [math]::Round([int]$Matches[1]/1024, 2) }
if ($meta -match '(\d+) classes:') { $cl = $Matches[1] }
$hu = ''; $hc = ''
if ($heap -match 'used (\d+)M, capacity (\d+)M') { $hu = $Matches[1]; $hc = $Matches[2] }
Write-Output "[$Mode] PWS=$pws Priv=$priv WS=$ws Heap=$hu/$hc Meta=$mu Classes=$cl Threads=$($p.Threads.Count)"

Stop-Process -Id $launcher.Id -Force -ErrorAction SilentlyContinue
Start-Sleep -Milliseconds 500
Get-Process -Name EasyShell -ErrorAction SilentlyContinue | Stop-Process -Force -ErrorAction SilentlyContinue
Remove-Item $tmp -Recurse -Force -ErrorAction SilentlyContinue
