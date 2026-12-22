# EasyShell startup performance baseline sampler (Windows)
# Usage:
#   powershell.exe -NoProfile -ExecutionPolicy Bypass -File tools/perf-baseline.ps1 `
#       -Exe 'C:\Package\EasyShell\1.2.8\EasyShell\EasyShell.exe' `
#       -Jcmd 'D:\JDKs\Bellsoft\jdk-27.0.1.0.3\bin\jcmd.exe' `
#       -Seconds 30 -OutMd '.\perf-baseline-windows.md'
#
# Target: the REAL Java child process spawned by the jpackage launcher (same name as launcher).
# Metrics: PWS = Task Manager "Memory" column = WMI WorkingSetPrivate; WS = WorkingSet64; Private = PrivateMemorySize64.
# One Markdown table row per second; JVM metrics (heap/metaspace/classes) every 5 seconds to limit jcmd attach overhead.

param(
    [Parameter(Mandatory = $true)][string]$Exe,
    [Parameter(Mandatory = $true)][string]$Jcmd,
    [int]$Seconds = 30,
    [string]$OutMd = '.\perf-baseline-windows.md'
)

$ErrorActionPreference = 'Stop'

# Precondition: no leftover EasyShell process
$leftover = Get-Process -Name EasyShell -ErrorAction SilentlyContinue
if ($leftover) {
    throw "EasyShell already running (PID: $($leftover.Id -join ',')). Close it before sampling."
}

# Start jpackage launcher
$launcher = Start-Process -FilePath $Exe -PassThru

# Wait for the real Java child process (same name, ParentProcessId = launcher)
$appPid = $null
for ($i = 0; $i -lt 100; $i++) {
    Start-Sleep -Milliseconds 100
    $child = Get-CimInstance Win32_Process -Filter "ParentProcessId=$($launcher.Id)" | Where-Object { $_.Name -like '*EasyShell*' }
    if ($child) { $appPid = $child.ProcessId; break }
}
if (-not $appPid) {
    Stop-Process -Id $launcher.Id -Force -ErrorAction SilentlyContinue
    throw "Java child process not found. Aborting."
}

# Markdown table header
$header = '| sec | PWS_MB | WS_MB | Private_MB | Threads | CPU_s | HeapUsed_MB | HeapCap_MB | Metaspace_MB | Classes |'
$sep = '|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|'
Set-Content -Path $OutMd -Value @($header, $sep) -Encoding UTF8

$cpuPrev = 0.0
for ($sec = 1; $sec -le $Seconds; $sec++) {
    Start-Sleep -Seconds 1
    $proc = Get-Process -Id $appPid -ErrorAction SilentlyContinue
    if (-not $proc) { break }

    $wmi = Get-WmiObject Win32_PerfFormattedData_PerfProc_Process -Filter "IDProcess=$appPid"
    $pws = [math]::Round($wmi.WorkingSetPrivate / 1MB, 2)
    $ws = [math]::Round($proc.WorkingSet64 / 1MB, 2)
    $priv = [math]::Round($proc.PrivateMemorySize64 / 1MB, 2)
    $threads = $proc.Threads.Count
    $cpu = [math]::Round($proc.CPU, 2)
    $cpuDelta = [math]::Round($cpu - $cpuPrev, 2)
    $cpuPrev = $cpu

    # JVM metrics every 5 seconds (also at sec 1 as early baseline)
    $heapUsed = ''; $heapCap = ''; $meta = ''; $classes = ''
    if ($sec -eq 1 -or $sec % 5 -eq 0) {
        $heapOut = (& $Jcmd $appPid GC.heap_info 2>$null) -join "`n"
        if ($heapOut -match 'used (\d+)M, capacity (\d+)M') {
            $heapUsed = $Matches[1]; $heapCap = $Matches[2]
        }
        $metaOut = (& $Jcmd $appPid VM.metaspace 2>$null) -join "`n"
        # Metaspace used: "Metaspace        used 33737K, committed 34112K"
        if ($metaOut -match 'Metaspace\s+used (\d+)K') {
            $meta = [math]::Round([int]$Matches[1] / 1024, 2)
        }
        # Real loaded class count: "Total Usage - 169 loaders, 6627 classes:"
        if ($metaOut -match '(\d+) classes:') {
            $classes = $Matches[1]
        }
    }

    $line = "| $sec | $pws | $ws | $priv | $threads | $cpu | $heapUsed | $heapCap | $meta | $classes |"
    Add-Content -Path $OutMd -Value $line -Encoding UTF8
    Write-Output $line
}

# Cleanup test processes (launcher + all children)
Stop-Process -Id $launcher.Id -Force -ErrorAction SilentlyContinue
Start-Sleep -Milliseconds 500
Get-Process -Name EasyShell -ErrorAction SilentlyContinue | Stop-Process -Force -ErrorAction SilentlyContinue

Write-Output "DONE. Markdown: $OutMd"
