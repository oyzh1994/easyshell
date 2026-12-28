package cn.oyzh.easyshell.driver;

import cn.oyzh.common.driver.DriverArtifactResolver;
import cn.oyzh.common.driver.DriverFiles;
import cn.oyzh.common.driver.DriverJars;
import cn.oyzh.common.driver.DriverLayout;
import cn.oyzh.common.driver.DriverLibrary;
import cn.oyzh.common.driver.DriverPackage;
import cn.oyzh.common.driver.DriverPackageInstaller;
import cn.oyzh.common.driver.DriverPackages;
import cn.oyzh.common.driver.DriverVersionCheck;
import cn.oyzh.common.driver.DriverVersionEntry;
import cn.oyzh.common.driver.DriverVersionStatus;
import cn.oyzh.common.driver.DriverVersions;
import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.ShellConst;
import cn.oyzh.easyshell.jdbc.ShellJdbcHelper;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.stream.Stream;

/**
 * 非 JDBC 协议驱动的清单与版本一致性检查。
 *
 * <p>清单与 JDBC 驱动共用 {@code /driver/drivers.json}，其中 {@code protocols}
 * 段按协议逐条声明绑定版本与所需类库。协议驱动不随应用发布（应用只在编译期
 * 引用 provider，打包时移除），所以「已安装版本」只认驱动目录里的元数据：
 * 目录不存在即未安装。</p>
 *
 * @author oyzh
 * @since 2026-12-07
 */
public final class ShellProtocolDriverRegistry {

    /**
     * 单例。
     */
    public static final ShellProtocolDriverRegistry INSTANCE = new ShellProtocolDriverRegistry();

    /**
     * 驱动目录。
     */
    private final Path driversDir;

    /**
     * 已解析的协议驱动清单。
     */
    private volatile List<DriverPackage> drivers;

    /**
     * 构造ShellProtocolDriverRegistry实例
     */
    private ShellProtocolDriverRegistry() {
        this(Path.of(ShellConst.getDriverPath()));
    }

    /**
     * 指定驱动目录构造实例，供测试替换为临时目录。
     *
     * @param driversDir 驱动根目录
     */
    ShellProtocolDriverRegistry(Path driversDir) {
        this.driversDir = driversDir;
    }

    /**
     * 驱动根目录。
     *
     * @return 驱动根目录
     */
    public Path driversDir() {
        return this.driversDir;
    }

    /**
     * 获取全部协议驱动，一个协议一条声明。
     *
     * @return 协议驱动列表
     */
    public List<DriverPackage> drivers() {
        if (this.drivers == null) {
            synchronized (this) {
                if (this.drivers == null) {
                    this.drivers = List.copyOf(this.readDrivers());
                }
            }
        }
        return this.drivers;
    }

    /**
     * 按协议查找协议驱动。
     *
     * @param protocol 协议标识
     * @return 协议驱动，未配置返回 null
     */
    public DriverPackage findByProtocol(String protocol) {
        return DriverPackages.findByProtocol(this.drivers(), protocol);
    }

    /**
     * 按协议驱动标识查找。
     *
     * @param id 协议驱动标识
     * @return 协议驱动，未配置返回 null
     */
    public DriverPackage findById(String id) {
        if (StringUtil.isBlank(id)) {
            return null;
        }
        for (DriverPackage driverPackage : this.drivers()) {
            if (id.equalsIgnoreCase(driverPackage.getId())) {
                return driverPackage;
            }
        }
        return null;
    }

    /**
     * 全部协议驱动的版本一致性结论。
     *
     * @return 结论列表
     */
    public List<DriverVersionCheck> checks() {
        List<DriverVersionCheck> checks = new ArrayList<>();
        for (DriverPackage driverPackage : this.drivers()) {
            checks.add(this.check(driverPackage));
        }
        return checks;
    }

    /**
     * 单个协议驱动的版本一致性结论。
     *
     * <p>同一协议可以并存多个版本，判定取代表版本（{@link #representativeVersion}）：
     * 用户指定的默认版本优先，没有就与应用期望一致的优先，再没有才取最高的。</p>
     *
     * @param driverPackage 协议驱动
     * @return 结论
     */
    public DriverVersionCheck check(DriverPackage driverPackage) {
        if (driverPackage == null) {
            return null;
        }
        // 只认驱动目录：协议类库不随应用发布，没装就是未安装。
        // 有安装记录但没有任何完好版本时按未安装结论返回，失效状态由 invalid() 单独给出。
        List<ExternalVersion> valid = this.validVersions(driverPackage);
        String representative = this.representativeVersion(driverPackage, valid);
        return DriverPackages.check(driverPackage, representative);
    }

    /**
     * 协议驱动是否存在安装记录但没有任何完好版本。
     *
     * <p>文件部分缺失、全部缺失、元数据损坏或校验异常都归为失效。失效不是未安装：
     * 目录和记录还在，需要展示为「失效」并引导重新安装/升级，而不是当成从没装过。</p>
     *
     * @param driverPackage 协议驱动
     * @return 没有任何可用版本返回 true
     */
    public boolean invalid(DriverPackage driverPackage) {
        if (driverPackage == null || !Files.isDirectory(this.driversDir)) {
            return false;
        }
        List<ExternalVersion> versions = this.installedVersions(driverPackage);
        if (versions.isEmpty()) {
            return false;
        }
        for (ExternalVersion version : versions) {
            if (version.valid()) {
                return false;
            }
        }
        return true;
    }

    /**
     * 某个协议是否处于失效状态。
     *
     * @param protocol 协议标识或连接类型
     * @return 失效返回 true
     */
    public boolean invalid(String protocol) {
        DriverPackage active = this.activeDriver(protocolOf(protocol));
        return active != null && this.invalid(active);
    }

    /**
     * 失效原因说明，用于日志与提示。
     *
     * @param driverPackage 协议驱动
     * @return 原因，未失效返回空串
     */
    public String invalidReason(DriverPackage driverPackage) {
        if (driverPackage == null) {
            return "";
        }
        for (ExternalVersion version : this.installedVersions(driverPackage)) {
            if (!version.valid() && StringUtil.isNotBlank(version.problem())) {
                return version.version() + ": " + version.problem();
            }
        }
        return "";
    }

    /**
     * 版本记录里完好的那些。
     *
     * @param driverPackage 协议驱动
     * @return 完好版本列表，按版本从高到低
     */
    private List<ExternalVersion> validVersions(DriverPackage driverPackage) {
        List<ExternalVersion> versions = new ArrayList<>();
        for (ExternalVersion version : this.installedVersions(driverPackage)) {
            if (version.valid()) {
                versions.add(version);
            }
        }
        return versions;
    }

    /**
     * 协议驱动的代表版本：真正会被接进应用类路径的那一套。
     *
     * <p>顺序是「用户指定的默认版本 → 清单策略挑出的版本」：协议类库一个 JVM 只装得下一套
     * （同名类先命中者胜），装了几个版本反倒容易让人误以为可以同时用，所以必须有个确定的
     * 结论。指定的版本被移除后回落到清单策略，不让整条协议因为一条记录变成不可用。</p>
     *
     * @param driverPackage 协议驱动
     * @return 代表版本号，未安装返回 null
     */
    public String representativeVersion(DriverPackage driverPackage) {
        return this.representativeVersion(driverPackage, this.validVersions(driverPackage));
    }

    /**
     * 从给定的已安装版本里挑代表版本。
     *
     * @param driverPackage 协议驱动
     * @param versions      已安装版本，按版本从高到低
     * @return 代表版本号，未安装返回 null
     */
    private String representativeVersion(DriverPackage driverPackage, List<ExternalVersion> versions) {
        if (driverPackage == null || versions == null || versions.isEmpty()) {
            return null;
        }
        String preferred = ShellDriverDefaults.versionOf(this.driversDir, driverPackage.getId());
        if (StringUtil.isNotBlank(preferred)) {
            for (ExternalVersion version : versions) {
                if (DriverVersions.compare(version.version(), preferred) == 0) {
                    return version.version();
                }
            }
            JulLog.debug("protocol driver default version is not installed, falling back: "
                    + driverPackage.getId() + ", " + preferred);
        }
        // 没指定默认时：先找清单声明的那一个（它是「要求版本」，用户期望开箱即用），
        // 声明的版本没装才回落到已装最高的。policy=none 的多版本线（mongodb）也一样：
        // policy 只决定「版本对不对」，不决定「用哪个」——连接总要有一个确定的 jar。
        String expected = driverPackage.getVersion();
        if (StringUtil.isNotBlank(expected)) {
            for (ExternalVersion version : versions) {
                if (DriverVersions.compare(version.version(), expected) == 0) {
                    return version.version();
                }
            }
        }
        List<String> installed = new ArrayList<>(versions.size());
        for (ExternalVersion version : versions) {
            installed.add(version.version());
        }
        return DriverPackages.chooseInstalled(null, driverPackage.versionPolicy(), installed);
    }

    /**
     * 已为协议驱动装好的全部外部版本目录，按版本从高到低。
     *
     * @param driverPackage 协议驱动
     * @return 版本目录信息，未安装返回空列表
     */
    public List<ExternalVersion> installedVersions(DriverPackage driverPackage) {
        if (driverPackage == null || !Files.isDirectory(this.driversDir)) {
            return List.of();
        }
        List<Match> exact = new ArrayList<>();
        List<Match> loose = new ArrayList<>();
        try (Stream<Path> stream = Files.list(this.driversDir)) {
            for (Path dir : stream.filter(Files::isDirectory).toList()) {
                Match match;
                try {
                    match = this.readExternalVersion(driverPackage, dir);
                } catch (Exception ex) {
                    JulLog.debug("read protocol driver directory failed: " + dir, ex);
                    continue;
                }
                if (match == null) {
                    continue;
                }
                (match.exact() ? exact : loose).add(match);
            }
        } catch (IOException ex) {
            JulLog.debug("scan protocol driver directories failed", ex);
            return List.of();
        }
        // 标识精确命中的优先，但「单协议目录」也一起收：同一个协议只有一条声明时按协议认领不会串，
        // 还能接住历史目录（zookeeper 3.4 合并进同一条驱动线后，老的 zookeeper34 目录仍算已安装）
        List<ExternalVersion> versions = new ArrayList<>();
        for (Match match : exact) {
            versions.add(match.version());
        }
        for (Match match : loose) {
            ExternalVersion existing = findVersion(versions, match.version().version());
            if (existing == null) {
                versions.add(match.version());
            } else if (!existing.valid() && match.version().valid()) {
                versions.set(versions.indexOf(existing), match.version());
            }
        }
        versions.sort((left, right) -> {
            int compare = DriverVersions.compare(right.version(), left.version());
            return compare != 0 ? compare : Long.compare(right.installedAt(), left.installedAt());
        });
        return versions;
    }

    /**
     * 已为协议驱动装好的代表版本目录（也就是真正生效的那一套）。
     *
     * @param driverPackage 协议驱动
     * @return 版本目录信息，未安装返回 null
     */
    public ExternalVersion installedVersion(DriverPackage driverPackage) {
        String chosen = this.representativeVersion(driverPackage);
        if (chosen == null) {
            return null;
        }
        for (ExternalVersion version : this.installedVersions(driverPackage)) {
            if (version.valid() && DriverVersions.compare(version.version(), chosen) == 0) {
                return version;
            }
        }
        return null;
    }

    /**
     * 下载并安装协议驱动，使用清单推荐版本。
     *
     * <p>仓库地址与镜像沿用 JDBC 驱动页的配置，保证两种驱动的下载来源一致。</p>
     *
     * @param driverPackage 协议驱动
     * @param progress      进度回调，可为 null
     * @return 安装结果
     * @throws Exception 坐标非法、依赖解析或下载失败
     */
    public DriverPackageInstaller.Installed install(DriverPackage driverPackage,
                                                     Consumer<String> progress) throws Exception {
        return this.install(driverPackage,
                driverPackage == null ? null : driverPackage.getVersion(), progress);
    }

    /**
     * 下载并安装协议驱动的指定版本。
     *
     * @param driverPackage 协议驱动
     * @param version       安装版本，必须在清单声明的版本内
     * @param progress      进度回调，可为 null
     * @return 安装结果
     * @throws Exception 版本未声明、坐标非法、依赖解析或下载失败
     */
    public DriverPackageInstaller.Installed install(DriverPackage driverPackage, String version,
                                                     Consumer<String> progress) throws Exception {
        if (driverPackage == null) {
            throw new IllegalArgumentException("driver package is required");
        }
        return DriverPackageInstaller.install(this.driversDir,
                ShellJdbcDriverContext.REGISTRY.registryBase(),
                ShellJdbcDriverContext.REGISTRY.mirrors(),
                driverPackage, version, progress);
    }

    /**
     * 查询协议的版本一致性结论。
     *
     * @param protocol 协议标识
     * @return 结论，未配置该协议时返回 null
     */
    public DriverVersionCheck checkByProtocol(String protocol) {
        // 连接类型先归一到协议，MinIO/COS/OSS/OBS 都落到 s3 上
        return this.check(this.activeDriver(protocolOf(protocol)));
    }

    /**
     * 某个协议是否已经装过驱动。
     *
     * <p>连接表单的「自动」选项永远只有一项，不能用下拉项数量判断装没装；
     * 这里按驱动目录给出确定结论，已装但与清单版本不一致也算已安装。</p>
     *
     * @param protocol 协议标识或连接类型
     * @return 装过返回 true
     */
    public boolean installed(String protocol) {
        DriverPackage active = this.activeDriver(protocolOf(protocol));
        return active != null && !this.installedVersions(active).isEmpty();
    }

    /**
     * 连接时应使用的驱动声明：同一协议有多条驱动时按已安装情况挑选。
     *
     * <p>正常情况下一个协议只有一条声明，多版本在同一条声明内部由「已装 + 默认记录」挑选。
     * 但协议类库只能接一套，若将来某个协议真被拆成两条互不兼容的驱动线（历史上 zookeeper
     * 3.4 与 3.5+ 就拆过，现已合并为一条声明下的两个版本），按协议直接取第一条会把只装了
     * 另一条的用户误判成缺驱动。选择顺序：用户指定的默认线 → 版本匹配（已安装且与清单一致）
     * 的那条 → 已安装的那条 → 都没装才回退到首条（默认驱动线）用于引导安装。</p>
     *
     * @param protocol 协议标识
     * @return 驱动声明，未配置返回 null
     */
    public DriverPackage activeDriver(String protocol) {
        if (StringUtil.isBlank(protocol)) {
            return null;
        }
        List<DriverPackage> candidates = new ArrayList<>();
        for (DriverPackage driverPackage : this.drivers()) {
            if (driverPackage.binds(protocol.trim())) {
                candidates.add(driverPackage);
            }
        }
        if (candidates.isEmpty()) {
            return null;
        }
        if (candidates.size() == 1) {
            return candidates.getFirst();
        }
        // 用户「设为默认」指到哪条线就哪条线：三条线绑同一个协议时，只有一套 jar 能生效，
        // 这条记录是唯一能表达「我要 3.4 而不是 3.5」的地方
        for (DriverPackage driverPackage : candidates) {
            if (StringUtil.isNotBlank(ShellDriverDefaults.versionOf(this.driversDir,
                    driverPackage.getId())) && !this.validVersions(driverPackage).isEmpty()) {
                return driverPackage;
            }
        }
        // 优先清单声明版本已经装好的那条
        for (DriverPackage driverPackage : candidates) {
            DriverVersionCheck check = this.check(driverPackage);
            if (check != null && check.status() == DriverVersionStatus.MATCH) {
                return driverPackage;
            }
        }
        // 其次已装但版本不一致的那条（让 mismatch 提示指向用户实际装的驱动线）
        for (DriverPackage driverPackage : candidates) {
            if (!this.validVersions(driverPackage).isEmpty()) {
                return driverPackage;
            }
        }
        // 都没装：首条是默认驱动线
        return candidates.getFirst();
    }

    /**
     * 某个协议当前真正在用的版本。
     *
     * <p>与 {@link #representativeVersion} 的差别：后者只看一条驱动声明内部装了几个版本，
     * 而一个协议理论上可以拆成多条互不兼容的驱动线，同一时刻只有一条线在跑。判断
     * 「换版本要不要重启」必须按这个口径——否则在另一条线里选它自己的版本会被算成
     * 「版本没变、不用重启」，实际换的是整套 jar。</p>
     *
     * @param protocol 协议标识
     * @return 生效版本号，一条线都没装返回 null
     */
    public String activeVersion(String protocol) {
        DriverPackage active = this.activeDriver(protocol);
        return active == null ? null : this.representativeVersion(active);
    }

    /**
     * 这条驱动声明是不是它所绑定协议的「当前驱动线」。
     *
     * <p>一个协议可以有多条驱动线，但类库一个 JVM 只接得下一套，所以被判为生效线的那条
     * 才真正参与类路径；其余线即使装着，也只是「备着」。版本列表的「默认」标记据此判断，
     * 避免两条线同时显示成默认。</p>
     *
     * <p>多版本共存是同一条声明内部的事（zookeeper 3.10 与 3.4、mongodb 三条线都是这样），
     * 那条路径由 {@link #representativeVersion} 处理，不经过这里。</p>
     *
     * @param driverPackage 协议驱动
     * @return 是当前驱动线返回 true
     */
    public boolean isActiveLine(DriverPackage driverPackage) {
        if (driverPackage == null) {
            return false;
        }
        List<String> protocols = driverPackage.getProtocols();
        if (protocols.isEmpty()) {
            return true;
        }
        for (String protocol : protocols) {
            DriverPackage active = this.activeDriver(protocol);
            if (active == null || !active.getId().equalsIgnoreCase(driverPackage.getId())) {
                return false;
            }
        }
        return true;
    }

    /**
     * 把某个协议驱动的指定版本设为默认（真正生效的那一套）。
     *
     * <p>同一个协议的多条驱动线共用「只能生效一条」这条硬约束，所以设默认时要顺手把同协议的
     * 其它线的记录清掉：留着两条记录会出现「两条线都显示默认」而实际只接了一套的矛盾。</p>
     *
     * @param driverPackage 协议驱动
     * @param version       版本号
     */
    public void setDefaultVersion(DriverPackage driverPackage, String version) {
        if (driverPackage == null || StringUtil.isBlank(version)) {
            return;
        }
        for (DriverPackage other : this.drivers()) {
            if (other.getId().equalsIgnoreCase(driverPackage.getId())) {
                continue;
            }
            if (this.sharesProtocol(other, driverPackage)) {
                ShellDriverDefaults.clearVersion(this.driversDir, other.getId());
            }
        }
        ShellDriverDefaults.setVersion(this.driversDir, driverPackage.getId(), version);
    }

    /**
     * 两条驱动声明是否绑定同一个协议。
     *
     * @param left  驱动声明
     * @param right 驱动声明
     * @return 有共同协议返回 true
     */
    private boolean sharesProtocol(DriverPackage left, DriverPackage right) {
        for (String protocol : left.getProtocols()) {
            if (right.binds(protocol)) {
                return true;
            }
        }
        return false;
    }

    /**
     * 把连接类型归一到协议标识。
     *
     * <p>对象存储整族都是 {@code s3} 协议，MinIO、COS、OSS、OBS、RustFS 只是
     * 不同后端；连接类型是用户看到的入口，协议才是决定依赖闭包的单位。</p>
     *
     * @param connectType 连接类型
     * @return 协议标识
     */
    public static String protocolOf(String connectType) {
        if (StringUtil.isBlank(connectType)) {
            return "";
        }
        String type = connectType.trim().toLowerCase(Locale.ROOT);
        return switch (type) {
            case "s3", "minio", "cos", "oss", "obs", "rustfs" -> "s3";
            // 历史连接里 zk 与 zookeeper 两种 type 并存（ShellConnect#isZKType 两者都认）。
            // 不归一的话 ZK 连接查不到驱动的 protocols，守卫会当成「不需要驱动」放行，
            // 发行包里 zk 类又已被 excludes 排除，真正 new ZooKeeper 时抛 NoClassDefFoundError。
            case "zk" -> "zookeeper";
            // 统一 Etcd 协议默认/子版本为 v3 时仍沿用 etcdv3 驱动包，v2 由内置 base-etcd 实现不经驱动门控
            case "etcd" -> "etcdv3";
            default -> type;
        };
    }

    /**
     * 协议驱动的安装来源。
     *
     * @param driverPackage 协议驱动
     * @return remote、local；未安装返回 null
     */
    public String sourceOf(DriverPackage driverPackage) {
        ExternalVersion external = this.installedVersion(driverPackage);
        return external == null ? null : sourceOf(external);
    }

    /**
     * 版本目录的安装来源。
     *
     * @param external 版本目录信息
     * @return remote、local
     */
    public static String sourceOf(ExternalVersion external) {
        if (external == null || external.dir() == null) {
            return null;
        }
        String name = external.dir().getFileName().toString();
        return name.contains("-" + DriverVersionEntry.SOURCE_LOCAL + "-") ? "local" : "remote";
    }

    /**
     * 某个已安装版本实际引用的驱动文件。
     *
     * <p>新布局的 jar 在共享类库池里，按 {@code meta.json} 的 {@code files} 清单还原；
     * 历史布局的 jar 直接放在版本目录内，由 {@link DriverLibrary#installedJars} 回落处理。</p>
     *
     * @param external 已安装版本
     * @return 文件路径列表，未安装或找不到文件时返回空列表
     */
    public List<Path> versionFiles(ExternalVersion external) {
        if (external == null || external.dir() == null) {
            return List.of();
        }
        return DriverLibrary.installedJars(this.driversDir, external.dir());
    }

    /**
     * 移除协议驱动：删掉代表版本的目录。
     *
     * <p>只删驱动目录（{@code meta.json} 所在的版本目录），共享类库池里的 jar 保留：
     * 同一个 jar 可能还被其他协议引用，删掉会让它们一起失效。</p>
     *
     * @param driverPackage 协议驱动
     * @return 删除成功返回 true，未安装返回 false
     * @throws IOException 删除失败
     */
    public boolean remove(DriverPackage driverPackage) throws IOException {
        ExternalVersion external = this.installedVersion(driverPackage);
        return external != null && this.remove(driverPackage, external.version());
    }

    /**
     * 移除协议驱动的指定版本。
     *
     * @param driverPackage 协议驱动
     * @param version       版本号
     * @return 删除成功返回 true，该版本未安装返回 false
     * @throws IOException 删除失败
     */
    public boolean remove(DriverPackage driverPackage, String version) throws IOException {
        if (driverPackage == null || StringUtil.isBlank(version)) {
            return false;
        }
        ExternalVersion target = null;
        for (ExternalVersion external : this.installedVersions(driverPackage)) {
            if (version.trim().equals(external.version())) {
                target = external;
                break;
            }
        }
        if (target == null || target.dir() == null) {
            return false;
        }
        Path root = this.driversDir;
        Path dir;
        // 只允许删除驱动根目录内的版本目录，软链接逃逸同样拒绝
        try {
            dir = DriverFiles.ensureUnder(root, target.dir());
            if (dir.equals(root.toAbsolutePath().normalize())) {
                throw new IOException("refuse to remove drivers root");
            }
        } catch (IOException ex) {
            throw new IOException("refuse to remove directory outside drivers root: "
                    + target.dir(), ex);
        }
        DriverPackageInstaller.deleteDirectory(dir);
        // 删的正是默认版本时把记录一起清掉，否则记录会一直指着一个不存在的版本
        String preferred = ShellDriverDefaults.versionOf(this.driversDir, driverPackage.getId());
        if (StringUtil.isNotBlank(preferred) && DriverVersions.compare(version, preferred) == 0) {
            ShellDriverDefaults.clearVersion(this.driversDir, driverPackage.getId());
        }
        JulLog.info("removed protocol driver: " + driverPackage.getId() + ", " + version
                + ", " + dir.getFileName());
        return true;
    }

    /**
     * 导入本地的协议驱动（只接受清单声明的版本）。
     *
     * <p>协议类库与应用编译期版本强绑定，因此这一入口只接受清单声明的版本：
     * 版本不一致直接拒绝，避免导入一份用不了的 jar。jar 会放进共享类库池，
     * 包目录只写元数据。</p>
     *
     * @param driverPackage 协议驱动
     * @param source        本地 jar 或包含 jar 的目录
     * @param driverClass   驱动类，可为空
     * @return 导入结果
     * @throws Exception 文件缺失、版本不一致或写入失败
     */
    public DriverPackageInstaller.Installed importLocal(DriverPackage driverPackage, Path source,
                                                        String driverClass) throws Exception {
        return this.importLocal(driverPackage, source, driverClass, false);
    }

    /**
     * 导入本地的协议驱动。
     *
     * <p>{@code allowUndeclared} 为 true 时不再卡清单声明的版本：jar 里读到什么版本
     * 就按什么版本落盘，是否兼容由调用方在提交前提醒用户自行决定。</p>
     *
     * @param driverPackage   协议驱动
     * @param source          本地 jar 或包含 jar 的目录
     * @param driverClass     驱动类，可为空
     * @param allowUndeclared 是否允许清单未声明的版本
     * @return 导入结果
     * @throws Exception 文件缺失、读不到版本或写入失败
     */
    public DriverPackageInstaller.Installed importLocal(DriverPackage driverPackage, Path source,
                                                        String driverClass,
                                                        boolean allowUndeclared) throws Exception {
        if (driverPackage == null || StringUtil.isBlank(driverPackage.getId())) {
            throw new IllegalArgumentException("invalid driver package");
        }
        if (source == null || !Files.exists(source)) {
            throw new IllegalArgumentException("driver file not found: " + source);
        }
        String version = this.detectVersion(driverPackage, source);
        if (version == null && allowUndeclared) {
            version = this.detectAnyVersion(source);
        }
        Path jar = version == null ? null : this.mainJar(source, version);
        if (jar == null) {
            throw new IllegalStateException(allowUndeclared
                    ? ShellI18nHelper.driverImportVersionUnknown()
                    : ShellI18nHelper.driverImportVersionOnly(
                    String.join("/", driverPackage.declaredVersions())));
        }
        String coordinate = DriverPackageInstaller.coordinate(driverPackage, version);
        Path target = DriverLibrary.path(this.driversDir, coordinate);
        if (target == null) {
            throw new IllegalStateException("invalid driver package coordinate: " + coordinate);
        }
        Files.createDirectories(target.getParent());
        Files.copy(jar, target, StandardCopyOption.REPLACE_EXISTING);
        Path versionDir = DriverLayout.versionDir(this.driversDir, driverPackage.getId(),
                DriverVersionEntry.SOURCE_LOCAL, version, driverPackage.getJdkTarget());
        Files.createDirectories(versionDir);
        JSONObject metadata = DriverPackageInstaller.metadata(driverPackage, version, coordinate,
                target.getFileName().toString(),
                List.of(new DriverArtifactResolver.ResolvedArtifact(coordinate, true)),
                this.driversDir, DriverVersionEntry.SOURCE_LOCAL);
        DriverPackageInstaller.writeMetadata(versionDir, metadata);
        JulLog.info("imported protocol driver: " + driverPackage.getId() + ", " + version);
        return new DriverPackageInstaller.Installed(versionDir, version, coordinate,
                target.getFileName().toString(),
                List.of(target.getFileName().toString()), 0, 1);
    }

    /**
     * 探测本地 jar 的版本，供导入页在提交前判断是否需要提醒。
     *
     * <p>先按清单声明的版本匹配；没命中时回退到 jar 自报的版本，
     * 这样「清单没声明过的版本」也能被识别出来并提示用户。</p>
     *
     * @param driverPackage 协议驱动
     * @param source        本地文件或目录
     * @return 版本号，读不到返回 null
     * @throws IOException 读取目录失败
     */
    public String probeLocalVersion(DriverPackage driverPackage, Path source) throws IOException {
        if (driverPackage == null || source == null) {
            return null;
        }
        String declared = this.detectVersion(driverPackage, source);
        return declared != null ? declared : this.detectAnyVersion(source);
    }

    /**
     * 取目录里第一个能读出自身版本的 jar 的版本。
     *
     * @param source 本地文件或目录
     * @return 版本号，读不到返回 null
     * @throws IOException 读取目录失败
     */
    private String detectAnyVersion(Path source) throws IOException {
        for (Path jar : this.listJars(source)) {
            String actual = DriverJars.readVersion(jar);
            if (StringUtil.isNotBlank(actual)) {
                return actual.trim();
            }
        }
        return null;
    }

    /**
     * 从本地文件中挑出与清单声明版本一致的主制品版本。
     *
     * @param driverPackage 协议驱动
     * @param source        本地文件或目录
     * @return 命中的声明版本，未命中返回 null
     * @throws IOException 读取目录失败
     */
    private String detectVersion(DriverPackage driverPackage, Path source) throws IOException {
        List<Path> jars = this.listJars(source);
        for (String declared : driverPackage.declaredVersions()) {
            for (Path jar : jars) {
                String actual = DriverJars.readVersion(jar);
                if (StringUtil.isNotBlank(actual)
                        && DriverVersions.compare(actual, declared) == 0) {
                    return declared;
                }
            }
        }
        return null;
    }

    /**
     * 列出本地文件或目录中的 jar。
     *
     * @param source 本地文件或目录
     * @return jar 列表
     * @throws IOException 读取目录失败
     */
    private List<Path> listJars(Path source) throws IOException {
        List<Path> jars = new ArrayList<>();
        if (Files.isDirectory(source)) {
            try (Stream<Path> stream = Files.list(source)) {
                stream.filter(Files::isRegularFile)
                        .filter(path -> path.getFileName().toString()
                                .toLowerCase(Locale.ROOT).endsWith(".jar"))
                        .forEach(jars::add);
            }
        } else {
            jars.add(source);
        }
        return jars;
    }

    /**
     * 从本地文件或目录中挑出与指定版本一致的主制品。
     *
     * @param source   本地文件或目录
     * @param expected 绑定版本
     * @return 主制品 jar，未找到返回 null
     * @throws IOException 读取目录失败
     */
    private Path mainJar(Path source, String expected) throws IOException {
        for (Path jar : this.listJars(source)) {
            String actual = DriverJars.readVersion(jar);
            if (StringUtil.isNotBlank(actual)
                    && DriverVersions.compare(actual, expected) == 0) {
                return jar;
            }
        }
        return null;
    }

    /**
     * 已安装版本里是否有该版本号。
     *
     * @param versions 已安装版本
     * @param version  版本号
     * @return 命中返回该版本信息，没有返回 null
     */
    private static ExternalVersion findVersion(List<ExternalVersion> versions, String version) {
        for (ExternalVersion external : versions) {
            if (DriverVersions.compare(external.version(), version) == 0) {
                return external;
            }
        }
        return null;
    }

    /**
     * 读取单个目录的版本，目录与协议驱动不匹配时返回 null。
     *
     * @param driverPackage 协议驱动
     * @param dir           版本目录
     * @return 匹配结果，不匹配返回 null
     */
    private Match readExternalVersion(DriverPackage driverPackage, Path dir) {
        JSONObject root = DriverPackageInstaller.readMetadata(dir);
        if (root == null) {
            // 元数据缺失或损坏：目录名能识别出本驱动时不能当「没装」，否则 lib 被删、
            // meta.json 被破坏后列表会凭空消失一条驱动；记为失效让用户看到并重装。
            return this.readBrokenVersion(driverPackage, dir, "metadata missing or unreadable");
        }
        String version = root.getString("version");
        String id = root.getString("id");
        boolean exact = StringUtil.isNotBlank(id) && driverPackage.getId().equalsIgnoreCase(id);
        // 标识不一致时只认「单协议 + 该协议只有一条驱动声明」的共享目录。
        // 同一协议真的拆成多条驱动线时，loose 匹配会把别人的目录算到自己头上、被误判成需升级，
        // 所以那种情况只认 id 精确命中；只有一条声明时按协议认领是安全的，还能接住
        // 历史目录（zookeeper 3.4 合并进同一条驱动线后，老的 zookeeper34 目录仍算已安装）。
        if (!exact && (!isSingleProtocol(root, driverPackage)
                || !hasSingleDeclaration(driverPackage.getProtocols()))) {
            return null;
        }
        if (StringUtil.isBlank(version)) {
            version = versionFromDirName(dir);
        }
        if (StringUtil.isBlank(version)) {
            return null;
        }
        String problem = this.integrityProblem(root, dir);
        ExternalVersion external = new ExternalVersion(version.trim(), dir,
                root.getLongValue("installedAt"),
                StringUtil.isBlank(problem), problem == null ? "" : problem);
        return new Match(external, exact);
    }

    /**
     * 读取无法解析元数据的目录：目录名能认出归属时记为失效版本。
     *
     * @param driverPackage 协议驱动
     * @param dir           版本目录
     * @param problem       失效原因
     * @return 匹配结果，目录名无归属时返回 null
     */
    private Match readBrokenVersion(DriverPackage driverPackage, Path dir, String problem) {
        DriverLayout.DirName name = DriverLayout.parse(dir.getFileName().toString());
        if (name == null || StringUtil.isBlank(name.identifier())) {
            return null;
        }
        boolean exact = driverPackage.getId().equalsIgnoreCase(name.identifier());
        if (!exact && (!driverPackage.binds(name.identifier())
                || !hasSingleDeclaration(driverPackage.getProtocols()))) {
            return null;
        }
        String version = normalizeExternalVersion(name.version());
        if (StringUtil.isBlank(version)) {
            return null;
        }
        ExternalVersion external = new ExternalVersion(version, dir, 0L, false, problem);
        return new Match(external, exact);
    }

    /**
     * 从版本目录名里取版本号。
     *
     * @param dir 版本目录
     * @return 版本号，无法识别返回空串
     */
    private static String versionFromDirName(Path dir) {
        if (dir == null || dir.getFileName() == null) {
            return "";
        }
        DriverLayout.DirName name = DriverLayout.parse(dir.getFileName().toString());
        return name == null ? "" : normalizeExternalVersion(name.version());
    }

    /**
     * 规整从目录名解析出的版本号，去掉目录布局附加的 JDK 后缀。
     *
     * @param version 原始版本片段
     * @return 版本号
     */
    private static String normalizeExternalVersion(String version) {
        if (StringUtil.isBlank(version)) {
            return "";
        }
        String value = version.trim();
        int jdk = value.indexOf("-jdk");
        if (jdk > 0) {
            value = value.substring(0, jdk);
        }
        String normalized = DriverLayout.normalizeVersion(value);
        return StringUtil.isBlank(normalized) ? value : normalized;
    }

    /**
     * 校验版本目录引用的类库文件是否完好。
     *
     * <p>新布局按元数据 {@code files} 逐项核对共享类库池：文件必须存在、非空，
     * 且记录了大小时要与记录一致（下载中断/截断也能识别）。历史布局没有
     * {@code files}，回落为要求版本目录内至少有一个非空 jar。元数据缺失、
     * 路径越界、读取异常等一律按失效处理，不能因为读不出来就当成可用。</p>
     *
     * @param root       版本元数据
     * @param versionDir 版本目录
     * @return 问题说明，完好返回空串
     */
    private String integrityProblem(JSONObject root, Path versionDir) {
        try {
            JSONArray files = root.getJSONArray("files");
            if (files != null && !files.isEmpty()) {
                int missing = 0;
                int damaged = 0;
                List<String> details = new ArrayList<>();
                for (int i = 0; i < files.size(); i++) {
                    JSONObject entry = files.getJSONObject(i);
                    String relative = entry == null ? null : entry.getString("path");
                    Path file = DriverLibrary.resolve(this.driversDir, relative);
                    if (file == null || !Files.isRegularFile(file)) {
                        missing++;
                        if (details.size() < 3) {
                            details.add(String.valueOf(relative));
                        }
                        continue;
                    }
                    long expected = entry == null ? 0L : entry.getLongValue("size");
                    try {
                        long actual = Files.size(file);
                        if (actual <= 0L || (expected > 0L && actual != expected)) {
                            damaged++;
                            if (details.size() < 3) {
                                details.add(relative + " (size " + actual
                                        + (expected > 0L ? "/" + expected : "") + ")");
                            }
                        }
                    } catch (IOException ex) {
                        damaged++;
                        if (details.size() < 3) {
                            details.add(relative);
                        }
                    }
                }
                if (missing > 0 || damaged > 0) {
                    return "driver files incomplete: missing=" + missing
                            + ", damaged=" + damaged + ", " + details;
                }
                return "";
            }
            // 老格式：版本目录里直接放 jar
            List<Path> jars = this.jarsIn(versionDir);
            if (jars.isEmpty()) {
                return "driver files missing: no jars found";
            }
            for (Path jar : jars) {
                try {
                    if (!Files.isRegularFile(jar) || Files.size(jar) <= 0L) {
                        return "driver jar damaged: " + jar.getFileName();
                    }
                } catch (IOException ex) {
                    return "driver jar unreadable: " + jar.getFileName();
                }
            }
            return "";
        } catch (Exception ex) {
            return "driver integrity check failed: " + ex.getMessage();
        }
    }

    /**
     * 列出版本目录内直接存放的 jar（历史布局）。
     *
     * @param dir 版本目录
     * @return jar 路径列表
     * @throws IOException 读取目录失败
     */
    private List<Path> jarsIn(Path dir) throws IOException {
        if (dir == null || !Files.isDirectory(dir)) {
            return List.of();
        }
        try (Stream<Path> stream = Files.list(dir)) {
            return stream.filter(Files::isRegularFile)
                    .filter(path -> path.getFileName().toString()
                            .toLowerCase(Locale.ROOT).endsWith(".jar"))
                    .toList();
        }
    }

    /**
     * 目录是否只服务这一个协议。
     *
     * <p>早期把 s3 与 http 写在同一个包里，目录里的 {@code protocols} 会是
     * {@code ["s3","http"]}。这种共享目录只要命中协议就当作已安装，会让一个协议的
     * 版本号被算到另一个协议头上（http 显示成 minio 的版本），所以标识对不上时
     * 只接受单协议目录。</p>
     *
     * @param root          目录元数据
     * @param driverPackage 协议驱动
     * @return 单协议且命中返回 true
     */
    private static boolean isSingleProtocol(JSONObject root, DriverPackage driverPackage) {
        JSONArray protocols = root.getJSONArray("protocols");
        return protocols != null && protocols.size() == 1
                && driverPackage.binds(protocols.getString(0));
    }

    /**
     * 这些协议在清单里是否只有一条驱动声明。
     *
     * <p>只有一条声明时，共享类库池的目录可以按协议认领；同一协议有多条驱动线时，必须按
     * 驱动标识区分，不能按协议认领。</p>
     *
     * @param protocols 协议标识列表
     * @return 每条都只有一条声明返回 true
     */
    private boolean hasSingleDeclaration(List<String> protocols) {
        if (protocols == null || protocols.isEmpty()) {
            return true;
        }
        for (String protocol : protocols) {
            int count = 0;
            for (DriverPackage driverPackage : this.drivers()) {
                if (driverPackage.binds(protocol)) {
                    count++;
                }
            }
            if (count != 1) {
                return false;
            }
        }
        return true;
    }

    /**
     * 目录匹配结果。
     *
     * @param version 外部版本
     * @param exact   是否按标识精确命中
     */
    private record Match(ExternalVersion version, boolean exact) {
    }

    /**
     * 外部协议驱动的版本信息。
     *
     * @param version     版本号
     * @param dir         版本目录
     * @param installedAt 安装时间
     * @param valid       驱动文件是否完好
     * @param problem     失效原因，完好为空串
     */
    public record ExternalVersion(String version, Path dir, long installedAt,
                                  boolean valid, String problem) {

        /**
         * 兼容只关心版本目录的调用：默认视为完好。
         *
         * @param version     版本号
         * @param dir         版本目录
         * @param installedAt 安装时间
         */
        public ExternalVersion(String version, Path dir, long installedAt) {
            this(version, dir, installedAt, true, "");
        }
    }

    /**
     * 读取清单中的 protocols 段。
     *
     * @return 协议驱动列表
     */
    private List<DriverPackage> readDrivers() {
        try (InputStream stream = this.getClass().getResourceAsStream(ShellJdbcDriverContext.SEED_RESOURCE)) {
            if (stream == null) {
                JulLog.warn("missing driver seed resource: " + ShellJdbcDriverContext.SEED_RESOURCE);
                return List.of();
            }
            JSONObject root = JSON.parseObject(new String(stream.readAllBytes(), StandardCharsets.UTF_8));
            JSONArray array = root.getJSONArray("protocols");
            if (array == null || array.isEmpty()) {
                return List.of();
            }
            List<DriverPackage> result = new ArrayList<>();
            for (int i = 0; i < array.size(); i++) {
                DriverPackage driverPackage = array.getObject(i, DriverPackage.class);
                if (driverPackage == null || StringUtil.isBlank(driverPackage.getId())) {
                    continue;
                }
                // 一个协议一条声明，id 即协议标识
                if (driverPackage.getProtocols().isEmpty()) {
                    driverPackage.setProtocols(List.of(driverPackage.getId()));
                }
                // 标签只认清单声明：每个驱动要么标准、要么兼容，旧数据未声明标签时默认按标准处理，不读取本地元数据
                driverPackage.setTags(ShellJdbcHelper.driverTags(driverPackage.getTags()));
                result.add(driverPackage);
            }
            return result;
        } catch (IOException ex) {
            JulLog.warn("read protocol drivers failed", ex);
            return List.of();
        }
    }
}
