# Table Design Integration Matrix

Use this matrix whenever changing a table designer, table DDL generator, alter-table
order, catalog metadata, or table-object editors. The goal is to prove the complete
design lifecycle, not only that preview text is non-empty.

## 1. Test layers

Run all applicable layers in order:

1. **Model/status layer**: add, edit, rename, mark deleted, and mark created objects;
   verify dirty-state transitions and original values.
   Also verify the opposite direction: after loading an existing design, every tab
   (columns, indexes, foreign keys, triggers, checks) must open clean. A row that shows
   `*` immediately after load means a load-time writer — usually the owner context
   (`dbName` / `schema` / `tableName`) filled in by `initXxxTable` — was recorded as a
   user edit. Catalog readers that leave the owner empty and designers that fill it must
   both go through `putContextData`, and a regression test should copy a
   catalog-loaded object, apply the designer's owner assignment, and assert
   `!isChanged()`.
2. **Preview layer**: call the table create/alter generator directly and inspect
   statement content and order before executing anything.
3. **Live create/save layer**: execute through `createTable` or `alertTable` against a
   real database using the normal provider manager.
4. **Catalog read-back layer**: reload columns, primary keys, indexes, checks, foreign
   keys, triggers, table comments, and column comments through client APIs.
5. **Behavior layer**: insert/update/delete rows to prove checks, foreign keys,
   triggers, defaults, identity keys, unique indexes, and cascades really work.
6. **Recovery layer**: force a late DDL failure and prove the whole design save rolls
   back without partial columns, constraints, or comments.
7. **UI smoke layer**: repeat the main paths in the JavaFX table designer after the
   automated layers pass.

## 2. Fixture topology

Use one isolated schema and one fixture family per test. A complete family normally
contains:

- a parent table with an identity primary key;
- a child table with an identity primary key and foreign-key columns;
- a side/effect table used by triggers;
- a target table for cascade and constraint behavior;
- one table reserved for rollback injection.

Create fixtures through the client. Drop child/effect tables before parent tables and
drop the schema in `AfterClass`. Each individual test must clean up in `finally` so a
failure does not poison later tests.

## 3. Create-table matrix

Create a table containing, where supported:

- identity primary key;
- required, nullable, defaulted, and empty-string-capable columns;
- generated/virtual column;
- table comment and column comments;
- named primary key;
- normal and unique indexes;
- named check constraints;
- a foreign key to an existing parent;
- at least one row-level trigger.

Before execution, assert preview contains every component. After execution, reload
every component through the client and perform at least one data operation that proves
the trigger, check, and foreign key are active.

## 4. Column lifecycle

Test these as one coherent save after first inserting a row:

- add a nullable field;
- add a field with a default;
- rename a field;
- change type, length, precision, or scale;
- change an existing column into a string type and leave the length empty
  (`TEXT` → `VARCHAR`): the preview must show the recommended length
  (`VARCHAR(255)`), never a bare `VARCHAR` that the server rejects;
- change nullability;
- change a column comment;
- delete an unused field;
- rename a field and delete it **in the same save** (see below);
- preserve existing row data after rename/type changes.

Assert preview includes index drops and `REORG TABLE` when a structurally changed
column is indexed. After save, reload columns and exercise an insert using defaults.
Comments on created columns must be emitted even if the comment was set before the
column's created flag.

**Rename-then-delete in one save.** A deleted column is excluded from the rename loop
(`DBObjectList.isChanged` is false for deleted objects), so its `name` is still the
*unsaved* new value while the database holds `originalName`. Emitting
`DROP COLUMN <name>` then fails: Oracle reports `ORA-00904: "t1_id1": 标识符无效`
for `t1_id` → `t1_id1` → delete. Every in-place-drop generator must emit
`DROP COLUMN <originalName>` (falling back to `name` only when the snapshot is blank);
H2/SQLite rebuild generators already skip deleted columns entirely. Regression:
`TableAlterColumnClauseTest.renameThenDropColumnUsesOriginalName` asserts across all
nine dialects that the unsaved new name never appears in the generated DDL, and
`RenameThenDropColumnScenario` asserts real client save + catalog read-back + row
survival. Reverse-verified: the statement-level test fails on the old generator with
`ALTER TABLE "DEMO"."t1" DROP COLUMN "t1_id1";` and is green after the fix.

The same failure mode applies to indexes, triggers, checks and foreign keys; all four
are now covered by `TableAlterRenameDropMatrixTest` (nine dialects × five object kinds
plus created-then-deleted) and `RenameThenDropObjectsScenario` (real client save).
Those generators already used `originalName()`, so the matrix guards against regression.

**Opposite rule for rebuild-after-rename.** Dameng's generated-column rebuild emits
`RENAME COLUMN old→new` first, then `DROP COLUMN`. Here the rename already happened, so
the DROP must use `getName()` — using `originalName()` drops a name that no longer exists
(`[-2106] 无效列名`). Oracle's equivalent path was already correct. Regression:
`TableAlterColumnClauseTest.damengGeneratedRebuildWithRenameDropsNewName`; reverse-
verified by restoring the old `originalName()` DROP, which fails with
`ALTER TABLE "DEMO"."t1" DROP COLUMN "c1";`. General rule: the DROP name is decided by
whether a rename ran earlier in the same batch, not by the object's deleted flag alone.

Dameng-specific cross-family type change: with rows present, DM forbids a direct
`MODIFY` between a high-precision numeric type (`DECIMAL`/`NUMERIC`/`NUMBER`/
`FLOAT`/`DOUBLE`/`REAL`) and a temporal type (`DATE`/`TIMESTAMP`/`DATETIME`/`TIME`
with its TZ variants) — `[-6119] Invalid data type`, even when every value in the
target column is NULL; an empty table succeeds. `CAST(... AS DATE)` is also rejected
(`[-6120] Type cast is forbidden`). Integer types (`INT`/`BIGINT`/`SMALLINT`) DO
convert to/from temporal types directly, so the bridge must not be applied to them.
The product fix emits a two-step `MODIFY col VARCHAR(255)` then `MODIFY col <target>`
(char↔anything is allowed), gated by `DamengColumn.requiresTemporalTypeBridge()`.
Cover both directions (DECIMAL→DATE from the user log, DATE→DECIMAL), a sized
`DECIMAL(22,4)` type name, an integer→DATE no-bridge case, and a value-preserving
rows-after-alter check. Regression: `DamengTemporalTypeBridgeSqlTest` (preview,
8 cases) and `DamengTemporalTypeBridgeIntegrationTest` (live client `alertTable`,
3 cases). Reverse-verify by disabling the bridge: both directions must fail with
`无效的数据类型` while integer→DATE still passes.

Include generated-column transitions separately:

- normal to generated;
- generated to normal;
- generated-expression change;
- base-column change with a dependent generated column;
- index restoration after generated-column rebuild.

## 5. Primary-key lifecycle

Cover:

- create with identity primary key;
- switch primary key from identity column to a business column;
- change a multi-column primary key order;
- drop the primary key;
- add a primary key back;
- attempt duplicate keys after each change.

Remember that catalog APIs used to drop a constraint may return constraint names, not
column names. Verify current key columns through reloaded column metadata.

## 6. Index lifecycle

Cover:

- add normal index;
- change name, columns, order, uniqueness, and clustering method;
- delete index;
- modify an indexed column type/length;
- preserve unaffected indexes while changing a column;
- restore an unchanged index that had to be dropped for a column change;
- verify duplicate-key behavior for unique indexes.

For DB2, expected order is:

1. drop indexes referencing structurally changed columns;
2. alter columns;
3. run `REORG TABLE`;
4. recreate changed and unaffected indexes.

**Dameng CLUSTER index clone must prompt, never silently in-place replace** (regression:
cloning `CREATE OR REPLACE CLUSTER INDEX ...` parsed with the shared `CREATE_INDEX_PATTERN`
which listed `CLUSTERED` (SQLServer) but omitted `CLUSTER`. `renameDefinition` left the
original name untouched, so the executed DDL was `CREATE OR REPLACE CLUSTER INDEX <original>`:
it neither raised an error nor produced a new index. The tree clone looked like a no-op):

- `CREATE_INDEX_PATTERN` must include Dameng's `CLUSTER` keyword (distinct from SQLServer's
  `CLUSTERED`) so `parseIndexName`/`renameDefinition`/`isCreateIndexSql` recognise the DDL —
  a failed rename is a silent data-integrity bug, not a cosmetic parse gap;
- Dameng allows exactly one clustered index per ordinary table: creating a second one with
  different columns **replaces** the original cluster index, and one with the same columns is
  rejected. Both outcomes are destructive or failing, so `ShellIndexTarget.cloneIndex` and the
  index design tab's name-change save must check
  `ShellIndexHelper.damengClusterCloneMessage(definition, dialect)` **before** any DDL and
  surface a clear prompt; a brand-new cluster index (`newData`) is still allowed;
- regression mapping: `ShellIndexSharedTest.damengClusterIndexCloneRejectedWithMessage`
  (parse/rename/prompt), `IndexMethodDialectMatrixTest.clusterIndexCloneDefinitionMatrix`
  (9 dialects), and `DamengCloneIndexIntegrationTest.cloneClusterIndexReportsMessageWithoutTouchingSource`
  (live DB: prompt shown, source intact, no ghost index).

## 7. Check-constraint lifecycle

Cover:

- add one simple and one function-based check;
- add a check through the toolbar `+` and confirm the row already carries a generated name
  (`DBUtil.genCheckName()`); an empty name renders `ADD CONSTRAINT `` CHECK (…)` and fails;
- rename a check and replace its expression;
- delete a check;
- add a replacement check in the same save;
- insert one valid boundary row and failing rows below/above the boundary;
- include a NULL-value case when SQL check semantics matter.

Do not treat an invalid-data rejection as a UI failure. Assert the server rejected the
expected constraint and that aggregate query results expose the error.

## 8. Foreign-key lifecycle

Use separate parent tables so each change is unambiguous. Cover:

- add two foreign keys during table creation;
- add one through the toolbar `+` and confirm the row carries a generated name
  (`DBUtil.genForeignKeyName()`); an empty constraint symbol is invalid DDL;
- change delete policy;
- delete one foreign key;
- add a replacement foreign key;
- switch referenced table or columns;
- invalid child insert;
- `ON DELETE CASCADE`;
- `SET NULL`, `RESTRICT`, or `NO ACTION` where supported.

Always reload referenced schema/table, local columns, referenced columns, and policies.
Delete child rows before parent fixtures during cleanup.

Changing an existing foreign key keeps its name, so the dropdown policy change becomes a
drop-then-add of the same constraint. On MySQL/MariaDB this must be **two statements with
the drop first**:

```sql
ALTER TABLE `db`.`child` DROP FOREIGN KEY `fk_name`;
ALTER TABLE `db`.`child` ADD CONSTRAINT `fk_name` FOREIGN KEY (...) REFERENCES ...;
```

Do not merge them into one `ALTER TABLE ... DROP FOREIGN KEY x, ADD CONSTRAINT x ...`:
MySQL 8/9 and MariaDB validate the constraint name across the whole statement and still
report `Duplicate foreign key constraint name`. Also assert the generated statement list
order, not just the text, and assert that a delete-only change emits no empty
`ALTER TABLE ` that would fail with a syntax error.

### 8.1 SQL Server referenced-schema / referenced-table dropdown scope (2026-12-14)

**Symptom (live UI):** on a table in a non-default database (e.g.
`EASYSHELL_SQLSERVER.EASYSHELL_SRC.OBJECT_TEST`), a newly added foreign key shows a `db_*`
system role (`db_datareader`) in the *Referenced schema* column, and the *Referenced table*
dropdown is empty. Existing keys may load fine.

**Root cause — four separate gaps**, all rooted in `SQLSERVER` being `connectByDatabase()`
(connection scoped by database; schema is statement-level only):

| Gap | Code path | Effect |
| --- | --- | --- |
| New FK had no scope snapshot | `ShellDBTreeItem.initDesignForeignKey` (SQLSERVER branch) | `getReferencedDatabase()` → null → `selectFirstIfNull()` picks the first `SYS.SCHEMAS` entry |
| Schema dropdown queried the wrong DB | `DBSchemaComboBox.init(client)` → no-arg `selectSchemas()` → `connection(null,null)` | connection falls back to `master`; only 13 system schemas, none of the user schemas |
| Table dropdown forced a null database | `initReferencedTable` → `comboBox.init(null, scope, ...)` | even with the right schema, tables are looked up in `master` → empty |
| Loaded FK lost its database | `ShellSqlServerClient.selectForeignKeys` never called `setDbName` | existing keys had no database context either |
| Referenced-column dropdown forced a null database | `referencedColumnControl` (supportSchema branch) set `dbName = null` | `selectColumns` calls `connection(param.getDbName(), null)` → `master` → the referenced table's columns are not found, so the *Referenced column* dropdown stays empty even after a valid table is chosen |

Live probe (`14333/sa`, URL without `databaseName`) returned exactly 13 schemas — the same
`INFORMATION_SCHEMA` + `db_*` list as the user screenshot; adding
`databaseName=EASYSHELL_SQLSERVER` returned 17 including all four `EASYSHELL_*` schemas.

**Fix:**
- `SqlServerForeignKey.explicitReferencedSchema()` separates the explicit value from the
  fallback; `getReferencedDatabase()` falls back **explicit → schema only** — never to
  `dbName`, which is a database name and would poison the scope.
- `initDesignForeignKey` backfills dbName/schema/referencedDatabase only for newly added
  FKs (explicit value blank), leaving loaded FK snapshots untouched.
- `referencedDatabaseControl` calls `client.selectSchemas(dbName)` when `connectByDatabase()`,
  so the dropdown lists the current database's schemas.
- `initReferencedTable` passes the same `dbName` into the four-arg `DBTableComboBox.init`.
- `selectForeignKeys` records `setDbName(database)` on every loaded FK.
- `referencedColumnControl` passes `foreignKey.getDbName()` as the connection database when
  `connectByDatabase()` (schema still goes in `DBColumnSelectParam.schema`); non-connectByDatabase
  schema dialects (H2/Dameng/Oracle/DB2) keep `null` and use the connection's configured DB.
- H2 (`SINGLE`) and DB2 (`SCHEMA`) are unaffected; PostgreSQL (`DATABASE_SCHEMA`) needs the
  same database argument.

**Test:** `SqlServerForeignKeySchemaScopeTest` (9 cases, no live DB required) covers the
model fallback chain, designer backfill, schema-dropdown scope, table-dropdown scope,
referenced-column scope and non-overwrite of explicit values; `H2ForeignKeySchemaScopeTest`
(4) guards the symmetric H2 behaviour. Run with
`mvn -o -Dtest=SqlServerForeignKeySchemaScopeTest,H2ForeignKeySchemaScopeTest,ShellDBTableDesignUiTest test`.

**Reverse validation (mandatory):**
- disable the designer backfill → `expected:<EASYSHELL_SRC> but was:<null>`;
- add a `dbName` fallback to the getter →
  `expected:<EASYSHELL_S[RC]> but was:<EASYSHELL_S[QLSERVER]>`;
- restore the no-arg schema query → `模式下拉未按外键所属库查询 expected:<EASYSHELL_SQLSERVER> but was:<null>`;
- force the table query's database to `master` →
  `引用表下拉未传外键所属库 expected:<[EASYSHELL_SQLSERVER]> but was:<[master]>`;
- restore the referenced-column query's null database →
  `被引用字段查询未传外键所属库（会连到master） expected:<EASYSHELL_SQLSERVER> but was:<null>`.

A live probe confirms the last gap: `SYS.COLUMNS` for `EASYSHELL_SRC.t1` returned 0 columns
when connecting without `databaseName` (lands in `master`) and 2 columns (`id`, `age`) when
connecting to `EASYSHELL_SQLSERVER`.

All five fail precisely; restoring the code makes the 23 targeted tests pass.

## 9. Trigger lifecycle

At minimum generate and fire row-level triggers for all supported timing/event pairs:

| Timing | Event |
| --- | --- |
| BEFORE | INSERT |
| AFTER | INSERT |
| BEFORE | UPDATE |
| AFTER | UPDATE |
| BEFORE | DELETE |
| AFTER | DELETE |

For databases supporting other forms, add INSTEAD OF, statement-level, and transition
table cases separately.

Each trigger test must:

- create all trigger types;
- perform the triggering DML and verify effects;
- change one trigger definition;
- delete one trigger;
- add another trigger in the same save;
- fire insert, update, and delete again;
- verify trigger names, policy, and effects after reload.

Validate syntax-specific rules. For DB2:

- final internal statements need `;` before `END`;
- `BEFORE` cross-table DML uses compiled `BEGIN ... END`;
- `AFTER` uses `BEGIN ATOMIC ... END`;
- create-table paths must not emit a leading `DROP TRIGGER`;
- inserts with triggers must not use named generated-key columns when triggers write
  other identity tables.

For Dameng — **readback must strip a full DDL before it can be used as a body**
(regression: a cloned trigger leaked its full `CREATE OR REPLACE TRIGGER` into the
design page, and save produced a doubly-nested
`BEGIN CREATE OR REPLACE TRIGGER ... END` → `TRIGGER 附近语法出错`):

- `ALL_TRIGGERS.TRIGGER_BODY` and `DBMS_METADATA.GET_DDL` return the **complete**
  `CREATE OR REPLACE TRIGGER ...` statement, not a bare body;
- the terminator is unreliable — ordinary triggers end with `END;`, but triggers
  created by cloning end with bare `END` (no `;`). Never key the extraction off a
  literal `"END;"`; detect the `CREATE ... TRIGGER` header and take the statements
  between the first `BEGIN` and the final `END` (greedy to the outermost `END`, so
  nested `END IF` / `END CASE` survive), tolerating newlines, case, trailing `/`,
  and an optional trigger name after `END`;
- the Dameng body convention is a **bare statement list** (no outer `BEGIN/END`; the
  generator adds `FOR EACH ROW BEGIN ... END`). Both the readback helper and the
  create/alter generators must normalize through the same helper so a full DDL from
  any entry point (reload, clone, historical dirty data) is never double-wrapped;
- regression mapping: `DamengTriggerBodyNormalizeTest` (extraction + both generators
  emit exactly one `CREATE OR REPLACE TRIGGER`) and
  `TriggerDefinitionDialectMatrixTest` (full-DDL readback strip / DDL-shape / pure-body
  matrices). Other dialects' `ACTION_STATEMENT` is already a bare body and must be
  explicitly SKIPped in that matrix — only Dameng/Oracle GET_DDL returns full DDL.

## 10. Comments and nullability

Cover:

- table comment on create;
- table comment update;
- table comment clear using the product's supported representation;
- column comment on create;
- column comment update;
- column comment clear;
- empty string distinct from NULL;
- nullable/default changes preserving existing rows.

Reload comments from catalog metadata, not from the original in-memory model.

Also assert the statement shape for MySQL/MariaDB when the comment changes together with
other clauses: the table option must be comma separated from the preceding clause
(`... CHECK (age > 1),\n COMMENT = '111'`). A missing comma there is only reported at parse
time as `syntax error near 'COMMENT = ...'`.

For `AUTO_INCREMENT` changes, assert the value is read back from the server after the save.
MySQL 8 serves `information_schema.TABLES.AUTO_INCREMENT` from a statistics cache
(`information_schema_stats_expiry`, default one day), so a reload without
`SET SESSION information_schema_stats_expiry = 0` returns the pre-alter value and the design
page keeps showing the old number. `SHOW CREATE TABLE` is the ground truth in that check.

## 11. Failure injection and rollback

At least one alter-table test must combine:

- a table comment change;
- a new column;
- a change scheduled before the failure;
- a late invalid check or foreign key referencing a missing column/table.

Assert the save throws, then reload the table and prove the comment, columns, keys,
indexes, and constraints are unchanged. Do not accept partial DDL.

Add targeted failures for:

- duplicate primary/unique values;
- invalid check data;
- missing foreign-key parent;
- oversized fixed binary/text;
- invalid trigger body;
- index dependency during column alteration;
- reorg-pending state during index recreation.

Clone with records is a failure point of its own: clone a table that owns a virtual/STORED
generated column and prove the copy succeeds with the generated values recomputed, then clone
onto an existing name and prove the existing table survives (the cleanup path must only drop a
table this call created).

**DDL implicit-commit dialects (Dameng/Oracle) must compensate dropped objects on a failed
batch.** JDBC rollback cannot undo a `DROP INDEX`/`DROP CONSTRAINT` that the server already
committed implicitly. For such dialects, capture the old definitions of every index/FK that
the batch will drop **before** executing it, then rebuild them in the `catch` block when a
later statement fails (e.g. Dameng `ADD CONSTRAINT ... ON UPDATE SET DEFAULT` on a column with
no default → `对象[t1_id]缺省值不存在`); attach each restore failure as a suppressed exception
so the root cause is never swallowed. FKs cannot use the CHECK-style "create new → drop old"
order in Dameng (a second FK on the same column silently removes the first), so compensation
is mandatory. Restore the FK from its **original field snapshot** (`ShellDdlHelper.captureDroppedForeignKeys`
/ `foreignKeyAddSql(fk, dialect, true)`), never from the current values, otherwise the
recovered definition would be the very SET DEFAULT that failed. Index compensation lives in
`captureDroppedIndexDefinitions`/`restoreIndexes`; FK compensation in `captureDroppedForeignKeys`
/ `restoreForeignKeys`, both wired into `ShellDamengClient.alertTable()`.

**The compensation ADD must qualify the child table with the table-level schema, not the FK
object's own `getSchema()/getTableName()`.** In the real load path these FK fields are often
blank; rebuilding with them yields `ALTER TABLE "object_test" ADD CONSTRAINT ...` with no schema,
which fails as `无效的表或视图名[object_test]` and leaves the FK lost even though compensation
ran. Always pass `param.getDbName()/getSchema()/tableName()` into
`captureDroppedForeignKeys(fks, dialect, dbName, schema, tableName)` (the overload that
`ShellDamengClient.alertTable()` uses); `foreignKeyAddSql(schema, tableName, fk, dialect, true)`
then builds the same `"DEMO"."object_test"` name the generator's `foreignKeyHandle` uses. The
snapshot's `[dbName, schema]` must likewise be the table-level values so `restoreForeignKeys`
connects to the right scope. Guard this with `capturedSqlUsesTableLevelSchemaWhenFkSchemaMissing`
and the 9-dialect `captureOriginalPolicyMatrix` assertion on the qualified table name.

## 12. UI smoke checklist

After automated tests pass, run the JavaFX designer for each tab:

1. Open a new table design.
2. Add/edit/delete a column and change its comment.
3. Select/deselect primary keys and auto-increment.
4. Add/modify/delete indexes.
5. Add/modify/delete checks.
6. Add/modify/delete foreign keys.
7. Add every trigger timing/event type, edit one, delete one.
8. Change table comment.
9. Open Preview; verify non-empty SQL and statement order.
10. Save; verify no exception and dirty indicator clears.
11. Refresh and reopen the design; verify all objects and comments persist.
12. Perform one data action proving each constraint and trigger.
13. Force a validation error; verify a useful message and no stale “saved” state.
14. In the table data page, edit one cell of an existing row: the row must show `*`, the save
    button must become clickable immediately, and Ctrl/Cmd+S must apply the change.
15. Open the same table's design page and its data page together, edit a cell, and verify the
    data page still saves (both pages register the same status listener key).

### Automated designer smoke (`H2TableDesignUiSmokeTest`)

The manual checklist above is complemented by an automated end-to-end smoke that drives the
real JavaFX designer with a real H2 scope:

- loads the unified design FXML on the FX thread and injects a real
  `ShellH2SchemaTreeItem` bound to a temporary file DB;
- runs the private `doInit()` off-thread (it uses `FXUtil.runWait`, which deadlocks on the FX
  thread) to load an existing table into the `columnTable` status view;
- edits a column in the UI table, then reflects `alertParam()` / `initPreview()` to assert the
  UI state flows into the save parameter and into the preview editor text;
- persists through the same `client.alertTable(param)` entry the design page's save uses,
  then reopens a fresh design page and reads the altered length back from the UI table, with
  a data row left byte-for-byte unchanged.

The dialog-driven `save()` (table-name prompt + `StageManager.showMask`) is intentionally not
driven headless; the smoke covers everything after parameter construction. JavaFX toolkit is
started once via `JavaFxToolkitSupport.ensureStarted()` and shared across test classes.
Run with `mvn -o -Dtest=H2TableDesignUiSmokeTest test`.

## 13. Completion evidence

Report:

- test class and executed test count;
- database/product and driver version;
- objects covered in create/update/delete;
- data behaviors exercised;
- preview-order assertions;
- rollback assertion;
- known server limitations with SQLCODE/SQLSTATE;
- whether the UI smoke checklist was completed.

## 14. Reference implementation

For DB2, the maintained live matrix is
`Db2TableDesignClientIntegrationTest`:

| Method | Coverage |
| --- | --- |
| `createsCompleteTableDesignThroughClientEntry` | columns, comments, PK, index, check, FK, trigger, preview, data behavior |
| `updatesColumnsDefaultsAndCommentsThroughClientEntry` | add/rename/drop/type/default, comments, REORG, existing-row preservation |
| `changesPrimaryKeyThroughClientEntry` | identity PK to business PK and duplicate-key behavior |
| `managesIndexesThroughClientEntry` | index add/modify/delete, uniqueness, duplicate-key behavior |
| `managesChecksThroughClientEntry` | check add/modify/delete, boundary and invalid data |
| `managesForeignKeysThroughClientEntry` | FK add/modify/delete, invalid child, cascade |
| `managesTriggerTypesThroughClientEntry` | six timing/event pairs, modify/delete/add, fire all events |
| `rollsBackFailedTableDesignChange` | late failure and full save rollback |

For Dameng temporal/numeric type changes, the maintained regressions are
`DamengTemporalTypeBridgeSqlTest` (generator preview) and
`DamengTemporalTypeBridgeIntegrationTest` (live `alertTable`):

| Method | Coverage |
| --- | --- |
| `decimalToDateUsesVarcharBridge` / `numberToTimestampUsesVarcharBridge` | numeric→temporal emits VARCHAR bridge then target, in order |
| `dateToDecimalUsesVarcharBridge` / `sizedDecimalTypeStillBridges` | reverse direction and sized `DECIMAL(22,4)` |
| `integerToDateDoesNotBridge` / `numericToNumericDoesNotBridge` / `varcharToDateDoesNotBridge` | no false-positive bridge for natively supported changes |

For the Dameng CLUSTER index clone silent-failure defect, the maintained regressions are
`ShellIndexSharedTest`, `IndexMethodDialectMatrixTest` and `DamengCloneIndexIntegrationTest`:

| Method | Coverage |
| --- | --- |
| `parseIndexNameAcrossDialects` / `detectIndexStatements` | `CREATE OR REPLACE CLUSTER INDEX` parses and is recognised as a create statement (was null/false) |
| `damengClusterIndexCloneRejectedWithMessage` | CLUSTER definition renamed correctly; Dameng emits a prompt, ordinary/other-dialect indexes unaffected |
| `clusterIndexCloneDefinitionMatrix` | 9-dialect matrix: CLUSTER parse+rename everywhere, prompt only for Dameng (18 PASS / 0 FAIL) |
| `cloneClusterIndexReportsMessageWithoutTouchingSource` | live Dameng: clone prompts, source cluster index intact, no ghost index created |
| `decimalToDateWithRowsSucceeds` / `dateToDecimalWithRowsSucceeds` | live save with rows present, type read back, row count preserved |
| `integerToDateStillSucceeds` | live no-bridge case stays green |

For the implicit-commit FK/index loss defect, the maintained regressions are
`DamengForeignKeyRestoreTest` (generator + compensation unit) and
`ForeignKeyFailureDialectMatrixTest` (cross-dialect matrix):

| Method | Coverage |
| --- | --- |
| `captureOnlyDroppedForeignKeysByOriginalName` | only deleted/changed FKs captured, keyed by original name |
| `capturedSqlUsesOriginalPolicyNotFailedNewValue` | recovery SQL keeps CASCADE, never the failing SET DEFAULT |
| `capturedSqlUsesTableLevelSchemaWhenFkSchemaMissing` / `tableLevelSchemaOverridesFkSchema` | compensation ADD qualifies the child table with table-level schema even when the FK object's schema/tableName are blank or wrong; snapshot carries table-level dbName/schema |
| `captureFallsBackToCurrentFieldsWhenOriginalMissing` | rebuild still works when the field snapshot is incomplete |
| `restoreRebuildsForeignKeyFromSnapshot` / `restoreFailureIsSuppressedAndRestContinues` | restore re-adds FKs; one failure is suppressed without swallowing the root cause |
| `generatorDropsBeforeAdd` | proves DROP-before-ADD ordering that makes compensation necessary |
| `reconstructionMatchesGeneratorSql` | rebuild uses the same ADD format as the dialect generator |
| `foreignKeyAddSqlDialectMatrix` / `captureOriginalPolicyMatrix` | 9-dialect ADD SQL generation + original-policy capture |
| `damengFailureRestoreMatrix` | Dameng-only failure restore wiring (other dialects SKIP) |

For the Dameng full-DDL trigger readback / double-wrap defect, the maintained
regressions are `DamengTriggerBodyNormalizeTest` (extraction + generators) and
`TriggerDefinitionDialectMatrixTest` (cross-dialect matrix):

| Method | Coverage |
| --- | --- |
| `normalDdlWithTerminator` / `cloneDdlWithoutTerminator` | bare body extracted from full DDL, with and without trailing `;` on `END` (clone case) |
| `multilineAndCaseInsensitive` / `terminatorSlashAndNamedEnd` | newline/case/trailing `/`/named `END` tolerated |
| `nestedEndIfPreserved` / `pureBodyKeptAsIs` / `blankKeptAsIs` | greedy outermost `END`, bare bodies untouched, blanks safe |
| `alterGeneratorNoDoubleWrap` / `createGeneratorNoDoubleWrap` | both generators emit exactly one `CREATE OR REPLACE TRIGGER` from a full-DDL definition |
| `pureBodyStillGeneratesSingleLayer` | normal hand-entered body stays a single valid layer (no regression) |
| `fullDdlReadbackStripsWrapper` / `noDoubleWrapAcrossDdlShapes` / `pureBodyDialectsKeepBody` | 9-dialect contract: only Dameng/Oracle GET_DDL strips; other dialects SKIP |

For the Dameng function advanced-characteristic save failure, the maintained
regressions are `DamengFunctionCharacteristicTest` (generator order) and
`DamengFunctionCharacteristicIntegrationTest` (live create + alert). Live DM8
probing established that `PARALLEL_ENABLE`/`DETERMINISTIC`/`AUTHID`/`RESULT_CACHE`
and `PIPELINED` are all supported, but `PIPELINED` must be the last characteristic
(adjacent to `AS`), while `AGGREGATE` is not valid for an ordinary scalar function.

| Method | Coverage |
| --- | --- |
| `alertGeneratorOrdersPipelinedLastAndDropsAggregate` / `createGeneratorOrdersPipelinedLastAndDropsAggregate` | both generators emit `PARALLEL_ENABLE > DETERMINISTIC > AUTHID > RESULT_CACHE > PIPELINED` and never emit `AGGREGATE` |
| `characteristicFromPanelIsNormalized` | panel-produced characteristic order (no AGGREGATE) is normalised correctly |
| `pipelinedAlonePrecedesAs` | single PIPELINED still sits immediately before `AS` |
| `createAndAlertWithAllSupportedCharacteristics` | live Dameng: all four supported characteristics + `AUTHID` survive both CREATE and CREATE OR REPLACE, definition read back |

The Dameng function advanced panel (`shellDamengFunctionAdvanced.fxml`) therefore
offers only the four supported checkboxes; `AGGREGATE` was removed from the UI.

For the Oracle function advanced-characteristic save failure, the maintained regressions
are `OracleFunctionCharacteristicTest` (generator) and
`OracleFunctionCharacteristicIntegrationTest` (live create + alert on Oracle 11g). Live
11g probing established that `PIPELINED` requires a collection return type (PLS-00630),
`RESULT_CACHE` is disallowed on pipelined functions and on subprograms with `OUT`/`IN OUT`
parameters (PLS-00999), while scalar `PARALLEL_ENABLE`/`DETERMINISTIC`/`RESULT_CACHE` is valid.

| Method | Coverage |
| --- | --- |
| `scalarReturnDropsPipelinedButKeepsResultCache` | scalar return must never emit `PIPELINED`; `RESULT_CACHE` stays legal |
| `outParamDropsResultCache` | `OUT`/`IN OUT` parameters must not emit `RESULT_CACHE` |
| `collectionReturnKeepsPipelinedDropsResultCache` | collection return keeps `PIPELINED`, drops `RESULT_CACHE` |
| `aggregateIsNeverEmitted` / `unknownReturnTypeKeepsPipelinedForOfflinePreview` | inert `AGGREGATE` removed; unknown type left to live metadata |
| `scalarReturnWithAllCharacteristicsSurvivesCreateAndAlert` | live: all five checked → valid CREATE + CREATE OR REPLACE round trip |
| `outParamDropsResultCache` / `pipelinedCollectionDropsResultCache` | live: OUT parameter and collection-return edge cases stay VALID |

The Oracle function advanced panel (`shellOracleFunctionAdvanced.fxml`) therefore disables
the inert `AGGREGATE` checkbox; save normalization lives in `OracleFunctionCharacteristicHelper`.

For the Dameng **procedure** `PARALLEL_ENABLE` defect, the maintained regressions are
`DamengProcedureCharacteristicTest` (generator) and
`DamengProcedureCharacteristicIntegrationTest` (live create + alert). Live DM8 probing
showed `CREATE PROCEDURE` rejects `PARALLEL_ENABLE` in every form (any parameter modes,
with or without `AUTHID`, any order), unlike functions which accept it. Note this
corrects an earlier assumption that procedures were unaffected because their only
checkbox was `PARALLEL_ENABLE` — function probing had not covered the procedure case.

| Method | Coverage |
| --- | --- |
| `createGeneratorOmitsParallelEnableEvenIfCharacteristicRetained` / `alertGeneratorOmitsParallelEnableEvenIfCharacteristicRetained` | both procedure generators omit `PARALLEL_ENABLE` even when stale characteristic retains it; `AUTHID` still emitted |
| `nullCharacteristicStillEmitsAuthId` | no characteristic still yields valid `AUTHID` + body |
| `createAndAlertProcedureWithAuthId` | live Dameng: procedure with `AUTHID DEFINER` survives CREATE and CREATE OR REPLACE with stale `PARALLEL_ENABLE` in characteristic |

The Dameng procedure advanced panel (`shellDamengProcedureAdvanced.fxml`) therefore
disables the `PARALLEL_ENABLE` checkbox (stale code retained as XML comment); the
security `AUTHID` dropdown stays because live DM8 accepts it.

Keep this mapping current when adding tests. A matrix item without an automated test
must be explicitly marked as UI-only or unsupported.

## 15. Cross-dialect QA harness (`cn.oyzh.easyshell.qa`)

To avoid one copy-pasted test class per database, use the data-driven harness under
`src/test/java/cn/oyzh/easyshell/qa/`. It turns the matrices in this skill into
executable scenarios and prints a scenario × dialect coverage matrix.

- `driver/DbDriver` abstracts the per-dialect boilerplate that used to be repeated in
  every live test class: client construction, scope (`dbName`/`schema`), object
  factories (columns, indexes, triggers, checks, foreign keys), full create/alter
  param building (including primary-key injection and the four constraint families),
  SQL preview generators, catalog read-back for all object kinds, SQL execution
  (including `executeResult` for rejection assertions), quoting, and capability flags.
  `saveCreate`/`saveAlter` are the real-library save entry points, matching the
  `client.createTable`/`alertTable` call the unified designer finally makes.
- `driver/H2Driver`, `driver/SqliteDriver` are the first adapters (file databases, no
  Docker). `SqliteDriver` imports the classpath `sqlite-jdbc` into an isolated
  `JdbcDriverManager` and swaps the global provider, restoring it on `close()`.
  It also reproduces the designer's `buildSqliteConstraints` logic so checks/foreign
  keys are written as the table-level `constraints` string SQLite expects.
- `scenario/Scenario` is a dialect-neutral scenario. Registered scenarios now cover:
  - `ColumnLifecycleScenario`: create → add columns/default → insert → change type/size
    → change comment → drop column → read-back + data preservation.
  - `ColumnTypeScenario`: 9 safe types (INTEGER/BIGINT/VARCHAR/CHAR/DECIMAL/DOUBLE/
    BOOLEAN/DATE/TIMESTAMP) create → read-back → data round-trip → drop. CHAR uses
    `TRIM`, DECIMAL uses an integer value, to avoid dialect formatting differences.
  - `ColumnAlterScenario`: change default / size / type / nullability / comment /
    rename, each as an independent table.
  - `RenameThenDropColumnScenario`: rename a column and mark it deleted in the same
    save; preview must not leak the unsaved new name, the save must succeed, and
    catalog read-back plus the surviving row prove the original column is gone.
  - `RenameThenDropObjectsScenario`: the same rename+delete sequence for indexes,
    checks, triggers and foreign keys (each on an isolated table), asserting preview,
    real save and catalog read-back.
  - `IndexScenario`: normal + unique index create, unique-constraint data behavior,
    rename/change-columns (drop+create), type change (H2 NORMAL→HASH, SQLite SKIP),
    index-comment explicit SKIP (H2/SQLite don't support it).
  - `TriggerScenario`: AFTER INSERT create + fire, change policy (→BEFORE INSERT),
    change definition, drop; uses a log table and dialect-specific trigger bodies
    via `DbDriver.triggerBody`.
  - `ForeignKeyScenario`: FK create, reference rejection, delete-policy change
    (NO ACTION→CASCADE with cascade-delete proof), drop.
  - `CheckScenario`: check create, constraint behavior, definition change (tighten
    bound; stale rows are cleaned first), drop.
  - `TableCommentScenario`: table comment on create → read-back → alter → read-back;
    dialects without comment catalog still execute the DDL and explicitly SKIP the
    read-back steps.
  - `GeneratedColumnScenario`: generated/virtual column on create, generated value
    verification, expression change and generated→normal conversion. H2 skips alter
    steps (its generator does not rebuild generated columns); SQLite exercises them
    through full-table rebuild.
  - `ColumnConstraintScenario`: column-level UNIQUE + CHECK create and runtime
    rejection, plus CHECK tightening (old rows are deleted first).
  - `CompositeAlterScenario`: one alter combining column rename + delete + add,
    table-comment change, and a new unique index, with data-retention checks.
  - `DefaultValueExpressionScenario`: `CURRENT_TIMESTAMP` expression and literal
    defaults on create, then default-value change on alter.
- `CoverageMatrix` records every assertion as PASS/FAIL/SKIP and renders the matrix.
  Capability gaps are explicit SKIP, never a silent `Assume` that reports green.
  A scenario cell aggregates to FAIL if any step fails, else PASS if any step passes,
  so a trailing capability SKIP does not mask the scenario body.
- `TableDesignMatrixTest` is the runner: it cross-products registered drivers ×
  scenarios and asserts no FAIL cell. One failing scenario does not skip the rest,
  so a single run collects every problem.

Extend it without writing new test classes:

1. New dialect: implement `DbDriver`, register it in `TableDesignMatrixTest.drivers()`.
   Use capability flags (`supportsColumnComment`, `supportsColumnSizeReadback`,
   `supportsTableComment`, `supportsGeneratedColumn`, `supportsGeneratedAlter`,
   `supportsGeneratedReadback`, `supportsColumnUnique`, `supportsColumnCheck`,
   `supportsIndexType`, `supportsTriggerPolicy`, ...) for genuine server limitations
   instead of weakening an assertion for everyone. Object factories must return the
   dialect-specific index/trigger/check/FK objects; put dialect SQL-syntax differences
   (like trigger bodies, generated expressions, or SQLite constraints) in the adapter,
   not in scenarios.
2. New table-edit area: implement `Scenario`, register it in `scenarios()`. Each
   assertion goes through `ScenarioAssert.check` so the matrix reflects it. Prefer
   semantic data assertions (`assertAccepted`/`assertRejected`) over exact DDL text
   so the scenario stays dialect-neutral.

Run:
```bash
mvn -o -Dtest=TableDesignMatrixTest test
```
A FAIL cell is a real defect (as when the harness found that SQLite's rebuild kept a
dropped column in the new `CREATE TABLE` definition); fix the lowest shared generator,
add a statement-level regression, then rerun the matrix. Current baseline: H2+SQLite,
31 scenarios, 482 PASS / 0 FAIL / 19 SKIP (SKIPs are genuine capability gaps).

Scenarios added for the full table-design page:

- `ColumnAttributeScenario`: auto-increment, DECIMAL digits, column comment, COLLATE,
  column CHECK, NOT NULL, plus multi-property ALTER.
- `ColumnOrderScenario`: UI move-up/move-down column order at CREATE time.
- `TableOptionsScenario`: H2/SQLite table-level constraint textarea, WITHOUT ROWID,
  STRICT, and constraint-definition changes on ALTER.
- `CompositeUiScenario`: one save combining drop column + length change + add FK +
  change CHECK + unique index + trigger + table comment; a second save removing
  indexes/FKs/checks/triggers while adding generated and default-valued columns.
- `InvalidDesignItemScenario`: the UI `isInvalid()` flags and `items()` filtering for
  bad columns/indexes/FKs/triggers/checks, including newly added then deleted columns.
- `DeepColumnScenario`: one table with auto-increment, DECIMAL(30,10), CHAR, BLOB,
  DATE/TIMESTAMP, BOOLEAN, column comment, COLLATE and generated column; special-character
  data, multi-property ALTER and invalid empty name/type rows.
- `CompositeKeyScenario`: composite primary key expressed as a table-level constraint,
  PK behavior, ALTER that keeps the PK, and adding a composite PK to an existing table.
- `DeepConstraintScenario`: composite FK + multiple CHECKs + unique index + trigger in
  one save, replacing all four object kinds together and asserting real constraint behavior.
- `InitFixtureScenario`: executes `docker/<dialect>/init-table-design-deep.sql` (H2/SQLite)
  with a runtime table-name prefix, then alters the initialized parent table through the UI
  save path and verifies data/constraints survive. `SqlScriptSupport.statements()` splits
  init SQL while respecting comments, quotes and `$$` bodies.
- `RoundTripAlterScenario`: forward alter → verify → inverse alter → verify → re-apply,
  borrowed from Liquibase `updateTestingRollback` and migration rollback gates. Uses
  `SchemaSnapshot` (normalized catalog diff) and `DataFingerprint` (ordered row values) so
  an incidental schema drift or silent data rewrite fails the cell.
- `SqlRiskScenario`: separates "the save works" from "the save is safe". `SqlRiskScanner`
  lints the generated preview SQL with rule codes (DS103 destructive drop, BC101 rename,
  MF103 NOT NULL without default, TX101 mixed DDL/DML, PG101 non-concurrent index) and
  asserts the expected flags. PG101 is verified with synthetic SQL so H2/SQLite are not
  falsely judged against a PostgreSQL-only rule.
- `FailedAlterAtomicityScenario`: the recovery layer from §11. Tightens NOT NULL while a
  historical NULL row exists, asserts the save is rejected, then proves the schema and
  data fingerprints are unchanged (no half-applied DDL, no silent rewrite).
- `SchemaDiffExactScenario`: `SchemaDiff.between()` turns two `SchemaSnapshot`s into
  added / removed / changed sets. The scenario asserts the exact expected object sets,
  so a save cannot quietly add an extra column or drop an index while doing its job.
- `ShadowReplayScenario`: two identical tables take a one-save path and a split-save path;
  normalized snapshots and data fingerprints must converge, and a subsequent no-change
  save must not drift either. This is a same-database stand-in for shadow DB identity
  checks; a real shadow DB lane still needs the target engine.
- `LargeDataRebuildScenario`: 60 rows containing NULLs, Chinese and emoji go through a
  rebuild-style ALTER; row count, ordered data fingerprint and special-character values
  must survive, which targets silent truncation/encoding loss in SQLite-style rebuilds.
- `SchemaChangeParityScenario`: the "old shape in, new shape out" pattern from Alembic /
  django-test-migrations plus the SQLite batch rebuild CHECK warning. Seeds awkward rows
  (NULL, single-word name, boundary value, near-limit string) under the old schema, alters
  the table and asserts every original value row by row; then asserts that named *and*
  anonymous CHECKs survive a rebuild by both constraint inventory and rejection behavior,
  that a dependent view stays queryable after the base table changes, and that a repeated
  `CREATE UNIQUE INDEX` is explicitly rejected without breaking the existing constraint.
  Table-design ALTER must use the full load→save semantics: pass back read CHECKs/FKs, or
  SQLite rebuild silently drops them. A dependent view must be dropped and recreated around
  a SQLite rebuild; otherwise the RENAME stage fails with `no such table`.

For real databases, `PostgresqlInitScriptDeepLiveTest` and `MysqlInitScriptDeepLiveTest`
execute the project's full `docker/postgresql/init.sql` / `docker/mysql/init.sql` into an
isolated schema/database, then run one table-design save and assert data, trigger,
default-value and CHECK behavior. Composite primary keys must be expressed as table-level
constraints (`PRIMARY KEY (...)` in the table options), not by flagging multiple columns
with column-level PRIMARY KEY; newly added columns must be marked `created` exactly as the
UI does.

Defects found and fixed by these scenarios: H2 table-level constraints from the
options panel were ignored on ALTER (client now carries the original snapshot and the
generator emits DROP/ADD CONSTRAINT); H2/SQLite CREATE TABLE included columns marked
deleted by the UI deleteItems path.

### Real-library runs from the connection export

For live coverage, read `EasyShell-连接-2026-12-05.json`, keep only JDBC connections
whose host is `127.0.0.1` / `localhost` / a Docker-published port, and pass the fields
as environment variables to the existing targeted integration tests. Do not include
remote/company hosts. Typical mapping:

| Connection | Environment variables | Tests |
| --- | --- | --- |
| `docker-mysql` | `MYSQL_HOST/PORT/USER/PASSWORD` | `MysqlGeneratedColumnIntegrationTest`, `MysqlTableCommentAlterLiveTest`, `MysqlClientContractIntegrationTest`, `MysqlColumnAlterLiveTest`, `MysqlInitScriptDeepLiveTest`, ... |
| `docker-mariadb` | `MARIADB_HOST/PORT/USER/PASSWORD` | `MariadbClientContractIntegrationTest` |
| `docker-达梦` | `DAMENG_HOST/PORT/USER/PASSWORD` | `DamengGeneratedColumnIntegrationTest`, `DamengClientContractIntegrationTest` |
| `postgresql-docker` | `PG_HOST/PORT/USER/PASSWORD/DATABASE` | `PostgresqlGeneratedColumnIntegrationTest`, `PostgresqlClientContractIntegrationTest`, `PostgresqlUiCombinationLiveTest`, `PostgresqlInitScriptDeepLiveTest`, `PostgresqlSqlRiskLintLiveTest` |
| `sqlserver-docker` | `SQLSERVER_HOST/PORT/USER/PASSWORD` | `SqlServerClientContractIntegrationTest` |
| `oracle-11g-docker` / `oracle-23c-docker` | hardcoded test endpoints | `OracleClientContractIntegrationTest` |
| `db2-docker` | `DB2_HOST/PORT/USER/PASSWORD/DATABASE` | `Db2TableDesignClientIntegrationTest` |

Run only the selected classes, e.g.
`mvn -o -Dtest=MysqlGeneratedColumnIntegrationTest,PostgresqlGeneratedColumnIntegrationTest,Db2TableDesignClientIntegrationTest test`.
`PostgresqlSqlRiskLintLiveTest` is the real-engine lint lane: it creates an isolated
schema, verifies that plain `CREATE INDEX` hits PG101 while `CONCURRENTLY` does not,
checks that the table designer's generated preview is linted and executable, and proves
that a failed concurrent unique index can be detected (`pg_index.indisvalid = false`)
and cleaned with `DROP INDEX CONCURRENTLY`. Run it with the same PG environment variables
as the other live tests; it skips cleanly when the endpoint is unreachable.

Live clients need the JavaFX toolkit: independent test classes call
`cn.oyzh.easyshell.qa.JavaFxToolkitSupport.ensureStarted()` in `@BeforeClass`.

Client entry points resolve JDBC providers by seed id (`db2-jcc`, `mariadb-latest`,
`oracle-23`, `sqlserver-13`, `dm-8-jre11`, ...). If a provider reports "not installed",
install its jar under `~/.easyshell_dev/drivers/<id>-remote-<version>/` with a
`meta.json` declaring `id`, `type`, `version`, `coordinate`, `driverClass`, `jarFile`,
`source` and `depFiles` (see the existing `db2-jcc-remote-*` directory). Do not use
an isolated `JdbcDriverManager` for these live client tests: `DB2Client` and peers
look up the provider id from the application context.

## 16. Reference designs from open-source tools

The harness deliberately borrows validation patterns from mature schema tools rather
than inventing a bespoke checklist:

| Source | Pattern | How it maps here |
| --- | --- | --- |
| Supabase Studio `e2e/studio/features/table-editor.spec.ts` | UI save → verify table definition SQL, copy-schema output, column headers, data grid, rename, cascade cleanup | Preview SQL assertions + catalog read-back; `H2TableDesignUiSmokeTest` now drives the real designer FXML (UI table → param → preview text → save → reopen read-back) |
| Liquibase `updateTestingRollback` | apply → rollback → re-apply in a disposable DB | `RoundTripAlterScenario` (forward → inverse → re-apply with schema/data fingerprints) |
| Prisma shadow database | replay migration history in a dedicated clean DB, detect drift, evaluate data loss | Every scenario owns uniquely prefixed tables; keep expanding toward a reusable clean-schema pool, and never reuse the target DB as the diff oracle |
| Atlas `--dev-url` / `migrate lint` | temporary compute DB; rule-coded lint with severity and docs anchor | `SqlRiskScanner` rule codes (DS103/BC101/MF103/TX101/PG101); `PostgresqlSqlRiskLintLiveTest` is the real-PG CONCURRENTLY lane |
| Bytebase SQL Review | AST-based rules, in-memory catalog simulation, ERROR/WARNING/INFO gating | Split correctness from safety in the matrix; make destructive changes explicit FAIL/WARN instead of relying on successful execution |
| Flyway `validate` / Testcontainers layers | fresh install / upgrade / rollback / snapshot replay | `InitFixtureScenario` and live init-script tests cover fresh install + upgrade; add snapshot-based heavy runs when real prod-like fixtures exist |
| Alembic / django-test-migrations data-migration tests | insert awkward rows in the old schema, upgrade, assert transformed rows one by one | `SchemaChangeParityScenario` (NULL / single-word / boundary / near-limit rows) and its PostgreSQL live lane `SchemaChangeParityLiveTest` |
| pgTAP / utPLSQL / tSQLt object-level assertions | assert constraint inventory and observable behavior, not just object existence | CHECK inventory + rejection assertions in `SchemaChangeParityScenario`; index rejection and dependent-view behavior in the live lane |

Not yet borrowed: human-readable diff artifacts for CI review, true shadow-DB identity
checks (Prisma P3025 class of bug), lock/table-size thresholds, and online-DDL routing
for large tables. `SchemaDiff` covers exact in-memory diff assertions, not a persisted
review artifact. The PG lint lane verifies rule fidelity and invalid-index cleanup, but
does not yet measure lock duration or automatically route designer saves to `CONCURRENTLY`.
The automated designer smoke covers the H2 create/alter/reopen UI path; it intentionally
skips the dialog-driven `save()` shell and does not exercise every tab's add/edit/delete
controls — those remain in the manual §12 checklist. These require real target engines or
human interaction and should be added as separate live lanes, not simulated in H2/SQLite. Note that Atlas lint/drift features and
Flyway undo/dry-run have moved between community and paid tiers in recent versions;
re-check the exact version before treating a capability as available.
