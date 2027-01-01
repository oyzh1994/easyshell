package cn.oyzh.easyshell.event.resp;

import cn.oyzh.easyshell.trees.resp.key.ShellRespZSetKeyTreeItem;
import cn.oyzh.event.Event;

/**
 * resp zset反转视图事件
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellRespZSetReverseViewEvent extends Event<ShellRespZSetKeyTreeItem> {

    /**
     * 获取数据库索引
     *
     * @return 数据库索引
     */
    public Integer dbIndex() {
        return this.data().dbIndex();
    }

}
