package cn.oyzh.easyshell.terminal.zk2;

import cn.oyzh.fx.terminal.command.BaseTerminalCommandHandler;
import cn.oyzh.fx.terminal.command.TerminalCommand;

/**
 * ZooKeeper v2 终端命令处理器基类。
 *
 * @author oyzh
 * @since 2026-10-20
 */
public abstract class ZKTerminalCommandHandler<C extends TerminalCommand>
        extends BaseTerminalCommandHandler<C, ZKTerminalPane> {

    @Override
    protected C parseCommand(String line, String[] words) {
        TerminalCommand command = new TerminalCommand();
        command.setContent(line);
        command.parseArgs(words);
        return (C) command;
    }
}
