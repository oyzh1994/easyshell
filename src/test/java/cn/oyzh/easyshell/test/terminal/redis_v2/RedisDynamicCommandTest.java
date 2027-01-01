package cn.oyzh.easyshell.test.terminal.redis_v2;

import cn.oyzh.easyshell.terminal.resp.RespCommandBuilder;
import cn.oyzh.easyshell.terminal.resp.RespCommandDescriptor;
import cn.oyzh.easyshell.terminal.resp.RespCommandRegistry;
import cn.oyzh.easyshell.terminal.resp.RespHelpCommandHandler;
import cn.oyzh.easyshell.terminal.resp.RespResponseFormatter;
import org.junit.Test;
import redis.clients.jedis.CommandObject;
import cn.oyzh.easyshell.resp.ShellRespCommandInfo;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * RedisDynamicCommandTest 测试类。
 *
 * @author oyzh
 * @since 2026-10-20
 */
public class RedisDynamicCommandTest {

    /**
     * 执行discovers命令MetadataWithout命令Classes处理
     */
    @Test
    public void discoversCommandMetadataWithoutCommandClasses() {
        ShellRespCommandInfo getInfo = new ShellRespCommandInfo("get", 2, List.of("readonly"), 1, 1, 1, Map.of());
        RespCommandRegistry registry = RespCommandRegistry.from(Map.of("get", getInfo));

        RespCommandDescriptor descriptor = registry.find(List.of("GET"));
        assertEquals("get", descriptor.displayName());
        assertTrue(descriptor.flags().contains("readonly"));
        assertEquals(List.of("get"), registry.commandNames());
    }

    /**
     * 执行buildsRaw命令MarksKeysFor集群Routing处理
     */
    @Test
    public void buildsRawCommandAndMarksKeysForClusterRouting() {
        RespCommandDescriptor descriptor = new RespCommandDescriptor(
                "mget", List.of("mget"), -2, List.of("readonly"), 1, -1, 1, null, Map.of());
        CommandObject<Object> command = RespCommandBuilder.build(
                List.of("mget", "key-a", "key-b"), descriptor, List.of("key-a", "key-b"));

        assertEquals(List.of("key-a", "key-b"), command.getArguments().getKeys());
    }

    /**
     * 执行formatsRedisCliTypes处理
     */
    @Test
    public void formatsRedisCliTypes() {
        String output = RespResponseFormatter.format(List.of(
                "OK",
                "hello".getBytes(StandardCharsets.UTF_8),
                2L,
                List.of("one".getBytes(StandardCharsets.UTF_8))
        ), "\n");

        assertEquals("1) OK\n"
                + "2) \"hello\"\n"
                + "3) (integer) 2\n"
                + "4) 1) \"one\"", output);
        assertEquals("(nil)", RespResponseFormatter.format(null, "\n"));
    }

    /**
     * 执行rendersDynamicHelp处理
     */
    @Test
    public void rendersDynamicHelp() {
        ShellRespCommandInfo setInfo = new ShellRespCommandInfo("set", 3, List.of("write", "denyoom"), 1, 1, 1, Map.of());
        RespCommandRegistry registry = RespCommandRegistry.from(Map.of("set", setInfo));

        String help = RespHelpCommandHandler.render("help set", registry, "\n");
        assertTrue(help.contains("set [arguments]"));
        assertTrue(help.contains("flags: write, denyoom"));
    }
}
