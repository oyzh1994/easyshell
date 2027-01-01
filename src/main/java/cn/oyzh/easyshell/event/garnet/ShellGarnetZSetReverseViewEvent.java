package cn.oyzh.easyshell.event.garnet;

import cn.oyzh.easyshell.trees.garnet.key.ShellGarnetZSetKeyTreeItem;
import cn.oyzh.event.Event;

/**
 * garnet zset反转视图事件
 *
 * @author oyzh
 * @since 2027-01-02
 */
public class ShellGarnetZSetReverseViewEvent extends Event<ShellGarnetZSetKeyTreeItem> {

    /**
     * 获取数据库索引
     *
     * @return 数据库索引
     */
    public Integer dbIndex() {
        return this.data().dbIndex();
    }

}
