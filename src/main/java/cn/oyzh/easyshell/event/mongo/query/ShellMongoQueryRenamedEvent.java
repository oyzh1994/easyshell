package cn.oyzh.easyshell.event.mongo.query;

import cn.oyzh.easyshell.trees.mongo.database.ShellMongoDatabaseTreeItem;
import cn.oyzh.easyshell.trees.mongo.query.ShellMongoQueryTreeItem;
import cn.oyzh.event.Event;
import cn.oyzh.event.EventFormatter;
import cn.oyzh.easyshell.util.ShellI18nHelper;

/**
 * mongodb查询已重命名事件
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class ShellMongoQueryRenamedEvent extends Event<ShellMongoQueryTreeItem> implements EventFormatter {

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
        return this.data().queryName();
    }

    /**
     * 查询标识
     *
     * @return 结果字符串
     */
    public String queryId() {
        return this.data().value().getUid();
    }

    /**
     * 获取数据库名称
     *
     * @return 数据库名称
     */
    public String dbName() {
        return this.data().dbName();
    }

    @Override
    public String eventFormat() {
return ShellI18nHelper.eventQueryRenamed(this.getQueryName(), this.newQueryName());
    }
}
