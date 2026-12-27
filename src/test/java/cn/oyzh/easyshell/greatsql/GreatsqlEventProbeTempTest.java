package cn.oyzh.easyshell.greatsql;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.greatsql.object.GreatsqlDatabase;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.util.greatsql.ShellGreatsqlColumnUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.event.DBEvent;
import org.junit.Test;

/**
 * GreatsqlEventProbeTempTest 测试类。
 *
 * @author oyzh
 * @since 2026-12-25
 */
public class GreatsqlEventProbeTempTest {

    @Test
    public void probe() throws Throwable {
        ShellJdbcDriverContext.initialize();
        ShellGreatsqlColumnUtil.init();
        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.GREATSQL);
        connect.setHost("127.0.0.1:13307");
        connect.setUser("root");
        connect.setPassword("greatsql@2026");
        connect.setSSLMode(false);
        connect.setConnectTimeOut(5);
        ShellGreatsqlClient client = new ShellGreatsqlClient(connect);
        client.start(5000);
        System.out.println("PROBE connected=" + client.isConnected() + " dialect=" + client.getDialect());
        DBEvent event = client.selectEvent(client.eventParam("demo", null, "ev_demo_cleanup"));
        System.out.println("PROBE event=" + event);
        if (event != null) {
            System.out.println("PROBE def=[" + event.getDefinition() + "]");
            System.out.println("PROBE createDef=[" + event.getCreateDefinition() + "]");
            System.out.println("PROBE status=" + event.getEventStatus() + " type=" + event.getType() + " definer=" + event.getDefiner());
        }
        client.close();
    }
}