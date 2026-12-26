package cn.oyzh.easyshell.terminal.etcdv3;

import cn.oyzh.common.util.TextUtil;
import cn.oyzh.fx.terminal.command.TerminalCommand;
import cn.oyzh.fx.terminal.execute.TerminalExecuteResult;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * etcdv3 终端动态命令处理器
 *
 * @author oyzh
 * @since 2026-12-25
 */
public class EtcdV3DynamicCommandHandler extends EtcdV3TerminalCommandHandler<TerminalCommand> {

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
    private final EtcdV3CommandDescriptor descriptor;

    /**
     * 使用命令元数据创建处理器
     *
     * @param descriptor 命令元数据
     */
    public EtcdV3DynamicCommandHandler(EtcdV3CommandDescriptor descriptor) {
        this.commandName = descriptor.name();
        this.descriptor = descriptor;
    }

    /**
     * 按命令名称创建处理器
     *
     * @param commandName 命令名称
     */
    public EtcdV3DynamicCommandHandler(String commandName) {
        this.commandName = commandName;
        this.descriptor = EtcdV3CommandRegistry.find(commandName).orElse(null);
    }

    @Override
    public TerminalCommand parseCommand(String line) {
        List<String> words = EtcdV3CommandTokenizer.tokenize(line);
        return this.parseCommand(line, words.toArray(String[]::new));
    }

    @Override
    public TerminalExecuteResult execute(TerminalCommand command, EtcdV3TerminalPane terminal) {
        List<String> args = new ArrayList<>();
        args.add(command.getCommand());
        args.addAll(command.argsList());
        return terminal.executeCommand(args);
    }

    @Override
    public boolean completion(String line, EtcdV3TerminalPane terminal) {
        List<String> words = EtcdV3CommandTokenizer.tokenize(line);
        String last = words.isEmpty() ? "" : words.getLast();
        if (last.startsWith("-")) {
            return this.completeOption(line, last, terminal);
        }
        if (words.size() == 2) {
            return this.completeKey(line, last, terminal);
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
    private boolean completeOption(String line, String input, EtcdV3TerminalPane terminal) {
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

    /**
     * 按键前缀补全键名
     *
     * @param line     行
     * @param prefix   键前缀
     * @param terminal 终端
     * @return 是否补全
     */
    private boolean completeKey(String line, String prefix, EtcdV3TerminalPane terminal) {
        String command = EtcdV3CommandRegistry.canonical(this.commandName);
        if (!"get".equals(command) && !"del".equals(command) && !"ls".equals(command) && !"put".equals(command)) {
            return false;
        }
        try {
            if (terminal.getClient() == null) {
                return false;
            }
            List<String> matches = terminal.getClient().keys(prefix == null ? "" : prefix).stream()
                    .map(kv -> kv.keyText())
                    .filter(key -> key.startsWith(prefix == null ? "" : prefix))
                    .sorted()
                    .limit(50)
                    .toList();
            if (matches.isEmpty()) {
                return false;
            }
            if (matches.size() == 1) {
                terminal.coverInput(line.substring(0, line.length() - prefix.length()) + matches.getFirst());
            } else {
                terminal.outputByPrompt(TextUtil.format(matches));
                terminal.coverInput(line);
            }
            terminal.moveCaretEnd();
            return true;
        } catch (Exception ex) {
            terminal.onError(ex);
            return false;
        }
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