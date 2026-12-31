---
name: easyshell-release
description: "EasyShell 正式版发版前检查与收尾流程。当用户要求「发版」「准备发布」「发布前检查」「同步更新日志/README/project.properties」或提到 package/正式版发布流程、EasyShellCoverTest 时使用：逐项核对版本号、版本类型、更新时间、changelog.json、pom/驱动版本、i18n 完整性、README，并运行资源覆盖测试。"
---

# EasyShell 正式版发版检查

仓库默认位于 `/Users/oyzh/IdeaProjects/oyzh/easyshell`；若用户指定其他仓库副本，先切换到该副本再检查。
发版清单以仓库内 `package/正式版发布流程` 为准，动手前先读取它，和本流程有差异时以用户最新要求为准。
本流程只做检查、修复和测试；未经用户明确允许，**不要 git commit / git push**。

## 检查清单

按顺序逐项执行，最终输出每项的状态（通过 / 已修复 / 需人工确认）与改动文件。

### 1. project.properties：版本号

文件 `src/main/resources/project.properties` 的 `project.version` 必须与 `pom.xml` 的 `<version>` 一致。

```bash
cd /Users/oyzh/IdeaProjects/oyzh/easyshell
grep -n "project.version" src/main/resources/project.properties
grep -n -m1 "<version>" pom.xml
```

### 2. project.properties：版本类型

发布版必须为 `project.type=release` 生效、`#project.type=build` 被注释；若发现仍是 build（开发态），改为 release 对应写法。

### 3. project.properties：更新时间

- `project.updateDate` 改为本次发布日期，格式与历史发布一致：**补零的 `YYYY-MM-DD`**（如 `2027-01-01`，不能写 `2027-1-1`）。
- 顺带留意 `project.copyright` 的年份是否需要跨年更新，不确定时在报告中提示用户确认。

### 4. changelog.json：同步最新更新日志

- 最新更新日志源文件为 `changes/<major.minor>/v<version>.md`（如 `changes/1.2/v1.2.9.md`）。
- 在 `src/main/resources/changelog.json` 末尾追加最新版本对象（历史条目按版本升序排列），字段：`version`（带 `v` 前缀）、`date`（与发布日一致，`YYYY-MM-DD`）、`features`、`bugfix`、`optimize`。
- 保持文件既有格式：4 空格缩进、LF 换行、无行尾空格；空 `bugfix` 写成：
  ```json
  "bugfix": [
  ],
  ```
- 条目文案默认照抄 md 的编号列表（去除 md 行尾的两个空格），保留 `1. ` 编号前缀。
- 用 Python `json.loads` 校验 JSON 合法性与总条目数，再跑 `git diff --check -- src/main/resources/changelog.json`。
- 对照代码事实检查明显笔误（例如协议名 `GreatSQL`/`OpenGauss`/`MobaXterm`，MQTT 当前仅支持 v3.1、v3.1.1、v5，不存在 v4）；发现不一致时指出，必要时和源 md 一起修正。

### 5. pom 依赖与驱动版本

- 检查 `pom.xml`（含 `<parent>` 的 fx-base 版本与 `<properties>` 中各依赖版本）和 `src/main/resources/driver/drivers.json` 的 `drivers[].maven`/`latestVersion` 是否为最新；被注释掉的旧版本通常是刻意锁定或已取代版本，不要随意恢复。
- 除明确锁定的驱动（如 MongoDB 老服务端线）外，其余驱动默认版本与 `pom.xml` 版本应同步到最新，可通过 Maven Central / 仓库元数据核对。
- 升级驱动版本时同步更新引用版本号的测试（如 `LLMDriverDeclarationTest`、`VNCExternalDriverDeclarationTest`、各协议的 `*ArchitectureTest`），并确认额外约束（如 netty 必须全工程统一版本）。

### 6. i18n 配置文件完整性

- 本项目 `src/main/resources/i18n_*.properties` 8 个语言包必须 key 完整一致；`base-i18n` 的 `base_i18n_*`、`base_compound_*` 也需完整。
- 该检查已包含在第 8 步的 `EasyShellCoverTest`（三项 `I18nCoverChecker`）；也可额外运行 `I18nResourceIntegrityTest`。

### 7. README 是否最新

两份文件 `README.md` 与 `README_EN.md` 必须同步更新：

- 顶部统计与「新建连接」图注的协议数量，应等于 `src/main/resources/fxml/connect/shellAddConnectGuid.fxml` 中 `FXRadioButton connect-type-card` 卡片数（用 `userData` 列表核对，当前为 54）。
- 「连接 / 数据」协议清单逐项对照引导页卡片（S3 的 MinIO/OSS/COS/OBS 变体合并表述），不遗漏新增协议。
- 检查 `resource/screenshot/` 引用的图片都存在；注意截图本身是否过时（例如 `connect1.png` 画面仍显示旧协议数时，要提醒用户重新截图）。
- `git diff --check -- README.md README_EN.md` 无错误。

### 8. 运行资源覆盖测试

目标：`cn.oyzh.easyshell.test.projectcover.EasyShellCoverTest`（含三项 i18n 覆盖检查 + tab/stage/popup 界面覆盖检查）。

本机环境注意：

- `mvn` 可能不在 PATH，使用 IntelliJ 内置 Maven：
  ```bash
  export JAVA_HOME="$HOME/Library/Java/JavaVirtualMachines/openjdk-27.0.1.1/Contents/Home"
  MVN="$HOME/Applications/IntelliJ IDEA.app/Contents/plugins/maven-plugin/lib/maven3/bin/mvn"
  ```
- 直接 `"$MVN" -o -Dtest=...EasyShellCoverTest test` 可能失败：
  1. `I18nCoverChecker` 对 `base-i18n` jar 调 `getResource("")` 拿不到目录，抛 NPE；
  2. `~/.m2` 里的 `fx-plus` jar 可能缺最新 SVG（如 `HSQLDB.svg`），导致对应 HomeTab 初始化失败。
- 改用「模块资源目录优先」的方式运行：

```bash
cd /Users/oyzh/IdeaProjects/oyzh/easyshell
export JAVA_HOME="$HOME/Library/Java/JavaVirtualMachines/openjdk-27.0.1.1/Contents/Home"
MVN="$HOME/Applications/IntelliJ IDEA.app/Contents/plugins/maven-plugin/lib/maven3/bin/mvn"
"$MVN" -o -q test-compile
"$MVN" -o -q dependency:build-classpath -Dmdep.outputFile=/tmp/es_cp.txt
CP="target/test-classes:target/classes:/Users/oyzh/IdeaProjects/oyzh/base/base-i18n/target/classes:/Users/oyzh/IdeaProjects/oyzh/fx-base/fx-plus/src/main/resources:$(cat /tmp/es_cp.txt)"
"$JAVA_HOME/bin/java" --enable-native-access=ALL-UNNAMED -cp "$CP" \
  org.junit.runner.JUnitCore cn.oyzh.easyshell.test.projectcover.EasyShellCoverTest
```

- 通过标准：退出码 0；日志出现 3 次 `i18n check finish`，以及 `tab check finish`、`stage check finish`、`popup check finish`。日志中的 `WARN ... connection is null` 属于环境告警，不影响结果。
- 若报 `i18n check` 失败，按缺失 key 补齐对应语言包后重跑；若报某个 Tab 初始化失败，先排查对应资源/SVG/FXML 是否缺失或依赖 jar 过旧。

## 结果汇报

用紧凑表格列出 8 项检查结果，说明改动过的文件与测试结论；需要重新截图或更新版权年份等无法自动完成的项单独标注，等待用户处理。
