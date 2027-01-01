package cn.oyzh.easyshell.terminal.dragonfly;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.fx.terminal.command.TerminalCommand;
import cn.oyzh.fx.terminal.execute.TerminalExecuteResult;

import java.util.List;

/**
 * 展示动态发现的 Dragonfly 命令帮助。
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class DragonflyHelpCommandHandler extends DragonflyTerminalCommandHandler<TerminalCommand> {

    @Override
    public TerminalExecuteResult execute(TerminalCommand command, DragonflyTerminalPane terminal) {
        TerminalExecuteResult result = TerminalExecuteResult.ok();
        result.setResult(render(command == null ? "" : command.getContent(), terminal.registry(), terminal.lineEndingText()));
        return result;
    }

    /**
     * 渲染 Dragonfly 命令帮助内容。
     *
     * @param input      帮助命令输入
     * @param registry   Dragonfly 命令注册表
     * @param lineEnding 终端换行符
     * @return 帮助文本
     */
    public static String render(String input, DragonflyCommandRegistry registry, String lineEnding) {
        List<String> words = DragonflyCommandTokenizer.tokenize(input == null ? "" : input.replace("-?", " ").trim());
        if (!words.isEmpty() && words.getFirst().equalsIgnoreCase("help")) {
            words = words.subList(1, words.size());
        }
        if (words.isEmpty()) {
            return "";
//            return String.join(lineEnding, registry.commandNames());
        }
        DragonflyCommandDescriptor command = registry.find(words);
        if (command == null) {
            return "Unknown command: " + String.join(" ", words);
        }
        StringBuilder builder = new StringBuilder(command.usage());
        if (StringUtil.isNotBlank(command.summary())) {
            builder.append(lineEnding).append(command.summary());
        }
        if (!command.flags().isEmpty()) {
            builder.append(lineEnding).append("flags: ").append(String.join(", ", command.flags()));
        }
        if (!command.subcommands().isEmpty()) {
            builder.append(lineEnding).append("subcommands: ");
            builder.append(String.join(", ", command.subcommands().values().stream()
                    .map(DragonflyCommandDescriptor::name).sorted().toList()));
        }
        return builder.toString();
    }

    @Override
    public String commandName() {
        return "help";
    }

    @Override
    public String commandArg() {
        return "[command]";
    }

    @Override
    public String commandDesc() {
        return "Show dynamically discovered Dragonfly commands";
    }
}
