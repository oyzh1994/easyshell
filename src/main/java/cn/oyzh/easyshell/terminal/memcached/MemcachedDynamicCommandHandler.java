package cn.oyzh.easyshell.terminal.memcached;

import cn.oyzh.common.util.TextUtil;
import cn.oyzh.fx.terminal.command.TerminalCommand;
import cn.oyzh.fx.terminal.execute.TerminalExecuteResult;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * memcached 终端动态命令处理器
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class MemcachedDynamicCommandHandler extends MemcachedTerminalCommandHandler<TerminalCommand> {

    /**
     * 从命令用法中提取可选参数的表达式
     */
    private static final Pattern OPTION_PATTERN = Pattern.compile("(--?[^\\s\\]<>|]+)");

    /**
     * 当前命令名称
     */
    private final String commandName;

    /**
     * 当前命令元数据
     */
    private final MemcachedCommandDescriptor descriptor;

    /**
     * 使用命令元数据创建处理器
     *
     * @param descriptor 命令元数据
     */
    public MemcachedDynamicCommandHandler(MemcachedCommandDescriptor descriptor) {
        this.commandName = descriptor.name();
        this.descriptor = descriptor;
    }

    /**
     * 按命令名称创建处理器
     *
     * @param commandName 命令名称
     */
    public MemcachedDynamicCommandHandler(String commandName) {
        this.commandName = commandName;
        this.descriptor = MemcachedCommandRegistry.find(commandName).orElse(null);
    }

    @Override
    public TerminalCommand parseCommand(String line) {
        List<String> words = MemcachedCommandTokenizer.tokenize(line);
        return this.parseCommand(line, words.toArray(String[]::new));
    }

    @Override
    public TerminalExecuteResult execute(TerminalCommand command, MemcachedTerminalPane terminal) {
        List<String> args = new ArrayList<>();
        args.add(command.getCommand());
        args.addAll(command.argsList());
        return terminal.executeCommand(args);
    }

    @Override
    public boolean completion(String line, MemcachedTerminalPane terminal) {
        List<String> words = MemcachedCommandTokenizer.tokenize(line);
        String last = words.isEmpty() ? "" : words.getLast();
        if (last.startsWith("-")) {
            return this.completeOption(line, last, terminal);
        }
        return false;
    }

    /**
     * 补全可选参数
     *
     * @param line     行
     * @param input    当前输入
     * @param terminal 终端
     * @return 是否补全
     */
    private boolean completeOption(String line, String input, MemcachedTerminalPane terminal) {
        if (this.descriptor == null) {
            return false;
        }
        Matcher matcher = OPTION_PATTERN.matcher(this.descriptor.usage());
        List<String> options = new ArrayList<>();
        while (matcher.find()) {
            String option = matcher.group(1);
            if (option.startsWith(input) && !options.contains(option)) {
                options.add(option);
            }
        }
        if (options.isEmpty()) {
            return false;
        }
        if (options.size() == 1) {
            terminal.coverInput(line.substring(0, line.length() - input.length()) + options.getFirst());
        } else {
            terminal.outputByPrompt(TextUtil.format(options));
            terminal.coverInput(line);
        }
        terminal.moveCaretEnd();
        return true;
    }

    @Override
    public String commandName() {
        return this.commandName;
    }

    @Override
    public String commandArg() {
        return this.descriptor == null ? "" : this.descriptor.usage();
    }
}