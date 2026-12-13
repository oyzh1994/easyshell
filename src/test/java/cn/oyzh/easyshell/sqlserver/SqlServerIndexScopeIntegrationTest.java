package cn.oyzh.easyshell.sqlserver;

import cn.oyzh.easyshell.db.index.ShellIndexHelper;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.easyshell.sqlserver.object.SqlServerIndex;
import cn.oyzh.fx.db.index.DBIndex;
import cn.oyzh.fx.db.param.DBIndexSelectParam;
import org.junit.AfterClass;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;

import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * SQL Server 索引重命名 / 删除失败回归测试。
 *
 * <p>对应用户报告：克隆索引后重命名、删除均失败——
 * {@code Cannot find the object "EASYSHELL_SRC.OBJECT_TEST"} /
 * {@code Cannot drop the index 'EASYSHELL_SRC.OBJECT_TEST.IX_..._clone_...'}。</p>
 *
 * <p>根因：SQLServer 是「库+模式」双层方言、连接按库划分，但
 * {@code ShellSqlServerClient.selectIndexes} 返回的索引对象 dbName/schema 都为空。
 * UI 的 {@code applyIndexScope} 只按单 scope（{@code scopeLevel=SCHEMA}）折算，
 * 把库名塞进 schema、dbName 留空：{@code dropIndex} 因此连到默认库（master），
 * 并用 {@code wrap(dbName, schema, table)} 拼出 {@code [库名].[表名]}——
 * SQLServer 把第一段当 schema，报「对象不存在 / 无法删除索引」。</p>
 *
 * <p>本类刻意用<b>不指定 database 的连接</b>（默认库 master）在另一个库建索引，
 * 精确复现用户场景；修复后 selectIndexes 用查询参数回填完整库/模式，重命名与删除均成功。</p>
 *
 * <p>反向验证：把 selectIndexes 里的 {@code index.setDbName/setSchema} 去掉，
 * 返回对象作用域重新为空，{@link #selectIndexesReturnsFullScope()} 与
 * {@link #selectIndexDefinitionIsReadable()} 精确失败（定义读空导致 rename 失败）。</p>
 *
 * @author oyzh
 * @since 2026-12-14
 */
public class SqlServerIndexScopeIntegrationTest {

    private static final String HOST = property("sqlserver.host", "SQLSERVER_HOST", "127.0.0.1");
    private static final int PORT = Integer.parseInt(property("sqlserver.port", "SQLSERVER_PORT", "14333"));
    private static final String USER = property("sqlserver.user", "SQLSERVER_USER", "sa");
    private static final String PASSWORD = property("sqlserver.password", "SQLSERVER_PASSWORD", "easyshell@2026");
    private static final String DATABASE = property("sqlserver.database", "SQLSERVER_DATABASE", "EASYSHELL_SQLSERVER");
    private static final String SCHEMA = "EASYSHELL_IDX_SCOPE";

    private static final String TABLE = "OBJECT_TEST";
    private static final String SRC = "IX_OBJECT_TEST_NAME";
    private static final String RENAME_SRC = "IX_OBJECT_TEST_NAME_TO_RENAME";
    private static final String RENAMED = "IX_OBJECT_TEST_NAME_RENAMED";
    private static final String DROP_SRC = "IX_OBJECT_TEST_NAME_TO_DROP";

    /** 不指定 database 的连接：模拟用户连到服务器默认库后浏览其他库的场景。 */
    private static ShellSqlServerClient client;

    @BeforeClass
    public static void setUp() throws Throwable {
        JavaFxToolkitSupport.ensureStarted();
        Assume.assumeTrue("SQLServer endpoint is not reachable", isReachable(HOST, PORT));
        ShellJdbcDriverContext.initialize();
        client = openClient();
        client.executeSqlSimple(DATABASE, null,
                "IF SCHEMA_ID('" + SCHEMA + "') IS NULL EXEC('CREATE SCHEMA ' + '" + wrap(SCHEMA) + "')");
        prepareFixture();
    }

    @AfterClass
    public static void tearDown() {
        try {
            if (client != null) {
                client.executeSqlSimple(DATABASE, SCHEMA,
                        "IF OBJECT_ID('" + qualified(TABLE) + "','U') IS NOT NULL DROP TABLE " + qualified(TABLE));
                client.executeSqlSimple(DATABASE, null,
                        "IF SCHEMA_ID('" + SCHEMA + "') IS NOT NULL EXEC('DROP SCHEMA ' + '" + wrap(SCHEMA) + "')");
                client.close();
            }
        } catch (Exception ignored) {
        }
    }

    /**
     * selectIndexes 必须回填索引对象的库名与模式（核心守卫）。
     * <p>反向验证：去掉 setDbName/setSchema 后，此处 dbName 为空而精确失败。</p>
     */
    @Test
    public void selectIndexesReturnsFullScope() {
        DBIndex index = findIndex(SRC);
        assertNotNull("索引应可查询", index);
        assertEquals("索引对象必须携带库名（否则连接落到默认库）", DATABASE, index.getDbName());
        assertEquals("索引对象必须携带模式名", SCHEMA, index.getSchema());
    }

    /**
     * 用 selectIndexes 返回的对象读定义，必须能读到目标库索引的 CREATE 语句。
     * <p>反向验证：作用域为空时 connection 落到 master，定义读空而精确失败。</p>
     */
    @Test
    public void selectIndexDefinitionIsReadable() {
        DBIndex index = findIndex(SRC);
        assertNotNull(index);
        String def = client.selectIndexDefinition(index);
        assertNotNull("目标库索引定义不应为空: " + def, def);
        assertTrue("定义应指向索引名: " + def, def.toUpperCase().contains(SRC.toUpperCase()));
        assertTrue("定义应指向所属表: " + def, def.toUpperCase().contains(TABLE.toUpperCase()));
    }

    /**
     * 重命名索引：旧名消失、新名可读（完整模拟 ShellIndexTarget.renameIndex 流程）。
     */
    @Test
    public void renameIndexSucceeds() {
        DBIndex index = findIndex(RENAME_SRC);
        assertNotNull(index);
        String def = client.selectIndexDefinition(index);
        assertNotNull("定义不应为空", def);
        String newDef = ShellIndexHelper.renameDefinition(def, RENAMED);
        client.rebuildIndex(index, RENAMED, newDef);
        assertNull("旧名应不复存在", findIndex(RENAME_SRC));
        assertNotNull("新名应可查询", findIndex(RENAMED));
    }

    /**
     * 删除索引：用 selectIndexes 返回的对象删除后索引消失。
     */
    @Test
    public void dropIndexSucceeds() {
        DBIndex index = findIndex(DROP_SRC);
        assertNotNull(index);
        client.dropIndex(index);
        assertNull("删除后索引应不复存在", findIndex(DROP_SRC));
    }

    // ===== 辅助方法 =====

    private static DBIndex findIndex(String name) {
        // 构造参数：dbName、schema、indexName（indexesParam 的第三参是 tableName，故直接构造）
        DBIndexSelectParam param = new DBIndexSelectParam(DATABASE, SCHEMA, name);
        client.applyScope(param, DATABASE, SCHEMA);
        List<SqlServerIndex> list = client.selectIndexes(param);
        if (list == null || list.isEmpty()) {
            return null;
        }
        return list.stream()
                .filter(i -> name.equals(i.getName()))
                .findFirst()
                .orElse(null);
    }

    private static void prepareFixture() throws Exception {
        client.executeSqlSimple(DATABASE, SCHEMA,
                "IF OBJECT_ID('" + qualified(TABLE) + "','U') IS NOT NULL DROP TABLE " + qualified(TABLE));
        client.executeSqlSimple(DATABASE, SCHEMA,
                "CREATE TABLE " + qualified(TABLE) + "([ID] INT, [NAME] NVARCHAR(50))");
        for (String index : new String[]{SRC, RENAME_SRC, DROP_SRC}) {
            client.executeSqlSimple(DATABASE, SCHEMA,
                    "CREATE INDEX " + wrap(index) + " ON " + qualified(TABLE) + "([NAME])");
        }
    }

    private static boolean isReachable(String host, int port) {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host, port), 2000);
            return true;
        } catch (Exception ex) {
            return false;
        }
    }

    /** 不设置 database，模拟默认库连接。 */
    private static ShellSqlServerClient openClient() throws Throwable {
        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.SQLSERVER);
        connect.setHost(HOST + ":" + PORT);
        connect.setUser(USER);
        connect.setPassword(PASSWORD);
        connect.setSSLMode(false);
        connect.setConnectTimeOut(10);
        ShellSqlServerClient c = new ShellSqlServerClient(connect);
        c.start(10000);
        Assume.assumeTrue("client not connected", c.isConnected());
        return c;
    }

    private static String qualified(String name) {
        return wrap(SCHEMA) + "." + wrap(name);
    }

    private static String wrap(String name) {
        return "[" + name + "]";
    }

    private static String property(String key, String envKey, String defaultValue) {
        String value = System.getProperty(key);
        if (value == null || value.isBlank()) {
            value = System.getenv(envKey);
        }
        return value == null || value.isBlank() ? defaultValue : value;
    }
}
