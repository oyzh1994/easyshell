package cn.oyzh.easyshell.jdbc;

import cn.oyzh.easyshell.db.ShellDBProviderConfig;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.jdbc.object.JdbcRecord;
import cn.oyzh.easyshell.jdbc.object.JdbcRecordPrimaryKey;
import cn.oyzh.easyshell.util.jdbc.ShellJdbcColumnUtil;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.param.DBColumnSelectParam;
import cn.oyzh.fx.db.param.DBRecordDeleteParam;
import cn.oyzh.fx.db.param.DBRecordInsertParam;
import cn.oyzh.fx.db.param.DBRecordSelectParam;
import cn.oyzh.fx.db.param.DBRecordUpdateParam;
import cn.oyzh.fx.db.record.DBRecordData;
import org.junit.Assume;
import org.junit.Test;

import java.math.BigDecimal;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * 通用 JDBC 字段值类型绑定实库回归测试（PostgreSQL）。
 * <p>
 * 记录页编辑控件返回文本：数值、布尔、日期时间列如果按字符串绑定，PostgreSQL 会报
 * {@code column "amount" is of type numeric but expression is of type character varying}。
 * 修复后文本按字段能力还原为对应 Java 类型再绑定，JSON 等特殊列通过显式 CAST 解析。
 *
 * @author oyzh
 * @since 2026-12-19
 */
public class JdbcRecordTypedBindingLiveTest {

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
        connect.setName("typed-binding-it-" + driverId);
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
     * PostgreSQL：模拟记录页编辑后的文本值，新增/更新 numeric、boolean、timestamp、jsonb 等列。
     *
     * @throws Throwable 异常
     */
    @Test
    public void postgresqlTypedStringBinding() throws Throwable {
        Assume.assumeTrue("PostgreSQL not reachable", reachable(15432));
        String database = "postgres";
        String schema = "public";
        String table = "jdbc_typed_binding_t";
        try (ShellJdbcClient client = open("postgresql-42", "42.7.15",
                "jdbc:postgresql://127.0.0.1:15432/postgres", "postgres", "postgres@2026")) {
            client.executeSqlSimple(database, null, "DROP TABLE IF EXISTS " + schema + "." + table);
            client.executeSqlSimple(database, null,
                    "CREATE TABLE " + schema + "." + table + " ("
                            + "id BIGINT PRIMARY KEY, "
                            + "amount NUMERIC(10,2), "
                            + "active BOOLEAN, "
                            + "created_at TIMESTAMP, "
                            + "d DATE, "
                            + "c_money MONEY, "
                            + "payload JSONB, "
                            + "code VARCHAR(32))");
            try {
                List<DBColumn> columns = client.selectColumns(new DBColumnSelectParam(database, schema, table));
                DBColumn idColumn = column(columns, "id");
                DBColumn amountColumn = column(columns, "amount");
                DBColumn activeColumn = column(columns, "active");
                DBColumn moneyColumn = column(columns, "c_money");

                // 模拟编辑控件：所有值都以文本形式回传
                JdbcRecord draft = new JdbcRecord(columns);
                draft.putValue("id", "101");
                draft.putValue("amount", "12.34");
                draft.putValue("active", "true");
                draft.putValue("created_at", "2026-12-19 20:46:05.123");
                draft.putValue("d", "2026-12-19");
                draft.putValue("c_money", "12.34");
                draft.putValue("payload", "{\"a\": 1}");
                draft.putValue("code", "C1");

                DBRecordInsertParam<JdbcRecordPrimaryKey> insertParam = new DBRecordInsertParam<>(database, schema);
                insertParam.setTableName(table);
                insertParam.setRecord(draft.getRecordData());
                assertEquals(1L, client.insertRecord(insertParam));

                DBRecordSelectParam<DBColumn, JdbcRecordPrimaryKey> selectParam =
                        new DBRecordSelectParam<>(database, schema, table);
                selectParam.columns(columns);
                List<JdbcRecord> records = client.selectRecords(selectParam);
                assertEquals(1, records.size());
                JdbcRecord inserted = records.getFirst();
                assertEquals(0, new BigDecimal("12.34")
                        .compareTo(new BigDecimal(String.valueOf(inserted.getValue("amount")))));
                assertEquals(Boolean.TRUE, inserted.getValue("active"));
                assertNotNull(inserted.getValue("created_at"));
                assertEquals(0, new BigDecimal("12.34")
                        .compareTo(new BigDecimal(String.valueOf(inserted.getValue("c_money")))));
                assertEquals("{\"a\": 1}", String.valueOf(inserted.getValue("payload")));
                assertEquals("C1", inserted.getValue("code"));
                Object idValue = inserted.getValue("id");
                assertNotNull(idValue);

                // 更新：同样以文本值模拟编辑控件
                JdbcRecordPrimaryKey key = new JdbcRecordPrimaryKey();
                key.setColumn(idColumn);
                key.setColumnName("id");
                key.setData(idValue);
                key.setOriginalData(idValue);

                DBRecordData updateData = new DBRecordData();
                updateData.put(amountColumn, "99.50");
                updateData.put(activeColumn, "false");
                // money 列：编辑框文本与驱动读取出的 Double 都必须能写回
                updateData.put(moneyColumn, "77.70");
                DBRecordUpdateParam<JdbcRecordPrimaryKey> updateParam =
                        new DBRecordUpdateParam<>(database, schema);
                updateParam.setTableName(table);
                updateParam.setPrimaryKey(key);
                updateParam.setUpdateRecord(updateData);
                assertEquals(1L, client.updateRecord(updateParam));

                JdbcRecord updated = client.selectRecords(selectParam).getFirst();
                assertEquals(0, new BigDecimal("99.50")
                        .compareTo(new BigDecimal(String.valueOf(updated.getValue("amount")))));
                assertEquals(Boolean.FALSE, updated.getValue("active"));
                assertEquals(0, new BigDecimal("77.70")
                        .compareTo(new BigDecimal(String.valueOf(updated.getValue("c_money")))));

                // money 列传 Double（驱动读取值未经编辑）也不能按 double precision 绑定
                DBRecordData numericMoneyUpdate = new DBRecordData();
                numericMoneyUpdate.put(moneyColumn, 88.8d);
                DBRecordUpdateParam<JdbcRecordPrimaryKey> numericMoneyParam =
                        new DBRecordUpdateParam<>(database, schema);
                numericMoneyParam.setTableName(table);
                numericMoneyParam.setPrimaryKey(key);
                numericMoneyParam.setUpdateRecord(numericMoneyUpdate);
                assertEquals(1L, client.updateRecord(numericMoneyParam));
                JdbcRecord moneyUpdated = client.selectRecords(selectParam).getFirst();
                assertEquals(0, new BigDecimal("88.8")
                        .compareTo(new BigDecimal(String.valueOf(moneyUpdated.getValue("c_money")))));

                // 删除：主键条件同样经类型绑定
                DBRecordDeleteParam<JdbcRecordPrimaryKey> deleteParam =
                        new DBRecordDeleteParam<>(database, schema);
                deleteParam.setTableName(table);
                deleteParam.setPrimaryKey(key);
                assertEquals(1L, client.deleteRecord(deleteParam));
                assertTrue(client.selectRecords(selectParam).isEmpty());
            } finally {
                client.executeSqlSimple(database, null, "DROP TABLE IF EXISTS " + schema + "." + table);
            }
        }
    }

    /**
     * 按名称查找字段
     *
     * @param columns 字段列表
     * @param name    字段名称
     * @return 字段
     */
    private static DBColumn column(List<DBColumn> columns, String name) {
        return columns.stream().filter(item -> name.equalsIgnoreCase(item.getName()))
                .findFirst().orElseThrow();
    }
}
