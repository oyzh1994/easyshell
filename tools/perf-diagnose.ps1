# EasyShell JVM memory diagnostic dump (Windows)
# Usage:
#   powershell.exe -NoProfile -ExecutionPolicy Bypass -File tools/perf-diagnose.ps1 `
#       -Exe 'C:\Package\EasyShell\1.2.8\EasyShell\EasyShell.exe' `
#       -Jcmd 'D:\JDKs\Bellsoft\jdk-27.0.1.0.3\bin\jcmd.exe' `
#       -OutDir '.\tools\diag'
# Starts the packaged app, waits for steady state, dumps multiple jcmd views to files.

param(
    [Parameter(Mandatory = $true)][string]$Exe,
    [Parameter(Mandatory = $true)][string]$Jcmd,
    [string]$OutDir = '.\tools\diag',
    [int]$WarmupSec = 10
)

$ErrorActionPreference = 'Stop'
if (-not (Test-Path $OutDir)) { New-Item -ItemType Directory -Path $OutDir | Out-Null }

$leftover = Get-Process -Name EasyShell -ErrorAction SilentlyContinue
if ($leftover) { throw "EasyShell already running: $($leftover.Id -join ',')" }

$launcher = Start-Process -FilePath $Exe -PassThru
$appPid = $null
for ($i = 0; $i -lt 100; $i++) {
    Start-Sleep -Milliseconds 100
    $child = Get-CimInstance Win32_Process -Filter "ParentProcessId=$($launcher.Id)" | Where-Object { $_.Name -like '*EasyShell*' }
    if ($child) { $appPid = $child.ProcessId; break }
}
if (-not $appPid) { Stop-Process -Id $launcher.Id -Force -ErrorAction SilentlyContinue; throw "Java child not found" }

Write-Output "appPid=$appPid warming up $WarmupSec s"
Start-Sleep -Seconds $WarmupSec

$views = @(
    @{ Name = 'flags';        Cmd = 'VM.flags' },
    @{ Name = 'system_props'; Cmd = 'VM.system_properties' },
    @{ Name = 'metaspace';    Cmd = 'VM.metaspace' },
    @{ Name = 'classloaders'; Cmd = 'VM.classloader_stats' },
    @{ Name = 'heap_info';    Cmd = 'GC.heap_info' },
    @{ Name = 'histogram';    Cmd = 'GC.class_histogram' },
    @{ Name = 'class_hier';   Cmd = 'VM.class_hierarchy' },
    @{ Name = 'native_mem';   Cmd = 'VM.native_memory summary' }
)

foreach ($v in $views) {
    $out = & $Jcmd $appPid $v.Cmd 2>$null
    $path = Join-Path $OutDir "$($v.Name).txt"
    $out | Set-Content -Path $path -Encoding UTF8
    $lines = @($out).Count
    Write-Output "dumped $($v.Name): $lines lines -> $path"
}

# OS-level memory
$p = Get-Process -Id $appPid
$wmi = Get-WmiObject Win32_PerfFormattedData_PerfProc_Process -Filter "IDProcess=$appPid"
"PWS_MB=$([math]::Round($wmi.WorkingSetPrivate/1MB,2)) WS_MB=$([math]::Round($p.WorkingSet64/1MB,2)) Private_MB=$([math]::Round($p.PrivateMemorySize64/1MB,2))" | Set-Content -Path (Join-Path $OutDir 'os_mem.txt') -Encoding UTF8

Stop-Process -Id $launcher.Id -Force -ErrorAction SilentlyContinue
Start-Sleep -Milliseconds 500
Get-Process -Name EasyShell -ErrorAction SilentlyContinue | Stop-Process -Force -ErrorAction SilentlyContinue
Write-Output "DONE. OutDir=$OutDir"
