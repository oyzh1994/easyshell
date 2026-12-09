package cn.oyzh.easyshell.redis.event;

import cn.oyzh.easyshell.redis.trees.key.ShellRedisZSetKeyTreeItem;
import cn.oyzh.event.Event;

/**
 * redis zset反转视图事件
 *
 * @author oyzh
 * @since 2025-09-01
 */
public class ShellRedisZSetReverseViewEvent extends Event<ShellRedisZSetKeyTreeItem> {

    /**
     * 获取数据库索引
     *
     * @return 数据库索引
     */
    public Integer dbIndex() {
        return this.data().dbIndex();
    }

}
