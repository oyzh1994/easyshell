# EasyShell 1.2.9 Windows 内存压降报告（SW 基准再降 ≥20% / D3D 基准再降 ≥20%）

> 日期：2026-12-30
> 状态：**未提交（working tree 改动）**，未执行 `git commit` / `git push`
> 测试包：`C:\Package\EasyShell\1.2.9\EasyShell_v1.2.9_windows_x64_build.zip`（2026-12-30 03:05:41 重新生成）

## 0. 作废说明（重要）

上一份同名报告中“把默认平衡模式 `mode=1` 从 `d3d,sw` 改为 `sw,d3d`（把项目已有 SW 兼容模式设为默认）”的方案已被否决并**全部撤销**：

- `fx-base` 已恢复 master 原状（`git status` 完全干净，零改动）；`fx-base` 内新增的 `FXUtilPrepareOrderTest.java` 已删除，本地 m2 的 `fx-plus-1.3.8.jar` 已用 master 源码重新 `install` 覆盖。
- 曾为排查顺手改过的 `base-store` 的 `JdbcStore` 大小写兼容补丁也已从仓库撤销（补丁备份在 `%TEMP%\easyshell-perf\reverted-backup\base-jdbcstore.patch`，与本次内存方案无关，是否单独修由你决定）。
- 本方案构建出的 compact 包内 `FXUtil` 已用字节码确认与 master 一致（`d3d,sw` 常量 2 处、`sw,d3d` 常量 1 处）；新包运行时 `VM.system_properties` 实测：
  - SW 基准（`graphicMode=2`）：`prism.order=sw,d3d`（且没有 `forceUploadingPainter` / `quantum.multithreaded=false`）。
  - 默认 D3D（`graphicMode` 缺省 = 1）：`prism.order=d3d,sw`、`prism.forceUploadingPainter=true`、`quantum.multithreaded=false`。
- **JVM 参数零改动**：`EasyShell.cfg` / `win_image.toml` 里的全部 JVM 参数保持原样（`ZGC`、`ZUncommitDelay=1`、`SoftMaxHeapSize=512m`、`Xmx2G`、`ActiveProcessorCount=1` 等均未动）。

## 1. 先验证“纯 JVM 参数/堆压缩”是否还有空间（归因对照）

在固定原包 SW 基准（`graphicMode=2`，`prism.order=sw,d3d`）上做开关实验：

- NMT 分解：启动稳定后 NMT committed 约 127.8MB，其中 Java Heap 占 66MB 且卡在峰值（`at peak`），Metaspace 约 35MB，malloc 峰值 37.5MB 已回落到 19.5MB。GC 后直方图存活对象总字节仅约 29MB。
- 但直接把堆调小/收紧（`-XX:SoftMaxHeapSize=40m` 改 `EasyShell.cfg` 生效）后，窗口内 OS Private 仍在约 81.7MB、PWS 约 72.8MB（基线 71.8MB）；`-Xmx64m` 更是在启动峰值直接触发 OOM 并写 `.hprof`（测试残留 `.hprof` 已全部清理）。说明 ZGC 半满页碎片让堆 committed 无法大幅退还，**单靠压堆降不下 PWS ≥20%**，你的判断是对的。

## 2. 真正的优化方案：启动峰值后定期工作集换页（CPU + 磁盘换内存）

机制：调用 Windows `SetProcessWorkingSetSize(GetCurrentProcess(), (SIZE_T)-1, (SIZE_T)-1)`，把进程冷内存页从物理内存工作集中驱逐：
- 干净的 DLL/映射页直接进入 standby（不占 PWS，命中后软缺页直接召回，几乎不耗磁盘）；
- 脏的私有堆页写入系统 pagefile（**消耗磁盘页文件空间**，需要时再缺页读回）。

这**不释放 Private 提交配额**，而是把页从物理 RAM 挪到 pagefile / standby，所以 Private 数字基本不变，**PWS（任务管理器“内存”列 = `WorkingSetPrivate`）和 WS（工作集）大幅下降**。这与“允许用部分 CPU + 部分磁盘空间换内存”完全一致。

### 代码改动（共 2 个仓库，均最小化）

1. `base` 仓库（`base-common`）：
   - 新增 `base-common/src/main/java/cn/oyzh/common/system/WinMemoryNative.java`：包私有类，使用 JDK 原生 FFM（同 `ImeNative` 写法，不新增 JNA 依赖；`EasyShell.cfg` 已带 `--enable-native-access=ALL-UNNAMED`）绑定 `kernel32.dll` 的 `GetCurrentProcess` 和 `SetProcessWorkingSetSize`，懒加载缓存 `MethodHandle`。
   - 修改 `base-common/src/main/java/cn/oyzh/common/system/SystemUtil.java`（+31 行）：
     - `trimWorkingSet()`：仅 Windows 执行，非 Windows 返回 `false`；异常兜底 `JulLog.debug` 并返回 `false`，绝不影响业务。
     - `trimWorkingSetInterval(int interval, int delay)`：复用现有 `TaskManager.startInterval(..., interval, delay)`，不新建线程池。
   - 新增定向测试 `SystemUtilTrimWorkingSetTest.java`（JUnit4，2 个用例）。
2. `easyshell` 仓库：
   - 修改 `src/main/java/cn/oyzh/easyshell/EasyShellApp.java`（+2 行）：仅在 `SystemUtil.isProd()` 生产分支的 `SystemUtil.gcInterval(60_000)` 后增加 `SystemUtil.trimWorkingSetInterval(5_000, 10_000);`（首次延迟 10s 跳过启动峰值与初始 3 次 GC，之后每 5s 一次）。开发态 JVM 不启用。
3. `fx-base` 仓库：**零改动**。

## 3. 官方基准脚本 ABBA 对照结果

工具：项目自带 `tools/perf-baseline.ps1`（`powershell.exe` 5.1 运行），每轮 30s、每秒采样，`PWS` 取 WMI `WorkingSetPrivate`（任务管理器内存列）。每轮使用全新隔离 home，从真实 `~/.easyshell/db` 复制，SW 组仅写入 camelCase `graphicMode=2`。测试期间无其他基准并行、无 Maven/xz 负载。

### 3.1 固定 SW 基准（`graphicMode=2` → `prism.order=sw,d3d`）

顺序：B1（原包）→ T1（新包）→ T2（新包）→ B2（原包）

| 组别 | 包 | last 8s PWS 均值 (MB) | 15–30s PWS 均值 (MB) | PWS 峰值 (MB) | 15–30s WS (MB) | 15–30s Private (MB) | 末次线程数 |
|---|---|---:|---:|---:|---:|---:|---:|
| B1 | 改动前 | 72.15 | 72.14 | 87.94 | 139.62 | 79.51 | 90 |
| T1 | 新包 | 4.30 | 4.87 | 80.19 | 16.98 | 80.20 | 91 |
| T2 | 新包 | 2.99 | 4.41 | 87.08 | 7.68 | 80.00 | 90 |
| B2 | 改动前 | 72.05 | 71.98 | 86.98 | 139.46 | 79.54 | 90 |
| **ABBA 均值** | **前 → 后** | **72.10 → 3.65** | **72.06 → 4.64** | **87.46 → 83.64** | **139.54 → 12.33** | **79.53 → 80.10** | — |
| **降幅** | | **-94.9%** | **-93.6%** | -4.4%（启动峰值保留） | **-91.2%** | +0.7%（基本不变） | — |

目标 ≥20%，SW 基线上实际下降 **94.9%（last 8s）/ 93.6%（15–30s）**，远超目标。附加 `exp-run.ps1` 独立 28s 采样（窗口 20–28s）在新包 SW 上测得 avg PWS 8.35MB（原包同方法 SW 基线 71.77 / 74.64MB），并确认 `prism.order=sw,d3d`。

逐秒轨迹（`sw-T1.md`）清楚显示：t=1–14s 与基线完全一致（t=9s 峰值 80.19MB，t=11–14s 为 71.4–72.6MB）；首次定期裁剪在 t≈15s 生效，PWS 从 71.41 直接降到 1.61MB，此后 1.5–12.9MB 之间小幅波动。

### 3.2 默认 D3D 基准（不改 `graphicMode`，`prism.order=d3d,sw`）

顺序：B1 → T1 → T2 → B2

| 组别 | 包 | last 8s PWS 均值 (MB) | 15–30s PWS 均值 (MB) | PWS 峰值 (MB) | 15–30s WS (MB) | 15–30s Private (MB) |
|---|---|---:|---:|---:|---:|---:|
| B1 | 改动前 | 198.38 | 198.36 | 211.42 | 291.63 | 249.82 |
| T1 | 新包 | 5.95 | 29.30 | 212.35 | 56.89 | 245.83 |
| T2 | 新包 | 3.07 | 4.39 | 213.46 | 5.99 | 250.64 |
| B2 | 改动前 | 198.04 | 197.99 | 213.12 | 282.06 | 249.65 |
| **ABBA 均值** | **前 → 后** | **198.21 → 4.51** | **198.18 → 16.85** | — | **286.85 → 31.44** | **249.74 → 248.24** |
| **降幅** | | **-97.7%** | **-91.5%** | 峰值不变 | **-89.0%** | -0.6% |

即：SW 和 D3D 两条基准**在各自渲染管线完全不变的前提下**都远超“再降 20%”的目标。

## 4. 代价与边界（如实说明）

1. **内存去了哪里（磁盘/pagefile 占用上升）**：SW 下 Private 提交仍约 80MB，但非驻留私有页（`Private - PWS`）从基线约 7.5MB 增加到约 76MB——也就是约 **65–70MB 的私有内存页被写入了 pagefile 换页文件**（另有部分干净 DLL 映射页退到 standby）。进程占用的物理内存大幅减少，磁盘 pagefile 上为其保留的 backing 增加约几十 MB（释放多少 RAM 就对应多压出多少页）。
2. **CPU 代价（实测很低）**：
   - SW `sw-T1` 官方逐秒累计 CPU：t=14s 为 10.41s，t=30s 为 10.72s，16 秒共增加 **0.31s**（约 1.2% 单核）；基线 `sw-B1` 同段从 10.70s 到 10.8s 也是相近量级。每 5s 一次系统调用本身为毫秒以下级开销。
   - 交互压力测试（连续 20 次改窗口尺寸）：新包 SW CPU 1.38–1.44s，基线 SW 1.58s，无额外 CPU 负担；UI `WM_NULL` 响应延迟空闲均值 <0.2ms、采样最大约 5.2ms。
3. **交互期间会临时回流、下一次周期自动再压回**：换页只移除当前工作集里的页，用户正在操作/缩放窗口时热点代码页和堆页会软缺页回流。因此 5s 间隔内 PWS 是锯齿状小幅波动（SW 空闲实测约 1.5–13MB），刚做完一轮窗口缩放后的瞬时 PWS 会回到几十 MB（例如 SW 20 次缩放后 3s 约 60–87MB），随后下一次 5s 定时裁剪会再次压回低位。Private 提交不会随回流持续上涨（各组稳定在 80MB 左右）。
4. **启动峰值不变**：首次延迟 10s（实测落在进程启动后约 15s），不影响启动速度，也避开了启动堆峰值 OOM 风险；代价是启动后前 15 秒内存占用与基线相同。
5. **Metaspace / 类数微小增量**：首次 FFM 调用加载约 200 个 `java.lang.foreign` 相关类，Metaspace 34.08MB → 34.71MB（+0.63MB），之后稳定不再增长；线程数与基线一致（90–91，未新增常驻线程池）。Java 堆 committed 在 66–70M 区间，与基线相当。
6. **平台范围**：仅 Windows 且仅生产运行分支启用；macOS / Linux 调用 `trimWorkingSet` 直接返回 `false`，也不会注册定时任务，不影响 macOS 基线。

## 5. 测试与门禁记录

- 定向单测：`mvn -o -pl base-common "-Dtest=SystemUtilTrimWorkingSetTest,OSUtilTest" test` → **3/3 通过**（其中裁剪测试 2 个用例在 Windows 真实调用返回 true）。
- 模块安装：`base-common`、`base-store`（清理后原始源码）、`fx-plus`（恢复后原始源码）均 `mvn -o -pl ... -am -DskipTests install` 通过。
- easyshell 打包：删除旧 fat jar 后 `mvn -o package -DskipTests` 通过；`mvn -o "-Dtest=Pack#win_image" test` 通过（Tests run: 1, Failures: 0, Time: 379.1s）。
- 代码门禁：`git diff --check` 在 `base`、`fx-base`、`easyshell` 均为 0 错误；文件均为 LF、UTF-8 无 BOM；无 `var`、无全限定符、无 `System.out/err`、无新增 i18n 文案；未新增 `.hprof` 等残留文件；所有测试包的 `EasyShell.cfg` 与真实用户 DB 已恢复原状；测试期间未留下运行中的 EasyShell 进程。
- 提交状态：所有改动均保留在工作区，未 commit、未 push。

## 6. 复测路径

- 原始基线包（改动前代码）：`%TEMP%\easyshell-perf\pkg-before\EasyShell\EasyShell.exe`
- 新包目录：`%TEMP%\easyshell-perf\pkg-opt\EasyShell\EasyShell.exe`
- 新包 zip：`C:\Package\EasyShell\1.2.9\EasyShell_v1.2.9_windows_x64_build.zip`
- 官方脚本逐秒数据与 JSON 汇总：`%TEMP%\easyshell-perf\official-abba\`（`sw-B1.md` … `d3d-B2.md`、`all-results.json`）
