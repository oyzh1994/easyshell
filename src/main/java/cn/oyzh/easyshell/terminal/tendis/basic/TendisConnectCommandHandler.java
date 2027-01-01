package cn.oyzh.easyshell.terminal.tendis.basic;

import cn.oyzh.easyshell.terminal.tendis.TendisTerminalCommandHandler;
import cn.oyzh.easyshell.terminal.tendis.TendisTerminalPane;
import cn.oyzh.fx.terminal.command.TerminalCommand;
import cn.oyzh.fx.terminal.execute.TerminalExecuteResult;
import cn.oyzh.i18n.I18nHelper;

/**
 * 临时 Tendis 终端连接命令。
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class TendisConnectCommandHandler extends TendisTerminalCommandHandler<TerminalCommand> {

    @Override
    protected boolean checkArgs(String[] words) {
        return words != null && words.length >= 2;
    }

    @Override
    public TerminalExecuteResult execute(TerminalCommand command, TendisTerminalPane terminal) {
        if (!terminal.isTemporary()) {
            terminal.outputByPrompt(I18nHelper.operationNotSupport());
        } else {
            if (terminal.isConnected()) {
                terminal.getClient().close();
            }
            terminal.connect(command.getContent());
        }
        TerminalExecuteResult result = TerminalExecuteResult.ok();
        result.setIgnoreOutput(true);
        return result;
    }

    @Override
    public String commandName() {
        return "connect";
    }

    @Override
    public String commandArg() {
        return "[-timeout timeout] [-h host] [-p port] [-u user] [-a password] [-n db] [-r]";
    }
}
