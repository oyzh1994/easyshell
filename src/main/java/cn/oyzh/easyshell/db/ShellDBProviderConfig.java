package cn.oyzh.easyshell.db;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.fx.db.DBConnConfig;

/**
 * 将连接上的 JDBC Provider 选择同步到连接配置。
 *
 * @author oyzh
 * @since 2026-11-29
 */
public final class ShellDBProviderConfig {

    public static final String EXTRA_DRIVER_ID = "jdbc.driver.id";
    public static final String EXTRA_DRIVER_VERSION = "jdbc.driver.version";
    public static final String EXTRA_DRIVER_SOURCE = "jdbc.driver.source";

    private ShellDBProviderConfig() {
    }

    /**
     * 设置连接使用的 JDBC Provider。
     */
    public static void select(ShellConnect connect, String driverId, String version, String source) {
        if (connect == null) {
            return;
        }
        connect.putExtra(EXTRA_DRIVER_ID, driverId);
        connect.putExtra(EXTRA_DRIVER_VERSION, version);
        connect.putExtra(EXTRA_DRIVER_SOURCE, source);
    }

    public static String driverId(ShellConnect connect) {
        return connect == null ? null : connect.getExtra(EXTRA_DRIVER_ID);
    }

    public static String driverVersion(ShellConnect connect) {
        return connect == null ? null : connect.getExtra(EXTRA_DRIVER_VERSION);
    }

    public static String driverSource(ShellConnect connect) {
        return connect == null ? null : connect.getExtra(EXTRA_DRIVER_SOURCE);
    }

    public static void apply(DBConnConfig config, ShellConnect connect, String dbType) {
        config.setDbType(dbType);
        if (connect == null) {
            return;
        }
        config.setDriverId(driverId(connect));
        config.setDriverVersion(driverVersion(connect));
        config.setDriverSource(driverSource(connect));
    }
}
