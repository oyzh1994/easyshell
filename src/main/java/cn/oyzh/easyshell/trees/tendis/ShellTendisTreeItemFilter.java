package cn.oyzh.easyshell.trees.tendis;

import cn.oyzh.common.util.TextUtil;
import cn.oyzh.easyshell.trees.tendis.key.ShellTendisHashKeyTreeItem;
import cn.oyzh.easyshell.trees.tendis.key.ShellTendisKeyTreeItem;
import cn.oyzh.easyshell.trees.tendis.key.ShellTendisListKeyTreeItem;
import cn.oyzh.easyshell.trees.tendis.key.ShellTendisSetKeyTreeItem;
import cn.oyzh.easyshell.trees.tendis.key.ShellTendisStreamKeyTreeItem;
import cn.oyzh.easyshell.trees.tendis.key.ShellTendisStringKeyTreeItem;
import cn.oyzh.easyshell.trees.tendis.key.ShellTendisZSetKeyTreeItem;
import cn.oyzh.easyshell.trees.tendis.query.ShellTendisQueryTreeItem;
import cn.oyzh.easyshell.trees.tendis.root.ShellTendisRootTreeItem;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeItem;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeItemFilter;

/**
 * redis树节点过滤器
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellTendisTreeItemFilter extends RichTreeItemFilter {

    /**
     * 0. 所有键
     * 1. 收藏键
     * 2. string
     * 3. list
     * 4. set
     * 5. zset
     * 6. hash
     * 7. stream
     */
    private byte type;

    /**
     * 获取类型
     *
     * @return 类型
     */
    public byte getType() {
        return type;
    }

    /**
     * 设置类型
     *
     * @param type 类型
     */
    public void setType(byte type) {
        this.type = type;
    }

    @Override
    public boolean test(RichTreeItem<?> item) {
        // 根节点不参与过滤
        if (item instanceof ShellTendisRootTreeItem) {
            return true;
        }
        // 键节点
        if (item instanceof ShellTendisKeyTreeItem treeItem) {
            // 仅收藏
            if (1 == this.type && !treeItem.isCollect()) {
                return false;
            }
            // string
            if (2 == this.type && !(treeItem instanceof ShellTendisStringKeyTreeItem)) {
                return false;
            }
            // list
            if (3 == this.type && !(treeItem instanceof ShellTendisListKeyTreeItem)) {
                return false;
            }
            // set
            if (4 == this.type && !(treeItem instanceof ShellTendisSetKeyTreeItem)) {
                return false;
            }
            // zset
            if (5 == this.type && !(treeItem instanceof ShellTendisZSetKeyTreeItem)) {
                return false;
            }
            // hash
            if (6 == this.type && !(treeItem instanceof ShellTendisHashKeyTreeItem)) {
                return false;
            }
            // stream
            if (7 == this.type && !(treeItem instanceof ShellTendisStreamKeyTreeItem)) {
                return false;
            }
            String key = treeItem.key();
            TextUtil.MatchText matchText = TextUtil.findText(key, this.getKw(), null, this.isMatchCase(), this.isWholeWord(), false);
            return matchText != TextUtil.MatchText.NOT_FOUND;
        }
        // 查询节点
        if (item instanceof ShellTendisQueryTreeItem queryItem) {
            String name = queryItem.queryName();
            TextUtil.MatchText matchText = TextUtil.findText(name, this.getKw(), null, this.isMatchCase(), this.isWholeWord(), false);
            return matchText != TextUtil.MatchText.NOT_FOUND;
        }
        return true;
    }
}
