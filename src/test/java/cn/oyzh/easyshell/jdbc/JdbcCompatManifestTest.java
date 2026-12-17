package cn.oyzh.easyshell.jdbc;

import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.fx.db.driver.JdbcDriver;
import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * 通用 JDBC 兼容驱动清单测试（不需要真实数据库）。
 *
 * <p>校验新增的兼容驱动模板、默认 URL、类型过滤与 URL 匹配规则。</p>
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
     * 新增兼容驱动均已声明模板与类型。
     */
    @Test
    public void compatTemplatesDeclared() {
        List<String> ids = ShellJdbcHelper.templates().stream().map(JdbcDriver::getId).toList();
        assertTrue(ids.containsAll(List.of(
                "kingbase8-jdbc", "opengauss-jdbc", "oceanbase-jdbc",
                "tidb-jdbc", "clickhouse-jdbc", "questdb-jdbc", "duckdb-jdbc", "hsqldb-jdbc",
                "trino-jdbc", "taos-jdbcdriver", "derby-jdbc")));
        assertTrue(ShellJdbcDriverContext.SUPPORTED_TYPES.containsAll(List.of(
                "KINGBASE", "OPENGAUSS", "OCEANBASE", "TIDB", "CLICKHOUSE", "QUESTDB", "DUCKDB", "HSQLDB",
                "TRINO", "TDENGINE", "DERBY")));
        assertEquals("TIDB", template("tidb-jdbc").getType());
        assertEquals("CLICKHOUSE", template("clickhouse-jdbc").getType());
        assertEquals("QUESTDB", template("questdb-jdbc").getType());
        assertEquals("DUCKDB", template("duckdb-jdbc").getType());
        assertEquals("HSQLDB", template("hsqldb-jdbc").getType());
        assertEquals("TRINO", template("trino-jdbc").getType());
        assertEquals("TDENGINE", template("taos-jdbcdriver").getType());
        assertEquals("DERBY", template("derby-jdbc").getType());
        assertTrue(template("clickhouse-jdbc").isVersionVerified());
        assertEquals("com.clickhouse.jdbc.ClickHouseDriver", template("clickhouse-jdbc").getDriverClass());
        assertEquals("org.duckdb.DuckDBDriver", template("duckdb-jdbc").getDriverClass());
        assertEquals("org.hsqldb.jdbc.JDBCDriver", template("hsqldb-jdbc").getDriverClass());
        assertEquals("com.mysql.cj.jdbc.Driver", template("tidb-jdbc").getDriverClass());
        assertEquals("org.postgresql.Driver", template("questdb-jdbc").getDriverClass());
        assertEquals("io.trino.jdbc.TrinoDriver", template("trino-jdbc").getDriverClass());
        assertEquals("com.taosdata.jdbc.ws.WebSocketDriver", template("taos-jdbcdriver").getDriverClass());
        assertEquals("org.apache.derby.iapi.jdbc.AutoloadedDriver", template("derby-jdbc").getDriverClass());
    }

    /**
     * 模板 URL 使用各数据库默认端口与必要参数。
     */
    @Test
    public void templateUrls() {
        assertEquals("jdbc:mysql://127.0.0.1:4000/database", ShellJdbcHelper.templateUrl(template("tidb-jdbc")));
        assertEquals("jdbc:clickhouse://127.0.0.1:8123/database?compress=0",
                ShellJdbcHelper.templateUrl(template("clickhouse-jdbc")));
        assertEquals("jdbc:postgresql://127.0.0.1:8812/database",
                ShellJdbcHelper.templateUrl(template("questdb-jdbc")));
        assertEquals("jdbc:duckdb:./data", ShellJdbcHelper.templateUrl(template("duckdb-jdbc")));
        assertEquals("jdbc:hsqldb:hsql://127.0.0.1:9001/database",
                ShellJdbcHelper.templateUrl(template("hsqldb-jdbc")));
        assertEquals("jdbc:trino://127.0.0.1:8080/database",
                ShellJdbcHelper.templateUrl(template("trino-jdbc")));
        assertEquals("jdbc:TAOS-WebSocket://127.0.0.1:6041/database",
                ShellJdbcHelper.templateUrl(template("taos-jdbcdriver")));
        assertEquals("jdbc:derby:./data", ShellJdbcHelper.templateUrl(template("derby-jdbc")));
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
        assertTrue(ShellJdbcDriverContext.MANAGER.matchDrivers("jdbc:postgresql://127.0.0.1:8812/qdb")
                .stream().anyMatch(driver -> "questdb-jdbc".equals(driver.getId())));
        assertTrue(ShellJdbcDriverContext.MANAGER.matchDrivers("jdbc:duckdb:")
                .stream().anyMatch(driver -> "duckdb-jdbc".equals(driver.getId())));
        assertTrue(ShellJdbcDriverContext.MANAGER.matchDrivers("jdbc:hsqldb:hsql://127.0.0.1:9001/db")
                .stream().anyMatch(driver -> "hsqldb-jdbc".equals(driver.getId())));
        assertTrue(ShellJdbcDriverContext.MANAGER.matchDrivers("jdbc:trino://127.0.0.1:8080/tpch/tiny")
                .stream().anyMatch(driver -> "trino-jdbc".equals(driver.getId())));
        assertTrue(ShellJdbcDriverContext.MANAGER.matchDrivers("jdbc:TAOS-WebSocket://127.0.0.1:6041/demo")
                .stream().anyMatch(driver -> "taos-jdbcdriver".equals(driver.getId())));
        assertTrue(ShellJdbcDriverContext.MANAGER.matchDrivers("jdbc:derby:./data")
                .stream().anyMatch(driver -> "derby-jdbc".equals(driver.getId())));
        // MySQL / PostgreSQL URL 仍优先命中标准驱动，兼容驱动的说明不改变原有推断顺序
        assertEquals("mysql-6-or-later", ShellJdbcDriverContext.MANAGER.matchDrivers("jdbc:mysql://127.0.0.1:3306/db").getFirst().getId());
        assertEquals("postgresql-42", ShellJdbcDriverContext.MANAGER.matchDrivers("jdbc:postgresql://127.0.0.1:5432/db").getFirst().getId());
    }
}
