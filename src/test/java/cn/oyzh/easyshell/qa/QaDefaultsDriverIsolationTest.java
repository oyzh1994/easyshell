package cn.oyzh.easyshell.qa;

import org.junit.Assert;
import org.junit.Test;

import java.net.URL;
import java.net.URLClassLoader;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/**
 * 隔离驱动污染守卫：锁定「独立 ClassLoader 加载驱动污染全局 DriverManager」缺陷族的
 * 复现与修复机制（不依赖任何真库）。
 * <p>背景：{@code JdbcDriverManager} 用独立 ClassLoader 加载驱动时，驱动静态块把「隔离副本」
 * 注册进全局 {@link DriverManager}；此后裸 {@code getConnection} 会因 {@code isDriverAllowed}
 * 的类加载器身份不匹配拒绝该副本，首次连接报 No suitable driver。修复 = 先用应用类加载器
 * {@code Class.forName} 注册应用副本（{@link QaDefaults#loadDriver}）。</p>
 * <p>探针类只能经类名字符串访问，禁止 {@code .class} 字面量引用，详见
 * {@link QaIsolatedDriverProbes}。</p>
 *
 * @author oyzh
 * @since 2026-12-15
 */
public class QaDefaultsDriverIsolationTest {

    /**
     * 探针 A 类名（复现缺陷半场）
     */
    private static final String PROBE_A = "cn.oyzh.easyshell.qa.QaIsolatedDriverProbes$ProbeA";

    /**
     * 探针 B 类名（验证修复半场）
     */
    private static final String PROBE_B = "cn.oyzh.easyshell.qa.QaIsolatedDriverProbes$ProbeB";

    /**
     * 隔离副本污染后，裸 DriverManager 首次连接必须报 No suitable driver；
     * 应用副本注册后（QaDefaults.loadDriver 机制）首次连接必须立即成功。
     *
     * @throws Exception 异常
     */
    @Test
    public void isolatedDriverCopyPoisonsGlobalDriverManagerUntilAppCopyRegisters() throws Exception {
        URL root = QaDefaultsDriverIsolationTest.class.getProtectionDomain()
                .getCodeSource().getLocation();

        // 1. 反向验证：隔离副本污染后，裸连接首次必失败（缺陷能被矩阵精确捕捉）
        // 父加载器用平台类加载器：java.sql 在 java.sql 模块（平台层），null 父（bootstrap）看不见；
        // 平台层不含应用类，探针副本与应用副本仍是两个类，隔离成立
        try (URLClassLoader isolatedA = new URLClassLoader(new URL[]{root},
                ClassLoader.getPlatformClassLoader())) {
            Class.forName(PROBE_A, true, isolatedA);
        }
        try {
            Connection poisoned = DriverManager.getConnection("jdbc:qa-fake:a:1", new Properties());
            if (poisoned != null) {
                poisoned.close();
            }
            Assert.fail("隔离副本污染后裸连接首次必须报 No suitable driver，否则矩阵捕捉不到该缺陷");
        } catch (SQLException ex) {
            Assert.assertTrue("应报 No suitable driver，实际: " + ex.getMessage(),
                    ex.getMessage().contains("No suitable driver"));
        }

        // 2. 正向验证：先用应用类加载器注册副本（QaDefaults.loadDriver 机制），首次连接立即成功
        try (URLClassLoader isolatedB = new URLClassLoader(new URL[]{root},
                ClassLoader.getPlatformClassLoader())) {
            Class.forName(PROBE_B, true, isolatedB);
        }
        Class.forName(PROBE_B);
        try (Connection connection = DriverManager.getConnection("jdbc:qa-fake:b:1", new Properties())) {
            Assert.assertNotNull("应用副本注册后首次连接必须成功", connection);
        }
    }

    /**
     * QaDefaults.loadDriver 对已知前缀注册应用副本，未知前缀必须无害跳过
     */
    @Test
    public void loadDriverRegistersAppCopyForKnownPrefixAndSkipsUnknown() {
        // 未知前缀：无害跳过
        QaDefaults.loadDriver("NOT_A_REAL_PREFIX");
        QaDefaults.loadDriver(null);

        // H2 前缀：注册后首次裸连接即成功（不依赖隔离污染时机）
        QaDefaults.loadDriver("H2");
        try (Connection connection = DriverManager.getConnection(
                "jdbc:h2:mem:qa_defaults_isolation;DB_CLOSE_DELAY=-1", new Properties())) {
            Assert.assertNotNull(connection);
        } catch (SQLException ex) {
            Assert.fail("QaDefaults.loadDriver(\"H2\") 后裸连接必须成功: " + ex.getMessage());
        }
    }
}
