package cn.oyzh.easyshell.trees.trino.terminal;

import cn.oyzh.easyshell.event.db.terminal.ShellDBTerminalEventUtil;
import cn.oyzh.easyshell.trino.ShellTrinoClient;
import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.easyshell.trees.db.value.ShellDBTerminalTreeItemValue;
import cn.oyzh.easyshell.trees.trino.schema.ShellTrinoSchemaTreeItem;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeView;

/**
 * Trino 终端树节点。
 *
 * @author oyzh
 * @since 2027-01-02
 */
public class ShellTrinoTerminalTreeItem extends ShellDBTreeItem<ShellDBTerminalTreeItemValue, ShellTrinoClient> {

    /**
     * 构造终端节点
     *
     * @param treeView 树视图
     */
    public ShellTrinoTerminalTreeItem(RichTreeView treeView) {
        super(treeView);
        this.setValue(new ShellDBTerminalTreeItemValue(this));
    }

    /**
     * 获取父节点
     *
     * @return 父节点
     */
    public ShellTrinoSchemaTreeItem parent() {
        return (ShellTrinoSchemaTreeItem) super.parent();
    }

    @Override
    public void onPrimarySingleClick() {
        ShellDBTerminalEventUtil.terminalOpen(this.parent());
    }
}
