package cn.oyzh.easyshell.controller.driver;

import cn.oyzh.easyshell.fx.driver.ShellDriverInstallChoice;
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
