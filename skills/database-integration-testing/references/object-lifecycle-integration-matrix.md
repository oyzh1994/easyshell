# Object Lifecycle Integration Matrix

Use this matrix for schema objects that users can create, edit, rename, clone, or
drop. Exercise operations through the concrete client and the same target interface
used by the UI. Reload every result from database catalog views before asserting it.

## 1. Lifecycle table

| Object | Create/read | Modify | Rename | Clone | Delete |
| --- | --- | --- | --- | --- | --- |
| Table | columns, PK, identity, virtual columns, comments, checks, FKs, indexes, triggers | structure and metadata through the table-design path | preserve data and all dependencies | structure-only and structure-plus-data | verify catalog absence and dependency behavior |
| View | query body and comment | replace query and comment | create-new then drop-old when the server has no `ALTER VIEW RENAME` | reconstruct from the query body, not by replacing catalog metadata DDL | query fails and catalog entry disappears |
| Sequence | start, increment, cache, cycle, order | alter supported attributes | preserve definition and properties | create an independent sequence | next-value fails after drop |
| Function | params, return type, body, invocation | replace body and behavior | clone under new name then drop old | callable clone with same behavior | invocation fails after drop |
| Procedure | params, body, side effects | replace body and behavior | clone under new name then drop old | callable clone with same behavior | invocation fails after drop |
| Distinct type | source type and dependencies | server-specific drop/recreate if no general alter exists | recreate with new name | recreate from catalog definition | catalog entry disappears |
| Index | uniqueness, columns, order, clustering attributes | drop/recreate changed definition | preserve definition and verify behavior | server-specific; exact duplicate definitions may be rejected | duplicate/query behavior confirms removal |
| Trigger | timing/event, referenced table, body | drop/recreate and fire the event | preserve behavior and subject table | clone definition and fire the event | DML no longer produces trigger effect |

For every row, test both catalog existence and observable behavior. A catalog name
alone does not prove that a view is queryable, routine callable, index enforcing, or
trigger firing.

## 2. Table clone

### Structure-only clone

Assert:

- column order, types, sizes, precision/scale, nullability, defaults, identity, and
  generated/virtual-column expressions;
- primary key, checks, outbound foreign keys, indexes, and triggers;
- table and column comments;
- zero source rows;
- cloned index and trigger names are valid, unique, and reference the target table;
- dependent views are not copied unless the product explicitly promises that.

DB2 rejects any check constraint that references a generated column with
`SQLCODE=-548` / `SQLSTATE=42621`, even when the source catalog contains such a
historical constraint. During table clone, filter out only those checks and log the
skipped constraint names; do not fail or retry the whole clone. Cover a complex
source table with a generated column and a historical generated-column check in a
live regression.

### Data clone

Run the structure-only checks and also assert:

- row count and representative values;
- identity/default behavior;
- LOB, XML, binary, empty string, NULL, decimal precision, and generated columns;
- copied data does not fire source business triggers during the copy phase;
- constraints and triggers are installed after the copy and work on the target.

### Failure cleanup

Force a late clone failure and assert the partially created table and its indexes
and triggers are removed. Validate cleanup DDL against the real dialect:

- DB2 rejects Oracle's `DROP TABLE ... CASCADE CONSTRAINTS PURGE`; use a plain
  `DROP TABLE`.
- Commit cleanup when the connection is not in auto-commit mode.

## 3. Table clear and truncate

Test `clearTable` and `truncateTable` separately because they mean different things.

For clear:

- assert all rows are deleted;
- verify transaction behavior and trigger behavior promised by the product;
- verify identity/sequence state according to the documented product policy.

For truncate:

- assert all rows are removed and the table remains usable;
- verify identity/sequence restart behavior;
- verify constraints/indexes/triggers still exist;
- use dialect-complete syntax. DB2 requires `TRUNCATE TABLE ... IMMEDIATE`.

## 4. Table rename with dependencies

DB2 `RENAME TABLE old TO new` works directly only for a table that is not the
subject/reference of a trigger and is not part of a referential constraint. `ALTER
TABLE ... RENAME TO ...` is not valid DB2 LUW syntax.

Use a fallback that:

1. discovers dependent triggers, views, inbound and outbound foreign keys, and check
   constraints;
2. drops dependent triggers before dependent views;
3. drops views in reverse dependency order;
4. drops inbound and outbound foreign keys and checks;
5. renames the table;
6. recreates checks and both foreign-key directions with the new referenced table;
7. recreates views in dependency order with the new qualified table reference;
8. recreates triggers last with the new subject/reference.

The test fixture must include:

- a table comment and column comment;
- an identity key and existing data;
- an outbound FK and an inbound FK;
- a check constraint;
- an index and a firing trigger;
- a dependent view and a view that depends on that view.

After rename, assert:

- old table absent, new table present, row count unchanged;
- table/column comments preserved;
- checks and both FK directions still enforce;
- trigger fires on DML against the renamed table;
- both direct and transitive views remain queryable;
- rollback leaves the old name and dependencies intact if restoration fails.

## 5. Index lifecycle

Cover normal and unique indexes, column order, ascending/descending attributes,
clustering attributes, modify, rename, delete, and duplicate-key enforcement.

DB2 specifics:

- The schema-level index query must include user unique indexes
  (`SYSCAT.INDEXES.UNIQUERULE='U'`). Excluding both `P` and `U` hides valid unique
  indexes and blocks rename/delete.
- Exclude system-required primary-key indexes instead, normally with
  `SYSCAT.INDEXES.SYSTEM_REQUIRED=0`.
- DB2 rejects a second index with a matching definition using
  `SQL0605W` / `SQLSTATE 01550`. The object is not created. Surface the warning as a
  user-visible exception; do not report clone success.
- Execute index/trigger/type DDL through a commit path that is proven against JCC.
  In the maintained DB2 adapter, this shared path uses `Statement.execute`, an
  explicit auto-commit boundary, and restores the caller's auto-commit mode.
- Check `SQLWarning` after DDL. JCC may return a success count even when a DB2
  warning states that no object was created.

## 6. Trigger lifecycle

Create, fire, modify, clone, rename, and drop each supported trigger category.
At minimum cover the six row-level timing/event pairs in the table-design matrix.

For clone/rename:

- read the full catalog definition;
- replace only the trigger name when cloning;
- preserve policy, subject table, transition aliases, `WHEN`, and body;
- drop the old trigger only after the replacement succeeds when the product can
  validate it;
- fire the event and assert the effect, not just catalog existence.

Keep the DB2 compound-body rules from `table-design-integration-matrix.md`.

### 6.1 SQL Server trigger clone/rename scope: `Trigger definition not found` (2026-12-14)

**Symptom (live UI):** on a trigger in a non-default database (e.g.
`EASYSHELL_SQLSERVER.EASYSHELL_SRC.TRG_OBJECT_TEST_UPDATE`), both rename and clone
fail with `ShellException: Trigger definition not found: <name>`.

**Root cause:** `SQLSERVER` is `connectByDatabase()` — `showCreateTrigger`, `dropTrigger`
and `rebuildTrigger` all build the connection from `trigger.getDbName()`. But
`ShellSqlServerClient.selectTriggers` set only `schema` on the loaded trigger and never
backfilled `dbName`; reading the definition then connects with `connection(null, null)`,
lands in `master`, finds no such schema/trigger, and returns an empty definition — the
exact condition that throws in `renameTrigger`/`cloneTrigger`. PostgreSQL already
backfilled `dbName` in its `selectTriggers`, which is why only SQL Server was affected.

**Fix:**
- `selectTriggers` backfills `trigger.setDbName(param.getDbName())`.
- `ShellDBSchemaTreeItem.triggerDefinition` additionally fills an empty dbName/schema
  from the owning node scope before reading the definition (defensive, covers any
  trigger object path that bypasses `selectTriggers`).

**Test:** `SqlServerTriggerScopeIntegrationTest` (2 cases, live DB when reachable) uses a
connection with **no** default database to reproduce the user scenario. It asserts that
`selectTriggers` returns a trigger carrying `dbName=EASYSHELL_SQLSERVER` and that
`showCreateTrigger` reads a non-empty definition — the first step of both rename and clone.
Run with `mvn -o -Dtest=SqlServerTriggerScopeIntegrationTest test`.

**Reverse validation (mandatory):** removing `trigger.setDbName(triggerDatabase)` fails both
cases precisely with `回读触发器缺失库名（会连到 master） expected:<EASYSHELL_SQLSERVER> but was:<null>`.

## 7. Sequence, routine, and type lifecycle

Sequence:

- create outside the expected start range and assert first/next values;
- alter increment, restart/current value, cache, cycle, and order where supported;
- clone and rename, then assert the cloned properties using next-value behavior;
- drop and assert the catalog entry disappears.

Function/procedure:

- invoke before modify and assert the original behavior;
- modify and assert changed behavior;
- clone and invoke the clone;
- rename and invoke the new name;
- drop and assert catalog absence.

Use DB2 parameter order `IN name type` / `OUT name type`, not Oracle's
`name IN type`.

Distinct type:

- create and assert source type;
- recreate with a changed source type when no general alter exists;
- clone and rename through catalog definition recreation;
- drop without Oracle-only options. DB2 `DROP TYPE` does not accept `FORCE`.

## 8. View lifecycle

- Create a view, query it, modify it, and assert the changed value.
- Preserve/update comments through catalog reload.
- For a view backed by exactly one table, derive generated-column and primary-key
  metadata from same-named base-table columns. Reload the view metadata and assert
  that generated columns are non-writable and that the base primary key is exposed
  on the view.
- Also inherit identity, column defaults, and current-timestamp defaults from the
  base table. A UI-style insert through the view must omit defaulted timestamp
  columns and let the database generate them; explicitly binding NULL to a NOT NULL
  default column causes DB2 `SQLCODE=-407`.
- Do not infer those properties for joins or ambiguous column mappings.
- Clone by taking `SYSCAT.VIEWS.TEXT` or the normalized query body and calling the
  normal view-create path.
- Handle catalogs that store either only the query body or a complete
  `CREATE [OR REPLACE] VIEW ... AS ...` statement.
- DB2 LUW does not support `WITH READ ONLY` or `BEQUEATH` in view DDL; both return
  `SQLCODE=0104N` / `SQLSTATE=42601`. Read-only status comes from
  `SYSCAT.VIEWS.READONLY` and is derived from whether the query can identify rows
  unambiguously. For consistency with other adapters the design UI may expose the
  read-only and security options, but their selections have no DB2 persistence
  effect and must never be emitted as unsupported DDL.
- Cover both an updatable simple projection (`READONLY=N`) and a non-updatable
  aggregate or distinct projection (`READONLY=Y`), then reload each view and assert
  the derived status. When the UI keeps the cross-database options, saving a view and
  reopening the designer is expected to show the catalog-derived value rather than
  the last checkbox or security selection.
- Rename by creating the new view and dropping the old one when direct rename is
  unavailable.
- Drop and assert both catalog absence and query failure.

DB2 stores only object-level dependencies in `SYSCAT.VIEWDEP`; it does not copy
base-table generated or primary-key flags into view columns. For `SELECT *` and
simple same-name projections, resolve the single `BTYPE='T'` dependency and map the
base column metadata by name. Initialize the resulting column status after mapping
so record editing starts from a clean metadata state.

`SYSCAT.COLUMNS.LENGTH` for DECFLOAT is a storage byte length, not declared
precision: `DECFLOAT(16)` reports 8 and `DECFLOAT(34)` reports 16. Normalize those
values back to 16/34 and leave scale/digits null so the record editor does not treat
DECFLOAT as an integer or fixed-scale decimal.

## 9. Comments and metadata

Cover table comments, column comments, and applicable view/routine comments:

- set on create;
- modify;
- clear;
- clone;
- rename.

Generate `COMMENT ON COLUMN` from the current table context, never from optional
per-column schema/table fields. A missing context can produce executable-looking
`COMMENT ON COLUMN null.null."column"` DDL.

## 10. Rollback and diagnostics

Failure tests must assert:

- the exception is surfaced through the client;
- no partial object, comment, index, trigger, or constraint remains;
- warning-only server responses are not reported as success;
- fixture schemas are dropped and no rows remain after a passing run.

Before dropping the fixture schema, end any pending manual transaction in
`@AfterClass` by restoring auto-commit or issuing `COMMIT`. Otherwise a successful
drop can be rolled back when the test connection closes, leaving orphan triggers or
schemas behind. Use the same connection as the schema DDL; a manager may keep
separate schema-scoped and root connections. For DB2/JCC, an explicit
`setAutoCommit(false) -> DROP SCHEMA -> commit() -> setAutoCommit(true)` boundary
is reliable. Closing a connection with an active unit of work can fail with
`SQLCODE=-4471`; if that exception is swallowed by the connection manager, the
physical application remains alive and blocks the next test class's schema DDL.
Practical rule: make the client's `createSchema`/`dropSchema` own this transaction
boundary so callers and tests do not have to reconstruct them. The test fixture
must also finish transactions on every cached manager connection before dropping
the schema; schema-scoped connections may hold uncommitted table, index, and trigger
DDL even when the root connection is clean. As a final DB2 safeguard, enumerate and
drop all remaining triggers in the fixture schema before `DROP SCHEMA`; uncommitted
trigger definitions can survive after their test tables are no longer visible.
Treat a passing test with catalog leftovers as a failed cleanup.

Record database restrictions with SQLCODE/SQLSTATE and test the actual diagnostic
the user will receive.

## 10.1 Whole-schema dump coverage

A dump that matches the tree but misses an object family is a silent data-loss defect: the
restored database looks complete until something references the missing object.

- Derive the dump's object families from the same capability list the UI uses
  (`ShellDataCapabilities.transportObjects()` / the tree's object nodes), not from what the
  handler happens to loop over. H2's dump used to write schema, tables, indexes, views and
  triggers only, while the tree and transport page both expose sequences and alias
  functions; restoring lost every sequence.
- Order the output by dependency: sequences and functions before tables (defaults and
  generated columns reference them), tables before indexes, views after tables, triggers
  last.
- Assert restoration by behaviour, not by name alone: call the restored function, take a
  value from the restored sequence, query the restored view.
- A single-table dump is not a schema dump: it carries no `CREATE SCHEMA`. State that in the
  test (create the schema in the target first) instead of silently relying on it.
- Restore into a *different* scope when the dialect supports schema rewriting (PostgreSQL and
  SQL Server do via the dump header's `Source Schema`; DB2 and Oracle strip the qualifier
  entirely and rely on the running connection's scope). It proves three things at once: the
  rewrite works for quoted `"sch".` prefixes and for dialect-specific literals
  (`pg_get_serial_sequence('"sch"."tbl"', ...)`, `OBJECT_ID(N'[sch].[tbl]')`,
  `DBCC CHECKIDENT('\[sch\]\.')`), the trigger body follows the table, and the source scope
  stays untouched.
- A `CHECK` constraint is part of "coverage": assert that a restored constraint still rejects
  an illegal value, not that its name appears in the file. Some dialects cannot recreate
  specific constraints at all (DB2 refuses any `CHECK` that references a generated column),
  so the *behaviour* assertion is what tells you whether the family really survived.

## 11. DB2 reference implementation
The maintained live matrix is `Db2ObjectLifecycleClientIntegrationTest`:

| Method | Coverage |
| --- | --- |
| `tableLifecycleCoversCloneClearTruncateRenameDrop` | structure/data clone, comments, check/index/trigger clone, clear, truncate, rename, drop |
| `complexTableRenamePreservesDependentsAndBehavior` | table/column comments, checks, inbound/outbound FKs, trigger, two-level views, data and behavior after rename |
| `viewLifecycleCoversCreateAlertCloneRenameDrop` | create/query/alter/comment/clone/rename/drop; updatable and read-only catalog status |
| `recognizesDemoViewPrimaryKeyAndGeneratedColumn` | updatable view, base-table primary key, generated column and expression |
| `sequenceLifecycleCoversCreateAlertCloneRenameDrop` | values, alter, clone, rename, drop |
| `functionLifecycleCoversCreateAlertCloneRenameDrop` | invocation before/after change, clone, rename, drop |
| `procedureLifecycleCoversCreateAlertCloneRenameDrop` | side effects, alter, clone, rename, drop |
| `typeLifecycleCoversCreateAlertCloneRenameDrop` | source type, alter, clone, rename, drop |
| `indexLifecycleCoversCreateModifyCloneRenameDrop` | normal/unique index, matching-definition warning, modify, rename, drop |
| `triggerLifecycleCoversCreateModifyCloneRenameDrop` | fire, modify, clone, rename, drop |
| `cloneCleanupDropsDb2TableWithoutOracleOnlyClauses` | DB2-valid cleanup DDL |

Keep this mapping current whenever lifecycle coverage changes.

## 12. Commands and completion evidence

Run the focused class first:

```bash
mvn -Dtest=Db2ObjectLifecycleClientIntegrationTest test
```

Then run the database-specific regression:

```bash
mvn -Dtest='Db2*Test' test
```

Report the test class, executed count, live database/container and driver version,
objects and lifecycle transitions covered, observable behavior checks, server
limitations with SQLCODE/SQLSTATE, and whether cleanup/rollback assertions passed.

## 13. UI-first component lifecycle sweep (2026-12-12)

The current sweep is under `src/test/java/cn/oyzh/easyshell/qa/component/`. It starts
from real JavaFX tree items, design tabs, and query main tabs; popup shells are not
driven headlessly, but the same business methods used by `save()` are invoked.

| Matrix | Lane / baseline |
| --- | --- |
| `TableLifecycleMatrixTest` | H2 + SQLite; 18 PASS / 0 FAIL / 3 SKIP. Covers UI menu wiring, structure clone, clone with data, complex clone, rename, drop, create/alter from designer, clone after alter. Table-comment assertions are explicit SKIP where dialects do not reload comments. |
| `TableCloneLiveMatrixTest` | PostgreSQL, SQL Server, DB2, Oracle, Dameng, MySQL, and MariaDB live lanes, each 7 PASS / 0 FAIL / 0 SKIP. Covers fixture query, tree menu, structure-only clone with zero rows, clone with data and value fidelity, PK enforcement on the clone, rename, and drop. |
| `ViewLifecycleMatrixTest` | H2 + SQLite; 12 PASS / 0 FAIL / 0 SKIP. Covers designer create, tree menu, clone, definition edit, rename, drop; verifies changed query results, not only catalog text. |
| `ViewLiveMatrixTest` | PostgreSQL, SQL Server, DB2, Oracle, Dameng, MySQL, and MariaDB live lanes, each 6 PASS / 0 FAIL / 0 SKIP. Creates a base table, then verifies view create/query, tree menu, clone, definition change, rename, and drop through real queries. |
| `IndexLifecycleMatrixTest` | H2 + SQLite; 12 PASS / 0 FAIL / 0 SKIP. Covers designer definition persistence, tree menu, real index-column change via `rebuildIndex`, clone, rename, drop. |
| `IndexLiveMatrixTest` | PostgreSQL, SQL Server, MySQL, MariaDB live lanes: 6 PASS / 0 FAIL / 0 SKIP each; DB2, Oracle, and Dameng: 5 PASS / 0 FAIL / 1 SKIP each. Starts from the real scope tree item and index tree item. Unique-index constraint behavior proves that create/alter/clone/rename/drop really change enforcement. Clone is an explicit SKIP on DB2/Oracle/Dameng because those engines reject a duplicate index on the same column list (SQL0605W/01550, ORA-01408, 此列列表已索引). |
| `TriggerLifecycleMatrixTest` | H2 + SQLite; 12 PASS / 0 FAIL / 0 SKIP. Uses H2 generator-produced trigger source and an audit table to prove trigger body changes and clones actually fire. |
| `TriggerLiveMatrixTest` | PostgreSQL, SQL Server, DB2, Oracle, Dameng, MySQL, and MariaDB live lanes, each 6 PASS / 0 FAIL / 0 SKIP. Starts from the real scope tree item and trigger tree item. Every step INSERTs a row and checks the audit table, so create, body change, clone, rename, and drop are verified by behavior rather than catalog text. PostgreSQL uses two generated trigger functions (`v1`/`v2`) to make body edits observable. |
| `SequenceLifecycleMatrixTest` | H2 6 PASS / 6 SKIP; SQLite all 6 SKIP. Covers start/increment behavior, alter, clone, rename, drop. H2 alter requires `DBSequenceAlertParam.setOriginalSequence(original)`. |
| `SequenceLiveMatrixTest` | PostgreSQL, SQL Server, DB2, Oracle, and Dameng live lanes, each 6 PASS / 0 FAIL / 0 SKIP. Covers create/next-value behavior, tree menu wiring, alter step/increment, clone, rename, and drop. NEXT VALUE must fail or return no record after drop; PostgreSQL `nextval` regclass literals must quote both schema and sequence names. DB2 cache 0 and Oracle/Dameng cache 2 avoid dialect minimum-cache errors. |
| `RoutineLifecycleMatrixTest` | H2 6 PASS / 15 SKIP; SQLite all SKIP. H2 alias functions are invoked; H2 stored procedures and SQLite routines are explicit capability SKIPs. |
| `EventLifecycleMatrixTest` | MySQL and MariaDB live lanes, each 6 PASS / 0 FAIL / 0 SKIP. Drives real event design tabs and verifies `CREATE`/`ALTER EVENT` effects through a firing audit table. `event_scheduler` must be ON. |
| `QueryLifecycleMatrixTest` | H2 + SQLite, each 6 PASS / 0 FAIL / 0 SKIP. Saves SQL through `ShellDBQueryMainTabController`, then executes saved content to avoid a text-only assertion. |
| `QueryLiveMatrixTest` | PostgreSQL + MySQL live lanes, each 6 PASS / 0 FAIL / 0 SKIP. Uses the real dialect schema/database tree item as the query target, saves SQL through the real query main tab, then executes the saved SQL on the live database. The client's `ShellConnect.id` is set to a per-run iid because `save()` writes it into `query.iid`. |
| `RoutineLiveMatrixTest` | MySQL, MariaDB, and DB2 live lanes, each 10 PASS / 0 FAIL / 0 SKIP. Functions assert return values; procedures assert audit-table side effects. DB2 uses a random schema and qualified routine names. |
| `RoutineAdditionalLiveMatrixTest` | PostgreSQL, SQL Server, Oracle, and Dameng live lanes, each 10 PASS / 0 FAIL / 0 SKIP — the four remaining dialects. Functions assert return values; procedures write an audit table. All object names carry a random suffix so Oracle/Dameng user schemas (which are not rebuilt) stay isolated across runs. Procedure invocation is dialect-aware: `CALL` on PG/Oracle/Dameng, `EXEC` on SQL Server. |
| `SchemaChangeParityScenario` (inside `TableDesignMatrixTest`) | H2 + SQLite; 4 scenarios × 2 dialects. Verifies awkward old-shape rows survive an alter, named/anonymous CHECKs survive a rebuild, dependent views still query after the base changes, and duplicate DDL is explicitly rejected. Baseline: 438 PASS / 0 FAIL / 19 SKIP for the whole table-design matrix. |
| `SchemaChangeParityLiveTest` | PostgreSQL live lane, 9 PASS / 0 FAIL / 0 SKIP. Same old-shape/dependent-object/idempotency cases on a real engine; `executeSql` errors are detected through result-level `isSuccess`/`msg`/`records`, not only the outer `isSuccess`. |

Two real product defects were found and fixed during this sweep:

- `ShellDb2Helper.buildRoutineDdl(...)` omitted `()` for parameterless DB2 routines,
  producing `SQLCODE=-104`. DB2 LUW requires an empty argument list even for zero
  parameters; `Db2DdlSyntaxTest` is 26 PASS / 0 FAIL / 0 SKIP after the fix.
- `shellMariadbEventDesignTab.fxml` used `ShellDBEditor` without importing it, so
  FXMLLoader failed with `ShellDBEditor is not a valid type`.
- `ShellSqlServerClient.dropView(...)` generated `DROP VIEW [database].[schema].[view]`,
  but SQL Server rejects a database prefix in `DROP VIEW`. The generated object name is
  now only `schema.view` or `view`; the connection still carries the database.
- DB2, Oracle, and Dameng rejected index rename because the default `DBClient.rebuildIndex`
  uses create-new-before-drop-old when the name changes. Those engines forbid two indexes
  on the same column list. Each client now overrides `rebuildIndex` and delegates to
  `ShellDdlHelper.rebuildIndexDropFirst(...)`, which drops the old index first, creates the
  new definition, and restores the original definition on failure.
- Oracle and Dameng trigger definitions read from the catalog are stripped of the
  PL/SQL `END;` terminator. Cloning or renaming replayed the stripped text and produced
  invalid triggers (ORA-04098 / PLS-00103). `ShellTriggerHelper.ensureTerminator(...)`
  restores the semicolon for those two dialects; it is applied by trigger clone/rename
  and by the scope tree items' `executeTriggerSql(...)`. PostgreSQL `CREATE INDEX` names
  cannot be schema-qualified, unlike DB2/Oracle/Dameng.
- The data-parity sweep exposed two SQLite table-rebuild constraints now encoded in the
  tests: a rebuild only preserves CHECKs/FKs when the caller passes the full load→save
  object set (empty checks means "drop all checks"), and a dependent view must be removed
  and recreated around the rebuild or the final `ALTER TABLE ... RENAME TO` fails with
  `no such table`. These are test-fixture/UI-sequence requirements, not silently skipped
  cells. The PostgreSQL live lane additionally confirms that a rejected DDL/DML may still
  return an outer `isSuccess=true`, so assertions must inspect result-level messages and
  records.

Run the sweep through the connection-export environment injector (never place real
passwords in source):

```bash
python3 /tmp/easyshell_component_env.py \
  TableLifecycleMatrixTest,ViewLifecycleMatrixTest,IndexLifecycleMatrixTest,TriggerLifecycleMatrixTest,\
  SequenceLifecycleMatrixTest,SequenceLiveMatrixTest,RoutineLifecycleMatrixTest,EventLifecycleMatrixTest,\
  QueryLifecycleMatrixTest,RoutineLiveMatrixTest,ViewLiveMatrixTest,TableCloneLiveMatrixTest,\
  IndexLiveMatrixTest,TriggerLiveMatrixTest,SchemaChangeParityLiveTest,\
  RoutineAdditionalLiveMatrixTest,QueryLiveMatrixTest
```

The final combined focused run covered all component matrices, the record/table-design
matrices, and the product regression contracts: **164 tests, 0 failures, 0 errors**.
Index and trigger live lanes cover all seven JDBC dialects with real behavior checks;
view and table-clone lanes were extended to MySQL/MariaDB as well. Function/procedure
live lanes now cover all seven dialects (MySQL/MariaDB/DB2 in `RoutineLiveMatrixTest`,
PostgreSQL/SQL Server/Oracle/Dameng in `RoutineAdditionalLiveMatrixTest`), and the
query component has live lanes on PostgreSQL and MySQL. The only SKIPs are the expected
index-clone capability gaps on DB2/Oracle/Dameng. All previously identified gaps are
now closed; the two new lanes reported no new product defects.

## 14. Routine parameter and return-value deep matrix (2026-12-12)

`src/test/java/cn/oyzh/easyshell/qa/routine/` adds `RoutineParamLocalTest` and
`RoutineParamLiveMatrixTest`. The live matrix drives the real dialect clients and
verifies behavior, not catalog text: a function is called through `SELECT`, and a
procedure writes an audit table. It covers parameter create/add/type/rename/delete,
definition change, parameter length change, return type and return length change,
PG-only OUT/INOUT parameter mode and return-parameter rename, the full procedure
parameter lifecycle, and DB2 overloaded functions addressed by `SPECIFIC NAME`.
SQLite has no persistent routines and every routine scenario is an explicit SKIP;
H2 only has ALIAS functions and rejects stored procedures explicitly.

| Matrix | Lane / baseline |
| --- | --- |
| `RoutineParamLocalTest` | H2 alias functions 2 PASS / 0 FAIL / 7 SKIP; SQLite all routine scenarios SKIP. Covers add/change/rename/delete parameter and return definition through the generated DDL and real invocation. |
| `RoutineParamLiveMatrixTest` | PostgreSQL 12 PASS / 0 FAIL / 1 SKIP; MySQL, MariaDB, SQL Server, and Dameng 10 PASS / 0 FAIL / 3 SKIP each; DB2 11 PASS / 0 FAIL / 2 SKIP; Oracle 8 PASS / 0 FAIL / 5 SKIP. SKIPs are explicit capability gaps: OUT/INOUT mode and OUT-name rewrite, DB2-only overload lane, and Oracle PL/SQL constrained signatures. |

Four real product issues were found and fixed by this matrix:

- 24 routine create/alert generators iterated over deleted parameters. They now
  skip `routineParam.isDeleted()`, so a deleted parameter really disappears from
  the generated signature. `ShellDb2Helper.buildRoutineParams(...)` has the same fix.
- PostgreSQL treated return length/precision as a comment-level detail, so changing
  `VARCHAR(10)` to `VARCHAR(60)` kept `CREATE OR REPLACE FUNCTION` and failed with
  `cannot change return type`. `returnSignature(...)` now includes size/digits and
  the client drops/recreates the old signature.
- DB2 `CREATE OR REPLACE FUNCTION/PROCEDURE` does not replace a different signature;
  it leaves the old overload callable. On signature change the client now drops the
  old routine by `SPECIFIC NAME` when available, otherwise by the original
  parameter-type signature, and recreates it in one transaction. An already-missing
  old signature (SQLCODE=-458) is treated as idempotent. A repeated drop must not be
  confused with a real failure.
- Oracle routine compilation errors were reported only by object name. The assertion
  now appends `ALL_ERRORS` lines (`TYPE = 'FUNCTION'`). The test itself uses legal
  unconstrained PL/SQL signature types (`INTEGER`, `NUMBER`, `VARCHAR2`); constrained
  `NUMBER(10)`/`VARCHAR2(10)` is not valid in a PL/SQL subprogram signature, so
  parameter/return length scenarios are explicit SKIPs on Oracle.

DB2 overload read-back must call `DBFunctionSelectParam.setFull(true)`; a light
catalog listing only carries names and `SPECIFICNAME`, not definitions and params.

Combined focused regression after all fixes:
`RoutineParamLocalTest,RoutineParamLiveMatrixTest,RoutineLifecycleMatrixTest,
RoutineLiveMatrixTest,RoutineAdditionalLiveMatrixTest,ShellDBRoutineDesignUiTest,
DbClientApiContractTest` = **33 tests, 0 failures, 0 errors**.

## 15. Definition-change safety matrix (2026-12-12)

`ViewLiveMatrixTest`, `TriggerLiveMatrixTest`, `IndexLiveMatrixTest`, and the new
`TypeDefinitionSafetyLiveTest` now include `invalid-definition-keeps-old` and
`retry-valid-definition` scenarios. The H2/SQLite lifecycle matrices mirror the
same scenarios locally. The contract is stricter than catalog read-back:

- a valid definition must really take effect (view rows, trigger audit rows,
  unique constraint, or a probe column that accepts/rejects the typed value);
- an invalid definition must be rejected;
- the old object must still exist and still work after the rejection;
- a subsequent valid edit must still succeed.

No silent degradation is allowed: if a dialect cannot expose a behavior, use an
explicit SKIP with a reason.

| Matrix | Baseline |
| --- | --- |
| `ViewLifecycleMatrixTest` (H2/SQLite) | 16 PASS / 0 FAIL / 0 SKIP. Invalid view definition is a syntax error because SQLite allows views over missing tables. |
| `TriggerLifecycleMatrixTest` (H2/SQLite) | 16 PASS / 0 FAIL / 0 SKIP. Audit counts are captured before the scenario instead of assuming 1/2. |
| `IndexLifecycleMatrixTest` (H2/SQLite) | 16 PASS / 0 FAIL / 0 SKIP. Invalid index uses a missing base table/column. |
| `ViewLiveMatrixTest` | Seven dialects, 8 PASS / 0 FAIL / 0 SKIP each = 56 PASS. |
| `TriggerLiveMatrixTest` | Seven dialects, 8 PASS / 0 FAIL / 0 SKIP each = 56 PASS. The invalid body hangs the trigger on a missing base table; missing table/function references inside a body are deferred by MySQL/MariaDB/SQL Server/Oracle/Dameng. |
| `IndexLiveMatrixTest` | PostgreSQL/SQL Server/MySQL/MariaDB 8 PASS / 0 FAIL / 0 SKIP each; DB2/Oracle/Dameng 7 PASS / 0 FAIL / 1 SKIP each (expected duplicate-index clone gap). |
| `TypeDefinitionSafetyLiveTest` | PostgreSQL/SQL Server/DB2/Oracle 3 PASS / 0 FAIL / 0 SKIP each; Dameng 3 PASS / 0 FAIL / 1 SKIP; H2/SQLite/MySQL/MariaDB explicit unsupported SKIPs (4). |

Three real product issues were found and fixed:

- H2 `DROP VIEW` implicitly commits. `ShellH2Client.alertView(...)` now records the
  existing definition and explicitly recreates it when the new definition fails.
- SQLite view rebuild is now wrapped in `BEGIN`/`COMMIT`; failure rolls back and
  recreates the old view if it is missing.
- Oracle reports some DDL failures inside `DBQueryResults` instead of throwing.
  `ShellOracleClient.executeTypeSql(...)` now detects result-level errors so
  `DBClient.rebuildType(...)` compensation restores the old type.

Dialect notes: PostgreSQL reads a `DOMAIN` back as `character varying(n)`, while
SQL Server reads a type as lowercase `varchar(n)`; definition-size assertions use
case-insensitive tokens. SQL Server alias types cannot be used directly in `CAST`,
so type behavior is checked through a real probe-table column. Dameng object-type
attributes do not enforce `VARCHAR(n)` length, so the catalog retains the length
assertion while the value-behavior length case is an explicit SKIP.

Final combined focused regression (definition matrices plus affected contracts):
`ViewLifecycleMatrixTest,IndexLifecycleMatrixTest,TriggerLifecycleMatrixTest,
ViewLiveMatrixTest,IndexLiveMatrixTest,TriggerLiveMatrixTest,
TypeDefinitionSafetyLiveTest,ShellTypeRenameSafetyTest,ShellTypeSharedTest,
RenameRebuildSafetyTest,DBClientScopeArchitectureTest,
SqlServerSchemaScopeArchitectureTest,ShellSqliteBrokenViewNavigationTest,
ShellSqliteViewColumnsRefreshTest,ShellDBViewDesignUiTest,
H2ComplexTableIntegrationTest` = **88 tests, 0 failures, 0 errors**.

## 16. Sequence definition and parameter deep matrix (2026-12-12)

`SequenceParamLocalTest` and `SequenceParamLiveMatrixTest` enumerate every editable
field of `ShellDBSequenceDesignTabController` (`minVal`, `maxVal`, `currentVal`,
`incrementBy`, `cacheSize`, `cycle`, `order`; there is no data-type field in
`DBSequence`) and verify both catalog read-back and real `NEXTVAL` behavior.

The contract for each parameter change is:

- catalog must reflect the new value;
- the next real value must prove the parameter took effect (increment, range
  restart, cycle wrap, cache/order where observable);
- invalid combinations (`MINVALUE > MAXVALUE`, `INCREMENT BY 0`, Dameng current
  outside the target range) must be rejected before any DDL;
- after rejection the old sequence must still exist, keep its parameters, and
  still produce values;
- preview SQL for all dialect generators must contain the edited tokens, not just
  a catalog echo.

| Matrix | Baseline |
| --- | --- |
| `SequenceParamLocalTest` (H2/SQLite) | 13 PASS / 0 FAIL / 13 SKIP. SQLite has no sequence object and skips every scenario explicitly; H2 covers full create, alter increment/range/cache/cycle/restart, negative increment, invalid range/increment/cache, preview tokens, and Dameng SQL-order regressions. |
| `SequenceParamLiveMatrixTest` — PostgreSQL | 8 PASS / 0 FAIL / 1 SKIP (ORDER unsupported). |
| `SequenceParamLiveMatrixTest` — SQL Server | 8 PASS / 0 FAIL / 1 SKIP (ORDER unsupported). |
| `SequenceParamLiveMatrixTest` — DB2 | 9 PASS / 0 FAIL / 0 SKIP. Catalog `NO CACHE` reads back as 1. |
| `SequenceParamLiveMatrixTest` — Oracle | 9 PASS / 0 FAIL / 0 SKIP. |
| `SequenceParamLiveMatrixTest` — Dameng | 9 PASS / 0 FAIL / 2 SKIP. CYCLE wraps by cache block and `LAST_NUMBER` is a cache-block end, so exact-boundary assertions are explicit SKIPs. |

Five real product issues were found and fixed:

- H2 `H2SequenceSqlGenerator.alter(...)` now emits `START WITH` when MIN/MAX
  changes or the current value falls outside the new range; H2 validates
  `START_VALUE` together with `BASE_VALUE`.
- PostgreSQL `PostgresqlSequenceAlertSqlGenerator` now emits `START WITH` when
  the range changes, avoiding `START value (1) cannot be less than MINVALUE (10)`.
- DB2 accepts and persists `INCREMENT BY 0`. `ShellDb2Client.createSequence/alertSequence`
  now call `ShellSequenceUtil.validateSequence(...)` up front.
- Dameng `ALTER SEQUENCE` validates MIN/MAX against the internally issued value,
  which can be below `LAST_NUMBER` after CYCLE/CACHE. The generator now splits a
  combined current+range edit into `NOMINVALUE NOMAXVALUE` → `CURRENT VALUE` →
  final range, and `ShellDamengClient.alertSequence(...)` executes the SQL list.
- Dameng also validates sequence inputs up front so an out-of-range restart is
  rejected before DDL, and its SQL-order regression is pinned by local assertions.

Final combined focused regression (new sequence matrices, existing sequence
lifecycle matrices, generator and affected dialect contracts):
`SequenceParamLocalTest,SequenceParamLiveMatrixTest,SequenceLifecycleMatrixTest,
SequenceLiveMatrixTest,SequenceBigIntegerTest,PostgresqlSequenceCurrentValueIntegrationTest,
Db2DdlSyntaxTest` = **45 tests, 0 failures, 0 errors**.

## 17. Data dump / run-SQL extreme matrix (2026-12-12)

The nine dialect `*DataWorkflowUiIntegrationTest` classes already cover object
families through the real adapter and client: table, view, function, procedure,
trigger, sequence, custom type and event are enabled only where
`ShellDataCapabilitiesRegistry` advertises them, then dumped, imported into a
clean scope and checked by catalog read-back plus behavior probes. §17 adds the
hostile payload/script layer: the tests must prove that a dump can be executed
as a real SQL file and that every value survives the round trip. A string found
in the dump file is not proof.

Both `DataExtremeLocalMatrixTest` and `DataExtremeLiveMatrixTest` go through
`ShellDataAdapters.of(client)`, `createDumpHandler(...)`, and
`createRunFileHandler(...)`. They use `CoverageMatrix` /
`ScenarioAssert.check(...)` so every step is recorded as PASS, FAIL or explicit
SKIP. The payload includes NULL, empty string, whitespace-only string, single
and double quotes, semicolon, comma, backslash, LF/CR/TAB, Chinese, a 4-byte
emoji, 500 repetitions of a long Chinese+emoji string, an exact decimal with
20 integer and 10 fractional digits, a negative decimal, and time boundaries.
The dump query limit is deliberately small (2) to force multi-page reads and
batched INSERTs.

| Scenario | Contract |
| --- | --- |
| `extreme-value-dump-roundtrip` | Dump the hostile rows, execute the file in a new scope, then read back each value, row count, timestamp and exact BigDecimal. |
| `structure-only-dump` | Structure-only dump contains the DDL but none of the hostile row values. |
| `single-table-dump-isolation` | Single-table selection excludes a neighbouring table and leaves pre-existing target tables/rows untouched. |
| `object-zoo-full-dump` | In a fresh H2/SQLite target, restore table/view/index/trigger/sequence/function where supported; query the view and fire the trigger to prove behaviour. |
| `run-sql-adversarial-bom-comments` | UTF-8 BOM, mixed CRLF/LF, semicolons inside comments and string literals, quotes and backslashes must not break statement splitting. |
| `run-sql-error-stop` / `run-sql-error-continue` | An unclassified invalid statement must really be executed, the already flushed INSERTs must remain, and `continueWithErrors` must control what happens next. |
| `run-sql-large-batch` | 500 INSERTs in one file must all be persisted. |
| `run-sql-empty-file` | BOM + comment-only file is a no-op, not an error. |

| Matrix | Baseline |
| --- | --- |
| `DataExtremeLocalMatrixTest` — H2 | 12 PASS / 0 FAIL / 0 SKIP. |
| `DataExtremeLocalMatrixTest` — SQLite | 12 PASS / 0 FAIL / 3 SKIP: no sequence, no persistent function, and `DECIMAL` is stored as REAL so exact digit-by-digit comparison is impossible. |
| `DataExtremeLiveMatrixTest` — PostgreSQL | 11 PASS / 0 FAIL / 0 SKIP. |
| `DataExtremeLiveMatrixTest` — SQL Server | 11 PASS / 0 FAIL / 0 SKIP. |
| `DataExtremeLiveMatrixTest` — MySQL | 11 PASS / 0 FAIL / 0 SKIP. |
| `DataExtremeLiveMatrixTest` — MariaDB | 11 PASS / 0 FAIL / 0 SKIP. |
| `DataExtremeLiveMatrixTest` — DB2 | 11 PASS / 0 FAIL / 0 SKIP. |
| `DataExtremeLiveMatrixTest` — Oracle | 11 PASS / 0 FAIL / 0 SKIP. |
| `DataExtremeLiveMatrixTest` — Dameng | 11 PASS / 0 FAIL / 0 SKIP. |
| Nine `*DataWorkflowUiIntegrationTest` classes | 90 tests / 0 failures / 9 skipped. The skips are the combined-run DB2 provider registration state; `Db2DataWorkflowUiIntegrationTest` passes 9/0/0 when run alone. |

Product defects found by this matrix and fixed:

- Add `ShellDataFileUtil`: `stripBom(...)` removes a UTF-8 BOM before parsing;
  `readUtf8String(...)` keeps the CR inside SQL string literals;
  `getUtf8Reader(...)` returns a line reader that only treats LF as a line end.
  All nine `*DataRunSqlFileHandler` implementations now use these helpers, so
  the first statement is no longer a BOM-prefixed invalid token and CRLF data
  is not silently changed to LF.
- `ShellSqlServerUtil.splitSqlServerBatches(...)` now splits only on LF instead
  of `\\R`, preserving CR as data. SQL Server test literals use `N'...'`;
  without `N`, Chinese text was persisted as `???????`. The hostile table uses
  `DATETIME2` because `TIMESTAMP` is a rowversion column and cannot be inserted
  explicitly.
- MySQL, MariaDB and Dameng run-file handlers previously ignored statements
  that did not match a known prefix. They now fall through to real execution,
  so `THIS IS NOT VALID SQL` triggers the stop/continue path instead of being
  silently dropped.
- Dameng now accumulates multi-line INSERTs until the terminating semicolon;
  previously a quoted value containing a newline truncated the INSERT.
- `ScenarioAssert.queryScalar(...)` accepts `value / VALUE / v / V` aliases,
  because H2 rejects `AS value` while the shared scalar helpers use `AS V`.

Dialect fixture rules that must be preserved:

- DB2 needs `DECIMAL(31,10)` (not 38,10) and an explicitly named table-level
  primary key; Oracle needs `TIMESTAMP '...'` literals; Dameng's long-text
  fixture is shortened because multi-byte emoji plus long text exceeds its row
  limit.
- Oracle and Dameng full-scope dumps contain system-object drops that cannot be
  executed in a user schema. Their restore scenario deliberately uses
  `continueWithErrors=true` and asserts the user objects rather than masking
  the whole lane.
- The object-zoo scenario uses a separate empty target database; reusing a
  target already populated by full/single dump scenarios makes its CREATE TABLE
  collide and gives a misleading "view not restored" failure.
- `selection == null` preserves the legacy "handler fills dependencies"
  behaviour, while an explicit empty selection means the user selected nothing
  and must not fall back to transporting everything.

Final targeted commands and results:

```bash
mvn -o -Dtest=DataExtremeLocalMatrixTest test
# Tests run: 2, Failures: 0, Errors: 0, Skipped: 0

python3 /tmp/easyshell_component_env.py DataExtremeLiveMatrixTest
# Tests run: 7, Failures: 0, Errors: 0, Skipped: 0

python3 /tmp/easyshell_component_env.py Db2DataWorkflowUiIntegrationTest
# Tests run: 9, Failures: 0, Errors: 0, Skipped: 0
```

### 17.1 Dameng dump-run: system indexes and conflicting sequence (2026-12-13)

User log at 23:13 replaying a Dameng whole-schema dump reported three failures.
Live probes on DM8 (`dm-8-jre11@8.1.5.45`, server `8.1.3.140`) classified them:

| Log error | Root cause | Classification |
| --- | --- | --- |
| `CREATE OR REPLACE INDEX "INDEX33564036" ... 无效的索引名` / `此列列表已索引` | Dameng names PK/UNIQUE/FK-auto indexes `INDEX`+digits (`ALL_INDEXES.GENERATED='Y'` or constraint INDEX_NAME). They are created with `CREATE TABLE`, renamed on rebuild, and cannot be DROPped/replaced by the old name (`试图删除系统索引`). Dump wrote them out as normal indexes. | **Tool bug** |
| `CREATE SEQUENCE ... START WITH 1 MAXVALUE ... MINVALUE 2 ... MINVALUE 不能大于当前值` | After NEXTVAL advances past the old min, `ALTER SEQUENCE ... MINVALUE 2` makes `GET_DDL` emit `START WITH 1 MINVALUE 2`; replaying it is rejected by Dameng itself (same class as dexp/dimp). `dumpSequence` did not normalize, while `transportSequence` already did. | **Tool bug** |
| `违反引用约束 -2672: SREF_CON_TRIG...` | ~~Originally classified as orphan source data.~~ **Corrected in §17.2:** Dameng's self-referencing FK uses a statement-level internal trigger; `SELECT *` without `ORDER BY` returns child rows before parents, so a batch insert with child-first order fails. Live source (`DEMO.object_test`) had all parent rows present. | **Tool bug — see §17.2** |

Fixes, by project convention (old lines kept as comments where replaced):

- `ShellDamengUtil.isSystemGeneratedIndexName(name)` recognizes `INDEX\d+`;
  `ShellDamengDataDumpHandler.dumpIndex(...)` now skips these alongside the
  P/U constraint indexes. `selectConstraintIndexNames` alone was insufficient
  because FK constraint `INDEX_NAME` does not match the actual `ALL_INDEXES` name.
- `ShellDamengDataDumpHandler.dumpSequence(...)` now calls
  `ShellDamengUtil.normalizeSequenceCreateDdl(...)`, matching `transportSequence`.

`DamengDumpIndexSequenceTest` (live DM8) builds a table with PK/UNIQUE/self-FK
(system indexes) plus one explicit index, and a sequence advanced then
`ALTER ... MINVALUE 2`. It asserts the dump omits `"INDEX\d+"` definitions,
keeps the user index, normalizes `MINVALUE 2` to `MINVALUE 0`, and that the
file restores the table/index/sequence into a clean schema.

| Scenario | Contract |
| --- | --- |
| `system-generated-index-recognition` | `INDEX33564036`/`INDEX33` recognized; user names and `INDEX33A` not touched. |
| `dump-excludes-system-indexes` | Dump has no `"INDEX\d+"` DDL but keeps the explicit index. |
| `dump-sequence-normalized-and-restored` | No `MINVALUE 2` in dump, has `MINVALUE 0`, restores into new schema. |

Reverse verification (mandatory): removing the `isSystemGeneratedIndexName`
guard fails `dump-excludes-system-indexes` with `系统自动索引不得出现在转储 SQL 中`;
removing the `normalizeSequenceCreateDdl` call fails
`dump-sequence-normalized-and-restored` with `原始冲突边界 MINVALUE 2 必须被归一化`.
Both restored to green.

Baseline (DM8 on 25237):
`DamengDumpIndexSequenceTest,DamengDumpTableOrderTest,
DamengDataWorkflowUiIntegrationTest,DamengSequenceTransportDdlTest`
= **21 tests / 0 failures / 0 errors** (3+2+9+7).

### 17.2 Dameng transport: self-referencing FK batch insert (2026-12-14)

User transport log reported `-2672: SREF_CON_TRIG134223460_AS line 23 违反引用约束`
from `ShellDamengDataTransportHandler.doBatchInsert`. This corrects the §17.1
classification of the same error family.

Live probes on DM8 established the mechanism:

| Probe | Result |
| --- | --- |
| 3 standalone INSERTs, parent first | OK |
| One multi-VALUES INSERT with parent+child | OK (statement-level check sees the whole statement) |
| Orphan child (parent absent) | FAIL `SREF_CON_TRIG..._AS line 23` |
| JDBC `addBatch` child-before-parent | FAIL `SREF_CON_TRIG..._AS line 23` |
| JDBC `addBatch` parent-before-child | OK |
| `ALTER TABLE ... DISABLE CONSTRAINT` → any-order batch → `ENABLE` (complete data) | OK, constraint back to `ENABLED` |
| `SET CONSTRAINTS ALL DEFERRED` | Unsupported by Dameng (syntax error) |

`SREF_CON_TRIG..._AS` is Dameng's statement-level internal trigger for a
self-referencing FK. `SELECT *` without `ORDER BY` follows the index; on the
user's `DEMO.object_test` (a `CLUSTER INDEX` on NAME) the order is
`CHILD-1, CHILD-2, ROOT-1, ROOT-2` — children first. `ShellDamengClient.selectRecords`
emits no `ORDER BY`, and data is read page-by-page (`selectLimit`), so a global
topological sort is not possible; a per-statement multi-VALUES rewrite would
still fail when a child and its parent land in different pages.

Fix (Dameng-only, page-independent): `ShellDamengUtil.selectSelfReferenceConstraintNames`
detects FKs whose referenced table is the table itself via `selectForeignKeys`;
`constraintDdl` builds `ALTER TABLE ... DISABLE/ENABLE CONSTRAINT`.
`ShellDamengDataTransportHandler.transportTable` wraps the data phase in
`try/finally`: DISABLE self-ref constraints before inserts, ENABLE in `finally`
after all rows land (complete data passes the enable-time check). Constraints
are always restored; if enable fails (genuinely orphan source data) the error
surfaces rather than being swallowed. Non-self FKs are unaffected — table-level
dependency sorting already puts parent tables first.

`DamengSelfRefTransportTest` (live DM8) builds a table structurally identical to
`DEMO.object_test` (`NOT CLUSTER PRIMARY KEY` + `CLUSTER INDEX` on NAME so
`SELECT *` returns children first), transports it with `selectLimit=2`, and
asserts all 4 rows arrive, values are intact, and both self-ref constraints end
`ENABLED`. A separate case asserts only self-referencing FKs are detected.

Reverse verification (mandatory): replacing the detected constraints with an
empty list (simulating the pre-fix code) makes the transport case fail with the
exact `SREF_CON_TRIG..._AS line 23 违反引用约束` and `expected:<4> but was:<0>`;
restoring the fix returns green.

Baseline (DM8 on 25237), all classes:
`DamengSelfRefTransportTest,DamengDumpIndexSequenceTest,DamengDumpTableOrderTest,
DamengDataWorkflowUiIntegrationTest,DamengSequenceTransportDdlTest`
= **23 tests / 0 failures / 0 errors** (2+3+2+9+7).

~~Known related risk (not fixed here): `ShellDamengDataRunSqlFileHandler` parses
a dump file line-by-line and cannot inject DISABLE/ENABLE around CREATE TABLE.
It relies on the dump file's INSERT order; a dump whose records were read
child-first can hit the same trigger at replay time.~~ **Fixed in §17.4:** the
run-SQL-file handler now disables a table's self-ref constraints at its first
INSERT and re-enables them once the whole file has replayed (batch-independent).

### 17.3 Dameng bitmap-index internal table in dump / transport (2026-12-14)

User 00:38 log reported `无效的表名[BM$_33565266]` on `CREATE TABLE "BM$_33565266"`
from both `ShellDamengDataRunSqlFileHandler.doActionInternal` and
`ShellDamengDataTransportHandler.transportTable`, followed by cascading
`COMMENT ON COLUMN/TABLE` and `INSERT` failures against the same missing table.

Live DM8 probes established the mechanism:

| Probe | Result |
| --- | --- |
| `CREATE BITMAP INDEX idx ON t(name)` | auto-creates helper table `BM$_<objectId>` (e.g. `BM$_33565266`) + trigger `BM$_TRG_<objectId>` |
| `ALL_TABLES` where `OWNER=DEMO` | contains `BM$_33565266`, `IOT_TYPE='IOT'`, `IOT_NAME` = itself |
| `ALL_TABLES.IOT_TYPE` for ordinary tables | also `'IOT'` — **cannot** use IOT_TYPE to distinguish |
| `SYSOBJECTS.SUBTYPE$` for `BM$_33565266` | `UTAB`; bitmap index itself `INDEX`, internal trigger `TRIG` |
| `DBMS_METADATA.GET_DDL('TABLE','BM$_33565266','DEMO')` | returns a full `CREATE TABLE` (name/START_ROWID/END_ROWID/MATCH_COUNT/BITMAP_INFO + `CLUSTER KEY`) |
| user `CREATE TABLE "BM$_33565266"` | FAIL `无效的表名[BM$_33565266]` (reserved internal prefix) |
| `ALL_TABLES ... TABLE_NAME NOT LIKE 'BM$%'` | excludes only `BM$_*`, keeps every ordinary table |

Root cause: `ShellDamengClient.selectTables` selects from `ALL_TABLES` with no
internal-object filter, so UI table lists, dump object lists and transport
object lists (all via `selectTables(null, schema)`) surfaced the helper table as
a normal table. Replaying the dump then failed at its `CREATE TABLE` and every
dependent statement. `selectTriggers` likewise could surface `BM$_TRG_*`.

Fix (Dameng-only, source-level): `selectTables` adds
`AND T.TABLE_NAME NOT LIKE 'BM$%'`, `selectTriggers` adds
`AND A.TRIGGER_NAME NOT LIKE 'BM$%'`. `ShellDamengUtil.isBitmapInternalObjectName`
(`BM\$_(TRG_)?\d+`) and `containsBitmapInternalObject` are the Java-side
counterparts for tolerating old/third-party dump files. The user bitmap index
itself (`BITMAP` index type) is a normal object and is preserved —Dameng
rebuilds its helper table when the index is recreated.

`DamengBitmapInternalTableTest` (live DM8) builds a table + bitmap index,
asserts the helper table exists in raw `ALL_TABLES` but is absent from
`selectTables`, and that a whole-schema dump keeps the user table/index while
containing no `"BM$_..."` object. Reverse verification: removing the
`NOT LIKE 'BM$%'` clause makes both cases fail with
`位图内部表不得出现在 selectTables / 转储 SQL`; restoring returns green.

### 17.4 Dameng run-SQL-file self-referencing FK replay (2026-12-14)

A second user 00:38 log showed `-2672: SREF_CON_TRIG..._AS line 23 违反引用约束`
from `ShellDamengDataRunSqlFileHandler.doBatchInsert` — the §17.2 fix covered
transport only; replaying a dump file still hit the same statement-level
trigger because `SELECT *`-ordered dump INSERTs can place child rows first.

Fix (Dameng-only): at the first INSERT for a table,
`disableSelfRefForInsert` parses the table name
(`ShellDamengUtil.extractInsertTableName`), detects self-ref FKs and issues
`ALTER TABLE ... DISABLE CONSTRAINT`; `restoreSelfRefConstraints` re-enables all
of them once in `finally` after the whole file has replayed. Doing it per batch
would be wrong — a batch's child row may reference a parent in a later batch.
Old dump files containing `BM$_*` DDL are tolerated by skipping those statements
(`containsBitmapInternalObject`, including multi-line CREATE blocks).

`DamengRunSqlSelfRefTest` (live DM8) dumps a table structurally identical to
`DEMO.object_test` (`NOT CLUSTER PRIMARY KEY` + `CLUSTER INDEX` on NAME → child
rows first) with data, replays it into a fresh schema, and asserts all 4 rows,
values, and `ENABLED` constraint state. Reverse verification: removing the
`disableSelfRefForInsert` call fails with the exact
`-2672: SREF_CON_TRIG..._AS line 23 违反引用约束`; restoring returns green.

Baseline (DM8 on 25237), all six classes:
`DamengBitmapInternalTableTest,DamengRunSqlSelfRefTest,DamengSelfRefTransportTest,
DamengDumpIndexSequenceTest,DamengDumpTableOrderTest,DamengSequenceTransportDdlTest`
= **18 tests / 0 failures / 0 errors** (3+1+2+3+2+7).

### 17.5 SQL Server view clone no-op + rename failure (2026-12-14)

User report: on SQL Server, cloning a view did nothing (no success, no error, no new
view) and renaming a view failed. Live probe (`sa`, connection **without** database →
server default `master`, view in `EASYSHELL_SQLSERVER.dbo`-style separate DB) reproduced both:

| Probe | Before fix | Root cause |
| --- | --- | --- |
| `showCreateView(view(db, schema, name))` | returned **empty string** | `moduleDefinition` queried `SYS.OBJECTS` on `connection()` (master), not the object's database |
| `cloneView(...)` | "succeeded" but no view created | empty definition → `renameCreateDefinition("")` still empty → `prepareStatement("").execute()` is a silent no-op |
| `renameView(...)` | `Either the parameter @objname is ambiguous or the claimed @objtype (OBJECT) is wrong` | `renameObject` ran `EXEC sp_rename` on `connection()` (master), where the target schema/object does not exist |

SQL Server is a database+schema layered dialect with per-database connections.
Both helpers took only `schema` and dropped `database`, so the old contract test
(`SqlServerClientContractIntegrationTest`) stayed green only because its client
connects with `setDatabase(EASYSHELL_SQLSERVER)` — the no-arg `connection()`
happened to point at the target DB, masking the bug. The UI path (and normal
user connections to the default DB while browsing other DBs) exposed it.

Fix (Dameng-style layered correctness): `moduleDefinition(types, database, schema, name)`
and `renameObject(database, schema, oldName, newName)` now take `database`, use
`connection(database, null)`, and fall back to `connection()` only when database is blank.
All callers pass the scope from their param/object: `renameTable/renameView/renameFunction/
renameProcedure` use `entry.getDbName()`; `showCreateView/Function/Procedure` use
`view/function/procedure.getDbName()`. Old no-arg signatures are kept as comments.
Also added a guard in `cloneView`: an empty source definition now throws instead of
executing an empty SQL (which caused the silent no-op).

`SqlServerViewCloneRenameIntegrationTest` (live SQL Server) uses a connection with
**no database** (default `master`) and builds views in another database, exactly
matching the user scenario. Cases: `showCreateView` reads a non-empty definition;
`cloneView` creates a readable view whose DDL points to the new name; `renameView`
removes the old name and exposes the new one; `cloneView` rejects an empty definition
explicitly.

Reverse verification (mandatory): reverting `moduleDefinition` to `connection()`
fails `showCreateViewReadsDefinitionFromTargetDatabase` with `目标库视图定义不应为空`
and `cloneViewCreatesReadableView` with a null read-back; reverting `renameObject`
fails `renameViewSucceedsInTargetDatabase` with `@objname is ambiguous`. Both restored to green.

Baseline (SQL Server on 14333, non-default DB scenario):
`SqlServerViewCloneRenameIntegrationTest,SqlServerClientContractIntegrationTest`
= **19 tests / 0 failures / 0 errors** (4+15).

Note: `ViewLiveMatrixTest.sqlServerViewScenarios` still hardcodes stale `sa`/`master`
credentials and errors at login — a pre-existing matrix config gap, not this bug;
the dedicated integration test above is the regression guard for this fix.

### 17.6 SQL Server index rename/delete failure after clone (2026-12-14)

User report: after cloning an index on SQL Server, rename and delete both failed:
`Cannot find the object "EASYSHELL_SRC.OBJECT_TEST"` /
`Cannot drop the index 'EASYSHELL_SRC.OBJECT_TEST.IX_..._clone_...', because it does not exist`.
Live probe (`sa`, connection **without** database → default `master`, index in
another DB + schema) reproduced the exact error.

| Probe (param `dbName=EASYSHELL_SQLSERVER, schema=idx_probe`) | Result |
| --- | --- |
| `selectIndexes` returned object | `dbName=null, schema=null` ← root cause |
| `dropIndex(object with dbName set, schema=null)` | `Cannot drop the index 'EASYSHELL_SQLSERVER.OBJECT_TEST.IX...'` (exact user error) |
| `selectIndexDefinition(object with null scope)` | `null` (queried master, object not found) |
| `dropIndex(object with db+schema set)` | OK; `selectIndexDefinition` returns full CREATE INDEX |

SQL Server is a database+schema layered dialect with per-database connections.
`ShellSqlServerClient.selectIndexes` returned `SqlServerIndex` carrying only name and
table name; dbName/schema were left empty. The UI tree item's `applyIndexScope` can only
fold a single `indexScope()` by the dialect's `scopeLevel` (= SCHEMA), so it stuffs the
**database name into schema** when triggered at the database node and leaves dbName empty.
`DBClient.dropIndex` then builds `wrap(dbName, schema, table)` → `[库名].[表名]`, which SQL
Server parses as `schema.table`; `executeIndexSql` connects with a blank database → default
`master`. Both symptoms follow. A contract test missed it because its client connects
with `setDatabase(...)` and/or never goes through `selectIndexes` → tree-item scope folding.

Fix (layered correctness, matches other dialects' param back-fill): `selectIndexes` now
back-fills each returned index with `param.getDbName()` and `param.getSchema()`
(falling back to `param.getScope()` when schema is blank, i.e. database-level trigger).
`applyIndexScope` only fills blanks, so the complete scope survives; `dropIndex`/
`rebuildIndex` now build the correct three-part name and connect to the right DB.

`SqlServerIndexScopeIntegrationTest` (live SQL Server, **no database** connection) covers:
`selectIndexes` returns full db/schema scope; `selectIndexDefinition` reads a non-empty
CREATE INDEX; `renameIndex` (via `renameDefinition` + `rebuildIndex`) removes old name and
exposes new; `dropIndex` removes the index. Each case uses an independent index to avoid
method-order coupling.

Reverse verification (mandatory): removing the `setDbName`/`setSchema` back-fill fails
`selectIndexesReturnsFullScope` with `expected:<EASYSHELL_SQLSERVER> but was:<null>`,
`selectIndexDefinitionIsReadable`/`renameIndexSucceeds` with empty definition, and
`dropIndexSucceeds` with the exact `Cannot drop the index '...'` error. Restored to green.

Baseline (SQL Server on 14333, non-default DB scenario):
`SqlServerIndexScopeIntegrationTest,SqlServerViewCloneRenameIntegrationTest,
SqlServerClientContractIntegrationTest` = **23 tests / 0 failures / 0 errors** (4+4+15).

### 17.7 SQL Server routine param echo loss + add-param save failure (2026-12-14)

User report: after adding a parameter in the SQL Server function/procedure design page,
the parameter echo disappears (is it lost or just never added?), and routine definition
newlines/comments also appear missing.

True-DB probe on 14333 (connection with **no database** → default master, objects in
`EASYSHELL_SQLSERVER`) established three facts:
1. Params are **actually added successfully** — `SYS.PARAMETERS` has the rows — but
   `selectFunction`/`selectProcedure` call `listRoutineParamByOid`, which used the no-arg
   `connection()` (master) with the target DB's `OBJECT_ID` → 0 rows → echo empty.
2. Adding a param flips `signatureChanged`, and `SqlServerFunctionAlertSqlGenerator`
   emitted `DROP FUNCTION ...;\nCREATE OR ALTER FUNCTION ...` as one batch → SQL Server
   rejects with `'CREATE FUNCTION' must be the first statement in a query batch` → save fails.
3. Definition newlines/comments survive the full read → rewrite → save → re-read chain;
   no independent loss point found (raw/回读/alert SQL/saved/after all keep `\n` and `--`).

Fixes:
- `listRoutineParamByOid` gains a `database` argument and uses `connection(database, null)`;
  all four `selectFunction(s)`/`selectProcedure(s)` full-mode call sites pass `entry.getDbName()`
  (old signatures kept as compatibility delegates). Param echo is restored for both functions
  and procedures.
- `SqlServerFunctionAlertSqlGenerator` inserts a `GO` between `DROP FUNCTION` and
  `CREATE OR ALTER FUNCTION` so `splitSqlServerBatches` splits them into separate batches.

Test `SqlServerRoutineParamScopeIntegrationTest` (5 cases, no-database connection):
params really in base table, function param echo, definition newline/comment retention,
procedure param echo, add-param → save → re-read closed loop.

Reverse verification (mandatory): reverting `listRoutineParamByOid` to no-arg connection
fails `selectFunctionReadsParamsFromTargetDatabase` with `expected:<2> but was:<0>`;
removing the `GO` fails `addParamThenSaveAndReadBack` with the exact
`'CREATE FUNCTION' must be the first statement` error. Restored to green.

Baseline: `SqlServerRoutineParamScopeIntegrationTest,SqlServerIndexScopeIntegrationTest,
SqlServerViewCloneRenameIntegrationTest,SqlServerClientContractIntegrationTest` =
**28 tests / 0 failures / 0 errors** (5+4+4+15).

## 18. 数据导入 / 导出极端矩阵

`qa/data/DataImportExportSupport` + `DataImportExportLocalMatrixTest` +
`DataImportExportLiveMatrixTest` 走 `ShellDataAdapters.of(client)` 的真实
`DataExportHandler` / `DataImportHandler` 入口，不直接拼文件。

场景集合：

- `all-export-formats-extreme`：全部注册导出格式（sql/json/xml/csv/html/xls/xlsx/txt）。
- `all-import-formats-roundtrip`：全部注册导入格式（json/xml/csv/txt/excel），
  xlsx 作为 excel 导入，xls 另走单测；导出→导入→逐列回读。
- `custom-delimiters-roundtrip`：自定义字段/记录分隔符与文本识别符。
- `partial-columns-export-import`：只导出三列，目标表其余字段保持 NULL。
- `multi-table-batch-export-import`：多表同时导出、批量导入。
- `stress-csv-roundtrip` / `stress-xlsx-roundtrip`：批量行压力导入并抽样回读。
- `import-error-stop` / `import-error-continue`：重复主键下停止与续跑语义。
- 显式 SKIP：SQLite DECIMAL 存储为 REAL；Excel IEEE-754 双精度；
  CSV/TXT/Excel/XML 的 NULL 与空字段语义不可区分；Oracle 将空串存为 NULL。

已修复的产品缺陷：

- JSON 导入默认把小数解析为 `double`，高精度 DECIMAL 丢失；新增
  `ShellDataJsonTypeFileReader` 启用 `UseBigDecimalForFloats` /
  `UseBigDecimalForDoubles`，10 个导入 Handler 统一接入。
- PG/DB2/Oracle 的 `parameterized` 曾把文本转成 `\"` / `\n` 等可见转义，
  JSON 序列化或 XML 写出后又被当作字面量，回读得到转义串或控制字符；
  DB2/Oracle 导入侧还再次 `TextUtil.unescape`。现按格式职责拆分：文本值保持原样，
  JSON/XML 由各自序列化器转义，CSV/TXT 由文件写入器处理分隔符。
- 文本列的空串不能统一转成 NULL；PG/MySQL/MariaDB/DB2/Oracle/达梦导入助手已按
  `supportString()/supportText()` 保留空串（Oracle 数据库语义仍显式 SKIP）。
- `continueWithErrors` 下批量插入失败会回滚/丢弃整批正常行；PG、SQLServer、
  MySQL、MariaDB、DB2、达梦改为逐行重试；DB2/Oracle 的绑定参数路径在行级捕获，
  保证重复键只跳过坏行。
- 达梦导入助手不再对文本做二次 `TextUtil.escape`。

测试夹具要点：

- 复杂表包含命名主键、CHECK、整数索引、文本/高精度数值/时间/NULL 字段。
  索引用定长整数列，避免 MySQL/MariaDB utf8mb4 长文本前缀超限和 DB2 索引键长度限制。
- XML 1.0 会把 CR/CRLF 规范化为 LF，断言需按文本语义比较。
- 重复主键 CSV 必须与导入配置的字段分隔符一致，DATE 值使用完整
  `yyyy-MM-dd HH:mm:ss` 格式，否则先失败在解析阶段而无法覆盖续跑语义。

最终定向命令与结果：

```bash
mvn -o -Dtest=DataImportExportLocalMatrixTest test
# H2: TOTAL: 22 PASS, 0 FAIL, 2 SKIP
# SQLite: TOTAL: 22 PASS, 0 FAIL, 3 SKIP

python3 /tmp/easyshell_component_env.py \
  'DataImportExportLiveMatrixTest#postgresqlImportExport,...,DataImportExportLiveMatrixTest#damengImportExport'
# PG/SQLServer/MySQL/MariaDB/DB2/达梦: 各 22 PASS, 0 FAIL, 2 SKIP
# Oracle: 22 PASS, 0 FAIL, 3 SKIP
# 联合 7 tests / 0 failures / 0 errors
```

## §19 数据传输组合与压力矩阵

入口：`ShellDataAdapters.of(client).createTransportHandler()` +
`applyTransportHandler(handler, sourceClient, targetClient, sourceScope, targetScope,
dataType, objects)`。H2 在同库两个 schema 间传输，SQLite 在两个真实文件库间传输，
库型数据库在两个库间，模式型数据库在两个 schema 间。禁止只检查消息文本，
必须从目标库逐列回读并与源值比对（数值按数值语义）。

场景（`qa/data/DataTransportSupport`，本地 + 七方言真库各 13 项）：

- `extreme-data-paging`：极端文本/分隔符/控制字符/中文/emoji/高精度数值/NULL，
  `selectLimit=2` 强制分页，逐值比对。
- `structure-only`：`dataType=1` 仅结构，目标表存在且为空。
- `multi-table-partial-selection`：双表只勾选一张，另一张不得创建。
- `empty-selection`：空勾选不得创建任何对象。
- `existing-target-overwrite`：目标已有同名表与旧数据，传输后必须覆盖而非追加。
- `repeat-transport`：连续两次传输仍等价。
- `stress-paging`：压力行 + `selectLimit=7` / `insertLimit=11`，抽样逐值回读。
- `error-stop` / `error-continue`：不存在对象在停止模式抛错、续跑模式不阻塞正常表。
- `table-view-combination`：表 + 依赖视图共同传输，目标视图可查询。
- `foreign-key-parent-child`：FK 父子表传输后约束仍生效（按父表在前顺序勾选；
  Oracle/达梦不允许引用尚不存在的表）。
- `long-text-stress`：长文本 + 引号/反斜杠/CRLF/Unicode，多行传输并逐值比对。
  注意 Oracle SQL 字面量上限 4000 字节，测试负载需控制长度。
- `interrupt-semantics`：启动消息触发中断，处理器必须立即终止并报告中断。

发现并修复的产品缺陷：

- 八个方言的传输处理器在 `doActionInternal` 顶层硬编码 `handleFailure(ex, true)`，
  页面「遇到错误时继续」开关对传输完全失效；统一改为 `isContinueWithErrors()`。
- PG 分页循环在续跑模式下捕获失败后不推进 `start`，同一批记录无限重试并刷屏；
  失败时跳出循环后再收尾。
- PG 没有 CLOB 类型，`TEXT` 才是长文本列；测试夹具按方言选择类型。

夹具要点：

- MySQL/MariaDB 的标识符引用必须用反引号；DB2 主键列必须显式 `NOT NULL`；
  DB2 数值精度上限 31；DB2 不支持 `DROP VIEW IF EXISTS`。
- 视图场景会在源/目标模式留下依赖视图，后续场景重建同名表前必须先删视图。
- Oracle 长文本字面量超过 4000 字节会 ORA-01704，不能照搬其他方言的超长负载。

最终定向命令与结果：

```bash
mvn -o -Dtest=DataTransportLocalMatrixTest test
# H2 / SQLite: 各 TOTAL: 13 PASS, 0 FAIL, 0 SKIP

python3 /tmp/easyshell_component_env.py \
  'DataTransportLiveMatrixTest#postgresqlTransport,...,DataTransportLiveMatrixTest#damengTransport'
# 七方言真库: 各 TOTAL: 13 PASS, 0 FAIL, 0 SKIP，联合 7 tests / 0 failures / 0 errors

python3 /tmp/easyshell_component_env.py '...DataWorkflowUiIntegrationTest,...'
# 九方言工作流联合 90 tests / 0 failures / 9 skipped（DB2 联合态 provider 注册问题）
```

## §20 查询执行 / 结果 tab / 美化 / 计划 / 增删改矩阵

入口：`ShellQueryTarget.executeSql/explainSql`（由 `ShellQueryTargets.of(树节点)` 构造，
各方言树节点按真实 UI 方式装配）+ 真实方言 `client.executeSql`；
UI tab 行为用 `ShellDBQueryMainTabController#doRun` 反射驱动并检查 `resultTabPane` 的 tab 数。

**结果 tab 判定缺陷**：原 `doRun()` 对每条 `isSuccess()` 的结果都无条件开查询结果 tab。
INSERT/UPDATE/DELETE/DDL 等非查询语句虽然执行成功，但只有 updateCount、没有结果集列，
仍会弹出一个空的结果 tab——表现就是「非查询语句被识别成查询语句，出现一个 tab」。
注意 `DBQueryResult.hasResult()` 的语义是 `updateCount<=0 && count>0`，对 DML 其实返回 false，
所以真正的判定必须落在「是否有结果集列」上。修复：抽出
`ShellDBQueryMainTabController.hasQueryResult(result)`= `isSuccess && !columnList().isEmpty()`，
`doRun()`/`explain()` 只对满足该条件的结果开 tab；DML/DDL 的影响行数继续在信息 tab 展示。

场景（`qa/query/QueryExecutionSupport`，本地 H2/SQLite + 七方言真库各 13 项）：

- `select-result-tab`：SELECT 有结果列 → 判定为查询结果。
- `empty-select-result-tab`：空结果集 SELECT 仍有列 → 仍判定为查询结果（展示表头）。
- `insert/update/delete-no-result-tab`：DML 无结果列、有 updateCount → 不得判定为查询结果。
- `ddl-no-result-tab`：DDL 无结果列 → 不得判定为查询结果。
- `multi-statement-mixed`：DML+SELECT 混排逐条判定，互不污染。
- `error-no-result-tab`：失败语句不产生可展示结果 tab（错误可能在 results 层或 result 层）。
- `pretty-format-semantics`：`DBSqlParser.prettySql` 美化后可执行且结果行数一致。
- `explain-plan`：EXPLAIN 返回有列结果；
  DB2 用 `EXPLAIN PLAN` 写 PLAN_TABLE、达梦未实现 `explainSql`，均显式 SKIP。
- `record-insert/update/delete`：经 `ShellQueryTarget` 真实增删改契约落库并回读。

UI 层回归（`QueryResultTabUiTest`）：反射驱动 `doRun`，断言 SELECT 打开 2 个 tab
（信息 tab + 结果 tab），INSERT/UPDATE/DDL 只保留 1 个信息 tab。
**反向验证**：把 `hasQueryResult` 改回 `isSuccess()` 后 `mvn clean` 重跑，
INSERT 场景 `期望=1 实际=2` 失败，证明测试确实覆盖该缺陷（增量编译会掩盖，必须 clean）。

方言夹具要点：

- 所有表名/列名都经 `driver.quote()`，DDL 列定义也不能裸写，否则 PG 会把 `ID` 存成小写
  而主键引用 `"ID"` 找不到；分层方言表名用 `DataExtremeSupport.qname(driver, schema, table)`。
- SQLServer 的 EXPLAIN 需要带 schema 前缀的限定表名，裸表名会失败。
- `DBRecord.putValue/getProperty` 的 key 是不带引号的列名，不能传 `driver.quote("ID")`。

最终定向命令与结果：

```bash
mvn -o -Dtest=QueryResultTabUiTest,QueryExecutionLocalMatrixTest,QueryLifecycleMatrixTest test
# 本地：生命周期各 6/0/0，执行矩阵各 13/0/0，UI tab 4/0/0

python3 /tmp/easyshell_component_env.py \
  'QueryExecutionLiveMatrixTest,QueryLiveMatrixTest,QueryExecutionLocalMatrixTest,QueryResultTabUiTest,...'
# 七方言真库：5 方言各 13/0/0，DB2 与达梦各 12/0/1（explain SKIP）
# 联合 18 tests / 0 failures / 0 errors，BUILD SUCCESS
```

## §21 查询补全索引组合与跨作用域失效矩阵

入口：`ShellQueryIndex`（连接 → 作用域两级隔离）、各方言 `ShellXxxQueryUtil` 的
`activateIndex/useScope/refreshIndex/refreshXxx/invalidateOtherScopes`，以及
`ShellQueryEditor.bindCompletion`/`activateIndex`/`isIndexReady`。补全对象只在首次补全时按当前
「库+模式」作用域延迟加载，库/模式列表属连接级数据。

**缺陷（对象「不出现」）**：查询页执行 SQL DDL 后只调用 `target.refreshIndex()`，而各方言
`refreshIndex` 原先仅全量重拉当前作用域、不失效其它作用域。SQL DDL 可作用于非当前库/模式
（如 `CREATE TABLE other_schema.t`），此时其它作用域仍为 `loaded=true`，切回时
`useScope` 因已加载不重新拉取，补全会读到变更前的旧数据——表/视图「不出现」。
修复：7 个分层/库级方言（PG/SQLServer/MySQL/MariaDB/Oracle/DB2/达梦）的 `refreshIndex`
在刷新当前作用域后调用 `invalidateOtherScopes(client)`；H2/SQLite 为单作用域，不受影响。
反向验证：移除该调用后跨作用域测试精确失败（8 秒超时），恢复后通过。

场景（`qa/query/QueryCompletionIndexSupport`，本地 H2/SQLite + 七方言真库各 14 项）：

- `initial-load`：首次激活后索引含已有表与视图。
- `create/drop-table-refresh`、`create/drop-view-refresh`：精确刷新后对象出现/消失。
- `sql-ddl-refresh-index`：SQL DDL 后全量刷新看到新表且不丢既有对象。
- `activate-idempotent`：重复激活不清空/不丢失。
- `special-name-table`：中文标识符正确入库（SQLServer 双引号不支持中文+空格，改用无空格中文名）。
- `connection-isolation`：另一连接标识看不到本连接对象。
- `second-scope-isolation`、`function/sequence/event-refresh`：单作用域或夹具未覆盖时显式 SKIP。
- `concurrent-refresh`：6 线程并发 DDL + 刷新 + 失效，无异常且最终索引齐全。

跨作用域专项（`QueryCompletionIndexCrossScopeTest`，七方言真库各 1 项）：每个方言建两个
库/模式，分别加载索引，在当前作用域外的库/模式用 SQL DDL 建表并只触发当前作用域 `refreshIndex`，
重新激活目标作用域后必须能看到新表。覆盖 PG/SQLServer 的「库.模式」作用域、
MySQL/MariaDB 的库级作用域、Oracle/DB2/达梦的模式作用域。

反向验证命令：临时移除任一分层方言 `refreshIndex` 内的 `invalidateOtherScopes(client)`，
`python3 /tmp/easyshell_component_env.py 'QueryCompletionIndexCrossScopeTest'` 应精确失败。

最终定向命令与结果：

```bash
mvn -o -Dtest=QueryCompletionIndexLocalMatrixTest test         # 本地各 10/0/4
python3 /tmp/easyshell_component_env.py \
  'QueryCompletionIndexLocalMatrixTest,QueryCompletionIndexLiveMatrixTest,QueryCompletionIndexCrossScopeTest,\
ShellQueryIndexTest,ShellQueryIndexesTest,ShellQueryIndexArchitectureTest,\
QueryIndexRefreshArchitectureTest,PostgresqlQueryIndexRefreshIntegrationTest'
# 七方言真库各 10/0/4，跨作用域 7/0/0，联合 36 tests / 0 failures，BUILD SUCCESS
```

方言夹具要点：DB2 不支持 `DROP ... IF EXISTS`（清理需忽略异常）；SQLServer 双引号内不能放
中文+空格标识符；MySQL/MariaDB 建表用反引号；分层方言补全作用域键为「库.模式」，须由
`DataAdapter.scopeName` 生成，读取 `getTables(connectId, scope)` 用同一键。

## §22 数据库 / 模式生命周期与能力差异矩阵 (2026-12-13)

不同产品对「库」与「模式」的支持范围差异极大，不能一刀切。以真实 `DBClient` 契约入口
（`createDatabase/alterDatabase/dropDatabase/createSchema/alterSchema/dropSchema` +
`selectDatabases/selectSchemas` 回读）狠测，能力差异由 `ScopeCapability` 显式建模，
不支持的操作显式 SKIP 以区分「产品缺陷」与「数据库能力限制」。

### 能力矩阵（scopeLevel 决定库/模式关系）

| 方言 | scopeLevel | 库 CRUD | 库改名 | 模式 CRUD | 模式改名 | 删含对象模式 |
|---|---|---|---|---|---|---|
| PostgreSQL | SCHEMA(库+模式连接) | 全支持 | ✓ | 全支持 | ✓ RENAME | CASCADE |
| SQLServer | SCHEMA(库连接) | 全支持 | ✓ | create/drop | ✗(TRANSFER 破坏引用) | RESTRICT |
| MySQL | DATABASE | 全支持 | ✗(alter 改 charset) | =库别名 | ✗ | =dropDatabase |
| MariaDB | DATABASE | 全支持 | ✗(alter 改 charset) | 无 | 无 | 无 |
| Oracle | SCHEMA | 不可 drop | — | =USER(需口令) | ✗(仅改口令) | DROP USER CASCADE |
| DB2 | SCHEMA | 明确抛异常 | — | create/drop | ✗(告警返回) | RESTRICT |
| 达梦 | SCHEMA | 明确抛异常 | — | create/drop | ✗(抛异常) | CASCADE |
| H2 | SCHEMA(单库文件) | 不可 drop | — | create/drop | ✓ RENAME | CASCADE |
| SQLite | DATABASE | 只读 | — | 无 | 无 | 无 |

### 场景（每方言按能力取子集）

- db/sch-create-read：create 后目录回读可见。
- db/sch-alter-rename：改名后新名可见、旧名消失（仅 rename 能力方言）。
- db/sch-drop：drop 后目录回读消失。
- db/sch-special-name：中文名创建/回读/删除，检验 `DBUtil.wrap` 各方言 quoting。
- db/sch-spaced-name：带空格名，检验引号包裹（SQLServer 双引号内空格名有兼容问题，需用 `[]`）。
- db/sch-duplicate-create：重复创建应抛异常；达梦 CREATE SCHEMA 幂等，退化为「目录仅一个同名对象」。
- db/sch-drop-absent：删除不存在对象不产生目录残留。
- db/sch-drop-with-objects：CASCADE 方言删含对象模式应成功且对象消失；RESTRICT 方言（DB2/SQLServer）应拒绝。
- db/sch-rename-recycle：改名后原名可重建；SQLServer 因物理 .mdf 文件名不随改名改变，原名不可立即重建（引擎行为，非缺陷，SKIP）。
- db/sch-create-drop-repeat：连续 3 轮创建-删除无残留。

### 关键夹具要点（非产品缺陷，避免误判）

- PG 模式名不能以 `pg_` 开头（系统保留前缀），测试 tag 用 `qpg`。
- MySQL/MariaDB 的 `alterDatabase` 改 charset/collation 而非改名，`renameDatabase` 能力必须为 false。
- Oracle 的 `selectSchemas(null)` 会用连接里的 database(FREEPDB1) 当 schema → ORA-01435；
  回读传有效用户名（SYSTEM）；`createSchema` 必须给口令；建表 SQL 用 `(null, null, sql)` 避免切 CURRENT_SCHEMA。
- DB2/达梦的 `createSchema/dropSchema` 走 `connection()`（当前库），建表 SQL 用 `(null, null, sql)`。
- 「能否在模式内建对象」必须是无副作用的纯能力探测（`supportsSchemaObjects`），
  不要在场景条件里调用 `createTableInSchema`（会重复建表导致失败）。
- 达梦/Oracle 模式内表存在性用 `count(SELECT ... ALL_TABLES/INFORMATION_SCHEMA ...)`，OWNER 比较用 UPPER。

最终定向命令与结果：

```bash
mvn -o -Dtest=ScopeLifecycleLocalMatrixTest test       # H2 10/0/9, SQLite 0/0/19(只读 SKIP)
python3 /tmp/easyshell_component_env.py 'ScopeLifecycleLocalMatrixTest,ScopeLifecycleLiveMatrixTest'
# 真库 PG 19/0/0, SQLServer 16/0/3, MySQL/MariaDB/DB2/Oracle/达梦 各 7-8 PASS, 全部 0 FAIL
# 联合 9 tests / 0 failures / 0 errors, BUILD SUCCESS
```

反向验证：临时注释 PG `createSchema` 内的 `statement.execute(sql)`，`mvn clean` 后单跑
`python3 /tmp/easyshell_component_env.py 'ScopeLifecycleLiveMatrixTest#postgresqlLifecycle'`
应精确失败于 `sch-create-read`（目录不含新建模式）。恢复源码后重新全绿。

## §23 对象信息加载冒烟矩阵 (2026-12-13)

信息页是只读窗口（用户称「不会影响什么」），但数据源 `loadXxxInfo()` 是真查询：
树节点 → 方言 `client.selectXxx` → `ShellInfoXxx.of(...)` 装配。既有 `ShellDBInfoArchitectureTest`
只做结构/数据形状静态断言，本矩阵在**真实连库 + 真实树节点**下反射调用 `loadXxxInfo`
验证信息数据能正确装配，覆盖表/视图/索引/触发器/序列/函数/过程/类型/库 10 类。

### 关键陷阱

- **禁止嵌套 `runOnFx`**：`loadInfo` 自带 FX 调度；若外层已在 `runOnFx` 内，必须用
  `loadInfoDirect`（调用方已在 FX 线程直接反射），否则内层 `runLater` 排队无人执行 → 30s 死锁超时。
- **树层级必须是 scope → group → object**：方言 `loadTableInfo/loadViewInfo` 覆写用
  `this.parent().parent()` 取库节点。必须在 scope item 下插公共 `ShellDBTablesTreeItem`/`ShellDBViewsTreeItem`
  分组节点，再挂对象节点。MySQL/MariaDB 缺分组会 `ClassCastException`；
  缺 `tree.setClient(client)` 会 `client() is null` → `applyScope` NPE。
- **方言覆写优先**：H2/SQLite 覆写了 `loadTableInfo/loadViewInfo/loadFunctionInfo`，
  公共基类版本仅在未覆写方言生效。反向验证要破坏实际生效的那个（方言覆写），否则测试不失败。
- 索引信息：主键索引在多数真库目录 `selectIndexes` 不回读（`NOT INDISPRIMARY`/约束索引过滤），
  查不到应显式 SKIP（能力/目录差异），不要误判产品缺陷；本地自建普通索引可稳定覆盖。
- 函数/过程信息：用 `selectFunctions(db,schema)`/`selectProcedures(db,schema)` 取现有例程，
  公共基类 `ShellDBFunctionTreeItem`/`ShellDBProcedureTreeItem` 非抽象可直接构造；目录无例程 SKIP。
- H2 例程节点 `infoSupported()=false`（`loadFunctionInfo` 返回 null）；SQLite 内置函数可查。
- 真库 DDL 里触发器/类型方言差异大，用 dabbling 专用生成器或按能力 SKIP，别用统一 DDL 硬套。
- 事件信息：生命周期矩阵只证明设计/触发/改名/克隆/删除，不覆盖信息页。`loadEventInfo` 走
  `client.selectEvent(eventParam(db,schema,name))`，树节点必须挂在 `ShellDBEventsTreeItem` 分组下、
  分组挂在库节点下；事件体必须是合法 DDL——`DO 0` 在 MySQL/MariaDB 都报语法错，复用生命周期矩阵的
  `INSERT INTO ... VALUES (...)` 即可。非 MySQL/MariaDB 方言显式 SKIP。

### 结果

```bash
mvn -o -Dtest=InfoSmokeLocalTest,ShellDBInfoArchitectureTest test  # 本地 10 PASS/0 FAIL/6 SKIP + 架构全绿
python3 /tmp/easyshell_component_env.py InfoSmokeLiveTest          # 7 方言 0 FAIL，BUILD SUCCESS
# 真库 7 方言：表/视图信息全部 PASS；函数/过程在目录有例程的方言 PASS，其余 SKIP；
# 索引 PG PASS，其余方言主键索引不回读 SKIP；事件信息 MySQL/MariaDB PASS，其余方言 SKIP
```

反向验证：①破坏 H2 覆写 `ShellH2TableTreeItem#loadTableInfo`（`if(true) return null`），`mvn clean` 后
单跑 `InfoSmokeLocalTest` 精确失败于 `info-table`（表信息不应为 null）；②破坏公共
`ShellDBEventTreeItem#loadEventInfo` 返回 null，真库单跑 `InfoSmokeLiveTest` 精确失败于
MySQL/MariaDB lane。恢复后全绿——均非空转。

补充覆盖（同阶段、未提交）：`InfoSmokeAdditionalLiveTest` 补库/触发器/序列/类型四类真库冒烟；
`InfoUiBindingTest` 用 `FXMLLoaderExt` + `initInfo(infoProvider)` 验证 10 类信息页控件真实绑定，
而非只验证 FXML 能加载。触发器目录查询要经 `ShellTriggerTarget.selectTriggers()`，
`DBTriggerSelectParam.of(db,schema,table)` 与库级作用域语义不一致。

## §24 协议层与辅助矩阵 (2026-12-13)

### JDBC 协议矩阵（九方言）

`JdbcProtocolMatrixTest` 在业务 API 之外，用真实 JDBC 驱动验证协议语义。九方言 9 场景：

| 场景 | 断言 |
| --- | --- |
| `jdbc-connect-and-metadata` | 可连库，元数据产品名/主版本可读 |
| `jdbc-transaction-rollback-commit` | 建表先提交，DML 回滚不落库、提交才落库 |
| `jdbc-savepoint-partial-rollback` | 保存点后写入回滚，前序写入保留 |
| `jdbc-batch-insert` | 25 行批量插入全部落库 |
| `jdbc-catalog-reflects-ddl` | `getTables/getColumns` 回读新建表和字段 |
| `jdbc-reserved-identifier-quoting` | 保留字表名/列名按方言引号可建表读写 |
| `jdbc-isolation-two-connections` | 双物理连接未提交可见性；SQLServer 分支用 READ_UNCOMMITTED 验证脏读 |
| `jdbc-unicode-control-roundtrip` | 中文、引号、反斜杠、换行、Tab 逐字符往返 |
| `jdbc-large-result-fetch-size` | 500 行 `fetchSize(50)` 读取不丢行、不重复、求和正确 |

方言坑与修复：

- H2 URL 去掉 `CREATE_IF_MISSING`；SQLite 建表后先提交，且自动提交连接不能 `commit()`。
- SQLServer Unicode 列用 `NVARCHAR`（`VARCHAR` 中文变 `?`）；双连接隔离场景设
  `READ_UNCOMMITTED`，否则默认锁隔离让 reader 等待 writer 提交，测试自身死锁。
- DB2 元数据回读在 catalog 版本失败后回退 `null catalog`；场景结束必须提交，
  否则 `Connection.close()` 报 `SQLCODE=-4471` 活动事务。
- PG 失败语句会把事务置 aborted，Unicode 场景改用每次唯一表名，不做不确定存在的预 DROP。
- MySQL/MariaDB 导出连接 database 为空，夹具回退契约库名并 `CREATE DATABASE IF NOT EXISTS`。

结果：本地 H2/SQLite 各 9 场景共 18 PASS；七真库方言各 9 PASS；
合计 81 PASS / 0 FAIL / 0 SKIP，8 tests / 0 failures / 0 errors，BUILD SUCCESS。
反向验证：①批量插入期望 25 改 26，本地精确失败；②Unicode 期望追加 `X`，本地精确失败。
恢复后完整矩阵再次全绿——非空转。

### 表清空 / 截断

`TableClearTruncateMatrixTest` 覆盖九方言 `clearTable/truncateTable`：清行、幂等、缺表、
截断、自增重置、截断幂等、截断缺表。本地 14 PASS/0 FAIL；七真库 8 tests/0 FAIL。
发现并修复产品缺陷：`ShellSqlServerClient.truncateTable` 原无条件
`DBCC CHECKIDENT(..., RESEED, 0)`，无 IDENTITY 表报 `does not contain an identity column`，
且 `IDENTITY(1,1)` 下一条会拿到 0。修复为先 `selectColumns` 判断自增，再用 `IDENT_SEED`
读原种子并 RESEED，附 `WITH NO_INFOMSGS`。

### 事件链 / 连接生命周期 / 驱动配置

- `DbObjectEventChainTest`：表 ADDED/ALTERED/RENAMED/DROPPED 事件均实现
  `ShellDBObjectChangedEvent` 且 `objectKind()==TABLE`；listener 必须静态强引用，
  因为 `EventSubscriber` 只持弱引用。2 tests/0 FAIL。
- `ConnectionLifecycleAndDriverConfigTest`：真 H2 client start/close 派发
  connected/closed 事件，重复 close 幂等；九方言 `drivers.json` 坐标完整。
  pom 的 provided 版本是编译锁定，runtime 下载版本允许不同。3 tests/0 FAIL。

定向联合回归（上述新增套件 + 协议矩阵之外）共 34 tests / 0 failures / 0 errors。

## §25 协议深挖与终端冒烟矩阵 (2026-12-13)

### JDBC 协议深挖（`JdbcProtocolDeepTest`，九方言 × 5 场景）

| 场景 | 断言要点 |
| --- | --- |
| `jdbc-batch-partial-failure` | 批量混入重复主键，失败必须经异常或 `EXECUTE_FAILED` 报告，之后新连接可用 |
| `jdbc-timezone-calendar-roundtrip` | UTC/东京两个 Calendar 各做一次写入-读回，毫秒值一致 |
| `jdbc-lob-json-xml-roundtrip` | >8K 文本 + 8K 二进制 + JSON + XML 逐字节往返 |
| `jdbc-query-timeout` | 方言慢查询 + `setQueryTimeout(1)` 被中断，之后连接可用 |
| `jdbc-resultset-metadata-fidelity` | 元数据列数与数值/字符类型回读 |

结果：本地 H2/SQLite 10 PASS/2 SKIP；七真库方言各 5 PASS（部分方言 query-timeout
按能力 SKIP）；8 tests / 0 FAIL / 0 ERROR，BUILD SUCCESS。

方言建模（均按驱动/引擎语义，非产品缺陷）：

- 时区：不能跨 Calendar 读同一个无时区 TIMESTAMP 再断言相等——H2 会按目标时区重解释
  「墙上时间」偏移 9 小时，SQLite 驱动忽略该参数。正确做法是同一 Calendar 写入并读回。
- MySQL/MariaDB TIMESTAMP 默认秒精度截断毫秒，DDL 用 `TIMESTAMP(3)`。
- PostgreSQL 二进制大对象是 `BYTEA` 而非 `BLOB`；DB2 主键必须显式 `NOT NULL` 否则 -542。
- query-timeout 按方言用 `SLEEP(3)`/`pg_sleep(3)`/`WAITFOR DELAY`/`SYSTEM_RANGE`/
  递归 CTE/`CONNECT BY`；SQLite 取消语义不稳定显式 SKIP。连接存活探针用元数据
  `getDatabaseProductName()`，`SELECT 1` 在 DB2/Oracle 会因缺 FROM 子句报错。

反向验证：JSON 期望值追加 `X`，本地精确失败；恢复后全绿——非空转。

### 终端冒烟（`TerminalSmokeLocalTest` / `TerminalSmokeLiveTest`）

从真实树作用域经 `ShellTerminalTargets.of(item).newTerminalPane()` 构造方言终端面板，
走真实命令处理器注册表与 `pane.eval()`。全部在 FX 线程执行。5 场景：

| 场景 | 断言要点 |
| --- | --- |
| `term-open-and-prompt` | 终端面板从树作用域构造，提示符含作用域名 |
| `term-eval-select` | `eval SELECT` 输出含真实写入值 42 |
| `term-show-tables` | `show tables;` 处理器输出含真实新建表名 |
| `term-show-databases` | 元数据命令输出非空（Oracle/达梦改用 `show schemas;`） |
| `term-use-scope` | `use` 命令报告切换成功 |

结果：本地 H2/SQLite 各 5 PASS；七真库方言各 5 PASS；合计 9 tests / 0 FAIL / 0 ERROR。
方言建模：Oracle/达梦单实例连接无可列举的「数据库」维度，`show databases` 为空，
改用 `show schemas`；两方言 manager 均已注册 `DBShowSchemasTerminalCommandHandler`。

反向验证：`eval SELECT` 期望值 42 改 999，H2/SQLite 均精确失败于 `term-eval-select`；
恢复后全绿——非空转。

含本批的全部新增套件定向联合回归共 59 tests / 0 failures / 0 errors，BUILD SUCCESS。

## §26 非 SQL 协议与终端冒烟矩阵 (2026-12-13)

真服务容器：Mongo `127.0.0.1:27017`（admin/mongo@2026）、ZK `127.0.0.1:2181`、
Redis `127.0.0.1:16379`、Valkey `127.0.0.1:16380`（后两者 ACL admin/123456，
compose 禁用 default 用户）。导出连接文件不含非 SQL 端点，测试用 -D 注入。

| 协议 | 场景 | 结果 | 关键坑 |
|---|---|---|---|
| Redis | conn-metadata/string/hash/list/set-zset/key-lifecycle/unicode-binary/pubsub-script | 8 PASS | ACL admin 用户；二进制走 byte[] 重载 |
| Valkey | 同上（无 pubsub-script） | 7 PASS | 方法面与 Redis 一致 |
| ZooKeeper | conn/node-crud/hierarchy/ephemeral-sequential/versioned-update/acl/four-letter | 6 PASS / 1 SKIP | 单机 clusterNodes/getCurrentConfig 为空不断言；四字命令白名单 SKIP |
| Mongo | conn-metadata/run-command/collection/document-crud/index/view/script-exec | 7 PASS | setType(MONGO)+setMongoAuthDatabase；db.getCollection 脚本；getIndexes 不支持 |

终端冒烟 `NoSqlTerminalSmokeTest`：真实 pane + init 真 client + eval 真命令，9 PASS。
Mongo pane 的 `eval` 是 JS 引擎，`show dbs` 须走 `findHandler`+`execute`。

反向验证：Redis GET 期望 hello→WRONG、Mongo 更新字段 2→999、Redis 终端回读值
redis-value→WRONG-VALUE，均精确失败；恢复后五类联合 33 tests / 0 FAIL，BUILD SUCCESS。
矩阵合计 37 PASS / 1 SKIP。

## §27 非 SQL 四维完整矩阵：终端/数据/查询/业务 (2026-12-13)

在 §26 协议矩阵之上，`qa/nosql/full` 补一层对标数据库完整矩阵的**四维**覆盖：
`*FullMatrixTest`（Redis/Valkey/ZK/Mongo 各一）+ `NoSqlFullSupport`。连接**模板取自真实导出
连接文件**（默认 `/Users/oyzh/Desktop/EasyShell-连接-2026-12-05.json`，`-Deasyshell.conn`
覆盖），走 `ShellDataExport.fromJSON` 反序列化，按 type 选真实连接，端点/凭据再用 -D 覆盖
到当前真服务容器；超时/字符集/类型等保留导出原值，并断言模板确实来自导出文件。

四个维度（每协议一个 CoverageMatrix，scenario 前缀标维度）：

- `terminal.*`：真实 pane（RedisTerminalPane/ValkeyTerminalPane/ZKTerminalPane/
  MongoTerminalPane）+ `init(真 client)` + `eval` 真命令，含 SET/GET、PING、ls、JS `1+1`、
  `show dbs`（走 findHandler+execute）、错误脚本标记失败、terminalName。全部 FX 线程。
- `data.*`：六大数据类型全 CRUD、键/节点生命周期、二进制+Unicode 逐字节往返、位图、
  HLL/Geo/Stream（Valkey）、GridFS 文件（Mongo）、集合 clear/rename/clone、索引 CRUD。
- `query.*`：`client.query(QueryParam)` 真实业务入口——Redis/Valkey `ShellRedisQueryParam`/
  `ShellValkeyQueryParam`（GET/SET/INCR/HSET/LRANGE，success/message/cost/result），
  ZK `ShellZKQueryParam`（create/get/set/ls/stat/delete -e，Stat 回读），
  Mongo `executeScript`/`eval`/`runCommand`/带 start+limit 的记录查询。非法命令须
  success=false 且 message 非空。
- `biz.*`：元数据（version/info/role/hostInfo）、config/slowlog/clientList/command 元数据、
  scan 游标翻页、pubsub、ACL/quota/history/forkClient、函数生命周期、GridFS 桶、
  数据库/集合 options、四字命令（白名单限制显式 SKIP）。

结果（各测试类单独与联合均 0 FAIL）：

| 测试类 | 场景数 | PASS | SKIP |
|---|---|---|---|
| RedisFullMatrixTest | 20 | 20 | 0 |
| ValkeyFullMatrixTest | 19 | 18 | 1（RedisJSON 模块未加载） |
| ZkFullMatrixTest | 17 | 16 | 1（四字命令白名单） |
| MongoFullMatrixTest | 20 | 20 | 0 |

联合：`mvn -o -Dtest=RedisFullMatrixTest,ValkeyFullMatrixTest,ZkFullMatrixTest,MongoFullMatrixTest test`
= 76 tests / 0 FAIL / 0 ERROR，矩阵 74 PASS / 2 SKIP。

### 本轮发现并修复的真实产品缺陷

1. **ZK 终端/查询 create 恒 NPE**：`ShellZKQueryParam.getACL()` 用 `List.of(...)` 返回不可变列表，
   ZooKeeper 3.10 的 `validateACL` 会调用 `aclList.contains(null)`，不可变列表对 contains(null)
   抛 NPE，导致终端/查询 create、setAcl 全部失败。修复为可变 `ArrayList`。
   同类修复：`ShellZKDataUtil.addHistory`、`ShellZKAddNodeController` 的 `List.of(acl)` 单元素 ACL。
2. **ZK `stat <path>` 命令未分发**：`ShellZKQueryParam` 已定义 `isStat()`/`getPath()`/`hasParamStat()`，
   但 `ShellZKClient.query()` 无 `isStat()` 分支，`stat <path>` 落到 "unsupported command"。
   补 `result.setResult(this.checkExists(nodePath))` 分支（区别于四字命令 stat4）。
3. **ZK 历史节点 ACL 无 WRITE/ADMIN**：`ShellZKDataUtil.addHistory` 用 rd-only ACL（perms=9）且
   cParents=true，`createParents` 用同一 ACL 建中间节点，创建叶子时无 WRITE 权限报 NoAuth。
   改为父路径用 OPEN_ACL 建、叶子用 OPEN_ACL；并清理了此前失败运行残留在服务端、
   ACL=9 的污染节点 `/_data_history`（delete 只需父节点 DELETE 权限）。

### 关键夹具要点（非产品缺陷）

- Valkey 服务端未加载 RedisJSON 模块（JSON.SET unknown command）→ 显式 SKIP，不误判。
- ZK 四字命令 conf/stat 被服务端白名单限制 → 显式 SKIP。
- `zadd/incrby/geoadd` 等返回的是**新增/变更条数**而非总数，断言按真实语义；
  `append/strlen` 按字节长度；`xadd` 的 params 不可传 null，用 `new XAddParams()`。
- query() 返回的 GET 结果是 `byte[]`，断言需按 UTF-8 解码后再比较。

### 反向验证

篡改 Redis `get` 期望 hello→WRONG、Mongo `eval(1+1)` 期望 2→999，均精确失败
（报告 `期望=WRONG 实际=hello`、`期望=999 实际=2`），恢复后联合全绿。

### 并发构建干扰提示

同一工作区若有其它进程并行执行 `mvn compile/clean`，会在测试运行中删除 `target/classes`，
导致 `NoClassDefFoundError`（ShellZKClient$1 / MongoBucketFile / ZKTerminalPane 等），
与测试逻辑无关；单独运行或构建稳定后联合运行均全绿。

## §28 文件协议矩阵：S3 / WebDAV / SFTP / SMB (2026-12-13)

`qa/file` 复用 `CoverageMatrix` + `ScenarioAssert.checkThrows`，公共层为
`FileEndpoints`（端点注册）与 `FileProtocolSupport`（连通探测、SKIP、字节工具）。
四种协议均走真实产品 client，连接信息来自导出 JSON + `-D` 覆盖，云厂商凭据不落源码。
经典案例对标 WebDAV `litmus`、ceph `s3-tests` / `minio/mint`、Samba `smbtorture`
（`RENAME`/`CASETABLE`）与 rclone `fstests`，按协议语义分别设期望值。

| 协议 | 端点 | 场景 | 结果 | 要点 |
|---|---|---|---|---|
| S3 | docker-minio / docker-rustfs / 阿里云 OSS / 腾讯云 COS / 华为云 OBS | 原 8 + zero-byte、overwrite、special-name、case-sensitive-keys、binary-transparent、nested-prefix-tree、dotfile-key | 75 PASS / 0 FAIL / 0 SKIP | 无端口 https 探测 443；COS 追加 appId 用 `bucket.getName()`；S3 键区分大小写；无真实目录，用 key 前缀模拟树 |
| WebDAV | docker Basic / docker Digest / 坚果云 | 原 6 + zero-byte、overwrite、special-name、binary-transparent、nested-tree、dotfile | 36 PASS / 0 FAIL / 0 SKIP | `litmus:put_get/put_get_utf8_segment/copy_overwrite/copy_coll` 思路；路径必须 URI 编码；坚果云拒绝删目录，子项清空后显式提示 |
| SFTP | docker SSH 127.0.0.1:2222 | 原 8 + zero-byte、overwrite、special-name、binary-transparent、nested-tree、dotfile | 14 PASS / 0 FAIL / 0 SKIP | 无头环境 `setHostKeyConfirmCallback(msg -> true)`；对标 OpenSSH `regress/sftp.sh` 多 BUFFERSIZE 逐字节比较 |
| SMB | docker Samba 127.0.0.1:2445 | 原 6 + zero-byte、overwrite、special-name、case-only-rename、binary-transparent、nested-tree、dotfile | 13 PASS / 0 FAIL / 0 SKIP | `getEndOfFile()` 才是实际大小；rename 传 share-root 相对完整路径；仅大小写改名不得产生重复条目；清理前 `closeDelayResources()` |
| UI 业务 | `FileUiBusinessMatrixTest`（纯逻辑无端点） | ui.connect-protocol、ui.connect-s3-variant、ui.s3-path-parse、ui.s3-region-key、ui.s3-prefix、ui.file-path-util、ui.file-permission-bits、ui.file-size-display、ui.file-hidden、ui.s3-retention-mode | 10 PASS / 0 FAIL / 0 SKIP | 对标 `NoSqlUiBusinessMatrixTest`；测面板背后工具/枚举/DTO，规避 FXML+MessageBox 弹窗 |

经典案例与断言口径：

- **零字节**：S3 空对象 `Content-Length=0`；WebDAV/SFTP `size=0` 且 GET 回读空字节；
  SMB 必须断言 `EndOfFile=0`，不能断言 `AllocationSize`（簇对齐可能非 0）。
- **覆盖写**：同一 key/路径连续 PUT 两次，整数覆盖为原子语义，回读必须是第二次内容，
  大小也应为第二次长度。
- **特殊字符**：`qa special+&=@,;$.bin` 覆盖空格与 URL 子定界符；WebDAV 必须做 URI
  路径编码，S3/SFTP/SMB 应逐字节保留。
- **大小写**：S3 对象键区分大小写，`CaseKey.TXT` 与 `casekey.txt` 可共存且值不同；
  SMB 默认不区分大小写，仅大小写改名（`CaseOnly.TXT` → `caseonly.txt`）只保留一个条目，
  对应 MS-FSCC `FILE_RENAME_INFORMATION` 与 Samba `CASETABLE` 回归点。
- **二进制透明**：`binaryPayload()` 覆盖 0x00..0xFF 五轮 + NUL + CR/LF + 0xFF 共 1284 字节，
  跨 4KB 缓冲区逐字节回读；对标 litmus `put_get` 的 `memcmp`、OpenSSH `sftp.sh`
  的 `BUFFERSIZE=5/1000/32000/64000`、smbtorture `RW1/RW2/RW3`。
- **嵌套目录树**：逐层 createDir 后深层文件回读与 lsFile 列举；S3 无真实目录用 key 前缀
  `nested-prefix-tree`；对标 litmus `copy_coll` 与 smbtorture `DIR1/DIR2`。
- **点开头文件**：`.hidden-config` 上传回读并出现在 lsFile；OpenSSH regress 对该项
  明确为缺口（`sftp-cmds.sh` 未测 dotfiles），此处自建补齐。

联合命令：
`mvn -o -Dtest=S3ProtocolMatrixTest,WebdavProtocolMatrixTest,SftpProtocolMatrixTest,SmbProtocolMatrixTest,FileUiBusinessMatrixTest test`
= 17 tests / 0 FAIL，矩阵 **148 PASS / 0 FAIL / 0 SKIP**（S3 75、WebDAV 36、SFTP 14、SMB 13、UI 10）。

本轮产品修复：

1. `ShellSMBFile.getFileSize()`：`getAllocationSize()` → `getEndOfFile()`。
2. `ShellSMBClient.rename()`：裸 `newName` → 同父目录完整 `newPath`。
3. `ShellWebdavClient.put()`：本地流缓冲成 `byte[]`，`put1`/`put2` 各用新流；
   `put2` 异常识别补 `"non-repeatable"`。
4. `ShellWebdavClient.getFullFilePath/getFullDirPath()`：用
   `new URI(null, null, url, null).toASCIIString()` 编码路径，修复含空格文件名
   被 Sardine 拒绝（`Illegal character in path`）。

反向验证三轮都精确失败：第一轮 WebDAV 回读期望改错、SMB 大小 `+1`；
第二轮 WebDAV 特殊字符回读期望改错、SMB 大小写改名条目数 `1→2`；
第三轮 UI 权限位整数 `755→999`（期望=999 实际=755）、SMB 二进制大小
`binary.length+1`（期望=1285 实际=1284）。恢复后联合全绿。

## §28 非 SQL 经典案例矩阵：业界一致性套件边界用例 (2026-12-13)

对标网上经典一致性套件，把可在产品客户端 API 上复现的边界用例沉淀成
`qa/nosql/full/NoSqlClassicCaseMatrixTest`，用真服务验证精确语义。

### 案例来源与场景表

| 场景 | 协议 | 经典来源 | 验证点 |
|---|---|---|---|
| redis.empty-vs-nil | Redis | 官方 Tcl `string.tcl` | `$0` 空串 ≠ `$-1` nil；SET ""→GET ""，缺失键→null |
| redis.setnx | Redis | 官方 SETNX target key | 不存在=1、已存在=0 且不覆盖原值 |
| redis.binary-safe | Redis | 官方 binary-safe | 值含 `*3\r\n$3\r\nSET` 伪协议文本+CRLF+NUL+0xFF 逐字节往返 |
| redis.wrongtype | Redis | 官方错误码断言 | string 键 HGET → `getMessage()` 含 WRONGTYPE |
| valkey.empty-vs-nil/setnx/wrongtype | Valkey | Redis 协议兼容 | 同族经典用例 |
| zk.node-exists | ZK | `ZooKeeperTestClient` | 重复 create 精确 `NodeExistsException`，不改数据 |
| zk.not-empty | ZK | 官方 delete 非空 | 删非空父精确 `NotEmptyException`，父仍在 |
| zk.ephemeral-no-children | ZK | 官方 `NOCHILDRENFOREPHEMERALS` | 临时节点建子精确异常 |
| zk.null-data | ZK | 官方 `NullDataTest` | `create(null)`/`create(empty)` 读回零长度不 NPE |
| zk.getchildren-consistency | ZK | 官方 `GetChildren2Test` | 多次 getChildren 一致，cversion=子节点数 |
| mongo.auto-id | Mongo | CRUD spec test 16 | insert 未指定 `_id` 自动生成 |
| mongo.duplicate-key | Mongo | CRUD spec | 重复 `_id` → E11000 且不新增文档 |
| mongo.unicode-4byte | Mongo | Unicode 边界 | emoji/CJK扩展B(U+20000)/RTL/零宽逐字符往返 |
| mongo.nul-dbname | Mongo | CRUD spec test 17 | 含 NUL 库名报错或拒绝，不静默截断 |

### 结果

16 场景 **16 PASS / 0 FAIL / 0 SKIP**。联合五类矩阵
`mvn -o -Dtest=RedisFullMatrixTest,ValkeyFullMatrixTest,ZkFullMatrixTest,MongoFullMatrixTest,NoSqlClassicCaseMatrixTest test`
= **92 tests / 0 FAIL / 0 ERROR**，矩阵合计 90 PASS / 2 SKIP。

### 夹具要点

- Redis/Valkey SETNX、WRONGTYPE 走 `client.query(QueryParam)` 执行原生命令；
  SETNX 结果取 `((Number)getResult()).longValue()`，WRONGTYPE 断言
  `getMessage().toUpperCase().contains("WRONGTYPE")`。
- Mongo duplicate-key / NUL 库名的堆栈（E11000 / IllegalArgumentException）是
  **预期异常路径**，由 `ScenarioAssert.checkThrows` 正确捕获记 PASS，不是真失败；
  排查时勿误判为产品缺陷。
- 本批未发现产品缺陷：空串语义、SETNX、二进制安全、ZK 精确错误码、Mongo `_id`
  生成与重复键均由产品正确实现。

### 反向验证

篡改 Redis 空串期望值 `""→WRONG-SENTINEL`、SETNX 首次返回 `1→999`，
两场景精确失败并显示 `期望=WRONG-SENTINEL 实际=`、`期望=999 实际=1`，
恢复后 16 PASS 全绿——证明案例非空转。

## §29 非 SQL UI 业务矩阵：UI 面板背后的实际业务逻辑 (2026-12-13)

`qa/nosql/full/NoSqlUiBusinessMatrixTest` 补齐非 SQL 测试的 UI 业务缺口。
四维矩阵只覆盖 Client/终端；增删改 dialog controller（`ShellZKAddNodeController`、
`ShellRedisKeyAddController` 等）强依赖 FXML 控件注入 + `MessageBox` 弹窗，
无头驱动容易卡在模态窗。因此本矩阵改测 UI 面板**真正调用的纯业务工具与 DTO**，
稳定可复现、能精确反向验证。

### 场景表

| 场景 | 协议 | UI 业务来源 | 验证点 |
|---|---|---|---|
| zk.ui.acl-perm-bits | ZK | 权限面板复选框 | 31↔adcwr 双向、大小写、非法字符抛错 |
| zk.ui.acl-parse-roundtrip | ZK | ACL 输入串 | world/digest/ip 解析与 toAclStr 往返 |
| zk.ui.acl-dto-flags | ZK | ACL 展示 | ShellZKACL 的 isWorld/isDigest/hasXxxPerm/digestUser |
| zk.ui.acl-check-ip | ZK | IP 权限输入 | 合法 IPv4/CIDR 通过、非法抛错 |
| zk.ui.query-acl-mutable | ZK | 终端 create/setAcl | getACL 返回可变 List（ZK 3.10 contains(null) NPE 修复） |
| zk.ui.acl-live-create | ZK | ACL 应用 | 真服务 create→getACL 回读 rw 权限位=3 |
| redis.ui.command-meta | Redis | 命令补全 | getCommand 大小写不敏感、未知命令 null/空串 |
| redis.ui.dbinfo-parse | Redis | 服务器信息页 | db 索引/keys/expires/avg_ttl 解析 |
| valkey.ui.command-meta/…dbinfo-parse | Valkey | 同族面板 | 命令元数据与 DB 信息解析 |
| mongo.ui.value-type | Mongo | 记录页字段类型 | int/long/double/string/boolean/list/object/objectid/binary + isPrimaryType |
| mongo.ui.collection-bucket | Mongo | 集合树 | isCollection/isBucket（.files/.chunks/system.） |
| mongo.ui.id-value | Mongo | 记录展示 | ObjectId→十六进制、null、字符串原样 |

### 结果

13 场景 **13 PASS / 0 FAIL / 0 SKIP**。联合六类矩阵
`mvn -o -Dtest=RedisFullMatrixTest,ValkeyFullMatrixTest,ZkFullMatrixTest,MongoFullMatrixTest,NoSqlClassicCaseMatrixTest,NoSqlUiBusinessMatrixTest test`
= **105 tests / 0 FAIL / 0 ERROR**，矩阵合计 103 PASS / 2 SKIP。

### 夹具要点

- `toPermStr` 按位序输出 `adcwr`（a=16,d=8,c=4,w=2,r=1），不是输入顺序；
  `toAclStr` 输出 `scheme:id:permstr`，断言往返要按该规范化形式。
- `ShellZKQueryParam.getACL()` 可变列表是本轮 ZK 3.10 修复点，用 `contains(null)`
  不抛 + 可 `add` 验证；真服务 create 走同一可变列表回读。
- Mongo 类型判定需 `getType`/`isPrimaryType` 配合：string 非 primary，object 是 primary。

### 反向验证

篡改 ACL 权限位 `31→999`、Mongo 类型 `objectid→WRONG-TYPE`，
两场景精确失败并显示 `期望=999 实际=31` / `期望=WRONG-TYPE 实际=objectid`，
恢复后 13 PASS 全绿。本批未发现产品缺陷，UI 业务逻辑均正确实现。

## §30 终端真服务与 UI 业务矩阵 (2026-12-13)

`qa/term` 原有 `TerminalProtocolMatrixTest` 为协议适配层逻辑校验，6 协议 × 10 场景
= 68 PASS / 0 FAIL / 34 SKIP（SKIP 为协议能力不支持，显式记录）。本轮新增真服务与 UI 两层：

| 矩阵 | 端点/范围 | 场景 | 结果 | 要点 |
|---|---|---|---|---|
| `TerminalRealMatrixTest` | docker SSH `qa-sftp` 127.0.0.1:2222 root/123456 | conn、auth-failure、exec-bytes、exec-utf8、exec-large、exec-exit、term-negotiate、osc-workdir、resize、prompt-paste、reconnect | 11 PASS / 0 FAIL / 0 SKIP | 真实 ShellSSHClient exec+pty；`-Dterm.ssh.host/user/password` 可覆盖 |
| `TerminalUiBusinessMatrixTest` | 纯逻辑无端点 | term-protocol、term-config、osc-cwd、osc-recovery、prompt-workdir、command-quote、path-injection、server-info、term-connect-config | 9 PASS / 0 FAIL / 0 SKIP | 对标 NoSqlUiBusinessMatrixTest；面板背后工具/DTO/解析器 |

经典案例口径：xterm ctlseqs 的 OSC 7/9 与 BEL/ST 终止、esctest 的异常序列恢复、
OpenSSH regress 的 connect/exit-status/rekey/envpass、libssh2 `test_read.c` 大块分块读取、
tmux regress 的 SIGWINCH 尺寸与 UTF-8 宽字符、主流 shell 提示符形态。

关键坑：

- **认证失败必须禁弹窗**：测试客户端统一 `client.setVerifyFailureCallback(c -> null)`。
  产品默认 `verifyFailureCallback = ShellSSHUtil::onVerifyFailure`，错误密码时
  `FXUtil.runWait(ShellViewFactory.sshAuth(...))` 弹模态认证窗同步等待，阻塞无头流程；
  之前挂住十几分钟被误判为"toolkit 非守护线程"，真相是认证弹窗——启动 toolkit 只是让
  弹窗能真正弹出、暴露了阻塞。禁用回调后错误密码立即抛异常，12 秒稳定退出。
  真服务矩阵也不在 `@BeforeClass` 启动 toolkit（纯 SSH 会话无 FX 控件），心跳
  `Toolkit not initialized` 日志无害。
- `setPtySize` 有防抖，resize 断言前 sleep ~600ms，远端 `stty size` 才反映新尺寸。
- 产品语义（反向验证确认，非 bug）：Windows 路径统一 `/C:/...`；PATH 注入中单引号安全双写、
  仅 NUL/CR/LF 触发回退；无提示符纯文本 `resolveWorkerDir` 返回 null。

联合命令：
`mvn -o -Dtest=TerminalRealMatrixTest,TerminalUiBusinessMatrixTest test`
= **20 tests / 0 FAIL**（12 秒稳定退出）。`TerminalProtocolMatrixTest` 单跑即可，
勿加入联合命令——它启动 FX toolkit，非守护线程会让 JVM 测试后不退出。
反向验证两处精确失败：UI 超时默认 `5→999`（期望=999 实际=5）、
真服务 CRLF 回读追加 `-X`（Base64 期望=QQ0KQgpDLVg= 实际=QQ0KQgpD），恢复后全绿。
本轮未发现产品缺陷。

## §31 DB2 索引方式能力修复与矩阵 (2026-12-13)

用户报告：DB2 表设计页索引方式选 BITMAP/FUNCTION 后回显都是 BTREE。

### 根因

通用 `DBIndexMethodComboBox` 的 `switch(dialect)` 把 `ORACLE, DB2` 归为一组，
给出 `BTREE/BITMAP/FUNCTION`（`$SwitchMap` 中 DB2→case4）。但 DB2 LUW 的
`CREATE INDEX` 只支持普通索引与 CLUSTER 聚簇索引；块索引（INDEXTYPE=BLOK）
由 `ORGANIZE BY DIMENSIONS` 自动生成，无 BITMAP/FUNCTION。用户选 BITMAP/FUNCTION 后：
DDL 生成 `indexTypePrefix`/`buildCreateIndexSql` 只认 CLUS 把该值忽略→建成普通索引；
重载时 `Db2Index.type()` 对非 CLUS/BLOK 一律映射 BTREE→回显 BTREE。属能力建模缺失型 bug。

### 修复

- `ShellDBIndexBase.methodItems()` 新增可覆写钩子（默认 null=沿用控件内置项）；
  `getMethodControl()` 用它 `getItems().clear()` + `addItems()` 重设选项。
- `Db2Index.methodItems()` 覆写为 `["", "BTREE", "CLUS"]`。
- 不动通用 fx-db 控件，Oracle/其它方言行为零影响。

### 矩阵

`src/test/java/cn/oyzh/easyshell/db2/Db2IndexMethodMatrixTest`（同包以访问 package-private
的 `ShellDb2Helper.buildCreateIndexSql`），5 场景 5 PASS / 0 FAIL：

| 场景 | 验证 |
|---|---|
| ui.method-options | 下拉恰好 `["", "BTREE", "CLUS"]`，无 BITMAP/FUNCTION |
| ui.method-binds-model | 选 CLUS 后 `index.getMethod()=CLUS`（真控件 FX 线程驱动） |
| ui.oracle-unchanged | Oracle 下拉仍含 BITMAP/FUNCTION（反向证明修复仅针对 DB2） |
| catalog.type-mapping | REG→BTREE / CLUS→CLUS / BLOK→BLOK / CLUSTER→CLUS 且 unique |
| ddl.create-index-type | BTREE 无 CLUSTER、CLUS 带 CLUSTER、强设 BITMAP 降级普通索引 |

反向验证：把 `Db2Index.methodItems()` 退回 `null`（bug 态）后 `ui.method-options`
精确失败 `expected:<[, BTREE, CLUS]> but was:<[, BTREE, BITMAP, FUNCTION]>`，
恢复后 5 PASS 全绿——证明矩阵真实捕获该 bug，非空转。

### 环境注

本地 fx-db 1.3.8 jar 曾落后于 fx-base 源码，致 easyshell 全量编译在
`AbstractJdbcLLMTools` 的 `DBClient.databaseNames()` 报错（与本修复无关）；
`mvn -o -pl fx-db -am -DskipTests install`（在 fx-base 工程）后恢复。
既存腐化测试 `DBIndexUniquePropertyTest` 两例读旧路径
`src/main/java/cn/oyzh/easyshell/fx/db/table/DBIndexMethodComboBox.java` 报
NoSuchFileException，类已迁出 easyshell，与本修复无关，未纳入本次回归判定。

## §31b DB2 聚簇索引 CLUSTER 关键字位置 bug (2026-12-13)

用户报告：表设计保存报 `SQLCODE=-104, SQLSTATE=42601, SQLERRMC=INDEX;CREATE CLUSTER ;JOIN`，
日志 SQL 是 `CREATE CLUSTER INDEX "DEMO"."index_1eb3d1" ON "DEMO"."t1" ("a")`。真 bug。

### 根因

DB2 LUW 聚簇索引语法为 `CREATE [UNIQUE] INDEX ... (cols) CLUSTER`——CLUSTER 是**列列表之后的
索引选项**，不是 CREATE 前缀。三处生成代码把 CLUSTER 当前缀拼成非法的 `CREATE CLUSTER INDEX`：

| 生成点 | 路径 |
|---|---|
| `Db2TableCreateSqlGenerator.indexTypePrefix()` | 建表索引 |
| `Db2TableAlertSqlGenerator.addCreateIndexSql()` | 表设计保存 alterTable（用户报错路径） |
| `ShellDb2Helper.buildCreateIndexSql()` | catalog 兜底 |

真库（easyshell-db2 / DB2 11.5.8）验证：`CREATE CLUSTER INDEX` 报 SQL0104N/-104
（"unexpected token INDEX following CREATE CLUSTER, expected JOIN"）；
`CREATE INDEX ... (a) CLUSTER` 成功、`INDEXTYPE=CLUS`；唯一+聚簇组合同样成功；
一张表第二个 CLUSTER 索引报 SQL0623N（能力约束，非 bug）。

### 修复

前缀只保留 UNIQUE；新增 `Db2TableCreateSqlGenerator.indexTypeSuffix(DBIndex)` 返回列后的
`" CLUSTER"`；三个生成点在右括号后追加后缀。旧前缀代码保留为注释+取代说明。

### 矩阵

- `db2/Db2IndexMethodMatrixTest`：修正原 `ddl.create-index-type`——它把错误格式
  `CREATE CLUSTER INDEX` 断言成正确，是测试自身 bug；改为断言 `CREATE INDEX` + 列后
  `("A") CLUSTER`。新增 `ddl.cluster-suffix-position`（建表生成器：普通/唯一+聚簇、
  BTREE 不带 CLUSTER）、`ddl.cluster-alert-path`（alterTable 报错路径）。共 7 PASS / 0 FAIL。
- `db2/Db2ClusterIndexDdlLiveTest`（新增真库矩阵，3 PASS / 0 FAIL）：
  `live.cluster-suffix` / `live.unique-cluster` 经产品 `executeSql` 真库执行成功且 catalog
  原始 `INDEXTYPE=CLUS`；`live.old-syntax-rejected` 反向证明旧语法精确报 -104。
  catalog 查询走原始 `SYSCAT.INDEXES.INDEXTYPE`，不经 `selectIndexes` 的
  `CLUS→CLUSTERED` 映射层（该层 `Db2Index.type()` 不认 CLUSTERED 会回退 BTREE，属另一既有行为）。

反向验证双重：① `indexTypePrefix` 临时恢复 CLUSTER 前缀 → 两个 DDL 场景精确 FAIL；
② `buildCreateIndexSql` 列后 CLUSTER 临时去掉 → 两个真库场景精确 FAIL；恢复后三联合类 0 FAIL。

## §32 DB2 触发器列引用保真调查与矩阵 (2026-12-13)

用户报告：表设计保存重建触发器时报错
`SQLCODE=-206, SQLSTATE=42703, SQLERRMC=a2`，日志 CREATE TRIGGER 的 body 是
`BEGIN ATOMIC insert into "t1"("a2") values('a'); END`。

### 调查结论：不是产品 bug

真库 `docker exec easyshell-db2` 查 `SYSCAT.TRIGGERS.TEXT`：
`trigger_ca543_c` 的定义是 `insert into "t1"("a") values('a')`（列名 a，合法）；
`t1` 列是 `id,a,b,ab,c,d1`（有 a、无 a2）。产品 API（`ShellDb2Client.selectTriggers(full)`）
真库加载 definition 原样含 `("a")`，`buildTriggerDdl` 生成保持 `("a")`。
全链路证据：

| 环节 | 是否改写列引用 | 证据 |
|---|---|---|
| catalog `SYSCAT.TRIGGERS.TEXT` | 否 | TEXT = `("a")` |
| `ShellDb2Client.selectTriggers` + `fixTiggerDefinition` | 否 | API 回读 `("a")` |
| `copyTrigger`（fx-db）→ UI 表设计 | 否 | 原样复制 definition |
| `Db2TableAlertSqlGenerator.triggerHandle` | 否 | 直接用 `trigger.getDefinition()` |
| `ShellDb2Helper.buildTriggerDdl` / `normalizeDb2TriggerBody` | 否 | 只做 BEGIN/END 与 NEW/OLD 别名替换 |
| 列改名 `columnHandle` | 否 | 只生成 `RENAME COLUMN`，不触碰 trigger body |

根因：提交到生成器的 definition 内容含 a2（编辑器里把跨表列引用改成 a2），
但被引用的 t1 表并无 a2 列 → DB2 正确拒绝。

### 矩阵 `qa/db2/Db2TriggerColumnRefMatrixTest`（真库，4 PASS）

用独立夹具 `QA_DB2_CREF_SRC`(有 a 列)/`QA_DB2_CREF_EVT`，不污染既有 t1/t2。
场景：catalog 回读保持 `("a")`、DDL 生成保持 `("a")`、合法列引用真库执行且触发生效、
反向把列引用改成不存在的 a2 后 DB2 精确报 `-206` 且不落成触发器。
反向验证：篡改 `ddl-keeps-ref` 期望为 sentinel 后精确失败，恢复全绿。
定向回归（含 `Db2IndexMethodMatrixTest`/`Db2DdlSyntaxTest`）35 tests / 0 FAIL。

### 环境注

DB2 真服务容器 `easyshell-db2`（127.0.0.1:15000，库 TESTDB，schema DEMO，
用户 db2inst1/密码 easyshell，可由 `-Ddb2.host/port/user/password/database/schema` 覆盖），
驱动 `~/.easyshell_dev/drivers/db2-jcc-remote-12.1.5.0`。

## §33 DB2 外键 RESTRICT 策略退化修复与矩阵 (2026-12-13)

用户报告：DB2 表设计把外键"删除时"策略改为 RESTRICT 后，重新打开回显变成 NO ACTION。

### 真库探针：是产品 bug

`ON DELETE RESTRICT` 在 DB2 LUW 的 `SYSCAT.REFERENCES.DELETERULE` 存为 `R`，默认不写子句的
`NO ACTION` 存为 `A`；`ON UPDATE RESTRICT` 的 `UPDATERULE` 同样存 `R`。两者被 DB2 明确区分，
因此回显退化是产品缺陷，不是能力限制。UI 下拉层也是对的：DB2 删除下拉给
CASCADE/NO ACTION/RESTRICT/SET NULL，更新下拉给 NO ACTION/RESTRICT（`DBForeignKey*PolicyComboBox`）。

### 根因与修复

三条 DDL 生成路径把 RESTRICT 并入默认 NO ACTION 一起吞掉，不输出 `ON DELETE/UPDATE` 子句，
DB2 便按默认建成 NO ACTION，catalog 回读 A、界面回显 NO ACTION：

| 路径 | 文件 | 修复 |
|---|---|---|
| 建表 | `Db2TableCreateSqlGenerator.deletePolicy()/updatePolicy()` | RESTRICT 显式输出，只省略 NO ACTION；补 `updatePolicy()` 并接入 `foreignKeyHandle` |
| 改表 | `Db2TableAlertSqlGenerator.foreignKeyHandle` | 拼接 `deletePolicy()` + `updatePolicy()` |
| 重命名重建外键 | `ShellDb2Client.buildRenameForeignKeySql` | 只省略 NO ACTION，RESTRICT 显式输出 |
| SHOW CREATE 回读 | `ShellDb2Helper.readForeignKeyConstraints` | 除 CASCADE/SET NULL 外，按 catalog 规则输出全部非默认策略（含 RESTRICT） |

### 矩阵 `db2/Db2ForeignKeyDeletePolicyMatrixTest`（真库 9 PASS）

场景：ddl.create-restrict / ddl.alert-restrict / ddl.rename-rebuild /
ddl.noaction-omitted / ddl.cascade-setnull / ui.delete-options / ui.update-options /
live.catalog-roundtrip / live.noaction-roundtrip。真库场景验证 catalog 原始码 R/A 与
`selectForeignKeys` 回读策略，并用真实删除验证 RESTRICT 拒绝被引用父行的删除行为。
夹具 schema `ESDB2FKPOLICY`，表 `QA_FK_PARENT`/`QA_FK_CHILD`，用独立 schema 不污染 DEMO。

### 反向验证

把 `deletePolicy()/updatePolicy()` 临时改回"吞 RESTRICT"后：`ddl.create-restrict`、
`ddl.alert-restrict`、`live.catalog-roundtrip` 三处精确失败，真库报
`catalog DELETERULE 应为 R expected:<[R]> but was:<[A]>`；独立的 rename/ui/noaction/cascade
场景仍 PASS。恢复后 9 PASS 全绿。定向回归：`Db2TableDesignClientIntegrationTest` 9 tests / 0 FAIL、
`Db2IndexMethodMatrixTest` 5 tests / 0 FAIL。未提交。

## §34 DB2 视图可更新性误判与无主键警告矩阵 (2026-12-13)

用户报告：db2-docker 下打开 V_EMP_DEPT 记录页， EMP_ID 明明来自有主键的 EMP 表，
工具栏却显示"缺少主键"警告（红三角），并暴露编辑按钮。

### 真库事实：是产品 bug

`SYSCAT.VIEWS.READONLY`：V_EMP_DEPT=`Y`（只读，VIEWDEP 依赖 EMP+DEPT 两张基表），
v1=`N`（可更新，依赖单表 COMPLEX_TYPES）。EMP 表主键是 EMP_ID（KEYCOLUSE TYPE=P）。
关联视图无法用单一基表主键精确定位记录，DB2 判定其只读，产品不应显示无主键警告：
`ShellRecordUtil.shouldWarnMissingPrimaryKey(editable, columns)` 的设计本意就是只读目标不告警。

### 根因与修复

`ShellDb2Client.selectView`（1974 行附近）与 `selectViews`（2049 行附近）在
`entry.isFull()=false` 分支无条件 `view.setUpdatable(true)`。而视图树节点列表走
`ShellDBViewsTreeItem.selectItems() → selectViewsSimple()` → `selectViews(full=false)`，
事件 `ShellDBViewOpenEvent.data()` 直接是该树节点对象，记录页 `ShellRecordTargets.of(item)`
取其 `isUpdatable()` → editable=true → `missPrimaryKey` 误报。对比：达梦/PG 的 SQL 直接查
READONLY 列，full=false 也正确；MySQL 视图补主键仅覆盖单表投影（`MysqlViewPrimaryKeyLiveTest`）。

| 文件 | 修复 |
|---|---|
| `ShellDb2Client.selectView` | SELECT 增 `V.READONLY AS "READONLY"`，结果里 `blankToDefault(trim(readOnly),"Y")` 设 updatable，去掉无条件 true |
| `ShellDb2Client.selectViews` | 同上，列表加载也读取真实 READONLY |

full=true 的 `getViewReadOnly` 二次核对保留。修复后只读视图 editable=false，
`doReload()` 里警告与编辑按钮都不显示；单表可更新视图仍 editable=true 并由
`initViewDerivedMetadata` 补回基表主键，不告警。

### 矩阵 `db2/Db2ViewUpdatableMatrixTest`（真库 6 PASS）

场景：catalog-readonly（真值基准）、readonly-join-updatable（核心修复点，full=false 只读视图不可编辑）、
readonly-join-no-warning、simple-view-updatable（反向对照，防止过度修复）、simple-view-pk（补主键不告警）、
updatable-no-pk-warns（可更新无主键仍告警，证明警告逻辑未被破坏）。
夹具：既有 V_EMP_DEPT/v1 + 独立 `QA_DB2_VU_T`/`QA_DB2_VU_NOPK`（可更新无主键视图），测试后清理。

### 反向验证

把 `selectViews` 的 `setUpdatable(!equalsIgnoreCase("Y", readOnly))` 临时改回 `setUpdatable(true)`：
`readonly-join-updatable` 精确失败（`READONLY='Y' 的关联视图不应可编辑`），其余场景仍 PASS，
恢复后 6 PASS 全绿。定向回归 25 tests / 0 FAIL（含 ShellDBRecordFxmlTest、H2RecordUiSmokeTest、
Db2TriggerColumnRefMatrixTest、Db2IndexMethodMatrixTest）。未提交。

## §35 达梦 DDL 隐式提交下约束丢失修复与矩阵 (2026-12-13)

用户报告："一旦 SQL 语句异常或者不符合预期的数据，就会导致外键、触发器、索引丢失"。

### 根因（真库证据链）

达梦 DDL 隐式提交、`alertTable` 的 `rollback()` 无法回滚已执行的 DROP。产品对检查约束
（临时名先建后删）与触发器（CREATE OR REPLACE）已做防护，但索引是「先 DROP 旧 → CREATE 新」、
外键是「先 DROP 旧 → ADD 新」。真库探针确认：

| 场景 | 前置 | 失败原因 | 修复前 after | 修复后 after |
|---|---|---|---|---|
| 唯一索引改，重复数据 | IDX 存在 | 违反唯一性约束 | 索引丢失 | IDX 保留 |
| 外键改引用列，孤立值 | FK 存在 | 违反引用约束 | FK 丢失 | FK 保留 |
| 检查约束改，不符数据 | CHK 存在 | 违反CHECK | CHK 保留 | CHK 保留（对照）|
| 触发器编译失败 | TRG 存在 | 语法错误 | TRG 保留 | TRG 保留（对照）|

### 达梦 DDL 语义（真机验证，修复依据）

- `CREATE OR REPLACE INDEX`：失败时旧索引完好、成功时原子替换；改列生效（A→B）。
- `ALTER TABLE ADD CONSTRAINT` **同名会冲突失败**（即使数据合法）。
- 临时名 ADD 外键：**同列会自动移除旧外键**（真机），**不同列则两者共存**。
- `ALTER TABLE RENAME CONSTRAINT temp TO target` 可用（与检查约束一致）。

### 修复（DamengTableAlertSqlGenerator）

- 索引 changed：`CREATE OR REPLACE INDEX` 原子替换，去掉前置 DROP；仅真正删除才 DROP；
  改名场景先 REPLACE 新名、成功后 DROP 旧名。
- 外键 changed：改为「临时名 `name__EASYSHELL_VERIFY` ADD（数据校验）→ 不同列则 DROP 旧名
  → RENAME 临时名到目标名」。同列 ADD 已自动移除旧名故跳过 DROP；失败发生在 ADD（DROP 之前），
  旧外键完好。新增/删除路径不变。

### 矩阵 `dameng/DamengConstraintLossMatrixTest`（真库 13 PASS）

DDL 静态：index-replace / index-rename / index-delete / fk-verify / fk-diffcol / fk-samecol。
真库失败路径：index-failure / fk-failure / check-failure / trigger-failure（含两个对照组）。
真库正常路径：index-success / fk-success / fk-policy-success。独立 schema
`EASYSHELL_DAMENG_LOSS_MATRIX`，不污染用户库。

### 反向验证

把生成器回退到「先 DROP 后建」后 6 处精确失败：ddl.index-replace / ddl.index-rename /
ddl.fk-verify / ddl.fk-samecol / live.index-failure（报旧索引 `INDEX33596619` 丢失）/
live.fk-failure；对照组与正常路径仍 PASS。恢复后 13 PASS 全绿。定向回归：
DamengCheckAlterSqlTest 5、DamengGeneratedColumnIntegrationTest 2、
DamengTemporalTypeBridgeIntegrationTest 3、DamengAutoIncrementAlterIntegrationTest 1，均 0 FAIL。

## §36 DB2 例程安全性回显丢失：能力暴露 bug 与矩阵 (2026-12-13)

### 现象与定性

用户截图：DB2 函数设计页「高级」页签的「安全性」下拉框，选 DEFINER 或 CURRENT_USER 后保存，
再次打开两项回显都丢失。**是产品 bug**：界面提供了引擎不支持的设置项，
不是「DDL 写入成功但目录回读丢失」的普通持久化缺陷。

### 真库事实（DB2 LUW 11.5.8.0 / SQL110580）

- `CREATE FUNCTION ... LANGUAGE SQL AUTHID DEFINER|CURRENT_USER ...` → SQLCODE=-104 / SQLSTATE=42601。
- `CREATE FUNCTION ... LANGUAGE SQL SQL SECURITY DEFINER|INVOKER ...` → 同样 -104 / 42601。
- `SYSCAT.ROUTINES` 只有与行/列访问控制相关的 `SECURE`，无 `SECURITY_TYPE` 列；
  `SELECT COUNT(*) ... SYSCAT.COLUMNS WHERE TABNAME='ROUTINES' AND COLNAME='SECURITY_TYPE'` 为 0。
- IBM CREATE PROCEDURE (SQL) 文档所列子句中也无 SQL SECURITY / DEFINER / INVOKER。
  网络资料曾提到 11.5.7+ 可能支持，真库与官方文档均否定，以真库为准。

### 根因链路（四段全部印证）

1. UI：`DBSecurityTypeComboBox` 把 `DAMENG, DB2, ORACLE` 归为一组提供
   `"" / DEFINER / CURRENT_USER`，DB2 函数与过程高级面板均暴露该控件。
2. 模型：控制器 `init` 回填旧值、`apply` 调用 `routine.setSecurityType(...)`，
   选择只进入临时 `DBRoutineSchema`。
3. DDL：`Db2FunctionCreateSqlGenerator` / `Db2FunctionAlertSqlGenerator` 把 securityType
   传给 `ShellDb2Helper.buildRoutineDdl`，后者仅为兼容签名接收并明确忽略，
   不输出 `AUTHID` / `SQL SECURITY`，所以保存不会报错，但值不会进库。
4. 目录：`ShellDb2Client.selectFunction` 的 SELECT 硬编码 `NULL AS "SECURITY_TYPE"`；
   旧 `parseSecurityType(createDefinition)` 只识别 Oracle `AUTHID/BEQUEATH` 文本，
   DB2 的 DDL 不含这些词，回退解析必然返回 null → 回显为空。

### 修复（不删旧代码，整段注释保留）

- `src/main/resources/tabs/db2/function/shellDb2FunctionAdvanced.fxml`、
  `src/main/resources/tabs/db2/procedure/shellDb2ProcedureAdvanced.fxml`：
  注释 `DBSecurityTypeComboBox` import 与整个「安全性」FXHBox，文件头写明 -104 实测结论。
- `ShellDb2FunctionAdvancedController` / `ShellDb2ProcedureAdvancedController`：
  去掉 `securityType` 字段、init/select、apply 写回及监听器绑定，旧语句以 `// 【已取代】` 保留。
- `ShellDb2Client`：注释 `parseSecurityType` 回退调用与方法本体，保留 `setSecurityType(null)` 兼容。
- 与 DB2 视图设计页（`shellDb2ViewDesignTab.fxml`）既有处理范式一致；
  Oracle 等真正支持该子句的方言不受影响。

### 矩阵 `db2/Db2RoutineSecurityMatrixTest`（真库 9 PASS）

| 场景 | 覆盖 |
| --- | --- |
| ui.function-no-security | 函数高级 FXML 与控制器无活跃安全性控件 |
| ui.procedure-no-security | 过程高级 FXML 与控制器无活跃安全性控件 |
| ui.oracle-retains-security | 反向对照：Oracle 高级面板仍保留控件 |
| controller.no-security-writeback | 两个控制器 apply 均不调用 setSecurityType |
| ddl.create-no-clause | create 路径 4 种 security 值均不生成 AUTHID / SQL SECURITY |
| ddl.alert-no-clause | alert 路径函数/过程均不生成非法子句 |
| engine.rejects-authid | 真库拒绝 AUTHID DEFINER / CURRENT_USER |
| engine.rejects-sql-security | 真库拒绝 SQL SECURITY DEFINER / INVOKER |
| catalog.no-security-column | SYSCAT.ROUTINES 无 SECURITY_TYPE 列 |

结果：`TOTAL: 9 PASS, 0 FAIL, 0 SKIP`。UI/控制器/DDL 场景离线可跑，真库场景探测端口不可达时 SKIP。

### 反向验证

临时恢复函数 FXML 的活跃 `DBSecurityTypeComboBox` import 与控制器中的
`routine.setSecurityType("DEFINER")`，矩阵变为 7 PASS / 2 FAIL，精确报：

- `ui.function-no-security` → “函数高级面板不应有 DBSecurityTypeComboBox（DB2 无 SQL SECURITY/AUTHID）”
- `controller.no-security-writeback` → “tabs/db2/function/ShellDb2FunctionAdvancedController.java 不应再调用 setSecurityType”

恢复修改后再次全绿。定向回归：`mvn -o -Dtest=ShellDBRoutineDesignUiTest,Db2FxmlStructureTest,Db2RoutineSecurityMatrixTest,Db2DdlSyntaxTest test`
→ 50 tests / 0 FAIL（9 + 6 + 9 + 26）。未跑全量回归。

## §37 跨方言 DDL 隐式提交约束丢失排查 (2026-12-13)

用户追问达梦同类问题其它数据库是否也有。用真库 DDL 语义探针（各库本地 docker 实例，
连接模板 `/Users/oyzh/Desktop/EasyShell-连接-2026-12-05.json`）逐一验证
「DROP 旧约束 → CREATE/ADD 新约束因脏数据失败 → rollback → 回读 catalog」：

| 方言 | 索引先删后建失败 | 外键先删后建失败 | DDL 事务性 | 结论 |
|---|---|---|---|---|
| 达梦 | 丢失（已修复 §35）| 丢失（已修复 §35）| 隐式提交 | 已修复 |
| Oracle 11g / 23c | 丢失 | 丢失 | 隐式提交 | 同构风险，未改 |
| MySQL 8 / MariaDB | 安全 | 丢失 | 隐式提交 | 外键同构风险，未改 |
| PostgreSQL | 保留 | 保留 | 事务性 | 安全 |
| SQLServer | 保留 | 保留 | 事务性 | 安全 |
| DB2 | 保留 | 保留 | 事务性 | 安全 |

关键细节：
- Oracle 两版本真库均确认索引（ORA-01452 重复键）、外键（ORA-02298 未找到父项）
  先 DROP 后失败即丢失；且**同列不允许两索引（ORA-01408）、同列不允许两外键（ORA-02275）**，
  达梦的「CREATE OR REPLACE INDEX」和「临时名 ADD 共存后 RENAME」方案在 Oracle 不可直接套用，
  需按 Oracle 语义单独设计（如 ALTER INDEX ... REBUILD / 交换分区），故本轮未改代码。
- MySQL/MariaDB 索引在产品里是**单条 ALTER TABLE 内 DROP+ADD**（`indexHandle` 追加到同一
  sqlBuilder），单条 DDL 失败时整条不生效，真库验证旧索引保留，安全；但外键删除是
  `foreignKeyDropHandle` 生成的**独立 ALTER 语句**、ADD 在另一条主 ALTER，跨语句失败会丢失，
  与达梦同构。MySQL 支持同列临时索引共存与 `RENAME INDEX`，但不支持 `RENAME CONSTRAINT`，
  方案需另行设计，本轮未改代码。
- PostgreSQL/SQLServer/DB2 的 DDL 参与事务，`alertTable` 的 `setAutoCommit(false)` +
  rollback 真库验证有效，失败后旧索引/外键均保留，无需修改。

本轮为排查与结论落档，未修改这些方言的产品代码、未新增矩阵；达梦修复（§35）照常提交。
后续如需覆盖 Oracle/MySQL，须按各库语义单独设计防丢失方案并补真库矩阵。

## §38 DB2 函数重载后返回值丢失（2026-12-13）

### 现象与真库事实

用户截图：db2-docker 的 `DEMO.func1` 重载函数列表后打开设计页，「返回值」页签为空；
保存报缺返回值，手工填好返回值后保存成功，再重载列表又变空。

DB2 LUW 11.5.8 目录实测（`SYSCAT.ROUTINEPARMS`，`SPECIFICNAME=SQL261210092908720`）：

| ORDINAL | ROWTYPE | PARMNAME | TYPENAME | 含义 |
| --- | --- | --- | --- | --- |
| 0 | C | - | BIGINT | 标量函数返回值 |
| 1 | P | a | INTEGER | 输入参数 |
| 2 | P | b | INTEGER | 输入参数 |
| 3 | P | c | VARCHAR | 输入参数 |

表函数 `EXPLAIN_GET_MSGS` 的列是 `ROWTYPE='R'`，过程没有 ORDINAL=0 返回行。

### 根因链路

1. 设计页 `ShellFunctionTarget#designSelectFunction` 走 `client.functionParam(...)`，
   该入口固定 `setFull(true)`，会重新调用 `listRoutineParam` 读取例程参数。
2. `ShellDb2Client#listRoutineParam` 的 SQL 硬编码 `P.ORDINAL > 0`，把返回值行过滤掉。
3. `Db2Function#setParams` 以 `position=0 && mode=OUT` 识别返回值并写入 `returnParam`；
   没有这一行，设计页「返回值」必然为空。
4. `ShellDb2Client#alertFunction` 的「缺返回值时回读原对象」兜底走同一查询，也拿不到值，
   最终抛 `Db2 function return type is required`；用户手工填值后 DDL 本身可正常保存。

### 修复

`src/main/java/cn/oyzh/easyshell/db2/ShellDb2Client.java`：

- 参数查询改读 `P.ROWTYPE` 并放宽到 `P.ORDINAL >= 0`；
- 仅对函数保留 `ORDINAL=0 && ROWTYPE='C'` 的标量返回值行，映射为 `position=0` + `OUT`；
- 表函数的 `ROWTYPE='R'` 行与过程的 ORDINAL=0 行继续排除，入参方向仍按原逻辑读取。

### 矩阵 `RoutineLiveMatrixTest#db2RoutineScenarios`（11 PASS）

新增场景 `function-return-readback`：通过设计页同款 full 查询重载刚创建的 DB2 函数，
断言 `returnParam` 非空且类型为 `INTEGER`，并用回读对象直接生成 alter SQL，
断言其中包含 `RETURNS INTEGER`（即保存路径不再报错）。

`TOTAL: 11 PASS, 0 FAIL, 0 SKIP`（原 10 个 DB2 场景 + 新增 1 个）。

### 反向验证

临时把 SQL 条件还原成 `P.ORDINAL > 0` 后重跑，`function-return-readback` 精确失败：
`DB2 函数重载后返回值丢失`；恢复 `>= 0` 后再次 `TOTAL: 11 PASS, 0 FAIL, 0 SKIP`。

## §39 转储→运行 SQL 文件：外键排序与系统索引（2026-12-13）

### 用户报告与真库复现

用户："达梦的运行 SQL 文件随便测试都是报错（通过转储获得），带外键的或复杂表"。
真库（达梦 127.0.0.1:15237 SYSDBA）建 PARENT/CHILD(FK→PARENT)/COMPLEX(自增+多类型+默认值+注释+用户索引)，
走完整转储→运行文件闭环，运行期消息捕获到两级报错：

1. `被引用表[PARENT]不存在` → 建 CHILD 失败 → 后续 INSERT 全部 `无效的表或视图名[CHILD]`；
2. 排序修复后仍剩 `无效的索引名`：转储导出了外键列上的系统索引 `INDEX3359xxxx`。

### 根因

- **排序参数传反**：`selectForeignKeyTables(database, schema)` 的方法体用第 2 参 `schema` 做
  `connection(null, schema)` + `setString(1, schema)`；但 `ShellDamengUtil.sortTablesInHandler`
  与 `ShellOracleUtil.sortTablesInHandler` 均写成 `selectForeignKeyTables(schema, null)`，
  导致 `WHERE OWNER = NULL` 恒空 → 依赖图为空 → 拓扑排序失效 → 子表排在父表前。
  真库实测：错误顺序返回 `[]`，正确顺序返回 `[CHILD]`，`selectParentTables(CHILD)=[PARENT]`。
- **外键自动索引未过滤**：达梦为外键列自动建 `INDEX+数字` 系统索引（列=外键列），
  但它不等于约束自身的 `INDEX_NAME`（实测约束 R 的 INDEX_NAME=INDEX33596818，
  实际自动索引 INDEX33596821）。`selectConstraintIndexNames` 只过滤 P/U，漏掉它；
  运行文件用 `CREATE OR REPLACE INDEX "INDEX33596821"` 报「无效的索引名」。

### 修复

- `ShellDamengUtil` / `ShellOracleUtil` 的 `sortTablesInHandler`：参数改为
  `selectForeignKeyTables(null, schema)`（原调用整段保留为注释 + 取代说明）。
- `ShellDamengDataDumpHandler.dumpIndex`：新增 `foreignKeyColumnSets` + `isForeignKeyAutoIndex`，
  跳过「名字匹配 `INDEX\d+` 且列集合等于某外键列集合」的索引；用户显式索引不受影响。

### 矩阵与反向验证

- `DamengRunSqlFileMatrixTest`（真库）：静态判定 4 + catalog 参数 3 + 整库/单表端到端
  （零异常、父在子前、无系统索引、用户索引保留、FK 行为生效、自增列、源库不变）。
  `TOTAL: 22 PASS, 0 FAIL, 1 SKIP`（SKIP=单表带 FK 在纯空库还原，属固有限制）。
- `OracleDumpSortParamMatrixTest`（真库 11g XE/DEMO）：两种参数顺序对比 +
  直接调 `sortTablesInHandler` 断言父在子前。`TOTAL: 3 PASS, 0 FAIL, 0 SKIP`。
- 反向 1：达梦排序参数还原成 `(schema,null)` → `whole-dump-restore-fk` 精确失败
  「父表必须排在子表之前，parent=2929 child=390」，恢复全绿。
- 反向 2：达梦 `isForeignKeyAutoIndex` 列匹配禁用 → 3 个自动索引断言精确失败，恢复全绿。
- 反向 3：Oracle 排序参数还原 → `sortPutsParentBeforeChild` 精确失败
  「实际顺序=[ORDERS, USERS] (parent=1, child=0)」，恢复全绿。
- 定向回归：`DamengDataWorkflowUiIntegrationTest` 9/9 通过。

## §40 SQL Server 类型重命名作用域：「schema does not exist」(2026-12-14)

### 用户报告与日志证据

用户：SQLServer 上重命名类型失败。日志调用链：
`ShellDBTypeTreeItem.rename#161 → ShellTypeTarget.renameType#118 → DBClient.rebuildType#2826 →
DBClient.rebuildCreateFirst#2681 → ShellSqlServerClient.executeTypeSql#3288`，
根异常：`com.microsoft.sqlserver.jdbc.SQLServerException: The specified schema name
"EASYSHELL_SRC" either does not exist or you do not have permission to use it.`

### 真库事实

- 不指定 databaseName 的连接默认库是 `master`；`EASYSHELL_SRC` 是 `EASYSHELL_SQLSERVER` 库的 schema。
- 在 `master` 执行 `CREATE TYPE [EASYSHELL_SRC].[TYPE]` → 报上述「schema 不存在」错误。
- 在 `EASYSHELL_SQLSERVER` 执行同样语句 → 成功。

### 根因

`ShellTypeTarget.renameType` 构造待重建类型对象时用
`DBScopeLevel.database(typeScope())`：SQLServer 的 `scopeLevel()=SCHEMA`，
`database(scope)` 返回 null；`rebuildType` 用该空库名调 `executeTypeSql(database, schema, sql)`，
连接落到 master，按 schema `EASYSHELL_SRC` 建类型即失败。
`cloneType` 走 `executeTypeSql(dbName, scope, sqlList)`，作用域本就正确，不受影响。

### 修复（不删旧代码，原逻辑注释保留）

- `ShellTypeTarget` 新增 `String typeDbName()`；`renameType` 改为
  `type.setDbName(typeDbName())` + `type.setSchema(scopeLevel().schema(scope))`。
- `ShellDBSchemaTreeItem.typeDbName()` 返回节点 `dbName()`；单库方言实现返回 null 即可。

### 矩阵 `SqlServerTypeRenameScopeIntegrationTest`（2 PASS）

真库（不指定 database，默认库 master）测试：

| 场景 | 断言 | 结果 |
| --- | --- | --- |
| `targetProvidesFullScope` | 类型目标库名=EASYSHELL_SQLSERVER、schema=EASYSHELL_TYPE_RENAME_SCOPE，newType 对象两者齐全 | PASS |
| `renameTypeCreatesTypeInCurrentDatabase` | 重命名后旧类型消失、新类型在目标库存在且定义可读 | PASS |

类型相关既有测试：`ShellTypeRenameSafetyTest` 1 PASS、`ShellTypeSharedTest` 17 PASS。

### 反向验证

临时把测试匿名 target 的 `typeDbName()` 改成返回 null 后重跑，2 例精确失败：
- `targetProvidesFullScope`: `expected:<EASYSHELL_SQLSERVER> but was:<null>`；
- `renameTypeCreatesTypeInCurrentDatabase`: `Create new type PHONE_LIST failed; ...
  The specified schema name "EASYSHELL_TYPE_RENAME_SCOPE" either does not exist or ...`，
  与用户日志同款报错。恢复 `typeDbName()` 后 2 例回归 PASS。

## §40 非SQL四协议数据流转矩阵：导入/导出/传输/转储/运行（2026-12-13）

### 背景与缺口
用户指出「mongo 数据导出导入压根没好好测试」，要求对 mongo/redis/valkey/zk 的数据相关
导入、导出、传输、转储、运行全部做真服务矩阵冒烟。核查发现：
- 现有 `ShellRedisDataLiveTest`/`ShellZKDataLiveTest` 用 JUnit assert 覆盖部分往返，
  但不是显式 PASS/FAIL/SKIP 矩阵；**valkey 数据 handler 完全无测试**；
  **mongo 转储（DumpHandler）完全无测试**，导出/导入/运行只在 `MongoComplexDataIntegrationTest` 里。
- 现有 live 测试用旧端点（6379/7379，已 DOWN）；实际 qa 容器映射到 16379/16380。

### 矩阵 `qa/nosql/full/NoSqlDataFlowMatrixTest`（真服务，21 场景）
连接取自导出的连接文件模板（NoSqlFullSupport），端点指向可达 qa 容器。
每个格式独立成 cell（scene 形如 `redis.export-import.json`）：
- **Mongo**（6）：JSON/CSV/TXT 导出→导入往返（校验 `$oid`/`$numberDecimal`/Document 保真）、
  跨库 transport、dump→run script 闭环（转储 JS 含 drop/insert，运行零异常且行数还原）、
  queryLimit=1 分页往返。
- **Redis**（5）：json/csv/xml/excel 全类型往返 + 跨库 transport（TTL 保留、内容一致）。
- **Valkey**（4）：json/csv/xml 全类型往返 + 跨库 transport。
- **ZK**（6）：json/xml/excel 子树往返、ACL 往返、跨 chroot transport（二进制字节级保真）、
  文本格式二进制限制 SKIP。
结果：`TOTAL: 35 PASS, 0 FAIL, 1 SKIP`。

### 发现并修复的产品 bug：Valkey XML 导出缺转义
`ShellValkeyDataExportHandler` 从 Redis 改造时漏掉 `escaped()`：含 `& < >` 的键/值写出裸字符，
导入 StAX 解析报 `XMLStreamException: ParseError at [row,col] entity 名称非法`。
修复（不删旧代码）：export 写记录时 key/value/type 走 `escaped()`（XmlUtil.escape +
剔除 XML 1.0 非法控制字符），与 Redis 对齐。
**代理对坑**：过滤控制字符时不能按单 char 排除 `0xD800-0xDFFF`，否则 emoji（😀，合法代理对）
被丢弃导致往返丢字符；改为 `c>=0x20 && c!=0xFFFE && c!=0xFFFF` 保留全部合法字符。
反向验证：去掉 `escaped` 调用 → `valkey.export-import.xml` 精确 FAIL
（`xml 导入无异常 -> XMLStreamException ParseError`），json/csv 仍 PASS，恢复全绿。
（为此把 export/import 的 doAction 纳入 checkThrows，异常精确记为该 scene 的 FAIL。）

### 固有限制与夹具坑（显式 SKIP / 记录）
- ZK 导入导出按 charset 文本编解码，非 UTF-8 二进制无法在文件往返保真；二进制字节级保真
  由 transport 覆盖（`zk.binary-text-limit` 显式 SKIP）。
- qa-valkey 9.1.3 未装 RedisJSON：`JSON.SET` unknown command，夹具改用普通 string。
- ZK client 须先 `start(timeout)`；transport 的 chroot 根节点须预先存在。
- `MongoComplexDataIntegrationTest` 硬编码旧密码致认证失败（既有问题），新矩阵走正确凭据。
- 定向回归：`ValkeyFullMatrixTest` 18 PASS/0 FAIL/1 SKIP、`ShellRedisDataLiveTest` 通过。
  既有 `ShellZKDataLiveTest#importHandwrittenJsonWithOddRows`（\\u0001 非法路径计数）与
  `MongoComplexDataIntegrationTest`（旧密码）失败为既存问题，与本轮 valkey 改动无关。

## §41 索引方法 × 唯一性组合真库能力矩阵（2026-12-13）

### 背景与用户报错
用户表设计页勾选「唯一」+ 索引方法 BITMAP 保存报 `ORA-00968 缺失 INDEX 关键字`
（`CREATE UNIQUE BITMAP INDEX`），重试又报 `ORA-01418 DROP INDEX 指定的索引不存在`。
索引方法与唯一性并非任意组合都能落库，旧生成器无条件拼「UNIQUE + 方法前缀」。

### 真库实测能力（唯一性 × 方法）
| 方言 | 唯一+合法 | 唯一+非法（真库拒绝） |
|---|---|---|
| Oracle 23c | BTREE、FUNCTION(表达式) | BITMAP → ORA-00968 |
| 达梦 | BTREE | BITMAP、CLUSTER → 语法分析出错 |
| PostgreSQL | BTREE | HASH/GIN/GIST/BRIN/SPGIST → `access method does not support unique indexes` |
| SQLServer | CLUSTERED、NONCLUSTERED | COLUMNSTORE 系列 → `columnstore index cannot be unique` |
| MySQL/MariaDB | USING BTREE/HASH | （均合法） |
| DB2 | CLUSTER 后缀 UNIQUE | （均合法） |

### 修复
能力判定统一收在 `ShellIndexHelper.methodAllowed/uniqueMethodAllowed/uniqueMethodPrefix`：
唯一性与方法互斥时**保留唯一约束、降级方法前缀为默认 B-tree**；非唯一索引方法照常保留。
覆盖 create + alter 两条路径（Oracle `indexTypePrefix` + `buildCreateIndexSql`、达梦两处、
PG `USING` 后缀、SQLServer 方法前缀）。ORA-01418 是 ORA-00968 的连锁症状（首次 CREATE
失败吞掉旧索引、重试再 DROP 才报），消除 ORA-00968 即断根。

### 测试与反向验证
- `qa/IndexMethodUniqueMatrixTest`：能力判定 52 PASS + DDL 生成 12 PASS。
- `qa/component/IndexMethodUniqueLiveMatrixTest`：4 真库降级 DDL 执行成功且唯一约束真实拦截
  重复写入；反向验证原始非法组合被 Oracle/PG/SQLServer 真库拒绝（3 PASS）。
- 反向 1：Oracle `uniqueMethodAllowed` 改 always-true → `capability.unique:BITMAP/ORACLE` +
  `ddl.oracle.unique+bitmap` 精确失败，恢复全绿。
- 反向 2：PG create 去掉 `methodAllowed` → 仅 `ddl.pg.unique+hash` 精确失败。
- 坑：`methodAllowed` 必须带 unique 参数，非唯一索引不能误丢方法。
- 既有无关：`IndexMethodDialectMatrixTest.spatialIndexColumnMatrix` 的 geometry cell 为
  `CREATE OR REPLACE SPATIAL INDEX` 断言未跟上的既存 FAIL（stash 对比确认），已顺带修正断言。

## §42 Oracle 表设计页保存失败时的索引丢失（2026-12-14）

### 用户报错
「出现错误时，索引又又又丢失了」。承接 §41：即使消除了 ORA-00968（唯一位图），
只要新索引因**任何**原因 CREATE 失败（如改成唯一索引遇重复数据 ORA-01452），
旧索引就已丢失；重试再 DROP 报 ORA-01418。

### 根因
`ShellDdlHelper.captureDroppedIndexDefinitions + restoreIndexes`（DDL 隐式提交方言的
失败补偿快照）此前**只在达梦 `alertTable` 接入**；Oracle 的 `alertTable` 完全没有接。
Oracle 检查约束/触发器已改安全方案（临时名先建后删 / CREATE OR REPLACE），
但**索引与外键仍走生成器裸「DROP 旧 → CREATE 新」**，且 Oracle DDL 隐式提交，
`setAutoCommit(false)`+`rollback()` 无法撤销已提交的 DROP → 失败即永久丢索引/外键。
Oracle 同列组合禁止重复索引（ORA-01408），无法像达梦用 CREATE OR REPLACE INDEX，
故采用「批次前快照 + catch 补偿重建」与达梦对齐。

### 修复
`ShellOracleClient.alertTable`：批次执行前 `captureDroppedIndexDefinitions` +
`captureDroppedForeignKeys`（表名用表级 param 的 db/schema/table），catch 里 rollback 后
`restoreIndexes` + `restoreForeignKeys` 按旧定义重建。

### 跨方言能力核实（真库 + 代码）
- MySQL/MariaDB：索引变更在**同一条 ALTER TABLE** 内 DROP+ADD，真库探测「改唯一遇重复数据」
  失败后旧索引仍在（服务器侧语句原子）→ 无需补偿。
- PG/SQLServer/DB2：事务性 DDL，`alertTable` 用 setAutoCommit(false)+rollback，DROP/CREATE
  在同事务内失败整体回滚 → 安全。
- SQLite：`generateSqlSingle` 单条 SQL、DDL 参与事务 → 安全。
- 结论：只有隐式提交且拆成多条独立语句的 Oracle/达梦需要补偿快照；达梦既有，Oracle 本次补齐。

### 测试与反向验证
- `qa/component/OracleIndexLossMatrixTest` 3 场景真库：
  live.unique-change-failure / live.unique-rename-failure（改唯一遇重复数据失败后旧索引保留）
  + live.unique-change-success（唯一数据下改唯一成功且约束生效）。
- 反向验证：移除 Oracle 的 restoreIndexes/restoreForeignKeys 后，两个失败场景精确 FAIL
  （索引列表 `[]`，旧索引确实丢失），正常场景仍 PASS；恢复后 3 PASS。
- 坑：`captureDroppedForeignKeys`/`restoreForeignKeys` 的表名必须取表级 param，
  外键对象自身 schema/tableName 可能为空，直接取会拼出缺限定的补偿 SQL。

## §43 三类对象（索引/触发器/检查）失败丢失全方言矩阵（2026-12-14）

### 用户诉求
「检查其他数据库是否也有类似问题，索引、触发器、检查错误可能造成丢失的，都好好冒烟测试」。

### 全方言排查结论（真库 + 代码 + 事务性核实）
| 方言 | 索引 | 触发器 | 检查约束 | 外键 |
|---|---|---|---|---|
| Oracle | 隐式提交，§42 快照补偿 | CREATE OR REPLACE 不删旧（安全） | 临时名先建后删（安全） | §42 快照补偿 |
| 达梦 | CREATE OR REPLACE + 补偿 | CREATE OR REPLACE（安全） | 临时名先建后删（安全） | 快照补偿 |
| MySQL | 单条 ALTER 内 DROP+ADD 原子（真库验证保留） | **本轮修复**：快照补偿 | 单条 ALTER 原子（安全） | 单条 ALTER 原子 |
| MariaDB | 同 MySQL | **本轮修复**：快照补偿 | 同 MySQL | 同 MySQL |
| PG/SQLServer/DB2 | 事务性 DDL rollback | 同左 | 同左 | 同左 |
| H2/SQLite | 单条 SQL / 同事务（已测保留） | 同左 | 同左 | 同左 |

### 本轮新发现与新修复
- **MySQL/MariaDB 触发器丢失（真库复现）**：触发器变更是独立 `DROP TRIGGER` + `CREATE TRIGGER`
  两条语句，DDL 隐式提交且 alertTable 无补偿。探测「DROP 旧 + CREATE 非法定义失败」后
  触发器列表为空 → 确证丢失。
- 修复：`ShellDdlHelper.captureDroppedTriggers` + `restoreTriggers`（按 originalName 用
  `showCreateTrigger` 捕获旧定义，catch 里 `executeTriggerSql` 重建）；MySQL/MariaDB 的
  `alertTable` 批次前捕获、catch 里恢复。

### 测试与反向验证
- `qa/component/TriggerLossMatrixTest`：MySQL + MariaDB 真库「改触发器定义非法失败后旧触发器
  保留」各 1 PASS。反向：restoreTriggers 改 no-op → 两场景精确 FAIL（触发器列表空），恢复全绿。
- `qa/component/OracleIndexLossMatrixTest` 扩展为 6 场景：索引改名/同名失败保留 + 成功 +
  **检查约束失败保留**（CHECK VAL>10 与数据冲突，临时名先建后删）+ **触发器 DDL 静态断言**
  （CREATE OR REPLACE 且无 DROP TRIGGER）+ 真库触发器对象保留。反向：Oracle 触发器生成器改回
  「先 DROP 后 CREATE」→ `ddl.trigger-replace` 精确 FAIL，恢复全绿。
- 坑：Oracle `CREATE OR REPLACE TRIGGER` 体含非法表/列时 DDL 本身仍成功（触发器仅标记 INVALID
  不抛异常），故触发器安全性用 DDL 静态断言锁定，不能靠期望"保存抛异常"。
- 既有无关：H2DesignAndDataTest(1)/SQLiteDesignAndDataTest(17) 的 ERROR 经 stash 基线对比确认
  为预存测试数据问题，与本轮改动无关。

## §44 克隆名称长度边界与 Oracle 类型删除矩阵（2026-12-14）

### 用户诉求
「实测很多操作与真机测试通过相悖，比如 Oracle 类型删除、触发器克隆经常提示标识符太长」。

### 根因与修复
- **触发器/类型/表等克隆名长度（确认缺陷）**：UI 树节点统一用
  `name + DBUtil.genCloneName()`，后缀长度 12。Oracle 11g 标识符上限 30，源名超过 18 字符
  时真库必然 `ORA-00972: 标识符过长`；此前生命周期测试使用短名，完全没有覆盖该边界。
- 修复：`ShellDdlHelper.maxIdentifierLength(DBDialect)` 与
  `cloneObjectName(name, suffix, dialect|maxLength)` 统一生成方言安全克隆名：Oracle 30、
  PG 63、MySQL/MariaDB 64、SQLServer/DB2/达梦 128、H2/SQLite 255；截断时保留后缀尾部并为
  原名前段附加短哈希，避免不同长名截成同一个名字。表/视图/索引/触发器/类型/序列/函数/过程/事件
  树节点全部接入，源码矩阵锁定不再出现裸拼接。
- **Oracle 类型删除**：在 Oracle 11g 真库扩展 5 类对象删除场景（对象类型、带 TYPE BODY、
  集合类型、引号小写名、被过程依赖 FORCE 删除）及长类型名克隆后删除，均 PASS；未发现删除实现缺陷，
  保留为防回归矩阵。

### 测试与反向验证
- `qa/CloneNameBoundaryMatrixTest`：9 方言长度 + 截断唯一性 + 9 个树节点接线，19 PASS/0 FAIL。
- `qa/component/ObjectCloneBoundaryLiveMatrixTest`：Oracle 11g 真库 7 PASS/0 FAIL；修复前用原拼接
  规则精确复现 `ORA-00972`，修复后方言安全名真库创建/删除成功。
- 反向验证：把 `ShellDdlHelper.maxIdentifierLength(ORACLE)` 改为 64 后，长触发器名与长类型名
  克隆场景精确 FAIL；恢复 30 后全绿。
- 跨库回归：表克隆、触发器生命周期、类型定义安全、触发器中止补偿、Oracle 索引防丢失、索引方法×
  唯一性矩阵共 60 个测试用例全 0 FAIL；跨库真库用例使用连接文件中的真实凭据注入。

## §45 Oracle 函数高级特征保存失败矩阵（2026-12-14）

### 用户诉求
「Oracle 函数高级页把 PARALLEL_ENABLE / AGGREGATE / PIPELINED / DETERMINISTIC /
RESULT_CACHE 全勾选后保存，报 PLS-00630 / PLS-00999，函数编译失败」。

### 真库探测与根因
Oracle 11g (`easyshell-oracle11`, 21521/XE) 真库逐项验证：

| 组合 | 结果 | Oracle 错误 |
|---|---|---|
| 标量 RETURN + `PIPELINED` | INVALID | PLS-00630（管道函数必须有支持的集合返回类型） |
| 集合类型 RETURN + `PIPELINED` + `RESULT_CACHE` | INVALID | PLS-00999（RESULT_CACHE 不允许用于管道表函数） |
| `OUT` / `IN OUT` 参数 + `RESULT_CACHE` | INVALID | PLS-00999（RESULT_CACHE 不允许用于带 OUT/IN OUT 参数的子程序） |
| 标量 RETURN + `PARALLEL_ENABLE` + `DETERMINISTIC` + `RESULT_CACHE` | VALID | 无 |

用户截图对应第三种与第一种同时命中；设计页把特征当独立复选框，生成器原样写出必然失败的 DDL。
`AGGREGATE` 复选框虽被勾选，但 Oracle 普通函数生成器本就不输出该子句，属于误导性无效控件。

### 修复
- `OracleFunctionCharacteristicHelper.normalizeForSave`：保存前用 `ALL_COLL_TYPES` 判定返回类型，
  标量返回剔除 `PIPELINED`；保留管道特征时剔除 `RESULT_CACHE`；含 `OUT`/`IN OUT` 参数时剔除
  `RESULT_CACHE`；统一剔除 `AGGREGATE`。`createFunction` / `alertFunction` 两条保存路径都调用。
- `normalizeForGenerator`：SQL 预览与生成器离线兜底；已知标量类型剔除 `PIPELINED`，未知类型保守保留
  交给真库判定；`PIPELINED` 与 `RESULT_CACHE` 互斥、`OUT` 参数剔除 `RESULT_CACHE`。
- 高级面板 FXML/控制器停用 `AGGREGATE` 复选框（旧代码注释保留）；另外四个复选框不变。

### 测试与反向验证
- `oracle/OracleFunctionCharacteristicTest`：5 PASS，覆盖两个生成器对标量返回、OUT 参数、
  集合返回 + RESULT_CACHE、AGGREGATE、未知返回类型的裁剪；临时把生成器改回
  `function.getCharacteristic()` 后精确 FAIL 3 项（标量返回仍生成 PIPELINED、OUT 参数仍生成
  RESULT_CACHE、管道函数仍生成 RESULT_CACHE），恢复后全绿。
- `oracle/OracleFunctionCharacteristicIntegrationTest`：Oracle 11g 真库 3 PASS / 0 FAIL，走
  `client.createFunction` / `client.alertFunction` 保存，断言 `ALL_OBJECTS.STATUS='VALID'` 并回读特征；
  覆盖标量全特征新建+修改、OUT 参数 + RESULT_CACHE、集合返回 + PIPELINED + RESULT_CACHE。
- 真库端点默认 11g `127.0.0.1:21521` / DEMO / XE（23c 用 `31521` / FREEPDB1）；可用
  `oracle.host/oracle.port/oracle.user/oracle.password/oracle.database/oracle.schema` 或同名环境变量覆盖。

## §46 新建函数同名保存矩阵：CREATE OR REPLACE 与 FX 线程异常（2026-12-14）

### 用户诉求与根因
用户保存函数时报 `ORA-00955: 名称已由现有对象使用`，SQL 为裸
`CREATE FUNCTION "DEMO"."func1" (...)`，之后又出现大量
`Not on FX application thread; currentThread = Thread-52`。

- `OracleFunctionCreateSqlGenerator` 与 `DamengFunctionCreateSqlGenerator` 的 create 路径
  固定输出裸 `CREATE FUNCTION`，而 alter 路径已是 `CREATE OR REPLACE FUNCTION`；
  PG/SQLServer create 路径也分别用 `CREATE OR REPLACE` / `CREATE OR ALTER`。
  设计页同名「新建」保存因此无法沿用覆盖语义。
- 真库探针（Oracle 23c 31521/FREEPDB1）：第一次裸 create OK、第二次精确 ORA-00955、
  `CREATE OR REPLACE FUNCTION` OK；达梦同名 create 报「对象已存在」。
- `StageManager.showMask` 的 callback 由 `EmbeddedMask` 在后台线程执行，而
  `ShellDBFunctionDesignTabController.doInit/doSave` 直接改 JavaFX 控件、
  弹输入框并刷新参数表，失败后 `initInfo()` 在后台线程崩溃，掩盖真实数据库错误。

### 修复
- 两个 create 生成器改为 `CREATE OR REPLACE FUNCTION`（旧行整段注释保留）。
- 函数设计页 `init/save` 的遮罩回调改为 `FXUtil.runWait(this::doInit/doSave)`，
  使 UI 读写回到 FX 线程；原业务方法不变。

### 测试与反向验证
- `RoutineAdditionalLiveMatrixTest` 四个 lane（PG / SQLServer / Oracle / 达梦）
  新增 `function-create-existing-name-replaces`：同名再次 create 后回读函数并按返回值
  断言函数体已被替换；每 lane 11 PASS / 0 FAIL / 0 SKIP。
- `OracleFunctionCharacteristicTest.createGeneratorUsesReplaceForExistingName`、
  `DamengFunctionCharacteristicTest.createGeneratorUsesReplaceForExistingName`：
  断言 create SQL 以 `CREATE OR REPLACE FUNCTION ` 开头。
- 反向验证：Oracle 生成器临时改回裸 CREATE → 离线断言失败，真库 lane 精确报
  ORA-00955；达梦临时改回 → 离线断言失败，真库 lane 精确报「对象已存在」；
  恢复后定向运行三个测试类共 15 PASS / 0 FAIL / 0 SKIP。
- 命令：`python3 /tmp/easyshell_component_env.py 'OracleFunctionCharacteristicTest,DamengFunctionCharacteristicTest,RoutineAdditionalLiveMatrixTest'`。

## §47 Oracle 函数 BIGINT 返回值：DDL 成功但对象 INVALID（2026-12-14）

### 用户诉求与根因
用户在上一个 ORA-00955 修复后再次反馈：返回值选 BIGINT 保存仍报
`Oracle function compilation failed: DEMO.func2 / LINE 2, POSITION 8: PLS-00201:
必须声明标识符 'BIGINT'`。

- 真库探针（Oracle 11g XE `21521` 与 23c FREEPDB1 `31521`，SYSTEM 与 DEMO 均验证）：
  裸 `RETURN BIGINT` 的 `CREATE OR REPLACE FUNCTION` **执行成功**，但
  `ALL_OBJECTS.STATUS = INVALID`，`ALL_ERRORS` 记录 `PLS-00201`；`RETURN NUMBER` 为 VALID。
  这就是 `assertFunctionValid` 抛错而 DDL 本身不报错的原因。
- 逐类型扫描 `ShellOracleColumnUtil` 注册的设计页类型：`BIGINT`、`JSON` 在 PL/SQL
  例程签名中非法；`INT/INTEGER/SMALLINT/DECIMAL/NUMERIC/VARCHAR2/BOOLEAN/CLOB/...` 均可用。
- 另一个坑：不能照搬表列的 `NUMBER(19)` 映射。PL/SQL 函数签名和参数声明不接受
  受约束类型，`NUMBER(19)` 会报 `PLS-00103: 出现符号 "("`；必须用无精度 `NUMBER`。

### 修复
- `OracleRoutineParam.routineType(String)`：`BIGINT -> NUMBER`，`JSON -> CLOB`；
  `getDefinition()`（参数）与 `getTypeDefinition()`（返回值）都调用它，
  create/alert 生成器和 SQL 预览同时生效。旧实现按项目习惯注释保留。
- 表列 DDL 不走此映射，仍保持原有的长整型语义。

### 测试与反向验证
- `OracleFunctionCharacteristicTest`：新增 `bigintReturnAndParamMapToPlSqlType`
  （生成 SQL 不含 BIGINT、不含 `NUMBER(`、返回/参数均为 NUMBER）与
  `jsonReturnMapsToClob`；共 8 PASS。
- `OracleFunctionCharacteristicIntegrationTest.bigintReturnAndParamCompileValid`：
  走真实 `client.createFunction` / `client.alertFunction`，断言 `ALL_OBJECTS.STATUS='VALID'`
  并回读函数体；4 PASS。
- `RoutineAdditionalLiveMatrixTest` Oracle lane 新增
  `oracle-function-bigint-return-valid`，create + alert 后真实调用返回值 44/55，
  Oracle lane 12 PASS，其余三 lane 仍 11 PASS。
- 反向验证：临时把 `BIGINT -> BIGINT` → 离线断言失败、集成测试真库精确
  `PLS-00201`、矩阵场景复现用户日志同一行 `LINE 2, POSITION 8`；恢复后
  4 个测试类 21 PASS / 0 FAIL / 0 SKIP。
- 命令：`python3 /tmp/easyshell_component_env.py 'OracleFunctionCharacteristicTest,OracleFunctionCharacteristicIntegrationTest,RoutineAdditionalLiveMatrixTest,DamengFunctionCharacteristicTest'`。

## 19. SQLServer 索引 UI 路径矩阵（2026-12-14）

### 背景
用户实测「SQLServer 索引重命名、删除失败」，但既有 `IndexLiveMatrixTest` 的
`findIndex` 显式调用 `applyIndexScope` 补齐库/模式而全绿，与实测相悖。
真实树节点 `ShellDBIndexTreeItem` 在构造时也调用 `target.applyIndexScope(index)`，
因此**必须按 UI 等价路径（回读后补 scope）测试**，而不是裸 `selectIndexes` 对象。

### 矩阵 `qa/component/SqlServerIndexUiPathLiveTest`
真库 SQLServer 14333，6 场景全 PASS：唯一索引 drop / 唯一索引 rename（先建后删）/
包含列+过滤索引 drop / 聚集索引 drop（独立无主键表）/ 中文索引名 drop / 改名后立即删除。
关键：回读索引对象只有 name+tableName，必须补 dbName/schema 后 `client.dropIndex`
才能拼出 `DROP INDEX [name] ON [schema].[table]`。

### 反向验证
临时让 `ShellIndexHelper.renameDefinition` 返回原定义 → `ui-unique-rename`
精确失败（新索引名未替换，SQLServer 报同名索引已存在）；恢复后全绿。

## 20. Oracle 函数返回值/参数类型双 lane 矩阵（2026-12-14）

### 矩阵 `qa/component/OracleFunctionReturnTypeLiveMatrixTest`
- 23c（FREEPDB1 `31521`）：15 PASS / 0 FAIL / 0 SKIP
- 11g（XE `21521`）：13 PASS / 0 FAIL / 2 SKIP

覆盖 12 种返回类型（NUMBER/BIGINT/BIGINT(19)/INT/INTEGER/SMALLINT/VARCHAR2/
DATE/CLOB/FLOAT/BOOLEAN/JSON）+ 3 种 IN 参数（BIGINT/JSON/BOOLEAN），
逐一 `createFunction` 并真实 `SELECT func() FROM DUAL` 回读值。

### 能力边界（显式 SKIP，非缺陷）
Oracle 11g 的 SQL 层没有 BOOLEAN 类型：PL/SQL 函数能创建成功，但无法从
`SELECT` 调用/传 BOOLEAN 字面量；23c 起 SQL 层支持 BOOLEAN。
用 `client.selectVersion()` 解析主版本号，`major < 23` 时对 BOOLEAN 返回/参数场景
`ScenarioAssert.skip`，不伪装成 PASS。

### 反向验证
临时把 `OracleRoutineParam.routineType` 的 `BIGINT -> BIGINT` → 23c 矩阵精确在
`func-return-BIGINT` 失败（`PLS-00201`/编译失败）；恢复后双 lane 全绿。

## §47.1 H2 视图分组右键菜单：文案正确但动作错绑（2026-12-14）

### 用户诉求
H2 左侧数据库树「视图」分组节点右键，菜单第一项显示「新增视图」，
点击后却执行了「关闭模式/刷新数据库」；同时菜单有时干脆不显示。
用户从 IDE 重新编译运行后仍复现，确认不是旧产物。

### 根因（不是方言回读问题，是公共树控件 + 菜单生命周期）
- `ContextMenuManager` 持有**全局单例** `FXContextMenu`。任何控件下一次
  `showContextMenu` 都会先 `destroy()` 再 `setItem()`，直接改写同一个菜单实例的
  items 与 onAction。
- 右键事件存在重复/二次派发：第一次命中视图分组单元格，显示
  `[新增视图, 刷新数据]`；第二次事件落在树本身，`contextMenuTargetItem`
  回退到残留选中项（模式节点），把同一菜单的 items 换成
  `[关闭模式, ...]`。屏幕视觉仍残留「新增视图」，点击时却触发 `closeSchema`。
- `ContextMenuManager.clearContextMenu()` 还会直接清空旧菜单的 items，
  已显示的菜单会变成空菜单——这就是「菜单有时不显示」。

### 修复（`fx-base/fx-plus/.../controls/tree/view/FXTreeView.java`）
- 每次右键创建**独立** `FXContextMenu`，菜单项与动作在 show 时固定绑定，
  后续任何菜单重建都不会改写已显示菜单。
- 隐藏旧菜单后只 `setContextMenu(null)` 解除引用，**不再调用 `clearContextMenu()`**
  （它会清 items，导致空菜单）。
- 保留 capture 阶段过滤器、`contextMenuTargetItem` 按命中单元格取节点、consume 事件；
  右键同步选中项仍保留（F2/Delete 与右键目标一致）。

### 测试与反向验证
- `src/test/java/cn/oyzh/easyshell/fx/TreeContextMenuReproTest` 综合用例新增第 4 步：
  先对 B（视图分组）右键显示 `[add-view, ...]`，再派发第二次落在树本身、
  选中项回到 A（模式节点）的右键事件，断言已显示菜单文案不变且 fire 仍执行
  `B-add` 而非 `A-close`。单 FX runnable 避免多 Stage 生命周期导致后续用例卡死。
- 反向验证：临时把过滤器改回 `clearContextMenu() + showContextMenu()` 全局单例路径 →
  精确失败 `expected:<add-view> but was:<close-schema>`；恢复后全绿。
- 定向集合 `TreeContextMenuReproTest,H2RoutineMenuTest,ShellH2ArchitectureTest,
  H2TriggerReadbackTest,H2CheckReadbackTest` 全部通过；未跑全量、未提交。

### 关键教训：右键菜单必须用**真实鼠标事件**验证（手工构造事件会漏判）
- `CONTEXT_MENU_REQUESTED` **不由 `MouseEvent` 派生**，而是平台层（GTK/X11）
  直接回调 `Scene.menuEvent(...)` → `Scene.processMenuEvent` → `pick()` 取
  `res.getIntersectedNode()` 作为 eventTarget 再 fireEvent。
  因此手工 `new ContextMenuEvent(...)` + `Event.fireEvent` 会**绕过真实 pick 链路**，
  可能出现「测试全绿、实测仍错」。
- 真实右键的 eventTarget 往往是单元格**内部子节点**（`LabeledText` / `RichTreeItemBox`
  / 富文本数量 Text），不是 `TreeCell` 本身；`contextMenuTargetItem` 必须沿
  parent 链上溯到 `TreeCell`。
- 回归测试 `src/test/java/cn/oyzh/easyshell/fx/RealMouseH2ViewsGroupTest`：
  用 `javafx.scene.robot.Robot` 发**真实** secondary press/release，走平台 pick，
  断言生产节点 `ShellDBViewsTreeItem`（富文本模式 + `extra()` 数量文本）右键后菜单前两项为
  `[添加视图, 刷新数据]`（基础分组还包含「导出数据」）且选中项同步到视图分组。
  裸 FXTreeView 与 RichTreeView+RichTreeCell 两个中间探针在定位完成后已删除，
  保留生产视图分组节点这一条真实鼠标回归。
- 写 Robot 探针的两个坑：
  1. 窗口映射后可能被窗口管理器移动，必须 `Thread.sleep(2000)` 等窗口稳定后
     **再**用 `cell.localToScreen(...)` 取瞄准坐标，否则点击落到相邻行，得出错误结论。
  2. 同一测试类/同一 JVM 多个用例各建 Stage 时后续 `Platform.runLater` 可能不执行，
     故真实鼠标场景必须**单独运行**（合跑会超时）。

## §48 全项目 connectByDatabase 作用域排查 + SQL Server 回读库名遗漏 (2026-12-14)

### 用户报告与范围

用户：「发现这个问题相当多，扫描整个项目是否还能找到类似的隐患，解决并补充到数据库测试矩阵」「包括其他数据库你也要排查」。
接在前述视图/索引/触发器/外键/类型 5 类修复之后，做全项目系统性排查。

### 方言分组（关键结论，来自 fx-db DBDialect.connectionScope / scopeLevel）

| 方言 | connectionScope | scopeLevel | connectByDatabase | 回读作用域承载 |
| --- | --- | --- | --- | --- |
| SQL Server | DATABASE | SCHEMA | ✅ | 错位：需同时带 dbName + schema |
| MySQL / MariaDB | DATABASE | DATABASE | ✅ | dbName 即作用域，无独立 schema |
| PostgreSQL | DATABASE_SCHEMA | SCHEMA | ❌ | dbName + schema |
| Oracle / 达梦 / DB2 | SCHEMA | SCHEMA | ❌ | schema |
| H2 / SQLite | SINGLE | -/SCHEMA | ❌ | 单库，dbName 无关 |

结论：**只有 SQLServer 是「按库连接 + 模式作用域」错位方言，是这类隐患的唯一高发区**；
其余方言的回读设计本身正确。这解释了为何前面 5 类用户报障都集中在 SQLServer。

### 审计探针实证（真库，不指定 database 的默认库连接）

在目标库 `EASYSHELL_SQLSERVER` 建表/视图/序列/函数/过程后用 selectXxx 回读：

| 对象 | 修复前 dbName | 修复前 showCreate 定义 | 修复后 dbName | 修复后定义 |
| --- | --- | --- | --- | --- |
| table | null | len=52 | EASYSHELL_SQLSERVER | 非空含表名 |
| column | null | (无 showCreate) | EASYSHELL_SQLSERVER | - |
| view | null | **len=0** | EASYSHELL_SQLSERVER | 非空含视图名 |
| sequence | null | **len=0** | EASYSHELL_SQLSERVER | 非空含序列名 |
| function | null | **len=0** | EASYSHELL_SQLSERVER | 非空含函数名 |
| procedure | null | **len=0** | EASYSHELL_SQLSERVER | 非空含过程名 |

对照：MySQL `selectView/selectFunction`、PostgreSQL `selectView/selectSequence/selectFunction`
均回填 dbName；**仅 SQLServer 遗漏**。根因：`showCreateTable/Sequence` 用 `connection(database,null)`、
view/function/procedure 用 `moduleDefinition(...,database,...)` 在库名为空时回退 `connection()`（默认库 master），
而 selectXxx 回读对象 dbName 为空 → 读不到目标库对象。

### 修复（不删旧代码，新增回填行并加注释）

`ShellSqlServerClient` 的 selectTable/selectTables/selectView/selectViews/selectSequence/selectSequences/
selectFunction(单+列表)/selectProcedure/viewColumns/selectColumns/selectChecks 回读构造处统一
`setDbName(查询库名)`，与 MySQL/PostgreSQL 对齐。

### 矩阵 `SqlServerReadbackScopeIntegrationTest`（5 PASS，真库）

| 场景 | 断言 | 结果 |
| --- | --- | --- |
| `selectTableCarriesDbNameAndDefinitionReadable` | dbName=目标库、定义含表名 | PASS |
| `selectViewCarriesDbNameAndDefinitionReadable` | dbName=目标库、定义含视图名 | PASS |
| `selectSequenceCarriesDbNameAndDefinitionReadable` | dbName=目标库、定义含序列名 | PASS |
| `selectFunctionCarriesDbNameAndDefinitionReadable` | dbName=目标库、定义含函数名 | PASS |
| `selectProcedureCarriesDbNameAndDefinitionReadable` | dbName=目标库、定义含过程名 | PASS |

回归：外键 9 + 触发器 2 + 类型 2 + 索引 4 + 视图 4 + 本次回读 5 = **26/26 PASS**。

### 反向验证

临时移除 `selectView` 的 `setDbName` 回填后，`selectViewCarriesDbNameAndDefinitionReadable`
精确失败：`expected:<EASYSHELL_SQLSERVER> but was:<null>`；恢复后 5 例回归 PASS。

### 已审计、无需修改的同类路径

- 数据传输 handler（9 方言）：均显式 setDbName/sourceDbName + schema，安全。
- 设计页：经 target 工厂（带 dbName/schema）构造对象，安全。
- LLM tools：`tableTarget(scope,name)`/`viewTarget` 显式构造，安全。
- H2 dump：SINGLE 方言，dbName 无关。
- `applyIndexScope`/`applyTriggerScope` 的 `level.database(scope)`：SQLServer 返回 null，但
  selectIndexes/selectTriggers 已回填 dbName 使其不触发；MySQL 下该调用本就正确。记为已审计的非活跃隐患。

## §49 SQL Server 数据传输克隆带聚集索引的表失败 (2026-12-14)

**Symptom (user):** 数据传输建目标表时报
`Cannot create more than one clustered index on table '...'. Drop the existing clustered index 'PK_...' before creating another.`

**Root cause:** SQL Server 每张表只允许一个聚集索引，主键默认是 CLUSTERED。合法源表可以是
「主键 NONCLUSTERED + 普通列上的 CLUSTERED 索引」（如 `OBJECT_TEST` 主键降为非聚集、NAME 列建聚集索引）。
数据传输 `ShellSqlServerDataTransportHandler.transportTable` 走 `showCreateTable` 导出建表 DDL，
旧实现把主键/唯一约束写成无修饰的 `PRIMARY KEY (...)` / `UNIQUE (...)`，随后又把普通列索引按
`CREATE CLUSTERED INDEX` 写出。目标库回放时主键默认 CLUSTERED 抢占聚集索引位，紧随其后的
CLUSTERED 索引必然冲突。设计页的建表/改表生成器（`SqlServerTableCreateSqlGenerator` /
`SqlServerTableAlertSqlGenerator`）此前已修同类问题，但传输走的是 `showCreateTable` 这条独立路径，遗漏。

**Fix (`ShellSqlServerClient.showCreateTable`):** keySql 增加 `SYS.INDEXES.TYPE_DESC`
（`X.INDEX_ID = KC.UNIQUE_INDEX_ID`），按约束实际使用的索引类型回写聚集方式：
- PK 对应 NONCLUSTERED → 写 `PRIMARY KEY NONCLUSTERED`（否则目标库默认 CLUSTERED 冲突）；
- UQ 对应 CLUSTERED → 写 `UNIQUE CLUSTERED`（否则目标库默认 NONCLUSTERED 丢失聚集索引）；
- 与 SQLServer 默认值一致的保持无修饰，兼容既有输出。

**Live probe (14333/sa, `EASYSHELL_SQLSERVER`):**
- 源表主键 NONCLUSTERED + NAME 列 CLUSTERED 索引，旧导出 DDL（无修饰 PRIMARY KEY + CREATE CLUSTERED INDEX）
  在目标表回放精确报上述错误；
- 修正后导出 DDL 回放成功，目标表主键 `NONCLUSTERED`、存在一个 TYPE_DESC=CLUSTERED 的索引、数据可写入读回。

**Test:** `SqlServerTransportClusteredIndexTest`（真库 2 例：导出 DDL 显式 NONCLUSTERED；端到端回放成功且结构可用）。
配套纯 SQL 生成器测试 `SqlServerClusteredIndexDdlTest`（6 例：建表/改表在聚集索引下强制主键 NONCLUSTERED、
改表先删外键再重建主键恢复，CLUSTERED COLUMNSTORE 同样处理）。

**Reverse validation (mandatory):** 把 showCreateTable 的 PK/UQ 聚集方式回退成无修饰后，
`showCreateTableEmitsNonClusteredPrimaryKey` 精确 FAIL（断言 PRIMARY KEY NONCLUSTERED），
`transportClusteredIndexSucceeds` 精确 FAIL
`Cannot create more than one clustered index on table '...CLUSTER_DST'. Drop the existing clustered index 'PK_CLUSTER_DST'...`；恢复后全绿。

**Regression:** 新增 2 + 生成器 6 + `SqlServerClientContractIntegrationTest` 15 +
`SqlServerIndexScopeIntegrationTest` 4 = **27/27 PASS**。

## §50 SQL Server 数据传输/运行SQL落盘失败：IDENTITY 误判与自引用外键 (2026-12-14)

**Symptom (user 03:52 log):** 数据传输批量 INSERT（COMPLEX_TYPES / TRIGGER_TARGET / OBJECT_TEST / PROBE_E2E）连续报错：
- `Cannot insert explicit value for identity column in table 'COMPLEX_TYPES' when IDENTITY_INSERT is set to OFF.`
- `The INSERT statement conflicted with the FOREIGN KEY SAME TABLE constraint "FK_E2E_SELF". The conflict occurred in database "EASYSHELL_SQLSRV_UI", table "test4.PROBE_E2E", column 'ID'.`

**Root cause A（identity 检测落错库）：** `ShellSqlServerClient.insertBatch` 已有 `SET IDENTITY_INSERT ... ON` 逻辑，但检测 helper `hasAlwaysIdentityColumn(schema, table)` / `insertContainsIdentityColumn(sql, schema, table)` 用无参 `connection()`。SQLServer `connectByDatabase()=true`，无参连接落服务器默认库（master），目标库 `EASYSHELL_SQLSRV_UI` 的表查不到 `SYS.COLUMNS.IS_IDENTITY=1` → 误判非 identity → 不写 IDENTITY_INSERT → 显式 ID 插入失败。这是 §48 记载的“回读缺库名”家族在数据落盘路径的又一实例。

**Root cause B（自引用外键按行即时校验）：** 源表 `SELECT *` 无 ORDER BY，子行 `(2,1)` 先于父行 `(1,NULL)` 落入 insertBatch；SQLServer 自引用 FK 在每条 INSERT 上即时校验，报 FK SAME TABLE 冲突。达梦传输/运行文件已有同类禁用/恢复处理（§17.2/§17.3），SQLServer 此前遗漏。

**Fix A:** 两个 helper 增加 `database` 参数，`connection(database, null)` 查目标库；`insertBatch` 调用处传本批次连接所用的 `database`。旧签名整段注释保留。

**Fix B:**
- `ShellSqlServerDataTransportHandler.transportTable`：读目标库自引用 FK 名，落盘前 `NOCHECK CONSTRAINT`，`doBatchInsert()` 后在 finally 中 `WITH CHECK CHECK CONSTRAINT` 恢复（数据完整时校验通过，孤立引用如实报错）。
- `ShellSqlServerDataRunSqlFileHandler`：首次 INSERT 某表时禁用其自引用 FK，`doActionInternal` finally 中逐表恢复并聚合异常；与达梦运行文件处理器对称。
- 工具方法集中在 `ShellSqlServerUtil.selectSelfReferenceConstraintNames(client, database, schema, table)` 与 `constraintDdl(...)`；SQLServer 无 DISABLE/ENABLE 语法，用 `NOCHECK` / `WITH CHECK CHECK` 等价实现，启用时带 WITH CHECK 重新校验存量数据。

**Tests:**
- `SqlServerTransportIdentitySelfRefTest`（真库 3 例）：显式 ID 插入成功；自引用 FK 识别+NOCHECK/恢复+孤立引用仍被拒绝；反向锚点（不禁用时子先父后精确失败 FK 冲突、批次整体回滚）。
- `SqlServerRunSqlScopeIntegrationTest`（真库 2 例）：insertBatch 传目标库时 identity 检测正确；手写转储文件子先父后回放成功且约束恢复为 is_disabled=0。
- 注：运行文件测试的 `dropSchema` 必须先删库内表再 DROP SCHEMA——SQLServer 架构非空时 DROP SCHEMA 静默失败会让上次运行的行残留，导致下次 CREATE TABLE 失败被 continueWithErrors 吞掉、INSERT 撞假主键冲突。

**Reverse validation (mandatory):**
- 把 `hasAlwaysIdentityColumn` 改回无参 `connection()` → 两例 identity 测试精确报用户同款 `Cannot insert explicit value for identity column ... IDENTITY_INSERT is set to OFF`。
- 去掉运行文件处理器的 disable/restore 包裹 → selfReference 用例精确失败 FK SAME TABLE 冲突。
- 恢复后全绿。

**Regression:** 新增 3 + 运行文件 2 + 聚集索引传输 2 + 聚集索引 DDL 6 + `SqlServerClientContractIntegrationTest` 15 + `SqlServerIndexScopeIntegrationTest` 4 = **32/32 PASS**。

## §50 SQL Server 转储→运行SQL落盘：IDENTITY_INSERT 误判与自引用外键 (2026-12-14)

**Symptom (user 03:35 log):** 转储→运行 SQL 文件/数据传输批量 INSERT 报两类错误：
- `Cannot insert explicit value for identity column in table 'COMPLEX_TYPES' when IDENTITY_INSERT is set to OFF.`（COMPLEX_TYPES / TRIGGER_TARGET / OBJECT_TEST 等 identity 表）
- `The INSERT statement conflicted with the FOREIGN KEY SAME TABLE constraint "FK_E2E_SELF".`（PROBE_E2E 自引用表）

**Root cause A（identity 检测落错库）:** `ShellSqlServerClient.insertBatch` 的 identity 检测 helper
`hasAlwaysIdentityColumn(schema, tableName)` / `insertContainsIdentityColumn(sql, schema, tableName)`
用无参 `connection()`（落默认库 master）查 `SYS.COLUMNS.IS_IDENTITY` / 列元数据，目标库表查不到 →
误判非 identity → 不写 `SET IDENTITY_INSERT [schema].[table] ON`，显式 ID 的 INSERT 必失败。
真库探针实证：无库连接查目标 schema 表 identity count=0；指定库连接 count=1；不带 SET 精确失败、带则成功。

**Root cause B（运行 SQL 文件未禁用自引用外键）:** 转储 INSERT 顺序由 `SELECT *` 决定（无 ORDER BY），
子行可能先于父行落入；SQL Server 自引用 FK 按行即时校验。数据传输路径此前已修（NOCHECK/finally 恢复），
但运行 SQL 文件处理器 `ShellSqlServerDataRunSqlFileHandler` 是独立路径，回放时不禁用，报 FK SAME TABLE 冲突。
真库探针实证：child-first 普通插入失败；NOCHECK 后成功；`WITH CHECK CHECK` 恢复通过。

**Fix A:** 两个 helper 增加 `database` 形参（旧实现整段注释保留），`insertBatch` 传入 `database`，
按对象所属库 `connection(database, null)` 检测 identity / 列。

**Fix B:** `ShellSqlServerUtil` 提供 `selectSelfReferenceConstraintNames(client, database, schema, table)` 与
`constraintDdl(schema, table, names, enable)`（NOCHECK / WITH CHECK CHECK）。传输处理器与运行文件处理器
落盘前禁用自引用约束、全部落盘后 finally 统一恢复；运行文件处理器首次 INSERT 某表时禁用、文件结束统一恢复，
恢复失败逐表收集 addSuppressed 统一上报。

**Test:** `SqlServerTransportIdentitySelfRefTest`（真库 3 例：identity 显式 ID 落盘、自引用禁用/恢复+孤立引用守卫、
反向锚点未禁用则精确失败）；`SqlServerRunSqlScopeIntegrationTest`（真库 2 例：默认库连接调用 insertBatch 传目标库、
运行手写子先父后转储 SQL 文件数据完整且约束恢复 is_disabled=0）。

**Reverse validation (mandatory):**
- 把 `hasAlwaysIdentityColumn` 改回无参 `connection()` → `insertBatchDetectsIdentityInTargetDatabase`
  精确失败 `Cannot insert explicit value for identity column ... IDENTITY_INSERT is set to OFF`；
- 注掉运行文件处理器的 `disableSelfRefForInsert` → `runSqlFileDisablesSelfReferenceConstraint`
  精确失败 `The INSERT statement conflicted with the FOREIGN KEY SAME TABLE constraint "FK_OBJ_PARENT"`；
- 恢复后 13/13 PASS（0 失败/0 错误/0 跳过）。

**Not bugs（脏库/夹具级联，显式不修）:** `Foreign key 'fk_6e12d' references invalid table 'test3.t1'`
（单表转储不含被引用的父表，纯空库无法还原属固有限制，SKIP）；`Cannot find the object "test3.PROBE_CLUSTER2"`、
`Invalid object name 'test3.OBJECT_TEST'/'test3.TRIGGER_TARGET'`（前序 DDL 失败后的级联）；
聚集索引冲突（`Cannot create more than one clustered index`）属旧 class + §49 已修，不重复处理。

**Regression:** `SqlServerRunSqlScopeIntegrationTest` 2 + `SqlServerTransportIdentitySelfRefTest` 3 +
`SqlServerClusteredIndexDdlTest` 6 + `SqlServerTransportClusteredIndexTest` 2 = **13/13 PASS**。

## 21. 查询输入卡顿：补全索引加载 CAS 防重入矩阵（2026-12-14）

### 现象与根因
查询页打开后输入内容特别慢甚至卡死。链路：`DBQueryEditor.initNode` 的
`setOnKeyReleased` → `prompt()` → `activateIndex()` → `useScope()`；索引加载为
`ThreadUtil.start` 异步，判重却用 `if (scopeIndex.isLoaded()) return;`，
**加载窗口期内 isLoaded 恒为 false**，每次按键都再启动一个 `loadScope` 线程
（每线程表/视图/函数/过程/序列 5 类元数据查询），快速输入堆积几十个线程打满连接池。
库/模式列表 `refreshSchemas` 同理。既有 `activate-idempotent` 只测加载完成后，覆盖不到窗口期。

### 修复
`ShellQueryIndex.Scope`/`ShellQueryIndex` 增加 CAS 原语
`tryBeginLoad()/endLoad()/loadCount()`、`tryBeginDatabasesLoad()/endDatabasesLoad()/databasesLoadCount()`；
9 方言 `useScope` 与 H2/SQLite `activateIndex` 改用 CAS 占用，异步任务 `finally` 释放；
加载期重复激活直接返回，由 `handleToken` 轮询等待就绪。
`refreshIndex`（DDL 后强制刷新）不走 CAS、语义不变。
MySQL/MariaDB 库列表随作用域在 loadScope 内加载，由作用域 CAS 保护；
Oracle/Dameng/DB2 的 `refreshSchemas` 用带占用参数重载保证占用/释放成对。

### 测试
- `ShellQueryIndexTest`：32 线程并发只一个占用成功、loadCount==1、加载中标志置位；
  失败释放后可重试；已加载后不再发起；库列表并发只一次。
- `QueryIndexScopeTest`：3 条架构断言（各方言 useScope 用 tryBeginLoad 且 finally 释放、
  库列表加载防重入、索引暴露 CAS 原语）。
- `qa/query/QueryTypingLoadOnceLiveTest`：PG 真库连续 30 次 `useScope` 后 loadCount 只 +1、
  isLoading 释放；已加载后再 30 次不增长。端点不可达显式 SKIP。
- 回归 `QueryCompletionIndexLiveMatrixTest`（7 lane 各 10 PASS/4 SKIP）、
  `QueryCompletionIndexCrossScopeTest`、`QueryCompletionIndexLocalMatrixTest`：16 tests / 0 fail。

### 反向验证
PG useScope 临时改回 `isLoaded()` 判重 → 端到端测试 `expected:<1> but was:<0>`、
架构断言精确报「postgresql useScope 未用 CAS 占用加载任务」；恢复后全绿。

## §47.2 右键菜单「关闭后另一个节点再也弹不出菜单」：菜单项被销毁 + null 菜单（2026-12-14）

### 用户报告
在某个 treeitem 上右键弹出菜单 → 左键点该节点让菜单消失 → 再点另一个 treeitem 并右键：
该节点**概率性不显示菜单**，一旦不显示就**怎么点都无效**；切回原来的 treeitem 通常恢复。

### 根因（两条独立缺陷，均在本项目 `FXTreeView` 自维护的右键链路上）

**A. 左键关闭菜单时销毁了树节点的菜单项（主因）**
`FXTreeView.setOnMousePrimaryClicked` 里调 `clearContextMenu()`
→ `ContextMenuManager.clearContextMenu(Control)` 会遍历 `menu.getItems()` 逐个
`Destroyable#destroy()`（`FXMenuItem.destroy()` = `setText(null)` + `setGraphic(null)`
+ `setOnAction(null)`）后 `clear()`。
而这些 MenuItem 是**树节点 `getMenuItems()` 提供、可能被节点复用的实例**，菜单只是借用引用。
一旦被销毁，该节点此后每次右键都把「空文本、无动作」的菜单项塞进新菜单：
`menu.show()` 仍返回 `showing=true`，但**窗口尺寸极小、不可见，且作为 popup 抓取鼠标**，
于是表现为「看不到菜单 + 点哪里都没反应」，直到切换节点让布局刷新才恢复。

**B. `getMenuItems()` 返回 null 时 NPE，中断事件消费**
`MenuItemAdapter#getMenuItems()` 默认返回 **null**。旧代码 `if (!items.isEmpty())`
直接 NPE；异常在 capture filter 里抛出后 `e.consume()` 不执行，
Control 内置 `contextMenuHandler` 接管并 show 一个 `null`/空菜单，
该次右键完全无菜单（且节点每次都要经历同样的异常）。

**C. `contextMenuTargetItem` 在单元格未绑定节点时直接返回 null**
命中本树 `TreeCell` 但 `cell.getTreeItem() == null`（VirtualFlow 单元格复用/尚未绑定）时
旧实现 `return null` 且不回退，右键完全没有菜单，必须切换节点触发重新布局才恢复。

### 修复
- `FXContextMenu` 增加 `destroyItemsOnHide`（默认 **true**，其他页面行为不变）；
  `destroy()` 仅在为 true 时销毁菜单项，否则只 `getItems().clear()` 解除引用。
- `FXTreeView` 创建右键菜单时 `menu.setDestroyItemsOnHide(false)`——菜单项归树节点所有。
- `FXTreeView` 左键处理改为「`menu.hide()` + `setContextMenu(null)`」，
  **禁止 `clearContextMenu()`**（它会销毁节点菜单项）。
- 右键 filter：`items != null && !items.isEmpty()`；并整体 `try/catch/finally`，
  异常只打印、`finally` 始终 `consume()`，杜绝内置处理器弹空菜单。
- `contextMenuTargetItem`：单元格未绑定节点时按 `getTreeItem(cell.getIndex())` 行号兜底。

### 回归测试
`src/test/java/cn/oyzh/easyshell/fx/RealMouseMenuReopenTest`（**真实 Robot 鼠标**，单 Stage）：
1. 5 轮「右键 A → 左键 A 关闭 → 左键选中 B → 右键 B」，每轮断言 B 首项 `=添加视图`；
2. 右键 `getMenuItems()==null` 的节点：菜单必须为 null、无 FX 未捕获异常，且之后右键 B 仍正常；
3. 节点缓存菜单项（同一 `FXMenuItem` 实例复用）：右键 → 左键关闭 → 再右键，
   首项仍 `cached-menu` 且 `fire()` 能触发 action（`cachedClicks==1`）。
单跑 `Tests run: 1, Failures: 0, Errors: 0`（约 18s）。

### 反向验证
- 临时去掉 `setDestroyItemsOnHide(false)` 并把左键改回 `clearContextMenu()`
  → 测试精确失败 `缓存菜单项被销毁，再次右键=null`，
  日志 `[CACHED] menu=FXContextMenu showing=true items=null`
  （**菜单仍在显示但条目文本全为 null**，正是用户「看不见菜单还点不动」的现象）。
- 恢复后全绿。

### 关键教训
- 菜单**不得销毁借用来的菜单项**。`ContextMenu#getItems().clear()` 安全，
  逐个 `Destroyable#destroy()` 会把外部复用实例改成空壳。
- 树节点菜单项可能返回 `null`（接口默认实现），取用前必须 null 安全。
- 右键 filter 必须有 `finally { e.consume(); }`，否则一旦异常，
  Control 内置 handler 会用当前（可能为空的）`contextMenu` 弹空菜单，问题被掩盖。
- 弹窗菜单会遮挡其下方行：写真实鼠标探针时，每次右键前必须先用左键关闭上一个菜单，
  否则点击落在菜单上，会得出「右键无效」的错误结论（本轮踩过）。

## §51 SQLite 失效触发器阻断重命名/表设计保存 + 字段改名后立即删除矩阵（2026-12-14）

### 用户报错
1. 表右键重命名：`[SQLITE_ERROR] error in trigger trg_object_test_up1date: no such column: NEW.id [SQL: ALTER TABLE "object_test_clone_ea" RENAME TO "object_test_clone_e"]`
2. 表设计页保存：`[SQLITE_ERROR] error in trigger trg_object_test_up1date: no such column: NEW.id [SQL: ALTER TABLE "__easyshell_new_..." RENAME TO "object_test_clone_e"]`
3. 字段改名后立即删除：`[SQLITE_ERROR] table __easyshell_new_... has no column named 11112 [SQL: INSERT INTO "__easyshell_new_..." ("id", ..., "11112") SELECT "id", ..., "1111" FROM "object_test"]`

### 根因

**A. 失效触发器阻断 DDL**
SQLite ≥3.25 的 `ALTER TABLE ... RENAME TO` 会重新解析库中**全部**视图与触发器。SQLite 允许创建引用不存在 `NEW.<col>` 的触发器（建触发器时不校验 NEW 列），因此表中删除该列后触发器残留在 `sqlite_master` 中且处于失效状态；任何表重命名/重建都会触发全库 schema 重新解析而失败。原实现只对 `"error in view "` 做兜底，未覆盖 `"error in trigger "`。

**B. 字段改名后立即删除**
设计页删除字段打 `isDeleted=true` 但保留改名后的 `name`（`originalName()` 仍是库中实际旧名），并把 deleteItems 一起传入保存。`SQLiteTableCreateSqlGenerator.createTable` 会过滤 deleted 列，但 `updateTable` 生成 `INSERT ... SELECT` 数据拷贝列表时只过滤生成列和源表不存在的列，未过滤 deleted 列 → 往临时表中不存在的「新列名」写数据。

### 修复
- `ShellSqliteClient.renameTable`：错误识别扩展为 `"error in view "` | `"error in trigger "`；兜底改为卸载全库视图/触发器 → 重命名 → 用 `replaceTableReference` 改写表名引用后恢复（原实现只处理失效视图）。
- `ShellSqliteClient.updateTable`：收集与被修改表无关的视图/触发器，事务脚本开头 DROP、末尾按原定义恢复并同步改写表名引用。
- `ShellSqliteClient.updateTable` 拷贝列循环：与建表定义同步过滤 `isDeleted()`。
- 7 个方言建表生成器（MySQL/MariaDB/PostgreSQL/Oracle/SQL Server/达梦/DB2）补齐 deleted 列过滤，对齐 H2/SQLite 已有行为；Oracle 列定义与自增处理两处循环都补。

### 跨方言矩阵（字段改名后立即删除）

以 H2 为基准（`H2TableAlertSqlGenerator:93-99` 用 `blankToDefault(originalName(), getName())` 生成 `DROP COLUMN`）：

| 路径 | 结论 | 证据 |
| --- | --- | --- |
| ALTER（9 方言） | 全部 OK：DROP COLUMN 用 `originalName()` 回退 `getName()`，RENAME/MODIFY/ADD 循环跳过 deleted 列 | 各方言 `*TableAlertSqlGenerator` |
| CREATE（H2/SQLite） | 原有已过滤 deleted 列 | `H2TableCreateSqlGenerator:162-163`、`SQLiteTableCreateSqlGenerator:119` |
| CREATE（其余 7 方言） | 原缺失过滤，本次补齐 | 7 个 `*TableCreateSqlGenerator.columnHandle` |

### 回归测试

`SQLiteDesignAndDataTest` 新增 5 个用例：

1. `testRenameTableWithBrokenTrigger` — 失效触发器在无关表上，表重命名成功且触发器保留；
2. `testRenameTableWithBrokenTriggerOnRenamedTable` — 失效触发器挂载在被重命名表上，恢复时改写表引用为新表名；
3. `testRenameTableWithBrokenView` — 原有用例，确认失效视图路径无回归；
4. `testUpdateTableWithBrokenTrigger` — 表设计保存时无关表上的失效触发器不阻断临时表重建；
5. `testUpdateTableWithRenamedThenDeletedColumn` — 字段 `old_name` → 改名 `new_name` → 立即删除：保存成功、字段被删除、数据保留。

验证：IDEA 内置 Maven 3.9.16 + JDK 25，6 个相关测试类共 60 用例全绿（`Failures: 0, Errors: 0`）。

### 关键教训
- SQLite 的 `ALTER TABLE RENAME` 校验全库 schema，不只是目标表的依赖对象；兜底必须同时处理视图与触发器。
- 凡「建表定义过滤 deleted 列」处，所有基于同一列列表生成的数据拷贝/约束/索引也必须同步过滤。
- 设计页 `getName()` 是未保存的新名，`originalName()` 才是库中实际名；删除必须按 `originalName()` 定位。

## §52 外键「被引用字段」下拉空列表：SQLite 单连接方言空库名被拦（2026-12-14）

### 用户报告
表设计页新增外键，选中「引用表」后「被引用字段」下拉**是空的**。SQL Server 曾有同类修复（§6.1 / `changes/v1.2.7.md`），本次 SQLite 复现。

### 根因
公共控件 `ShellDBForeignKeyControlHelper.referencedColumnControl()` 的查询守卫：
```java
if (!supportDatabase || StringUtil.isNotBlank(dbName) || StringUtil.isNotBlank(scopeSchema)) {
    columns = client.selectColumns(new DBColumnSelectParam(dbName, scopeSchema, tableName));
}
```
防止 MySQL 拿 `null` 库名拼出 `Unknown database 'null'`。但 SQLite：`supportDatabase=true`、`supportSchema=false`、`connectSingle()=true`，而 `SQLiteForeignKey.getReferencedDatabase()` 恒为 null、`initDesignForeignKey` 的 SQLITE 分支也没回填 dbName → 两个参数都空 → 守卫 false → **`selectColumns` 根本没调用** → 下拉恒空。而 SQLite 客户端 `databaseName(null,null)` 本就兜底成 `main`，旧版停用控件也是传 `null,null` 查询的，空库名对它完全合法。

### 修复
守卫增加 `client.getDialect().connectSingle()` 条件：单连接方言（SQLite）允许空作用域查询；按库连接方言（MySQL/MariaDB）继续拦截。

### 回归测试
`ShellDBForeignKeyControlTest.sqliteReferencedColumnsQueriedWithBlankScope`：代理客户端断言 SQLite 外键选中引用表后触发一次 `selectColumns(dbName=null, schema=null, table=parent)`。SQL Server/H2 原有用例无回归。

### 关键教训
- 「空库名危险」是按库连接方言（MySQL）的特性，不能一刀切套到单连接方言（SQLite）。方言能力判断要用 `connectSingle()` / `connectByDatabase()` 而非只看 `supportDatabase()`。

## §53 SQLite 查询补全完全失效：索引就绪等待只检查一次即断链（2026-12-14）

### 用户报告
SQLite 查询页 SQL 补全**完全不出现**（其他数据库正常）。

### 根因
`ShellDBQueryPromptPopup.handleToken()` 的索引就绪等待：
```java
TaskManager.startDelay(() -> {
    if (this.token == current && shellEditor.isIndexReady()) {
        this.handleToken(editor, attempt + 1);
    }
}, 100);
```
`TaskManager.startDelay` 是**一次性**任务。延迟回调里再判一次「已就绪」才递归：若 100ms 时索引**未**就绪，链条直接终止，既不重排也不调 `super.handlToken()` → 连关键字候选都不生成。SQLite 索引是**首次补全才懒加载**（`activateIndex` → `updateIndex` 逐表 `PRAGMA table_xinfo` + 视图 `showCreate`），加载窗口常超过 100ms；用户敲完 SQL 停下时最后一次 token 的提示永久丢失，表现为「完全失效」。其他方言索引通常在查询页打开时就已预热，不易触发。

注释写的是「每 100ms 重试最多 20 次」，实际只有「已就绪」时才推进，`attempt<20` 形同虚设。

### 修复
延迟回调去掉 `&& shellEditor.isIndexReady()`，只要 token 未变就递归重排，由递归入口重新判断就绪，直到就绪或达到 20 次上限。

### 回归测试
`ShellDBQueryPromptPopupRetryTest`（真实 JavaFX 线程 + 后台延迟任务）：伪造编辑器前两次 `isIndexReady()` 返回 false、第三次 true，断言最终进入父类 `handlToken` 生成提示。反向验证：还原缺陷后精确失败 `索引就绪后必须生成补全提示（实际调用次数=0）`。

### 关键教训
- 一次性延迟任务实现「轮询重试」必须在回调里**无条件重排**，就绪判断交给递归入口；把就绪判断放进回调条件会让重试链在第一次未就绪时永久断裂。
- 懒加载索引的方言（SQLite）比预热索引方言更容易暴露此类时序 bug；补全等待逻辑必须对所有方言一视同仁地验证。

## §54 SQLite 转储默认文件名出现 null（2026-12-14）

### 用户报告
SQLite 转储数据时，数据库输入框为空，保存对话框默认文件名变成 `null_full.sql`。

### 根因
SQLite 树是扁平结构、无库节点：`ShellSqliteViewFactory.dumpData()` 把库名硬编码为 `null` 传给统一转储页；`ShellDBDataDumpController` 直接把这个 `null` 写进「数据库」输入框，并在拼默认文件名时用 `name += "_full"`——Java 字符串语义下 `null + "_full"` 得到 `"null_full"`。SQLite 客户端本身会把空库名归一化为 `main`，但该归一化只作用于 SQL，不作用于文件名。旧的 SQLite 专用转储页（已停用）明确写了 `setText("main")`，统一改造时这步丢失。

对照：MySQL/PostgreSQL/H2 的树节点都能给出真实库名/作用域；导入/导出/传输页都对空作用域做了 `adapter.defaultScope(client)` 兜底，唯独转储页没有。

### 修复
- `ShellSqliteViewFactory.dumpData()`：传 `client.defaultDatabaseName()`（SQLite 返回 `main`）。
- `ShellDBDataDumpController` 双层兜底：
  - 初始化时用 `StringUtil.blankToDefault(scope, adapter.defaultScope(dbClient))` 填库名输入框；
  - 抽出 `defaultDumpFileName(...)`，库名/表名为空统一回退 `dump`，避免任何方言残留空作用域时拼出 `null_full.sql` / `_full.sql`。

### 回归测试
`ShellDBDataDumpControllerTest` 新增 2 例：库名为 null/空串时默认文件名为 `dump_full.sql` / `dump_structure.sql`；表级转储正常取表名、表名为空同样兜底。既有的 `appendDumpExtension` 4 例无回归。

### 关键教训
- 文件名拼接属于 UI 层，不走客户端的库名归一化；凡从树节点拿作用域的地方，无库节点的方言（SQLite）必须显式给默认库名。
- 字符串 `+` 拼接遇到 null 会静默产生 `"null..."` 文件名；默认文件名构造必须统一做 blank 兜底。

## §55 例程参数公共基类重构退化：函数/过程参数未强制 IN 且模式下拉未禁用（2026-12-15）

### 现象
`fbafc211a` 把各方言重复的例程参数逻辑提炼到 `ShellDBRoutineParamBase` 后，`SqlServerDesignUiTest.functionParametersAreAlwaysInputOnly` 失败 `expected:<[IN]> but was:<[OUT]>`；`Db2FunctionParamDefinitionTest.functionParamForcesInAndOmitsMode` 在反向验证中同样暴露。

### 根因
旧 SQLServer/DB2/MariaDB/MySQL 的 `setFunctionParam(boolean)` 都在函数参数时 `setMode("IN")`，`getModeControl()` 也强制 `setMode("IN")` 并 `setDisable(functionParam)`；提炼为公共实现时只保留了赋值 `this.functionParam = functionParam`，`modeInputOnly()` 恒 `false`，`getModeControl()` 不强制、不禁用。

### 修复（`ShellDBRoutineParamBase`）
- `setFunctionParam(true)` 强制 `setMode("IN")`；
- `modeInputOnly()` 返回 `isFunctionParam()`；
- `getModeControl()` 在函数参数时先 `setMode("IN")` 再 `setDisable(true)`（与旧各方言行为一致）。

### 回归与反向验证
- `Db2FunctionParamDefinitionTest`（5 PASS）、`SqlServerDesignUiTest`（15 PASS，含统一表设计页加载）、`ShellDBTableDesignUiTest`（10 PASS）、`RoutineParamLocalTest/RoutineParamLiveMatrixTest` 同跑全绿。
- 反向：注释掉 `setFunctionParam` 强制 IN → 精确失败 `expected:<[IN]> but was:<[OUT]>`（两处），恢复后全绿。

### 关键教训
- 提炼重复 UI/参数逻辑时必须逐方言对照旧实现，确认「强约束 + 禁用」这类行为迁移到公共基类，不能只迁移字段赋值。

## §56 函数参数模式能力更正：仅 MySQL/SQL Server 仅 IN，MariaDB/DB2 等支持 OUT/INOUT（2026-12-15）

### 更正 §55
§55 把「旧 SQLServer/DB2/MariaDB/MySQL 都强制函数参数 IN」整体恢复为公共基类无差别强制 IN，口径过宽。逐个数据库实测与官方文档确认：

| 方言 | 函数参数模式 | 依据/实测 |
|---|---|---|
| MySQL 8 | 仅 IN（显式 `OUT`/`INOUT`/`IN` 均 1064 语法错） | 实机 `silly_hamilton` MySQL 实测 |
| SQL Server | 仅 IN（`OUTPUT` 在 CREATE FUNCTION 报 Msg 181） | 实机 `easyshell-sqlserver` 实测 |
| MariaDB ≥10.8 | IN/OUT/INOUT（MDEV-10654）；OUT/INOUT 函数不能出现在 SELECT/DML，需 `SET @r = fn(@a)` 调用 | 实机 MariaDB 12.0.2 创建并 `SET` 调用写回验证 |
| DB2 LUW 11.5 | IN/OUT/INOUT（仅编译型 SQL 标量函数，体必须 `BEGIN ... END`，`BEGIN ATOMIC` 报 SQLSTATE 42703/42613） | 实机 `easyshell-db2` 实测 |
| Oracle/PostgreSQL/达梦 | IN/OUT/INOUT（达梦、Oracle 的 SELECT 调用函数不支持 OUT 模式） | 官方文档/既有实现 |

### 修复
- `ShellDBRoutineParamBase`：新增 `functionParamsInputOnly()` 仅对 `MYSQL`/`SQLSERVER` 返回 true；`setFunctionParam`、`modeInputOnly()`、`getModeControl()` 只在这两个方言且 `functionParam` 时强制 IN 并禁用下拉。删除 MariaDB/DB2 对 `modeInputOnly()` 的仅输入覆盖（原代码以整段注释保留说明）。
- `Db2RoutineParam.getDefinition`：函数默认 IN 仍省略关键字，OUT/INOUT 输出 `OUT ` / `INOUT `。
- `ShellDb2Helper`：
  - `buildRoutineDdl` 检测到函数参数含 OUT/INOUT 时改用 `BEGIN ... END`（`normalizeDb2RoutineBody(definition, false)`），普通例程仍 `BEGIN ATOMIC`；
  - `extractRoutineBody` 同时匹配 `BEGIN` / `BEGIN ATOMIC`（目录中输出参数函数 TEXT 为 `BEGIN ... END`）；
  - 新增 `parseRoutineParamModes(createDefinition)` 从 `SYSCAT.ROUTINES.TEXT` 解析函数参数方向（JCC `getProcedureColumns`/`getFunctionColumns` 不返回函数参数方向，`SYSCAT.ROUTINEPARMS` 无模式列）。
- `ShellDb2Client.listRoutineParam`：函数参数模式改由上述 DDL 解析得到，过程仍用驱动元数据并回退 DDL 解析。
- MariaDB 函数 CREATE/ALERT 生成器：参数仅非 `IN` 时输出模式关键字（`OUT`/`INOUT`），保持旧版本兼容；`ShellDBParamModeUtil` 注释同步更正。

### 回归与反向验证
- 新增 `FunctionParamModeTest`（2 用例）：UI 模式下拉项/禁用状态按 7 方言断言；MariaDB 函数创建/修改 SQL 保留 OUT/INOUT。反向把 `functionParamsInputOnly()` 改为恒 true → 精确失败 `Function param mode expected:<[OUT]> but was:<[IN]>`，`Db2FunctionParamDefinitionTest` 同样精确失败。
- 新增 `MariadbClientContractIntegrationTest.functionParameterModesSupportOutAndInout`：真库创建 OUT/INOUT 函数并回读模式。反向恢复生成器 `getDefinition(false)` → 生成 SQL 丢失 `OUT`/`INOUT` 断言失败。
- 新增 `Db2ObjectLifecycleClientIntegrationTest.functionWithOutputParamsSupportsModes`：真库创建 IN/OUT/INOUT 函数、校验 DDL 使用 `BEGIN ... END` 且回读三模式。反向强制 `BEGIN ATOMIC` → DB2 报 `SQLCODE=-206 SQLSTATE=42703 SQLERRMC=P_OUT`。
- `Db2DdlSyntaxTest`、`Db2SpecificNameTest`、`Db2FunctionParamDefinitionTest`、`SqlServerDesignUiTest`、`ShellDBRoutineDesignUiTest`、`RoutineParamLocalTest`、`RoutineParamModeStatusTest`、`RoutineParamCharsetDefinitionTest`、`RoutineParamLiveMatrixTest` 全绿；MariaDB/DB2 真库类全绿。

## §57 数据库跳板机/代理真库矩阵与代理适配缺陷（2026-12-16）

### 新增测试
`qa/network/DbJumpProxyLiveMatrixTest`：
- 设施：跳板 `qa-sftp`（127.0.0.1:2222，root/123456）、二级跳板 `easyshell-qa-jump2`（从一级经 `host.docker.internal:2223`）、代理 `easyshell-proxy-{http-open,http-auth,socks-open,socks-auth}`（31280–31283，认证 `proxyuser/proxy-pass`）。
- 方言：MySQL/MariaDB/PostgreSQL/SQL Server/Oracle/DB2/达梦/H2。H2 仅直连；跳板/代理单元格显式 SKIP（“ShellH2Client 未接入跳板机/代理能力”）。
- 每格：连接 → 探针查询 → CREATE TABLE → INSERT → SELECT 回读 'ok' → DROP TABLE；认证代理额外验证错误密码快速失败；跳板不可达（本机未监听端口）快速失败。跳板/代理目标用宿主机不可解析地址，成功 SQL 即证明流量真实经过跳板/代理。
- 结果：**71 PASS / 0 FAIL / 7 SKIP**；`stressConcurrentTransports`（4 种传输 × 7 方言交叉并发，threads=8、iterations=4）**112/112、0 失败**。

### 本轮修复的 4 个代理适配缺陷
- PostgreSQL 42.7+：`PGStream` 调无参 `socketFactory.createSocket()`；`ShellPostgresqlProxySocketFactory` 补 `@Override createSocket()` 并以 targetHost/targetPort 调 `ShellProxyUtil.createSocket`。`ShellPostgresqlConnManager` 的 `socketFactoryArg` 扩为 `protocol|host|port|user|password|timeout|targetHost|targetPort`，且构造器从 user/password 推 `authType`（否则认证代理报 401）。
- SQL Server 13.x：`IOBuffer` 通过 `socketFactoryClass`/`socketFactoryConstructorArg` 创建 socketFactory，随后无参 `createSocket()`；`ShellSqlServerProxySocketFactory` 同 PG 补无参重载/8 段参数/authType；`ShellSqlServerConnManager.initConnection` 原先未写入任何 socketFactory 属性，现按代理配置注入两者。
- DB2：`ShellDb2ConnManager.configureProxy` 原用 `ShellDb2ProxyTunnel`（HTTP 挂起）+ 系统 SOCKS 属性，改为 `ShellDBProxyTunnel`，并在 `initConnection` 用 `rewriteProxyConnectionString` 把 URL 的 `//host:port` 改写为 `//127.0.0.1:localPort`，关闭仍经 `ShellDb2ConnectionWrapper` 释放隧道。
- 达梦：`ShellDamengClient.initClient` 原只把代理写入 DBConnConfig 而 `ShellDamengConnManager` 不消费（静默直连），改为与 MySQL 一致的 `ShellDBProxyTunnel` + `127.0.0.1:localPort`，并在 `close()` 释放。

### SOCKS5 IP 字面量 + 分包修复（base-common）
- 根因：`ProxyUtil.socks5Handshake(Socket...)` 把 targetHost 一律按域名 ATYP=0x03 发送，dante 对 IP 字符串也做 DNS 解析；Docker DNS 偶发超时（约 5s）导致代理连接卡死，`ShellDBProxyTunnel` 静默关闭本地连接后，MariaDB 驱动报 `Could not connect to 127.0.0.1:52964 : unexpected end of stream, read 0 bytes from 4`。旧实现还对每个回复只 `read(buffer)` 一次，分包/残留响应字节会误判协议错误或污染后续数据库握手。
- 修复：IPv4 字面量编码 ATYP=0x01+4 字节、IPv6 编码 0x04+16 字节、域名才用 0x03；认证方法/认证结果/连接响应全部 `readFully`，连接响应按 ATYP 读完整绑定地址+端口。
- 验证：`base-common` `ProxyUtilHandshakeMessageTest` 新增 `encodesIpv4LiteralAsIpv4AddressType`（断言请求 ATYP=0x01、地址 10.20.30.40、端口 3306 且响应后首字节 'Z' 不被吞）与 `handlesFragmentedRepliesAndDomainTarget`（分片回复成功）。反向令 IPv4 分支走域名路径精确失败 `expected:<1> but was:<3>`；恢复后 4/4 PASS。直连探针旧实现 8 线程×150 次 socks-auth 到 MariaDB 失败 69 次，修复后 960 次 0 失败、耗时由约 10s 降至 <1s。

## §58 数据库受限子用户权限矩阵（2026-12-16）

### 新增测试
`qa/permission/SubUserPermissionLiveMatrixTest`：
- 方言：MySQL/MariaDB/PostgreSQL/SQL Server/Oracle/DB2/达梦/H2（8）。
- 夹具：管理员建唯一后缀受限子用户，仅授予登录（Oracle/达梦 `CREATE SESSION`）与 T1 的 `SELECT, INSERT`；同时建未授权表 T2；T1/T2 各种子行。
- 步骤（每方言 11 格）：setup → connect → select-granted（读到 seed）→ insert-granted（写入并回读）→ update-denied → delete-denied → drop-table-denied → select-ungranted-table-denied → create-table-denied → wrong-password-rejected → cleanup。被拒步骤后由管理员回读 seed 且表仍存在；cleanup 严格断言 DROP 成功且 DB2 OS 用户删除成功。
- 合理错误白名单：MySQL/MariaDB 1142/1044/1143/1227 或 `COMMAND DENIED`；PG `42501`/`permission denied`/`must be owner`；SQL Server `permission was denied`/`3701`；Oracle `ORA-01031`/`ORA-00942`；DB2 `SQL0551N`/`SQL0204N`/`SQLSTATE=42501`；达梦权限错误码/中文权限提示；H2 `90096 Not enough rights`。NPE/ClassCast/超时/EOF 明确判非合理错误。
- 结果：**88 PASS / 0 FAIL / 0 SKIP**；`restrictedSubUserStress`（threads=12、iterations=8，48+16=64 任务）**64/64、0 失败**；每任务仅首轮验证错误密码，避免 Oracle `FAILED_LOGIN_ATTEMPTS=10` 锁号。

### 方言坑
- DB2 用户是 OS 账号：需 `docker exec easyshell-db2` 执行 `useradd/chpasswd`，授权 `GRANT CONNECT ON DATABASE TO USER`，清理 `userdel -r`。
- PostgreSQL 先 `DROP TABLE` 再 `DROP OWNED BY role` 撤销 schema/对象授权依赖，最后 `DROP ROLE`；否则报 objects depend on it。
- H2 TCP 模式支持 `CREATE USER ... PASSWORD` 与对象级 `GRANT SELECT, INSERT ON PUBLIC.t TO u`，子用户拒绝错误为 `90096`，错误密码 `28000`。H2 子用户可连续并发写不同主键；测试后需 `DROP USER IF EXISTS`。
- 产品 `DBQueryResults.isSuccess()` 仅由顶层 `errMsg` 判定，单语句失败只落在 `results[i].isSuccess()/msg`；断言必须逐 result 检查，否则权限失败会被误判成功。
