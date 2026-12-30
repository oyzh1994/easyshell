package cn.oyzh.easyshell.cratedb;

import cn.oyzh.easyshell.cratedb.object.CrateDBTable;
import cn.oyzh.easyshell.cratedb.object.CrateDBView;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.easyshell.util.cratedb.ShellCrateDBColumnUtil;
import cn.oyzh.fx.db.index.DBIndex;
import cn.oyzh.fx.db.param.DBCheckSelectParam;
import cn.oyzh.fx.db.param.DBIndexSelectParam;
import cn.oyzh.fx.db.query.DBQueryResult;
import cn.oyzh.fx.db.query.DBQueryResults;
import org.junit.AfterClass;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;

import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * CrateDB 初始化脚本通过查询页执行链路（DBSqlParser + executeSql）的真库验证。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class CrateDBInitScriptIntegrationTest {

    private static ShellCrateDBClient client;

    @BeforeClass
    public static void setUp() throws Throwable {
        JavaFxToolkitSupport.ensureStarted();
        Assume.assumeTrue("CrateDB endpoint is not reachable", isReachable("127.0.0.1", 15436));
        ShellJdbcDriverContext.initialize();
        ShellCrateDBColumnUtil.init();
        ShellConnect connect = new ShellConnect();
        connect.setName("cratedb-init-it");
        connect.setType(ShellPrototype.CRATEDB);
        connect.setHost("127.0.0.1:15436");
        connect.setUser("crate");
        connect.setPassword("");
        connect.setConnectTimeOut(10);
        client = new ShellCrateDBClient(connect);
        client.start(15000);
        assertTrue(client.isConnected());
    }

    @AfterClass
    public static void tearDown() {
        if (client != null) {
            client.close();
        }
    }

    @Test
    public void executeInitScriptThroughQueryPipeline() throws Exception {
        Path script = Path.of("docker", "cratedb", "init.sql");
        assertTrue("缺少 CrateDB init 脚本: " + script, Files.exists(script));
        String sql = Files.readString(script);
        DBQueryResults<? extends DBQueryResult> results = client.executeSql(null, "doc", sql);
        assertTrue(String.valueOf(results.getErrMsg()), results.isSuccess());
        assertNotNull(results.getResults());
        for (DBQueryResult result : results.getResults()) {
            assertTrue(result.getContent() + " -> " + result.getMsg(), result.isSuccess());
        }
        assertEquals(6L, count("SELECT COUNT(*) FROM demo.object_test"));
        assertEquals(1L, count("SELECT COUNT(*) FROM demo.complex_types"));
        assertEquals(5L, count("SELECT COUNT(*) FROM demo.v_object_test"));
        assertEquals(690L, count("SELECT c_generated FROM demo.complex_types WHERE id = 1"));

        CrateDBTable table = client.selectTable(client.tableParam(null, "demo", "object_test"));
        assertNotNull(table);
        List<CrateDBView> views = client.selectViews(client.viewParam(null, "demo", null));
        assertTrue(views.stream().anyMatch(v -> "v_object_test".equals(v.getName())));
        assertTrue(views.stream().anyMatch(v -> "v_complex_types".equals(v.getName())));

        List<DBIndex> indexes = client.selectIndexes(client.indexesParam(null, "demo", "object_test"));
        assertTrue(indexes.stream().anyMatch(i -> "idx_object_code".equals(i.getName())));
        assertTrue(indexes.stream().anyMatch(i -> "idx_object_name".equals(i.getName())));
        assertTrue(indexes.stream().anyMatch(i -> "idx_object_code".equals(i.getName())
                && "FULLTEXT".equalsIgnoreCase(i.getMethod())));
        assertTrue(client.selectChecks(new DBCheckSelectParam(null, "demo", "object_test")).stream()
                .anyMatch(c -> c.getName() != null && c.getName().contains("chk_object_status")));
    }

    private static long count(String sql) {
        return Long.parseLong(client.queryString(null, null, sql));
    }

    private static boolean isReachable(String host, int port) {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host, port), 1500);
            return true;
        } catch (Exception ex) {
            return false;
        }
    }
}
