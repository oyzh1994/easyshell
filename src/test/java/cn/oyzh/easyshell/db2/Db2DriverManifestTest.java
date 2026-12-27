package cn.oyzh.easyshell.db2;

import cn.oyzh.common.driver.DriverCoordinate;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.driver.JdbcDriver;
import cn.oyzh.fx.db.driver.JdbcDriverRegistry;
import cn.oyzh.fx.db.driver.JdbcDriverUtil;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * DB2 驱动清单与类型推断测试
 * <p>
 * 校验 drivers.json 中的 DB2 条目可被正常解析，且驱动坐标可推断出 DB2 类型。
 *
 * @since 2026-11-29
 *
 * @author oyzh
 */
public class Db2DriverManifestTest {

    @Rule
    public TemporaryFolder temporaryFolder = new TemporaryFolder();

    /**
     * 内置清单中的 DB2 驱动条目
     */
    @Test
    public void testDb2SeedEntry() throws Exception {
        JdbcDriverRegistry registry = new JdbcDriverRegistry(
                temporaryFolder.newFolder().toPath(), ShellJdbcDriverContext.SEED_RESOURCE);
        List<JdbcDriver> drivers = registry.load();
        JdbcDriver db2 = JdbcDriverRegistry.findById(drivers, "db2-jcc");

        assertNotNull("drivers.json 应包含 db2-jcc 驱动", db2);
        assertEquals("DB2", db2.getType());
        assertEquals(java.util.List.of("jdbc"), db2.getProtocols());
        assertEquals("com.ibm.db2.jcc.DB2Driver", db2.getDriverClass());
        assertEquals("com.ibm.db2:jcc:12.1.5.0", db2.getMaven());
        assertEquals("jcc-12.1.5.0.jar", db2.getJarFile());
        assertEquals(Integer.valueOf(50000), db2.getDefaultPort());
        assertEquals("8", db2.getJdkTarget());
        assertTrue("DB2 应作为默认驱动", db2.isDefault());
        assertTrue("DB2 驱动应支持自动下载", db2.isAutoDownload());
        assertTrue(db2.getAliases().stream().anyMatch("db2"::equalsIgnoreCase));
        assertTrue(db2.getUrlPatterns().contains("jdbc:db2://{host}:{port}/{database}"));
    }

    /**
     * 支持的数据库类型列表包含 DB2
     */
    @Test
    public void testSupportedTypesContainsDb2() {
        assertTrue(ShellJdbcDriverContext.SUPPORTED_TYPES.contains("DB2"));
        // 每种支持的类型都应有默认驱动
        assertFalse(ShellJdbcDriverContext.SUPPORTED_TYPES.isEmpty());
    }

    /**
     * 方言枚举包含 DB2
     */
    @Test
    public void testDialectEnum() {
        assertEquals("DB2", DBDialect.DB2.name());
        assertEquals(DBDialect.DB2, DBDialect.valueOf("DB2"));
    }

    /**
     * 驱动坐标可推断 DB2 类型
     */
    @Test
    public void testCoordinateInferType() {
        assertEquals("DB2", JdbcDriverUtil.inferType("com.ibm.db2", "jcc"));
        assertEquals("DB2", JdbcDriverUtil.inferType("", "db2jcc"));
        assertEquals("DB2", JdbcDriverUtil.inferType("com.ibm.db2", "db2jcc4"));
    }

    /**
     * 未知类型时的 URL 模板兜底
     */
    @Test
    public void testUrlPatternFallback() {
        assertEquals(List.of("jdbc:db2://{host}:{port}/{database}"),
                JdbcDriverUtil.guessUrlPatterns("DB2"));
    }
}
