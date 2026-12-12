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
  (e.g. primary-key indexes, routines absent).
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
   combinations before DDL, and keep capability gaps as explicit SKIPs.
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
