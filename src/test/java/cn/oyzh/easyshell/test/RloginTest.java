package cn.oyzh.easyshell.test;

import cn.oyzh.easyshell.rlogin.PatchedRLoginClient;
import org.apache.commons.net.bsd.RLoginClient;
import org.junit.Test;

import java.io.IOException;

import static org.junit.Assert.assertTrue;

/**
 * RLogin 连接的测试
 *
 * @author oyzh
 * @since 2025-05-27
 */
public class RloginTest {

    /**
     * 连接本地 RLogin 容器并完成登录
     *
     * @return RLogin客户端
     * @throws IOException 异常
     */
    private static RLoginClient connect() throws IOException {
        String host = System.getProperty("test.rlogin.host", "127.0.0.1");
        int port = Integer.parseInt(System.getProperty("test.rlogin.port", "1513"));
        String user = System.getProperty("test.rlogin.user", "root");
        String password = System.getProperty("test.rlogin.password", "123456");
        RLoginClient client = port >= 1024 ? new PatchedRLoginClient() : new RLoginClient();
        client.connect(host, port);
        client.rlogin(user, password, "vt100");
        return client;
    }

    /**
     * 程序入口
     *
     * @param args 参数
     * @throws IOException 异常
     */
    public static void main(String[] args) throws IOException {
        System.setProperty("java.net.preferIPv4Stack", "true");
        RLoginClient client = connect();
        client.disconnect();
    }

    /**
     * 执行test1处理
     *
     * @throws IOException 异常
     */
    @Test
    public void test1() throws IOException {
        System.setProperty("java.net.preferIPv4Stack", "true");
        RLoginClient client = connect();
        try {
            assertTrue("rlogin should stay connected", client.isConnected());
        } finally {
            client.disconnect();
        }
    }
}
