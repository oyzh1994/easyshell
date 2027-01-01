package cn.oyzh.easyshell.terminal.kvrocks;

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
 * KVRocks v2 动态命令补全。
 *
 * @author oyzh
 * @since 2027-01-02
 */
public class KVRocksTerminalCompleteHandler extends BaseTerminalCompleteHandler<KVRocksTerminalPane> {

    /** 当前实例。 */
    public static final KVRocksTerminalCompleteHandler INSTANCE = new KVRocksTerminalCompleteHandler();

    @Override
    protected List<TerminalCommandHandler<?, ?>> findCommandHandlers(KVRocksTerminalPane terminal, String line) {
        List<String> words = KVRocksCommandTokenizer.tokenize(line);
        boolean commandOnly = line.isBlank() || (!line.trim().contains(" ") && !line.endsWith(" "));
        String prefix = commandOnly ? line.trim() : words.getFirst();
        Map<String, TerminalCommandHandler<?, ?>> handlers = new LinkedHashMap<>();
        for (TerminalCommandHandler<?, ?> handler : TerminalManager.listHandler(terminal.terminalName())) {
            if (handler.commandName().toLowerCase(Locale.ROOT).startsWith(prefix.toLowerCase(Locale.ROOT))) {
                handlers.put(handler.commandFullName().toLowerCase(Locale.ROOT), handler);
            }
        }
        if (commandOnly) {
            for (KVRocksCommandDescriptor descriptor : terminal.registry().complete(List.of(prefix))) {
                handlers.putIfAbsent(descriptor.displayName().toLowerCase(Locale.ROOT),
                        new KVRocksDynamicCommandHandler(descriptor));
            }
        } else {
            List<String> completionWords = new ArrayList<>(words);
            if (line.endsWith(" ")) {
                completionWords.add("");
            }
            List<KVRocksCommandDescriptor> subcommands = terminal.registry().complete(completionWords);
            if (!subcommands.isEmpty()) {
                List<TerminalCommandHandler<?, ?>> result = new ArrayList<>();
                subcommands.forEach(command -> result.add(new KVRocksDynamicCommandHandler(command)));
                return result;
            }
            KVRocksCommandDescriptor descriptor = terminal.registry().find(words);
            return List.of(descriptor == null
                    ? new KVRocksDynamicCommandHandler(prefix)
                    : new KVRocksDynamicCommandHandler(descriptor));
        }
        List<TerminalCommandHandler<?, ?>> result = new ArrayList<>(handlers.values());
        result.sort(Comparator.comparing(TerminalCommandHandler::commandFullName, String.CASE_INSENSITIVE_ORDER));
        return result;
    }
}
