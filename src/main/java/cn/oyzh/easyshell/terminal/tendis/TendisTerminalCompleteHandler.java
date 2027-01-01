package cn.oyzh.easyshell.terminal.tendis;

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
 * Tendis v2 动态命令补全。
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class TendisTerminalCompleteHandler extends BaseTerminalCompleteHandler<TendisTerminalPane> {

    /** 当前实例。 */
    public static final TendisTerminalCompleteHandler INSTANCE = new TendisTerminalCompleteHandler();

    @Override
    protected List<TerminalCommandHandler<?, ?>> findCommandHandlers(TendisTerminalPane terminal, String line) {
        List<String> words = TendisCommandTokenizer.tokenize(line);
        boolean commandOnly = line.isBlank() || (!line.trim().contains(" ") && !line.endsWith(" "));
        String prefix = commandOnly ? line.trim() : words.getFirst();
        Map<String, TerminalCommandHandler<?, ?>> handlers = new LinkedHashMap<>();
        for (TerminalCommandHandler<?, ?> handler : TerminalManager.listHandler(terminal.terminalName())) {
            if (handler.commandName().toLowerCase(Locale.ROOT).startsWith(prefix.toLowerCase(Locale.ROOT))) {
                handlers.put(handler.commandFullName().toLowerCase(Locale.ROOT), handler);
            }
        }
        if (commandOnly) {
            for (TendisCommandDescriptor descriptor : terminal.registry().complete(List.of(prefix))) {
                handlers.putIfAbsent(descriptor.displayName().toLowerCase(Locale.ROOT),
                        new TendisDynamicCommandHandler(descriptor));
            }
        } else {
            List<String> completionWords = new ArrayList<>(words);
            if (line.endsWith(" ")) {
                completionWords.add("");
            }
            List<TendisCommandDescriptor> subcommands = terminal.registry().complete(completionWords);
            if (!subcommands.isEmpty()) {
                List<TerminalCommandHandler<?, ?>> result = new ArrayList<>();
                subcommands.forEach(command -> result.add(new TendisDynamicCommandHandler(command)));
                return result;
            }
            TendisCommandDescriptor descriptor = terminal.registry().find(words);
            return List.of(descriptor == null
                    ? new TendisDynamicCommandHandler(prefix)
                    : new TendisDynamicCommandHandler(descriptor));
        }
        List<TerminalCommandHandler<?, ?>> result = new ArrayList<>(handlers.values());
        result.sort(Comparator.comparing(TerminalCommandHandler::commandFullName, String.CASE_INSENSITIVE_ORDER));
        return result;
    }
}
