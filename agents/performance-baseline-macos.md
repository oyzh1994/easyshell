# 性能基准（macOS / 启动后 30 秒）

> 本文记录 EasyShell macOS 打包版的启动资源占用基准，作为该平台的回归基线。
> 基准方法对齐 Windows 版 `performance-baseline-windows.md`，但 **数值不可直接跨 OS 套用**（GC、渲染管线、内存计数口径不同）。
> 采样脚本：`tools/perf-baseline-macos.sh`；原始数据：`tools/perf-baseline-macos.md`（也完整嵌入本文第 7 节）。

## 1. 测试对象与环境

| 项 | 值 |
|---|---|
| 版本 | 1.2.8（`/Users/oyzh/Desktop/Package/EasyShell/EasyShell.app`，构建于 2026-12-23 16:17） |
| 程序 | `EasyShell.app/Contents/MacOS/EasyShell`（jpackage 打包，compact jar） |
| 主 jar | `Contents/app/easyshell-1.2.8_clip_compact.jar`（25,822,347 字节） |
| OS / 硬件 | macOS（Apple M4 Pro，16 核 GPU，3024×1964 Liquid Retina XDR） |
| JVM | OpenJDK 27.0.1（jpackage 内嵌 runtime，arm64） |
| jcmd（采样用） | `/Users/oyzh/Library/Java/JavaVirtualMachines/openjdk-27/Contents/Home/bin/jcmd`（外部 JDK 27，仅观测） |
| 更新提醒 | 关闭（默认 `versionCheckReminder=off`） |
| 应用参数状态 | 用户已调整背景图、性能模式、多彩图标等参数（与 12-21 旧包测试态不同） |

### JVM 参数（`Contents/app/EasyShell.cfg`）

与 `../resource/vmArgs.macos.txt` 完全一致，仅 `app.env=prod`（开发参数文件为 `dev`）、无 `-XX:+PrintFlagsFinal`；脚本已自动校验通过：

```
-Xss256k  -Xmx2G  -Xshare:off  -XX:SoftMaxHeapSize=512m
-XX:CompileThreshold=1000  -XX:MinHeapFreeRatio=20  -XX:MaxHeapFreeRatio=40
-XX:MinMetaspaceFreeRatio=20  -XX:MaxMetaspaceFreeRatio=40
-XX:+UseStringDeduplication  -XX:-UseLargePages  -XX:ActiveProcessorCount=1
-XX:TieredStopAtLevel=1  -XX:+HeapDumpOnOutOfMemoryError
-XX:+UseDynamicNumberOfGCThreads  -XX:-ShrinkHeapInSteps
--enable-native-access=ALL-UNNAMED  -Dlogger.console.level=off  -Dapp.env=prod
-XX:+UseG1GC
```

## 2. 指标口径与 Windows 映射

**进程模型差异**：Windows 的 jpackage 启动器会拉起一个同名 Java 子进程；macOS 的启动器进程**本身就是 JVM 进程**（`jcmd -l` 中同一 PID 加载 compact jar）。因此 macOS 直接采样启动器 PID 即为正确口径，无需寻找子进程。

**系统 `ps` 在此执行环境被禁止**（setuid 二进制不可执行），采样改用 macOS 原生 `libproc` 接口（`proc_pidinfo` + `proc_pid_rusage`），无需特权。

| 本文指标 | 来源 | 对应 Windows 指标 | 说明 |
|---|---|---|---|
| Footprint_MB | `rusage_info_v4.ri_phys_footprint` | PWS_MB（主指标） | Activity Monitor「内存」列，最接近任务管理器「内存」列 |
| RSS_MB | `proc_taskinfo.pti_resident_size` | WS_MB | 常驻物理内存，含共享页 |
| VSZ_MB | `proc_taskinfo.pti_virtual_size` | — | 虚拟地址空间（非提交量，Windows 无直接对应） |
| Threads | `proc_taskinfo.pti_threadnum` | Threads | 线程数 |
| CPU_s | `pti_total_user + pti_total_system` | CPU_s | **本环境存在系统性低估，仅供同平台参考，不可跨 OS 对比** |
| HeapUsed/Cap_MB | `jcmd <pid> GC.heap_info` | 同名 | G1GC 输出 `committed/used`（与 ZGC 格式不同，脚本已兼容） |
| Metaspace_MB | `jcmd <pid> VM.metaspace` | 同名 | `Metaspace used` |
| Classes | `jcmd <pid> VM.metaspace` | 同名 | `Total Usage - … N classes` 真实加载类数 |

## 3. 基准结果（30 秒，每 1 秒采样）

### 3.1 关键数值（Run 2，代表性运行）

| 指标 | 启动峰值 | 稳定值（第 6–30 秒） | 说明 |
|---|---:|---:|---|
| **Footprint（活动监视器内存）** | **301.55 MB**（第 2 秒） | **233.22 MB**（均值），末值 233.28 MB | 主指标 |
| RSS 常驻内存 | 264.45 MB | 264.31–264.38 MB | 平台完全平稳 |
| 堆 used / capacity | 40M / 42M（第 1 秒） | 37M / 47M | G1GC |
| Metaspace used | 32.69 MB | 32.69 MB | 与 Windows 33.02 MB 基本对齐 |
| 加载类数 | 6563 | 6563 | 与 Windows 6656 基本对齐 |
| 线程数 | 39 → 93 | 88–90 | |

### 3.2 时间曲线要点

- 第 1–2 秒启动期 Footprint 冲高至 301.55 MB（类批量加载 + 堆提交 + 原生库初始化）。
- 第 3 秒即回落到 ~233 MB 并完全稳定，无后续持续增长 → 判定无内存泄漏。

### 3.3 复现性（三次独立运行）

| 运行 | 峰值 Footprint | 稳定 Footprint（第 6–30 秒均值） | 末值 | RSS 末值 | Classes |
|---|---:|---:|---:|---:|---:|
| Run 1 | 285.63 MB | 217.63 MB | 217.66 MB | 228.94 MB | 6563 |
| Run 2（基线） | 301.55 MB | 233.22 MB | 233.28 MB | 264.38 MB | 6563 |
| Run 3 | 301.44 MB | 232.97 MB | 233.03 MB | 236.78 MB | 6560 |

Run 2 / Run 3 峰值差 0.11 MB、稳定均值差 0.25 MB，JVM 指标（Heap 37M/47M、Metaspace 32.68 MB、Classes 6563、Threads 88）完全一致；Run 1 偏低约 15.6 MB（Footprint）/ 35 MB（RSS），属 OS/渲染缓存层离群低值，故基线采用 Run 2 的 **233.22 MB**（保守值）。

## 4. 与旧包及 Windows 基线对照

| 指标（稳定态） | Windows 1.2.8（ZGC，12-23 包） | macOS 旧包（12-21，背景图/性能模式/多彩图标开） | macOS 新包（12-23，参数已调整） | 新包 vs 旧包 |
|---|---:|---:|---:|---:|
| 主指标（PWS / Footprint） | 67.41 MB | 338.89 MB | **233.22 MB** | **-105.67 MB（-31.2%）** |
| 峰值 | 82.99 MB | 531.70 MB | 301.55 MB | -230.15 MB（-43.3%） |
| 工作集（WS / RSS） | 128.95 MB | 298.2–316.19 MB | 264.31–264.38 MB | -34~52 MB |
| 堆 used / capacity | 64M / 64M | 27M / 45M | 37M / 47M | 基本持平 |
| Metaspace used | 33.02 MB | 41.29 MB | 32.69 MB | -8.60 MB |
| 加载类数 | 6656 | 7946 | 6563 | -1383 |
| 线程数 | 47–48 | 89–91 | 88–90 | -1~3 |

### 差异归因（开关对照 + NMT 实测）

1. **类加载优化落地**：旧包构建于 12-21，早于 `ba6e30d54`（延迟初始化驱动与版本检测）；新包加载类数 7946→6563（-1383），Metaspace 41.29→32.69 MB（-8.60 MB），与 Windows 6656 / 33.02 MB 已对齐。
2. **参数调整主要砍掉 native 驻留**：NMT 拆解显示新版 JVM tracked committed 为 140.9 MB（Java Heap 47 MB、GC 36.2 MB、Class 8.3 MB、Code 7.1 MB、Thread 5.9 MB、Symbol 6.2 MB），旧版为 152.7 MB，仅降 ~12 MB；而 Footprint 降 105.7 MB，说明约 90 MB 来自 JVM 未追踪的 native 驻留内存（背景图/渲染缓存等）。此前 G1 vs ZGC vs 软件渲染对照均在 330–335 MB 内，已排除 GC 与渲染管线选择为主因。
3. **与 Windows 的剩余 ~166 MB 差距**：两平台类数、Metaspace、堆均已接近，差距集中在 macOS 平台 native 驻留与 `phys_footprint` 计数口径（含更多映射/IOKit 页），且线程数多约 40。因此**必须沿用各平台自身基线**，不跨 OS 套用阈值。

## 5. 回归判定建议（仅针对本 macOS 基线）

- **稳定 Footprint > 250 MB**：需排查（基线 233 MB，留 ~17 MB 波动余量；注意单次可能低至 218 MB）。
- **峰值 Footprint 明显 > 330 MB**：检查启动期是否有类/驱动/背景图被提前加载。
- **加载类数 > 7000**：基线 6563，检查是否引入重依赖或恢复提前加载。
- **曲线末段持续上涨**：延长采样到 2–5 分钟确认泄漏。

## 6. 复刻步骤

1. 确认 `/Users/oyzh/Desktop/Package/EasyShell/EasyShell.app` 为最新打包版，且无残留 EasyShell 进程。
2. 确认外部 JDK 27 的 `jcmd` 可用（jpackage 内嵌 runtime 不带 jcmd）。
3. 执行采样脚本（默认 30 秒，自动校验 `EasyShell.cfg` 与 `../resource/vmArgs.macos.txt` 一致）：
   ```bash
   ./tools/perf-baseline-macos.sh \
     --app /Users/oyzh/Desktop/Package/EasyShell/EasyShell.app \
     --jcmd "$(/usr/libexec/java_home -v 27)/bin/jcmd" \
     --seconds 30 \
     --out ./tools/perf-baseline-macos.md
   ```
4. 脚本自动：校验 VM 参数 → 启动 → 每秒采 OS 指标 → 每 5 秒采 JVM 指标 → 写 Markdown 表格 → 清理进程。

## 7. 原始数据（Run 2，每秒采样，Markdown 表格）

列：Footprint_MB=活动监视器内存列（对应 Windows PWS），RSS_MB=常驻物理内存，VSZ_MB=虚拟地址空间，Threads=线程数，CPU_s=累计 CPU 时间（本环境低估，仅供参考）；HeapUsed/Cap_MB=G1 堆，Metaspace_MB=元空间 used，Classes=真实加载类数。JVM 列每 5 秒采一次，其余秒留空。

| sec | Footprint_MB | RSS_MB | VSZ_MB | Threads | CPU_s | HeapUsed_MB | HeapCap_MB | Metaspace_MB | Classes |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 1 | 154.63 | 236.2 | 481106.94 | 39 | 0.03 | 40 | 42 | 32.69 | 6563 |
| 2 | 301.55 | 264.33 | 481282.97 | 93 | 0.04 |  |  |  |  |
| 3 | 233.17 | 264.33 | 481282.97 | 93 | 0.04 |  |  |  |  |
| 4 | 233.3 | 264.45 | 481282.97 | 93 | 0.05 |  |  |  |  |
| 5 | 233.3 | 264.45 | 481282.97 | 93 | 0.05 | 37 | 47 | 32.69 | 6563 |
| 6 | 233.19 | 264.34 | 481281.33 | 90 | 0.05 |  |  |  |  |
| 7 | 233.22 | 264.31 | 481280.22 | 88 | 0.05 |  |  |  |  |
| 8 | 233.22 | 264.31 | 481280.22 | 88 | 0.05 |  |  |  |  |
| 9 | 233.22 | 264.31 | 481280.22 | 88 | 0.05 |  |  |  |  |
| 10 | 233.22 | 264.31 | 481280.22 | 88 | 0.05 | 37 | 47 | 32.69 | 6563 |
| 11 | 233.22 | 264.31 | 481280.22 | 88 | 0.05 |  |  |  |  |
| 12 | 233.22 | 264.31 | 481280.22 | 88 | 0.05 |  |  |  |  |
| 13 | 233.22 | 264.31 | 481280.22 | 88 | 0.05 |  |  |  |  |
| 14 | 233.22 | 264.31 | 481280.22 | 88 | 0.05 |  |  |  |  |
| 15 | 233.22 | 264.31 | 481280.22 | 88 | 0.05 | 37 | 47 | 32.69 | 6563 |
| 16 | 233.22 | 264.31 | 481280.22 | 88 | 0.05 |  |  |  |  |
| 17 | 233.22 | 264.31 | 481280.22 | 88 | 0.05 |  |  |  |  |
| 18 | 233.22 | 264.31 | 481280.22 | 88 | 0.05 |  |  |  |  |
| 19 | 233.22 | 264.31 | 481280.22 | 88 | 0.05 |  |  |  |  |
| 20 | 233.22 | 264.31 | 481280.22 | 88 | 0.05 | 37 | 47 | 32.69 | 6563 |
| 21 | 233.22 | 264.31 | 481280.22 | 88 | 0.05 |  |  |  |  |
| 22 | 233.22 | 264.31 | 481280.22 | 88 | 0.05 |  |  |  |  |
| 23 | 233.22 | 264.31 | 481280.22 | 88 | 0.05 |  |  |  |  |
| 24 | 233.22 | 264.31 | 481280.22 | 88 | 0.05 |  |  |  |  |
| 25 | 233.22 | 264.31 | 481280.22 | 88 | 0.05 | 37 | 47 | 32.69 | 6563 |
| 26 | 233.22 | 264.31 | 481280.22 | 88 | 0.05 |  |  |  |  |
| 27 | 233.22 | 264.31 | 481280.22 | 88 | 0.05 |  |  |  |  |
| 28 | 233.22 | 264.31 | 481280.22 | 88 | 0.05 |  |  |  |  |
| 29 | 233.22 | 264.31 | 481280.22 | 88 | 0.05 |  |  |  |  |
| 30 | 233.28 | 264.38 | 481280.23 | 88 | 0.05 | 37 | 47 | 32.69 | 6563 |

同一份数据另存于 `../tools/perf-baseline-macos.md`。
