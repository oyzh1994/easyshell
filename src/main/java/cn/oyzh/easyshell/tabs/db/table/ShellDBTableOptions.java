package cn.oyzh.easyshell.tabs.db.table;

import cn.oyzh.easyshell.db.table.ShellTableTarget;
import cn.oyzh.fx.db.listener.DBStatusListener;
import cn.oyzh.fx.db.table.DBTable;

/**
 * 方言表选项面板契约。
 * <p>
 * H2/SQLite 的表级约束也归入本面板，不再单独占用页签。
 *
 * @author oyzh
 * @since 2026-12-11
 */
public interface ShellDBTableOptions {

    /**
     * 初始化选项面板
     *
     * @param target  表设计目标
     * @param table   表对象
     * @param newData 是否新建
     */
    void init(ShellTableTarget<?> target, DBTable table, boolean newData);

    /**
     * 把面板状态写回表对象
     *
     * @param table 表对象
     */
    void apply(DBTable table);

    /**
     * 绑定变更监听
     *
     * @param listener 监听器
     */
    void bindChanged(DBStatusListener listener);

    /**
     * 解除变更监听
     *
     * @param listener 监听器
     */
    void unbindChanged(DBStatusListener listener);
}
