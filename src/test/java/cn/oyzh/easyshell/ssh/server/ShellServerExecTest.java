package cn.oyzh.easyshell.ssh.server;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

/**
 * 远端 shell 类型探测测试
 *
 * @author oyzh
 * @since 2026-10-25
 */
public class ShellServerExecTest {

    /**
     * 执行extractsShell路径FromCshExecNoise处理
     */
    @Test
    public void extractsShellPathFromCshExecNoise() {
        assertEquals("/bin/csh", ShellServerExec.parseUnixShellType(
                "export: Command not found.\n/bin/csh\n"));
    }

    /**
     * 执行extractsLastShell路径FromMultipleLines处理
     */
    @Test
    public void extractsLastShellPathFromMultipleLines() {
        assertEquals("/bin/zsh", ShellServerExec.parseUnixShellType(
                "warning: something\n/bin/bash\n/bin/zsh\n"));
    }

    /**
     * 执行ignoresNon路径输出处理
     */
    @Test
    public void ignoresNonPathOutput() {
        assertNull(ShellServerExec.parseUnixShellType("export: Command not found.\n"));
        assertNull(ShellServerExec.parseUnixShellType("   \n"));
        assertNull(ShellServerExec.parseUnixShellType(null));
    }
}
