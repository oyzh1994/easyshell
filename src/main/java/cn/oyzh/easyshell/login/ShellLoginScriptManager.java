package cn.oyzh.easyshell.login;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.domain.ShellLoginScript;
import cn.oyzh.fx.tty.TtyInputListener;
import cn.oyzh.fx.tty.TtyTermWidget;
import com.jediterm.terminal.TtyConnector;

import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * 登录脚本管理器。
 *
 * <p>作为 {@link TtyInputListener} 接入所有 TTY 终端组件（SSH、本地、Telnet、串口、Mosh、
 * RLogin、Rsh、IPMI、分屏终端等）：终端打开前通过 {@link #prepare(TtyTermWidget, ShellConnect)}
 * 绑定连接配置的登录脚本；打开会话时创建会话引擎，收到输出时按顺序匹配并写入内容；
 * 关闭会话时清理引擎。</p>
 *
 * @author oyzh
 * @since 2026-12-21
 */
public final class ShellLoginScriptManager implements TtyInputListener {

    /**
     * 单例
     */
    private static final ShellLoginScriptManager INSTANCE = new ShellLoginScriptManager();

    /**
     * 首条无特征规则的发送延时（毫秒），等待终端连接器就绪
     */
    private static final long IMMEDIATE_SEND_DELAY_MS = 200;

    /**
     * 待打开会话的登录脚本
     */
    private final Map<TtyTermWidget, List<ShellLoginScript>> prepared = new WeakHashMap<>();

    /**
     * 当前会话的登录脚本引擎
     */
    private final Map<TtyTermWidget, ShellLoginScriptEngine> engines = new WeakHashMap<>();

    /**
     * 当前读取周期内是否已由登录脚本写入内容，仅用于避免与内置自动认证对同一提示重复输入
     */
    private final ThreadLocal<Boolean> outputWrite = new ThreadLocal<>();

    /**
     * 定时任务线程池，用于发送无需特征匹配的首条规则
     */
    private final ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor(runnable -> {
        Thread thread = new Thread(runnable, "shell-login-script");
        thread.setDaemon(true);
        return thread;
    });

    /**
     * 私有构造
     */
    private ShellLoginScriptManager() {
    }

    /**
     * 获取单例
     *
     * @return 管理器实例
     */
    public static ShellLoginScriptManager getInstance() {
        return INSTANCE;
    }

    /**
     * 为终端准备登录脚本，应在打开会话前调用。
     *
     * @param widget  终端组件
     * @param connect 连接配置
     */
    public void prepare(TtyTermWidget widget, ShellConnect connect) {
        if (widget == null) {
            return;
        }
        List<ShellLoginScript> scripts = ShellLoginScriptOptions.getScripts(connect);
        synchronized (this) {
            if (scripts.isEmpty()) {
                this.prepared.remove(widget);
            } else {
                this.prepared.put(widget, scripts);
            }
            this.engines.remove(widget);
        }
    }

    @Override
    public void onSessionOpened(TtyTermWidget widget, TtyConnector connector) {
        if (widget == null || connector == null) {
            return;
        }
        List<ShellLoginScript> scripts;
        synchronized (this) {
            scripts = this.prepared.get(widget);
        }
        if (scripts == null || scripts.isEmpty()) {
            return;
        }
        ShellLoginScriptEngine engine = new ShellLoginScriptEngine(scripts, text -> this.write(connector, text));
        synchronized (this) {
            this.engines.put(widget, engine);
        }
        // 无需特征匹配的规则在终端就绪后发送；若期间已有输出，onOutput 会先行处理
        this.scheduler.schedule(() -> {
            ShellLoginScriptEngine current;
            synchronized (this) {
                current = this.engines.get(widget);
            }
            if (current == engine) {
                try {
                    engine.onOutput("");
                } catch (Throwable ex) {
                    JulLog.debug("apply login script failed", ex);
                }
            }
        }, IMMEDIATE_SEND_DELAY_MS, TimeUnit.MILLISECONDS);
    }

    @Override
    public void onOutput(TtyTermWidget widget, String text) {
        if (widget == null) {
            return;
        }
        ShellLoginScriptEngine engine;
        synchronized (this) {
            engine = this.engines.get(widget);
        }
        if (engine != null) {
            engine.onOutput(text);
        }
    }

    @Override
    public void onSessionClosed(TtyTermWidget widget) {
        if (widget == null) {
            return;
        }
        synchronized (this) {
            this.engines.remove(widget);
        }
    }

    /**
     * 开始一次终端输出处理周期，用于识别本次输出是否已由登录脚本响应。
     *
     * <p>应由读取线程在派发输出监听前调用；若本次输出期间登录脚本写入了内容，
     * 内置自动认证应跳过同一提示，避免两端同时输入造成认证失败。</p>
     */
    public void beginOutputDispatch() {
        this.outputWrite.set(Boolean.FALSE);
    }

    /**
     * 结束一次终端输出处理周期。
     *
     * @return 本次输出期间登录脚本是否写入过内容
     */
    public boolean endOutputDispatch() {
        Boolean wrote = this.outputWrite.get();
        this.outputWrite.remove();
        return Boolean.TRUE.equals(wrote);
    }

    /**
     * 写入连接器
     *
     * @param connector 连接器
     * @param text      发送内容
     */
    private void write(TtyConnector connector, String text) {
        try {
            connector.write(text);
            // 仅在输出处理周期内标记，供内置认证判断本次提示是否已由脚本响应
            if (Boolean.FALSE.equals(this.outputWrite.get())) {
                this.outputWrite.set(Boolean.TRUE);
            }
        } catch (Exception ex) {
            JulLog.debug("write login script failed", ex);
        }
    }
}
