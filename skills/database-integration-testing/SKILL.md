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
- Every defect fix must update this skill. Add the reusable failure mode, invariant,
  or verification step to the relevant reference before reporting the fix complete.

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
6. For create/alter/rename/clone/drop work on tables, views, sequences, routines,
   indexes, triggers, or types, follow
   [object-lifecycle-integration-matrix.md](references/object-lifecycle-integration-matrix.md)
   and verify behavior after every lifecycle transition.
7. Run only the targeted client test first. Fix the lowest shared layer that caused
   the failure, then rerun the class.
8. Record the defect's reusable lesson in the appropriate reference and validate the
   project skill. Do not finish a bug-fix task without this skill update.

Read [provider-integration-checklist.md](references/provider-integration-checklist.md)
before implementing adapter wiring. Read
[client-integration-test-matrix.md](references/client-integration-test-matrix.md)
before designing or reviewing the live test suite. Read
[table-design-integration-matrix.md](references/table-design-integration-matrix.md)
when exercising table create/alter workflows. Read
[object-lifecycle-integration-matrix.md](references/object-lifecycle-integration-matrix.md)
when exercising schema-object create/alter/rename/clone/drop workflows.

## Completion evidence

Report:

- the concrete client methods exercised;
- database/container and driver version;
- test class and executed test count;
- formats and complex types covered;
- any server-imposed limitation, with the database error code;
- targeted commands run and whether anything was skipped.

Do not use a full regression suite for routine iterations unless the user asks for it.
