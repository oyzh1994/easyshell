// 已停用：本过滤器已由公共 ShellDBTreeItemFilter 取代，
// 原实现整体保留为注释，仅作历史参考，不再参与编译。
//package cn.oyzh.easyshell.trees.oracle;
//
//import cn.oyzh.common.util.TextUtil;
//import cn.oyzh.easyshell.trees.db.object.ShellDBIndexTreeItem;
//import cn.oyzh.easyshell.trees.db.group.ShellDBIndexesTreeItem;
//import cn.oyzh.easyshell.trees.db.object.ShellDBTriggerTreeItem;
//import cn.oyzh.easyshell.trees.db.group.ShellDBTriggersTreeItem;
//import cn.oyzh.easyshell.trees.db.object.ShellDBTypeTreeItem;
//import cn.oyzh.easyshell.trees.db.group.ShellDBTypesTreeItem;
//import cn.oyzh.easyshell.trees.db.group.ShellDBFunctionsTreeItem;
//import cn.oyzh.easyshell.trees.db.group.ShellDBProceduresTreeItem;
//import cn.oyzh.easyshell.trees.oracle.query.ShellOracleQueriesTreeItem;
//import cn.oyzh.easyshell.trees.oracle.root.ShellOracleRootTreeItem;
//import cn.oyzh.easyshell.trees.oracle.schema.ShellOracleSchemaTreeItem;
//import cn.oyzh.easyshell.trees.db.group.ShellDBTablesTreeItem;
//import cn.oyzh.easyshell.trees.db.group.ShellDBViewsTreeItem;
//import cn.oyzh.fx.plus.view.tree.gui.RichTreeItem;
//import cn.oyzh.fx.plus.view.tree.gui.RichTreeItemFilter;
//import cn.oyzh.fx.plus.view.tree.gui.RichTreeItemValue;
//
///**
// * Oracle数据库树节点过滤器
// *
// * @author oyzh
// * @since 2026-09-02
// */
//public class ShellOracleTreeItemFilter extends RichTreeItemFilter {
//
//    @Override
//    public boolean test(RichTreeItem<?> item) {
//        // 公共自定义类型节点
//        if (item instanceof ShellDBTypesTreeItem) {
//            return true;
//        }
//        if (item instanceof ShellDBTypeTreeItem typeItem) {
//            String name = typeItem.getValue().name();
//            TextUtil.MatchText matchText = TextUtil.findText(name, this.getKw(), null, this.isMatchCase(), this.isWholeWord(), false);
//            return matchText != TextUtil.MatchText.NOT_FOUND;
//        }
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
//        if (item instanceof ShellOracleRootTreeItem
//                || item instanceof ShellDBViewsTreeItem<ShellOracleClient>
//                || item instanceof ShellDBTablesTreeItem<ShellOracleClient>
//                || item instanceof ShellOracleQueriesTreeItem
//                || item instanceof ShellOracleSchemaTreeItem
//                || item instanceof ShellDBFunctionsTreeItem<ShellOracleClient>
//                || item instanceof ShellDBProceduresTreeItem<ShellOracleClient>) {
//            return true;
//        }
//        // 键节点
//        if (item instanceof ShellOracleTreeItem<?> treeItem) {
//            RichTreeItemValue value = treeItem.getValue();
//            String name = value.name();
//            TextUtil.MatchText matchText = TextUtil.findText(name, this.getKw(), null, this.isMatchCase(), this.isWholeWord(), false);
//            return matchText != TextUtil.MatchText.NOT_FOUND;
//        }
//        return true;
//    }
//}
