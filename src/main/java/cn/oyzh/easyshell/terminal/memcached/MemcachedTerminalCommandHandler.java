package cn.oyzh.easyshell.terminal.memcached;

import cn.oyzh.fx.terminal.command.BaseTerminalCommandHandler;
import cn.oyzh.fx.terminal.command.TerminalCommand;

/**
 * memcached 终端命令处理器基类
 *
 * @author oyzh
 * @since 2027-01-01
 */
public abstract class MemcachedTerminalCommandHandler<C extends TerminalCommand>
        extends BaseTerminalCommandHandler<C, MemcachedTerminalPane> {

    @Override
    protected C parseCommand(String line, String[] words) {
        TerminalCommand command = new TerminalCommand();
        command.setContent(line);
        command.parseArgs(words);
        return (C) command;
    }
}