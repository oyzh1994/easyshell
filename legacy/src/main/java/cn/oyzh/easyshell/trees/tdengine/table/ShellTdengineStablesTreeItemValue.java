package cn.oyzh.easyshell.trees.tdengine.table;

import cn.oyzh.easyshell.trees.db.value.ShellDBTablesTreeItemValue;
import cn.oyzh.i18n.I18nResourceBundle;

/**
 * tdengine超级表分组节点值
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class ShellTdengineStablesTreeItemValue extends ShellDBTablesTreeItemValue {

    /**
     * 构造超级表分组节点值
     *
     * @param item 超级表分组节点
     */
    public ShellTdengineStablesTreeItemValue(ShellTdengineStablesTreeItem item) {
        super(item);
    }

    @Override
    public String name() {
        return I18nResourceBundle.i18nString("shell.tdengine.stable");
    }
}
