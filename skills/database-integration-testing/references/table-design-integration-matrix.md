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
- preserve existing row data after rename/type changes.

Assert preview includes index drops and `REORG TABLE` when a structurally changed
column is indexed. After save, reload columns and exercise an insert using defaults.
Comments on created columns must be emitted even if the comment was set before the
column's created flag.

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

Keep this mapping current when adding tests. A matrix item without an automated test
must be explicitly marked as UI-only or unsupported.
