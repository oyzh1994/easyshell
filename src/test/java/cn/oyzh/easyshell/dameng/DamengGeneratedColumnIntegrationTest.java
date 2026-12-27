package cn.oyzh.easyshell.dameng;

import cn.oyzh.easyshell.dameng.ShellDamengClient;
import cn.oyzh.fx.db.param.DBRecordInsertParam;
import cn.oyzh.fx.db.param.DBRecordSelectParam;
import cn.oyzh.fx.db.param.DBTableAlertParam;
import cn.oyzh.fx.db.param.DBTableCreateParam;
import cn.oyzh.easyshell.dameng.object.DamengColumn;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.easyshell.dameng.object.DamengRecord;
import cn.oyzh.easyshell.dameng.object.DamengRecordPrimaryKey;
import cn.oyzh.easyshell.dameng.object.DamengSchema;
import cn.oyzh.easyshell.dameng.object.DamengTable;
import cn.oyzh.fx.db.param.DBColumnSelectParam;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.easyshell.util.dameng.ShellDamengColumnUtil;
import org.junit.AfterClass;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;

import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.List;
import java.util.Locale;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * 达梦虚列建表、元数据、记录和改表集成测试。
 *
 * @author oyzh
 * @since 2026-11-22
 */
public class DamengGeneratedColumnIntegrationTest {

    private static final String HOST = property("dameng.host", "DAMENG_HOST", "127.0.0.1");
    private static final int PORT = Integer.parseInt(property("dameng.port", "DAMENG_PORT", "15237"));
    private static final String USER = property("dameng.user", "DAMENG_USER", "SYSDBA");
    private static final String PASSWORD = property("dameng.password", "DAMENG_PASSWORD", "SYSDBA");
    private static final String SCHEMA = "EASYSHELL_DAMENG_GENERATED_IT";

    private static ShellDamengClient client;

    /**
     * 初始化测试环境
     *
     * @throws Throwable 异常
     */
    @BeforeClass
    public static void setUp() throws Throwable {
        JavaFxToolkitSupport.ensureStarted();
        Assume.assumeTrue("Dameng endpoint is not reachable", isReachable(HOST, PORT));
        ShellJdbcDriverContext.initialize();
        ShellDamengColumnUtil.init();
        client = openClient();
        if (client.existSchema(SCHEMA)) {
            client.dropSchema(null, SCHEMA);
        }
        DamengSchema schema = new DamengSchema();
        schema.setName(SCHEMA);
        client.createSchema(schema);
    }

    /**
     * 清理测试环境
     */
    @AfterClass
    public static void tearDown() {
        try {
            if (client != null && client.existSchema(SCHEMA)) {
                client.dropSchema(null, SCHEMA);
            }
        } finally {
            if (client != null) {
                client.close();
            }
        }
    }

    /**
     * 执行createsGenerated列RoundTripsMetadata处理
     */
    @Test
    public void createsGeneratedColumnAndRoundTripsMetadata() {
        String tableName = "CREATE_GENERATED";
        DamengColumn id = column("ID", "BIGINT");
        DamengColumn source = column("SOURCE", "VARCHAR");
        source.setSize(200);
        DamengColumn generated = column("GENERATED_VALUE", "VARCHAR");
        generated.setSize(500);
        generated.setGeneratedExpression("CONCAT(\"SOURCE\", '-generated')");
        generated.normalizeGeneratedAttributes();

        DBTableCreateParam<DamengTable> param = new DBTableCreateParam<>(table(tableName));
        param.setTable(table(tableName));
        param.setColumns(DBColumns.of(List.of(id, source, generated)));
        client.createTable(param);

        DamengColumn selected = selectedColumn(tableName, "GENERATED_VALUE");
        assertTrue(selected.isGenerated());
        assertTrue(selected.isVirtual());
        assertTrue(selected.getGeneratedExpression(),
                selected.getGeneratedExpression().toUpperCase(Locale.ROOT).contains("CONCAT"));

        DamengRecord record = new DamengRecord(selectColumns(tableName));
        record.putValue("ID", 1L);
        record.putValue("SOURCE", "alpha");
        record.putValue("GENERATED_VALUE", "ignored");
        assertTrue(record.getProperty("GENERATED_VALUE").isReadonly());
        DBRecordInsertParam<DamengRecordPrimaryKey> insertParam = new DBRecordInsertParam<>(null, SCHEMA);
        insertParam.setSchema(SCHEMA);
        insertParam.setTableName(tableName);
        insertParam.setRecord(record.getRecordData());
        assertEquals(1, client.insertRecord(insertParam));

        DamengRecord inserted = selectRecords(tableName).getFirst();
        assertEquals("alpha-generated", inserted.getValue("GENERATED_VALUE").toString());

        selected.setGeneratedExpression("UPPER(\"SOURCE\")");
        selected.setChanged(true);
        alterColumn(tableName, selected);
        selected = selectedColumn(tableName, "GENERATED_VALUE");
        assertTrue(selected.getGeneratedExpression().toUpperCase(Locale.ROOT).contains("UPPER"));
        assertEquals("ALPHA", selectRecords(tableName).getFirst()
                .getValue("GENERATED_VALUE").toString());
    }

    /**
     * 执行changesNormalGenerated列Kinds处理
     */
    @Test
    public void changesNormalAndGeneratedColumnKinds() {
        String tableName = "ALTER_GENERATED";
        client.executeSqlSimple(null, SCHEMA,
                "CREATE TABLE \"" + tableName + "\" (\"SOURCE\" BIGINT, \"COMPUTED\" INT)");

        DamengColumn computed = selectedColumn(tableName, "COMPUTED");
        computed.setGenerated(true);
        computed.normalizeGeneratedAttributes();
        computed.setGeneratedExpression("\"SOURCE\" + 1");
        computed.setChanged(true);
        alterColumn(tableName, computed);

        computed = selectedColumn(tableName, "COMPUTED");
        assertTrue(computed.isGenerated());
        assertTrue(computed.getGeneratedExpression().contains("SOURCE"));

        computed.setGenerated(false);
        computed.normalizeGeneratedAttributes();
        computed.setChanged(true);
        alterColumn(tableName, computed);
        computed = selectedColumn(tableName, "COMPUTED");
        assertFalse(computed.isGenerated());
        assertNull(computed.getGeneratedExpression());
    }

    /**
     * 查询Records
     *
     * @param tableName 表名称
     * @return 结果集合
     */
    private static List<DamengRecord> selectRecords(String tableName) {
        DBRecordSelectParam<DamengColumn, DamengRecordPrimaryKey> param = new DBRecordSelectParam<>(null, SCHEMA);
        param.setSchema(SCHEMA);
        param.setTableName(tableName);
        param.setStart(0L);
        param.setLimit(10L);
        return client.selectRecords(param);
    }

    /**
     * 执行alter列处理
     *
     * @param tableName 表名称
     * @param column 列
     */
    private static void alterColumn(String tableName, DamengColumn column) {
        List<DamengColumn> columns = selectColumns(tableName);
        columns.replaceAll(candidate -> column.getName().equals(candidate.getName())
                ? column : candidate);
        DBTableAlertParam<DamengTable> param = new DBTableAlertParam<>(table(tableName));
        param.setTable(table(tableName));
        param.setColumns(DBColumns.of(columns));
        client.alertTable(param);
    }

    /**
     * 获取selected列
     *
     * @param tableName 表名称
     * @param columnName 列名称
     * @return 处理结果
     */
    private static DamengColumn selectedColumn(String tableName, String columnName) {
        return selectColumns(tableName).stream()
                .filter(column -> columnName.equals(column.getName()))
                .findFirst()
                .orElseThrow();
    }

    /**
     * 查询Columns
     *
     * @param tableName 表名称
     * @return 结果集合
     */
    private static List<DamengColumn> selectColumns(String tableName) {
        return client.selectColumns(new DBColumnSelectParam(SCHEMA, SCHEMA, tableName));
    }

    /**
     * 获取表
     *
     * @param tableName 表名称
     * @return 处理结果
     */
    private static DamengTable table(String tableName) {
        DamengTable table = new DamengTable();
        table.setSchema(SCHEMA);
        table.setName(tableName);
        return table;
    }

    /**
     * 获取列
     *
     * @param name 名称
     * @param type 类型
     * @return 处理结果
     */
    private static DamengColumn column(String name, String type) {
        DamengColumn column = new DamengColumn(name);
        column.setType(type);
        column.setSchema(SCHEMA);
        column.setNullable(true);
        return column;
    }

    /**
     * 打开客户端
     *
     * @return 处理结果
     * @throws Throwable 异常
     */
    private static ShellDamengClient openClient() throws Throwable {
        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.DAMENG);
        connect.setHost(HOST + ":" + PORT);
        connect.setUser(USER);
        connect.setPassword(PASSWORD);
        connect.setConnectTimeOut(5);
        ShellDamengClient client = new ShellDamengClient(connect);
        client.start(5000);
        assertTrue(client.isConnected());
        return client;
    }

    /**
     * 获取属性
     *
     * @param property 属性
     * @param environment 参数
     * @param defaultValue 默认值值
     * @return 结果字符串
     */
    private static String property(String property, String environment, String defaultValue) {
        return System.getProperty(property,
                System.getenv().getOrDefault(environment, defaultValue));
    }

    /**
     * 判断是否为Reachable
     *
     * @param host 主机
     * @param port 端口
     * @return 是否满足条件
     */
    private static boolean isReachable(String host, int port) {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host, port), 1000);
            return true;
        } catch (Exception ex) {
            return false;
        }
    }
}
