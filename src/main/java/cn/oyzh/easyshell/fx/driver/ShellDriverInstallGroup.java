package cn.oyzh.easyshell.fx.driver;

import cn.oyzh.common.driver.DriverPackage;
import cn.oyzh.common.driver.DriverTarget;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.db.driver.JdbcDriver;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 安装页的驱动分组：同类驱动只占一个下拉项，服务端版本另起一个下拉。
 *
 * <p>JDBC 曾经按服务端代际拆成 MySQL 5.x / MySQL 6+、H2 1.x / 2.x / 2.5+ 等多条声明，
 * 安装页跟着列出多个几乎同名的选项，用户只能靠名字猜该选哪一个。这里按数据库类型
 * 合并成一组，把「选哪一代」交给服务端版本下拉；MongoDB、ZooKeeper 这类本来就只有
 * 一条声明的协议，也按清单 {@code targets} 的范围拆成同样的选项，交互保持一致。</p>
 *
 * <p>分组只改变展示与选择顺序，不改变安装行为：每个 {@link Variant} 仍然指向原来的
 * 驱动声明，JDBC 由它确定制品坐标与版本过滤规则，协议由它确定允许安装的版本集合。</p>
 *
 * @author oyzh
 * @since 2026-12-09
 */
public final class ShellDriverInstallGroup {

    /**
     * 服务端版本选项及其对应的驱动声明。
     *
     * @param serverVersion 服务端范围文本，未声明范围时为「通用」
     * @param choice        驱动声明
     * @param versions      协议驱动在该范围下允许的版本；JDBC 为空，表示从仓库查询
     */
    public record Variant(String serverVersion, ShellDriverInstallChoice choice, List<String> versions) {

        /**
         * 是否协议驱动。
         *
         * @return 协议驱动返回 true
         */
        public boolean isProtocol() {
            return this.choice != null && this.choice.isProtocol();
        }
    }

    /**
     * 清单里的闭区间写法：{@code 2 ~ <2.5}。安装页只显示「2-2.5」，
     * 区间语义（上界不含）仍由清单与校验逻辑保留，不因为显示而改写数据。
     */
    private static final Pattern BOUNDED_RANGE = Pattern.compile(
            "^(\\d+(?:\\.\\d+)*)\\s*~\\s*<(\\d+(?:\\.\\d+)*)$");

    /**
     * 服务端版本文本开头的数字版本号。
     */
    private static final Pattern VERSION_PREFIX = Pattern.compile("^(\\d+(?:\\.\\d+)*)");

    /**
     * 已知数据库类型的展示名，避免从带版本号的声明名里猜。
     */
    private static final Map<String, String> TYPE_LABELS = Map.ofEntries(
            Map.entry("MYSQL", "MySQL"),
            Map.entry("MARIADB", "MariaDB"),
            Map.entry("TIDB", "TiDB"),
            Map.entry("DOLT", "Dolt"),
            Map.entry("GREATSQL", "GreatSQL"),
            Map.entry("OCEANBASE", "OceanBase"),
            Map.entry("POLARDBX", "PolarDB-X"),
            Map.entry("POSTGRESQL", "PostgreSQL"),
            Map.entry("H2", "H2"),
            Map.entry("SQLITE", "SQLite"),
            Map.entry("ORACLE", "Oracle"),
            Map.entry("SQLSERVER", "SQL Server"),
            Map.entry("DB2", "IBM Db2"),
            Map.entry("DM", "DM"),
            Map.entry("FIREBIRD", "Firebird"),
            Map.entry("IRIS", "InterSystems IRIS"),
            Map.entry("KINGBASE", "KingbaseES"),
            Map.entry("COCKROACHDB", "CockroachDB"),
            Map.entry("OPENGAUSS", "openGauss"),
            Map.entry("CLICKHOUSE", "ClickHouse"),
            Map.entry("CRATEDB", "CrateDB"),
            Map.entry("QUESTDB", "QuestDB"),
            Map.entry("INFLUXDB", "InfluxDB"),
            Map.entry("PHOENIX", "Apache Phoenix"),
            Map.entry("DUCKDB", "DuckDB"),
            Map.entry("HSQLDB", "HSQLDB"),
            Map.entry("TRINO", "Trino"),
            Map.entry("TDENGINE", "TDengine"),
            Map.entry("DERBY", "Apache Derby"),
            Map.entry("ACCESS", "Microsoft Access")
    );

    /**
     * 分组显示名。
     */
    private final String label;

    /**
     * 服务端版本选项。
     */
    private final List<Variant> variants;

    /**
     * 是否协议驱动分组。
     */
    private final boolean protocol;

    private ShellDriverInstallGroup(String label, List<Variant> variants, boolean protocol) {
        this.label = label;
        this.variants = variants == null ? List.of() : List.copyOf(variants);
        this.protocol = protocol;
    }

    /**
     * 按数据库类型合并 JDBC 驱动线。
     *
     * @param drivers 清单中的 JDBC 驱动
     * @return 每组一个类型，组内每个版本线一个服务端版本选项
     */
    public static List<ShellDriverInstallGroup> ofJdbc(List<JdbcDriver> drivers) {
        Map<String, List<JdbcDriver>> grouped = new LinkedHashMap<>();
        if (drivers != null) {
            for (JdbcDriver driver : drivers) {
                if (driver == null || driver.isCustom() || !driver.isAutoDownload()
                        || StringUtil.isBlank(driver.getMaven())) {
                    continue;
                }
                grouped.computeIfAbsent(driver.getType(), key -> new ArrayList<>()).add(driver);
            }
        }
        List<ShellDriverInstallGroup> result = new ArrayList<>();
        for (List<JdbcDriver> lines : grouped.values()) {
            List<Variant> variants = new ArrayList<>();
            for (JdbcDriver line : lines) {
                variants.add(new Variant(jdbcServerVersion(line),
                        ShellDriverInstallChoice.ofJdbc(line, line.getName()), List.of()));
            }
            sortVariants(variants);
            result.add(new ShellDriverInstallGroup(typeLabel(lines.getFirst()), variants, false));
        }
        return result;
    }

    /**
     * 协议驱动按清单声明的服务端范围分组。
     *
     * @param protocol 协议驱动声明
     * @return 单个协议分组
     */
    public static ShellDriverInstallGroup ofProtocol(DriverPackage protocol) {
        Map<String, List<String>> byRange = new LinkedHashMap<>();
        for (String version : protocol.declaredVersions()) {
            DriverTarget target = protocol.target(version);
            String range = target == null ? "" : target.serverRange();
            if (StringUtil.isBlank(range)) {
                range = ShellI18nHelper.driverUniversal();
            }
            byRange.computeIfAbsent(displayRange(range), key -> new ArrayList<>()).add(version);
        }
        List<Variant> variants = new ArrayList<>();
        for (Map.Entry<String, List<String>> entry : byRange.entrySet()) {
            variants.add(new Variant(entry.getKey(),
                    ShellDriverInstallChoice.ofProtocol(protocol, protocol.displayName()),
                    List.copyOf(entry.getValue())));
        }
        sortVariants(variants);
        return new ShellDriverInstallGroup(protocol.displayName(), variants, true);
    }

    /**
     * 服务端版本按新到旧排列，默认选中第一项即最新版本；无法识别版本号的「通用」排在最后。
     *
     * @param variants 服务端版本选项
     */
    private static void sortVariants(List<Variant> variants) {
        variants.sort((left, right) -> compareServerVersionDesc(
                left.serverVersion(), right.serverVersion()));
    }

    /**
     * 比较两个服务端版本文本，新版本在前。
     *
     * <p>文本可能是「4.2+」「6+」「5.x」「2-2.5」或本地化的「通用」，这里只取开头的
     * 数字版本号比较；无法解析的（如「通用」）排在最后，相同版本保持原声明顺序。</p>
     *
     * @param left  版本文本
     * @param right 版本文本
     * @return 比较结果
     */
    private static int compareServerVersionDesc(String left, String right) {
        int[] a = leadingVersion(left);
        int[] b = leadingVersion(right);
        if (a == null || b == null) {
            if (a == null && b == null) {
                return 0;
            }
            return a == null ? 1 : -1;
        }
        int length = Math.max(a.length, b.length);
        for (int i = 0; i < length; i++) {
            int x = i < a.length ? a[i] : 0;
            int y = i < b.length ? b[i] : 0;
            if (x != y) {
                return Integer.compare(y, x);
            }
        }
        return 0;
    }

    /**
     * 取文本开头的数字版本号，按段返回。
     *
     * @param text 版本文本
     * @return 版本段数组；无法解析时返回 null
     */
    private static int[] leadingVersion(String text) {
        if (StringUtil.isBlank(text)) {
            return null;
        }
        Matcher matcher = VERSION_PREFIX.matcher(text.trim());
        if (!matcher.find()) {
            return null;
        }
        String[] parts = matcher.group(1).split("\\.");
        int[] result = new int[parts.length];
        try {
            for (int i = 0; i < parts.length; i++) {
                result[i] = Integer.parseInt(parts[i]);
            }
        } catch (NumberFormatException ex) {
            return null;
        }
        return result;
    }

    /**
     * 获取分组显示名。
     *
     * @return 显示名
     */
    public String label() {
        return this.label;
    }

    /**
     * 获取服务端版本选项。
     *
     * @return 选项列表
     */
    public List<Variant> variants() {
        return this.variants;
    }

    /**
     * 默认服务端版本选项：清单声明的默认版本（协议取 {@code version} 所在项，
     * JDBC 取标记为 default 的驱动线），不跟随展示排序取第一项。
     *
     * @return 默认选项，无选项时返回 null
     */
    public Variant defaultVariant() {
        if (this.variants.isEmpty()) {
            return null;
        }
        for (Variant item : this.variants) {
            ShellDriverInstallChoice choice = item.choice();
            if (choice == null) {
                continue;
            }
            if (choice.isProtocol()) {
                String defaultVersion = choice.protocol().getVersion();
                if (StringUtil.isNotBlank(defaultVersion) && item.versions().contains(defaultVersion)) {
                    return item;
                }
            } else if (choice.driver().isDefault()) {
                return item;
            }
        }
        return this.variants.getFirst();
    }

    /**
     * 是否协议驱动分组。
     *
     * @return 协议驱动返回 true
     */
    public boolean isProtocol() {
        return this.protocol;
    }

    /**
     * 分组中是否包含指定驱动声明。
     *
     * @param choice 驱动声明，可为空
     * @return 包含返回 true
     */
    public boolean contains(ShellDriverInstallChoice choice) {
        if (choice == null) {
            return false;
        }
        for (Variant variant : this.variants) {
            ShellDriverInstallChoice existing = variant.choice();
            if (existing == choice) {
                return true;
            }
            // 同一个驱动声明可能被不同入口重新包装，按底层对象认，不比显示文本
            if (choice.isProtocol()) {
                if (existing.isProtocol() && existing.protocol() == choice.protocol()) {
                    return true;
                }
            } else if (!existing.isProtocol() && existing.driver() == choice.driver()) {
                return true;
            }
        }
        return false;
    }

    @Override
    public String toString() {
        return this.label;
    }

    /**
     * JDBC 版本线的服务端范围文本。
     *
     * <p>优先用专门的服务端范围字段；清单只声明了制品版本范围时用它——各驱动的
     * 制品版本线正是按服务端代际拆的（H2 1.x / 2.0~2.4 / 2.5+）。再不济从声明名
     * 里取「5.x」「3.x」这类代际后缀；都没有就是通用。</p>
     *
     * @param driver 驱动版本线
     * @return 范围文本
     */
    public static String jdbcServerVersion(JdbcDriver driver) {
        String range = DriverTarget.range(compact(driver.getServerVersionMin()),
                compact(driver.getServerVersionMaxExclusive()));
        if (StringUtil.isBlank(range)) {
            range = DriverTarget.range(compact(driver.getMinVersion()),
                    compact(driver.getMaxVersionExclusive()));
        }
        if (StringUtil.isBlank(range)) {
            String name = driver.getName();
            if (StringUtil.isNotBlank(name)) {
                for (String token : name.trim().split("\\s+")) {
                    if (token.matches("\\d+(?:\\.\\d+)*\\.?x?")) {
                        range = token;
                        break;
                    }
                }
            }
        }
        if (StringUtil.isBlank(range)) {
            range = ShellI18nHelper.driverUniversal();
            // 达梦曾按 JDK 拆两条线，范围相同只能靠 JDK 后缀区分；jre8 声明已从清单移除，
            // 现在一个类型只有一个「通用」选项，不再拼后缀。旧逻辑留作历史备忘。
            // if (StringUtil.isNotBlank(driver.getJdkTarget())) {
            //     range += " · JDK " + driver.getJdkTarget();
            // }
        }
        return displayRange(range);
    }

    /**
     * 安装页显示用的服务端范围：闭区间写成「2-2.5」，其它写法原样返回。
     *
     * <p>只做展示转换，清单里的 {@code serverMin/serverMaxExclusive} 与校验逻辑都不动，
     * 「上界不含」的语义仍在；单边界的「3.5+」「<3.5」和「通用」也不是闭区间，保持原样。</p>
     *
     * @param range 清单算出的范围文本
     * @return 显示文本
     */
    public static String displayRange(String range) {
        if (StringUtil.isBlank(range)) {
            return range;
        }
        Matcher matcher = BOUNDED_RANGE.matcher(range.trim());
        return matcher.matches() ? matcher.group(1) + "-" + matcher.group(2) : range;
    }

    /**
     * 数据库类型显示名。
     *
     * @param driver 驱动
     * @return 显示名
     */
    public static String typeLabel(JdbcDriver driver) {
        String known = TYPE_LABELS.get(driver.getType());
        if (StringUtil.isNotBlank(known)) {
            return known;
        }
        return StringUtil.isBlank(driver.getName()) ? driver.getType() : driver.getName();
    }

    /**
     * 去掉版本尾部的零段，让「6.0.0」显示成「6」。
     *
     * @param version 版本号，可为空
     * @return 精简后的版本号
     */
    private static String compact(String version) {
        if (StringUtil.isBlank(version)) {
            return "";
        }
        String value = version.trim();
        while (value.matches(".*\\.0$")) {
            value = value.substring(0, value.length() - 2);
        }
        return value;
    }
}
