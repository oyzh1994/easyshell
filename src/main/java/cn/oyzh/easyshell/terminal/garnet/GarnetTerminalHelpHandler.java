package cn.oyzh.easyshell.terminal.garnet;

import cn.oyzh.fx.terminal.help.BaseTerminalHelpHandler;

/**
 * Garnet v2 终端帮助处理器。
 *
 * @author oyzh
 * @since 2027-01-02
 */
public class GarnetTerminalHelpHandler extends BaseTerminalHelpHandler<GarnetTerminalPane> {

    /** 当前实例。 */
    public static final GarnetTerminalHelpHandler INSTANCE = new GarnetTerminalHelpHandler();

    @Override
    public void help(String input, GarnetTerminalPane terminal) {
        terminal.outputByPrompt(GarnetHelpCommandHandler.render(input, terminal.registry(), terminal.lineEndingText()));
    }
}
