package cn.oyzh.easyshell.terminal.kvrocks;

import cn.oyzh.fx.terminal.Terminal;
import cn.oyzh.fx.terminal.command.TerminalCommand;
import cn.oyzh.fx.terminal.execute.TerminalExecuteResult;
import cn.oyzh.fx.terminal.standard.HelpTerminalCommandHandler;

import java.util.ArrayList;
import java.util.List;

/**
 * 等宽终端中的 KVRocks 命令帮助处理器。
 *
 * @author oyzh
 * @since 2027-01-02
 */
public class KVRocksHelpTerminalCommandHandler extends HelpTerminalCommandHandler {

    @Override
    public TerminalExecuteResult execute(TerminalCommand command, Terminal terminal) {
        TerminalExecuteResult result = new TerminalExecuteResult();
        List<String> list = new ArrayList<>();
        list.add("help");
        list.add("clear");
        if (terminal instanceof KVRocksTerminalPane terminalPane) {
            list.addAll(terminalPane.registry().commandNames());
        }
        result.setResult(super.formatOutput(list));
        return result;
    }
}
