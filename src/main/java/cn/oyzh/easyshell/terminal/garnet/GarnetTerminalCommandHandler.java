package cn.oyzh.easyshell.terminal.garnet;

import cn.oyzh.fx.terminal.command.BaseTerminalCommandHandler;
import cn.oyzh.fx.terminal.command.TerminalCommand;

import java.util.List;

/**
 * Garnet v2 终端命令基类。
 *
 * @author oyzh
 * @since 2027-01-02
 */
public abstract class GarnetTerminalCommandHandler<C extends TerminalCommand> extends BaseTerminalCommandHandler<C, GarnetTerminalPane> {

    @Override
    public C parseCommand(String line) throws Exception {
        List<String> words = GarnetCommandTokenizer.tokenize(line);
        return this.parseCommand(line, words.toArray(String[]::new));
    }
}
