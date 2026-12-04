package cn.oyzh.easyshell.sqlite;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.sqlite.column.SQLiteColumn;
import cn.oyzh.easyshell.sqlite.index.SQLiteIndex;
import cn.oyzh.easyshell.sqlite.table.SQLiteTable;
import cn.oyzh.easyshell.sqlite.trigger.SQLiteTrigger;
import cn.oyzh.easyshell.sqlite.view.SQLiteView;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.param.DBColumnSelectParam;
import cn.oyzh.fx.db.param.DBForeignKeySelectParam;
import cn.oyzh.fx.db.param.DBIndexSelectParam;
import cn.oyzh.fx.db.param.DBTableCreateParam;
import cn.oyzh.fx.db.param.DBTriggerSelectParam;
import cn.oyzh.fx.db.param.DBViewCreateParam;
import cn.oyzh.fx.db.param.DBViewSelectParam;
import org.junit.AfterClass;
import org.junit.BeforeClass;
import org.junit.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * SQLite 客户端契约集成测试。
 *
 * <p>SQLite 无模式层级，库为 {@code main}（或附加库），因此三参契约的库参数承载作用域。
 * 覆盖表/视图/索引/触发器生命周期、外键父表模板、批量插入四参，以及本轮上提到
 * {@code DBClient} 的通用实现。</p>
 */
public class SqliteClientContractIntegrationTest {

    private static final String DATABASE = "main";

    private static Path workDirectory;
    private static ShellSqliteClient client;

    @BeforeClass
    public static void setUp() throws Throwable {
        initializeDriver();
        workDirectory = Files.createTempDirectory("easyshell-sqlite-contract-");
        client = openClient(workDirectory.resolve("contract.db"));
    }

    @AfterClass
    public static void tearDown() {
        try {
            if (client != null) {
                client.close();
            }
        } finally {
            if (workDirectory != null && Files.exists(workDirectory)) {
                try {
                    Files.walk(workDirectory).sorted(Comparator.reverseOrder())
                            .forEach(path -> path.toFile().delete());
                } catch (Exception ignored) {
                }
            }
        }
    }

    /**
     * 表创建/查询/重命名/删除，及数量统计。
     */
    @Test
    public void tableLifecycle() {
        String tableName = "contract_table";
        client.createTable(table(tableName, "id", "name"));

        assertNotNull(client.selectTable(DATABASE, null, tableName));
        assertTrue(client.selectTablesSimple(DATABASE, null).stream()
                .anyMatch(item -> tableName.equalsIgnoreCase(item.getName())));
        assertFalse(client.selectColumns(new DBColumnSelectParam(DATABASE, null, tableName)).isEmpty());

        String ddl = client.showCreateTable(DATABASE, null, tableName);
        assertTrue(ddl, ddl.toUpperCase().contains("CREATE TABLE"));

        client.renameTable(DATABASE, null, tableName, "contract_table_renamed");
        assertNotNull(client.selectTable(DATABASE, null, "contract_table_renamed"));
        assertTrue(client.tableSize(DATABASE, null) >= 1);

        client.dropTable(DATABASE, null, "contract_table_renamed");
        assertTrue(client.selectTable(DATABASE, null, "contract_table_renamed") == null);
    }

    /**
     * 视图创建/查询/列/删除。
     */
    @Test
    public void viewLifecycle() {
        String tableName = "contract_view_base";
        client.createTable(table(tableName, "id", "name"));

        SQLiteView view = new SQLiteView("contract_view");
        view.setDbName(DATABASE);
        view.setDefinition("SELECT id, name FROM " + tableName);
        DBViewCreateParam<SQLiteView> param = new DBViewCreateParam<>(view);
        client.createView(param);

        assertNotNull(client.selectView(new DBViewSelectParam(DATABASE, null, "contract_view")));
        assertTrue(client.existView(DATABASE, null, "contract_view"));
        assertFalse(client.viewColumns(new DBColumnSelectParam(DATABASE, null, "contract_view")).isEmpty());
        assertTrue(client.viewSize(DATABASE, null) >= 1);

        client.dropView(client.selectView(new DBViewSelectParam(DATABASE, null, "contract_view")));
        assertFalse(client.existView(DATABASE, null, "contract_view"));
        client.dropTable(DATABASE, null, tableName);
    }

    /**
     * 索引与触发器：验证 DBClient 的 {@code dropIndex} / {@code existTrigger} 模板。
     */
    @Test
    public void indexAndTrigger() {
        String tableName = "contract_index_base";
        client.createTable(table(tableName, "id", "name"));

        client.executeIndexSql(DATABASE, null, List.of(
                "CREATE INDEX main.idx_contract_name ON " + tableName + " (name)"));
        assertTrue(client.existIndex(DATABASE, null, "idx_contract_name"));
        DBIndexSelectParam indexParam = new DBIndexSelectParam(DATABASE, null, "idx_contract_name");
        assertFalse(client.selectIndexes(indexParam).isEmpty());

        client.executeSqlSimple(DATABASE, null,
                "CREATE TRIGGER trg_contract AFTER INSERT ON " + tableName
                        + " BEGIN UPDATE " + tableName + " SET name = name WHERE id = NEW.id; END");
        assertTrue(client.existTrigger(DATABASE, null, "trg_contract"));
        assertFalse(client.selectTriggers(DBTriggerSelectParam.of(DATABASE, null, tableName)).isEmpty());
        String triggerDdl = client.showCreateTrigger(DATABASE, null, "trg_contract");
        assertTrue(triggerDdl, triggerDdl.toUpperCase().contains("TRIGGER"));
        client.dropTrigger(DATABASE, null, "trg_contract", tableName);
        assertFalse(client.existTrigger(DATABASE, null, "trg_contract"));

        // SQLite 的 DROP INDEX 只接受库限定的索引名，不能带 ON 表名
        client.dropIndex(DATABASE, null, "idx_contract_name", tableName);
        assertFalse(client.existIndex(DATABASE, null, "idx_contract_name"));
        client.dropTable(DATABASE, null, tableName);
    }

    /**
     * 外键父表（DBClient 模板）。
     */
    @Test
    public void foreignKeyParentTables() {
        String parent = "contract_parent";
        String child = "contract_child";
        client.createTable(table(parent, "id", "name"));
        client.executeSqlSimple(DATABASE, null, "CREATE TABLE " + child + " ("
                + "id INTEGER PRIMARY KEY,"
                + "parent_id INTEGER,"
                + "FOREIGN KEY (parent_id) REFERENCES " + parent + " (id))");

        List<String> parents = client.selectParentTables(DATABASE, null, child);
        assertTrue(parents.toString(), parents.stream().anyMatch(item -> item.equalsIgnoreCase(parent)));
        assertFalse(client.selectForeignKeys(new DBForeignKeySelectParam(DATABASE, null, child)).isEmpty());

        client.dropTable(DATABASE, null, child);
        client.dropTable(DATABASE, null, parent);
    }

    /**
     * 批量插入四参入口。
     */
    @Test
    public void batchInsert() {
        String tableName = "contract_batch";
        client.createTable(table(tableName, "id", "name"));
        int result = client.insertBatch(DATABASE, null, List.of(
                "INSERT INTO " + tableName + " (id, name) VALUES (1, 'a')",
                "INSERT INTO " + tableName + " (id, name) VALUES (2, 'b')"), false);
        assertTrue("insertBatch result=" + result, result >= 2);
        String count = client.queryString(DATABASE, null, "SELECT COUNT(*) FROM " + tableName);
        assertTrue(count, "2".equals(count));
        client.dropTable(DATABASE, null, tableName);
    }

    private static DBTableCreateParam<SQLiteTable> table(String tableName, String... columnNames) {
        SQLiteTable table = new SQLiteTable(tableName);
        table.setDbName(DATABASE);
        List<SQLiteColumn> columns = new ArrayList<>();
        for (String columnName : columnNames) {
            SQLiteColumn column = new SQLiteColumn(columnName);
            if ("id".equals(columnName)) {
                column.setType("INTEGER");
                column.setNullable(false);
                column.setPrimaryKey(true);
            } else {
                column.setType("TEXT");
            }
            columns.add(column);
        }
        DBTableCreateParam<SQLiteTable> param = new DBTableCreateParam<>(table);
        param.setTable(table);
        param.setColumns(DBColumns.of(columns));
        return param;
    }

    private static ShellSqliteClient openClient(Path file) throws Throwable {
        ShellConnect connect = new ShellConnect();
        connect.setName(file.getFileName().toString());
        connect.setType(ShellPrototype.SQLITE);
        connect.setOsType(ShellPrototype.SQLITE);
        connect.setHost(file.toString());
        connect.setConnectTimeOut(5);
        connect.setReadonly(false);
        connect.setEnvironment("journal_mode=DELETE\nforeign_keys=1\nsynchronous=NORMAL\ncreateIfMissing=true\n");
        ShellSqliteClient shellClient = new ShellSqliteClient(connect);
        shellClient.start();
        return shellClient;
    }

    private static void initializeDriver() {
        try {
            Class.forName("cn.oyzh.easyshell.driver.ShellJdbcDriverContext");
        } catch (ClassNotFoundException ignored) {
        }
    }
}
