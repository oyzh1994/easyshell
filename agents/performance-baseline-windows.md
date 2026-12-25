# 性能基准（Windows / 启动后 30 秒）

> 本文记录 EasyShell Windows 打包版的启动资源占用基准，作为后续版本回归对比的基线。
> macOS / Linux 需在对应机器用同一方法另测，勿套用本文数值。
> 采样脚本：`../tools/perf-baseline.ps1`；原始数据（Markdown 表格）：`tools/perf-baseline-windows.md`（也完整嵌入本文第 6 节）。

## 1. 测试对象与环境

| 项 | 值 |
|---|---|
| 版本 | 1.2.8 |
| 程序 | `C:\Package\EasyShell\1.2.8\EasyShell\EasyShell.exe`（jpackage 打包，compact jar） |
| 主 jar | `app/easyshell-1.2.8_clip_compact.jar`（26,152,385 字节） |
| OS | Windows（win32，本机） |
| JVM | OpenJDK 64-Bit Server VM 27.0.1.0.3+5（jpackage 内嵌 runtime） |
| jcmd（采样用） | `D:\JDKs\Bellsoft\jdk-27.0.1.0.3\bin\jcmd.exe`（外部 JDK，仅观测，不参与运行） |
| 更新提醒 | 关闭（默认 `versionCheckReminder=off`；开启会因 HttpClient/TLS 多加载类而抬高启动期占用） |
| 更新检查状态 | 已做延迟处理 |

### JVM 参数（`app/EasyShell.cfg`，与 `../resource/vmArgs.windows.txt` 一致，仅 `app.env=prod`、少 `-XX:+PrintFlagsFinal`）

```
-Xss256k  -Xmx2G  -Xshare:off  -XX:SoftMaxHeapSize=512m
-XX:CompileThreshold=1000  -XX:MinHeapFreeRatio=20  -XX:MaxHeapFreeRatio=40
-XX:MinMetaspaceFreeRatio=20  -XX:MaxMetaspaceFreeRatio=40
-XX:+UseStringDeduplication  -XX:-UseLargePages  -XX:ActiveProcessorCount=1
-XX:TieredStopAtLevel=1  -XX:+HeapDumpOnOutOfMemoryError
-XX:+UseDynamicNumberOfGCThreads  -XX:-ShrinkHeapInSteps
--enable-native-access=ALL-UNNAMED  -Dlogger.console.level=off  -Dapp.env=prod
-XX:+UseZGC  -XX:+ZUncommit  -XX:+ZProactive  -XX:ZUncommitDelay=1
```

## 2. 指标口径（务必对齐，否则数值不可比）

| 指标 | 来源 | 说明 |
|---|---|---|
| PWS_MB | WMI `Win32_PerfFormattedData_PerfProc_Process.WorkingSetPrivate` | **任务管理器“内存”列**，基准主指标 |
| WS_MB | `Process.WorkingSet64` | 工作集（含共享页） |
| Private_MB | `Process.PrivateMemorySize64` | 提交大小 / 私有字节 |
| Threads | `Process.Threads.Count` | 线程数 |
| CPU_s | `Process.CPU` | 进程累计 CPU 时间（秒） |
| HeapUsed/Cap_MB | `jcmd <pid> GC.heap_info` | ZGC 堆 used / capacity |
| Metaspace_MB | `jcmd <pid> VM.metaspace` 的 `Metaspace used` | 约 33MB |
| Classes | `jcmd <pid> VM.metaspace` 的 `Total Usage - … N classes` | **真实加载类数**（非 class_histogram 行数） |

**采样对象**：jpackage 启动器拉起的**真正 Java 应用子进程**（与启动器同名、ParentProcessId = 启动器）。直接采启动器只会读到 ~8MB 的壳进程，是错误口径。

## 3. 基准结果（30 秒，每 1 秒采样）

### 3.1 关键数值

| 指标 | 启动峰值 | 稳定值（第 6–30 秒） | 说明 |
|---|---:|---:|---|
| **PWS（任务管理器内存）** | **82.99 MB**（第 1 秒） | **67.41 MB** | 主基准：稳定约 67 MB |
| 工作集 WS | 205.91 MB | 128.9 MB | 含共享页 |
| 私有内存 Private | 89.20 MB | 75.1 MB | 提交大小 |
| 堆 used / capacity | 126M / 210M（第1秒） | 64M / 64M | ZGC + ZUncommit 回收 |
| Metaspace used | — | 33.02 MB | 稳定 |
| 加载类数 | — | 6656 | 稳定 |
| 线程数 | 45→48 | 47–48 | 稳定 |
| 累计 CPU 时间 | — | 2.25 s（30 秒末） | 启动期消耗 |

### 3.2 时间曲线要点

- 第 1 秒 PWS 冲到 ~83 MB：启动期类批量加载、堆快速提交到 126M/210M。
- 第 4–6 秒开始回落：GC + ZUncommit 把堆压回 64M/64M，PWS 降到 ~67 MB。
- 第 8 秒起完全稳定：PWS 67.3–67.5 MB，工作集 128.8 MB，无持续增长 → 判定无内存泄漏。

### 3.3 复现性（两次独立运行对照）

| 运行 | 峰值 PWS | 稳定 PWS |
|---|---:|---:|
| Run 1（30 秒） | 82.99 MB | 67.41 MB |
| Run 2（12 秒） | 82.93 MB | 67.82 MB |
| 偏差 | 0.06 MB | 0.41 MB |

结论：峰值与稳定值均可复现，波动 < 0.5 MB。

## 4. 回归判定建议

后续版本发布前按本文方法跑 30 秒，与基线对比：

- **稳定 PWS > 70 MB**：需排查（基线 67 MB，留 ~3 MB 波动余量）。
- **峰值 PWS 明显 > 85 MB**：检查是否有类被提前加载（参考 1.2.7 驱动提前加载多 1600 类 / 16MB 事故）。
- **加载类数显著 > 7000**：检查启动期是否引入重依赖或提前加载。
- **曲线末段仍持续上涨**：疑似泄漏，延长采样到 2–5 分钟确认。

## 5. 复刻步骤（1:1，供本机及 macOS/Linux 参考）

### Windows（本次方法）

1. 确认被测目录无残留进程：`Get-Process -Name EasyShell`（有则先关闭）。
2. 确认 jcmd 可用（任意 JDK 27 的 `bin/jcmd.exe` 即可，仅观测用）；
   采打包版须用外部 JDK 的 jcmd，jpackage 内嵌 runtime 不带 jcmd。
3. 执行脚本（按实际路径替换参数）：
   ```powershell
   powershell.exe -NoProfile -ExecutionPolicy Bypass -File tools/perf-baseline.ps1 `
     -Exe 'C:\Package\EasyShell\<版本>\EasyShell\EasyShell.exe' `
     -Jcmd '<JDK>\bin\jcmd.exe' `
     -Seconds 30 `
     -OutMd '.\tools\perf-baseline-windows.md'
   ```
4. 脚本自动：启动 → 找 Java 子进程 → 每秒采 OS 指标 → 每 5 秒采 JVM 指标 → 写 Markdown 表格 → 结束清理进程。
5. 直接阅读产出的 md 表格，取 PWS 峰值 / 第 6–30 秒均值 / 末值，与本文第 3 节对照。

### macOS / Linux

本文数值不适用（渲染管线、 JVM、内存计数口径不同）。在对应机器按同思路复刻：

- 启动打包版（macOS `.app` / Linux 可执行），找到真正的 Java 子进程（非启动器壳）。
- OS 指标：macOS 用 `ps -o rss,rss=,vsz` 或 `vmmstat`；Linux 用 `/proc/<pid>/status` 的 `VmRSS`（对应 PWS 口径）。
- JVM 指标：同版本 `jcmd <pid> GC.heap_info` / `VM.metaspace`。
- 同样每秒采样 30 秒，记录峰值 / 稳定值 / 类数 / 堆 / Metaspace，另建 `performance-baseline-macos.md`、`performance-baseline-linux.md`。

## 6. 原始数据（每秒采样，Markdown 表格）

列：PWS_MB=任务管理器内存列，WS_MB=工作集，Private_MB=私有内存，Threads=线程数，CPU_s=累计 CPU 时间；
HeapUsed/Cap_MB=ZGC 堆 used/capacity，Metaspace_MB=元空间 used，Classes=真实加载类数。
JVM 列（后 4 列）每 5 秒采一次，其余秒留空。

| sec | PWS_MB | WS_MB | Private_MB | Threads | CPU_s | HeapUsed_MB | HeapCap_MB | Metaspace_MB | Classes |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 1 | 82.99 | 186.06 | 75.05 | 45 | 2.05 | 126 | 210 | 33.02 | 6656 |
| 2 | 82.99 | 205.91 | 89.2 | 48 | 2.06 |  |  |  |  |
| 3 | 77.48 | 205.39 | 89.11 | 48 | 2.09 |  |  |  |  |
| 4 | 68.89 | 195.7 | 76.62 | 48 | 2.09 |  |  |  |  |
| 5 | 68.89 | 162.74 | 76.54 | 48 | 2.11 | 62 | 96 | 33.02 | 6656 |
| 6 | 67.31 | 145.52 | 75.05 | 48 | 2.14 |  |  |  |  |
| 7 | 67.31 | 143.52 | 75.04 | 48 | 2.16 |  |  |  |  |
| 8 | 67.31 | 128.79 | 75.01 | 48 | 2.17 |  |  |  |  |
| 9 | 67.31 | 128.79 | 75.01 | 48 | 2.17 |  |  |  |  |
| 10 | 67.31 | 128.79 | 75.01 | 48 | 2.17 | 62 | 62 | 33.02 | 6656 |
| 11 | 67.31 | 128.79 | 75.01 | 48 | 2.17 |  |  |  |  |
| 12 | 67.31 | 128.79 | 75.01 | 48 | 2.19 |  |  |  |  |
| 13 | 67.31 | 128.79 | 75.01 | 48 | 2.19 |  |  |  |  |
| 14 | 67.46 | 128.95 | 75.15 | 48 | 2.19 |  |  |  |  |
| 15 | 67.46 | 128.95 | 75.15 | 48 | 2.19 | 64 | 64 | 33.02 | 6656 |
| 16 | 67.46 | 128.95 | 75.15 | 48 | 2.19 |  |  |  |  |
| 17 | 67.46 | 128.95 | 75.15 | 48 | 2.19 |  |  |  |  |
| 18 | 67.46 | 128.95 | 75.15 | 48 | 2.19 |  |  |  |  |
| 19 | 67.46 | 128.95 | 75.15 | 48 | 2.19 |  |  |  |  |
| 20 | 67.46 | 128.95 | 75.15 | 48 | 2.19 | 64 | 64 | 33.02 | 6656 |
| 21 | 67.46 | 128.95 | 75.15 | 48 | 2.2 |  |  |  |  |
| 22 | 67.46 | 128.95 | 75.15 | 48 | 2.2 |  |  |  |  |
| 23 | 67.46 | 128.95 | 75.15 | 48 | 2.22 |  |  |  |  |
| 24 | 67.46 | 128.95 | 75.15 | 48 | 2.22 |  |  |  |  |
| 25 | 67.46 | 128.95 | 75.15 | 48 | 2.22 | 64 | 64 | 33.02 | 6656 |
| 26 | 67.46 | 128.95 | 75.15 | 48 | 2.22 |  |  |  |  |
| 27 | 67.46 | 128.95 | 75.15 | 48 | 2.22 |  |  |  |  |
| 28 | 67.46 | 128.95 | 75.15 | 48 | 2.25 |  |  |  |  |
| 29 | 67.47 | 128.95 | 75.19 | 47 | 2.25 |  |  |  |  |
| 30 | 67.47 | 128.95 | 75.19 | 47 | 2.25 | 64 | 64 | 33.02 | 6656 |

同一份数据另存于 `../tools/perf-baseline-windows.md`，便于复刻脚本直接对照。
