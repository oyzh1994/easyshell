package cn.oyzh.easyshell.internal;

import org.apache.zookeeper.Watcher;

/**
 * shell连接状态
 *
 * @author oyzh
 * @since 2023-08-16
 */
public enum ShellConnState {

    /**
     * 未初始化
     */
    NOT_INITIALIZED {
        /**
         * 判断是否为Connected
         *
         * @return 是否满足条件
         */
        public boolean isConnected() {
            return false;
        }
    },
    /**
     * 已连接
     */
    CONNECTED {
        /**
         * 判断是否为Connected
         *
         * @return 是否满足条件
         */
        public boolean isConnected() {
            return true;
        }
    },
    /**
     * 连接中
     */
    CONNECTING {
        /**
         * 判断是否为Connected
         *
         * @return 是否满足条件
         */
        public boolean isConnected() {
            return false;
        }
    },
    /**
     * 已关闭
     */
    CLOSED {
        /**
         * 判断是否为Connected
         *
         * @return 是否满足条件
         */
        public boolean isConnected() {
            return false;
        }
    },
    /**
     * 失败
     */
    FAILED {
        /**
         * 判断是否为Connected
         *
         * @return 是否满足条件
         */
        public boolean isConnected() {
            return false;
        }
    },
    /**
     * 中断
     */
    INTERRUPTED {
        /**
         * 判断是否为Connected
         *
         * @return 是否满足条件
         */
        public boolean isConnected() {
            return false;
        }
    },
    /**
     * 重连
     */
    RECONNECTED {
        /**
         * 判断是否为Connected
         *
         * @return 是否满足条件
         */
        public boolean isConnected() {
            return true;
        }
    };

    /**
     * 是否已连接
     *
     * @return 结果
     */
    public abstract boolean isConnected();

    /**
     * 从 zk 原生连接状态获取。
     *
     * <p>原生 {@link Watcher.Event.KeeperState} 没有独立的 RECONNECTED 状态：
     * 断开后重连成功仍是 SyncConnected，因此这里统一映射为 CONNECTED。</p>
     *
     * @param state zk 状态
     * @return ShellConnState
     */
    public static ShellConnState valueOfZK(Watcher.Event.KeeperState state) {
        if (state == null) {
            return NOT_INITIALIZED;
        }
        return switch (state) {
            case SyncConnected, ConnectedReadOnly, SaslAuthenticated -> CONNECTED;
            case Expired -> CLOSED;
            case Disconnected, AuthFailed -> INTERRUPTED;
            default -> NOT_INITIALIZED;
            // 已由谁取代：curator ConnectionState 映射，待清理
            // case ConnectionState.RECONNECTED -> RECONNECTED;
        };
    }
}
