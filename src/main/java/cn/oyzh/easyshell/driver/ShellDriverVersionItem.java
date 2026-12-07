package cn.oyzh.easyshell.driver;

import cn.oyzh.common.driver.DriverPackage;
import cn.oyzh.common.driver.DriverVersions;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.db.driver.JdbcDriver;
import cn.oyzh.fx.db.driver.JdbcDriverVersion;

/**
 * 已安装驱动版本行：驱动页「列表」里展示一个驱动的全部已安装版本。
 *
 * <p>JDBC 与协议驱动共用这一行，操作（打开 / 验证 / 移除）按种类分流；
 * 协议驱动的版本目录由 {@link ShellProtocolDriverRegistry} 提供。</p>
 *
 * @author oyzh
 * @since 2026-11-29
 */
public class ShellDriverVersionItem {

    private final JdbcDriver driver;

    private final JdbcDriverVersion version;

    private final DriverPackage driverPackage;

    private final ShellProtocolDriverRegistry.ExternalVersion external;

    /**
     * 构造ShellDriverVersionItem实例
     *
     * @param driver 参数
     * @param version 版本
     */
    public ShellDriverVersionItem(JdbcDriver driver, JdbcDriverVersion version) {
        this.driver = driver;
        this.version = version;
        this.driverPackage = null;
        this.external = null;
    }

    /**
     * 构造协议驱动版本行。
     *
     * @param driverPackage 协议驱动
     * @param external      已安装版本目录
     */
    public ShellDriverVersionItem(DriverPackage driverPackage,
                                  ShellProtocolDriverRegistry.ExternalVersion external) {
        this.driver = null;
        this.version = null;
        this.driverPackage = driverPackage;
        this.external = external;
    }

    /**
     * 是否协议驱动。
     *
     * @return 协议驱动返回 true
     */
    public boolean isProtocol() {
        return this.driverPackage != null;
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
     * 获取版本（JDBC 专用，协议驱动为 null）
     *
     * @return 获取到的版本
     */
    public JdbcDriverVersion getVersion() {
        return version;
    }

    /**
     * 获取协议驱动（协议专用，JDBC 为 null）
     *
     * @return 协议驱动
     */
    public DriverPackage getDriverPackage() {
        return this.driverPackage;
    }

    /**
     * 获取协议驱动的已安装版本目录（协议专用，JDBC 为 null）
     *
     * @return 版本目录
     */
    public ShellProtocolDriverRegistry.ExternalVersion getExternal() {
        return this.external;
    }

    /**
     * 获取类型
     *
     * @return 获取到的类型
     */
    public String getType() {
        return this.isProtocol() ? this.driverPackage.getProtocols().getFirst()
                : this.driver.getType();
    }

    /**
     * 获取名称
     *
     * @return 获取到的名称
     */
    public String getName() {
        return this.isProtocol() ? this.driverPackage.displayName() : this.driver.displayName();
    }

    /**
     * 获取版本文本
     *
     * @return 获取到的版本文本
     */
    public String getVersionText() {
        return this.isProtocol() ? this.external.version() : this.version.displayVersion();
    }

    /**
     * 获取Driver类
     *
     * @return 获取到的Driver类
     */
    public String getDriverClass() {
        if (this.isProtocol()) {
            return this.driverPackage.getDriverClass();
        }
        String driverClass = this.version.getDriverClass();
        return StringUtil.isBlank(driverClass) ? this.driver.getDriverClass() : driverClass;
    }

    /**
     * 获取来源文本
     *
     * @return 获取到的来源文本
     */
    public String getSourceText() {
        if (this.isProtocol()) {
            return ShellProtocolDriverRegistry.sourceOf(this.external);
        }
        return this.version.isLocal() ? "local" : "remote";
    }

    /**
     * 获取状态文本：列表里都是已安装版本，状态恒为已安装。
     *
     * @return 状态文本
     */
    public String getStatusText() {
        return ShellI18nHelper.driverStatus("installed");
    }

    /**
     * 是否与清单要求的版本一致。
     *
     * @return 一致返回 true
     */
    public boolean isRequiredVersion() {
        String required = this.isProtocol() ? this.driverPackage.getVersion() : this.driver.version();
        return StringUtil.isNotBlank(required)
                && DriverVersions.compare(this.getVersionText(), required) == 0;
    }

    /**
     * 获取Notes
     *
     * @return 获取到的Notes
     */
    public String getNotes() {
        if (this.isProtocol()) {
            return this.driverPackage.getNotes();
        }
        return this.version.isLocal()
                ? this.version.getNotes() : this.driver.remark();
    }

    @Override
    public String toString() {
        return this.getVersionText();
    }
}
