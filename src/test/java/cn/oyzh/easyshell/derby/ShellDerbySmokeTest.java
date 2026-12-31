package cn.oyzh.easyshell.derby;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.fx.db.param.DBColumnSelectParam;
import cn.oyzh.fx.db.param.DBTableSelectParam;
import org.junit.BeforeClass;
import org.junit.Test;

import java.util.List;

/**
 * Derby 客户端冒烟测试（连接本地 1527 网络服务器）。
 */
public class ShellDerbySmokeTest {

    @BeforeClass
    public static void setUp() throws Throwable {
        JavaFxToolkitSupport.ensureStarted();
        Class.forName("cn.oyzh.easyshell.driver.ShellJdbcDriverContext");
    }

    private static ShellConnect connect() {
        ShellConnect connect = new ShellConnect();
        connect.setName("derby-smoke");
        connect.setType(ShellPrototype.DERBY);
        connect.setOsType(ShellPrototype.DERBY);
        connect.setHost("127.0.0.1:1527");
        connect.setDatabase("derby_meta");
        connect.setUser("APP");
        connect.setPassword("Derby@2026");
        connect.setConnectTimeOut(10);
        connect.setEnvironment("urlMode=tcp\ncreateIfMissing=false\n");
        return connect;
    }

    @Test
    public void smoke() throws Throwable {
        ShellDerbyClient client = new ShellDerbyClient(connect());
        client.start(10000);
        try {
            System.out.println("product=" + client.selectProduct());
            System.out.println("version=" + client.selectVersion());
            System.out.println("schemas=" + client.selectSchemas(null).stream().map(s -> s.getName()).toList());
            System.out.println("tables=" + client.selectTables(new DBTableSelectParam(null, "APP")).stream().map(t -> t.getName()).toList());
            System.out.println("views=" + client.selectViews(new cn.oyzh.fx.db.param.DBViewSelectParam(null, "APP", null)));
            System.out.println("columns=" + client.selectColumns(new DBColumnSelectParam(null, "APP", "T1")).stream().map(c -> c.getName() + ":" + c.getType()).toList());
            System.out.println("database=" + client.database(client.defaultDatabaseName()));
        } finally {
            client.close();
        }
    }
}
