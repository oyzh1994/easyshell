package cn.oyzh.easyshell.jdbc;

import cn.oyzh.common.json.JSONUtil;
import cn.oyzh.easyshell.db.ShellDBProviderConfig;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.jdbc.object.JdbcRecord;
import cn.oyzh.easyshell.jdbc.object.JdbcRecordPrimaryKey;
import cn.oyzh.easyshell.util.jdbc.ShellJdbcColumnUtil;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.param.DBColumnSelectParam;
import cn.oyzh.fx.db.param.DBRecordInsertParam;
import cn.oyzh.fx.db.param.DBRecordSelectParam;
import cn.oyzh.fx.db.param.DBRecordUpdateParam;
import cn.oyzh.fx.db.record.DBRecordData;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import org.junit.Assume;
import org.junit.Test;

import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * 通用 JDBC JSON 列保存实库测试（MySQL）。
 * <p>
 * 记录页/查询页的 JSON 编辑控件（{@code JsonTextFiled}）取值返回 fastjson2 的
 * {@code JSONObject}/{@code JSONArray} 对象；原样绑定会被 MySQL 驱动按 binary 字符串发送，
 * 更新时报 {@code Cannot create a JSON value from a string with CHARACTER SET 'binary'}。
 * 修复后 JSON 列统一规整为 JSON 文本再绑定。
 *
 * @author oyzh
 * @since 2026-12-20
 */
public class JdbcJsonRecordLiveTest {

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
     * @param database 库名
     * @return 客户端
     * @throws Throwable 异常
     */
    private static ShellJdbcClient open(String database) throws Throwable {
        ShellJdbcDriverContext.initialize();
        ShellJdbcColumnUtil.init();
        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.JDBC);
        connect.setName("json-record-it-mysql");
        connect.setUser("root");
        connect.setPassword("mysql@2026");
        connect.setSSLMode(false);
        connect.setConnectTimeOut(5);
        if (database != null) {
            connect.setDatabase(database);
        }
        ShellJdbcHelper.setUrl(connect,
                "jdbc:mysql://127.0.0.1:33306/?useSSL=false&allowPublicKeyRetrieval=true&characterEncoding=utf8");
        ShellDBProviderConfig.select(connect, "mysql-6-or-later", "26.10.0", "remote");
        ShellJdbcClient client = new ShellJdbcClient(connect);
        client.start(10000);
        return client;
    }

    /**
     * MySQL：JSON 列以 JSONObject/JSONArray/文本更新与新增均成功保存。
     *
     * @throws Throwable 异常
     */
    @Test
    public void mysqlJsonColumnUpdateAndInsert() throws Throwable {
        Assume.assumeTrue("MySQL not reachable", reachable(33306));
        String database = "easyshell_jdbc_json_it";
        String table = "json_record_it";
        try (ShellJdbcClient client = open(database)) {
            client.executeSqlSimple(null, null, "DROP DATABASE IF EXISTS `" + database + "`");
            client.executeSqlSimple(null, null, "CREATE DATABASE `" + database + "` CHARACTER SET utf8mb4");
            try {
                client.executeSqlSimple(database, null, "CREATE TABLE `" + table
                        + "` (`id` INT PRIMARY KEY, `c_json` JSON, `c_data` JSON)");
                client.executeSqlSimple(database, null,
                        "INSERT INTO `" + table + "` VALUES (1, '{\"a\": 1}', '[1, 2, 3]')");

                List<DBColumn> columns = client.selectColumns(new DBColumnSelectParam(database, null, table));
                DBColumn jsonColumn = columns.stream().filter(c -> "c_json".equalsIgnoreCase(c.getName()))
                        .findFirst().orElseThrow();
                DBColumn dataColumn = columns.stream().filter(c -> "c_data".equalsIgnoreCase(c.getName()))
                        .findFirst().orElseThrow();
                DBColumn idColumn = columns.stream().filter(c -> "id".equalsIgnoreCase(c.getName()))
                        .findFirst().orElseThrow();
                assertTrue("JSON 列应识别为 JSON 类型", jsonColumn.supportJson());
                assertTrue(jsonColumn.getType().toUpperCase().contains("JSON"));

                DBRecordSelectParam<DBColumn, JdbcRecordPrimaryKey> selectParam =
                        new DBRecordSelectParam<>(database, null, table);
                selectParam.columns(columns);
                List<JdbcRecord> records = client.selectRecords(selectParam);
                assertEquals(1, records.size());
                JdbcRecord selected = records.getFirst();
                Object idValue = selected.getValue("id");
                assertNotNull(idValue);
                JdbcRecordPrimaryKey key = new JdbcRecordPrimaryKey();
                key.setColumn(idColumn);
                key.setColumnName("id");
                key.setData(idValue);
                key.setOriginalData(idValue);

                // 1. JSON 对象（编辑控件 getValue 的返回类型）更新
                JSONObject object = JSONUtil.parseObject("{\"b\":\"中文\",\"n\":2}");
                update(client, database, table, key, jsonColumn, dataColumn, object, null);
                assertEquals("中文", JSONUtil.parseObject(selectText(client, selectParam, "c_json"))
                        .getString("b"));
                assertEquals(2, JSONUtil.parseObject(selectText(client, selectParam, "c_json"))
                        .getIntValue("n"));

                // 2. JSON 数组更新
                JSONArray array = JSONUtil.parseArray("[\"x\",\"y\"]");
                update(client, database, table, key, null, dataColumn, null, array);
                JSONArray stored = JSONUtil.parseArray(selectText(client, selectParam, "c_data"));
                assertEquals(2, stored.size());
                assertEquals("y", stored.getString(1));

                // 3. JSON 文本更新
                update(client, database, table, key, jsonColumn, null, "{\"k\":\"v\"}", null);
                assertEquals("v", JSONUtil.parseObject(selectText(client, selectParam, "c_json"))
                        .getString("k"));

                // 4. 新增记录写入 JSON 对象
                JdbcRecord draft = new JdbcRecord(columns);
                draft.putValue("id", "2");
                draft.putValue("c_json", JSONUtil.parseObject("{\"new\":true}"));
                draft.putValue("c_data", JSONUtil.parseArray("[4,5]"));
                DBRecordInsertParam<JdbcRecordPrimaryKey> insertParam = new DBRecordInsertParam<>(database, null);
                insertParam.setTableName(table);
                insertParam.setRecord(draft.getRecordData());
                assertEquals(1L, client.insertRecord(insertParam));
                JdbcRecord inserted = client.selectRecords(selectParam).stream()
                        .filter(item -> String.valueOf(item.getValue("id")).equals("2"))
                        .findFirst().orElseThrow();
                assertEquals(true, JSONUtil.parseObject(
                        String.valueOf(inserted.getValue("c_json"))).getBoolean("new"));
                assertEquals(2, JSONUtil.parseArray(
                        String.valueOf(inserted.getValue("c_data"))).size());
            } finally {
                try {
                    client.executeSqlSimple(null, null, "DROP DATABASE IF EXISTS `" + database + "`");
                } catch (Exception ignored) {
                }
            }
        }
    }

    /**
     * 更新 JSON 列
     *
     * @param client      客户端
     * @param database    库名
     * @param table       表名
     * @param key         主键
     * @param jsonColumn  对象列，可为 null
     * @param dataColumn  数组列，可为 null
     * @param jsonValue   对象列值，可为 null
     * @param arrayValue  数组列值，可为 null
     * @throws Exception 异常
     */
    private static void update(ShellJdbcClient client, String database, String table,
                               JdbcRecordPrimaryKey key, DBColumn jsonColumn, DBColumn dataColumn,
                               Object jsonValue, Object arrayValue) throws Exception {
        DBRecordData updateData = new DBRecordData();
        if (jsonColumn != null) {
            updateData.put(jsonColumn, jsonValue);
        }
        if (dataColumn != null) {
            updateData.put(dataColumn, arrayValue);
        }
        DBRecordUpdateParam<JdbcRecordPrimaryKey> updateParam = new DBRecordUpdateParam<>(database, null);
        updateParam.setTableName(table);
        updateParam.setPrimaryKey(key);
        updateParam.setUpdateRecord(updateData);
        assertEquals(1L, client.updateRecord(updateParam));
    }

    /**
     * 查询指定列文本值
     *
     * @param client      客户端
     * @param selectParam 查询参数
     * @param columnName  列名
     * @return 文本值
     */
    private static String selectText(ShellJdbcClient client,
                                     DBRecordSelectParam<DBColumn, JdbcRecordPrimaryKey> selectParam,
                                     String columnName) {
        JdbcRecord record = client.selectRecords(selectParam).stream()
                .filter(item -> String.valueOf(item.getValue("id")).equals("1"))
                .findFirst().orElseThrow();
        return String.valueOf(record.getValue(columnName));
    }
}
