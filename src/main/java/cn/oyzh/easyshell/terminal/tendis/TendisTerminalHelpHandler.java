package cn.oyzh.easyshell.terminal.tendis;

import cn.oyzh.fx.terminal.help.BaseTerminalHelpHandler;

/**
 * Tendis v2 终端帮助处理器。
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class TendisTerminalHelpHandler extends BaseTerminalHelpHandler<TendisTerminalPane> {

    /** 当前实例。 */
    public static final TendisTerminalHelpHandler INSTANCE = new TendisTerminalHelpHandler();

    @Override
    public void help(String input, TendisTerminalPane terminal) {
        terminal.outputByPrompt(TendisHelpCommandHandler.render(input, terminal.registry(), terminal.lineEndingText()));
    }
}
