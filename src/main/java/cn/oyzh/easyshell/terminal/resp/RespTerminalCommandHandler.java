package cn.oyzh.easyshell.terminal.resp;

import cn.oyzh.fx.terminal.command.BaseTerminalCommandHandler;
import cn.oyzh.fx.terminal.command.TerminalCommand;

import java.util.List;

/**
 * Resp v2 终端命令基类。
 *
 * @author oyzh
 * @since 2027-01-01
 */
public abstract class RespTerminalCommandHandler<C extends TerminalCommand> extends BaseTerminalCommandHandler<C, RespTerminalPane> {

    @Override
    public C parseCommand(String line) throws Exception {
        List<String> words = RespCommandTokenizer.tokenize(line);
        return this.parseCommand(line, words.toArray(String[]::new));
    }
}
