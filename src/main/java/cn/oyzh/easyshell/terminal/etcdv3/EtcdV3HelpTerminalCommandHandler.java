package cn.oyzh.easyshell.terminal.etcdv3;

import cn.oyzh.fx.terminal.Terminal;
import cn.oyzh.fx.terminal.command.TerminalCommand;
import cn.oyzh.fx.terminal.execute.TerminalExecuteResult;
import cn.oyzh.fx.terminal.standard.HelpTerminalCommandHandler;

import java.util.ArrayList;
import java.util.List;

/**
 * 等宽终端中的 etcdv3 命令帮助处理器
 *
 * @author oyzh
 * @since 2026-12-25
 */
public class EtcdV3HelpTerminalCommandHandler extends HelpTerminalCommandHandler {

    @Override
    public TerminalExecuteResult execute(TerminalCommand command, Terminal terminal) {
        TerminalExecuteResult result = new TerminalExecuteResult();
        List<String> list = new ArrayList<>();
        list.add("help");
        list.add("clear");
        list.addAll(EtcdV3CommandRegistry.commandNames());
        result.setResult(super.formatOutput(list));
        return result;
    }
}