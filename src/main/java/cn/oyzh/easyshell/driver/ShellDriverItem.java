package cn.oyzh.easyshell.driver;

import cn.oyzh.common.driver.DriverPackage;
import cn.oyzh.common.driver.DriverTarget;
import cn.oyzh.common.driver.DriverVersionCheck;
import cn.oyzh.common.driver.DriverVersionStatus;
import cn.oyzh.common.driver.DriverVersions;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.fx.driver.ShellDriverInstallGroup;
import cn.oyzh.easyshell.jdbc.ShellJdbcHelper;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.db.driver.JdbcDriver;
import cn.oyzh.fx.db.driver.JdbcDriverRegistry;
import cn.oyzh.fx.db.driver.JdbcDriverVersion;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 驱动列表行，统一 JDBC 驱动与协议驱动。
 *
 * <p>一行代表一个驱动（JDBC 是一种数据库类型——分裂的版本线合并成一行，协议是一份声明），
 * 而不是一个安装实例：
 * 已安装的全部版本用逗号拼在一列，要求版本取清单声明的版本，默认版本取当前实际在用的
 * 那一个。前两者一比就得出已安装 / 未安装 / 需升级三种状态。具体版本的打开、验证、移除
 * 在「列表」里做。</p>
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
        UPGRADE,
        /**
         * 有安装记录，但驱动文件缺失、损坏或元数据异常，当前不可用。
         */
        INVALID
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

    /**
     * 当前默认使用的版本：协议取生效版本，JDBC 取用户设的默认版本。
     */
    private final String defaultVersion;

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

    /**
     * 多版本线合并时的统一显示名；单条声明与协议驱动为 null，沿用各自的名字。
     */
    private final String label;

    /**
     * 这一行覆盖的 JDBC 版本线。单条声明时只有它自己；合并时保留全部，
     * 版本列表页据此逐条列出，用户在那里仍能区分 MySQL 5.x / 6+ 这类分裂版本。
     */
    private final List<JdbcDriver> jdbcLines;

    private ShellDriverItem(Kind kind, JdbcDriver driver, DriverPackage driverPackage,
                            List<String> installed, String required, String defaultVersion,
                            String driverClass, String source, Status status, String tip,
                            String activeVersion) {
        this(kind, driver, driverPackage, installed, required, defaultVersion, driverClass,
                source, status, tip, activeVersion, null,
                kind == Kind.JDBC && driver != null ? List.of(driver) : List.of());
    }

    private ShellDriverItem(Kind kind, JdbcDriver driver, DriverPackage driverPackage,
                            List<String> installed, String required, String defaultVersion,
                            String driverClass, String source, Status status, String tip,
                            String activeVersion, String label, List<JdbcDriver> jdbcLines) {
        this.kind = kind;
        this.driver = driver;
        this.driverPackage = driverPackage;
        this.installed = installed == null ? List.of() : List.copyOf(installed);
        this.required = required;
        this.defaultVersion = defaultVersion;
        this.driverClass = driverClass;
        this.source = source;
        this.status = status;
        this.tip = tip;
        this.activeVersion = kind == Kind.PROTOCOL ? activeVersion : null;
        this.serverRange = resolveServerRange(kind, driver, driverPackage);
        this.label = label;
        this.jdbcLines = jdbcLines == null ? List.of() : List.copyOf(jdbcLines);
    }

    /**
     * 构造 JDBC 驱动行，已安装版本从驱动版本线里取。
     *
     * @param driver 驱动
     * @return 驱动行
     */
    public static ShellDriverItem of(JdbcDriver driver) {
        return of(driver, null);
    }

    /**
     * 构造 JDBC 驱动行。
     *
     * @param driver        驱动
     * @param defaultVersion 用户指定的默认版本，未指定为 null
     * @return 驱动行
     */
    public static ShellDriverItem of(JdbcDriver driver, String defaultVersion) {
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
                defaultVersion, driverClass, source, status, "", null);
    }

    /**
     * 构造合并后的 JDBC 驱动行：同一数据库类型的所有版本线只占一行。
     *
     * <p>已安装版本取各版本线的并集；要求版本与默认版本取清单默认线（没声明默认线时取第一条），
     * 状态只要有一条线装对了就算已安装。版本线本身保存在行里，版本列表页照旧逐条给出，
     * 分裂的版本只在安装页与版本列表页可区分。</p>
     *
     * @param lines 同一数据库类型的版本线，不能为空
     * @return 合并后的驱动行
     */
    public static ShellDriverItem ofJdbcGroup(List<JdbcDriver> lines) {
        if (lines == null || lines.isEmpty()) {
            throw new IllegalArgumentException("jdbc lines must not be empty");
        }
        JdbcDriver representative = lines.stream().filter(JdbcDriver::isDefault)
                .findFirst().orElse(lines.getFirst());
        List<ShellDriverItem> lineItems = new ArrayList<>();
        for (JdbcDriver line : lines) {
            JdbcDriverVersion preferred = ShellJdbcDriverDefaults.preferredVersion(line);
            lineItems.add(of(line, preferred == null ? null : preferred.displayVersion()));
        }
        ShellDriverItem main = null;
        List<String> installed = new ArrayList<>();
        for (ShellDriverItem lineItem : lineItems) {
            if (lineItem.driver == representative && main == null) {
                main = lineItem;
            }
            for (String version : lineItem.getInstalledVersions()) {
                if (!installed.contains(version)) {
                    installed.add(version);
                }
            }
        }
        installed.sort((left, right) -> DriverVersions.compare(right, left));
        Status status = lineItems.stream().anyMatch(item -> item.status == Status.INSTALLED)
                ? Status.INSTALLED
                : lineItems.stream().anyMatch(item -> item.status == Status.UPGRADE)
                        ? Status.UPGRADE : Status.MISSING;
        String defaultVersion = main.defaultVersion;
        if (StringUtil.isBlank(defaultVersion)) {
            for (ShellDriverItem lineItem : lineItems) {
                if (StringUtil.isNotBlank(lineItem.defaultVersion)) {
                    defaultVersion = lineItem.defaultVersion;
                    break;
                }
            }
        }
        // 代表线可能恰好没装，来源与驱动类退回任一装过的版本线，否则「来源」列会空白
        String source = main.source;
        String driverClass = main.driverClass;
        if (StringUtil.isBlank(source) || StringUtil.isBlank(driverClass)) {
            for (ShellDriverItem lineItem : lineItems) {
                if (StringUtil.isBlank(source) && StringUtil.isNotBlank(lineItem.source)) {
                    source = lineItem.source;
                }
                if (StringUtil.isBlank(driverClass) && StringUtil.isNotBlank(lineItem.driverClass)) {
                    driverClass = lineItem.driverClass;
                }
            }
        }
        String label = lines.size() > 1 ? ShellDriverInstallGroup.typeLabel(representative) : null;
        return new ShellDriverItem(Kind.JDBC, representative, null, installed, main.required,
                defaultVersion, driverClass, source, status, "", null, label, lines);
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
        return of(driverPackage, check, installed, source, null, null);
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
        return of(driverPackage, check, installed, source, activeVersion, null);
    }

    /**
     * 构造协议驱动行。
     *
     * @param driverPackage  协议驱动
     * @param check          版本一致性结论
     * @param installed      已安装版本
     * @param source         代表版本的安装来源
     * @param activeVersion  当前生效版本，由调用方按驱动目录与默认记录算好
     * @param defaultVersion 当前默认版本，未指定为 null
     * @return 驱动行
     */
    public static ShellDriverItem of(DriverPackage driverPackage, DriverVersionCheck check,
                                     List<String> installed, String source, String activeVersion,
                                     String defaultVersion) {
        return of(driverPackage, check, installed, source, activeVersion, defaultVersion, false);
    }

    /**
     * 构造协议驱动行，可显式指定失效状态。
     *
     * @param driverPackage  协议驱动
     * @param check          版本一致性结论
     * @param installed      已安装版本（含失效记录）
     * @param source         代表版本的安装来源
     * @param activeVersion  当前生效版本，由调用方按驱动目录与默认记录算好
     * @param defaultVersion 当前默认版本，未指定为 null
     * @param invalid        是否存在安装记录但没有任何完好版本
     * @return 驱动行
     */
    public static ShellDriverItem of(DriverPackage driverPackage, DriverVersionCheck check,
                                     List<String> installed, String source, String activeVersion,
                                     String defaultVersion, boolean invalid) {
        Status status;
        if (invalid) {
            status = Status.INVALID;
        } else if (installed == null || installed.isEmpty()) {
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
                driverPackage.getVersion(), defaultVersion, driverPackage.getDriverClass(),
                source, status, invalid ? ShellI18nHelper.driverStatus("invalid")
                        : (check == null ? "" : check.describe()), activeVersion);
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

    /**
     * 获取种类。
     *
     * @return 处理结果。
     */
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

    /**
     * 获取驱动。
     *
     * @return 处理结果。
     */
    public JdbcDriver getDriver() {
        return this.driver;
    }

    /**
     * 这一行覆盖的 JDBC 版本线：合并行会给出全部，供版本列表页逐条展示。
     *
     * @return 版本线列表，协议驱动为空
     */
    public List<JdbcDriver> getJdbcLines() {
        return this.jdbcLines;
    }

    /**
     * 参与搜索的别名：合并行取所有版本线的并集。
     *
     * @return 别名列表
     */
    public List<String> getAliases() {
        if (this.jdbcLines.size() > 1) {
            List<String> aliases = new ArrayList<>();
            for (JdbcDriver line : this.jdbcLines) {
                for (String alias : line.getAliases()) {
                    if (!aliases.contains(alias)) {
                        aliases.add(alias);
                    }
                }
            }
            return aliases;
        }
        return this.isProtocol() ? List.of() : this.driver.getAliases();
    }

    /**
     * 获取驱动Package。
     *
     * @return 处理结果。
     */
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

    /**
     * 获取状态。
     *
     * @return 处理结果。
     */
    public Status getStatus() {
        return this.status;
    }

    /**
     * 获取Tip。
     *
     * @return 处理结果。
     */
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
        if (this.label != null) {
            return this.label;
        }
        return this.isProtocol() ? this.driverPackage.displayName() : this.driver.displayName();
    }

    /**
     * 获取协议/标签显示文本。
     *
     * <p>JDBC 驱动展示 {@code jdbc} 协议标签；协议驱动展示绑定协议标签；两者都追加
     * 清单声明的标准或兼容标签文案。每个驱动要么是标准（{@code standard}，原生级别
     * 支持）、要么是兼容（{@code compat}），不存在其他情况；旧数据未声明时按标准
     * 展示。标签来自清单 {@code drivers.json}，不读取客户端本地元数据，展示文案由 i18n 负责。</p>
     *
     * @return 协议与标签列表
     */
    public List<String> getTags() {
        if (this.isProtocol()) {
            List<String> tags = new ArrayList<>(this.driverPackage.getProtocols());
            for (String tag : ShellJdbcHelper.driverTags(this.driverPackage.getTags())) {
                if (StringUtil.isNotBlank(tag) && !containsIgnoreCase(tags, tag)) {
                    tags.add(ShellI18nHelper.driverTag(tag));
                }
            }
            return tags;
        }
        List<String> tags = new ArrayList<>();
        tags.add(JdbcDriver.PROTOCOL_JDBC);
        for (String tag : this.getTagIds()) {
            if (!JdbcDriver.PROTOCOL_JDBC.equalsIgnoreCase(tag) && !tags.contains(tag)) {
                tags.add(ShellI18nHelper.driverTag(tag));
            }
        }
        return tags;
    }

    /**
     * 获取原始标签 id 列表（协议标签 + 驱动声明的标签），用于搜索与标签过滤匹配。
     *
     * <p>声明标签统一经 {@link ShellJdbcHelper#driverTags(List)} 规范化：
     * 每个驱动要么标准、要么兼容，旧数据缺少标签时默认按标准（原生级别支持）处理。</p>
     *
     * @return 标签 id 列表
     */
    public List<String> getTagIds() {
        if (this.isProtocol()) {
            List<String> tags = new ArrayList<>();
            for (String protocol : this.driverPackage.getProtocols()) {
                if (StringUtil.isNotBlank(protocol) && !containsIgnoreCase(tags, protocol)) {
                    tags.add(protocol);
                }
            }
            for (String tag : ShellJdbcHelper.driverTags(this.driverPackage.getTags())) {
                if (!containsIgnoreCase(tags, tag)) {
                    tags.add(tag);
                }
            }
            return tags;
        }
        List<String> tags = new ArrayList<>();
        tags.add(JdbcDriver.PROTOCOL_JDBC);
        List<String> declared = this.driver == null ? List.of() : this.driver.getTags();
        for (String tag : ShellJdbcHelper.driverTags(declared)) {
            if (!containsIgnoreCase(tags, tag)) {
                tags.add(tag);
            }
        }
        return tags;
    }

    /**
     * 判断标签列表是否包含指定标签（忽略大小写）。
     *
     * @param tags 标签列表
     * @param tag  标签
     * @return 包含返回 true
     */
    private static boolean containsIgnoreCase(List<String> tags, String tag) {
        for (String item : tags) {
            if (item != null && item.equalsIgnoreCase(tag)) {
                return true;
            }
        }
        return false;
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
     * 已安装版本文本：把「已安装版本列表」里的版本号原样列出来。
     *
     * <p>一列讲一件事：这一列只回答「装了哪些」，两类驱动都逗号拼接（从高到低）。
     * 「正在用哪个」由「默认版本」列回答，二者不混在一起——协议驱动虽然一个进程只接
     * 一套 jar，但装了多个版本是事实，藏起来用户会以为只装了一个。</p>
     *
     * @return 版本文本，未安装为 {@code --}
     */
    public String getInstalledText() {
        return this.installed.isEmpty() ? "--" : String.join(", ", this.installed);
    }

    /**
     * 默认版本文本：当前实际会被使用的版本。
     *
     * <p>协议驱动取生效版本（默认记录指定的装了才算，否则回落到推荐 / 已装最高），
     * JDBC 取用户指定的默认版本——它只影响没显式选版本的连接。都没指定时显示 {@code --}，
     * 与「要求版本」列（清单声明的建议版本）刻意分开。</p>
     *
     * @return 版本文本，没有默认版本为 {@code --}
     */
    public String getDefaultVersionText() {
        return StringUtil.isBlank(this.defaultVersion) ? "--" : this.defaultVersion;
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
     * 要求版本文本（清单推荐的版本）。
     *
     * <p>一条驱动声明了多个版本时，这一列只显示<b>推荐的那一个</b>（zookeeper {@code 3.10.0}、
     * mongodb {@code 4.11.5}）：它是「建议版本」，连接前校验与状态都按它算；其余版本是并列的
     * 可选线，装哪个在版本列表里挑。把声明的版本全列出来（{@code 3.10.0 / 3.4.14}）会让人
     * 以为这一行对应多个版本，与「一行一个驱动」的前提相矛盾。</p>
     *
     * @return 版本文本，未声明为 {@code --}
     */
    public String getRequiredText() {
        return StringUtil.isBlank(this.required) ? "--" : this.required;
    }

    /**
     * 清单声明过的全部版本（推荐版本排在最前）。
     *
     * <p>只给搜索用：「要求版本」列只显示推荐的那一个，但用户仍可能按备选版本号来搜
     * （比如想知道哪个协议支持 3.4.14）。</p>
     *
     * @return 版本列表
     */
    public List<String> getDeclaredVersions() {
        if (this.jdbcLines.size() > 1) {
            List<String> versions = new ArrayList<>();
            for (JdbcDriver line : this.jdbcLines) {
                for (JdbcDriverVersion version : line.getVersions()) {
                    if (!versions.contains(version.displayVersion())) {
                        versions.add(version.displayVersion());
                    }
                }
            }
            return versions;
        }
        if (this.isProtocol()) {
            return this.driverPackage.declaredVersions();
        }
        List<String> versions = new ArrayList<>();
        for (JdbcDriverVersion version : this.driver.getVersions()) {
            versions.add(version.displayVersion());
        }
        return versions;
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
     * 不同代的服务端。一行只讲一个版本：装着的是生效版本的范围，没装时是推荐版本的范围。</p>
     *
     * @return 服务端范围文本，未声明时为空串
     */
    public String getServerRangeText() {
        return this.serverRange == null ? "" : this.serverRange;
    }

    /**
     * 计算支持的服务端版本范围。
     *
     * <p>JDBC 把范围声明在驱动级（{@code serverVersionMin} / {@code serverVersionMaxExclusive}），
     * 协议驱动声明在「版本」上（清单的 {@code targets}），因为同一协议的不同版本可能连的是
     * 不同代的服务端。协议驱动的范围跟着<b>一个</b>版本走：装了就是生效版本（{@code <3.5}），
     * 没装就是清单推荐的版本（{@code 3.5+}）——推荐版本才是「要求版本」，两者必须对上。
     * 其余版本的范围在版本列表里逐行给出。</p>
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
        if (driverPackage == null) {
            return "";
        }
        String version = StringUtil.isBlank(this.activeVersion)
                ? driverPackage.getVersion() : this.activeVersion;
        if (StringUtil.isBlank(version)) {
            return "";
        }
        DriverTarget target = driverPackage.target(version);
        return target == null ? "" : target.serverRange();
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
            case INVALID -> ShellI18nHelper.driverStatus("invalid");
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
        if (this.jdbcLines.size() > 1) {
            List<String> coordinates = new ArrayList<>();
            for (JdbcDriver line : this.jdbcLines) {
                if (StringUtil.isNotBlank(line.getMaven()) && !coordinates.contains(line.getMaven())) {
                    coordinates.add(line.getMaven());
                }
            }
            return String.join(" ", coordinates);
        }
        return this.isProtocol() ? this.driverPackage.getMaven() : this.driver.getMaven();
    }

    /**
     * 这一行所有已安装版本实际引用的驱动文件（规范化路径，按路径去重）。
     *
     * <p>同一协议的多个版本常共享类库池里的 jar，去重后只算一次；
     * 统计「占用空间」时按这里的并集累加真实文件大小。</p>
     *
     * @return 文件路径列表，未安装返回空列表
     */
    public List<Path> installedFiles() {
        return this.installedFiles(ShellProtocolDriverRegistry.INSTANCE,
                ShellJdbcDriverContext.REGISTRY);
    }

    /**
     * 按给定的注册表收集这一行所有已安装版本实际引用的驱动文件。
     *
     * @param protocolRegistry 协议驱动注册表
     * @param jdbcRegistry     JDBC 驱动注册表
     * @return 文件路径列表
     */
    List<Path> installedFiles(ShellProtocolDriverRegistry protocolRegistry,
                              JdbcDriverRegistry jdbcRegistry) {
        Map<Path, Path> unique = new LinkedHashMap<>();
        if (this.isProtocol()) {
            if (this.driverPackage != null) {
                for (ShellProtocolDriverRegistry.ExternalVersion external
                        : protocolRegistry.installedVersions(this.driverPackage)) {
                    collectFiles(unique, new ShellDriverVersionItem(this.driverPackage, external)
                            .files(protocolRegistry, jdbcRegistry));
                }
            }
        } else {
            for (JdbcDriver line : this.jdbcLines) {
                for (JdbcDriverVersion version : line.getVersions()) {
                    if (version.isInstalled()) {
                        collectFiles(unique, new ShellDriverVersionItem(line, version)
                                .files(protocolRegistry, jdbcRegistry));
                    }
                }
            }
        }
        return List.copyOf(unique.values());
    }

    /**
     * 把版本引用的文件按规范化路径收进去重集合。
     *
     * @param unique 去重集合
     * @param files  版本引用的文件
     */
    private static void collectFiles(Map<Path, Path> unique, List<Path> files) {
        for (Path file : files) {
            Path key = file.toAbsolutePath().normalize();
            unique.putIfAbsent(key, key);
        }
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
     * 是否处于失效状态：有安装记录但驱动文件缺失/损坏，当前不可用。
     *
     * @return 失效返回 true
     */
    public boolean isInvalid() {
        return this.status == Status.INVALID;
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
     * 是否属于顶部「一键升级」处理范围。
     *
     * <p>批量一键升级只针对外置协议驱动：已安装但版本与清单绑定要求不一致，且能从仓库
     * 下载。JDBC 驱动允许按服务端版本自行选择，不纳入批量强制升级；未安装的走安装流程，
     * 已一致的没有可升级内容，本地导入的没有仓库坐标。</p>
     *
     * @return 属于一键升级范围返回 true
     */
    public boolean isProtocolUpgrade() {
        return this.isProtocol() && (this.isUpgrade() || this.isInvalid())
                && this.isInstallable();
    }

    /**
     * 是否属于顶部「一键安装」处理范围。
     *
     * <p>一键安装把所有尚未处于已安装状态（未安装、需升级、失效）且能从仓库下载的驱动
     * 补齐到清单要求的版本；已安装一致的跳过，本地导入等不能自动下载的也跳过。</p>
     *
     * @return 属于一键安装范围返回 true
     */
    public boolean isPendingInstall() {
        return !this.isInstalled() && this.isInstallable()
                && StringUtil.isNotBlank(this.required);
    }

    /**
     * 操作列安装按钮的文案：未安装是「安装」，版本不一致是「升级」。
     *
     * @return 动作文案
     */
    public String getActionText() {
        return this.isUpgrade() || this.isInvalid()
                ? ShellI18nHelper.driverUpgrade() : ShellI18nHelper.driverInstall();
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
