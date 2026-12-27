package cn.oyzh.easyshell.duckdb;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.duckdb.object.DuckdbColumn;
import cn.oyzh.easyshell.data.duckdb.ShellDuckdbDataSqlUtil;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.fx.db.param.DBColumnSelectParam;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * DuckdbDataSmokeMain 测试类。
 *
 * @author oyzh
 * @since 2026-12-24
 */
public class DuckdbDataSmokeMain {
    private static void check(boolean ok, String msg) {
        if (!ok) throw new AssertionError(msg);
        System.out.println("[OK] " + msg);
    }

    private static ShellConnect connect(String host) {
        ShellConnect c = new ShellConnect();
        c.setType(ShellPrototype.DUCKDB);
        c.setOsType(ShellPrototype.DUCKDB);
        c.setName("duck-data-smoke");
        c.setHost(host);
        c.setConnectTimeOut(15);
        return c;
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
        Path dir = Files.createTempDirectory("easyshell-duckdb-data-");
        Path srcFile = dir.resolve("src.duckdb");
        Path dstFile = dir.resolve("dst.duckdb");
        ShellDuckdbClient src = new ShellDuckdbClient(connect(srcFile.toString()));
        ShellDuckdbClient dst = new ShellDuckdbClient(connect(dstFile.toString()));
        try {
            src.start(15000);
            dst.start(15000);
            src.executeSqlSimple(null, "main", "CREATE SCHEMA shop");
            src.executeSqlSimple(null, "shop", "CREATE SEQUENCE seq_auto START 1");
            src.executeSqlSimple(null, "shop", "CREATE TABLE orders (id BIGINT DEFAULT nextval('seq_auto') PRIMARY KEY, name VARCHAR NOT NULL, amount INTEGER CHECK (amount > 0))");
            src.executeSqlSimple(null, "shop", "CREATE INDEX idx_orders_name ON orders(name)");
            src.executeSqlSimple(null, "shop", "INSERT INTO orders(name, amount) VALUES ('a', 10), ('b', 20)");

            List<DuckdbColumn> srcColumns = src.selectColumns(new DBColumnSelectParam(null, "shop", "orders"));
            String ddl = ShellDuckdbDataSqlUtil.tableCreateSql(src, "shop", "orders");
            System.out.println("DDL:\n" + ddl);
            check(ddl.toLowerCase().contains("create sequence"), "dump/transport DDL contains autoincrement sequence");
            check(ddl.toLowerCase().contains("check"), "dump/transport DDL contains check constraint");
            check(!ddl.contains("nextval('tbl_"), "autoincrement default references table sequence, not tbl fallback");

            dst.executeSqlSimple(null, "main", "CREATE SCHEMA shop2");
            dst.executeSqlSimple(null, "shop2", ddl);
            List<DuckdbColumn> insertColumns = srcColumns.stream().filter(c -> !c.isGenerated()).toList();
            List<String> inserts = new ArrayList<>();
            List<Map<String, Object>> records = ShellDuckdbDataSqlUtil.selectRecordValues(src, "shop", "orders", insertColumns, 0, 100);
            for (Map<String, Object> record : records) {
                inserts.add(ShellDuckdbDataSqlUtil.toInsertSql("orders", insertColumns, record));
            }
            check(dst.insertBatch(null, "shop2", inserts, false) == 2, "records transported into different target schema");
            for (String sql : ShellDuckdbDataSqlUtil.autoIncrementSequenceSyncSqls("orders", insertColumns)) {
                dst.executeSqlSimple(null, "shop2", sql);
            }
            dst.executeSqlSimple(null, "shop2", "INSERT INTO orders(name, amount) VALUES ('c', 30)");
            long maxId = -1;
            long cnt = -1;
            try (var st = dst.connection().createStatement();
                 var rs = st.executeQuery("SELECT MAX(id) AS max_id, COUNT(*) AS cnt FROM shop2.orders")) {
                while (rs.next()) {
                    maxId = rs.getLong("max_id");
                    cnt = rs.getLong("cnt");
                }
            }
            check(cnt == 3 && maxId == 3, "sequence synced to max and next insert id=3, maxId=" + maxId + ", count=" + cnt);
            boolean checkFailed = false;
            try {
                dst.executeSqlSimple(null, "shop2", "INSERT INTO orders(name, amount) VALUES ('bad', 0)");
            } catch (Exception ex) {
                checkFailed = true;
            }
            check(checkFailed, "check constraint recreated on target");
        } finally {
            src.close();
            dst.close();
        }
    }
}