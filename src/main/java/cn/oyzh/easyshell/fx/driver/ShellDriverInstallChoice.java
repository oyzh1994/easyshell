package cn.oyzh.easyshell.fx.driver;

import cn.oyzh.common.driver.DriverPackage;
import cn.oyzh.fx.db.driver.JdbcDriver;

/**
 * 安装页可选的驱动。
 *
 * <p>JDBC 驱动按「驱动线」逐个列出（MySQL 5、MySQL 8 是两个可选项），可以从仓库
 * 挑任意版本；协议驱动按协议列出，只能安装清单绑定的版本。两者在同一个下拉里，
 * 差异由 {@link #isProtocol()} 区分。</p>
 *
 * @param driver    JDBC 驱动，协议驱动时为 null
 * @param protocol  协议驱动，JDBC 驱动时为 null
 * @param label     显示文本
 * @author oyzh
 * @since 2026-12-08
 */
public record ShellDriverInstallChoice(JdbcDriver driver, DriverPackage protocol, String label) {

    /**
     * 构造 JDBC 驱动选项。
     *
     * @param driver JDBC 驱动
     * @param label  显示文本
     * @return 安装选项
     */
    public static ShellDriverInstallChoice ofJdbc(JdbcDriver driver, String label) {
        return new ShellDriverInstallChoice(driver, null, label);
    }

    /**
     * 构造协议驱动选项。
     *
     * @param protocol 协议驱动
     * @param label    显示文本
     * @return 安装选项
     */
    public static ShellDriverInstallChoice ofProtocol(DriverPackage protocol, String label) {
        return new ShellDriverInstallChoice(null, protocol, label);
    }

    /**
     * 是否协议驱动。
     *
     * @return 协议驱动返回 true
     */
    public boolean isProtocol() {
        return this.protocol != null;
    }

    @Override
    public String toString() {
        return this.label;
    }
}
