package cn.oyzh.easyshell.terminal.etcd;

import cn.oyzh.fx.terminal.command.BaseTerminalCommandHandler;
import cn.oyzh.fx.terminal.command.TerminalCommand;

/**
 * etcd 终端命令处理器基类
 *
 * @author oyzh
 * @since 2026-12-25
 */
public abstract class EtcdTerminalCommandHandler<C extends TerminalCommand>
        extends BaseTerminalCommandHandler<C, EtcdTerminalPane> {

    @Override
    protected C parseCommand(String line, String[] words) {
        TerminalCommand command = new TerminalCommand();
        command.setContent(line);
        command.parseArgs(words);
        return (C) command;
    }
}