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

    /**
     * 构造ShellDriverVersionItem实例
     *
     * @param driver 参数
     * @param version 版本
     */
    public ShellDriverVersionItem(JdbcDriver driver, JdbcDriverVersion version) {
        this.driver = driver;
        this.version = version;
    }

    /**
     * 获取Driver
     *
     * @return 获取到的Driver
     */
    public JdbcDriver getDriver() {
        return driver;
    }

    /**
     * 获取版本
     *
     * @return 获取到的版本
     */
    public JdbcDriverVersion getVersion() {
        return version;
    }

    /**
     * 获取类型
     *
     * @return 获取到的类型
     */
    public String getType() {
        return this.driver.getType();
    }

    /**
     * 获取名称
     *
     * @return 获取到的名称
     */
    public String getName() {
        return this.driver.displayName();
    }

    /**
     * 获取版本文本
     *
     * @return 获取到的版本文本
     */
    public String getVersionText() {
        return this.version.displayVersion();
    }

    /**
     * 获取Driver类
     *
     * @return 获取到的Driver类
     */
    public String getDriverClass() {
        return this.version.getDriverClass();
    }

    /**
     * 获取来源文本
     *
     * @return 获取到的来源文本
     */
    public String getSourceText() {
        return this.version.isLocal() ? "local" : "remote";
    }

    /**
     * 获取Notes
     *
     * @return 获取到的Notes
     */
    public String getNotes() {
        return this.version.isLocal()
                ? this.version.getNotes() : this.driver.remark();
    }
}
