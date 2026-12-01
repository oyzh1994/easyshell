# 数据库数据工作流统一说明（JDBC + MongoDB）

本次重构把「导入 / 导出 / 传输 / 转储 / 运行文件」五条数据工作流的页面与流程收敛为一套，
各数据库只保留差异实现。范围只包含 JDBC 系数据库与 MongoDB，**不包含 ZK、Redis、Valkey**。

## 1. 总体结构

```
cn.oyzh.easyshell.db.data
├── ShellDataObjectType                  对象类型（表/视图/函数/过程/触发器/序列/事件/自定义类型）
├── ShellDataCapabilities                能力模型：对象类型、导入导出格式、文件后缀、对象名称文案
├── ShellDataCapabilitiesRegistry        按方言注册能力（10 种数据库）
├── ShellDBDataViewFactory               统一入口：dumpData / exportData / importData / runFile / transportData
├── adapter
│   ├── ShellDataAdapter                 适配器接口（数据库差异的唯一出口）
│   ├── ShellDataAdapters                按客户端类型/方言显式解析，无反射
│   └── Mysql/Mariadb/Dameng/Db2/H2/Oracle/Postgresql/Sqlite/SqlServer/Mongo DataAdapter
├── dto
│   ├── ShellDataExportTable             导出表（名称、字段、字段勾选、文件路径、原始对象）
│   ├── ShellDataImportFile              导入文件（文件、目标对象、库名、适配器）
│   ├── ShellDataExportOptions           导出参数载体
│   └── ShellDataImportOptions           导入参数载体
└── ui
    ├── ShellDataDBComboBox              库/模式下拉框
    ├── ShellDataExportTableTableView    导出对象列表
    ├── ShellDataExportColumnListView    导出字段列表
    └── ShellDataImportFileTableView     导入文件列表
```

页面与控制器：

```
resources/fxml/db/data/shellDBDataDump.fxml        → controller.db.data.ShellDBDataDumpController
resources/fxml/db/data/shellDBDataExport.fxml      → controller.db.data.ShellDBDataExportController
resources/fxml/db/data/shellDBDataImport.fxml      → controller.db.data.ShellDBDataImportController
resources/fxml/db/data/shellDBDataRunFile.fxml     → controller.db.data.ShellDBDataRunFileController
resources/fxml/db/data/shellDBDataTransport.fxml   → controller.db.data.ShellDBDataTransportController
```

## 2. 页面与流程

公共页面以原 MySQL 页面为模板逐行复制，仅替换三处：

1. `fx:controller` 换成统一控制器；
2. Provider 专用库下拉框换成 `ShellDataDBComboBox`；
3. Provider 专用导出表/字段/导入文件控件换成 `db.data.ui` 下的公共控件。

步骤、按钮、提示文案、`groupId` 分组显示逻辑、多步骤切换顺序与原页面完全一致，
因此导入导出传输转储的操作路径没有任何变化。

两处按能力做的运行时适配：

- 导出文件类型单选按钮：`ShellDataCapabilities.exportFormats()` 决定显示哪些，
  公共页面额外保留一个 `js` 单选，仅 MongoDB 显示，关系型库自动隐藏；
- 导入文件类型单选按钮：`importFormats()` 决定显示哪些（MongoDB 与关系型库均支持 `txt`）；
- 导入页面「目标名称」列文案：由 `objectLabelKey()` 决定，关系型为「表名」、MongoDB 为「集合名」。

传输页签（类型/表/视图/函数/过程/触发器/序列/事件）八个页签全量写在 FXML 中，
由 `supportTransportObject()` 在打开时移除不支持的页签，效果等同于原来各库各自的页签集合：

| 数据库 | 传输对象 |
| --- | --- |
| MySQL / MariaDB | 表、视图、函数、过程、触发器、事件 |
| Dameng / DB2 / Oracle / PostgreSQL / SQLServer | 类型、表、视图、函数、过程、触发器、序列 |
| H2 / SQLite | 表、视图 |
| MongoDB | 集合、函数 |

自定义类型只参与「转储 / 传输 / 运行文件」：转储和运行文件按 SQL 结构处理，
传输页面提供类型勾选；「导出 / 导入」始终只处理表或集合数据，不包含类型结构。
传输页签中的 `null` 选择表示旧入口自动补齐依赖类型，空列表表示用户明确取消全部类型，
非空列表只传输勾选类型。

## 3. 新旧对照

| 操作 | 旧入口（已停用） | 新入口 |
| --- | --- | --- |
| 转储 | `Shell{Mysql,...}ViewFactory.dumpData` | `ShellDBDataViewFactory.dumpData` |
| 导出 | `...ViewFactory.exportData` | `ShellDBDataViewFactory.exportData` |
| 导入 | `...ViewFactory.importData` | `ShellDBDataViewFactory.importData` |
| 运行文件 | `...ViewFactory.runSqlFile` / `runScriptFile` | `ShellDBDataViewFactory.runFile` |
| 传输 | `...ViewFactory.transportData` | `ShellDBDataViewFactory.transportData` |

旧入口方法**签名保持不变**，调用方（树节点、右键菜单等）无需改动；
方法体中的原实现逐行注释保留，末尾改为委托统一入口。

MongoDB 的运行脚本文件并入「运行文件」流程，只是按钮文案与文件过滤器按 `runFileExtension()`
切换为 `base.runScriptFile` 与 `*.js`，流程与关系型库的「运行 SQL 文件」完全一致。

修正了 MongoDB 集合节点「转储」入口的历史问题：原来传 `dumpType=1`（库级），集合名没有生效；
现在传 `dumpType=2`，与关系型库的表节点一致，转储处理器会按 `tableName` 只导出该集合。

## 4. 无反射

- 适配器解析：`ShellDataAdapters.of(client)` 用 `instanceof` 逐个判断，`of(dialect)` 用 `switch`；
- 页面差异：能力注册表用 `EnumMap` 静态注册；
- 处理器创建：每个适配器显式 `new` 自己的 Handler；
- 导出表/字段/导入文件的转换：适配器里显式 `instanceof` + 强转，不使用 `Class.forName`、`Method.invoke`。

## 5. 停用清单（按「保留文件、整体注释」处理）

| 类别 | 数量 | 处理方式 |
| --- | --- | --- |
| 旧数据页面控制器 `controller/<provider>/data/*.java` | 50 | 文件整体注释，文件头注明由统一控制器取代 |
| 旧数据页面控件 `data/<provider>/ui/*.java` | 75 | 文件整体注释，文件头注明不再被引用 |
| 旧数据页面 `fxml/<provider>/data/*.fxml` | 50 | 全文置于一个 XML 注释内，仅打断内部 `--` 分隔符，不附加说明文字 |
| 旧入口实现 `util/<provider>/Shell*ViewFactory` 的五个入口方法 | 58 | 方法体逐行注释，保留签名并委托统一入口 |

保留但仍在使用的 Provider 资产：

- `data/<provider>/dto/*`：导出表/字段/导入文件 DTO，适配器仍在转换与使用；
- `data/<provider>/handler/*`：Dump/Export/Import/RunFile/Transport 处理器，适配器显式创建。

## 6. 新增一种数据库

1. 在 `ShellDataCapabilitiesRegistry` 注册能力（对象类型、导入导出格式、后缀、对象名称文案）；
2. 实现 `ShellDataAdapter`（库列表、对象列表、字段、版本、五个 Handler 的创建与参数回填、DTO 转换）；
3. 在 `ShellDataAdapters` 的两个解析方法里各加一个分支；
4. 页面、控制器、入口无需改动。

## 7. 验证

```bash
mvn -q -DskipTests compile
mvn -q -Dtest=ShellDBDataFxmlTest test
```

`ShellDBDataFxmlTest` 校验：五个公共 FXML 能装载、控制器类型正确、
能力注册表对各库导入导出格式与传输对象集合的裁剪结果与旧页面一致。
