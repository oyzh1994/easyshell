package cn.oyzh.easyshell.driver;

import cn.oyzh.fx.db.DBDriverNotFoundException;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

/**
 * 缺失驱动下载页预选属性测试。
 *
 * @author oyzh
 * @since 2026-12-01
 */
public class ShellJdbcDriverContextTest {

    /**
     * 执行usesDriver类型For下载PageSelection处理
     */
    @Test
    public void usesDriverTypeForDownloadPageSelection() {
        DBDriverNotFoundException exception =
                new DBDriverNotFoundException("mysql-8", "MYSQL", "jdbc:mysql://localhost/test");

        assertEquals("MYSQL", ShellJdbcDriverContext.driverType(exception));
    }

    /**
     * 将fallsBack转换为Driver标识When类型IsBlank
     */
    @Test
    public void fallsBackToDriverIdWhenTypeIsBlank() {
        DBDriverNotFoundException exception =
                new DBDriverNotFoundException("oracle-23", "  ", "jdbc:oracle:thin:@localhost:1521:xe");

        assertEquals("oracle-23", ShellJdbcDriverContext.driverType(exception));
    }

    /**
     * 执行returnsNullWithout异常处理
     */
    @Test
    public void returnsNullWithoutException() {
        assertNull(ShellJdbcDriverContext.driverType(null));
    }
}
