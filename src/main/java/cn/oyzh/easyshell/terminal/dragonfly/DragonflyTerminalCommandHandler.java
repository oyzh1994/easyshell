package cn.oyzh.easyshell.terminal.dragonfly;

import cn.oyzh.fx.terminal.command.BaseTerminalCommandHandler;
import cn.oyzh.fx.terminal.command.TerminalCommand;

import java.util.List;

/**
 * Dragonfly v2 终端命令基类。
 *
 * @author oyzh
 * @since 2027-01-01
 */
public abstract class DragonflyTerminalCommandHandler<C extends TerminalCommand> extends BaseTerminalCommandHandler<C, DragonflyTerminalPane> {

    @Override
    public C parseCommand(String line) throws Exception {
        List<String> words = DragonflyCommandTokenizer.tokenize(line);
        return this.parseCommand(line, words.toArray(String[]::new));
    }
}
