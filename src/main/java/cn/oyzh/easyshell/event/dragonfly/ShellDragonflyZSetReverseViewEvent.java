package cn.oyzh.easyshell.event.dragonfly;

import cn.oyzh.easyshell.trees.dragonfly.key.ShellDragonflyZSetKeyTreeItem;
import cn.oyzh.event.Event;

/**
 * dragonfly zset反转视图事件
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellDragonflyZSetReverseViewEvent extends Event<ShellDragonflyZSetKeyTreeItem> {

    /**
     * 获取数据库索引
     *
     * @return 数据库索引
     */
    public Integer dbIndex() {
        return this.data().dbIndex();
    }

}
