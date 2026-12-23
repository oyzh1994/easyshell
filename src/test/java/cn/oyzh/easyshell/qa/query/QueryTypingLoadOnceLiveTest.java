package cn.oyzh.easyshell.qa.query;

import cn.oyzh.easyshell.qa.QaDefaults;
import cn.oyzh.easyshell.db.query.ShellQueryIndex;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.kingbase.ShellKingbaseClient;
import cn.oyzh.easyshell.postgresql.ShellPostgresqlClient;
import cn.oyzh.easyshell.query.kingbase.ShellKingbaseQueryUtil;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.easyshell.query.postgresql.ShellPostgresqlQueryUtil;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;

import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.Locale;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * 查询输入卡顿回归 · 真库端到端。
 *
 * <p>还原缺陷场景：查询编辑器每次按键释放都触发补全激活，而索引加载是异步的，
 * 加载窗口期内 isLoaded 恒为 false。旧实现用 isLoaded 判重，快速输入会在同一
 * 窗口期内反复启动 loadScope 线程（每线程执行多类元数据查询），堆积几十个线程
 * 打满连接池导致输入卡顿甚至卡死。修复后由 CAS 占用保证一次加载。</p>
 *
 * <p>本地 PostgreSQL 端点不可达时该用例自动跳过，不误记为通过。</p>
 *
 * @author oyzh
 * @since 2026-12-14
 */
public class QueryTypingLoadOnceLiveTest {

    @BeforeClass
    public static void setUp() {
        JavaFxToolkitSupport.ensureStarted();
    }

    @Test
    public void kingbaseRapidTypingStartsOnlyOneIndexLoad() throws Throwable {
        int port = Integer.parseInt(env("KINGBASE_PORT", "15433"));
        String host = env("KINGBASE_HOST", "127.0.0.1");
        String user = env("KINGBASE_USER", "system");
        String password = env("KINGBASE_PASSWORD", QaDefaults.password("KINGBASE"));
        String database = env("KINGBASE_DATABASE", "kingbase");
        Assume.assumeTrue("Kingbase endpoint is not reachable", isReachable(host, port));

        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.KINGBASE);
        connect.setHost(host + ":" + port);
        connect.setUser(user);
        connect.setPassword(password);
        connect.setDatabase(database);
        connect.setConnectTimeOut(10);
        ShellKingbaseClient client = new ShellKingbaseClient(connect);
        try {
            client.start(10000);
            assertTrue("真库连接失败", client.isConnected());
            String scope = "public";
            String connectId = client.iid();
            ShellQueryIndex<?, ?, ?, ?, ?, ?, ?> index = ShellKingbaseQueryUtil.index(connectId);
            ShellQueryIndex.Scope<?, ?, ?, ?, ?, ?> scopeIndex = index.scopeOf(scope);
            long before = scopeIndex.loadCount();
            for (int i = 0; i < 30; i++) {
                ShellKingbaseQueryUtil.useScope(client, scope);
            }
            assertTrue("索引加载超时", QueryCompletionIndexSupport.waitUntil(scopeIndex::isLoaded, 8000));
            assertEquals("快速连续激活只能发起一次作用域加载", before + 1, scopeIndex.loadCount());
            assertFalse("加载结束后占用标志应释放", scopeIndex.isLoading());
            for (int i = 0; i < 30; i++) {
                ShellKingbaseQueryUtil.useScope(client, scope);
            }
            assertEquals("已加载后重复激活不得再发起加载", before + 1, scopeIndex.loadCount());
        } finally {
            client.close();
        }
    }

    @Test
    public void rapidTypingStartsOnlyOneIndexLoad() throws Throwable {
        int port = Integer.parseInt(env("PG_PORT", "15432"));
        String host = env("PG_HOST", "127.0.0.1");
        String user = env("PG_USER", "postgres");
        // 与现有真库矩阵一致：密码默认留空，由 PG_PASSWORD 或 -Dpg.password 注入
        String password = env("PG_PASSWORD", QaDefaults.password("PG"));
        String database = env("PG_DATABASE", "postgres");
        Assume.assumeTrue("PostgreSQL endpoint is not reachable", isReachable(host, port));

        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.POSTGRESQL);
        connect.setHost(host + ":" + port);
        connect.setUser(user);
        connect.setPassword(password);
        connect.setDatabase(database);
        connect.setConnectTimeOut(10);
        ShellPostgresqlClient client = new ShellPostgresqlClient(connect);
        try {
            try {
                client.start(10000);
            } catch (Exception ex) {
                // 端点在监听但凭据不对时属于环境问题，显式 SKIP 并打印原因，不误记为通过
                System.err.println("[SKIP] QueryTypingLoadOnceLiveTest: PostgreSQL 连接不可用，"
                        + "请配置 PG_PASSWORD 或 -Dpg.password；原因: " + ex.getMessage());
                Assume.assumeNoException("PostgreSQL 真库连接不可用", ex);
            }
            assertTrue("真库连接失败", client.isConnected());
            String scope = "public";
            String connectId = client.iid();
            ShellQueryIndex<?, ?, ?, ?, ?, ?, ?> index = ShellPostgresqlQueryUtil.index(connectId);
            ShellQueryIndex.Scope<?, ?, ?, ?, ?, ?> scopeIndex = index.scopeOf(scope);
            long before = scopeIndex.loadCount();

            // 模拟快速输入：连续按键释放触发的补全激活
            for (int i = 0; i < 30; i++) {
                ShellPostgresqlQueryUtil.useScope(client, scope);
            }
            // 等待异步加载完成
            assertTrue("索引加载超时", QueryCompletionIndexSupport.waitUntil(scopeIndex::isLoaded, 8000));

            assertEquals("快速连续激活只能发起一次作用域加载", before + 1, scopeIndex.loadCount());
            assertFalse("加载结束后占用标志应释放", scopeIndex.isLoading());

            // 加载完成后再连续激活，不应再发起加载（幂等）
            for (int i = 0; i < 30; i++) {
                ShellPostgresqlQueryUtil.useScope(client, scope);
            }
            assertEquals("已加载后重复激活不得再发起加载", before + 1, scopeIndex.loadCount());
        } finally {
            client.close();
        }
    }

    private static boolean isReachable(String host, int port) {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host, port), 800);
            return true;
        } catch (Exception ex) {
            return false;
        }
    }

    private static String env(String key, String defaultValue) {
        String value = System.getProperty(key.toLowerCase(Locale.ROOT), System.getenv(key));
        return value == null || value.isEmpty() ? defaultValue : value;
    }
}
