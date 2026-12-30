package cn.oyzh.easyshell.iris;

import cn.oyzh.easyshell.db.index.ShellIndexHelper;
import cn.oyzh.easyshell.db.record.ShellRecordTargets;
import cn.oyzh.easyshell.db.trigger.ShellTriggerHelper;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.iris.condition.IrisConditionUtil;
import cn.oyzh.easyshell.iris.generator.table.IrisTableAlertSqlGenerator;
import cn.oyzh.easyshell.iris.object.IrisColumn;
import cn.oyzh.easyshell.iris.object.IrisDatabase;
import cn.oyzh.easyshell.iris.object.IrisForeignKey;
import cn.oyzh.easyshell.iris.object.IrisFunction;
import cn.oyzh.easyshell.iris.object.IrisSchema;
import cn.oyzh.easyshell.iris.object.IrisIndex;
import cn.oyzh.easyshell.iris.object.IrisProcedure;
import cn.oyzh.easyshell.iris.object.IrisRecord;
import cn.oyzh.easyshell.iris.object.IrisRecordFilter;
import cn.oyzh.easyshell.iris.object.IrisRecordPrimaryKey;
import cn.oyzh.easyshell.iris.object.IrisRoutineParam;
import cn.oyzh.easyshell.iris.object.IrisTable;
import cn.oyzh.easyshell.iris.object.IrisTrigger;
import cn.oyzh.easyshell.iris.object.IrisView;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.easyshell.query.iris.ShellIrisExecuteResult;
import cn.oyzh.easyshell.query.iris.ShellIrisExplainResult;
import cn.oyzh.easyshell.util.iris.ShellIrisColumnUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.DBSchema;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.condition.DBEqCondition;
import cn.oyzh.fx.db.condition.DBCondition;
import cn.oyzh.fx.db.param.DBCloneParam;
import cn.oyzh.fx.db.param.DBColumnSelectParam;
import cn.oyzh.fx.db.param.DBForeignKeySelectParam;
import cn.oyzh.fx.db.param.DBFunctionAlertParam;
import cn.oyzh.fx.db.param.DBFunctionCreateParam;
import cn.oyzh.fx.db.param.DBFunctionSelectParam;
import cn.oyzh.fx.db.param.DBIndexSelectParam;
import cn.oyzh.fx.db.param.DBProcedureAlertParam;
import cn.oyzh.fx.db.param.DBProcedureCreateParam;
import cn.oyzh.fx.db.param.DBProcedureSelectParam;
import cn.oyzh.fx.db.param.DBRenameParam;
import cn.oyzh.fx.db.param.DBRecordDeleteParam;
import cn.oyzh.fx.db.param.DBRecordInsertParam;
import cn.oyzh.fx.db.param.DBRecordSelectParam;
import cn.oyzh.fx.db.param.DBRecordUpdateParam;
import cn.oyzh.fx.db.param.DBRoutineParamSelectParam;
import cn.oyzh.fx.db.param.DBTableAlertParam;
import cn.oyzh.fx.db.param.DBTableCreateParam;
import cn.oyzh.fx.db.param.DBTableSelectParam;
import cn.oyzh.fx.db.param.DBTriggerSelectParam;
import cn.oyzh.fx.db.param.DBViewAlertParam;
import cn.oyzh.fx.db.param.DBViewCreateParam;
import cn.oyzh.fx.db.param.DBViewSelectParam;
import cn.oyzh.fx.db.query.DBQueryResults;
import cn.oyzh.fx.db.record.DBRecordData;
import org.junit.AfterClass;
import org.junit.BeforeClass;
import org.junit.Test;
import cn.oyzh.easyshell.db.ShellDBProviderConfig;
import cn.oyzh.fx.db.driver.JdbcDriver;
import cn.oyzh.fx.db.driver.JdbcDriverRegistry;
import cn.oyzh.fx.db.driver.JdbcDriverVersion;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;

import java.math.BigDecimal;
import java.sql.CallableStatement;
import java.sql.Connection;
import java.sql.Date;
import java.sql.ResultSet;
import java.sql.Time;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

/**
 * InterSystems IRIS 专用客户端真库集成测试（Docker 容器 easyshell-iris）。
 * <p>覆盖连接、命名空间与模式、表/列/主键/索引(BTREE+BITMAP)/外键、视图、多事件触发器、
 * 函数与过程全生命周期、批量执行分类与异常传播、EXPLAIN、记录 CRUD 与全类型往返。</p>
 *
 * @author oyzh
 * @since 2026-12-30
 */
public class IrisClientIntegrationTest {

    private static final String NS = "USER";
    private static final String SCH = "IRS_T";
    private static final String SCH2 = "IRS_T2";
    private static final String HOST = "127.0.0.1";
    private static final String PORT = "11972";
    private static final String USER = "_SYSTEM";
    private static final String PASSWORD = "Iris#Pass2026";

    private static ShellIrisClient client;

    /**
     * 初始化 JavaFX、驱动与 IRIS 列模型，并连接 Docker IRIS 真库
     *
     * @throws Exception 异常
     */
    @BeforeClass
    public static void setUpClass() throws Exception {
        JavaFxToolkitSupport.ensureStarted();
        ShellJdbcDriverContext.initialize();
        ensureIrisDriverInstalled();
        ShellIrisColumnUtil.init();
        IrisConditionUtil.ensureRegistered();
        client = openClient(HOST + ":" + PORT);
        recreateSchema(NS, SCH);
        recreateSchema(NS, SCH2);
    }

    /**
     * 清理测试 schema 并关闭客户端
     */
    @AfterClass
    public static void tearDownClass() {
        if (client != null) {
            for (String sch : new String[]{SCH, SCH2}) {
                try {
                    client.executeSqlSimple(NS, sch, "DROP SCHEMA IF EXISTS \"" + sch + "\" CASCADE");
                } catch (Exception ignored) {
                    for (IrisTable t : client.selectTables(NS, sch)) {
                        try {
                            client.dropTable(t);
                        } catch (Exception ignored2) {
                        }
                    }
                }
            }
            try {
                client.close();
            } catch (Exception ignored) {
            }
        }
    }

    private static ShellIrisClient openClient(String hostPort) throws Exception {
        ShellConnect connect = new ShellConnect();
        connect.setName("iris-client-it");
        connect.setType(ShellPrototype.IRIS);
        connect.setOsType(ShellPrototype.IRIS);
        connect.setHost(hostPort);
        connect.setDatabase(NS);
        connect.setUser(USER);
        connect.setPassword(PASSWORD);
        connect.setConnectTimeOut(15);
        ShellDBProviderConfig.select(connect, "iris-jdbc", "3.11.1", JdbcDriverVersion.SOURCE_REMOTE);
        ShellIrisClient cl = new ShellIrisClient(connect);
        try {
            cl.start(30000);
        } catch (Throwable th) {
            throw new IllegalStateException("IRIS client start failed", th);
        }
        assertTrue("IRIS real connection must be established for " + hostPort, cl.isConnected());
        return cl;
    }

    private static void recreateSchema(String ns, String sch) {
        try {
            client.executeSqlSimple(ns, sch, "DROP SCHEMA IF EXISTS \"" + sch + "\" CASCADE");
        } catch (Exception ignored) {
        }
        DBSchema schema = new IrisSchema();
        schema.setName(sch);
        schema.setDbName(ns);
        client.createSchema(schema);
    }

    private static IrisColumn col(String name, String type, Integer size, Integer digits) {
        IrisColumn c = new IrisColumn();
        c.setDbName(NS);
        c.setSchema(SCH);
        c.setName(name);
        c.setType(type);
        c.setSize(size);
        c.setDigits(digits);
        c.setNullable(true);
        c.setPosition(1);
        c.initStatus();
        return c;
    }

    private static IrisTable createTable(String sch, String name, List<IrisColumn> cols) {
        IrisTable table = new IrisTable();
        table.setDbName(NS);
        table.setSchema(sch);
        table.setName(name);
        DBTableCreateParam<IrisTable> param = new DBTableCreateParam<>(table);
        param.setDbName(NS);
        param.setSchema(sch);
        param.setTableName(name);
        param.setTable(table);
        param.setColumns(DBColumns.of(cols));
        client.createTable(param);
        return table;
    }

    private static void dropTableQuietly(String sch, String name) {
        try {
            client.executeSqlSimple(NS, sch, "DROP TABLE IF EXISTS \"" + sch + "\".\"" + name + "\"");
        } catch (Exception ignored) {
        }
    }

    private static void dropViewQuietly(String sch, String name) {
        try {
            client.executeSqlSimple(NS, sch, "DROP VIEW IF EXISTS \"" + sch + "\".\"" + name + "\"");
        } catch (Exception ignored) {
        }
    }

    private static long countRows(String sch, String table) {
        Object val = scalarValue("SELECT COUNT(*) FROM \"" + sch + "\".\"" + table + "\"");
        return ((Number) val).longValue();
    }

    private static Object scalarValue(String sql) {
        DBQueryResults<ShellIrisExecuteResult> r = client.executeSql(NS, SCH, sql);
        assertTrue("SQL must succeed: " + sql + " -> " + r.getErrMsg(), r.isSuccess());
        assertFalse(r.getResults().isEmpty());
        ShellIrisExecuteResult er = r.getResults().get(0);
        assertTrue(er.getMsg(), er.isSuccess());
        assertNotNull(er.getRecords());
        assertFalse(er.getRecords().isEmpty());
        IrisRecord rec = er.getRecords().get(0);
        String colName = er.columnList().get(0).getName();
        return rec.getValue(colName);
    }

    @Test
    public void t01ConnectionMetadataAndFeatureFlags() throws Exception {
        assertNotNull(client.selectProduct());
        assertNotNull(client.selectVersion());
        assertTrue(client.databaseNames().contains(NS));
        assertTrue(client.existDatabase(NS));
        assertFalse(client.isSupportCheckFeature());
        assertFalse(client.isSupportEventFeature());
        assertEquals("SQLUser", client.defaultSchema(NS));
        assertTrue(client.selectSchemas(NS).size() > 0);

    }

    @Test
    public void t02NamespaceLifecycleAndSchemaCatalogQuirk() {
        String nsName = "IRSNS" + UUID.randomUUID().toString().replace("-", "").substring(0, 8).toUpperCase();
        IrisDatabase db = new IrisDatabase();
        db.setName(nsName);
        try {
            client.createDatabase(db);
            assertTrue("created namespace must appear in database list", client.existDatabase(nsName));
            assertTrue(client.databaseNames().stream().anyMatch(n -> n.equalsIgnoreCase(nsName)));
            // IRIS 的 SCHEMATA / getSchemas 不列出空模式，但 CREATE SCHEMA 会写入包定义（^oddPKG）
            client.executeSqlSimple(nsName, null, "CREATE SCHEMA \"S_EMPTY\"");
            List<String> beforeObjs = client.selectSchemas(nsName).stream().map(s -> s.getName().toUpperCase()).toList();
            assertTrue("empty schema must be listed from package definitions: " + beforeObjs, beforeObjs.contains("S_EMPTY"));
            assertTrue("empty schema must be detected as existing", client.existSchema(nsName, "S_EMPTY"));
            IrisSchema dup = new IrisSchema();
            dup.setName("s_empty");
            dup.setDbName(nsName);
            client.createSchema(dup);
            assertTrue("duplicate empty schema create must be a no-op", client.existSchema(nsName, "S_EMPTY"));

            IrisSchema empty2 = new IrisSchema();
            empty2.setName("S_EMPTY2");
            empty2.setDbName(nsName);
            client.createSchema(empty2);
            assertTrue("created empty schema must exist", client.existSchema(nsName, "s_empty2"));
            assertTrue(client.dropSchema(nsName, "s_empty2"));
            assertFalse("dropped empty schema must not exist", client.existSchema(nsName, "S_EMPTY2"));
            assertFalse("dropped empty schema must leave the catalog",
                    client.selectSchemas(nsName).stream().anyMatch(s -> s.getName().equalsIgnoreCase("S_EMPTY2")));

            IrisTable nsT = new IrisTable();
            nsT.setDbName(nsName);
            nsT.setSchema("S_EMPTY");
            nsT.setName("T_NS");
            DBTableCreateParam<IrisTable> nsTp = new DBTableCreateParam<>(nsT);
            nsTp.setDbName(nsName);
            nsTp.setSchema("S_EMPTY");
            nsTp.setTableName("T_NS");
            nsTp.setTable(nsT);
            IrisColumn nsId = new IrisColumn();
            nsId.setName("ID");
            nsId.setType("INTEGER");
            nsTp.setColumns(DBColumns.of(List.of(nsId)));
            client.createTable(nsTp);
            List<String> afterObjs = client.selectSchemas(nsName).stream().map(s -> s.getName().toUpperCase()).toList();
            assertTrue("schema appears once it has a table: " + afterObjs, afterObjs.contains("S_EMPTY"));
            assertTrue(client.existSchema(nsName, "S_EMPTY"));

            boolean dupFailed = false;
            try {
                client.createDatabase(db);
            } catch (Exception ex) {
                dupFailed = ex.getMessage() != null && !ex.getMessage().contains("UndeclaredThrowableException");
            }
            assertTrue("duplicate namespace create must surface clean database error", dupFailed);
        } finally {
            client.dropDatabase(nsName);
        }
        assertFalse("dropped namespace must no longer exist", client.existDatabase(nsName));
        assertFalse(client.databaseNames().stream().anyMatch(n -> n.equalsIgnoreCase(nsName)));
    }

    @Test
    public void t03TableCreateColumnsAlterIndexBitmapForeignKeyLifecycle() {
        String tbl = "T_CRUD";
        dropTableQuietly(SCH, tbl);
        IrisColumn id = col("ID", "INTEGER", null, null);
        id.setNullable(false);
        id.setPrimaryKey(true);
        IrisColumn name = col("NAME", "VARCHAR", 30, null);
        name.setNullable(false);
        name.setDefaultValue("init");
        IrisColumn amt = col("AMT", "NUMERIC", 18, 4);
        IrisColumn note = col("NOTE", "VARCHAR", 200, null);
        note.setComment("note desc");
        IrisTable t = createTable(SCH, tbl, List.of(id, name, amt, note));

        assertTrue(client.existTable(t));
        List<IrisColumn> loaded = client.selectColumns(new DBColumnSelectParam(NS, SCH, tbl));
        assertEquals(4, loaded.size());
        assertEquals("ID", loaded.get(0).getName());
        assertTrue(loaded.get(0).isPrimaryKey());
        assertFalse("loaded column must not be dirty initially", loaded.get(0).isChanged());
        IrisColumn noteLoaded = loaded.stream().filter(c -> "NOTE".equals(c.getName())).findFirst().orElseThrow();
        assertEquals("note desc", noteLoaded.getComment());

        String createSql = client.showCreateTable(t);
        assertNotNull(createSql);
        assertTrue(createSql.toUpperCase().contains("CREATE TABLE"));
        assertFalse("showCreateTable must not include a third catalog segment: " + createSql, createSql.contains("\"" + NS + "\".\"" + SCH + "\""));

        // Alter: rename NAME->LABEL, change AMT precision/scale, add EXTRA, drop NOTE, set nullable
        IrisColumn cName = loaded.stream().filter(c -> "NAME".equals(c.getName())).findFirst().orElseThrow();
        cName.setName("LABEL");
        IrisColumn cAmt = loaded.stream().filter(c -> "AMT".equals(c.getName())).findFirst().orElseThrow();
        cAmt.setSize(20);
        cAmt.setDigits(2);
        cAmt.setNullable(false);
        IrisColumn cNote = loaded.stream().filter(c -> "NOTE".equals(c.getName())).findFirst().orElseThrow();
        cNote.setDeleted(true);
        IrisColumn extra = col("EXTRA", "VARCHAR", 16, null);
        extra.setCreated(true);
        cName.setChanged(true);
        cAmt.setChanged(true);
        List<IrisColumn> editCols = new ArrayList<>(loaded);
        editCols.add(extra);

        IrisTable editTable = new IrisTable();
        editTable.setDbName(NS);
        editTable.setSchema(SCH);
        editTable.setName(tbl);
        editTable.originalData().putAll(t.originalData());
        editTable.currentData().putAll(t.currentData());
        editTable.initStatus();
        DBTableAlertParam<IrisTable> ap = new DBTableAlertParam<>(editTable);
        ap.setDbName(NS);
        ap.setSchema(SCH);
        ap.setTableName(tbl);
        ap.setColumns(DBColumns.of(editCols));
        client.alertTable(ap);

        List<IrisColumn> afterCols = client.selectColumns(new DBColumnSelectParam(NS, SCH, tbl));
        List<String> colNames = afterCols.stream().map(IrisColumn::getName).toList();
        assertTrue("renamed column present: " + colNames, colNames.contains("LABEL"));
        assertFalse("dropped column removed: " + colNames, colNames.contains("NOTE"));
        assertTrue("added column present: " + colNames, colNames.contains("EXTRA"));
        IrisColumn amtAfter = afterCols.stream().filter(c -> "AMT".equals(c.getName())).findFirst().orElseThrow();
        assertEquals(Integer.valueOf(20), amtAfter.getSize());
        assertEquals(Integer.valueOf(2), amtAfter.getDigits());
        assertFalse(amtAfter.isNullable());

        // Index: BTREE, UNIQUE BTREE, BITMAP via generator + Client readback/drop
        IrisIndex btree = new IrisIndex("IX_CRUD_BT");
        btree.setMethod("BTREE");
        btree.setType("INDEX");
        btree.setUnique(false);
        btree.addColumn("LABEL");
        String btreeSql = IrisTableAlertSqlGenerator.createIndexSql(btree, "\"" + SCH + "\".\"" + tbl + "\"");
        client.executeSqlSimple(NS, SCH, btreeSql);

        IrisIndex bitmap = new IrisIndex("IX_CRUD_BM");
        bitmap.setMethod("BITMAP");
        bitmap.setType("INDEX");
        bitmap.setUnique(false);
        bitmap.addColumn("LABEL");
        String bitmapSql = IrisTableAlertSqlGenerator.createIndexSql(bitmap, "\"" + SCH + "\".\"" + tbl + "\"");
        assertTrue("BITMAP generator output must contain CREATE BITMAP INDEX: " + bitmapSql, bitmapSql.toUpperCase().contains("BITMAP INDEX"));
        client.executeSqlSimple(NS, SCH, bitmapSql);

        assertFalse("IRIS must not allow unique on BITMAP method", ShellIndexHelper.uniqueMethodAllowed(DBDialect.IRIS, "BITMAP"));
        assertTrue(ShellIndexHelper.uniqueMethodAllowed(DBDialect.IRIS, "BTREE"));
        assertTrue(ShellIndexHelper.isIndexMethodPrefix(DBDialect.IRIS, "BITMAP"));

        DBIndexSelectParam tableIdxParam = new DBIndexSelectParam(NS, SCH, null);
        tableIdxParam.setTableName(tbl);
        List<IrisIndex> indexes = client.selectIndexes(tableIdxParam);
        List<String> idxNames = indexes.stream().map(IrisIndex::getName).toList();
        assertTrue("btree index read back: " + idxNames, idxNames.contains("IX_CRUD_BT"));
        assertTrue("bitmap index read back: " + idxNames, idxNames.contains("IX_CRUD_BM"));
        IrisIndex bmRead = indexes.stream().filter(i -> "IX_CRUD_BM".equals(i.getName())).findFirst().orElseThrow();
        assertEquals("BITMAP", bmRead.getMethod().toUpperCase());
        assertFalse(bmRead.isUnique());

        for (IrisIndex idx : List.of(btree, bitmap)) {
            IrisIndex target = new IrisIndex(idx.getName());
            target.setTableName(tbl);
            target.setSchema(SCH);
            target.setDbName(NS);
            client.dropIndex(target);
        }
        assertFalse(client.selectIndexes(tableIdxParam).stream().anyMatch(i -> "IX_CRUD_BT".equals(i.getName())));
        assertTrue(ShellIndexHelper.uniqueMethodAllowed(DBDialect.IRIS, ""));
        assertFalse(ShellIndexHelper.uniqueMethodAllowed(DBDialect.IRIS, "HASH"));

        // Rename table + clone table with data + truncate + FK dependency drop error
        String baseTable = "T_FK_P";
        String childTable = "T_FK_C";
        dropTableQuietly(SCH, childTable);
        dropTableQuietly(SCH, baseTable);
        dropTableQuietly(SCH, tbl + "_CLONE");
        IrisColumn pid = col("ID", "INTEGER", null, null);
        pid.setPrimaryKey(true);
        pid.setNullable(false);
        createTable(SCH, baseTable, List.of(pid));
        client.executeSqlSimple(NS, SCH, "INSERT INTO \"" + SCH + "\".\"" + baseTable + "\" (\"ID\") VALUES (1)");
        createTable(SCH, childTable, List.of(col("ID", "INTEGER", null, null)));

        IrisForeignKey fk = new IrisForeignKey();
        fk.setName("FK_IRS_CHILD_P");
        fk.setSchema(SCH);
        fk.setTableName(childTable);
        fk.setColumns(List.of("ID"));
        fk.setReferencedTable(baseTable);
        fk.setReferencedColumns(List.of("ID"));
        fk.setDeletePolicy("CASCADE");
        fk.setUpdatePolicy("NO ACTION");
        String fkDef = ShellIrisHelper.foreignKeyDefinitionSql(fk, SCH);
        client.executeSqlSimple(NS, SCH, "ALTER TABLE \"" + SCH + "\".\"" + childTable + "\" ADD " + fkDef);

        List<IrisForeignKey> fks = client.selectForeignKeys(new DBForeignKeySelectParam(NS, SCH, childTable));
        assertFalse("foreign key must be read back", fks.isEmpty());
        IrisForeignKey fkLoaded = fks.get(0);
        assertEquals(baseTable, fkLoaded.getReferencedTable());
        assertEquals("CASCADE", fkLoaded.getDeletePolicy().toUpperCase());
        assertEquals("NO ACTION", fkLoaded.getUpdatePolicy().toUpperCase());

        boolean dropParentFailed = false;
        try {
            client.dropTable(client.table(NS, SCH, baseTable));
        } catch (Exception ex) {
            String msg = String.valueOf(ex.getMessage()) + String.valueOf(ex);
            dropParentFailed = !msg.contains("UndeclaredThrowableException") && !msg.trim().isEmpty();
        }
        assertTrue("dropping FK-referenced parent must fail with clean error and keep table", dropParentFailed && client.existTable(client.table(NS, SCH, baseTable)));

        // Rename main table and clone
        String renamed = tbl + "_R";
        dropTableQuietly(SCH, renamed);
        client.renameTable(new DBRenameParam(NS, SCH, tbl, renamed));
        assertFalse(client.existTable(client.table(NS, SCH, tbl)));
        assertTrue(client.existTable(client.table(NS, SCH, renamed)));
        String cloneName = renamed + "_C";
        dropTableQuietly(SCH, cloneName);
        client.cloneTable(new DBCloneParam(NS, SCH, renamed, cloneName, true));
        assertTrue(client.existTable(client.table(NS, SCH, cloneName)));
        IrisTable cloneT = client.table(NS, SCH, cloneName);
        client.truncateTable(cloneT);
        assertEquals(0L, countRows(SCH, cloneName));
        dropTableQuietly(SCH, cloneName);
        dropTableQuietly(SCH, renamed);
        dropTableQuietly(SCH, childTable);
        dropTableQuietly(SCH, baseTable);
    }

    @Test
    public void t04ParamEntriesHonorTableAndNameNarrowing() {
        String t1 = "PA_T1";
        String t2 = "PA_T2";
        dropTableQuietly(SCH, t1);
        dropTableQuietly(SCH, t2);
        createTable(SCH, t1, List.of(col("ID", "INTEGER", null, null), col("A_COL", "VARCHAR", 10, null)));
        createTable(SCH, t2, List.of(col("ID", "INTEGER", null, null), col("B_COL", "VARCHAR", 10, null)));

        DBTableSelectParam allP = new DBTableSelectParam(NS, SCH);
        List<IrisTable> all = client.selectTables(allP);
        assertTrue(all.size() >= 2);
        DBTableSelectParam narrow = new DBTableSelectParam(NS, SCH);
        narrow.setTableName(t1);
        List<IrisTable> narrowed = client.selectTables(narrow);
        assertEquals(1, narrowed.size());
        assertEquals(t1, narrowed.get(0).getName());
        DBTableSelectParam missing = new DBTableSelectParam(NS, SCH);
        missing.setTableName("NO_SUCH_TABLE_ZZZ");
        assertTrue(client.selectTables(missing).isEmpty());

        assertEquals(2, client.selectColumns(new DBColumnSelectParam(NS, SCH, t1)).size());
        assertTrue(client.selectColumns(new DBColumnSelectParam(NS, "NO_SUCH_SCH", t1)).isEmpty());
        dropTableQuietly(SCH, t1);
        dropTableQuietly(SCH, t2);
    }

    @Test
    public void t05ViewLifecycleAndMissingViewReturnsNull() {
        String tbl = "V_BASE";
        String vw = "V_DEMO";
        dropViewQuietly(SCH, vw + "_C");
        dropViewQuietly(SCH, vw + "_R");
        dropViewQuietly(SCH, vw);
        dropTableQuietly(SCH, tbl);
        IrisColumn id = col("ID", "INTEGER", null, null);
        createTable(SCH, tbl, List.of(id, col("NAME", "VARCHAR", 30, null)));
        client.executeSqlSimple(NS, SCH, "INSERT INTO \"" + SCH + "\".\"" + tbl + "\" (\"ID\", \"NAME\") VALUES (1, 'a')");

        IrisView view = new IrisView();
        view.setDbName(NS);
        view.setSchema(SCH);
        view.setName(vw);
        view.setDefinition("SELECT \"ID\", \"NAME\" FROM \"" + SCH + "\".\"" + tbl + "\"");
        DBViewCreateParam<IrisView> cp = new DBViewCreateParam<>(view);
        cp.setDbName(NS);
        cp.setSchema(SCH);
        cp.setViewName(vw);
        cp.setView(view);
        client.createView(cp);

        IrisView loaded = client.selectView(new DBViewSelectParam(NS, SCH, vw));
        assertNotNull(loaded);
        assertNotNull(loaded.getDefinition());
        assertTrue(loaded.getDefinition().contains("SELECT"));
        assertFalse(client.viewColumns(new DBColumnSelectParam(NS, SCH, vw)).isEmpty());
        assertEquals(1, client.viewRecords(new DBRecordSelectParam<>(NS, SCH, vw)).size());
        String showSql = client.showCreateView(loaded);
        assertNotNull(showSql);
        assertTrue(showSql.contains("SELECT"));

        IrisView edit = client.selectView(new DBViewSelectParam(NS, SCH, vw));
        edit.initStatus();
        edit.setDefinition("SELECT \"ID\" FROM \"" + SCH + "\".\"" + tbl + "\"");
        edit.setChanged(true);
        DBViewAlertParam<IrisView> vp = new DBViewAlertParam<>(edit);
        vp.setDbName(NS);
        vp.setSchema(SCH);
        vp.setViewName(vw);
        vp.setView(edit);
        client.alertView(vp);
        String afterDef = client.selectView(new DBViewSelectParam(NS, SCH, vw)).getDefinition();
        assertFalse("view definition altered to remove NAME column: " + afterDef, afterDef.contains("NAME"));

        client.cloneView(new DBCloneParam(NS, SCH, vw, vw + "_C", false));
        assertNotNull(client.selectView(new DBViewSelectParam(NS, SCH, vw + "_C")));
        client.renameView(new DBRenameParam(NS, SCH, vw + "_C", vw + "_R"));
        assertNull("renamed old view must not exist", client.selectView(new DBViewSelectParam(NS, SCH, vw + "_C")));
        assertNotNull(client.selectView(new DBViewSelectParam(NS, SCH, vw + "_R")));

        // Drop+recreate roundtrip using showCreateView output
        IrisView toRebuild = client.selectView(new DBViewSelectParam(NS, SCH, vw));
        String ddl = client.showCreateView(toRebuild);
        client.dropView(toRebuild);
        assertNull(client.selectView(new DBViewSelectParam(NS, SCH, vw)));
        client.executeSqlSimple(NS, SCH, ShellTriggerHelper.stripTerminator(ddl));
        assertNotNull("view recreated from showCreateView DDL", client.selectView(new DBViewSelectParam(NS, SCH, vw)));

        assertNull("missing view select must return null rather than throw", client.selectView(new DBViewSelectParam(NS, SCH, "NO_SUCH_VIEW_ZZ")));
        dropViewQuietly(SCH, vw);
        dropViewQuietly(SCH, vw + "_R");
        dropTableQuietly(SCH, tbl);
    }

    @Test
    public void t06TriggerMultiEventPolicyBodyAndDdlRoundtrip() {
        String tbl = "T_TRG";
        String log = "T_TRG_LOG";
        String trgName = "TR_IRS_DEMO";
        dropTableQuietly(SCH, log);
        dropTableQuietly(SCH, tbl);
        createTable(SCH, tbl, List.of(col("ID", "INTEGER", null, null), col("V", "INTEGER", null, null)));
        createTable(SCH, log, List.of(col("ID", "INTEGER", null, null)));
        String body = "INSERT INTO \"" + SCH + "\".\"" + log + "\" (\"ID\") VALUES (99);";
        String createDdl = ShellIrisHelper.buildTriggerCreateSql(SCH, trgName, tbl, "AFTER", "INSERT, UPDATE", body);
        client.executeTriggerSql(NS, SCH, List.of(createDdl));

        assertEquals(0L, countRows(SCH, log));
        client.executeSqlSimple(NS, SCH, "INSERT INTO \"" + SCH + "\".\"" + tbl + "\" (\"ID\", \"V\") VALUES (1, 1)");
        assertEquals("insert side effect fires trigger", 1L, countRows(SCH, log));
        client.executeSqlSimple(NS, SCH, "UPDATE \"" + SCH + "\".\"" + tbl + "\" SET \"V\" = 2 WHERE \"ID\" = 1");
        assertEquals("update side effect fires multi-event trigger", 2L, countRows(SCH, log));

        List<IrisTrigger> trigs = client.selectTriggers(trgTableParam());
        assertEquals("triggerName predicate narrows to exact trigger", 1, client.selectTriggers(new DBTriggerSelectParam(NS, SCH, trgName)).size());
        assertEquals("wrong triggerName predicate returns empty", 0, client.selectTriggers(new DBTriggerSelectParam(NS, SCH, "NO_SUCH_TRG_ZZ")).size());
        assertEquals(1, trigs.size());
        IrisTrigger t = trigs.get(0);
        assertEquals(trgName, t.getName());
        assertEquals(tbl, t.getTableName());
        assertTrue("policy contains both INSERT and UPDATE: " + t.getPolicy(), t.getPolicy().contains("INSERT") && t.getPolicy().contains("UPDATE"));
        assertNotNull(t.getDefinition());
        assertTrue("body extracted without &sql wrapper: " + t.getDefinition(), t.getDefinition().contains("INSERT INTO") && !t.getDefinition().contains("&sql("));

        String showDdl = client.showCreateTrigger(t);
        assertNotNull(showDdl);
        assertTrue(showDdl.toUpperCase().contains("TRIGGER"));
        assertFalse(showDdl.contains("&sql("));

        client.dropTrigger(t);
        assertTrue(client.selectTriggers(trgTableParam()).isEmpty());
        client.executeTriggerSql(NS, SCH, List.of(ShellTriggerHelper.stripTerminator(showDdl)));
        assertEquals(1, client.selectTriggers(trgTableParam()).size());
        client.executeSqlSimple(NS, SCH, "UPDATE \"" + SCH + "\".\"" + tbl + "\" SET \"V\" = 3 WHERE \"ID\" = 1");
        assertEquals("recreated trigger from showCreateTrigger still fires", 3L, countRows(SCH, log));

        // Slash-separated event normalization compatibility
        assertEquals("INSERT, UPDATE", ShellIrisHelper.normalizeEvents("INSERT/UPDATE"));
        assertEquals("INSERT, UPDATE", ShellIrisHelper.normalizeEvents("INSERT, UPDATE"));

        // IRIS triggers have no enable/disable SQL
        assertNull("IRIS trigger enable/disable SQL must be null", ShellTriggerHelper.enabledSql(DBDialect.IRIS, SCH, tbl, trgName, false));
        dropTableQuietly(SCH, tbl);
        dropTableQuietly(SCH, log);
    }

    @Test
    public void t07FunctionLifecycleReturnParamCallAndShowCreate() throws Exception {
        String fn = "F_IRS_ADD";
        IrisRoutineParam p1 = new IrisRoutineParam();
        p1.setName("a");
        p1.setType("INTEGER");
        p1.setMode("IN");
        p1.setFunctionParam(true);
        p1.setDbClient(client);
        IrisRoutineParam p2 = new IrisRoutineParam();
        p2.setName("b");
        p2.setType("INTEGER");
        p2.setMode("IN");
        p2.setFunctionParam(true);
        p2.setDbClient(client);
        IrisRoutineParam ret = new IrisRoutineParam();
        ret.setName("_isc_sp_ret_val");
        ret.setType("INTEGER");
        ret.setMode("OUT");
        ret.setFunctionParam(true);
        ret.setDbClient(client);

        IrisFunction f = new IrisFunction();
        f.setDbName(NS);
        f.setSchema(SCH);
        f.setName(fn);
        f.setDefinition("BEGIN SELECT :a + :b INTO :r; RETURN :r; END");
        f.setReturnParam(ret);
        f.setParams(List.of(p1, p2));
        f.initStatus();

        DBFunctionCreateParam<IrisFunction> cp = new DBFunctionCreateParam<>(NS, SCH);
        cp.setDbName(NS);
        cp.setSchema(SCH);
        cp.setFunction(f);
        cp.setFunctionName(fn);
        try {
            client.createFunction(cp);

            IrisFunction loaded = client.selectFunction(new DBFunctionSelectParam(NS, SCH, fn));
            assertNotNull(loaded);
            DBFunctionSelectParam fp = client.functionParam(NS, SCH, fn);
            fp.setFull(true);
            IrisFunction fullLoaded = client.selectFunction(fp);
            assertNotNull(fullLoaded);
            List<IrisRoutineParam> listParams = client.listFunctionParam(new DBRoutineParamSelectParam(NS, SCH, fn, "FUNCTION"));
            assertTrue("listFunctionParam includes return row", listParams.stream().anyMatch(IrisRoutineParam::isReturnParam));
            assertTrue("designer params exclude return row", fullLoaded.getParams() == null || fullLoaded.getParams().stream().noneMatch(rp -> rp instanceof IrisRoutineParam irp && irp.isReturnParam()));
            assertNotNull("function return param reloaded non-null", fullLoaded.getReturnParam());
            assertTrue(String.valueOf(fullLoaded.getReturnParam().getType()).toUpperCase().contains("INT"));

            Object val = scalarValue("SELECT " + SCH + "." + fn + "(3, 4)");
            assertEquals(7, ((Number) val).intValue());

            String showSql = client.showCreateFunction(loaded);
            assertNotNull(showSql);
            assertTrue("showCreateFunction contains RETURNS: " + showSql, showSql.toUpperCase().contains("RETURNS"));

            IrisFunction edit = client.selectFunction(fp);
            edit.setReturnParam(fullLoaded.getReturnParam());
            edit.setParams(fullLoaded.getParams());
            edit.initStatus();
            edit.setDefinition("BEGIN SELECT :a * :b INTO :r; RETURN :r; END");
            edit.setChanged(true);
            DBFunctionAlertParam<IrisFunction> ap = new DBFunctionAlertParam<>(NS, SCH);
            ap.setDbName(NS);
            ap.setSchema(SCH);
            ap.setFunction(edit);
            ap.setFunctionName(fn);
            client.alertFunction(ap);
            assertEquals("altered function body takes effect", 12, ((Number) scalarValue("SELECT " + SCH + "." + fn + "(3, 4)")).intValue());

            String fnNew = fn + "_N";
            String fnCl = fn + "_C";
            client.renameFunction(new DBRenameParam(NS, SCH, fn, fnNew));
            assertNull("old function name gone after rename", client.selectFunction(new DBFunctionSelectParam(NS, SCH, fn)));
            assertNotNull(client.selectFunction(new DBFunctionSelectParam(NS, SCH, fnNew)));
            client.cloneFunction(new DBRenameParam(NS, SCH, fnNew, fnCl));
            assertNotNull(client.selectFunction(new DBFunctionSelectParam(NS, SCH, fnCl)));
            assertEquals(20, ((Number) scalarValue("SELECT " + SCH + "." + fnCl + "(4, 5)")).intValue());
            client.dropFunction(client.selectFunction(new DBFunctionSelectParam(NS, SCH, fnCl)));
            assertNull(client.selectFunction(new DBFunctionSelectParam(NS, SCH, fnCl)));
            client.dropFunctionIfExists(f);
            client.dropFunctionIfExists(client.selectFunction(new DBFunctionSelectParam(NS, SCH, fnNew)));
            assertNull(client.selectFunction(new DBFunctionSelectParam(NS, SCH, fnNew)));
        } finally {
            try {
                client.executeSqlSimple(NS, SCH, "DROP FUNCTION \"" + SCH + "\".\"" + fn + "\"");
            } catch (Exception ignored) {
            }
            for (String suffix : List.of("_N", "_C")) {
                try {
                    client.executeSqlSimple(NS, SCH, "DROP FUNCTION IF EXISTS \"" + SCH + "\".\"" + fn + suffix + "\"");
                } catch (Exception ignored) {
                }
            }
        }
    }

    @Test
    public void t08ProcedureLifecycleSideEffectAndOutParam() throws Exception {
        String log = "SP_SIDE";
        dropTableQuietly(SCH, log);
        createTable(SCH, log, List.of(col("V", "INTEGER", null, null)));

        IrisRoutineParam inP = new IrisRoutineParam();
        inP.setName("x");
        inP.setType("INTEGER");
        inP.setMode("IN");
        inP.setDbClient(client);
        IrisProcedure p = new IrisProcedure();
        p.setDbName(NS);
        p.setSchema(SCH);
        p.setName("P_IRS_LOG");
        p.setDefinition("BEGIN INSERT INTO \"" + SCH + "\".\"" + log + "\" (\"V\") VALUES (:x); END");
        p.setParams(List.of(inP));
        p.initStatus();

        DBProcedureCreateParam<IrisProcedure> cp = new DBProcedureCreateParam<>(NS, SCH);
        cp.setDbName(NS);
        cp.setSchema(SCH);
        cp.setProcedure(p);
        cp.setProcedureName("P_IRS_LOG");
        try {
            client.createProcedure(cp);
            assertNotNull(client.selectProcedure(new DBProcedureSelectParam(NS, SCH, "P_IRS_LOG")));
            assertEquals(0L, countRows(SCH, log));
            client.executeSqlSimple(NS, SCH, "CALL " + SCH + ".P_IRS_LOG(42)");
            assertEquals("procedure side effect inserted row", 1L, countRows(SCH, log));

            String showP = client.showCreateProcedure(client.selectProcedure(new DBProcedureSelectParam(NS, SCH, "P_IRS_LOG")));
            assertNotNull(showP);
            assertTrue(showP.toUpperCase().contains("PROCEDURE"));

            // OUT parameter returned via ResultSet in IRIS JDBC
            IrisRoutineParam oIn = new IrisRoutineParam();
            oIn.setName("a");
            oIn.setType("INTEGER");
            oIn.setMode("IN");
            oIn.setDbClient(client);
            IrisRoutineParam oOut = new IrisRoutineParam();
            oOut.setName("b");
            oOut.setType("INTEGER");
            oOut.setMode("OUT");
            oOut.setDbClient(client);
            IrisProcedure po = new IrisProcedure();
            po.setDbName(NS);
            po.setSchema(SCH);
            po.setName("P_IRS_OUT");
            po.setDefinition("BEGIN SELECT :a * 2 INTO :b; END");
            po.setParams(List.of(oIn, oOut));
            po.initStatus();
            DBProcedureCreateParam<IrisProcedure> ocp = new DBProcedureCreateParam<>(NS, SCH);
            ocp.setDbName(NS);
            ocp.setSchema(SCH);
            ocp.setProcedure(po);
            ocp.setProcedureName("P_IRS_OUT");
            client.createProcedure(ocp);

            Connection conn = client.connection(NS, SCH);
            boolean found42 = false;
            try (CallableStatement cs = conn.prepareCall("CALL " + SCH + ".P_IRS_OUT(?)")) {
                cs.setInt(1, 21);
                boolean hasRs = cs.execute();
                if (hasRs) {
                    try (ResultSet rs = cs.getResultSet()) {
                        while (rs.next()) {
                            for (int i = 1; i <= rs.getMetaData().getColumnCount(); i++) {
                                if (rs.getObject(i) instanceof Number n && n.intValue() == 42) {
                                    found42 = true;
                                }
                            }
                        }
                    }
                }
            }
            assertTrue("IRIS OUT parameter returned 42 via CALL ResultSet", found42);

            client.renameProcedure(new DBRenameParam(NS, SCH, "P_IRS_OUT", "P_IRS_OUT_R"));
            assertNull(client.selectProcedure(new DBProcedureSelectParam(NS, SCH, "P_IRS_OUT")));
            assertNotNull(client.selectProcedure(new DBProcedureSelectParam(NS, SCH, "P_IRS_OUT_R")));
            client.cloneProcedure(new DBRenameParam(NS, SCH, "P_IRS_LOG", "P_IRS_LOG_C"));
            assertNotNull(client.selectProcedure(new DBProcedureSelectParam(NS, SCH, "P_IRS_LOG_C")));
            client.dropProcedureIfExists(p);
            client.dropProcedureIfExists(client.selectProcedure(new DBProcedureSelectParam(NS, SCH, "P_IRS_LOG_C")));
            client.dropProcedureIfExists(client.selectProcedure(new DBProcedureSelectParam(NS, SCH, "P_IRS_OUT_R")));
        } finally {
            for (String pn : List.of("P_IRS_LOG", "P_IRS_LOG_C", "P_IRS_OUT", "P_IRS_OUT_R")) {
                try {
                    client.executeSqlSimple(NS, SCH, "DROP PROCEDURE IF EXISTS \"" + SCH + "\".\"" + pn + "\"");
                } catch (Exception ignored) {
                }
            }
        }
    }

    @Test
    public void t09ExecuteSqlBatchClassificationErrorsAndExplain() {
        String tbl = "T_BATCH";
        dropTableQuietly(SCH, tbl);
        createTable(SCH, tbl, List.of(col("ID", "INTEGER", null, null)));
        String okSql = "INSERT INTO \"" + SCH + "\".\"" + tbl + "\" (\"ID\") VALUES (1); SELECT \"ID\" FROM \"" + SCH + "\".\"" + tbl + "\"";
        DBQueryResults<ShellIrisExecuteResult> ok = client.executeSql(NS, SCH, okSql);
        assertTrue("multi statement success batch: " + ok.getErrMsg(), ok.isSuccess());
        assertTrue(ok.getResults().size() >= 2);
        for (ShellIrisExecuteResult sub : ok.getResults()) {
            assertTrue(sub.getMsg(), sub.isSuccess());
        }
        assertTrue("DML sub result has empty columnList (no result tab)", ok.getResults().get(0).columnList().isEmpty());
        assertFalse("SELECT sub result has non-empty columnList (opens result tab)", ok.getResults().get(1).columnList().isEmpty());

        String badTable = "NO_SUCH_TBL_" + UUID.randomUUID().toString().substring(0, 6);
        DBQueryResults<ShellIrisExecuteResult> bad = client.executeSql(NS, SCH, "INSERT INTO \"" + SCH + "\".\"" + tbl + "\" (\"ID\") VALUES (2); SELECT * FROM \"" + badTable + "\"");
        assertFalse("batch with failing statement must report isSuccess=false", bad.isSuccess());
        assertTrue(bad.getResults().stream().anyMatch(r -> !r.isSuccess()));

        DBQueryResults<ShellIrisExplainResult> ex = client.explainSql(NS, SCH, "SELECT * FROM \"" + SCH + "\".\"" + tbl + "\"");
        assertNotNull(ex);
        assertFalse(ex.getResults().isEmpty());
        assertTrue(ex.getResults().get(0).isSuccess());
        dropTableQuietly(SCH, tbl);
    }

    @Test
    public void t10RecordCrudFullTypesFiltersPaginationAndAutoIncrement() {
        String tbl = "T_TYPES";
        dropTableQuietly(SCH, tbl);
        List<IrisColumn> cols = new ArrayList<>();
        IrisColumn id = col("ID", "INTEGER", null, null);
        id.setPrimaryKey(true);
        id.setNullable(false);
        cols.add(id);
        cols.add(col("DEC", "NUMERIC", 18, 4));
        cols.add(col("TXT", "VARCHAR", 200, null));
        cols.add(col("LONG_T", "LONGVARCHAR", null, null));
        cols.add(col("BIN", "VARBINARY", 400, null));
        cols.add(col("LONG_B", "LONGVARBINARY", null, null));
        cols.add(col("D", "DATE", null, null));
        cols.add(col("TM", "TIME", 3, 3));
        cols.add(col("TS", "TIMESTAMP", null, null));
        cols.add(col("FLG", "BIT", null, null));
        createTable(SCH, tbl, cols);

        byte[] bin256 = new byte[256];
        for (int i = 0; i < 256; i++) {
            bin256[i] = (byte) i;
        }
        String hostile = "quote' dquote\" back\\ crlf\r\n tab\t 中文 emoji";
        IrisRecord rec = new IrisRecord(DBColumns.of(cols));
        rec.putValue("ID", 1);
        rec.putValue("DEC", new BigDecimal("12345678901234.5678"));
        rec.putValue("TXT", hostile);
        rec.putValue("LONG_T", hostile + " long tail");
        rec.putValue("BIN", bin256);
        rec.putValue("LONG_B", bin256);
        rec.putValue("D", Date.valueOf("2026-12-30"));
        rec.putValue("TM", Time.valueOf("13:45:06"));
        rec.putValue("TS", Timestamp.valueOf("2026-12-30 13:45:06"));
        rec.putValue("FLG", Boolean.TRUE);

        DBRecordInsertParam<IrisRecordPrimaryKey> ins = new DBRecordInsertParam<>(NS, SCH);
        ins.setTableName(tbl);
        ins.setRecord(rec.getRecordData());
        long affected = client.insertRecord(ins);
        assertEquals(1L, affected);

        // Raw SQL binary literal roundtrip (including 0x00 bytes)
        String sqlBin = ShellIrisHelper.binaryLiteral(bin256);
        client.executeSqlSimple(NS, SCH, "INSERT INTO \"" + SCH + "\".\"" + tbl + "\" (\"ID\", \"TXT\", \"BIN\") VALUES (2, 'row2', " + sqlBin + ")");
        client.executeSqlSimple(NS, SCH, "INSERT INTO \"" + SCH + "\".\"" + tbl + "\" (\"ID\", \"TXT\") VALUES (3, NULL)");
        client.executeSqlSimple(NS, SCH, "INSERT INTO \"" + SCH + "\".\"" + tbl + "\" (\"ID\", \"TXT\") VALUES (4, '')");

        List<IrisColumn> readCols = client.selectColumns(new DBColumnSelectParam(NS, SCH, tbl));
        DBRecordSelectParam<IrisColumn, IrisRecordPrimaryKey> sel = new DBRecordSelectParam<>(NS, SCH, tbl);
        sel.setColumns(readCols);
        sel.setStart(0L);
        sel.setLimit(100L);
        List<IrisRecord> records = client.selectRecords(sel);
        assertEquals(4, records.size());
        IrisRecord r1 = records.stream().filter(r -> ((Number) r.getValue("ID")).intValue() == 1).findFirst().orElseThrow();
        assertEquals(hostile, r1.getValue("TXT"));
        assertEquals(0, new BigDecimal(r1.getValue("DEC").toString()).compareTo(new BigDecimal("12345678901234.5678")));
        Object binObj = r1.getValue("BIN");
        byte[] binBack = binObj instanceof byte[] ? (byte[]) binObj : null;
        assertNotNull("binary column must read back as byte[] (got " + (binObj == null ? "null" : binObj.getClass()) + ")", binBack);
        assertTrue("all 256 byte values including 0x00 roundtrip exactly", Arrays.equals(bin256, binBack));

        // selectRecord by primaryKey only (without filters)
        IrisRecordPrimaryKey pk = new IrisRecordPrimaryKey();
        IrisColumn idReadCol = readCols.stream().filter(c -> "ID".equals(c.getName())).findFirst().orElseThrow();
        pk.setColumn(idReadCol);
        pk.setData(2);
        DBRecordSelectParam<IrisColumn, IrisRecordPrimaryKey> byPk = new DBRecordSelectParam<>(NS, SCH, tbl);
        byPk.setColumns(readCols);
        byPk.setPrimaryKey(pk);
        IrisRecord r2 = client.selectRecord(byPk);
        assertNotNull("selectRecord with only primaryKey set must find row 2", r2);
        assertEquals("row2", r2.getValue("TXT"));

        // Filter narrowing
        IrisRecordFilter f = new IrisRecordFilter();
        f.setColumn(idReadCol);
        DBCondition cond = DBEqCondition.of(DBDialect.IRIS);
        f.setCondition(cond);
        f.setValue("1");
        f.setEnabled(true);
        DBRecordSelectParam<IrisColumn, IrisRecordPrimaryKey> fSel = new DBRecordSelectParam<>(NS, SCH, tbl);
        fSel.setColumns(readCols);
        fSel.setFilters(List.of(f));
        assertEquals(1, client.selectRecords(fSel).size());
        assertEquals(1L, client.selectRecordCount(fSel));

        // Pagination boundaries
        DBRecordSelectParam<IrisColumn, IrisRecordPrimaryKey> page = new DBRecordSelectParam<>(NS, SCH, tbl);
        page.setColumns(readCols);
        page.setStart(0L);
        page.setLimit(1L);
        List<IrisRecord> p1 = client.selectRecords(page);
        page.setStart(1L);
        List<IrisRecord> p2 = client.selectRecords(page);
        assertEquals(1, p1.size());
        assertEquals(1, p2.size());
        assertFalse(p1.get(0).getValue("ID").equals(p2.get(0).getValue("ID")));

        // Update via primaryKey and delete via non-null PK/orig record
        DBRecordUpdateParam<IrisRecordPrimaryKey> upd = new DBRecordUpdateParam<>(NS, SCH);
        upd.setTableName(tbl);
        upd.setPrimaryKey(pk);
        IrisRecord newVal = new IrisRecord(DBColumns.of(readCols));
        newVal.putValue("TXT", "updated-txt");
        upd.setUpdateRecord(newVal.getRecordData());
        upd.setRecord(r1.getRecordData());
        assertEquals(1L, client.updateRecord(upd));
        pk.setData(2);
        assertEquals("updated-txt", client.selectRecord(byPk).getValue("TXT"));

        // Auto-increment primary key returnData echo
        String autoTbl = "T_AUTO_INC";
        dropTableQuietly(SCH, autoTbl);
        IrisColumn aid = col("ID", "INTEGER", null, null);
        aid.setPrimaryKey(true);
        aid.setAutoIncrement(true);
        aid.setAutoIncrementType("AUTO_INCREMENT");
        aid.setNullable(false);
        createTable(SCH, autoTbl, List.of(aid, col("NAME", "VARCHAR", 20, null)));
        IrisColumn autoIdCol = client.selectColumns(new DBColumnSelectParam(NS, SCH, autoTbl)).get(0);
        IrisRecordPrimaryKey apk = new IrisRecordPrimaryKey();
        IrisRecord arec = new IrisRecord(DBColumns.of(client.selectColumns(new DBColumnSelectParam(NS, SCH, autoTbl))));
        arec.putValue("NAME", "auto-one");
        apk.init(autoIdCol, arec);
        DBRecordInsertParam<IrisRecordPrimaryKey> ains = new DBRecordInsertParam<>(NS, SCH);
        ains.setTableName(autoTbl);
        ains.setRecord(arec.getRecordData());
        ains.setPrimaryKey(apk);
        client.insertRecord(ains);
        Object generated = apk.data();
        assertNotNull("auto-increment generated key echoed back via pk.data()/returnData", generated);
        assertEquals(1, client.selectRecordCount(new DBRecordSelectParam<>(NS, SCH, autoTbl)));

        // Delete via non-null PK
        IrisRecordPrimaryKey delPk = new IrisRecordPrimaryKey();
        delPk.setColumn(autoIdCol);
        delPk.setData(generated);
        DBRecordDeleteParam<IrisRecordPrimaryKey> del = new DBRecordDeleteParam<>(NS, SCH);
        del.setTableName(autoTbl);
        del.setPrimaryKey(delPk);
        assertEquals(1L, client.deleteRecord(del));
        assertEquals(0L, countRows(SCH, autoTbl));
        dropTableQuietly(SCH, autoTbl);
        dropTableQuietly(SCH, tbl);
    }

    @Test
    public void t11DropTriggerPrefixSchemaOverlapSafety() throws Exception {
        String schA = "TRG_PFX_A";
        String schB = "TRG_PFX_A_T";
        try {
            client.executeSqlSimple(NS, NS, "DROP SCHEMA IF EXISTS \"" + schA + "\" CASCADE");
            client.executeSqlSimple(NS, NS, "DROP SCHEMA IF EXISTS \"" + schB + "\" CASCADE");
            client.executeSqlSimple(NS, NS, "CREATE SCHEMA \"" + schA + "\"");
            client.executeSqlSimple(NS, NS, "CREATE SCHEMA \"" + schB + "\"");
            for (String s : List.of(schA, schB)) {
                client.executeSqlSimple(NS, s, "CREATE TABLE \"" + s + "\".\"T1\" (\"ID\" INTEGER)");
                client.executeSqlSimple(NS, s, "CREATE TABLE \"" + s + "\".\"SIDE\" (\"V\" INTEGER)");
            }
            String ddlA = ShellIrisHelper.buildTriggerCreateSql(schA, "TG_SAME", "T1", "AFTER", "INSERT",
                    "INSERT INTO \"" + schA + "\".\"SIDE\" (\"V\") VALUES (1);");
            client.executeTriggerSql(NS, schA, List.of(ShellTriggerHelper.stripTerminator(ddlA)));
            assertEquals(1, client.selectTriggers(new DBTriggerSelectParam(NS, schA, "TG_SAME")).size());
            assertEquals(0, client.selectTriggers(new DBTriggerSelectParam(NS, schB, "TG_SAME")).size());

            // 1) API dropTriggerIfExists on prefix-overlapping schema without this trigger
            client.dropTriggerIfExists(client.trigger(NS, schB, "TG_SAME"));
            assertEquals("dropTriggerIfExists must not drop trigger in prefix schema A",
                    1, client.selectTriggers(new DBTriggerSelectParam(NS, schA, "TG_SAME")).size());

            // 2) raw DROP TRIGGER IF EXISTS SQL through executeSqlSimple (covers run-file / table alter)
            client.executeSqlSimple(NS, schB, "DROP TRIGGER IF EXISTS \"" + schB + "\".\"TG_SAME\"");
            assertEquals("executeSqlSimple DROP TRIGGER IF EXISTS must not drop trigger in prefix schema A",
                    1, client.selectTriggers(new DBTriggerSelectParam(NS, schA, "TG_SAME")).size());

            // 3) raw DROP TRIGGER without IF EXISTS SQL when missing in target schema
            client.executeSqlSimple(NS, schB, "DROP TRIGGER \"" + schB + "\".\"TG_SAME\"");
            assertEquals("executeSqlSimple DROP TRIGGER must not drop trigger in prefix schema A",
                    1, client.selectTriggers(new DBTriggerSelectParam(NS, schA, "TG_SAME")).size());

            // 4) real drop on schema B leaves only schema B cleaned, schema A untouched
            String ddlB = ShellIrisHelper.buildTriggerCreateSql(schB, "TG_SAME", "T1", "AFTER", "INSERT",
                    "INSERT INTO \"" + schB + "\".\"SIDE\" (\"V\") VALUES (1);");
            client.executeTriggerSql(NS, schB, List.of(ShellTriggerHelper.stripTerminator(ddlB)));
            assertEquals(1, client.selectTriggers(new DBTriggerSelectParam(NS, schB, "TG_SAME")).size());
            client.dropTrigger(client.trigger(NS, schB, "TG_SAME"));
            assertEquals(0, client.selectTriggers(new DBTriggerSelectParam(NS, schB, "TG_SAME")).size());
            assertEquals("exact drop on B must leave A's same-named trigger intact",
                    1, client.selectTriggers(new DBTriggerSelectParam(NS, schA, "TG_SAME")).size());
        } finally {
            client.executeSqlSimple(NS, NS, "DROP SCHEMA IF EXISTS \"" + schA + "\" CASCADE");
            client.executeSqlSimple(NS, NS, "DROP SCHEMA IF EXISTS \"" + schB + "\" CASCADE");
        }
    }

    @Test
    public void t12QueryResultEditableForSelect() {
        String tbl = "T_EDIT_QUERY";
        dropTableQuietly(SCH, tbl);
        IrisColumn id = col("ID", "INTEGER", null, null);
        id.setPrimaryKey(true);
        id.setAutoIncrement(true);
        id.setAutoIncrementType("AUTO_INCREMENT");
        id.setNullable(false);
        createTable(SCH, tbl, List.of(id, col("NAME", "VARCHAR", 40, null), col("FLG", "BIT", null, null)));
        client.executeSqlSimple(NS, SCH, "INSERT INTO \"" + SCH + "\".\"" + tbl + "\" (\"NAME\", \"FLG\") VALUES ('a', 0)");

        DBQueryResults<ShellIrisExecuteResult> batch = client.executeSql(NS, SCH,
                "SELECT * FROM \"" + SCH + "\".\"" + tbl + "\"");
        ShellIrisExecuteResult br = batch.getResults().get(0);
        assertFalse("batch query result must not be readonly", br.isReadonly());
        assertTrue("batch SELECT * must be full column", br.isFullColumn());
        assertTrue("batch PK result must be updatable", br.isUpdatable());
        assertFalse("batch query record property must be editable",
                br.getRecords().get(0).getProperties().get("NAME").isReadonly());

        ShellIrisExecuteResult single = client.executeSingleSql(NS, SCH,
                "SELECT * FROM \"" + SCH + "\".\"" + tbl + "\"");
        assertFalse("single query result must not be readonly", single.isReadonly());
        assertTrue("single SELECT * must be full column", single.isFullColumn());
        assertTrue("single PK result must be updatable", single.isUpdatable());
        assertFalse("single query record property must be editable",
                single.getRecords().get(0).getProperties().get("NAME").isReadonly());

        ShellIrisExecuteResult update = client.executeSingleSql(NS, SCH,
                "UPDATE \"" + SCH + "\".\"" + tbl + "\" SET \"NAME\" = 'b'");
        assertTrue("non-select statement must succeed", update.isSuccess());
        assertEquals(1L, update.getUpdateCount());

        // BIT 编辑控件返回 byte[] bit 串，更新时应按 0/1 绑定而非二进制字节
        List<IrisColumn> readCols = client.selectColumns(new DBColumnSelectParam(NS, SCH, tbl));
        IrisColumn idCol = readCols.stream().filter(c -> "ID".equals(c.getName())).findFirst().orElseThrow();
        IrisRecordPrimaryKey pk = new IrisRecordPrimaryKey();
        pk.setColumn(idCol);
        pk.setData(1);
        IrisColumn flgCol = readCols.stream().filter(c -> "FLG".equals(c.getName())).findFirst().orElseThrow();
        for (byte[] bitValue : new byte[][]{{1}, {0}}) {
            DBRecordData changed = new DBRecordData();
            changed.put(flgCol, bitValue);
            DBRecordUpdateParam<IrisRecordPrimaryKey> upd = new DBRecordUpdateParam<>(NS, SCH);
            upd.setTableName(tbl);
            upd.setPrimaryKey(pk);
            upd.setUpdateRecord(changed);
            assertEquals(1L, client.updateRecord(upd));
            DBRecordSelectParam<IrisColumn, IrisRecordPrimaryKey> byPk = new DBRecordSelectParam<>(NS, SCH, tbl);
            byPk.setPrimaryKey(pk);
            IrisRecord back = client.selectRecord(byPk);
            Object bitBack = back.getValue("FLG");
            assertTrue("BIT readback must be numeric or boolean: " + bitBack,
                    bitBack instanceof Boolean || bitBack instanceof Number);
            assertEquals(bitValue[0] != 0, bitBack instanceof Boolean b ? b : ((Number) bitBack).intValue() != 0);
        }
        dropTableQuietly(SCH, tbl);
        // 列头注释应能从字段元数据带出
        String commentTbl = "T_COMMENT_QUERY";
        dropTableQuietly(SCH, commentTbl);
        client.executeSqlSimple(NS, SCH, "CREATE TABLE \"" + SCH + "\".\"" + commentTbl
                + "\" (\"ID\" INTEGER PRIMARY KEY, \"NOTE\" VARCHAR(20) %Description '字段说明')");
        List<IrisColumn> commentCols = client.selectColumns(new DBColumnSelectParam(NS, SCH, commentTbl));
        IrisColumn noteCol = commentCols.stream().filter(c -> "NOTE".equals(c.getName())).findFirst().orElseThrow();
        assertEquals("字段说明", noteCol.getComment());
        assertEquals("字段说明", ShellRecordTargets.columnComment(noteCol));
        dropTableQuietly(SCH, commentTbl);
    }

    private static DBTriggerSelectParam trgTableParam() {
        DBTriggerSelectParam p = new DBTriggerSelectParam(NS, SCH, null);
        p.setTableName("T_TRG");
        return p;
    }

    private static void ensureIrisDriverInstalled() throws Exception {
        JdbcDriver driver = JdbcDriverRegistry.findById(ShellJdbcDriverContext.MANAGER.list(), "iris-jdbc");
        assertTrue("iris-jdbc missing in drivers.json", (driver) != null);
        JdbcDriverVersion installed = driver.findVersion("3.11.1");
        if (installed == null || !installed.isInstalled()) {
            Path jarSource = Paths.get(System.getProperty("user.home"), ".m2", "repository", "com", "intersystems",
                    "intersystems-jdbc", "3.11.1", "intersystems-jdbc-3.11.1.jar");
            if (!Files.isRegularFile(jarSource)) {
                jarSource = Paths.get(System.getProperty("java.io.tmpdir"), "iris-driver", "intersystems-jdbc-3.11.1.jar");
            }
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
        JdbcDriver refreshed = JdbcDriverRegistry.findById(ShellJdbcDriverContext.MANAGER.list(), "iris-jdbc");
        assertTrue((refreshed) != null);
        JdbcDriverVersion installedVersion = refreshed.findVersion("3.11.1");
        assertTrue("iris-jdbc 3.11.1 still not registered", (installedVersion) != null);
        assertTrue("iris-jdbc 3.11.1 not installed", installedVersion.isInstalled());
    }

}
