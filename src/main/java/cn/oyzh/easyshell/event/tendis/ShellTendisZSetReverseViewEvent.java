package cn.oyzh.easyshell.event.tendis;

import cn.oyzh.easyshell.trees.tendis.key.ShellTendisZSetKeyTreeItem;
import cn.oyzh.event.Event;

/**
 * tendis zset反转视图事件
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellTendisZSetReverseViewEvent extends Event<ShellTendisZSetKeyTreeItem> {

    /**
     * 获取数据库索引
     *
     * @return 数据库索引
     */
    public Integer dbIndex() {
        return this.data().dbIndex();
    }

}
