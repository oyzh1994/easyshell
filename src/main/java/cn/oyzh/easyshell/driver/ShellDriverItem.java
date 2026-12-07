package cn.oyzh.easyshell.driver;

import cn.oyzh.common.driver.DriverPackage;
import cn.oyzh.common.driver.DriverVersionCheck;
import cn.oyzh.common.driver.DriverVersionStatus;
import cn.oyzh.common.driver.DriverVersions;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.db.driver.JdbcDriver;
import cn.oyzh.fx.db.driver.JdbcDriverVersion;

import java.util.ArrayList;
import java.util.List;

/**
 * 驱动列表行，统一 JDBC 驱动与协议驱动。
 *
 * <p>一行代表一个驱动（JDBC 是一个版本线，协议是一份声明），而不是一个安装实例：
 * 已安装的全部版本用逗号拼在一列，要求版本取清单声明的版本，两者一比就得出
 * 已安装 / 未安装 / 需升级三种状态。具体版本的打开、验证、移除在「列表」里做。</p>
 *
 * @author oyzh
 * @since 2026-12-08
 */
public class ShellDriverItem {

    /**
     * 驱动种类。
     */
    public enum Kind {
        /**
         * JDBC 驱动，一个数据库类型可以有多个版本并存。
         */
        JDBC,
        /**
         * 协议驱动，清单声明过的版本可以并存。
         */
        PROTOCOL
    }

    /**
     * 驱动状态。
     */
    public enum Status {
        /**
         * 已安装，且与清单要求的版本一致。
         */
        INSTALLED,
        /**
         * 未安装。
         */
        MISSING,
        /**
         * 已安装，但与清单要求的版本不一致，需要升级。
         */
        UPGRADE
    }

    private final Kind kind;

    private final JdbcDriver driver;

    private final DriverPackage driverPackage;

    /**
     * 已安装版本，按版本从高到低。
     */
    private final List<String> installed;

    /**
     * 清单要求的版本。
     */
    private final String required;

    private final String driverClass;

    /**
     * 代表版本（与要求版本一致的那个）的安装来源。
     */
    private final String source;

    private final Status status;

    private final String tip;

    private ShellDriverItem(Kind kind, JdbcDriver driver, DriverPackage driverPackage,
                            List<String> installed, String required, String driverClass,
                            String source, Status status, String tip) {
        this.kind = kind;
        this.driver = driver;
        this.driverPackage = driverPackage;
        this.installed = installed == null ? List.of() : List.copyOf(installed);
        this.required = required;
        this.driverClass = driverClass;
        this.source = source;
        this.status = status;
        this.tip = tip;
    }

    /**
     * 构造 JDBC 驱动行，已安装版本从驱动版本线里取。
     *
     * @param driver 驱动
     * @return 驱动行
     */
    public static ShellDriverItem of(JdbcDriver driver) {
        List<String> installed = new ArrayList<>();
        String source = null;
        String driverClass = driver.getDriverClass();
        String required = driver.version();
        for (JdbcDriverVersion version : driver.getVersions()) {
            if (!version.isInstalled()) {
                continue;
            }
            installed.add(version.displayVersion());
            boolean matched = StringUtil.isNotBlank(required)
                    && DriverVersions.compare(version.displayVersion(), required) == 0;
            if (source == null || matched) {
                source = version.isLocal() ? "local" : "remote";
                if (StringUtil.isBlank(driverClass)) {
                    driverClass = version.getDriverClass();
                }
            }
        }
        installed.sort((left, right) -> DriverVersions.compare(right, left));
        Status status = status(installed, required);
        return new ShellDriverItem(Kind.JDBC, driver, null, installed, required,
                driverClass, source, status, "");
    }

    /**
     * 构造协议驱动行。
     *
     * @param driverPackage 协议驱动
     * @param check         版本一致性结论
     * @param installed     已安装版本
     * @param source        代表版本的安装来源
     * @return 驱动行
     */
    public static ShellDriverItem of(DriverPackage driverPackage, DriverVersionCheck check,
                                     List<String> installed, String source) {
        Status status;
        if (installed == null || installed.isEmpty()) {
            status = Status.MISSING;
        } else if (check == null) {
            status = status(installed, driverPackage.getVersion());
        } else {
            status = switch (check.status()) {
                case MATCH -> Status.INSTALLED;
                case MISSING -> Status.MISSING;
                default -> Status.UPGRADE;
            };
        }
        return new ShellDriverItem(Kind.PROTOCOL, null, driverPackage, installed,
                driverPackage.getVersion(), driverPackage.getDriverClass(), source, status,
                check == null ? "" : check.describe());
    }

    /**
     * 判定状态。
     *
     * @param installed 已安装版本
     * @param required  要求版本
     * @return 状态
     */
    private static Status status(List<String> installed, String required) {
        if (installed == null || installed.isEmpty()) {
            return Status.MISSING;
        }
        if (StringUtil.isBlank(required)) {
            return Status.INSTALLED;
        }
        for (String version : installed) {
            if (DriverVersions.compare(version, required) == 0) {
                return Status.INSTALLED;
            }
        }
        return Status.UPGRADE;
    }

    public Kind getKind() {
        return this.kind;
    }

    /**
     * 是否协议驱动。
     *
     * @return 协议驱动返回 true
     */
    public boolean isProtocol() {
        return this.kind == Kind.PROTOCOL;
    }

    public JdbcDriver getDriver() {
        return this.driver;
    }

    public DriverPackage getDriverPackage() {
        return this.driverPackage;
    }

    /**
     * 已安装版本。
     *
     * @return 版本列表，按版本从高到低
     */
    public List<String> getInstalledVersions() {
        return this.installed;
    }

    /**
     * 清单要求的版本。
     *
     * @return 版本号
     */
    public String getRequired() {
        return this.required;
    }

    public Status getStatus() {
        return this.status;
    }

    public String getTip() {
        return this.tip;
    }

    /**
     * 获取标识，用于选中与去重。
     *
     * @return 标识
     */
    public String getId() {
        return this.isProtocol() ? this.driverPackage.getId() : this.driver.getId();
    }

    /**
     * 获取类型文本：JDBC 是数据库类型，协议取首个协议标识。
     *
     * @return 类型文本
     */
    public String getType() {
        if (this.isProtocol()) {
            List<String> protocols = this.driverPackage.getProtocols();
            return protocols.isEmpty() ? "" : protocols.getFirst();
        }
        return this.driver.getType();
    }

    /**
     * 获取名称。
     *
     * @return 名称
     */
    public String getName() {
        return this.isProtocol() ? this.driverPackage.displayName() : this.driver.displayName();
    }

    /**
     * 获取协议标签。
     *
     * @return 协议标签，JDBC 固定为 jdbc
     */
    public List<String> getTags() {
        if (this.isProtocol()) {
            return this.driverPackage.getProtocols();
        }
        return List.of(JdbcDriver.PROTOCOL_JDBC);
    }

    /**
     * 获取厂商标签，仅协议驱动使用；只参与搜索，不显示成标签。
     *
     * @return 厂商标签
     */
    public List<String> getVendors() {
        return this.isProtocol() ? this.driverPackage.getVendors() : List.of();
    }

    /**
     * 已安装版本文本，多个版本用逗号分隔。
     *
     * @return 版本文本，未安装为 {@code --}
     */
    public String getInstalledText() {
        return this.installed.isEmpty() ? "--" : String.join(", ", this.installed);
    }

    /**
     * 要求版本文本（清单声明的版本）。
     *
     * @return 版本文本
     */
    public String getRequiredText() {
        return StringUtil.isBlank(this.required) ? "--" : this.required;
    }

    /**
     * 获取驱动类。
     *
     * @return 驱动类
     */
    public String getDriverClass() {
        return this.driverClass == null ? "" : this.driverClass;
    }

    /**
     * 获取来源文本。
     *
     * @return 来源文本
     */
    public String getSourceText() {
        return this.source == null ? "" : this.source;
    }

    /**
     * 获取状态文本。
     *
     * @return 状态文本
     */
    public String getStatusText() {
        return switch (this.status) {
            case INSTALLED -> ShellI18nHelper.driverStatus("installed");
            case MISSING -> ShellI18nHelper.driverStatus("missing");
            case UPGRADE -> ShellI18nHelper.driverStatus("upgrade");
        };
    }

    /**
     * 获取状态说明。
     *
     * @return 状态说明
     */
    public String getStatusTip() {
        if (StringUtil.isNotBlank(this.tip)) {
            return this.tip;
        }
        return this.isProtocol() ? "" : this.driver.getType();
    }

    /**
     * 获取备注。
     *
     * @return 备注
     */
    public String getNotes() {
        if (this.isProtocol()) {
            return this.driverPackage.getNotes();
        }
        return this.driver.remark();
    }

    /**
     * 获取坐标。
     *
     * @return 坐标
     */
    public String getMaven() {
        return this.isProtocol() ? this.driverPackage.getMaven() : this.driver.getMaven();
    }

    /**
     * 是否已安装且版本一致。
     *
     * @return 已安装返回 true
     */
    public boolean isInstalled() {
        return this.status == Status.INSTALLED;
    }

    /**
     * 是否需要升级。
     *
     * @return 需要升级返回 true
     */
    public boolean isUpgrade() {
        return this.status == Status.UPGRADE;
    }

    /**
     * 是否可以从仓库安装或升级。
     *
     * @return 支持返回 true
     */
    public boolean isInstallable() {
        return this.isProtocol() ? this.driverPackage.isAutoDownload()
                : this.driver.isAutoDownload() && StringUtil.isNotBlank(this.required);
    }

    /**
     * 操作列安装按钮的文案：未安装是「安装」，版本不一致是「升级」。
     *
     * @return 动作文案
     */
    public String getActionText() {
        return this.isUpgrade() ? ShellI18nHelper.driverUpgrade() : ShellI18nHelper.driverInstall();
    }

    /**
     * 排序键：数据库驱动在前，协议驱动在后，同组按类型与名称。
     *
     * @return 排序键
     */
    public String getSortKey() {
        return (this.isProtocol() ? "1" : "0") + "|"
                + (this.getType() == null ? "" : this.getType()) + "|"
                + (this.getName() == null ? "" : this.getName());
    }
}
