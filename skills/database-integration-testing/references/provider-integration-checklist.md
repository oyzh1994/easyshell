# Provider Integration Checklist

Use this checklist when adding a database or auditing an incomplete adapter.

## 1. Shared database layer

Verify the generic layer before writing database-specific workarounds:

- `fx-db`: dialect enum, SQL parser mapping, pagination, URL patterns, provider
  selection, metadata placeholders, and connection lifecycle.
- `base-common`: `SqlDatabase`, lexical profile, dialect factory, formatter, splitter,
  terminators, comments, quoted identifiers, and routine bodies.
- Provider registry: driver coordinate, default port, aliases, JDK target,
  dependencies, mirrors, and download metadata.

Each driver version must load in its own class loader. Do not add an implementation
driver class to client business imports merely to make a development test compile.

## 2. EasyShell adapter surface

Compare with a mature adapter and verify all relevant layers:

- prototype/type registration and JDBC type mapping;
- connection manager URL, properties, schema context, proxy/SSL behavior;
- `Shell<Db>Client` object discovery and SQL execution;
- column, record, table, view, index, constraint, sequence, routine, and type models;
- import, export, dump, SQL-file execution, and transport handlers;
- tree items, tabs, popup controllers, view factory, i18n, and SVG resources;
- error classification, ignored-drop behavior, and user-facing diagnostics;
- packaged-provider exclusions so development drivers are not bundled accidentally.

Search for hard-coded driver/catalog syntax copied from another database. Common
examples are Oracle `DUAL`, `ROWID`, `TO_CLOB`, `TO_BLOB`, `DBMS_METADATA`, and
`VARCHAR2`; MySQL backticks and `DELIMITER`; SQL Server `GO`.

## 3. Metadata and DDL

Verify against a live database rather than assuming another dialect's catalog:

- exact precision/scale and JDBC type codes, including negative type codes;
- identity/generated/default/nullability semantics;
- table-space clause and identifier quoting;
- primary-key discovery for tables and updatable/read-only views;
- view text: some catalogs store a full `CREATE VIEW`, while others store only the
  query body;
- routine text and DB2 CLP terminator directives.

Preserve source precision during transport. A source `DECIMAL(18,4)` must not become
`DECIMAL(16,4)` because a catalog field follows Oracle's `DATA_PRECISION` convention.

## 4. Provider-only verification

The live test should configure a temporary JDBC provider manager with the test driver,
then start the client normally. This proves the provider path as well as the adapter.
Restore the application provider manager after the test class.

## 5. Review gate

Before considering the adapter complete:

- no concrete JDBC driver class is needed by ordinary client code;
- provider and database dialect compile together;
- every advertised complex type has a live round trip;
- DDL generated from metadata can recreate the fixture;
- differences that cannot be implemented are documented with database error codes.
