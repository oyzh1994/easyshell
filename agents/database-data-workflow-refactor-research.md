# 数据库数据工作流公共化调研

> 状态：调研与方案设计，未实施代码重构  
> 日期：2026-11-30  
> 范围：导入、导出、传输、运行文件、转储

## 1. 结论摘要

当前数据库数据工具的页面、控制器、DTO、UI 控件和 ViewFactory 存在大量复制代码。关系型数据库的重复程度尤其高：

- Dump、Run SQL File 的 FXML 在 DB2、Dameng、H2、MariaDB、MySQL、Oracle、PostgreSQL、SQLite、SQL Server 之间几乎完全一致。
- DB2、Dameng、Oracle、PostgreSQL、SQL Server 的 Dump/Export/Import/RunSqlFile Controller 在去除数据库名称后，文本相似度接近或等于 100%。
- MySQL 与 MariaDB 的 Export/Import Controller 相似度约 96%，主要差异是少量事件和对象模型细节。
- Transport FXML/Controller 的核心四步流程也基本一致，差异集中在可选对象页签。
- Mongo 可复用大部分关系型数据页面骨架，但对象是 collection/function，运行文件为 JavaScript 脚本。
- Redis、Valkey 是键值模型，ZK 是节点树模型，差异明显，但它们彼此之间也各自存在高度重复。

推荐方案不是继续按数据库复制页面，而是：

1. 在 `cn.oyzh.easyshell.db.data` 建立数据操作能力模型和注册表。
2. 在 `fxml/db/data` 建立少量通用页面，页面根据能力动态显示步骤、对象页签和选项。
3. 用通用 Controller 承载分步流程、线程、停止、状态、计数、参数收集等共性。
4. 用 Provider Adapter 隔离具体客户端、对象模型和 SQL/脚本方言。
5. 保留方言特有流程作为适配器或策略，不再复制整个页面。
6. 当前传输仍限定同数据库类型；跨数据库类型传输需要额外的类型映射与转换层，不应只靠“传入方言”解决。

预计仅页面和 Controller 就能将当前 59 个数据页面、59 个 Controller 收敛到约 5 至 11 个页面模板和少量通用 Controller。最终数量取决于是否把 Redis/Valkey 与 ZK 也放进同一套“超级页面”。

## 2. 调研范围与方法

本次调研覆盖：

- `src/main/resources/fxml/*/data/*.fxml`
- `src/main/java/cn/oyzh/easyshell/controller/*/data/*.java`
- `src/main/java/cn/oyzh/easyshell/data/*/handler/*.java`
- `src/main/java/cn/oyzh/easyshell/data/*/dto/*.java`
- `src/main/java/cn/oyzh/easyshell/data/*/ui/*.java`
- `src/main/java/cn/oyzh/easyshell/util/*/Shell*ViewFactory.java`
- `../src/main/java/cn/oyzh/easyshell/db`
- `fx-base/fx-db/src/main/java/cn/oyzh/fx/db/data`

重复度采用归一化文本比较：去除注释、压缩空白，并统一替换数据库类型名，然后计算相似度。该数值用于判断重复规模，不等同于功能覆盖率。

## 3. 当前规模与重复度

当前相关代码规模如下：

| 类别 | 文件数 | 总行数 |
|---|---:|---:|
| 数据 FXML | 59 | 15,077 |
| 数据 Controller | 59 | 27,376 |
| 数据 Handler | 59 | 20,373 |
| 数据 DTO | 38 | 5,279 |
| 数据 UI | 75 | 2,185 |

### 3.1 FXML 相似度

| 操作 | 关系型数据库情况 |
|---|---|
| Dump | 归一化后基本为 99.7% 至 100% |
| Run File | 归一化后基本为 98% 至 100% |
| Export | SQL/NoSQL 表格页约 97% 至 100%；H2/SQLite 约 51%；Redis/Valkey/ZK 明显不同 |
| Import | SQL/NoSQL 表格页约 95% 至 100%；H2/SQLite 约 61% |
| Transport | 关系型约 88% 至 100%；Mongo 约 90%；Redis/Valkey/ZK 不同 |

### 3.2 Controller 相似度

| 操作 | DB2 对照结果 |
|---|---|
| Dump | Dameng、Oracle、PostgreSQL、SQL Server 为 100%；MySQL/MariaDB 约 98% |
| Export | Dameng、Oracle、PostgreSQL、SQL Server 为 100%；MySQL/MariaDB 约 97% |
| Import | Dameng、Oracle、PostgreSQL、SQL Server 为 100%；MySQL/MariaDB 约 96% |
| Run File | Dameng、Oracle、PostgreSQL、SQL Server 为 100%；MySQL/MariaDB 约 96% |
| Transport | Dameng、Oracle、PostgreSQL、SQL Server 约 100%；MySQL/MariaDB 约 91% |

### 3.3 已存在的公共基础

`fx-db` 已经提供了一部分公共能力：

- `DBDataDumpHandler`
- `DBDataExportHandler`
- `DBDataImportHandler`
- `DBDataTransportHandler`
- `DBDataRunFileHandler`
- CSV/Excel/JSON/TXT/XML Reader
- 通用导出配置、导入配置、传输对象
- 文件类型、分隔符、日期格式等通用控件
- `DBDialect`、`DBFeature`

这些基础可以继续复用，但目前还没有统一：

- 页面模板
- Controller 分步流程
- 通用对象选择 DTO
- 能力驱动的 UI
- 跨操作的数据访问适配器
- 方言上下文传递

## 4. 当前代码结构

### 4.1 页面层

每个数据库通常有：

- `shell<DB>DataDump.fxml`
- `shell<DB>DataExport.fxml`
- `shell<DB>DataImport.fxml`
- `shell<DB>DataRunSqlFile.fxml`
- `shell<DB>DataTransport.fxml`

Mongo 使用 `shellMongoRunScriptFile.fxml`；Redis、Valkey、ZK 只有 Import/Export/Transport。

### 4.2 Controller 层

Controller 基本都直接继承 `StageController`，并重复实现：

- 窗口初始化
- 步骤切换
- 后台线程启动和停止
- Counter 与进度显示
- 文件选择
- 参数收集
- Handler 创建与配置
- 异常与消息展示
- 关闭窗口时停止线程

Export 通常重复 5 步：

1. 文件类型
2. 对象选择
3. 表和字段选择
4. 格式与导出选项
5. 执行与消息

Import 通常重复 5 步：

1. 文件类型
2. 导入文件
3. 文件格式选项
4. 导入模式
5. 执行与消息

Transport 通常重复 4 步：

1. 源与目标连接
2. 传输模式和选项
3. 对象选择
4. 执行与消息

Dump 和 Run File 是单页流程，同样重复窗口生命周期与线程状态管理。

### 4.3 Handler 层

Handler 已经开始继承 `fx-db` 的通用基类，但具体实现仍按数据库复制：

- 元数据读取
- 建表/删表 SQL
- 记录分页
- INSERT 生成
- 字段转换
- 特殊对象导出
- 源到目标写入
- 异常和消息处理

### 4.4 DTO 与 UI

大量 DTO 只是对数据库专有 Column/Record 做浅包装，例如导出表、导出字段、导入文件。大量 UI 类也只是把专有 DTO 填入通用 `FXTableView`、`FXListView`。

### 4.5 ViewFactory

各数据库的 ViewFactory 重复实现数据入口：

- `exportData`
- `importData`
- `dumpData`
- `runSqlFile`
- `transportData`

其中 DB2、Dameng、Oracle、PostgreSQL、SQL Server 的数据入口在替换类型名后几乎完全相同。

## 5. 代码确认后的功能差异

### 5.1 当前传输不是跨数据库类型传输

当前 Transport Controller 的源和目标使用同一个具体客户端类型，例如 MySQL 到 MySQL、PostgreSQL 到 PostgreSQL。源/目标选择框也使用同一个 `filterMode`。

因此“传输当前数据库方言”当前更准确地说是：

- 源客户端方言
- 目标客户端方言
- 当前实现要求两者属于同一数据库类型
- 传输逻辑可以按该方言生成 DROP/CREATE/INSERT 等语句

跨 MySQL 到 PostgreSQL 之类的异型传输目前没有完整类型映射、DDL 转换和值转换，不能只通过增加一个 dialect 参数实现。

### 5.2 自定义类型的传输方式并不统一

- DB2：先检查目标是否缺少类型，再按依赖传输。
- Dameng、Oracle、PostgreSQL、SQL Server：传输开始阶段自动处理类型。
- MySQL/MariaDB：没有独立自定义类型对象，使用原生列类型/ENUM 等。
- Mongo：没有关系型自定义类型。
- H2、SQLite：当前没有独立自定义类型传输。

因此自定义类型不能简单等同于一个普通的 Transport 页签。部分数据库是“自动前置步骤”，部分数据库没有该概念。

### 5.3 H2 与 SQLite 没有数据库/模式切换步骤

H2、SQLite 使用文件型或本地数据库上下文，导出和导入页面没有关系型服务端数据库的模式选择项。其 Dump 还会自动处理索引、视图、触发器等附属对象。

这说明通用 Controller 不能假设每个数据库都有 schema 选择器，应按 capability 决定是否显示 Scope 控件。

### 5.4 Mongo 不是关系型表的简单别名

- 导出对象是 collection。
- 导入目标是 collection。
- Dump 同时处理 collection 和 JavaScript function。
- Transport 支持 collection 与 function。
- 文件类型包含 JS，且 Run File 是脚本执行，不是 SQL。
- Mongo 记录是文档，不应强制转换为 SQL Column/Table 语义。

Mongo 可以复用页面骨架和任务流程，但需要独立的数据适配器和文案。

### 5.5 Redis/Valkey 是键值工作流

Export/Import/Transport 的共同参数包括：

- DB index
- key pattern
- key type
- TTL
- exists policy
- backup file format

它们不应被硬塞进关系型表/字段选择模型。Redis 与 Valkey 之间可以共享一套键值页面和 Controller。

### 5.6 ZK 是节点树工作流

ZK 的参数包括：

- node path
- charset
- ACL
- exists policy
- create/set 前缀

ZK 需要节点型适配器，但窗口生命周期、步骤、状态、线程和文件选择仍可复用。

### 5.7 H2/SQLite 的部分对象是表依赖

H2/SQLite 的 Dump 会在表对象之外自动写入：

- index
- trigger
- view

这些对象可能没有独立选择页签。能力模型应区分：

- 用户可选择对象
- 自动跟随对象

## 6. 建议的能力模型

建议在 `cn.oyzh.easyshell.db.data` 下维护数据工作流特性，而不是继续扩展 `fx-db.DBFeature`。

原因：

- `fx-db.DBFeature` 应保持跨模块的基础数据库能力。
- 数据导入/导出/传输能力包含 Easyshell 的对象类型、文件格式和 UI 语义。
- 两者职责不同，混在一起会导致 fx-db 反向依赖 Easyshell 概念。

### 6.1 建议枚举

`ShellDataOperation`

- DUMP
- EXPORT
- IMPORT
- TRANSPORT
- RUN_FILE

`ShellDataScopeType`

- DATABASE
- SCHEMA
- FILE_DATABASE
- KEYSPACE
- NODE_PATH

`ShellDataObjectType`

- TABLE
- COLLECTION
- VIEW
- FUNCTION
- PROCEDURE
- TRIGGER
- SEQUENCE
- EVENT
- CUSTOM_TYPE
- INDEX
- KEY
- NODE

`ShellDataFormat`

- SQL
- JS
- JSON
- XML
- CSV
- EXCEL
- HTML
- TXT

### 6.2 建议能力对象

每个方言对应一份不可变能力描述：

- 支持的操作
- 作用域类型
- 各操作支持的对象类型
- 各操作支持的格式
- 是否支持字段选择
- 是否支持结构与数据切换
- 是否支持 continue-on-error
- 是否支持 TTL
- 是否支持 ACL
- 是否支持 charset
- 是否支持 skip/update policy
- 特殊文案键

运行期 API：

- `ShellDBDataCapabilities resolve(DBClient client)`
- `ShellDBDataCapabilities resolve(ShellConnect connect)`

`resolve(client)` 允许处理版本相关能力。例如 MySQL CHECK 约束依赖版本；静态注册表可以保存默认值，最终由客户端能力做覆盖。

### 6.3 建议的数据上下文

不要在页面之间只传一个字符串 `dialect`。建议传完整上下文：

- 源客户端
- 目标客户端，可选
- 源方言
- 目标方言
- 源作用域
- 目标作用域
- 操作类型
- 能力集合
- 当前对象名称
- UI 文案语义

这样可以避免 Controller 内继续出现大量 `instanceof ShellMysqlClient` 和数据库名称判断。

## 7. 数据库数据能力矩阵

下表来自当前 Handler、Controller 和 FXML 的实际实现。

| 数据库 | 作用域 | Dump 对象 | Transport 可选择对象 | Export 单元 | Import 目标 | Run File | 特殊能力 |
|---|---|---|---|---|---|---|---|
| Dameng | Schema | Type、Table、View、Function、Procedure、Trigger、Sequence | Table、View、Function、Procedure、Trigger、Sequence；Type 自动前置 | Table | Table | SQL | Identity |
| DB2 | Schema | Type、Table、View、Function、Procedure、Trigger、Sequence | Table、View、Function、Procedure、Trigger、Sequence；Type 自动前置 | Table | Table | SQL | Identity restart |
| H2 | Database/Schema | Table；View、Index、Trigger 跟随 Dump | Table、View | Table | Table | SQL | 表依赖自动导出 |
| MariaDB | Database | Table、View、Function、Procedure、Trigger、Event | Table、View、Function、Procedure、Trigger、Event | Table | Table | SQL | Event |
| MySQL | Database | Table、View、Function、Procedure、Trigger、Event | Table、View、Function、Procedure、Trigger、Event | Table | Table | SQL | Event、版本化 CHECK |
| Mongo | Database | Collection、Function | Collection、Function | Collection | Collection | JavaScript | JS 导出、脚本运行 |
| Oracle | Schema | Type、Table、View、Function、Procedure、Trigger、Sequence | Table、View、Function、Procedure、Trigger、Sequence；Type 自动前置 | Table | Table | SQL | PDB/Schema 检查 |
| PostgreSQL | Schema | Type、Table、View、Function、Procedure、Trigger、Sequence | Table、View、Function、Procedure、Trigger、Sequence；Type/Sequence 自动前置 | Table | Table | SQL | Type、Sequence |
| SQLite | Database file | Table；View、Index、Trigger 跟随 Dump | Table、View | Table | Table | SQL | 表依赖自动导出 |
| SQL Server | Schema | Type、Table、View、Function、Procedure、Trigger、Sequence | Table、View、Function、Procedure、Trigger、Sequence；Type/Sequence 自动前置 | Table | Table | SQL | Type、Sequence |
| Redis | DB index | 不提供 Dump | Key | Key | Key | 不支持 | TTL、key type、pattern |
| Valkey | DB index | 不提供 Dump | Key | Key | Key | 不支持 | TTL、key type、pattern |
| ZK | Node path | 不提供 Dump | Node | Node | Node | 不支持 | ACL、charset、path |

### 7.1 文件格式

| 类型 | Export | Import |
|---|---|---|
| SQL 关系型 | SQL、JSON、XML、CSV、HTML、XLS、XLSX、TXT | JSON、XML、CSV、Excel、TXT |
| Mongo | JS、JSON、XML、CSV、HTML、XLS、XLSX、TXT | JSON、XML、CSV、Excel |
| Redis/Valkey | JSON、XLS、XLSX、XML、CSV、HTML | JSON、Excel、XML、CSV |
| ZK | JSON、XLS、XLSX、XML、CSV、TXT、HTML | JSON、Excel、XML、CSV |

## 8. 建议目标结构

### 8.1 FXML

目标目录：

`../src/main/resources/fxml/db/data`

建议核心页面：

- `shellDBDataDump.fxml`
- `shellDBDataExport.fxml`
- `shellDBDataImport.fxml`
- `shellDBDataRunFile.fxml`
- `shellDBDataTransport.fxml`

如果评估后认为“一套超级页面”分支过多，可以使用两种补充变体：

- `shellDBKeyValueDataExport/Import/Transport.fxml`
- `shellDBNodeDataExport/Import/Transport.fxml`

仍统一放在 `fxml/db/data` 下。

推荐先尝试“通用页面 + capability 控制可见性”：

- 关系型、Mongo 共用主流程。
- Redis/Valkey 使用同一套列表/键值选项区域。
- ZK 使用节点选项区域。
- transport 对象页签由 capability 动态生成，不再在 FXML 中硬编码 sequence/event 是否存在。

### 8.2 Controller

建议包：

`cn.oyzh.easyshell.controller.db.data`

建议类：

- `ShellDBDataDumpController`
- `ShellDBDataExportController`
- `ShellDBDataImportController`
- `ShellDBDataRunFileController`
- `ShellDBDataTransportController`
- `AbstractShellDBDataController`
- `ShellDBDataStepController`

通用 Controller 负责：

- 窗口显示/隐藏
- 步骤切换
- 后台执行与停止
- Counter 和状态
- 参数模型
- 能力驱动 UI
- 调用统一工作流服务

### 8.3 数据适配器

建议包：

`cn.oyzh.easyshell.db.data`

不建议建立包含几十个空方法的单一巨型接口。建议按能力拆分：

- `ShellDataObjectProvider`
- `ShellDataRecordProvider`
- `ShellDataDefinitionProvider`
- `ShellDataScriptProvider`
- `ShellDataKeyValueProvider`
- `ShellDataNodeProvider`

再提供一个组合入口：

- `ShellDataAdapter`
- `ShellDataAdapterFactory`

这样各数据库只实现自己支持的部分，Controller 根据 capability 使用对应 provider。

### 8.4 通用 DTO/UI

建议用统一对象替换数据库专有浅包装：

- `ShellDataObjectRef`
- `ShellDataScopeRef`
- `ShellDataExportTable`
- `ShellDataExportColumn`
- `ShellDataImportFile`
- `ShellDataTransportSelection`

UI 使用：

- 通用 `DBDataTransportNameListView`
- 通用导出表 TableView
- 通用字段 CheckListView
- 通用 Scope ComboBox

不要再创建 `ShellDb2DataExportTableTableView`、`ShellMysqlDataExportTableTableView` 这类只改泛型类型的类。

### 8.5 Handler/Service

现有 `DBData*Handler` 可以继续演进为通用服务，但建议分阶段：

1. 先抽通用表格 Dump/Export/Import。
2. 再抽 Transport 的 Table/View/Data 流程。
3. 保留数据库特有的 DDL、Function、Procedure、Trigger、Sequence、Event、Type 策略。

高价值公共部分：

- 分页读取
- 批量插入
- 表/字段选择
- 文件 Reader/Writer 选择
- 任务停止与异常收集
- 文件头尾
- Counter 更新
- 对象依赖排序框架

方言策略应处理：

- 标识符包装
- DROP/CREATE 语法
- Identity/Sequence 处理
- Routine 分隔符
- Trigger/View/Event DDL
- 值序列化
- 特殊类型转换

## 9. 方言与能力传递方案

入口建议统一为：

- `ShellDBDataViewFactory.dump(client, scope, object)`
- `ShellDBDataViewFactory.export(client, scope, object)`
- `ShellDBDataViewFactory.importData(client, scope)`
- `ShellDBDataViewFactory.runFile(client, scope)`
- `ShellDBDataViewFactory.transport(sourceConnect, sourceScope)`

ViewFactory 内部：

1. 从客户端读取 `getDialect()`。
2. 从 Registry 解析 capability。
3. 构造 `ShellDataSourceContext`。
4. 把上下文作为 Stage 属性传给通用 Controller。

Controller 不应根据数据库名称决定显示什么，而应根据 capability。

Transport 需要单独的源/目标上下文。第一阶段仍要求 source dialect 与 target dialect 相同，并显式校验。跨方言传输另行设计。

## 10. 推荐迁移步骤

### 阶段 0：建立能力模型和兼容入口

- 新增 capability/registry。
- 为每个数据库填写实际能力。
- 新增统一 ViewFactory 入口。
- 旧 ViewFactory 暂时委托新入口，验证行为不变。

### 阶段 1：Dump 与 Run File

优先处理，因为页面和 Controller 重复最高、业务状态最少。

- 新建两个通用 FXML。
- 新建两个通用 Controller。
- SQL 与 Mongo 通过 capability 切换文案和后端 service。
- 删除对应旧页面和 Controller。

### 阶段 2：Export 与 Import

- 建立通用 DTO 和 TableView/CheckListView。
- 抽出 5 步流程。
- 支持 SQL、Mongo 的字段/集合模型。
- 加入 Redis/Valkey 和 ZK 的扩展区域。

### 阶段 3：Transport

- 动态生成对象页签。
- 抽出连接、步骤、Counter、停止逻辑。
- 保留各数据库 transport strategy。
- 明确同方言限制。

### 阶段 4：Handler 深度公共化

- 抽表格结构导出、记录分页、批量插入。
- 抽通用 Dump/Export/Import 服务。
- 将 Function/Procedure/Trigger/Sequence/Event/Type 保留为策略。

### 阶段 5：清理

- 删除重复 FXML。
- 删除重复 Controller。
- 删除浅包装 DTO/UI。
- 收缩旧 ViewFactory 数据入口。
- 更新文档和测试矩阵。

## 11. 测试与验收

### 11.1 单元测试

- capability registry 对照表测试。
- 方言到 capability 的解析测试。
- 同方言 transport 校验。
- 通用 DTO 与字段选择模型测试。
- 文件格式可用性测试。

### 11.2 FXML 冒烟测试

每个数据库至少验证：

- 页面能加载。
- 能力控制的对象页签正确显示/隐藏。
- Scope 选择器正确显示。
- 文件格式选项正确显示。
- 专属选项不会错误出现。

### 11.3 集成测试

关系型数据库：

- Dump Database。
- Dump Table：结构和数据、仅结构。
- Export：SQL、JSON、XML、CSV、HTML、Excel、TXT。
- Import：JSON、XML、CSV、Excel、TXT。
- Run File：成功、失败继续、失败停止。
- Transport：Table、View、Function、Procedure、Trigger、Sequence；支持 Type 的数据库验证 Type 前置。

Mongo：

- Dump Collection。
- Dump Function。
- Export/Import Collection。
- Transport Collection/Function。
- Run JavaScript File。

Redis/Valkey：

- 多 key type。
- pattern。
- TTL 保留/不保留。
- skip/update policy。
- 多 DB index。

ZK：

- 节点路径。
- charset。
- ACL。
- skip/update policy。

### 11.4 回归原则

这是跨数据库的大型重构，不适合只做简单编译。建议：

- 每个阶段做该阶段数据库集成测试。
- 每阶段结束做一次所有数据库的页面加载和核心操作冒烟。
- 最终再做一次完整数据工作流矩阵。

## 12. 主要风险

- 泛型擦除与 JavaFX TableView 泛型限制。
- Provider DTO 与通用 DTO 的双向转换遗漏。
- 各数据库 DDL 和值的序列化差异。
- H2/SQLite 的附属对象自动导出容易被错误当成可选择对象。
- Mongo 文档模型不应被过度 SQL 化。
- MySQL/MariaDB 版本能力不能只靠静态矩阵。
- “同方言传输”与“跨方言传输”容易混淆。
- StageManager FXML 固定路径和窗口去重键需要兼容。
- 一次性删除所有旧 Controller 风险过高。

## 13. 建议确认项

开始实施前建议确认：

1. 是否采用“每种操作一个通用页面”的 5 页面方案，还是采用“通用主流程 + KeyValue/ZK 变体”的 8 至 11 页面方案。
2. 是否先只统一关系型数据库，再单独迁移 Mongo、Redis/Valkey、ZK。
3. 是否确认当前 Transport 继续只支持同数据库类型。
4. 是否把自定义类型视为自动前置能力，而不是通用可选择页签。
5. 是否需要保留旧 FXML/Controller 名称作为兼容入口。
6. 是否优先降低页面/Controller 重复，再分阶段处理 Handler 内部重复。

## 14. 推荐决策

建议采用以下组合：

- 页面：先建立 5 个通用核心 FXML，Redis/Valkey 与 ZK 允许在 `fxml/db/data` 下拥有少量变体。
- Controller：关系型与 Mongo 共用，KeyValue 共用，ZK 使用节点型通用 Controller。
- 能力注册：放在 `cn.oyzh.easyshell.db.data`。
- 方言：使用实际客户端 `getDialect()`，封装为源/目标数据上下文。
- Transport：第一阶段只支持同方言，并明确报错。
- Handler：先统一 UI 与工作流，再逐步抽表格级公共逻辑，保留对象级策略。

该方案能消除当前最大规模的复制代码，同时避免为了追求“一个页面支持所有数据库”而制造另一个巨型条件分支。

## 15. 全类型完全统一可行性补充

Redis、Valkey 和 ZK 是否可以纳入完整统一，结论是：可行，而且建议纳入。

需要先明确“完全统一”的含义：

- 统一操作入口
- 统一窗口生命周期
- 统一分步流程
- 统一进度、状态、停止和错误处理
- 统一能力注册
- 统一 DTO 和选择模型
- 统一 Controller Shell
- 统一 provider adapter 契约

不等于：

- 所有数据库使用完全相同的底层读写算法
- 所有数据库共享同一份 DDL 生成器
- 所有数据库天然支持跨类型传输
- 页面中不出现任何条件

正确的目标应是“统一框架 + 明确扩展点”，而不是“一个 Controller 内根据数据库名称执行几十个 if/else”。

### 15.1 Redis 与 Valkey

Redis 与 Valkey 的实际代码重复度极高：

| 文件 | 归一化相似度 |
|---|---:|
| Export FXML | 100% |
| Import FXML | 99.98% |
| Transport FXML | 100% |
| Export Controller | 99.49% |
| Import Controller | 99.25% |
| Transport Controller | 99.53% |
| Export Handler | 93.42% |
| Import Handler | 79.78% |
| Transport Handler | 98.98% |

除包名、客户端类型、SVG、i18n key 和少量命令状态处理外，两者基本是复制关系。

建议：

- Redis/Valkey 共用同一套 Import/Export/Transport 页面。
- 共用同一个 Controller。
- 共用 `ShellKeyValueDataAdapter` 接口。
- Redis/Valkey 各自只提供客户端适配器和少量命令差异。
- 通过 capability 标记支持的命令、类型和格式。

Redis 与 Valkey 可以做到接近完全统一。

### 15.2 ZK

ZK 与 Redis/Valkey 的业务对象明显不同，不适合直接共享 key 表单，但其外层流程高度一致：

- 文件选择
- 导入模式
- exists policy
- charset
- 导入/导出/传输步骤
- 线程
- 停止
- Counter
- 状态和错误消息
- 窗口关闭行为

ZK 真正独有的是：

- node path
- ACL
- create/set 前缀
- 节点递归

建议：

- ZK 复用统一 Controller 外壳和任务生命周期。
- ZK 使用 `ShellNodeDataAdapter`。
- ZK 页面使用统一 Export/Import/Transport 主框架。
- 节点专属参数进入独立的 `NodeDataSection`，不再复制整个 Controller。

ZK 可以纳入完全统一，但应采用“公共框架 + 节点内容策略”，而不是与 Redis/Valkey 共用同一份字段模型。

### 15.3 全类型统一的推荐形态

建议仍然保持每种操作一个核心 FXML：

- `shellDBDataDump.fxml`
- `shellDBDataExport.fxml`
- `shellDBDataImport.fxml`
- `shellDBDataRunFile.fxml`
- `shellDBDataTransport.fxml`

页面采用“公共壳 + 内容 Section”：

公共壳负责：

- 标题和连接信息
- 步骤导航
- 文件选择
- 进度和消息
- 开始/停止/关闭

内容 Section 按数据库能力选择：

- `TableDataSection`：关系型表、字段
- `DocumentDataSection`：Mongo collection/document
- `KeyValueDataSection`：Redis/Valkey key/type/TTL
- `NodeDataSection`：ZK path/ACL/charset
- `ScriptDataSection`：SQL 或 JavaScript 文件运行

五个核心 FXML 可以保持唯一，内部通过一个 `contentHost` 放置 Section。Section 尽量共享布局，不使用数据库名称判断。

也可以选择“五套超级 FXML”的另一种实现：

- 所有 Section 同时写在同一个 FXML 中。
- Controller 根据 capability 设置 visible/managed。

该方式 FXML 文件数最少，但单文件会较大，容易形成隐藏控件迷宫。推荐使用公共壳加 Section，而不是无限堆叠隐藏控件。

### 15.4 Redis/Valkey/ZK 与关系型统一到什么层

| 层 | 可否完全统一 | 说明 |
|---|---|---|
| 窗口生命周期 | 可以 | StageController 基类或组合服务 |
| 步骤流程 | 可以 | 步骤由 capability 配置 |
| 线程/停止/状态 | 可以 | 统一 Task/Progress 模型 |
| 文件选择 | 可以 | 统一文件和格式能力 |
| 能力注册 | 可以 | 所有类型进入同一 Registry |
| DTO 外壳 | 可以 | 对象引用、Scope、格式、策略通用 |
| 字段/对象内容 | 部分统一 | Table/Key/Node/Document 使用不同 Section |
| 底层读取写入 | 不能完全统一 | 使用 Provider Adapter |
| 跨类型传输 | 不能直接统一 | 需要类型映射，另立项目 |

结论：外层可以 90% 以上统一；底层读取和特殊语义应保留约 10% 至 30% 的适配器代码。

### 15.5 修改后的推荐

建议把目标提升为“全类型统一框架”，但仍分阶段实施：

1. 建立全类型 capability registry。
2. 建立五个通用操作入口。
3. 先迁移关系型数据库，因为页面重复最大、验证样本最多。
4. 立即合并 Redis 与 Valkey，阻止继续复制。
5. 迁移 Mongo，验证 Document Section。
6. 迁移 ZK，验证 Node Section。
7. Handler 层按 Table/KeyValue/Node/Document 四类逐步公共化。

实施顺序上也可以先做 Redis/Valkey，因为收益确定、业务面较窄，可作为通用 Controller 与 Section 模型的低风险试点；完成后再迁移关系型数据库。

### 15.6 可行性结论

- Redis/Valkey：可行性很高，建议完全合并。
- ZK 纳入统一框架：可行性高，但应保留 NodeDataAdapter 和 NodeDataSection。
- Mongo 纳入统一框架：可行性高，保留 DocumentDataAdapter。
- 13 种数据库进入统一入口和能力模型：可行。
- 5 个操作页面覆盖所有数据库：可行。
- 所有底层数据算法共用一份实现：不可行，也不应追求。

最大风险不是 Redis/Valkey/ZK 本身，而是迁移期间新旧页面并存导致入口不一致。应通过统一 ViewFactory 入口控制新窗口，并用能力注册表做双轨期校验，确保同一操作不会随机打开旧页面或新页面。
