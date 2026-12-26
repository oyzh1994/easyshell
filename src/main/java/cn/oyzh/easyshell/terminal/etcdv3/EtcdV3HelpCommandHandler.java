package cn.oyzh.easyshell.terminal.etcdv3;

import cn.oyzh.fx.terminal.command.TerminalCommand;
import cn.oyzh.fx.terminal.execute.TerminalExecuteResult;

import java.util.List;

/**
 * etcdv3 终端帮助命令
 *
 * @author oyzh
 * @since 2026-12-25
 */
public class EtcdV3HelpCommandHandler extends EtcdV3TerminalCommandHandler<TerminalCommand> {

    @Override
    public TerminalExecuteResult execute(TerminalCommand command, EtcdV3TerminalPane terminal) {
        TerminalExecuteResult result = TerminalExecuteResult.ok();
        result.setResult(render(command == null ? "" : command.getContent()));
        return result;
    }

    /**
     * 渲染 etcdv3 命令帮助内容
     *
     * @param input help 命令输入
     * @return 帮助文本
     */
    public static String render(String input) {
        if (input == null) {
            return "";
        }
        List<String> words = EtcdV3CommandTokenizer.tokenize(input.trim());
        StringBuilder builder = new StringBuilder();
        if (words.size() >= 2) {
            String commandName = words.get(1);
            EtcdV3CommandDescriptor descriptor = EtcdV3CommandRegistry.find(commandName).orElse(null);
            if (descriptor == null) {
                return "Unknown command: " + commandName;
            }
            return descriptor.usage() + " - " + descriptor.description();
        }
        for (EtcdV3CommandDescriptor descriptor : EtcdV3CommandRegistry.commands()) {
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
        return "Show etcdv3 terminal commands";
    }
}