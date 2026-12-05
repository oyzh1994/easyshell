package cn.oyzh.easyshell.test;

import net.schmizz.sshj.SSHClient;
import net.schmizz.sshj.connection.ConnectionException;
import net.schmizz.sshj.connection.channel.direct.Session;
import net.schmizz.sshj.transport.TransportException;
import org.junit.Test;

/**
 * SCP 文件传输的测试
 *
 * @author oyzh
 * @since 2025-06-09
 */
public class ScpTest {

    /**
     * 执行test1处理
     *
     * @throws TransportException 异常
     * @throws ConnectionException 异常
     */
    @Test
    public void test1() throws TransportException, ConnectionException {

        SSHClient sshClient = new SSHClient();
        Session session = sshClient.startSession();

        Session.Shell shell = session.startShell();

    }
}
