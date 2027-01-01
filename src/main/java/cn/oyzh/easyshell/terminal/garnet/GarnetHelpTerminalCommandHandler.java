package cn.oyzh.easyshell.terminal.garnet;

import cn.oyzh.fx.terminal.Terminal;
import cn.oyzh.fx.terminal.command.TerminalCommand;
import cn.oyzh.fx.terminal.execute.TerminalExecuteResult;
import cn.oyzh.fx.terminal.standard.HelpTerminalCommandHandler;

import java.util.ArrayList;
import java.util.List;

/**
 * 等宽终端中的 Garnet 命令帮助处理器。
 *
 * @author oyzh
 * @since 2027-01-02
 */
public class GarnetHelpTerminalCommandHandler extends HelpTerminalCommandHandler {

    @Override
    public TerminalExecuteResult execute(TerminalCommand command, Terminal terminal) {
        TerminalExecuteResult result = new TerminalExecuteResult();
        List<String> list = new ArrayList<>();
        list.add("help");
        list.add("clear");
        if (terminal instanceof GarnetTerminalPane terminalPane) {
            list.addAll(terminalPane.registry().commandNames());
        }
        result.setResult(super.formatOutput(list));
        return result;
    }
}
