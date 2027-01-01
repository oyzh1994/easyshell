package cn.oyzh.easyshell.terminal.memcached;

import cn.oyzh.fx.terminal.command.TerminalCommand;
import cn.oyzh.fx.terminal.execute.TerminalExecuteResult;

import java.util.List;

/**
 * memcached 终端帮助命令
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class MemcachedHelpCommandHandler extends MemcachedTerminalCommandHandler<TerminalCommand> {

    @Override
    public TerminalExecuteResult execute(TerminalCommand command, MemcachedTerminalPane terminal) {
        TerminalExecuteResult result = TerminalExecuteResult.ok();
        result.setResult(render(command == null ? "" : command.getContent()));
        return result;
    }

    /**
     * 渲染 memcached 命令帮助内容
     *
     * @param input help 命令输入
     * @return 帮助文本
     */
    public static String render(String input) {
        if (input == null) {
            return "";
        }
        List<String> words = MemcachedCommandTokenizer.tokenize(input.trim());
        StringBuilder builder = new StringBuilder();
        if (words.size() >= 2) {
            String commandName = words.get(1);
            MemcachedCommandDescriptor descriptor = MemcachedCommandRegistry.find(commandName).orElse(null);
            if (descriptor == null) {
                return "Unknown command: " + commandName;
            }
            return descriptor.usage() + " - " + descriptor.description();
        }
        for (MemcachedCommandDescriptor descriptor : MemcachedCommandRegistry.commands()) {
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
        return "Show memcached terminal commands";
    }
}