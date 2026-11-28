package cn.oyzh.easyshell.driver;

import cn.oyzh.easyshell.ShellConst;
import cn.oyzh.easyshell.controller.driver.ShellDriverController;
import cn.oyzh.fx.db.DBConnManager;
import cn.oyzh.fx.db.DBDriverNotFoundException;
import cn.oyzh.fx.db.driver.JdbcDriverManager;
import cn.oyzh.fx.db.driver.JdbcDriverRegistry;
import cn.oyzh.fx.plus.util.FXUtil;
import cn.oyzh.fx.plus.window.StageAdapter;
import cn.oyzh.fx.plus.window.StageManager;

import java.nio.file.Paths;
import java.net.URL;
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

    static {
        MANAGER.addClassPath(codeSource(ShellJdbcDriverContext.class));
        MANAGER.addChildFirstClass("cn.oyzh.easyshell.mysql.ShellMysqlProxySocketFactory");
        MANAGER.addChildFirstClass("cn.oyzh.easyshell.mariadb.ShellMariadbProxySocketFactory");
        DBConnManager.configureProvider(MANAGER, ShellJdbcDriverContext::onMissingDriver);
    }

    private ShellJdbcDriverContext() {
    }

    /**
     * 初始化 Provider 连接配置。
     */
    public static void initialize() {
        // 触发静态块
    }

    private static URL codeSource(Class<?> type) {
        if (type == null || type.getProtectionDomain() == null
                || type.getProtectionDomain().getCodeSource() == null) {
            return null;
        }
        return type.getProtectionDomain().getCodeSource().getLocation();
    }

    private static void onMissingDriver(DBDriverNotFoundException exception) {
        FXUtil.runLater(() -> {
            StageAdapter driverStage = StageManager.parseStage(ShellDriverController.class);
            String name = exception.getDriverId() == null || exception.getDriverId().isBlank()
                    ? exception.getDbType() : exception.getDriverId();
            driverStage.setProp(ShellDriverController.PROP_MISSING_DRIVER, name);
            if (driverStage.isShowing()) {
                driverStage.front();
                if (driverStage.controller() instanceof ShellDriverController controller) {
                    controller.showPendingDriverTip();
                }
            } else {
                driverStage.display();
            }
        });
    }
}
