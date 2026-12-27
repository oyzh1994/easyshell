package cn.oyzh.easyshell.jdbc;

import cn.oyzh.fx.db.driver.JdbcDriver;
import cn.oyzh.fx.db.driver.JdbcDriverVersion;
import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

/**
 * 通用 JDBC 自动驱动线选择测试。
 * <p>
 * URL 匹配会命中多条驱动线（MySQL 命中 mysql-6-or-later / mysql-5.x / tidb-jdbc，
 * H2 命中 h2-2-to-2.4 / h2-2.5-or-later，PostgreSQL 命中 postgresql-42 / questdb-jdbc），
 * 自动选择必须优先已安装驱动线，其次默认驱动线，最后才按清单顺序。
 *
 * @author oyzh
 * @since 2026-12-20
 */
public class JdbcDriverSelectionTest {

    /**
     * 构造驱动线
     *
     * @param id        驱动 ID
     * @param isDefault 是否默认
     * @param installed 是否已安装
     * @return 驱动线
     */
    private static JdbcDriver driver(String id, boolean isDefault, boolean installed) {
        JdbcDriver driver = new JdbcDriver();
        driver.setId(id);
        driver.setDefault(isDefault);
        driver.setInstalled(installed);
        if (installed) {
            JdbcDriverVersion version = new JdbcDriverVersion();
            version.setVersion("1.0.0");
            version.setInstalled(true);
            driver.setVersions(List.of(version));
        }
        return driver;
    }

    /**
     * 只安装了非默认驱动线时，应选择已安装的那条，而不是清单第一条。
     */
    @Test
    public void prefersInstalledDriverLine() {
        List<JdbcDriver> drivers = List.of(
                driver("mysql-6-or-later", true, false),
                driver("mysql-5.x", false, true),
                driver("tidb-jdbc", false, true));
        assertEquals("mysql-5.x", ShellJdbcHelper.selectDriverId(drivers));
    }

    /**
     * 默认驱动线已安装时，优先默认驱动线。
     */
    @Test
    public void prefersInstalledDefaultDriverLine() {
        List<JdbcDriver> drivers = List.of(
                driver("h2-2-to-2.4", false, true),
                driver("h2-2.5-or-later", true, true));
        assertEquals("h2-2.5-or-later", ShellJdbcHelper.selectDriverId(drivers));
    }

    /**
     * 都没有安装时，选择清单声明的默认驱动线。
     */
    @Test
    public void fallsBackToDefaultDriverLine() {
        List<JdbcDriver> drivers = List.of(
                driver("postgresql-42", true, false),
                driver("questdb-jdbc", false, false));
        assertEquals("postgresql-42", ShellJdbcHelper.selectDriverId(drivers));
    }

    /**
     * 没有默认驱动线时，按清单顺序取第一条。
     */
    @Test
    public void fallsBackToFirstDriverLine() {
        List<JdbcDriver> drivers = List.of(
                driver("custom-a", false, false),
                driver("custom-b", false, false));
        assertEquals("custom-a", ShellJdbcHelper.selectDriverId(drivers));
    }

    /**
     * 空列表返回 null。
     */
    @Test
    public void emptySelectionReturnsNull() {
        assertNull(ShellJdbcHelper.selectDriverId(List.of()));
        assertNull(ShellJdbcHelper.selectDriverId(null));
    }
}
