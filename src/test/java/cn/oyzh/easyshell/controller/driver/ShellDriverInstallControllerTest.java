package cn.oyzh.easyshell.controller.driver;

import cn.oyzh.fx.db.driver.JdbcDriver;
import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertEquals;

/**
 * 驱动安装页初始选择测试。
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
                ShellDriverInstallController.initialDriver(
                        List.of(mysqlLegacy, oracle, mysqlDefault), "mysql"));
    }

    /**
     * 将missingDriver类型FallsBack转换为FirstMatchingOrFirstAvailableDriver
     */
    @Test
    public void missingDriverTypeFallsBackToFirstMatchingOrFirstAvailableDriver() {
        JdbcDriver mysql = driver("mysql", "MYSQL", false);
        JdbcDriver oracle = driver("oracle", "ORACLE", true);
        assertEquals(mysql,
                ShellDriverInstallController.initialDriver(
                        List.of(oracle, mysql), "MYSQL"));
        assertEquals(oracle,
                ShellDriverInstallController.initialDriver(
                        List.of(oracle, mysql), "UNKNOWN"));
        assertEquals(oracle,
                ShellDriverInstallController.initialDriver(
                        List.of(oracle, mysql), null));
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
