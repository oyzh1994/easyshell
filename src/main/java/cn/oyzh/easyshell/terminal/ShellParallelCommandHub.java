package cn.oyzh.easyshell.terminal;

import cn.oyzh.common.log.JulLog;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;
import java.util.function.Consumer;

/**
 * 命令并行广播器。
 *
 * <p>维护一组终端输入目标与总开关。开启后，任一来源终端的用户输入会被异步广播到其余所有目标，
 * 广播在单线程执行器上按顺序执行，避免阻塞 UI 线程并保证目标终端收到的输入顺序一致。</p>
 *
 * @author oyzh
 * @since 2026-12-21
 */
public class ShellParallelCommandHub {

    /**
     * 广播目标
     */
    public interface Target {

        /**
         * 目标标识（通常为来源终端组件本身，用于排除来源）
         *
         * @return 标识
         */
        Object id();

        /**
         * 写入原始输入字节
         *
         * @param bytes 输入字节
         * @throws Exception 异常
         */
        void writeBytes(byte[] bytes) throws Exception;

        /**
         * 写入输入文本
         *
         * @param text 输入文本
         * @throws Exception 异常
         */
        void writeString(String text) throws Exception;
    }

    /**
     * 目标写入操作
     */
    @FunctionalInterface
    private interface TargetWriter {
        void write(Target target) throws Exception;
    }

    /**
     * 目标锁
     */
    private final Object targetLock = new Object();

    /**
     * 开关锁
     */
    private final Object stateLock = new Object();

    /**
     * 广播目标，保持注册顺序
     */
    private final Map<Object, Target> targets = new LinkedHashMap<>();

    /**
     * 开关状态监听器
     */
    private final List<Consumer<Boolean>> stateListeners = new CopyOnWriteArrayList<>();

    /**
     * 广播执行器
     */
    private final Executor executor;

    /**
     * 是否开启命令并行
     */
    private volatile boolean enabled;

    /**
     * 构造广播器，使用后台单线程执行器顺序广播
     */
    public ShellParallelCommandHub() {
        this(Executors.newSingleThreadExecutor(runnable -> {
            Thread thread = new Thread(runnable, "easyshell-parallel-command");
            thread.setDaemon(true);
            return thread;
        }));
    }

    /**
     * 构造广播器
     *
     * @param executor 广播执行器
     */
    public ShellParallelCommandHub(Executor executor) {
        if (executor == null) {
            throw new IllegalArgumentException("executor must not be null");
        }
        this.executor = executor;
    }

    /**
     * 是否已开启命令并行
     *
     * @return 是否开启
     */
    public boolean isEnabled() {
        return this.enabled;
    }

    /**
     * 切换命令并行开关
     *
     * @return 切换后的状态
     */
    public boolean toggle() {
        boolean enabled;
        synchronized (this.stateLock) {
            enabled = !this.enabled;
            this.enabled = enabled;
        }
        this.notifyStateListeners(enabled);
        return enabled;
    }

    /**
     * 设置命令并行开关
     *
     * @param enabled 是否开启
     */
    public void setEnabled(boolean enabled) {
        boolean changed;
        synchronized (this.stateLock) {
            changed = this.enabled != enabled;
            this.enabled = enabled;
        }
        if (changed) {
            this.notifyStateListeners(enabled);
        }
    }

    /**
     * 通知开关状态监听器
     *
     * @param enabled 当前状态
     */
    private void notifyStateListeners(boolean enabled) {
        for (Consumer<Boolean> listener : this.stateListeners) {
            try {
                listener.accept(enabled);
            } catch (Throwable ex) {
                JulLog.debug("parallel command state listener failed", ex);
            }
        }
    }

    /**
     * 添加开关状态监听器
     *
     * @param listener 监听器
     */
    public void addStateListener(Consumer<Boolean> listener) {
        if (listener != null) {
            this.stateListeners.add(listener);
        }
    }

    /**
     * 移除开关状态监听器
     *
     * @param listener 监听器
     */
    public void removeStateListener(Consumer<Boolean> listener) {
        if (listener != null) {
            this.stateListeners.remove(listener);
        }
    }

    /**
     * 注册广播目标
     *
     * @param target 目标
     */
    public void register(Target target) {
        if (target == null || target.id() == null) {
            return;
        }
        synchronized (this.targetLock) {
            this.targets.put(target.id(), target);
        }
    }

    /**
     * 注销广播目标
     *
     * @param id 目标标识
     */
    public void unregister(Object id) {
        if (id == null) {
            return;
        }
        synchronized (this.targetLock) {
            this.targets.remove(id);
        }
    }

    /**
     * 获取当前广播目标数量
     *
     * @return 目标数量
     */
    public int targetCount() {
        synchronized (this.targetLock) {
            return this.targets.size();
        }
    }

    /**
     * 广播原始输入字节
     *
     * @param sourceId 来源标识
     * @param bytes    输入字节
     */
    public void broadcastBytes(Object sourceId, byte[] bytes) {
        if (bytes == null || bytes.length == 0) {
            return;
        }
        this.broadcast(sourceId, target -> target.writeBytes(bytes));
    }

    /**
     * 广播输入文本
     *
     * @param sourceId 来源标识
     * @param text     输入文本
     */
    public void broadcastString(Object sourceId, String text) {
        if (text == null || text.isEmpty()) {
            return;
        }
        this.broadcast(sourceId, target -> target.writeString(text));
    }

    /**
     * 广播输入到除来源外的所有目标
     *
     * @param sourceId 来源标识
     * @param writer   写入操作
     */
    private void broadcast(Object sourceId, TargetWriter writer) {
        if (!this.enabled) {
            return;
        }
        List<Target> snapshot;
        synchronized (this.targetLock) {
            if (this.targets.isEmpty()) {
                return;
            }
            snapshot = new ArrayList<>(this.targets.values());
        }
        try {
            this.executor.execute(() -> {
                if (!this.enabled) {
                    return;
                }
                for (Target target : snapshot) {
                    if (Objects.equals(sourceId, target.id())) {
                        continue;
                    }
                    try {
                        writer.write(target);
                    } catch (Throwable ex) {
                        JulLog.debug("parallel command write failed", ex);
                    }
                }
            });
        } catch (Throwable ex) {
            JulLog.debug("parallel command dispatch failed", ex);
        }
    }
}
