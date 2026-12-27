package cn.oyzh.easyshell.terminal.zk2;

import cn.oyzh.fx.terminal.command.TerminalCommand;
import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertEquals;

/**
 * ZKDynamicCommandHandlerTest 测试类。
 *
 * @author oyzh
 * @since 2026-10-22
 */
public class ZKDynamicCommandHandlerTest {

    /**
     * 执行includes命令名称ForCliExecution处理
     *
     * @throws Exception 异常
     */
    @Test
    public void includesCommandNameForCliExecution() throws Exception {
        ZKDynamicCommandHandler handler = new ZKDynamicCommandHandler("create");
        TerminalCommand command = handler.parseCommand("create /easyshell value");

        assertEquals(List.of("/easyshell", "value"), command.argsList());
        assertEquals(List.of("create", "/easyshell", "value"), handler.commandArgs(command));
    }
}
