package cn.oyzh.easyshell.db;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverDefaults;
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
    private static final String POLARDBX_DRIVER_ID = "polardbx-jdbc";
    private static final String LEGACY_POLARDBX_DRIVER_ID = "polardb-mysql";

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
        if (LEGACY_POLARDBX_DRIVER_ID.equals(driverId)) {
            driverId = POLARDBX_DRIVER_ID;
            version = null;
            source = null;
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
        if (connect == null) {
            return null;
        }
        String driverId = connect.getExtra(EXTRA_DRIVER_ID);
        return LEGACY_POLARDBX_DRIVER_ID.equals(driverId) ? POLARDBX_DRIVER_ID : driverId;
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
     * @param config  配置
     * @param connect 参数
     * @param type    类型
     */
    public static void apply(DBConnConfig config, ShellConnect connect, String type) {
        config.setType(type);
        if (connect == null) {
            return;
        }
        String driverId = driverId(connect);
        String version = driverVersion(connect);
        String source = driverSource(connect);
        if (LEGACY_POLARDBX_DRIVER_ID.equals(connect.getExtra(EXTRA_DRIVER_ID))) {
            version = null;
            source = null;
        }
        if (StringUtil.isBlank(driverId)) {
            // 连接跟着「自动选择」走：用户在驱动列表设的默认版本 → 清单声明的版本（装了才算）
            // → 已装最高版本。JDBC 每套 jar 有独立类加载器，这里钉一下，下一次连接就换过去。
            ShellJdbcDriverDefaults.Resolved resolved = ShellJdbcDriverDefaults.resolve(type);
            if (resolved != null) {
                driverId = resolved.driver().getId();
                version = resolved.version().getVersion();
                source = resolved.version().getSource();
            }
        }
        config.setDriverId(driverId);
        config.setDriverVersion(version);
        config.setDriverSource(source);
    }
}
