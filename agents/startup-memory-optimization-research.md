# 启动内存优化调研报告（Metaspace / HeapCap / 类加载）

> 本文是对 Windows 1.2.8 打包版启动内存的系统性调研，目标是回答三个问题：
> 能否压缩 Metaspace、能否降低 HeapCap、能否减少类加载。
> 基准方法见 `performance-baseline-windows.md`，基线：稳定 PWS 67.41MB、Heap 66M/66M、Metaspace 34.39MB、加载类 6656。
> 调研用的实验脚本在 `tools/perf-*.ps1`，原始诊断数据在 `tools/diag/`。

## 0. 结论先行

| 目标 | 结论 | 最优手段 | 实测收益 | 是否建议落地 |
|---|---|---|---|---|
| 压缩 Metaspace | ⚠️ 数字可降但代价更大 | CDS（`-Xshare:auto`） | 私有 Metaspace 34.39→23.71MB（-10.7MB），但**工作集反升** | ❌ **不建议**（见 §2.2，任务管理器占用不降反升） |
| 降低 PWS | ✅ 小幅可行 | **关闭 StringDedup** | 70 → 67 MB（**-3MB**）、Private -5.5MB | **强烈建议**（纯优化，零风险） |
| 降低 HeapCap | ❌ 参数压不动 | 无 | Heap 稳定 66M=实际使用量 | 不建议（需砍功能/渲染缓冲） |
| 减少类加载 | ❌ 空间很小 | 无 | 6656 类中 JavaFX 2651 + JDK 2473 是固有成本 | 不建议（除非砍功能） |

**一句话**：真正安全且有效的只有一项——**关闭 `UseStringDeduplication`（降 PWS 3MB）**。CDS 虽能把 `jcmd` 里的私有 Metaspace 数字降 10.7MB，但归档页通过 mmap 进入进程并驻留，任务管理器看到的内存不降反升（见 §2.2），**已撤销该建议**。HeapCap 和类加载数已接近 JavaFX 应用下限，继续压缩的性价比很低。

> 修订说明（2026-12-23）：初版把 CDS 列为建议，是因为只看了 `jcmd` 的私有 Metaspace。用户实测发现开启 `-Xshare:auto` 后任务管理器占用更多，补采工作集后证实——CDS 降的是 jcmd 数字，任务管理器口径反而略升。结论已按实测修正。

---

## 1. 现状画像（jcmd / NMT 实测）

### 1.1 内存构成（NMT summary，稳定态 committed）

| 类别 | committed | 说明 |
|---|---:|---|
| Java Heap | 67.6 MB | ZGC 堆，used=capacity=66M，已无水分 |
| Metaspace (metadata) | 27.6 MB | 类元数据 |
| Class space | 8.1 MB | 压缩类指针空间 |
| Code (CodeCache) | 7.3 MB | JIT 代码（TieredStopAtLevel=1 已最小） |
| Symbol | 6.6 MB | 符号表，与类数/常量池相关 |
| GC | 4.6 MB | ZGC 元数据 |
| Internal | 2.6 MB | |
| String Deduplication | 0.9 MB | **去重表**，关闭可省 |
| Thread | 0.86 MB | 41 线程，栈预留 19.7M 但只提交 0.6M |

注意：NMT committed 总计 ~129MB，但任务管理器 PWS 只有 67MB——因为大量 committed 页未驻留或共享。**PWS 的主体就是 Java 堆的 66M。**

### 1.2 类加载构成（verbose:class + class_hierarchy）

启动期共加载 6656 类，全部集中在 0–2 秒（UI 初始化）：

| 来源 | 类数 | 说明 |
|---|---:|---|
| JavaFX（javafx.*/com.sun.javafx/glass/prism/scenario） | 2651 | UI 框架固有成本 |
| JDK（java.*/jdk.*/sun.*） | 2473 | 含 java.lang.invoke 311、classfile API 158、stream 120 |
| cn.oyzh（自家） | 752 | fx.plus 232、fx.gui 150、easyshell 237 等 |

- 无重复加载（duplicate=0）。
- 启动期加载了所有协议 Tab 类（ssh/sftp/s3/mongo/redis/jdbc/vnc/telnet/http）及 SVG Glyph，但单个类很小。
- 堆直方图 Top：`[I` int[] 9.21MB（JavaFX 软件渲染缓冲，与窗口像素数相关）、`[B` byte[] 5.61MB、`java.lang.Class` 1.29MB。

### 1.3 关键 JVM 事实

- **ZGC 在 JDK 27 下强制 `UseCompressedOops=false`**（ergonomic），G1 下为 true。这是 ZGC 固有限制，无法用 `-XX:+UseCompressedOops` 覆盖（参数被忽略）。
- 默认 CDS 归档 `classes.jsa` 用 `UseCompressedOops=1, UseCompactObjectHeaders=1` 创建，但 ZGC 下仍能映射并生效。
- `UseCompactObjectHeaders` 在 ZGC 下开启不改变 PWS/HeapCap（依赖压缩类指针，而 ZGC 关闭）。

---

## 2. 实验方法与数据

所有实验用外部 JDK 27 的 `java.exe` 直接启动 1.2.8 的 compact jar（`../tools/perf-exp.ps1` / `perf-matrix.ps1`），
基准参数完全复制 `EasyShell.cfg`，仅追加/覆盖被测参数。每轮独立进程，启动 12 秒后采样。
直接 java 与 jpackage 启动的内存特征一致（基线 PWS 69.7 vs 打包版 67.4，差异在启动器开销范围内）。

### 2.1 GC 与堆参数

| 方案 | PWS | Heap used/cap | 评价 |
|---|---:|---|---|
| baseline（ZGC + SoftMax512m） | 69.9 | 66/66 | 基准 |
| G1GC + 压缩指针 | 97.9 | — | ❌ 更差，G1 不 uncommit |
| SerialGC | 98.0 | — | ❌ 更差 |
| SoftMaxHeapSize=32m/48m/80m/128m | 68–71 | 40~66 波动 | ⚠️ 压不住，应用实际需要 66M |
| Xmx128m + SoftMax64m | 67.7 | 40/40 | 采样时点值，不可靠（见 2.4） |
| ZUncommitDelay=0 | 69.2 | 66/66 | 无改善 |

**结论**：HeapCap 66M 是应用真实需求，JVM 参数压不动。ZGC + ZUncommit 已经是最优 GC 配置。

### 2.2 CDS（❌ 已撤销：降 jcmd 数字，但任务管理器占用反升）

初版只采 PWS 与私有 Metaspace，误判 CDS 有效。用户实测发现 `-Xshare:auto` 后任务管理器占用更多，补采**工作集（WS）**后确认问题。`../tools/perf-cds-compare.ps1` 三轮对照：

| 方案 | PWS | 工作集 WS | Commit | 私有 Metaspace |
|---|---:|---:|---:|---:|
| `-Xshare:off`（当前配置） | 69.5–70.5 | 133.9–135.2 | 78.1–78.2 | 34.39 |
| `-Xshare:auto` | 69.9–70.1 | **135.2–136.5** | 76.3–77.0 | **23.71** |

- 私有 Metaspace 确实降 10.7MB（`jcmd VM.metaspace` 口径），Commit 降约 1–1.7MB。
- 但**工作集 WS 反升约 1–2MB**——CDS 归档页（`classes.jsa`，几十 MB）通过 mmap 映射进进程，访问后驻留物理内存，计入工作集。任务管理器"内存"列即工作集口径，因此看起来占用更多。
- PWS 基本持平（噪音内）。

**机制**：CDS 把类元数据从"每进程私有的 Metaspace"改为"映射到共享归档的只读页"。`jcmd` 的私有 Metaspace 因此变小，但归档页仍要映射并驻留，**单实例应用没有第二个 JVM 分摊这些"共享"页，收益为零，纯粹多一次映射**。

**结论**：撤销 CDS 建议，保持 `-Xshare:off`。这条对"降 Metaspace 数字"成立，对"降任务管理器占用"是反效果——`jcmd` 私有 Metaspace 下降 ≠ 进程实际占用下降，与 §2.4 的口径教训一致。

> 附注：`-Xshare:auto` 下 `VM.metaspace` 的 classes 行不再输出（归档类不计入私有统计），这也是数字"变好看"的部分原因。

### 2.3 StringDedup（最有效的 PWS 手段）

| 方案（3 轮） | PWS | Private | 
|---|---:|---:|
| baseline（`+UseStringDeduplication`） | 69.7–70.1 | 78.5–79.2 |
| **`-XX:-UseStringDeduplication`** | **66.5–67.2** | **72.5–73.9** |

三轮稳定：PWS -3MB、Private -5.5MB。

**原因**：StringDedup 是 G1 时代的优化，在 ZGC 下维护去重表（NMT 显示 0.9MB）+ 后台线程，但 ZGC 的对象移动特性让去重收益极低，净亏损。关闭是纯优化，不影响功能。

### 2.4 其他参数（无收益或有风险）

| 方案 | PWS | 备注 |
|---|---:|---|
| UseCompactObjectHeaders | 69.8 | ZGC 下无效 |
| MaxMetaspaceSize=48/64m | 69.0–69.9 | Metaspace 实际只用 34M，限制不生效 |
| ReservedCodeCacheSize=16/32m | 69.7–70.3 | 无变化（CodeCache 实际提交 7.3M） |
| **TieredStopAtLevel=0** | 65.4 | PWS 最低但 **Heap 涨到 100/130M**（解释执行产生更多对象），❌ 有风险 |
| AlwaysPreTouch | 69.7 | 无变化 |
| prism.cacheimages/cachefonts/maxTexture/dirtyopts 等 | 67–68 | 噪音级，无实质收益 |
| AlwaysPreTouch / -Xms16m/32m | 69–70 | 无变化 |

**关于采样时点的坑**：单个进程内连续观察 PWS 与 HeapCap 发现，HeapCap 会因 GC 时机在 40~66M 间波动，而 PWS 稳定在 69MB。所以"某次采样 HeapCap=40M"不代表可持续状态，不能据此调参。

---

## 3. 落地建议

### 3.1 已落地改动（2026-12-23）

**按 GC 类型差异化配置 `UseStringDeduplication`**（ZGC 关、G1GC 开）：

| 文件 | 改动 | 生效值 |
|---|---|---|
| `../package/main.toml` | 注释掉 `-XX:+UseStringDeduplication`（打包基底） | ZGC 平台默认关闭 |
| `../resource/vmArgs.windows.txt` | 改为 `-XX:-UseStringDeduplication`（ZGC，显式关闭；该文件是整段复制到 IDEA 启动参数的，不加注释） | `false` |
| `../resource/vmArgs.linux.txt` | 同上，改为 `-XX:-UseStringDeduplication` | `false` |
| `../resource/vmArgs.macos.txt` | 保持 `-XX:+UseStringDeduplication`（G1GC，原样不动） | `true` |
| `package/macos_{dmg,pkg,image}.toml` | 显式加回 `-XX:+UseStringDeduplication` | macOS 打包版 G1GC 开启 |

- 打包要点：`Packer.pack()` 以 `main.toml` 为基底，平台 toml 经 `jPackageConfig.marge()` 做 `javaOptions.addAll()`（并集合并）。所以注释 main.toml 后必须在 macOS 平台 toml 显式加回，否则 macOS 打包版会丢失 StringDedup。
- 收益：Windows/Linux PWS -3MB、Private -5.5MB（ZGC 下去重表+后台线程净亏损）；macOS 保留 G1 去重的正向收益。
- `-Xshare:off` 保持不变（原建议改 auto 已撤销，见 §2.2）。

验证：用 `java @resource/vmArgs.<os>.txt -version` + `-XX:+PrintFlagsFinal` 确认 windows/linux 的 `UseStringDeduplication=false`、macos 为 `true`；TOML 经 `tomllib` 解析通过。

落地预期：Windows 稳定 PWS ≈ 64MB、Private ≈ 73MB；Metaspace 保持 34.4MB（真实占用，不追求 jcmd 数字变小）。

### 3.2 不建议的方向

- **压缩 HeapCap**：ZGC 下 66M 是应用真实需求；`TieredStopAtLevel=0` 虽降 PWS 但 Heap 翻倍，长期运行更差。
- **减少类加载**：6656 类中 JavaFX 2651 + JDK 2473 是 UI 框架固有成本。要减只能砍功能或换 UI 框架，成本远大于收益。
- **AppCDS/AOT 归档应用类**：理论上能进一步降 Metaspace，但 compact jar 用自定义 `LauncherClassLoader` 从 xz 解压加载类，与 AppCDS 的类加载时序不兼容，落地成本高、收益（对 PWS）有限。暂不建议。

### 3.3 落地后如何验证

按 `performance-baseline-windows.md` 的方法重跑 30 秒基准，对比：
- 稳定 PWS 应从 67.41MB 降到 ~64MB（关闭 stringdedup 的收益）
- **不要**去追求 Metaspace 数字降至 23.7MB——那需开 CDS，会让任务管理器工作集反升（§2.2）
- 确认无 OOM、无启动失败、启动时长无明显增加

---

## 4. 复刻方法

所有实验脚本在 `../tools`：

- `perf-exp.ps1`：单组参数实验，env `PERF_EXTRA_ARGS` 传额外 JVM 参数
- `perf-matrix.ps1` + `tools/diag/matrix*.txt`：批量参数矩阵
- `perf-diagnose.ps1`：多维度 jcmd 诊断快照（flags/metaspace/NMT/classloaders/histogram）
- `perf-corr.ps1`：单进程内 PWS 与 HeapCap 时间序列对照
- `perf-cds-compare.ps1`：CDS 开/关的多口径对照（PWS / 工作集 WS / Commit / Metaspace），用于验证 §2.2
- `perf-gc.ps1`：在不同 GC 算法（ZGC/G1/Serial/Parallel/Shenandoah）间切换对比（`../tools/diag/gc-matrix.txt`）
- `perf-baseline.ps1`：标准 30 秒基准（见基准文档）

原始诊断数据在 `../tools/diag`（class_hierarchy、histogram、verbose:class、NMT、参数矩阵配置）。

---

## 5. 二轮实测（2026-12-23，关闭 StringDedup 后）

以 `-XX:-UseStringDeduplication` + 当前生产配置为基线，重新跑参数矩阵（12 秒/30 秒，口径仍为 WMI `WorkingSetPrivate`，即任务管理器"内存"列）。单次波动约 ±1MB，只有多次可复现的才认。

### 5.1 GC 算法对比（均在同一基线参数下）

| 方案 | 稳定 PWS | 说明 |
|---|---:|---|
| **ZGC（现状）** | **~67MB** | 提交堆 66-68MB，最优 |
| G1GC | 94.5MB | 显著更差（G1 堆字段常驻/占用更高） |
| SerialGC | 97.7MB | 更差 |
| Shenandoah | 91.7MB | 更差 |
| ParallelGC | 127.8MB | 最差 |

结论：**不要换 GC**。ZGC 在 Windows/Linux 上的内存优势明显；即使把 `-Xmx/SoftMaxHeapSize` 压到 64m，G1/Serial 仍为 94-98MB。另注意 `-XX:-ZGenerational` 在 JDK 27 已不存在（JVM 拒绝启动）。

### 5.2 继续加 JVM 参数的复测（正确传参后）

| 参数 | PWS（12s/30s） | 结论 |
|---|---:|---|
| 基线 | 66.9 / 66.6 | - |
| `-Xmx64m -XX:SoftMaxHeapSize=64m` | 66.7 | 提交堆 68→44MB，但 **PWS 不降**；反而降低大查询安全余量，不建议 |
| `-Xmx48m -XX:SoftMaxHeapSize=48m` | 68.0 | 同上，且更危险 |
| `-XX:SoftMaxHeapSize=48m/64m` | 68.8 | 无收益 |
| `-XX:ReservedCodeCacheSize=16m` | 65.7 ~ 66.3 | 幅度 ≤1MB，与噪声同量级，暂不采纳 |
| `-XX:-TieredCompilation` | 66.2 | Metaspace 反升到 35.5MB，不采纳 |
| `-XX:-UseCompressedClassPointers` | 67.8 | 无收益 |
| `-XX:-UsePerfData` | 67.7 | 无收益 |
| `-XX:+UseCompactObjectHeaders` | 66.8 | 无收益（ZGC 无压缩指针） |
| `-XX:-ZProactive` / `ZCollectionInterval=1` | 67-68 | 无收益 |
| `-Dprism.allowhidpi=false` | 72.1（堆 78MB） | **明显变差** |
| `-Dglass.win.uiScale=1` | 66.7 | 无收益 |
| `-Dprism.order=sw` / `-Dprism.lcdtext=false` / `-Dprism.cachefonts=false` | 与基线持平 | 无收益 |

### 5.3 类/源码方向评估（未改动，均为低收益或高成本）

- 启动加载约 **6647-6675 类**：JavaFX 2651、JDK 2473、cn.oyzh 752。JavaFX 中 218 个是 `Button/Label/ScrollBar/SplitPane/TabPane/TextField/TreeView` 等实际用到控件的 Skin（及其内部类），已是主页/连接树最小集合；JDK 侧 `java.lang.classfile` 71 类全部来自 `jrt:/java.base`（详见 §6.1），应用代码无法直接控制。
- 堆直方图 live 27.6MB：`int[]` 9.2MB 是 JavaFX 软件渲染纹理缓冲（随窗口/场景像素尺寸增长，不可在不缩窗口的前提下消除）；CSS 解析对象约 2-3MB（1248 条 Rule / 3641 Selector），裁剪主题 CSS 风险高收益低。
- 协议 Tab 类（~30 个）在启动时被校验加载，但每个类极小（合计 <0.2MB），懒加载化收益可忽略。
- 结论：**没有发现新的安全、可复现的显著参数**；当前 ZGC + 关闭 StringDedup 已接近这套 JavaFX 应用在该 machine 的内存下限。

> 注意：这些实验结论基于 Windows + BellSoft JDK 27 + ZGC。macOS 用 G1GC（见 `vmArgs.macos.txt`），StringDedup 在 G1 下是有效优化，因此本次落地是**差异化配置**（ZGC 关、G1GC 开，见 §3.1），并未在 macOS 照搬关闭。macOS 的实际内存收益需在该平台另行实测。

---

## 6. 三轮深查（2026-12-23 下午，`java.lang.classfile` 与其余参数）

### 6.1 `java.lang.classfile` 到底是谁加载的

用户怀疑项目误用了 Class-File API，逐层验证结论：**不是项目代码，完全是 JDK 27 自身内部使用**。

证据链：

1. `../tools/diag/vclass.out` 中 `java.lang.classfile.*` 共 **71 个类**，来源全部为 `jrt:/java.base`，分布在 0.138s–1.674s。
2. 首次触发（0.138s）：`java.lang.invoke.LambdaForm$BasicType` 初始化时引用 `java.lang.classfile.TypeKind`（JDK 27 `java.base/java/lang/invoke/LambdaForm.java:28,146-151`），**早于任何应用类加载**。
3. 后续批次（0.6s–1.7s）：`java.lang.invoke.InnerClassLambdaMetafactory`（`InnerClassLambdaMetafactory.java:310` 用 `ClassFile.of().build(...)` 生成 lambda 代理类）、`GenerateJLIClassesHelper`、`StringConcatFactory`、`MethodHandleProxies` 均改用 Class-File API 生成隐藏类。每次应用或 JavaFX 新建一个 lambda / 字符串拼接类，就会带出一批 `java.lang.classfile.*` 与 `jdk.internal.classfile.impl.*`。
4. 源码与字节码全扫描：easyshell `../src/main/java` 及 compact jar 缓存中 **541 个 jar 的全部 class 字节码**，引用 `java/lang/classfile` 或 `jdk/internal/classfile` 的数量为 **0**。
5. JDK 27 没有提供关闭该内部实现的开关（`InnerClassLambdaMetafactory` 只有 `jdk.internal.lambda.disableEagerInitialization`，实测对内存无影响，见 §6.2）。

结论：这 71 类（约 0.5MB Metaspace）是 JDK 27 的固有成本，除非换 JDK 版本或全项目去掉 lambda（且 `LambdaForm$BasicType` 那批仍无法避免），否则不可消除。§5.3 中早先「158 类」的估算有误，以此处实测 71 类为准。

### 6.2 第三轮参数实验（30 秒窗口 + ABAB 交错复测）

| 参数 | 观测 | 结论 |
|---|---|---|
| `-Dprism.maxvram=4M -Dprism.targetvram=2M` | PWS 64.8–65.0（基线 66.7–67.4）、Heap 68→44M、类 6675→6590、CPU 不变 | ❌ **严重陷阱**：`SWTexturePool` 的 `target()` 成为单次纹理/RT 纹理硬上限，超过 2MB 的分配返回 `null`，SW 渲染管线与特效类干脆没加载，窗口**整块白屏**（见 `../tools/diag/shot_vram4_30s.png`，对照 `shot_base.png` / `shot_vram8.png`）。省下的 2MB 是「把画面画没了」，绝不能采纳 |
| `-Dprism.maxvram=8M -Dprism.targetvram=4M` | PWS 67.9、类 6675 | 渲染正常，无收益 |
| `-Dprism.disableRegionCaching=true` / `-Dprism.dirtyopts=false` | 67.7 / 68.2 | 无收益甚至变差 |
| `-XX:InitialCodeCacheSize=4m -XX:ReservedCodeCacheSize=16m` | 首轮 66.1–66.7，ABAB 复测 66.68 vs 基线 66.73/66.76 | 噪声级，不采纳 |
| `-XX:ZAllocationSpikeTolerance=1.0` | 复测 66.83 vs 基线 66.73/66.76 | 噪声级，不采纳 |
| `-XX:SoftRefLRUPolicyMSPerMB=0` | 67.62 | 更差 |
| `-XX:MetaspaceSize=8m/16m` | 67.0–67.6 | 无收益（真实用量 34.4MB，初始阈值无关） |
| `-Djava.awt.headless=true` / `-Djdk.internal.lambda.disableEagerInitialization=true` / `-Djava.util.concurrent.ForkJoinPool.common.parallelism=0` | 首轮看似 -1.5MB，ABAB 交错复测与基线持平 | 噪声，不采纳 |
| `-XX:+DisableAttachMechanism` | jcmd 无法连接 | 失去诊断能力，不采纳 |
| `-Djavafx.embed.singleThread=true` | 66.58 | 改变 JavaFX 线程模型有风险，收益在噪声内，不采纳 |

### 6.3 模块维度核查

`vclass.out` 显示启动期只加载 11 个 JDK 模块（java.base 1969、java.xml 133、java.management 32、java.logging 29、java.sql 16、jdk.management 12、java.desktop 7、jdk.localedata 4、jdk.management.jfr 3、java.scripting 1、jdk.jfr 1），`--limit-modules` 无法裁掉其中任何一个（FXML 解析依赖 java.xml，数据库/日志/JMX 分别为业务和诊断所需）。

### 6.4 总结

三轮穷举后：**`-XX:-UseStringDeduplication`（ZGC 平台）仍是唯一可复现、无害且已落地的内存优化**；其余 JVM / JavaFX / JDK 内部参数均未找到新的安全收益。特别记录 `-Dprism.maxvram` 的白屏陷阱，避免后续被「PWS 降 2MB」的假数据误导。
