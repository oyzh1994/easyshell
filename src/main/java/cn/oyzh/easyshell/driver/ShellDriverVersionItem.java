package cn.oyzh.easyshell.driver;

import cn.oyzh.fx.db.driver.JdbcDriver;
import cn.oyzh.fx.db.driver.JdbcDriverVersion;

/**
 * 已安装驱动列表行。
 *
 * @author oyzh
 * @since 2026-11-29
 */
public class ShellDriverVersionItem {

    private final JdbcDriver driver;

    private final JdbcDriverVersion version;

    public ShellDriverVersionItem(JdbcDriver driver, JdbcDriverVersion version) {
        this.driver = driver;
        this.version = version;
    }

    public JdbcDriver getDriver() {
        return driver;
    }

    public JdbcDriverVersion getVersion() {
        return version;
    }

    public String getDbType() {
        return this.driver.getDbType();
    }

    public String getName() {
        return this.driver.displayName();
    }

    public String getVersionText() {
        return this.version.displayVersion();
    }

    public String getDriverClass() {
        return this.version.getDriverClass();
    }

    public String getSourceText() {
        return this.version.isLocal() ? "local" : "remote";
    }

    public String getNotes() {
        return this.version.isLocal()
                ? this.version.getNotes() : this.driver.remark();
    }
}
