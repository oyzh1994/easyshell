package cn.oyzh.easyshell.driver;

import cn.oyzh.common.driver.DriverPackage;
import cn.oyzh.common.driver.DriverTarget;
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

    /**
     * 支持的服务端版本范围，构造时算好。
     *
     * <p>协议驱动要扫驱动目录才能确定「当前生效版本」，表格每渲染一行扫一次代价太大，
     * 所以只在建行时算一次。</p>
     */
    private final String serverRange;

    /**
     * 当前生效的版本（协议驱动专用）。
     *
     * <p>协议类库一个 JVM 只接得一套，所以「装了三个版本」这件事对用户没有意义，
     * 有意义的是「现在用的是哪一个」——这一列显示它，范围列也用它拼。</p>
     */
    private final String activeVersion;

    private ShellDriverItem(Kind kind, JdbcDriver driver, DriverPackage driverPackage,
                            List<String> installed, String required, String driverClass,
                            String source, Status status, String tip, String activeVersion) {
        this.kind = kind;
        this.driver = driver;
        this.driverPackage = driverPackage;
        this.installed = installed == null ? List.of() : List.copyOf(installed);
        this.required = required;
        this.driverClass = driverClass;
        this.source = source;
        this.status = status;
        this.tip = tip;
        this.activeVersion = kind == Kind.PROTOCOL ? activeVersion : null;
        this.serverRange = resolveServerRange(kind, driver, driverPackage);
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
                driverClass, source, status, "", null);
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
        return of(driverPackage, check, installed, source, null);
    }

    /**
     * 构造协议驱动行。
     *
     * @param driverPackage 协议驱动
     * @param check         版本一致性结论
     * @param installed     已安装版本
     * @param source        代表版本的安装来源
     * @param activeVersion 当前生效版本，由调用方按驱动目录与默认记录算好
     * @return 驱动行
     */
    public static ShellDriverItem of(DriverPackage driverPackage, DriverVersionCheck check,
                                     List<String> installed, String source, String activeVersion) {
        Status status;
        if (installed == null || installed.isEmpty()) {
            status = Status.MISSING;
        } else if (check == null) {
            status = status(installed, driverPackage.getVersion());
        } else {
            status = switch (check.status()) {
                case MATCH -> Status.INSTALLED;
                // policy=none 的协议（mongodb 的三条线互不兼容，没有「正确版本」这回事）
                // 装上了就是可用，选哪条线交给版本列表里的「设为默认」
                case UNCHECKED -> Status.INSTALLED;
                case MISSING -> Status.MISSING;
                default -> Status.UPGRADE;
            };
        }
        return new ShellDriverItem(Kind.PROTOCOL, null, driverPackage, installed,
                driverPackage.getVersion(), driverPackage.getDriverClass(), source, status,
                check == null ? "" : check.describe(), activeVersion);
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
     * 已装版本 / 生效版本文本。
     *
     * <p>协议驱动只报生效的那一个：装了几个版本都只是一套 jar 在用，全列出来反而让人
     * 以为能同时用（还装着哪些去版本列表里看）。JDBC 按连接隔离加载，可以同时用，
     * 所以照旧逗号拼接。</p>
     *
     * @return 版本文本，未安装为 {@code --}
     */
    public String getInstalledText() {
        if (this.isProtocol() && StringUtil.isNotBlank(this.activeVersion)) {
            return this.activeVersion;
        }
        return this.installed.isEmpty() ? "--" : String.join(", ", this.installed);
    }

    /**
     * 当前生效的版本（协议驱动专用）。
     *
     * @return 生效版本号，未安装返回 null
     */
    public String getActiveVersion() {
        return this.activeVersion;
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
     * 获取支持的服务端版本范围。
     *
     * <p>JDBC 把范围声明在驱动级（{@code serverVersionMin} / {@code serverVersionMaxExclusive}），
     * 协议驱动声明在「版本」上（清单的 {@code targets}），因为同一协议的不同版本可能连的是
     * 不同代的服务端。协议驱动只接得一套 jar，所以这里显示的是<b>当前生效版本</b>的范围，
     * 形如 {@code 2.6+ (4.7.2)}：既说明能连多老的服务端，也说明现在用的是哪个版本。</p>
     *
     * @return 服务端范围文本，未声明时为空串
     */
    public String getServerRangeText() {
        return this.serverRange == null ? "" : this.serverRange;
    }

    /**
     * 计算支持的服务端版本范围。
     *
     * @param kind          驱动种类
     * @param driver        JDBC 驱动
     * @param driverPackage 协议驱动
     * @return 范围文本，未声明时为空串
     */
    private String resolveServerRange(Kind kind, JdbcDriver driver, DriverPackage driverPackage) {
        if (kind != Kind.PROTOCOL) {
            if (driver == null) {
                return "";
            }
            return DriverTarget.range(driver.getServerVersionMin(),
                    driver.getServerVersionMaxExclusive());
        }
        if (driverPackage == null || StringUtil.isBlank(this.activeVersion)) {
            return "";
        }
        DriverTarget target = driverPackage.target(this.activeVersion);
        String range = target == null ? "" : target.serverRange();
        return range.isEmpty() ? "" : range + " (" + this.activeVersion + ")";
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
