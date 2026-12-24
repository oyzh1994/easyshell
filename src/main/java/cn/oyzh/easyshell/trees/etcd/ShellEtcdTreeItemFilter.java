package cn.oyzh.easyshell.trees.etcd;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.common.util.TextUtil;
import cn.oyzh.easyshell.trees.etcd.keys.ShellEtcdKeysTreeItem;
import cn.oyzh.easyshell.trees.etcd.query.ShellEtcdQueriesTreeItem;
import cn.oyzh.easyshell.trees.etcd.server.ShellEtcdServerTreeItem;
import cn.oyzh.easyshell.trees.etcd.terminal.ShellEtcdTerminalTreeItem;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeItem;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeItemFilter;

/**
 * etcd树节点过滤器
 *
 * @author oyzh
 * @since 2026-12-24
 */
public class ShellEtcdTreeItemFilter extends RichTreeItemFilter {

    @Override
    public boolean test(RichTreeItem<?> item) {
        if (item instanceof ShellEtcdTreeItem<?> treeItem) {
            // 根节点与分类节点直接展示
            if (treeItem.isRootItem()
                    || treeItem instanceof ShellEtcdKeysTreeItem
                    || treeItem instanceof ShellEtcdQueriesTreeItem
                    || treeItem instanceof ShellEtcdTerminalTreeItem
                    || treeItem instanceof ShellEtcdServerTreeItem) {
                return true;
            }
            String kw = this.getKw();
            if (StringUtil.isEmpty(kw)) {
                return true;
            }
            String text = treeItem.filterText();
            TextUtil.MatchText matchText = TextUtil.findText(text, kw, null, this.isMatchCase(), this.isWholeWord(), false);
            return matchText != TextUtil.MatchText.NOT_FOUND;
        }
        return true;
    }
}