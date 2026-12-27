package cn.oyzh.easyshell.wsl;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.internal.ShellPrototype;
import org.junit.Assume;
import org.junit.Test;

import java.io.IOException;
import java.util.List;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

/**
 * WSL 连接测试探针真机验证；仅在安装了 WSL 的 Windows 上执行。
 *
 * @author oyzh
 * @since 2026-12-23
 */
public class ShellWslConnectUtilTest {

    private static final int TIMEOUT = 15_000;

    /**
     * 可用发行版应能通过探针校验
     *
     * @throws Exception 异常
     */
    @Test
    public void verifyShellAcceptsUsableDistributions() throws Exception {
        Assume.assumeTrue(ShellWslCommand.isAvailable());
        List<String> distributions = ShellWslCommand.listDistributions();
        for (String name : List.of("Ubuntu-24.04", "Debian")) {
            Assume.assumeTrue("未安装发行版: " + name, distributions.contains(name));
            ShellWslConnectUtil.verifyShell(connect(name, null, null), TIMEOUT);
        }
    }

    /**
     * 存在于列表中但无法启动 shell 的发行版应被拒绝
     *
     * @throws Exception 异常
     */
    @Test
    public void verifyShellRejectsUnusableDistribution() throws Exception {
        Assume.assumeTrue(ShellWslCommand.isAvailable());
        List<String> distributions = ShellWslCommand.listDistributions();
        Assume.assumeTrue("未发现 docker-desktop-data", distributions.contains("docker-desktop-data"));
        try {
            ShellWslConnectUtil.verifyShell(connect("docker-desktop-data", null, null), TIMEOUT);
            fail("docker-desktop-data 不应通过连接测试");
        } catch (IOException ex) {
            assertFalse("失败原因不应为空", ex.getMessage() == null || ex.getMessage().isBlank());
            assertTrue("应包含 WSL 错误码: " + ex.getMessage(), ex.getMessage().startsWith("Wsl/"));
        }
    }

    /**
     * 不存在的发行版应被拒绝
     *
     * @throws Exception 异常
     */
    @Test
    public void verifyShellRejectsUnknownDistribution() throws Exception {
        Assume.assumeTrue(ShellWslCommand.isAvailable());
        try {
            ShellWslConnectUtil.verifyShell(connect("NoSuchDistro-ForTest", null, null), TIMEOUT);
            fail("不存在的发行版不应通过连接测试");
        } catch (IOException ex) {
            assertFalse("失败原因不应为空", ex.getMessage() == null || ex.getMessage().isBlank());
        }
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
