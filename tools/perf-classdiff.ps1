# Capture verbose class loads for two configurations and print the diff.
param(
    [string]$A = '',
    [string]$B = '-Dprism.maxvram=4M -Dprism.targetvram=2M',
    [int]$Seconds = 12
)

$ErrorActionPreference = 'Stop'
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
    "-Djava.library.path=$fx", '-Xlog:class+load=info'
)

function Capture([string]$label, [string]$extraStr) {
    Get-Process -Name java,EasyShell -ErrorAction SilentlyContinue | Stop-Process -Force -ErrorAction SilentlyContinue
    $extra = if ($extraStr) { $extraStr -split '\s+' } else { @() }
    $all = $base + $extra + @('-jar', $jar)
    $out = "tools/diag/cd_$label.out"
    $proc = Start-Process -FilePath $java -ArgumentList $all -PassThru -RedirectStandardError 'tools/diag/cd.err' -RedirectStandardOutput $out
    Start-Sleep -Seconds $Seconds
    if (-not $proc.HasExited) { Stop-Process -Id $proc.Id -Force }
    Get-Content $out | Where-Object { $_ -match 'class,load\]' } | ForEach-Object {
        if ($_ -match 'class,load\] (\S+) source: (\S+)') { "$($Matches[1]) :: $($Matches[2])" }
    } | Sort-Object -Unique | Set-Content "tools/diag/cd_$label.txt"
}

Capture 'base' $A
Capture 'b' $B
