package cn.oyzh.easyshell.event.db.query;

import cn.oyzh.easyshell.domain.ShellQuery;
import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.easyshell.trees.db.query.ShellDBQueryTreeItem;
import cn.oyzh.event.EventUtil;

/**
 * 数据库查询事件工具
 *
 * @author oyzh
 * @since 2026-12-03
 */
public class ShellDBQueryEventUtil {
    /**
     * 私有构造，禁止实例化
     */
    private ShellDBQueryEventUtil() {
    }

    /**
     * 查询新增事件
     *
     * @param item 数据库节点
     */
    public static void queryAdd(ShellDBTreeItem<?, ?> item) {
        ShellDBQueryAddEvent event = new ShellDBQueryAddEvent();
        event.data(item);
        EventUtil.post(event);
    }

    /**
     * 查询删除事件
     *
     * @param item 查询节点
     */
    public static void queryDeleted(ShellDBQueryTreeItem<?, ?, ?> item) {
        ShellDBQueryDeletedEvent event = new ShellDBQueryDeletedEvent();
        event.data(item);
        EventUtil.post(event);
    }

    /**
     * 查询打开事件
     *
     * @param query 查询
     * @param item  数据库节点
     */
    public static void queryOpen(ShellQuery query, ShellDBTreeItem<?, ?> item) {
        ShellDBQueryOpenEvent event = new ShellDBQueryOpenEvent();
        event.data(query);
        event.setDbItem(item);
        EventUtil.post(event);
    }

    /**
     * 查询重命名事件
     *
     * @param item      查询节点
     * @param queryName 查询名称
     */
    public static void queryRenamed(ShellDBQueryTreeItem<?, ?, ?> item, String queryName) {
        ShellDBQueryRenamedEvent event = new ShellDBQueryRenamedEvent();
        event.data(item);
        event.setQueryName(queryName);
        EventUtil.post(event);
    }
}
