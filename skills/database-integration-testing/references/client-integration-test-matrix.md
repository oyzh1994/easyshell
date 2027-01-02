# Client Integration Test Matrix

Build one live integration class per database adapter. Use unique schemas and reset
fixtures between tests, but never bypass the client for business operations.

## Entry-point rule

Allowed for business assertions:

- `client.executeSql(...)` and `client.executeSqlSimple(...)`
- `client.selectColumns(...)`, `client.selectRecords(...)`
- `client.viewColumns(...)`, `client.viewRecords(...)`
- `client.insertRecord(...)`, `client.updateRecord(...)`, `client.deleteRecord(...)`
- import/export/transport handlers backed by that client

Direct JDBC is reserved for proving a server limitation, constructing an external
failure, or inspecting behavior the client intentionally does not expose.

## Data-workflow UI entry

Import/export/dump/run-file/transport now reach the database through the page adapters, not
by calling a dialect handler directly:

```
controller/db/data/ShellDBData*Controller
  → ShellDataAdapters.of(client)            // one adapter per dialect
  → adapter.scopes/objects/exportObjects/columns/version/defaultScope
  → adapter.create*Handler(client, scope) + adapter.apply*Handler(...)
  → Data*Handler.doAction()
```

A handler-level test proves the handler, not the page. Cover both: pass the page's
`ShellDBDataExportTable`/`ShellDataImportFile`/`ShellDataExportOptions` through
`apply*Handler`, then assert the file the user chose and the rows the user sees.

### Transport: build the object map the way the page does

`ShellDBDataTransportController.collectObjects()` always puts **every** capability key into the
map, using an empty list when nothing is checked. `ShellDataTransportSelection.contains` treats
`null` as "legacy caller, fill in dependencies" and an empty list as "nothing selected", so a test
that only puts the keys it cares about silently exercises the `null` path and hides selection bugs.

```java
// faithful to the page: all capability types present, unselected == empty list
for (ShellDataObjectType type : adapter.capabilities().transportObjects()) {
    objects.put(type, selection.getOrDefault(type, List.of()));
}
```

Always assert the negative direction too — "I only checked the function, so the sequence must
**not** be in the target". A handler that iterates the whole schema instead of the selection
passes the positive assertion and only fails the negative one (PostgreSQL `transportSequences`
and SQL Server `transportSequences` did exactly this, one dialect apart). The fixes were
independently required, so audit **every** object family of **every** dialect rather than
trusting that one handler's shape carries over.

Also note that a transported trigger can only be proven by behaviour: include the side table
the trigger writes in the table selection, insert a row in the target scope, and assert the
side table of the *target* scope grew while the source scope's did not.

## Complex-type fixture

Include the types the database actually supports:

| Family | Suggested coverage |
| --- | --- |
| Integer | SMALLINT, INTEGER, BIGINT, maximum safe value |
| Exact decimal | large DECIMAL precision and nonzero scale |
| Approximate number | REAL, DOUBLE, DECFLOAT if supported |
| Character | fixed CHAR padding, VARCHAR, Unicode, quote, empty string |
| LOB/text | CLOB longer than one literal chunk |
| Binary | fixed BINARY, VARBINARY, BLOB longer than one chunk |
| Date/time | DATE, TIME, TIMESTAMP precision |
| Structured | native XML, JSON, object/array where supported |
| Generated | identity and default timestamp/current value |
| Nullability | NULL distinct from empty string |

Do not mark the adapter complete if only scalar integers and strings were tested.

## Mandatory scenarios

### Query

- Query the table through `executeSql`.
- Assert result metadata, row count, updatability, and every complex value.
- Assert materialized values no longer depend on an open `ResultSet`.

### View

- Create a view over the complex table.
- Load metadata through `viewColumns`.
- Query through `viewRecords` and through `executeSql`.
- Assert all supported complex values.
- For a single-table view, assert that base generated columns and primary-key columns
  are reflected in `viewColumns`; do not leave them writable or keyless merely
  because the DB2 view catalog does not copy those flags.
- If the view cannot update, assert the database's actual read-only metadata instead
  of forcing editability.

### Record editing

- Insert with the client using all supported complex types.
- Recreate the UI add-row flow: initialize every column from metadata defaults,
  then insert. Assert no default value remains a JDBC `Clob`, `Blob`, or `SQLXML`.
- Reload with `selectRecords` and assert values.
- Update every writable field with changed values and assert the round trip.
- Delete through the client and assert the row is gone.
- Cover identity return and null binding.
- Keep decimal editor values in their original compact text while editing. A scale
  limit is a maximum number of fraction digits, not a request to pad every value
  (`33` must remain `33`, not become `33.0000`, otherwise the next decimal point is
  rejected as a duplicate). Verify with both text replacement and JavaFX key events.
- Count decimal precision by numeric digits only. Sign and decimal point do not
  consume `DECIMAL(p)` / `DECFLOAT(p)` precision, so values such as
  `12345678901234.5678` and `1234567890.123456` must be accepted through both
  typing and paste/replace paths.

### Import/export

Export and read back each supported format. A practical baseline is:

- CSV
- JSON
- XML
- delimited TXT
- XLSX
- SQL
- HTML report

For each importable format, recreate the target table, import, reload through the
client, and assert every complex value. Validate SQL files through the run-SQL-file
handler. Check that large CLOB/BLOB and precision-heavy decimals survive.

When a tabular format cannot distinguish NULL from empty string, use a database-
specific sentinel and decode it in the import handler. Test literal sentinel text too.
Do not silently collapse NULL into `''`.

### Transport

- Transport a complex table between two schemas.
- Transport its view as well.
- Verify target table metadata can recreate the source DDL.
- Query transported table and view through the client.
- Assert values, identity, defaults, LOBs, binary, XML, and exact numeric precision.

## Failure patterns worth checking

- `Lob is closed`: materialize CLOB/BLOB/XML while the result set is open.
- Closed Lob inside a column default: catalog `DEFAULT` values may themselves be
  CLOB/XML objects; materialize metadata defaults before storing them on the column.
- `JDBC type 0`: do not pass `Types.NULL`; use the real type or `setObject(null)`.
- Integer PK refresh fails with `BigInteger -> Integer`: route record rehydration,
  update, and delete predicates through the client's typed bind helper instead of
  direct `setObject`.
- Fixed `BINARY(n)` exceeds `SQLSTATE 22001`: pad short values deterministically,
  reject oversized values before executing SQL, and include the column/limit in the
  validation message.
- Generated columns fail with `SQLSTATE 42601` after the expression: do not append
  `NULL`/`NOT NULL` to DB2 `GENERATED ALWAYS AS (...)`. Quote unquoted expression
  identifiers that match quoted table columns, for example `concat(a,b)` must become
  `concat("a","b")` when `a` and `b` were created with quoted lowercase names.
- Trigger creation fails with `SQLSTATE 42601` pointing at `END`: DB2
  `BEGIN ATOMIC ... END` requires the final internal statement to end with `;`,
  while the outer `END` must not. Normalize raw trigger/routine bodies and execute a
  live create-trigger/insert test, not only a string-format assertion.
- `BEFORE` trigger creation fails with `SQLCODE=-797`: DB2 permits cross-table DML
  in a `BEFORE` trigger only inside a compiled compound (`BEGIN ... END`).
  `BEGIN ATOMIC` is valid for `AFTER` triggers but unsupported for this `BEFORE`
  case; select the compound form from trigger timing and prove it by firing the
  trigger live.
- Trigger creation fails with `SQLCODE=-204` on the trigger name: do not emit
  `DROP TRIGGER` in the create-table path. New tables cannot own an existing trigger;
  reserve drop-and-recreate ordering for the alter-table path.
- Adding a column with a default fails with `SQLCODE=-104` around `DEFAULT` and
  `NULL`: DB2 requires nullability before the default clause. Generate
  `... NULL DEFAULT ...` or `... NOT NULL DEFAULT ...`.
- A comment on a newly added column is missing after save: created columns must emit
  their comment even when the comment setter had no prior value to report as changed.
- `executeSql` reports overall success despite a statement failure: aggregate the
  per-statement SQL exception into `DBQueryResults.errMsg`, and make integration
  tests assert both aggregate success and individual result success.
- Altering a column fails with `SQLCODE=-478` / `SQLSTATE 42893` naming an index:
  DB2 will not change an indexed column while the index exists. Drop every index
  referencing the structurally changed column first, alter columns, then recreate
  unchanged indexes and changed indexes; verify all index names and the new type live.
- Recreating an index after a DB2 column drop or type change fails with
  `SQLCODE=-668` and `SQLSTATE 57007`, reason 7: the table is `REORG PENDING`.
  Generate `CALL SYSPROC.ADMIN_CMD('REORG TABLE ...')` after column changes and
  before rebuilding indexes. Execute this `CALL` with `Statement.execute`, since
  `executeUpdate` cannot consume its result set.
- Insert fails with `SQLCODE=-723`, inner `SQLCODE=-746` / `SQLSTATE 57053` when
  triggers write another table: do not prepare the insert with named generated-key
  columns. Execute a normal prepared insert, then read `IDENTITY_VAL_LOCAL()` for the
  outer identity and `PREVIOUS VALUE FOR` for sequence-backed keys. Cover both
  `BEFORE` and `AFTER` triggers that write the same side table in a live test.
- Normal inserts fail with a compound `BEGIN INSERT ... RETURNING ... INTO`: DB2 does
  not accept Oracle's insert-returning block. Use JDBC prepared statements with a
  named generated-key column for every insert path, not only LOB/complex inserts.
- Table design preview is empty after enabling auto-increment in DB2: verify the UI
  default is native `IDENTITY`, not the legacy `SEQUENCE_TRIGGER` label. The
  generator must still map stale legacy metadata to executable IDENTITY DDL for
  create and alter, and a live test must prove `SYSCAT.COLUMNS.IDENTITY='Y'` and a
  generated-key insert.
- Insert fails with `SQLSTATE 23502` on a primary key and the catalog shows
  `IDENTITY=N`: an ordinary user-entered primary key must be included in
  `DBRecordData` and the INSERT column list. Only identity keys and sequence-backed
  defaults may be omitted. Cover a manually entered `VARCHAR` primary key in the
  add-row path for every SQL adapter. Omitting every column merely because it is a
  primary key produces false `SQLCODE=-407` failures; H2/SQLite already implement
  the correct filtering, while Mongo uses its map-based write path and is excluded.
- Empty string becomes NULL: preserve it in delimited/XML/Excel paths explicitly.
- Decimal overflow fails with DB2/JCC `SQLCODE=-4220` / `SQLSTATE=22003` and an
  opaque BigDecimal conversion message. Before binding `DECIMAL(p,s)`, round to the
  declared scale and reject values whose integer digits exceed `p-s`. Keep the
  legal boundary (`DECIMAL(18,4)` accepts `-99999999999999.9999`, rejects
  `-1.0E14`). Do not apply this fixed-scale rule to `DECFLOAT`.
- DDL clause rejected: validate table-space/index/long clause syntax live.
- Duplicate `CREATE VIEW`: normalize catalog text whether it contains the full DDL or
  only the query body.
- Format silently imports zero rows: map `xlsx` to the handler's `excel` type.
- `adapter.columns(...)` empty for a view: the SQL Server implementation joins
  `SYS.TABLES`, so views never match. Only the export page calls `columns()`, and its
  object list comes from `exportObjects()` (physical tables only), so this is a boundary
  rather than a defect — assert it explicitly instead of copying the view column count
  from a dialect whose catalog covers both. PostgreSQL's catalog does, so the same
  assertion is not portable.
- Provider test accidentally uses classpath: verify through a temporary isolated
  provider registry and restore the application provider afterward.
- Unchecked objects still transported: a transport handler that iterates the whole
  schema instead of the page selection moves everything even when the user cleared the
  list. PostgreSQL and SQL Server both had this in `transportSequences`, which read
  `selectSequences(...)` and never `this.sequences`. Audit every object family in every
  dialect, not just the one that failed first: types went through
  `ShellDataTransportSelection.contains(...)` correctly while sequences did not.
  Assert the negative direction as well; when reverting the fix, the guard must go red
  with `expected null, but was:<PostgresqlSequence@...>` / `<SqlServerSequence@...>`.
- Phantom dump gap: before adding a `dump<ObjectFamily>()` step, check whether the
  dialect's `showCreateTable` already appends that family (PostgreSQL and SQL Server
  both append `CREATE [UNIQUE] [CLUSTERED|NONCLUSTERED] INDEX`). A redundant step
  duplicates the statement in the dump and only survives because of the preceding
  `DROP ... IF EXISTS`. Only metadata-driven dialects (Dameng, Oracle — both
  `DBMS_METADATA.GET_DDL('TABLE', ...)`) and dictionary-driven ones that rebuild the
  DDL by hand need an explicit index step.
- Single-table dump is not strictly single-table: SQL Server's `dumpType == 2` branch
  calls `dumpType()` before dumping the selected table, so the file carries every
  custom type in the scope. Treat that as intended (types are table dependencies), but
  do not assert "no other objects" against the whole file — assert on the other tables.
- Index silently missing after restore: Dameng's `showCreateTable` comes from
  `DBMS_METADATA.GET_DDL('TABLE', ...)`, which carries columns and constraints but not
  plain indexes. A dump step is required. When adding it, skip indexes that back a
  `P`/`U` constraint (`ALL_CONSTRAINTS.INDEX_NAME`, Dameng system names look like
  `INDEX33593929` and are `INDEX_TYPE != 'PRIMARY'`), because the table DDL already
  creates them and Dameng rejects a second index over the same column list
  (`此列列表已索引`). With `continueWithErrors=false` that aborts the whole restore.
- Run-file replay reorders data: a line-based handler that queues `INSERT` lines and
  flushes only at EOF applies the data *after* views/triggers are created. Dameng's
  handler did this, so restore-time inserts fired the restored trigger (audit row count
  `1` expected, `3` observed) and any "seed then create view" script broke. Flush before
  every non-INSERT execution point, except inside a `SET IDENTITY_INSERT` window.
- Oracle dump loses plain indexes too: `DBMS_METADATA.GET_DDL('TABLE', ...)` has no
  index section (its `selectIndexes` already filters constraint/LOB/domain/function-based
  indexes, so no extra filtering is needed). Emitting `DROP INDEX` in the dump needs
  `ORA-01418` added to the tolerated codes of `ShellOracleHelper.buildDropIfExistsSql`,
  otherwise the "drop if exists" block raises on a target without that index.
- One index per column list: Oracle (`ORA-01408`) and Dameng (`此列列表已索引`) reject a
  second index over the same column list. A lifecycle test that "clones" an index must
  target a different column list than the fixture's index, otherwise the very first
  `CREATE UNIQUE INDEX` fails before anything is asserted.
- Dictionary-rebuilt table DDL silently drops whole families: DB2's
  `ShellDb2Helper.readTableConstraints` read only `SYSCAT.TABCONST.TYPE IN ('P','U')`, so
  every `CHECK` constraint disappeared from dump, transport and clone. When a dialect
  rebuilds DDL from the catalog rather than from a metadata API, enumerate the families
  it *claims* to support (PK, UNIQUE, CHECK, FK, index, identity, generated) and assert
  each one survives a restore. For DB2 the check text lives in `SYSCAT.CHECKS.TEXT`
  (`SYSCAT.TABCONST` has no expression) and may carry a trailing `;`.
- `CHECK` on a generated column cannot be recreated: DB2 rejects it with
  `SQLCODE=-548` / `SQLSTATE=42621` in both `CREATE TABLE` and
  `ALTER TABLE ... ADD CONSTRAINT`. Such a constraint is redundant with the generated
  expression, so skip it by generated-column name instead of aborting the whole restore.
  Probe it directly: build a two-column table with `GENERATED ALWAYS AS` plus a matching
  `CHECK`, and confirm the failure is the database's, not the DDL builder's.
- Sequence dump with no body: DB2's `selectSequencesSimple` sets `full=false` and
  therefore never fills `createDefinition`, so the dump emitted `DROP SEQUENCE` without a
  `CREATE SEQUENCE` and every sequence vanished on restore. Prefer the full query
  (`DBSequenceSelectParam.setFull(true)`) whenever a handler needs the DDL.
- Empty definition executed as SQL: `getIndexDefinition` checked `isNotBlank` *before*
  stripping the `;` terminator, so a metadata result of `";"` skipped the catalog
  fallback and the caller ran an empty statement (`DB2 -4462 未使用标记来传递 SQL`).
  Strip first, then decide, and still guard `isBlank` at the call sites.
- Placeholder literals leaking into SQL: DB2's XML reader substitutes
  `__EASYSHELL_NULL__` / `__EASYSHELL_EMPTY__`, and the binding write path decodes them
  while the batch-SQL path did not, so `INSERT ... VALUES ('__EASYSHELL_NULL__')` hit a
  `DECIMAL` column (`SQLCODE=-420`). When one handler has two write paths, assert the
  same NULL / empty-string semantics on both.

## Environment prerequisites

- Call `ShellJdbcDriverContext.initialize()` in `@BeforeClass` of every live test
  class. Without it the class never triggers the context static block, the provider
  manager stays unconfigured, and every connection fails with
  `JDBC provider manager is not configured` even though the database is reachable
  from a plain JDBC test. Treat this message as a test-environment defect, not a
  driver or network problem.

## Contract-layer failure patterns

The shared `DBClient` contract is where uplifted defaults live, so a live test can
fail inside fx-db rather than in the dialect client. Check these first.

- `UnsupportedOperationException` from `DBBaseObject.putData` /
  `ImmutableCollections$MapN.put`: the test path built a `DBIndex`, `DBType`
  or similar interface with an anonymous subclass (`new DBIndex() {}`). Interface
  defaults return `Map.of()` for `currentData()`/`originalData()`, so the first setter
  throws. Use the mutable bases `cn.oyzh.fx.db.index.DBIndexBase` /
  `cn.oyzh.fx.db.type.DBTypeBase` (they extend `DBObject`) whenever fx-db needs
  a temporary object for a by-name operation such as `dropIndex`.
- `DROP INDEX` syntax error near the qualified index name: MySQL/MariaDB/SQL Server
  accept `DROP INDEX idx ON db.table` and reject a qualified index name, while
  PostgreSQL/H2/Oracle/DB2/DM want `DROP INDEX db.idx`. Do not override
  `dropIndex(DBIndex)` per dialect; the shared template branches on
  `DBDialect.indexDropOnTable()`, and the `ON`-table branch looks up the owning table
  when the caller supplied only an index name.
- Event DDL ends with `+ INTERVAL '0' null`: a single-occurrence event read back from
  `INFORMATION_SCHEMA.EVENTS` can carry `INTERVAL_VALUE=0` with a null
  `INTERVAL_FIELD`. Emit an interval clause only when both the value is positive and
  the field is non-blank (`DBClient.eventIntervalClause`).
- Shared-vs-dialect audit: assert uplifted behavior through the shared helper, not by
  scanning dialect source text. A source-text assertion such as
  `source.contains("textField.setValue(suggestSize);")` starts failing as soon as the
  logic moves into `ShellDBColumnControlHelper`; assert the shared helper content once
  and then assert each dialect delegates to it.
- `existTrigger` returning false for a dialect that keys triggers by a single scope:
  the shared template must write the scope through `applyScope(param, database, schema)`
  before querying, otherwise a caller passing only `(database, null)` leaves the
  dialect's scope field empty. When the template is fixed, delete the per-dialect
  override instead of keeping two implementations.
- `Cannot invoke "Object.hashCode()" because "key" is null` in `DBConnManager`: the
  scope cache keyed by `(database, schema)` returned `null` when both were null, and a
  `ConcurrentHashMap` rejects a null key. PostgreSQL `existSchema(null, schema)` hits
  this first. The key helper must return an internal empty-key constant, never `null`.
- `NullPointerException` in `DBColumnUtil.isIdentityAutoIncrementType` while dumping
  types: the identity-type sets are built with `Set.of(...)`, whose `contains(null)`
  throws instead of returning false. Guard the type name for null first.
- Exported JSON/JSONB column value comes back with doubled quotes or backslashes
  (`assertTrue(value.endsWith("\""))` fails): the formatter already runs
  `TextUtil.escape` and then the type-aware serialization escapes again. The writer
  should call `ShellDBDataFormatter.jsonRawValue(column, value, config)`; the base
  implementation delegates to `parameterized`, and a dialect whose driver already
  returns raw JSON text for such columns overrides it to apply only its value
  normalization.
- Format round-trip assertion fails on a NULL source row: `String.valueOf(null)` is the
  string `"null"`, so a "must look like JSON text" assertion misfires. Check the source
  column for NULLs, assert the imported NULL count matches for structured formats
  (json/xml/excel), and treat `null`, blank and `"null"` as equivalent empty values for
  csv/txt, which cannot distinguish NULL from an empty string.
- `SQLServerException: The object 'PK__...' is dependent on column` while altering a
  primary key column: SQL Server must drop the PK constraint, alter the column, then
  re-add it. The generator keyed that precondition on `param.isExistPrimaryKey()`, a flag
  only MySQL/MariaDB tree items set; derive it from the original PK name list as well.
- `NullPointerException` in a dump handler on `createDefinition.endsWith(";")`: a
  param-based `selectTypes` that only selects `NAME`/`IS_TABLE_TYPE` leaves
  `createDefinition` null, so `showCreateType` and the dump both break. The type query
  must assemble alias (`CREATE TYPE ... FROM <base> [NULL|NOT NULL]`) and table-type
  (`AS TABLE (...)`) DDL and fill `dbName`/`schema` on every definition.
- Record property is not readonly for a computed/generated column: the by-name
  `putValue(String, Object)` overload built a bare column (`new XColumn(name)`),
  discarding the `isGenerated` flag. Resolve the column from the record's own
  `columns` first, and mark the property readonly with `readonly || column.isGenerated()`.
- Contract test cannot recreate its schema: SQL Server's `DROP SCHEMA` has no CASCADE.
  Before dropping, delete the schema's views, procedures, functions, tables, sequences
  and user-defined types with a single dynamic `sp_executesql` batch.
- `NullPointerException: Cannot invoke "String.strip()" because "<parameter1>" is null`
  while transporting user-defined types: the transport handler passes
  `ShellOracleUtil.removeSchema(type.getCreateDefinition(), ...)`, so a `selectTypes`
  that returns names without `createDefinition` breaks transport, `showCreateType` and
  the type designer at once. Fill `createDefinition` (and `bodyDefinition` for types
  that have a body) inside `selectTypes`, and order the result by dependency so a type
  referenced by another is created first.
- `ORA-00955: name is already used by an existing object` on clone/rename of a sequence
  or view: the clone path rewrote the object name with
  `definition.replace("SEQUENCE " + wrap(old), ...)`. `DBMS_METADATA` output varies by
  version — 23ai emits `CREATE SEQUENCE  "S"."N"` (two spaces) plus
  `NOKEEP NOSCALE GLOBAL`, and views carry `OR REPLACE FORCE EDITIONABLE` — so the
  replacement silently misses and the clone is created under the original name. Locate
  the identifier after the object keyword with a regex
  (`ShellOracleHelper.renameCreateDefinition`) instead of matching fixed text.
- `ORA-17177: No more data to read from socket` / `unwrap` failure inside
  `createOracleArray`: `JdbcDriverConnectionProxy` wraps the connection in a JDK proxy
  that implements only `JdbcDriverConnection`, so
  `connection.unwrap(oracle.jdbc.OracleConnection.class)` cannot match the driver class
  loaded by a different classloader. Resolve the interface by name against the real
  connection's type hierarchy, and include the driver-side `OracleConnection` in the
  proxy's interface set.
- `ORA-17004: invalid column type` when binding `TIMESTAMP WITH TIME ZONE` on ojdbc11:
  `OraclePreparedStatementWrapper` does not expose `setOracleObject`. Use
  `setObject(index, OffsetDateTime)`, which ojdbc11 maps to the TZ timestamp directly.
- `ORA-00904: invalid identifier "SRC"."T_ADDR"` while transporting complex columns
  across schemas: the SQL literal for a complex value was emitted with the source
  owner prefix (`"SRC"."T_ADDR"(...)`), which does not exist in the target schema. Emit
  the type literal without an owner prefix.
- `ORA-00933: SQL command not properly ended` for `... NOCYCLE GLOBAL` on 11g: the
  23ai-only sequence attributes (`KEEP/NOKEEP`, `SCALE/NOSCALE`, `GLOBAL`) must not be
  emitted for older versions; prefer the data-dictionary assembly
  (`ShellOracleHelper.buildSequenceDefinition`) for 11g.
- JavaFX-free contract tests still need `ShellOracleColumnUtil.init()`: column metadata
  (size defaults, `supportSize`) is loaded statically and `createTable` fails without it.
- `SQLCODE=-204` on `DROP TYPE`/`ALTER SEQUENCE ... RENAME` with `null."SCHEMA"."NAME"`:
  DB2 object names for types, sequences and indexes are two-part only
  (`"SCHEMA"."NAME"`), so a `DBUtil.wrap(dbName, schema, name)` with a null database
  emits a three-part name. Resolve the scope first
  (`DBUtil.wrap(scopeOf(dbName, schema), name, DBDialect.DB2)`) and never pass the raw
  database/schema pair into `wrap` for those object kinds.
- `SQLCODE=-624` on `ALTER TABLE ... ALTER COLUMN` for a primary-key column: the
  DB2 table alter generator decided "drop the PK first" from
  `param.isExistPrimaryKey()`, which the DB2 tree item never sets. Key that precondition
  on `existPrimaryKey || !primaryKeys.isEmpty()` and set the flag in the tree item.
- `NullPointerException` in `showCreateType` / type clone on DB2: `selectTypes` filled
  only NAME/TYPECODE. Assemble `createDefinition` through
  `ShellDb2Helper.getTypeDefinition` inside `selectTypes` and backfill `schema`.
- Exported XML writes `<>` for an empty string and the import side reports
  `NULL_STRING expected null, but was:<>`: the DB2 formatter had no `xmlValue`
  override, so `ShellDb2DataImportHelper.encodeXmlValue` never ran. Override `xmlValue`,
  and remember HTML output escapes `'` as `&apos;`, so HTML assertions must use the
  escaped form.

- Dameng two-level legacy entries (`selectSequences(String schema)`) survive a rewrite:
  replace call sites with `selectSequences(new DBSequenceSelectParam(null, schema, null))`
  or `selectSequencesSimple(database, schema)` and delete the shell, otherwise the
  three-level contract has two ways to do the same thing.
- `DROP SCHEMA null."SCHEMA" CASCADE` / `SQLException 语法分析出错` on `dropSchema(null, schema)`:
  Dameng passes `(database, schema)` to the three-argument `DBUtil.wrap`, which prefixes a
  literal `null`. Resolve `scopeOf(database, schema)` first and execute on the default
  connection.
- `CREATE SEQUENCE ... CURRENT VALUE 10` fails with `第 1 行, 第 N 列附近出现错误`:
  Dameng accepts only `START WITH n` when creating a sequence (`CURRENT VALUE` is not
  part of its grammar). Check the create generator separately from the alert generator.
- `CREATE SEQUENCE ... MINVALUE 1 ... START WITH 1` fails with `-3605
  MINVALUE 不能大于当前值/MAXVALUE不能小于当前值` during data transport: replaying
  `DBMS_METADATA.GET_DDL('SEQUENCE', ...)` verbatim is unsafe. `START WITH` is the
  definition's initial value, while Dameng validates the bounds against its internal
  issued value; `ALTER SEQUENCE ... CURRENT VALUE`, `CYCLE` wrap-around and `CACHE`
  prefetch can make the initial value equal to or outside a bound. Live DM8 8.1.3.140
  and 8.1.5.8 accepted the exact logged DDL on a fresh object, but both rejected
  `START WITH < MINVALUE` and `START WITH > MAXVALUE`, so do not encode "START == MIN
  always fails" as the assertion. Normalize only conflicting bounds before execution:
  `MINVALUE = START WITH - 1` when `START WITH <= MINVALUE`, `MAXVALUE = START WITH + 1`
  when `START WITH >= MAXVALUE`; keep `START WITH`, `CYCLE`, `CACHE`, `NOORDER` and
  `INCREMENT BY` untouched, use `\bMINVALUE`/`\bMAXVALUE` so `NOMINVALUE`/`NOMAXVALUE`
  are not damaged, and return unparseable DDL unchanged for the original server error.
  `ShellDamengDataTransportHandler.transportSequence` calls
  `ShellDamengUtil.normalizeSequenceCreateDdl` after `removeSchema`. Regressions:
  `DamengSequenceTransportDdlTest` (7 unit cases) and
  `DamengSequenceTransportDdlIntegrationTest` (live normalized DDL + first `NEXTVAL`).
- `SET IDENTITY_INSERT` fails with a bare `第1 行附近出现错误` while cloning a table that has
  no identity column: emit the statement only when the cloned table actually has an
  auto-increment column, and qualify the table name.
- Exported user-defined values look like `ADDRESS_T(alpha St,24680)` and the import fails
  with `第 1 行, 第 N 列[St]附近出现错误`: the Dameng driver returns `DmdbStruct` whose
  attributes are raw Java values, so textual `toString()` drops the quotes. Quote
  `CharSequence`/`Character` attributes, recurse into nested `Struct`/`Array`, and keep
  numbers unquoted.
- `createDefinition` is null for Dameng types and type dump/transport silently skips them
  (or `NullPointerException` in `dumpsUserDefinedTypesBeforeTables`): `DBMS_METADATA.GET_DDL('TYPE', ...)`
  fails for `CLASS`-backed object types with 「未找到对象或不允许查询系统定义的内部索引」.
  Read `ALL_SOURCE` (`NAME`, `TEXT` where `TYPE IN ('TYPE','CLASS')`) inside `selectTypes`
  and fall back to `DBMS_METADATA` for VARRAY/nested-table types.
- `existXxx` (or a delete flow) thinks a dropped object still exists: Dameng's
  `selectTable`/`selectView`/`selectSequence`/`selectFunction`/`selectProcedure` used to
  pre-create the result object and return it even with no row. Return `null` when the
  catalog query yields nothing.
- `ALTER SCHEMA old RENAME TO new` fails at column 6 [`SCHEMA`]: Dameng has no schema
  rename. Reject `alterSchema` explicitly instead of returning `true`.
- Routine body extraction NPE/越界 while reading functions and procedures: do not use
  `createDefinition.substring(indexOf("\nAS\n") + 4)`; match a `^AS$`/`^IS$` separator
  line and fall back to the whole definition.
- Dameng live tests fail alone but pass with the whole package: `ShellJdbcDriverContext.initialize()`
  is missing. Run one test class on its own (`-Dtest=<Class>`) to catch this, since class
  ordering otherwise hides the missing driver context.

- A whole PostgreSQL test class reports `Tests run: 1, Skipped: 1` and looks green: the class
  defaults the password to `""` and calls `Assume.assumeFalse(password.isBlank())`. Read the
  password default of every live test class, not just the pass/fail counts; a class-level
  `Assume` silently disables all its cases. Align the default with the docker fixture
  (`postgres@2026` for the `easyshell-pg` container).
- `indexes(database, schema, tableName)` duplicated for PostgreSQL: `DBClient.selectIndexes`
  already filters by table and additionally requires `IX.INDISVALID`. Delete the dialect copy
  and point tree items/LLM tools at `selectIndexes(database, schema, tableName)`; the generic
  result type infers from the assignment target.
- Single-argument `existSchema(String)` on a database+schema dialect (PostgreSQL, SQL Server):
  it always hits the default database, so a schema that only exists in another database reads
  as missing. Keep only `existSchema(database, schema)` and let the caller pass `null` when it
  really means the default database.
- PostgreSQL `selectTable`/`selectView`/`selectSequence`/`selectFunction`/`selectProcedure`
  returned a pre-built empty object when the catalog query matched no row, so `existView`
  (`selectView != null`) and every delete/clone flow saw a phantom object. Track a `found`
  flag from `ResultSet.next()` and return `null` — same defect class as Dameng.
- Missing `@Override` on PostgreSQL contract methods hides signature drift: only 44 of 107
  implementing methods were annotated. Annotate them all and let the compiler police the
  contract; methods whose parameter type is *narrowed* (`createDatabase(PostgresqlDatabase)`
  vs `createDatabase(DBDatabase)`) cannot carry `@Override` and stay plain overloads.
- Re-adding `@Override` by script must skip methods that already have the annotation above
  their Javadoc: inserting blindly yields `java.lang.Override 不是可重复的批注接口`. Check the
  whole annotation block above the signature, not only the immediately preceding line.
  Likewise skip lines inside `/* ... */` blocks: a commented-out implementation still looks
  like a declaration to a line-based scanner.

- `Cannot open database "<SCHEMA>" requested by the login` while cloning a table that has rows
  (SQL Server): `cloneTable` passed `(schema, schema, tableName)` to `DBColumnSelectParam`, so
  the schema name became the database name when the clone opened its own connection. Grep new
  call sites for the duplicated-argument pattern `(schema, schema, ...)`.

- `cloneView` after `renameView` creates a view under the *old* name (SQL Server): unlike
  tables, SQL Server stores module text verbatim and `sp_rename` does not rewrite it, so
  `showCreateView`/`showCreateFunction`/`showCreateProcedure` return the pre-rename header.
  Rewrite the header with `ShellDdlHelper.renameCreateDefinition(definition, schema, name,
  dialect)` in the shared `moduleDefinition` fetcher and in `cloneView`; a plain
  `replace("VIEW " + oldName, ...)` cannot match when the caller's name and the text disagree.
  `ShellDdlHelper` must accept `CREATE OR ALTER ...` for SQL Server 2016+ modules.

- A test that asserted `assertNotNull(client.selectView(...))` right after a clone passes even
  when the clone silently produced the wrong object: `selectView` used to return an empty object
  for any miss. After changing `selectXxx` to return `null`, such tests fail and expose the real
  clone defect. Expect previously "green" clone/rename tests to start failing once the null
  semantics are correct — treat that as a bug surfacing, not a regression.

- `selectIndexes(database, schema, tableName)` inside an enhanced `for` loop needs an explicit
  type witness (`this.<SqlServerIndex>selectIndexes(...)`) because the generic return
  `<T extends DBIndex> List<T>` does not infer from the loop variable; direct assignment infers
  fine.

- `selectEvent` returns a non-null stub for a dropped or renamed event (fx-db default):
  `selectEvent(oldName)` keeps answering after `renameEvent`, so clone/delete flows act on a
  phantom event. It is the same defect class as the table/view/sequence/routine misses below,
  and the event entry was missed when those five dialects were fixed. Return `null` when
  `resultSet.next()` is false, and assert `selectEvent(oldName) == null` after every rename
  or drop in the event lifecycle test.
- MySQL rejects `CHECK` referring to an auto-increment column (ERROR 3813): a parameter-entry
  fixture that puts `CHECK (id > 0)` on an identity key never reaches the assertion it was
  written for. Constrain an ordinary column instead, and re-run the class — a red test that
  fails during fixture setup hides the real coverage.
- `existXxx` reports a dropped object as still existing on Oracle or DB2: both
  `selectTable`/`selectView`/`selectSequence`/`selectFunction`/`selectProcedure` pre-built the
  result object and returned it even when the catalog query matched no row. Return `null` when
  `ResultSet.next()` never fired. This defect appeared in five dialects (Dameng, PostgreSQL,
  SQL Server, Oracle, DB2) with identical shape — check it first when a delete or clone flow
  "succeeds" but the object is gone or duplicated.

- Single-argument `existSchema(String)`, `resetSchemaConnection(String)`,
  `describeUserTablespaces(String)` on Oracle/DB2 are **not** legacy two-level entries: those
  dialects declare `supportDatabase() == false`, so the schema *is* the scope and the single
  argument is the only meaningful signature. Keep them and record why; only database+schema
  dialects (PostgreSQL, SQL Server) must expose the two-argument form.

- SQLite has no schema level: the database name (`main` or an attached database) carries the
  scope and the `schema` argument is a compatibility placeholder. Pass `("main", null, ...)` in
  tests; do not invent a schema name just to fill the signature.

- `DROP INDEX` in SQLite accepts only the database-qualified index name (`DROP INDEX main.idx`),
  never the `ON <table>` suffix that MySQL/PostgreSQL allow. The shared four-argument
  `dropIndex(database, schema, indexName, tableName)` must ignore `tableName` on SQLite, and the
  test should assert the index is really gone (`existIndex == false`), not merely that no
  exception was thrown.

- `PRAGMA function_list` is not available on every SQLite driver/version. `selectFunctions` must
  swallow the failure and return an empty list, so that `selectFunction` (which filters that list
  with `findFirst().orElse(null)`) still yields `null` instead of propagating an exception.

- Renaming a view cannot rely on `CREATE OR REPLACE`: SQLite rebuilds the whole object. A rename
  must run in one transaction that drops dependent views and view triggers, drops the old view,
  creates the new one, then replays the dependent definitions rewritten to the new name.
  Otherwise the dependent views silently become broken and `SELECT` against them fails.

- `cloneTable` must rewrite the object name inside the `CREATE TABLE` text
  (`SQLiteGeneratorUtil.replaceCreateObjectName`) plus every index definition and table
  reference; copying the DDL verbatim creates a second table with the old name and fails.

- `selectIndexes(DBIndexSelectParam)` on SQLite enumerates indexes across all attached databases
  and ignores `param.getDbName()`; callers that need table-scoped results must filter by table.

- Prefer one-object-one-method contracts: `showCreateTrigger(DBTrigger)`, `dropIndex(DBIndex)`,
  `dropTrigger(DBTrigger)` instead of `(database, schema, name[, table])`. Loose argument lists
  drift silently: a caller that passes the schema twice, or swaps table/schema, still compiles.
  When a dialect lacks the object form, add it to `DBClient` and let each client override it
  rather than keeping a wider signature. Old wide signatures may stay only as deprecated
  `new XxxBase()` + delegate shims, never as the implementation point.

- A UI/controller that writes `DROP INDEX IF EXISTS "name"` / `DROP TRIGGER IF EXISTS "name"`
  through `executeSqlSimple` bypasses dialect rules and existence checks. Route it through
  `client.dropIndex(index)` / `client.dropTrigger(trigger)`, and route DDL lists through
  `executeIndexSql` / `executeTriggerSql`. Keep raw SQL in controllers only for what the user
  literally typed in an editor.

- Object overloads must be tested by reflection in both directions: the new signature exists on
  every client, and the removed wide signature does not. `getMethod` on a removed signature
  otherwise passes silently when a deprecated shim is left behind.

- Exported file lands on the Desktop instead of the path the user picked (SQLite/H2 data
  adapters): `convertTables` called `setFilePath(...)` before `setExtension(...)`, and the
  extension property listener recomputes the path as `~/Desktop/<name>.<ext>` for file
  databases. Set the extension first, then the file path. Assert the export through
  `ShellDataAdapter.applyExportHandler` + `doAction()` and check `Files.exists(chosenPath)`;
  a handler-level test bypasses this conversion and stays green.
- Statements after `dropTrigger`/`executeIndexSql` are invisible to other pooled connections:
  the shared `DBClient.executeSqlList` set `autoCommit=false`, committed, and never restored
  it, so the caller's connection stayed in a manual transaction. Manage the boundary only
  when the caller was in auto-commit and restore it in `finally`. Symptom in tests is an
  order dependency: `selectColumns` on a table created by the previous test returns an empty
  list, while the same test passes when run alone.

## API method accounting (DBClient sub-clients)

`DbClientApiContractTest` adds a full-contract accounting layer on top of the
per-dialect integration classes. A dynamic proxy wraps the real `DBClient`, records
every invoked public method, and compares the set with `DBClient.class.getMethods()`.
A method is acceptable only when it was really invoked in this matrix or recorded as
an explicit `SKIP` with a reason pointing at the专项 matrix that owns it:
record CRUD → `RecordMatrixTest` / `*RecordLiveTest`, event CRUD →
`EventLifecycleMatrixTest`, table/view/routine/sequence/index/trigger/type CRUD →
`*ClientContractIntegrationTest` + component lifecycle matrices. There are no silent
gaps: an accounting miss fails the test with the remaining method names.

The current baseline accounts for 188 public methods on each live dialect, with
102–105 methods executed directly by the matrix and 76–81 explicit delegated SKIPs.
The 31 previously never-called methods (for example `showCreateDdl`,
`selectForeignKeyTables`, `getGeneratedKeys`, `newEventInstance`, `charsets`,
`selectViewSimple`, `setIdentityInsert`) are now exercised or explicitly skipped
with a reason.

This sweep found three real product defects:

- SQL Server `executeSqlRaw` called `Statement.getMoreResults(int)`, which the
  Microsoft driver rejects with “不支持此操作”. Use the no-arg `getMoreResults()`
  and let `DBRawQueryResults.add` copy each result set.
- MySQL/MariaDB `getGeneratedKeys` closed the caller-owned statement before
  calling `statement.getConnection()` in the `LAST_INSERT_ID()` fallback. Capture
  the connection first, close the old statement, then create the fallback statement.
- Oracle `getGeneratedKeys` called `getLong(1)` even when the driver returned a
  `ROWID`, causing ORA-17004. Read with `getObject(1)` and only parse numeric keys;
  a non-numeric generated key is reported as `null` instead of throwing.

Scope gotchas encoded in the harness: Oracle treats the `connection(name)` argument
as a schema (passing the service name produces ORA-01435), DB2 needs `NOT NULL` on a
primary-key column and `FROM SYSIBM.SYSDUMMY1` for constant selects, MySQL/MariaDB
need `connection(database)` rather than `connection()` to avoid “No database
selected”, and `dropView` requires the dialect-specific object returned by
`selectView`, not the generic `view(db, schema, name)` factory object.

## Commands
Use targeted tests during development:

```bash
mvn -Dtest=<Database>ComplexTypeClientIntegrationTest test
mvn -Dtest=<Database>TableDesignClientIntegrationTest test
mvn -q -Dtest=<Database>IntegrationTest test
```

For shared library changes, first run the relevant library tests and install the
artifact before running the application test. Keep test output visible enough to
confirm the real database endpoint was reached.

## Network transport and restricted sub-user live matrices (2026-12-16)

- `DbJumpProxyLiveMatrixTest` exercises the real client entrypoints over a single
  SSH jump, a two-hop SSH jump (`qa-sftp` -> `easyshell-qa-jump2`) and four TCP
  proxies (HTTP CONNECT open/auth, SOCKS5 open/auth) for MySQL, MariaDB,
  PostgreSQL, SQL Server, Oracle, DB2 and Dameng; H2 non-direct transports are
  explicit capability SKIPs. Every cell performs probe query + CREATE/INSERT/
  SELECT/DROP round-trip, and auth proxies also assert wrong credentials fail
  fast. Matrix: 71 PASS / 0 FAIL / 7 SKIP; concurrent stress: 112/112, 0 failed.
- `SubUserPermissionLiveMatrixTest` creates a unique least-privilege user per
  dialect (SELECT + INSERT on one table only) and asserts granted operations
  succeed while UPDATE/DELETE/DROP TABLE/CREATE TABLE/ungranted-table SELECT
  return dialect-specific permission errors (not NPE/timeout/EOF) and leave data
  untouched; wrong-password login fails fast; cleanup removes objects and users.
  Covers MySQL, MariaDB, PostgreSQL, SQL Server, Oracle, DB2, Dameng and H2:
  88 PASS / 0 FAIL / 0 SKIP; stress 64/64, 0 failed.
- Key gotchas encoded in the harness:
  - Socket-factory based drivers (PostgreSQL 42.7+, SQL Server 13.x) require a
    no-arg `createSocket()` override and real target host/port in the factory
    arg; auth must set `authType` on the proxy config.
  - DB2 and Dameng should both use `ShellDBProxyTunnel` + `127.0.0.1:localPort`
    rewriting rather than driver-specific/system-property proxy paths.
  - SOCKS5 handshake must send IPv4/IPv6 literals with ATYP 0x01/0x04 (not
    domain 0x03) and read full replies; otherwise proxy-side DNS jitter and TCP
    fragmentation surface as database handshake EOF.
  - DB2 restricted users need an OS account created in the container; PG role
    cleanup needs `DROP OWNED BY <role>` before `DROP ROLE`; check per-result
    `DBQueryResult.isSuccess()/getMsg()` because `DBQueryResults.isSuccess()`
    only reflects top-level `errMsg`.

## 2026-12-25 统一数据库/模式弹窗、QA 端点对齐与全量回归

- 统一弹窗矩阵：`qa/DatabaseSchemaDialogMatrixTest` 覆盖 4 个统一页面
  （数据库新增/编辑、模式新增/编辑），动态差异化区块通过 fx-db `DBClient`
  能力开关显示/隐藏；旧方言页面与控制器全文注释保留。
- QA live matrix 端点必须与真实容器一致：MySQL 33306 / mysql@2026，
  MariaDB 33307 / mariadb@2026，Dameng 15237 / SYSDBA001；修正了多处
  `endpoint()` 硬编码旧端口/旧密码，避免“连错服务 Assume skip”或
  `Access denied` 被误判为产品失败。
- 变更检测失败路径夹具：先写入旧定义并 `commitCurrentData()`，再写新定义；
  否则新建对象的 `originalData` 缺键，生成器静默无 SQL，失败路径测试假通过。
- Oracle：slim/lite 镜像缺 libxdb，`DBMS_METADATA`/XMLTYPE 触发
  ORA-00600 并断连；改用完整镜像 `container-registry.oracle.com/database/free:23.5.0.0`
  （31521 / FREEPDB1，手工导入 `docker/oracle/init-23c.sql`）后恢复。完整镜像下若
  Oracle provider `depFiles` 为空，XMLTYPE 列读取会因类加载器隔离抛
  `VerifyError: Bad return type`，需把同版本 `xdb-23.26.4.0.0.jar`、
  `xmlparserv2-23.26.4.0.0.jar` 加入 `~/.easyshell_dev/drivers/oracle-23-remote-23.26.4.0.0/`
  并写入 `meta.json.depFiles`。
- openGauss：从华为 SWR 镜像 `swr.cn-north-4.myhuaweicloud.com/ddn-k8s/docker.io/enmotech/opengauss-lite:latest`
  拉取（实际 openGauss-lite 5.0.3），tag `enmotech/opengauss-lite:5.1.0` 后启动
  `easyshell-opengauss`（15434），用容器内 `/usr/local/opengauss/bin/gsql` 导入
  `docker/opengauss/init.sql`；本地需有
  `~/.easyshell_dev/drivers/opengauss-jdbc-remote-7.0.0-og/{jar,meta.json}`，否则
  live 测试报 `JDBC provider not installed` 并触发 JavaFX `Toolkit not initialized`。
  验证结果：契约 17/17、记录 1/1、QA 12 lane 全通过。
- PostgreSQL 虚拟生成列测试使用 PG18（15435）；PolarDB-X 实例级函数删除需
  ``DROP FUNCTION IF EXISTS `mysql`.`fn` ``。

## 2027-01-02 Trino 专用协议接入与真库矩阵

- 范围与结果：Trino 作为独立协议接入（`ShellTrinoClient`，不进入通用 JDBC 兼容模板），真库测试 8 类 57 个（0 fail/error/skip），共享守卫 9 类 90 个全通过（合计 147）；矩阵覆盖复杂类型往返、中文/空格/引号标识符、视图只读边界与简单视图映射追加、数据导入导出/dump/runSqlFile/transport、双连接隔离、GUI 真实树/查询/终端/FXML。
- `ShellTrinoClient` 关键坑（Trino 435 实测）：
  - **分页顺序**：Trino 不接受 `LIMIT n OFFSET m`，必须 `OFFSET m LIMIT n`；`selectRecords` 先生成 OFFSET 再 LIMIT。
  - **Schema 改名**：`ALTER SCHEMA "catalog"."old" RENAME TO "new"`，新名不再带 catalog；给新名带 catalog 会报语法错误而不是 connector 能力错误。
  - **查询结果归属**：`DBExecuteResult.parseResult` 的 `fillColumnSource` 会把 JDBC schema 写入 `column.dbName`，而 Trino 查询结果需要三元 `catalog/schema/table` 归属；`ShellTrinoClient.executeSql` 必须把结果列强制写回执行 catalog/schema，`resolveQueryWriteTarget` 优先取执行 catalog/schema，否则结果页 `isUpdatable` 恒 false / 追加目标取错作用域。
  - **非 ASCII schema 头**：Trino JDBC 通过 HTTP `X-Trino-Schema` 发送 schema，含中文（或不可打印字符）会被 HTTP 客户端拒绝；建立底层连接时对非 ASCII schema 传 null（客户端 SQL 显式使用 `"catalog"."schema"` 三段限定名），测试覆盖中文/空格/引号对象名。
  - **时间字面量剥离时区**：`ShellTrinoDataUtil.stripTimeZone` 不能把日期里的 `-` 当时间时区分隔符；先识别日期前缀（`yyyy-MM-dd`）与时间部分，再剥离末尾 `±HH:mm`/时区后缀，避免 `2026-01-02 03:04:05` 被截成 `2026-01`。
  - **复杂类型数组绑定**：JDBC 返回 `Object[]` 时 `valueStandardization` 必须规整为 `Arrays.asList`，否则数组字面量退化为单元素；跨 schema transport 验证 `cardinality(tags)=2`、`props['k']=7`。
  - **三段表引用与 SHOW CREATE 改写**：`ShellTrinoDataFormatter.tableReference(columns)` 按列 `dbName/schema/tableName` 输出 `"catalog"."schema"."table"`；`SHOW CREATE TABLE` 表头不带引号且仅两段，dump/runSqlFile 前用 `TrinoDdlUtil.qualifyShowCreateTable` 改写为带引号三段限定名；单对象 dump 先判表、不存在再按视图 dump。
  - **共享层 `DBUtil.isSqlDialect`**：新增方言必须同步加入 `fx-base` 的 `DBUtil.isSqlDialect`，否则记录过滤值不加单引号（`WHERE name = beta` 被 Trino 当列名）。
  - **Schema 树节点**：`ShellTrinoSchemaTreeItem` 必须实现 `newTableNode/newViewNode/newTable/newView`，否则 Tables/Views 分组构造 null 节点导致 GUI 树无表。
  - **列变更旧快照**：`TrinoDdlUtil.alterTableStatements` 的旧列快照需保留 `isDeleted()` 列，否则 `effectiveColumns` 过滤后删列 DDL 丢失。
- 能力边界（真库实测，显式失败/只读而非静默成功）：memory connector 不支持 `UPDATE/DELETE/TRUNCATE`、列 `ADD/DROP/RENAME/ALTER`、`PRIMARY KEY`、索引/触发器/函数/过程/序列/事件/类型、`CREATE/DROP CATALOG`、`DEFAULT` 列值；`ALTER SCHEMA RENAME` 返回 connector 不支持；查询结果追加沿用框架约定仅 `SELECT *`（`DBBaseSqlParser.isFullColumn`）完整字段的单表/简单投影视图可追加，已有记录只读，`updateRecord/deleteRecord` 抛 `ShellException`；聚合/连接/表达式视图只读。
- 参数收窄与审计：`tools/dbclient-param-audit.py` 已登记 `("trino", "ShellTrinoClient")`；`--silent-entries` 中 Trino 剩余 43 项均为 DBClient 默认空实现且 Trino 不支持的对象族/能力（如 sequence/routine/event/type/trigger/owner/charset），`selectTables/selectViews/selectColumns` 已按 `DBTableSelectParam/DBViewSelectParam/DBColumnSelectParam` 的 schema、对象名收窄；`viewColumns` 委托 `selectColumns` 被脚本标为 `getTableName` 缺失属误报。
- 测试环境：`docker/trino/docker-compose.yml`（`easyshell-trino`，`trinodb/trino:435`，`18081:8080`，`memory/default`），本地驱动 `~/.easyshell_dev/drivers/trino-jdbc-remote-484/trino-jdbc-484.jar`；`docker/trino/init.sql` 幂等重建 `object_test`(6 行) 与 `complex_types`(1 行) 并由 `TrinoInitScriptIntegrationTest` 经查询执行链路验证。
