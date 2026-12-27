package cn.oyzh.easyshell.duckdb;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.duckdb.object.DuckdbColumn;
import cn.oyzh.easyshell.duckdb.object.DuckdbRecord;
import cn.oyzh.easyshell.duckdb.object.DuckdbSchema;
import cn.oyzh.easyshell.duckdb.object.DuckdbSequence;
import cn.oyzh.easyshell.duckdb.object.DuckdbTable;
import cn.oyzh.easyshell.duckdb.object.DuckdbView;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.fx.db.param.DBColumnSelectParam;
import cn.oyzh.fx.db.param.DBSequenceSelectParam;
import cn.oyzh.fx.db.param.DBViewCreateParam;
import cn.oyzh.fx.db.query.DBQueryResult;
import cn.oyzh.fx.db.query.DBQueryResults;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * DuckdbClientSmokeMain 测试类。
 *
 * @author oyzh
 * @since 2026-12-24
 */
public class DuckdbClientSmokeMain {

    private static void check(boolean ok, String message) {
        if (!ok) {
            throw new AssertionError(message);
        }
        System.out.println("[OK] " + message);
    }

    private static ShellConnect connect(String host, boolean readOnly) {
        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.DUCKDB);
        connect.setOsType(ShellPrototype.DUCKDB);
        connect.setName("duck-smoke");
        connect.setHost(host);
        connect.setConnectTimeOut(15);
        connect.setReadonly(readOnly);
        return connect;
    }

    public static void main(String[] args) {
        try {
            run();
        } catch (Throwable ex) {
            JulLog.error("Exception caught", ex);
            System.exit(1);
        }
        System.exit(0);
    }

    private static void run() throws Throwable {
        Path dir = Files.createTempDirectory("easyshell-duckdb-smoke-");
        Path file = dir.resolve("smoke.duckdb");
        ShellDuckdbClient client = new ShellDuckdbClient(connect(file.toString(), false));
        try {
            client.start(15000);
            check(client.isConnected(), "connect file db");
            System.out.println("version=" + client.selectVersion());
            check(client.currentCatalog().equalsIgnoreCase("smoke"), "catalog name: " + client.currentCatalog());
            check(client.schema().equals("main"), "default schema main");

            client.executeSqlSimple(null, "main", "CREATE SEQUENCE seq_id START 1");
            client.executeSqlSimple(null, "main",
                    "CREATE TABLE t_main (id BIGINT DEFAULT nextval('seq_id') PRIMARY KEY, name VARCHAR NOT NULL, age INTEGER CHECK (age >= 0))");
            client.executeSqlSimple(null, "main", "CREATE INDEX idx_t_main_name ON t_main(name)");
            client.executeSqlSimple(null, "main", "CREATE VIEW v_main AS SELECT id, name FROM t_main");
            client.executeSqlSimple(null, "main", "CREATE SCHEMA s1");
            client.executeSqlSimple(null, "s1", "CREATE TABLE t_s1 (id INTEGER PRIMARY KEY, title VARCHAR)");

            List<DuckdbSchema> schemas = client.selectSchemas();
            check(schemas.stream().anyMatch(s -> s.getName().equals("main")), "schema main listed");
            check(schemas.stream().anyMatch(s -> s.getName().equals("s1")), "schema s1 listed");

            List<DuckdbTable> mainTables = client.selectTables(client.tableParam(null, "main", null, false));
            List<DuckdbTable> s1Tables = client.selectTables(client.tableParam(null, "s1", null, false));
            check(mainTables.stream().anyMatch(t -> t.getName().equals("t_main")), "main table listed");
            check(s1Tables.stream().anyMatch(t -> t.getName().equals("t_s1")), "s1 table listed");
            check(mainTables.stream().noneMatch(t -> t.getName().equals("t_s1")), "schema isolation for tables");

            List<DuckdbColumn> cols = client.selectColumns(new DBColumnSelectParam(null, "main", "t_main"));
            check(cols.size() == 3, "columns count " + cols);
            check(cols.stream().anyMatch(c -> c.getName().equalsIgnoreCase("id") && c.isPrimaryKey()), "primary key metadata");
            check(cols.stream().anyMatch(c -> c.getName().equalsIgnoreCase("name") && !c.isNullable()), "not null metadata");

            DuckdbTable mainTable = client.selectTable(client.tableParam(null, "main", "t_main", false));
            check(mainTable != null && mainTable.getSchema().equals("main"), "selectTable schema");
            DuckdbView view = client.selectView(client.viewParam(null, "main", "v_main"));
            check(view != null, "selectView");

            List<DuckdbSequence> seqs = client.selectSequences(new DBSequenceSelectParam(null, "main", null));
            check(seqs.stream().anyMatch(s -> s.getName().equals("seq_id")), "sequence listed: " + seqs);

            // insert / query via SQL and verify sequence default works
            DBQueryResults<?> insert = client.executeSql(null, "main",
                    "INSERT INTO t_main(name, age) VALUES ('a', 1); INSERT INTO t_main(name, age) VALUES ('b', 2); SELECT id, name FROM t_main ORDER BY id");
            check(insert != null && insert.isSuccess(), "multi statement execute");
            DBQueryResult last = client.executeSingleSql(null, "main", "SELECT COUNT(*) AS c FROM t_main");
            check(last != null && last.isSuccess(), "single sql");
            check(String.valueOf(((cn.oyzh.fx.db.query.DBExecuteResult<?, ?>) last).getRecords().getFirst()).contains("2"), "row count 2");

            String explain = String.valueOf(client.explainSql(null, "main", "SELECT * FROM t_main"));
            check(explain != null && !explain.isEmpty(), "explainSql returned: " + explain.substring(0, Math.min(80, explain.length())));

            // cross-schema qualified query
            DBQueryResult sq = client.executeSingleSql(null, "s1", "INSERT INTO t_s1 VALUES (1, 'x') RETURNING id, title");
            check(sq != null && sq.isSuccess(), "insert returning in s1");

            // sequence alter via drop/recreate simulation
            client.renameSequence(new cn.oyzh.fx.db.param.DBRenameParam(null, "main", "seq_id", "seq_id2"));
            check(client.selectSequences(new DBSequenceSelectParam(null, "main", null)).stream().anyMatch(s -> s.getName().equals("seq_id2")), "sequence renamed");

            // record API: insert after sequence rename must still hit default nextval
            List<DuckdbColumn> recCols = client.selectColumns(new DBColumnSelectParam(null, "main", "t_main"));
            DuckdbRecord rec = new DuckdbRecord(new java.util.ArrayList<cn.oyzh.fx.db.column.DBColumn>(recCols));
            rec.putValue("name", "c");
            rec.putValue("age", 3);
            cn.oyzh.fx.db.param.DBRecordInsertParam<cn.oyzh.easyshell.duckdb.object.DuckdbRecordPrimaryKey> ip =
                    new cn.oyzh.fx.db.param.DBRecordInsertParam<>(null, "main");
            ip.setTableName("t_main");
            ip.setSchema("main");
            ip.setRecord(rec.getRecordData());
            check(client.insertRecord(ip) == 1, "insertRecord");
            cn.oyzh.fx.db.param.DBRecordSelectParam<DuckdbColumn, cn.oyzh.easyshell.duckdb.object.DuckdbRecordPrimaryKey> sp =
                    new cn.oyzh.fx.db.param.DBRecordSelectParam<>(null, "main");
            sp.setTableName("t_main");
            sp.setSchema("main");
            check(client.selectRecordCount(sp) == 3, "selectRecordCount after record insert");
            List<? extends cn.oyzh.fx.db.record.DBRecord> records = client.selectRecords(sp);
            check(records.size() == 3 && records.stream().anyMatch(r -> "c".equals(r.getValue("name"))), "selectRecords");
            Object newId = records.stream().filter(r -> "c".equals(r.getValue("name"))).findFirst().get().getValue("id");
            check(newId != null && ((Number) newId).longValue() == 3, "sequence default rebound after rename: id=" + newId);

            // schema-qualified clone and showCreate
            client.cloneTable(new cn.oyzh.fx.db.param.DBCloneParam(null, "main", "t_main", "t_main_copy", false));
            check(client.selectTables(client.tableParam(null, "main", null, false)).stream().anyMatch(t -> t.getName().equals("t_main_copy")), "clone table");
            DuckdbTable mainTable2 = client.selectTable(client.tableParam(null, "main", "t_main", false));
            String createSql = client.showCreateTable(mainTable2);
            check(createSql != null && createSql.toUpperCase().contains("CREATE TABLE"), "showCreateTable: " + createSql);
            check(client.showCreateView(view) != null && client.showCreateView(view).toUpperCase().contains("CREATE VIEW"), "showCreateView");

            // table rename and schema isolation stays intact
            client.executeSqlSimple(null, "s1", "ALTER TABLE t_s1 RENAME TO t_s1_new");
            check(client.selectTables(client.tableParam(null, "s1", null, false)).stream().anyMatch(t -> t.getName().equals("t_s1_new")), "table rename in s1");

            // view create in schema
            client.executeSqlSimple(null, "s1", "CREATE VIEW v_s1 AS SELECT id, title FROM t_s1_new");
            check(client.selectView(client.viewParam(null, "s1", "v_s1")) != null, "create view in schema");

            client.executeSqlSimple(null, "s1", "DROP VIEW v_s1");
            client.executeSqlSimple(null, "main", "DROP VIEW v_main");
            client.executeSqlSimple(null, "main", "DROP TABLE t_main_copy");
            client.executeSqlSimple(null, "main", "DROP TABLE t_main");
            client.executeSqlSimple(null, "main", "DROP SEQUENCE seq_id2");
            client.dropSchema(null, "s1");
            check(client.selectSchemas().stream().noneMatch(s -> s.getName().equals("s1")), "drop schema");
        } finally {
            client.close();
        }

        ShellDuckdbClient ro = new ShellDuckdbClient(connect(file.toString(), true));
        try {
            ro.start(15000);
            check(ro.isConnected(), "read only open existing file");
            DBQueryResult r = ro.executeSingleSql(null, "main", "SELECT 1 AS x");
            check(r.isSuccess(), "read only query");
            boolean denied = false;
            try {
                ro.executeSqlSimple(null, "main", "CREATE TABLE should_fail(id INTEGER)");
            } catch (Throwable ex) {
                denied = true;
                System.out.println("readonly write rejected: " + ex.getMessage());
            }
            check(denied, "read only rejects writes");
        } finally {
            ro.close();
        }

        ShellDuckdbClient mem = new ShellDuckdbClient(connect(":memory:", false));
        try {
            mem.start(15000);
            check(mem.isConnected(), "memory connect");
            mem.executeSqlSimple(null, "main", "CREATE TABLE m(id INTEGER)");
            check(mem.selectTables(mem.tableParam(null, "main", null, false)).size() == 1, "memory table");
        } finally {
            mem.close();
        }
        System.out.println("ALL SMOKE CHECKS PASSED");
    }
}