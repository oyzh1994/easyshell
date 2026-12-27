package cn.oyzh.easyshell.test;

import cn.oyzh.easyshell.ssh.ShellSSHClient;
import cn.oyzh.easyshell.ssh.ShellSSHTtyConnector;

/**
 * 测量 SSH 连接、终端就绪和首屏首包的耗时，用于排查交互式终端启动性能。
 *
 * @author oyzh
 * @since 2026-10-26
 */
public final class ShellSSHFirstScreenProfile {

    /**
     * 构造ShellSSHFirstScreenProfile实例
     */
    private ShellSSHFirstScreenProfile() {
    }

    /**
     * 程序入口
     *
     * @param args 参数
     * @throws Exception 异常
     */
    public static void main(String[] args) throws Exception {
        int hostIndex = Integer.getInteger("test.host.index", 6);
        ShellJSchTestHosts.Host host = ShellJSchTestHosts.load(hostIndex);
        try (ShellSSHClient client = new ShellSSHClient(host.newConnect())) {
            client.setVerifyFailureCallback(current -> null);
            ShellJSchTestHosts.acceptHostKeys(client);

            long start = System.nanoTime();
            client.start(15000);
            long connected = System.nanoTime();

            ShellSSHTtyConnector connector = new ShellSSHTtyConnector(client);
            long connectorCreated = System.nanoTime();
            connector.ready();
            long ready = System.nanoTime();

            char[] buffer = new char[16 * 1024];
            int length = connector.read(buffer, 0, buffer.length);
            long firstRead = System.nanoTime();

            System.out.printf("host[%d] connect=%dms ready=%dms firstRead=%dms chars=%d%n",
                    hostIndex,
                    elapsedMillis(start, connected),
                    elapsedMillis(connectorCreated, ready),
                    elapsedMillis(ready, firstRead),
                    length);
            System.out.println(new String(buffer, 0, Math.max(0, length)).replace("\u001b", "<ESC>"));
            connector.close();
            System.exit(0);
        }
    }

    /**
     * 获取elapsedMillis
     *
     * @param start 参数
     * @param end 参数
     * @return 处理结果
     */
    private static long elapsedMillis(long start, long end) {
        return (end - start) / 1_000_000;
    }
}
