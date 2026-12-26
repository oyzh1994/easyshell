package cn.oyzh.easyshell.terminal.etcdv3;

import cn.oyzh.fx.terminal.help.BaseTerminalHelpHandler;

/**
 * etcdv3 终端帮助处理器
 *
 * @author oyzh
 * @since 2026-12-25
 */
public class EtcdV3TerminalHelpHandler extends BaseTerminalHelpHandler<EtcdV3TerminalPane> {

    /**
     * 当前实例
     */
    public static final EtcdV3TerminalHelpHandler INSTANCE = new EtcdV3TerminalHelpHandler();

    @Override
    public void help(String input, EtcdV3TerminalPane terminal) {
        terminal.outputByPrompt(EtcdV3HelpCommandHandler.render(input));
    }
}