package cn.oyzh.easyshell.jdbc;

import cn.oyzh.easyshell.db.ShellDBProviderConfig;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.jdbc.object.JdbcRecord;
import cn.oyzh.easyshell.jdbc.object.JdbcRecordPrimaryKey;
import cn.oyzh.easyshell.util.jdbc.ShellJdbcColumnUtil;
import cn.oyzh.easyshell.util.jdbc.ShellJdbcDataUtil;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.param.DBColumnSelectParam;
import cn.oyzh.fx.db.param.DBRecordInsertParam;
import cn.oyzh.fx.db.param.DBRecordSelectParam;
import cn.oyzh.fx.db.param.DBRecordUpdateParam;
import cn.oyzh.fx.db.record.DBRecordData;
import org.junit.Assume;
import org.junit.Test;

import java.math.BigInteger;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * 通用 JDBC 年份列（MySQL YEAR）记录展示与保存实库回归测试。
 * <p>
 * 驱动把 YEAR 报成 {@code Types.DATE} 并按日期返回 2026-01-01；记录页若按日期处理，
 * 写回日期文本会报 {@code Data truncated for column ... at row 1}。
 * 修复后 YEAR 为年份类型：展示纯年份，保存时按整数年份绑定。
 *
 * @author oyzh
 * @since 2026-12-20
 */
public class JdbcYearRecordLiveTest {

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
     * @param url      连接地址
     * @param user     用户
     * @param password 密码
     * @param database 库名
     * @return 客户端
     * @throws Throwable 异常
     */
    private static ShellJdbcClient open(String url, String user, String password,
                                        String database) throws Throwable {
        ShellJdbcDriverContext.initialize();
        ShellJdbcColumnUtil.init();
        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.JDBC);
        connect.setName("year-record-it-mysql");
        connect.setUser(user);
        connect.setPassword(password);
        connect.setSSLMode(false);
        connect.setConnectTimeOut(5);
        if (database != null) {
            connect.setDatabase(database);
        }
        ShellJdbcHelper.setUrl(connect, url);
        ShellDBProviderConfig.select(connect, "mysql-6-or-later", "26.10.0", "remote");
        ShellJdbcClient client = new ShellJdbcClient(connect);
        client.start(10000);
        return client;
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

    /**
     * MySQL：YEAR 列展示为年份，文本/数值/日期对象写回均正常保存。
     *
     * @throws Throwable 异常
     */
    @Test
    public void mysqlYearColumnDisplayAndUpdate() throws Throwable {
        Assume.assumeTrue("MySQL not reachable", reachable(33306));
        String database = "easyshell_jdbc_year_it";
        String table = "year_record_it";
        try (ShellJdbcClient client = open(
                "jdbc:mysql://127.0.0.1:33306/?useSSL=false&allowPublicKeyRetrieval=true&characterEncoding=utf8",
                "root", "mysql@2026", database)) {
            client.executeSqlSimple(null, null, "DROP DATABASE IF EXISTS `" + database + "`");
            client.executeSqlSimple(null, null, "CREATE DATABASE `" + database + "` CHARACTER SET utf8mb4");
            try {
                client.executeSqlSimple(database, null, "CREATE TABLE `" + table
                        + "` (`id` INT PRIMARY KEY, `c_year` YEAR)");
                client.executeSqlSimple(database, null,
                        "INSERT INTO `" + table + "` VALUES (1, 2025)");

                List<DBColumn> columns = client.selectColumns(new DBColumnSelectParam(database, null, table));
                DBColumn yearColumn = column(columns, "c_year");
                DBColumn idColumn = column(columns, "id");
                assertTrue("YEAR 列应识别为年份类型", yearColumn.isYearType());
                assertFalse("YEAR 列不应按日期类型处理", yearColumn.isDateType());
                assertFalse(yearColumn.supportInteger());

                DBRecordSelectParam<DBColumn, JdbcRecordPrimaryKey> selectParam =
                        new DBRecordSelectParam<>(database, null, table);
                selectParam.columns(columns);
                List<JdbcRecord> records = client.selectRecords(selectParam);
                assertEquals(1, records.size());
                JdbcRecord selected = records.getFirst();
                Object rawYear = selected.getValue("c_year");
                assertNotNull("驱动应返回年份原始值", rawYear);
                assertEquals("YEAR 列应展示纯年份", "2025",
                        ShellJdbcDataUtil.formatValue(rawYear, yearColumn));

                Object idValue = selected.getValue("id");
                JdbcRecordPrimaryKey key = new JdbcRecordPrimaryKey();
                key.setColumn(idColumn);
                key.setColumnName("id");
                key.setData(idValue);
                key.setOriginalData(idValue);

                // 1. 编辑框文本（纯年份）
                updateYear(client, database, table, key, yearColumn, "2026");
                assertEquals("2026", selectYear(client, selectParam, yearColumn));

                // 2. 年份输入框取出的 BigInteger
                updateYear(client, database, table, key, yearColumn, BigInteger.valueOf(2030));
                assertEquals("2030", selectYear(client, selectParam, yearColumn));

                // 3. 驱动读取出的 java.sql.Date 原值回写（未修改字段/整行更新场景）
                updateYear(client, database, table, key, yearColumn, java.sql.Date.valueOf("2028-01-01"));
                assertEquals("2028", selectYear(client, selectParam, yearColumn));

                // 4. 新增记录写入年份文本
                JdbcRecord draft = new JdbcRecord(columns);
                draft.putValue("id", "2");
                draft.putValue("c_year", "2024");
                DBRecordInsertParam<JdbcRecordPrimaryKey> insertParam = new DBRecordInsertParam<>(database, null);
                insertParam.setTableName(table);
                insertParam.setRecord(draft.getRecordData());
                assertEquals(1L, client.insertRecord(insertParam));
                JdbcRecord second = client.selectRecords(selectParam).stream()
                        .filter(item -> String.valueOf(item.getValue("id")).equals("2"))
                        .findFirst().orElseThrow();
                assertEquals("2024", ShellJdbcDataUtil.formatValue(second.getValue("c_year"), yearColumn));
            } finally {
                try {
                    client.executeSqlSimple(null, null, "DROP DATABASE IF EXISTS `" + database + "`");
                } catch (Exception ignored) {
                }
            }
        }
    }

    /**
     * 更新年份列
     *
     * @param client     客户端
     * @param database   库名
     * @param table      表名
     * @param key        主键
     * @param yearColumn 年份列
     * @param value      待写入值
     * @throws Exception 异常
     */
    private static void updateYear(ShellJdbcClient client, String database, String table,
                                   JdbcRecordPrimaryKey key, DBColumn yearColumn,
                                   Object value) throws Exception {
        DBRecordData updateData = new DBRecordData();
        updateData.put(yearColumn, value);
        DBRecordUpdateParam<JdbcRecordPrimaryKey> updateParam = new DBRecordUpdateParam<>(database, null);
        updateParam.setTableName(table);
        updateParam.setPrimaryKey(key);
        updateParam.setUpdateRecord(updateData);
        assertEquals(1L, client.updateRecord(updateParam));
    }

    /**
     * 查询年份列的展示值
     *
     * @param client      客户端
     * @param selectParam 查询参数
     * @param yearColumn  年份列
     * @return 年份文本
     */
    private static String selectYear(ShellJdbcClient client,
                                     DBRecordSelectParam<DBColumn, JdbcRecordPrimaryKey> selectParam,
                                     DBColumn yearColumn) {
        JdbcRecord record = client.selectRecords(selectParam).stream()
                .filter(item -> String.valueOf(item.getValue("id")).equals("1"))
                .findFirst().orElseThrow();
        return ShellJdbcDataUtil.formatValue(record.getValue("c_year"), yearColumn);
    }
}
