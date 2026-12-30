package cn.oyzh.easyshell.dameng;

import cn.oyzh.easyshell.db.index.ShellIndexHelper;
import cn.oyzh.easyshell.db.index.ShellIndexTarget;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.util.dameng.ShellDamengColumnUtil;
import cn.oyzh.fx.db.DBClient;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.index.DBIndex;
import cn.oyzh.fx.db.index.DBIndexBase;
import cn.oyzh.fx.db.object.DBDialectObject;
import org.junit.AfterClass;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;

import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.List;
import cn.oyzh.easyshell.dameng.object.DamengSchema;
import cn.oyzh.fx.db.param.DBIndexSelectParam;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

/**
 * 达梦索引克隆真实库回归测试（UI 树菜单走 ShellIndexTarget.cloneIndex 默认实现）。
 *
 * <p>达梦 {@code GET_DDL('INDEX')} 返回 {@code CREATE OR REPLACE INDEX}，修复前
 * {@link ShellIndexHelper} 无法识别该前缀，克隆时名称不会被替换，执行的是原索引的
 * 原地 REPLACE：既不报错，也不会产生新索引。本测试验证修复后名称正确替换、数据库
 * 限制会明确提示，且源索引不被破坏。</p>
 *
 * @author oyzh
 * @since 2026-12-10
 */
public class DamengCloneIndexIntegrationTest {

    private static final String HOST = property("dameng.host", "DAMENG_HOST", "127.0.0.1");
    private static final int PORT = Integer.parseInt(property("dameng.port", "DAMENG_PORT", "15237"));
    private static final String USER = property("dameng.user", "DAMENG_USER", "SYSDBA");
    private static final String PASSWORD = property("dameng.password", "DAMENG_PASSWORD", "SYSDBA");
    private static final String SCHEMA = "EASYSHELL_DAMENG_CLONE_INDEX_IT";
    private static final String TABLE = "T_CLONE_INDEX";
    private static final String INDEX = "IDX_CLONE_NAME";
    private static final String CLONE = "IDX_CLONE_NAME_COPY";
    private static final String CLUSTER_TABLE = "T_CLONE_CLUSTER_INDEX";
    private static final String CLUSTER_INDEX = "IDX_CLONE_CLUSTER";

    private static ShellDamengClient client;

    @BeforeClass
    public static void setUp() throws Throwable {
        Assume.assumeTrue("Dameng endpoint is not reachable", isReachable(HOST, PORT));
        ShellJdbcDriverContext.initialize();
        ShellDamengColumnUtil.init();
        client = openClient();
        if (client.existSchema(SCHEMA)) {
            client.dropSchema(null, SCHEMA);
        }
        DamengSchema schema =
                new DamengSchema();
        schema.setName(SCHEMA);
        client.createSchema(schema);
        client.executeSqlSimple(null, SCHEMA,
                "CREATE TABLE \"" + SCHEMA + "\".\"" + TABLE
                        + "\" (\"ID\" INT PRIMARY KEY, \"NAME\" VARCHAR(100), \"AMOUNT\" DECIMAL(10,2))");
        client.executeIndexSql(null, SCHEMA, List.of(
                "CREATE INDEX \"" + INDEX + "\" ON \"" + SCHEMA + "\".\"" + TABLE + "\" (\"NAME\")"));
        assertTrue("源索引未建成", client.existIndex(index()));

        // 聚集索引表：复现截图场景（CREATE OR REPLACE CLUSTER INDEX）
        client.executeSqlSimple(null, SCHEMA,
                "CREATE TABLE \"" + SCHEMA + "\".\"" + CLUSTER_TABLE
                        + "\" (\"ID\" INT, \"NAME\" VARCHAR(100))");
        client.executeIndexSql(null, SCHEMA, List.of(
                "CREATE CLUSTER INDEX \"" + CLUSTER_INDEX + "\" ON \""
                        + SCHEMA + "\".\"" + CLUSTER_TABLE + "\" (\"NAME\")"));
        assertTrue("源聚集索引未建成", client.existIndex(clusterIndex()));
    }

    @AfterClass
    public static void tearDown() {
        try {
            if (client != null && client.existSchema(SCHEMA)) {
                client.dropSchema(null, SCHEMA);
            }
        } finally {
            if (client != null) {
                client.close();
            }
        }
    }

    @Test
    public void cloneIndexReportsErrorInsteadOfSilentReplace() {
        ShellIndexTarget target = target();
        String definition = target.selectIndexDefinition(index());
        String renamed = ShellIndexHelper.renameDefinition(definition, CLONE);
        assertTrue("克隆定义必须使用新索引名称", renamed.contains("\"" + CLONE + "\""));
        assertTrue("重命名后的定义必须可解析为 SQL",
                !ShellIndexHelper.parseSqlList(renamed, DBDialect.DAMENG).isEmpty());

        // 达梦不允许同一列列表存在两个索引：修复前名称没被替换，执行的是原索引的
        // CREATE OR REPLACE，既不报错也没有新索引；修复后必须把数据库的限制提示出来。
        try {
            target.cloneIndex(index(), CLONE);
            fail("达梦同列列表已索引，克隆应明确报错而不是静默替换");
        } catch (Exception ex) {
            assertTrue("应把数据库的真实错误提示出来: " + ex.getMessage(),
                    String.valueOf(ex.getMessage()).contains("此列列表已索引"));
        }
        assertTrue("源索引不能被克隆破坏", target.existIndex(INDEX));
        assertFalse("不应产生名为新索引的幽灵对象", target.existIndex(CLONE));
    }

    /**
     * 达梦聚集索引克隆必须显式提示，不执行任何 DDL（截图场景）。
     */
    @Test
    public void cloneClusterIndexReportsMessageWithoutTouchingSource() {
        ShellIndexTarget target = target();
        DBIndex source = clusterIndex();
        String definition = target.selectIndexDefinition(source);
        assertTrue("应为达梦聚集索引定义: " + definition,
                ShellIndexHelper.isDamengClusterIndexDefinition(definition));

        try {
            target.cloneIndex(source, CLUSTER_INDEX + "_COPY");
            fail("达梦聚集索引克隆应提示失败，而不是静默原地替换");
        } catch (Exception ex) {
            assertTrue("应明确说明聚集索引限制: " + ex.getMessage(),
                    String.valueOf(ex.getMessage()).contains("clustered index"));
        }
        assertTrue("源聚集索引不能被克隆破坏", client.existIndex(source));
        DBIndex ghost = new DBIndexBase(DBDialect.DAMENG);
        ghost.setSchema(SCHEMA);
        ghost.setTableName(CLUSTER_TABLE);
        ghost.setName(CLUSTER_INDEX + "_COPY");
        assertFalse("不应产生幽灵聚集索引", client.existIndex(ghost));
    }

    private static DBIndex index() {
        DBIndex index = new DBIndexBase(DBDialect.DAMENG);
        index.setSchema(SCHEMA);
        index.setTableName(TABLE);
        index.setName(INDEX);
        return index;
    }

    private static DBIndex clusterIndex() {
        DBIndex index = new DBIndexBase(DBDialect.DAMENG);
        index.setSchema(SCHEMA);
        index.setTableName(CLUSTER_TABLE);
        index.setName(CLUSTER_INDEX);
        return index;
    }

    private static ShellIndexTarget target() {
        return new ShellIndexTarget() {
            @Override
            public DBDialect getDialect() {
                return DBDialect.DAMENG;
            }

            @Override
            public DBClient client() {
                return client;
            }

            @Override
            public String connectName() {
                return "test";
            }

            @Override
            public String indexScope() {
                return SCHEMA;
            }

            @Override
            public List<? extends DBIndex> selectIndexes() {
                return client.selectIndexes(new DBIndexSelectParam(null, SCHEMA, null));
            }

            @Override
            public String selectIndexDefinition(DBIndex index) {
                return client.selectIndexDefinition(index);
            }

            @Override
            public void executeIndexSql(List<String> sqlList) {
                client.executeIndexSql(null, SCHEMA, sqlList);
            }

            @Override
            public boolean existIndex(String indexName) {
                DBIndex item = new DBIndexBase(DBDialect.DAMENG);
                item.setSchema(SCHEMA);
                item.setTableName(TABLE);
                item.setName(indexName);
                return client.existIndex(item);
            }

            @Override
            public void dropIndex(DBIndex index) {
                client.dropIndex(index);
            }

            @Override
            public DBIndex newIndex() {
                return new DBIndexBase(DBDialect.DAMENG);
            }

            @Override
            public void reloadIndexes() {
                // no-op in test
            }
        };
    }

    private static ShellDamengClient openClient() throws Throwable {
        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.DAMENG);
        connect.setHost(HOST + ":" + PORT);
        connect.setUser(USER);
        connect.setPassword(PASSWORD);
        connect.setConnectTimeOut(5);
        ShellDamengClient client = new ShellDamengClient(connect);
        client.start(5000);
        assertTrue(client.isConnected());
        return client;
    }

    private static String property(String property, String environment, String defaultValue) {
        return System.getProperty(property,
                System.getenv().getOrDefault(environment, defaultValue));
    }

    private static boolean isReachable(String host, int port) {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host, port), 2000);
            return true;
        } catch (Exception e) {
            return false;
        }
    }
}
