// 已停用：本过滤器已由公共 ShellDBTreeItemFilter 取代，
// 原实现整体保留为注释，仅作历史参考，不再参与编译。
//package cn.oyzh.easyshell.trees.mysql;
//
//import cn.oyzh.common.util.TextUtil;
//import cn.oyzh.easyshell.trees.mysql.database.ShellMysqlDatabaseTreeItem;
//import cn.oyzh.easyshell.trees.mysql.event.ShellMysqlEventsTreeItem;
//import cn.oyzh.easyshell.trees.db.group.ShellDBFunctionGroupTreeItem;
//import cn.oyzh.easyshell.trees.db.group.ShellDBProcedureGroupTreeItem;
//import cn.oyzh.easyshell.trees.mysql.query.ShellMysqlQueriesTreeItem;
//import cn.oyzh.easyshell.trees.mysql.root.ShellMysqlRootTreeItem;
//import cn.oyzh.easyshell.trees.db.group.ShellDBTableGroupTreeItem;
//import cn.oyzh.easyshell.trees.db.group.ShellDBViewGroupTreeItem;
//import cn.oyzh.easyshell.trees.index.ShellIndexTreeItem;
//import cn.oyzh.easyshell.trees.index.ShellIndexesTreeItem;
//import cn.oyzh.easyshell.trees.trigger.ShellTriggerTreeItem;
//import cn.oyzh.easyshell.trees.trigger.ShellTriggersTreeItem;
//import cn.oyzh.fx.gui.tree.view.RichTreeItem;
//import cn.oyzh.fx.gui.tree.view.RichTreeItemFilter;
//import cn.oyzh.fx.gui.tree.view.RichTreeItemValue;
//
///**
// * mysql树节点过滤器
// *
// * @author oyzh
// * @since 2025-11-07
// */
//public class ShellMysqlTreeItemFilter extends RichTreeItemFilter {
//
//    @Override
//    public boolean test(RichTreeItem<?> item) {
//        // 公共触发器节点
//        if (item instanceof ShellTriggersTreeItem) {
//            return true;
//        }
//        if (item instanceof ShellTriggerTreeItem triggerItem) {
//            String name = triggerItem.getValue().name();
//            TextUtil.MatchText matchText = TextUtil.findText(name, this.getKw(), null, this.isMatchCase(), this.isWholeWord(), false);
//            return matchText != TextUtil.MatchText.NOT_FOUND;
//        }
//        // 公共索引节点
//        if (item instanceof ShellIndexesTreeItem) {
//            return true;
//        }
//        if (item instanceof ShellIndexTreeItem indexItem) {
//            String name = indexItem.getValue().name();
//            TextUtil.MatchText matchText = TextUtil.findText(name, this.getKw(), null, this.isMatchCase(), this.isWholeWord(), false);
//            return matchText != TextUtil.MatchText.NOT_FOUND;
//        }
//        // 部分节点不参与过滤
//        if (item instanceof ShellMysqlRootTreeItem
//                || item instanceof ShellDBViewGroupTreeItem<ShellMysqlClient>
//                || item instanceof ShellMysqlEventsTreeItem
//                || item instanceof ShellDBTableGroupTreeItem<ShellMysqlClient>
//                || item instanceof ShellMysqlQueriesTreeItem
//                || item instanceof ShellMysqlDatabaseTreeItem
//                || item instanceof ShellDBFunctionGroupTreeItem<ShellMysqlClient>
//                || item instanceof ShellDBProcedureGroupTreeItem<ShellMysqlClient>) {
//            return true;
//        }
//        // 键节点
//        if (item instanceof ShellMysqlTreeItem<?> treeItem) {
//            RichTreeItemValue value = treeItem.getValue();
//            String name = value.name();
//            TextUtil.MatchText matchText = TextUtil.findText(name, this.getKw(), null, this.isMatchCase(), this.isWholeWord(), false);
//            return matchText != TextUtil.MatchText.NOT_FOUND;
//        }
//        return true;
//    }
//}
