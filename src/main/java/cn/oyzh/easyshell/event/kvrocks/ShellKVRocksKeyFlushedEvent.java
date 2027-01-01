package cn.oyzh.easyshell.event.kvrocks;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.event.Event;

/**
 * redis键刷新事件
 *
 * @author oyzh
 * @since 2027-01-02
 */
public class ShellKVRocksKeyFlushedEvent extends Event<Integer> {

    /**
     * 连接
     */
    private ShellConnect connect;

    /**
     * 获取Connect
     *
     * @return 获取到的Connect
     */
    public ShellConnect getConnect() {
        return connect;
    }

    /**
     * 设置Connect
     *
     * @param connect 参数
     */
    public void setConnect(ShellConnect connect) {
        this.connect = connect;
    }
}
