package cn.oyzh.easyshell.driver;

import cn.oyzh.common.driver.DriverPackage;
import cn.oyzh.easyshell.fx.driver.ShellDriverStatusFilter;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.db.driver.JdbcDriver;
import cn.oyzh.fx.db.driver.JdbcDriverVersion;
import org.junit.Assert;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

/**
 * 驱动行「支持的服务端范围」取值测试。
 *
 * @author oyzh
 * @since 2026-12-08
 */
public class ShellDriverItemTest {

    /**
     * 同类型的分裂版本线在主列表只占一行，但版本线本身保留给版本列表页。
     */
    @Test
    public void jdbcSplitLinesAreMergedIntoOneRow() {
        JdbcDriver legacy = groupLine("h2-1.x", "H2 1.x", "1.4.200", "1.4.200", false);
        JdbcDriver modern = groupLine("h2-2-to-2.4", "H2 2.0 to 2.4", "2.4.240", "2.4.240", false);
        JdbcDriver latest = groupLine("h2-2.5-or-later", "H2 2.5 or later",
                "2.5.252", "2.5.252", true);

        ShellDriverItem item = ShellDriverItem.ofJdbcGroup(List.of(legacy, modern, latest));
        Assert.assertEquals("H2", item.getName());
        // 默认线做代表：要求版本取它的，已安装版本取各条线的并集
        Assert.assertEquals("2.5.252", item.getRequiredText());
        Assert.assertEquals("2.5.252, 2.4.240, 1.4.200", item.getInstalledText());
        Assert.assertTrue(item.isInstalled());
        Assert.assertEquals(3, item.getJdbcLines().size());
        Assert.assertTrue(item.getDeclaredVersions().contains("1.4.200"));
        Assert.assertTrue(item.getDeclaredVersions().contains("2.5.252"));

        // 只有一条声明时不改名，保留清单里的可读名称
        JdbcDriver db2 = groupLine("db2", "IBM Db2 (JCC)", "12.1.5.0", "12.1.5.0", true);
        Assert.assertEquals("IBM Db2 (JCC)", ShellDriverItem.ofJdbcGroup(List.of(db2)).getName());
    }

    /**
     * 构造一条 JDBC 版本线，带一个已安装的驱动版本。
     */
    private static JdbcDriver groupLine(String id, String name, String required,
                                        String installedVersion, boolean isDefault) {
        JdbcDriver driver = new JdbcDriver();
        driver.setId(id);
        driver.setName(name);
        driver.setType("H2");
        driver.setLatestVersion(required);
        driver.setDefault(isDefault);
        JdbcDriverVersion version = new JdbcDriverVersion();
        version.setVersion(installedVersion);
        version.setInstalled(true);
        driver.setVersions(new ArrayList<>(List.of(version)));
        return driver;
    }

    /**
     * JDBC 驱动把服务端范围声明在驱动级，直接展示。
     */
    @Test
    public void jdbcItemShowsDriverLevelServerRange() {
        JdbcDriver driver = new JdbcDriver();
        driver.setServerVersionMin("5.7");
        driver.setServerVersionMaxExclusive("9.0");
        Assert.assertEquals("5.7 ~ <9.0", ShellDriverItem.of(driver).getServerRangeText());

        // 只声明下限时展示为「5.7+」
        JdbcDriver lowerOnly = new JdbcDriver();
        lowerOnly.setServerVersionMin("5.7");
        Assert.assertEquals("5.7+", ShellDriverItem.of(lowerOnly).getServerRangeText());

        // 没有声明就不编造范围
        Assert.assertEquals("", ShellDriverItem.of(new JdbcDriver()).getServerRangeText());
    }

    /**
     * 批量一键升级只纳入「已安装但版本不一致且能从仓库下载的外置协议驱动」。
     *
     * <p>未安装走安装页（按钮是「安装」），版本一致没有可升级内容，本地/自定义等
     * 不能再下载的驱动没有仓库坐标；JDBC 允许按服务端版本自行选择，不纳入批量升级。</p>
     */
    @Test
    public void protocolUpgradeOnlyForInstalledMismatchThatCanDownload() {
        DriverPackage redis = ShellProtocolDriverRegistry.INSTANCE.findByProtocol("redis");
        Assert.assertNotNull(redis);
        Assert.assertTrue(redis.isAutoDownload());
        // 外置协议驱动：已装旧版 → 需升级且纳入一键升级
        ShellDriverItem outdated = ShellDriverItem.of(redis, null, List.of("7.0.0"), "remote");
        Assert.assertTrue(outdated.isUpgrade());
        Assert.assertTrue(outdated.isProtocolUpgrade());
        // 未安装：可安装但不在批量一键升级范围
        ShellDriverItem missing = ShellDriverItem.of(redis, null, List.of(), "remote");
        Assert.assertTrue(missing.isInstallable());
        Assert.assertFalse(missing.isProtocolUpgrade());
        Assert.assertTrue(missing.isPendingInstall());
        // 已装且版本一致：无需升级，也不在一键安装范围
        ShellDriverItem current = ShellDriverItem.of(redis, null,
                List.of(redis.getVersion()), "remote");
        Assert.assertFalse(current.isUpgrade());
        Assert.assertFalse(current.isProtocolUpgrade());
        Assert.assertFalse(current.isPendingInstall());
        // 已装旧版：一键升级与一键安装都可将其补齐到清单版本
        Assert.assertTrue(outdated.isPendingInstall());

        // JDBC 驱动即使版本不一致且可下载，也不纳入外置协议批量一键升级
        JdbcDriver jdbc = new JdbcDriver();
        jdbc.setId("h2");
        jdbc.setType("H2");
        jdbc.setLatestVersion("2.4.240");
        jdbc.setMaven("com.h2database:h2:2.4.240");
        jdbc.setAutoDownload(true);
        JdbcDriverVersion old = new JdbcDriverVersion();
        old.setVersion("2.0.0");
        old.setInstalled(true);
        jdbc.setVersions(new ArrayList<>(List.of(old)));
        ShellDriverItem jdbcUpgrade = ShellDriverItem.of(jdbc);
        Assert.assertTrue(jdbcUpgrade.isUpgrade());
        Assert.assertFalse(jdbcUpgrade.isProtocolUpgrade());
        // 可自动下载但尚未装到要求版本的 JDBC 驱动纳入一键安装
        Assert.assertTrue(jdbcUpgrade.isPendingInstall());
        // 不能再从仓库下载（本地/自定义外置驱动）→ 仍是需升级，但不在一键升级范围
        jdbc.setAutoDownload(false);
        ShellDriverItem local = ShellDriverItem.of(jdbc);
        Assert.assertTrue(local.isUpgrade());
        Assert.assertFalse(local.isProtocolUpgrade());
        Assert.assertFalse(local.isPendingInstall());
        // 未安装且可自动下载的 JDBC 驱动纳入一键安装
        JdbcDriver missingJdbc = new JdbcDriver();
        missingJdbc.setId("sqlite-missing");
        missingJdbc.setType("SQLite");
        missingJdbc.setLatestVersion("3.49.1");
        missingJdbc.setMaven("org.xerial:sqlite-jdbc:3.49.1");
        missingJdbc.setAutoDownload(true);
        Assert.assertTrue(ShellDriverItem.of(missingJdbc).isPendingInstall());
    }

    /**
     * 失效状态：有安装记录但文件缺失/损坏时，不再算已安装，操作切到升级重新安装。
     */
    @Test
    public void invalidProtocolDriverIsNeitherInstalledNorMissing() {
        DriverPackage redis = ShellProtocolDriverRegistry.INSTANCE.findByProtocol("redis");
        Assert.assertNotNull(redis);
        ShellDriverItem invalid = ShellDriverItem.of(redis, null,
                List.of("7.0.0"), "remote", null, null, true);

        Assert.assertEquals(ShellDriverItem.Status.INVALID, invalid.getStatus());
        Assert.assertTrue(invalid.isInvalid());
        Assert.assertFalse(invalid.isInstalled());
        Assert.assertFalse(invalid.isUpgrade());
        Assert.assertEquals(ShellI18nHelper.driverStatus("invalid"), invalid.getStatusText());
        Assert.assertEquals(ShellI18nHelper.driverUpgrade(), invalid.getActionText());
        // 失效且可下载的外置协议驱动也纳入顶部一键升级，直接重装清单要求的版本
        Assert.assertTrue(invalid.isProtocolUpgrade());
        Assert.assertTrue(ShellDriverStatusFilter.INVALID.matches(invalid));
        Assert.assertFalse(ShellDriverStatusFilter.INSTALLED.matches(invalid));
    }

    /**
     * 协议驱动还没装时，按清单推荐的版本报服务端范围。
     *
     * <p>一行一个驱动，范围也只讲一个版本：装了就是生效版本的，没装就是推荐版本的。
     * 其余版本能连什么服务端在版本列表里逐行给出，不在列表页把所有版本拼成一列。</p>
     */
    @Test
    public void protocolItemShowsRecommendedVersionRangeBeforeInstall() {
        DriverPackage mongodb = ShellProtocolDriverRegistry.INSTANCE.findByProtocol("mongodb");
        Assert.assertNotNull(mongodb);
        ShellDriverItem mongodbItem = ShellDriverItem.of(mongodb, null, List.of(), "remote");
        Assert.assertEquals("3.6+", mongodbItem.getServerRangeText());
        Assert.assertEquals("4.11.5", mongodbItem.getRequiredText());

        DriverPackage zookeeper = ShellProtocolDriverRegistry.INSTANCE.findByProtocol("zookeeper");
        Assert.assertNotNull(zookeeper);
        ShellDriverItem zookeeperItem = ShellDriverItem.of(zookeeper, null, List.of(), "remote");
        Assert.assertEquals("3.5+", zookeeperItem.getServerRangeText());
        Assert.assertEquals("3.10.0", zookeeperItem.getRequiredText());
    }

    /**
     * 要求版本只有一个值：清单推荐的版本。
     *
     * <p>声明了多个版本不等于「要求多个版本」。rlogin / webdav / zookeeper 这类驱动声明的
     * 备选版本是并列的可选线，建议的只有一个（zookeeper 3.10.0、telnet 3.13.0）。</p>
     */
    @Test
    public void requiredTextIsTheRecommendedVersionOnly() {
        for (String protocol : List.of("telnet", "rlogin", "rsh", "ftp", "webdav", "smb", "serial")) {
            DriverPackage driverPackage = ShellProtocolDriverRegistry.INSTANCE.findByProtocol(protocol);
            Assert.assertNotNull(protocol, driverPackage);
            Assert.assertTrue(protocol + " 应该声明多个版本", driverPackage.isMultiVersion());
            Assert.assertEquals(protocol, driverPackage.getVersion(),
                    ShellDriverItem.of(driverPackage, null, List.of(), "remote").getRequiredText());
        }
    }

    /**
     * 装了有生效版本时显示那一个版本的范围。
     */
    @Test
    public void protocolItemShowsActiveVersionRangeOnly() {
        DriverPackage zookeeper = ShellProtocolDriverRegistry.INSTANCE.findByProtocol("zookeeper");
        Assert.assertNotNull(zookeeper);
        // 装了 3.4.14 就显示它能连的服务端，不再是推荐版本的 3.5+
        ShellDriverItem item = ShellDriverItem.of(zookeeper, null, List.of("3.4.14"), "remote", "3.4.14");
        Assert.assertEquals("<3.5", item.getServerRangeText());
        // 要求版本不跟着变：推荐版本是 3.10.0，用户选了备选版本不代表要求变了
        Assert.assertEquals("3.10.0", item.getRequiredText());
        Assert.assertEquals("3.4.14", item.getInstalledText());
    }

    /**
     * 三列各说各事：已安装版本列列出装过的全部版本，要求版本是清单声明的那一个，
     * 默认版本是当前实际生效的那一个（协议驱动换它要重启）。
     */
    @Test
    public void installedRequiredAndDefaultVersionsAreIndependent() {
        DriverPackage zookeeper = ShellProtocolDriverRegistry.INSTANCE.findByProtocol("zookeeper");
        Assert.assertNotNull(zookeeper);
        // 3.4.14 与 3.10.0 都装着，但默认用的是 3.4.14
        ShellDriverItem item = ShellDriverItem.of(zookeeper, null,
                List.of("3.10.0", "3.4.14"), "remote", "3.4.14", "3.4.14");
        Assert.assertEquals("3.10.0, 3.4.14", item.getInstalledText());
        Assert.assertEquals("3.10.0", item.getRequiredText());
        Assert.assertEquals("3.4.14", item.getDefaultVersionText());

        // 没指定默认版本时留空，不与要求版本混为一谈
        ShellDriverItem noDefault = ShellDriverItem.of(zookeeper, null,
                List.of("3.10.0"), "remote", "3.10.0", null);
        Assert.assertEquals("--", noDefault.getDefaultVersionText());
    }

    /**
     * JDBC 默认版本只影响没显式选版本的连接，与已安装列表互不影响。
     */
    @Test
    public void jdbcDefaultVersionIsShownIndependently() {
        JdbcDriver driver = new JdbcDriver();
        Assert.assertEquals("--", ShellDriverItem.of(driver).getDefaultVersionText());
        Assert.assertEquals("8.0.33",
                ShellDriverItem.of(driver, "8.0.33").getDefaultVersionText());
    }

    /**
     * 协议驱动装了哪几个版本，与清单里声明的范围一一对应。
     *
     * <p>不依赖本机装了什么：只校验「清单声明」这一层，装没装不影响范围声明的正确性。</p>
     */
    @Test
    public void protocolPackageDeclaresRangePerVersionLine() {
        DriverPackage mongodb = ShellProtocolDriverRegistry.INSTANCE.findByProtocol("mongodb");
        Assert.assertNotNull(mongodb);
        Assert.assertEquals("2.6+", mongodb.target("4.7.2").serverRange());
        Assert.assertEquals("3.6+", mongodb.target("4.11.5").serverRange());
        Assert.assertEquals("4.2+", mongodb.target("5.17.0").serverRange());
        Assert.assertNull("未声明的版本不该编出范围", mongodb.target("9.9.9"));
    }
}
