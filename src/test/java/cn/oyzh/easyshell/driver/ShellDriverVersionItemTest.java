package cn.oyzh.easyshell.driver;

import cn.oyzh.common.driver.DriverPackage;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.db.driver.JdbcDriver;
import cn.oyzh.fx.db.driver.JdbcDriverVersion;
import org.junit.Assert;
import org.junit.Test;

/**
 * 协议驱动版本行的展示逻辑测试。
 *
 * <p>版本列表要把清单声明的版本全列出来（装没装都列），所以这一行得能表示三种状态：
 * 当前生效、已安装但不是生效版本、还没安装。</p>
 *
 * @author oyzh
 * @since 2026-12-08
 */
public class ShellDriverVersionItemTest {

    /**
     * 取清单里的 mongodb 声明：三条版本线，服务端下限各不相同。
     *
     * @return 协议驱动
     */
    private DriverPackage mongodb() {
        DriverPackage driverPackage = ShellProtocolDriverRegistry.INSTANCE.findByProtocol("mongodb");
        Assert.assertNotNull(driverPackage);
        return driverPackage;
    }

    @Test
    public void notInstalledDeclaredVersionIsStillListed() {
        DriverPackage mongodb = this.mongodb();
        ShellDriverVersionItem item = new ShellDriverVersionItem(mongodb, "4.7.2", null, false);

        Assert.assertTrue(item.isProtocol());
        Assert.assertFalse(item.isInstalled());
        Assert.assertFalse(item.isDefault());
        Assert.assertEquals("4.7.2", item.getVersionText());
        // 没装也要显示这条线能连多老的服务端，否则用户不知道该选哪个
        Assert.assertEquals("2.6+", item.getServerRangeText());
        // 范围就是全部说明：清单是静态资源，塞进去的文案没法跟着界面语言走
        Assert.assertEquals("", item.getServerRangeTip());
        // 未安装没有来源
        Assert.assertEquals("", item.getSourceText());
        Assert.assertEquals(ShellI18nHelper.driverStatus("missing"), item.getStatusText());
    }

    @Test
    public void installedVersionIsNotDefaultUnlessChosen() {
        DriverPackage mongodb = this.mongodb();
        ShellProtocolDriverRegistry.ExternalVersion external =
                new ShellProtocolDriverRegistry.ExternalVersion("5.17.0", null, 0L);
        ShellDriverVersionItem item = new ShellDriverVersionItem(mongodb, "5.17.0", external, false);

        Assert.assertTrue(item.isInstalled());
        Assert.assertFalse(item.isDefault());
        Assert.assertEquals("4.2+", item.getServerRangeText());
        Assert.assertEquals(ShellI18nHelper.driverStatus("installed"), item.getStatusText());
    }

    @Test
    public void defaultVersionIsMarkedAsDefault() {
        DriverPackage mongodb = this.mongodb();
        ShellProtocolDriverRegistry.ExternalVersion external =
                new ShellProtocolDriverRegistry.ExternalVersion("4.7.2", null, 0L);
        ShellDriverVersionItem item = new ShellDriverVersionItem(mongodb, "4.7.2", external, true);

        Assert.assertTrue(item.isInstalled());
        Assert.assertTrue(item.isDefault());
        Assert.assertEquals("2.6+", item.getServerRangeText());
        Assert.assertEquals(ShellI18nHelper.driverStatus("default"), item.getStatusText());
    }

    /**
     * 失效版本：有安装目录但文件缺失/损坏时显示失效，不再标已安装或默认。
     */
    @Test
    public void invalidExternalVersionShowsInvalidStatus() {
        DriverPackage mongodb = this.mongodb();
        ShellProtocolDriverRegistry.ExternalVersion external =
                new ShellProtocolDriverRegistry.ExternalVersion("5.17.0", null, 0L,
                        false, "driver files incomplete");
        ShellDriverVersionItem item = new ShellDriverVersionItem(mongodb, "5.17.0", external, false);

        Assert.assertTrue(item.isInstalled());
        Assert.assertTrue(item.isInvalid());
        Assert.assertEquals(ShellI18nHelper.driverStatus("invalid"), item.getStatusText());
    }

    /**
     * 清单没声明范围的版本不该编出范围（本地导入的历史版本可能不在 targets 里）。
     */
    @Test
    public void undeclaredVersionHasNoRange() {
        DriverPackage mongodb = this.mongodb();
        ShellDriverVersionItem item = new ShellDriverVersionItem(mongodb, "9.9.9", null, false);

        Assert.assertEquals("", item.getServerRangeText());
        Assert.assertEquals("", item.getServerRangeTip());
    }

    /**
     * JDBC 版本行同样能标「默认」：每套 jar 有独立类加载器，默认版本只决定新连接用哪一套。
     */
    @Test
    public void jdbcVersionRowSupportsDefaultFlag() {
        JdbcDriver driver = new JdbcDriver();
        driver.setId("mysql");
        driver.setName("MySQL 8");
        driver.setType("MYSQL");
        JdbcDriverVersion version = new JdbcDriverVersion();
        version.setVersion("8.0.33");
        version.setSource(JdbcDriverVersion.SOURCE_REMOTE);
        version.setInstalled(true);
        driver.getVersions().add(version);

        ShellDriverVersionItem item = new ShellDriverVersionItem(driver, version, true);
        Assert.assertFalse(item.isProtocol());
        Assert.assertTrue(item.isInstalled());
        Assert.assertTrue(item.isDefault());
        Assert.assertEquals("8.0.33", item.getVersionText());
        Assert.assertEquals("remote", item.getSourceText());
        Assert.assertEquals(ShellI18nHelper.driverStatus("default"), item.getStatusText());
        // JDBC 的范围声明在驱动级，没声明就是空
        Assert.assertEquals("", item.getServerRangeText());

        ShellDriverVersionItem other = new ShellDriverVersionItem(driver, version);
        Assert.assertFalse(other.isDefault());
        Assert.assertEquals(ShellI18nHelper.driverStatus("installed"), other.getStatusText());
    }
}
