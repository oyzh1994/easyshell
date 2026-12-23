package cn.oyzh.easyshell.qa.component;

import cn.oyzh.easyshell.db.trigger.ShellTriggerHelper;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.h2.ShellH2Client;
import cn.oyzh.easyshell.internal.ShellBaseClient;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.kingbase.ShellKingbaseClient;
import cn.oyzh.easyshell.postgresql.ShellPostgresqlClient;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.easyshell.qa.QaDefaults;
import cn.oyzh.easyshell.qa.record.SimpleLiveDbDriver;
import cn.oyzh.easyshell.sqlite.ShellSqliteClient;
import cn.oyzh.easyshell.util.dameng.ShellDamengColumnUtil;
import cn.oyzh.easyshell.util.db2.ShellDb2ColumnUtil;
import cn.oyzh.easyshell.util.kingbase.ShellKingbaseColumnUtil;
import cn.oyzh.easyshell.util.oracle.ShellOracleColumnUtil;
import cn.oyzh.easyshell.util.sqlserver.ShellSqlServerColumnUtil;
import cn.oyzh.fx.db.DBClient;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.param.DBTriggerSelectParam;
import cn.oyzh.fx.db.trigger.DBTrigger;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;

import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.function.Function;

import static cn.oyzh.easyshell.qa.component.ComponentTestSupport.scalar;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * 触发器完整定义（只读展示）真机测试。
 *
 * <p>验证展示的完整定义与数据库真实对象一致：
 * PostgreSQL 自定义函数名的触发器必须展示真实函数名；
 * H2/SQLite 展示的完整定义可直接重新执行建回等价触发器。</p>
 *
 * @author oyzh
 * @since 2026-12-17
 */
public class TriggerFullDefinitionLiveTest {

    @BeforeClass
    public static void setUp() throws Throwable {
        JavaFxToolkitSupport.ensureStarted();
        ShellJdbcDriverContext.initialize();
        ShellSqlServerColumnUtil.init();
        ShellKingbaseColumnUtil.init();
        ShellDb2ColumnUtil.init();
        ShellDamengColumnUtil.init();
        ShellOracleColumnUtil.init();
    }

    /**
     * PostgreSQL：编辑/删除使用自定义函数名的触发器后，旧函数不应残留在库中
     */
    @Test
    public void postgresqlCustomFunctionTriggerEditAndDeleteCleansFunction() throws Throwable {
        Endpoint ep = endpoint("PG", "127.0.0.1", 15432, "postgres", "postgres");
        Assume.assumeTrue("PostgreSQL endpoint is not reachable", isReachable(ep.host, ep.port));
        String schema = "easyshell_trg_fn_live";
        String table = "base_trg";
        String audit = "audit_trg";
        String trigger = "my_trg";
        String customFunction = "custom_audit_fn";
        String canonicalFunction = table + "_" + trigger + "_fn";
        ShellPostgresqlClient client = null;
        try {
            client = open(ep, ShellPrototype.POSTGRESQL, ShellPostgresqlClient::new);
            client.executeSqlSimple(ep.database, null, "DROP SCHEMA IF EXISTS \"" + schema + "\" CASCADE");
            client.executeSqlSimple(ep.database, null, "CREATE SCHEMA \"" + schema + "\"");
            client.executeSqlSimple(ep.database, null, "CREATE TABLE \"" + schema + "\".\"" + table + "\" (id int)");
            client.executeSqlSimple(ep.database, null, "CREATE TABLE \"" + schema + "\".\"" + audit + "\" (v text)");
            client.executeSqlSimple(ep.database, null,
                    "CREATE FUNCTION \"" + schema + "\".\"" + customFunction + "\"() RETURNS trigger LANGUAGE plpgsql AS $$ "
                            + "BEGIN INSERT INTO \"" + schema + "\".\"" + audit + "\" (v) VALUES ('x'); RETURN NEW; END; $$");
            client.executeSqlSimple(ep.database, null,
                    "CREATE TRIGGER \"" + trigger + "\" AFTER INSERT ON \"" + schema + "\".\"" + table
                            + "\" FOR EACH ROW EXECUTE FUNCTION \"" + schema + "\".\"" + customFunction + "\"()");

            DBTrigger loaded = load(client, ep.database, schema, table, trigger);
            assertNotNull("PostgreSQL 触发器应可回读", loaded);
            String def = loaded.getDefinition();
            assertNotNull("定义不应为空", def);
            String newDef = def.replace("'x'", "'y'");
            assertTrue("测试定义应包含可替换标记: " + def, !newDef.equals(def));
            loaded.setDefinition(newDef);
            client.alertTable(alertParam(ep.database, schema, table, loaded));

            DBTrigger edited = load(client, ep.database, schema, table, trigger);
            assertNotNull("编辑后触发器应存在", edited);
            assertTrue("编辑后应使用新定义: " + edited.getDefinition(),
                    edited.getDefinition() != null && edited.getDefinition().contains("'y'"));
            assertEquals("编辑后不应残留旧的自定义函数", 0, functionCount(client, schema, customFunction, audit));

            // 删除触发器后，新函数也应一并删除
            DBTrigger deleteModel = load(client, ep.database, schema, table, trigger);
            deleteModel.setDeleted(true);
            client.alertTable(alertParam(ep.database, schema, table, deleteModel));
            assertTrue("删除后触发器应不存在", load(client, ep.database, schema, table, trigger) == null);
            assertEquals("删除后不应残留触发器函数", 0, functionCount(client, schema, canonicalFunction, audit));
            assertEquals("删除后不应残留旧自定义函数", 0, functionCount(client, schema, customFunction, audit));
        } finally {
            if (client != null) {
                try {
                    client.executeSqlSimple(ep.database, null,
                            "DROP SCHEMA IF EXISTS \"" + schema + "\" CASCADE");
                } catch (Exception ignored) {
                }
                closeQuietly(client);
            }
        }
    }

    /**
     * PostgreSQL：带引号的自定义函数名触发器在禁用状态下编辑，需保持禁用并按真实函数名清理旧函数
     */
    @Test
    public void postgresqlQuotedCustomFunctionDisabledEditKeepsDisabledAndCleansFunction() throws Throwable {
        Endpoint ep = endpoint("PG", "127.0.0.1", 15432, "postgres", "postgres");
        Assume.assumeTrue("PostgreSQL endpoint is not reachable", isReachable(ep.host, ep.port));
        String schema = "easyshell_trg_quoted_live";
        String table = "base_trg";
        String audit = "audit_trg";
        String trigger = "TrgCase";
        String customFunction = "CaseFn";
        String canonicalFunction = table + "_" + trigger + "_fn";
        ShellPostgresqlClient client = null;
        try {
            client = open(ep, ShellPrototype.POSTGRESQL, ShellPostgresqlClient::new);
            client.executeSqlSimple(ep.database, null, "DROP SCHEMA IF EXISTS \"" + schema + "\" CASCADE");
            client.executeSqlSimple(ep.database, null, "CREATE SCHEMA \"" + schema + "\"");
            client.executeSqlSimple(ep.database, null, "CREATE TABLE \"" + schema + "\".\"" + table + "\" (id int)");
            client.executeSqlSimple(ep.database, null, "CREATE TABLE \"" + schema + "\".\"" + audit + "\" (v text)");
            client.executeSqlSimple(ep.database, null,
                    "CREATE FUNCTION \"" + schema + "\".\"" + customFunction + "\"() RETURNS trigger LANGUAGE plpgsql AS $$ "
                            + "BEGIN INSERT INTO \"" + schema + "\".\"" + audit + "\" (v) VALUES ('x'); RETURN NEW; END; $$");
            client.executeSqlSimple(ep.database, null,
                    "CREATE TRIGGER \"" + trigger + "\" AFTER INSERT ON \"" + schema + "\".\"" + table
                            + "\" FOR EACH ROW EXECUTE FUNCTION \"" + schema + "\".\"" + customFunction + "\"()");

            DBTrigger loaded = load(client, ep.database, schema, table, trigger);
            assertNotNull("带引号自定义函数触发器应可回读", loaded);
            String full = ShellTriggerHelper.fullDefinition(loaded);
            assertTrue("完整定义应保留带引号真实函数名: " + full,
                    full.contains("\"" + customFunction + "\""));

            // 先禁用
            DBTrigger disableModel = cn.oyzh.easyshell.db.ShellDBModelUtil.copyAny(loaded);
            cn.oyzh.easyshell.db.trigger.ShellDBTrigger disableShell =
                    (cn.oyzh.easyshell.db.trigger.ShellDBTrigger) disableModel;
            disableShell.setEnabled(false);
            disableModel.setChangedFlag("enabled", disableShell.isEnabledChanged());
            client.alertTable(alertParam(ep.database, schema, table, disableModel));
            DBTrigger disabled = load(client, ep.database, schema, table, trigger);
            assertNotNull("禁用后触发器应存在", disabled);
            assertEquals("禁用后应回读未启用", false,
                    ((cn.oyzh.easyshell.db.trigger.ShellDBTrigger) disabled).isEnabled());

            // 禁用状态下编辑：重建后保持禁用并清理旧带引号自定义函数
            DBTrigger editModel = cn.oyzh.easyshell.db.ShellDBModelUtil.copyAny(disabled);
            assertTrue("编辑前应为禁用", !((cn.oyzh.easyshell.db.trigger.ShellDBTrigger) editModel).isEnabled());
            String newDef = editModel.getDefinition().replace("'x'", "'y'");
            assertTrue("测试定义应包含可替换标记", !newDef.equals(editModel.getDefinition()));
            editModel.setDefinition(newDef);
            client.alertTable(alertParam(ep.database, schema, table, editModel));
            DBTrigger edited = load(client, ep.database, schema, table, trigger);
            assertNotNull("编辑后触发器应存在", edited);
            assertEquals("编辑后应保持未启用", false,
                    ((cn.oyzh.easyshell.db.trigger.ShellDBTrigger) edited).isEnabled());
            assertTrue("编辑后应使用新定义", edited.getDefinition() != null
                    && edited.getDefinition().contains("'y'"));
            assertEquals("编辑后不应残留旧带引号自定义函数", 0,
                    functionCount(client, schema, customFunction, audit));
            assertEquals("编辑后应创建约定函数", 1,
                    functionCount(client, schema, canonicalFunction, audit));

            // 禁用状态下编辑后不执行
            SimpleLiveDbDriver driver = new SimpleLiveDbDriver("postgresql", DBDialect.POSTGRESQL, client,
                    ep.database, schema, "\"");
            driver.execute("INSERT INTO \"" + schema + "\".\"" + table + "\" (id) VALUES (1)");
            long disabledCount = ((Number) scalar(driver, "SELECT COUNT(*) AS \"V\" FROM \""
                    + schema + "\".\"" + audit + "\"")).longValue();
            assertEquals("禁用状态下编辑后不应执行", 0, disabledCount);

            // 重新启用后执行新定义
            DBTrigger enableModel = cn.oyzh.easyshell.db.ShellDBModelUtil.copyAny(edited);
            cn.oyzh.easyshell.db.trigger.ShellDBTrigger enableShell =
                    (cn.oyzh.easyshell.db.trigger.ShellDBTrigger) enableModel;
            enableShell.setEnabled(true);
            enableModel.setChangedFlag("enabled", enableShell.isEnabledChanged());
            client.alertTable(alertParam(ep.database, schema, table, enableModel));
            driver.execute("INSERT INTO \"" + schema + "\".\"" + table + "\" (id) VALUES (2)");
            long yCount = ((Number) scalar(driver, "SELECT COUNT(*) AS \"V\" FROM \"" + schema + "\".\""
                    + audit + "\" WHERE v = 'y'")).longValue();
            assertEquals("重新启用后应执行新定义", 1, yCount);
        } finally {
            if (client != null) {
                try {
                    client.executeSqlSimple(ep.database, null,
                            "DROP SCHEMA IF EXISTS \"" + schema + "\" CASCADE");
                } catch (Exception ignored) {
                }
                closeQuietly(client);
            }
        }
    }

    /**
     * PostgreSQL：多个触发器共用同一个自定义函数时，编辑/删除其中一个不得误删共享函数
     */
    @Test
    public void postgresqlSharedCustomFunctionIsNotDroppedWhileStillUsed() throws Throwable {
        Endpoint ep = endpoint("PG", "127.0.0.1", 15432, "postgres", "postgres");
        Assume.assumeTrue("PostgreSQL endpoint is not reachable", isReachable(ep.host, ep.port));
        String schema = "easyshell_trg_shared_live";
        String table = "base_trg";
        String audit = "audit_trg";
        String triggerA = "trg_shared_a";
        String triggerB = "trg_shared_b";
        String customFunction = "shared_fn";
        String canonicalFunction = table + "_" + triggerA + "_fn";
        ShellPostgresqlClient client = null;
        try {
            client = open(ep, ShellPrototype.POSTGRESQL, ShellPostgresqlClient::new);
            client.executeSqlSimple(ep.database, null, "DROP SCHEMA IF EXISTS \"" + schema + "\" CASCADE");
            client.executeSqlSimple(ep.database, null, "CREATE SCHEMA \"" + schema + "\"");
            client.executeSqlSimple(ep.database, null, "CREATE TABLE \"" + schema + "\".\"" + table + "\" (id int)");
            client.executeSqlSimple(ep.database, null, "CREATE TABLE \"" + schema + "\".\"" + audit + "\" (v text)");
            client.executeSqlSimple(ep.database, null,
                    "CREATE FUNCTION \"" + schema + "\".\"" + customFunction + "\"() RETURNS trigger LANGUAGE plpgsql AS $$ "
                            + "BEGIN INSERT INTO \"" + schema + "\".\"" + audit + "\" (v) VALUES ('x'); RETURN NEW; END; $$");
            for (String triggerName : List.of(triggerA, triggerB)) {
                client.executeSqlSimple(ep.database, null,
                        "CREATE TRIGGER \"" + triggerName + "\" AFTER INSERT ON \"" + schema + "\".\"" + table
                                + "\" FOR EACH ROW EXECUTE FUNCTION \"" + schema + "\".\"" + customFunction + "\"()");
            }

            // 编辑其中一个触发器：共享函数仍被另一个触发器使用，不得删除
            DBTrigger loadedA = load(client, ep.database, schema, table, triggerA);
            assertNotNull("共享函数触发器 A 应可回读", loadedA);
            String def = loadedA.getDefinition();
            assertNotNull(def);
            loadedA.setDefinition(def.replace("'x'", "'y'"));
            client.alertTable(alertParam(ep.database, schema, table, loadedA));
            assertEquals("共享函数仍被触发器 B 使用，不应被删除", 1,
                    functionCount(client, schema, customFunction, audit));
            assertEquals("触发器 A 应改用新的约定函数", 1,
                    functionCount(client, schema, canonicalFunction, audit));

            // 插入一行：B 使用共享函数写入 x，A 使用新函数写入 y
            SimpleLiveDbDriver driver = new SimpleLiveDbDriver("postgresql", DBDialect.POSTGRESQL, client,
                    ep.database, schema, "\"");
            driver.execute("INSERT INTO \"" + schema + "\".\"" + table + "\" (id) VALUES (1)");
            long total = ((Number) scalar(driver, "SELECT COUNT(*) AS \"V\" FROM \"" + schema + "\".\"" + audit + "\"")).longValue();
            assertEquals("两个触发器都应执行", 2, total);
            long xCount = ((Number) scalar(driver, "SELECT COUNT(*) AS \"V\" FROM \"" + schema + "\".\"" + audit
                    + "\" WHERE v = 'x'")).longValue();
            long yCount = ((Number) scalar(driver, "SELECT COUNT(*) AS \"V\" FROM \"" + schema + "\".\"" + audit
                    + "\" WHERE v = 'y'")).longValue();
            assertEquals("共享函数触发器 B 应继续使用旧函数", 1, xCount);
            assertEquals("被编辑触发器 A 应使用新函数", 1, yCount);

            // 删除触发器 A：仅清理 A 的新约定函数，共享函数仍保留
            DBTrigger deleteA = load(client, ep.database, schema, table, triggerA);
            deleteA.setDeleted(true);
            client.alertTable(alertParam(ep.database, schema, table, deleteA));
            assertEquals("删除 A 后其约定函数应被清理", 0,
                    functionCount(client, schema, canonicalFunction, audit));
            assertEquals("共享函数仍被 B 使用，不应被删除", 1,
                    functionCount(client, schema, customFunction, audit));

            // 删除触发器 B：共享函数已无引用，应被清理
            DBTrigger deleteB = load(client, ep.database, schema, table, triggerB);
            assertNotNull("触发器 B 应仍存在", deleteB);
            deleteB.setDeleted(true);
            client.alertTable(alertParam(ep.database, schema, table, deleteB));
            assertEquals("共享函数无引用后应被清理", 0,
                    functionCount(client, schema, customFunction, audit));
        } finally {
            if (client != null) {
                try {
                    client.executeSqlSimple(ep.database, null,
                            "DROP SCHEMA IF EXISTS \"" + schema + "\" CASCADE");
                } catch (Exception ignored) {
                }
                closeQuietly(client);
            }
        }
    }

    /**
     * Kingbase：完整定义展示真实自定义函数名，编辑一个共享触发器不误删仍被引用的函数。
     */
    @Test
    public void kingbaseCustomFunctionFullDefinitionAndSharedCleanup() throws Throwable {
        Endpoint ep = endpoint("KINGBASE", "127.0.0.1", 15433, "system", "kingbase");
        Assume.assumeTrue("Kingbase endpoint is not reachable", isReachable(ep.host, ep.port));
        String schema = "easyshell_trg_shared_live";
        String table = "base_trg";
        String audit = "audit_trg";
        String triggerA = "trg_shared_a";
        String triggerB = "trg_shared_b";
        String customFunction = "shared_fn";
        String canonicalFunction = table + "_" + triggerA + "_fn";
        ShellKingbaseClient client = null;
        try {
            client = open(ep, ShellPrototype.KINGBASE, ShellKingbaseClient::new);
            client.executeSqlSimple(ep.database, null, "DROP SCHEMA IF EXISTS \"" + schema + "\" CASCADE");
            client.executeSqlSimple(ep.database, null, "CREATE SCHEMA \"" + schema + "\"");
            client.executeSqlSimple(ep.database, null, "CREATE TABLE \"" + schema + "\".\"" + table + "\" (id int)");
            client.executeSqlSimple(ep.database, null, "CREATE TABLE \"" + schema + "\".\"" + audit + "\" (v varchar(20))");
            client.executeSqlSimple(ep.database, null,
                    "CREATE FUNCTION \"" + schema + "\".\"" + customFunction + "\"() RETURNS trigger LANGUAGE plpgsql AS $$ "
                            + "BEGIN INSERT INTO \"" + schema + "\".\"" + audit + "\" (v) VALUES ('x'); RETURN NEW; END; $$");
            for (String triggerName : List.of(triggerA, triggerB)) {
                client.executeSqlSimple(ep.database, null,
                        "CREATE TRIGGER \"" + triggerName + "\" AFTER INSERT ON \"" + schema + "\".\"" + table
                                + "\" FOR EACH ROW EXECUTE FUNCTION \"" + schema + "\".\"" + customFunction + "\"()");
            }

            DBTrigger loadedA = load(client, ep.database, schema, table, triggerA);
            assertNotNull("共享函数触发器 A 应可回读", loadedA);
            String full = ShellTriggerHelper.fullDefinition(loadedA);
            assertTrue("完整定义应展示真实函数名: " + full,
                    full.contains(customFunction) && full.contains("RETURN NEW"));

            String def = loadedA.getDefinition();
            assertNotNull(def);
            loadedA.setDefinition(def.replace("'x'", "'y'"));
            client.alertTable(alertParam(ep.database, schema, table, loadedA));
            assertEquals("共享函数仍被触发器 B 使用，不应被删除", 1,
                    functionCount(client, schema, customFunction, audit));
            assertEquals("触发器 A 应改用新的约定函数", 1,
                    functionCount(client, schema, canonicalFunction, audit));

            SimpleLiveDbDriver driver = new SimpleLiveDbDriver("kingbase", DBDialect.KINGBASE, client,
                    ep.database, schema, "\"");
            driver.execute("INSERT INTO \"" + schema + "\".\"" + table + "\" (id) VALUES (1)");
            long xCount = ((Number) scalar(driver, "SELECT COUNT(*) AS \"V\" FROM \"" + schema + "\".\"" + audit
                    + "\" WHERE v = 'x'")).longValue();
            long yCount = ((Number) scalar(driver, "SELECT COUNT(*) AS \"V\" FROM \"" + schema + "\".\"" + audit
                    + "\" WHERE v = 'y'")).longValue();
            assertEquals("共享函数触发器 B 应继续使用旧函数", 1, xCount);
            assertEquals("被编辑触发器 A 应使用新函数", 1, yCount);

            DBTrigger deleteA = load(client, ep.database, schema, table, triggerA);
            deleteA.setDeleted(true);
            client.alertTable(alertParam(ep.database, schema, table, deleteA));
            assertEquals("删除 A 后其约定函数应被清理", 0,
                    functionCount(client, schema, canonicalFunction, audit));
            assertEquals("共享函数仍被 B 使用，不应被删除", 1,
                    functionCount(client, schema, customFunction, audit));

            DBTrigger deleteB = load(client, ep.database, schema, table, triggerB);
            assertNotNull("触发器 B 应仍存在", deleteB);
            deleteB.setDeleted(true);
            client.alertTable(alertParam(ep.database, schema, table, deleteB));
            assertEquals("共享函数无引用后应被清理", 0,
                    functionCount(client, schema, customFunction, audit));
        } finally {
            if (client != null) {
                try {
                    client.executeSqlSimple(ep.database, null,
                            "DROP SCHEMA IF EXISTS \"" + schema + "\" CASCADE");
                } catch (Exception ignored) {
                }
                closeQuietly(client);
            }
        }
    }

    /**
     * PostgreSQL：触发器使用自定义函数名时，完整定义应展示真实函数名而不是约定的表名_触发器名_fn
     */
    @Test
    public void postgresqlFullDefinitionUsesActualFunctionName() throws Throwable {
        Endpoint ep = endpoint("PG", "127.0.0.1", 15432, "postgres", "postgres");
        Assume.assumeTrue("PostgreSQL endpoint is not reachable", isReachable(ep.host, ep.port));
        String schema = "easyshell_trg_def_live";
        String table = "base_trg";
        String trigger = "my_trg";
        ShellPostgresqlClient client = null;
        try {
            client = open(ep, ShellPrototype.POSTGRESQL, ShellPostgresqlClient::new);
            client.executeSqlSimple(ep.database, null, "DROP SCHEMA IF EXISTS \"" + schema + "\" CASCADE");
            client.executeSqlSimple(ep.database, null, "CREATE SCHEMA \"" + schema + "\"");
            client.executeSqlSimple(ep.database, null, "CREATE TABLE \"" + schema + "\".\"" + table + "\" (id int)");
            client.executeSqlSimple(ep.database, null,
                    "CREATE FUNCTION \"" + schema + "\".\"custom_audit_fn\"() RETURNS trigger LANGUAGE plpgsql AS $$ "
                            + "BEGIN RETURN NEW; END; $$");
            client.executeSqlSimple(ep.database, null,
                    "CREATE TRIGGER \"" + trigger + "\" AFTER INSERT ON \"" + schema + "\".\"" + table
                            + "\" FOR EACH ROW EXECUTE FUNCTION \"" + schema + "\".\"custom_audit_fn\"()");

            DBTriggerSelectParam param = DBTriggerSelectParam.of(ep.database, schema, table);
            param.setFull(true);
            DBTrigger loaded = client.selectTriggers(param).stream()
                    .filter(t -> trigger.equalsIgnoreCase(t.getName()))
                    .findFirst()
                    .orElse(null);
            assertNotNull("PostgreSQL 触发器应可回读", loaded);

            String full = ShellTriggerHelper.fullDefinition(loaded);
            assertTrue("完整定义应展示真实函数名 custom_audit_fn: " + full,
                    full.contains("custom_audit_fn"));
            assertTrue("完整定义应包含实际 CREATE TRIGGER: " + full,
                    full.contains("CREATE TRIGGER") && full.contains(trigger));
            assertTrue("完整定义应包含函数体: " + full,
                    full.contains("RETURN NEW"));
        } finally {
            if (client != null) {
                try {
                    client.executeSqlSimple(ep.database, null,
                            "DROP SCHEMA IF EXISTS \"" + schema + "\" CASCADE");
                } catch (Exception ignored) {
                }
                closeQuietly(client);
            }
        }
    }

    /**
     * H2：展示的完整定义可直接执行，重新建回等价触发器
     */
    @Test
    public void h2FullDefinitionCanRecreateTrigger() throws Throwable {
        Path dir = Files.createTempDirectory("easyshell-h2-trg-def-");
        ShellH2Client client = null;
        try {
            ShellConnect connect = new ShellConnect();
            connect.setName("h2-trg-def");
            connect.setType(ShellPrototype.H2);
            connect.setOsType(ShellPrototype.H2);
            connect.setHost(dir.resolve("trg_def").toString());
            connect.setConnectTimeOut(5);
            connect.setReadonly(false);
            connect.setEnvironment("urlMode=file\nschema=PUBLIC\ncreateIfMissing=true\n");
            client = new ShellH2Client(connect);
            client.start(5000);

            String table = "BASE_TRG_DEF";
            String audit = "AUDIT_TRG_DEF";
            String trigger = "TRG_DEF_IT";
            SimpleLiveDbDriver driver = new SimpleLiveDbDriver("h2", DBDialect.H2, client,
                    null, "PUBLIC", "\"");
            driver.execute("DROP TRIGGER IF EXISTS \"" + trigger + "\"");
            driver.execute("DROP TABLE IF EXISTS \"" + audit + "\"");
            driver.execute("DROP TABLE IF EXISTS \"" + table + "\"");
            driver.execute("CREATE TABLE \"" + table + "\" (\"ID\" INT PRIMARY KEY, \"NAME\" VARCHAR(60))");
            driver.execute("CREATE TABLE \"" + audit + "\" (\"V\" VARCHAR(60))");
            driver.execute("CREATE TRIGGER \"" + trigger + "\" AFTER INSERT ON \"" + table
                    + "\" FOR EACH ROW CALL \"cn.oyzh.easyshell.qa.component.TriggerFullDefinitionLiveTest$NoopTrigger\"");

            DBTrigger loaded = load(client, null, "PUBLIC", table, trigger);
            assertNotNull("H2 触发器应可回读", loaded);
            String full = ShellTriggerHelper.fullDefinition(loaded);
            assertTrue("H2 完整定义应包含 CREATE ... TRIGGER: " + full,
                    full.contains("CREATE") && full.contains("TRIGGER"));

            // 删除后用展示的完整定义重建
            driver.execute("DROP TRIGGER \"" + trigger + "\"");
            driver.execute(stripTerminator(full));
            DBTrigger reloaded = load(client, null, "PUBLIC", table, trigger);
            assertNotNull("H2 展示的完整定义应可重新创建触发器: " + full, reloaded);
            assertEquals(trigger, reloaded.getName());
        } finally {
            if (client != null) {
                closeQuietly(client);
            }
            deleteQuietly(dir);
        }
    }

    /**
     * SQLite：展示的完整定义可直接执行，重新建回等价触发器并保持触发能力
     */
    @Test
    public void sqliteFullDefinitionCanRecreateTrigger() throws Throwable {
        Path dir = Files.createTempDirectory("easyshell-sqlite-trg-def-");
        ShellSqliteClient client = null;
        try {
            ShellConnect connect = new ShellConnect();
            connect.setName("sqlite-trg-def");
            connect.setType(ShellPrototype.SQLITE);
            connect.setOsType(ShellPrototype.SQLITE);
            connect.setHost(dir.resolve("trg_def.db").toString());
            connect.setConnectTimeOut(5);
            connect.setReadonly(false);
            connect.setEnvironment("journal_mode=DELETE\nforeign_keys=1\nsynchronous=NORMAL\ncreateIfMissing=true\n");
            client = new ShellSqliteClient(connect);
            client.start(5000);

            String table = "base_trg_def";
            String audit = "audit_trg_def";
            String trigger = "trg_def_it";
            SimpleLiveDbDriver driver = new SimpleLiveDbDriver("sqlite", DBDialect.SQLITE, client,
                    "main", null, "\"");
            driver.execute("DROP TRIGGER IF EXISTS " + trigger);
            driver.execute("DROP TABLE IF EXISTS " + audit);
            driver.execute("DROP TABLE IF EXISTS " + table);
            driver.execute("CREATE TABLE " + table + " (id INTEGER PRIMARY KEY, name TEXT)");
            driver.execute("CREATE TABLE " + audit + " (v TEXT)");
            driver.execute("CREATE TRIGGER " + trigger + " AFTER INSERT ON " + table
                    + " FOR EACH ROW BEGIN INSERT INTO " + audit + " (v) VALUES ('x'); END");

            DBTrigger loaded = load(client, "main", null, table, trigger);
            assertNotNull("SQLite 触发器应可回读", loaded);
            String full = ShellTriggerHelper.fullDefinition(loaded);
            assertTrue("SQLite 完整定义应包含 CREATE TRIGGER: " + full, full.contains("CREATE TRIGGER"));

            // 删除后用展示的完整定义重建，并验证真实触发能力
            driver.execute("DROP TRIGGER " + trigger);
            driver.execute(stripTerminator(full));
            DBTrigger reloaded = load(client, "main", null, table, trigger);
            assertNotNull("SQLite 展示的完整定义应可重新创建触发器: " + full, reloaded);

            // 重建后的触发器应真实生效
            driver.execute("INSERT INTO " + table + " (id, name) VALUES (1, 'a')");
            long count = ((Number) scalar(driver, "SELECT COUNT(*) AS \"V\" FROM " + audit)).longValue();
            assertEquals("SQLite 重建后的触发器应真实执行", 1, count);
        } finally {
            if (client != null) {
                closeQuietly(client);
            }
            deleteQuietly(dir);
        }
    }

    // ===== 辅助 =====

    private static cn.oyzh.fx.db.param.DBTableAlertParam<cn.oyzh.fx.db.table.DBTable> alertParam(
            String database, String schema, String tableName, DBTrigger trigger) {
        cn.oyzh.fx.db.table.DBTable table = trigger instanceof cn.oyzh.easyshell.kingbase.object.KingbaseTrigger
                ? new cn.oyzh.easyshell.kingbase.object.KingbaseTable()
                : new cn.oyzh.easyshell.postgresql.object.PostgresqlTable();
        table.setDbName(database);
        table.setSchema(schema);
        table.setName(tableName);
        cn.oyzh.fx.db.param.DBTableAlertParam<cn.oyzh.fx.db.table.DBTable> param =
                new cn.oyzh.fx.db.param.DBTableAlertParam<>(table);
        param.setTable(table);
        param.setDbName(database);
        param.setSchema(schema);
        param.setTableName(tableName);
        param.setColumns(cn.oyzh.fx.db.column.DBColumns.of(java.util.List.of()));
        param.setIndexes(cn.oyzh.fx.db.index.DBIndexs.of(java.util.List.of()));
        param.setForeignKeys(cn.oyzh.fx.db.foreignKey.DBForeignKeys.of(java.util.List.of()));
        param.setChecks(cn.oyzh.fx.db.check.DBChecks.of(java.util.List.of()));
        param.setTriggers(cn.oyzh.fx.db.trigger.DBTriggers.of(java.util.List.of(trigger)));
        return param;
    }

    private static long functionCount(DBClient client, String schema, String functionName, String audit) {
        boolean kingbase = client instanceof ShellKingbaseClient;
        SimpleLiveDbDriver driver = new SimpleLiveDbDriver(kingbase ? "kingbase" : "postgresql",
                kingbase ? DBDialect.KINGBASE : DBDialect.POSTGRESQL, client,
                kingbase ? "kingbase" : "postgres", schema, "\"");
        Object value = scalar(driver, "SELECT COUNT(*) AS \"V\" FROM pg_proc p JOIN pg_namespace n "
                + "ON n.oid = p.pronamespace WHERE n.nspname = '" + schema + "' AND p.proname = '"
                + functionName + "'");
        return ((Number) value).longValue();
    }

    private static DBTrigger load(DBClient client, String database, String schema, String table, String trigger) {
        DBTriggerSelectParam param = DBTriggerSelectParam.of(database, schema, table);
        param.setFull(true);
        List<? extends DBTrigger> triggers = client.selectTriggers(param);
        return triggers.stream()
                .filter(t -> trigger.equalsIgnoreCase(t.getName()))
                .findFirst()
                .orElse(null);
    }

    private static String stripTerminator(String sql) {
        String value = sql == null ? "" : sql.trim();
        while (value.endsWith(";")) {
            value = value.substring(0, value.length() - 1).trim();
        }
        return value;
    }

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

    private static void deleteQuietly(Path dir) {
        if (dir == null || !Files.exists(dir)) {
            return;
        }
        try {
            List<Path> paths = new java.util.ArrayList<>();
            Files.walk(dir).forEach(paths::add);
            paths.sort(Comparator.reverseOrder());
            for (Path path : paths) {
                path.toFile().delete();
            }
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

    /**
     * H2 测试用空触发器类
     */
    public static class NoopTrigger implements org.h2.api.Trigger {
        @Override
        public void init(java.sql.Connection conn, String schemaName, String triggerName,
                         String tableName, boolean before, int type) {
        }

        @Override
        public void fire(java.sql.Connection conn, Object[] oldRow, Object[] newRow) {
        }
    }
}
