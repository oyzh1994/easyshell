package cn.oyzh.easyshell.driver;

import cn.oyzh.common.driver.DriverJars;
import cn.oyzh.common.driver.DriverPackage;
import cn.oyzh.common.driver.DriverTarget;
import cn.oyzh.common.driver.DriverVersions;
import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.db.driver.JdbcDriver;
import cn.oyzh.fx.db.driver.JdbcDriverRegistry;
import cn.oyzh.fx.db.driver.JdbcDriverVersion;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * 驱动版本行：驱动页「列表」里展示一个驱动的各个版本。
 *
 * <p>JDBC 与协议驱动共用这一行，操作（设为默认 / 打开 / 验证 / 移除）按种类分流；</p>
 *
 * <ul>
 *   <li><b>JDBC</b>：只列已安装的版本——每套 jar 独立加载，装没装是「能不能用」，
 *       挑版本在连接时也能做。</li>
 *   <li><b>协议</b>：把清单声明的版本全列出来（装没装都列）。类库一次只接得一套，
 *       「从几个版本里选一个」才是用户真正要做的决定，只列已安装的反而把选择藏起来了。</li>
 * </ul>
 *
 * <p>「默认」的含义也按种类分：协议是真正接进应用类路径的那一套，JDBC 是没指定版本的
 * 连接默认用哪一个。</p>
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
     * 是否当前生效的版本。
     *
     * <p>协议驱动是「接进应用类路径的那一个」，JDBC 是「没指定版本的连接默认用哪一个」。</p>
     */
    private final boolean defaultVersion;

    /**
     * 文件大小展示文本，由后台按真实文件计算后回填。
     */
    private final StringProperty sizeText = new SimpleStringProperty();

    /**
     * 构造ShellDriverVersionItem实例（JDBC 版本行，非默认）
     *
     * @param driver  参数
     * @param version 版本
     */
    public ShellDriverVersionItem(JdbcDriver driver, JdbcDriverVersion version) {
        this(driver, version, false);
    }

    /**
     * 构造 JDBC 版本行。
     *
     * @param driver         参数
     * @param version        版本
     * @param defaultVersion 是否默认版本
     */
    public ShellDriverVersionItem(JdbcDriver driver, JdbcDriverVersion version,
                                  boolean defaultVersion) {
        this.driver = driver;
        this.version = version;
        this.driverPackage = null;
        this.declaredVersion = null;
        this.external = null;
        this.defaultVersion = defaultVersion;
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
     * <p>协议驱动的版本由清单声明，装没装都列出来让用户挑：没装的先到安装页装好，再回来选
     * 哪一个生效。这样「从几个版本里选一个」在一个页面里就能完成，不用去猜清单里有哪些版本。</p>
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
     * <p>协议驱动按版本目录判断（清单声明的版本可能还没装）；JDBC 版本行只列已安装的版本，
     * 仍按版本自身的 {@code installed} 判定，避免别处复用这一行时误报。</p>
     *
     * @return 已安装返回 true
     */
    public boolean isInstalled() {
        if (this.isProtocol()) {
            return this.external != null;
        }
        return this.version != null && this.version.isInstalled();
    }

    /**
     * 是否失效版本：有安装记录，但驱动文件缺失/损坏或元数据异常。
     *
     * @return 失效返回 true
     */
    public boolean isInvalid() {
        return this.isProtocol() && this.external != null && !this.external.valid();
    }

    /**
     * 是否默认版本（协议驱动是生效的那一套，JDBC 是连接默认用哪一个）。
     *
     * @return 默认版本返回 true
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
     * 可能连的是不同代的服务端，例如 MongoDB 4.7.2 能连 2.6、5.17.0 最低 4.2）；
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
     * 获取该版本实际占用的驱动文件。
     *
     * <p>按磁盘真实文件定位，不读元数据里记录的大小：协议驱动可能把 jar 放在共享类库池里，
     * 只有版本目录的 {@code meta.json} 列出了引用关系；JDBC 驱动的 jar 都在版本目录内。</p>
     *
     * @return 文件路径列表，未安装或找不到文件时返回空列表
     */
    public List<Path> files() {
        return this.files(ShellProtocolDriverRegistry.INSTANCE, ShellJdbcDriverContext.REGISTRY);
    }

    /**
     * 按给定的注册表定位该版本实际引用的驱动文件。
     *
     * @param protocolRegistry 协议驱动注册表
     * @param jdbcRegistry     JDBC 驱动注册表
     * @return 文件路径列表
     */
    List<Path> files(ShellProtocolDriverRegistry protocolRegistry,
                     JdbcDriverRegistry jdbcRegistry) {
        if (!this.isInstalled()) {
            return List.of();
        }
        if (this.isProtocol()) {
            return protocolRegistry.versionFiles(this.external);
        }
        Path dir = jdbcRegistry.versionDir(this.driver, this.version);
        return dir == null ? List.of() : DriverJars.listJars(dir);
    }

    /**
     * 统计该版本驱动文件的实际总大小（字节）。
     *
     * @return 总字节数，未安装或找不到文件返回 0
     */
    public long fileSize() {
        return fileSize(this.files());
    }

    /**
     * 统计一组文件的实际总大小（字节）。
     *
     * @param files 文件列表
     * @return 总字节数
     */
    public static long fileSize(List<Path> files) {
        long total = 0L;
        if (files == null) {
            return total;
        }
        for (Path file : files) {
            try {
                total += Files.size(file);
            } catch (IOException ex) {
                JulLog.debug("read driver file size failed: " + file, ex);
            }
        }
        return total;
    }

    /**
     * 统计一组驱动当前所有已安装版本实际占用的总大小（字节）。
     *
     * <p>多个版本共享的类库池 jar 按路径去重，只算一次；磁盘上已不存在的文件跳过。</p>
     *
     * @param items 驱动行
     * @return 总字节数
     */
    public static long totalInstalledSize(List<ShellDriverItem> items) {
        return totalInstalledSize(items, ShellProtocolDriverRegistry.INSTANCE,
                ShellJdbcDriverContext.REGISTRY);
    }

    /**
     * 按给定的注册表统计一组驱动当前所有已安装版本实际占用的总大小（字节）。
     *
     * @param items            驱动行
     * @param protocolRegistry 协议驱动注册表
     * @param jdbcRegistry     JDBC 驱动注册表
     * @return 总字节数
     */
    static long totalInstalledSize(List<ShellDriverItem> items,
                                   ShellProtocolDriverRegistry protocolRegistry,
                                   JdbcDriverRegistry jdbcRegistry) {
        Set<Path> unique = new LinkedHashSet<>();
        if (items != null) {
            for (ShellDriverItem item : items) {
                if (item != null) {
                    unique.addAll(item.installedFiles(protocolRegistry, jdbcRegistry));
                }
            }
        }
        return fileSize(List.copyOf(unique));
    }

    /**
     * 获取文件大小展示文本。
     *
     * @return 文件大小文本
     */
    public String getSizeText() {
        return this.sizeText.get();
    }

    /**
     * 设置文件大小展示文本。
     *
     * @param sizeText 文件大小文本
     */
    public void setSizeText(String sizeText) {
        this.sizeText.set(sizeText);
    }

    /**
     * 获取文件大小展示文本属性。
     *
     * @return 属性
     */
    public StringProperty sizeTextProperty() {
        return this.sizeText;
    }

    /**
     * 获取状态文本：三种情况分开说——默认、已安装但不是默认、还没装。
     *
     * @return 状态文本
     */
    public String getStatusText() {
        if (this.isInvalid()) {
            return ShellI18nHelper.driverStatus("invalid");
        }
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
