// 已停用：本过滤器已由公共 ShellDBTreeItemFilter 取代，
// 原实现整体保留为注释，仅作历史参考，不再参与编译。
//package cn.oyzh.easyshell.trees.oceanbase;
//
//import cn.oyzh.common.util.TextUtil;
//import cn.oyzh.easyshell.trees.oceanbase.database.ShellOceanbaseDatabaseTreeItem;
//import cn.oyzh.easyshell.trees.oceanbase.event.ShellOceanbaseEventsTreeItem;
//import cn.oyzh.easyshell.trees.db.group.ShellDBFunctionsTreeItem;
//import cn.oyzh.easyshell.trees.db.group.ShellDBProceduresTreeItem;
//import cn.oyzh.easyshell.trees.oceanbase.query.ShellOceanbaseQueriesTreeItem;
//import cn.oyzh.easyshell.trees.oceanbase.root.ShellOceanbaseRootTreeItem;
//import cn.oyzh.easyshell.trees.db.group.ShellDBTablesTreeItem;
//import cn.oyzh.easyshell.trees.db.group.ShellDBViewsTreeItem;
//import cn.oyzh.easyshell.trees.db.object.ShellDBIndexTreeItem;
//import cn.oyzh.easyshell.trees.db.group.ShellDBIndexesTreeItem;
//import cn.oyzh.easyshell.trees.db.object.ShellDBTriggerTreeItem;
//import cn.oyzh.easyshell.trees.db.group.ShellDBTriggersTreeItem;
//import cn.oyzh.fx.plus.view.tree.gui.RichTreeItem;
//import cn.oyzh.fx.plus.view.tree.gui.RichTreeItemFilter;
//import cn.oyzh.fx.plus.view.tree.gui.RichTreeItemValue;
//
///**
// * OceanBase树节点过滤器
// *
// * @author oyzh
// * @since 2026-10-09
// */
//public class ShellOceanbaseTreeItemFilter extends RichTreeItemFilter {
//
//    @Override
//    public boolean test(RichTreeItem<?> item) {
//        // 公共触发器节点
//        if (item instanceof ShellDBTriggersTreeItem) {
//            return true;
//        }
//        if (item instanceof ShellDBTriggerTreeItem triggerItem) {
//            String name = triggerItem.getValue().name();
//            TextUtil.MatchText matchText = TextUtil.findText(name, this.getKw(), null, this.isMatchCase(), this.isWholeWord(), false);
//            return matchText != TextUtil.MatchText.NOT_FOUND;
//        }
//        // 公共索引节点
//        if (item instanceof ShellDBIndexesTreeItem) {
//            return true;
//        }
//        if (item instanceof ShellDBIndexTreeItem indexItem) {
//            String name = indexItem.getValue().name();
//            TextUtil.MatchText matchText = TextUtil.findText(name, this.getKw(), null, this.isMatchCase(), this.isWholeWord(), false);
//            return matchText != TextUtil.MatchText.NOT_FOUND;
//        }
//        // 部分节点不参与过滤
//        if (item instanceof ShellOceanbaseRootTreeItem
//                || item instanceof ShellDBViewsTreeItem<ShellOceanbaseClient>
//                || item instanceof ShellOceanbaseEventsTreeItem
//                || item instanceof ShellDBTablesTreeItem<ShellOceanbaseClient>
//                || item instanceof ShellOceanbaseQueriesTreeItem
//                || item instanceof ShellOceanbaseDatabaseTreeItem
//                || item instanceof ShellDBFunctionsTreeItem<ShellOceanbaseClient>
//                || item instanceof ShellDBProceduresTreeItem<ShellOceanbaseClient>) {
//            return true;
//        }
//        // 键节点
//        if (item instanceof ShellOceanbaseTreeItem<?> treeItem) {
//            RichTreeItemValue value = treeItem.getValue();
//            String name = value.name();
//            TextUtil.MatchText matchText = TextUtil.findText(name, this.getKw(), null, this.isMatchCase(), this.isWholeWord(), false);
//            return matchText != TextUtil.MatchText.NOT_FOUND;
//        }
//        return true;
//    }
//}
