package cn.oyzh.easyshell.terminal.resp;

import cn.oyzh.fx.terminal.help.BaseTerminalHelpHandler;

/**
 * Resp v2 终端帮助处理器。
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class RespTerminalHelpHandler extends BaseTerminalHelpHandler<RespTerminalPane> {

    /** 当前实例。 */
    public static final RespTerminalHelpHandler INSTANCE = new RespTerminalHelpHandler();

    @Override
    public void help(String input, RespTerminalPane terminal) {
        terminal.outputByPrompt(RespHelpCommandHandler.render(input, terminal.registry(), terminal.lineEndingText()));
    }
}
