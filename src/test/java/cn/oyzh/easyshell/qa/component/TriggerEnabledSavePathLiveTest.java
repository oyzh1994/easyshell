package cn.oyzh.easyshell.qa.component;

import cn.oyzh.easyshell.dameng.ShellDamengClient;
import cn.oyzh.easyshell.dameng.object.DamengTable;
import cn.oyzh.easyshell.db.ShellDBModelUtil;
import cn.oyzh.easyshell.db.trigger.ShellDBTrigger;
import cn.oyzh.easyshell.db.trigger.ShellTriggerHelper;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.internal.ShellBaseClient;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.oracle.ShellOracleClient;
import cn.oyzh.easyshell.oracle.object.OracleTable;
import cn.oyzh.easyshell.kingbase.ShellKingbaseClient;
import cn.oyzh.easyshell.kingbase.object.KingbaseTable;
import cn.oyzh.easyshell.postgresql.ShellPostgresqlClient;
import cn.oyzh.easyshell.postgresql.object.PostgresqlTable;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.easyshell.qa.QaDefaults;
import cn.oyzh.easyshell.qa.record.SimpleLiveDbDriver;
import cn.oyzh.easyshell.sqlserver.ShellSqlServerClient;
import cn.oyzh.easyshell.sqlserver.object.SqlServerTable;
import cn.oyzh.easyshell.util.dameng.ShellDamengColumnUtil;
import cn.oyzh.easyshell.util.db2.ShellDb2ColumnUtil;
import cn.oyzh.easyshell.util.oracle.ShellOracleColumnUtil;
import cn.oyzh.easyshell.util.sqlserver.ShellSqlServerColumnUtil;
import cn.oyzh.fx.db.DBClient;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.check.DBChecks;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.foreignKey.DBForeignKeys;
import cn.oyzh.fx.db.index.DBIndexs;
import cn.oyzh.fx.db.param.DBTableAlertParam;
import cn.oyzh.fx.db.param.DBTriggerSelectParam;
import cn.oyzh.fx.db.table.DBTable;
import cn.oyzh.fx.db.trigger.DBTrigger;
import cn.oyzh.fx.db.trigger.DBTriggers;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;

import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.function.Function;
import java.util.function.IntFunction;
import java.util.function.Supplier;

import static cn.oyzh.easyshell.qa.component.ComponentTestSupport.scalar;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * 触发器启用状态在表设计保存链路（{@code client.alertTable}）上的真机测试。
 *
 * <p>与只验证单个启停 SQL 的矩阵测试互补，本测试通过产品真实的表修改接口执行
 * 生成器产出的完整批次 SQL，覆盖：</p>
 * <ul>
 *     <li>仅切换启用状态：只执行启停语句，不删除重建触发器；</li>
 *     <li>禁用状态下修改触发器定义：重建后保持禁用，重新启用后使用新定义；</li>
 *     <li>禁用状态下重命名触发器：新名保持禁用，旧名被删除，启用后正常执行；</li>
 *     <li>删除禁用触发器：只删除不重建；</li>
 *     <li>新增初始禁用的触发器：创建后追加禁用语句，启用后正常执行。</li>
 * </ul>
 *
 * @author oyzh
 * @since 2026-12-17
 */
public class TriggerEnabledSavePathLiveTest {

    @BeforeClass
    public static void setUp() throws Throwable {
        JavaFxToolkitSupport.ensureStarted();
        ShellJdbcDriverContext.initialize();
        ShellSqlServerColumnUtil.init();
        ShellDb2ColumnUtil.init();
        ShellDamengColumnUtil.init();
        ShellOracleColumnUtil.init();
    }

    @Test
    public void oracleAlertPathLive() throws Throwable {
        Endpoint ep = endpoint("ORACLE", "127.0.0.1", 31521, "SYSTEM", "FREEPDB1");
        Assume.assumeTrue("Oracle endpoint is not reachable", isReachable(ep.host, ep.port));
        String schema = "SYSTEM";
        String table = "EASTRG_SAVE_BASE";
        String audit = "EASTRG_SAVE_AUDIT";
        String trigger = "EASTRG_SAVE_TRG";
        ShellOracleClient client = null;
        try {
            client = open(ep, ShellPrototype.ORACLE, ShellOracleClient::new);
            dropQuietly(client, ep.database, schema, "DROP TRIGGER \"" + schema + "\".\"" + trigger + "\"");
            dropQuietly(client, ep.database, schema, "DROP TRIGGER \"" + schema + "\".\"" + trigger + "_REN\"");
            dropQuietly(client, ep.database, schema, "DROP TRIGGER \"" + schema + "\".\"" + trigger + "_NEW\"");
            dropQuietly(client, ep.database, schema, "DROP TABLE \"" + schema + "\".\"" + audit + "\" PURGE");
            dropQuietly(client, ep.database, schema, "DROP TABLE \"" + schema + "\".\"" + table + "\" PURGE");

            Lane lane = new Lane();
            lane.id = "oracle";
            lane.dialect = DBDialect.ORACLE;
            lane.database = ep.database;
            lane.schema = schema;
            lane.table = table;
            lane.audit = audit;
            lane.trigger = trigger;
            lane.quote = "\"";
            lane.tableFactory = OracleTable::new;
            lane.prepareSql = List.of();
            lane.createTableSql = "CREATE TABLE \"" + schema + "\".\"" + table + "\" ("
                    + "\"ID\" INT NOT NULL PRIMARY KEY, \"NAME\" VARCHAR(60))";
            lane.createAuditSql = "CREATE TABLE \"" + schema + "\".\"" + audit + "\" (\"V\" VARCHAR(60))";
            lane.createTriggerSql = "CREATE OR REPLACE TRIGGER \"" + schema + "\".\"" + trigger
                    + "\" AFTER INSERT ON \"" + schema + "\".\"" + table + "\" FOR EACH ROW BEGIN INSERT INTO \""
                    + schema + "\".\"" + audit + "\" (\"V\") VALUES ('x'); END;";
            lane.insertSql = id -> "INSERT INTO \"" + schema + "\".\"" + table + "\" (\"ID\", \"NAME\") VALUES ("
                    + id + ", 'row" + id + "')";
            lane.countSql = "SELECT COUNT(*) AS \"V\" FROM \"" + schema + "\".\"" + audit + "\"";
            lane.markerSql = marker -> "SELECT COUNT(*) AS \"V\" FROM \"" + schema + "\".\"" + audit
                    + "\" WHERE \"V\" = '" + marker + "'";
            runSavePath(lane, client);
        } finally {
            if (client != null) {
                dropQuietly(client, ep.database, schema, "DROP TRIGGER \"" + schema + "\".\"" + trigger + "\"");
                dropQuietly(client, ep.database, schema, "DROP TRIGGER \"" + schema + "\".\"" + trigger + "_REN\"");
                dropQuietly(client, ep.database, schema, "DROP TRIGGER \"" + schema + "\".\"" + trigger + "_NEW\"");
                dropQuietly(client, ep.database, schema, "DROP TABLE \"" + schema + "\".\"" + audit + "\" PURGE");
                dropQuietly(client, ep.database, schema, "DROP TABLE \"" + schema + "\".\"" + table + "\" PURGE");
                closeQuietly(client);
            }
        }
    }

    @Test
    public void damengAlertPathLive() throws Throwable {
        Endpoint ep = endpoint("DAMENG", "127.0.0.1", 15237, "SYSDBA", null);
        Assume.assumeTrue("达梦 endpoint is not reachable", isReachable(ep.host, ep.port));
        String schema = "EASYSHELL_TRG_SAVE_LIVE";
        String table = "BASE_TRG";
        String audit = "AUDIT_TRG";
        String trigger = "TRG_SAVE";
        ShellDamengClient client = null;
        try {
            client = open(ep, ShellPrototype.DAMENG, ShellDamengClient::new);
            dropQuietly(client, null, null, "DROP SCHEMA IF EXISTS \"" + schema + "\" CASCADE");
            client.executeSqlSimple(null, null, "CREATE SCHEMA \"" + schema + "\"");

            Lane lane = new Lane();
            lane.id = "dameng";
            lane.dialect = DBDialect.DAMENG;
            lane.database = null;
            lane.schema = schema;
            lane.table = table;
            lane.audit = audit;
            lane.trigger = trigger;
            lane.quote = "\"";
            lane.tableFactory = DamengTable::new;
            lane.prepareSql = List.of();
            lane.createTableSql = "CREATE TABLE \"" + schema + "\".\"" + table + "\" ("
                    + "\"ID\" INT NOT NULL PRIMARY KEY, \"NAME\" VARCHAR(60))";
            lane.createAuditSql = "CREATE TABLE \"" + schema + "\".\"" + audit + "\" (\"V\" VARCHAR(60))";
            lane.createTriggerSql = "CREATE TRIGGER \"" + schema + "\".\"" + trigger + "\" AFTER INSERT ON \""
                    + schema + "\".\"" + table + "\" FOR EACH ROW BEGIN INSERT INTO \"" + schema + "\".\""
                    + audit + "\" (\"V\") VALUES ('x'); END;";
            lane.insertSql = id -> "INSERT INTO \"" + schema + "\".\"" + table + "\" (\"ID\", \"NAME\") VALUES ("
                    + id + ", 'row" + id + "')";
            lane.countSql = "SELECT COUNT(*) AS \"V\" FROM \"" + schema + "\".\"" + audit + "\"";
            lane.markerSql = marker -> "SELECT COUNT(*) AS \"V\" FROM \"" + schema + "\".\"" + audit
                    + "\" WHERE \"V\" = '" + marker + "'";
            runSavePath(lane, client);
        } finally {
            if (client != null) {
                dropQuietly(client, null, null, "DROP SCHEMA IF EXISTS \"" + schema + "\" CASCADE");
                closeQuietly(client);
            }
        }
    }

    @Test
    public void postgresqlAlertPathLive() throws Throwable {
        Endpoint ep = endpoint("PG", "127.0.0.1", 15432, "postgres", "postgres");
        Assume.assumeTrue("PostgreSQL endpoint is not reachable", isReachable(ep.host, ep.port));
        String schema = "easyshell_trg_save_live";
        String table = "base_trg";
        String audit = "audit_trg";
        String trigger = "trg_save";
        ShellPostgresqlClient client = null;
        try {
            client = open(ep, ShellPrototype.POSTGRESQL, ShellPostgresqlClient::new);
            dropQuietly(client, ep.database, null, "DROP SCHEMA IF EXISTS \"" + schema + "\" CASCADE");
            client.executeSqlSimple(ep.database, null, "CREATE SCHEMA \"" + schema + "\"");

            Lane lane = new Lane();
            lane.id = "postgresql";
            lane.dialect = DBDialect.POSTGRESQL;
            lane.database = ep.database;
            lane.schema = schema;
            lane.table = table;
            lane.audit = audit;
            lane.trigger = trigger;
            lane.quote = "\"";
            lane.tableFactory = PostgresqlTable::new;
            lane.prepareSql = List.of(
                    "CREATE FUNCTION \"" + schema + "\".\"trg_save_fn\"() RETURNS trigger AS $$ "
                            + "BEGIN INSERT INTO \"" + schema + "\".\"" + audit + "\" (\"v\") VALUES ('x'); "
                            + "RETURN NEW; END; $$ LANGUAGE plpgsql");
            lane.createTableSql = "CREATE TABLE \"" + schema + "\".\"" + table + "\" ("
                    + "\"id\" INT NOT NULL PRIMARY KEY, \"name\" VARCHAR(60))";
            lane.createAuditSql = "CREATE TABLE \"" + schema + "\".\"" + audit + "\" (\"v\" VARCHAR(60))";
            lane.createTriggerSql = "CREATE TRIGGER \"" + trigger + "\" AFTER INSERT ON \""
                    + schema + "\".\"" + table + "\" FOR EACH ROW EXECUTE FUNCTION \""
                    + schema + "\".\"" + trigger + "_fn\"()";
            lane.insertSql = id -> "INSERT INTO \"" + schema + "\".\"" + table + "\" (\"id\", \"name\") VALUES ("
                    + id + ", 'row" + id + "')";
            lane.countSql = "SELECT COUNT(*) AS \"V\" FROM \"" + schema + "\".\"" + audit + "\"";
            lane.markerSql = marker -> "SELECT COUNT(*) AS \"V\" FROM \"" + schema + "\".\"" + audit
                    + "\" WHERE \"v\" = '" + marker + "'";
            runSavePath(lane, client);
        } finally {
            if (client != null) {
                dropQuietly(client, ep.database, null, "DROP SCHEMA IF EXISTS \"" + schema + "\" CASCADE");
                closeQuietly(client);
            }
        }
    }

    @Test
    public void kingbaseAlertPathLive() throws Throwable {
        Endpoint ep = endpoint("KINGBASE", "127.0.0.1", 15433, "system", "kingbase");
        Assume.assumeTrue("Kingbase endpoint is not reachable", isReachable(ep.host, ep.port));
        String schema = "easyshell_trg_save_live";
        String table = "base_trg";
        String audit = "audit_trg";
        String trigger = "trg_save";
        ShellKingbaseClient client = null;
        try {
            client = open(ep, ShellPrototype.KINGBASE, ShellKingbaseClient::new);
            dropQuietly(client, ep.database, null, "DROP SCHEMA IF EXISTS \"" + schema + "\" CASCADE");
            client.executeSqlSimple(ep.database, null, "CREATE SCHEMA \"" + schema + "\"");

            Lane lane = new Lane();
            lane.id = "kingbase";
            lane.dialect = DBDialect.KINGBASE;
            lane.database = ep.database;
            lane.schema = schema;
            lane.table = table;
            lane.audit = audit;
            lane.trigger = trigger;
            lane.quote = "\"";
            lane.tableFactory = KingbaseTable::new;
            lane.prepareSql = List.of(
                    "CREATE FUNCTION \"" + schema + "\".\"trg_save_fn\"() RETURNS trigger AS $$ "
                            + "BEGIN INSERT INTO \"" + schema + "\".\"" + audit + "\" (\"v\") VALUES ('x'); "
                            + "RETURN NEW; END; $$ LANGUAGE plpgsql");
            lane.createTableSql = "CREATE TABLE \"" + schema + "\".\"" + table + "\" ("
                    + "\"id\" INT NOT NULL PRIMARY KEY, \"name\" VARCHAR(60))";
            lane.createAuditSql = "CREATE TABLE \"" + schema + "\".\"" + audit + "\" (\"v\" VARCHAR(60))";
            lane.createTriggerSql = "CREATE TRIGGER \"" + trigger + "\" AFTER INSERT ON \""
                    + schema + "\".\"" + table + "\" FOR EACH ROW EXECUTE FUNCTION \""
                    + schema + "\".\"" + trigger + "_fn\"()";
            lane.insertSql = id -> "INSERT INTO \"" + schema + "\".\"" + table + "\" (\"id\", \"name\") VALUES ("
                    + id + ", 'row" + id + "')";
            lane.countSql = "SELECT COUNT(*) AS \"V\" FROM \"" + schema + "\".\"" + audit + "\"";
            lane.markerSql = marker -> "SELECT COUNT(*) AS \"V\" FROM \"" + schema + "\".\"" + audit
                    + "\" WHERE \"v\" = '" + marker + "'";
            runSavePath(lane, client);
        } finally {
            if (client != null) {
                dropQuietly(client, ep.database, null, "DROP SCHEMA IF EXISTS \"" + schema + "\" CASCADE");
                closeQuietly(client);
            }
        }
    }

    @Test
    public void sqlServerAlertPathLive() throws Throwable {
        Endpoint ep = endpoint("SQLSERVER", "127.0.0.1", 14333, "sa", "master");
        Assume.assumeTrue("SQLServer endpoint is not reachable", isReachable(ep.host, ep.port));
        String schema = "easyshell_trg_save_live";
        String table = "base_trg";
        String audit = "audit_trg";
        String trigger = "trg_save";
        ShellSqlServerClient client = null;
        try {
            client = open(ep, ShellPrototype.SQLSERVER, ShellSqlServerClient::new);
            dropQuietly(client, ep.database, null, "DROP SCHEMA IF EXISTS [" + schema + "]");
            try {
                client.executeSqlSimple(ep.database, null, "CREATE SCHEMA [" + schema + "]");
            } catch (Exception ignored) {
            }

            Lane lane = new Lane();
            lane.id = "sqlserver";
            lane.dialect = DBDialect.SQLSERVER;
            lane.database = ep.database;
            lane.schema = schema;
            lane.table = table;
            lane.audit = audit;
            lane.trigger = trigger;
            lane.quote = "[";
            lane.tableFactory = SqlServerTable::new;
            lane.prepareSql = List.of();
            lane.createTableSql = "CREATE TABLE [" + schema + "].[" + table + "] ("
                    + "[id] INT NOT NULL PRIMARY KEY, [name] VARCHAR(60))";
            lane.createAuditSql = "CREATE TABLE [" + schema + "].[" + audit + "] ([v] VARCHAR(60))";
            lane.createTriggerSql = "CREATE TRIGGER [" + schema + "].[" + trigger + "] ON [" + schema
                    + "].[" + table + "] AFTER INSERT AS BEGIN INSERT INTO [" + schema
                    + "].[" + audit + "] ([v]) VALUES ('x'); END";
            lane.insertSql = id -> "INSERT INTO [" + schema + "].[" + table + "] ([id], [name]) VALUES ("
                    + id + ", 'row" + id + "')";
            lane.countSql = "SELECT COUNT(*) AS [V] FROM [" + schema + "].[" + audit + "]";
            lane.markerSql = marker -> "SELECT COUNT(*) AS [V] FROM [" + schema + "].[" + audit
                    + "] WHERE [v] = '" + marker + "'";
            runSavePath(lane, client);
        } finally {
            if (client != null) {
                dropQuietly(client, ep.database, null, "DROP TRIGGER IF EXISTS [" + schema + "].[" + trigger + "]");
                dropQuietly(client, ep.database, null, "DROP TRIGGER IF EXISTS [" + schema + "].[" + trigger + "_REN]");
                dropQuietly(client, ep.database, null, "DROP TRIGGER IF EXISTS [" + schema + "].[" + trigger + "_NEW]");
                dropQuietly(client, ep.database, null, "DROP TABLE IF EXISTS [" + schema + "].[" + audit + "]");
                dropQuietly(client, ep.database, null, "DROP TABLE IF EXISTS [" + schema + "].[" + table + "]");
                dropQuietly(client, ep.database, null, "DROP SCHEMA IF EXISTS [" + schema + "]");
                closeQuietly(client);
            }
        }
    }

    // ===== 公共保存链路测试流程 =====

    private static void runSavePath(Lane lane, DBClient client) {
        SimpleLiveDbDriver driver = new SimpleLiveDbDriver(lane.id, lane.dialect, client,
                lane.database, lane.schema, lane.quote);
        for (String sql : lane.prepareSql) {
            driver.execute(sql);
        }
        driver.execute(lane.createTableSql);
        driver.execute(lane.createAuditSql);
        driver.execute(lane.createTriggerSql);
        int row = 1;

        // 1. 仅切换启用状态：禁用 → 回读未启用 → 不执行
        DBTrigger loaded = load(lane, client, lane.trigger);
        assertNotNull(lane.id + ": 初始触发器应可回读", loaded);
        assertTrue(lane.id + ": 初始触发器应为启用", ((ShellDBTrigger) loaded).isEnabled());
        long c1 = count(driver, lane);
        driver.execute(lane.insertSql.apply(row++));
        assertEquals(lane.id + ": 启用状态下应执行触发器", c1 + 1, count(driver, lane));

        DBTrigger disableModel = loadForEdit(lane, client, lane.trigger);
        setEnabled(disableModel, false);
        alert(lane, client, disableModel);
        DBTrigger disabled = load(lane, client, lane.trigger);
        assertNotNull(lane.id + ": 禁用后触发器仍应存在", disabled);
        assertFalse(lane.id + ": 仅切换启用状态禁用后应回读为未启用", ((ShellDBTrigger) disabled).isEnabled());
        long c2 = count(driver, lane);
        driver.execute(lane.insertSql.apply(row++));
        assertEquals(lane.id + ": 禁用后触发器不应执行", c2, count(driver, lane));

        // 2. 禁用状态下修改触发器定义：重建后仍保持禁用，新定义生效于重新启用之后
        DBTrigger editModel = loadForEdit(lane, client, lane.trigger);
        assertFalse(lane.id + ": 修改定义前应为禁用", ((ShellDBTrigger) editModel).isEnabled());
        String oldDef = editModel.getDefinition();
        String newDef = oldDef == null ? null : oldDef.replace("'x'", "'y'");
        assertNotNull(lane.id + ": 触发器定义不应为空", oldDef);
        assertNotEquals(lane.id + ": 测试定义应包含可替换标记 'x': " + oldDef, oldDef, newDef);
        editModel.setDefinition(newDef);
        alert(lane, client, editModel);
        DBTrigger edited = load(lane, client, lane.trigger);
        assertNotNull(lane.id + ": 修改定义后触发器仍应存在", edited);
        assertFalse(lane.id + ": 禁用状态下修改定义后仍应保持未启用", ((ShellDBTrigger) edited).isEnabled());
        assertTrue(lane.id + ": 修改定义后应保存新定义: " + edited.getDefinition(),
                edited.getDefinition() != null && edited.getDefinition().contains("'y'"));
        String editedFull = ShellTriggerHelper.fullDefinition(edited);
        assertTrue(lane.id + ": 修改定义后完整定义应展示新定义: " + editedFull,
                editedFull != null && editedFull.contains("'y'")
                        && editedFull.contains("CREATE") && editedFull.contains(lane.trigger));
        long c3 = count(driver, lane);
        driver.execute(lane.insertSql.apply(row++));
        assertEquals(lane.id + ": 禁用状态下修改定义后触发器仍不应执行", c3, count(driver, lane));

        // 3. 重新启用：回读启用，触发器执行并使用新定义
        DBTrigger enableModel = loadForEdit(lane, client, lane.trigger);
        setEnabled(enableModel, true);
        alert(lane, client, enableModel);
        DBTrigger reenabled = load(lane, client, lane.trigger);
        assertNotNull(lane.id + ": 重新启用后触发器仍应存在", reenabled);
        assertTrue(lane.id + ": 重新启用后应回读为启用", ((ShellDBTrigger) reenabled).isEnabled());
        long c4 = count(driver, lane);
        driver.execute(lane.insertSql.apply(row++));
        assertEquals(lane.id + ": 重新启用后触发器应恢复执行", c4 + 1, count(driver, lane));
        assertTrue(lane.id + ": 重新启用后应执行修改后的新定义",
                markerCount(driver, lane, "y") >= 1);

        // 4. 禁用状态下重命名：新名保持禁用，旧名被删除
        DBTrigger disableForRename = loadForEdit(lane, client, lane.trigger);
        setEnabled(disableForRename, false);
        alert(lane, client, disableForRename);
        String renamed = lane.trigger + "_REN";
        DBTrigger renameModel = loadForEdit(lane, client, lane.trigger);
        assertFalse(lane.id + ": 重命名前应为禁用", ((ShellDBTrigger) renameModel).isEnabled());
        renameModel.setName(renamed);
        alert(lane, client, renameModel);
        assertNull(lane.id + ": 重命名后旧触发器应被删除", load(lane, client, lane.trigger));
        DBTrigger renamedTrigger = load(lane, client, renamed);
        assertNotNull(lane.id + ": 重命名后新触发器应存在", renamedTrigger);
        assertFalse(lane.id + ": 重命名后新触发器应保持禁用", ((ShellDBTrigger) renamedTrigger).isEnabled());
        String renamedFull = ShellTriggerHelper.fullDefinition(renamedTrigger);
        assertTrue(lane.id + ": 重命名后完整定义应展示新名称: " + renamedFull,
                renamedFull != null && renamedFull.contains("CREATE") && renamedFull.contains(renamed));
        long c5 = count(driver, lane);
        driver.execute(lane.insertSql.apply(row++));
        assertEquals(lane.id + ": 重命名后禁用触发器不应执行", c5, count(driver, lane));

        // 启用重命名后的触发器，确认可正常执行
        DBTrigger renameEnable = loadForEdit(lane, client, renamed);
        setEnabled(renameEnable, true);
        alert(lane, client, renameEnable);
        assertTrue(lane.id + ": 重命名后的触发器启用后应可执行",
                (count(driver, lane) + 1) == afterInsert(driver, lane, row++));
        // 后续场景需要隔离：先禁用已改名的触发器，避免其继续向同一审计表写入
        DBTrigger renameDisable = loadForEdit(lane, client, renamed);
        setEnabled(renameDisable, false);
        alert(lane, client, renameDisable);
        assertFalse(lane.id + ": 改名后的触发器应可再次禁用",
                ((ShellDBTrigger) load(lane, client, renamed)).isEnabled());

        // 5. 新建初始禁用的触发器：创建后追加禁用语句
        DBTrigger template = load(lane, client, renamed);
        assertNotNull(lane.id + ": 模板触发器应可回读", template);
        String newName = lane.trigger + "_NEW";
        DBTrigger fresh = ShellDBModelUtil.copyAny(template);
        fresh.clearOriginalData();
        fresh.setName(newName);
        fresh.initStatus();
        ((ShellDBTrigger) fresh).setEnabled(false);
        ((ShellDBTrigger) fresh).setOriginalEnabled(false);
        fresh.setCreated(true);
        alert(lane, client, fresh);
        DBTrigger created = load(lane, client, newName);
        assertNotNull(lane.id + ": 新建禁用触发器应创建成功", created);
        assertFalse(lane.id + ": 新建禁用触发器回读应为未启用", ((ShellDBTrigger) created).isEnabled());
        String createdFull = ShellTriggerHelper.fullDefinition(created);
        assertTrue(lane.id + ": 新建禁用触发器完整定义不应为空: " + createdFull,
                createdFull != null && createdFull.contains("CREATE") && createdFull.contains(newName));
        long c6 = count(driver, lane);
        driver.execute(lane.insertSql.apply(row++));
        assertEquals(lane.id + ": 新建禁用触发器不应执行", c6, count(driver, lane));

        // 启用新建触发器
        DBTrigger createdEnable = loadForEdit(lane, client, newName);
        setEnabled(createdEnable, true);
        alert(lane, client, createdEnable);
        assertTrue(lane.id + ": 新建触发器启用后应可执行",
                (count(driver, lane) + 1) == afterInsert(driver, lane, row++));

        // 6. 删除禁用触发器：只删除，不重建
        DBTrigger createdDisable = loadForEdit(lane, client, newName);
        setEnabled(createdDisable, false);
        alert(lane, client, createdDisable);
        assertFalse(lane.id + ": 删除前应已禁用", ((ShellDBTrigger) load(lane, client, newName)).isEnabled());
        DBTrigger deleteModel = loadForEdit(lane, client, newName);
        deleteModel.setDeleted(true);
        alert(lane, client, deleteModel);
        assertNull(lane.id + ": 禁用触发器删除后不应存在", load(lane, client, newName));
        long c7 = count(driver, lane);
        driver.execute(lane.insertSql.apply(row++));
        assertEquals(lane.id + ": 触发器删除后不应再执行", c7, count(driver, lane));
    }

    private static void setEnabled(DBTrigger trigger, boolean enabled) {
        ShellDBTrigger shell = (ShellDBTrigger) trigger;
        shell.setEnabled(enabled);
        trigger.setChangedFlag("enabled", shell.isEnabledChanged());
    }

    private static void alert(Lane lane, DBClient client, DBTrigger trigger) {
        DBTable table = lane.tableFactory.get();
        table.setSchema(lane.schema);
        table.setName(lane.table);
        DBTableAlertParam<DBTable> param = new DBTableAlertParam<>(table);
        param.setTable(table);
        param.setDbName(lane.database);
        param.setSchema(lane.schema);
        param.setTableName(lane.table);
        param.setColumns(DBColumns.of(List.of()));
        param.setIndexes(DBIndexs.of(List.of()));
        param.setForeignKeys(DBForeignKeys.of(List.of()));
        param.setChecks(DBChecks.of(List.of()));
        param.setTriggers(DBTriggers.of(List.of(trigger)));
        client.alertTable(param);
    }

    /**
     * 模拟表设计页加载：界面编辑的是触发器副本，而非元数据对象本身
     */
    private static DBTrigger loadForEdit(Lane lane, DBClient client, String triggerName) {
        DBTrigger loaded = load(lane, client, triggerName);
        return loaded == null ? null : ShellDBModelUtil.copyAny(loaded);
    }

    private static DBTrigger load(Lane lane, DBClient client, String triggerName) {
        DBTriggerSelectParam param = DBTriggerSelectParam.of(lane.database, lane.schema, lane.table);
        param.setFull(true);
        List<? extends DBTrigger> triggers = client.selectTriggers(param);
        return triggers.stream()
                .filter(t -> triggerName.equalsIgnoreCase(t.getName()))
                .findFirst()
                .orElse(null);
    }

    private static long count(SimpleLiveDbDriver driver, Lane lane) {
        return ((Number) scalar(driver, lane.countSql)).longValue();
    }

    private static long markerCount(SimpleLiveDbDriver driver, Lane lane, String marker) {
        return ((Number) scalar(driver, lane.markerSql.apply(marker))).longValue();
    }

    private static long afterInsert(SimpleLiveDbDriver driver, Lane lane, int row) {
        driver.execute(lane.insertSql.apply(row));
        return count(driver, lane);
    }

    // ===== 连接与清理辅助 =====

    private static <T extends ShellBaseClient & DBClient> T open(Endpoint ep, String prototype,
                                                                  Function<ShellConnect, T> factory) throws Throwable {
        ShellConnect connect = new ShellConnect();
        connect.setType(prototype);
        connect.setHost(ep.host + ":" + ep.port);
        connect.setUser(ep.user);
        connect.setPassword(ep.password);
        connect.setDatabase(ep.database);
        connect.setConnectTimeOut(5);
        T client = factory.apply(connect);
        client.start(5000);
        assertTrue("真库连接失败: " + prototype, client.isConnected());
        return client;
    }

    private static void closeQuietly(DBClient client) {
        try {
            ((AutoCloseable) client).close();
        } catch (Exception ignored) {
        }
    }

    private static void dropQuietly(DBClient client, String database, String schema, String sql) {
        try {
            client.executeSqlSimple(database, schema, sql);
        } catch (Exception ignored) {
        }
    }

    private static Endpoint endpoint(String prefix, String host, int port, String user, String database) {
        return new Endpoint(
                System.getProperty(prefix.toLowerCase(Locale.ROOT) + ".host", env(prefix + "_HOST", host)),
                Integer.parseInt(System.getProperty(prefix.toLowerCase(Locale.ROOT) + ".port",
                        env(prefix + "_PORT", String.valueOf(port)))),
                System.getProperty(prefix.toLowerCase(Locale.ROOT) + ".user", env(prefix + "_USER", user)),
                System.getProperty(prefix.toLowerCase(Locale.ROOT) + ".password",
                        env(prefix + "_PASSWORD", QaDefaults.password(prefix))),
                System.getProperty(prefix.toLowerCase(Locale.ROOT) + ".database",
                        env(prefix + "_DATABASE", database)));
    }

    private static String env(String key, String defaultValue) {
        String value = System.getenv(key);
        return value == null || value.isEmpty() ? defaultValue : value;
    }

    private static boolean isReachable(String host, int port) {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host, port), 1000);
            return true;
        } catch (Exception ignored) {
            return false;
        }
    }

    private static final class Endpoint {
        private final String host;
        private final int port;
        private final String user;
        private final String password;
        private final String database;

        private Endpoint(String host, int port, String user, String password, String database) {
            this.host = host;
            this.port = port;
            this.user = user;
            this.password = password;
            this.database = database;
        }
    }

    private static final class Lane {
        private String id;
        private DBDialect dialect;
        private String database;
        private String schema;
        private String table;
        private String audit;
        private String trigger;
        private String quote;
        private Supplier<DBTable> tableFactory;
        private List<String> prepareSql;
        private String createTableSql;
        private String createAuditSql;
        private String createTriggerSql;
        private IntFunction<String> insertSql;
        private String countSql;
        private Function<String, String> markerSql;
    }
}
