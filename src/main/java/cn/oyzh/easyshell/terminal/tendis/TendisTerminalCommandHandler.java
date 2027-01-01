package cn.oyzh.easyshell.terminal.tendis;

import cn.oyzh.fx.terminal.command.BaseTerminalCommandHandler;
import cn.oyzh.fx.terminal.command.TerminalCommand;

import java.util.List;

/**
 * Tendis v2 终端命令基类。
 *
 * @author oyzh
 * @since 2027-01-01
 */
public abstract class TendisTerminalCommandHandler<C extends TerminalCommand> extends BaseTerminalCommandHandler<C, TendisTerminalPane> {

    @Override
    public C parseCommand(String line) throws Exception {
        List<String> words = TendisCommandTokenizer.tokenize(line);
        return this.parseCommand(line, words.toArray(String[]::new));
    }
}
