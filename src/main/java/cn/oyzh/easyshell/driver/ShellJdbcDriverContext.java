package cn.oyzh.easyshell.driver;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.ShellConst;
import cn.oyzh.easyshell.controller.driver.ShellDriverInstallController;
import cn.oyzh.fx.db.conn.DBConnManager;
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
    public static final List<String> SUPPORTED_TYPES = List.of(
"MYSQL", "MARIADB", "TIDB", "DOLT", "GREATSQL", "POLARDBX", "ORACLE", "DB2", "DM", "FIREBIRD", "IRIS", "POSTGRESQL", "SQLITE", "H2", "DERBY", "SQLSERVER",
            "KINGBASE", "OPENGAUSS", "OCEANBASE", "CLICKHOUSE", "QUESTDB", "INFLUXDB", "HIVE", "DUCKDB", "HSQLDB", "CRATEDB", "COCKROACHDB", "PHOENIX",
            "TRINO", "TDENGINE", "ACCESS", "JDBC");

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
        // H2 会在运行期编译触发器/聚合的 Java 源码，编译用系统 ClassLoader 解析这些接口；
        // 应用类路径上已有 H2 时要复用同一份接口，否则驱动隔离加载器里会出现两份 Trigger
        MANAGER.addSharedWithParentClass("org.h2.api.Trigger");
        MANAGER.addSharedWithParentClass("org.h2.api.Aggregate");
        MANAGER.addSharedWithParentClass("org.h2.api.AggregateFunction");
        DBConnManager.configureProvider(MANAGER, ShellJdbcDriverContext::onMissingDriver);
    }

    /**
     * 构造ShellJdbcDriverContext实例
     */
    private ShellJdbcDriverContext() {
    }

    /**
     * 初始化 Provider 连接配置。
     */
    public static void initialize() {
        // 触发静态块
    }

    /**
     * 获取代码来源
     *
     * @param type 类型
     * @return 处理结果
     */
    private static URL codeSource(Class<?> type) {
        if (type == null || type.getProtectionDomain() == null
                || type.getProtectionDomain().getCodeSource() == null) {
            return null;
        }
        return type.getProtectionDomain().getCodeSource().getLocation();
    }

    /**
     * 执行onMissingDriver处理
     *
     * @param exception 异常
     */
    private static void onMissingDriver(DBDriverNotFoundException exception) {
        FXUtil.runLater(() -> {
            String driverType = driverType(exception);
            StageAdapter installStage = StageManager.parseStage(ShellDriverInstallController.class);
            installStage.setProp(ShellDriverInstallController.PROP_DRIVER_TYPE, driverType);
            if (installStage.isShowing()) {
                installStage.front();
                if (installStage.controller() instanceof ShellDriverInstallController controller) {
                    controller.applyDriverType(driverType);
                }
            } else {
                installStage.display();
            }
        });
    }

    /**
     * 提取缺失驱动的数据库类型，供下载页默认选中。
     *
     * @param exception 缺失驱动异常
     * @return 数据库类型，可为空
     */
    static String driverType(DBDriverNotFoundException exception) {
        if (exception == null) {
            return null;
        }
        String type = exception.getType();
        return StringUtil.isBlank(type) ? exception.getDriverId() : type;
    }
}
