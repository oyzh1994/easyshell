---
name: database-integration-testing
description: Implement, verify, or review an EasyShell database adapter end to end. Use when adding a database client, migrating JDBC providers, fixing dialect/metadata behavior, or building complex-type and schema-object lifecycle integration tests.
---

# Database Integration and Testing

Deliver a database adapter that works through the application's own client API, not
only through direct JDBC. Treat a skipped live test as unverified.

## Required invariants

- Exercise business behavior through the concrete client entry point, such as
  `ShellDb2Client`, `ShellOracleClient`, or `ShellPostgresqlClient`.
- Keep direct references to database driver implementation classes out of client
  business code. Use the provider manager and generic JDBC/reflection facilities.
- Run query, view, import, export, transport, insert, update, and delete tests against
  a real database. Direct JDBC is acceptable only to prove a database-level behavior
  or diagnose a server limitation.
- Use unique schemas or tables, create them from the client, and remove them after the
  test class. Do not leave fixture rows behind after a passing run.
- Assert that the live environment was used. JUnit `Assume` may skip an unavailable
  database, but a passing report must show a non-zero executed test count. Check the
  credential defaults of every live test class first: a blank password default turns a
  class-level `Assume` into a silent skip that still reports green.
- Transport equivalence must be proved by dump → execute the generated SQL file →
  read the values back from a real database. Finding a value in the dump text is
  not proof. Include hostile payloads (quotes, delimiters, BOM, CRLF, control
  characters, Unicode, long text, exact numbers) and assert that unsupported
  capabilities become explicit SKIPs.
- Import/export equivalence must likewise be proved by export → import through the
  real `DataExportHandler` / `DataImportHandler` → read every column back from a
  real database. Cover every registered format, both xls and xlsx through the
  excel channel, custom delimiters, partial-column exports, multi-file batches,
  and stress row counts. Structured formats (JSON) must preserve exact decimal
  values and literal backslashes; text formats may normalize CR and cannot
  distinguish NULL from empty, so encode those limits as explicit SKIPs.
- Transport equivalence must be proved by driving the real `ShellDataAdapter`
  transport handler across source/target scopes and reading every column back from
  the target database. Cover object selection (all / partial / empty), data vs
  structure only, FK parent-child pairs, dependent views, page boundaries with a
  small `selectLimit`, long hostile text, repeat runs, error stop/continue and
  interruption. The UI's `continueWithErrors` flag must be honored by every
  dialect handler; a failed page must not spin on the same offset.
- Query-page coverage must exercise execution, result-tab classification, SQL
  beautification, explain and result-record CRUD through the real `ShellQueryTarget`
  / `ShellDBQueryMainTabController` path and real `client.executeSql`. A query result
  tab must open only for statements that actually return a result-set (columns),
  never for successful DML/DDL that only report an update count. Verify at both the
  result-classification level and the UI tab-count level, with a negative test that
  fails if the tab rule is reverted.
- Query-completion-index coverage must drive real dialect `ShellXxxQueryUtil`
  activation/refresh from a real client executing DDL, then read the index back to
  assert objects appear/disappear. Cover create/drop table and view, SQL-DDL full
  refresh, repeat-activation idempotence, connection isolation and concurrent refresh.
  Critically, after a SQL DDL that targets a non-current database/schema, every
  layered dialect's `refreshIndex` must invalidate the other scopes so reactivating
  them re-loads instead of serving a stale index (object "not appearing"). Guard this
  with a source assertion across all seven layered dialects and a live two-schema test.
- Database/schema lifecycle coverage must model each product's support range explicitly
  (scopeLevel: DATABASE vs SCHEMA; which of create/alter/rename/drop are real vs empty/throw).
  Drive real `DBClient` create/alter/drop + catalog readback through a capability model, and
  explicitly SKIP unsupported operations rather than silently skipping. Cover create/read,
  rename, drop, Chinese/spaced identifiers, duplicate create, drop-with-objects (CASCADE vs
  RESTRICT), drop-absent and repeated create/drop. Mind engine limits that are not defects:
  PostgreSQL reserves the `pg_` schema prefix; MySQL/MariaDB `alterDatabase` changes charset
  (not rename); SQL Server database rename leaves the physical `.mdf` name so the original
  name cannot be immediately reused; Oracle `createSchema` needs a password and treats
  database-as-schema as ORA-01435. A "can create object in schema" probe must be side-effect
  free. Reverse-verify by disabling one dialect's create and confirming the readback scenario
  fails after `mvn clean`.
- Object info pages are read-only but their data source `loadXxxInfo()` performs real catalog
  queries. Smoke-test them with a live client + real tree nodes (not just static shape assertions):
  reflectively invoke `loadXxxInfo` and assert the assembled `ShellInfoXxx` data. Never nest
  `runOnFx` inside `loadInfo` (use `loadInfoDirect` in an FX thread) or it deadlocks. Build the
  tree hierarchy scope → group → object (`ShellDBTablesTreeItem`/`ShellDBViewsTreeItem`) and call
  `tree.setClient`, or dialect overrides using `parent().parent()` throw ClassCast/NPE. Dialects
  override `loadTableInfo`/`loadViewInfo`/`loadFunctionInfo`, so reverse-verify by breaking the
  dialect override actually in effect. SKIP (not FAIL) when the catalog does not expose the object
  (e.g. primary-key indexes, routines absent). Event info needs the `ShellDBEventsTreeItem` group
  under the database scope, and the event body must be valid DDL (`DO 0` is rejected by MySQL and
  MariaDB; use the same `INSERT ...` body as the event lifecycle matrix).
- Every defect fix must update this skill. Add the reusable failure mode, invariant,
  or verification step to the relevant reference before reporting the fix complete.
- Every `xxSelectParam` entry must honor its parameter semantics: a non-empty name field
  narrows to that object, a non-empty table field narrows to that table, both together
  combine with AND, and both empty returns the whole scope. Never bind an empty field as
  a fixed predicate such as `TABLE_NAME = ?` with a `null` value.
- Business-layer handlers must not hand-write structure-changing SQL. Use client methods
  (`dropTableIfExists`, `dropObjectIfExists`, `clearTable`, `setForeignKeyChecks`,
  `setIdentityInsert`, `restartSequence`, ...) instead of literal `DROP` / `DELETE FROM` /
  `SET ...` statements. SQL text generation (dump, formatter, SQL file writer) and the
  user SQL runner are the only allowed exceptions.
- Every contract entry added by `DBClient` must be overridden by each dialect that can
  support it, **with the exact signature** (`createFunction(DBFunctionCreateParam)` is not
  satisfied by a convenience overload `createFunction(XxxRoutine)`). A default empty body
  makes the call look successful while doing nothing. When the dialect genuinely cannot
  support the capability, override and throw a clear exception instead of inheriting the
  silent no-op.
- A function design page reloads with `functionParam(...)` (`setFull(true)`), so the
  routine-parameter reader must expose the dialect's return-value row, not only input
  parameters. DB2 LUW stores a scalar function's return value in `SYSCAT.ROUTINEPARMS`
  as `ORDINAL=0` / `ROWTYPE='C'`; filtering `ORDINAL > 0` drops it, the 返回值 tab then
  looks empty and `alertFunction` fails with “Db2 function return type is required”
  even though the stored DDL is valid. Map that row to `position=0` + `OUT` so
  `Db2Function#setParams` fills `returnParam`; keep table-function row-type rows
  (`ROWTYPE='R'`) and procedure `ORDINAL=0` rows excluded. Before calling the fix
  complete, assert the reloaded object carries the return type and regenerates a
  `RETURNS <type>` clause.
- A contract template that accepts a name must resolve the real object before delegating,
  never pass a freshly built base object (`new DBViewBase()`). Dialects cast the argument
  to their own subtype in `dropView` / record-binding paths, so a base instance fails with
  `ClassCastException` only on real execution.
- Ownership context (`dbName`, `schema`, `tableName`) is injected by the designer after the
  object is loaded, so it must not count as a user edit: write it through
  `DBBaseObject#putContextData`, not `putData`. A catalog object read with a missing owner
  (for example `selectForeignKeys` never fills `dbName`) snapshots `null`; when the design
  page then writes the current database in, `putData` compares `null` with the real name
  and flips the row to dirty, so every loaded row shows `*` before the user touches it.
- Recreating a named constraint keeps the same name, so the drop must run before the add.
  Keep them as two statements in that order; do not assume one `ALTER TABLE` with
  `DROP ... , ADD ...` is accepted. MySQL 8/9 and MariaDB reject the combined form with
  `Duplicate foreign key constraint name`. Assert the generated statement order, and never
  emit an `ALTER TABLE` that has only a table header and no clause.
- A string or binary type must always render a length. Emitting the bare type
  (`MODIFY COLUMN log VARCHAR`) is invalid DDL: MySQL reports a syntax error near
  `NULL COMMENT ...`. Any column whose type needs a length but whose size is empty must fall
  back to `DBColumn#suggestSize()` — in create **and** alter generators, and at the control
  layer whenever the user switches type on an existing column (the old code only filled the
  size for `isCreated()` columns, so editing an existing `TEXT` column into `VARCHAR` reached
  the database without a length).
- A new constraint row must carry a generated default name. `ADD CONSTRAINT `` CHECK (...)`
  and `ADD CONSTRAINT `` FOREIGN KEY ...` are not valid, and the design page validates names
  only after the row exists. Every `addCheck()` / `addForeignKey()` must set the name from
  `DBUtil.genCheckName()` / `DBUtil.genForeignKeyName()` before marking the row created.
- Initial control fill is not a user edit. `typeControl` must attach its selection listener
  *after* the initial `selectFirstIfNull`, otherwise suggestions applied during fill (for
  example the `INT` length 11) are written into the model and every loaded row opens dirty.
- Table options (comment, charset, collation, engine, row format, auto increment) are appended
  after the clause list in the MySQL/MariaDB alter generator, so they need their own separator.
  Clause builders end with `,\n`; deleting the trailing comma *before* the options (the old
  code did) produces `CHECK (...)\n COMMENT = '...'` and MySQL rejects it with
  `syntax error near 'COMMENT = ...'`. Delete the last comma once, after the options are
  appended; never delete it twice and never between clauses and options.
- MySQL 8 caches `information_schema.TABLES` statistics for
  `information_schema_stats_expiry` seconds (default 86400), so `AUTO_INCREMENT` read right
  after `ALTER TABLE ... AUTO_INCREMENT = n` is the **old** value even though
  `SHOW CREATE TABLE` shows the new one. Any metadata reload that must reflect a just-applied
  DDL has to run `SET SESSION information_schema_stats_expiry = 0` on that connection first
  (MySQL 5.x has no such variable — swallow the error). MariaDB has no cache and needs no fix;
  verify per server before "fixing" it.
- When a dialect has no standalone named index objects (QuestDB only supports inline BITMAP `INDEX` on `SYMBOL` columns, edited in the table column panel), do not mount `ShellDBIndexesTreeItem` in the root/database tree: an empty always-zero “索引 (0)” group misleads users. Hide the tree group, keep the column-level indexed toggle, and update the tree-shape test to assert the group is absent.
- A record page's “add row” and filter popup are dispatched by `ShellRecordTargets.createRecord(dialect, columns)` and `createFilter(dialect)`. A new dialect missing from either switch returns `null`; `ShellDBRecordTabController#addRecord` then returns silently, so the toolbar “+” appears to do nothing. Cover the new dialect in `createRecord`, `createFilter`, and `createKey`, and keep a direct assertion that the dialect yields its own `DBRecord` / `DBRecordFilter` type.
- QuestDB record writes hit two traps from the record page: the designated timestamp column is mandatory (omitting it gives `insert statement must populate timestamp`, passing NULL gives `designated timestamp column cannot be NULL`), so default a new/missing/nil designated value to `now()`; and the date/time editors return `java.util.Date`, which pgjdbc cannot type-infer through `setObject` (`Can't infer the SQL type to use for an instance of java.util.Date`), so bind all temporal values as `java.sql.Timestamp` in insert, update and lookup parameters. QuestDB also stores TIMESTAMP as UTC, while pgjdbc returns it as a zone-less `Timestamp` whose wall-clock fields are the UTC value; re-binding that value renders it with the local offset (e.g. `'2026-12-31 13:25:58.394+08'`), so a record update built from values read back from the table silently affects 0 rows. Normalize TIMESTAMP values in `readRecord` by treating the returned fields as UTC (`Timestamp.from(ts.toLocalDateTime().toInstant(ZoneOffset.UTC))`). Same for every `TIMESTAMP` column, not only the designated one. Numeric editors are the same trap on the other side: integer fields yield `BigInteger` and decimal fields yield `BigDecimal`, and pgjdbc's simple query mode renders both as `DECIMAL(76,38)` literals, which QuestDB refuses to cast to `LONG`/`INT`/`DOUBLE`/`FLOAT` (`inconvertible types: DECIMAL(76,38) -> LONG`). Bind parameters by the `DBColumn` type with `setLong/setInt/setShort/setByte/setFloat/setDouble/setBigDecimal`, so `ColumnValue` must carry the column metadata, not just its name. Apply the same UTC normalization to query-result values (`normalizeValue`), otherwise query-tab row updates also miss the row. Two more QuestDB write limits: `UPDATE ... SET` on a `LONG256` column always fails (`Column type LONG256 not supported for updates`, even for NULL), so keep existing-row LONG256 cells read-only and strip LONG256 from update SET values (INSERT still allows it); and wrap BYTE assignments as `CAST(? AS BYTE)` because a raw parameter renders as INT/SHORT and fails (`inconvertible types: INT/SHORT -> BYTE`). Finally, pgjdbc simple mode binds an empty text field as `''` (STRING): blank input in non-text columns (numeric/temporal/boolean/UUID/LONG256/IPV4/BINARY) must be normalized to NULL, otherwise updates fail with `inconvertible types: STRING -> ...` or `invalid IPv4 format`.
- A record page learns about cell edits only through
  `DBStatusListenerManager.getListener(key)`, and the record property queries
  `<dbName|schema>:<tableName>` (`XxxRecordProperty#setChanged`). The record tab must register
  exactly that key — appending `:table` / `:view` makes the lookup return `null`, so the row
  still shows `*` but the save button stays disabled and Ctrl+S is swallowed by the disabled
  guard. The manager keeps a list of listeners per key (a table can have its record page and
  its design page open at once); collapsing it back to one listener per key reintroduces the
  same symptom as soon as a second page registers the same key.
- Cloning a table with records must copy data through an explicit column list that skips
  generated columns (`DBColumn#isGenerated()`, including virtual ones). `CREATE TABLE ... LIKE`
  (MySQL/MariaDB) and `CREATE TABLE ... (LIKE ... INCLUDING ALL)` (PostgreSQL) copy the
  generated column definitions too, so `INSERT INTO clone SELECT * FROM source` gets rejected:
  MySQL/MariaDB say `The value specified for generated column ... is not allowed`
  (MariaDB: error 1906), PostgreSQL says `cannot insert a non-DEFAULT value into column`.
  Oracle/DB2 already filter with `isDmlWritable`, H2/SQLite/SQL Server filter `isGenerated`;
  keep the same shape (`INSERT INTO new (cols) SELECT cols FROM src`) and skip the insert when
  every column is generated. PostgreSQL keeps `OVERRIDING SYSTEM VALUE` right after the column
  list for `GENERATED ALWAYS AS IDENTITY` columns.
- A clone that fails halfway has already created the target table, so the leftover empty table
  makes the retry fail with “table already exists”. Drop the target in the catch block **only**
  when this call created it (track a `created` flag set right after `CREATE TABLE`); never issue
  an unconditional `DROP TABLE IF EXISTS` in that path, otherwise a clone onto an existing name
  deletes the user's table. The same trap applies to a best-effort cleanup helper elsewhere.
- “Numbers can be typed but the decimal point cannot” is an input-filter problem, not a column
  type problem. Verify the control first (`DBNodeUtil.getNode` maps `supportDigits` to
  `DecimalTextField`, and a real `DBRecordProperty#getValue()` accepts a half-width `.`), then
  check the character the keyboard actually produced: with a Chinese IME in Chinese-punctuation
  mode `.` arrives as the full-width `。`, keypads may send `,`, and digits can arrive
  full-width — all rejected silently by the numeric filter (`RegexUtil.isDecimal` is false and
  the filter returns `null`, so nothing is inserted). `DigitalTextField#normalizeChange`
  normalizes those to half-width before validation; keep that normalization in every numeric
  filter and test it by calling `insertText` with the full-width characters.
- A view has no primary key of its own: `information_schema.COLUMNS` leaves `COLUMN_KEY`
  empty for view columns, so the record page warns "missing primary key" even when the base
  table has one. For a single-table updatable view (`IS_UPDATABLE = 'YES'`, exactly one row in
  `VIEW_TABLE_USAGE` or one `FROM` table parsed from `VIEW_DEFINITION`) whose base table has a
  single-column primary key, map that key back onto the projected view column. Accept only a
  plain `` `db`.`table`.`col` AS `alias` `` projection (`ShellViewDefinitionUtil#columnAlias`);
  `id + 1 AS id` must stay unmarked. Multi-table, composite-key, expression and non-updatable
  views stay unmarked too, because the record page locates a row by one primary key and a wrong
  key updates other rows. MariaDB has no `VIEW_TABLE_USAGE`, so its path must fall back to
  parsing `VIEW_DEFINITION`.
- An index object returned by `selectIndexes` carries only the name and table name; its
  `dbName`/`schema` fields are empty. Anything that drops, renames, or re-creates an index
  builds SQL from that object, so the scope must be stamped on entry
  (`ShellIndexTarget#applyIndexScope`, called from the `ShellDBIndexTreeItem` constructor,
  filling only blank fields per `dialect.scopeLevel()`). Skipping this yields
  `DROP INDEX \`idx\` ON null.\`t1\`` and a server-side syntax error that never mentions the
  missing scope. `DBUtil.wrap` also skips a null level instead of concatenating `null`, so a
  missing scope degrades to an unqualified name rather than a literal `null` identifier.
- Re-creating an index under a new name must happen **before** dropping the old one. If the
  create fails (duplicate name, unique index over duplicate rows), the original index has to
  survive; dropping first leaves the table without the index and the error already surfaced.
- The same object-completeness rule applies to triggers: `selectTriggers` in MySQL and MariaDB
  returned trigger objects with **no** `dbName`, unlike tables, views, functions, procedures and
  events, which all set it. `SHOW CREATE TRIGGER \`name\`` is resolved against the connection's
  default database, so an unscoped object opens a connection with no database and the server
  answers `No database selected` (the drop path fails identically). Stamp the scope on entry —
  `ShellTriggerTarget#applyTriggerScope` in the `ShellDBTriggerTreeItem` constructor covers every
  dialect, and MySQL/MariaDB also set `dbName` at the source. Always qualify the name
  (`SHOW CREATE TRIGGER \`db\`.\`trg\``): that form works with no default database, and triggers
  are named per database, so two databases can hold the same trigger name.
- Design pages reuse the query editor for their `definition` editor (view, function, procedure,
  event), but they have no query target, so nothing ever fills `connectId` / index scope. The
  prompt then lists keywords only — typing `INSERT INTO t_` shows functions such as `TRY_CONVERT`
  and never the tables of the open database, while a query tab completes them fine. Every design
  page must call `ShellQueryEditor#bindCompletion(<db/schema tree item>)` during `init`, which
  resolves `ShellQueryTargets.of(item)` and copies the connect id, the **index** scope and the
  activation/readiness hooks. Use `ShellQueryTarget#indexScope()` (not `scope()`): layered dialects
  key the index by `db.schema`. H2 design pages hold a schema node that the target factory does not
  accept, so they bind through `ShellH2QueryUtil#bindCompletion(editor, client)`. Guard this with
  `DesignTabCompletionArchitectureTest`, which resolves controllers from the FXML
  (`fx:controller`) rather than controller fields — several controllers declare the editor as
  `Editor` even though the FXML instantiates a dialect query editor.

## Diagnosis before implementation

- When asked whether behavior is a bug, reproduce it against a live database and
  distinguish a product defect from a database/server constraint before changing code.
- Fix confirmed product defects such as invalid DDL, wrong metadata mapping, corrupt
  state, crashes, or behavior the product already promises. If the adapter cannot
  expose something because the database does not provide it, report the limitation
  and the relevant SQLCODE/SQLSTATE instead of forcing the requested behavior.
- Do not add shadow state, cached display values, synthetic metadata, duplicated
  validation, or special-case branches merely to make an unsupported operation appear
  to work. These workarounds are difficult to maintain and can silently diverge from
  the database.
- Retain a workaround only when it fixes a demonstrated product bug and its state can
  be derived consistently from the database or the product's documented model.

## Workflow

1. Read the provider integration checklist and compare the target database with the
   closest implemented adapter.
2. Implement or verify provider registration, dialect parsing, metadata, DDL, record
   binding, LOB lifecycle, and UI/resource wiring.
3. Build a complex-type fixture containing numeric precision, text, LOB, binary,
   date/time, XML/JSON when supported, identity/defaults, null, and empty string.
4. Add a live client integration test covering the full matrix in the test reference.
5. For table-design work, follow
   [table-design-integration-matrix.md](references/table-design-integration-matrix.md)
   and include preview, catalog read-back, data behavior, and rollback checks.
6. For parameter-entry work, follow
   [param-entry-semantics.md](references/param-entry-semantics.md) and add a
   `paramEntriesHonorNarrowing` case that asserts name-only, table-only, combined, and
   mismatched inputs.
7. For create/alter/rename/clone/drop work on tables, views, sequences, routines,
   indexes, triggers, or types, follow
   [object-lifecycle-integration-matrix.md](references/object-lifecycle-integration-matrix.md)
   and verify behavior after every lifecycle transition. For routine parameter or
   return-value signature edits, also follow §14 of that reference and assert real
   invocation results plus dialect-specific signature rules. For definition edits
   to views, triggers, indexes, or types, also follow §15: inject an invalid
   definition, assert it is rejected, assert the old object is still present and
   usable, then retry with a valid definition. Catalog text alone is not proof.
   For sequence parameter edits, also follow §16: assert both catalog read-back and a
   real `NEXTVAL` probe for min/max/current/increment/cache/cycle/order, reject invalid
   combinations before DDL, and keep capability gaps as explicit SKIPs. For Dameng
   sequence transport/dump, never replay `DBMS_METADATA.GET_DDL('SEQUENCE', ...)`
   verbatim: normalize conflicting `MINVALUE`/`MAXVALUE` against `START WITH` before
   execution, leave `START WITH` and all other options unchanged, and prove it with a
   live create plus first `NEXTVAL` probe because version tolerance of `START == MIN`
   varies.
8. For H2/SQLite and other file-based dialects, run the same live assertions against a
   temporary database file: the behaviour must not be inferred from another dialect. See
   the file-database section of
   [param-entry-semantics.md](references/param-entry-semantics.md).
   For data dump and run-SQL work, follow §17 of
   [object-lifecycle-integration-matrix.md](references/object-lifecycle-integration-matrix.md):
   dump through `ShellDataAdapter`, execute the generated file through the dialect
   `DBDataRunFileHandler`, and assert the round-tripped rows, object families and
   stop/continue semantics against the real database. Keep BOM/CRLF/Unicode and
   dialect literal rules in `ShellDataFileUtil`, not scattered across handlers.
9. Run only the targeted client test first. Fix the lowest shared layer that caused
   the failure, then rerun the class.
10. Audit contract coverage with `python tools/dbclient-param-audit.py` (parameter
   narrowing) and `--silent-entries` (default no-op not overridden) before declaring the
   work complete.
11. Record the defect's reusable lesson in the appropriate reference and validate the
   project skill. Do not finish a bug-fix task without this skill update.

Read [provider-integration-checklist.md](references/provider-integration-checklist.md)
before implementing adapter wiring. Read
[client-integration-test-matrix.md](references/client-integration-test-matrix.md)
before designing or reviewing the live test suite. Read
[param-entry-semantics.md](references/param-entry-semantics.md)
before touching any `xxSelectParam` entry or removing SQL from a business handler. Read
[table-design-integration-matrix.md](references/table-design-integration-matrix.md)
when exercising table create/alter workflows. Read
[object-lifecycle-integration-matrix.md](references/object-lifecycle-integration-matrix.md)
when exercising schema-object create/alter/rename/clone/drop workflows. Read §17
of the same reference for data dump / run-SQL extreme round trips.

## 大文件成员排序与注释

多个方言客户端（单文件 4000~7000 行）容易出现方法离散摆放：视图区里夹着建表、
索引区里夹着类型、SQL 执行区里夹着序列。需要统一重排或补 Javadoc 时，用：

```bash
python3 scripts/java_member_sorter.py both <ShellXxxClient.java>
```

- `sort`：按功能分组重排顶层方法（连接与属性 / 库与模式 / 表 / 视图 / 字段 /
  约束与键 / 索引 / 触发器 / 类型 / 序列 / 例程 / 记录 / SQL 执行 / 事件 /
  元信息 / 特性），组内按「查询→存在性→创建→修改→重命名→克隆→清空/截断→删除
  →定义→执行→统计」排列；构造器置首，字段与静态块留在类头，私有辅助方法跟随其
  上方最近的契约方法。
- `doc`：只给缺少 Javadoc 的方法补注释，已有注释不动。
- 必须在**未排序的原文件**上运行一次；对已排序文件重复运行会重复插入分节注释。
- 运行后务必 `mvn compile` 并跑该方言的契约测试，确认没有误切方法体。

解析器先做注释与字符串屏蔽再切分成员，因为以下写法会让成员边界错位：

- 整块 `/* ... */` 注释掉的旧方法；
- `@Override` 与声明之间存在空行；
- 跨行方法签名（参数另起一行）；
- 文本块 `"""` 中的 SQL 花括号。

契约层泛型的经验：`List<? extends DBColumn>` 这类 `? extends` **不能**替换为
`<T extends DBColumn> List<T>`。方言以具体类型收窄覆写
（`List<MysqlRecord> selectRecords(...)`），泛型父方法的返回类型无法被替换，
会报“具有相同疑符，但两者均不覆盖对方”。`? extends` 是方言收窄返回的唯一合法写法。

## Java 注释 / 引用 / 格式规范（强制）

改动或评审任何 `.java` 文件前，先读 `references/java-style-and-comments.md`，这是强制契约。
核心规则：类与方法尽量注释但**重写方法不写 Javadoc**；`@param`/`@return` 与真实签名对齐；
`@since` 对齐首次 git 提交日期（`yyyy-MM-dd`）；`@author` 默认 oyzh；
代码不写全限定类名（同名类冲突除外）；方法之间及类成员之间必须保留且只保留单个空行；反射须带 TODO 说明必要性。

审计与机械修复用 `scripts/java_style_audit.py`：

```bash
python3 scripts/java_style_audit.py scan --out /tmp/style_audit.json   # 全量体检
python3 scripts/java_style_audit.py scan --scope src/main/java/... --check author,since,fqref
python3 scripts/java_style_audit.py fix --check blank,author,since       # dry-run
python3 scripts/java_style_audit.py fix --check blank,author,since --apply
```

`fix` 只做无歧义机械修复（连续空行压平、类成员间缺失空行补齐、author、since）；`fqref`（同名类需人工判断）与
`reflect`（必要性需人工判断）只出报告不改；补注释用 `java_member_sorter.py doc` 且人工复核语义。
全文注释停用的历史文件不参与判定。存量问题按「新增/修改代码必须合规，存量 Touch 时修正」
推进，避免一次性生成数万行噪音注释。

## Protocol-level and auxiliary matrices (2026-12-13)

业务 API 矩阵之外，补一层直接 JDBC 的**驱动协议语义**矩阵（`JdbcProtocolMatrixTest`）。
直接 JDBC 在这里只用于证明驱动/服务器协议行为，不能替代 `DBClient` 业务测试。
`ScenarioAssert.checkThrows` 允许场景步骤抛受检异常，仍统一记 PASS/FAIL/SKIP。

必须覆盖：真实驱动连接与元数据、事务回滚/提交、保存点局部回滚、批量插入、
DDL 后目录回读、保留字引号、双连接隔离可见性、Unicode/控制字符往返、
大结果集 `fetchSize`。方言差异要建模，不要误判为产品缺陷：

- SQLite DDL 参与事务，先提交建表再验证 DML 事务边界；自动提交连接调用
  `commit()` 会报 `database in auto-commit mode`。
- H2 文件 URL 不接受 `CREATE_IF_MISSING`；`jdbc:h2:file:<path>` 会自动建库。
- SQLServer `VARCHAR` 按库排序规则把中文变成 `?`，Unicode 往返必须用 `NVARCHAR`；
  默认 `READ_COMMITTED` 基于锁，双连接验证要用 `READ_UNCOMMITTED` 显式验证脏读，
  否则读取方会等待写方提交而造成测试自身死锁。
- DB2 元数据 `getTables/getColumns` 的 catalog 语义可能是 `null`，需回退再查；
  连接关闭前必须提交，否则 `-4471` 活动事务挂住连接。
- PostgreSQL 在失败语句后事务进入 aborted 状态；不要用「先 DROP 再 CREATE」
  清理不确定存在的表，应使用每次唯一的临时表名。
- MySQL/MariaDB 导出连接文件的 database 可能为空；协议夹具需回退到契约测试库并执行
  `CREATE DATABASE IF NOT EXISTS`，否则 JDBC URL 没有默认库会报 `No database selected`。

辅助矩阵同样必须走真实入口：信息页除数据源 `loadXxxInfo` 外，还要验证 FXML 控制器
`initInfo` 真正绑定了控件；表 `clearTable/truncateTable` 要覆盖幂等、缺表与自增重置；
对象变更事件要断言 `ShellDBObjectChangedEvent.objectKind()`，且 `EventSubscriber`
只持弱引用，测试必须保留 listener 强引用；连接生命周期要验证 connected/closed 事件与
重复 close 幂等；`drivers.json` 默认驱动坐标按方言逐一核对，pom 的 provided 版本允许
与运行时下载版本不同。

SQLServer `truncateTable` 的真实缺陷：原实现无条件 `DBCC CHECKIDENT(..., RESEED, 0)`，
对无 IDENTITY 列的表报错，且 `IDENTITY(1,1)` 下一行会拿到 0。修复为先查列是否存在自增，
再按 `IDENT_SEED` 读回原种子并 RESEED，且 WITH NO_INFOMSGS。

反向验证是矩阵的一部分：临时改错批量行数、Unicode 期望值等关键断言，必须精确失败，
恢复后再跑全绿。只有反向验证过的矩阵才算非空转。

## Protocol deep-dive and terminal smoke (2026-12-13)

在 9 个基础协议场景之外，`JdbcProtocolDeepTest` 继续深挖，九方言共 5 场景：

- `jdbc-batch-partial-failure`：批量混入重复主键，失败必须经 `executeBatch` 抛出异常或
  `updateCounts` 含 `EXECUTE_FAILED` 被报告；之后新连接仍可用。DB2 主键列必须显式
  `NOT NULL` 否则 `SQLCODE=-542`。
- `jdbc-timezone-calendar-roundtrip`：对 UTC 与东京两个 Calendar 各做一次完整
  「`setTimestamp(ts,cal)` 写入 → `getTimestamp(cal)` 读回」往返，毫秒值必须一致。
  **不要**跨 Calendar 读同一个无时区 TIMESTAMP 再断言相等：驱动重解释「墙上时间」的行为
  （H2 偏移 / SQLite 忽略）不一致，属驱动语义差异。MySQL/MariaDB 的 TIMESTAMP 默认秒精度
  会截断毫秒，DDL 要写 `TIMESTAMP(3)`。
- `jdbc-lob-json-xml-roundtrip`：>8K 大文本、8K 二进制、JSON 与 XML 文档逐字节往返。
  类型名按方言映射：PG 二进制是 `BYTEA` 不是 `BLOB`；Oracle/DB2/达梦/H2 用 `CLOB/BLOB`；
  SQLServer 用 `NVARCHAR(MAX)/VARBINARY(MAX)`；MySQL/MariaDB 用 `LONGTEXT/LONGBLOB`。
- `jdbc-query-timeout`：方言慢查询函数（MySQL/MariaDB/达梦 `SLEEP(3)`、PG `pg_sleep(3)`、
  SQLServer `WAITFOR DELAY`、H2 `SYSTEM_RANGE`、DB2 递归 CTE、Oracle `CONNECT BY`）配
  `setQueryTimeout(1)`，超时后连接仍可用；SQLite 的驱动取消语义不稳定，显式 SKIP。
  连接存活探针用元数据 `getDatabaseProductName()`，不要用 `SELECT 1`（DB2/Oracle 需 FROM）。
- `jdbc-resultset-metadata-fidelity`：`ResultSetMetaData` 列数与 SQL 类型（数值/字符）回读。

`TerminalSmokeLocalTest` / `TerminalSmokeLiveTest` 补终端冒烟，必须从**真实树作用域**
经 `ShellTerminalTargets.of(item).newTerminalPane()` 构造方言终端面板，走
`TerminalManager.findHandler(name,input)` 真实命令处理器与 `pane.eval(sql)` 真实 SQL，
断言输出来自真实库（提示符含作用域、`eval SELECT` 含真实值、`show tables` 含新建表、
元数据命令非空、`use` 报告切换）。全部在 FX 线程执行。方言差异：Oracle/达梦单实例连接
没有可列举的「数据库」维度，`show databases` 为空，改用 `show schemas` 验证元数据链路，
不要在库维度上误判为缺陷。

反向验证：临时改错 LOB 的 JSON 期望值、终端 `eval SELECT` 期望值，都必须精确失败，
恢复后全绿。本批协议深挖 8 tests / 0 FAIL，终端冒烟 9 tests / 0 FAIL。

## Non-SQL protocol matrices (2026-12-13)

在关系型之外，`qa/nosql` 补 Mongo / ZK / Redis / Valkey 四套真服务矩阵，
统一走真实 client（`ShellMongoClient`、`ShellZKClient`、`ShellRedisClientV2`、
`ShellValkeyClient`），端点用 -D 覆盖，连不上时对全部场景显式 SKIP。

必须覆盖：连接元数据、数据类型 CRUD、键/集合/节点生命周期、协议特有语义、
Unicode/二进制往返。各方言要点：

- Redis / Valkey：`ShellConnect` 用 ACL `user`/`password`（compose 禁用 default 用户），
  `startDatabase(0)` 连接。方法面一致：`set/get`、`hset/hgetAll`、`lpush/lrange`、
  `sadd/smembers`、`zadd/zrange`、`expire/persist/ttl`、`rename/move/dbsize`。
  二进制用 `set(db, byte[], byte[])` + `get(db, byte[])` 断言逐字节一致。
- ZooKeeper：`createIncludeParents` 建根，`create(path,data,ACL,CreateMode)`，
  临时节点 `getEphemeralOwner()!=0`，顺序节点路径自增，`setData(path,data,version)`
  陈旧版本抛 `BadVersionException`。单机模式 `clusterNodes()`/`getCurrentConfig()` 为空，
  不要断言（能力差异）。四字命令被服务端白名单限制时显式 SKIP，不误判为缺陷。
- MongoDB：`ShellConnect` 必须 `setType(ShellPrototype.MONGO)` + `setMongoAuthDatabase`，
  且先 `ShellMongoColumnUtil.init()`；`start()` 抛 Throwable。
  文档脚本引擎 `db` 已绑定库，用 `db.getCollection('x').insertOne(...)`、
  `db.createView(...)`；回读索引用 `client.listCollectionIndexes(db,coll)`，
  计数用 `runCommand(db, count)`，`eval(db,'1+1')` 返回 Number。
  `getSiblingDB` / `getCollection` / `dropDatabase` / `createCollection` 的
  `validator|validationLevel|validationAction|size|max` 选项及 `NumberInt`/`NumberLong`/
  `BinData(subtype,base64)`/`Timestamp({t,i})` 已补齐（见下节脚本兼容矩阵）。

终端冒烟 `NoSqlTerminalSmokeTest` 必须走真实 pane（`RedisTerminalPane` /
`ValkeyTerminalPane` / `ZKTerminalPane` / `MongoTerminalPane`）+ `init(真实client)`。
Redis/Valkey/ZK 的 `pane.eval(input)` 内部经 dynamic handler 执行原生命令
（`SET/GET`、`create/get`），断言输出含真值；**Mongo 的 `pane.eval` 直接把输入当 JS
脚本**，元数据命令（`show dbs;`）要经 `TerminalManager.findHandler(name,input)` +
`handler.execute(cmd,pane)` 走命令处理器，JS 求值另用 `pane.eval('1+1')` 验证。
全部在 FX 线程执行。

反向验证：篡改 Redis `GET` 期望值、Mongo 更新后字段值、Redis 终端回读值，
都必须精确失败，恢复后全绿。本批协议 28 PASS / 1 SKIP，终端 9 PASS。

## Mongo 查询窗口脚本兼容与结果分类 (2026-12-13)

用户报告：`docker/mongo/init.js` / `complex-init.js` 原文粘进 Mongo 查询窗口执行报
`No executable MongoDB statement found`，且修复后部分 DDL 语句（如
`db.getSiblingDB('demo_complex').createCollection('complex_types');`）弹出"结果 N /
数据总数: 1"的查询 tab。**两个都是产品缺陷**，Docker/mongosh 脚本本身语法无误。

脚本兼容（解析 + 引擎）根因与修复：
- `MongoScriptParser` 旧实现只收集"以 `db.` 开头、行尾分号"的语句；mongosh 脚本用
  `const demo = db.getSiblingDB('demo')` 别名、`demo.users` 集合简写、`system.js` 函数体内
  `return a+b;`，导致解析为空或提前截断。修复：收集别名并把行首 `alias.` 展开为
  `db.getSiblingDB('x').`；把行首 `db.<collection>` 简写改写为 `getCollection('x')`
  （`system.js` 合并为完整集合名）；按词法括号深度切分，分号仅在 depth=0 且不在字符串时结束语句。
  **只改写行首**——字符串字面量里的 `complex.event.created` 不能误伤；别名声明行不单独产生语句。
- `MongoScriptEngine` / `MongoScriptDatabase`：补 `getSiblingDB` / `dropDatabase`，
  `createCollection` 支持 `validator|validationLevel|validationAction|size|max`（驱动 4.7 要求
  `ValidationLevel`/`ValidationAction` 枚举）；补 `NumberInt`/`NumberLong` 别名、可调用的
  `BinData(subtype,base64)`，`Timestamp({t,i})` 对象式参数，`new Date()` 经 ScriptObjectMirror
  的 `Date` 判定转成 BSON 日期（否则落空文档）。

结果分类（截图 bug）根因与修复：这是查询页不变式（DDL/DML 不弹结果 tab）在 Mongo 上的缺失。
- `ShellMongoClient.parseResult` 兜底 `else` 把任何未识别返回值经 `toMongoRecord` 序列化成
  单行 JSON → `columnList()` 非空 → `ShellDBQueryMainTabController.hasQueryResult` 判定为查询并弹 tab。
  `createCollection` 返回的 `MongoScriptDatabase` 包装对象正是这样被误判。修复：新增
  `isScriptWrapper`（库/集合/游标包装对象）分支，只置 success 不生成结果记录。
- `MongoScriptCollection.createIndex` 旧实现返回驱动生成的索引名字符串，同一兜底分支会把它
  包装成单行结果 → 误弹 tab。字符串标量在结果层无法与真实查询区分，故从源头改为不回传
  （保留 String 签名兼容，返回 null）。

**第三层缺陷（UI 层，紧接上两层修复后用户仍看到一堆空 tab）**：结果层清空后，查询页仍弹出
一堆"表中无列"的空 tab。根因是 `ShellMongoQueryMainTabController.doRun` 对每条
`result.isSuccess()` 的语句**无条件** `addTab`，与 SQL 页 `ShellDBQueryMainTabController.hasQueryResult`
不变式不一致；`result.hasResult()` 只用于切换显示模式，不控制是否开 tab。修复：把判定抽到纯业务
工具 `ShellMongoQueryUtil.hasQueryResult(DBQueryResult)`（成功且有结果集列），Mongo 控制器改用它开 tab，
并删掉重复的 `initInfoTab(results)` 调用。教训：QL 页与 NoSQL 页各自有查询控制器，修"查询结果 tab"
类缺陷时必须检查**所有**查询页控制器（SQL 系 + Mongo/NoSQL），别只改 SQL 那一处；判定逻辑放纯工具
才能无头单测，UI 控制器强依赖 FXML 不可直接测。

矩阵：`MongoProtocolMatrixTest` 新增 `script-init-compat`（两份初始化脚本全文隔离库执行成功）
与 `script-result-classification`（createCollection/createIndex/insertOne 无结果集列、find 有列）
两场景；本批 9 PASS / 0 FAIL。独立真库测试 `MongoInitScriptExecutionTest` 复用
`ShellMongoQueryUtil.hasQueryResult` 逐条断言初始化脚本不弹 tab；纯逻辑单测
`ShellMongoQueryResultClassificationTest` 覆盖 DDL 空结果/写入 updateCount/失败/null（不弹）与
find 有列（弹）5 例。反向验证三轮：`isScriptWrapper` 关闭→`complex-init.js #2 createCollection` 精确失败；
`createIndex` 恢复返回索引名→`#3 createIndex` 精确失败；`hasQueryResult` 退化为只看 isSuccess→
DDL/写入两例精确失败；恢复全绿。教训：给脚本引擎补 mongosh 兼容 API 时，凡"看起来有返回值"
的 DDL 都要确认查询页不会把它当结果集；包装对象在结果层统一按无结果处理，标量型 DDL 返回值要在方法源头掐断，UI 开 tab 用统一判定。

## 非 SQL 四维完整矩阵 (2026-12-13)

`qa/nosql/full` 对标数据库完整矩阵，把 Mongo/ZK/Redis/Valkey 各拆成
**终端 / 数据 / 查询 / 业务** 四维（`*FullMatrixTest` + `NoSqlFullSupport`）：

- 连接模板来自**真实导出连接文件**（`ShellDataExport.fromJSON`，默认桌面导出，
  `-Deasyshell.conn` 覆盖），按 type 选真实连接，端点/凭据再用 -D 覆盖到真服务容器；
  断言模板确实来自导出文件，避免"参考导出数据"变成空话。
- 终端：真实 pane + init 真 client + eval 真命令（含 Mongo `show dbs` 走 findHandler）。
- 数据：全类型 CRUD + 二进制/Unicode 往返 + 键/节点/集合生命周期 + GridFS。
- 查询：`client.query(QueryParam)` 真实入口（含非法命令 success=false）、
  Mongo executeScript/eval/runCommand/分页记录查询。
- 业务：元数据/config/slowlog/scan/pubsub/ACL/quota/history/fork/函数/桶。

联合 76 tests / 0 FAIL，矩阵 74 PASS / 2 SKIP（RedisJSON 模块、ZK 四字命令白名单
属环境能力差异，显式 SKIP）。反向验证篡改期望值精确失败。

本轮发现并修复的真实产品缺陷（ZK）：
- `ShellZKQueryParam.getACL()` 用不可变 `List.of`：ZooKeeper 3.10 `validateACL` 调
  `contains(null)` 会 NPE，终端/查询 create、setAcl 恒失败 → 改可变 ArrayList。
  同类：`ShellZKDataUtil.addHistory`、`ShellZKAddNodeController`。
- `stat <path>` 无 query 分发分支 → 在 `ShellZKClient.query()` 补 `isStat()` 分支。
- 历史节点 rd-only ACL 且 cParents 同 ACL 建父节点，叶子创建无 WRITE 报 NoAuth
  → 父路径与叶子改用 OPEN_ACL，并清理服务端残留的 ACL=9 污染节点。

详细场景表与夹具要点见 §27 of object-lifecycle-integration-matrix.md。
注意：并行 `mvn compile/clean` 会在测试中删除 target/classes 造成 NoClassDefFoundError，
与测试无关，构建稳定后联合运行全绿。

## 非 SQL 经典案例矩阵 (2026-12-13)

`qa/nosql/full/NoSqlClassicCaseMatrixTest` 从业界经典一致性套件提炼可在产品客户端
API 上复现的边界用例，用真服务验证（16 场景 / 16 PASS / 0 FAIL / 0 SKIP）：

- **Redis 官方 Tcl `string.tcl`**：空串≠nil（`$0` vs `$-1`，GET 缺失键=null）、
  SETNX 不存在=1/已存在=0 且不覆盖、二进制安全（值含 `*\r\n$\r\n` 伪协议文本 +
  CRLF + NUL + `0xFF` 逐字节往返）、WRONGTYPE 精确错误码传播。
- **Valkey**（Redis 协议兼容）：空串、SETNX、WRONGTYPE 同族用例。
- **ZK 官方 `ZooKeeperTestClient`**：重复 create 精确 `NodeExistsException`、
  删非空节点 `NotEmptyException`、临时节点建子 `NoChildrenForEphemeralsException`、
  `create(null)` 与 `create(empty)` 读回零长度、多次 `getChildren` 一致 + cversion 校验。
- **Mongo CRUD spec prose tests**：insert 自动生成 `_id`、重复 `_id` 报 E11000 且不新增、
  四字节 emoji/CJK扩展B(U+20000)/RTL/零宽字符逐字符往返、含 NUL 库名不得静默截断。

夹具要点：Redis SETNX/WRONGTYPE 走 `client.query(QueryParam)` 执行原生命令，结果取
`((Number)getResult()).longValue()`，错误码断言 `getMessage().toUpperCase().contains("WRONGTYPE")`；
Mongo duplicate-key / NUL 库名的堆栈是**预期异常路径**（E11000 / IllegalArgumentException），
被 `ScenarioAssert.checkThrows` 正确捕获记 PASS，不是真失败。反向验证：篡改 Redis 空串
期望值与 SETNX 首次返回值，精确失败（`期望=WRONG-SENTINEL 实际=`、`期望=999 实际=1`），恢复全绿。
本批未发现产品缺陷，证明经典边界语义已正确实现。联合五类矩阵 92 tests / 0 FAIL，
矩阵合计 90 PASS / 2 SKIP。详见 §28 of object-lifecycle-integration-matrix.md。

## 非 SQL UI 业务矩阵 (2026-12-13)

`qa/nosql/full/NoSqlUiBusinessMatrixTest` 补上之前的缺口——**UI 面板背后的实际业务
逻辑**（13 场景 / 13 PASS / 0 FAIL / 0 SKIP）。既有四维矩阵只覆盖 Client/终端，
增删改 dialog controller 强依赖 FXML 注入 + MessageBox 弹窗、无头驱动不稳，
故改测 UI 真正调用的纯业务工具与 DTO，稳定且可反向验证：

- **ZK 权限面板**：`ShellZKACLUtil` 权限位双向转换（31↔adcwr，大小写不敏感、非法值抛错）、
  `parseAcl`/`toAclStr` 往返（world/digest/ip）、`ShellZKACL` DTO 权限判定、
  `checkIP`（合法/CIDR/非法 IPv4）、`ShellZKQueryParam.getACL()` 可变列表（正对应本轮
  ZK 3.10 `contains(null)` NPE 修复）、真服务 create→getACL 端到端回读 rw 权限位。
- **Redis/Valkey 命令补全面板 + 服务器信息页**：`CommandUtil.getCommand` 大小写不敏感、
  未知命令返回 null/空串；`DBInfo.parse("db0:keys=12,...")` 索引/keys/expires/avg_ttl。
- **Mongo 记录页**：`ShellMongoUtil.getType` 全类型判定（int/long/double/string/boolean/
  list/object/objectid/binary）、`isPrimaryType`、`ShellMongoRecordUtil.isCollection`/`isBucket`
  集合与存储桶识别、`idValue` 的 ObjectId→十六进制格式化。

反向验证：篡改 ACL 权限位 `31→999`、Mongo 类型 `objectid→WRONG-TYPE`，两场景精确失败
并显示 `期望/实际`，恢复全绿。联合六类矩阵 105 tests / 0 FAIL，矩阵合计 103 PASS / 2 SKIP。

## 文件协议矩阵：S3 / WebDAV / SFTP / SMB (2026-12-13)

`qa/file` 对标数据库矩阵，新增 `FileEndpoints`（统一端点注册）+
`FileProtocolSupport`（连通探测 / `checkThrows` / 显式 SKIP / 字节工具），
四套 `*ProtocolMatrixTest` 全部走**真实产品 client**，不 mock。

经典案例取自 WebDAV `litmus`（`put_get`、`put_get_utf8_segment`、`copy_overwrite`、
`put_no_parent`、`copy_coll`）、`ceph/s3-tests` 与 `minio/mint`（空对象 / 分页 /
大小写键 / 长键）、Samba `smbtorture` 的 `RENAME`/`CASETABLE`/`RW`/`DIR`、以及
rclone `fstests` 的跨协议编码与覆盖用例；按协议语义分别断言，不能把一条期望套到四种协议上。
OpenSSH `regress/sftp.sh` 的多 BUFFERSIZE 逐字节比较也纳入字节透明案例。
第三轮再补三类跨协议经典案例：**二进制透明**（`binaryPayload()` 覆盖 0x00..0xFF、
NUL、CR/LF 共 1284 字节，跨 4KB 缓冲区逐字节回读）、**嵌套目录树**（逐层 createDir
后深层文件回读与列举，对标 `copy_coll`）、**点开头文件**（OpenSSH regress 明确缺口，自建
`.hidden-config` 上传回读并出现在 lsFile 中）。S3 用 key 前缀 `nested-prefix-tree`
代替真实目录；SMB 清理仍须先 `closeDelayResources()`。

- `S3ProtocolMatrixTest`：本地 MinIO + RustFS（标准 S3），以及导出 JSON 中的
  阿里云 OSS / 腾讯云 COS / 华为云 OBS。12 场景：连接元数据、桶生命周期、
  建目录列举、put/get 回读、putStream、改名、删除、Unicode key、
  **零字节对象、同键覆盖、特殊字符键、仅大小写不同的键互不影响**。
  COS 建桶追加 appId 并回写 `ShellS3Bucket.name`，对象路径与清理必须用 `bucket.getName()`。
- `WebdavProtocolMatrixTest`：本地 Basic / Digest + 坚果云，9 场景；
  在原 6 场景上补**零字节 PUT、覆盖写、空格/`+&=@,;$` 特殊文件名**，并把
  新目录列举为空纳入 `mkdir-list`。`put()` 必须先缓冲为 `byte[]`，`put1` 失败后
  `put2` 要用**新的**输入流重试。
- `SftpProtocolMatrixTest`：本地 docker SSH，11 场景；补零字节、覆盖、特殊文件名
  与空目录列举；无头环境必须 `client.setHostKeyConfirmCallback(msg -> true)`。
- `SmbProtocolMatrixTest`：本地 docker Samba，10 场景；补零字节（`EndOfFile=0`，
  不是 `AllocationSize`）、覆盖、特殊文件名与**仅大小写改名不产生重复条目**
  （MS-FSCC/RENAME 语义，对应用例 `smbtorture:CASETABLE`）。清理前先
  `closeDelayResources()`，否则递归删目录报 `STATUS_DIRECTORY_NOT_EMPTY`。

- `FileUiBusinessMatrixTest`：对标 `NoSqlUiBusinessMatrixTest`，测四个文件协议 UI
  面板背后真实调用、但无需弹窗即可无头驱动的逻辑，10 场景：连接面板的
  `ShellConnect` 协议判定与 S3 五变体（显式 `s3Type` 与 host 后缀两条推断路径）、
  S3 文件页 `ShellS3Path` 路径拆解与 `ShellS3Util` region/key/prefix 解析、
  文件列表的 `ShellFileUtil` 路径工具与 rwx/八进制/整数权限位互转、
  `ShellS3File.getFileSizeDisplay`（目录/当前项显示 `-`）与隐藏文件判定、
  `ShellS3RetentionMode` 下拉索引映射。纯逻辑，不依赖真服务。

矩阵合计 **148 PASS / 0 FAIL / 0 SKIP**（S3 75、WebDAV 36、SFTP 14、SMB 13、
UI 10），联合命令
`mvn -o -Dtest=S3ProtocolMatrixTest,WebdavProtocolMatrixTest,SftpProtocolMatrixTest,SmbProtocolMatrixTest,FileUiBusinessMatrixTest test`
= 17 tests / 0 FAIL。坚果云拒绝删除目录（空目录也 403），测试子项清空后显式提示。

本轮修复的真实产品缺陷：

1. `ShellSMBFile.getFileSize()`：`getAllocationSize()` → `getEndOfFile()`。
2. `ShellSMBClient.rename()`：裸 `newName` → 同父目录完整 `newPath`
   （smbj 对裸名按 share root 解析，会把文件移到共享根目录）。
3. `ShellWebdavClient.put()`：缓冲字节，`put1`/`put2` 每次用新流；
   `put2` 异常识别补 `"non-repeatable"`。
4. `ShellWebdavClient.getFullFilePath/getFullDirPath()`：裸路径拼 URL 时
   文件名含空格会被 Sardine 拒绝（`Illegal character in path`）；统一用
   `new URI(null, null, url, null).toASCIIString()` 做路径编码，保留 `/`
   与合法子定界符，避免重复编码已有 `%XX`。

反向验证三轮都精确失败：第一轮篡改 WebDAV 回读 `payload` 与 SMB 大小
`payload.length + 1`；第二轮篡改 WebDAV 特殊字符回读期望与 SMB 大小写改名
条目数 `1 → 2`；第三轮篡改 UI 权限位整数 `755 → 999`（报期望=999 实际=755）与
SMB 二进制大小 `binary.length + 1`（报期望=1285 实际=1284）。恢复后联合全绿。
文件协议当前无独立终端 pane / handler，矩阵直接覆盖真实 client API，不伪造终端冒烟；
UI 层测面板背后可无头驱动的工具/枚举/DTO，规避 FXML+MessageBox 弹窗。

## 终端真服务与 UI 业务矩阵 (2026-12-13)

`qa/term` 原有 `TerminalProtocolMatrixTest` 走协议适配层（ssh/telnet/rlogin/rsh/serial/mosh
× 10 场景，68 PASS / 0 FAIL / 34 SKIP，SKIP 为协议能力不支持）。本轮新增两层：

- `qa/term/TerminalRealMatrixTest`：产品 `ShellSSHClient` **真实连接**本地 docker SSH
  （`qa-sftp` 127.0.0.1:2222 root/123456，可用 `-Dterm.ssh.host/user/password` 覆盖）。
  11 场景覆盖连接元数据、认证失败、exec 字节透明（CRLF/LF + NUL 逐字节，Base64 包裹）、
  UTF-8/中文/emoji、大输出（seq 1 2000 不丢行）、非 0 退出保留输出、TERM 协商
  （exec=dumb / pty=xterm-256color）、OSC 7 工作目录上报、pty resize（stty size 反映
  132×43）、提示符 + bracketed paste（`?2004h`）、reconnect。经典案例取自 xterm ctlseqs、
  OpenSSH regress（connect/exit-status/rekey/envpass）、libssh2 `test_read.c`、
  tmux regress（尺寸/UTF-8）。
  **认证失败场景必须注入 `client.setVerifyFailureCallback(c -> null)`**：产品默认
  `verifyFailureCallback = ShellSSHUtil::onVerifyFailure`，错误密码时走
  `FXUtil.runWait(ShellViewFactory.sshAuth(...))` 弹模态认证窗并同步等待，会阻塞无头流程
  （启动 toolkit 后曾挂住十几分钟）。测试统一用 `client()` 工厂禁用弹窗，让认证失败立即抛异常。
- `qa/term/TerminalUiBusinessMatrixTest`：对标 `NoSqlUiBusinessMatrixTest`，测终端面板背后
  可无头驱动的纯逻辑（9 场景）：终端协议判定、配置默认值（termType=xterm-256color、
  charset=utf-8、connect/execute/session 超时下限）、OSC7/OSC9 BEL/ST 解析与分片/异常恢复、
  提示符工作目录回退、POSIX/CMD/PowerShell 命令引用、PATH 注入各 shell 与危险字符回退、
  服务端信息解析、心跳/OSC 开关 DTO。

坑（已修正归因）：真服务矩阵**不要**在 `@BeforeClass` 调 `JavaFxToolkitSupport.ensureStarted()`——
纯 SSH 会话不构造 FX 控件。之前误判为"toolkit 非守护线程拖住 JVM"，实际挂住根因是
**错误密码触发认证弹窗**（`onVerifyFailure` → `FXUtil.runWait` 模态窗口同步等待）；
启动 toolkit 只是让弹窗真正弹出来、暴露了阻塞。禁用 verifyFailureCallback 后即恢复正常，
`ShellClientChecker` 心跳的 `Toolkit not initialized` 也是无害日志。pty resize 的
`setPtySize` 有防抖，断言前需 sleep ~600ms。产品语义（反向验证时确认，勿当 bug）：
Windows 盘符路径统一规范化为 `/C:/...`；`ShellExecCommandResolver` 单引号会被安全双写，
只有 NUL/CR/LF 才触发整条 PATH 注入回退；纯文本无提示符时 `resolveWorkerDir` 返回 null。

联合 `mvn -o -Dtest=TerminalRealMatrixTest,TerminalUiBusinessMatrixTest test`
= 20 tests / 0 FAIL（12 秒稳定退出）。**不要**把 `TerminalProtocolMatrixTest` 加进联合命令：
它 `@BeforeClass` 启动 FX toolkit，非守护线程会让 JVM 在测试结束后不退出（`mvn test` 挂住），
该矩阵单独运行即可（68 PASS / 34 SKIP）。反向验证两处精确失败：UI 超时默认 `5→999`（期望=999 实际=5）、
真服务 CRLF 回读追加 `-X`（期望=QQ0KQgpDLVg= 实际=QQ0KQgpD）；恢复后全绿。本轮未发现产品缺陷。

## DB2 索引方式能力修复与矩阵 (2026-12-13)

用户报告：DB2 表设计页把索引方式从 BTREE 改成 BITMAP/FUNCTION 后回显都是 BTREE。
这是真 bug——通用 `DBIndexMethodComboBox` 把 DB2 与 Oracle 归为一组给出
`BTREE/BITMAP/FUNCTION`，但 DB2 LUW 的 `CREATE INDEX` 只支持普通索引与 CLUSTER 聚簇索引
（块索引 BLOK 由 `ORGANIZE BY DIMENSIONS` 自动生成，无 BITMAP/FUNCTION），
选后 DDL 生成忽略该值、catalog 重载又映射回 BTREE。

修复（影响面最小，不动通用 fx-db 控件、不影响 Oracle）：
- `ShellDBIndexBase` 新增可覆写钩子 `methodItems()`（默认 null=沿用控件内置项），
  `getMethodControl()` 用它重设下拉选项；
- `Db2Index.methodItems()` 覆写为 `["", "BTREE", "CLUS"]`。

矩阵 `qa/../db2/Db2IndexMethodMatrixTest`（包 `cn.oyzh.easyshell.db2`，5 场景 5 PASS）：
下拉选项只含 DB2 可创建方式、选 CLUS 模型保留、Oracle 选项未受影响、
catalog `INDEXTYPE` 映射（REG→BTREE/CLUS→CLUS/BLOK→BLOK）、
DDL 生成 BTREE 无 CLUSTER / CLUS 带 CLUSTER / 非法类型降级普通索引。
反向验证：把 `methodItems()` 退回 null（bug 态），`ui.method-options` 精确失败
`expected:<[, BTREE, CLUS]> but was:<[, BTREE, BITMAP, FUNCTION]>`，恢复全绿。
注意：本地 fx-db 1.3.8 jar 与 fx-base 源码需同步（曾因缺 `DBClient.databaseNames()` 全量编译失败，
`mvn -o -pl fx-db -am -DskipTests install` 后恢复）。
既存腐化测试 `DBIndexUniquePropertyTest` 两例读旧路径 `src/main/java/cn/oyzh/easyshell/fx/db/table/DBIndexMethodComboBox.java`
（类已迁出）报 NoSuchFileException，与本修复无关。

## DB2 聚簇索引 CLUSTER 关键字位置 bug (2026-12-13)

用户报告：表设计保存报 `SQLCODE=-104, SQLSTATE=42601, SQLERRMC=INDEX;CREATE CLUSTER ;JOIN`，
日志 SQL 是 `CREATE CLUSTER INDEX "DEMO"."index_1eb3d1" ON "DEMO"."t1" ("a")`。真 bug。

DB2 LUW 的聚簇索引语法是 `CREATE [UNIQUE] INDEX ... (cols) CLUSTER`——CLUSTER 是**列列表之后的
索引选项**，不是 CREATE 前缀。旧代码在三处把 CLUSTER 当前缀拼出非法的 `CREATE CLUSTER INDEX`：
`Db2TableCreateSqlGenerator.indexTypePrefix()`（建表）、`Db2TableAlertSqlGenerator.addCreateIndexSql()`
（表设计保存 alterTable，正是报错路径）、`ShellDb2Helper.buildCreateIndexSql()`（catalog 兜底）。
真库验证：`CREATE CLUSTER INDEX` 精确报 -104（"unexpected token INDEX following CREATE CLUSTER,
expected JOIN"），`CREATE INDEX ... (a) CLUSTER` 成功且 catalog `INDEXTYPE=CLUS`，唯一+聚簇组合同样成功
（但一张表只能有一个 CLUSTER 索引，第二个报 SQL0623N）。

修复：前缀只保留 UNIQUE，新增 `Db2TableCreateSqlGenerator.indexTypeSuffix(DBIndex)` 返回列后的
`" CLUSTER"`；三个生成点在右括号后追加该后缀。保留旧前缀代码为注释+取代说明。

矩阵：
- `db2/Db2IndexMethodMatrixTest` 原 `ddl.create-index-type` 断言把错误格式 `CREATE CLUSTER INDEX`
  固化成正确（测试也是 bug），改为断言 `CREATE INDEX` + 列后 `("A") CLUSTER`；新增
  `ddl.cluster-suffix-position`（建表生成器：普通/唯一+聚簇、BTREE 不带 CLUSTER）、
  `ddl.cluster-alert-path`（alterTable 真实报错路径）2 场景，共 7 PASS。
- 新增 `db2/Db2ClusterIndexDdlLiveTest` 真库 3 场景：`CREATE INDEX ... CLUSTER` 与
  `CREATE UNIQUE INDEX ... CLUSTER` 经产品 `executeSql` 真库执行成功、catalog 原始
  `INDEXTYPE=CLUS`，旧 `CREATE CLUSTER INDEX` 精确报 -104。catalog 查询走原始
  `SYSCAT.INDEXES.INDEXTYPE`，不经 `selectIndexes` 的 `CLUS→CLUSTERED` 映射层（该映射层
  `Db2Index.type()` 不认 CLUSTERED 会回退 BTREE，是另一既有行为，不在本次修复范围）。

反向验证双重：① 把 `indexTypePrefix` 临时恢复 CLUSTER 前缀，两个 DDL 场景精确 FAIL；
② 把 `buildCreateIndexSql` 列后 CLUSTER 临时去掉，两个真库场景精确 FAIL；恢复后联合 3 类 0 FAIL。

## DB2 触发器列引用保真调查 (2026-12-13)

用户报告：表设计保存重建触发器报 SQLCODE=-206/SQLERRMC=a2，日志 CREATE body 是
`insert into "t1"("a2") values('a')`。真库排查结论：**不是产品 bug**。
证据链：catalog `SYSCAT.TRIGGERS.TEXT` 是 `("a")`（t1 有 a 列、无 a2 列）；
产品 API 回读 definition 原样含 `("a")`；`copyTrigger`/`buildTriggerDdl`/`triggerHandle`
全链路不改写列引用；DB2 alert 生成器里列改名只生成 `RENAME COLUMN`，不触碰 trigger body。
根因是**提交到生成器的 definition 内容本身含 a2**（编辑器里改了跨表列引用，
但被引用的 t1 表并无 a2 列）。反向验证：真库用 `("a2")` 建触发器精确报 -206 且不落成对象，
与用户日志一致；用 `("a")` 成功且触发生效。矩阵 `qa/db2/Db2TriggerColumnRefMatrixTest`
4 场景（catalog 回读/DDL 生成/真库执行/反向 a2 拒绝）4 PASS，反向篡改 sentinel 精确失败。

## DB2 外键 RESTRICT 策略退化修复 (2026-12-13)

用户报告：DB2 表设计把外键删除策略改为 RESTRICT 后回显变 NO ACTION。**是产品 bug**。
真库探针：`SYSCAT.REFERENCES.DELETERULE` 中 ON DELETE RESTRICT 存 `R`、默认 NO ACTION 存 `A`，
UPDATERULE 同理，DB2 明确区分两者。根因是三条 DDL 生成路径把 RESTRICT 并入默认 NO ACTION
一起吞掉、不输出子句，DB2 便按默认建成 NO ACTION、catalog 回读 A、界面回显 NO ACTION。
修复：`Db2TableCreateSqlGenerator.deletePolicy()/updatePolicy()`（RESTRICT 显式输出、
只省略 NO ACTION，并补 updatePolicy 接入 foreignKeyHandle）、`Db2TableAlertSqlGenerator.foreignKeyHandle`
（拼 delete+update）、`ShellDb2Client.buildRenameForeignKeySql`、`ShellDb2Helper.readForeignKeyConstraints`
（SHOW CREATE 按 catalog 输出全部非默认策略）。矩阵 `db2/Db2ForeignKeyDeletePolicyMatrixTest`
真库 9 PASS（建表/改表/重命名重建 DDL + catalog 回读 + UI 下拉 + 真库 RESTRICT 拒绝删除行为）。
反向验证：临时改回吞 RESTRICT 后 ddl.create-restrict/ddl.alert-restrict/live.catalog-roundtrip
精确失败（真库 expected R but was A），恢复全绿；表设计集成 9 tests、索引矩阵 5 tests 均 0 FAIL。详见参考矩阵 §33。

## DB2 视图可更新性误判与无主键警告 (2026-12-13)

用户报告：db2-docker 下 V_EMP_DEPT 记录页错误显示“缺少主键”警告。**是产品 bug**。
真库事实：V_EMP_DEPT 是 EMP JOIN DEPT 关联视图、`SYSCAT.VIEWS.READONLY='Y'`（只读）；
EMP 表虽有主键 EMP_ID，但关联视图无法确定单一基表主键，不能据此补主键。
根因：`ShellDb2Client.selectView/selectViews` 在 `entry.isFull()=false` 分支无条件
`view.setUpdatable(true)`，而视图树节点列表恰好走 `selectViewsSimple → selectViews(full=false)`，
于是只读视图被判为可编辑；统一记录页 `ShellDBRecordTabController.doReload()` 的
`missPrimaryKey` = `ShellRecordUtil.shouldWarnMissingPrimaryKey(editable, columns)` 因 editable=true 误报。
对比：达梦/PG 的 SQL 直接查 READONLY 列，full=false 也正确；MySQL 视图列补主键只限单表投影。
修复：两个方法的 SELECT 增加 `V.READONLY AS "READONLY"`，在遍历结果时用
`blankToDefault(trim(readOnly),"Y")` 判断并设置 updatable，full 与否一致，去掉无条件 true；
full=true 的 `getViewReadOnly` 二次核对保留。只读视图随后 editable=false，警告与编辑按钮都不显示。
矩阵 `db2/Db2ViewUpdatableMatrixTest` 真库 6 PASS：catalog READONLY 真值、full=false 下只读关联视图
不可编辑、单表可更新视图仍可编辑、单表视图补回基表主键不告警、只读视图不告警、可更新无主键视图仍告警。
反向验证：把 `selectViews` 改回无条件 `setUpdatable(true)` 后 readonly-join-updatable 精确失败
（“READONLY='Y' 的关联视图不应可编辑”），恢复全绿；定向回归 25 tests / 0 FAIL。详见参考矩阵 §34。

## 达梦 DDL 隐式提交下约束丢失 (2026-12-13)

用户报告：“一旦 SQL 语句异常或者不符合预期的数据，就会导致外键、触发器、索引丢失”。**是产品 bug**。
根因：达梦 DDL 隐式提交、`alertTable` 的 rollback 无效；检查约束/触发器已防护，索引是
「先 DROP → CREATE」、外键是「先 DROP → ADD」，中途 CREATE/ADD 因脏数据失败时旧对象永久丢失。
真库语义（验证依据）：`CREATE OR REPLACE INDEX` 失败保留旧索引、成功原子替换；同名 ADD
CONSTRAINT 必冲突；临时名 ADD 外键同列会自动移除旧外键、不同列共存；RENAME CONSTRAINT 可用。
修复 `DamengTableAlertSqlGenerator`：索引 changed 改 `CREATE OR REPLACE INDEX`（去掉前置 DROP，
改名先 REPLACE 后 DROP 旧名，删除仍 DROP）；外键 changed 改「临时名 ADD 校验 → 不同列 DROP 旧
→ RENAME 临时名到目标」（同列跳过 DROP）。矩阵 `dameng/DamengConstraintLossMatrixTest` 真库
13 PASS：DDL 静态 6 + 失败路径 4（含检查/触发器对照）+ 正常路径 3。反向回退「先删后建」后
6 处精确失败（live.index-failure/live.fk-failure 报旧对象丢失），恢复全绿；达梦表变更定向回归
11 tests / 0 FAIL。详见参考矩阵 §35。

## DB2 例程安全性回显丢失：界面暴露了引擎不支持的能力 (2026-12-13)

用户报告：函数设计页「高级」页签选择安全性 DEFINER / CURRENT_USER 后保存再打开回显都丢失。
**是产品 bug，但不是普通持久化 bug**：DB2 LUW 11.5.8（SQL110580）真库实测 `CREATE FUNCTION`
既不接受 Oracle 的 `AUTHID DEFINER/CURRENT_USER`，也不接受 ANSI 的 `SQL SECURITY DEFINER/INVOKER`
（均 SQLCODE=-104 / SQLSTATE=42601），`SYSCAT.ROUTINES` 只有行/列访问控制标志 `SECURE`，
没有公开可写的 `SECURITY_TYPE` 列。通用 `DBSecurityTypeComboBox` 却把 DB2 与达梦/Oracle 一起
列入 DEFINER/CURRENT_USER；选值只写进临时 `DBRoutineSchema`，`ShellDb2Helper.buildRoutineDdl`
明确忽略 securityType，`ShellDb2Client.selectFunction` 查询又硬编码 `NULL AS "SECURITY_TYPE"`，
旧的 `parseSecurityType` 只认 Oracle 的 AUTHID/BEQUEATH 文本，DB2 中永远取不到值。

修复沿用 DB2 视图设计页范式：函数/过程两个 `*Advanced.fxml` 整段注释保留安全性行与 import
（不删旧代码），两个 `*AdvancedController` 去掉字段/init/select/apply 写回与监听，
`ShellDb2Client.parseSecurityType` 整段注释停用。矩阵 `db2/Db2RoutineSecurityMatrixTest`
真库 9 PASS：UI 不暴露控件（函数+过程）、Oracle 对照保留控件、控制器不写回、
create/alert DDL 不产生非法子句、真库拒绝 AUTHID 与 SQL SECURITY、catalog 无 SECURITY_TYPE 列。
反向验证：临时恢复活跃的 `DBSecurityTypeComboBox` import 与 `setSecurityType("DEFINER")`，
矩阵精确报 `ui.function-no-security`（“函数高级面板不应有 DBSecurityTypeComboBox”）和
`controller.no-security-writeback`（“不应再调用 setSecurityType”）两个 FAIL，恢复后全绿。
定向回归 50 tests / 0 FAIL（设计页 UI 9、DB2 FXML 结构 6、安全性矩阵 9、DB2 DDL 语法 26）。
排查同类问题先查「引擎是否支持该子句」，再查 UI/DDL/目录三段链路；不要试图靠解析 DDL
文本回读一个引擎根本不存储的属性。详见参考矩阵 §36。

## 跨方言 DDL 隐式提交约束丢失排查 (2026-12-13)

达梦同类问题在其它方言的真库排查结论（本地 docker 实例 + 连接模板，详见参考矩阵 §37）：
- **Oracle 11g/23c**：索引、外键先 DROP 后失败均丢失（DDL 隐式提交）。且同列不允许两索引
  （ORA-01408）/两外键（ORA-02275），达梦的 REPLACE INDEX、临时名共存方案不可套用，需单独设计。
- **MySQL 8 / MariaDB**：索引在产品里是单条 ALTER 内 DROP+ADD，真库验证失败时旧索引保留（安全）；
  外键删除是独立 ALTER、ADD 在另一条，跨语句失败会丢失（同构风险）。不支持 RENAME CONSTRAINT。
- **PostgreSQL / SQLServer / DB2**：DDL 参与事务，alertTable 的 setAutoCommit(false)+rollback
  真库验证有效，失败后旧索引/外键保留，安全。
本轮仅落档结论，未改这些方言代码；达梦修复照常提交。

## Dump/run-SQL: FK ordering and auto-indexes
- A schema-level dialect's `selectForeignKeyTables(database, schema)` keyed on `schema` MUST be
  called with `null` first (e.g. `selectForeignKeyTables(null, schema)`). Passing the schema in
  the `database` slot and `null` in `schema` makes `WHERE OWNER = NULL` return nothing, so the
  FK dependency graph is empty and topological sort silently keeps the original order: a child
  table can precede its parent. The run-SQL file then fails with "referenced table does not
  exist" and cascades. This bit both Dameng (`ShellDamengUtil.sortTablesInHandler`) and Oracle
  (`ShellOracleUtil.sortTablesInHandler`); verify by calling both argument orders against a live
  schema and asserting the wrong one is empty / the right one lists FK children.
- Dameng auto-creates a system-named index on FK columns (`INDEX` + digits, e.g. `INDEX33596821`)
  alongside the FK constraint. It is NOT the constraint's own `INDEX_NAME` (that differs).
  Dump handlers must exclude it: `CREATE OR REPLACE INDEX "<system-name>"` fails on the target
  with "invalid index name". Filter by name pattern `INDEX\d+` AND column-set equal to some FK's
  columns, so a user index on the same FK column is kept. A run-SQL "clean file" must be asserted
  by collecting the handler's messageHandler output — exceptions are reported there, not thrown.
- Single-table dump of a child table does not carry its parent's CREATE, so restoring into an
  EMPTY schema cannot satisfy the FK — that is an inherent scope limit, record an explicit SKIP.
  Restore it into a schema where the parent (and referenced parent rows) already exist, then
  assert the FK still rejects orphan rows.

## NoSQL 数据流转矩阵：导入/导出/传输/转储/运行 (2026-12-13)
- `qa/nosql/full/NoSqlDataFlowMatrixTest` 用真服务覆盖四协议数据流转（连接仍取 `NoSqlFullSupport`
  导出模板，端点指向 qa 容器 redis:16379 / valkey:16380 / zk:2181 / mongo:27017）：
  - **Mongo**：JSON/CSV/TXT 导出→导入往返（BSON 扩展类型 `$oid`/`$numberDecimal` 保真）、
    跨库 transport、dump 转储→run script 运行闭环、queryLimit=1 分页不丢行。
  - **Redis/Valkey**：全 key 类型（string/list/set/zset/hash）导出→导入往返（json/csv/xml/excel）、
    TTL 保留、跨库 transport。scene 按格式独立成 cell。
  - **ZK**：多格式子树往返、ACL 往返、跨 chroot transport（二进制字节级保真）。
- **Valkey XML 导出转义 bug**：`ShellValkeyDataExportHandler` 从 Redis 改造时漏掉 `escaped()`，
  含 `& < >` 的键/值写出裸字符 → 导入 StAX `XMLStreamException: ParseError`（entity 名称非法）。
  修复：写记录时对 key/value/type 走 `escaped()`（XmlUtil.escape + 剔除 XML 1.0 非法控制字符）。
  **注意 emoji/代理对**：过滤控制字符时不能按单 `char` 排除 `0xD800-0xDFFF`，否则合法 UTF-16
  代理对（如 😀）被丢弃；用 `c>=0x20 && c!=0xFFFE && c!=0xFFFF` 保留全部合法字符。
  反向验证：去掉转义 → `valkey.export-import.xml` 精确 FAIL（XMLStreamException），json/csv 仍 PASS。
- **ZK 文本格式固有限制**：导入导出处理器按 charset 把节点字节当文本编解码，非 UTF-8 二进制
  （0xFF/0x80）无法在 json/csv/xml/excel 往返保真（变替换字符）。这不是 bug——二进制字节级
  保真由 transport 路径覆盖，文本格式场景显式 SKIP，不静默跳过。
- **夹具坑**：qa-valkey(Valkey 9.1.3) 未装 RedisJSON 模块，`JSON.SET` 报 unknown command；
  ZK client 必须先 `start(timeout)` 再 create；ZK transport 目标 chroot 根节点须预先存在，
  否则 ZooKeeper 连接被拒。`MongoComplexDataIntegrationTest` 用硬编码旧密码会认证失败，
  新矩阵统一走 `NoSqlFullSupport` 的正确凭据。

## 索引方法 × 唯一性组合矩阵 (2026-12-13)
- 用户报错：Oracle 表设计页索引勾「唯一」+ 方法 BITMAP 保存报 `ORA-00968 缺失 INDEX 关键字`
  （`CREATE UNIQUE BITMAP INDEX`），随后重试又报 `ORA-01418 DROP INDEX 指定的索引不存在`；
  截图确认是「唯一 + BITMAP」组合。真库探测（Oracle23c/达梦/PG/SQLServer/MySQL/MariaDB/DB2）
  收集到的**唯一性 × 方法互斥关系**：
  - Oracle：`UNIQUE BITMAP` → ORA-00968（位图不能唯一）；唯一函数索引/唯一 B-tree 合法。
  - 达梦：`CREATE UNIQUE BITMAP/CLUSTER INDEX` → 语法错误；唯一 B-tree 合法。
  - PostgreSQL：仅 BTREE 支持唯一，HASH/GIN/GIST/BRIN/SPGIST 配 UNIQUE 均报
    `access method "xxx" does not support unique indexes`。
  - SQLServer：COLUMNSTORE 系列（含 CLUSTERED/NONCLUSTERED COLUMNSTORE）不能唯一。
  - MySQL/MariaDB：`UNIQUE ... USING BTREE/HASH` 真库合法；DB2 `UNIQUE INDEX ... CLUSTER` 合法。
- **修复策略**：能力判定统一收在 `ShellIndexHelper.methodAllowed/uniqueMethodAllowed/
  uniqueMethodPrefix`，生成器在「唯一 × 方法互斥」时**保留唯一约束、降级方法前缀为默认 B-tree**。
  （唯一性是数据完整性，优先于访问方式优化。）改到 create + alter 两条路径：Oracle
  `indexTypePrefix` 与 `ShellOracleHelper.buildCreateIndexSql`、达梦 `indexCreateSql` 与 create、
  PG `USING` 后缀、SQLServer 方法前缀。**非唯一索引的方法一律照常保留**。
- **测试矩阵**：`qa/IndexMethodUniqueMatrixTest` 生成层 52+12 PASS（能力判定 + 各方言 DDL
  不含非法组合且唯一不丢）；`qa/component/IndexMethodUniqueLiveMatrixTest` 真库层：Oracle/
  达梦/PG/SQLServer 降级 DDL 执行成功且唯一约束真实拦截重复写入，反向验证原始非法组合
  被真库拒绝（3 PASS）。反向验证：把 `uniqueMethodAllowed` 的 ORACLE 分支改 always-true →
  `capability.unique:BITMAP/ORACLE` + `ddl.oracle.unique+bitmap` 精确失败；恢复全绿；再篡改
  PG create 去掉判定 → 仅 `ddl.pg.unique+hash` 精确失败。
- 坑：`methodAllowed` 必须带 unique 参数，非唯一索引不能因互斥判定误丢方法（最初实现踩过）；
  Oracle 用户报的 ORA-01418（DROP 不存在索引）是 ORA-00968 的连锁症状——首次 CREATE 失败吞掉
  旧索引后重试再 DROP 才报，消除 ORA-00968 即断根。
- 既有无关失败：`IndexMethodDialectMatrixTest.spatialIndexColumnMatrix` 的
  `geometry-column` cell 为既存 FAIL（`CREATE OR REPLACE SPATIAL INDEX` 改动后断言未跟上），
  stash 对比确认与本轮无关。

## 索引丢失防回归（DDL 隐式提交方言）

- 隐式提交且把索引变更拆成多条独立 DROP/CREATE 的方言（Oracle/达梦），必须在
  `alertTable` 批次执行**前**用 `ShellDdlHelper.captureDroppedIndexDefinitions` +
  `captureDroppedForeignKeys` 捕获旧定义快照，catch 里 rollback 后 `restoreIndexes` +
  `restoreForeignKeys` 重建。只设 setAutoCommit(false)+rollback **救不了**已隐式提交的 DROP。
- 达梦已接（且索引用 CREATE OR REPLACE INDEX 原子替换）；Oracle 因 ORA-01408 同列禁重索引
  无法 OR REPLACE，本次补齐快照补偿。表名用表级 param 的 db/schema/table，不用对象自身字段。
- 真库核实安全无需补偿：MySQL/MariaDB 单条 ALTER 内 DROP+ADD 服务器侧原子；
  PG/SQLServer/DB2 事务性 DDL 整体回滚；SQLite 单条 SQL 参与事务。
- 验证范式：`qa/component/OracleIndexLossMatrixTest` 造重复数据使「改唯一索引」失败，
  断言旧索引仍在；反向移除补偿必须精确 FAIL（索引列表为空）。

## 索引/触发器/检查失败丢失全方言速查

- 隐式提交且拆成多条独立 DROP/CREATE 的方言必须补偿；单条 ALTER 内 DROP+ADD（MySQL 索引/检查）
  或事务性 DDL（PG/SQLServer/DB2/H2/SQLite）天然安全。
- MySQL/MariaDB **触发器**是独立 DROP+CREATE 两条语句且不支持 CREATE OR REPLACE → 必须补偿：
  `ShellDdlHelper.captureDroppedTriggers`（showCreateTrigger 按 originalName 捕获）+
  `restoreTriggers`（executeTriggerSql 重建），在 alertTable 批次前/ catch 里调用。
- Oracle/达梦触发器用 CREATE OR REPLACE 不删旧；Oracle `CREATE OR REPLACE TRIGGER` 体非法时 DDL
  仍成功（仅 INVALID），故安全性用 DDL 静态断言（无 DROP TRIGGER）验证，别指望抛异常。
- Oracle/达梦检查约束用临时名先建后删，数据校验在 DROP 前，失败不丢旧约束。
- 矩阵：`qa/component/OracleIndexLossMatrixTest`（6）、`TriggerLossMatrixTest`（MySQL/MariaDB）、
  `dameng/DamengConstraintLossMatrixTest`（四类）、H2/SQLite 既有 DesignAndDataTest。

## 改名后立即删除：DDL 名称取决于「rename 是否已执行」(2026-12-14)

- 失败模式 A（删除）：用户在设计页把列 `t1_id` 改成 `t1_id1`（未单独保存）后
  直接删除，Oracle 报 `ORA-00904: "t1_id1": 标识符无效`。被删对象不满足
  `DBObjectList.isChanged`，重命名循环跳过它，只剩按模型新名生成的
  `DROP COLUMN`；库里列仍叫原名。索引/触发器/检查/外键历史上各自用
  `originalName()` 删除，同类风险必须一起纳入回归。
- 失败模式 B（重建）：达梦生成列重建把「RENAME COLUMN 旧→新 → DROP COLUMN」
  拆成两条，DROP 却用 `originalName()`；rename 后库中旧名已不存在，报
  「无效列名」。Oracle 同场景用 `getName()` 正确。规则取决于本地 rename 是否已执行。
- 硬性规则：
  - 纯删除（rename 循环因 deleted 跳过）：DROP 名取
    `StringUtil.blankToDefault(originalName(), getName())`；
  - 同批次先 rename 再 drop 的重建路径（如达梦生成列）：DROP 取 `getName()`；
  - 重建表方言（SQLite）压根不引用被删对象，只断言未保存的新名不泄漏；
  - 未保存的新名不得进入任何 DDL。不要用「先按新名 RENAME 再 DROP」补偿删除：
    改名未保存即不应执行，且 DDL 隐式提交方言会因此产生多余结构变更。
- 已修：Oracle / 达梦 / DB2 / MySQL / MariaDB / PostgreSQL / SQL Server 的
  `columnHandle` 删除列；达梦生成列重建 DROP 改 `getName()`。
- 验证：`TableAlterColumnClauseTest.renameThenDropColumnUsesOriginalName` +
  `damengGeneratedRebuildWithRenameDropsNewName`；`TableAlterRenameDropMatrixTest`
  九方言 × 列/索引/触发器/检查/外键 + 「新建后立即删除」；反向验证：把 Oracle
  索引 DROP 改回 `getName()` → 精确失败于 `DROP INDEX "new_name"`，把达梦重建
  DROP 改回 `originalName()` → 精确失败于 `DROP COLUMN "c1"`，恢复后全绿。
  `RenameThenDropColumnScenario` + `RenameThenDropObjectsScenario` 接入
  `TableDesignMatrixTest`，真库 client 保存 + 目录回读 + 数据保留，
  矩阵基线 31 场景 482 PASS / 0 FAIL / 19 SKIP。

## 新建函数同名保存：create 路径必须 CREATE OR REPLACE (2026-12-14)

- 用户日志：设计页保存函数报 `ORA-00955: 名称已由现有对象使用`，DDL 是裸
  `CREATE FUNCTION "DEMO"."func1"`；随后又级联大量 `Not on FX application thread`。
- 根因：`OracleFunctionCreateSqlGenerator` / `DamengFunctionCreateSqlGenerator`
  固定输出裸 `CREATE FUNCTION`，而 alter 路径本来就是 `CREATE OR REPLACE FUNCTION`。
  PG/SQLServer 的 create 路径也早就用 `CREATE OR REPLACE` / `CREATE OR ALTER`，
  设计页同名「新建」保存无法覆盖。真库探针：第一次裸 create OK、第二次 ORA-00955、
  replace OK；达梦同名报「对象已存在」。
- 修复：两个 create 生成器改用 `CREATE OR REPLACE FUNCTION`（旧行注释保留）；
  `ShellDBFunctionDesignTabController.init/save` 的 `showMask` 回调改为
  `FXUtil.runWait(this::doInit/doSave)`，把读控件、弹输入框、刷新树/参数表等 FX 操作
  切回 FX 线程，避免保存失败后 UI 再抛非法线程异常掩盖真实报错。
- 矩阵：`RoutineAdditionalLiveMatrixTest` 四个 lane 新增
  `function-create-existing-name-replaces`（同名 create 后按返回值验证函数体被替换），
  每 lane 11 PASS；`OracleFunctionCharacteristicTest` / `DamengFunctionCharacteristicTest`
  各加一条 create SQL 前缀断言。
- 反向验证：Oracle 改回裸 CREATE → 离线断言失败 + 真库精确 ORA-00955；达梦改回 →
  「对象已存在」；恢复后 15 PASS / 0 FAIL。

## Oracle 函数返回值选 BIGINT 仍报 PLS-00201 (2026-12-14)

- 用户反馈：同名保存修好后，返回值选 `BIGINT` 保存仍失败：
  `Oracle function compilation failed: DEMO.func2 / PLS-00201: 必须声明标识符 'BIGINT'`。
- 真库探针（11g XE 与 23c FREEPDB1，DEMO/SYSTEM 均一样）：
  `CREATE OR REPLACE FUNCTION ... RETURN BIGINT` **DDL 能执行成功**，但 `ALL_OBJECTS.STATUS=INVALID`，
  `ALL_ERRORS` 正是 `PLS-00201`；`NUMBER` 为 VALID。设计页类型清单里 BIGINT/JSON
  都不被 Oracle PL/SQL 接受；`NUMBER(19)` 这样的受约束类型在函数签名/参数里也会
  报 `PLS-00103: 出现符号 "("`，所以不能简单套表列的 NUMBER(19) 映射。
- 修复：`OracleRoutineParam.routineType` 统一映射函数/过程参数与返回值类型：
  `BIGINT -> NUMBER`（无精度），`JSON -> CLOB`；`getDefinition()`/`getTypeDefinition()`
  都走它，create/alert 与 SQL 预览一致。旧代码注释保留；表列 DDL 不受影响。
- 测试：`OracleFunctionCharacteristicTest` 离线断言无 BIGINT 残留、无 `NUMBER(`；
  `OracleFunctionCharacteristicIntegrationTest` 真库 create/alert 后断言 VALID；
  `RoutineAdditionalLiveMatrixTest` Oracle lane 新增 `oracle-function-bigint-return-valid`
  （12 PASS）。定向 4 类共 21 PASS / 0 FAIL。
- 反向验证：把映射临时改回 BIGINT → 离线断言失败，真库精确报
  `PLS-00201: 必须声明标识符 'BIGINT'`（矩阵场景与用户日志同为 LINE 2 POSITION 8），恢复全绿。

## 查询输入卡顿：补全索引加载缺 CAS 防重入 (2026-12-14)

- 用户反馈：查询页一打开，输入内容特别慢甚至卡死，怀疑索引初始化。
- 链路：`DBQueryEditor.initNode` 的 `setOnKeyReleased` → `prompt()` →
  `activateIndex()` → `useScope()`。加载是 `ThreadUtil.start` 异步的，
  而判重用 `if (scopeIndex.isLoaded()) return;`——**加载窗口期内 isLoaded 恒为 false**，
  每次按键都再启动一个 `loadScope` 线程（每线程表/视图/函数/过程/序列 5 类元数据查询），
  快速输入在几秒内堆积几十个线程打满连接池并卡住 FX 输入。库/模式列表 `refreshSchemas`
  同样按 `isDatabasesLoaded()` 判重，加载期重复。
- 既有 `activate-idempotent` 场景只测「加载完成后」重复激活，覆盖不到加载窗口期，故此前全绿。
- 修复：`ShellQueryIndex.Scope` / `ShellQueryIndex` 增加 CAS 原语
  `tryBeginLoad()/endLoad()/loadCount()`、`tryBeginDatabasesLoad()/endDatabasesLoad()/databasesLoadCount()`；
  9 方言 `useScope`（PG/SQLServer/MySQL/MariaDB/Oracle/Dameng/DB2）与 H2/SQLite `activateIndex`
  改用 CAS 占用，异步加载任务 `finally` 释放。加载期重复激活直接返回，交给已有的
  `handleToken` 轮询等待就绪。强制刷新 `refreshIndex` 不走 CAS、语义不变。
- MySQL/MariaDB 库列表随作用域在 loadScope 内加载，由作用域 CAS 一并保护；
  Oracle/Dameng/DB2 的 `refreshSchemas` 加带占用参数的重载，确保占用与释放成对。
- 测试：`ShellQueryIndexTest` 3 条（32 线程并发只一个占用、失败释放后可重试、库列表并发）；
  `QueryIndexScopeTest` 3 条架构断言（各方言 useScope 用 tryBeginLoad 且 finally 释放、
  库列表加载防重入、索引暴露 CAS 原语）；新增真库端到端 `QueryTypingLoadOnceLiveTest`
  （PG 连续 30 次 useScope 后 loadCount 只 +1、已加载后再 30 次不增长）。
  回归原 `QueryCompletionIndexLiveMatrixTest` 等 16 tests / 0 fail。
- 反向验证：PG useScope 临时改回 `isLoaded()` 判重 → 端到端 `expected:<1> but was:<0>`
  且架构断言精确报「postgresql useScope 未用 CAS 占用加载任务」，恢复全绿。

## 视图导出入口统一 (2026-12-14)

- 表节点右键菜单在分隔符后提供「导出数据」，视图基类菜单原本缺该项；只有 H2/SQLite
  方言各自在 `appendMenuItems` 补了，其余 7 个方言视图节点点不到导出。
- 修复：`ShellDBViewTreeItem.getMenuItems()` 统一在分隔符后、克隆前加
  `MenuItemHelper.exportData(this::export)`；`export()` 基类实现改为按
  `viewObjects=true` 走数据工作流工厂（方言覆写保留）。H2/SQLite 的
  `appendMenuItems` 旧行注释保留，避免菜单重复。视图分组 `ShellDBViewsTreeItem`
  在刷新后同样提供导出，作用域沿用父节点 `dataScope()`。
- 导出页：`ShellDataAdapter.exportViewObjects` 默认复用 `objects(client,scope,VIEW)`，
  各方言无需再写 selectViews；`ShellDataViewFactory` 加 viewObjects 重载，
  `ShellDBDataExportController.initTables()` 按该标记只列视图并按对象名预选。
- 测试：`ShellTreeArchitectureTest` 2 条（菜单位置、对象列表链路）、
  `ShellDBViewTreeItemExportMenuTest` 运行时断言菜单只出现一条且在分隔符后克隆前。
  反向移除菜单项 → 架构测试与运行时测试均精确失败，恢复全绿。
- 已知基线问题（与本次改动无关）：`ShellTreeArchitectureTest.groupNodesShareStandardRendering`
  因 `ShellDBTablesTreeItemValue` 富文本模式失败；`ShellDBTreeItemSqliteAlterTest`
  因本机未安装 `sqlite-3` 驱动报 2 个 ERROR。

## SQL Server 外键引用模式作用域：UI 下拉连到 master (2026-12-14)

用户截图：库 `EASYSHELL_SQLSERVER`、模式 `EASYSHELL_SRC`、表 `OBJECT_TEST`，新增外键的
「被引用模式」显示 `db_datareader`、引用表下拉为空。**不是 DDL bug**，是设计页作用域断链：
`SQLSERVER` 的 `connectByDatabase()=true`（连接按库划分，模式只在语句层），库名传空即连到
`master`，那里只有 13 个 `db_*`/`INFORMATION_SCHEMA` 系统模式。

| 环节 | 旧行为 | 修复 |
| --- | --- | --- |
| 新增外键 | `initDesignForeignKey` 不补作用域 | 显式值为空时补 dbName/schema/referencedDatabase |
| 引用模式 getter | 只回退 schema，无显式快照 | `explicitReferencedSchema()` 区分显式/回退，回退仅 显式→schema，**禁止回退 dbName**（那是库名） |
| 模式下拉 | `selectSchemas()` 无参 → `connection(null)` → master | `client.selectSchemas(dbName)` |
| 引用表下拉 | `init(null, scope, ...)` 库名写死 null → master | 传 `foreignKey.getDbName()` + 引用模式 |
| 被引用字段下拉 | `referencedColumnControl` 的 `dbName=null`，`selectColumns` 连 master 查不到列 | `connectByDatabase` 时传 `foreignKey.getDbName()`，模式放 `DBColumnSelectParam.schema` |
| 回读外键 | `selectForeignKeys` 未 `setDbName` | 补 `setDbName(database)` |

H2 (`SINGLE`) / DB2 (`SCHEMA`) 不受影响；PostgreSQL (`DATABASE_SCHEMA`) 同理必须传库名。
矩阵条目与五组反向验证见
[table-design-integration-matrix.md §8.1](references/table-design-integration-matrix.md)；
测试为 `SqlServerForeignKeySchemaScopeTest`（9 例，免真库）+ `H2ForeignKeySchemaScopeTest`（4 例）。
记忆点：**设计页外键的四个下拉/字段控件（模式、表、字段）共用同一条规则——凡 `connectByDatabase`
方言，凡要建连接取元数据，库名一律取 `foreignKey.getDbName()`，模式只进语句参数。**

## SQL Server 触发器改名/克隆「Trigger definition not found」(2026-12-14)

用户报告：SQLServer 上重命名与克隆触发器失败，报 `ShellException: Trigger definition not found`。
根因同属 `connectByDatabase` 断链：`showCreateTrigger/dropTrigger/rebuildTrigger` 都用
`trigger.getDbName()` 建连接，而 `selectTriggers` 只 setSchema、没回填 dbName →
读定义时 `connection(null)` 落到 master → 空定义 → 抛异常。PostgreSQL 的 `selectTriggers`
本就回填了 dbName，所以只有 SQLServer 中招。

修复：`ShellSqlServerClient.selectTriggers` 回填 `trigger.setDbName(param.getDbName())`；
`ShellDBSchemaTreeItem.triggerDefinition` 读定义前对 `connectByDatabase` 方言补空库名/模式兜底。
测试 `SqlServerTriggerScopeIntegrationTest`（2 例，不指定默认库真库复现），反向验证去掉
`setDbName` 后两例精确 FAIL `expected:<EASYSHELL_SQLSERVER> but was:<null>`。
矩阵条目见 [object-lifecycle-integration-matrix.md §6.1](references/object-lifecycle-integration-matrix.md)。
记忆点：**凡 `connectByDatabase` 方言，任何回读的 DB 对象（表/视图/索引/外键/触发器/例程）
都必须回填 dbName，否则下游按对象建连接的读写全部落到 master。**

## SQL Server 类型重命名「schema does not exist」(2026-12-14)

用户日志：重命名自定义类型 `PHONE_LIS1T_clone_...` 报
`Create new type ... failed; ... The specified schema name "EASYSHELL_SRC" either does not
exist or you do not have permission to use it.`。
根因：`ShellTypeTarget.renameType` 用 `DBScopeLevel.database(typeScope())` 推库名；
SQLServer 的 scope 是模式名（`scopeLevel=SCHEMA`），`database(scope)` 返回 null，
`rebuildType` 拿空库名连到默认库 master，在 master 下找不到 `EASYSHELL_SRC`。
修复：`ShellTypeTarget` 新增 `typeDbName()`，由 `ShellDBSchemaTreeItem` 返回节点真实库名；
`renameType` 改为 `type.setDbName(typeDbName())` + `scopeLevel().schema(scope)`。
测试 `SqlServerTypeRenameScopeIntegrationTest`（2 例，不指定默认库真库复现），
反向验证 `typeDbName()` 返回 null 后两例精确失败：
`expected:<EASYSHELL_SQLSERVER> but was:<null>` 与用户同款 schema 不存在报错。
矩阵条目见 [object-lifecycle-integration-matrix.md §40](references/object-lifecycle-integration-matrix.md)。
记忆点：**DBScopeLevel.database(scope) 只适用于连接按 scope 划分的方言；凡
`connectByDatabase()` 方言，「库+模式」必须分别取节点库名和 scope，禁止用 `database(scope)`
反推库名（索引/触发器/类型的重建对象都要遵守）。**

## 全项目 connectByDatabase 作用域排查 + SQL Server 回读库名遗漏 (2026-12-14)

用户：「发现这个问题相当多，扫描整个项目是否还能找到类似的隐患，包括其他数据库也要排查」。
全项目扫描结论——`connectByDatabase()` 方言只有 3 个（SQLSERVER/MYSQL/MARIADB，来自
fx-db `DBDialect` 的 `connectionScope=DATABASE`）。其中只有 SQLServer 的 `scopeLevel=SCHEMA`
（错位组合），MySQL/MariaDB 的 `scopeLevel=DATABASE`（dbName 即作用域，无独立 schema）。
- 审计探针实证（不指定 database 的默认库连接读取目标库对象）：SQLServer 的
  selectTable/View/Sequence/Function/Procedure/Column/Check 回读对象 `dbName` 全为 null，
  `showCreateView/Function/Procedure/Sequence` 定义长度=0（连到 master 读不到）；
  对照 MySQL/PostgreSQL 的同名 selectXxx 均正确回填 dbName。
- 修复：这些 selectXxx 回读构造对象时统一回填查询库名（与 MySQL/PostgreSQL 对齐，旧逻辑注释保留）。
  测试 `SqlServerReadbackScopeIntegrationTest`（5 例真库），反向验证移除 selectView 的
  `setDbName` 后精确失败：`expected:<EASYSHELL_SQLSERVER> but was:<null>`。
- 已审计、无需修改的路径：数据传输 handler（各方言均显式 setDbName/sourceDbName）、
  设计页（target 工厂带库名）、LLM tools（tableTarget/viewTarget 显式构造）、
  H2 dump（SINGLE 方言 dbName 无关）。`applyIndexScope/applyTriggerScope` 的
  `level.database(scope)` 对 SQLServer 返回 null，但 selectIndexes/selectTriggers 已回填 dbName
  使其不触发；对 MySQL 该调用本就正确——记为已审计的非活跃隐患。
矩阵条目见 [object-lifecycle-integration-matrix.md §48](references/object-lifecycle-integration-matrix.md)。
记忆点：**connectByDatabase 方言的 selectXxx 回读，必须和 showCreateXxx 的取库名方式对称——
showCreateXxx 读对象 dbName，回读就得回填 dbName。扫描同类问题时先按 DBDialect 的
connectionScope/scopeLevel 分组，只有「按库连接 + 模式作用域」的方言（SQLServer）会踩坑。**

## SQL Server 数据传输克隆聚集索引表失败 (2026-12-14)

- Symptom: 数据传输建目标表报 `Cannot create more than one clustered index ... Drop the existing clustered index 'PK_...'`。
- Root cause: 源表合法结构为主键 NONCLUSTERED + 普通列 CLUSTERED 索引；`showCreateTable` 把主键写成无修饰 `PRIMARY KEY`（目标库默认 CLUSTERED），随后又 `CREATE CLUSTERED INDEX`，目标库回放冲突。
- Fix: showCreateTable 读 `SYS.INDEXES.TYPE_DESC`，PK 为 NONCLUSTERED 写 `PRIMARY KEY NONCLUSTERED`、UQ 为 CLUSTERED 写 `UNIQUE CLUSTERED`；顶层设计页生成器此前已修，传输路径单列遗漏。
- Test: `SqlServerTransportClusteredIndexTest`（真库 2）、`SqlServerClusteredIndexDdlTest`（6，纯 SQL）。
- Reverse validation: 回退聚集方式后端到端精确失败上述错误、断言用例 FAIL；恢复全绿。
- Matrix: object-lifecycle-integration-matrix.md §49。

## SQL Server 数据传输/运行SQL落盘失败：IDENTITY 误判与自引用外键 (2026-12-14)

- Symptom: 传输批量 INSERT 报 `Cannot insert explicit value for identity column ... IDENTITY_INSERT is set to OFF`（COMPLEX_TYPES/TRIGGER_TARGET/OBJECT_TEST）与 `The INSERT statement conflicted with the FOREIGN KEY SAME TABLE constraint "FK_E2E_SELF"`（PROBE_E2E）。
- Root cause A: `insertBatch` 的 identity 检测 helper 用无参 `connection()` 落 master，目标库表查不到 IS_IDENTITY，误判非 identity 而不写 SET IDENTITY_INSERT ON。
- Root cause B: SELECT * 无 ORDER BY，子行先于父行落入批量 INSERT；自引用 FK 逐行即时校验冲突。达梦已有同类禁用/恢复，SQLServer 遗漏。
- Fix A: helper 增加 database 参数按对象所属库切连接。
- Fix B: 传输处理器与运行文件处理器落盘前 NOCHECK 自引用约束、全部落盘后 WITH CHECK CHECK 恢复；工具方法集中 ShellSqlServerUtil。
- Test: `SqlServerTransportIdentitySelfRefTest`(3)、`SqlServerRunSqlScopeIntegrationTest`(2)。
- Reverse validation: 回退 identity 检测精确复现 IDENTITY_INSERT OFF；去掉禁用/恢复精确复现 FK SAME TABLE 冲突；恢复全绿。
- 测试夹具坑: DROP SCHEMA 前必须先删库内表，否则残留数据造成假主键冲突。
- Matrix: object-lifecycle-integration-matrix.md §50。

## 树右键菜单生命周期（UI 类问题的排查口径）
- 菜单文案正确但动作错绑（如「新增视图」执行「关闭模式」）时，优先查
  `ContextMenuManager` 全局单例：下一次 show 会 destroy + setItem 改写**已显示**菜单的
  items/onAction；`clearContextMenu()` 还会直接清空 items 造成空菜单。
  `FXTreeView` 已改为每次右键创建独立 `FXContextMenu`，隐藏旧菜单后只
  `setContextMenu(null)`，不能用 `clearContextMenu()`。
- 右键取节点必须按事件命中单元格（`contextMenuTargetItem`），不能直接回退
  `getSelectedItem()`；但即便回退发生，独立菜单也能保证文案与动作一致。
- 回归：`TreeContextMenuReproTest` 单 FX runnable 覆盖错节点、菜单重建、延迟隐藏、
  二次右键改写四项；反向恢复全局单例路径精确失败
  `expected:<add-view> but was:<close-schema>`。详见矩阵 §47.1。
- **菜单绝不能销毁借来的菜单项**：`ContextMenu#getItems().clear()` 安全，但对
  `Destroyable` 逐个 `destroy()` 会把树节点复用的 `FXMenuItem` 改成空文本/空动作；
  之后 `menu.show()` 仍 `showing=true`，但窗口极小不可见还抓鼠标，用户表现为
  「菜单没出现、点哪都没反应」，切节点才恢复。`FXContextMenu` 用
  `setDestroyItemsOnHide(false)` 标记「只借用」；`FXTreeView` 左键关闭菜单必须
  `hide()` + `setContextMenu(null)`，禁止 `clearContextMenu()`。
- 树节点菜单项可能返回 `null`（`MenuItemAdapter` 默认实现），filter 必须 null 安全，
  且整段 `try/finally { e.consume(); }`；否则异常后内置 handler 会用空 `contextMenu`
  弹空菜单并掩盖真实原因。单元格未绑定节点时用 `getTreeItem(cell.getIndex())` 兜底。
- 回归：`RealMouseMenuReopenTest`（真实 Robot，单 Stage）覆盖 5 轮「右键 A→左键关闭→
  左键选中 B→右键 B」、null 菜单节点、缓存菜单项复用三类；反向去掉
  `setDestroyItemsOnHide(false)` 精确失败 `缓存菜单项被销毁，再次右键=null`。详见矩阵 §49。

## Completion evidence

Report:

- the concrete client methods exercised;
- database/container and driver version;
- test class and executed test count;
- formats and complex types covered;
- for dump/run-SQL work, the generated file was actually executed and the rows
  read back, including hostile encodings/separators and every explicit SKIP;
- parameter entries covered (name-only / table-only / combined / mismatched);
- for file-based dialects, the temporary database file used and that the run was not skipped;
- any removed business-layer SQL, with the client method that replaced it;
- any server-imposed limitation, with the database error code;
- targeted commands run and whether anything was skipped.

Do not use a full regression suite for routine iterations unless the user asks for it.

## 2026-12-15 近三日数据库修复审查与暴力回归补充

- **例程参数基类**：`ShellDBRoutineParamBase` 的函数参数模式限制按方言区分：仅 MySQL、SQL Server 函数参数强制 `IN` 且下拉禁用；MariaDB 10.8+、DB2 编译型 SQL 标量函数、Oracle、PostgreSQL、达梦函数支持 `OUT/INOUT`（不得锁成仅 `IN`）。DB2 含 OUT/INOUT 参数的函数体必须用 `BEGIN ... END`（不能用 `BEGIN ATOMIC`），函数参数方向需从 `SYSCAT.ROUTINES.TEXT` 解析；MariaDB 函数生成器仅对非 `IN` 参数输出模式关键字。回归 `FunctionParamModeTest`、`Db2FunctionParamDefinitionTest`、`Db2ObjectLifecycleClientIntegrationTest.functionWithOutputParamsSupportsModes`、`MariadbClientContractIntegrationTest.functionParameterModesSupportOutAndInout`、`SqlServerDesignUiTest`。详见矩阵 §56。
- **数据导出第 2 步**：`ShellDBDataExportController.initTables()` 后台线程内所有控件读写必须 `FXUtil.runWait`，且 `fileType.selectedToggle()` 必判空后读 `userData`；回归 `DataExportInitTablesUiTest`（后台线程调用、监听表格项变化断言无 off-FX 变更、切换格式后每项 `getExtension()!=null`）。反向去掉判空精确失败 NPE。
- **多 UI 测试类同 JVM**：`qa.JavaFxToolkitSupport.ensureStarted()` 统一 `Platform.setImplicitExit(false)`，否则前一类关闭最后窗口后 JavaFX 退出，后续 `Platform.runLater`/`FXUtil.runWait` 永久超时（`FX task timeout`）。
- **SQLite 隔离 provider**：`SqliteDriver.useTestProvider()` 无参只导入隔离注册表（id `custom-sqlite-<ver>`），连接默认仍解析 `sqlite-3` 报 `DBDriverNotFoundException`；必须 `SqliteDriver.useTestProvider(ShellConnect)` 或 `ShellDBProviderConfig.select(connect, id, version, source)` 把 provider 钉到连接。凡自建连接测试（含 `ShellSqliteViewColumnsRefreshTest`、`ShellSqliteBrokenViewNavigationTest`、`SqliteDataWorkflowUiIntegrationTest`）均需 pin。
- **默认作用域**：Oracle/Dameng/DB2 适配器 `defaultScope` 返回登录用户（模式=用户），MySQL/MariaDB/Mongo 跳过系统库；相关集成测试断言应据此对齐（`OracleDataWorkflowUiIntegrationTest`、`DamengDataWorkflowUiIntegrationTest`）。
- **JSON 连接冒烟**：`docker/mongo/mongo-ssl-compose.yml` 需有效证书（重签 CA/服务端+客户端双用途 `mongo.crt`/`mongo.key`、`mongo.pem`=crt+key）且 `allowConnectionsWithoutCertificates:false` 必须配客户端证书；Oracle11g 例程/子用户需先 `CREATE USER "demo2"` 并授权。冒烟脚本覆盖 28 PASS / 9 SKIP（本地缺失文件/占位密码跳过）。

## 数据库跳板机/代理真库矩阵与 SOCKS5 地址类型修复 (2026-12-16)

- 新增 `qa/network/DbJumpProxyLiveMatrixTest`：复用 docker 真实设施——跳板 `qa-sftp`(127.0.0.1:2222) → 二级跳板 `easyshell-qa-jump2`(host.docker.internal:2223)，以及 4 种代理 http-open(31280)/http-auth(31281)/socks-open(31282)/socks-auth(31283)（认证 `proxyuser/proxy-pass`），覆盖 MySQL/MariaDB/PostgreSQL/SQL Server/Oracle/DB2/达梦 + H2。H2 未接入跳板/代理能力，非直连单元格显式 SKIP。
  - 每格执行「连接→探针查询→CREATE TABLE→INSERT→SELECT 回读→DROP TABLE」；认证代理追加错误凭据必须快速失败；跳板目标用宿主机不可解析的 `host.docker.internal`、代理目标用容器网桥 `172.17.0.1`，成功 SQL 即证明流量确实经过跳板/代理而不是退化成直连。
  - 结果：矩阵 **71 PASS / 0 FAIL / 7 SKIP**；并发压力 `-Dqa.network.stress.threads=8 -Dqa.network.stress.iterations=4` **112/112 完成、0 失败**。
- 本轮修复的代理缺陷：
  - PostgreSQL 42.7+ / SQL Server 13.x 的 socketFactory 使用无参 `createSocket()`：代理 socket 工厂必须覆写无参重载，用 targetHost/targetPort 调 `ShellProxyUtil.createSocket`；构造器 arg 扩为 8 段并同步 `authType`（否则认证代理 401 / authentication failed）；SQL Server `initConnection` 还需注入 `socketFactoryClass` 与 `socketFactoryConstructorArg`。
  - DB2：原 `ShellDb2ProxyTunnel` 仅支持 SOCKS（系统属性），HTTP 代理会挂起；统一改用 `ShellDBProxyTunnel` 并经 `rewriteProxyConnectionString` 把 JDBC URL 主机端口改写为 `127.0.0.1:localPort`。
  - 达梦：原仅把代理配置写进 DBConnConfig 不生效、静默直连；改为与 MySQL 一致的 `ShellDBProxyTunnel` + `127.0.0.1:localPort`，close 时释放隧道。
- SOCKS5 根因修复（`base-common` `ProxyUtil.socks5Handshake(Socket...)`）：旧实现把 IP 字面量也按域名 ATYP=0x03 发送，dante 每次都要解析 DNS，Docker DNS 偶发抖动导致约 5s 卡死，隧道静默关闭本地连接后表现为 MariaDB `unexpected end of stream, read 0 bytes from 4`；且每个回复只 `read` 一次，分包时会误判并残留响应字节污染后续应用数据。修复：IPv4→ATYP=0x01、IPv6→ATYP=0x04、域名才 0x03；认证/连接响应按 ATYP 长度 `readFully` 并完整消费绑定地址+端口。base 仓库同步 `mvn -o -pl base-common -am -DskipTests install`。
- 回归：`ProxyUtilHandshakeMessageTest`（4 用例，新增 IP 字面量 ATYP 与分包响应+残留字节断言）；反向把 IPv4 分支强制走域名路径精确失败 `IP 字面量应使用 IPv4 地址类型 expected:<1> but was:<3>`；修复后 4/4 PASS。

## 数据库受限子用户权限矩阵 (2026-12-16)

- 新增 `qa/permission/SubUserPermissionLiveMatrixTest`，覆盖 MySQL/MariaDB/PostgreSQL/SQL Server/Oracle/DB2/达梦/H2 共 8 方言：
  - 管理员创建唯一后缀受限子用户，仅授登录所需权限（Oracle/达梦 `CREATE SESSION`）与表 T1 的 `SELECT, INSERT`；同时创建未授权表 T2。
  - 子用户场景：连接与探针查询、授权 SELECT 读到 seed、授权 INSERT 并回读、未授权 UPDATE/DELETE/DROP TABLE/CREATE TABLE/SELECT 未授权表必须返回数据库权限类错误（MySQL 1142/1044、PG 42501、SQL Server permission denied/3701、Oracle ORA-01031/ORA-00942、DB2 SQL0551N/SQLSTATE=42501、达梦权限错误码、H2 90096 `Not enough rights`），且被拒后种子数据与表仍完好；错误密码必须快速被认证类错误拒绝；清理必须成功删除对象与账号。
  - 结果：矩阵 **88 PASS / 0 FAIL / 0 SKIP**；压力 `-Dqa.subuser.stress.threads=12 -Dqa.subuser.stress.iterations=8` **64/64 完成、0 失败**（错误密码仅首轮执行，避免触发 Oracle 默认 FAILED_LOGIN_ATTEMPTS=10 锁定账号）。
- 方言要点：
  - DB2 子用户需 `docker exec easyshell-db2 useradd + chpasswd` 创建 OS 用户，并 `GRANT CONNECT ON DATABASE TO USER`；清理 `userdel -r`。
  - PostgreSQL 清理角色前必须先 `DROP OWNED BY role` 撤销授权依赖，否则 `DROP ROLE` 报 `role ... cannot be dropped because some objects depend on it`。
  - H2 支持对象级 GRANT 与用户级拒绝（TCP 模式，`sa` 建表授权即可），错误为 `90096 Not enough rights for object ...`；错误密码为 `Wrong user name or password [28000]`。
  - `DBQueryResults.isSuccess()` 只看顶层 errMsg，单条语句失败保存在各 `DBQueryResult.msg/isSuccess`；矩阵断言必须同时检查每个 result。
  - 权限错误断言按方言白名单匹配「权限/对象不可见」类错误，禁止把 NPE / ClassCast / 超时 / 协议 EOF 当作合理错误。

## 视图可编辑性纳入记录矩阵默认要求 (2026-12-19)

- 记录矩阵 `RecordDriver.supportsUpdatableView()` 默认 `true`，仅 SQLite 原生只读视图覆写
  `false`；`ViewScenario` 对支持方言必须验证 `target.editable()=true` 且经视图
  UPDATE/INSERT/DELETE 落到基表并回读一致。9 方言真库（含 Access 独立用例）全部覆盖。
- 驱动 `viewTarget()` 必须经 `selectViewsSimple`/`selectView` 加载真实视图，禁止手工
  new 视图对象绕过 `updatable` 标记；视图不存在直接抛错。
- Oracle 修复：`selectView`/`selectViews` 在 full=false（树节点列表路径）原先无条件
  `setUpdatable(true)`，改读 `ALL_VIEWS.READ_ONLY` 判定，防止只读视图误显可编辑。
- 基线：本地 H2+SQLite 121 PASS/3 SKIP；PG 59/1；MySQL 59/2；MariaDB 59/2；
  SQLServer 59/3；DB2 59/3；达梦 59/3；Oracle 60/2，均 0 FAIL。

## GreatSQL 专用协议接入与真库矩阵 (2026-12-24)

- 镜像 `greatsql/greatsql:latest` 实测为 **GreatSQL 8.4.4-5**（基于 MySQL 8.4 LTS，`SELECT VERSION()`=`8.4.4-5`，`@@version_comment`=`GreatSQL, Release 5, Revision 39b389cdf3b`），能力与 MySQL 8 对齐（支持函数/过程/触发器/事件/检查约束，不支持序列），应以 MySQL 实现为蓝本生成 `greatsql` 专用包，而非以 TiDB（能力更少）为蓝本。
- **自动不可见主键**：镜像默认 `sql_generate_invisible_primary_key=ON`，无主键表自动增加 `my_row_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT INVISIBLE`，`INFORMATION_SCHEMA.COLUMNS` / `SHOW FULL COLUMNS` / `SHOW INDEX` 均能看到（`COLUMN_KEY=PRI`，`EXTRA='auto_increment INVISIBLE'`），但 `SELECT *` 不返回它。元数据层若把它当普通列/主键，记录页会按 `SELECT *` 取不到该列而抛 `Column 'my_row_id' not found`。`ShellGreatsqlClient.selectColumns` 必须过滤这种自动生成主键（`ShellGreatsqlHelper.isAutoGeneratedInvisiblePrimaryKey`），使该表按无主键表处理（记录页走按原值更新/删除）；`selectIndexes` 已排除 PRIMARY，克隆表也不会带上不可见主键。
- **列级 REFERENCES 被忽略**：MySQL 8.4 语法接受列级 `col INT REFERENCES parent(id)` 但直接丢弃（不建外键）；MySQL 9.x 才支持。夹具里用列级写法表达外键时，GreatSQL 驱动建表必须改写为表级 `FOREIGN KEY (col) REFERENCES parent(id)`，否则“插入不存在父键应被拒绝”场景会真实失败。排查外键场景先 `SHOW CREATE TABLE` 确认约束是否真的建上。
- **默认时区 +08:00**：镜像 `/etc/my.cnf` 写死 `default_time_zone="+8:00"`。`TIMESTAMP` 取值范围随会话时区换算，`1970-01-01 00:00:01` 在东八区会报 `Incorrect datetime value`（UTC 镜像下合法）。极端值夹具应使用任意时区都合法的边界（如 `1970-01-02 00:00:00` / `2038-01-18 00:00:00`），不要假设服务端为 UTC。
- **AUTO_INCREMENT 回读测试**：`information_schema_stats_expiry=0` 已验证在 GreatSQL 8.4 上生效；测试里构造改表对象时必须先写入旧值建立原始快照再写新值（`change.setAutoIncrement(before.getAutoIncrement()); change.setAutoIncrement(12L)`），否则 `DBBaseObject#putData` 会把首次写入的 12 当作原始值，`isAutoIncrementChanged()` 为 false，生成器根本不输出 `ALTER TABLE`，现象与缓存未刷新相同（`expected 12 but was 4`）。
- 容器端口避开既有 13306/33306/33307，使用 **13307**；Windows 上不要挂载单个 `init.sql` 文件（可能导致 `docker run` 挂死），启动后 `docker exec -i ... mysql ... < init.sql` 手工导入。QA 矩阵已加入 GreatSQL lane：`JdbcProtocolMatrixTest`、`CloneNameBoundaryMatrixTest`/`ForeignKeyFailureDialectMatrixTest`/`IndexMethodDialectMatrixTest`/`IndexMethodUniqueMatrixTest`、`DataExtremeLiveMatrixTest`/`DataImportExportLiveMatrixTest`/`DataTransportLiveMatrixTest`/`TableClearTruncateMatrixTest`。
- 基线：GreatSQL 专用测试 71 run / 0 fail / 1 skip（`GreatsqlComplexDataFixtureTest` 默认按设计跳过，需 `-Dgreatsql.complex.fixture=true` 生成持久夹具）；新增 `GreatsqlProtocolArchitectureTest`、`GreatsqlProtocolIntegrationTest`、`GreatsqlUiIntegrationTest` 覆盖驱动清单默认端口 3306、图标 `GreatsqlSVGGlyph`、FXML 页面加载、不可见主键过滤与产品识别。
- **CHECK_CLAUSE 多一层转义与克隆约束重复**：GreatSQL 的 `INFORMATION_SCHEMA.CHECK_CONSTRAINTS.CHECK_CLAUSE` 会比标准 SQL 多转义一层（`(_utf8mb4'NEW',...)` 返回 `(_utf8mb4\'NEW\',...)`，内嵌引号返回 `\\\'`），直接拼进 `ADD CONSTRAINT` 会报 `SQLSyntaxErrorException ... near '\'NEW\',_utf8mb4\'ACTIVE\',_utf8mb4\'CLOSED\')))'`；`selectChecks` 必须经 `ShellGreatsqlHelper.unescapeCheckClause`（复用 GENERATION_EXPRESSION 的还原规则）还原。另 `CREATE TABLE ... LIKE` 会复制 CHECK 约束并自动改名，`cloneTable` 不得再把源表 checks 以 `created=true` 传给 `alertTable`，否则克隆表出现重复检查约束；回归 `GreatsqlGeneratedColumnTest.unescapesInformationSchemaCheckClause`、`GreatsqlCloneTableGeneratedColumnLiveTest.cloneWithRecordsKeepsCheckConstraintsWithoutDuplicates`。
## OceanBase 独立协议接入经验 (2026-12-24)

- **独立协议而非通用 JDBC**：新增 `ShellPrototype.OCEANBASE`（值 `Oceanbase`，非全大写）、`DBDialect.OCEANBASE`、`SqlDatabase.OCEANBASE`、`OceanBaseSqlDialect` 与 `ShellOceanbaseClient` 独立包；`driver/drivers.json` 的 `oceanbase-jdbc` 由 `compat` 升级为 `standard`，但连接分派仍走 OceanBase 原生协议。通用 JDBC 仅作兜底。
- **驱动与容器**：`com.oceanbase:oceanbase-client:2.4.19`（`com.oceanbase.jdbc.Driver`），URL `jdbc:oceanbase://host:port/db`，用户名必须 `user@tenant`（如 `root@test`）；本地驱动目录 `~/.easyshell_dev/drivers/oceanbase-jdbc-remote-2.4.19/` 缺 `meta.json` 时测试报 `JDBC provider not installed`。容器 `oceanbase/oceanbase-ce:4.3.5-lts`（版本串 `5.7.25-OceanBase_CE-v4.3.5.1`，端口 2881，库 `demo`）。
- **4.3.5 能力边界**：不支持事件（`CREATE EVENT`/`SHOW CREATE EVENT` 报 1064，`isSupportFeature(EVENT)=false` 且树不加载事件分组）；函数仅支持 `IN` 参数（`OUT/INOUT` 报 1064），过程支持 `IN/OUT/INOUT` 且 `PARAMETERS.PARAMETER_MODE` 可回读；`CREATE SEQUENCE` 可执行但无 `SHOW CREATE SEQUENCE` 回读，本期不提供序列；`VIEW_ROUTINE_USAGE` 不存在、`VIEW_TABLE_USAGE` 可用；`VIEWS.IS_UPDATABLE`、`SHOW CREATE VIEW/FUNCTION/PROCEDURE/TRIGGER`、`CREATE OR REPLACE VIEW`、`SET SESSION information_schema_stats_expiry=0` 可用。
- **方言坑**：① `ANSI_QUOTES` 下用双引号建带生成列的表后，生成列 INSERT 报 `Data truncated for column 'TOTAL'`，生成表 DDL 引号统一转反引号（`quoteSql`）；② MySQL 模式忽略列内联 `REFERENCES`，外键 DDL 必须改写为表级 `FOREIGN KEY`（`rewriteForeignKeys`）；③ 表名默认小写存储，`show tables` 与 dump 回读名称小写，克隆/替换名称必须大小写不敏感（正则 `(?i)`），测试比较表名忽略大小写；④ 过程/函数/视图克隆的 `SHOW CREATE` 结果名可能小写，名称替换用大小写不敏感正则。
- **中文注释乱码**：`obclient` 导入 UTF-8 的 `init.sql` 默认按 latin1 解码，会把中文 `COMMENT` 双编码成 `Ã¤Â¸Å¡` 类乱码（JDBC 以 utf8mb4 回读即乱码，`obclient` 终端因再做 latin1→UTF-8 转换反而显示正常）。导入命令必须带 `--default-character-set=utf8mb4`，并在 `init.sql` 顶部加 `SET NAMES utf8mb4;`；已乱码的对象需重新导入修复。
- **测试要点**：所有真库 lane 识别 `"Oceanbase".equalsIgnoreCase(prototype)`；连接与读超时对仿真环境放宽至 120s（极端 500 条并发批量插入场景 300s）；每次真机测试前 `docker restart easyshell-oceanbase` 并等待新日志出现 `boot success` 后再等约 25s（`Server is initializing` 表示尚未就绪）；单条 `docker exec obclient` 含 `BEGIN...END` 需单条 `-e` 或 `DELIMITER`。
- **矩阵基线**：契约 8/8、记录矩阵 59 PASS/0 FAIL/2 SKIP、终端冒烟 5/5、信息冒烟 2/4、查询执行 13/13、补全索引 10/4、视图 8/8、表克隆 7/7、索引 8/1、触发器 8/8。

## 2026-12-25 数据库/模式统一弹窗与全量回归

- **需求 1 统一页面**：所有数据库的“数据库新增/编辑”“模式新增/编辑”统一为 4 个 FXML + 4 个控制器（`controller/db/database|schema/ShellDBDatabaseAdd/UpdateController`、`ShellDBSchemaAdd/UpdateController`，FXML `fxml/db/database|schema/`）。差异用 `visible=false managed=false` 的动态区块控制；能力与属性上提到 fx-db `DBClient`（`newDatabase()/newSchema()`、`supportDatabaseCharset/Collation/Owner/Encoding/Comment/CommentUpdate()`、`collations(String)`、`supportSchemaPassword/Owner/Rename()` 等）与 `DBDatabase/DBSchema` 默认属性。旧的 38 个方言控制器 Java 逐行注释、38 个旧 FXML 全文 XML 单块注释保留（`<!--` 位于首行、`-->` 位于末尾，XML 声明与根节点均在注释内，不保留活动声明/根节点）。矩阵 `qa/DatabaseSchemaDialogMatrixTest`（3 用例）校验 4 页面 FXML/控制器接线、动态区块能力开关、旧控制器逐行注释与旧 FXML 全文单块注释。
- **PolarDB-X 实例级函数删除**：`DROP FUNCTION IF EXISTS db.fn` 在 PolarDB-X 报函数不存在（实例级函数存放在 `mysql` 库，`SHOW FUNCTION STATUS` 名为 `mysql.fn`）。`ShellPolardbxClient.dropFunction` 对 `isPolardbxServer()` 必须生成 ``DROP FUNCTION IF EXISTS `mysql`.`fn` ``；回归 `PolardbxClientIntegrationTest`、`PolardbxDataWorkflowUiIntegrationTest`（PolarDB-X 5.4.19 实际支持函数/过程，仅触发器/事件不支持）。
- **PolarDB-X 新增数据库检查优化**：PolarDB-X 建库时库元数据已可见，但 `CREATE DATABASE` 响应要等所有物理分片库预热完成。`ShellPolardbxClient.createDatabase` 采用独立建库连接+后台线程，主线程首次 100ms 即检查 `SHOW DATABASES`，未命中后按 100→200→400→800→1000ms 指数退避（总检查上限 15s），并复用同一条检查连接，避免原每轮新建连接和首次等待 1s 造成的建库卡顿；库已可见时立即取消/关闭后台建库线程返回，状态变更用 CAS 防止覆盖失败结果。回归：`PolardbxClientContractIntegrationTest#tableLifecycle` 真库通过（容器 `easyshell-polardb:33308`）。
- **Windows 文件锁**：fx-db `DBDataXmlTypeFileReader` 必须持有并关闭传入 StAX 的 `FileInputStream`（StAX 关闭 reader 不会关闭外部流），否则 Windows 上导出 XML 后 `Files.deleteIfExists` 一直报文件被占用；回归 `PostgresqlDataFormatRoundTripTest`。
- **快照变更检测测试写法**：新建 DB 对象后必须先把旧字段写入并 `commitCurrentData()`，再写新值 + `setChanged(true)`；若构造后直接设置“非法定义”，`originalData` 缺少该键导致 `isChangedXxx()` 为 false，生成器静默不执行 DDL，失败路径测试会误以为“执行成功”。已修正 `SqlServerDesignUiTest`、`OracleIndexLossMatrixTest`、`DamengConstraintLossMatrixTest`、`qa/component/TriggerLossMatrixTest`（触发器/PLSQL 非法定义分支）。
- **QA 矩阵端点默认值**：`QaDefaults` 与各 live matrix 的 endpoint helper 必须与 `docker/` 实际端口/凭据对齐：MySQL `33306 root/mysql@2026`、MariaDB `33307 root/mariadb@2026`、Dameng `15237 SYSDBA/SYSDBA001`。此前多处硬编码旧端口 `13306/33306/25237` 与旧密码 `123456/SYSDBA`，在仅跳过不可达库时不会报错，但容器在线后会连到 MySQL 或其他服务报 `Access denied`；已统一修复组件/信息/数据/查询/例程/作用域等 QA 测试。排查 live 矩阵时先看 SKIP 原因，不要把“连错端口导致的 Assume skip”当通过。
- **Oracle slim 与完整镜像**：Oracle Free 23c `slim-faststart`/`-lite` 镜像缺 `libxdb`，任何 `DBMS_METADATA.GET_DDL`/XMLTYPE 会报 `ORA-00600 [unable to load XDB library]` 并关闭连接，随后回退路径报 `ORA-17008` / `ORA-00931`；需使用完整镜像 `container-registry.oracle.com/database/free:23.5.0.0`（23ai Free 23.5.0.24.07，9.45GB，端口 31521 / FREEPDB1，`ORACLE_PWD=easyshell@2026`），并手工导入 `docker/oracle/init-23c.sql`。完整镜像下读取 XMLTYPE 列还可能出现 `java.lang.VerifyError: Bad return type`（`NamedTypeAccessor$XMLFactory.createXML` 返回 `oracle/xdb/XMLType` 不被 `oracle/sql/Datum` 接受）：原因是本地 `~/.easyshell_dev/drivers/oracle-23-remote-23.26.4.0.0/meta.json` 的 `depFiles` 为空，驱动类与项目 test 依赖的 xdb 分属不同类加载器；将同版本 `xdb-23.26.4.0.0.jar`、`xmlparserv2-23.26.4.0.0.jar` 加入 provider 目录并写入 `depFiles` 后 `OracleComplexDataIntegrationTest` 24 run 0 fail。
- **openGauss Lite 镜像与驱动**：`enmotech/opengauss-lite:5.1.0` 在 docker.io/daocloud/1ms.run 等源不可用，但华为 SWR 镜像 `swr.cn-north-4.myhuaweicloud.com/ddn-k8s/docker.io/enmotech/opengauss-lite:latest` 可拉取（308MB，实际版本 **openGauss-lite 5.0.3 build 89d144c2**）。`docker tag` 为 `enmotech/opengauss-lite:5.1.0` 后按 `docker/opengauss/docker-compose.yml` 启动 `easyshell-opengauss`（`GS_PASSWORD=OpenGauss@2026`，主机端口 15434）；容器 healthy 后用容器内 `/usr/local/opengauss/bin/gsql`（先 `export LD_LIBRARY_PATH=/usr/local/opengauss/lib:/usr/local/opengauss/lib64`）手工导入 `docker/opengauss/init.sql`。本地驱动目录需存在 `opengauss-jdbc-remote-7.0.0-og/{opengauss-jdbc-7.0.0-og.jar,meta.json}`（坐标 `org.opengauss:opengauss-jdbc:7.0.0-og`，`driverClass=org.opengauss.Driver`），缺失时 live 测试报 `JDBC provider not installed: opengauss-jdbc`，并因缺失回调触发 JavaFX `Toolkit not initialized`。
- **PostgreSQL 版本**：PostgreSQL 虚拟生成列（`GENERATED ... VIRTUAL` / `SET EXPRESSION`）需 PG18（`postgres:18`，测试端口 15435），PG16 上这两例会按版本/方言报错。
- **回归基线（2026-12-25）**：MySQL/MariaDB/PostgreSQL(PG18)/GreatSQL/TiDB/Kingbase/Dameng/DB2/PolarDB-X/OceanBase/H2/SQLite/DuckDB/etcd 包测试与 QA 组件/数据/信息/查询/记录/例程/作用域/协议矩阵均执行；补充 Oracle 完整镜像（包测试与 29 个 QA lane 全部通过）与 openGauss Lite 5.0.3（契约 17/17、记录 1/1、12 个 QA lane 12/12 全部通过）；除 Oracle 11g 独立 lane（按设计 skip）外 0 失败。详见项目 `agents/数据库页面统一与全量回归报告.md`。

## Dolt 专用协议接入与真库矩阵 (2026-12-29)

- **专用协议而非通用 JDBC**：`DBDialect.DOLT`、`ShellPrototype.DOLT="Dolt"`、独立 `cn.oyzh.easyshell.dolt` 包与 `ShellDoltClient`/`ShellDoltConnManager`；`driver/drivers.json` 的 `dolt-jdbc` 为 `standard`（驱动 `com.mysql.cj.jdbc.Driver`、URL `jdbc:mysql://{host}:{port}/{database}`、默认端口 3306），不在通用 JDBC 兼容模板（`templates`）中。图标 `DoltSVGGlyph` / `/fx-svg/database/Dolt.svg`。
- **容器与连接**：`docker/dolt/docker-compose.yml`（镜像 `dolthub/dolt-sql-server:latest`，Dolt **2.9.1**，MySQL 协议版本 `8.0.31`，容器名 `easyshell-dolt`，端口 `13309:3306`，`root / Dolt@2026`，库 `demo`，卷 `easyshell-dolt-data`）。初始化 `docker/dolt/init.sql` 通过一次性 `mysql:5.7` 客户端容器经 `host.docker.internal:13309` 执行；本地服务端镜像无 mysql 客户端。
- **Dolt 方言实测要点**：
  1. **无序列**（`CREATE SEQUENCE` 语法错误），支持 EVENT 与 CHECK（`ShellDoltClient.isSupportFeature` 仅返回 `EVENT`/`CHECK`，实测生效）；无 `SET DEFAULT` 外键动作。
  2. **视图只读但 `INFORMATION_SCHEMA.VIEWS.IS_UPDATABLE='YES'`**：直接 DML 报错；`VIEW_TABLE_USAGE` 为空。EasyShell 通过简单单表纯投影视图到基表映射恢复编辑，多表/复合主键/表达式视图保持只读（`applyViewUpdateMapping` 以 `mapping != null` 设置 `updatable`）。通配投影 `SELECT *` / `SELECT alias.*` 在 `ShellDoltClient.resolveViewUpdateMapping` 中按基表列顺序展开后再映射，`ShellViewDefinitionUtil.columnAlias` 对通配投影回填基表主键列名，使直接查询表的简单视图可编辑。
  3. **视图定义无引号**：`VIEW_DEFINITION`/`SHOW CREATE VIEW` 返回 `SELECT id AS view_id, name FROM view_source` 等无标识符反引号；`ShellViewDefinitionUtil.columnAlias` 必须支持未加引号列别名回退解析（`COLUMN_ALIAS_PATTERN` + `SIMPLE_COLUMN_PATTERN`）；`SELECT *` / `alias.*` 需单独识别为通配投影。
  4. **列类型 `COLLATE` 后缀**：`SHOW FULL COLUMNS.Type` 会返回 `varchar(32) COLLATE utf8mb4_0900_ai_ci`、`text COLLATE ...`；`selectColumns` 需剥离 `(?i)\\s+COLLATE\\s+\\S+\\s*$`。`DoltColumn.parseType` 无括号分支不得再调用 `setType`（否则无限递归 StackOverflow），有括号分支需先 `super.setType(_type)` 使 ENUM/SET 子项按字符串解析而非 Integer.parseInt。
  5. **事件元数据跨库坑**：`INFORMATION_SCHEMA.EVENTS` 跨库查询会用当前 session 库解析所有事件体并报 `ERROR 1146 table not found`；`SHOW EVENTS FROM db` 在别的会话为空。读取事件必须先 ``USE `<db>` ``，再 `SHOW EVENTS`/`SHOW CREATE EVENT`；`SHOW EVENTS` 无 `Comment/On Completion/Definition` 列，需从 `SHOW CREATE EVENT` 的 DDL 用正则解析 `DO ...`、`COMMENT '...'`、`ON COMPLETION [NOT] PRESERVE`。
  6. **索引与 JSON**：`FULLTEXT`/`USING HASH` 索引会被静默存为 BTREE；索引前缀长度被接受但忽略（`Sub_part=NULL`），索引矩阵允许方法按空列表断言；JSON 返回紧凑格式（如 `{"a":1,"text":"中文"}`），测试按去空白归一化比较。
  7. **系统库**：`DoltDataAdapter.isSystemDatabase` 为 `information_schema/mysql/performance_schema/sys`；`SCHEMATA` 不列出 `mysql`；无 `dolt` schema。
  8. **几何值读取**：Dolt JDBC 返回几何列为 `byte[]`，内部格式为 `4 字节 SRID + WKB`；Dolt 的 `ST_AsText(?)` 不接受原始二进制（报 `Invalid GIS data provided to function st_aswkt`），须剥离前 4 字节后用 `ST_AsText(ST_GeomFromWKB(?))` 转 WKT。`ShellDoltHelper.getGeometryString` 统一处理，覆盖记录页 `selectRecords`、单记录 `selectRecord`、视图记录和查询结果 `ShellDoltQueryResult`。
  9. **删除表清理触发器/历史孤儿触发器兼容**：Dolt 在部分克隆/异常删除链路下会遗留 `dolt_schemas` 中的孤儿触发器；此时 `INFORMATION_SCHEMA.TRIGGERS` 和 `SHOW TRIGGERS` 会因引用已不存在的表整体报 `1146 table not found`，导致打开无关表设计页失败。根因处理：`ShellDoltClient.dropTable` 删除表前直接按 `dolt_schemas` 片段匹配宿主表并 `DROP TRIGGER IF EXISTS` 显式清理该表全部触发器（不依赖已被孤儿拖垮的 `INFORMATION_SCHEMA.TRIGGERS`），`cloneTable` 异常清理路径同样先清克隆触发器再删表；`selectTriggers` 保留 1146 回退读取 `dolt_schemas` 并按现存表过滤，以兼容历史遗留孤儿数据。
  10. **复制例程 DDL 声明名**：Dolt 的 `SHOW CREATE FUNCTION/PROCEDURE` 返回无引号且可能不带库名的声明（如 `CREATE FUNCTION fn_add(...)`），不能只替换 MySQL 风格的反引号名称；`ShellDoltClient.cloneFunction`/`cloneProcedure` 通过 `renameCreateRoutine` 正则替换 `FUNCTION`/`PROCEDURE` 后的声明名（兼容裸名、反引号名及 `db.name` 限定名），否则克隆会报 `FUNCTION ... already exists`。
  11. **例程转储/传输去库限定**：Dolt 会原样保存创建语句；经 EasyShell 保存的函数/过程带源库限定名（如 ``CREATE FUNCTION `demo`.`fn` ...``）。转储文件或跨库传输时若保留该限定，执行后会落到源库而不是选中的目标库（源库已存在同名对象时报 already exists）。`ShellDoltDataDumpHandler`、`ShellDoltDataTransportHandler` 对函数/过程使用 `ShellDoltHelper.unqualifyRoutineDdl` 去掉库限定前缀后再落盘/执行。
- **回归入口**：`DoltClientContractIntegrationTest`、`DoltDataWorkflowIntegrationTest`、`DoltViewUpdateIntegrationTest`、`DoltUiIntegrationTest`；QA 车道在 `JdbcProtocolMatrixTest#doltProtocol`、`DataExtremeLiveMatrixTest#doltExtremeData`、`DataImportExportLiveMatrixTest#doltImportExport`、`DataTransportLiveMatrixTest#doltTransport`、`TableClearTruncateMatrixTest#doltClearTruncate`，以及索引/克隆/弹窗/外键/驱动声明静态矩阵。`endpoint(..., defaultDatabase)` 的第 5 参数是默认库（`demo`），不要误填密码。
- **基线（2026-12-29）**：Dolt 四类集成测试 26/26 PASS（含 `POINT/LINESTRING/POLYGON/MULTIPOINT/MULTILINESTRING/MULTIPOLYGON/GEOMETRYCOLLECTION/GEOMETRY` 记录页与查询结果几何读取回归、`SELECT *` / `alias.*` 简单视图可编辑与通过视图保存回归、函数/存储过程克隆声明名替换回归、带库限定名例程转储/跨库传输去限定回归，以及克隆表后删除表清理触发器不留孤儿回归）；协议矩阵 1/1；极端数据 11 PASS/0 FAIL/0 SKIP；导入导出 23 PASS/0 FAIL/2 SKIP（`null-vs-empty` 与 `exact-decimal` 为通用文本/Excel 格式限制）；传输 14 PASS/0 FAIL/0 SKIP；清空截断 1/1；静态/入口/i18n/架构测试全部通过。`JdbcClientContractIntegrationTest#driverTemplates` 因本机 MySQL 33306 不可达被 Assume skip；`ShellDBDataFxmlTest` 存在历史 `CLICKHOUSE` 能力缺失失败（与 Dolt 无关）。

## InterSystems IRIS 专用协议接入与真库矩阵 (2026-12-30)

- **专用协议而非通用 JDBC**：`ShellPrototype.IRIS = "Iris"`（`osType` 同为 `"Iris"`）、fx-db `DBDialect.IRIS`、`base-common` `IrisSqlDialect`（`SqlDatabase.IRIS` / `SqlDialects` / `SqlLexicalProfile`）与 `cn.oyzh.easyshell.iris` 全套专用包：`ShellIrisClient`/`ShellIrisConnManager`、对象/记录/查询/补全/导入导出/转储/传输/终端/`ShellIrisLLMTools`（`llm/iris_tool.txt`）。`drivers.json` 驱动 `iris-jdbc`（`com.intersystems:intersystems-jdbc:3.11.1`，`com.intersystems.jdbc.IRISDriver`，URL `jdbc:IRIS://{host}:{port}/{database}`）独立声明，不在通用 JDBC 兼容 `templates` 中。图标 `IrisSVGGlyph` + 纯 `<path>` `/fx-svg/database/iris.svg`。
- **容器与连接**：`docker/iris/`（README.md、docker.txt、init.sql；compose 镜像 `easyshell/iris-local:2025.3` 由本地 `easyshell/iris:2025.3` 构建，容器 `easyshell-iris` 映射 `11972:1972`、`15273:52773`，账号 `_SYSTEM` / `Iris#Pass2026`，命名空间 `USER`，默认 schema `SQLUser`）。镜像设了 `FAKETIME=-60d` 时钟回拨与 `cpuset: "0-3"`，无数据卷挂载（`docker compose down` 即丢数据）。`init.sql` 可重复执行（26 个批次，先 `DROP SCHEMA IF EXISTS "IRIS_DEMO" CASCADE`）。
- **引擎与作用域坑（真机实测）**：
  1. **schema 切换**：IRIS 的 `Connection.setSchema(...)` 是 no-op，默认 schema 恒为 `SQLUser`；`ShellIrisClient.connection(db, schema)` 若忽略 schema，未限定表会落到 `SQLUser` 报 `-30 Table not found` / EXPLAIN 报 `-482`。**严禁用 `SET OPTION DEFAULT_SCHEMA`**——它会污染计划缓存导致跨 schema 串数据。统一方案是 `ShellIrisSqlScopeUtil` 词法补 `"schema".` 前缀（跳过字符串、双引号标识符、注释、CTE 名，幂等），`ShellIrisClient` 的 `executeSql`/`executeSingleSql`/`executeSqlList`/`explainSql`、终端 `IrisTerminalPane` 与 LLM `ShellIrisLLMTools.execSqlRawInScope` 全部走它；`connection(db, schema)` 不覆写默认 search_path 语义时，未限定 SQL 必须先补前缀。
  2. **LLM 集成三个隐藏坑**：`LLMDBToolsUtil.formatResult` 是硬编码 `instanceof` 链，新方言结果类漏加分支时 `execute_sql` 静默返回字面量 `"OK"`（静态注解检查测不出，必须真库断言返回文本含真实列值且不 startsWith `"Execution failed:"`、不等于 `"OK"`）；`AbstractJdbcLLMTools.execSqlRawInScope` 默认把 `scope.display()` 当 database 传给 `executeSqlRaw`，对 IRIS 这种 database=命名空间/schema=schema 双层作用域必须覆写为传 `defaultDatabase()` + 已限定 SQL；改 `LLMDBToolsUtil` 后必须复跑共享 LLM 守卫（`ShellLLMToolsTest`/`LLMToolSelectionTest` 等）。
  3. **类型/字面量参数化 `%qpar` 与 BOOLEAN**：IRIS JDBC 的语句参数化会把 `DATE '2026-11-29'`/`TIME`/`TIMESTAMP` 改写成 `DATE :%qpar(14)` 报 `-1 expected, : found`；`0x0001` 报 `Parameters not allowed in Statement class`；`X'0001'` 把 `X` 当字段名报 `-29`。日期时间直接写 ISO 字符串字面量 `'2026-11-29'`/`'09:30:15'`，二进制写普通字符串字面量。裸写列类型 `BOOLEAN` 报 `SQLCODE -400 / ERROR #5373 Class 'User.BOOLEAN' does not exist`（IRIS 把未知类型名当用户持久类），布尔列用 `BIT`。`NUMERIC`/`DECIMAL` 精度上限 **16**（`suggestSize` 与字段收窄按 16）。列注释不支持表级 `COMMENT ON`，用列内联 `%Description '...'`（放在 `NOT NULL` 之后）。
  4. **DDL/DML 不支持清单**：不支持计算列、表级 CHECK、多行 `VALUES` 的 `INSERT ... VALUES (...),(...)`、`SEQUENCE`、表级 `COMMENT ON`、`ON UPDATE CURRENT_TIMESTAMP`、`RESTRICT` 外键动作、例程 `SQL SECURITY`（四种写法均报 `-1`）。因此 IRIS `isSupportFeature`/`supportTableComment`/`supportRoutineComment` 白名单不加入，`ShellDBTreeItem` 的 `case IRIS` 对函数/过程高级页签返回 `null`（避免克隆模板只剩 `securityType` 的空高级页签导致用户设置静默丢失）。
  5. **例程参数与函数体**：例程参数名和 `:hostVar` **禁止下划线**（加双引号也不行），设计页参数名与示例脚本须用驼峰/无下划线名。函数 `RETURN` 后不直接跟复杂算术，统一写 `SELECT <expr> INTO :r; RETURN :r; END`。`DROP FUNCTION`/`DROP PROCEDURE` **不带括号**（`DROP FUNCTION IF EXISTS "SCH"."FN"`）。视图改名用「先 `CREATE` 新视图（或 `CREATE OR REPLACE`）再 `DROP` 旧视图」并保留旧视图回滚能力；`DROP SCHEMA IF EXISTS "X" CASCADE` 可用。
  6. **触发器**：`DROP TRIGGER` 存在 `INFORMATION_SCHEMA`/`SQLSchemaName` 前缀重叠误删坑（`DROP TRIGGER IF EXISTS "PFX_B"."TG"` 可能命中 `PFX` 下同名触发器）——`ShellIrisClient` 已在执行 DROP TRIGGER 前做存在性守卫，DDL 生成始终全限定名，测试新增 `t11DropTriggerPrefixSchemaOverlapSafety` 专门验证。触发器体里 `{COL}` 或 `{{COL}}` 经 JDBC `Statement` 发送会被 ODBC 转义/参数化解析，`CREATE TRIGGER` 成功但触发时报 `SQLCODE -131 ... User defined SQL function '...PNEW' does not exist`；`:new.COL`/裸列名/`NEW.COL` 同样失败。需要可移植的初始化脚本时用不含行引用的静态字面量体（如插入固定标记字符串），不要把 `{col}` 触发器塞进通用 `init.sql`。
  7. **元数据细节**：空 schema 在 `INFORMATION_SCHEMA.SCHEMATA`/`getSchemas` 里**不可见**（必须拥有至少一个表/对象后才列出），而 `CREATE SCHEMA` 会写入包定义 `^oddPKG(,"sqlname")`。`ShellIrisClient` 通过 `CALL %Library.Global_Get(?, '^oddPKG(,"sqlname")', '', 1, 1, 0)` 读取当前命名空间包定义的 `sqlname`，与 `getSchemas` 结果按忽略大小写合并为 `schemaCatalog`，供 `selectSchemas`/`existSchema` 统一使用；读取包定义异常时降级仅用元数据，并过滤系统名及含 `.` 的历史非法 sqlname。`createSchema` 走 `CREATE SCHEMA IF NOT EXISTS`，避免 `existSchema` 竞态或大小写差异触发 `SQLCODE -476 Schema already exists`。元数据列别名用 `AS "Schema"`（方括号别名报错）；`DBQueryResults.isSuccess()` 只反映整体 `errMsg`，多语句/部分失败必须逐 `getResults()` 元素检查 `isSuccess()`；`hasQueryResult`（`isSuccess && columnList 非空`）决定是否开结果 tab；`DBRecordSelectParam` 3 参构造器第 3 参是表名 String。测试清理 `DROP SCHEMA` 用会抛错的 `executeSqlList(ns, null, List.of("DROP SCHEMA IF EXISTS ... CASCADE"))` 并 `JulLog.error` 记录异常，**不要用吞异常的 `executeSqlSimple` + `catch ignored`**（会在 schema 残留未删时完全无感）；同前缀 schema（如 `IRS_N` 与 `IRS_N_OTHER`）清理先删长名。
  8. **隔离级别与 JDBC 测试**：IRIS 默认事务隔离级别是 `READ UNCOMMITTED`（允许脏读），验证跨连接未提交不可见性的场景必须显式 `ScenarioAssert.skip` 并放在**建表之前**（`JdbcProtocolMatrixTest#jdbc-isolation-two-connections` 原先建表后 skip return，绕过了 `try/finally` 留下测试表导致后续 `-201 Table already exists`）。连接池不同连接交叉执行未提交 DDL/DML 再查元数据容易互相锁等待挂起，临时脚本/转储验证用单 JDBC 连接 `autoCommit=true` + `setQueryTimeout(30)`。外置 IRIS jar 不在 Maven test classpath 上，`JdbcProtocolMatrixTest` 里用 `URLClassLoader` 加载 `.m2` 下 jar 并以匿名 `java.sql.Driver` 包装类 `DriverManager.registerDriver` 注册。临时 Java 探针 `main` 末尾务必 `System.exit(0)`（IRIS JDBC 有非守护线程，否则 JVM 不退出）。
- **共享测试框架顺带修复**：`ScenarioAssert.runChecked` 原先在 `checkThrows` 内调用 `ScenarioAssert.skip(...)` 后无条件再记一条 PASS，`CoverageMatrix.render()` 又因「PASS 优先于 SKIP」显示 PASS（出现 `TOTAL: 9 PASS ... 1 SKIP` 与表格行 PASS 不一致）。修复：`CoverageMatrix` 新增 `cellCount()`/`statusAt(int)`，`runChecked` 记录执行前后下标区间，若区间内已记 SKIP 则不再补 PASS。新协议接入时记得同步硬编码计数断言（如 `QueryIndexScopeTest` 的 `.indexReady(indexReady(` 总数由 20 改为 21）。
- **回归入口与基线（2026-12-30）**：专属 9 测试类 56 项（含空 schema 树节点回归）+ `QueryIndexRefreshArchitectureTest` 5 项 = 61/61 PASS（含真实 GUI 11、LLM 5、生命周期安全 4、参数收窄 5、补全刷新 3、终端 3）；共享守卫批次 109/109 PASS；数据 QA 极端 11/0/0、导入导出 23/0/2（CSV `null-vs-empty` 与 Excel `exact-decimal` 全局限制）、传输 14/0/0、清空截断 7/0/0；`JdbcProtocolMatrixTest#irisProtocol` 8 PASS/0 FAIL/1 SKIP（`READ UNCOMMITTED`）；7 个静态方言矩阵全部 PASS（不支持项记显式 SKIP）；`docker/iris/init.sql` 两遍 26/26 OK；三仓 `git diff --check` exit 0、`mvn -o -q -DskipTests test-compile` 通过、测后容器残留 schema 数为 0。

## CrateDB 专用协议接入与真库矩阵 (2026-12-31)

- **专用协议而非通用 JDBC**：`ShellPrototype.CRATEDB = "CrateDB"`（`osType` 同为 `"CrateDB"`）、fx-db `DBDialect.CRATEDB`、`base-common` `CrateDbSqlDialect`（`SqlDatabase.CRATEDB` / `SqlDialects` / `SqlLexicalProfile`）与 `cn.oyzh.easyshell.cratedb` 独立包（`ShellCrateDBClient`/`ShellCrateDBConnManager`/`ShellCrateDBHelper`/`ShellCrateDBLLMTools`/`CrateDBSqlUtil`/生成器/对象/数据处理器/查询与补全/终端/树/设计页/连接页/LLM 工具模板 `llm/cratedb_tool.txt`）。`drivers.json` 的 `cratedb-jdbc`（`io.crate:crate-jdbc-standalone:2.9.0`，`io.crate.client.jdbc.CrateDriver`，`jdbc:crate://{host}:{port}`，默认端口 5432）为 `standard`，不在通用 JDBC `templates` 中。图标 `CrateDBSVGGlyph` + 纯 `<path>` `/fx-svg/database/crateDB.svg`。
- **容器与连接**：`docker/cratedb/`（`docker-compose.yml`、`docker.txt`、`README.md`、`init.sql`）；容器 `easyshell-cratedb`（`crate:latest`，实测 **6.5.4**），端口 `15436:5432`（PostgreSQL 线协议/JDBC）与 `14200:4200`（HTTP SQL），账号 `crate`（空密码），默认 schema `doc`，数据卷 `easyshell-cratedb-data`。`crash` CLI 走 HTTP `localhost:4200`（传 5432 会报 HTTP BadStatusLine）；初始化命令：`Get-Content -Raw -Encoding UTF8 docker\cratedb\init.sql | docker exec -i easyshell-cratedb crash --hosts localhost:4200 -U crate --format raw`。Windows 下直接 `docker start` 容器通过 shell 可能挂起，容器常驻即可，测试直连 `127.0.0.1:15436`。
- **方言能力边界（真机实测）**：
  1. 类型支持 BOOLEAN、SMALLINT、INTEGER、BIGINT、BYTE、REAL、DOUBLE PRECISION、NUMERIC(p,s)、TEXT、VARCHAR(n)、CHARACTER(n)、TIMESTAMP (WITH/WITHOUT TIME ZONE)、DATE、IP、GEO_POINT、GEO_SHAPE、OBJECT(DYNAMIC/STRICT/IGNORED)、ARRAY(T)；无 TIME 列、UNIQUE、FOREIGN KEY、IDENTITY/SERIAL 自增；支持 CHECK、单列/复合 PRIMARY KEY、`GENERATED ALWAYS AS expr`、DEFAULT、NOT NULL。
  2. 不支持 `CREATE INDEX` / `DROP INDEX` / `ALTER TABLE ADD|DROP INDEX` / `ALTER COLUMN TYPE` / `ALTER VIEW` / `TRUNCATE TABLE` / 多表 `DROP` / `SHOW INDEX`；索引只能内联于 `CREATE TABLE`：`INDEX "name" USING FULLTEXT|PLAIN ("col") [WITH (analyzer = '...')]`，源列须文本类型；`ALTER TABLE ADD COLUMN`/`RENAME COLUMN`/`RENAME TO`、`CREATE OR REPLACE VIEW` 可用。改分片/副本/列策略/索引/CHECK 走临时表重建脚本（`__easyshell_new`），`CREATE TABLE new (LIKE old)` 不复制索引/PK，`cloneTable` 需重建并带数据。
  3. 主键约束：`CLUSTERED BY`/`PARTITIONED BY` 列必须是主键一部分（`CLUSTERED BY` 非 PK 报 `Clustered by column ... must be part of primary keys`）；`SHOW CREATE TABLE` 的 `WITH` 中 `column_policy` 默认 `strict`（显式 `dynamic` 才回读 dynamic）。
  4. 写入可见性：INSERT/UPDATE/DELETE 后默认 ~1s refresh 才可见；`insertRecord`/`updateRecord`/`deleteRecord`/`clearTable`/`truncateTable` 及 `insertBatch`（按 INSERT 目标表去重）写后 `REFRESH TABLE`，测试查询需等待或显式 refresh。
  5. JDBC 绑定/取值：数组参数必须 `ps.setArray(i, conn.createArrayOf(typeName, Object[]))`；OBJECT 可 `setString` JSON；SQL 字面量 OBJECT 用 `{k = 'v'}`、GEO_POINT 用 `'POINT (1 2)'`、GEO_SHAPE 用对象形式 `{type = 'Point', coordinates = [1.0, 2.0]}`（JSON 字符串无法 cast 到 geo_shape）；`OBJECT(STRICT)` 写入未声明键报 `Cannot add column ... to strict object`；查询返回 OBJECT 为 `LinkedHashMap`、ARRAY 为 PgArray，统一由 `ShellCrateDBDataUtil` 标准化。
- **元数据与 GUI 实测坑（`CrateDbUiIntegrationTest` 暴露并修复）**：
  1. `information_schema.columns` 会把动态 OBJECT 的嵌套子列（如 `metadata['k']`）也列出；`selectColumns` 必须追加 `AND column_name = column_details['name']` 只取顶层列，否则 `SELECT *` 列数与记录页按 position 回退错位报 `栏位索引超过许可范围`。
  2. `CrateDBColumn.copy` 不能用 `normalizeType`（会截掉括号）覆盖类型文本，必须保留 `ARRAY(TEXT)` / `OBJECT(DYNAMIC)` / `VARCHAR(n)` / `NUMERIC(p,s)` 完整原文，否则表设计/重建 DDL 输出 `ARRAY`/`OBJECT` 报语法错。
  3. `CrateDBTable` 表选项（CLUSTERED BY、PARTITIONED BY、number_of_shards、number_of_replicas、column_policy）从 `SHOW CREATE TABLE` 尾部解析并保留原始值；表设计隐藏注释页签（不支持表注释），视图设计隐藏注释与空白高级页签；生成列面板编辑 `GENERATED ALWAYS AS` 表达式。
  4. `ShellCrateDBClient.selectVersion()` 缓存读取不能直接 `String.valueOf(this.getProperty("version"))`（泛型推断为 `char[]`，二次调用 ClassCastException 并弹模态框卡死 FX 线程），应先赋给 `Object`。
  5. 跨 schema 数据传输：`ShellCrateDBDataSqlUtil.tableCreateSql` 返回带源 schema 限定的建表 SQL，`ShellCrateDBDataTransportHandler` 必须先用 `CrateDBSqlUtil.replaceSchema` 替换为目标 schema 再执行，否则在源 schema 报 already exists。
- **回归入口与基线（2026-12-31）**：`CrateDbProtocolIntegrationTest`(7)、`CrateDbLLMToolsIntegrationTest`(5)、`CrateDbDesignAndUiIntegrationTest`(6)、`CrateDbDataWorkflowIntegrationTest`(5)、`CrateDBInitScriptIntegrationTest`(1)、`CrateDbUiIntegrationTest`(10) 共 **34/34 PASS**；数据工作流覆盖 8 格式导出、5 格式导入新建表、整库转储→删对象→运行 SQL 文件恢复、跨 schema 表+视图传输；`docker/cratedb/init.sql` 真容器连续执行两遍全 OK（`demo.object_test` 6 行、`demo.complex_types` 1 行且 `c_generated=690`、`v_object_test` 5 行、索引与 CHECK 存在）。共享守卫通过并同步硬编码计数：`QueryIndexScopeTest` 21→22、`ShellAddConnectGuidFxmlTest` 49→50/category 23→24/加 `"cratedb"`、`ShellDriverFxmlTest` 72→74/jumpForms 50→52；`I18nResourceIntegrityTest` 12/12。三仓改动保持未 commit/未 push。
## TDengine 专用协议接入与真库矩阵 (2026-12-31)

- **专用协议而非通用 JDBC**：`DBDialect.TDENGINE`、`ShellPrototype.TDENGINE = "TDengine"`、独立 `cn.oyzh.easyshell.tdengine` 包（`ShellTdengineClient`/`ShellTdengineConnManager`、树/标签/查询/补全/记录/导入导出/转储/传输/终端/`ShellTdengineLLMTools` + `llm/tdengine_tool.txt`）与 `util/tdengine`、`data/tdengine`、`tabs/tdengine`、`trees/tdengine`、`terminal/tdengine`、`controller/connect/tdengine`、`db/data/adapter/TdengineDataAdapter`。`drivers.json` 的 `taos-jdbcdriver` 为 `standard`（`com.taosdata.jdbc:taos-jdbcdriver:3.10.1@dist`，`com.taosdata.jdbc.ws.WebSocketDriver`，URL `jdbc:TAOS-WS://{host}:{port}/{database}`，默认端口 6041），不在通用 JDBC 模板中。图标 `TDengineSVGGlyph`（纯 `<path>`）。
- **容器与驱动版本硬约束**：`docker/tdengine/` 镜像固定 `tdengine/tdengine:3.3.6.0`（容器 `easyshell-tdengine`，`16030->6030`、`16041->6041`，root/taosdata，库 `demo`）。**3.10.1 驱动最低要求服务端 3.3.6.0**，旧镜像 3.3.3.0 建连直接报 `ERROR (0x2321): minimal supported version is 3.3.6.0, but got 3.3.3.0`；不要只升级 `drivers.json` 而沿用 3.3.3.0 容器。`CREATE DATABASE ... DAYS 1` 会报语法错，统一 `CREATE DATABASE IF NOT EXISTS demo KEEP 365 DURATION 10`；新版本镜像首次启动可直接工作，创建数据库约 17–25 秒。`init.sql` 面向新库，导入后 `demo.object_test` 6 行、`demo.complex_types` 1 行；测试结束删除 `easyshell_tdengine_*` 临时库。
- **引擎语义要点**：
  1. 普通表/超级表首列必须是 `TIMESTAMP`，JDBC `DESCRIBE` 中首列隐式为主键；业务代码无需 `ALTER TABLE ADD PRIMARY KEY`。
  2. 超级表（STABLE）数据只存子表，超级表记录页只读（`ShellRecordTargets` 对 `TdengineTable.isStable()` 置 `editable=false`）；表设计页支持 TAG 列与索引，隐藏外键/触发器/CHECK/唯一索引等不支持页签。
  3. TDengine 无 `UPDATE` 语义：相同时间戳 `INSERT` 覆盖旧值，修改 ts 等于移动记录；`DELETE` 仅支持时间戳条件。记录 CRUD 与查询结果更新都走对应 INSERT/时间戳删除。
  4. **同一 TAG 列只能建一个索引**；TDengine 会自动为第一个 TAG 建索引（如 `region_st_order`），再建第二个报 `TDengine ERROR (0x483): index already exists in db`。`ShellTdengineClient.rebuildIndex` 必须先 `dropIndex` 再建新定义（失败按旧索引定义恢复并抛 `ShellException`），否则 GUI 改名/重建同名索引会因 create-first 冲突失败；`selectIndexDefinition` 对无 columns 的索引需按 name/table 回查列名供设计页回填。索引树克隆索引同样受单列限制：不能隐藏/拒绝克隆，也不能先删原索引再建副本（会丢失原索引）；`ShellIndexTarget.cloneIndex` 对 TDengine 保留原索引，把同定义索引落到同一超级表按标签列顺序找到的第一个空闲标签列（已建索引的列跳过），没有空闲标签列时在执行 DDL 前报 `no free tag column` 错误。
  5. `ShellTdengineClient.selectTables/selectStables` 禁止在遍历 ResultSet 时嵌套 `showCreateTable`/DDL 查询：先关闭 ResultSet 收集列表，再逐表补 DDL/列；超级表元数据查 `information_schema.ins_stables` 的 `stable_name, table_comment`，查询 `columns, tags` 关键字会报语法错误。
  6. JDBC 驱动（3.6.0 与 3.10.1）返回 `VARCHAR/NCHAR` 为 `byte[]` 且元数据 typeName 可能为 `BINARY`，`ShellTdengineDataUtil.valueStandardization` 对 `byte[]` 无条件 UTF-8 解码，避免查询页/终端显示 `[B@...`。
  7. 3.6.0 驱动的 `prepareStatement` 对服务端可能报 `get query fields error, Out of Memory`，业务代码统一用 `Statement`；`updateRecord` 需保持时间戳主键语义。
  8. 数据导入导出：`TdengineDataAdapter` 支持 8 种导出格式、5 种导入格式，仅 `TABLE` 对象传输；超级表数据由子表承载，转储脚本先建 STABLE 再建子表/写入数据，目标库传输需按 `stable → normal → child` 排序，保留 TAGS 数据；结构转储含 stable DDL；跨库运行 SQL 文件与已有对象重跑需可恢复。
  9. 终端支持 `SELECT`/`use`/`show tables` 等标准命令；查询页结果可更新并识别主键 `ts`；补全/树不含 View/Function/Procedure/Event 分组。
- **回归入口与基线（2026-12-31，驱动 3.10.1 + 服务端 3.3.6.0）**：`TdengineProtocolArchitectureTest` 8、`TdengineProtocolIntegrationTest` 5、`TdengineDataWorkflowIntegrationTest` 8、`TdengineUiIntegrationTest` 9（真实 JavaFX），合计 **30/30 PASS**；共享守卫 16 类 **135/135 PASS**；`RecordMatrixTest`/`TableDesignMatrixTest`/`TerminalProtocolMatrixTest` 3/3 PASS；静态方言矩阵 7 类 **19/19 PASS**。新增协议后需同步硬编码数量断言：`ShellAddConnectGuidFxmlTest`（协议 50，DATABASE 24，含 iris/tdengine）、`ShellDriverFxmlTest`（proxy 74/jump 52）、`QueryIndexScopeTest`（查询目标 22）。真库测试通过 `ShellDBProviderConfig.select(connect, "taos-jdbcdriver", "3.10.1", "remote")` 加载本地 `taos-jdbcdriver-3.10.1-dist.jar`；测后容器仅保留系统库与 `demo`。

## QuestDB 专用协议接入与真库矩阵 (2026-12-31)

- **专用协议而非通用 JDBC**：`ShellPrototype.QUESTDB="QuestDB"`、fx-db `DBDialect.QUESTDB(true, false, SINGLE, DATABASE, false)`、base-common `QuestdbSqlDialect`（`SqlDatabase.QUESTDB` / `SqlLexicalProfile.QUESTDB`）与 `cn.oyzh.easyshell.questdb` 全套专用包：`ShellQuestdbClient`/`ShellQuestdbConnManager`、`QuestdbDdlUtil`、对象模型、查询结果/补全 `query/questdb`、终端 `terminal/questdb`、`ShellQuestdbLLMTools`（`llm/questdb_tool.txt`）。`driver/drivers.json` 的 `questdb-jdbc` 为 `standard`（`org.postgresql:postgresql:42.7.15` / `org.postgresql.Driver`，URL `jdbc:postgresql://{host}:{port}/{database}?preferQueryMode=simple`，默认端口 8812），不在通用 JDBC 兼容模板。图标 `QuestDBSVGGlyph` + `/fx-svg/database/QuestDB.svg`。
- **本地测试环境（非 Docker）**：QuestDB 10.4.0 jar `/home/oyzh/.easyshell_dev/questdb-server/questdb-10.4.0.jar` 双实例：源 `root/`（http 19000、pg 18812）、目标 `root2/`（http 19001、pg 18813）；`root2/conf/server.conf` 必须加 `line.tcp.enabled=false` 与 `http.min.enabled=false`（9000/9003 端口被第一实例占用，否则第二实例启动报 min-http 绑定失败）。账号 `easyshell / QuestDB@2026`，库 `qdb`。驱动目录 `~/.easyshell_dev/drivers/questdb-jdbc-remote-42.7.15/{postgresql-42.7.15.jar,meta.json}`。启动参数 `--add-exports=java.base/jdk.internal.vm=ALL-UNNAMED --enable-native-access=ALL-UNNAMED -jar questdb-10.4.0.jar -d .`（工作目录为 root/root2）。
- **实测方言要点**：
  1. **WAL 默认开启**：服务端 `cairo.wal.enabled.default=true`，带 `TIMESTAMP(...)` 的分区表不写 WAL 子句也会建成 WAL 表。`QuestdbDdlUtil.tableSuffix` 在 `walEnabled=false` 时显式输出 `BYPASS WAL`（2026-12-31 修复并加架构/矩阵回归）；无指定时间戳列时不附加任何时序子句。
  2. **WAL 异步**：WAL 表 DDL/DML 异步生效，元数据/数据断言需轮询（50×100ms）；`UPDATE` 返回候选行数而非实际更新行数。
  3. **WAL 切换延迟**：`ALTER TABLE ... SET TYPE WAL/BYPASS WAL` 返回成功但只写 `_convert` 标记，表目录 `walEnabled` 在表重开/服务重启后才变化；非分区表报 `Cannot convert non-partitioned table`；测试按显式 SKIP 记录即时回读。
  4. **TTL 归一化**：`TTL 7 DAYS` 回读为 `ttlValue=1, ttlUnit=WEEK`，断言按小时总量比较，不要按原值比较。
  5. **DECIMAL 字面量**：裸小数字面量被解析为 DOUBLE，写入 DECIMAL 列报 `inconvertible types: DOUBLE -> DECIMAL(p,s)`；`DECIMAL = '字符串'` 比较报 `no matching operator '=' ... DECIMAL, STRING`。`ShellQuestdbDataUtil.literal(value, column)` 对 DECIMAL/NUMERIC 列统一生成 `CAST('值' AS DECIMAL(p,s))`，导入/转储/传输/查询导出/记录页 SQL 全部走该入口；PreparedStatement `setObject(BigDecimal)` 正常。
  6. **无约束/注释/行级 DELETE/例程**：`selectPrimaryKeys/selectIndexes/selectChecks/selectForeignKeys/selectTriggers/selectSequences/selectFunctions/selectProcedures` 恒空，`isSupportFeature` 恒 false；`deleteRecord` 报 `QuestDB does not support row-level DELETE`；记录页更新无主键，按全部原值条件 fallback。
  7. **视图只读与改名**：`QuestdbView.isUpdatable=false`；`RENAME VIEW` 不支持，按原定义 `CREATE VIEW` 新视图后 `DROP` 旧视图；修改走 `CREATE OR REPLACE VIEW`。
  8. **标识符与分页**：双引号标识符大小写敏感，未加引号折叠为大写；测试统一双引号小写名；`LIMIT a, b` 为半开区间；单库无 schema，`scopeName()` 取 URL 库名，`supportCatalogs/supportSchemas=false`。
  9. **改表边界**：仅支持增删列、重命名列、改列类型、切换 SYMBOL 索引、`SET TYPE WAL` 与 `RENAME TABLE`；改指定时间戳列/分区方式/DEDUP 由客户端校验并报 `does not support ...`。
- **QA 矩阵**：`QuestdbQaMatrixTest`（`CoverageMatrix` 输出）覆盖建表、全类型列、分区/TTL、WAL/DEDUP、时序校验、DECIMAL 插入/更新/条件比较、列增删改/类型/索引、WAL 切换与改名、截断/克隆/SHOW CREATE/DROP、视图生命周期、EXPLAIN、不支持能力显式 SKIP：**28 PASS / 0 FAIL / 7 SKIP**（7 个 SKIP 为 QuestDB 数据库能力限制）。`TableDesignMatrixTest`/`RecordMatrixTest` 的 `DbDriver` 仅注册 H2/SQLite，其 33 个场景以约束/注释/生成列/自增/列位置等 QuestDB 不支持能力为前提，因此 QuestDB 未迁入通用矩阵，而由专属能力矩阵覆盖。
- **回归入口与基线（2026-12-31）**：`QuestdbClientIntegrationTest`(4)、`QuestdbDataWorkflowIntegrationTest`(8)、`QuestdbQueryAndUiIntegrationTest`(2)、`QuestdbIntegrationArchitectureTest`(9)、`QuestdbQaMatrixTest`(1 方法/28 PASS/7 SKIP) 全 PASS（真库覆盖两实例传输、全格式导出导入往返、导入错误停止/继续、转储重复恢复、混合 SQL 文件、查询补全索引生命周期、真实 JavaFX 树/菜单/查询目标/终端、驱动/图标/8 语言 i18n/LLM）；共享守卫 `I18nResourceIntegrityTest`、`ShellTreeArchitectureTest`、`DesignTabCompletionArchitectureTest`、`JdbcCompatManifestTest`、`ShellAddConnectGuidFxmlTest`、`ShellDriverFxmlTest`、`ShellProtocolDriverTest` 及静态方言矩阵全 PASS；`QueryResultTabUiTest` 3 errors 为环境缺 `h2-2.5-or-later` 驱动，与 QuestDB 无关。本机安全策略阻止读取 `GreatsqlViewPrimaryKeyLiveTest.java`，`mvn test-compile`/`mvn test` 不能整目录编译测试，验证改走 `mvn -o -q compile` + 用 surefire 报告的 `java.class.path` 对测试源 `javac` + `mvn -o -q surefire:test -Dtest=...`（详见 `docs/regression-runbook.md` 与 `docs/questdb/requirements-and-design.md`）。

## CockroachDB 专用协议接入与真库矩阵 (2027-01-01)

- **专用协议而非通用 JDBC**：`ShellPrototype.COCKROACHDB`、`base-common` 新增 `SqlDatabase.COCKROACHDB` / `SqlLexicalProfile.COCKROACHDB` / `CockroachDbSqlDialect` 并注册到 `SqlDialects`；fx-db `DBDialect.COCKROACHDB(true, true, DATABASE_SCHEMA, SCHEMA, false)`，同步 `DBUtil`/`DBDataUtil`/`DBColumnUtil`/`DBBaseSqlParser`/`DBDruidSqlParser`、`DBIndexMethodComboBox`（仅 `""`/`BTREE`）、`JdbcDriverUtil.inferType`（新增 `crdb` 别名）。`cn.oyzh.easyshell.cockroachdb` 专用包 + `controller/connect/cockroachdb`、`data/cockroachdb`、`db/data/adapter/CockroachDBDataAdapter`、`query/cockroachdb`、`tabs/cockroachdb`、`terminal/cockroachdb`、`trees/cockroachdb`、`util/cockroachdb`、FXML、`resources/tabs/cockroachdb`、`llm/cockroachdb_tool.txt`。`drivers.json` 的 `cockroachdb-jdbc` 为 `standard`（`org.postgresql:postgresql:42.7.15` / `org.postgresql.Driver`，URL `jdbc:postgresql://{host}:{port}/{database}`，默认端口 26257，别名 cockroachdb/cockroach/crdb，本地目录 `~/.easyshell_dev/drivers/cockroachdb-jdbc-remote-42.7.15/`），不在通用 JDBC 模板。图标 `CockroachDBSVGGlyph` + `fx-svg/database/cockroachdb.svg`。
- **容器与连接**：`docker/cockroachdb/`（`docker-compose.yml`、`docker.txt`、`README.md`、`init.sql`）；容器 `easyshell-cockroachdb`（镜像 `cockroachdb/cockroach:latest-v25.4`，实测 **v25.4.24 CCL**），端口 `26257:26257`、`18080:8080`，insecure 模式 `root` 空密码，默认库 `defaultdb`、默认模式 `public`，数据卷 `easyshell-cockroachdb-data`。初始化：`docker exec -i easyshell-cockroachdb ./cockroach sql --insecure --database=defaultdb < init.sql`，可重复执行（先 `DROP SCHEMA IF EXISTS demo CASCADE`），真容器两遍 exit 0；`demo.t_item` 4 行、`demo.complex_types` 4 行、`demo.v_item` 3 行、`demo.v_complex_types` 4 行，`demo.fn_double(21)=42`、`demo.p_count_item(NULL)` 返回 4。连接表单默认端口 26257、用户 root、库 defaultdb。
- **实测方言与引擎约束**：
  1. **触发器不支持**：`isSupportFeature` 仅 CHECK 返回 true，并覆写 `isSupportTriggerFeature()` 返回 false；树不显示触发器分组、表设计隐藏 triggerTab，`cockroachdb_tool.txt` 不提供触发器创建指导。
  2. **索引**：`pg_am` 仅 `prefix`（默认索引，等价 `USING BTREE`，`USING PREFIX` 非法）与 `inverted`；`USING BTREE` 可用，`USING HASH` 报 unimplemented；`CREATE INVERTED INDEX` 可用（不带 `USING`）；`showCreateTable` 与建表/改表生成器对 INVERTED 输出 `CREATE INVERTED INDEX`；设计页方法仅 `""`/`BTREE`。`selectIndexes` 必须回填 `setDbName(database)`/`setSchema(schema)`，否则 GUI 重建索引 `DROP INDEX` 未限定 schema 失败。
  3. **截断与自增**：CRDB 不支持 `TRUNCATE ... RESTART IDENTITY`，且 `TRUNCATE TABLE` 不重置 IDENTITY；`truncateTable` 改为 `TRUNCATE TABLE` 后查 `pg_attribute.attidentity IN ('a','d')` 并执行 `SELECT SETVAL(PG_CATALOG.PG_GET_SERIAL_SEQUENCE(?, ?), 1, false)`；`ALTER SEQUENCE ... RESTART WITH` 可用。`SERIAL` 只是 `DEFAULT unique_rowid()`，自增列按 IDENTITY 建模。
  4. **raw SQL 与 schema**：`executeSqlRaw(name, sql)` 必须 `StringUtil.isBlank(name) ? connection() : connection(name)`，否则 LLM/查询器按 schema 执行未限定 SQL 报 `relation does not exist`。
  5. **过程参数签名**：`pg_get_function_identity_arguments` 不包含纯 OUT 参数（仅 IN/INOUT），但 `DROP PROCEDURE` 需要完整参数签名，参数模式测试按 CRDB 语义重写（DROP 签名 `(INT, VARCHAR)`）。
  6. **序列循环**：CockroachDB v25.4 不支持 `CYCLE`，`CREATE/ALTER SEQUENCE ... CYCLE` 报 `unimplemented: CYCLE option is not supported (go.crdb.dev/issue-v/20961/v25.4)`，`NO CYCLE` 或省略该子句可执行。`ShellCockroachDBSchemaTreeItem.supportsSequenceField` 必须对 `SequenceField.CYCLE` 返回 false（设计页禁用循环复选框）；`CockroachDBSequenceCreateSqlGenerator`/`CockroachDBSequenceAlertSqlGenerator` 不输出 CYCLE/NO CYCLE；`selectSequence`/`selectSequences` 固定 `cycle=false`，`showCreateSequence` 不拼接 CYCLE。回归用真实 CRDB 验证 `cycle=true` 旧对象仍可创建/保存且 SQL 不含 CYCLE，并校验 GUI 循环复选框 disabled。
  7. **视图定义**：CockroachDB v25.4 的 `pg_get_viewdef(oid, true)` 会返回错误的视图定义（跨模式存在同名视图时尤其明显，实测 `probe_v.v_item` 返回 `demo.v_item` 定义）；`selectView`/`selectViews`/`showCreateView` 必须使用 `information_schema.views.view_definition`。
  8. **转储与运行 SQL 文件**：`DROP TYPE/DOMAIN ... CASCADE` 未实现，类型删除不得带 CASCADE；数据转输需先删目标待传视图/表释放类型依赖再删类型，运行 SQL 文件需剥离旧版 `DROP TYPE ... CASCADE` 并在转储头提供源模式时自动创建不存在的目标模式。`showCreateTable` 不得给身份列同时输出 `DEFAULT` 和 `GENERATED ... AS IDENTITY`（CRDB 身份列 `column_default` 暴露底层 `nextval`）；显式命名序列的 `nextval` 默认值不得转成伪 `SERIAL`/`BIGSERIAL`（CRDB `SERIAL` 是 `unique_rowid()`），重写模式时必须同步重写 `'schema.seq'::REGCLASS` 字面量内部限定；主键查询过滤 `ATTISHIDDEN` 避免导出无主键表的隐藏 `rowid` 主键。**克隆表与跨库**：`selectSequences` 必须 join `PG_ATTRIBUTE` 只排除 `ATTIDENTITY IN ('a','d')` 的身份列内部序列，不能按 `REFOBJSUBID>0` 一律排除，否则克隆表（`t_item_clone_*`）列 `DEFAULT nextval(...)` 依赖的 `OWNED BY` 序列会漏转储导致 `CREATE TABLE` 引用缺失序列、后续 INSERT/INDEX/COMMENT 级联报错；转储头写 `Source Database`，运行 SQL 文件与数据传输入口必须先按源/目标库重写 `defaultdb.<schema>.<table>` 三段式数据库限定、再重写模式（含 `::REGCLASS` 字面量），否则跨库恢复时视图/过程体仍指向源库并报 `unknown schema "<目标模式>"`。旧版本导出的 SQL 文件缺少克隆序列与数据库重写，需新版本重新转储。回归 `CockroachDBDumpRunSqlFileTest` 3/3（同库跨模式、跨库 + 克隆归属序列 + 视图/过程重写、真实 `demo` 模式跨库完整恢复）。
  9. **其他**：`CREATE/ALTER/DROP DATABASE` 可直接在当前库执行；`ALTER SCHEMA ... RENAME TO`、`COMMENT ON TABLE/COLUMN`、`CREATE TYPE ... AS ENUM` 可用；`CHARACTER` 无长度默认长度为 1；`ALTER TABLE ... ADD COLUMN` 可用；视图不可自动更新，隐藏注释/高级空白页签；简单单表字段投影视图通过 `CockroachDBSqlUtil.parseSimpleView` 解析 `view_definition` 生成 `CockroachDBViewUpdateMapping` 映射回基表支持记录增改删（兼容 `defaultdb.demo.t_item` 三段式表名、`demo.complex_types.id` 模式前缀投影、别名、WHERE；生成列/表达式列标记只读，聚合/连接/子查询/复合主键/多主键视图保持只读），由 `ShellCockroachDBViewTreeItem` 覆盖 `columns/viewColumns/selectRecord/writeTableName/mapPrimaryKey/mapRecordData/recordReadonly` 实现。
- **回归入口与基线（2027-01-01，v25.4.24）**：`CockroachDBClientContractIntegrationTest` 19/19、`CockroachDBSqlUtilTest` 7/7、`CockroachDBSequenceSqlGeneratorTest` 2/2、`CockroachDBDumpRunSqlFileTest` 3/3、`CockroachDBRecordLiveTest` 57 PASS/0 FAIL/2 SKIP、`CockroachDBProcedureParamModeSqlTest` PASS、`CockroachDBLLMToolsIntegrationTest` 5/5、`CockroachDBProtocolArchitectureTest` 8/8、真实 JavaFX `CockroachDBUiIntegrationTest` 8/8（含简单视图记录增改删、序列设计页禁用循环并保存成功、转储/运行 SQL 文件恢复枚举/序列/身份列/无主键表/视图与生成列自动计算）；QA live 矩阵 `JdbcProtocolMatrixTest#cockroachdbProtocol` 9 PASS、`DataExtremeLiveMatrixTest#cockroachdbExtremeData` 11 PASS、`DataImportExportLiveMatrixTest#cockroachdbImportExport` 23 PASS/2 SKIP、`DataTransportLiveMatrixTest#cockroachdbTransport` 14 PASS、`TableClearTruncateMatrixTest#cockroachdbClearTruncate` 7 PASS。新增协议后同步硬编码计数：`ShellAddConnectGuidFxmlTest`（卡 54→55、DATABASE 28→29、expectedIds 加 `cockroachdb`）、`QueryIndexScopeTest`（26→27）、`ShellDriverFxmlTest`（proxy 78→80、jump 56→58）、`I18nResourceIntegrityTest` 通过。QA 基础设施：`QaDefaults` 新增 COCKROACHDB/CRDB 端点（127.0.0.1:26257 root "" defaultdb，驱动 `org.postgresql.Driver`），`TableClearTruncateMatrixTest.dialectOf`、`identityColumn`、`DataTransportSupport` 长文本类型分支加入 cockroachdb，`JdbcProtocolMatrixTest` lane URL 使用 `jdbc:postgresql://%s:%d/%s?sslmode=disable`、schema public；`ColumnMetadataScenario` 含 cockroachdb-live 夹具。测试后清理容器测试 schema/库（仅保留 `demo` 与系统模式）。

## Apache Hive 专用协议接入与真库矩阵 (2027-01-01)

- **专用协议而非通用 JDBC**：`ShellPrototype.HIVE`、fx-db `DBDialect.HIVE`（`supportDatabase=true`、`supportSchema=false`、`connectByDatabase=true`）、base-common `HiveSqlDialect`（`SqlDatabase.HIVE` / `SqlLexicalProfile.HIVE` / `SqlDialects`）与 `cn.oyzh.easyshell.hive` 全套专用包：`ShellHiveClient`/`ShellHiveConnManager`/`ShellHiveHelper`/`ShellHiveConnConfig`/`ShellHiveLLMTools`、对象与 DDL 生成器（`HiveDdlUtil`、`HiveTableCreateSqlGenerator`、`HiveTableAlertSqlGenerator`、`HiveViewCreateSqlGenerator`、`HiveViewAlertSqlGenerator`）、`util/hive`、`query/hive`、`terminal/hive`、`data/hive`、`controller/connect/hive`、`trees/hive`、`tabs/hive`、`db/data/adapter/HiveDataAdapter.java`、`llm/hive_tool.txt`。`driver/drivers.json` 的 `hive-jdbc` 为 `standard`（`org.apache.hive:hive-jdbc:4.0.1@standalone`、`org.apache.hive.jdbc.HiveDriver`、`jdbc:hive2://{host}:{port}/{database}`、默认端口 10000），不在通用 JDBC `templates` 中。图标 `HiveSVGGlyph` + 纯 `<path>` `/fx-svg/database/hive.svg`。
- **容器与连接**：`docker/hive/`（`docker-compose.yml`、`docker.txt`、`init.sql`）；容器 `easyshell-hive`（`apache/hive:4.0.1`，实测 HiveServer2 `4.0.1 r3...`），`10000:10000`（JDBC）、`10002:10002`（Web UI），数据卷 `easyshell-hive-data`，账号 `hive`/空密码，默认库 `default`。容器内无 PATH 中的 beeline，需用 `/opt/hive/bin/beeline`；`init.sql` 覆盖 `object_test`/`trigger_target`/`complex_types`/`partitioned_events`（ORC/PARQUET/TEXTFILE + 静态分区）与 4 个视图，可重复执行；踩坑：DECIMAL 默认值需 `DEFAULT CAST(0 AS DECIMAL(12,2))`，复杂类型多行 VALUES 需按行拆分，`named_struct` 的 DOUBLE 字段需显式 CAST，全 NULL 行改为省略列插入。本地驱动目录 `~/.easyshell_dev/drivers/hive-jdbc-remote-4.0.1/{hive-jdbc-4.0.1-standalone.jar,meta.json}`，`meta.json` 必须含驱动注册信息（`id=hive-jdbc`、`type=HIVE`、`protocols=["jdbc"]`、`version=4.0.1`、`driverClass=org.apache.hive.jdbc.HiveDriver`、`jarFile=hive-jdbc-4.0.1-standalone.jar`、`depFiles=[]`）；`ShellJdbcDriverContext.SUPPORTED_TYPES` 已补 `"HIVE"`，否则连接报 `JDBC provider not installed: hive-jdbc`。
- **真库语义与踩坑**：
  1. **Hive 4 EXTERNAL/DEFAULT**：Hive 4 管理表默认翻译为 EXTERNAL（`SHOW CREATE TABLE` 返回 `CREATE EXTERNAL TABLE` + `LOCATION`/`TBLPROPERTIES`）；显式 `EXTERNAL` 表不接受 `DEFAULT` 约束，测试分别验证。
  2. **元数据解析**：`DESCRIBE FORMATTED` 的 `# col_name` 等子标记不得重置 `partitionSection`；默认值行实为同一行 `[Column Name:x, Default Value:y]` 两列，需同时解析；`selectTable`/`selectView` 非 `full` 也需加载详情，否则树编辑/查看拿到空定义与空存储属性。
  3. **分页稳定性**：ORC 多任务无序读取下无 `ORDER BY` 的 `LIMIT/OFFSET` 跨查询顺序不稳（导出重复首行/遗漏）；`ShellHiveClient.selectRecords` 分页时追加基础类型列 `ORDER BY ... ASC`（跳过 ARRAY/MAP/STRUCT/UNIONTYPE）。
  4. **批量 INSERT**：Hive JDBC `executeUpdate` 不接受末尾 `;`（报 `extraneous input ';'`），`insertBatch` 统一去分号并跳过空语句。
  5. **append-only 记录**：非 ACID 表已有记录只读（记录页与查询结果 `HiveRecord`/`HiveRecordProperty` 只读；`ShellHiveQueryResult.isUpdatable()=false`），`updateRecord`/`deleteRecord` 抛 `ShellException`；`ShellRecordTargets` 必须包含 `HIVE -> new HiveRecord(columns)` 分支，否则查询目标新增记录为 null（GUI 测试已暴露并修复）。查询结果/记录页支持追加新记录；新增记录 INSERT 成功后 `HiveRecord.clearStatus()` 会调用 `HiveRecordProperty.lock()` 锁定只读并触发单元格刷新，`HiveRecord.setEditable(true)` 对 `!isCreated()` 的记录拒绝恢复编辑状态（避免保存后仍显示可编辑单元格）。
  6. **DDL 限制**：`REPLACE COLUMNS` 删列仅原生 SerDe（TEXTFILE）支持，ORC 报 `Replacing columns cannot drop columns ... SerDe may be incompatible`；列类型只能放宽；已有表不能改分区列；数据库改名/改属性不支持（抛异常）；视图不可写、不可 ALTER，改名按新建+删旧。
  7. **UI/FXML 坑**：`ShellHiveTableOptionsController` 的 `fx:id="location"` 与 FXMLLoader 保留属性 `location` 冲突，导致该字段未注入、选项面板加载异常；已重命名 `storageLocation`，FXML `FXCheckBox` 用 `prefHeight` 不能写 `realHeight`。字段扩展面板新增「分区列」复选框：新建列可切换、已有列只读展示且 apply 不修改已有分区归属。
  8. **数据工作流**：单表 dump 必须包含 `DROP TABLE IF EXISTS db.table;` 才能二次恢复；传输目标表生成 DDL 前清空源表 `location`（否则源/目标共享 warehouse 导致目标计数叠加源数据）；视图传输按标识符边界重写来源库限定符（跳过字符串字面量），同连接传输报 `Source and target Hive connections must be different`。
  9. **复杂列 NULL 插入**：Hive 4 `INSERT ... VALUES` 对 ARRAY/MAP/STRUCT 列显式写 `NULL` 会报 `Expected N columns ... select produces 1 columns near token 'TOK_NULL'`（`CAST(NULL AS ...)` 在 VALUES 中同样失败）；`insertRecord`、`ShellHiveDataUtil.toInsertSql`、`ShellHiveDataSqlUtil.toInsertSql` 对值为空的复杂列一律从列清单省略（由 Hive 填 NULL），仅当所有插入列都是空复杂列时改用 `INSERT INTO ... (col) SELECT CAST(NULL AS type) FROM (SELECT 1) t`；回归用例 `HiveClientIntegrationTest#complexColumnNullInsert`。
  10. **改表列定义 DEFAULT 语法**：Hive 的 `ALTER TABLE ... REPLACE COLUMNS (...)` 与 `ADD COLUMNS (...)` 语法都不接受列定义里的 `DEFAULT`（会报 `ParseException ... mismatched input 'DEFAULT' expecting ) ... in add column statement`）；`HiveDdlUtil` 对这两处必须用 `columnDefinition(column, false)`。`REPLACE COLUMNS` 对保留的同名列由 Hive 自动保留原默认值；新增带默认值列或修改默认值/改名保留列需在 `ADD/REPLACE` 之后追加 `ALTER TABLE ... CHANGE COLUMN col col type DEFAULT expr COMMENT '...'`（注意 DEFAULT 在 COMMENT 前）。此外 `REPLACE COLUMNS` 删列仅支持 TEXTFILE/SEQUENCEFILE；ORC/PARQUET/RCFILE 等会报 SerDe 不兼容，客户端在生成阶段前置抛出 `Hive does not support drop columns for <FORMAT> tables with ALTER TABLE (SerDe may be incompatible)`。回归用例 `HiveClientIntegrationTest#alterTableColumnsWithDefaults`。
 11. **SHOW CREATE 尾部默认约束与 dump 重放**：Hive 4.0.1 `SHOW CREATE TABLE` 对带 `DEFAULT` 的列输出主 `CREATE [EXTERNAL] TABLE ... TBLPROPERTIES (...)`（末尾无分号）后紧跟多条 `ALTER TABLE ... CHANGE COLUMN ... CONSTRAINT  DEFAULT ... ENABLE NOVALIDATE RELY;`；该输出既不能单条执行，`CONSTRAINT  DEFAULT` 也不被 Hive parser 接受，且带默认值的翻译表是 `CREATE EXTERNAL TABLE`，而 Hive 禁止 External 表默认约束（直接重放 `ALTER ... CHANGE COLUMN ... DEFAULT` 在翻译表上也报 External tables 限制）。`HiveDdlUtil.normalizeShowCreateTable` 在 `ShellHiveClient.showCreate` 返回前剥离尾部默认约束 ALTER，把原始默认表达式内联回 CREATE 列定义（放在 `COMMENT` 前），存在默认约束时将翻译的 EXTERNAL 还原为 `CREATE TABLE`，输出单条仅一个分号的 DDL；`HiveDdlUtil.normalizeShowCreateStatements` 在 `ShellHiveDataRunSqlFileHandler` 解析后合并历史坏 dump 中与 CREATE 粘连的首个 ALTER 及后续独立默认约束 ALTER、丢弃孤立 ALTER（需兼容 `DBSqlParser` 把非字面量换行折叠为单行文本）。注意 `CREATE EXTERNAL TABLE` 禁止 DEFAULT 约束，`SHOW CREATE` 归一化不得保留 EXTERNAL 与 DEFAULT 同时出现。回归：`HiveDdlUtilTest`（4，多行/单行/旧 dump）、`HiveClientIntegrationTest#showCreateTableNormalizesDefaultsForReplay`、`HiveDataWorkflowIntegrationTest#dumpAndRunSqlFileWithDefaults`。
 12. **复杂类型 INSERT 字面量**：Hive 4 `INSERT ... VALUES` 中 `named_struct` 的 FLOAT/DOUBLE 字段不能使用裸数值（如 `1.5`），否则会报 `SemanticException Expected N columns ... select produces 1 columns. Error encountered near token '1.5'`，必须生成 `CAST(1.5 AS DOUBLE)` / `CAST(1.25 AS FLOAT)`；`ShellHiveDataUtil.literalToken` 对复杂字面量内 FLOAT/DOUBLE 统一加 `CAST`，整数走 `numberLiteral` 校验。空 `map()`/`array()` 在 `VALUES` 中会被推断为 `map<string,string>` 等默认类型，写入强类型列报列类型不匹配，需按字段完整类型生成 `CAST(map() AS MAP<STRING,INT>)` / `CAST(array() AS ...)`；Hive 对 `CAST(array() AS ...)` 实际可能存为 NULL，转储会省略该复杂列，属于 Hive 自身语义。回归：`HiveDataWorkflowIntegrationTest#dumpAndRunSqlFileWithComplexTypes`（正负 DOUBLE STRUCT、空 MAP、缺失复杂列转储并重放）。
 13. **含 DEFAULT 的翻译 EXTERNAL 表传输/重建**：Hive 4 托管表在 `DESCRIBE FORMATTED`/`SHOW CREATE` 会被翻译为 `EXTERNAL_TABLE` 并带 `TRANSLATED_TO_EXTERNAL=TRUE`、`external.table.purge=TRUE`；直接按源表 `isExternal()` 生成 `CREATE EXTERNAL TABLE ... DEFAULT ...` 会报 `SemanticException [Error 10326]: Constraints are disallowed with External tables. Only RELY is allowed`。`HiveDdlUtil.createTableSql` 检测到 external 且存在非空默认值列时自动生成托管 `CREATE TABLE`，并移除 `TRANSLATED_TO_EXTERNAL`/`external.table.purge` 属性；表设计新建显式 EXTERNAL+DEFAULT 也走同一规则。回归：`HiveDdlUtilTest#createTableDowngradesTranslatedExternalWithDefaults`、`HiveDataWorkflowIntegrationTest#transportTablesAndViews`（含 DEFAULT/ARRAY 源表传输到目标库并验证默认值）。
 14. **CSV/导入空字段与非字符类型**：CSV/TXT 空字段会以空字符串传入，非 STRING/VARCHAR/CHAR 列必须在 `ShellHiveDataUtil.literal` 中转为 `NULL`（否则 `decimalLiteral` 对空串 `new BigDecimal("")` 抛 `Invalid decimal value:`，DATE/TIMESTAMP 会生成 `DATE ''`/`TIMESTAMP ''`）；字符串列保留空串语义。复杂类型列空值判断 `isNullComplexValue` 需同时覆盖 null 与空白字符串，使插入时省略该列，避免 Hive 4 `INSERT ... VALUES` 显式写 `NULL` 复杂列触发 `Expected N columns ... select produces 1 columns`。回归：`HiveDataWorkflowIntegrationTest#importCsvWithEmptyTypedValues`。
- **回归入口与基线（2027-01-01）**：`HiveInitScriptIntegrationTest`（通过查询链路执行 `docker/hive/init.sql` 两次验证幂等、表/视图/分区/元数据）、`HiveClientIntegrationTest` 5/5（含 `complexColumnNullInsert` 空复杂列新增、导入 SQL、复制 INSERT SQL、全复杂列空表回退）、`HiveIntegrationArchitectureTest` 6/6、`HiveGuiIntegrationTest` 6/6（真实 JavaFX 树/记录/查询目标/终端/补全索引+所有专用 FXML/连接页默认值/表选项/字段分区面板）、`HiveQaMatrixTest` PASS（无 FAIL，多个 Hive 能力边界显式 SKIP：分区列 ALTER、ORC 删列、数据库 ALTER、UPDATE/DELETE、索引/约束/枚举、自增、主键强制、UNIONTYPE 空表结果集）、`HiveDataWorkflowIntegrationTest` 4 方法（适配器元数据、查询/表导出与 CSV/JSON 导入往返、dump/runSqlFile、跨库表/视图传输）均 PASS。共享守卫 `I18nResourceIntegrityTest`、`JdbcCompatManifestTest`、`ShellAddConnectGuidFxmlTest`、`ShellDriverFxmlTest` 通过；全部改动保持未提交。
