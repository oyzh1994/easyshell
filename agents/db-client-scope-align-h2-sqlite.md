# H2 / SQLite 客户端双作用域对齐：结论与遗留待办

> 状态：主体已完成并提交；遗留项登记在案，暂不实施
> 日期：2026-12-05
> 范围：`ShellH2Client`、`ShellSqliteClient` 及其数据工具、SQL 生成器、设计页签的 `dbName` / `schema` 入参对齐
> 提交：fx-base `ca8ba641`、`bb1974df`；easyshell `c24241eda`、`f1d17237f`、`91004a6db`

## 1. 契约结论（后续开发必须遵守）

1. **作用域入口统一走 `DBClient`**。数据库级能力取 `database`（H2 为库、SQLite 为 `main` 等附加库），模式级能力取 `schema`。私有方法不得再自造一套单作用域签名。
2. **H2 是「库 + 模式」两层**：连接上的 database 是 H2 的 catalog（默认取连接文件名），模式是该 catalog 下的 schema。因此 H2 覆写：

   ```java
   @Override
   public String scopeOf(String database, String schema) {
       return this.schemaName(database, schema);
   }
   ```

   不再把 `defaultDatabaseName()`（文件名 `db`）当作模式名传给三参接口，这是此前 `selectIndexes(db, null, table)` 查不到索引的根因。
3. **SQLite 只有默认库 `main`、没有模式**：`schema` 一律传空，作用域由 `database` 承载；`attach` 出来的库同样按 `database` 处理。
4. **H2 的库级能力不要误放宽**。`existIndex` 之类只应存在于模板中的方法，不得在 H2 中额外放开覆盖。
5. 架构约束由 `../src/test/java/cn/oyzh/easyshell/db/DBClientScopeArchitectureTest.java` 守护：
   - `SCOPE_METHODS`：纯双参 `(database, schema)`；
   - `OBJECT_SCOPE_METHODS`：对象级三参 `(database, schema, name)`；
   - 反向断言：不得再声明单作用域 `name(scope)` 形态的新入口。

## 2. 已修复问题（回归基线）

| # | 问题 | 根因 | 落点 |
|---|---|---|---|
| 1 | H2 三参查索引为空 | `defaultDatabaseName()` 被当模式 | `ShellH2Client.scopeOf` 覆写 |
| 2 | H2 列级 CHECK 丢 `checkName` | 列查询未回填约束 | `selectColumns` + `H2ColumnDefinitionParser.enrichColumnChecks` |
| 3 | SQLite 生成列退化为普通列（连带导出/导入 0 行） | `setGeneratedExpression` 未置生成标志 | `SQLiteColumn`：表达式非空即 `DBColumn.super.setGenerated(true)` |
| 4 | SQLite `getType()` 返回 `VARCHAR(20)` | 类型未归一化 | `ShellSqliteColumnUtil` 拆基础类型 + size |
| 5 | 查询树重命名串内容 | 按名称匹配节点 | `ShellDBQueryGroupTreeItem.upsertQuery` 改按 `uid` 匹配，同步 `dbName` / `schema` / `dbIndex` |
| 6 | H2 内联源码触发器 `ClassCastException: ... cannot be cast to org.h2.api.Trigger` | `SourceCompiler` 内部加载器默认父 = 系统加载器，解析到端上另一份 H2 | 驱动隔离加载器新增「父优先共享名单」，登记 `Trigger` / `Aggregate` / `AggregateFunction` |
| 7 | 触发器「静默不建」（数量 1→0、无报错） | `H2Trigger.getDefinition()` 是动作主体，被当成完整 DDL 执行 | dump / transport / `showCreate` 统一 `getCreateDefinition()` 优先、`definition` 兜底 |
| 8 | H2 CSV 导出只有表头、导入 0 行 | 测试把表名当 `dbName` 传入 | `H2ComplexTableIntegrationTest` 改传 `client.schema()` |

## 3. 遗留待办

> 对象族入口（表、库、视图、函数、过程、序列）的对齐情况另见
> [db-client-h2-sqlite-audit.md](db-client-h2-sqlite-audit.md)。

### [ ] H2-TRIGGER-01：H2 触发器页签无法保真编辑 Java 源码触发器

**优先级：P2　状态：登记，暂不实施**

现象：

- H2 表设计页签的触发器表格只能编辑「触发动作主体」（SQL 语句），保存时由 `H2TriggerCreateSqlGenerator` 重新生成 DDL。
- 对手写 Java 源码的触发器（`CREATE TRIGGER ... AS '自定义 Trigger 实现，含自有 fire 逻辑'`），保存页签会把它重建成系统包装的 SQL 版触发器，**原 Java 逻辑被替换且不可恢复**。

技术原因：

- `H2Trigger.triggerBody()` 的反解析只覆盖两种形态：
  1. `CALL 'com.foo.MyTrigger'` —— 取出类名；
  2. 系统自己生成的 `AS '... statement.execute("...") ...'` 源码 —— 反向抽取 SQL 语句。
- 用户自写源码不符合上述任一形态时，`triggerSqlBody()` 返回 `null`，回退到 `BEGIN` 块抽取，得到空串或原文片段；再走生成器即变成 SQL 版 `AS`，原始源码丢失。
- 生成器已有 `CALL` 分支，说明「类名型」触发器不受影响；受影响的是**内联源码型**。

建议方向（未实施）：

1. `H2Trigger` 增加 `sourceDefinition` 字段，保存从 `getCreateDefinition()` 解析出的**原始 `AS` 字面量**（含 `U&'...'` unicode 文面量的解码前原文）。
2. 表设计页签增加「源码模式」开关：源码模式下直接展示原始源码、只读或原样保存；SQL 模式下才走 `sqlTriggerSource()` 包装。
3. `H2TriggerCreateSqlGenerator` 在源码模式下输出原始 `AS '<source>'`，不再做 SQL 语句包装；空主体时应保留原始源码而不是抛 `IllegalArgumentException`。
4. 补充回归用例：手写 `fire` 逻辑的触发器 → 页签打开 → 保存 → 重新读取，`getCreateDefinition()` 与原始 DDL 语义一致。

## 4. 验证与回归

- 架构契约：`DBClientScopeArchitectureTest` 7/7 通过。
- 综合回归：`-Dtest='cn.oyzh.easyshell.h2.**,cn.oyzh.easyshell.sqlite.**,cn.oyzh.easyshell.driver.**,cn.oyzh.easyshell.db.**'` → **319 例，0 失败**，1 例既有 Skip。
- 基线比对方式：`git worktree add /tmp/easyshell-head HEAD` 跑基线 → 失败数 10（H2）/ 12（SQLite）→ 逐项清零，确认无新增回归。

## 5. 边界与注意事项

- 驱动隔离加载器的「共享父类」名单只登记**必须与编译期保持同一类身份**的接口（当前仅 `org.h2.api.Trigger` / `Aggregate` / `AggregateFunction`，已核对 2.4.240 与 2.5.252 签名一致）。**不要扩大到整个 `org.h2.api`**：`ErrorCode` 等常量类跨版本可能新增字段，共享后会 `NoSuchFieldError`。
- 共享语义是「父加载器能加载就优先父，加载不到回退驱动自带」，不是全量 child-first，也不是全量 parent-first。
- H2 与 SQLite 的数据导入/导出处理器接收的是**作用域名**，不是表名；传错不会报错，只会静默产出空数据。
