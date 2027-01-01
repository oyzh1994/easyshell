package cn.oyzh.easyshell.terminal.kvrocks;

import cn.oyzh.fx.terminal.command.BaseTerminalCommandHandler;
import cn.oyzh.fx.terminal.command.TerminalCommand;

import java.util.List;

/**
 * KVRocks v2 终端命令基类。
 *
 * @author oyzh
 * @since 2027-01-02
 */
public abstract class KVRocksTerminalCommandHandler<C extends TerminalCommand> extends BaseTerminalCommandHandler<C, KVRocksTerminalPane> {

    @Override
    public C parseCommand(String line) throws Exception {
        List<String> words = KVRocksCommandTokenizer.tokenize(line);
        return this.parseCommand(line, words.toArray(String[]::new));
    }
}
