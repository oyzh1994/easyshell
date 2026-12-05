package cn.oyzh.easyshell.event.db.schema;

import cn.oyzh.easyshell.dameng.schema.DamengSchema;
import cn.oyzh.easyshell.domain.ShellQuery;
import cn.oyzh.easyshell.event.db.query.ShellDBQueryAddEvent;
import cn.oyzh.easyshell.event.db.query.ShellDBQueryDeletedEvent;
import cn.oyzh.easyshell.event.db.query.ShellDBQueryOpenEvent;
import cn.oyzh.easyshell.event.db.query.ShellDBQueryRenamedEvent;
import cn.oyzh.easyshell.trees.dameng.root.ShellDamengRootTreeItem;
import cn.oyzh.easyshell.trees.dameng.schema.ShellDamengSchemaTreeItem;
import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.easyshell.trees.db.query.ShellDBQueryTreeItem;
import cn.oyzh.event.EventUtil;

/**
 * 数据库查询事件工具
 *
 * @author oyzh
 * @since 2026-12-04
 */
public class ShellDBSchemaEventUtil {
    /**
     * 私有构造，禁止实例化
     */
    private ShellDBSchemaEventUtil() {
    }

    /**
     * 模式关闭事件
     *
     * @param dbItem 数据库节点
     */
    public static void schemaClosed(ShellDBTreeItem<?,?> dbItem) {
        ShellDBSchemaClosedEvent event = new ShellDBSchemaClosedEvent();
        event.data(dbItem);
        EventUtil.post(event);
    }

    /**
     * 模式新增事件
     *
     * @param connectItem 连接节点
     * @param schema      模式
     */
    public static void schemaAdded(ShellDBTreeItem<?,?> connectItem, DamengSchema schema) {
        ShellDBSchemaAddedEvent event = new ShellDBSchemaAddedEvent();
        event.data(schema);
        event.setConnectItem(connectItem);
        EventUtil.post(event);
    }

    /**
     * 模式更新事件
     *
     * @param connectItem 连接节点
     * @param schema      模式
     */
    public static void schemaUpdated(ShellDBTreeItem<?,?> connectItem, DamengSchema schema) {
        ShellDBSchemaUpdatedEvent event = new ShellDBSchemaUpdatedEvent();
        event.data(schema);
        event.setConnectItem(connectItem);
        EventUtil.post(event);
    }

    /**
     * 模式删除事件
     *
     * @param dbItem 数据库节点
     */
    public static void schemaDropped(ShellDBTreeItem<?,?> dbItem) {
        ShellDBSchemaDroppedEvent event = new ShellDBSchemaDroppedEvent();
        event.data(dbItem);
        EventUtil.post(event);
    }
}
