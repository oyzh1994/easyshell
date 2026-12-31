package cn.oyzh.easyshell.cratedb;

import cn.oyzh.easyshell.cratedb.object.CrateDBColumn;
import cn.oyzh.easyshell.cratedb.object.CrateDBCheck;
import cn.oyzh.easyshell.cratedb.object.CrateDBIndex;
import cn.oyzh.easyshell.cratedb.object.CrateDBRecord;
import cn.oyzh.easyshell.cratedb.object.CrateDBRecordPrimaryKey;
import cn.oyzh.easyshell.cratedb.object.CrateDBRecordProperty;
import cn.oyzh.easyshell.cratedb.object.CrateDBSchema;
import cn.oyzh.easyshell.cratedb.object.CrateDBTable;
import cn.oyzh.easyshell.cratedb.object.CrateDBView;
import cn.oyzh.easyshell.db.ShellDBProviderConfig;
import cn.oyzh.easyshell.db.record.ShellRecordTargets;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.exception.ShellException;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.qa.QaDefaults;
import cn.oyzh.easyshell.query.cratedb.ShellCrateDBQueryUtil;
import cn.oyzh.easyshell.query.cratedb.ShellCrateDBExecuteResult;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.check.DBChecks;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.column.DBColumnBase;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.index.DBIndexs;
import cn.oyzh.fx.db.param.DBColumnSelectParam;
import cn.oyzh.fx.db.param.DBIndexSelectParam;
import cn.oyzh.fx.db.param.DBRecordDeleteParam;
import cn.oyzh.fx.db.param.DBRecordInsertParam;
import cn.oyzh.fx.db.param.DBRecordSelectParam;
import cn.oyzh.fx.db.param.DBRecordUpdateParam;
import cn.oyzh.fx.db.param.DBCheckSelectParam;
import cn.oyzh.fx.db.param.DBTableCreateParam;
import cn.oyzh.fx.db.param.DBTableSelectParam;
import cn.oyzh.fx.db.param.DBViewAlertParam;
import cn.oyzh.fx.db.param.DBViewCreateParam;
import cn.oyzh.fx.db.param.DBViewSelectParam;
import cn.oyzh.fx.db.param.DBRenameParam;
import cn.oyzh.fx.db.param.DBCloneParam;
import cn.oyzh.fx.db.param.DBTableAlertParam;
import cn.oyzh.fx.db.param.DBViewSelectParam;
import cn.oyzh.fx.db.query.DBQueryResult;
import cn.oyzh.fx.db.query.DBQueryResults;
import cn.oyzh.fx.db.record.DBRecordData;
import cn.oyzh.fx.db.table.DBTable;
import org.junit.AfterClass;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;

import java.net.InetSocketAddress;
import java.net.Socket;
import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

/**
 * CrateDB 专用协议真实库集成测试。
 *
 * <p>验证专用客户端连接、模式/表/视图/索引/检查约束元数据、记录增删改查与 SQL 执行；
 * 端口不可达时跳过。</p>
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class CrateDbProtocolIntegrationTest {

    private static final String HOST = property("cratedb.host", "CRATEDB_HOST", QaDefaults.host("CRATEDB"));
    private static final int PORT = Integer.parseInt(property("cratedb.port", "CRATEDB_PORT", QaDefaults.port("CRATEDB")));
    private static final String USER = property("cratedb.user", "CRATEDB_USER", QaDefaults.user("CRATEDB"));
    private static final String PASSWORD = property("cratedb.password", "CRATEDB_PASSWORD", QaDefaults.password("CRATEDB"));
    private static final String SCHEMA = "easyshell_cratedb_it";

    private static ShellCrateDBClient client;

    @BeforeClass
    public static void setUp() throws Throwable {
        Assume.assumeTrue("CrateDB endpoint is not reachable", isReachable(HOST, PORT));
        ShellJdbcDriverContext.initialize();
        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.CRATEDB);
        connect.setName("cratedb-it");
        connect.setHost(HOST + ":" + PORT);
        connect.setUser(USER);
        connect.setPassword(PASSWORD);
        connect.setConnectTimeOut(5);
        ShellDBProviderConfig.select(connect, "cratedb-jdbc", "2.9.0", "remote");
        client = new ShellCrateDBClient(connect);
        client.start(15000);
        assertTrue("CrateDB client should connect", client.isConnected());
        client.executeSqlSimple(null, null, "DROP SCHEMA IF EXISTS \"" + SCHEMA + "\" CASCADE");
        client.executeSqlSimple(null, null, "CREATE SCHEMA \"" + SCHEMA + "\"");
    }

    @AfterClass
    public static void tearDown() {
        try {
            if (client != null) {
                client.executeSqlSimple(null, null, "DROP SCHEMA IF EXISTS \"" + SCHEMA + "\" CASCADE");
            }
        } catch (Exception ignored) {
        } finally {
            if (client != null) {
                client.close();
            }
        }
    }

    @Test
    public void connectionAndSchemaMetadata() {
        assertNotNull(client.selectProduct());
        assertNotNull(client.selectVersion());
        assertTrue("产品名应包含 CrateDB: " + client.selectProduct(),
                client.selectProduct().toLowerCase().contains("cratedb"));
        List<CrateDBSchema> schemas = client.selectSchemas();
        assertTrue("模式列表应包含测试模式", schemas.stream().anyMatch(s -> SCHEMA.equalsIgnoreCase(s.getName())));
        assertTrue(client.existSchema(SCHEMA));
        assertNotNull(client.currentSchema());
    }

    @Test
    public void tableMetadataAndDdlWorkflow() {
        String tableName = "it_meta";
        CrateDBTable table = new CrateDBTable(tableName);
        table.setSchema(SCHEMA);
        table.setDbName(client.currentCatalog());
        table.setClusteredBy("\"id\"");
        table.setNumberOfShards("2");
        table.setColumnPolicy("dynamic");
        DBColumns<CrateDBColumn> columns = new DBColumns<>();
        CrateDBColumn id = new CrateDBColumn();
        id.setName("id");
        id.setType("INTEGER");
        id.setPrimaryKey(true);
        columns.add(id);
        CrateDBColumn name = new CrateDBColumn();
        name.setName("name");
        name.setType("TEXT");
        name.setSize(null);
        columns.add(name);
        CrateDBColumn score = new CrateDBColumn();
        score.setName("score");
        score.setType("INTEGER");
        columns.add(score);
        table.setColumns(columns);
        DBTableCreateParam<CrateDBTable> createParam = new DBTableCreateParam<>(table);
        createParam.setColumns(columns);
        DBIndexs<CrateDBIndex> indexes = new DBIndexs<>();
        CrateDBIndex index = new CrateDBIndex("idx_name");
        index.setMethod("FULLTEXT");
        index.addColumn("name");
        indexes.add(index);
        createParam.setIndexes(indexes);
        DBChecks<CrateDBCheck> checks = new DBChecks<>();
        CrateDBCheck check = new CrateDBCheck("chk_score");
        check.setClause("score >= 0");
        checks.add(check);
        createParam.setChecks(checks);
        client.createTable(createParam);

        List<CrateDBTable> tables = client.selectTables(new DBTableSelectParam(null, SCHEMA));
        assertTrue(tables.stream().anyMatch(t -> tableName.equalsIgnoreCase(t.getName())));
        DBTableSelectParam tableParam = new DBTableSelectParam(null, SCHEMA);
        tableParam.setTableName(tableName);
        CrateDBTable selected = (CrateDBTable) client.selectTable(tableParam);
        assertNotNull(selected);
        String ddl = client.showCreateTable(selected);
        assertNotNull(ddl);
        assertTrue("DDL 应包含列定义: " + ddl, ddl.contains("\"id\"") && ddl.contains("\"name\""));
        assertTrue("DDL 应包含索引: " + ddl, ddl.toUpperCase().contains("FULLTEXT"));
        assertTrue("DDL 应包含检查约束: " + ddl, ddl.toUpperCase().contains("CHECK"));

        List<CrateDBColumn> cols = client.selectColumns(new DBColumnSelectParam(null, SCHEMA, tableName));
        assertEquals(3, cols.size());
        List<String> pks = client.selectPrimaryKeys(selected);
        assertTrue(pks.contains("id"));
        DBIndexSelectParam indexParam = new DBIndexSelectParam(null, SCHEMA, null);
        indexParam.setTableName(tableName);
        List<CrateDBIndex> dbIndexes = client.selectIndexes(indexParam);
        assertTrue("应读取到索引: " + dbIndexes, dbIndexes.stream().anyMatch(i -> "idx_name".equalsIgnoreCase(i.getName())));
        assertTrue("索引方法应为 FULLTEXT", dbIndexes.stream().anyMatch(i -> "FULLTEXT".equalsIgnoreCase(i.getMethod())));
        DBCheckSelectParam checkParam = new DBCheckSelectParam(null, SCHEMA, tableName);
        List<CrateDBCheck> dbChecks = client.selectChecks(checkParam);
        assertTrue("应读取到检查约束: " + dbChecks, dbChecks.stream().anyMatch(c -> "chk_score".equalsIgnoreCase(c.getName())));

        client.dropTable(selected);
        assertFalse(client.selectTables(new DBTableSelectParam(null, SCHEMA))
                .stream().anyMatch(t -> tableName.equalsIgnoreCase(t.getName())));
    }

    @Test
    public void recordCrudWorkflow() {
        String tableName = "it_records";
        client.executeSqlSimple(null, SCHEMA,
                "CREATE TABLE \"" + SCHEMA + "\".\"" + tableName + "\" (id INTEGER PRIMARY KEY, name TEXT, score INTEGER)");
        client.executeSqlSimple(null, SCHEMA,
                "INSERT INTO \"" + SCHEMA + "\".\"" + tableName + "\" (id, name, score) VALUES (1, 'a', 10), (2, 'b', 20), (3, 'c', 30)");
        client.executeSqlSimple(null, null, "REFRESH TABLE \"" + SCHEMA + "\".\"" + tableName + "\"");
        List<CrateDBColumn> columns = client.selectColumns(new DBColumnSelectParam(null, SCHEMA, tableName));
        DBRecordSelectParam<DBColumn, CrateDBRecordPrimaryKey> countParam = new DBRecordSelectParam<>(null, SCHEMA, tableName);
        assertEquals(3L, client.selectRecordCount(countParam));
        DBRecordSelectParam<DBColumn, CrateDBRecordPrimaryKey> page = new DBRecordSelectParam<>(null, SCHEMA, tableName);
        page.setStart(1L);
        page.setLimit(2L);
        List<CrateDBRecord> records = client.selectRecords(page);
        assertEquals(2, records.size());

        CrateDBRecord record = new CrateDBRecord(new ArrayList<>(columns));
        record.putValue("id", 4);
        record.putValue("name", "d");
        record.putValue("score", 40);
        CrateDBColumn idColumn = columns.stream().filter(c -> "id".equalsIgnoreCase(c.getName())).findFirst().orElseThrow();
        CrateDBRecordPrimaryKey key = new CrateDBRecordPrimaryKey();
        key.init(idColumn, record);
        DBRecordInsertParam<CrateDBRecordPrimaryKey> insert = new DBRecordInsertParam<>(null, SCHEMA);
        insert.setTableName(tableName);
        insert.setRecord(record.getRecordData());
        insert.setPrimaryKey(key);
        assertEquals(1L, client.insertRecord(insert));
        assertEquals(4L, client.selectRecordCount(new DBRecordSelectParam<>(null, SCHEMA, tableName)));

        CrateDBRecord change = new CrateDBRecord(new ArrayList<>(columns));
        change.putValue("name", "d-updated");
        DBRecordUpdateParam<CrateDBRecordPrimaryKey> update = new DBRecordUpdateParam<>(null, SCHEMA);
        update.setTableName(tableName);
        update.setPrimaryKey(key);
        update.setUpdateRecord(change.getRecordData());
        assertEquals(1L, client.updateRecord(update));
        assertEquals("d-updated", client.queryString(null, SCHEMA,
                "SELECT name FROM \"" + SCHEMA + "\".\"" + tableName + "\" WHERE id = 4"));

        DBRecordDeleteParam<CrateDBRecordPrimaryKey> delete = new DBRecordDeleteParam<>(null, SCHEMA);
        delete.setTableName(tableName);
        delete.setPrimaryKey(key);
        assertEquals(1L, client.deleteRecord(delete));
        assertEquals(3L, client.selectRecordCount(new DBRecordSelectParam<>(null, SCHEMA, tableName)));

        ShellCrateDBExecuteResult result = client.executeSingleSql(null, SCHEMA,
                "SELECT count(*) AS c FROM \"" + SCHEMA + "\".\"" + tableName + "\"");
        assertNotNull(result);
        assertTrue(result.isSuccess());
        assertEquals(1, result.getRecords().size());
        DBQueryResults<? extends DBQueryResult> results = client.executeSql(null, SCHEMA,
                "SELECT id, name FROM \"" + SCHEMA + "\".\"" + tableName + "\" ORDER BY id");
        assertNotNull(results);
        assertTrue(results.isSuccess());
        DBTableSelectParam dropParam = new DBTableSelectParam(null, SCHEMA);
        dropParam.setTableName(tableName);
        client.dropTable(client.selectTable(dropParam));
    }

    @Test
    public void tableOptionsAndAlterWorkflow() {
        String tableName = "it_alter";
        CrateDBTable table = new CrateDBTable(tableName);
        table.setSchema(SCHEMA);
        table.setDbName(client.currentCatalog());
        table.setClusteredBy("\"id\"");
        table.setNumberOfShards("2");
        table.setPartitionedBy("\"score\"");
        table.setColumnPolicy("strict");
        table.setNumberOfReplicas("0");
        DBColumns<CrateDBColumn> columns = new DBColumns<>();
        CrateDBColumn id = column("id", "INTEGER");
        id.setPrimaryKey(true);
        columns.add(id);
        columns.add(column("name", "TEXT"));
        CrateDBColumn score = column("score", "INTEGER");
        score.setPrimaryKey(true);
        columns.add(score);
        DBTableCreateParam<CrateDBTable> createParam = new DBTableCreateParam<>(table);
        createParam.setColumns(columns);
        DBIndexs<CrateDBIndex> indexes = new DBIndexs<>();
        CrateDBIndex index = new CrateDBIndex("idx_alter_name");
        index.setMethod("FULLTEXT");
        index.addColumn("name");
        indexes.add(index);
        createParam.setIndexes(indexes);
        DBChecks<CrateDBCheck> checks = new DBChecks<>();
        CrateDBCheck check = new CrateDBCheck("chk_alter_score");
        check.setClause("score >= 0");
        checks.add(check);
        createParam.setChecks(checks);
        client.createTable(createParam);
        client.executeSqlSimple(null, SCHEMA, "INSERT INTO \"" + SCHEMA + "\".\"" + tableName
                + "\" (id, name, score) VALUES (1, 'a', 10), (2, 'b', 20)");
        client.executeSqlSimple(null, null, "REFRESH TABLE \"" + SCHEMA + "\".\"" + tableName + "\"");

        DBTableSelectParam selectParam = new DBTableSelectParam(null, SCHEMA);
        selectParam.setTableName(tableName);
        CrateDBTable selected = (CrateDBTable) client.selectTable(selectParam);
        assertNotNull(selected);
        String ddl = client.showCreateTable(selected);
        assertTrue("应保留 CLUSTERED BY: " + ddl, ddl.toUpperCase().contains("CLUSTERED BY"));
        assertTrue("应保留 INTO 2 SHARDS: " + ddl, ddl.toUpperCase().contains("INTO 2 SHARDS"));
        assertTrue("应保留 PARTITIONED BY: " + ddl, ddl.toUpperCase().contains("PARTITIONED BY"));
        assertTrue("应保留 strict 策略: " + ddl, ddl.toLowerCase().contains("strict"));
        selected.loadTableOptions(ddl);
        assertEquals("\"id\"", selected.getClusteredBy());
        assertEquals("2", selected.getNumberOfShards());
        assertEquals("\"score\"", selected.getPartitionedBy());
        assertEquals("strict", selected.getColumnPolicy());

        // 仅追加新列：走 ALTER TABLE ADD COLUMN 增量路径
        List<CrateDBColumn> baseCols = client.selectColumns(new DBColumnSelectParam(null, SCHEMA, tableName));
        DBColumns<CrateDBColumn> appendCols = new DBColumns<>(new ArrayList<>(baseCols));
        CrateDBColumn extra = column("extra_note", "TEXT");
        extra.createdProperty().set(true);
        appendCols.add(extra);
        DBTableAlertParam<CrateDBTable> appendParam = new DBTableAlertParam<>(selected);
        appendParam.setColumns(appendCols);
        client.alertTable(appendParam);
        DBTableSelectParam reSelect = new DBTableSelectParam(null, SCHEMA);
        reSelect.setTableName(tableName);
        CrateDBTable afterAppend = (CrateDBTable) client.selectTable(reSelect);
        String appendDdl = client.showCreateTable(afterAppend);
        assertTrue("追加列应生效: " + appendDdl, appendDdl.contains("\"extra_note\""));
        assertTrue("追加列后应保留表选项: " + appendDdl, appendDdl.toUpperCase().contains("INTO 2 SHARDS"));
        assertEquals(2L, client.selectRecordCount(new DBRecordSelectParam<>(null, SCHEMA, tableName)));

        // 删除列/改列类型/改表选项：走临时表重建路径并保留数据
        afterAppend.loadTableOptions(appendDdl);
        List<CrateDBColumn> alterCols = client.selectColumns(new DBColumnSelectParam(null, SCHEMA, tableName));
        DBColumns<CrateDBColumn> rebuiltCols = new DBColumns<>(new ArrayList<>());
        for (CrateDBColumn col : alterCols) {
            if ("extra_note".equalsIgnoreCase(col.getName())) {
                col.deletedProperty().set(true);
                rebuiltCols.add(col);
            } else if ("name".equalsIgnoreCase(col.getName())) {
                col.setName("full_name");
                rebuiltCols.add(col);
            } else if ("score".equalsIgnoreCase(col.getName())) {
                col.setType("BIGINT");
                rebuiltCols.add(col);
            } else {
                rebuiltCols.add(col);
            }
        }
        afterAppend.setNumberOfShards("3");
        DBTableAlertParam<CrateDBTable> rebuildParam = new DBTableAlertParam<>(afterAppend);
        rebuildParam.setColumns(rebuiltCols);
        rebuildParam.setIndexes(new DBIndexs<>());
        rebuildParam.setChecks(new DBChecks<>());
        client.alertTable(rebuildParam);
        DBTableSelectParam finalSelect = new DBTableSelectParam(null, SCHEMA);
        finalSelect.setTableName(tableName);
        CrateDBTable afterRebuild = (CrateDBTable) client.selectTable(finalSelect);
        String rebuildDdl = client.showCreateTable(afterRebuild);
        assertFalse("删除列应生效: " + rebuildDdl, rebuildDdl.contains("\"extra_note\""));
        assertTrue("重命名列应生效: " + rebuildDdl, rebuildDdl.contains("\"full_name\""));
        assertFalse("旧列名不应存在: " + rebuildDdl, rebuildDdl.contains("\"name\""));
        assertTrue("修改表选项应生效: " + rebuildDdl, rebuildDdl.toUpperCase().contains("INTO 3 SHARDS"));
        assertTrue("表选项应保留分区: " + rebuildDdl, rebuildDdl.toUpperCase().contains("PARTITIONED BY"));
        assertEquals("重建后数据行数应保留", 2L, client.selectRecordCount(new DBRecordSelectParam<>(null, SCHEMA, tableName)));
        assertEquals("updated", client.queryString(null, SCHEMA,
                "SELECT \"full_name\" FROM \"" + SCHEMA + "\".\"" + tableName + "\" WHERE id = 2"),
                "b");

        // 重命名表、清空、只结构克隆、带数据克隆
        DBRenameParam rename = new DBRenameParam(null, SCHEMA, tableName, "it_alter_renamed");
        client.renameTable(rename);
        assertTrue(client.selectTables(new DBTableSelectParam(null, SCHEMA)).stream()
                .anyMatch(item -> "it_alter_renamed".equalsIgnoreCase(item.getName())));
        DBCloneParam cloneStruct = new DBCloneParam(null, SCHEMA, "it_alter_renamed", "it_alter_clone", false);
        client.cloneTable(cloneStruct);
        assertEquals(0L, client.selectRecordCount(new DBRecordSelectParam<>(null, SCHEMA, "it_alter_clone")));
        DBCloneParam cloneData = new DBCloneParam(null, SCHEMA, "it_alter_renamed", "it_alter_clone_data", true);
        client.cloneTable(cloneData);
        client.executeSqlSimple(null, null, "REFRESH TABLE \"" + SCHEMA + "\".\"it_alter_clone_data\"");
        assertEquals(2L, client.selectRecordCount(new DBRecordSelectParam<>(null, SCHEMA, "it_alter_clone_data")));
        DBTableSelectParam clearSelect = new DBTableSelectParam(null, SCHEMA);
        clearSelect.setTableName("it_alter_renamed");
        client.clearTable(client.selectTable(clearSelect));
        assertEquals(0L, client.selectRecordCount(new DBRecordSelectParam<>(null, SCHEMA, "it_alter_renamed")));
    }

    @Test
    public void indexDesignWorkflow() {
        String tableName = "it_index";
        client.executeSqlSimple(null, SCHEMA,
                "CREATE TABLE \"" + SCHEMA + "\".\"" + tableName
                        + "\" (\"id\" INTEGER PRIMARY KEY, \"title\" TEXT, \"body\" TEXT, \"score\" INTEGER)");
        List<String> designSql = List.of("CREATE INDEX \"idx_title\" ON \"" + SCHEMA + "\".\"" + tableName
                + "\" USING FULLTEXT (\"title\") WITH (analyzer = 'english');");
        client.executeIndexSql(null, SCHEMA, designSql);
        DBIndexSelectParam indexParam = new DBIndexSelectParam(null, SCHEMA, null);
        indexParam.setTableName(tableName);
        List<CrateDBIndex> indexes = client.selectIndexes(indexParam);
        assertTrue("新索引应存在: " + indexes, indexes.stream().anyMatch(i -> "idx_title".equalsIgnoreCase(i.getName())));
        CrateDBIndex titleIndex = indexes.stream().filter(i -> "idx_title".equalsIgnoreCase(i.getName())).findFirst().orElseThrow();
        assertEquals("FULLTEXT", titleIndex.getMethod());
        assertTrue("索引应包含 title 列", titleIndex.getColumns().stream().anyMatch(c -> "title".equalsIgnoreCase(c.getColumnName())));
        assertNotNull(titleIndex.getWithClause());
        assertTrue("索引应记录 WITH 子句: " + titleIndex.getWithClause(), titleIndex.getWithClause().contains("english"));
        String definition = client.selectIndexDefinition(titleIndex);
        assertNotNull(definition);
        assertTrue("索引定义应可回显: " + definition, definition.toUpperCase().contains("CREATE INDEX"));
        assertTrue(definition.toUpperCase().contains("FULLTEXT"));
        assertNotNull(client.showCreateIndex(titleIndex));

        // 替换同名索引为普通索引并换列
        client.executeIndexSql(null, SCHEMA, List.of("CREATE INDEX \"idx_title\" ON \"" + SCHEMA + "\".\"" + tableName
                + "\" USING PLAIN (\"body\");"));
        List<CrateDBIndex> replaced = client.selectIndexes(indexParam);
        assertEquals(1, replaced.stream().filter(i -> "idx_title".equalsIgnoreCase(i.getName())).count());
        CrateDBIndex replacedIndex = replaced.stream().filter(i -> "idx_title".equalsIgnoreCase(i.getName())).findFirst().orElseThrow();
        assertEquals("PLAIN", replacedIndex.getMethod());
        assertTrue(replacedIndex.getColumns().stream().anyMatch(c -> "body".equalsIgnoreCase(c.getColumnName())));

        // 追加第二个索引
        client.executeIndexSql(null, SCHEMA, List.of("CREATE INDEX \"idx_body\" ON \"" + SCHEMA + "\".\"" + tableName
                + "\" USING PLAIN (\"body\");"));
        assertEquals(2, client.selectIndexes(indexParam).size());

        // 重建索引：改名
        boolean renamed = false;
        for (CrateDBIndex item : client.<CrateDBIndex>selectIndexes(indexParam)) {
            if ("idx_body".equalsIgnoreCase(item.getName())) {
                client.rebuildIndex(item, "idx_body_new", client.selectIndexDefinition(item).replace("idx_body", "idx_body_new"));
                renamed = true;
            }
        }
        assertTrue(renamed);
        List<CrateDBIndex> afterRebuild = client.selectIndexes(indexParam);
        assertTrue(afterRebuild.stream().anyMatch(i -> "idx_body_new".equalsIgnoreCase(i.getName())));
        assertFalse(afterRebuild.stream().anyMatch(i -> "idx_body".equalsIgnoreCase(i.getName())));

        // 删除索引
        CrateDBIndex dropTarget = afterRebuild.stream().filter(i -> "idx_title".equalsIgnoreCase(i.getName())).findFirst().orElseThrow();
        client.dropIndex(dropTarget);
        List<CrateDBIndex> afterDrop = client.selectIndexes(indexParam);
        assertFalse(afterDrop.stream().anyMatch(i -> "idx_title".equalsIgnoreCase(i.getName())));
        assertTrue(afterDrop.stream().anyMatch(i -> "idx_body_new".equalsIgnoreCase(i.getName())));
    }

    @Test
    public void rejectsIndexOnNonStringOrBoundedStringSourceBeforeMutation() {
        String tableName = "it_index_source_types";
        client.executeSqlSimple(null, SCHEMA,
                "CREATE TABLE \"" + SCHEMA + "\".\"" + tableName + "\" ("
                        + "\"id\" INTEGER PRIMARY KEY, \"title\" TEXT, \"code\" VARCHAR(20), "
                        + "\"note\" VARCHAR, \"flag\" BOOLEAN, \"score\" INTEGER, \"tags\" ARRAY(TEXT))");
        client.executeSqlSimple(null, SCHEMA,
                "INSERT INTO \"" + SCHEMA + "\".\"" + tableName
                        + "\" (\"id\", \"title\", \"code\", \"note\") VALUES (1, 'a', 'c1', 'n1'), (2, 'b', 'c2', 'n2')");
        client.executeSqlSimple(null, null, "REFRESH TABLE \"" + SCHEMA + "\".\"" + tableName + "\"");

        DBColumns<CrateDBColumn> createColumns = new DBColumns<>();
        CrateDBColumn id = column("id", "INTEGER");
        id.setPrimaryKey(true);
        createColumns.add(id);
        createColumns.add(column("title", "TEXT"));
        DBIndexs<CrateDBIndex> createIndexes = new DBIndexs<>();
        CrateDBIndex badCreateIndex = new CrateDBIndex("idx_bad_create");
        badCreateIndex.setMethod("FULLTEXT");
        badCreateIndex.addColumn("id");
        createIndexes.add(badCreateIndex);
        CrateDBTable createTable = new CrateDBTable("it_index_bad_create");
        createTable.setSchema(SCHEMA);
        createTable.setDbName(client.currentCatalog());
        DBTableCreateParam<CrateDBTable> createParam = new DBTableCreateParam<>(createTable);
        createParam.setColumns(createColumns);
        createParam.setIndexes(createIndexes);
        ShellException createError = assertThrows(ShellException.class, () -> client.createTable(createParam));
        assertTrue("建表校验应指出非字符串源列: " + createError.getMessage(),
                createError.getMessage().contains("idx_bad_create")
                        && createError.getMessage().contains("\"id\"")
                        && createError.getMessage().contains("INTEGER")
                        && createError.getMessage().contains("TEXT or VARCHAR without length"));
        assertFalse("非法索引建表不应落库",
                client.selectTables(new DBTableSelectParam(null, SCHEMA)).stream()
                        .anyMatch(t -> "it_index_bad_create".equalsIgnoreCase(t.getName())));

        DBIndexSelectParam indexParam = new DBIndexSelectParam(null, SCHEMA, null);
        indexParam.setTableName(tableName);
        ShellException integerError = assertThrows(ShellException.class, () ->
                client.executeIndexSql(null, SCHEMA, List.of("CREATE INDEX \"idx_bad_int\" ON \""
                        + SCHEMA + "\".\"" + tableName + "\" USING FULLTEXT (\"score\");")));
        assertTrue("索引设计校验应指出整数列: " + integerError.getMessage(),
                integerError.getMessage().contains("idx_bad_int")
                        && integerError.getMessage().contains("\"score\"")
                        && integerError.getMessage().contains("INTEGER"));
        ShellException varcharError = assertThrows(ShellException.class, () ->
                client.executeIndexSql(null, SCHEMA, List.of("CREATE INDEX \"idx_bad_varchar\" ON \""
                        + SCHEMA + "\".\"" + tableName + "\" USING PLAIN (\"code\");")));
        assertTrue("索引设计校验应指出带长度 VARCHAR(n): " + varcharError.getMessage(),
                varcharError.getMessage().contains("idx_bad_varchar")
                        && varcharError.getMessage().contains("\"code\"")
                        && varcharError.getMessage().contains("VARCHAR(20)"));
        assertTrue("非法索引不应落库", client.<CrateDBIndex>selectIndexes(indexParam).isEmpty());
        assertEquals("非法索引不应重建或丢失数据", 2L,
                client.selectRecordCount(new DBRecordSelectParam<>(null, SCHEMA, tableName)));

        // 合法的无长度 VARCHAR 可作为索引源列
        client.executeIndexSql(null, SCHEMA, List.of("CREATE INDEX \"idx_note\" ON \""
                + SCHEMA + "\".\"" + tableName + "\" USING PLAIN (\"note\");"));
        assertTrue("无长度 VARCHAR 应允许建索引",
                client.<CrateDBIndex>selectIndexes(indexParam).stream()
                        .anyMatch(i -> "idx_note".equalsIgnoreCase(i.getName())));
        assertEquals("合法索引重建后数据应保留", 2L,
                client.selectRecordCount(new DBRecordSelectParam<>(null, SCHEMA, tableName)));

        DBTableSelectParam selectParam = new DBTableSelectParam(null, SCHEMA);
        selectParam.setTableName(tableName);
        CrateDBTable selected = (CrateDBTable) client.selectTable(selectParam);
        List<CrateDBColumn> columns = client.selectColumns(new DBColumnSelectParam(null, SCHEMA, tableName));
        DBColumns<CrateDBColumn> alterColumns = new DBColumns<>(new ArrayList<>(columns));
        DBIndexs<CrateDBIndex> alterIndexes = new DBIndexs<>();
        CrateDBIndex existing = client.<CrateDBIndex>selectIndexes(indexParam).stream()
                .filter(i -> "idx_note".equalsIgnoreCase(i.getName())).findFirst().orElseThrow();
        alterIndexes.add(existing);
        CrateDBIndex badAlertIndex = new CrateDBIndex("idx_bad_alert");
        badAlertIndex.setMethod("FULLTEXT");
        badAlertIndex.addColumn("flag");
        badAlertIndex.setCreated(true);
        alterIndexes.add(badAlertIndex);
        DBTableAlertParam<CrateDBTable> alertParam = new DBTableAlertParam<>(selected);
        alertParam.setColumns(alterColumns);
        alertParam.setIndexes(alterIndexes);
        alertParam.setChecks(new DBChecks<>());
        ShellException alertError = assertThrows(ShellException.class, () -> client.alertTable(alertParam));
        assertTrue("改表校验应指出布尔列: " + alertError.getMessage(),
                alertError.getMessage().contains("idx_bad_alert")
                        && alertError.getMessage().contains("\"flag\"")
                        && alertError.getMessage().contains("BOOLEAN"));
        List<CrateDBIndex> afterRejectedAlert = client.selectIndexes(indexParam);
        assertTrue("失败改表不应删除已有索引",
                afterRejectedAlert.stream().anyMatch(i -> "idx_note".equalsIgnoreCase(i.getName())));
        assertFalse("失败改表不应新增非法索引",
                afterRejectedAlert.stream().anyMatch(i -> "idx_bad_alert".equalsIgnoreCase(i.getName())));
        assertEquals("失败改表不应丢失数据", 2L,
                client.selectRecordCount(new DBRecordSelectParam<>(null, SCHEMA, tableName)));
    }

    @Test
    public void viewWorkflow() {
        String tableName = "it_view_base";
        client.executeSqlSimple(null, SCHEMA,
                "CREATE TABLE \"" + SCHEMA + "\".\"" + tableName + "\" (id INTEGER PRIMARY KEY, name TEXT)");
        CrateDBView view = new CrateDBView();
        view.setDbName(client.currentCatalog());
        view.setSchema(SCHEMA);
        view.setName("v_it");
        view.setDefinition("SELECT id, name FROM \"" + SCHEMA + "\".\"" + tableName + "\" WHERE id > 0");
        client.createView(new DBViewCreateParam<>(view));
        List<CrateDBView> views = client.selectViews(new DBViewSelectParam(null, SCHEMA, null));
        assertTrue(views.stream().anyMatch(v -> "v_it".equalsIgnoreCase(v.getName())));
        DBViewSelectParam viewParam = new DBViewSelectParam(null, SCHEMA, "v_it");
        CrateDBView selected = client.selectView(viewParam);
        assertNotNull(selected);
        assertNotNull(selected.getDefinition());
        String createView = client.showCreateView(selected);
        assertNotNull(createView);
        assertTrue(createView.toUpperCase().contains("CREATE VIEW"));

        selected.setDefinition("SELECT id, name FROM \"" + SCHEMA + "\".\"" + tableName + "\" WHERE id >= 0");
        client.alertView(new DBViewAlertParam<>(selected));
        CrateDBView afterAlert = client.selectView(viewParam);
        assertTrue(afterAlert.getDefinition().contains(">= 0"));

        client.renameView(new DBRenameParam(null, SCHEMA, "v_it", "v_it_renamed"));
        assertFalse(client.selectViews(new DBViewSelectParam(null, SCHEMA, null)).stream()
                .anyMatch(v -> "v_it".equalsIgnoreCase(v.getName())));
        assertTrue(client.selectViews(new DBViewSelectParam(null, SCHEMA, null)).stream()
                .anyMatch(v -> "v_it_renamed".equalsIgnoreCase(v.getName())));

        client.cloneView(new DBCloneParam(null, SCHEMA, "v_it_renamed", "v_it_clone", false));
        assertTrue(client.selectViews(new DBViewSelectParam(null, SCHEMA, null)).stream()
                .anyMatch(v -> "v_it_clone".equalsIgnoreCase(v.getName())));

        CrateDBView clone = client.selectView(new DBViewSelectParam(null, SCHEMA, "v_it_clone"));
        client.dropView(clone);
        assertFalse(client.selectViews(new DBViewSelectParam(null, SCHEMA, null)).stream()
                .anyMatch(v -> "v_it_clone".equalsIgnoreCase(v.getName())));
    }

    @Test
    public void viewWithObjectColumnRecords() {
        String tableName = "it_view_obj_base";
        client.executeSqlSimple(null, SCHEMA,
                "CREATE TABLE \"" + SCHEMA + "\".\"" + tableName
                        + "\" (id INTEGER PRIMARY KEY, name TEXT, c_object OBJECT(DYNAMIC))");
        client.executeSqlSimple(null, SCHEMA,
                "INSERT INTO \"" + SCHEMA + "\".\"" + tableName
                        + "\" (id, name, c_object) VALUES (1, 'a', {k = 'v', n = 1})");
        client.executeSqlSimple(null, null, "REFRESH TABLE \"" + SCHEMA + "\".\"" + tableName + "\"");
        CrateDBView view = new CrateDBView();
        view.setDbName(client.currentCatalog());
        view.setSchema(SCHEMA);
        view.setName("v_it_obj");
        view.setDefinition("SELECT id, name, c_object FROM \"" + SCHEMA + "\".\"" + tableName + "\"");
        client.createView(new DBViewCreateParam<>(view));

        // CrateDB 的 information_schema.columns 会把视图对象子列也当作顶层列返回（如 "c_object['k']"）
        List<CrateDBColumn> columns = client.selectColumns(new DBColumnSelectParam(null, SCHEMA, "v_it_obj"));
        assertEquals("视图列不应包含对象子列: "
                        + columns.stream().map(CrateDBColumn::getName).toList(),
                3, columns.size());
        assertTrue(columns.stream().anyMatch(c -> "c_object".equals(c.getName())));
        assertFalse(columns.stream().anyMatch(c -> c.getName().contains("['")));

        DBRecordSelectParam<DBColumn, CrateDBRecordPrimaryKey> page =
                new DBRecordSelectParam<>(null, SCHEMA, "v_it_obj");
        page.setLimit(10L);
        List<CrateDBRecord> records = client.selectRecords(page);
        assertEquals(1, records.size());
        assertNotNull(records.getFirst().getValue("c_object"));

        CrateDBView selected = client.selectView(new DBViewSelectParam(null, SCHEMA, "v_it_obj"));
        client.dropView(selected);
        DBTableSelectParam dropParam = new DBTableSelectParam(null, SCHEMA);
        dropParam.setTableName(tableName);
        client.dropTable(client.selectTable(dropParam));
    }

    @Test
    public void insertRecordWithNullPrimaryKey() {
        // 主键列有默认值时，未填写主键不能写入显式 NULL，应省略该列让数据库使用默认值
        String defaultTable = "it_insert_pk_default";
        client.executeSqlSimple(null, SCHEMA,
                "CREATE TABLE \"" + SCHEMA + "\".\"" + defaultTable
                        + "\" (id TEXT PRIMARY KEY DEFAULT 'auto-id', v TEXT)");
        List<CrateDBColumn> defaultColumns = client.selectColumns(
                new DBColumnSelectParam(null, SCHEMA, defaultTable));
        CrateDBRecord defaultRecord = new CrateDBRecord(new ArrayList<>(defaultColumns));
        defaultRecord.putValue("id", null);
        defaultRecord.putValue("v", "a");
        DBColumn defaultKeyColumn = defaultColumns.stream()
                .filter(c -> "id".equalsIgnoreCase(c.getName())).findFirst().orElseThrow();
        CrateDBRecordPrimaryKey defaultKey = new CrateDBRecordPrimaryKey();
        defaultKey.init(defaultKeyColumn, defaultRecord);
        DBRecordInsertParam<CrateDBRecordPrimaryKey> defaultInsert = new DBRecordInsertParam<>(null, SCHEMA);
        defaultInsert.setTableName(defaultTable);
        defaultInsert.setRecord(defaultRecord.getRecordData());
        defaultInsert.setPrimaryKey(defaultKey);
        assertEquals(1L, client.insertRecord(defaultInsert));
        assertEquals("auto-id", client.queryString(null, SCHEMA,
                "SELECT id FROM \"" + SCHEMA + "\".\"" + defaultTable + "\" WHERE v = 'a'"));

        // 主键列没有默认值时，省略主键列后返回简洁的字段必填错误，而不是附带服务端调用栈的主键非空错误
        String requiredTable = "it_insert_pk_required";
        client.executeSqlSimple(null, SCHEMA,
                "CREATE TABLE \"" + SCHEMA + "\".\"" + requiredTable
                        + "\" (id INTEGER PRIMARY KEY, v TEXT)");
        List<CrateDBColumn> requiredColumns = client.selectColumns(
                new DBColumnSelectParam(null, SCHEMA, requiredTable));
        CrateDBRecord requiredRecord = new CrateDBRecord(new ArrayList<>(requiredColumns));
        requiredRecord.putValue("id", null);
        requiredRecord.putValue("v", "x");
        DBColumn requiredKeyColumn = requiredColumns.stream()
                .filter(c -> "id".equalsIgnoreCase(c.getName())).findFirst().orElseThrow();
        CrateDBRecordPrimaryKey requiredKey = new CrateDBRecordPrimaryKey();
        requiredKey.init(requiredKeyColumn, requiredRecord);
        DBRecordInsertParam<CrateDBRecordPrimaryKey> requiredInsert = new DBRecordInsertParam<>(null, SCHEMA);
        requiredInsert.setTableName(requiredTable);
        requiredInsert.setRecord(requiredRecord.getRecordData());
        requiredInsert.setPrimaryKey(requiredKey);
        ShellException error = assertThrows(ShellException.class, () -> client.insertRecord(requiredInsert));
        assertNotNull(error.getMessage());
        assertTrue("错误应提示主键列必填: " + error.getMessage(),
                error.getMessage().toLowerCase().contains("id") && error.getMessage().toLowerCase().contains("required"));
        assertFalse("错误信息不应附带服务端调用栈: " + error.getMessage(),
                error.getMessage().contains("\n") || error.getMessage().contains("\tat "));
        assertEquals(0L, client.selectRecordCount(new DBRecordSelectParam<>(null, SCHEMA, requiredTable)));
    }

    @Test
    public void queryFeaturesAndRecordTypes() {
        String tableName = "it_types";
        client.executeSqlSimple(null, SCHEMA,
                "CREATE TABLE \"" + SCHEMA + "\".\"" + tableName
                        + "\" (id INTEGER PRIMARY KEY, tags ARRAY(TEXT), meta OBJECT(DYNAMIC), amount NUMERIC(10, 2), flag BOOLEAN)");
        // 多语句脚本
        client.executeSqlSimple(null, SCHEMA,
                "INSERT INTO \"" + SCHEMA + "\".\"" + tableName
                        + "\" (id, tags, meta, amount, flag) VALUES (1, ['a', 'b'], {k = 'v', n = 1}, 12.34, true);"
                        + "INSERT INTO \"" + SCHEMA + "\".\"" + tableName
                        + "\" (id, tags, meta, amount, flag) VALUES (2, ['c'], {k = 'w'}, 56.78, false);");
        client.executeSqlSimple(null, null, "REFRESH TABLE \"" + SCHEMA + "\".\"" + tableName + "\"");

        DBQueryResults<? extends DBQueryResult> results = client.executeSql(null, SCHEMA,
                "SELECT id, tags, meta, amount, flag FROM \"" + SCHEMA + "\".\"" + tableName + "\" ORDER BY id");
        assertTrue(results.isSuccess());
        ShellCrateDBExecuteResult result = (ShellCrateDBExecuteResult) results.getResults().getFirst();
        assertNotNull(result.getRecords());
        assertEquals(2, result.getRecords().size());
        assertEquals(5, result.getColumns().size());
        // 驱动返回的 PostgreSQL 类型名需还原为 CrateDB 标准类型名
        assertEquals("INTEGER", result.getColumns().column("id").getType());
        assertEquals("ARRAY(VARCHAR)", result.getColumns().column("tags").getType());
        assertEquals("OBJECT", result.getColumns().column("meta").getType());
        assertEquals("NUMERIC", result.getColumns().column("amount").getType());
        assertEquals("BOOLEAN", result.getColumns().column("flag").getType());
        assertTrue("查询结果应可更新", result.isUpdatable());
        DBColumn primaryKey = result.getPrimaryKey();
        assertNotNull("查询结果应识别主键", primaryKey);
        assertEquals("id", primaryKey.getName());

        // 数组/对象值写入与回读
        List<CrateDBColumn> columns = client.selectColumns(new DBColumnSelectParam(null, SCHEMA, tableName));
        CrateDBRecord record = new CrateDBRecord(new ArrayList<>(columns));
        record.putValue("id", 3);
        record.putValue("tags", "['x', 'y']");
        record.putValue("meta", "{k = 'z'}");
        record.putValue("amount", new BigDecimal("9.99"));
        record.putValue("flag", false);
        CrateDBRecordPrimaryKey key = new CrateDBRecordPrimaryKey();
        key.init(columns.stream().filter(c -> "id".equalsIgnoreCase(c.getName())).findFirst().orElseThrow(), record);
        DBRecordInsertParam<CrateDBRecordPrimaryKey> insert = new DBRecordInsertParam<>(null, SCHEMA);
        insert.setTableName(tableName);
        insert.setRecord(record.getRecordData());
        insert.setPrimaryKey(key);
        assertEquals(1L, client.insertRecord(insert));
        assertEquals(3L, client.selectRecordCount(new DBRecordSelectParam<>(null, SCHEMA, tableName)));

        // 查询结果直接更新记录
        CrateDBRecord row = result.getRecords().stream().filter(r -> "1".equals(String.valueOf(r.getValue("id")))).findFirst().orElseThrow();
        CrateDBRecordProperty amountProperty = row.putValue("amount", new BigDecimal("100.50"));
        amountProperty.setChanged(true);
        DBRecordData changed = row.getChangedRecordData();
        assertFalse(changed.isEmpty());
        CrateDBRecordPrimaryKey rowKey = (CrateDBRecordPrimaryKey) ShellRecordTargets.createKey(primaryKey, row);
        DBRecordUpdateParam<CrateDBRecordPrimaryKey> update = new DBRecordUpdateParam<>(null, SCHEMA);
        update.setTableName(tableName);
        update.setPrimaryKey(rowKey);
        update.setUpdateRecord(changed);
        long updated = client.updateRecord(update);
        assertEquals(1L, updated);
        assertEquals("100.50", client.queryString(null, SCHEMA,
                "SELECT amount FROM \"" + SCHEMA + "\".\"" + tableName + "\" WHERE id = 1"));

        // EXPLAIN 与事务回滚
        assertTrue(client.explainSql(null, SCHEMA, "SELECT * FROM \"" + SCHEMA + "\".\"" + tableName + "\"").isSuccess());
        client.executeSqlSimple(null, SCHEMA, "BEGIN; INSERT INTO \"" + SCHEMA + "\".\"" + tableName
                + "\" (id) VALUES (99); ROLLBACK;");
        assertEquals(3L, client.selectRecordCount(new DBRecordSelectParam<>(null, SCHEMA, tableName)));

        // 终端补全索引可激活
        ShellCrateDBQueryUtil.refreshIndex(client);
        assertNotNull(ShellCrateDBQueryUtil.index(client.getShellConnect().getId()));
    }

    @Test
    public void updateTemporalRecordValues() {
        String tableName = "it_temporal_update";
        client.executeSqlSimple(null, SCHEMA, "DROP TABLE IF EXISTS \"" + SCHEMA + "\".\"" + tableName + "\"");
        client.executeSqlSimple(null, SCHEMA, "CREATE TABLE \"" + SCHEMA + "\".\"" + tableName
                + "\" (id INTEGER PRIMARY KEY, ts TIMESTAMP WITH TIME ZONE, tsl TIMESTAMP WITHOUT TIME ZONE, d DATE)");
        client.executeSqlSimple(null, SCHEMA, "INSERT INTO \"" + SCHEMA + "\".\"" + tableName
                + "\" (id, ts, tsl, d) VALUES (1, '2026-08-01T12:00:00+08:00', '2026-08-01 12:00:00', '2026-08-01')");
        List<CrateDBColumn> columns = client.selectColumns(new DBColumnSelectParam(null, SCHEMA, tableName));
        CrateDBRecord record = new CrateDBRecord(new ArrayList<>(columns));
        record.putValue("id", 1);
        CrateDBRecordPrimaryKey key = new CrateDBRecordPrimaryKey();
        key.init(columns.stream().filter(c -> "id".equalsIgnoreCase(c.getName())).findFirst().orElseThrow(), record);
        ZoneId zone = ZoneId.systemDefault();
        DBRecordData changed = new DBRecordData();
        changed.put(temporalColumn(columns, "ts"), Date.from(LocalDateTime.of(2026, 8, 2, 9, 30).atZone(zone).toInstant()));
        changed.put(temporalColumn(columns, "tsl"), Date.from(LocalDateTime.of(2026, 8, 2, 10, 45).atZone(zone).toInstant()));
        changed.put(temporalColumn(columns, "d"), Date.from(LocalDateTime.of(2026, 8, 3, 8, 0).atZone(zone).toInstant()));
        DBRecordUpdateParam<CrateDBRecordPrimaryKey> update = new DBRecordUpdateParam<>(null, SCHEMA);
        update.setTableName(tableName);
        update.setPrimaryKey(key);
        update.setUpdateRecord(changed);
        assertEquals(1L, client.updateRecord(update));

        DBRecordSelectParam<CrateDBColumn, CrateDBRecordPrimaryKey> select = new DBRecordSelectParam<>(null, SCHEMA);
        select.setTableName(tableName);
        select.setPrimaryKey(key);
        select.setColumns(columns);
        CrateDBRecord updated = client.selectRecord(select);
        assertEquals(LocalDateTime.of(2026, 8, 2, 9, 30), ((Timestamp) updated.getValue("ts")).toLocalDateTime());
        assertEquals(LocalDateTime.of(2026, 8, 2, 10, 45), ((Timestamp) updated.getValue("tsl")).toLocalDateTime());
        assertEquals("2026-08-03", String.valueOf(updated.getValue("d")).substring(0, 10));
    }

    @Test
    public void updateGeoPointRecordValue() {
        String tableName = "it_geo_point_update";
        client.executeSqlSimple(null, SCHEMA, "DROP TABLE IF EXISTS \"" + SCHEMA + "\".\"" + tableName + "\"");
        client.executeSqlSimple(null, SCHEMA, "CREATE TABLE \"" + SCHEMA + "\".\"" + tableName
                + "\" (id INTEGER PRIMARY KEY, pt GEO_POINT)");
        client.executeSqlSimple(null, SCHEMA, "INSERT INTO \"" + SCHEMA + "\".\"" + tableName
                + "\" (id, pt) VALUES (1, [1.0, 2.0])");
        List<CrateDBColumn> columns = client.selectColumns(new DBColumnSelectParam(null, SCHEMA, tableName));
        CrateDBRecord record = new CrateDBRecord(new ArrayList<>(columns));
        record.putValue("id", 1);
        CrateDBRecordPrimaryKey key = new CrateDBRecordPrimaryKey();
        key.init(temporalColumn(columns, "id"), record);
        DBRecordData changed = new DBRecordData();
        changed.put(temporalColumn(columns, "pt"), "(3.5, 4.5)");
        DBRecordUpdateParam<CrateDBRecordPrimaryKey> update = new DBRecordUpdateParam<>(null, SCHEMA);
        update.setTableName(tableName);
        update.setPrimaryKey(key);
        update.setUpdateRecord(changed);
        assertEquals(1L, client.updateRecord(update));

        DBRecordSelectParam<CrateDBColumn, CrateDBRecordPrimaryKey> select = new DBRecordSelectParam<>(null, SCHEMA);
        select.setTableName(tableName);
        select.setPrimaryKey(key);
        select.setColumns(columns);
        CrateDBRecord updated = client.selectRecord(select);
        assertEquals("(3.5,4.5)", String.valueOf(updated.getValue("pt")));
    }

    @Test
    public void updateGeoShapeRecordValue() {
        String tableName = "it_geo_shape_update";
        client.executeSqlSimple(null, SCHEMA, "DROP TABLE IF EXISTS \"" + SCHEMA + "\".\"" + tableName + "\"");
        client.executeSqlSimple(null, SCHEMA, "CREATE TABLE \"" + SCHEMA + "\".\"" + tableName
                + "\" (id INTEGER PRIMARY KEY, gs GEO_SHAPE)");
        client.executeSqlSimple(null, SCHEMA, "INSERT INTO \"" + SCHEMA + "\".\"" + tableName
                + "\" (id, gs) VALUES (1, {type = 'Point', coordinates = [1.0, 2.0]})");
        List<CrateDBColumn> columns = client.selectColumns(new DBColumnSelectParam(null, SCHEMA, tableName));
        CrateDBRecord record = new CrateDBRecord(new ArrayList<>(columns));
        record.putValue("id", 1);
        CrateDBRecordPrimaryKey key = new CrateDBRecordPrimaryKey();
        key.init(temporalColumn(columns, "id"), record);
        DBRecordData changed = new DBRecordData();
        changed.put(temporalColumn(columns, "gs"), "{\"type\": \"Point\", \"coordinates\": [3.0, 4.5]}");
        DBRecordUpdateParam<CrateDBRecordPrimaryKey> update = new DBRecordUpdateParam<>(null, SCHEMA);
        update.setTableName(tableName);
        update.setPrimaryKey(key);
        update.setUpdateRecord(changed);
        assertEquals(1L, client.updateRecord(update));

        DBRecordSelectParam<CrateDBColumn, CrateDBRecordPrimaryKey> select = new DBRecordSelectParam<>(null, SCHEMA);
        select.setTableName(tableName);
        select.setPrimaryKey(key);
        select.setColumns(columns);
        CrateDBRecord updated = client.selectRecord(select);
        String value = String.valueOf(updated.getValue("gs"));
        assertTrue("geo_shape 应更新为新的坐标: " + value, value.contains("3.0") && value.contains("4.5") && value.contains("Point"));

        // 查询结果列按驱动类型识别为 OBJECT(json)，同样需要按未知类型绑定 GeoJSON
        DBColumnBase queryColumn = new DBColumnBase(DBDialect.CRATEDB);
        queryColumn.setName("gs");
        queryColumn.setType("OBJECT");
        Map<String, Object> geo = new LinkedHashMap<>();
        geo.put("type", "Point");
        geo.put("coordinates", List.of(5.0, 6.0));
        DBRecordData queryChanged = new DBRecordData();
        queryChanged.put(queryColumn, geo);
        DBRecordUpdateParam<CrateDBRecordPrimaryKey> queryUpdate = new DBRecordUpdateParam<>(null, SCHEMA);
        queryUpdate.setTableName(tableName);
        queryUpdate.setPrimaryKey(key);
        queryUpdate.setUpdateRecord(queryChanged);
        assertEquals(1L, client.updateRecord(queryUpdate));
        updated = client.selectRecord(select);
        value = String.valueOf(updated.getValue("gs"));
        assertTrue("geo_shape 应更新为查询结果修改的坐标: " + value, value.contains("5.0") && value.contains("6.0"));
    }

    private static CrateDBColumn temporalColumn(List<CrateDBColumn> columns, String name) {
        return columns.stream().filter(c -> name.equalsIgnoreCase(c.getName())).findFirst().orElseThrow();
    }

    private static CrateDBColumn column(String name, String type) {
        CrateDBColumn column = new CrateDBColumn();
        column.setName(name);
        column.setType(type);
        return column;
    }
    private static String property(String property, String environment, String defaultValue) {
        return System.getProperty(property, System.getenv().getOrDefault(environment, defaultValue));
    }

    private static boolean isReachable(String host, int port) {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host, port), 1000);
            return true;
        } catch (Exception ex) {
            return false;
        }
    }
}
