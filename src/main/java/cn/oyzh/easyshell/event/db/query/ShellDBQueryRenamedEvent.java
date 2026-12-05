package cn.oyzh.easyshell.event.db.query;

import cn.oyzh.easyshell.trees.db.query.ShellDBQueryTreeItem;
import cn.oyzh.event.Event;
import cn.oyzh.event.EventFormatter;
import cn.oyzh.easyshell.util.ShellI18nHelper;

/**
 * 数据库查询已重命名事件
 *
 * @author oyzh
 * @since 2026-12-03
 */
public class ShellDBQueryRenamedEvent extends Event<ShellDBQueryTreeItem<?, ?, ?>> implements EventFormatter {
    /**
     * 查询名称
     */
    private String queryName;

    /**
     * 获取查询名称
     *
     * @return 获取到的查询名称
     */
    public String getQueryName() {
        return queryName;
    }

    /**
     * 设置查询名称
     *
     * @param queryName 查询名称
     */
    public void setQueryName(String queryName) {
        this.queryName = queryName;
    }

    /**
     * 创建查询名称
     *
     * @return 结果字符串
     */
    public String newQueryName() {
        return this.data() == null ? null : this.data().queryName();
    }

    /**
     * 获取查询id
     *
     * @return 查询id
     */
    public String queryId() {
        return this.data() == null ? null : this.data().value().getUid();
    }

    @Override
    public String eventFormat() {
        return ShellI18nHelper.eventQueryRenamed(this.getQueryName(), this.newQueryName());
    }
}
