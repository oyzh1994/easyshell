package cn.oyzh.easyshell.trees.memcached;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.common.util.TextUtil;
import cn.oyzh.easyshell.trees.memcached.keys.ShellMemcachedKeysTreeItem;
import cn.oyzh.easyshell.trees.memcached.query.ShellMemcachedQueriesTreeItem;
import cn.oyzh.easyshell.trees.memcached.server.ShellMemcachedServerTreeItem;
import cn.oyzh.easyshell.trees.memcached.terminal.ShellMemcachedTerminalTreeItem;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeItem;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeItemFilter;

/**
 * memcached树节点过滤器
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellMemcachedTreeItemFilter extends RichTreeItemFilter {

    @Override
    public boolean test(RichTreeItem<?> item) {
        if (item instanceof ShellMemcachedTreeItem<?> treeItem) {
            // 根节点与分类节点直接展示
            if (treeItem.isRootItem()
                    || treeItem instanceof ShellMemcachedKeysTreeItem
                    || treeItem instanceof ShellMemcachedQueriesTreeItem
                    || treeItem instanceof ShellMemcachedTerminalTreeItem
                    || treeItem instanceof ShellMemcachedServerTreeItem) {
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
