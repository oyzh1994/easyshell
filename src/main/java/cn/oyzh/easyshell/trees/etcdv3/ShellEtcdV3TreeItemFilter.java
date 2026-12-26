package cn.oyzh.easyshell.trees.etcdv3;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.common.util.TextUtil;
import cn.oyzh.easyshell.trees.etcdv3.keys.ShellEtcdV3KeysTreeItem;
import cn.oyzh.easyshell.trees.etcdv3.query.ShellEtcdV3QueriesTreeItem;
import cn.oyzh.easyshell.trees.etcdv3.server.ShellEtcdV3ServerTreeItem;
import cn.oyzh.easyshell.trees.etcdv3.terminal.ShellEtcdV3TerminalTreeItem;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeItem;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeItemFilter;

/**
 * etcdv3树节点过滤器
 *
 * @author oyzh
 * @since 2026-12-24
 */
public class ShellEtcdV3TreeItemFilter extends RichTreeItemFilter {

    @Override
    public boolean test(RichTreeItem<?> item) {
        if (item instanceof ShellEtcdV3TreeItem<?> treeItem) {
            // 根节点与分类节点直接展示
            if (treeItem.isRootItem()
                    || treeItem instanceof ShellEtcdV3KeysTreeItem
                    || treeItem instanceof ShellEtcdV3QueriesTreeItem
                    || treeItem instanceof ShellEtcdV3TerminalTreeItem
                    || treeItem instanceof ShellEtcdV3ServerTreeItem) {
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