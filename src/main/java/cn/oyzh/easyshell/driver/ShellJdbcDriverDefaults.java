package cn.oyzh.easyshell.driver;

import cn.oyzh.common.driver.DriverVersions;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.fx.db.driver.JdbcDriver;
import cn.oyzh.fx.db.driver.JdbcDriverVersion;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * JDBC 驱动的默认版本解析。
 *
 * <p>JDBC 驱动每个版本有独立的 jar 与类加载器，连接时按版本挑加载器，所以「默认版本」
 * 只决定<b>没指定版本的连接</b>用哪一套——改完下一个连接就生效，不用重启。记录本身
 * 由 {@link ShellDriverDefaults} 维护（与协议驱动共用一份文件）。</p>
 *
 * <p>与清单声明的版本（{@code JdbcDriver#version()}）的区别：清单版本是「这个应用推荐装
 * 哪个」，随应用升级而变；默认版本是「这台机器现在想用哪个」，由用户的「设为默认」决定。
 * 用户没指定时两者行为不变，仍旧跟清单走。</p>
 *
 * @author oyzh
 * @since 2026-12-08
 */
public final class ShellJdbcDriverDefaults {

    /**
     * 构造ShellJdbcDriverDefaults实例
     */
    private ShellJdbcDriverDefaults() {
    }

    /**
     * 应用当前使用的驱动目录。
     *
     * @return 驱动根目录
     */
    public static Path driversDir() {
        return ShellJdbcDriverContext.REGISTRY.driversDir();
    }

    /**
     * 某个驱动被指定的默认版本。
     *
     * @param driversDir 驱动根目录
     * @param driver     JDBC 驱动
     * @return 默认版本；未指定、或指定的版本已经不在目录里，返回 null
     */
    public static JdbcDriverVersion preferredVersion(Path driversDir, JdbcDriver driver) {
        if (driver == null || StringUtil.isBlank(driver.getId())) {
            return null;
        }
        String preferred = ShellDriverDefaults.versionOf(driversDir, driver.getId());
        if (StringUtil.isBlank(preferred)) {
            return null;
        }
        for (JdbcDriverVersion version : driver.getVersions()) {
            if (version.isInstalled() && StringUtil.isNotBlank(version.getVersion())
                    && DriverVersions.compare(version.getVersion(), preferred) == 0) {
                return version;
            }
        }
        return null;
    }

    /**
     * 某个驱动被指定的默认版本。
     *
     * @param driver JDBC 驱动
     * @return 默认版本；未指定返回 null
     */
    public static JdbcDriverVersion preferredVersion(JdbcDriver driver) {
        return preferredVersion(driversDir(), driver);
    }

    /**
     * 自动选择时的解析结果。
     *
     * @param driver  驱动线
     * @param version 已安装的版本
     */
    public record Resolved(JdbcDriver driver, JdbcDriverVersion version) {
    }

    /**
     * 自动选择实际使用的驱动：用户设的默认版本 → 清单声明的版本（装了才算）→ 已装最高版本。
     *
     * <p>与 {@link #preferredVersion(JdbcDriver)} 的差别：那个只看用户记录，这个给出完整回落链，
     * 供「自动」选项显示与连接构建共用，保证界面上写什么、连接就用什么。</p>
     *
     * @param driversDir 驱动根目录
     * @param type       数据库类型
     * @param drivers    驱动列表
     * @return 解析结果，一条都没装返回 null
     */
    public static Resolved resolve(Path driversDir, String type, List<JdbcDriver> drivers) {
        if (StringUtil.isBlank(type) || drivers == null) {
            return null;
        }
        List<JdbcDriverVersion> installed = new ArrayList<>();
        for (JdbcDriver driver : drivers) {
            if (!type.equalsIgnoreCase(driver.getType())) {
                continue;
            }
            JdbcDriverVersion preferred = preferredVersion(driversDir, driver);
            if (preferred != null) {
                return new Resolved(driver, preferred);
            }
            for (JdbcDriverVersion version : driver.getVersions()) {
                if (version.isInstalled()) {
                    installed.add(version);
                }
            }
        }
        // 清单声明的版本（应用推荐的那个）优先，但必须真的装了；没装就取已装最高的
        for (JdbcDriverVersion version : installed) {
            JdbcDriver driver = driverOf(drivers, version);
            if (driver != null && StringUtil.isNotBlank(driver.version())
                    && DriverVersions.compare(version.getVersion(), driver.version()) == 0) {
                return new Resolved(driver, version);
            }
        }
        JdbcDriverVersion best = null;
        for (JdbcDriverVersion version : installed) {
            if (best == null || DriverVersions.compare(version.getVersion(), best.getVersion()) > 0) {
                best = version;
            }
        }
        return best == null ? null : new Resolved(driverOf(drivers, best), best);
    }

    /**
     * 自动选择实际使用的驱动。
     *
     * @param type 数据库类型
     * @return 解析结果，一条都没装返回 null
     */
    public static Resolved resolve(String type) {
        return resolve(driversDir(), type, ShellJdbcDriverContext.MANAGER.list());
    }

    /**
     * 找到某个版本属于哪条驱动线。
     *
     * @param drivers 驱动列表
     * @param version 版本
     * @return 驱动线，找不到返回 null
     */
    private static JdbcDriver driverOf(List<JdbcDriver> drivers, JdbcDriverVersion version) {
        for (JdbcDriver driver : drivers) {
            if (driver.getVersions().contains(version)) {
                return driver;
            }
        }
        return null;
    }

    /**
     * 某个数据库类型上被用户指定了默认版本的驱动线。
     *
     * <p>同一类型可以有多条驱动线（达梦 JRE 8 / JRE 11、H2 三条、MySQL 5.x / 8.x），
     * 谁来当默认由记录决定：有记录的线优先，多条都有记录时取清单里的默认线。</p>
     *
     * @param driversDir 驱动根目录
     * @param type       数据库类型
     * @param drivers    驱动列表
     * @return 驱动线，没有记录返回 null
     */
    public static JdbcDriver defaultDriver(Path driversDir, String type, List<JdbcDriver> drivers) {
        if (StringUtil.isBlank(type) || drivers == null) {
            return null;
        }
        JdbcDriver found = null;
        for (JdbcDriver driver : drivers) {
            if (!type.equalsIgnoreCase(driver.getType())) {
                continue;
            }
            if (preferredVersion(driversDir, driver) == null) {
                continue;
            }
            if (found == null || (!found.isDefault() && driver.isDefault())) {
                found = driver;
            }
        }
        return found;
    }

    /**
     * 某个数据库类型上被用户指定了默认版本的驱动线。
     *
     * @param type 数据库类型
     * @return 驱动线，没有记录返回 null
     */
    public static JdbcDriver defaultDriver(String type) {
        return defaultDriver(driversDir(), type, ShellJdbcDriverContext.MANAGER.list());
    }

    /**
     * 记录某个驱动的默认版本。
     *
     * @param driver  驱动
     * @param version 版本号；为空表示清掉记录
     */
    public static void setVersion(JdbcDriver driver, String version) {
        if (driver == null) {
            return;
        }
        ShellDriverDefaults.setVersion(driversDir(), driver.getId(), version);
    }
}
