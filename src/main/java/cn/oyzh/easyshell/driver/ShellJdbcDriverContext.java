package cn.oyzh.easyshell.driver;

import cn.oyzh.easyshell.ShellConst;
import cn.oyzh.fx.db.driver.JdbcDriverManager;
import cn.oyzh.fx.db.driver.JdbcDriverRegistry;

import java.nio.file.Paths;
import java.util.List;

/**
 * EasyShell 的 JDBC 驱动上下文：提供应用目录与内置清单。
 *
 * <p>通用能力已上提到 fx-db 的 {@code cn.oyzh.fx.db.driver} 包。</p>
 *
 * @author oyzh
 * @since 2026-11-29
 */
public final class ShellJdbcDriverContext {

    /**
     * 内置清单资源路径。
     */
    public static final String SEED_RESOURCE = "/driver/drivers.json";

    /**
     * 当前支持的数据库类型，本地驱动也按此列表选择。
     */
    public static final List<String> SUPPORTED_DB_TYPES = List.of(
            "MYSQL", "MARIADB", "ORACLE", "DM", "POSTGRESQL", "SQLITE", "H2", "SQLSERVER");

    /**
     * 驱动注册表。
     */
    public static final JdbcDriverRegistry REGISTRY =
            new JdbcDriverRegistry(Paths.get(ShellConst.getDriverPath()), SEED_RESOURCE);

    /**
     * 驱动管理器。
     */
    public static final JdbcDriverManager MANAGER = new JdbcDriverManager(REGISTRY);

    private ShellJdbcDriverContext() {
    }
}
