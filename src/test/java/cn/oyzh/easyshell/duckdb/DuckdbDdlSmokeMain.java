package cn.oyzh.easyshell.duckdb;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.duckdb.object.DuckdbColumn;
import cn.oyzh.easyshell.duckdb.object.DuckdbForeignKey;
import cn.oyzh.easyshell.duckdb.object.DuckdbIndex;
import cn.oyzh.easyshell.duckdb.object.DuckdbSchema;
import cn.oyzh.easyshell.duckdb.object.DuckdbSequence;
import cn.oyzh.easyshell.duckdb.object.DuckdbTable;
import cn.oyzh.easyshell.duckdb.object.DuckdbView;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.foreignKey.DBForeignKeys;
import cn.oyzh.fx.db.index.DBIndex;
import cn.oyzh.fx.db.index.DBIndexColumn;
import cn.oyzh.fx.db.index.DBIndexs;
import cn.oyzh.fx.db.param.DBCloneParam;
import cn.oyzh.fx.db.param.DBIndexSelectParam;
import cn.oyzh.fx.db.param.DBRenameParam;
import cn.oyzh.fx.db.param.DBSequenceAlertParam;
import cn.oyzh.fx.db.param.DBSequenceRestartParam;
import cn.oyzh.fx.db.param.DBSequenceSelectParam;
import cn.oyzh.fx.db.param.DBTableAlertParam;
import cn.oyzh.fx.db.param.DBTableCreateParam;
import cn.oyzh.fx.db.param.DBViewAlertParam;
import cn.oyzh.fx.db.param.DBViewCreateParam;
import cn.oyzh.fx.db.query.DBExecuteResult;
import cn.oyzh.fx.db.query.DBQueryResult;
import cn.oyzh.fx.db.query.DBQueryResults;

import java.math.BigInteger;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class DuckdbDdlSmokeMain {

    private static void check(boolean ok, String message) {
        if (!ok) {
            throw new AssertionError(message);
        }
        System.out.println("[OK] " + message);
    }

    private static ShellConnect connect(String host) {
        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.DUCKDB);
        connect.setOsType(ShellPrototype.DUCKDB);
        connect.setName("duck-ddl-smoke");
        connect.setHost(host);
        connect.setConnectTimeOut(15);
        return connect;
    }

    private static String scalar(ShellDuckdbClient client, String schema, String sql) {
        try (java.sql.PreparedStatement ps = client.connection(null, schema).prepareStatement(sql);
             java.sql.ResultSet rs = ps.executeQuery()) {
            if (!rs.next()) {
                return null;
            }
            Object value = rs.getObject(1);
            return value == null ? null : String.valueOf(value);
        } catch (Exception ex) {
            throw new AssertionError("query failed: " + sql, ex);
        }
    }
    private static DuckdbColumn column(String name, String type, int position, boolean pk, boolean autoIncrement) {
        DuckdbColumn column = new DuckdbColumn(name);
        column.setType(type);
        column.setPosition(position);
        column.setNullable(!pk);
        column.setPrimaryKey(pk);
        column.setAutoIncrement(autoIncrement);
        return column;
    }

    public static void main(String[] args) {
        try {
            run();
        } catch (Throwable ex) {
            ex.printStackTrace();
            System.exit(1);
        }
        System.exit(0);
    }

    private static void run() throws Throwable {
        Path dir = Files.createTempDirectory("easyshell-duckdb-ddl-");
        Path file = dir.resolve("ddl.duckdb");
        ShellDuckdbClient client = new ShellDuckdbClient(connect(file.toString()));
        try {
            client.start(15000);
            check(client.isConnected(), "connect");

            // schema create (DuckDB does not support ALTER SCHEMA RENAME)
            DuckdbSchema schema = new DuckdbSchema();
            schema.setName("shop");
            client.createSchema(schema);
            check(client.existSchema("shop"), "createSchema");
            schema.setOriginalName("shop");
            schema.setName("orders_schema");
            boolean alterSchemaRejected = false;
            try {
                client.alterSchema(schema);
            } catch (Throwable ex) {
                alterSchemaRejected = true;
                System.out.println("alterSchema rejected: " + ex.getMessage());
            }
            check(alterSchemaRejected && client.existSchema("shop"), "alterSchema reports unsupported rename");

            // createTable API with auto increment, check, index
            String sc = "shop";
            DuckdbTable table = new DuckdbTable("orders");
            table.setSchema(sc);
            DuckdbColumn id = column("id", "BIGINT", 1, true, true);
            DuckdbColumn code = column("code", "VARCHAR", 2, false, false);
            code.setNullable(false);
            DuckdbColumn amount = column("amount", "INTEGER", 3, false, false);
            amount.setNullable(true);
            DuckdbIndex index = new DuckdbIndex("idx_orders_code");
            index.setUnique(true);
            index.addColumn("code");
            DBTableCreateParam<DuckdbTable> createParam = new DBTableCreateParam<>(table);
            createParam.setSchema(sc);
            createParam.setTableName("orders");
            List<DuckdbColumn> createColumns = new ArrayList<>();
            createColumns.add(id);
            createColumns.add(code);
            createColumns.add(amount);
            createParam.setColumns(DBColumns.of(createColumns));
            createParam.setIndexes(DBIndexs.of(List.of(index)));
            client.createTable(createParam);
            check(client.selectTable(client.tableParam(null, sc, "orders", false)) != null, "createTable");
            List<DuckdbColumn> createdColumns = client.selectColumns(new cn.oyzh.fx.db.param.DBColumnSelectParam(null, sc, "orders"));
            check(createdColumns.size() == 3, "createTable columns");
            check(createdColumns.stream().anyMatch(c -> c.getName().equals("id") && c.isAutoIncrement() && c.isPrimaryKey()),
                    "auto increment and pk metadata");
            List<DuckdbSequence> sequences = client.selectSequences(new DBSequenceSelectParam(null, sc, null));
            check(sequences.stream().anyMatch(s -> s.getName().equals("orders_id_seq")), "auto increment sequence created: " + sequences);
            List<DuckdbIndex> indexes = client.selectIndexes(new DBIndexSelectParam(null, sc, null));
            check(indexes.size() == 1 && indexes.getFirst().getName().equals("idx_orders_code"), "index metadata: " + indexes);
            check(client.selectIndexDefinition(indexes.getFirst()).contains("CREATE UNIQUE INDEX")
                    && client.selectIndexDefinition(indexes.getFirst()).contains("code"), "index definition");
            check(client.showCreateIndex(indexes.getFirst()).toUpperCase().contains("CREATE UNIQUE INDEX"), "showCreateIndex");
            String showCreate = client.showCreateTable(client.selectTable(client.tableParam(null, sc, "orders", false)));
            check(showCreate.contains("CREATE SEQUENCE") && showCreate.contains("CREATE UNIQUE INDEX"), "showCreateTable includes sequence/index");

            // insert using default nextval
            client.executeSqlSimple(null, sc, "INSERT INTO orders(code, amount) VALUES ('A', 10)");
            client.executeSqlSimple(null, sc, "INSERT INTO orders(code, amount) VALUES ('B', 20)");
            check("3".equals(scalar(client, sc, "SELECT nextval('orders_id_seq')")), "sequence advanced to 4 after two inserts");

            // clone with records: index cloned, sequence synced to max(id)
            client.cloneTable(new DBCloneParam(null, sc, "orders", "orders_clone", true));
            check("2".equals(scalar(client, sc, "SELECT COUNT(*) FROM orders_clone")), "clone table records");
            List<DuckdbIndex> cloneIndexes = client.selectIndexes(client.indexesParam(null, sc, "orders_clone"));
            check(cloneIndexes.size() == 1 && cloneIndexes.getFirst().getName().contains("orders_clone"), "clone table index");
            client.executeSqlSimple(null, sc, "INSERT INTO orders_clone(code, amount) VALUES ('C', 30)");
            check("3".equals(scalar(client, sc, "SELECT MAX(id) FROM orders_clone")), "clone sequence synced after records");
            client.dropTable(client.selectTable(client.tableParam(null, sc, "orders_clone", false)));

            // alertTable: add column, keep records, sequence remains in sync
            List<DuckdbColumn> alertColumns = new ArrayList<>(client.selectColumns(
                    new cn.oyzh.fx.db.param.DBColumnSelectParam(null, sc, "orders")));
            alertColumns.add(column("note", "VARCHAR", alertColumns.size() + 1, false, false));
            DuckdbTable alertTable = new DuckdbTable("orders");
            alertTable.setSchema(sc);
            DBTableAlertParam<DuckdbTable> alertParam = new DBTableAlertParam<>(alertTable);
            alertParam.setSchema(sc);
            alertParam.setTableName("orders");
            alertParam.setColumns(DBColumns.of(alertColumns));
            client.alertTable(alertParam);
            check(client.selectColumns(new cn.oyzh.fx.db.param.DBColumnSelectParam(null, sc, "orders"))
                    .stream().anyMatch(c -> c.getName().equals("note")), "alertTable add column");
            check("2".equals(scalar(client, sc, "SELECT COUNT(*) FROM orders")), "alertTable preserves records");
            client.executeSqlSimple(null, sc, "INSERT INTO orders(code, amount, note) VALUES ('C', 30, 'n')");
            check("3".equals(scalar(client, sc, "SELECT MAX(id) FROM orders")), "alertTable sequence synced after rebuild");
            client.executeSqlSimple(null, sc, "DELETE FROM orders WHERE code = 'C'");

            // alertTable rename with dependent view
            DuckdbView view = new DuckdbView("v_orders");
            view.setSchema(sc);
            view.setDefinition("SELECT id, code FROM orders");
            DBViewCreateParam<DuckdbView> viewCreate = new DBViewCreateParam<>(view);
            viewCreate.setSchema(sc);
            viewCreate.setViewName("v_orders");
            client.createView(viewCreate);
            DuckdbView createdView = client.selectView(client.viewParam(null, sc, "v_orders"));
            check(createdView != null && createdView.getDefinition().contains("orders"), "createView");
            check(client.showCreateView(createdView).contains("CREATE VIEW"), "showCreateView");

            alertParam = new DBTableAlertParam<>(alertTable);
            alertParam.setSchema(sc);
            alertParam.setTableName("orders_v2");
            alertTable.setName("orders_v2");
            alertTable.setOriginalName("orders");
            client.alertTable(alertParam);
            check(client.selectTable(client.tableParam(null, sc, "orders_v2", false)) != null, "alertTable rename");
            DuckdbView renamedDepView = client.selectView(client.viewParam(null, sc, "v_orders"));
            check(renamedDepView != null && renamedDepView.getDefinition().contains("orders_v2"), "alertTable rename keeps dependent view name and updates body");
            check("2".equals(scalar(client, sc, "SELECT COUNT(*) FROM v_orders")), "altered view query works");
            client.executeSqlSimple(null, sc, "INSERT INTO orders_v2(code, amount) VALUES ('D', 40)");
            check("3".equals(scalar(client, sc, "SELECT MAX(id) FROM orders_v2")), "alertTable rename sequence synced");

            // renameTable with dependent view
            client.renameTable(new DBRenameParam(null, sc, "orders_v2", "orders"));
            check(client.selectTable(client.tableParam(null, sc, "orders", false)) != null, "renameTable");
            DuckdbView viewAfterRename = client.selectView(client.viewParam(null, sc, "v_orders"));
            check(viewAfterRename != null && viewAfterRename.getDefinition().contains("orders"), "renameTable keeps dependent view");
            check("3".equals(scalar(client, sc, "SELECT COUNT(*) FROM v_orders")), "renameTable view query works");

            // view rename / clone / alert
            client.renameView(new DBRenameParam(null, sc, "v_orders", "v_orders_r"));
            check(client.selectView(client.viewParam(null, sc, "v_orders_r")) != null, "renameView");
            client.cloneView(new DBCloneParam(null, sc, "v_orders_r", "v_orders_c", false));
            check(client.selectView(client.viewParam(null, sc, "v_orders_c")) != null, "cloneView");
            DuckdbView editView = client.selectView(client.viewParam(null, sc, "v_orders_r"));
            editView.setDefinition("SELECT id FROM orders");
            DBViewAlertParam<DuckdbView> viewAlert = new DBViewAlertParam<>(editView);
            viewAlert.setSchema(sc);
            viewAlert.setViewName("v_orders_r");
            client.alertView(viewAlert);
            check(client.selectView(client.viewParam(null, sc, "v_orders_r")).getDefinition().contains("SELECT id"),
                    "alertView definition changed");
            client.dropView(client.selectView(client.viewParam(null, sc, "v_orders_c")));
            client.dropView(client.selectView(client.viewParam(null, sc, "v_orders_r")));
            check(client.selectView(client.viewParam(null, sc, "v_orders_r")) == null, "dropView");

            // foreign key metadata + dropTable guard
            DuckdbTable child = new DuckdbTable("order_items");
            child.setSchema(sc);
            DuckdbColumn itemId = column("id", "BIGINT", 1, true, true);
            DuckdbColumn orderId = column("order_id", "BIGINT", 2, false, false);
            orderId.setNullable(false);
            DuckdbColumn qty = column("qty", "INTEGER", 3, false, false);
            DuckdbForeignKey fk = new DuckdbForeignKey("fk_items_order");
            fk.setColumns(List.of("order_id"));
            fk.setReferencedDatabase(sc);
            fk.setReferencedTable("orders");
            fk.setReferencedColumns(List.of("id"));
            DBTableCreateParam<DuckdbTable> childParam = new DBTableCreateParam<>(child);
            childParam.setSchema(sc);
            childParam.setTableName("order_items");
            childParam.setColumns(DBColumns.of(List.of(itemId, orderId, qty)));
            childParam.setForeignKeys(DBForeignKeys.of(List.of(fk)));
            client.createTable(childParam);
            List<DuckdbForeignKey> createdFks = client.selectForeignKeys(
                    new cn.oyzh.fx.db.param.DBForeignKeySelectParam(null, sc, "order_items"));
            check(createdFks.size() == 1 && createdFks.getFirst().getReferencedTable().equals("orders"),
                    "foreign key metadata: " + createdFks);
            boolean fkDenied = false;
            try {
                client.dropTable(client.selectTable(client.tableParam(null, sc, "orders", false)));
            } catch (Throwable ex) {
                fkDenied = true;
                System.out.println("dropTable rejected: " + ex.getMessage());
            }
            check(fkDenied, "dropTable blocked by referencing foreign key");
            client.dropTable(client.selectTable(client.tableParam(null, sc, "order_items", false)));
            client.dropTable(client.selectTable(client.tableParam(null, sc, "orders", false)));

            // sequence restart and alert
            DuckdbTable seqTable = new DuckdbTable("seq_test");
            seqTable.setSchema(sc);
            DBTableCreateParam<DuckdbTable> seqParam = new DBTableCreateParam<>(seqTable);
            seqParam.setSchema(sc);
            seqParam.setTableName("seq_test");
            seqParam.setColumns(DBColumns.of(List.of(
                    column("id", "BIGINT", 1, true, true),
                    column("name", "VARCHAR", 2, false, false))));
            client.createTable(seqParam);
            client.executeSqlSimple(null, sc, "INSERT INTO seq_test(name) VALUES ('x')");
            client.executeSqlSimple(null, sc, "INSERT INTO seq_test(name) VALUES ('y')");
            client.restartSequence(new DBSequenceRestartParam(null, sc, "seq_test_id_seq", BigInteger.valueOf(10)));
            client.executeSqlSimple(null, sc, "INSERT INTO seq_test(name) VALUES ('z')");
            check("10".equals(scalar(client, sc, "SELECT MAX(id) FROM seq_test")), "restartSequence starts at requested value");
            DuckdbSequence seq = (DuckdbSequence) client.selectSequence(new DBSequenceSelectParam(null, sc, "seq_test_id_seq"));
            seq.setIncrementBy(BigInteger.TWO);
            DBSequenceAlertParam<DuckdbSequence> seqAlert = new DBSequenceAlertParam<>(null, sc);
            seqAlert.setSequence(seq);
            seqAlert.setSequenceName("seq_test_id_seq");
            seqAlert.setOriginalSequence(seq);
            client.alertSequence(seqAlert);
            DuckdbSequence updatedSeq = (DuckdbSequence) client.selectSequence(new DBSequenceSelectParam(null, sc, "seq_test_id_seq"));
            check(updatedSeq.getIncrementBy() != null && updatedSeq.getIncrementBy().intValue() == 2, "alertSequence increment updated");
            client.executeSqlSimple(null, sc, "INSERT INTO seq_test(name) VALUES ('w')");
            check("12".equals(scalar(client, sc, "SELECT MAX(id) FROM seq_test")), "alertSequence dependency remains usable");

            // drop schema cascade
            client.dropSchema(null, sc);
            check(!client.existSchema(sc), "dropSchema cascade");
        } finally {
            client.close();
        }
        System.out.println("ALL DDL SMOKE CHECKS PASSED");
    }
}
