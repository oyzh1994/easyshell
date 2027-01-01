package cn.oyzh.easyshell.terminal.dragonfly;

import cn.oyzh.fx.terminal.help.BaseTerminalHelpHandler;

/**
 * Dragonfly v2 终端帮助处理器。
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class DragonflyTerminalHelpHandler extends BaseTerminalHelpHandler<DragonflyTerminalPane> {

    /** 当前实例。 */
    public static final DragonflyTerminalHelpHandler INSTANCE = new DragonflyTerminalHelpHandler();

    @Override
    public void help(String input, DragonflyTerminalPane terminal) {
        terminal.outputByPrompt(DragonflyHelpCommandHandler.render(input, terminal.registry(), terminal.lineEndingText()));
    }
}
