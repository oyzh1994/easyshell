package cn.oyzh.easyshell.wsl;

import cn.oyzh.easyshell.domain.ShellConnect;
import org.junit.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Path;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * WSL 命令行构造与输出解码测试。
 *
 * @author oyzh
 * @since 2026-12-23
 */
public class ShellWslCommandTest {

    @Test
    public void decodeOutputUtf16LeWithBom() {
        String text = "Ubuntu-22.04\r\nDebian\r\n";
        byte[] bytes = ("\uFEFF" + text).getBytes(StandardCharsets.UTF_16LE);
        assertEquals(text, ShellWslCommand.decodeOutput(bytes));
    }

    @Test
    public void decodeOutputUtf16LeWithoutBom() {
        String text = "Ubuntu\r\n";
        byte[] bytes = text.getBytes(StandardCharsets.UTF_16LE);
        assertEquals(text, ShellWslCommand.decodeOutput(bytes));
    }

    @Test
    public void decodeOutputUtf8() {
        String text = "Ubuntu-22.04\n";
        assertEquals(text, ShellWslCommand.decodeOutput(text.getBytes(StandardCharsets.UTF_8)));
    }

    @Test
    public void normalizeWorkingDirectory() {
        assertEquals("/mnt/c/Users/oyzh/Projects", ShellWslCommand.normalizeWorkingDirectory("C:\\Users\\oyzh\\Projects"));
        assertEquals("/mnt/d/", ShellWslCommand.normalizeWorkingDirectory("d:/"));
        assertEquals("/home/oyzh", ShellWslCommand.normalizeWorkingDirectory("/home/oyzh"));
        assertEquals("~", ShellWslCommand.normalizeWorkingDirectory(" ~ "));
        assertNull(ShellWslCommand.normalizeWorkingDirectory("  "));
    }

    @Test
    public void workingDirStoredInExtras() {
        ShellConnect connect = new ShellConnect();
        ShellWslOptions.setWorkingDir(connect, " /tmp ");
        assertEquals("/tmp", ShellWslOptions.getWorkingDir(connect));
        assertTrue(connect.getExtras().contains("wslWorkingDir"));
        ShellWslOptions.setWorkingDir(connect, "  ");
        assertNull(ShellWslOptions.getWorkingDir(connect));
    }

    @Test
    public void buildArgumentsWithDistributionUserAndDirectory() {
        ShellConnect connect = new ShellConnect();
        connect.setHost("Ubuntu-22.04");
        connect.setUser("root");
        ShellWslOptions.setWorkingDir(connect, "C:\\Users\\oyzh");
        assertArrayEquals(new String[]{"wsl.exe", "-d", "Ubuntu-22.04", "-u", "root", "--cd", "/mnt/c/Users/oyzh"},
                ShellWslCommand.buildArguments(Path.of("wsl.exe"), connect));
    }

    @Test
    public void buildArgumentsOverridesWorkingDirectory() {
        ShellConnect connect = new ShellConnect();
        connect.setHost("Ubuntu-22.04");
        ShellWslOptions.setWorkingDir(connect, "/home/oyzh");
        assertArrayEquals(new String[]{"wsl.exe", "-d", "Ubuntu-22.04", "--cd", "/tmp"},
                ShellWslCommand.buildArguments(Path.of("wsl.exe"), connect, "/tmp"));
        assertArrayEquals(new String[]{"wsl.exe", "-d", "Ubuntu-22.04"},
                ShellWslCommand.buildArguments(Path.of("wsl.exe"), connect, null));
    }

    @Test
    public void buildArgumentsWithDefaults() {
        ShellConnect connect = new ShellConnect();
        assertArrayEquals(new String[]{"wsl.exe"},
                ShellWslCommand.buildArguments(Path.of("wsl.exe"), connect));
    }

    @Test(expected = IllegalArgumentException.class)
    public void buildArgumentsRejectsOptionLikeDistribution() {
        ShellConnect connect = new ShellConnect();
        connect.setHost("--shutdown");
        ShellWslCommand.buildArguments(Path.of("wsl.exe"), connect);
    }

    @Test(expected = IllegalArgumentException.class)
    public void buildArgumentsRejectsNullByteInUser() {
        ShellConnect connect = new ShellConnect();
        connect.setUser("root\0evil");
        ShellWslCommand.buildArguments(Path.of("wsl.exe"), connect);
    }
}
