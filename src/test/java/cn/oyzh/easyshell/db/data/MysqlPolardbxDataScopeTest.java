package cn.oyzh.easyshell.db.data;

import cn.oyzh.easyshell.db.data.adapter.PolardbxDataAdapter;
import cn.oyzh.easyshell.db.data.adapter.MysqlDataAdapter;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.polardbx.ShellPolardbxClient;
import cn.oyzh.easyshell.mysql.ShellMysqlClient;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

/**
 * MySQL/PolarDB-X 数据页面默认作用域测试。
 *
 * @author oyzh
 * @since 2026-12-14
 */
public class MysqlPolardbxDataScopeTest {

    @Test
    public void polardbxDefaultScopeUsesConnectDatabase() {
        ShellConnect connect = new ShellConnect();
        connect.setDatabase("demo");
        assertEquals("demo", new PolardbxDataAdapter().defaultScope(new ShellPolardbxClient(connect)));
    }

    @Test
    public void mysqlDefaultScopeUsesConnectDatabase() {
        ShellConnect connect = new ShellConnect();
        connect.setDatabase("demo2");
        assertEquals("demo2", new MysqlDataAdapter().defaultScope(new ShellMysqlClient(connect)));
    }

    @Test
    public void blankConnectDatabaseHasNoDefaultScope() {
        assertNull(new PolardbxDataAdapter().defaultScope(new ShellPolardbxClient(new ShellConnect())));
    }
}
