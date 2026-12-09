package cn.oyzh.easyshell.h2.trees.function;

import cn.oyzh.fx.gui.tree.view.RichTreeView;

/**
 * H2 函数分组节点。
 */
public class ShellH2FunctionsTreeItem extends ShellH2RoutinesTreeItem {

    /**
     * 构造ShellH2FunctionsTreeItem实例
     *
     * @param treeView 树视图
     */
    public ShellH2FunctionsTreeItem(RichTreeView treeView) {
        super(treeView, H2RoutineKind.FUNCTION);
    }
}
