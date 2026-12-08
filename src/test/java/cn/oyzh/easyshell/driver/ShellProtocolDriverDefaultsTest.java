package cn.oyzh.easyshell.driver;

import org.junit.Assert;
import org.junit.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * 协议驱动默认版本记录的读写测试。
 *
 * <p>协议类库一个 JVM 只装得下一套，所以「用哪个版本」必须落盘成一个确定结论。
 * 这里钉住记录文件的几条边界：不存在、损坏都不该影响驱动可用性。</p>
 *
 * @author oyzh
 * @since 2026-12-08
 */
public class ShellProtocolDriverDefaultsTest {

    @Test
    public void writesAndReadsVersion() throws Exception {
        Path drivers = Files.createTempDirectory("easyshell-drivers-");

        Assert.assertNull("没写过就该是空", ShellProtocolDriverDefaults.versionOf(drivers, "mongodb"));

        ShellProtocolDriverDefaults.setVersion(drivers, "mongodb", "4.7.2");
        Assert.assertEquals("4.7.2", ShellProtocolDriverDefaults.versionOf(drivers, "mongodb"));
        Assert.assertTrue(Files.isRegularFile(ShellProtocolDriverDefaults.fileOf(drivers)));

        // 多协议各记各的，互不覆盖
        ShellProtocolDriverDefaults.setVersion(drivers, "redis", "8.1.0");
        Assert.assertEquals("4.7.2", ShellProtocolDriverDefaults.versionOf(drivers, "mongodb"));
        Assert.assertEquals("8.1.0", ShellProtocolDriverDefaults.versionOf(drivers, "redis"));

        // 改同一个协议只换值，不新增记录
        ShellProtocolDriverDefaults.setVersion(drivers, "mongodb", "5.16.0");
        Assert.assertEquals("5.16.0", ShellProtocolDriverDefaults.versionOf(drivers, "mongodb"));
        String content = Files.readString(ShellProtocolDriverDefaults.fileOf(drivers),
                StandardCharsets.UTF_8);
        Assert.assertEquals(2, content.split("\":").length - 1);
    }

    @Test
    public void clearRemovesOnlyThatProtocol() throws Exception {
        Path drivers = Files.createTempDirectory("easyshell-drivers-");
        ShellProtocolDriverDefaults.setVersion(drivers, "mongodb", "4.7.2");
        ShellProtocolDriverDefaults.setVersion(drivers, "redis", "8.1.0");

        ShellProtocolDriverDefaults.clearVersion(drivers, "mongodb");

        Assert.assertNull(ShellProtocolDriverDefaults.versionOf(drivers, "mongodb"));
        Assert.assertEquals("8.1.0", ShellProtocolDriverDefaults.versionOf(drivers, "redis"));
    }

    @Test
    public void brokenRecordFileIsIgnored() throws Exception {
        Path drivers = Files.createTempDirectory("easyshell-drivers-");
        Files.writeString(ShellProtocolDriverDefaults.fileOf(drivers), "{not a json",
                StandardCharsets.UTF_8);

        // 记录文件坏了只影响「用哪个版本」这个偏好，不能把驱动选择整体搞崩
        Assert.assertNull(ShellProtocolDriverDefaults.versionOf(drivers, "mongodb"));
        ShellProtocolDriverDefaults.setVersion(drivers, "mongodb", "4.11.5");
        Assert.assertEquals("4.11.5", ShellProtocolDriverDefaults.versionOf(drivers, "mongodb"));
    }

    @Test
    public void blankInputIsNoop() throws Exception {
        Path drivers = Files.createTempDirectory("easyshell-drivers-");
        ShellProtocolDriverDefaults.setVersion(drivers, "mongodb", "4.7.2");

        ShellProtocolDriverDefaults.setVersion(drivers, "mongodb", "  ");
        Assert.assertNull(ShellProtocolDriverDefaults.versionOf(drivers, "mongodb"));
        // 目录为空时不该 NPE
        Assert.assertNull(ShellProtocolDriverDefaults.versionOf(null, "mongodb"));
        ShellProtocolDriverDefaults.setVersion(null, "mongodb", "4.7.2");
    }
}
