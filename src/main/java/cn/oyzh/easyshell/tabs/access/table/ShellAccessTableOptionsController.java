package cn.oyzh.easyshell.tabs.access.table;

import cn.oyzh.easyshell.db.table.ShellTableTarget;
import cn.oyzh.easyshell.tabs.db.table.ShellDBTableOptions;
import cn.oyzh.fx.db.listener.DBStatusListener;
import cn.oyzh.fx.db.table.DBTable;

/**
 * Access 表选项面板。
 * <p>
 * Access/Jet 没有表级扩展选项：表注释不支持，表级 CHECK 与外键通过独立页签维护，
 * 因此本面板仅作为占位，保持各方言统一加载流程。
 *
 * @author oyzh
 * @since 2026-12-19
 */
public class ShellAccessTableOptionsController implements ShellDBTableOptions {

    @Override
    public void init(ShellTableTarget<?> target, DBTable table, boolean newData) {
        // Access 无表级选项
    }

    @Override
    public void apply(DBTable table) {
        // Access 无表级选项
    }

    @Override
    public void bindChanged(DBStatusListener listener) {
        // Access 无表级选项
    }

    @Override
    public void unbindChanged(DBStatusListener listener) {
        // Access 无表级选项
    }
}
