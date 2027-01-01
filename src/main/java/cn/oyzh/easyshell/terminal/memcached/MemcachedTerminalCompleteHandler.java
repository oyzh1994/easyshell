package cn.oyzh.easyshell.terminal.memcached;

import cn.oyzh.fx.terminal.command.TerminalCommandHandler;
import cn.oyzh.fx.terminal.complete.BaseTerminalCompleteHandler;
import cn.oyzh.fx.terminal.util.TerminalManager;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * memcached 终端命令补全
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class MemcachedTerminalCompleteHandler extends BaseTerminalCompleteHandler<MemcachedTerminalPane> {

    /**
     * 当前实例
     */
    public static final MemcachedTerminalCompleteHandler INSTANCE = new MemcachedTerminalCompleteHandler();

    @Override
    protected List<TerminalCommandHandler<?, ?>> findCommandHandlers(MemcachedTerminalPane terminal, String line) {
        List<String> words = MemcachedCommandTokenizer.tokenize(line);
        String commandName = words.isEmpty() ? "" : words.getFirst();
        boolean completeCommand = line.isBlank() || !line.trim().contains(" ");
        String prefix = completeCommand ? line.trim() : commandName;

        Map<String, TerminalCommandHandler<?, ?>> handlers = new LinkedHashMap<>();
        for (TerminalCommandHandler<?, ?> handler : TerminalManager.listHandler(terminal.terminalName())) {
            if (handler.commandName().toLowerCase(Locale.ROOT).startsWith(prefix.toLowerCase(Locale.ROOT))) {
                handlers.put(handler.commandFullName().toLowerCase(Locale.ROOT), handler);
            }
        }
        if (completeCommand) {
            for (MemcachedCommandDescriptor descriptor : MemcachedCommandRegistry.findCommands(prefix)) {
                handlers.putIfAbsent(descriptor.name().toLowerCase(Locale.ROOT), new MemcachedDynamicCommandHandler(descriptor));
            }
        } else {
            TerminalCommandHandler<?, ?> exactHandler = TerminalManager.findHandler(terminal.terminalName(), commandName);
            if (exactHandler != null) {
                return List.of(exactHandler);
            }
            if (MemcachedCommandRegistry.contains(commandName)) {
                return List.of(new MemcachedDynamicCommandHandler(commandName));
            }
        }

        List<TerminalCommandHandler<?, ?>> result = new ArrayList<>(handlers.values());
        result.sort(Comparator.comparing(TerminalCommandHandler::commandFullName, String.CASE_INSENSITIVE_ORDER));
        return result;
    }
}