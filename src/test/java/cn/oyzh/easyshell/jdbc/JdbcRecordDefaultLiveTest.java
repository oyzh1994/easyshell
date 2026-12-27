package cn.oyzh.easyshell.jdbc;

import cn.oyzh.easyshell.db.ShellDBProviderConfig;
import cn.oyzh.easyshell.db.record.ShellRecordTargets;
import cn.oyzh.easyshell.db.record.ShellRecordUtil;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.jdbc.object.JdbcRecord;
import cn.oyzh.easyshell.jdbc.object.JdbcRecordPrimaryKey;
import cn.oyzh.easyshell.util.jdbc.ShellJdbcColumnUtil;
import cn.oyzh.easyshell.util.jdbc.ShellJdbcDefaultValueUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.param.DBColumnSelectParam;
import cn.oyzh.fx.db.param.DBRecordInsertParam;
import cn.oyzh.fx.db.param.DBRecordSelectParam;
import cn.oyzh.fx.db.record.DBRecordData;
import org.junit.Assume;
import org.junit.Test;

import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * 通用 JDBC 序列默认值记录回归测试。
 * <p>
 * 主键默认值为 {@code nextval(...)} 时，新增行单元格会填入表达式原文作为默认值提示；
 * 该文本不是真实主键值，INSERT 必须省略该列，主键由数据库序列生成后在同一连接上回读。
 * 修复前会把这个表达式原文当作主键参数回查记录，触发
 * {@code invalid input syntax for type bigint: "nextval('seq_demo'::regclass)"}。
 *
 * @author oyzh
 * @since 2026-12-19
 */
public class JdbcRecordDefaultLiveTest {

    /**
     * 判断端口是否可达
     *
     * @param port 端口
     * @return 是否可达
     */
    private static boolean reachable(int port) {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress("127.0.0.1", port), 1000);
            return true;
        } catch (Exception ignored) {
            return false;
        }
    }

    /**
     * 打开通用 JDBC 客户端
     *
     * @param driverId 驱动 ID
     * @param version  驱动版本
     * @param url      JDBC URL
     * @param user     用户
     * @param password 密码
     * @return 客户端
     * @throws Throwable 异常
     */
    private static ShellJdbcClient open(String driverId, String version, String url,
                                        String user, String password) throws Throwable {
        ShellJdbcDriverContext.initialize();
        ShellJdbcColumnUtil.init();
        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.JDBC);
        connect.setName("seq-default-it-" + driverId);
        connect.setUser(user);
        connect.setPassword(password);
        connect.setSSLMode(false);
        connect.setConnectTimeOut(5);
        ShellJdbcHelper.setUrl(connect, url);
        ShellDBProviderConfig.select(connect, driverId, version, "remote");
        ShellJdbcClient client = new ShellJdbcClient(connect);
        client.start(10000);
        return client;
    }

    /**
     * 构造新增行并验证序列默认值主键插入、回读与刷新。
     *
     * @param client   客户端
     * @param database 库名
     * @param schema   模式名
     * @param table    表名
     * @throws Exception 异常
     */
    private void sequenceDefaultRecordInsert(ShellJdbcClient client, String database,
                                             String schema, String table) throws Exception {
        client.executeSqlSimple(database, null,
                "DROP TABLE IF EXISTS " + schema + "." + table);
        client.executeSqlSimple(database, null,
                "CREATE TABLE " + schema + "." + table
                        + " (id BIGINT NOT NULL DEFAULT nextval('" + schema + ".seq_demo') PRIMARY KEY,"
                        + " code VARCHAR(32) NOT NULL, name VARCHAR(64) NOT NULL)");
        try {
            List<DBColumn> columns = client.selectColumns(new DBColumnSelectParam(database, schema, table));
            DBColumn primaryKeyColumn = columns.stream()
                    .filter(DBColumn::isPrimaryKey)
                    .findFirst().orElse(null);
            assertNotNull("缺少主键字段", primaryKeyColumn);
            assertTrue("主键默认值应为 nextval 序列表达式: " + primaryKeyColumn.getDefaultValue(),
                    ShellJdbcDefaultValueUtil.isNextval(primaryKeyColumn.getDefaultValue()));

            // 模拟记录页新增行：按默认值归一化填充全部字段
            JdbcRecord record = new JdbcRecord(columns);
            for (DBColumn column : columns) {
                Object value = column.supportDefaultValue()
                        ? ShellRecordUtil.normalizeNewRecordDefault(column.getDefaultValue(), DBDialect.JDBC)
                        : null;
                record.putValue(column, value);
            }
            record.putValue("code", "C1");
            record.putValue("name", "N1");

            // 主键字段填入的只是默认值表达式，不是真实主键：必须按未指定主键处理
            JdbcRecordPrimaryKey key = (JdbcRecordPrimaryKey) ShellRecordTargets.createKey(primaryKeyColumn, record);
            assertNull("默认值表达式不应作为主键值", key.getData());
            assertTrue("省略主键插入后应回读生成值", key.shouldReturnData());

            // INSERT 必须省略序列主键列
            DBRecordData recordData = record.getRecordData();
            assertFalse("INSERT 不应包含序列默认值主键列", recordData.columns().contains("id"));
            assertTrue(recordData.columns().contains("code"));

            DBRecordInsertParam<JdbcRecordPrimaryKey> insertParam =
                    new DBRecordInsertParam<>(database, schema);
            insertParam.setTableName(table);
            insertParam.setRecord(recordData);
            insertParam.setPrimaryKey(key);
            client.applyScope(insertParam, database, schema);
            assertEquals(1L, client.insertRecord(insertParam));

            // 插入后应回读到真实主键，而不是表达式原文
            Object generated = key.data();
            assertNotNull("插入后未回读主键值", generated);
            assertTrue("回读主键应为数值: " + generated, generated instanceof Number);
            assertTrue(((Number) generated).longValue() > 0);

            // 按真实主键刷新记录（此前会因把 nextval(...) 当 bigint 参数而报错）
            DBRecordSelectParam<DBColumn, JdbcRecordPrimaryKey> selectParam =
                    new DBRecordSelectParam<>(database, schema, table);
            selectParam.columns(columns);
            selectParam.setPrimaryKey(key);
            JdbcRecord selected = client.selectRecord(selectParam);
            assertNotNull("按生成主键未能查询到新增记录", selected);
            assertEquals("C1", selected.getValue("code"));
            assertEquals(((Number) generated).longValue(),
                    ((Number) selected.getValue("id")).longValue());
        } finally {
            client.executeSqlSimple(database, null, "DROP TABLE IF EXISTS " + schema + "." + table);
        }
    }

    /**
     * KingbaseES：序列默认值主键新增记录后应回读真实主键并可成功刷新记录。
     *
     * @throws Throwable 异常
     */
    @Test
    public void kingbaseSequenceDefaultRecordInsert() throws Throwable {
        Assume.assumeTrue("KingbaseES not reachable", reachable(15433));
        try (ShellJdbcClient client = open("kingbase8-jdbc", "9.0.1",
                "jdbc:kingbase8://127.0.0.1:15433/kingbase", "system", "Kingbase@2026")) {
            this.sequenceDefaultRecordInsert(client, "kingbase", "demo", "compat_seq_t");
        }
    }

    /**
     * openGauss：序列默认值主键新增记录同样在插入后回读序列当前值。
     *
     * @throws Throwable 异常
     */
    @Test
    public void openGaussSequenceDefaultRecordInsert() throws Throwable {
        Assume.assumeTrue("openGauss not reachable", reachable(15434));
        try (ShellJdbcClient client = open("opengauss-jdbc", "7.0.0-og",
                "jdbc:opengauss://127.0.0.1:15434/gaussdb", "gaussdb", "OpenGauss@2026")) {
            this.sequenceDefaultRecordInsert(client, "gaussdb", "demo", "compat_seq_t");
        }
    }
}
