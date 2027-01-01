package cn.oyzh.easyshell.event.kvrocks;

import cn.oyzh.easyshell.trees.kvrocks.key.ShellKVRocksZSetKeyTreeItem;
import cn.oyzh.event.Event;

/**
 * kvrocks zset反转视图事件
 *
 * @author oyzh
 * @since 2027-01-02
 */
public class ShellKVRocksZSetReverseViewEvent extends Event<ShellKVRocksZSetKeyTreeItem> {

    /**
     * 获取数据库索引
     *
     * @return 数据库索引
     */
    public Integer dbIndex() {
        return this.data().dbIndex();
    }

}
