package cn.oyzh.easyshell.h2.trees.procedure;

import cn.oyzh.easyshell.h2.trees.function.H2RoutineKind;
import cn.oyzh.easyshell.h2.trees.function.ShellH2RoutinesTreeItem;
import cn.oyzh.fx.gui.tree.view.RichTreeView;

/**
 * H2 过程分组节点。
 */
public class ShellH2ProceduresTreeItem extends ShellH2RoutinesTreeItem {

    /**
     * 构造ShellH2ProceduresTreeItem实例
     *
     * @param treeView 树视图
     */
    public ShellH2ProceduresTreeItem(RichTreeView treeView) {
        super(treeView, H2RoutineKind.PROCEDURE);
    }
}
