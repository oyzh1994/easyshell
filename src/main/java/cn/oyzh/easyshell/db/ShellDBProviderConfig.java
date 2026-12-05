package cn.oyzh.easyshell.db;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.fx.db.conn.DBConnConfig;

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

    /**
     * 构造ShellDBProviderConfig实例
     */
    private ShellDBProviderConfig() {
    }

    /**
     * 设置连接使用的 JDBC Provider。
     *
     * @param connect 参数
     * @param driverId driver标识
     * @param version 版本
     * @param source 来源
     */
    public static void select(ShellConnect connect, String driverId, String version, String source) {
        if (connect == null) {
            return;
        }
        connect.putExtra(EXTRA_DRIVER_ID, driverId);
        connect.putExtra(EXTRA_DRIVER_VERSION, version);
        connect.putExtra(EXTRA_DRIVER_SOURCE, source);
    }

    /**
     * 获取driver标识
     *
     * @param connect 参数
     * @return 结果字符串
     */
    public static String driverId(ShellConnect connect) {
        return connect == null ? null : connect.getExtra(EXTRA_DRIVER_ID);
    }

    /**
     * 获取driver版本
     *
     * @param connect 参数
     * @return 结果字符串
     */
    public static String driverVersion(ShellConnect connect) {
        return connect == null ? null : connect.getExtra(EXTRA_DRIVER_VERSION);
    }

    /**
     * 获取driver来源
     *
     * @param connect 参数
     * @return 结果字符串
     */
    public static String driverSource(ShellConnect connect) {
        return connect == null ? null : connect.getExtra(EXTRA_DRIVER_SOURCE);
    }

    /**
     * 应用
     *
     * @param config 配置
     * @param connect 参数
     * @param type 类型
     */
    public static void apply(DBConnConfig config, ShellConnect connect, String type) {
        config.setType(type);
        if (connect == null) {
            return;
        }
        config.setDriverId(driverId(connect));
        config.setDriverVersion(driverVersion(connect));
        config.setDriverSource(driverSource(connect));
    }
}
