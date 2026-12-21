package cn.oyzh.easyshell.terminal;

import cn.oyzh.fx.tty.TtyInputListener;
import cn.oyzh.fx.tty.TtyTermWidget;
import com.jediterm.terminal.TtyConnector;

import java.util.function.Consumer;

/**
 * 命令并行管理器。
 *
 * <p>作为 {@link TtyInputListener} 接入所有 TTY 终端组件（SSH、本地、Telnet、串口、Mosh、
 * RLogin、Rsh、IPMI、分屏终端等）：终端打开会话时注册为广播目标，关闭时注销；
 * 命令并行开启后，任一终端的键盘输入、粘贴、输入法输入都会同步写入其余终端。</p>
 *
 * @author oyzh
 * @since 2026-12-21
 */
public final class ShellParallelCommandManager implements TtyInputListener {

    /**
     * 单例
     */
    private static final ShellParallelCommandManager INSTANCE = new ShellParallelCommandManager();

    /**
     * 广播器
     */
    private final ShellParallelCommandHub hub = new ShellParallelCommandHub();

    /**
     * 私有构造
     */
    private ShellParallelCommandManager() {
    }

    /**
     * 获取单例
     *
     * @return 管理器实例
     */
    public static ShellParallelCommandManager getInstance() {
        return INSTANCE;
    }

    /**
     * 是否已开启命令并行
     *
     * @return 是否开启
     */
    public boolean isEnabled() {
        return this.hub.isEnabled();
    }

    /**
     * 切换命令并行开关
     *
     * @return 切换后的状态
     */
    public boolean toggle() {
        return this.hub.toggle();
    }

    /**
     * 设置命令并行开关
     *
     * @param enabled 是否开启
     */
    public void setEnabled(boolean enabled) {
        this.hub.setEnabled(enabled);
    }

    /**
     * 添加开关状态监听器
     *
     * @param listener 监听器
     */
    public void addStateListener(Consumer<Boolean> listener) {
        this.hub.addStateListener(listener);
    }

    /**
     * 移除开关状态监听器
     *
     * @param listener 监听器
     */
    public void removeStateListener(Consumer<Boolean> listener) {
        this.hub.removeStateListener(listener);
    }

    @Override
    public void onSessionOpened(TtyTermWidget widget, TtyConnector connector) {
        if (widget == null) {
            return;
        }
        this.hub.register(new WidgetTarget(widget));
    }

    @Override
    public void onSessionClosed(TtyTermWidget widget) {
        if (widget != null) {
            this.hub.unregister(widget);
        }
    }

    @Override
    public void onInputBytes(TtyTermWidget widget, byte[] bytes) {
        this.hub.broadcastBytes(widget, bytes);
    }

    @Override
    public void onInputString(TtyTermWidget widget, String text) {
        this.hub.broadcastString(widget, text);
    }

    /**
     * 终端组件广播目标
     */
    private static final class WidgetTarget implements ShellParallelCommandHub.Target {

        /**
         * 终端组件
         */
        private final TtyTermWidget widget;

        /**
         * 构造终端组件广播目标
         *
         * @param widget 终端组件
         */
        private WidgetTarget(TtyTermWidget widget) {
            this.widget = widget;
        }

        @Override
        public Object id() {
            return this.widget;
        }

        @Override
        public void writeBytes(byte[] bytes) throws Exception {
            TtyConnector connector = this.widget.getTtyConnector();
            if (connector != null) {
                connector.write(bytes);
            }
        }

        @Override
        public void writeString(String text) throws Exception {
            TtyConnector connector = this.widget.getTtyConnector();
            if (connector != null) {
                connector.write(text);
            }
        }
    }
}
