package cn.oyzh.easyshell.controller.driver;

import cn.oyzh.common.driver.DriverPackage;
import cn.oyzh.easyshell.driver.ShellDriverDefaults;
import cn.oyzh.easyshell.driver.ShellProtocolDriverRegistry;
import cn.oyzh.easyshell.fx.driver.ShellDriverInstallChoice;
import cn.oyzh.easyshell.fx.driver.ShellDriverInstallGroup;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.db.driver.JdbcDriver;
import org.junit.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * 驱动安装页初始选择测试。
 *
 * @author oyzh
 * @since 2026-11-29
 */
public class ShellDriverInstallControllerTest {

    /**
     * 执行missingDriver类型Selects默认值DriverThat类型处理
     */
    @Test
    public void missingDriverTypeSelectsDefaultDriverOfThatType() {
        JdbcDriver mysqlLegacy = driver("mysql-legacy", "MYSQL", false);
        JdbcDriver mysqlDefault = driver("mysql-default", "MYSQL", true);
        JdbcDriver oracle = driver("oracle", "ORACLE", true);
        assertEquals(mysqlDefault,
                ShellDriverInstallController.initialChoice(List.of(
                        ShellDriverInstallChoice.ofJdbc(mysqlLegacy, "legacy"),
                        ShellDriverInstallChoice.ofJdbc(oracle, "oracle"),
                        ShellDriverInstallChoice.ofJdbc(mysqlDefault, "default")), "mysql").driver());
    }

    /**
     * 将missingDriver类型FallsBack转换为FirstMatchingOrFirstAvailableDriver
     */
    @Test
    public void missingDriverTypeFallsBackToFirstMatchingOrFirstAvailableDriver() {
        JdbcDriver mysql = driver("mysql", "MYSQL", false);
        JdbcDriver oracle = driver("oracle", "ORACLE", true);
        List<ShellDriverInstallChoice> choices = List.of(
                ShellDriverInstallChoice.ofJdbc(oracle, "oracle"),
                ShellDriverInstallChoice.ofJdbc(mysql, "mysql"));
        assertEquals(mysql, ShellDriverInstallController.initialChoice(choices, "MYSQL").driver());
        assertEquals(oracle, ShellDriverInstallController.initialChoice(choices, "UNKNOWN").driver());
        assertEquals(oracle, ShellDriverInstallController.initialChoice(choices, null).driver());
    }

    /**
     * 从驱动页带过来的选中行优先，标识不存在时再按类型回落。
     */
    @Test
    public void selectedDriverIdWinsOverTypeDefault() {
        JdbcDriver mysql = driver("mysql", "MYSQL", true);
        JdbcDriver oracle = driver("oracle", "ORACLE", true);
        List<ShellDriverInstallChoice> choices = List.of(
                ShellDriverInstallChoice.ofJdbc(oracle, "oracle"),
                ShellDriverInstallChoice.ofJdbc(mysql, "mysql"));
        assertEquals(oracle,
                ShellDriverInstallController.initialChoice(choices, "MYSQL", "oracle").driver());
        assertEquals(mysql,
                ShellDriverInstallController.initialChoice(choices, "ORACLE", "mysql").driver());
        // 标识命中不到就按类型选，不因为传了个陌生标识就退化成第一个
        assertEquals(mysql,
                ShellDriverInstallController.initialChoice(choices, "MYSQL", "missing").driver());
    }

    /**
     * 版本项要带上该版本支持的服务端范围。
     *
     * <p>MongoDB 的三条版本线互不兼容（服务端下限 2.6 / 3.6 / 4.2），
     * 只给版本号用户没法判断该装哪个去连手头的服务端。</p>
     */
    @Test
    public void protocolVersionTextCarriesServerRange() {
        DriverPackage mongodb = ShellProtocolDriverRegistry.INSTANCE.findByProtocol("mongodb");
        assertNotNull(mongodb);
        assertEquals("4.7.2  ·  MongoDB 2.6+",
                ShellDriverInstallController.versionText(mongodb, "4.7.2"));
        assertEquals("4.11.5  ·  MongoDB 3.6+",
                ShellDriverInstallController.versionText(mongodb, "4.11.5"));
        assertEquals("5.17.0  ·  MongoDB 4.2+",
                ShellDriverInstallController.versionText(mongodb, "5.17.0"));
        // 未声明范围的协议保持原样，不硬拼产品名
        DriverPackage redis = ShellProtocolDriverRegistry.INSTANCE.findByProtocol("redis");
        assertNotNull(redis);
        assertEquals("8.1.0", ShellDriverInstallController.versionText(redis, "8.1.0"));
        assertEquals("9.9.9", ShellDriverInstallController.versionText(mongodb, "9.9.9"));
    }

    /**
     * 同类型的 JDBC 版本线合并在一个分组里，服务端版本下拉给出每个版本线的范围。
     */
    @Test
    public void jdbcLinesAreMergedIntoOneGroup() {
        JdbcDriver legacy = driver("mysql-5.x", "MYSQL", false);
        legacy.setName("MySQL 5.x");
        legacy.setMaven("mysql:mysql-connector-java:5.1.49");
        legacy.setAutoDownload(true);
        legacy.setVersionPrefix("5.1.");
        JdbcDriver modern = driver("mysql-6-or-later", "MYSQL", true);
        modern.setName("MySQL 6 or later");
        modern.setMaven("com.mysql:mysql-connector-j:26.10.0");
        modern.setAutoDownload(true);
        modern.setMinVersion("6.0.0");
        JdbcDriver h2 = driver("h2-1.x", "H2", false);
        h2.setName("H2 1.x");
        h2.setMaven("com.h2database:h2:1.4.200");
        h2.setAutoDownload(true);
        h2.setVersionPrefix("1.4.");

        List<ShellDriverInstallGroup> groups = ShellDriverInstallGroup.ofJdbc(
                List.of(legacy, modern, h2));
        assertEquals(2, groups.size());
        assertEquals("MySQL", groups.get(0).label());
        assertEquals("H2", groups.get(1).label());
        assertEquals(List.of("6+", "5.x"), groups.get(0).variants().stream()
                .map(ShellDriverInstallGroup.Variant::serverVersion).toList());
        assertEquals(modern, groups.get(0).variants().get(0).choice().driver());
        assertEquals(legacy, groups.get(0).variants().get(1).choice().driver());
        // 默认选中标记为 default 的驱动线，而不是排序后的第一项
        assertEquals(modern, groups.get(0).defaultVariant().choice().driver());
        assertTrue(groups.get(0).contains(ShellDriverInstallChoice.ofJdbc(legacy, "legacy")));
    }

    /**
     * 达梦只保留 jre11 一条线，没有服务端范围时只有「通用」，不再用 JDK 拆选项。
     */
    @Test
    public void jdkTargetDoesNotSplitUniversalRange() {
        JdbcDriver jre11 = driver("dm-8-jre11", "DM", true);
        jre11.setName("dm-8-jre11");
        jre11.setMaven("com.dameng:DmJdbcDriver11:8.1.5.45");
        jre11.setAutoDownload(true);
        jre11.setJdkTarget("11");

        ShellDriverInstallGroup group = ShellDriverInstallGroup.ofJdbc(List.of(jre11)).getFirst();
        assertEquals(List.of(ShellI18nHelper.driverUniversal()),
                group.variants().stream().map(ShellDriverInstallGroup.Variant::serverVersion).toList());
    }

    /**
     * 闭区间在安装页写成「2-2.5」，单边界与「通用」保持原样。
     */
    @Test
    public void boundedRangeIsDisplayedWithDash() {
        JdbcDriver h2 = driver("h2-2-to-2.4", "H2", false);
        h2.setName("H2 2.0 to 2.4");
        h2.setMaven("com.h2database:h2:2.4.240");
        h2.setAutoDownload(true);
        h2.setMinVersion("2.0.0");
        h2.setMaxVersionExclusive("2.5.0");
        assertEquals("2-2.5", ShellDriverInstallGroup.jdbcServerVersion(h2));
        assertEquals("3.6-9.0", ShellDriverInstallGroup.displayRange("3.6 ~ <9.0"));
        assertEquals("3.5+", ShellDriverInstallGroup.displayRange("3.5+"));
        assertEquals("<3.5", ShellDriverInstallGroup.displayRange("<3.5"));
        assertEquals(ShellI18nHelper.driverUniversal(),
                ShellDriverInstallGroup.displayRange(ShellI18nHelper.driverUniversal()));
    }

    /**
     * 协议驱动按清单 targets 拆出服务端版本选项，没有范围的只有「通用」一项。
     */
    @Test
    public void protocolRangesBecomeServerVersions() {
        DriverPackage mongodb = ShellProtocolDriverRegistry.INSTANCE.findByProtocol("mongodb");
        assertNotNull(mongodb);
        ShellDriverInstallGroup group = ShellDriverInstallGroup.ofProtocol(mongodb);
        assertEquals("MongoDB", group.label());
        // 服务端版本按新到旧排列，默认选中第一项即最新版本线 4.2+
        assertEquals(List.of("4.2+", "3.6+", "2.6+"), group.variants().stream()
                .map(ShellDriverInstallGroup.Variant::serverVersion).toList());
        assertTrue(group.variants().get(0).versions().contains("5.17.0"));
        assertTrue(group.variants().get(1).versions().contains("4.11.5"));
        assertTrue(group.variants().get(2).versions().contains("4.7.2"));
        // 排序后第一项是最新版本，但默认仍选中清单声明的版本 4.11.5 所在项
        assertEquals("3.6+", group.defaultVariant().serverVersion());
        assertTrue(group.defaultVariant().versions().contains("4.11.5"));

        DriverPackage redis = ShellProtocolDriverRegistry.INSTANCE.findByProtocol("redis");
        assertNotNull(redis);
        ShellDriverInstallGroup generic = ShellDriverInstallGroup.ofProtocol(redis);
        assertEquals(1, generic.variants().size());
        assertEquals(ShellI18nHelper.driverUniversal(), generic.variants().get(0).serverVersion());
    }

    /**
     * 升级成功后把刚装的版本记为默认：程序适配的最佳版本下次开连接直接用。
     */
    @Test
    public void upgradeWritesDefaultVersion() throws Exception {
        Path drivers = Files.createTempDirectory("easyshell-upgrade-default-");
        try {
            JdbcDriver mysql = driver("mysql8", "MYSQL", false);
            // 升级模式：写入新版本
            ShellDriverInstallController.applyUpgradeDefault(drivers, mysql, "8.4.0", true);
            assertEquals("8.4.0", ShellDriverDefaults.versionOf(drivers, "mysql8"));
        } finally {
            deleteTree(drivers);
        }
    }

    /**
     * 普通安装不覆盖用户既有默认；空版本 / 空驱动同样不写。
     */
    @Test
    public void plainInstallDoesNotOverrideDefault() throws Exception {
        Path drivers = Files.createTempDirectory("easyshell-install-default-");
        try {
            JdbcDriver mysql = driver("mysql8", "MYSQL", false);
            ShellDriverDefaults.setVersion(drivers, "mysql8", "8.0.33");
            // 普通安装（用户自己挑版本）：不动既有默认
            ShellDriverInstallController.applyUpgradeDefault(drivers, mysql, "5.7.44", false);
            assertEquals("8.0.33", ShellDriverDefaults.versionOf(drivers, "mysql8"));
            // 升级模式但版本为空 / 驱动为空：不写
            ShellDriverInstallController.applyUpgradeDefault(drivers, mysql, "", true);
            ShellDriverInstallController.applyUpgradeDefault(drivers, null, "8.4.0", true);
            assertEquals("8.0.33", ShellDriverDefaults.versionOf(drivers, "mysql8"));
        } finally {
            deleteTree(drivers);
        }
    }

    /**
     * 递归删除临时驱动目录（默认版本记录会写入子文件）。
     */
    private static void deleteTree(Path root) throws Exception {
        if (root == null || !Files.exists(root)) {
            return;
        }
        try (var paths = Files.walk(root)) {
            paths.sorted(java.util.Comparator.reverseOrder()).forEach(path -> {
                try {
                    Files.deleteIfExists(path);
                } catch (Exception ex) {
                    throw new RuntimeException(ex);
                }
            });
        }
    }

    /**
     * 获取driver
     *
     * @param id 标识
     * @param type 类型
     * @param defaultDriver 默认值Driver
     * @return 处理结果
     */
    private static JdbcDriver driver(String id, String type, boolean defaultDriver) {
        JdbcDriver driver = new JdbcDriver();
        driver.setId(id);
        driver.setType(type);
        driver.setDefault(defaultDriver);
        return driver;
    }
}
