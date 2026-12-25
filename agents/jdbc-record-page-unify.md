# JDBC 表记录 / 视图记录统一页面调研与实现记录

日期：2026-12-01

## 1. 结论

**可以且应该合并为一个页面**：

- 9 种 JDBC 数据库（MySQL、MariaDB、达梦、DB2、Oracle、PostgreSQL、SQL Server、H2、SQLite）现有的表记录页与视图记录页，交互控件和数据操作链路高度同构。
- 两者差异可以收敛为 4 类参数：`view()`、`editable()`、`primaryKey()`、`columns()`，以及一组增删改查委托。
- 没有必要拆成两个页面；拆分只会继续保留 18 套重复 FXML / Controller。
- **Mongo 不纳入本次统一页面**：它是文档模型，字段动态、主键为 BSON `_id`、编辑是整篇 JSON 文档弹窗、分页设置也不同，继续沿用 collection / bucket / view 原有页面。

本次按要求：

- 新页面放在 `../src/main/resources/tabs/db/record`。
- **旧页面、旧 Controller、旧 TabPane、旧 TreeItem 均不改动、不注释、不删除**。
- 通过新入口工厂显式打开新页，等待用户测试与审查后再决定旧代码处理方案。

## 2. 调研依据

### 2.1 现有实现的同构性

每种 JDBC 数据库都各有：

- 表记录页：`tabs/<db>/table/Shell<DB>TableRecordTab{Controller}.java` + `tabs/<db>/table/shell<DB>TableRecordTab.fxml`
- 视图记录页：`tabs/<db>/view/Shell<DB>ViewRecordTab{Controller}.java` + `tabs/<db>/view/shell<DB>ViewRecordTab.fxml`
- 表/视图树节点：`trees/<db>/table/Shell<DB>TableTreeItem.java`、`trees/<db>/view/Shell<DB>ViewTreeItem.java`
- 客户端 CRUD：`Shell<DB>Client.selectRecords/selectRecordCount/insertRecord/updateRecord/deleteRecord`

以 MySQL 为例：

- 表入口：`ShellMysqlTableTreeItem.onPrimaryDoubleClick()` → `ShellMysqlEventUtil.tableOpen()` → `ShellMysqlTabPane.onTableOpen()` → `ShellMysqlTableRecordTab.init()`
- 视图入口：`ShellMysqlViewTreeItem` → `ShellMysqlEventUtil.viewOpen()` → `ShellMysqlTabPane.onViewOpen()` → `ShellMysqlViewRecordTab.init()`
- Controller 中的分页、过滤、新增、编辑、应用、丢弃、删除逻辑几乎逐行相同。

### 2.2 表页与视图页的差异

| 维度 | 表记录页 | 视图记录页 | 统一方式 |
|---|---|---|---|
| 新增/删除/应用/丢弃 | 显示 | 通常隐藏 | `target.editable()` 控制显隐 |
| 导入/导出 | 显示 | 隐藏 | `target.view()` 控制显隐 |
| 字段来源 | `tableTreeItem.columns()` | `viewTreeItem.columns()` | `target.columns()` |
| 主键 | 真实主键或自增列 | 无真正主键，部分库用自增列近似 | `target.primaryKey()`，可为空 |
| 查询 | `selectRecords(param)` | 多数库 `viewRecords(...)`，H2/SQLite 走 `selectRecords` + readonly | `target.selectPage(...)` 委托树节点 |
| 增删改 | `insertRecord/updateRecord/deleteRecord` | 复用同名方法，目标对象换成视图名 | `target.insert/update/updateByOriginal/delete` 委托 |
| 过滤弹窗 | 各库专用 | 与表页共用同一弹窗 | `target.openFilter(...)` 保留原弹窗 |
| 字段说明弹窗 | 各库专用 | 同表页 | `target.showColumnInfo(...)` 保留原弹窗 |
| 分页 | `ShellSetting.getRecordPageLimit()` | 完全相同 | 统一 Controller 保持一致 |

### 2.3 为什么 Mongo 排除

- `ShellMongoClient` 不实现 JDBC 侧统一使用的 `DBClient`，结构不同。
- 集合记录页使用动态列推断、BSON `_id`、JSON 文档弹窗，不是单元格记录编辑。
- 视图记录页只读，分页使用 `getMongoRecordPageLimit()`。
- 强行合并会把文档模型 SQL 化，收益低、风险高。

## 3. 新增结构

### 3.1 页面资源

- `../src/main/resources/tabs/db/record/shellDBRecordTab.fxml`

以 MySQL 表记录页为模板，仅做如下变化：

- `fx:controller` 改为统一控制器。
- 表格控件改为 `ShellDBRecordTableView`。
- 新增/删除包在 `editButtons` 容器内，由 `editable()` 控制显隐。
- 导入/导出包在 `importExportBox` 容器内，由 `view()` 控制显隐。
- 保留刷新、缺主键警告、过滤、分页及原有国际化文案。

### 3.2 Java 文件

| 文件 | 职责 |
|---|---|
| `db/record/ShellDBRecordTarget.java` | 统一记录页差异契约：方言、范围、对象名、列、主键、分页、CRUD、过滤、字段说明、导入导出 |
| `db/record/ShellDBRecordTargets.java` | 显式 `instanceof` 适配 9 库 × 表/视图共 18 种树节点；无反射 |
| `db/record/ShellDBRecordViewFactory.java` | 新页面入口：`open(ShellTabPane, Object treeItem)`，含标签页去重 |
| `db/record/ShellDBRecordUtil.java` | 回查值复制、主键/序列判断 |
| `tabs/db/record/ShellDBRecordTab.java` | 统一 Tab，按 `view()` 切换表/视图图标，标题格式与原页一致 |
| `tabs/db/record/ShellDBRecordTabController.java` | 统一 Controller，承载原 MySQL 表页的完整交互流程 |
| `fx/db/record/ShellDBRecordColumn.java` | 基于 `DBColumn` 的统一列头，字段说明委托目标 |
| `fx/db/record/ShellDBRecordStatusColumn.java` | 统一状态列 |
| `fx/db/record/ShellDBRecordTableView.java` | 统一多选表格、行工厂与移除清理 |

### 3.3 适配方式

`ShellDBRecordTargets.of(treeItem)` 使用显式分支匹配：

- 表节点：`view=false`、`editable=true`
- 视图节点：`view=true`、`editable=item.isUpdatable()`
- MySQL / MariaDB / H2 / SQLite 的 `scope()` 使用 `dbName()`
- 达梦 / DB2 / Oracle / PostgreSQL / SQL Server 的 `scope()` 使用 `schema()`
- CRUD、过滤弹窗、字段说明弹窗继续委托给原树节点与原弹窗，避免重写 SQL
- Mongo 节点返回 `null`，入口工厂给出提示并拒绝打开

## 4. 行为保持一致与归一化点

保持：

- 分页、过滤、Ctrl+S、逐行应用、增删改为原 MySQL 表页流程。
- 无主键时按全字段原始数据更新/删除。
- 主键或序列默认值存在时不显示缺主键警告。
- 视图不可更新时隐藏编辑类按钮，表格单元格不可编辑。

归一化：

- SQLite 旧视图页存在“按钮可见但单元格不可编辑”的不一致；新页统一按 `isUpdatable()` 处理。
- H2 旧视图 FXML 缺少部分 `groupId="action2"`；新页统一使用同一 FXML。
- 缺主键警告按更宽松的规则：`isPrimaryKey() || isAutoIncrement() || isDefaultValueSequence()`。
- 导入/导出统一走 `ShellDBDataViewFactory`，不再调用各库自己的 ViewFactory。

未改变：

- 各库 SQL 生成、参数绑定、连接管理仍由原 Client / TreeItem 负责。
- 保存仍是非事务的逐行操作，与原行为一致。

## 5. 本次未处理的旧代码

以下旧实现全部保留原样，等待用户审查后再决定处理方案：

1. 9 个旧表记录 Tab + 9 个旧视图记录 Tab：`tabs/<db>/{table,view}/Shell<DB>{Table,View}RecordTab.java`
2. 对应的 18 个 Controller。
3. 对应的 18 个 FXML。
4. 18 个表/视图 TreeItem：未实现新接口，仍由新适配层显式包装。
5. 9 个 TabPane 的表/视图打开、重命名、删除、清空等事件订阅：仍指向旧 Tab。
6. 各库记录 DTO、FX 控件、过滤弹窗、字段说明弹窗、Client CRUD：全部保留并复用。

## 6. 测试与验证

本次执行：

```bash
mvn -q -f /Users/oyzh/IdeaProjects/oyzh/easyshell/pom.xml -DskipTests compile
mvn -q -f /Users/oyzh/IdeaProjects/oyzh/easyshell/pom.xml -Dtest=ShellDBRecordFxmlTest test
```

新增测试：

- `../src/test/java/cn/oyzh/easyshell/ui/db/ShellDBRecordFxmlTest.java`
  - 校验新 FXML 可装载且控制器为统一控制器。
  - 校验不支持的节点返回 `null`。
  - 校验主键/序列检测逻辑。

结果：编译通过，定向测试通过。

## 7. 人工测试入口

旧页面入口未改，不会自动切换到新页面。测试时可显式调用：

```java
ShellDBRecordViewFactory.open(tabPane, tableOrViewTreeItem);
```

其中 `tabPane` 为当前 `ShellTabPane`，`tableOrViewTreeItem` 为 9 种 JDBC 数据库的表或视图树节点。Mongo 节点会被拒绝。

## 8. 后续待确认

用户测试与审查后，再按明确方案处理旧页面与旧代码，可选方向：

- 将各库 TabPane 的打开事件统一改到 `ShellDBRecordViewFactory`。
- 旧 Tab / Controller / FXML 整文件注释或委托新入口。
- 旧 TreeItem 是否直接实现 `ShellDBRecordTarget`，从而移除适配层中的显式分支。
- 旧记录 FX 控件、DTO、过滤弹窗是否继续保留供适配层复用。
