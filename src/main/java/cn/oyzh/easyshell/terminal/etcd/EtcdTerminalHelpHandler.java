package cn.oyzh.easyshell.terminal.etcd;

import cn.oyzh.fx.terminal.help.BaseTerminalHelpHandler;

/**
 * etcd 终端帮助处理器
 *
 * @author oyzh
 * @since 2026-12-25
 */
public class EtcdTerminalHelpHandler extends BaseTerminalHelpHandler<EtcdTerminalPane> {

    /**
     * 当前实例
     */
    public static final EtcdTerminalHelpHandler INSTANCE = new EtcdTerminalHelpHandler();

    @Override
    public void help(String input, EtcdTerminalPane terminal) {
        terminal.outputByPrompt(EtcdHelpCommandHandler.render(input));
    }
}