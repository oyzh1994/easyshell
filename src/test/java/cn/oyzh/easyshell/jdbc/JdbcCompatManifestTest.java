package cn.oyzh.easyshell.jdbc;

import cn.oyzh.common.driver.DriverPackage;
import cn.oyzh.easyshell.driver.ShellDriverItem;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.driver.ShellProtocolDriverRegistry;
import cn.oyzh.fx.db.driver.JdbcDriver;
import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * 通用 JDBC 兼容驱动清单测试（不需要真实数据库）。
 *
 * <p>校验新增的兼容驱动模板、默认 URL、类型过滤与 URL 匹配规则。</p>
 *
 * @author oyzh
 * @since 2026-12-17
 */
public class JdbcCompatManifestTest {

    /**
     * 读取指定 ID 的兼容驱动模板
     *
     * @param id 驱动 ID
     * @return 驱动
     */
    private static JdbcDriver template(String id) {
        JdbcDriver driver = ShellJdbcHelper.templates().stream()
                .filter(item -> id.equals(item.getId()))
                .findFirst().orElse(null);
        assertNotNull("missing compat template: " + id, driver);
        assertTrue(id, driver.hasTag(ShellJdbcHelper.TAG_COMPAT));
        return driver;
    }

    /**
     * 读取指定 ID 的标准驱动
     *
     * @param id 驱动 ID
     * @return 驱动
     */
    private static JdbcDriver standard(String id) {
        JdbcDriver driver = ShellJdbcDriverContext.MANAGER.list().stream()
                .filter(item -> id.equals(item.getId()))
                .findFirst().orElse(null);
        assertNotNull("missing standard driver: " + id, driver);
        assertTrue(id, driver.hasTag(ShellJdbcHelper.TAG_STANDARD));
        assertTrue(id, !driver.hasTag(ShellJdbcHelper.TAG_COMPAT));
        return driver;
    }

    /**
     * 新增兼容驱动均已声明模板与类型。
     */
    @Test
    public void compatTemplatesDeclared() {
        List<String> ids = ShellJdbcHelper.templates().stream().map(JdbcDriver::getId).toList();
        assertFalse(ids.contains("trino-jdbc"));
        assertTrue(!ids.contains("hsqldb-jdbc"));
        assertTrue(!ids.contains("questdb-jdbc"));
        assertTrue(!ids.contains("taos-jdbcdriver"));
        assertTrue(!ids.contains("duckdb-jdbc"));
        assertTrue(!ids.contains("derby-jdbc"));
        assertTrue(ShellJdbcDriverContext.SUPPORTED_TYPES.containsAll(List.of(
                "KINGBASE", "OPENGAUSS", "OCEANBASE", "TIDB", "DOLT", "CLICKHOUSE", "QUESTDB", "DUCKDB", "HSQLDB",
                "TDENGINE", "DERBY")));
        JdbcDriver tidb = ShellJdbcDriverContext.MANAGER.list().stream().filter(item -> "tidb-jdbc".equals(item.getId())).findFirst().orElse(null);
        assertNotNull("missing standard tidb driver", tidb);
        assertTrue(tidb.hasTag(ShellJdbcHelper.TAG_STANDARD));
        assertTrue(!tidb.hasTag(ShellJdbcHelper.TAG_COMPAT));
        assertEquals("TIDB", tidb.getType());
JdbcDriver dolt = ShellJdbcDriverContext.MANAGER.list().stream().filter(item -> "dolt-jdbc".equals(item.getId())).findFirst().orElse(null);
        assertNotNull("missing standard dolt driver", dolt);
        assertTrue(dolt.hasTag(ShellJdbcHelper.TAG_STANDARD));
        assertTrue(!dolt.hasTag(ShellJdbcHelper.TAG_COMPAT));
        assertEquals("DOLT", dolt.getType());
        assertEquals("CLICKHOUSE", standard("clickhouse-jdbc").getType());
        assertEquals("QUESTDB", standard("questdb-jdbc").getType());
        assertEquals("DUCKDB", standard("duckdb-jdbc").getType());
        assertEquals("HSQLDB", standard("hsqldb-jdbc").getType());
        assertEquals("TRINO", standard("trino-jdbc").getType());
        assertEquals("TDENGINE", standard("taos-jdbcdriver").getType());
        assertEquals("DERBY", standard("derby-jdbc").getType());
        assertTrue(standard("clickhouse-jdbc").isVersionVerified());
        assertEquals("com.clickhouse.jdbc.ClickHouseDriver", standard("clickhouse-jdbc").getDriverClass());
        assertEquals("org.duckdb.DuckDBDriver", standard("duckdb-jdbc").getDriverClass());
        assertEquals("org.hsqldb.jdbc.JDBCDriver", standard("hsqldb-jdbc").getDriverClass());

        assertEquals("org.postgresql.Driver", standard("questdb-jdbc").getDriverClass());
        assertEquals("io.trino.jdbc.TrinoDriver", standard("trino-jdbc").getDriverClass());
        assertEquals("com.taosdata.jdbc.ws.WebSocketDriver", standard("taos-jdbcdriver").getDriverClass());
        assertEquals("cn.oyzh.easyshell.derby.ShellDerbyDriver", standard("derby-jdbc").getDriverClass());
    }

    /**
     * 每个驱动的标签只有一个：要么标准、要么兼容，不存在其他情况；旧数据未声明时按标准处理。
     */
    @Test
    public void everyDriverDeclaresSingleStandardOrCompatTag() {
        int jdbcCount = 0;
        for (JdbcDriver driver : ShellJdbcDriverContext.MANAGER.list()) {
            if (driver == null || driver.getProtocols() == null
                    || !driver.getProtocols().contains(JdbcDriver.PROTOCOL_JDBC)) {
                continue;
            }
            jdbcCount++;
            assertEquals("驱动标签只能有一个: " + driver.getId(), 1, driver.getTags().size());
            String tag = driver.getTags().getFirst();
            assertTrue("驱动标签只能是标准或兼容: " + driver.getId() + " -> " + tag,
                    ShellJdbcHelper.TAG_STANDARD.equals(tag) || ShellJdbcHelper.TAG_COMPAT.equals(tag));
        }
        assertTrue("未读取到任何 JDBC 驱动", jdbcCount > 0);
        JdbcDriver mysql = ShellJdbcDriverContext.MANAGER.list().stream()
                .filter(driver -> "mysql-6-or-later".equals(driver.getId()))
                .findFirst().orElse(null);
        assertNotNull(mysql);
        assertTrue(mysql.hasTag(ShellJdbcHelper.TAG_STANDARD));
        assertTrue(!mysql.hasTag(ShellJdbcHelper.TAG_COMPAT));
        JdbcDriver clickhouse = ShellJdbcDriverContext.MANAGER.list().stream()
                .filter(driver -> "clickhouse-jdbc".equals(driver.getId()))
                .findFirst().orElse(null);
        assertNotNull(clickhouse);
        assertTrue(clickhouse.hasTag(ShellJdbcHelper.TAG_STANDARD));
        assertTrue(!clickhouse.hasTag(ShellJdbcHelper.TAG_COMPAT));
        // 非 JDBC 外置驱动（协议驱动）同样带标准标签，且不依赖本地元数据
        for (String id : List.of("mongodb", "redis", "valkey", "tendis", "garnet", "kvrocks", "dragonfly", "serial", "smb", "s3", "http",
                "webdav", "telnet", "rsh", "rlogin", "ftp", "mosh", "zookeeper", "llm")) {
            DriverPackage driverPackage = ShellProtocolDriverRegistry.INSTANCE.findById(id);
            assertNotNull("缺少协议驱动: " + id, driverPackage);
            assertTrue("协议驱动缺少 standard 标签: " + id, driverPackage.hasTag(ShellJdbcHelper.TAG_STANDARD));
            assertTrue("协议驱动不应带 compat 标签: " + id, !driverPackage.hasTag(ShellJdbcHelper.TAG_COMPAT));
            ShellDriverItem item = ShellDriverItem.of(driverPackage, null, List.of(), "remote");
            assertTrue("协议驱动过滤标签缺少 standard: " + id,
                    item.getTagIds().contains(ShellJdbcHelper.TAG_STANDARD));
        }
        // 旧数据未声明标签时按标准处理；结果恒为单个标签且只可能是标准或兼容
        assertEquals(List.of(ShellJdbcHelper.TAG_STANDARD), ShellJdbcHelper.driverTags(null));
        assertEquals(List.of(ShellJdbcHelper.TAG_STANDARD), ShellJdbcHelper.driverTags(List.of()));
        assertEquals(List.of(ShellJdbcHelper.TAG_COMPAT),
                ShellJdbcHelper.driverTags(List.of(ShellJdbcHelper.TAG_COMPAT)));
        assertEquals(List.of(ShellJdbcHelper.TAG_COMPAT),
                ShellJdbcHelper.driverTags(List.of(ShellJdbcHelper.TAG_STANDARD, ShellJdbcHelper.TAG_COMPAT)));
        assertEquals(List.of(ShellJdbcHelper.TAG_STANDARD),
                ShellJdbcHelper.driverTags(List.of(ShellJdbcHelper.TAG_STANDARD)));
        // 原生标准驱动全部补上标准标签
        for (String id : List.of("mysql-6-or-later", "mysql-5.x", "mariadb-latest", "mariadb-3.x",
                "postgresql-42", "h2-2-to-2.4", "h2-2.5-or-later", "h2-1.x", "sqlite-3",
                "oracle-23", "sqlserver-13", "db2-jcc", "dm-8-jre11",
                "opengauss-jdbc", "oceanbase-jdbc", "duckdb-jdbc", "greatsql-jdbc", "dolt-jdbc",
                "questdb-jdbc")) {
            JdbcDriver driver = ShellJdbcDriverContext.MANAGER.list().stream()
                    .filter(item -> id.equals(item.getId()))
                    .findFirst().orElse(null);
            assertNotNull("缺少标准驱动: " + id, driver);
            assertTrue("标准驱动缺少 standard 标签: " + id, driver.hasTag(ShellJdbcHelper.TAG_STANDARD));
        }
    }

    /**
     * 模板 URL 使用各数据库默认端口与必要参数。
     */
    @Test
    public void templateUrls() {
        assertEquals("jdbc:clickhouse://127.0.0.1:8123/database?compress=0",
                ShellJdbcHelper.templateUrl(standard("clickhouse-jdbc")));
        assertEquals("jdbc:postgresql://127.0.0.1:8812/database",
                ShellJdbcHelper.templateUrl(standard("questdb-jdbc")));
        assertEquals("jdbc:duckdb:./data", ShellJdbcHelper.templateUrl(standard("duckdb-jdbc")));
        assertEquals("jdbc:hsqldb:hsql://127.0.0.1:9001/database",
                ShellJdbcHelper.templateUrl(standard("hsqldb-jdbc")));
        assertEquals("jdbc:trino://127.0.0.1:8080/database",
                ShellJdbcHelper.templateUrl(standard("trino-jdbc")));
        assertEquals("jdbc:TAOS-WS://127.0.0.1:6041/database",
                ShellJdbcHelper.templateUrl(standard("taos-jdbcdriver")));
        assertEquals("jdbc:derby://127.0.0.1:1527/database", ShellJdbcHelper.templateUrl(standard("derby-jdbc")));
    }

    /**
     * URL 匹配：专用前缀驱动可被识别，复用协议前缀时保留原有驱动优先。
     */
    @Test
    public void urlMatching() {
        assertTrue(ShellJdbcDriverContext.MANAGER.matchDrivers("jdbc:clickhouse://127.0.0.1:8123/demo?compress=0")
                .stream().anyMatch(driver -> "clickhouse-jdbc".equals(driver.getId())));
        assertTrue(ShellJdbcDriverContext.MANAGER.matchDrivers("jdbc:mysql://127.0.0.1:4000/demo")
                .stream().anyMatch(driver -> "tidb-jdbc".equals(driver.getId())));
        assertTrue(ShellJdbcDriverContext.MANAGER.matchDrivers("jdbc:mysql://127.0.0.1:13309/demo")
                .stream().anyMatch(driver -> "dolt-jdbc".equals(driver.getId())));
        assertTrue(ShellJdbcDriverContext.MANAGER.matchDrivers("jdbc:postgresql://127.0.0.1:8812/qdb")
                .stream().anyMatch(driver -> "questdb-jdbc".equals(driver.getId())));
        assertTrue(ShellJdbcDriverContext.MANAGER.matchDrivers("jdbc:duckdb:")
                .stream().anyMatch(driver -> "duckdb-jdbc".equals(driver.getId())));
        assertTrue(ShellJdbcDriverContext.MANAGER.matchDrivers("jdbc:hsqldb:hsql://127.0.0.1:9001/db")
                .stream().anyMatch(driver -> "hsqldb-jdbc".equals(driver.getId())));
        assertTrue(ShellJdbcDriverContext.MANAGER.matchDrivers("jdbc:trino://127.0.0.1:8080/tpch/tiny")
                .stream().anyMatch(driver -> "trino-jdbc".equals(driver.getId())));
        assertTrue(ShellJdbcDriverContext.MANAGER.matchDrivers("jdbc:TAOS-WS://127.0.0.1:6041/demo")
                .stream().anyMatch(driver -> "taos-jdbcdriver".equals(driver.getId())));
        assertTrue(ShellJdbcDriverContext.MANAGER.matchDrivers("jdbc:derby:./data")
                .stream().anyMatch(driver -> "derby-jdbc".equals(driver.getId())));
        // MySQL / PostgreSQL URL 仍优先命中标准驱动，兼容驱动的说明不改变原有推断顺序
        assertEquals("mysql-6-or-later", ShellJdbcDriverContext.MANAGER.matchDrivers("jdbc:mysql://127.0.0.1:3306/db").getFirst().getId());
        assertEquals("postgresql-42", ShellJdbcDriverContext.MANAGER.matchDrivers("jdbc:postgresql://127.0.0.1:5432/db").getFirst().getId());
    }
}
