package cn.oyzh.easyshell.jdbc;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db.ShellDBProviderConfig;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.db.driver.JdbcDriver;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Properties;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 通用 JDBC 兼容模式辅助工具。
 * <p>
 * 通用 JDBC 兼容模式的连接参数全部保存在 {@link ShellConnect#getExtras()} 中：
 * <ul>
 *     <li>{@link #EXTRA_URL}：完整 JDBC URL；</li>
 *     <li>{@link ShellDBProviderConfig#EXTRA_DRIVER_ID} 等：实际使用的驱动与版本。</li>
 * </ul>
 * URL 与驱动不写死在连接字段里，是为了让“先建连接再换驱动/改 URL”不需要改表结构。
 *
 * @author oyzh
 * @since 2026-12-15
 */
public final class ShellJdbcHelper {

    /**
     * 连接扩展字段：JDBC URL
     */
    public static final String EXTRA_URL = "jdbc.url";

    /**
     * 构造ShellJdbcHelper实例
     */
    private ShellJdbcHelper() {
    }

    /**
     * 获取连接的 JDBC URL。
     * <p>
     * 优先取扩展字段；兼容用户直接把完整 URL 写在 host 字段里的旧写法。
     *
     * @param connect 连接
     * @return JDBC URL，未配置返回 null
     */
    /**
     * 获取用于展示的数据库名称。
     * <p>
     * 部分数据库（如 SQLite）没有库名称，此时底层作用域为空；
     * 这里只补充界面展示用的默认名称（走 i18n），不改变业务层的库名解析。
     *
     * @param database 实际库名称
     * @return 展示名称
     */
    public static String displayDatabase(String database) {
        return StringUtil.isBlank(database) ? ShellI18nHelper.jdbcDefaultDatabase() : database;
    }

    public static String url(ShellConnect connect) {
        if (connect == null) {
            return null;
        }
        Object url = connect.getExtra(EXTRA_URL);
        if (url != null && StringUtil.isNotBlank(url.toString())) {
            return url.toString().trim();
        }
        String host = connect.getHost();
        if (StringUtil.isNotBlank(host) && host.trim().toLowerCase().startsWith("jdbc:")) {
            return host.trim();
        }
        return null;
    }

    /**
     * 设置连接的 JDBC URL。
     *
     * @param connect 连接
     * @param url     JDBC URL
     */
    public static void setUrl(ShellConnect connect, String url) {
        if (connect != null) {
            connect.putExtra(EXTRA_URL, url == null ? null : url.trim());
        }
    }

    /**
     * 创建通用 JDBC 连接配置。
     *
     * @param connect shell 连接
     * @return 连接配置
     */
    public static ShellJdbcConnConfig connConfig(ShellConnect connect) {
        ShellJdbcConnConfig config = new ShellJdbcConnConfig();
        config.setUrl(url(connect));
        config.setHost(connect.getHost());
        config.setDatabase(connect.getDatabase());
        config.setUser(connect.getUser());
        config.setPassword(connect.getPassword());
        config.setEnv(connect.getEnvironment());
        config.setUseSSL(connect.isSSLMode());
        config.setConnectTimeout(Math.max(1, connect.connectTimeOutMs() / 1000));
        // 显式指定驱动优先；否则先由 provider 配置解析默认驱动，再按 URL 匹配清单里的驱动线覆盖，
        // 让纯手写 URL 的连接（例如 MySQL URL 走通用 JDBC 模式）也能选到对应驱动
        String explicitDriverId = ShellDBProviderConfig.driverId(connect);
        ShellDBProviderConfig.apply(config, connect, ShellPrototype.JDBC);
        if (StringUtil.isBlank(explicitDriverId)) {
            String driverId = inferDriverId(config.getUrl());
            if (driverId != null) {
                config.setDriverId(driverId);
                config.setDriverVersion(null);
                config.setDriverSource(null);
            }
        }
        return config;
    }

    /**
     * 按 URL 推断驱动线。
     *
     * @param url JDBC URL
     * @return 驱动 id，无法匹配返回 null
     */
    private static String inferDriverId(String url) {
        if (StringUtil.isBlank(url)) {
            return null;
        }
        try {
            List<JdbcDriver> drivers = ShellJdbcDriverContext.MANAGER.matchDrivers(url);
            for (JdbcDriver driver : drivers) {
                if (driver != null && StringUtil.isNotBlank(driver.getId())) {
                    return driver.getId();
                }
            }
        } catch (Exception ignored) {
        }
        return null;
    }

    /**
     * 驱动标签：标准驱动（原生级别支持）。
     * <p>
     * 表示清单里的该驱动是数据库官方/专属的标准 JDBC 驱动（如 MySQL、PostgreSQL、Oracle）。
     * 每个驱动要么标准、要么兼容，标签只会是 {@link #TAG_STANDARD} 或 {@link #TAG_COMPAT}
     * 其中之一，不存在其他情况。
     */
    public static final String TAG_STANDARD = "standard";

    /**
     * 驱动标签：兼容驱动。
     * <p>
     * 这只是驱动声明上的一个标签，表示清单里的该驱动用于通用 JDBC 兼容模式；
     * 后续升级为标准（专属）驱动时改为标准标签即可。标签展示由 i18n 负责，不写死文案。
     */
    public static final String TAG_COMPAT = "compat";

    /**
     * 规范化驱动标签：每个驱动要么是标准、要么是兼容，结果恒为单个标签。
     * <p>
     * 标签只认驱动清单 {@code drivers.json} 里的声明，不依赖客户端本地元数据：
     * 声明了兼容则为兼容，其余（声明标准或旧数据未声明）一律为标准（原生级别支持）。
     *
     * @param declared 清单声明的原始标签
     * @return 单个标签组成的列表：{@link #TAG_STANDARD} 或 {@link #TAG_COMPAT}
     */
    public static List<String> driverTags(List<String> declared) {
        if (declared != null) {
            for (String tag : declared) {
                if (tag != null && TAG_COMPAT.equalsIgnoreCase(tag.trim())) {
                    return List.of(TAG_COMPAT);
                }
            }
        }
        return List.of(TAG_STANDARD);
    }

    /**
     * 获取通用 JDBC 兼容驱动模板。
     * <p>
     * 模板即清单里带 {@link #TAG_COMPAT} 标签的驱动线，这里提供 URL 模板用于快速填充连接表单。
     * 标签移除后该驱动即视为标准（专属）驱动，不再作为兼容模板出现。
     *
     * @return 驱动模板列表
     */
    public static List<JdbcDriver> templates() {
        List<JdbcDriver> templates = new ArrayList<>();
        try {
            for (JdbcDriver driver : ShellJdbcDriverContext.MANAGER.list()) {
                if (driver != null && driver.hasTag(TAG_COMPAT)
                        && driver.getUrlPatterns() != null && !driver.getUrlPatterns().isEmpty()) {
                    templates.add(driver);
                }
            }
        } catch (Exception ignored) {
        }
        templates.sort(Comparator.comparing(driver -> driver.displayName() == null ? "" : driver.displayName(),
                String.CASE_INSENSITIVE_ORDER));
        return templates;
    }

    /**
     * 按驱动模板生成默认 JDBC URL。
     *
     * @param driver 驱动模板
     * @return JDBC URL，无模板返回 null
     */
    public static String templateUrl(JdbcDriver driver) {
        if (driver == null || driver.getUrlPatterns() == null || driver.getUrlPatterns().isEmpty()) {
            return null;
        }
        String pattern = driver.getUrlPatterns().getFirst();
        if (StringUtil.isBlank(pattern)) {
            return null;
        }
        String port = driver.getDefaultPort() == null ? "" : String.valueOf(driver.getDefaultPort());
        return pattern.replace("{host}", "127.0.0.1")
                .replace("{port}", port)
                .replace("{database}", "database")
                .replace("{path}", "./data");
    }

    /**
     * 解析环境参数（每行 key=value，忽略空行与 # 注释）。
     *
     * @param env 环境内容
     * @return JDBC 属性
     */
    public static Properties parseEnvironment(String env) {
        Properties properties = new Properties();
        if (StringUtil.isBlank(env)) {
            return properties;
        }
        for (String line : env.lines().toList()) {
            String value = line.trim();
            if (value.isEmpty() || value.startsWith("#")) {
                continue;
            }
            int index = value.indexOf('=');
            if (index <= 0) {
                throw new IllegalArgumentException("Invalid JDBC environment line: " + line);
            }
            String key = value.substring(0, index).trim();
            if (key.isEmpty()) {
                throw new IllegalArgumentException("Invalid JDBC environment line: " + line);
            }
            properties.setProperty(key, value.substring(index + 1).trim());
        }
        return properties;
    }

    /**
     * 将 JDBC URL 中的库名替换为目标库。
     * <p>
     * 标准 JDBC 中库即 catalog，但 URL 本身没有统一格式：
     * <ul>
     *     <li>参数式（SQL Server 等）：替换 {@code databaseName=} 的值；</li>
     *     <li>路径式（PostgreSQL、MySQL、Kingbase、openGauss 等）：
     *         {@code jdbc:xxx://host:port/db?params} 中 authority 之后的第一个路径段即库名；</li>
     *     <li>非 {@code //} 结构（H2、SQLite 等）不替换，返回原 URL。</li>
     * </ul>
     * 返回原 URL 时调用方复用原连接即可，不影响单库浏览。
     *
     * @param url      JDBC URL
     * @param database 目标库名
     * @return 替换后的 URL
     */
    public static String urlWithDatabase(String url, String database) {
        if (StringUtil.isBlank(url) || StringUtil.isBlank(database)) {
            return url;
        }
        try {
            Matcher named = Pattern.compile("(?i)([;?&]databaseName=)([^;&?]*)").matcher(url);
            if (named.find()) {
                String replacement = named.group(1) + database;
                return url.substring(0, named.start()) + replacement + url.substring(named.end());
            }
            int scheme = url.indexOf("://");
            if (scheme < 0) {
                return url;
            }
            int authorityStart = scheme + 3;
            int slash = url.indexOf('/', authorityStart);
            if (slash < 0) {
                int param = indexOfAny(url, authorityStart, ';', '?');
                String base = param >= 0 ? url.substring(0, param) : url;
                String rest = param >= 0 ? url.substring(param) : "";
                return base + "/" + database + rest;
            }
            int param = indexOfAny(url, slash + 1, '?', ';');
            int pathEnd = param >= 0 ? param : url.length();
            return url.substring(0, slash + 1) + database + url.substring(pathEnd);
        } catch (Exception ignored) {
            return url;
        }
    }

    /**
     * 在字符串中查找任一分隔符首次出现位置
     *
     * @param value 字符串
     * @param from  起始下标
     * @param chars 分隔符
     * @return 下标，未找到返回 -1
     */
    private static int indexOfAny(String value, int from, char... chars) {
        int index = -1;
        for (char ch : chars) {
            int current = value.indexOf(ch, from);
            if (current >= 0 && (index < 0 || current < index)) {
                index = current;
            }
        }
        return index;
    }
}
