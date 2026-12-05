package cn.oyzh.easyshell.event.db.database;

import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.event.Event;

/**
 * 数据库已关闭事件
 * <p>
 * 与模式关闭事件区分：数据库节点关闭时发出，data 为数据库节点本身。
 *
 * @author oyzh
 * @since 2026-12-05
 */
public class ShellDBDatabaseClosedEvent extends Event<ShellDBTreeItem<?, ?>> {
}
