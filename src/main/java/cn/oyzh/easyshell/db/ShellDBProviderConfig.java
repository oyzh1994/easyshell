package cn.oyzh.easyshell.db;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverDefaults;
import cn.oyzh.fx.db.conn.DBConnConfig;
import cn.oyzh.fx.db.driver.JdbcDriver;
import cn.oyzh.fx.db.driver.JdbcDriverVersion;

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
        if (StringUtil.isBlank(driverId)) {
            // 连接跟着「自动选择」走。用户没指定过默认版本就留给 fx-db 按清单挑版本
            // （应用升级后不用回头改连接）；指定过就按默认版本钉死——JDBC 每套 jar 有独立的
            // 类加载器，这里钉一下，下一次连接就换过去了，不用重启。
            JdbcDriver driver = ShellJdbcDriverDefaults.defaultDriver(type);
            JdbcDriverVersion preferred = ShellJdbcDriverDefaults.preferredVersion(driver);
            if (preferred != null) {
                driverId = driver.getId();
                version = preferred.getVersion();
                source = preferred.getSource();
            }
        }
        config.setDriverId(driverId);
        config.setDriverVersion(version);
        config.setDriverSource(source);
    }
}
