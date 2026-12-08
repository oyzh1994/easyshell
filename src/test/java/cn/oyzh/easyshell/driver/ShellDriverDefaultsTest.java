package cn.oyzh.easyshell.driver;

import org.junit.Assert;
import org.junit.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * 驱动默认版本记录的读写测试。
 *
 * <p>协议驱动的类库一个 JVM 只装得下一套，JDBC 驱动的版本则由连接按默认选择，
 * 两种驱动都必须把「用哪个版本」落盘成一个确定结论。这里钉住记录文件的几条边界：
 * 不存在、损坏都不该影响驱动可用性；历史文件名要能继续读出来。</p>
 *
 * @author oyzh
 * @since 2026-12-08
 */
public class ShellDriverDefaultsTest {

    @Test
    public void writesAndReadsVersion() throws Exception {
        Path drivers = Files.createTempDirectory("easyshell-drivers-");

        Assert.assertNull("没写过就该是空", ShellDriverDefaults.versionOf(drivers, "mongodb"));

        ShellDriverDefaults.setVersion(drivers, "mongodb", "4.7.2");
        Assert.assertEquals("4.7.2", ShellDriverDefaults.versionOf(drivers, "mongodb"));
        Assert.assertTrue(Files.isRegularFile(ShellDriverDefaults.fileOf(drivers)));

        // 各驱动各记各的，互不覆盖（JDBC 驱动共用同一份记录）
        ShellDriverDefaults.setVersion(drivers, "redis", "8.1.0");
        ShellDriverDefaults.setVersion(drivers, "mysql", "8.0.33");
        Assert.assertEquals("4.7.2", ShellDriverDefaults.versionOf(drivers, "mongodb"));
        Assert.assertEquals("8.1.0", ShellDriverDefaults.versionOf(drivers, "redis"));
        Assert.assertEquals("8.0.33", ShellDriverDefaults.versionOf(drivers, "mysql"));

        // 改同一个驱动只换值，不新增记录
        ShellDriverDefaults.setVersion(drivers, "mongodb", "5.16.0");
        Assert.assertEquals("5.16.0", ShellDriverDefaults.versionOf(drivers, "mongodb"));
        String content = Files.readString(ShellDriverDefaults.fileOf(drivers),
                StandardCharsets.UTF_8);
        Assert.assertEquals(3, content.split("\":").length - 1);
    }

    @Test
    public void clearRemovesOnlyThatDriver() throws Exception {
        Path drivers = Files.createTempDirectory("easyshell-drivers-");
        ShellDriverDefaults.setVersion(drivers, "mongodb", "4.7.2");
        ShellDriverDefaults.setVersion(drivers, "zookeeper", "3.10.0");

        ShellDriverDefaults.clearVersion(drivers, "mongodb");

        Assert.assertNull(ShellDriverDefaults.versionOf(drivers, "mongodb"));
        Assert.assertEquals("3.10.0", ShellDriverDefaults.versionOf(drivers, "zookeeper"));
    }

    @Test
    public void brokenRecordFileIsIgnored() throws Exception {
        Path drivers = Files.createTempDirectory("easyshell-drivers-");
        Files.writeString(ShellDriverDefaults.fileOf(drivers), "{not a json",
                StandardCharsets.UTF_8);

        // 记录文件坏了只影响「用哪个版本」这个偏好，不能把驱动选择整体搞崩
        Assert.assertNull(ShellDriverDefaults.versionOf(drivers, "mongodb"));
        ShellDriverDefaults.setVersion(drivers, "mongodb", "4.11.5");
        Assert.assertEquals("4.11.5", ShellDriverDefaults.versionOf(drivers, "mongodb"));
    }

    @Test
    public void legacyFileNameIsStillRead() throws Exception {
        Path drivers = Files.createTempDirectory("easyshell-drivers-");
        // 旧版本写的是 protocol-defaults.json，改名后不能把老记录丢了
        Files.writeString(drivers.resolve(ShellDriverDefaults.LEGACY_FILE_NAME),
                "{\"mongodb\":\"4.11.5\"}", StandardCharsets.UTF_8);

        Assert.assertEquals("4.11.5", ShellDriverDefaults.versionOf(drivers, "mongodb"));

        // 写一次之后以新文件为准，免得删掉的记录被老文件带回来
        ShellDriverDefaults.setVersion(drivers, "mongodb", "4.7.2");
        Assert.assertEquals("4.7.2", ShellDriverDefaults.versionOf(drivers, "mongodb"));
        ShellDriverDefaults.clearVersion(drivers, "mongodb");
        Assert.assertNull(ShellDriverDefaults.versionOf(drivers, "mongodb"));
    }

    @Test
    public void blankInputIsNoop() throws Exception {
        Path drivers = Files.createTempDirectory("easyshell-drivers-");
        ShellDriverDefaults.setVersion(drivers, "mongodb", "4.7.2");

        ShellDriverDefaults.setVersion(drivers, "mongodb", "  ");
        Assert.assertNull(ShellDriverDefaults.versionOf(drivers, "mongodb"));
        // 目录为空时不该 NPE
        Assert.assertNull(ShellDriverDefaults.versionOf(null, "mongodb"));
        ShellDriverDefaults.setVersion(null, "mongodb", "4.7.2");
    }

    /**
     * zookeeper 3.4 与 3.5+ 合并成一条驱动线后，老记录记在旧标识下也要读得出来。
     */
    @Test
    public void mergedDriverLineStillReadsLegacyId() throws Exception {
        Path drivers = Files.createTempDirectory("easyshell-drivers-");
        // 合并前的写法：默认版本记在 zookeeper34 上
        ShellDriverDefaults.setVersion(drivers, "zookeeper34", "3.4.14");
        Assert.assertEquals("3.4.14", ShellDriverDefaults.versionOf(drivers, "zookeeper"));

        // 按新标识写一次，旧键要一起清掉，避免两条记录指向同一条驱动线
        ShellDriverDefaults.setVersion(drivers, "zookeeper", "3.10.0");
        Assert.assertEquals("3.10.0", ShellDriverDefaults.versionOf(drivers, "zookeeper"));
        Assert.assertNull(ShellDriverDefaults.versionOf(drivers, "zookeeper34"));
        String content = Files.readString(ShellDriverDefaults.fileOf(drivers),
                StandardCharsets.UTF_8);
        Assert.assertFalse(content.contains("zookeeper34"));
    }
}
