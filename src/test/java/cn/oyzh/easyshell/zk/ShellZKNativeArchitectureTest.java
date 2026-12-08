package cn.oyzh.easyshell.zk;

import cn.oyzh.easyshell.internal.ShellConnState;
import org.apache.zookeeper.CreateMode;
import org.apache.zookeeper.Watcher;
import org.apache.zookeeper.ZooKeeper;
import org.junit.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * zk 协议「原生 ZooKeeper 客户端」架构守卫。
 *
 * <p>curator（framework/client 约 3.16 MB）已从发行包移除，业务代码只能依赖
 * base-zookeeper 提供的原生 API；guava 因 s3/minio 仍保留。这里锁住两点：
 * 源码不再引用 curator；pom 不再声明 curator。</p>
 *
 * @author oyzh
 * @since 2026-12-08
 */
public class ShellZKNativeArchitectureTest {

    /**
     * zk 相关源码（剥离注释后）不得再 import/引用 curator。
     */
    @Test
    public void zkSourcesDoNotReferenceCurator() throws Exception {
        Path root = Path.of("src", "main", "java", "cn", "oyzh", "easyshell");
        List<Path> sources;
        try (var stream = Files.walk(root)) {
            sources = stream.filter(p -> p.toString().endsWith(".java")).toList();
        }
        assertFalse("未找到源码，测试空转", sources.isEmpty());
        for (Path source : sources) {
            String code = stripComments(Files.readString(source, StandardCharsets.UTF_8));
            assertFalse("源码仍引用 curator: " + source, code.contains("org.apache.curator")
                    || code.contains("CuratorFramework") || code.contains("CuratorZookeeperClient"));
        }
    }

    /**
     * pom 不得再声明 curator 依赖。
     */
    @Test
    public void pomDoesNotDeclareCurator() throws Exception {
        String pom = Files.readString(Path.of("pom.xml"), StandardCharsets.UTF_8);
        String code = stripComments(pom);
        assertFalse("pom 仍声明 curator 依赖", code.contains("<artifactId>curator-framework</artifactId>")
                || code.contains("<artifactId>curator-client</artifactId>"));
    }

    /**
     * 原生连接状态映射：SyncConnected/CONNECTED 语义，断开为 INTERRUPTED，过期为 CLOSED。
     */
    @Test
    public void connectionStateUsesNativeKeeperState() {
        assertEquals(ShellConnState.CONNECTED,
                ShellConnState.valueOfZK(Watcher.Event.KeeperState.SyncConnected));
        assertEquals(ShellConnState.CONNECTED,
                ShellConnState.valueOfZK(Watcher.Event.KeeperState.ConnectedReadOnly));
        assertEquals(ShellConnState.INTERRUPTED,
                ShellConnState.valueOfZK(Watcher.Event.KeeperState.Disconnected));
        assertEquals(ShellConnState.CLOSED,
                ShellConnState.valueOfZK(Watcher.Event.KeeperState.Expired));
    }

    /**
     * base-zookeeper 提供的原生 API 必须可用（createMode、ZooKeeper 构造器）。
     */
    @Test
    public void nativeZooKeeperApiIsAvailable() {
        assertNotNull(CreateMode.PERSISTENT);
        assertNotNull(CreateMode.CONTAINER);
        assertEquals(ZooKeeper.States.CLOSED, ZooKeeper.States.valueOf("CLOSED"));
    }

    /**
     * 剥离注释，避免整段注释保留的旧 curator 代码触发误判。
     */
    private String stripComments(String source) {
        // Java 块注释 + XML 注释
        String result = source.replaceAll("/\\*[\\s\\S]*?\\*/", "");
        result = result.replaceAll("(?s)<!--[\\s\\S]*?-->", "");
        // 行注释（整行或行尾）
        result = result.replaceAll("(?m)^\\s*//.*$", "");
        result = result.replaceAll("(?m)\\s*//.*$", "");
        return result;
    }
}
