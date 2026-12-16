package cn.oyzh.easyshell.sqlite;

import cn.oyzh.easyshell.db.record.ShellRecordUtil;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.sqlite.object.SQLiteColumn;
import cn.oyzh.easyshell.sqlite.object.SQLiteRecord;
import cn.oyzh.easyshell.sqlite.object.SQLiteRecordPrimaryKey;
import cn.oyzh.easyshell.util.sqlite.ShellSqliteColumnUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.param.DBColumnSelectParam;
import cn.oyzh.fx.db.param.DBRecordInsertParam;
import cn.oyzh.fx.db.record.DBRecordData;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

/**
 * SQLite 默认值表达式记录回归测试。
 *
 * <p>SQLite 的 {@code dflt_value} 会把 {@code DEFAULT CURRENT_TIMESTAMP}、
 * {@code DEFAULT (datetime('now'))} 等回读为不带引号的表达式文本。新建行把表达式填入单元格后，
 * 若 INSERT 继续绑定该文本，SQLite 会静默把它存成字面量字符串。记录数据必须省略这类未求值的
 * 默认值表达式，交给数据库按列默认值求值；而带引号的字面量默认值仍需作为真实数据写入。</p>
 *
 * @author oyzh
 * @since 2026-12-15
 */
public class SQLiteDefaultExpressionRecordTest {

    /**
     * 初始化 SQLite 字段类型
     */
    @BeforeClass
    public static void initColumns() {
        ShellSqliteColumnUtil.init();
    }

    /**
     * 表达式默认值不进入 INSERT 绑定参数
     */
    @Test
    public void recordDataSkipsDefaultExpressions() {
        for (String expression : List.of(
                "CURRENT_TIMESTAMP",
                "CURRENT_DATE",
                "CURRENT_TIME",
                "(datetime('now','localtime'))",
                "datetime('now','localtime')",
                "(abs(random()))")) {
            SQLiteColumn id = this.column("id", "INTEGER");
            id.setPrimaryKey(true);
            id.setAutoIncrement(true);
            SQLiteColumn createdAt = this.column("created_at", "TEXT");
            createdAt.setDefaultValue(expression);

            SQLiteRecord record = new SQLiteRecord(new DBColumns<>(List.of(id, createdAt)));
            record.putValue(id, null);
            record.putValue(createdAt,
                    ShellRecordUtil.normalizeNewRecordDefault(expression, DBDialect.SQLITE));
            DBRecordData data = record.getRecordData();

            assertFalse("默认值表达式不应写入 INSERT，expression=" + expression,
                    data.columns().contains("created_at"));
        }
    }

    /**
     * 带引号的字面量默认值仍需作为真实数据写入
     */
    @Test
    public void recordDataKeepsLiteralDefaults() {
        SQLiteColumn id = this.column("id", "INTEGER");
        id.setPrimaryKey(true);
        SQLiteColumn textDefault = this.column("text_default", "TEXT");
        textDefault.setDefaultValue("'CURRENT_TIMESTAMP'");
        SQLiteColumn status = this.column("status", "TEXT");
        status.setDefaultValue("'N'");
        SQLiteColumn plain = this.column("plain", "TEXT");

        SQLiteRecord record = new SQLiteRecord(new DBColumns<>(List.of(id, textDefault, status, plain)));
        record.putValue(id, 1L);
        record.putValue(textDefault,
                ShellRecordUtil.normalizeNewRecordDefault("'CURRENT_TIMESTAMP'", DBDialect.SQLITE));
        record.putValue(status,
                ShellRecordUtil.normalizeNewRecordDefault("'N'", DBDialect.SQLITE));
        record.putValue(plain, "CURRENT_TIMESTAMP");
        DBRecordData data = record.getRecordData();

        assertTrue(data.columns().contains("text_default"));
        assertEquals("CURRENT_TIMESTAMP", data.value("text_default"));
        assertTrue(data.columns().contains("status"));
        assertEquals("N", data.value("status"));
        assertTrue(data.columns().contains("plain"));
        assertEquals("CURRENT_TIMESTAMP", data.value("plain"));
    }

    /**
     * 用户改写表达式默认值后应作为显式值写入
     */
    @Test
    public void recordDataKeepsEditedTimestampValue() {
        SQLiteColumn createdAt = this.column("created_at", "TEXT");
        createdAt.setDefaultValue("CURRENT_TIMESTAMP");
        SQLiteRecord record = new SQLiteRecord(new DBColumns<>(List.of(createdAt)));
        record.putValue(createdAt, "2026-12-15 22:00:00");
        DBRecordData data = record.getRecordData();
        assertTrue(data.columns().contains("created_at"));
        assertEquals("2026-12-15 22:00:00", data.value("created_at"));
    }

    /**
     * 真实 SQLite 插入：新建行时间字段由数据库按默认值表达式生成，而不是落成字面量
     *
     * @throws Throwable 异常
     */
    @Test
    public void insertNewRowUsesDatabaseDefaultExpression() throws Throwable {
        Path directory = Files.createTempDirectory("easyshell-sqlite-default-expr-");
        ShellSqliteClient client = null;
        try {
            try {
                client = openClient(directory.resolve("default-expr.db"));
            } catch (Throwable ex) {
                Assume.assumeNoException("SQLite client is not available", ex);
            }
            client.executeSqlSimple(null, null, """
                    CREATE TABLE "object_test" (
                      "id" INTEGER PRIMARY KEY AUTOINCREMENT,
                      "code" TEXT DEFAULT 'NEW',
                      "created_at" TEXT DEFAULT CURRENT_TIMESTAMP,
                      "local_at" TEXT DEFAULT (datetime('now','localtime'))
                    )""");
            List<SQLiteColumn> columns = client.selectColumns(
                    new DBColumnSelectParam("main", null, "object_test"));
            SQLiteColumn createdAt = columns.stream()
                    .filter(column -> "created_at".equals(column.getName()))
                    .findFirst().orElseThrow();
            assertEquals("CURRENT_TIMESTAMP", createdAt.getDefaultValue());

            SQLiteRecord record = new SQLiteRecord(columns);
            for (SQLiteColumn column : columns) {
                Object value = column.supportDefaultValue()
                        ? ShellRecordUtil.normalizeNewRecordDefault(
                        column.getDefaultValue(), DBDialect.SQLITE) : null;
                record.putValue(column, value);
            }
            SQLiteRecordPrimaryKey primaryKey = new SQLiteRecordPrimaryKey();
            primaryKey.init(record.getColumns().column("id"), record);
            DBRecordInsertParam<SQLiteRecordPrimaryKey> param = new DBRecordInsertParam<>("main", null);
            param.setTableName("object_test");
            param.setRecord(record.getRecordData());
            param.setPrimaryKey(primaryKey);
            assertEquals(1, client.insertRecord(param));
            assertNotNull(primaryKey.getReturnData());

            assertEquals("NEW", client.queryString("main", null,
                    "SELECT \"code\" FROM \"object_test\" WHERE \"id\" = 1"));
            String created = client.queryString("main", null,
                    "SELECT \"created_at\" FROM \"object_test\" WHERE \"id\" = 1");
            assertNotNull(created);
            assertNotEquals("CURRENT_TIMESTAMP", created);
            assertTrue("created_at 应为数据库求值后的时间，实际=" + created,
                    created.matches("\\d{4}-\\d{2}-\\d{2} \\d{2}:\\d{2}:\\d{2}"));
            String localAt = client.queryString("main", null,
                    "SELECT \"local_at\" FROM \"object_test\" WHERE \"id\" = 1");
            assertNotNull(localAt);
            assertFalse("local_at 不应落成表达式字面量，实际=" + localAt,
                    localAt.toLowerCase().contains("datetime"));
            assertTrue("local_at 应为数据库求值后的时间，实际=" + localAt,
                    localAt.matches("\\d{4}-\\d{2}-\\d{2} \\d{2}:\\d{2}:\\d{2}"));
        } finally {
            if (client != null) {
                client.close();
            }
            if (Files.exists(directory)) {
                try (Stream<Path> paths = Files.walk(directory)) {
                    paths.sorted(Comparator.reverseOrder()).forEach(path -> {
                        try {
                            Files.deleteIfExists(path);
                        } catch (Exception ignored) {
                        }
                    });
                }
            }
        }
    }

    /**
     * 获取列
     *
     * @param name 列名称
     * @param type 列类型
     * @return 结果
     */
    private SQLiteColumn column(String name, String type) {
        SQLiteColumn column = new SQLiteColumn();
        column.setName(name);
        column.setType(type);
        return column;
    }

    /**
     * 打开客户端
     *
     * @param file 文件
     * @return 处理结果
     * @throws Throwable 异常
     */
    private static ShellSqliteClient openClient(Path file) throws Throwable {
        try {
            // 单个测试类运行时不会经过应用启动流程，需手动初始化 SQLite JDBC Provider
            Class.forName("cn.oyzh.easyshell.driver.ShellJdbcDriverContext");
        } catch (ClassNotFoundException ignored) {
        }
        ShellConnect connect = new ShellConnect();
        connect.setName(file.getFileName().toString());
        connect.setType(ShellPrototype.SQLITE);
        connect.setOsType(ShellPrototype.SQLITE);
        connect.setHost(file.toString());
        connect.setConnectTimeOut(5);
        connect.setReadonly(false);
        connect.setEnvironment("journal_mode=DELETE\nforeign_keys=1\nsynchronous=NORMAL\n"
                + "createIfMissing=true\n");
        ShellSqliteClient shellClient = new ShellSqliteClient(connect);
        shellClient.start();
        return shellClient;
    }
}
