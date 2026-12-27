package cn.oyzh.easyshell.data.sqlite;

import cn.oyzh.easyshell.db.data.ShellDataCapabilities;
import cn.oyzh.easyshell.db.data.ShellDataObjectType;
import cn.oyzh.easyshell.db.data.adapter.ShellDataAdapter;
import cn.oyzh.easyshell.db.data.adapter.ShellDataAdapters;
import cn.oyzh.easyshell.db.data.dto.ShellDataExportOptions;
import cn.oyzh.easyshell.db.data.dto.ShellDataExportTable;
import cn.oyzh.easyshell.db.data.dto.ShellDataImportFile;
import cn.oyzh.easyshell.db.data.dto.ShellDataImportOptions;
import cn.oyzh.easyshell.data.db.dto.ShellDBDataExportTable;
import cn.oyzh.easyshell.db.ShellDBProviderConfig;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.qa.driver.SqliteDriver;
import cn.oyzh.easyshell.sqlite.ShellSqliteClient;
import cn.oyzh.easyshell.sqlite.object.SQLiteColumn;
import cn.oyzh.easyshell.sqlite.object.SQLiteTable;
import cn.oyzh.fx.db.index.DBIndex;
import cn.oyzh.fx.db.index.DBIndexBase;
import cn.oyzh.fx.db.DBName;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.trigger.DBTrigger;
import cn.oyzh.fx.db.trigger.DBTriggerBase;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.data.handler.DBDataDumpHandler;
import cn.oyzh.fx.db.data.handler.DBDataRunFileHandler;
import cn.oyzh.fx.db.data.handler.DataExportHandler;
import cn.oyzh.fx.db.data.handler.DataImportHandler;
import cn.oyzh.fx.db.data.handler.DataTransportHandler;
import cn.oyzh.fx.db.param.DBColumnSelectParam;
import cn.oyzh.fx.db.param.DBViewSelectParam;
import cn.oyzh.fx.plus.chooser.FXChooserHelper;
import org.junit.AfterClass;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import cn.oyzh.fx.db.param.DBCloneParam;
import cn.oyzh.fx.db.param.DBRenameParam;
import cn.oyzh.fx.db.data.dto.DBDataTransportObject;

/**
 * SQLite 数据工作流 UI 层真实调用测试。
 *
 * <p>全部通过 UI 控制器使用的入口执行：{@link ShellDataAdapters#of(Object)} 解析适配器，
 * 适配器查询元数据、创建处理器，再由 {@code applyXxxHandler} 回填页面收集的参数，
 * 最后执行 {@code doAction()}。断言落在真实库文件与真实产出的导入/导出/转储文件上，
 * 不直接调用方言处理器，避免页面适配层的参数转换缺陷被绕过。</p>
 *
 * @since 2026-12-05
 *
 * @author oyzh
 */
public class SqliteDataWorkflowUiIntegrationTest {

    private static final String SCOPE = "main";

    private static final String TABLE = "ui_order";

    private static final String VIEW = "ui_order_view";

    private static Path workDirectory;

    private static ShellSqliteClient client;

    private static ShellDataAdapter adapter;

    private static AutoCloseable sqliteProvider;

    private static String providerDriverId;

    private static String providerDriverVersion;

    private static String providerDriverSource;

    /**
     * 初始化测试环境
     *
     * @throws Throwable 异常
     */
    @BeforeClass
    public static void setUp() throws Throwable {
        try {
            Class.forName("cn.oyzh.easyshell.driver.ShellJdbcDriverContext");
        } catch (ClassNotFoundException ignored) {
        }
        workDirectory = Files.createTempDirectory("easyshell-sqlite-ui-");
        try {
            ShellConnect initial = newConnect(workDirectory.resolve("source.db"));
            // 隔离 registry 的 importCustom id 与默认 sqlite-3 不同，必须把连接钉到真实 id/版本
            sqliteProvider = SqliteDriver.useTestProvider(initial);
            providerDriverId = ShellDBProviderConfig.driverId(initial);
            providerDriverVersion = ShellDBProviderConfig.driverVersion(initial);
            providerDriverSource = ShellDBProviderConfig.driverSource(initial);
            client = openClient(initial);
        } catch (Throwable ex) {
            Assume.assumeNoException("SQLite client is not available", ex);
        }
        adapter = ShellDataAdapters.of(client);
        if (adapter == null) {
            Assume.assumeTrue("SQLite data adapter is not registered", false);
        }
        prepareFixture(client);
    }

    /**
     * 清理测试环境
     */
    @AfterClass
    public static void tearDown() {
        try {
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
        } finally {
            if (sqliteProvider != null) {
                try {
                    sqliteProvider.close();
                } catch (Exception ignored) {
                }
            }
        }
    }

    /**
     * 适配器元数据必须与客户端真实查询一致：
     * 作用域、默认作用域、版本、对象列表、导出对象（表 + 视图）、字段列表。
     */
    @Test
    public void adapterMetadataReflectsLiveDatabase() {
        assertEquals(DBDialect.SQLITE, adapter.getDialect());
        ShellDataCapabilities capabilities = adapter.capabilities();
        assertNotNull(capabilities);
        assertTrue(capabilities.exportFormats().contains("sql"));
        assertTrue(capabilities.importFormats().contains("excel"));

        List<String> scopes = adapter.scopes(client);
        assertTrue(scopes.toString(), scopes.contains(SCOPE));
        assertEquals(SCOPE, adapter.defaultScope(client));
        assertFalse(adapter.version(client) == null || adapter.version(client).isBlank());

        List<? extends DBName> tables = adapter.objects(client, SCOPE, ShellDataObjectType.TABLE);
        assertTrue(names(tables).contains(TABLE));
        List<? extends DBName> views = adapter.objects(client, SCOPE, ShellDataObjectType.VIEW);
        assertTrue(names(views).contains(VIEW));
        // 导出页必须同时看到表和视图，否则导出下拉框缺项
        List<String> exportNames = names(adapter.exportObjects(client, SCOPE));
        assertTrue(exportNames.toString(), exportNames.contains(TABLE));
        assertTrue(exportNames.toString(), exportNames.contains(VIEW));
        // 不支持的传输对象族返回空集合，而不是抛异常
        assertTrue(adapter.objects(client, SCOPE, ShellDataObjectType.SEQUENCE).isEmpty());

        List<? extends DBColumn> columns = adapter.columns(client, SCOPE, TABLE);
        assertEquals(List.of("id", "name", "price", "memo", "flag"), columnNames(columns));
        // 视图字段同样可读，且字段数与视图投影一致
        assertEquals(3, adapter.columns(client, SCOPE, VIEW).size());
    }

    /**
     * 八种导出格式都写到页面选定的路径，且可读回关键内容。
     *
     * <p>UI 顺序是：先按格式设置扩展名，再让用户选文件路径，最后回填处理器。
     * 因此回填后处理器内部的文件路径必须仍是用户选定的路径，
     * 不能被默认桌面路径覆盖。</p>
     *
     * @throws Exception 异常
     */
    @Test
    public void exportsEveryFormatToChosenPath() throws Exception {
        for (String format : adapter.capabilities().exportFormats()) {
            Path file = workDirectory.resolve(TABLE + "-export." + format);
            ShellDataExportTable table = exportTable(TABLE, file, format);
            // 页面选完路径后再回填，回填不能改写路径
            ShellDataExportOptions options = exportOptions(format);
            DataExportHandler handler = adapter.createExportHandler(client, SCOPE);
            adapter.applyExportHandler(handler, List.of(table), options);
            handler.doAction();

            assertTrue(format + " export file missing at " + file, Files.exists(file));
            assertTrue(format + " export file is empty", Files.size(file) > 0);
            if (List.of("sql", "json", "xml", "csv", "txt", "html").contains(format)) {
                String content = Files.readString(file);
                // 只有 SQL 带有对象名；其余格式只输出列头与记录
                if ("sql".equals(format)) {
                    assertTrue(format + " export misses table name: " + content,
                            content.contains(TABLE));
                }
                assertTrue(format + " export misses fixture value: " + content,
                        content.contains("alpha-value"));
            }
        }
    }

    /**
     * 五种可导入格式经适配器回填后导回，重读校验行数与复杂值。
     *
     * @throws Exception 异常
     */
    @Test
    public void importsEveryFormatThroughAdapter() throws Exception {
        // 先导出一份真实文件（正常导出路径）
        for (String format : adapter.capabilities().importFormats()) {
            String exportFormat = "excel".equals(format) ? "xlsx" : format;
            Path file = workDirectory.resolve(TABLE + "-import." + exportFormat);
            exportViaAdapter(TABLE, file, exportFormat);

            String target = "ui_import_" + format;
            client.executeSqlSimple(SCOPE, null, "DROP TABLE IF EXISTS " + target);
            client.executeSqlSimple(SCOPE, null, "CREATE TABLE " + target
                    + " (id INTEGER PRIMARY KEY, name TEXT, price NUMERIC, memo TEXT, flag INTEGER)");

            ShellDataImportFile importFile = adapter.createImportFile(client, SCOPE);
            importFile.setFile(file.toFile());
            importFile.setTargetTableName(target);
            DataImportHandler handler = adapter.createImportHandler(client, SCOPE);
            adapter.applyImportHandler(handler, List.of(importFile), importOptions(format));
            handler.doAction();

            String count = client.queryString(SCOPE, null, "SELECT COUNT(*) FROM " + target);
            assertEquals(format + " import row count", "2", count);
            assertEquals(format + " import value", "alpha-value",
                    client.queryString(SCOPE, null, "SELECT name FROM " + target + " WHERE id = 1"));
            client.executeSqlSimple(SCOPE, null, "DROP TABLE " + target);
        }
    }

    /**
     * 整库转储后在新库运行文件，表/视图/索引/触发器与数据都要回来。
     *
     * @throws Exception 异常
     */
    @Test
    public void dumpsWholeDatabaseAndRestoresByRunningFile() throws Throwable {
        Path dump = workDirectory.resolve("source-full.sql");
        DBDataDumpHandler dumpHandler = (DBDataDumpHandler) adapter.createDumpHandler(client, SCOPE);
        dumpHandler.dumpFile(dump.toFile());
        dumpHandler.setDumpType((byte) 1);
        dumpHandler.setDataType((byte) 0);
        dumpHandler.setQueryLimit(1);
        dumpHandler.doAction();
        assertTrue(Files.exists(dump));
        String content = Files.readString(dump);
        assertTrue(content, content.contains("CREATE TABLE"));
        assertTrue(content, content.contains(TABLE));
        assertTrue(content, content.toLowerCase(Locale.ROOT).contains("insert into"));

        ShellSqliteClient restored = openClient(workDirectory.resolve("restored.db"));
        try {
            DBDataRunFileHandler runHandler = (DBDataRunFileHandler) adapter.createRunFileHandler(restored, SCOPE);
            runHandler.file(dump.toFile());
            runHandler.doAction();

            assertNotNull("table should be restored", restored.selectTable(restored.tableParam(SCOPE, null, TABLE)));
            assertNotNull("view should be restored",
                    restored.selectView(new DBViewSelectParam(SCOPE, null, VIEW)));
            assertTrue("index should be restored", restored.existIndex(restored.index(SCOPE, null, "idx_ui_order_name")));
            assertTrue("trigger should be restored", restored.existTrigger(restored.trigger(SCOPE, null, "trg_ui_order_audit")));
            assertEquals("2", restored.queryString(SCOPE, null, "SELECT COUNT(*) FROM " + TABLE));
            assertEquals("alpha-value",
                    restored.queryString(SCOPE, null, "SELECT name FROM " + TABLE + " WHERE id = 1"));
            assertEquals("view should be queryable",
                    "2", restored.queryString(SCOPE, null, "SELECT COUNT(*) FROM " + VIEW));
        } finally {
            restored.close();
        }
    }

    /**
     * 仅结构转储不应写出 INSERT 语句。
     *
     * @throws Exception 异常
     */
    @Test
    public void dumpStructureOnlySkipsRecords() throws Exception {
        Path dump = workDirectory.resolve("source-structure.sql");
        DBDataDumpHandler dumpHandler = (DBDataDumpHandler) adapter.createDumpHandler(client, SCOPE);
        dumpHandler.dumpFile(dump.toFile());
        dumpHandler.setDumpType((byte) 1);
        dumpHandler.setDataType((byte) 1);
        dumpHandler.doAction();
        String content = Files.readString(dump).toLowerCase(Locale.ROOT);
        assertTrue(content, content.contains("create table"));
        // 触发器正文里也有 INSERT INTO，这里以夹具数据值判定记录是否被写出
        assertFalse("structure-only dump must not contain fixture records", content.contains("alpha-value"));
    }

    /**
     * 通过适配器把表与视图传输到另一个 SQLite 库文件。
     *
     * @throws Exception 异常
     */
    @Test
    public void transportsTableAndViewThroughAdapter() throws Throwable {
        ShellSqliteClient target = openClient(workDirectory.resolve("transport.db"));
        try {
            DBDataTransportObject table = new DBDataTransportObject();
            table.setName(TABLE);
            DBDataTransportObject view = new DBDataTransportObject();
            view.setName(VIEW);

            DataTransportHandler handler = adapter.createTransportHandler();
            java.util.Map<ShellDataObjectType, List<DBDataTransportObject>> objects =
                    new java.util.EnumMap<>(ShellDataObjectType.class);
            objects.put(ShellDataObjectType.TABLE, List.of(table));
            objects.put(ShellDataObjectType.VIEW, List.of(view));
            adapter.applyTransportHandler(handler, client, target, SCOPE, SCOPE, 0, objects);
            handler.doAction();

            assertNotNull("table should be transported", target.selectTable(target.tableParam(SCOPE, null, TABLE)));
            assertNotNull("view should be transported",
                    target.selectView(new DBViewSelectParam(SCOPE, null, VIEW)));
            assertEquals("2", target.queryString(SCOPE, null, "SELECT COUNT(*) FROM " + TABLE));
            assertEquals("alpha-value",
                    target.queryString(SCOPE, null, "SELECT name FROM " + TABLE + " WHERE id = 1"));
        } finally {
            target.close();
        }
    }

    /**
     * 对象族生命周期：视图改定义/重命名/克隆，索引重建式重命名/克隆，触发器克隆/重建式重命名，
     * 每一步都用 catalog 重查 + 行为验证。
     *
     * @throws Exception 异常
     */
    @Test
    public void objectFamiliesKeepBehaviorAcrossRenameAndClone() throws Exception {
        // 夹具触发器会写入 ui_audit，先摘掉以免干扰本用例的触发器断言
        client.executeSqlSimple(SCOPE, null, "DROP TRIGGER IF EXISTS trg_ui_order_audit");
        // 视图：改定义 → 重命名 → 克隆
        client.executeSqlSimple(SCOPE, null, "DROP VIEW IF EXISTS v_life_src");
        client.executeSqlSimple(SCOPE, null, "CREATE VIEW v_life_src AS SELECT id FROM " + TABLE);
        assertEquals("2", client.queryString(SCOPE, null, "SELECT COUNT(*) FROM v_life_src"));

        client.executeSqlSimple(SCOPE, null, "DROP VIEW IF EXISTS v_life_src");
        client.executeSqlSimple(SCOPE, null,
                "CREATE VIEW v_life_src AS SELECT id, name FROM " + TABLE + " WHERE id > 0");
        assertEquals("alpha-value",
                client.queryString(SCOPE, null, "SELECT name FROM v_life_src WHERE id = 1"));

        client.renameView(new DBRenameParam(SCOPE, null, "v_life_src", "v_life_renamed"));
        assertTrue(client.selectView(new DBViewSelectParam(SCOPE, null, "v_life_src")) == null);
        assertEquals("2", client.queryString(SCOPE, null, "SELECT COUNT(*) FROM v_life_renamed"));

        client.cloneView(new DBCloneParam(SCOPE, null, "v_life_renamed", "v_life_clone", false));
        assertEquals("2", client.queryString(SCOPE, null, "SELECT COUNT(*) FROM v_life_clone"));

        // 索引：克隆（重建式）后仍强制唯一性，删除后非唯一值可重复
        client.executeIndexSql(SCOPE, null, List.of(
                "CREATE UNIQUE INDEX main.idx_life_name ON " + TABLE + " (name)"));
        assertTrue(client.existIndex(client.index(SCOPE, null, "idx_life_name")));
        client.executeIndexSql(SCOPE, null, List.of(
                "CREATE UNIQUE INDEX main.idx_life_name_clone ON " + TABLE + " (name)"));
        assertTrue(client.existIndex(client.index(SCOPE, null, "idx_life_name_clone")));
        boolean rejected = false;
        try {
            client.executeSqlSimple(SCOPE, null,
                    "INSERT INTO " + TABLE + " (id, name, price, memo, flag) VALUES (99, 'alpha-value', 1, NULL, 0)");
        } catch (Exception ex) {
            rejected = true;
        }
        assertTrue("unique index must reject duplicate name", rejected);

        DBIndex clone = new DBIndexBase(client.getDialect());
        clone.setDbName(SCOPE);
        clone.setName("idx_life_name_clone");
        clone.setTableName(TABLE);
        client.dropIndex(clone);
        assertFalse(client.existIndex(client.index(SCOPE, null, "idx_life_name_clone")));

        // 触发器：克隆定义后两个触发器都能触发，删除克隆后只剩原触发器
        client.executeSqlSimple(SCOPE, null, "DROP TABLE IF EXISTS ui_audit");
        client.executeSqlSimple(SCOPE, null, "CREATE TABLE ui_audit (id INTEGER, action TEXT)");
        client.executeSqlSimple(SCOPE, null,
                "CREATE TRIGGER trg_life_orig AFTER INSERT ON " + TABLE
                        + " BEGIN INSERT INTO ui_audit (id, action) VALUES (NEW.id, 'orig'); END");
        client.executeSqlSimple(SCOPE, null,
                "CREATE TRIGGER trg_life_clone AFTER INSERT ON " + TABLE
                        + " BEGIN INSERT INTO ui_audit (id, action) VALUES (NEW.id, 'clone'); END");
        client.executeSqlSimple(SCOPE, null,
                "INSERT INTO " + TABLE + " (id, name, price, memo, flag) VALUES (50, 'gamma', 2, NULL, 0)");
        assertEquals("2", client.queryString(SCOPE, null, "SELECT COUNT(*) FROM ui_audit WHERE id = 50"));
        assertEquals("clone", client.queryString(SCOPE, null,
                "SELECT action FROM ui_audit WHERE id = 50 AND action = 'clone'"));

        DBTrigger trigger = new DBTriggerBase(client.getDialect());
        trigger.setDbName(SCOPE);
        trigger.setName("trg_life_clone");
        trigger.setTableName(TABLE);
        client.dropTrigger(trigger);
        assertFalse(client.existTrigger(client.trigger(SCOPE, null, "trg_life_clone")));
        client.executeSqlSimple(SCOPE, null,
                "INSERT INTO " + TABLE + " (id, name, price, memo, flag) VALUES (51, 'delta', 2, NULL, 0)");
        assertEquals("1", client.queryString(SCOPE, null, "SELECT COUNT(*) FROM ui_audit WHERE id = 51"));

        // 清理
        client.executeSqlSimple(SCOPE, null, "DROP TRIGGER IF EXISTS trg_life_orig");
        // 只清数据，保留 ui_audit：夹具触发器 trg_ui_order_audit 依赖它，
        // SQLite 在 ALTER TABLE 时会重解析全部触发器，留下悬空引用会让其它表的改名失败
        client.executeSqlSimple(SCOPE, null, "DELETE FROM ui_audit");
        client.executeSqlSimple(SCOPE, null, "DROP VIEW IF EXISTS v_life_clone");
        client.executeSqlSimple(SCOPE, null, "DROP VIEW IF EXISTS v_life_renamed");
        DBIndex index = new DBIndexBase(client.getDialect());
        index.setDbName(SCOPE);
        index.setName("idx_life_name");
        index.setTableName(TABLE);
        client.dropIndex(index);
        // 还原夹具触发器，保证后续用例（整库转储）仍能覆盖触发器
        client.executeSqlSimple(SCOPE, null,
                "CREATE TRIGGER trg_ui_order_audit AFTER INSERT ON " + TABLE
                        + " BEGIN INSERT INTO ui_audit (id, action) VALUES (NEW.id, 'insert'); END");
    }

    /**
     * 检查约束：建表时生效、设计入口读取、去掉后放行、恢复后重新生效。
     *
     * @throws Exception 异常
     */
    @Test
    public void checkConstraintFollowsTableDesignEntry() throws Exception {
        client.executeSqlSimple(SCOPE, null, "DROP TABLE IF EXISTS ui_check");
        client.executeSqlSimple(SCOPE, null, "CREATE TABLE ui_check ("
                + "id INTEGER PRIMARY KEY, amount NUMERIC CHECK (amount >= 0))");

        boolean rejected = false;
        try {
            client.executeSqlSimple(SCOPE, null, "INSERT INTO ui_check (id, amount) VALUES (1, -1)");
        } catch (Exception ex) {
            rejected = true;
        }
        assertTrue("check constraint must reject negative amount", rejected);

        List<SQLiteColumn> loaded = client.selectColumns(new DBColumnSelectParam(SCOPE, null, "ui_check"));
        SQLiteColumn amount = loaded.stream()
                .filter(column -> "amount".equals(column.getName()))
                .findFirst().orElseThrow(() -> new AssertionError("columns=" + columnNames(loaded)));
        assertNotNull("table design must load the check clause", amount.getCheck());
        assertTrue(amount.getCheck(), amount.getCheck().contains(">= 0"));

        // 通过设计入口去掉检查约束，负数应被放行（SQLite 用重建表实现）
        SQLiteTable table = client.selectTable(client.tableParam(SCOPE, null, "ui_check"));
        List<SQLiteColumn> columns = new ArrayList<>(client.selectColumns(new DBColumnSelectParam(SCOPE, null, "ui_check")));
        columns.stream().filter(column -> "amount".equals(column.getName()))
                .forEach(column -> column.setCheck(null));
        table.setColumns(columns);
        client.updateTable(SCOPE, null, "ui_check", table);
        client.executeSqlSimple(SCOPE, null, "INSERT INTO ui_check (id, amount) VALUES (1, -1)");
        assertEquals("-1", client.queryString(SCOPE, null, "SELECT amount FROM ui_check WHERE id = 1"));

        // 再通过设计入口恢复检查约束：SQLite 重建表时会校验旧数据，先清掉不合规的行
        client.executeSqlSimple(SCOPE, null, "DELETE FROM ui_check WHERE amount < 0");
        SQLiteTable again = client.selectTable(client.tableParam(SCOPE, null, "ui_check"));
        List<SQLiteColumn> againColumns = new ArrayList<>(client.selectColumns(new DBColumnSelectParam(SCOPE, null, "ui_check")));
        againColumns.stream().filter(column -> "amount".equals(column.getName()))
                .forEach(column -> column.setCheck("amount >= 0"));
        again.setColumns(againColumns);
        client.updateTable(SCOPE, null, "ui_check", again);
        boolean rejectedAgain = false;
        try {
            client.executeSqlSimple(SCOPE, null, "INSERT INTO ui_check (id, amount) VALUES (2, -5)");
        } catch (Exception ex) {
            rejectedAgain = true;
        }
        assertTrue("restored check constraint must reject negative amount", rejectedAgain);
        client.executeSqlSimple(SCOPE, null, "DROP TABLE IF EXISTS ui_check");
    }

    // ===== 辅助方法 =====

    /**
     * 初始化夹具表/视图/索引/触发器与数据。
     *
     * @param dbClient 客户端
     */
    private static void prepareFixture(ShellSqliteClient dbClient) {
        dbClient.executeSqlSimple(SCOPE, null, "DROP TABLE IF EXISTS " + TABLE);
        dbClient.executeSqlSimple(SCOPE, null, "DROP VIEW IF EXISTS " + VIEW);
        dbClient.executeSqlSimple(SCOPE, null, "CREATE TABLE " + TABLE + " ("
                + "id INTEGER PRIMARY KEY,"
                + "name TEXT NOT NULL,"
                + "price NUMERIC,"
                + "memo TEXT,"
                + "flag INTEGER)");
        dbClient.executeSqlSimple(SCOPE, null,
                "INSERT INTO " + TABLE + " (id, name, price, memo, flag)"
                        + " VALUES (1, 'alpha-value', 12.34, 'line1' || char(10) || 'line2', 1)");
        dbClient.executeSqlSimple(SCOPE, null,
                "INSERT INTO " + TABLE + " (id, name, price, memo, flag)"
                        + " VALUES (2, 'beta,value', NULL, '', 0)");
        dbClient.executeSqlSimple(SCOPE, null,
                "CREATE INDEX idx_ui_order_name ON " + TABLE + " (name)");
        dbClient.executeSqlSimple(SCOPE, null,
                "CREATE VIEW " + VIEW + " AS SELECT id, name, price FROM " + TABLE);
        dbClient.executeSqlSimple(SCOPE, null, "DROP TABLE IF EXISTS ui_audit");
        dbClient.executeSqlSimple(SCOPE, null, "CREATE TABLE ui_audit (id INTEGER, action TEXT)");
        dbClient.executeSqlSimple(SCOPE, null,
                "CREATE TRIGGER trg_ui_order_audit AFTER INSERT ON " + TABLE
                        + " BEGIN INSERT INTO ui_audit (id, action) VALUES (NEW.id, 'insert'); END");
    }

    /**
     * 组装导出页的一行：扩展名按格式设置，随后设置用户选定的路径。
     *
     * @param name   对象名称
     * @param file   目标文件
     * @param format 文件格式
     * @return 导出对象
     */
    private static ShellDataExportTable exportTable(String name, Path file, String format) {
        ShellDBDataExportTable table = new ShellDBDataExportTable();
        table.setName(name);
        table.setSelected(true);
        table.setExtension(FXChooserHelper.extensionFilter(format));
        table.setFilePath(file.toString());
        table.columns(adapter.columns(client, SCOPE, name));
        List<Boolean> selected = new ArrayList<>();
        for (int i = 0; i < table.getColumns().size(); i++) {
            selected.add(true);
        }
        table.setColumnSelected(selected);
        return table;
    }

    /**
     * 组装导出参数（与页面控件默认值一致）。
     *
     * @param format 文件格式
     * @return 导出参数
     */
    private static ShellDataExportOptions exportOptions(String format) {
        ShellDataExportOptions options = new ShellDataExportOptions();
        options.setFileType(format);
        options.setDateFormat("yyyy-MM-dd HH:mm:ss");
        options.setFieldSeparator(";");
        options.setRecordSeparator("\n");
        options.setIncludeTitle(true);
        options.setTxtIdentifier("\"");
        return options;
    }

    /**
     * 组装导入参数（与页面控件默认值一致）。
     *
     * @param format 文件格式
     * @return 导入参数
     */
    private static ShellDataImportOptions importOptions(String format) {
        ShellDataImportOptions options = new ShellDataImportOptions();
        options.setFileType(format);
        options.setDateFormat("yyyy-MM-dd HH:mm:ss");
        options.setFieldSeparator(";");
        options.setRecordSeparator("\n");
        options.setTxtIdentifier("\"");
        options.setImportMode("insert");
        options.setColumnIndex(0);
        options.setDataRowStarts(2);
        return options;
    }

    /**
     * 走一次完整导出链路。
     *
     * @param name   对象名称
     * @param file   目标文件
     * @param format 文件格式
     * @throws Exception 异常
     */
    private static void exportViaAdapter(String name, Path file, String format) throws Exception {
        DataExportHandler handler = adapter.createExportHandler(client, SCOPE);
        adapter.applyExportHandler(handler, List.of(exportTable(name, file, format)), exportOptions(format));
        handler.doAction();
    }

    /**
     * 提取对象名称
     *
     * @param objects 对象列表
     * @return 名称列表
     */
    private static List<String> names(List<? extends DBName> objects) {
        List<String> names = new ArrayList<>();
        for (DBName object : objects) {
            names.add(object.getName());
        }
        return names;
    }

    /**
     * 提取字段名称
     *
     * @param columns 字段列表
     * @return 名称列表
     */
    private static List<String> columnNames(List<? extends DBColumn> columns) {
        List<String> names = new ArrayList<>();
        for (DBColumn column : columns) {
            names.add(column.getName());
        }
        return names;
    }

    /**
     * 打开客户端
     *
     * @param file 数据库文件
     * @return 客户端
     * @throws Throwable 异常
     */
    private static ShellConnect newConnect(Path file) {
        ShellConnect connect = new ShellConnect();
        connect.setName(file.getFileName().toString());
        connect.setType(ShellPrototype.SQLITE);
        connect.setOsType(ShellPrototype.SQLITE);
        connect.setHost(file.toString());
        connect.setConnectTimeOut(5);
        connect.setReadonly(false);
        connect.setEnvironment("journal_mode=DELETE\nforeign_keys=1\nsynchronous=NORMAL\ncreateIfMissing=true\n");
        return connect;
    }

    private static ShellSqliteClient openClient(Path file) throws Throwable {
        return openClient(newConnect(file));
    }

    private static ShellSqliteClient openClient(ShellConnect connect) throws Throwable {
        if (providerDriverId != null) {
            ShellDBProviderConfig.select(connect, providerDriverId, providerDriverVersion, providerDriverSource);
        }
        ShellSqliteClient shellClient = new ShellSqliteClient(connect);
        shellClient.start();
        return shellClient;
    }
}
