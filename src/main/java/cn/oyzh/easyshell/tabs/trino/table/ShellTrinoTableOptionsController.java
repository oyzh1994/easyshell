package cn.oyzh.easyshell.tabs.trino.table;

import cn.oyzh.easyshell.db.table.ShellTableTarget;
import cn.oyzh.easyshell.tabs.db.table.ShellDBTableOptions;
import cn.oyzh.fx.db.listener.DBStatusListener;
import cn.oyzh.fx.db.table.DBTable;

/**
 * Trino 表选项面板。
 * <p>
 * Trino 普通建表没有外部表、存储格式、存储位置或表属性等 Hive 专属选项，表注释由统一的注释页签维护，
 * 因此本面板不提供任何可编辑项，仅作为统一表设计页的占位。
 *
 * @author oyzh
 * @since 2027-01-02
 */
public class ShellTrinoTableOptionsController implements ShellDBTableOptions {

    @Override
    public void init(ShellTableTarget<?> target, DBTable table, boolean newData) {
    }

    @Override
    public void apply(DBTable table) {
    }

    @Override
    public void bindChanged(DBStatusListener listener) {
    }

    @Override
    public void unbindChanged(DBStatusListener listener) {
    }
}
