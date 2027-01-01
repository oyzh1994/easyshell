package cn.oyzh.easyshell.trees.garnet;

import cn.oyzh.common.util.TextUtil;
import cn.oyzh.easyshell.trees.garnet.key.ShellGarnetHashKeyTreeItem;
import cn.oyzh.easyshell.trees.garnet.key.ShellGarnetKeyTreeItem;
import cn.oyzh.easyshell.trees.garnet.key.ShellGarnetListKeyTreeItem;
import cn.oyzh.easyshell.trees.garnet.key.ShellGarnetSetKeyTreeItem;
import cn.oyzh.easyshell.trees.garnet.key.ShellGarnetStreamKeyTreeItem;
import cn.oyzh.easyshell.trees.garnet.key.ShellGarnetStringKeyTreeItem;
import cn.oyzh.easyshell.trees.garnet.key.ShellGarnetZSetKeyTreeItem;
import cn.oyzh.easyshell.trees.garnet.query.ShellGarnetQueryTreeItem;
import cn.oyzh.easyshell.trees.garnet.root.ShellGarnetRootTreeItem;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeItem;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeItemFilter;

/**
 * redis树节点过滤器
 *
 * @author oyzh
 * @since 2027-01-02
 */
public class ShellGarnetTreeItemFilter extends RichTreeItemFilter {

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
        if (item instanceof ShellGarnetRootTreeItem) {
            return true;
        }
        // 键节点
        if (item instanceof ShellGarnetKeyTreeItem treeItem) {
            // 仅收藏
            if (1 == this.type && !treeItem.isCollect()) {
                return false;
            }
            // string
            if (2 == this.type && !(treeItem instanceof ShellGarnetStringKeyTreeItem)) {
                return false;
            }
            // list
            if (3 == this.type && !(treeItem instanceof ShellGarnetListKeyTreeItem)) {
                return false;
            }
            // set
            if (4 == this.type && !(treeItem instanceof ShellGarnetSetKeyTreeItem)) {
                return false;
            }
            // zset
            if (5 == this.type && !(treeItem instanceof ShellGarnetZSetKeyTreeItem)) {
                return false;
            }
            // hash
            if (6 == this.type && !(treeItem instanceof ShellGarnetHashKeyTreeItem)) {
                return false;
            }
            // stream
            if (7 == this.type && !(treeItem instanceof ShellGarnetStreamKeyTreeItem)) {
                return false;
            }
            String key = treeItem.key();
            TextUtil.MatchText matchText = TextUtil.findText(key, this.getKw(), null, this.isMatchCase(), this.isWholeWord(), false);
            return matchText != TextUtil.MatchText.NOT_FOUND;
        }
        // 查询节点
        if (item instanceof ShellGarnetQueryTreeItem queryItem) {
            String name = queryItem.queryName();
            TextUtil.MatchText matchText = TextUtil.findText(name, this.getKw(), null, this.isMatchCase(), this.isWholeWord(), false);
            return matchText != TextUtil.MatchText.NOT_FOUND;
        }
        return true;
    }
}
