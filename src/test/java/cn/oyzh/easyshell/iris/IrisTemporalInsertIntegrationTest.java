package cn.oyzh.easyshell.iris;

import cn.oyzh.easyshell.db.ShellDBProviderConfig;
import cn.oyzh.easyshell.db.record.ShellRecordUtil;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.iris.object.IrisColumn;
import cn.oyzh.easyshell.iris.object.IrisRecord;
import cn.oyzh.easyshell.iris.object.IrisRecordPrimaryKey;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.easyshell.util.iris.ShellIrisColumnUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.driver.JdbcDriver;
import cn.oyzh.fx.db.driver.JdbcDriverRegistry;
import cn.oyzh.fx.db.driver.JdbcDriverVersion;
import cn.oyzh.fx.db.param.DBColumnSelectParam;
import cn.oyzh.fx.db.param.DBRecordInsertParam;
import cn.oyzh.fx.db.param.DBRecordSelectParam;
import cn.oyzh.fx.db.param.DBRecordUpdateParam;
import cn.oyzh.fx.db.record.DBRecordData;
import org.junit.AfterClass;
import org.junit.BeforeClass;
import org.junit.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.sql.Timestamp;
import java.text.SimpleDateFormat;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * InterSystems IRIS 日期/时间字段新增、默认值预填与更新绑定真库集成测试（Docker 容器 easyshell-iris）。
 * <p>回归真实 UI 控件返回值（DateTimeTextField/DateTextField 返回 java.util.Date、TimeTextField 返回 Timestamp）、
 * 字符串日期（ODBC {ts ...} 转义、带引号字面量、日期时间串写入 TIME 列）以及 IRIS 内部默认表达式的插入路径。</p>
 *
 * @author oyzh
 * @since 2026-12-30
 */
public class IrisTemporalInsertIntegrationTest {

    private static final String NS = "USER";
    private static final String SCH = "IRS_T_DT";
    private static final String TBL_INSERT = "T_INSERT_DT";
    private static final String TBL_DEFAULT = "T_DEFAULT_DT";

    private static ShellIrisClient client;

    /**
     * 初始化 JavaFX、驱动并连接本地 Docker IRIS
     *
     * @throws Exception 异常
     */
    @BeforeClass
    public static void setUpClass() throws Throwable {
        JavaFxToolkitSupport.ensureStarted();
        ShellJdbcDriverContext.initialize();
        ensureIrisDriverInstalled();
        ShellIrisColumnUtil.init();
        ShellConnect connect = new ShellConnect();
        connect.setName("iris-temporal-it");
        connect.setType(ShellPrototype.IRIS);
        connect.setOsType(ShellPrototype.IRIS);
        connect.setHost("127.0.0.1:11972");
        connect.setDatabase(NS);
        connect.setUser("_SYSTEM");
        connect.setPassword("Iris#Pass2026");
        connect.setConnectTimeOut(15);
        ShellDBProviderConfig.select(connect, "iris-jdbc", "3.11.1", JdbcDriverVersion.SOURCE_REMOTE);
        client = new ShellIrisClient(connect);
        client.start(30000);
        assertTrue("IRIS real connection must be established", client.isConnected());
        client.executeSqlSimple(NS, SCH, "DROP SCHEMA IF EXISTS \"" + SCH + "\" CASCADE");
        client.executeSqlSimple(NS, NS, "CREATE SCHEMA \"" + SCH + "\"");
    }

    /**
     * 清理测试 schema 并关闭客户端
     */
    @AfterClass
    public static void tearDownClass() {
        if (client != null) {
            try {
                client.executeSqlList(NS, null, List.of("DROP SCHEMA IF EXISTS \"" + SCH + "\" CASCADE"));
            } finally {
                try {
                    client.close();
                } catch (Exception ignored) {
                }
                client = null;
            }
        }
    }

    @Test
    public void testInsertUiDatesAndTemporalStringsAndUpdate() throws Exception {
        client.executeSqlSimple(NS, SCH, "DROP TABLE IF EXISTS \"" + SCH + "\".\"" + TBL_INSERT + "\"");
        client.executeSqlSimple(NS, SCH, "CREATE TABLE \"" + SCH + "\".\"" + TBL_INSERT + "\" ("
                + "\"ID\" INTEGER IDENTITY PRIMARY KEY, \"NAME\" VARCHAR(40), "
                + "\"TS\" TIMESTAMP, \"D\" DATE, \"TM\" TIME(3))");

        // 1) DateTimeTextField.getValue() 与 DateTextField.getValue() 实际返回 java.util.Date；TimeTextField 返回 Timestamp
        IrisRecord uiRow = baseRecord(TBL_INSERT);
        uiRow.putValue("NAME", "ui-date");
        uiRow.putValue("TS", java.util.Date.from(LocalDateTime.of(2026, 12, 30, 15, 4, 5).atZone(ZoneId.systemDefault()).toInstant()));
        uiRow.putValue("D", new SimpleDateFormat("yyyy-MM-dd").parse("2026-12-29"));
        uiRow.putValue("TM", new Timestamp(new SimpleDateFormat("HH:mm:ss").parse("12:34:56").getTime()));
        insert(uiRow, TBL_INSERT);

        // 2) ODBC {ts ...}/{d ...}/{t ...} 字符串与带引号字面量字符串
        IrisRecord odbcRow = baseRecord(TBL_INSERT);
        odbcRow.putValue("NAME", "odbc-str");
        odbcRow.putValue("TS", "{ts '2026-12-30 12:34:56'}");
        odbcRow.putValue("D", "{d '2026-12-30'}");
        odbcRow.putValue("TM", "{t '07:08:09'}");
        insert(odbcRow, TBL_INSERT);

        IrisRecord quotedRow = baseRecord(TBL_INSERT);
        quotedRow.putValue("NAME", "quoted-str");
        quotedRow.putValue("TS", "'2026-12-29 23:59:58.123'");
        quotedRow.putValue("D", "'2026-12-29'");
        quotedRow.putValue("TM", "2026-12-30 12:34:56.789");
        insert(quotedRow, TBL_INSERT);

        // 3) 非日期时间列可空时空串写入 NULL
        IrisRecord emptyRow = baseRecord(TBL_INSERT);
        emptyRow.putValue("NAME", "empty-str");
        emptyRow.putValue("TS", "");
        emptyRow.putValue("D", "");
        emptyRow.putValue("TM", "");
        insert(emptyRow, TBL_INSERT);

        List<IrisColumn> cols = client.selectColumns(new DBColumnSelectParam(NS, SCH, TBL_INSERT));
        IrisRecord uiRead = findByName(cols, TBL_INSERT, "ui-date");
        assertNotNull(uiRead);
        assertTrue(String.valueOf(uiRead.getValue("TS")).startsWith("2026-12-30 15:04:05"));
        assertEquals("2026-12-29", String.valueOf(uiRead.getValue("D")));
        assertTrue(String.valueOf(uiRead.getValue("TM")).startsWith("12:34:56"));

        IrisRecord odbcRead = findByName(cols, TBL_INSERT, "odbc-str");
        assertNotNull(odbcRead);
        assertTrue(String.valueOf(odbcRead.getValue("TS")).startsWith("2026-12-30 12:34:56"));
        assertEquals("2026-12-30", String.valueOf(odbcRead.getValue("D")));
        assertTrue(String.valueOf(odbcRead.getValue("TM")).startsWith("07:08:09"));

        IrisRecord quotedRead = findByName(cols, TBL_INSERT, "quoted-str");
        assertNotNull(quotedRead);
        assertTrue(String.valueOf(quotedRead.getValue("TS")).startsWith("2026-12-29 23:59:58"));
        assertEquals("2026-12-29", String.valueOf(quotedRead.getValue("D")));
        assertTrue(String.valueOf(quotedRead.getValue("TM")).startsWith("12:34:56"));

        IrisRecord emptyRead = findByName(cols, TBL_INSERT, "empty-str");
        assertNotNull(emptyRead);
        assertNull(emptyRead.getValue("TS"));
        assertNull(emptyRead.getValue("D"));
        assertNull(emptyRead.getValue("TM"));

        // 4) updateRecord 同样走 setVal：用 java.util.Date 与 {ts ...} 字符串更新日期列
        DBRecordUpdateParam<IrisRecordPrimaryKey> upd = new DBRecordUpdateParam<>(NS, SCH);
        upd.setTableName(TBL_INSERT);
        IrisRecordPrimaryKey pk = new IrisRecordPrimaryKey();
        IrisColumn idCol = colByName(cols, "ID");
        pk.setColumn(idCol);
        pk.setData(uiRead.getValue("ID"));
        upd.setPrimaryKey(pk);
        IrisRecord newVal = baseRecord(TBL_INSERT);
        newVal.putValue("TS", java.util.Date.from(LocalDateTime.of(2026, 12, 31, 8, 30, 0).atZone(ZoneId.systemDefault()).toInstant()));
        newVal.putValue("D", "{d '2026-12-28'}");
        upd.setUpdateRecord(newVal.getRecordData());
        upd.setRecord(uiRead.getRecordData());
        assertEquals(1L, client.updateRecord(upd));

        IrisRecord afterUpdate = findByName(cols, TBL_INSERT, "ui-date");
        assertTrue(String.valueOf(afterUpdate.getValue("TS")).startsWith("2026-12-31 08:30:00"));
        assertEquals("2026-12-28", String.valueOf(afterUpdate.getValue("D")));
    }

    @Test
    public void testPrefilledDefaultsAreOmittedAndLetDatabaseEvaluate() {
        client.executeSqlSimple(NS, SCH, "DROP TABLE IF EXISTS \"" + SCH + "\".\"" + TBL_DEFAULT + "\"");
        client.executeSqlSimple(NS, SCH, "CREATE TABLE \"" + SCH + "\".\"" + TBL_DEFAULT + "\" ("
                + "\"ID\" INTEGER IDENTITY PRIMARY KEY, \"NAME\" VARCHAR(40), "
                + "\"TS_DEF\" TIMESTAMP DEFAULT CURRENT_TIMESTAMP, "
                + "\"D_DEF\" DATE DEFAULT CURRENT_DATE, "
                + "\"T_DEF\" TIME DEFAULT CURRENT_TIME, "
                + "\"D_LIT\" DATE DEFAULT '2026-12-30', "
                + "\"TS_LIT\" TIMESTAMP DEFAULT '2026-12-30 12:34:56')");

        List<IrisColumn> cols = client.selectColumns(new DBColumnSelectParam(NS, SCH, TBL_DEFAULT));
        assertEquals("CURRENT_TIMESTAMP", colByName(cols, "TS_DEF").getDefaultValue());
        assertEquals("CURRENT_DATE", colByName(cols, "D_DEF").getDefaultValue());
        assertEquals("CURRENT_TIME", colByName(cols, "T_DEF").getDefaultValue());
        assertEquals("'2026-12-30'", colByName(cols, "D_LIT").getDefaultValue());
        assertEquals("'2026-12-30 12:34:56'", colByName(cols, "TS_LIT").getDefaultValue());
        assertEquals(" DEFAULT CURRENT_TIMESTAMP", ShellIrisHelper.defaultValueSql(colByName(cols, "TS_DEF")));
        assertEquals(" DEFAULT CURRENT_DATE", ShellIrisHelper.defaultValueSql(colByName(cols, "D_DEF")));
        assertEquals(" DEFAULT CURRENT_TIME", ShellIrisHelper.defaultValueSql(colByName(cols, "T_DEF")));
        assertEquals(" DEFAULT '2026-12-30'", ShellIrisHelper.defaultValueSql(colByName(cols, "D_LIT")));

        // 模拟 ShellDBRecordTabController.addRecord() 预填默认值再 getRecordData()
        IrisRecord prefilled = baseRecord(TBL_DEFAULT);
        for (IrisColumn column : cols) {
            Object value = column.supportDefaultValue()
                    ? ShellRecordUtil.normalizeNewRecordDefault(column.getDefaultValue(), DBDialect.IRIS) : null;
            prefilled.putValue(column, value);
        }
        prefilled.putValue("NAME", "prefilled-default");
        DBRecordData data = prefilled.getRecordData();
        assertFalse(data.columns().contains("TS_DEF"));
        assertFalse(data.columns().contains("D_DEF"));
        assertFalse(data.columns().contains("T_DEF"));
        assertEquals(1L, insert(prefilled, TBL_DEFAULT));

        IrisRecord saved = findByName(cols, TBL_DEFAULT, "prefilled-default");
        assertNotNull(saved);
        assertNotNull("DB must evaluate CURRENT_TIMESTAMP default", saved.getValue("TS_DEF"));
        assertNotNull("DB must evaluate CURRENT_DATE default", saved.getValue("D_DEF"));
        assertNotNull("DB must evaluate CURRENT_TIME default", saved.getValue("T_DEF"));
        assertEquals("2026-12-30", String.valueOf(saved.getValue("D_LIT")));
        assertTrue(String.valueOf(saved.getValue("TS_LIT")).startsWith("2026-12-30 12:34:56"));

        // 用户显式修改默认值列后，值不等于默认表达式，必须正常写入而不是被省略
        IrisRecord overridden = baseRecord(TBL_DEFAULT);
        for (IrisColumn column : cols) {
            Object value = column.supportDefaultValue()
                    ? ShellRecordUtil.normalizeNewRecordDefault(column.getDefaultValue(), DBDialect.IRIS) : null;
            overridden.putValue(column, value);
        }
        overridden.putValue("NAME", "overridden-default");
        overridden.putValue("D_DEF", "2026-12-25");
        overridden.putValue("TS_DEF", Timestamp.valueOf("2026-12-25 06:07:08"));
        DBRecordData overrideData = overridden.getRecordData();
        assertTrue(overrideData.columns().contains("D_DEF"));
        assertTrue(overrideData.columns().contains("TS_DEF"));
        assertEquals(1L, insert(overridden, TBL_DEFAULT));

        IrisRecord savedOverride = findByName(cols, TBL_DEFAULT, "overridden-default");
        assertEquals("2026-12-25", String.valueOf(savedOverride.getValue("D_DEF")));
        assertTrue(String.valueOf(savedOverride.getValue("TS_DEF")).startsWith("2026-12-25 06:07:08"));
    }

    private static IrisRecord baseRecord(String table) {
        List<IrisColumn> cols = client.selectColumns(new DBColumnSelectParam(NS, SCH, table));
        return new IrisRecord(DBColumns.of(cols));
    }

    private static long insert(IrisRecord record, String table) {
        DBRecordInsertParam<IrisRecordPrimaryKey> ins = new DBRecordInsertParam<>(NS, SCH);
        ins.setTableName(table);
        ins.setRecord(record.getRecordData());
        return client.insertRecord(ins);
    }

    private static IrisRecord findByName(List<IrisColumn> cols, String table, String name) {
        DBRecordSelectParam<IrisColumn, IrisRecordPrimaryKey> sel = new DBRecordSelectParam<>(NS, SCH, table);
        sel.setColumns(cols);
        sel.setStart(0L);
        sel.setLimit(1000L);
        return client.selectRecords(sel).stream()
                .filter(r -> name.equals(r.getValue("NAME")))
                .findFirst().orElse(null);
    }

    private static IrisColumn colByName(List<IrisColumn> cols, String name) {
        return cols.stream().filter(c -> name.equals(c.getName())).findFirst().orElseThrow();
    }

    private static void ensureIrisDriverInstalled() throws Exception {
        JdbcDriver driver = JdbcDriverRegistry.findById(ShellJdbcDriverContext.MANAGER.list(), "iris-jdbc");
        assertTrue("iris-jdbc missing in drivers.json", (driver) != null);
        JdbcDriverVersion installed = driver.findVersion("3.11.1");
        if (installed == null || !installed.isInstalled()) {
            Path jarSource = Paths.get(System.getProperty("user.home"), ".m2", "repository", "com", "intersystems",
                    "intersystems-jdbc", "3.11.1", "intersystems-jdbc-3.11.1.jar");
            assertTrue("IRIS JDBC jar not found locally", Files.isRegularFile(jarSource));
            Path versionDir = ShellJdbcDriverContext.REGISTRY.versionDir(driver, JdbcDriverVersion.SOURCE_REMOTE, "3.11.1");
            Files.createDirectories(versionDir);
            Files.copy(jarSource, versionDir.resolve("intersystems-jdbc-3.11.1.jar"), StandardCopyOption.REPLACE_EXISTING);
            JdbcDriverVersion version = new JdbcDriverVersion();
            version.setVersion("3.11.1");
            version.setCoordinate("com.intersystems:intersystems-jdbc:3.11.1");
            version.setJarFile("intersystems-jdbc-3.11.1.jar");
            version.setDriverClass("com.intersystems.jdbc.IRISDriver");
            version.setSource(JdbcDriverVersion.SOURCE_REMOTE);
            version.setDepFiles(List.of());
            ShellJdbcDriverContext.REGISTRY.writeMetadata(versionDir, driver, version);
        }
    }
}
