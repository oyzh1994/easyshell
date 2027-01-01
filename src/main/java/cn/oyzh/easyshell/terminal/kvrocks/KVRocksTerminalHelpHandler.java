package cn.oyzh.easyshell.terminal.kvrocks;

import cn.oyzh.fx.terminal.help.BaseTerminalHelpHandler;

/**
 * KVRocks v2 终端帮助处理器。
 *
 * @author oyzh
 * @since 2027-01-02
 */
public class KVRocksTerminalHelpHandler extends BaseTerminalHelpHandler<KVRocksTerminalPane> {

    /** 当前实例。 */
    public static final KVRocksTerminalHelpHandler INSTANCE = new KVRocksTerminalHelpHandler();

    @Override
    public void help(String input, KVRocksTerminalPane terminal) {
        terminal.outputByPrompt(KVRocksHelpCommandHandler.render(input, terminal.registry(), terminal.lineEndingText()));
    }
}
