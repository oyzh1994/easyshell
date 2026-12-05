package cn.oyzh.easyshell.event.mongo.function;

import cn.oyzh.easyshell.trees.mongo.database.ShellMongoDatabaseTreeItem;
import cn.oyzh.event.Event;
import cn.oyzh.event.EventFormatter;
import cn.oyzh.easyshell.util.ShellI18nHelper;

/**
 * mongodb函数已重命名事件
 *
 * @author oyzh
 * @since 2026-06-29
 */
public class ShellMongoFunctionRenamedEvent extends Event<String> implements EventFormatter {

    /**
     * 数据库节点
     */
    private ShellMongoDatabaseTreeItem dbItem;

    /**
     * 新函数名称
     */
    private String newFunctionName;

    /**
     * 获取NewFunction名称
     *
     * @return 获取到的NewFunction名称
     */
    public String getNewFunctionName() {
        return newFunctionName;
    }

    /**
     * 设置NewFunction名称
     *
     * @param newFunctionName newFunction名称
     */
    public void setNewFunctionName(String newFunctionName) {
        this.newFunctionName = newFunctionName;
    }

    /**
     * 获取函数名称
     *
     * @return 函数名称
     */
    public String functionName() {
        return this.data();
    }

    /**
     * 获取数据库名称
     *
     * @return 数据库名称
     */
    public String dbName() {
        return this.dbItem.dbName();
    }

    /**
     * 获取数据库Item
     *
     * @return 获取到的数据库Item
     */
    public ShellMongoDatabaseTreeItem getDbItem() {
        return dbItem;
    }

    /**
     * 设置数据库Item
     *
     * @param dbItem 数据库Item
     */
    public void setDbItem(ShellMongoDatabaseTreeItem dbItem) {
        this.dbItem = dbItem;
    }

    @Override
    public String eventFormat() {
return ShellI18nHelper.eventFunctionRenamed(this.functionName(), this.getNewFunctionName());
    }
}
