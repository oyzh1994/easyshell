# EasyShell 代码审查与遗留 TODO 整改清单

> 更新时间：2026-12-27
> 范围：`easyshell`、`base`、`fx-base` 三仓库中 `cn.oyzh` 开头或所属的 `cn.oyzh.*` 活动源码、测试与 i18n 资源。
> 约定：`[x]` 表示已完成并验证，`[ ]` 表示待处理。

## 一、代码审查整改（已完成）

- [x] 三仓库活动代码与测试的顶层类 Javadoc 补齐 `@author oyzh`、`@since` 首次提交日期。
- [x] 清理 `@Override` 方法上重复的 Javadoc，保留接口或父类注释。
- [x] 清理活动 `cn.oyzh` 代码中的 `var`、全限定符、`printStackTrace()`、控制台日志和行尾空白、连续空行。
- [x] 日志与异常文案统一使用 `JulLog` 和英文描述。
- [x] 补齐 ZK、DuckDB、分页等界面文案 i18n，并同步 8 套语言资源。
- [x] 清理 `ShellFileUtil` 与 `FileNameUtil` 重复的路径工具方法并迁移调用。
- [x] 按规则将停用类归档到 `legacy/`，旧局部实现保留注释并说明取代方式。
- [x] 修复 `StyleUtil.removeStyle()` 调用错误并补齐样式解析保护。
- [x] 统一 `PageBox`、`PagePane` 分页文案和按钮提示的国际化。
- [x] 三仓库编译、`I18nResourceIntegrityTest`、`FileUiBusinessMatrixTest`、`ShellZKAuthConfigTest` 等定向测试通过，`git diff --check` 为 0 错误。

已知保留项：

- `fx-tty/.../ghostty/bindings/*` 为 jextract 生成代码，不按手写代码规范整改。
- `base-zookeeper` 主体为 vendored `org.apache.zookeeper` / `org.apache.jute` 源码。
- `legacy/` 归档代码不参与活动代码审查。
- 数据匹配、正则、LLM 语言名及 Prompt 示例中的中文字面量按数据内容保留。

## 二、TODO / FIXME 清理（90 处 + 2 处待清理说明）

### 2.1 时间戳处理 TODO（12 处）

- [x] `db2/object/Db2Record.java`
- [x] `greatsql/object/GreatsqlRecord.java`
- [x] `kingbase/object/KingbaseRecord.java`
- [x] `mariadb/object/MariadbRecord.java`
- [x] `mysql/object/MysqlRecord.java`
- [x] `oceanbase/object/OceanbaseRecord.java`
- [x] `opengauss/object/OpenGaussRecord.java`
- [x] `oracle/object/OracleRecord.java`
- [x] `polardbx/object/PolardbxRecord.java`
- [x] `postgresql/object/PostgresqlRecord.java`
- [x] `sqlserver/object/SqlServerRecord.java`
- [x] `tidb/object/TidbRecord.java`

验收要点：确认现有时间戳默认表达式处理逻辑与注释一致，去除已完成的 TODO 标记或补齐清晰说明，并跑记录默认值相关测试。

### 2.2 文件控制器监听事件 TODO（2 处）

- [x] `controller/file/ShellFileViewController.java` 文本编辑区监听事件
- [x] `controller/file/ShellFileViewController.java` 音频布局监听事件

验收要点：确认监听器已经实现后清理过时 TODO，避免留下无意义标记。

### 2.3 数据 Handler「去除特定架构」TODO（62 处）

- [x] `data/dameng/handler/ShellDamengDataDumpHandler.java`（6 处）
- [x] `data/dameng/handler/ShellDamengDataTransportHandler.java`（6 处）
- [x] `data/db2/handler/ShellDb2DataDumpHandler.java`（6 处）
- [x] `data/db2/handler/ShellDb2DataTransportHandler.java`（4 处）
- [x] `data/kingbase/handler/ShellKingbaseDataDumpHandler.java`（1 处）
- [x] `data/kingbase/handler/ShellKingbaseDataTransportHandler.java`（6 处）
- [x] `data/opengauss/handler/ShellOpenGaussDataDumpHandler.java`（1 处）
- [x] `data/opengauss/handler/ShellOpenGaussDataTransportHandler.java`（6 处）
- [x] `data/oracle/handler/ShellOracleDataDumpHandler.java`（6 处）
- [x] `data/oracle/handler/ShellOracleDataTransportHandler.java`（6 处）
- [x] `data/postgresql/handler/ShellPostgresqlDataDumpHandler.java`（1 处）
- [x] `data/postgresql/handler/ShellPostgresqlDataTransportHandler.java`（6 处）
- [x] `data/sqlserver/handler/ShellSqlServerDataDumpHandler.java`（1 处）
- [x] `data/sqlserver/handler/ShellSqlServerDataTransportHandler.java`（6 处）

验收要点：逐处确认已有 `removeSchema` / `replaceSchema` / `replaceSchemaForDdl` / `sqlDefinition` 等新实现取代旧正则；保留旧实现注释按规则补充取代说明，不再保留 TODO 标记。

### 2.4 SMB bc 库与旧安全提供者（3 处）

- [x] `smb/ShellSMBAesCmac.java`
- [x] `smb/ShellSMBSecurityProvider.java`

验收要点：确认两个类均标注 `@Deprecated` 且活动代码无引用，按仓库规则整文件归档到 `legacy/src/main/java/cn/oyzh/easyshell/smb/`；清理 `ShellSMBClient` 未使用 import。

### 2.5 反射说明类 TODO（8 处 / 7 个文件）

- [x] `driver/ShellDriverClassLoaders.java`
- [x] `module/ShellProtocolModules.java`
- [x] `mongo/ShellMongoDriverCompat.java`
- [x] `mongo/script/MongoScriptUtil.java`
- [x] `terminal/zk2/ZKCommandRegistry.java`（2 处）
- [x] `util/dameng/ShellDamengDataUtil.java`
- [x] `webdav/ShellWebdavSardine.java`

验收要点：反射属于必须保留的兼容手段，将 `TODO(reflect)` 转换为普通设计说明注释，解释不能移除的原因，不改变运行逻辑。

### 2.6 服务监控相关 TODO（2 处）

- [x] `ssh/server/ShellServerExec.java` 监控采集资源消耗说明
- [x] `ssh/server/ShellServerExec.java` deepin 下 `free` 输出回退说明

验收要点：确认已有缓存、同步/异步控制及 `free` 原始输出回退逻辑后，将 TODO 标记改为准确说明。

### 2.7 其他清理项

- [x] `access/jet/ShellAccessJetHelper.java` 注释中 FIXME 字面量改为普通异常描述
- [x] `controller/driver/ShellDriverController.java` 旧行内安装实现说明去掉“待清理”
- [x] `controller/driver/ShellDriverVersionController.java` 旧版本查找实现说明去掉“待清理”

### 2.8 第一项验证

- [x] 活动 `src/main/java/cn/oyzh` 与 `src/test/java/cn/oyzh` 中 TODO/FIXME 检索为 0（仅保留明确设计说明）。
- [x] `git diff --check` 为 0 错误。
- [x] `easyshell` `mvn -o -q -DskipTests test-compile` 成功。
- [x] 相关定向测试通过：`NewRecordDefaultValueTest`、`JdbcRecordDefaultTest`、`ShellServerExecTest`、`ShellDriverVersionRefreshTest`、`ShellDriverFxmlTest`、`ShellAccessArchitectureTest`、`SqlServerDataScopeTest`、`SMBTest#test1` 共 52 项全部通过。

## 三、后续计划（待开始）

- [ ] 扩大 Docker / 本地真实环境回归覆盖：etcdv3、MQTT v5、Zookeeper、DB2、Oracle、PostgreSQL、Kingbase、openGauss、DuckDB 等。
- [ ] 整理可重复执行的回归命令清单与测试结果记录。
- [ ] 评估 EtcdV2、早期 MQTT 协议版本的接入。
- [ ] 评估文件监听/自动刷新功能缺口及剩余文案国际化范围。
- [ ] 将审查例外与质量检查规则补充到 `AGENTS.md` / 项目文档。