package cn.oyzh.easyshell.wsl;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.internal.ShellConnState;
import cn.oyzh.easyshell.internal.ShellPrototype;
import com.jediterm.core.util.TermSize;
import javafx.application.Platform;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;

import java.io.IOException;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

/**
 * WSL 真机集成测试；仅在安装了 WSL 的 Windows 上执行。
 *
 * @author oyzh
 * @since 2026-12-23
 */
public class ShellWslRealMachineTest {

    private static final String UBUNTU = "Ubuntu-24.04";
    private static final String DEBIAN = "Debian";

    /**
     * 启动JavaFx
     *
     * @throws Exception 异常
     */
    @BeforeClass
    public static void startJavaFx() throws Exception {
        CountDownLatch startup = new CountDownLatch(1);
        try {
            Platform.startup(() -> {
                Platform.setImplicitExit(false);
                startup.countDown();
            });
        } catch (IllegalStateException ex) {
            startup.countDown();
        }
        assertTrue(startup.await(20, TimeUnit.SECONDS));
    }

    /**
     * 探测已安装发行版
     *
     * @throws IOException 异常
     */
    @Test
    public void listDistributionsFindsInstalledDistributions() throws IOException {
        Assume.assumeTrue(ShellWslCommand.isAvailable());
        List<String> distributions = ShellWslCommand.listDistributions();
        assertTrue("未探测到 Ubuntu-24.04: " + distributions, distributions.contains(UBUNTU));
        assertTrue("未探测到 Debian: " + distributions, distributions.contains(DEBIAN));
    }

    /**
     * 校验客户端启动与不存在发行版的失败状态
     *
     * @throws Exception 异常
     */
    @Test
    public void clientStartsAndRejectsMissingDistribution() throws Throwable {
        Assume.assumeTrue(ShellWslCommand.isAvailable());
        ShellWslClient client = new ShellWslClient(connect(null, null));
        try {
            client.start();
            assertEquals(ShellConnState.CONNECTED, client.getState());
            assertTrue(client.isConnected());
        } finally {
            client.close();
        }
        assertFalse(client.isConnected());

        ShellConnect missingConnect = connect(null, null);
        missingConnect.setHost("NoSuchDistro-ForTest");
        ShellWslClient missing = new ShellWslClient(missingConnect);
        try {
            missing.start();
            fail("不存在的发行版应抛出异常");
        } catch (IOException ex) {
            assertEquals(ShellConnState.FAILED, missing.getState());
            assertTrue(ex.getMessage().contains("NoSuchDistro-ForTest"));
        }
    }

    /**
     * 验证 ConPTY 终端可交互、启动目录与用户生效、关闭同步回收
     *
     * @throws Exception 异常
     */
    @Test
    public void conPtySessionRunsCommandsAndRespectsWorkingDir() throws Throwable {
        Assume.assumeTrue(ShellWslCommand.isAvailable());
        String systemRoot = System.getenv("SystemRoot");
        if (systemRoot == null || systemRoot.isEmpty()) {
            systemRoot = "C:\\Windows";
        }
        String windowsDir = systemRoot + "\\System32";
        List<String> distributions = ShellWslCommand.listDistributions();
        for (String distribution : List.of(UBUNTU, DEBIAN)) {
            Assume.assumeTrue("未安装发行版: " + distribution, distributions.contains(distribution));
            verifySession(distribution, null, null, "/mnt/", "oyzh");
            verifySession(distribution, "~", null, "/home/oyzh", "oyzh");
            verifySession(distribution, "/tmp", null, "/tmp", "oyzh");
            verifySession(distribution, windowsDir, null, "/mnt/c/windows/system32", "oyzh");
            verifySession(distribution, "C:\\Users\\oyzh", null, "/mnt/c/Users/oyzh", "oyzh");
            verifySession(distribution, "/tmp", "root", "/tmp", "root");
        }
    }

    private void verifySession(String distribution, String workingDir, String user, String expectedDir, String expectedUser) throws Throwable {
        ShellConnect connect = connect(distribution, user, workingDir);
        ShellWslClient client = new ShellWslClient(connect);
        client.start();
        ShellWslTermWidget widget = new ShellWslTermWidget();
        ShellWslTtyConnector connector = null;
        try {
            connector = widget.createTtyConnector(client);
            connector.resize(new TermSize(100, 30));
            connector.write("echo ___WSL_PROBE___$(pwd)__SEP__$(whoami)__SEP__$TERM\r");
            String output = readUntilProbe(connector);
            String marker = "___WSL_PROBE___";
            int index = output.lastIndexOf(marker);
            assertTrue("未收到终端回显, 输出: " + output, index >= 0);
            String line = output.substring(index + marker.length());
            int lineEnd = line.length();
            for (int i = 0; i < line.length(); i++) {
                char c = line.charAt(i);
                if (c == '\r' || c == '\n') {
                    lineEnd = i;
                    break;
                }
            }
            line = line.substring(0, lineEnd).trim();
            String[] parts = line.split("__SEP__", 3);
            assertEquals("探测输出字段数不符: " + line, 3, parts.length);
            assertTrue("工作目录不符: " + line, parts[0].toLowerCase().startsWith(expectedDir.toLowerCase()));
            assertEquals("用户不符: " + line, expectedUser, parts[1]);
            assertEquals("TERM 不符: " + line, "xterm-256color", parts[2]);
        } finally {
            if (connector != null) {
                connector.close();
            }
            client.close();
        }
        assertFalse("关闭连接器后客户端应断开", client.isConnected());
        assertEquals(ShellConnState.CLOSED, client.getState());
    }

    private static String readUntilProbe(ShellWslTtyConnector connector) throws IOException {
        StringBuilder output = new StringBuilder();
        char[] buffer = new char[4096];
        long deadline = System.currentTimeMillis() + 30000;
        while (System.currentTimeMillis() < deadline) {
            int len = connector.read(buffer, 0, buffer.length);
            if (len > 0) {
                output.append(buffer, 0, len);
                if (output.indexOf("___WSL_PROBE___") >= 0
                        && output.indexOf("xterm-256color", output.indexOf("___WSL_PROBE___")) >= 0) {
                    break;
                }
            } else if (len < 0) {
                break;
            }
        }
        return output.toString();
    }

    private static ShellConnect connect(String user, String workingDir) {
        return connect(UBUNTU, user, workingDir);
    }

    private static ShellConnect connect(String distribution, String user, String workingDir) {
        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.WSL);
        connect.setHost(distribution);
        connect.setUser(user);
        ShellWslOptions.setWorkingDir(connect, workingDir);
        return connect;
    }
}
