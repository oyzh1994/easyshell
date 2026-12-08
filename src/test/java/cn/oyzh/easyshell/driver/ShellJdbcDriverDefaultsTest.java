package cn.oyzh.easyshell.driver;

import cn.oyzh.fx.db.driver.JdbcDriver;
import cn.oyzh.fx.db.driver.JdbcDriverVersion;
import org.junit.Assert;
import org.junit.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * JDBC 驱动默认版本解析测试。
 *
 * <p>JDBC 每套 jar 有独立的类加载器，所以「设为默认」只影响之后新开的连接——这里的边界是
 * 「记录指向的版本必须真装着」，否则连接时会找不到 jar。</p>
 *
 * @author oyzh
 * @since 2026-12-08
 */
public class ShellJdbcDriverDefaultsTest {

    /**
     * 构造一条 JDBC 驱动线。
     *
     * @param id       驱动标识
     * @param type     数据库类型
     * @param versions 已安装版本
     * @return 驱动
     */
    private JdbcDriver driver(String id, String type, String... versions) {
        JdbcDriver driver = new JdbcDriver();
        driver.setId(id);
        driver.setName(id);
        driver.setType(type);
        for (String version : versions) {
            JdbcDriverVersion entry = new JdbcDriverVersion();
            entry.setVersion(version);
            entry.setSource(JdbcDriverVersion.SOURCE_REMOTE);
            entry.setInstalled(true);
            driver.getVersions().add(entry);
        }
        return driver;
    }

    @Test
    public void preferredVersionFollowsRecord() throws Exception {
        Path drivers = Files.createTempDirectory("easyshell-jdbc-defaults-");
        JdbcDriver mysql8 = this.driver("mysql8", "MYSQL", "8.0.33", "8.4.0");
        JdbcDriver mysql5 = this.driver("mysql5", "MYSQL", "5.1.49");

        // 没点过「设为默认」时什么都不该变：选择权仍旧交给清单与已装版本
        Assert.assertNull(ShellJdbcDriverDefaults.preferredVersion(drivers, mysql8));
        Assert.assertNull(ShellJdbcDriverDefaults.defaultDriver(drivers, "MYSQL",
                List.of(mysql8, mysql5)));

        ShellDriverDefaults.setVersion(drivers, "mysql5", "5.1.49");
        JdbcDriverVersion preferred = ShellJdbcDriverDefaults.preferredVersion(drivers, mysql5);
        Assert.assertNotNull(preferred);
        Assert.assertEquals("5.1.49", preferred.getVersion());
        // 同一类型下只有一条线有记录，它就是该类型的默认线
        JdbcDriver defaultDriver = ShellJdbcDriverDefaults.defaultDriver(drivers, "MYSQL",
                List.of(mysql8, mysql5));
        Assert.assertNotNull(defaultDriver);
        Assert.assertEquals("mysql5", defaultDriver.getId());
        // 别的类型不受影响
        Assert.assertNull(ShellJdbcDriverDefaults.defaultDriver(drivers, "ORACLE",
                List.of(mysql8, mysql5)));
    }

    @Test
    public void recordPointingToMissingVersionIsIgnored() throws Exception {
        Path drivers = Files.createTempDirectory("easyshell-jdbc-defaults-");
        JdbcDriver mysql8 = this.driver("mysql8", "MYSQL", "8.0.33");

        // 记录指向的版本没装（比如被手工删了目录）：不能钉死它，否则连接时报缺驱动
        ShellDriverDefaults.setVersion(drivers, "mysql8", "9.9.9");
        Assert.assertNull(ShellJdbcDriverDefaults.preferredVersion(drivers, mysql8));
        Assert.assertNull(ShellJdbcDriverDefaults.defaultDriver(drivers, "MYSQL",
                List.of(mysql8)));
    }

    /**
     * 自动选择的回落顺序：用户默认 → 清单声明版本（装了才算）→ 已装最高版本。
     */
    @Test
    public void resolveFollowsDefaultThenDeclaredThenNewest() throws Exception {
        Path drivers = Files.createTempDirectory("easyshell-jdbc-defaults-");
        JdbcDriver mysql8 = this.driver("mysql8", "MYSQL", "8.0.33", "8.4.0");
        mysql8.setLatestVersion("8.4.0");
        JdbcDriver mysql5 = this.driver("mysql5", "MYSQL", "5.1.49");

        // 没记录：清单声明的 8.4.0 已装，取它
        ShellJdbcDriverDefaults.Resolved resolved = ShellJdbcDriverDefaults.resolve(
                drivers, "MYSQL", List.of(mysql8, mysql5));
        Assert.assertNotNull(resolved);
        Assert.assertEquals("mysql8", resolved.driver().getId());
        Assert.assertEquals("8.4.0", resolved.version().getVersion());

        // 声明的版本没装：回落到已装最高（8.4.0 > 8.0.33 > 5.1.49）
        mysql8.setLatestVersion("9.9.9");
        resolved = ShellJdbcDriverDefaults.resolve(drivers, "MYSQL", List.of(mysql8, mysql5));
        Assert.assertEquals("8.4.0", resolved.version().getVersion());

        // 用户设的默认优先，即便不是最新
        ShellDriverDefaults.setVersion(drivers, "mysql5", "5.1.49");
        resolved = ShellJdbcDriverDefaults.resolve(drivers, "MYSQL", List.of(mysql8, mysql5));
        Assert.assertEquals("mysql5", resolved.driver().getId());
        Assert.assertEquals("5.1.49", resolved.version().getVersion());
    }

    @Test
    public void blankTypeOrNullDriverIsSafe() throws Exception {
        Path drivers = Files.createTempDirectory("easyshell-jdbc-defaults-");
        Assert.assertNull(ShellJdbcDriverDefaults.preferredVersion(drivers, null));
        Assert.assertNull(ShellJdbcDriverDefaults.defaultDriver(drivers, null,
                List.of(this.driver("mysql8", "MYSQL", "8.0.33"))));
        Assert.assertNull(ShellJdbcDriverDefaults.defaultDriver(drivers, "MYSQL", null));
    }
}
