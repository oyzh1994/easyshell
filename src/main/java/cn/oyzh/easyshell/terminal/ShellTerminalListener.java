package cn.oyzh.easyshell.terminal;

import cn.oyzh.easyshell.login.ShellLoginScriptManager;
import cn.oyzh.fx.tty.TtyInputListener;
import cn.oyzh.fx.tty.TtyTermWidget;
import com.jediterm.terminal.TtyConnector;

/**
 * 终端会话监听器分发器，把终端的输入、输出与生命周期事件分发给各能力管理器。
 *
 * @author oyzh
 * @since 2026-12-21
 */
public final class ShellTerminalListener implements TtyInputListener {

    /**
     * 单例
     */
    private static final ShellTerminalListener INSTANCE = new ShellTerminalListener();

    /**
     * 私有构造
     */
    private ShellTerminalListener() {
    }

    /**
     * 获取单例
     *
     * @return 监听器实例
     */
    public static ShellTerminalListener getInstance() {
        return INSTANCE;
    }

    @Override
    public void onSessionOpened(TtyTermWidget widget, TtyConnector connector) {
        ShellParallelCommandManager.getInstance().onSessionOpened(widget, connector);
        ShellLoginScriptManager.getInstance().onSessionOpened(widget, connector);
    }

    @Override
    public void onSessionClosed(TtyTermWidget widget) {
        ShellParallelCommandManager.getInstance().onSessionClosed(widget);
        ShellLoginScriptManager.getInstance().onSessionClosed(widget);
    }

    @Override
    public void onInputBytes(TtyTermWidget widget, byte[] bytes) {
        ShellParallelCommandManager.getInstance().onInputBytes(widget, bytes);
    }

    @Override
    public void onInputString(TtyTermWidget widget, String text) {
        ShellParallelCommandManager.getInstance().onInputString(widget, text);
    }

    @Override
    public void onOutput(TtyTermWidget widget, String text) {
        ShellLoginScriptManager.getInstance().onOutput(widget, text);
    }
}
