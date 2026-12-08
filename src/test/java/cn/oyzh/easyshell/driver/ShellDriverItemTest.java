package cn.oyzh.easyshell.driver;

import cn.oyzh.common.driver.DriverPackage;
import cn.oyzh.fx.db.driver.JdbcDriver;
import org.junit.Assert;
import org.junit.Test;

import java.util.List;

/**
 * 驱动行「支持的服务端范围」取值测试。
 */
public class ShellDriverItemTest {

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
     * 协议驱动未安装时没有生效版本，范围列留空。
     */
    @Test
    public void protocolItemWithoutInstallationHasNoRange() {
        DriverPackage mongodb = ShellProtocolDriverRegistry.INSTANCE.findByProtocol("mongodb");
        Assert.assertNotNull(mongodb);
        ShellDriverItem item = ShellDriverItem.of(mongodb, null, List.of(), "remote");
        Assert.assertEquals("", item.getServerRangeText());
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
        Assert.assertEquals("4.2+", mongodb.target("5.16.0").serverRange());
        Assert.assertNull("未声明的版本不该编出范围", mongodb.target("9.9.9"));
    }
}
