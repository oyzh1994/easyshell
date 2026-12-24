package cn.oyzh.easyshell.terminal.etcd;

import cn.oyzh.fx.terminal.command.TerminalCommand;
import cn.oyzh.fx.terminal.execute.TerminalExecuteResult;

import java.util.List;

/**
 * etcd 终端帮助命令
 *
 * @author oyzh
 * @since 2026-12-25
 */
public class EtcdHelpCommandHandler extends EtcdTerminalCommandHandler<TerminalCommand> {

    @Override
    public TerminalExecuteResult execute(TerminalCommand command, EtcdTerminalPane terminal) {
        TerminalExecuteResult result = TerminalExecuteResult.ok();
        result.setResult(render(command == null ? "" : command.getContent()));
        return result;
    }

    /**
     * 渲染 etcd 命令帮助内容
     *
     * @param input help 命令输入
     * @return 帮助文本
     */
    public static String render(String input) {
        if (input == null) {
            return "";
        }
        List<String> words = EtcdCommandTokenizer.tokenize(input.trim());
        StringBuilder builder = new StringBuilder();
        if (words.size() >= 2) {
            String commandName = words.get(1);
            EtcdCommandDescriptor descriptor = EtcdCommandRegistry.find(commandName).orElse(null);
            if (descriptor == null) {
                return "Unknown command: " + commandName;
            }
            return descriptor.usage() + " - " + descriptor.description();
        }
        for (EtcdCommandDescriptor descriptor : EtcdCommandRegistry.commands()) {
            if (builder.length() > 0) {
                builder.append('\n');
            }
            builder.append(descriptor.usage()).append(" - ").append(descriptor.description());
        }
        return builder.toString();
    }

    @Override
    public String commandName() {
        return "help";
    }

    @Override
    public String commandDesc() {
        return "Show etcd terminal commands";
    }
}