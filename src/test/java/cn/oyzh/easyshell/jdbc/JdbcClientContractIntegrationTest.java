package cn.oyzh.easyshell.jdbc;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.jdbc.object.JdbcRecord;
import cn.oyzh.easyshell.jdbc.object.JdbcRecordPrimaryKey;
import cn.oyzh.easyshell.query.jdbc.ShellJdbcExecuteResult;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.foreignKey.DBForeignKey;
import cn.oyzh.fx.db.index.DBIndex;
import cn.oyzh.fx.db.param.DBColumnSelectParam;
import cn.oyzh.fx.db.param.DBForeignKeySelectParam;
import cn.oyzh.fx.db.param.DBFunctionSelectParam;
import cn.oyzh.fx.db.param.DBIndexSelectParam;
import cn.oyzh.fx.db.param.DBProcedureSelectParam;
import cn.oyzh.fx.db.param.DBRecordDeleteParam;
import cn.oyzh.fx.db.param.DBRecordInsertParam;
import cn.oyzh.fx.db.param.DBRecordSelectParam;
import cn.oyzh.fx.db.param.DBRecordUpdateParam;
import cn.oyzh.fx.db.param.DBTableSelectParam;
import cn.oyzh.fx.db.param.DBTriggerSelectParam;
import cn.oyzh.fx.db.param.DBViewSelectParam;
import cn.oyzh.fx.db.trigger.DBTrigger;
import cn.oyzh.easyshell.driver.ShellDriverItem;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.db.driver.JdbcDriver;
import cn.oyzh.fx.db.query.DBQueryResult;
import cn.oyzh.fx.db.query.DBQueryResults;
import cn.oyzh.fx.db.record.DBRecordData;
import cn.oyzh.fx.db.routine.DBFunction;
import cn.oyzh.fx.db.routine.DBProcedure;
import cn.oyzh.fx.db.table.DBTable;
import cn.oyzh.fx.db.view.DBView;
import org.junit.AfterClass;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;

import java.math.BigDecimal;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.List;
import java.util.Locale;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * 通用 JDBC 兼容模式客户端契约集成测试。
 *
 * <p>以 Docker 中的 MySQL 为被测驱动，验证 {@link ShellJdbcClient} 的纯 JDBC 能力：
 * 元数据浏览、SQL 执行、查询结果解析（含主键标记）、记录增删改查与 EXPLAIN。</p>
 *
 * @author oyzh
 * @since 2026-12-17
 */
public class JdbcClientContractIntegrationTest {

    private static final String HOST = property("mysql.host", "MYSQL_HOST", "127.0.0.1");

    private static final int PORT = Integer.parseInt(property("mysql.port", "MYSQL_PORT", "33306"));

    private static final String USER = property("mysql.user", "MYSQL_USER", "root");

    private static final String PASSWORD = property("mysql.password", "MYSQL_PASSWORD", "mysql@2026");

    private static final String DATABASE = "easyshell_jdbc_contract_it";

    private static ShellJdbcClient client;

    /**
     * 初始化测试环境
     *
     * @throws Throwable 异常
     */
    @BeforeClass
    public static void setUp() throws Throwable {
        Assume.assumeTrue("MySQL endpoint is not reachable", isReachable(HOST, PORT));
        ShellJdbcDriverContext.initialize();
        client = openClient();
        client.executeSqlSimple(null, null, "DROP DATABASE IF EXISTS `" + DATABASE + "`");
        client.executeSqlSimple(null, null, "CREATE DATABASE `" + DATABASE + "` CHARACTER SET utf8mb4");
    }

    /**
     * 清理测试环境
     */
    @AfterClass
    public static void tearDown() {
        try {
            if (client != null) {
                client.executeSqlSimple(null, null, "DROP DATABASE IF EXISTS `" + DATABASE + "`");
            }
        } catch (Exception ignored) {
        } finally {
            if (client != null) {
                client.close();
            }
        }
    }

    /**
     * 连接基础信息：产品、版本、引号与当前库。
     */
    @Test
    public void connectionInfo() {
        String product = client.selectProduct();
        assertNotNull(product);
        assertTrue(product, product.toLowerCase(Locale.ROOT).contains("mysql"));
        assertNotNull(client.selectVersion());
        assertTrue(client.isConnected());
        assertEquals("`", client.identifierQuote());
        assertEquals(DATABASE, client.currentCatalog());
        assertEquals("`jdbc_t`", client.quote("jdbc_t"));
        assertTrue(client.databaseNames().contains(DATABASE));
    }

    /**
     * 元数据浏览：表、视图、字段、主键。
     */
    @Test
    public void metadata() {
        String table = "jdbc_meta_t";
        String view = "jdbc_meta_v";
        client.executeSqlSimple(null, null, "DROP VIEW IF EXISTS `" + DATABASE + "`.`" + view + "`");
        client.executeSqlSimple(null, null, "DROP TABLE IF EXISTS `" + DATABASE + "`.`" + table + "`");
        client.executeSqlSimple(null, null, "CREATE TABLE `" + DATABASE + "`.`" + table + "` ("
                + "`id` int NOT NULL AUTO_INCREMENT, "
                + "`name` varchar(50) NOT NULL, "
                + "`amount` decimal(10,2), "
                + "PRIMARY KEY (`id`))");
        client.executeSqlSimple(null, null, "CREATE VIEW `" + DATABASE + "`.`" + view + "` AS SELECT `id`, `name` FROM `"
                + DATABASE + "`.`" + table + "`");

        List<DBTable> tables = client.selectTables(new DBTableSelectParam(DATABASE, null));
        assertTrue(tables.stream().anyMatch(item -> table.equalsIgnoreCase(item.getName())));
        DBTableSelectParam tableParam = new DBTableSelectParam(DATABASE, null);
        tableParam.setTableName(table);
        DBTable tableObject = client.selectTable(tableParam);
        assertNotNull(tableObject);
        assertEquals(table, tableObject.getName());
        assertEquals(DATABASE, tableObject.getDbName());

        List<DBColumn> columns = client.selectColumns(new DBColumnSelectParam(DATABASE, null, table));
        assertEquals(3, columns.size());
        DBColumn idColumn = column(columns, "id");
        assertNotNull(idColumn);
        assertTrue(idColumn.isPrimaryKey());
        assertTrue(idColumn.isAutoIncrement());
        DBColumn nameColumn = column(columns, "name");
        assertNotNull(nameColumn);
        assertEquals(50, nameColumn.getSize().intValue());
        assertFalse(nameColumn.isNullable());
        assertFalse(nameColumn.isPrimaryKey());
        assertEquals(List.of("id"), client.selectPrimaryKeys(tableObject));

        List<DBView> views = client.selectViews(new DBViewSelectParam(DATABASE, null, null));
        assertTrue(views.stream().anyMatch(item -> view.equalsIgnoreCase(item.getName())));
        DBView viewObject = client.selectView(new DBViewSelectParam(DATABASE, null, view));
        assertNotNull(viewObject);
        assertEquals(view, viewObject.getName());
        assertEquals(2, client.selectColumns(new DBColumnSelectParam(DATABASE, null, view)).size());
        List<? extends DBColumn> viewColumns = client.viewColumns(new DBColumnSelectParam(DATABASE, null, view));
        assertEquals(2, viewColumns.size());
        assertEquals(List.of("id", "name"), viewColumns.stream().map(DBColumn::getName).toList());

        // 表 DDL：完整查询与 showCreateTable 均可获取建表语句
        DBTableSelectParam fullTableParam = new DBTableSelectParam(DATABASE, null);
        fullTableParam.setTableName(table);
        fullTableParam.setFull(true);
        DBTable fullTable = client.selectTable(fullTableParam);
        assertNotNull(fullTable);
        assertNotNull(fullTable.getCreateDefinition());
        assertTrue(fullTable.getCreateDefinition(), fullTable.getCreateDefinition().contains("CREATE TABLE"));
        assertTrue(fullTable.getCreateDefinition(), fullTable.getCreateDefinition().contains(table));
        assertTrue(fullTable.getCreateDefinition(), fullTable.getCreateDefinition().contains("PRIMARY KEY"));
        assertEquals(fullTable.getCreateDefinition(), client.showCreateTable(tableObject));

        // 视图 DDL：定义文本与建视图语句
        DBViewSelectParam fullViewParam = new DBViewSelectParam(DATABASE, null, view);
        fullViewParam.setFull(true);
        DBView fullView = client.selectView(fullViewParam);
        assertNotNull(fullView);
        assertNotNull(fullView.getDefinition());
        assertTrue(fullView.getDefinition().toLowerCase(Locale.ROOT).contains("select"));
        assertNotNull(fullView.getCreateDefinition());
        assertTrue(fullView.getCreateDefinition().contains(view));
        assertEquals(fullView.getCreateDefinition(), client.showCreateView(viewObject));
    }

    /**
     * 表对象元数据：索引、外键、触发器。
     */
    @Test
    public void tableObjects() {
        String parent = "jdbc_meta_parent";
        String table = "jdbc_meta_obj";
        String index = "idx_jdbc_meta_obj_name";
        String foreignKey = "fk_jdbc_meta_obj_parent";
        String trigger = "trg_jdbc_meta_obj_bi";
        client.executeSqlSimple(null, null, "DROP TRIGGER IF EXISTS `" + DATABASE + "`.`" + trigger + "`");
        client.executeSqlSimple(null, null, "DROP TABLE IF EXISTS `" + DATABASE + "`.`" + table + "`");
        client.executeSqlSimple(null, null, "DROP TABLE IF EXISTS `" + DATABASE + "`.`" + parent + "`");
        client.executeSqlSimple(null, null, "CREATE TABLE `" + DATABASE + "`.`" + parent + "` ("
                + "`id` int NOT NULL, PRIMARY KEY (`id`))");
        client.executeSqlSimple(null, null, "CREATE TABLE `" + DATABASE + "`.`" + table + "` ("
                + "`id` int NOT NULL AUTO_INCREMENT, "
                + "`parent_id` int DEFAULT NULL, "
                + "`name` varchar(50) DEFAULT NULL, "
                + "PRIMARY KEY (`id`), "
                + "KEY `" + index + "` (`name`), "
                + "CONSTRAINT `" + foreignKey + "` FOREIGN KEY (`parent_id`) REFERENCES `" + parent + "` (`id`) "
                + "ON UPDATE CASCADE ON DELETE SET NULL)");
        client.executeSqlSimple(null, null, "CREATE TRIGGER `" + DATABASE + "`.`" + trigger + "` "
                + "BEFORE INSERT ON `" + DATABASE + "`.`" + table + "` FOR EACH ROW SET NEW.name = TRIM(NEW.name)");

        List<DBIndex> indexes = client.selectIndexes(client.indexesParam(DATABASE, null, table));
        assertTrue(indexes.stream().anyMatch(item -> index.equalsIgnoreCase(item.getName()) && !item.isUnique()));
        assertFalse(indexes.stream().anyMatch(item -> "PRIMARY".equalsIgnoreCase(item.getName())));
        DBIndex nameIndex = indexes.stream().filter(item -> index.equalsIgnoreCase(item.getName())).findFirst().orElse(null);
        assertNotNull(nameIndex);
        assertEquals(1, nameIndex.getColumns().size());
        assertEquals("name", nameIndex.getColumns().getFirst().getColumnName());
        String indexDefinition = client.selectIndexDefinition(nameIndex);
        assertNotNull(indexDefinition);
        assertTrue(indexDefinition, indexDefinition.startsWith("CREATE INDEX"));
        assertTrue(indexDefinition, indexDefinition.contains(index));
        assertTrue(indexDefinition, indexDefinition.contains("(`name`)"));
        assertTrue(indexDefinition, indexDefinition.contains(DATABASE) && indexDefinition.contains(table));

        List<DBForeignKey> foreignKeys = client.selectForeignKeys(new DBForeignKeySelectParam(DATABASE, null, table));
        assertEquals(1, foreignKeys.size());
        DBForeignKey foreignKeyObj = foreignKeys.getFirst();
        assertEquals(foreignKey, foreignKeyObj.getName());
        assertEquals(parent, foreignKeyObj.getReferencedTable());
        assertEquals(List.of("parent_id"), foreignKeyObj.getColumns());
        assertEquals(List.of("id"), foreignKeyObj.getReferencedColumns());
        assertEquals("CASCADE", foreignKeyObj.getUpdatePolicy());
        assertEquals("SET NULL", foreignKeyObj.getDeletePolicy());

        List<DBTrigger> triggers = client.selectTriggers(DBTriggerSelectParam.of(DATABASE, null, table));
        assertEquals(1, triggers.size());
        assertEquals(trigger, triggers.getFirst().getName());
        assertEquals("BEFORE INSERT", triggers.getFirst().getPolicy());
        assertTrue(triggers.getFirst().getDefinition().toUpperCase(Locale.ROOT).contains("TRIM"));
    }

    /**
     * 例程元数据：函数与过程按标准 SQL 分类，含定义回读与相互过滤。
     */
    @Test
    public void routines() {
        String function = "fn_jdbc_meta_add";
        String procedure = "sp_jdbc_meta_noop";
        client.executeSqlSimple(null, null, "DROP FUNCTION IF EXISTS `" + DATABASE + "`.`" + function + "`");
        client.executeSqlSimple(null, null, "DROP PROCEDURE IF EXISTS `" + DATABASE + "`.`" + procedure + "`");
        client.executeSqlSimple(null, null, "CREATE FUNCTION `" + DATABASE + "`.`" + function + "`(a int, b int) "
                + "RETURNS int DETERMINISTIC RETURN a + b");
        client.executeSqlSimple(null, null, "CREATE PROCEDURE `" + DATABASE + "`.`" + procedure + "`() "
                + "SET @jdbc_meta_noop = 1");

        List<DBFunction> functions = client.selectFunctions(new DBFunctionSelectParam(DATABASE, null, null));
        assertTrue(functions.stream().anyMatch(item -> function.equalsIgnoreCase(item.getName())));
        // MySQL 的 getFunctions 会混入过程，需按标准 SQL 分类过滤
        assertFalse(functions.stream().anyMatch(item -> procedure.equalsIgnoreCase(item.getName())));
        DBFunction functionObject = client.selectFunction(new DBFunctionSelectParam(DATABASE, null, function));
        assertNotNull(functionObject);
        assertEquals(function, functionObject.getName());
        assertNotNull(functionObject.getDefinition());
        assertTrue(functionObject.getDefinition(), functionObject.getDefinition().contains("a + b"));

        List<DBProcedure> procedures = client.selectProcedures(new DBProcedureSelectParam(DATABASE, null, null));
        assertTrue(procedures.stream().anyMatch(item -> procedure.equalsIgnoreCase(item.getName())));
        // MySQL 的 getProcedures 会混入函数，需按标准 SQL 分类过滤
        assertFalse(procedures.stream().anyMatch(item -> function.equalsIgnoreCase(item.getName())));
        DBProcedure procedureObject = client.selectProcedure(new DBProcedureSelectParam(DATABASE, null, procedure));
        assertNotNull(procedureObject);
        assertEquals(procedure, procedureObject.getName());
        assertNotNull(procedureObject.getDefinition());
        assertTrue(procedureObject.getDefinition(), procedureObject.getDefinition().contains("jdbc_meta_noop"));
    }

    /**
     * SQL 执行：多语句、更新计数、查询结果与错误处理。
     */
    @Test
    public void sqlExecution() {
        String table = "jdbc_sql_t";
        client.executeSqlSimple(null, null, "DROP TABLE IF EXISTS `" + DATABASE + "`.`" + table + "`");
        client.executeSqlSimple(null, null, "CREATE TABLE `" + DATABASE + "`.`" + table + "` ("
                + "`id` int NOT NULL AUTO_INCREMENT, "
                + "`name` varchar(50), "
                + "`amount` decimal(10,2), "
                + "PRIMARY KEY (`id`))");
        String qualified = "`" + DATABASE + "`.`" + table + "`";
        DBQueryResults<? extends DBQueryResult> results = client.executeSql(DATABASE, null,
                "INSERT INTO " + qualified + " (`name`, `amount`) VALUES ('a', 1.50);"
                        + "INSERT INTO " + qualified + " (`name`, `amount`) VALUES ('b', 2.75);"
                        + "SELECT `id`, `name`, `amount` FROM " + qualified + " ORDER BY `id`");
        assertTrue(results.getErrMsg(), results.isSuccess());
        List<? extends DBQueryResult> list = results.getResults();
        assertEquals(3, list.size());
        assertEquals(1L, ((ShellJdbcExecuteResult) list.get(0)).getUpdateCount());
        assertEquals(1L, ((ShellJdbcExecuteResult) list.get(1)).getUpdateCount());
        ShellJdbcExecuteResult query = (ShellJdbcExecuteResult) list.get(2);
        assertTrue(query.isSuccess());
        assertEquals(3, query.getColumns().size());
        assertEquals(2, query.getRecords().size());
        // 查询结果应能从元数据恢复主键（编辑结果集依赖它生成 UPDATE/DELETE）
        assertNotNull(query.getPrimaryKey());
        assertEquals("id", query.getPrimaryKey().getName());
        JdbcRecord first = query.getRecords().getFirst();
        assertEquals("a", first.getValue("name"));
        assertEquals(0, new BigDecimal("1.50").compareTo(new BigDecimal(String.valueOf(first.getValue("amount")))));

        // 单语句执行
        ShellJdbcExecuteResult single = client.executeSingleSql(DATABASE, null, "SELECT COUNT(*) AS c FROM " + qualified);
        assertNotNull(single);
        assertTrue(single.isSuccess());
        assertEquals(1, single.getRecords().size());

        // 失败语句：返回失败信息而非抛出
        DBQueryResults<? extends DBQueryResult> failed = client.executeSql(DATABASE, null,
                "SELECT * FROM `" + DATABASE + "`.`jdbc_not_exists_tbl`");
        assertFalse(failed.isSuccess());
        assertNotNull(failed.getErrMsg());

        // EXPLAIN
        DBQueryResults<ShellJdbcExecuteResult> explained = client.explainSql(DATABASE, null,
                "SELECT * FROM " + qualified);
        assertTrue(explained.getErrMsg(), explained.isSuccess());
        assertFalse(explained.getResults().isEmpty());
        assertFalse(explained.getResults().getFirst().getRecords().isEmpty());
    }

    /**
     * 记录增删改查。
     */
    @Test
    public void recordCrud() {
        String table = "jdbc_crud_t";
        client.executeSqlSimple(null, null, "DROP TABLE IF EXISTS `" + DATABASE + "`.`" + table + "`");
        client.executeSqlSimple(null, null, "CREATE TABLE `" + DATABASE + "`.`" + table + "` ("
                + "`id` int NOT NULL AUTO_INCREMENT, "
                + "`name` varchar(50), "
                + "`amount` decimal(10,2), "
                + "PRIMARY KEY (`id`))");
        List<DBColumn> columns = client.selectColumns(new DBColumnSelectParam(DATABASE, null, table));
        DBColumn idColumn = column(columns, "id");
        DBColumn nameColumn = column(columns, "name");

        DBRecordSelectParam<DBColumn, JdbcRecordPrimaryKey> selectParam = new DBRecordSelectParam<>(DATABASE, null, table);
        selectParam.columns(columns);
        assertEquals(0L, client.selectRecordCount(selectParam));

        // 插入
        JdbcRecord draft = new JdbcRecord(columns);
        draft.putValue("name", "alice");
        draft.putValue("amount", new BigDecimal("12.34"));
        DBRecordInsertParam<JdbcRecordPrimaryKey> insertParam = new DBRecordInsertParam<>(DATABASE, null);
        insertParam.setTableName(table);
        insertParam.setRecord(draft.getRecordData());
        assertEquals(1L, client.insertRecord(insertParam));

        assertEquals(1L, client.selectRecordCount(selectParam));
        List<JdbcRecord> records = client.selectRecords(selectParam);
        assertEquals(1, records.size());
        JdbcRecord inserted = records.getFirst();
        assertEquals("alice", inserted.getValue("name"));
        assertEquals(0, new BigDecimal("12.34").compareTo(new BigDecimal(String.valueOf(inserted.getValue("amount")))));
        Object idValue = inserted.getValue("id");
        assertNotNull(idValue);
        assertTrue(idValue instanceof Number);
        assertEquals(0, new BigDecimal(idValue.toString()).compareTo(BigDecimal.ONE));

        // 按主键查询单条
        JdbcRecordPrimaryKey key = new JdbcRecordPrimaryKey();
        key.setColumn(idColumn);
        key.setColumnName("id");
        key.setData(idValue);
        key.setOriginalData(idValue);
        DBRecordSelectParam<DBColumn, JdbcRecordPrimaryKey> oneParam = new DBRecordSelectParam<>(DATABASE, null, table);
        oneParam.columns(columns);
        oneParam.setPrimaryKey(key);
        JdbcRecord one = client.selectRecord(oneParam);
        assertNotNull(one);
        assertEquals("alice", one.getValue("name"));

        // 更新
        DBRecordData updateData = new DBRecordData();
        updateData.put(nameColumn, "bob");
        DBRecordUpdateParam<JdbcRecordPrimaryKey> updateParam = new DBRecordUpdateParam<>(DATABASE, null);
        updateParam.setTableName(table);
        updateParam.setPrimaryKey(key);
        updateParam.setUpdateRecord(updateData);
        assertEquals(1L, client.updateRecord(updateParam));
        JdbcRecord updated = client.selectRecord(oneParam);
        assertNotNull(updated);
        assertEquals("bob", updated.getValue("name"));

        // 删除
        DBRecordDeleteParam<JdbcRecordPrimaryKey> deleteParam = new DBRecordDeleteParam<>(DATABASE, null);
        deleteParam.setTableName(table);
        deleteParam.setPrimaryKey(key);
        assertEquals(1L, client.deleteRecord(deleteParam));
        assertEquals(0L, client.selectRecordCount(selectParam));
        assertNull(client.selectRecord(oneParam));
    }

/**
     * 驱动清单中的通用 JDBC 模板与 URL 推断。
     */
    @Test
    public void driverTemplates() {
        List<JdbcDriver> templates = ShellJdbcHelper.templates();
        // openGauss、OceanBase、Kingbase、TiDB 均已升级为专用协议标准驱动，不再作为通用 JDBC 兼容模板出现
        JdbcDriver kingbase = ShellJdbcDriverContext.MANAGER.list().stream()
                .filter(driver -> "kingbase8-jdbc".equals(driver.getId())).findFirst().orElse(null);
        assertNotNull(kingbase);
        assertTrue(kingbase.hasTag(ShellJdbcHelper.TAG_STANDARD));
        assertFalse(kingbase.hasTag(ShellJdbcHelper.TAG_COMPAT));
        assertEquals("KINGBASE", kingbase.getType());
        assertFalse(templates.stream().anyMatch(driver -> "kingbase8-jdbc".equals(driver.getId())));
        assertFalse(templates.stream().anyMatch(driver -> "opengauss-jdbc".equals(driver.getId())));
        JdbcDriver opengauss = ShellJdbcDriverContext.MANAGER.list().stream()
                .filter(driver -> "opengauss-jdbc".equals(driver.getId())).findFirst().orElse(null);
        assertNotNull(opengauss);
        assertTrue(opengauss.hasTag(ShellJdbcHelper.TAG_STANDARD));
        assertFalse(opengauss.hasTag(ShellJdbcHelper.TAG_COMPAT));
        assertEquals("OPENGAUSS", opengauss.getType());
        assertFalse(templates.stream().anyMatch(driver -> "oceanbase-jdbc".equals(driver.getId())));
        JdbcDriver oceanbase = ShellJdbcDriverContext.MANAGER.list().stream()
                .filter(driver -> "oceanbase-jdbc".equals(driver.getId())).findFirst().orElse(null);
        assertNotNull(oceanbase);
        assertTrue(oceanbase.hasTag(ShellJdbcHelper.TAG_STANDARD));
        assertFalse(oceanbase.hasTag(ShellJdbcHelper.TAG_COMPAT));
        assertEquals("OCEANBASE", oceanbase.getType());
        JdbcDriver tidb = ShellJdbcDriverContext.MANAGER.list().stream()
                .filter(driver -> "tidb-jdbc".equals(driver.getId())).findFirst().orElse(null);
        assertNotNull(tidb);
        assertTrue(tidb.hasTag(ShellJdbcHelper.TAG_STANDARD));
        assertFalse(tidb.hasTag(ShellJdbcHelper.TAG_COMPAT));
        assertEquals("TIDB", tidb.getType());
        assertFalse(templates.stream().anyMatch(driver -> "tidb-jdbc".equals(driver.getId())));
        JdbcDriver dolt = ShellJdbcDriverContext.MANAGER.list().stream()
                .filter(driver -> "dolt-jdbc".equals(driver.getId())).findFirst().orElse(null);
        assertNotNull(dolt);
        assertTrue(dolt.hasTag(ShellJdbcHelper.TAG_STANDARD));
        assertFalse(dolt.hasTag(ShellJdbcHelper.TAG_COMPAT));
        assertEquals("DOLT", dolt.getType());
        assertFalse(templates.stream().anyMatch(driver -> "dolt-jdbc".equals(driver.getId())));
        // ClickHouse 已升级为专用协议标准驱动，不再作为通用 JDBC 兼容模板出现
        JdbcDriver clickhouse = ShellJdbcDriverContext.MANAGER.list().stream()
                .filter(driver -> "clickhouse-jdbc".equals(driver.getId())).findFirst().orElse(null);
        assertNotNull(clickhouse);
        assertTrue(clickhouse.hasTag(ShellJdbcHelper.TAG_STANDARD));
        assertFalse(clickhouse.hasTag(ShellJdbcHelper.TAG_COMPAT));
        assertEquals("CLICKHOUSE", clickhouse.getType());
        assertFalse(templates.stream().anyMatch(driver -> "clickhouse-jdbc".equals(driver.getId())));
        String url = ShellJdbcHelper.templateUrl(clickhouse);
        assertEquals("jdbc:clickhouse://127.0.0.1:8123/database?compress=0", url);
        assertTrue(ShellJdbcDriverContext.MANAGER.matchDrivers(url).stream()
                .anyMatch(driver -> "clickhouse-jdbc".equals(driver.getId())));
        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.JDBC);
        ShellJdbcHelper.setUrl(connect, url);
        ShellJdbcConnConfig config = ShellJdbcHelper.connConfig(connect);
        assertEquals("clickhouse-jdbc", config.getDriverId());
        // MySQL URL 走通用 JDBC 模式时按 URL 推断出已安装的 MySQL 驱动
        ShellConnect mysqlConnect = new ShellConnect();
        mysqlConnect.setType(ShellPrototype.JDBC);
        ShellJdbcHelper.setUrl(mysqlConnect, "jdbc:mysql://127.0.0.1:33306/test");
        assertEquals("mysql-6-or-later", ShellJdbcHelper.connConfig(mysqlConnect).getDriverId());
        // 兼容只是驱动声明上的标签：协议标签固定 jdbc，附加标签走 i18n 显示
        assertEquals(List.of(ShellJdbcHelper.TAG_STANDARD), clickhouse.getTags());
        assertEquals(List.of("jdbc", ShellJdbcHelper.TAG_STANDARD),
                ShellDriverItem.ofJdbcGroup(List.of(clickhouse)).getTagIds());
        assertEquals(List.of("jdbc", ShellI18nHelper.driverTag(ShellJdbcHelper.TAG_STANDARD)),
                ShellDriverItem.ofJdbcGroup(List.of(clickhouse)).getTags());
        // 标准驱动带 standard 标签，显示为 jdbc + 标准
        JdbcDriver mysqlLine = ShellJdbcDriverContext.MANAGER.list().stream()
                .filter(driver -> "mysql-6-or-later".equals(driver.getId())).findFirst().orElse(null);
        assertNotNull(mysqlLine);
        assertEquals(List.of(ShellJdbcHelper.TAG_STANDARD), mysqlLine.getTags());
        assertEquals(List.of("jdbc", ShellJdbcHelper.TAG_STANDARD),
                ShellDriverItem.ofJdbcGroup(List.of(mysqlLine)).getTagIds());
        assertEquals(List.of("jdbc", ShellI18nHelper.driverTag(ShellJdbcHelper.TAG_STANDARD)),
                ShellDriverItem.ofJdbcGroup(List.of(mysqlLine)).getTags());
        // 兼容标签是数据而非类型：type 已经是数据库自身类型，去掉标签即标准驱动
        assertEquals("KINGBASE", kingbase.getType());
    }

    /**
     * 标准 JDBC 作用域层级：库（catalog）→ 模式（schema）→ 表/视图。
     * <p>MySQL 只有库层级（schema 为空），验证能力探测与按库切换元数据/SQL 作用域。</p>
     */
    @Test
    public void hierarchyScope() {
        // MySQL 有 catalog（库）层级，没有独立 schema 层级
        assertTrue(client.supportCatalogs());
        assertFalse(client.supportSchemas());
        assertTrue(client.selectDatabases().stream().anyMatch(item -> DATABASE.equals(item.getName())));
        assertTrue(client.selectSchemas(DATABASE).isEmpty());

        // 按库切换作用域：另一个库中的表元数据与 SQL 执行都应落在目标库
        String otherDatabase = DATABASE + "_other";
        String otherTable = "jdbc_other_t";
        client.executeSqlSimple(null, null, "DROP DATABASE IF EXISTS `" + otherDatabase + "`");
        client.executeSqlSimple(null, null, "CREATE DATABASE `" + otherDatabase + "`");
        try {
            client.executeSqlSimple(otherDatabase, null, "CREATE TABLE `" + otherTable + "` ("
                    + "`id` int NOT NULL AUTO_INCREMENT, `name` varchar(50), PRIMARY KEY (`id`))");
            assertTrue(client.selectTables(new DBTableSelectParam(otherDatabase, null)).stream()
                    .anyMatch(item -> otherTable.equalsIgnoreCase(item.getName())));
            List<DBColumn> otherColumns = client.selectColumns(new DBColumnSelectParam(otherDatabase, null, otherTable));
            assertEquals(2, otherColumns.size());
            client.executeSqlSimple(otherDatabase, null, "INSERT INTO `" + otherTable + "` (`name`) VALUES ('other')");
            ShellJdbcExecuteResult result = client.executeSingleSql(otherDatabase, null,
                    "SELECT `name` FROM `" + otherTable + "`");
            assertNotNull(result);
            assertEquals(1, result.getRecords().size());
            assertEquals("other", result.getRecords().getFirst().getValue("name"));
        } finally {
            client.executeSqlSimple(null, null, "DROP DATABASE IF EXISTS `" + otherDatabase + "`");
        }
    }

    /**
     * JDBC URL 按库替换。
     */
    @Test
    public void urlWithDatabase() {
        assertEquals("jdbc:mysql://127.0.0.1:33306/db2?useSSL=false",
                ShellJdbcHelper.urlWithDatabase("jdbc:mysql://127.0.0.1:33306/db1?useSSL=false", "db2"));
        assertEquals("jdbc:postgresql://127.0.0.1:5432/test",
                ShellJdbcHelper.urlWithDatabase("jdbc:postgresql://127.0.0.1:5432/postgres", "test"));
        assertEquals("jdbc:sqlserver://127.0.0.1:1433;databaseName=demo;encrypt=false",
                ShellJdbcHelper.urlWithDatabase("jdbc:sqlserver://127.0.0.1:1433;databaseName=master;encrypt=false", "demo"));
        assertEquals("jdbc:h2:mem:test", ShellJdbcHelper.urlWithDatabase("jdbc:h2:mem:test", "other"));
        // 无库名驱动（SQLite 等）展示兜底走 i18n
        String defaultDatabase = ShellI18nHelper.jdbcDefaultDatabase();
        assertTrue(defaultDatabase != null && !defaultDatabase.isBlank());
        assertEquals(defaultDatabase, ShellJdbcHelper.displayDatabase(null));
        assertEquals(defaultDatabase, ShellJdbcHelper.displayDatabase(" "));
        assertEquals("demo", ShellJdbcHelper.displayDatabase("demo"));
    }

    /**
     * 获取指定名称的字段
     *
     * @param columns 字段列表
     * @param name    名称
     * @return 字段
     */
    private static DBColumn column(List<DBColumn> columns, String name) {
        for (DBColumn column : columns) {
            if (name.equalsIgnoreCase(column.getName())) {
                return column;
            }
        }
        return null;
    }

    /**
     * 打开通用 JDBC 客户端
     *
     * @return 客户端
     * @throws Throwable 异常
     */
    private static ShellJdbcClient openClient() throws Throwable {
        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.JDBC);
        connect.setName("jdbc-it");
        connect.setUser(USER);
        connect.setPassword(PASSWORD);
        connect.setSSLMode(false);
        connect.setConnectTimeOut(5);
        connect.setDatabase(DATABASE);
        ShellJdbcHelper.setUrl(connect, "jdbc:mysql://" + HOST + ":" + PORT
                + "/?useSSL=false&allowPublicKeyRetrieval=true&characterEncoding=utf8");
        ShellJdbcClient shellClient = new ShellJdbcClient(connect);
        shellClient.start(10000);
        assertTrue(shellClient.isConnected());
        return shellClient;
    }

    /**
     * 获取属性
     *
     * @param property     属性
     * @param environment  参数
     * @param defaultValue 默认值值
     * @return 结果字符串
     */
    private static String property(String property, String environment, String defaultValue) {
        return System.getProperty(property, System.getenv().getOrDefault(environment, defaultValue));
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
