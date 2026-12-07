# easyshell 整体审查：对齐 base-common 工具能力

- 日期：2026-12-07
- 范围：`easyshell` 全部主源码 4848 个 Java 文件（自有包 `cn.oyzh.easyshell`），对照 `base` 仓库 `base-common` 现有工具能力。
- 目标：与 fx-base 审查方式一致——纠正明显错误；把手中写的字符串、集合、数组、字符序列、字节流判断收敛到 `base-common`；存疑项记录依据。
- 结论：修正 1 类架构守卫问题（8 个文件）；约 627 处手写判断改为工具调用，涉及 219 个源码文件。未改动 `base` / `fx-base` 仓库；未提交。

---

## 1. 判定依据：base-common 已提供的能力

| 场景 | 推荐入口 | 本次使用的语义 |
|---|---|---|
| 字符串空/非空 | `StringUtil.isEmpty` / `isNotEmpty` | 等价原 `x == null || x.isEmpty()` |
| 字符串空白 | `StringUtil.isBlank` / `isNotBlank` | 等价原 `x == null || x.isBlank()` / `x != null && !x.isBlank()`，**不**用 `isEmpty` 代替 `isBlank` |
| `StringBuilder` / `CharSequence` | `StringUtil.isEmpty(CharSequence)` / `isNotEmpty(CharSequence)` | `length() == 0`，不额外分配字符串 |
| 集合/Map/JSON/DBColumns | `CollectionUtil.isEmpty` / `isNotEmpty` | 兼容 `null` 与空集合 |
| 对象数组与 8 种 primitive 数组 | `ArrayUtil.isEmpty` / `isNotEmpty` | 覆盖 `byte/short/int/long/char/float/double/boolean[]` 与 `T[]` |
| `ByteArrayOutputStream` | `IOUtil.isEmpty` / `isNotEmpty` | 兼容 `null` 与零字节 |

原则：只做语义等价替换，不改变 UI/SQL/日志文案，不改领域对象自有 `isEmpty()` 语义。

---

## 2. 已修正：明显错误

### 2.1 停用控件文件未整段注释

`DBControlHelperArchitectureTest#controlsAreRetired` 要求方言 `*Control.java` 文件以 `// 该类已停用` 开头。审查发现 8 个 `foreignKey` 控件文件首行残留了未注释的 `import cn.oyzh.fx.db.param.DBColumnSelectParam;`，导致守卫失败：

- `dameng`、`db2`、`h2`、`mariadb`、`mysql`、`oracle`、`postgresql`、`sqlite`、`sqlserver` 的 `foreignKey/*ForeignKeyControl.java`（共 8 个；mysql 为第 8 个，单独修正）。

已将停用说明移到首行，并把残留 import 注释掉，保持“整段注释保留、待清理”的项目约定。

---

## 3. 已修正：手工判断收敛到 base-common

改动规模：219 个源码文件，627 处工具调用替换。

| 工具调用 | 次数 | 典型来源 |
|---|---:|---|
| `StringUtil.isBlank` | 325 | `schema == null || schema.isBlank()`，`internal/ShellLLMTools`、各方言 `Shell*LLMTools` |
| `CollectionUtil.isEmpty` | 147 | `columns == null || columns.isEmpty()`、`DBColumns` / `List` / `Map` / `JSONObject` |
| `StringUtil.isNotBlank` | 41 | `x != null && !x.isBlank()` |
| `ArrayUtil.isEmpty` | 41 | `bytes.length == 0`、`types == null || types.length == 0` |
| `StringUtil.isEmpty` | 35 | `name/text/sql == null || isEmpty()`、`StringBuilder.length() == 0` |
| `CollectionUtil.isNotEmpty` | 16 | `keys != null && !keys.isEmpty()` |
| `StringUtil.isNotEmpty` | 13 | `builder.length() > 0`、`prefix != null && !prefix.isEmpty()` |
| `ArrayUtil.isNotEmpty` | 8 | `strings.length > 0`、`ports.length > 0` |
| `IOUtil.isEmpty` | 1 | `ShellProxyUtil` 的 `ByteArrayOutputStream.size() == 0` |

典型替换：

```java
// 原
if (schema == null || schema.isBlank()) { ... }
if (columns == null || columns.isEmpty()) { ... }
if (bytes.length == 0) { ... }
if (builder.length() > 0) { ... }

// 现
if (StringUtil.isBlank(schema)) { ... }
if (CollectionUtil.isEmpty(columns)) { ... }
if (ArrayUtil.isEmpty(bytes)) { ... }
if (StringUtil.isNotEmpty(builder)) { ... }
```

严格保留 `isEmpty` / `isBlank` 原有语义，没有把 `isEmpty` 擅自提升为 `isBlank`。

---

## 4. 存疑/保留项（未改，附原因）

### 4.1 领域对象的 `isEmpty()`

- `ShellShortcutKeyTableView`：`TableRow.isEmpty()` 是 JavaFX 表格行的领域语义，不是集合空判断，保留。
- `ShellDataImportController`：`File.length() == 0` 是文件大小，不是字符串或数组长度，保留。

### 4.2 大量 `printStackTrace()`

扫描到 1631 处。属于既有异常处理/日志策略，与本次工具对齐无关；若要整改应单独制定日志与异常上报规范。

### 4.3 常量在左的 `equalsIgnoreCase`

约 910 处 `.equalsIgnoreCase(...)`，其中大量是 `"YES".equalsIgnoreCase(x)` 这类**已 null-safe** 的写法；另有 `StringUtil.equalsIgnoreCase` 混用。本次未做风格性大规模重写，避免纯粹 churn。

### 4.4 `startsWith` / `endsWith`

约 293 / 237 处。多数作用于已保证非 null 的 SQL/路径字符串，且 `StringUtil.startWith/endWith` 只在需要 null 兜底时才有价值；本次保留原有写法。

### 4.5 混合 `&&` / `||` 条件

扫描 106 行，逐项查看均已有明确括号或语义正确，未发现类似 `a && b || c` 导致开关失效的问题。少数可读性较弱的表达式（如 `server == null || validateName && !this.name.validate()`）建议后续加括号，但不改语义。

### 4.6 中文异常信息

对 `cn.oyzh.easyshell` 主源码扫描 `throw new XxxException("中文")`，结果 0 条，上一轮英文化结果保持。

---

## 5. 验证结果

| 验证 | 结果 |
|---|---|
| `mvn -o compile`（easyshell 4848 个主源码） | **BUILD SUCCESS**；编译期发现并修正 1 处注释掉的 StringUtil import 未生效 |
| `mvn -o test-compile` | **BUILD SUCCESS**，382 个测试源码编译通过 |
| 定向非 UI 回归（27 个测试类） | 224 项，0 失败 0 错误；含 `DBClientScopeArchitectureTest`、`DBControlHelperArchitectureTest`、H2/DB/HTTP/I18n/LLM 架构与契约测试 |
| `git diff --check` | 无空白错误 |

说明：修正前 `DBControlHelperArchitectureTest.controlsAreRetired` 失败（8 个停用控件文件首行残留 import），修正后全绿。

---

## 6. 后续建议

1. `printStackTrace()` 的统一日志策略建议作为独立任务处理。
2. 停用控件的整段注释文件，待清理阶段统一删除，届时同步移除守卫测试。
3. 若后续新增工具能力，先在 `base-common` 补齐，再按本轮方式回扫，不建议在 easyshell 内自建判断工具。
