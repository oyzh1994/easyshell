# JDBC 驱动与多数据库扩展待办

> 状态：待逐项处理  
> 创建日期：2026-11-29  
> 处理方式：按编号逐项完成，完成后勾选并补充改动文件、验证结果和遗留问题。  
> 范围：JDBC 驱动包管理、动态加载、连接选择，以及未来接入其他数据库时的扩展边界。

## 1. 当前基线

以下能力已经完成，后续改造不得回退：

- 驱动按 `driverId + version + source` 使用独立 ClassLoader。
- 连接保存 `jdbc.driver.id`、`jdbc.driver.version`、`jdbc.driver.source` 到 extras。
- 驱动条目包含 `id/type/protocol/jdkTarget/version/source`。
- `type` 表示数据库产品/方言，`id` 表示具体驱动制品。
- 远程和本地驱动统一使用 `meta.json`。
- 远程版本从目标版本真实 POM 解析运行时依赖。
- local/remote 以及固定 JDK 目标通过目录隔离。
- 驱动下载采用 HTTPS、多镜像、摘要校验。
- 数据库客户端、方言、SQL 生成和元数据查询继续由具体 `DBClient` 实现负责。

当前关键文件：

- `fx-base/fx-db/src/main/java/cn/oyzh/fx/db/driver/JdbcDriver.java`
- `fx-base/fx-db/src/main/java/cn/oyzh/fx/db/driver/JdbcDriverRegistry.java`
- `fx-base/fx-db/src/main/java/cn/oyzh/fx/db/driver/JdbcDriverManager.java`
- `fx-base/fx-db/src/main/java/cn/oyzh/fx/db/driver/JdbcDriverDependencyResolver.java`
- `fx-base/fx-db/src/main/java/cn/oyzh/fx/db/DBConnManager.java`
- `easyshell/src/main/java/cn/oyzh/easyshell/driver/ShellJdbcDriverContext.java`
- `easyshell/src/main/java/cn/oyzh/easyshell/db/ShellDBProviderConfig.java`
- `easyshell/src/main/resources/driver/drivers.json`

## 2. 扩展原则

1. 驱动包管理只负责发现、安装、验证、加载和隔离，不负责数据库业务 SQL。
2. 数据库方言能力继续放在具体 `DBClient`、`DBDialect` 和数据库模块中。
3. `protocol` 目前是元数据，不代表已经支持非 JDBC 协议动态加载。
4. 不自行实现完整 Maven；以真实 POM 解析为主，通过显式制品清单处理特殊驱动。
5. 手工导入必须长期保留，用于商业仓库、私有仓库、许可证附件和离线环境。
6. 每个驱动版本必须可独立安装、验证、连接和卸载，不依赖外部驱动类路径。
7. 新增数据库应先复用兼容的 `type` 和客户端，例如 TiDB/OceanBase 可复用 MySQL，避免按厂商无意义复制协议实现。

## 3. 待办清单

### [x] JDBC-01：本地同版本去重与未知版本默认标识

**优先级：P0**

设计决定：

- 同类型、同版本的本地驱动继续使用相同 ID 和目录，通过覆盖更新避免冗余文件。
- 不引入 jar 摘要作为 ID，这是有意设计。
- 无法识别 jar 版本时使用英文默认值 `unknown`。
- 本地目录格式为 `{type}-local-{version}`，未知版本示例为 `MYSQL-local-unknown`。
- 驱动 ID 示例为 `custom-mysql-unknown`。

已实施：

- `JdbcDriverVersion` 新增 `UNKNOWN_VERSION = "unknown"`。
- `JdbcDriverManager.importCustom` 在版本为空时使用 `unknown`。
- `JdbcDriverRegistry.versionDirName` 在版本为空时使用 `unknown`。
- 扫描目录时如果元数据和目录名都无法解析数字版本，统一恢复为 `unknown`。
- `JdbcDriverVersion.displayVersion()` 对空版本显示 `unknown`。

验收标准：

- 导入 `custom-driver.jar` 时生成 `MYSQL-local-unknown` 目录。
- `meta.json.version`、驱动当前版本和列表显示均为 `unknown`。
- 重新扫描驱动目录后版本仍为 `unknown`，不会回退为空。
- 同类型同版本的后续导入按既定设计覆盖原文件。

完成记录：

- 改动：`JdbcDriverVersion`、`JdbcDriverManager`、`JdbcDriverRegistry`。
- 测试：`ShellJdbcDriverCoreTest.importCustomDriverUsesUnknownVersionFallback`。

### [x] JDBC-02：正确识别多 jar 导入的主驱动 jar 和版本

**优先级：P0**

原有问题：

- `JdbcDriverManager.probe` 把 jar 按文件名排序。
- 版本从第一个 jar 读取，主 jar 也使用第一个 jar。
- 依赖 jar 文件名排在驱动 jar 前面时会误判版本和主包。

改造要求：

- 优先选择包含用户所选驱动类的 jar。
- 未指定驱动类时，优先选择包含 `META-INF/services/java.sql.Driver` 的 jar。
- 再选择实际声明 `java.sql.Driver` 实现的 jar。
- 版本优先读取主驱动 jar 的 manifest，再回退文件名。
- 全部 jar 仍进入同一隔离 ClassLoader。

验收标准：

- 构造 `a-dependency-1.0.jar + zz-driver-2.3.jar`，识别版本为 `2.3`。
- 构造驱动类位于非首个 jar 的目录，仍能正确识别主 jar、驱动类和版本。
- 导入后的 `meta.json` 中 `jarFile` 指向实际主驱动 jar。

完成记录：

- 新增带 `driverClass` 参数的探测入口，导入时使用用户实际选择的驱动类。
- 主 jar 选择顺序：所选驱动类所在 jar → ServiceLoader 声明的 jar → 扫描到 Driver 类的 jar → 首个 jar。
- 版本从主 jar 读取，不再固定读取文件名排序后的第一个 jar。
- `ProbeResult` 返回 `mainJar`；全部 jar 仍进入同一隔离 ClassLoader。
- 本地导入的 `meta.json.jarFile` 使用实际主 jar，`depFiles` 包含其余所有 jar。
- 测试覆盖 `a-dependency-1.0.jar + zz-driver-2.3.jar`，识别主 jar 为 `zz-driver-2.3.jar`、版本为 `2.3`。
- 测试：`ShellJdbcDriverCoreTest` 相关用例通过。

### [x] JDBC-03：增加驱动制品显式覆盖能力

**优先级：P0**

原有问题：

- `JdbcDriverDependencyResolver` 以 POM 为主。
- optional、provided、system、classifier、native、许可证包和特殊运行时包可能不完整。
- 部分厂商制品没有 POM 或 POM 与实际发行包不一致。

建议清单字段：

```json
{
  "dependencyMode": "pom",
  "artifacts": [
    {
      "maven": "group:artifact:{version}",
      "classifier": "all",
      "type": "jar",
      "required": true
    }
  ]
}
```

改造要求：

- `pom` 模式保持默认。
- `declared` 或覆盖模式下，以 `artifacts` 为最终制品清单。
- 支持 `{version}` 占位符。
- 支持 classifier 和依赖类型扩展。
- 保留主驱动坐标、依赖 POM 和实际下载文件列表的区分。
- 下载完成后继续写入 `meta.json.depFiles`，运行期不再重新计算。

验收标准：

- Oracle `ojdbc11-production` 现有行为不变。
- 可安装带 classifier 的驱动，例如 ClickHouse `all` 包。
- 可手工补充 POM 未声明的许可证或认证包。
- `meta.json` 能完整恢复实际安装的全部文件。

完成记录：

- `JdbcDriver` 新增 `dependencyMode` 和 `artifacts`；默认模式仍为 `pom`。
- `declared` 模式以显式 `artifacts` 作为附加依赖最终清单，主驱动始终使用 `maven`。
- 新增 `JdbcDriverArtifact` 和 `JdbcDriverArtifactResolver`。
- 支持 `{version}` 占位、classifier、required 标记、坐标与文件名去重。
- `required=false` 的制品下载失败只记录日志；required 制品失败仍终止安装。
- 当前 `type` 仅支持 jar，其他类型会明确拒绝，后续可扩展 native/zip 等类型。
- `meta.json.depFiles` 只写入实际下载成功的附加制品。
- Oracle 等未声明 `dependencyMode` 的现有驱动继续使用 POM 模式，行为不变。
- 测试覆盖 declared 模式、classifier 和 optional 制品解析。
- 文档和清单 schema 升至 9。

### [x] JDBC-04：统一 URL 规则、增加别名和默认驱动选择

**优先级：P0**

原有问题：

- URL 自动匹配依赖 `urlPattern` 和 Oracle SID 特例。
- `guessUrlPattern` 只识别当前 8 种数据库。
- 同一 `type` 有多个已安装驱动时，默认选择最近安装的版本。
- 用户安装另一条驱动后，旧连接或未显式选择驱动的连接可能换驱动。

已实施清单字段：

```json
{
  "aliases": ["kingbase", "kingbase8"],
  "urlPatterns": [
    "jdbc:kingbase8://{host}:{port}/{database}"
  ],
  "default": true
}
```

已完成改造：

- `JdbcDriver` 删除 `urlPattern` 和 `urlPatternSid`，统一为 `List<String> urlPatterns`。
- `drivers.json` schema 升至 7，所有 JDBC 驱动均改用 `urlPatterns`。
- Oracle 只保留一条 `jdbc:oracle:thin:@` 匹配规则，删除 SID 专用字段和类型专用判断。
- `JdbcDriverUtil.matchesUrl` 遍历全部 URL 规则进行匹配。
- 新增 `aliases`，导入时结合 jar 名、驱动类和清单别名推断类型。
- 驱动页搜索支持别名。
- 新增 `default`，同类型存在多条驱动线时优先使用默认驱动。
- 默认选择顺序调整为：
  1. 连接显式指定的 `driverId`
  2. 优先过滤当前 JDK 不兼容的驱动
  3. 同类型 `default` 驱动
  4. 最近安装的版本
  5. 最高版本
  6. remote 优先于 local
- 当前默认驱动：
  - MySQL：`mysql-6-or-later`
  - MariaDB：`mariadb-latest`
  - H2：`h2-2.5-or-later`
  - 达梦：`dm-8-jre11`
  - PostgreSQL、SQLite、Oracle、SQL Server：对应唯一驱动线

验收标准：

- Oracle service、SID 和 Descriptor URL 均通过同一 `jdbc:oracle:thin:@` 规则匹配。
- 一个驱动声明多个 `urlPatterns` 时，每个前缀均可匹配。
- 别名可参与本地驱动类型推断和驱动列表搜索。
- 同类型多驱动时默认驱动稳定生效，不被更新安装的其他驱动线覆盖。
- 显式选择的连接始终使用保存的 driverId。

完成记录：

- 改动：`JdbcDriver`、`JdbcDriverUtil`、`JdbcDriverManager`、`JdbcDriverRegistry`、`DBConnManager`、驱动导入/列表控制器、`drivers.json`。
- 测试：`ShellJdbcDriverCoreTest` 20 项通过，覆盖 Oracle 三种 URL、多 URL、别名推断和默认驱动优先级。

### [x] JDBC-05：驱动加载和连接期间切换 TCCL

**优先级：P0**

原有问题：

- `JdbcDriverManager` 直接实例化驱动并调用 `connect`。
- 未设置线程上下文 ClassLoader。
- 使用 `ServiceLoader`、SPI、插件发现或内部资源加载的驱动可能失败。

改造要求：

- 在驱动类加载、实例化、验证和 `connect` 期间设置 TCCL 为当前驱动 ClassLoader。
- 使用 `try/finally` 恢复原 TCCL。
- 不改变 Java 平台类和项目基础类的父优先策略。
- 评估驱动创建的线程是否继承 ClassLoader，必要时在关闭时清理。

验收标准：

- 驱动验证和连接期间 TCCL 正确。
- 异常、超时和提前返回路径均恢复 TCCL。
- 至少增加一个依赖 ServiceLoader/上下文 ClassLoader 的模拟驱动测试。

完成记录：

- `JdbcDriverManager.verify` 在 `Class.forName`、静态初始化和驱动实例化前设置 TCCL。
- `JdbcDriverManager.connect` 在驱动类加载、实例化、`acceptsURL` 和 `connect` 调用期间设置 TCCL。
- 验证和连接均通过 `finally` 恢复调用线程原 TCCL。
- 新增 `ContextAwareDriver` 测试，分别记录构造和连接时的 TCCL，并断言调用后恢复原值。
- 驱动自行创建的后台线程及其 ClassLoader 清理继续归入 JDBC-06 生命周期处理。
- 测试：`ShellJdbcDriverCoreTest` 21 项通过。

### [x] JDBC-06：避免卸载正在使用的驱动 ClassLoader

**优先级：P0**

原有问题：

- 移除驱动版本时会直接关闭 ClassLoader 并删除目录。
- 已有 Connection、Statement、ResultSet 或驱动后台线程仍可能引用该驱动。
- 后续操作可能出现 `NoClassDefFoundError` 或资源文件丢失。

改造要求：

- 为每个驱动 ClassLoader 记录活动引用或连接租约。
- 有活动连接时拒绝卸载并返回明确提示；或在最后一个连接关闭后延迟卸载。
- 关闭连接时释放对应租约。
- 应用退出时统一关闭空闲 ClassLoader。
- 不通过强行 `DriverManager.deregisterDriver` 解决，因为连接不经过系统 DriverManager。

验收标准：

- 已打开连接时移除驱动失败，连接仍可执行查询。
- 关闭连接后可正常移除。
- 卸载后重新连接会提示安装驱动，不出现类加载异常。
- 验证操作使用临时 ClassLoader 或可独立关闭的加载器。

完成记录：

- 新增 `JdbcDriverConnection`、`JdbcConnectionInfo` 和带租约的连接代理。
- `JdbcDriverManager.connect` 在创建连接前登记活动租约，连接 `close`/`abort` 成功后释放。
- 驱动加载、租约登记和卸载共用生命周期锁，避免连接与卸载并发。
- `removeVersion` 在存在活动连接时拒绝卸载，驱动页显示活动连接数量提示。
- 验证仍使用验证结束后立即关闭的临时 ClassLoader。
- 测试：真实 H2 连接保持期间卸载失败且目录保留，关闭连接后卸载成功。

### [x] JDBC-07：让 jdkTarget 参与兼容性检查

**优先级：P1**

原有问题：

- `jdkTarget` 目前只用于驱动目录隔离。
- 驱动字节码目标高于当前运行时 JDK 时，只会得到 `UnsupportedClassVersionError` 或类加载异常。

改造要求：

- 将 `jdkTarget` 作为最低运行时 JDK 主版本理解。
- 安装完成后检查当前 `Runtime.version().feature()`。
- 不兼容时保留驱动但明确标记不可用，并阻止默认选择。
- 同类型有多个驱动时优先选择当前 JDK 可运行的版本。
- 在安装页或驱动列表提示 JDK 要求。

验收标准：

- `jdkTarget` 高于当前 JVM 时，不尝试建立连接。
- 错误信息明确显示“需要 JDK X，当前 JDK Y”。
- `jdkTarget` 为空时不做额外限制。

完成记录：

- `JdbcDriverUtil.jdkCompatibilityError` 返回包含要求 JDK 和当前 JDK 的明确说明。
- 驱动验证和连接前均检查 `jdkTarget`；不兼容时保留驱动但禁止执行，不再等到类加载失败。
- 同类型有其他兼容驱动时，JDK 不兼容候选不会参与默认连接选择。
- 驱动安装页和已安装列表显示 JDK 目标及不兼容提示。
- 测试：模拟 `jdkTarget=99` 时验证和连接均提前失败，且不产生活动连接租约。

### [x] JDBC-08：增加数据库服务端版本兼容信息

**优先级：P1**

适用场景：

- 同一驱动版本只支持特定数据库服务端版本。
- Oracle、SQL Server、达梦、ClickHouse 等新旧服务端差异较大。
- MySQL/MariaDB 兼容产品可能使用相同 JDBC 协议但功能集不同。

建议清单字段：

```json
{
  "serverVersionMin": "8.0",
  "serverVersionMaxExclusive": "9.0"
}
```

改造要求：

- 连接前无法读取服务端版本时只做提示，不强制拒绝。
- 连接成功后读取 `DatabaseMetaData`，记录服务端产品和版本。
- 服务端版本超出声明范围时给出警告，不自动切换驱动。
- 用户显式选择的驱动优先于自动建议。

验收标准：

- 连接成功后可在驱动诊断信息中看到数据库产品和版本。
- 版本不匹配有可理解提示。
- 不影响当前已有连接流程。

完成记录：

- `JdbcDriver` 新增可选 `serverVersionMin`、`serverVersionMaxExclusive`，清单 schema 升至 8。
- 驱动连接成功后读取 `DatabaseMetaData` 的产品名称和服务端版本，不会因诊断失败中断连接。
- 新增 `JdbcConnectionInfo`，记录驱动 ID/版本、数据库产品/版本、声明区间、兼容结果和警告。
- 托管连接实现 `JdbcDriverConnection`，可读取诊断信息；`DBConnManager` 和 `JdbcDriverManager` 提供查询入口。
- 服务端版本越界或无法判定时记录 WARN 日志，不自动切换用户选择的驱动。
- 当前内置清单暂不填写各数据库的具体服务端版本区间，避免使用未核实的厂商兼容数据；后续确认官方支持矩阵后再逐项补充。
- 测试：H2 实际连接返回产品与版本，声明最低版本 `3.0` 时产生不兼容诊断但不阻断连接。

### [ ] JDBC-09：私有仓库、认证和许可证确认（暂缓）

**优先级：P1**

**状态：暂不处理。保留设计、场景和验收标准，后续需要时恢复。**

当前问题：

- 下载只支持公共 HTTPS Maven 镜像。
- 商业驱动可能要求厂商仓库、账号、Token 或许可证确认。
- `license` 目前只是显示文本，没有接受记录。

改造要求：

- 支持每个驱动或全局配置额外仓库。
- 凭据只保存到安全存储，不写入 `drivers.json`、`meta.json` 或日志。
- 支持驱动级许可证说明和用户确认记录。
- 下载失败时明确提示可使用本地导入。
- 不绕过厂商授权，不提供匿名下载专有许可证包的逻辑。

验收标准：

- 公共驱动默认行为不变。
- 私有仓库认证信息不出现在普通配置文件和日志中。
- 未接受许可证时不允许自动下载需要确认的驱动。

### [ ] JDBC-10：摘要策略和镜像兼容（暂缓）

**优先级：P1**

**状态：暂不处理。保留设计、场景和验收标准，后续需要时恢复。**

当前问题：

- 下载器要求 `.sha256` 或 `.sha1` 存在。
- 部分企业仓库不提供标准摘要文件。
- 仅按 `content-length` 检查完整性不足以证明来源可信。

改造要求：

- 支持清单显式固定摘要。
- 支持 `checksumPolicy=required|preferred|disabled`。
- `disabled` 仅允许手工可信仓库或本地导入，并在 UI 明确提示。
- 摘要算法固定支持的格式，不接受任意脚本或外部命令。

验收标准：

- Maven Central 下载仍强制校验摘要。
- 固定摘要不匹配时删除临时文件并尝试其他镜像。
- 无摘要的私有仓库按策略给出明确结果。

### [x] JDBC-11：补强 Maven 解析边界

**优先级：P1**

原有问题：

- `JdbcDriverDependencyResolver` 没有实现完整 Maven 依赖仲裁。
- 当前跳过 optional、provided、system、classifier。
- 未处理 relocation、profiles、dependency type 和完整最近优先规则。

处理原则：

- 不追求实现完整 Maven。
- POM 解析继续作为默认能力。
- 通过 JDBC-03 的 `artifacts` 覆盖特殊场景。
- 遇到无法解析的依赖时返回可操作的错误，不要静默缺少 jar。

验收标准：

- 常规 Maven Central 驱动依赖解析保持稳定。
- 冲突或缺失依赖能够指出具体 group/artifact/version。
- 可通过显式制品清单绕过不完整 POM。

完成记录：

- 解析改为广度优先，实现 Maven 基础“最近优先”；同层冲突按声明顺序保留第一个。
- 冲突时会记录 group/artifact、胜出版本和被忽略版本。
- 缺失 POM、失败 POM、未解析版本和不支持依赖类型都会返回带完整依赖路径的错误。
- 支持依赖 classifier；jar、bundle、maven-plugin 统一按 jar 下载，test-jar/pom 跳过。
- 支持 `activeByDefault` profile 的属性和依赖，其他需要条件激活的 profile 不主动启用。
- 支持 POM relocation，并继续解析重定位后的 POM。
- 保留 parent、dependencyManagement、BOM、exclusions、optional/provided/system/test 跳过规则。
- 不实现完整 Maven；复杂 POM、特殊 repository 和非 jar 依赖继续通过 JDBC-03 `declared` 模式显式配置。
- 测试：新增 4 项依赖解析测试，覆盖最近优先、classifier/profile/type、BOM、relocation 和错误路径；驱动核心测试 24 项通过。

### [ ] JDBC-12：将数据库类型和客户端选择改为适配器注册（暂缓）

**优先级：P2**

**状态：暂不处理。保留扩展设计和验收标准，后续需要时恢复。**

当前问题：

- `SUPPORTED_TYPES`、`ShellPrototype`、`ShellOsTypeComboBox`、`ShellConnect`、`ShellClientUtil` 等多处存在数据库类型分支。
- 新增数据库需要同时修改多个 switch/if 链，容易漏改。

建议接口：

```java
interface DatabaseAdapter {
    String type();
    List<String> aliases();
    DBClient newClient(ShellConnect connect);
    DBDialect getDialect();
    String iconName();
}
```

改造要求：

- 数据库适配器负责客户端创建、类型别名、图标和基础能力。
- 驱动管理仍使用通用 Provider 元数据。
- 连接表单本身仍允许各数据库保留专用页面。
- 不在这一阶段强行把所有表单动态化。

验收标准：

- 新增一个简单数据库类型时，不再需要修改所有类型判断 if/else。
- 现有 8 种数据库行为不变。
- 未知类型仍可管理驱动和给出明确不支持提示。

### [ ] JDBC-13：为非 JDBC 协议预留通用 Provider 生命周期（暂缓）

**优先级：P2**

**状态：暂不处理。保留扩展设计和验收标准，后续需要时恢复。**

当前状态：

- `protocol=jdbc` 已持久化。
- `JdbcDriverManager`、`JdbcDriverRegistry` 仍明确面向 JDBC。
- Mongo、Redis、Valkey 等已有独立客户端。

处理原则：

- 不把非 JDBC 驱动塞入 `JdbcDriverManager`。
- 未来可抽出通用“制品下载、安装、版本、卸载”接口。
- 连接部分按 protocol 实现独立 Provider。
- `DBConnManager` 是否抽象为通用 Connection 需等实际非 JDBC 需求出现后再决定。

验收标准：

- 未来新增协议时不修改 `java.sql.Driver` 加载逻辑。
- 驱动管理 UI 可以按 protocol 过滤。
- 不同协议的安装目录和元数据文件不互相干扰。

## 4. 可预见的数据库场景

| 场景 | 典型数据库 | 应保留的能力 |
| --- | --- | --- |
| 同类型多制品 | 达梦 JRE 8/JRE 11 | `driverId`、`jdkTarget`、独立目录和 ClassLoader |
| 兼容协议数据库 | TiDB、OceanBase MySQL 模式 | 复用 `MYSQL` type，使用不同 driverId/显示名称 |
| PostgreSQL 兼容数据库 | openGauss、Kingbase、GaussDB | 多 URL 前缀、类型别名、可选 PostgreSQL 客户端复用 |
| 多 jar/附属包 | Oracle、DB2、部分商业驱动 | POM 解析 + artifacts 覆盖 + depFiles |
| Classifier 驱动 | ClickHouse all 包 | 主制品 classifier 和依赖 classifier 支持 |
| 厂商私有仓库 | 商业数据库驱动 | 私有仓库、凭据、许可证确认 |
| 离线驱动 | 内网和企业环境 | 本地导入、多 jar 目录、无版本兜底 |
| Native 依赖 | 带本地库或系统认证的驱动 | 显式 artifacts、native 资源说明 |
| JDK 版本分裂 | JRE 8/11/17 构建 | jdkTarget 目录隔离和运行时兼容检查 |
| SPI/TCCL 依赖 | 带插件发现的驱动 | 驱动连接期间切换 TCCL |
| 同类同版本不同 jar | 自定义封装驱动 | 按设计覆盖去重；未知版本使用 `unknown` 目录 |
| 驱动卸载时仍有连接 | 所有驱动 | ClassLoader 租约或延迟卸载 |

## 5. 后续数据库接入检查表

新增一种 JDBC 数据库时按以下顺序检查：

- [ ] 是否能复用现有 `type` 和 `DBClient`。
- [ ] 驱动有几个 Maven 制品和附属包。
- [ ] 是否存在多个官方驱动版本线。
- [ ] 是否需要 classifier、native、许可证包或 optional 包。
- [ ] 是否存在多个 JDBC URL 前缀。
- [ ] 驱动类是否随版本变化。
- [ ] 是否有最低 JDK 版本。
- [ ] 是否需要私有仓库或认证。
- [ ] 是否需要切换 TCCL 或特殊 ClassLoader。
- [ ] 是否需要特殊连接属性、Kerberos、SSL 或系统属性。
- [ ] 同类型多驱动时默认使用哪一条。
- [ ] 本地导入同版本多驱动是否能共存。
- [ ] 驱动卸载时连接生命周期如何处理。
- [ ] 是否有可用的自动化验证 jar 和测试数据库。

## 6. 每项完成记录模板

```text
### [x] JDBC-XX：标题

完成日期：
改动文件：
核心改动：
兼容性影响：
验证命令：
验证结果：
遗留问题：
```

## 7. 暂不处理

- 不实现完整 Maven 依赖解析器。
- 不引入 Gradle/Ivy 仓库协议。
- 不把所有数据库连接表单完全动态化。
- 不在当前阶段重写 `DBClient` 为非 SQL 通用接口。
- 不将 Mongo、Redis、Valkey 等现有客户端迁入 `JdbcDriverManager`。

## 8. 迁移说明（2026-12-07：通用驱动核心上提 base-common）

JDBC 专用的「坐标、镜像、依赖解析、下载、隔离加载、版本目录、租约」已迁到
`base-common` 的 `cn.oyzh.common.driver`，供 MongoDB/Redis/Valkey/串口/SMB/S3/WebDAV/Telnet/RSH/RLogin/FTP 复用：

| 原类（fx-db） | 现类（base-common） |
| --- | --- |
| `JdbcDriverCoordinate` | `DriverCoordinate` |
| `JdbcDriverArtifact` | `DriverArtifact` |
| `JdbcDriverMirror` | `DriverMirror` |
| `JdbcDriverClassLoader` | `DriverClassLoader` |
| `JdbcDriverDownloader` | `DriverDownloader` |
| `JdbcDriverDependencyResolver` | `DriverDependencyResolver` |
| `JdbcDriverArtifactResolver` | `DriverArtifactResolver` |

`JdbcDriver` / `JdbcDriverVersion` / `JdbcDriverRegistry` / `JdbcDriverManager` / `JdbcDriverUtil` 保留在 fx-db，
分别实现 `DriverDefinition` / `DriverVersionEntry`、复用 `DriverLayout`、`DriverLeaseTracker`、`DriverClassLoader`。
数据库类型推断（`inferType`）属于 JDBC 语义，已移入 `JdbcDriverUtil`。

多协议清单、内置/外置分类、版本一致性策略与提醒方式见 `docs/protocol-driver-abstraction.md`。

字段约定（2026-12-08 调整）：清单只有 `drivers`（JDBC）与 `protocols`（其他协议）两段，都使用
`protocols` 列表与 `driverClass` 字段，不再有单数 `protocol`，也**不再按「包」声明**。
`protocols` 段以协议为维度：一个协议一条，`id` 即协议标识，`version` 是唯一允许的绑定版本。
Telnet/RSH/RLogin/FTP 虽然共用 `commons-net`、S3 与 HTTP 虽然共用 okhttp，但都是各自的协议声明，
同名 jar 由共享类库池（`drivers/lib/<group>/<artifact>/<version>/`）去重。
所有协议驱动与 JDBC 驱动一样不随应用发布，都从驱动页的「安装」入口安装；移除只删驱动目录，不动共享 jar。
