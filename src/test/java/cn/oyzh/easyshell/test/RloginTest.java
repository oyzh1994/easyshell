package cn.oyzh.easyshell.test;

import org.apache.commons.net.bsd.RLoginClient;
import org.junit.Test;

import java.io.IOException;

/**
 * Rlogin 连接的测试
 *
 * @author oyzh
 * @since 2025-05-27
 */
public class RloginTest {

    /**
     * 程序入口
     *
     * @param args 参数
     * @throws IOException 异常
     */
    public static void main(String[] args) throws IOException {
        System.setProperty("java.net.preferIPv4Stack", "true");
        RLoginClient client = new RLoginClient();
        client.connect("192.168.3.156", 513);
        client.rlogin("root", "root", "vt100");
    }

    /**
     * 执行test1处理
     *
     * @throws IOException 异常
     */
    @Test
    public void test1() throws IOException {
        System.setProperty("java.net.preferIPv4Stack", "true");
        RLoginClient client = new RLoginClient();
        client.connect("192.168.3.156", 513);
        client.rlogin("root", "root", "vt100");
    }
}
