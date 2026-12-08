package cn.oyzh.easyshell.driver;

import cn.oyzh.common.driver.DriverPackage;
import cn.oyzh.common.driver.DriverTarget;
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

    /**
     * 协议驱动这一行对应的版本号（清单声明的版本，未安装时也有值）。
     */
    private final String declaredVersion;

    private final ShellProtocolDriverRegistry.ExternalVersion external;

    /**
     * 是否当前生效的版本（协议驱动专用）。
     */
    private final boolean defaultVersion;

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
        this.declaredVersion = null;
        this.external = null;
        this.defaultVersion = false;
    }

    /**
     * 构造协议驱动版本行（已安装）。
     *
     * @param driverPackage 协议驱动
     * @param external      已安装版本目录
     */
    public ShellDriverVersionItem(DriverPackage driverPackage,
                                  ShellProtocolDriverRegistry.ExternalVersion external) {
        this(driverPackage, external == null ? null : external.version(), external, false);
    }

    /**
     * 构造协议驱动版本行。
     *
     * <p>协议驱动的版本由清单声明，装没装都要列出来让用户挑：没装的点「设为默认」会先下载，
     * 这样「选三个版本里的哪一个」在一个页面里就能完成，不用先去安装页再回来切。</p>
     *
     * @param driverPackage  协议驱动
     * @param declaredVersion 清单声明的版本号
     * @param external       已安装版本目录，未安装为 null
     * @param defaultVersion 是否当前生效的版本
     */
    public ShellDriverVersionItem(DriverPackage driverPackage, String declaredVersion,
                                  ShellProtocolDriverRegistry.ExternalVersion external,
                                  boolean defaultVersion) {
        this.driver = null;
        this.version = null;
        this.driverPackage = driverPackage;
        this.declaredVersion = declaredVersion;
        this.external = external;
        this.defaultVersion = defaultVersion;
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
     * 是否已安装。
     *
     * @return 已安装返回 true
     */
    public boolean isInstalled() {
        return !this.isProtocol() || this.external != null;
    }

    /**
     * 是否当前生效的版本（协议驱动专用）。
     *
     * @return 生效版本返回 true
     */
    public boolean isDefault() {
        return this.defaultVersion;
    }

    /**
     * 获取版本文本
     *
     * @return 获取到的版本文本
     */
    public String getVersionText() {
        return this.isProtocol() ? this.declaredVersion : this.version.displayVersion();
    }

    /**
     * 获取该版本支持的服务端版本范围。
     *
     * <p>协议驱动的范围按版本声明在清单的 {@code targets} 里（同一个协议的不同版本
     * 可能连的是不同代的服务端，例如 MongoDB 4.7.2 能连 2.6、5.16.0 最低 4.2）；
     * JDBC 驱动把范围声明在驱动级，版本行沿用同一份声明。未声明时返回空串。</p>
     *
     * @return 服务端范围文本
     */
    public String getServerRangeText() {
        if (this.isProtocol()) {
            DriverTarget target = this.driverPackage.target(this.getVersionText());
            return target == null ? "" : target.serverRange();
        }
        if (this.driver == null) {
            return "";
        }
        return DriverTarget.range(this.driver.getServerVersionMin(),
                this.driver.getServerVersionMaxExclusive());
    }

    /**
     * 获取该版本的适用说明（清单里 {@code targets} 的 notes）。
     *
     * <p>清单是静态资源，写进去的说明跟不上界面语言，所以当前清单里不再声明
     * {@code notes}：范围（{@link #getServerRangeText()}）本身就是全部说明。
     * 保留读取是为了兼容还带说明的历史清单。</p>
     *
     * @return 适用说明，未声明时为空串
     */
    public String getServerRangeTip() {
        if (!this.isProtocol()) {
            return "";
        }
        DriverTarget target = this.driverPackage.target(this.getVersionText());
        return target == null || target.getNotes() == null ? "" : target.getNotes();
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
            return this.external == null ? "" : ShellProtocolDriverRegistry.sourceOf(this.external);
        }
        return this.version.isLocal() ? "local" : "remote";
    }

    /**
     * 获取状态文本：三种情况分开说——当前生效、已安装但不是生效版本、还没装。
     *
     * @return 状态文本
     */
    public String getStatusText() {
        if (this.defaultVersion) {
            return ShellI18nHelper.driverStatus("default");
        }
        if (!this.isInstalled()) {
            return ShellI18nHelper.driverStatus("missing");
        }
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
