package cn.oyzh.easyshell.trees.resp;

import cn.oyzh.common.util.TextUtil;
import cn.oyzh.easyshell.trees.resp.key.ShellRespHashKeyTreeItem;
import cn.oyzh.easyshell.trees.resp.key.ShellRespKeyTreeItem;
import cn.oyzh.easyshell.trees.resp.key.ShellRespListKeyTreeItem;
import cn.oyzh.easyshell.trees.resp.key.ShellRespSetKeyTreeItem;
import cn.oyzh.easyshell.trees.resp.key.ShellRespStreamKeyTreeItem;
import cn.oyzh.easyshell.trees.resp.key.ShellRespStringKeyTreeItem;
import cn.oyzh.easyshell.trees.resp.key.ShellRespZSetKeyTreeItem;
import cn.oyzh.easyshell.trees.resp.key.ShellRespVectorKeyTreeItem;
import cn.oyzh.easyshell.trees.resp.query.ShellRespQueryTreeItem;
import cn.oyzh.easyshell.trees.resp.root.ShellRespRootTreeItem;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeItem;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeItemFilter;

/**
 * redis树节点过滤器
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellRespTreeItemFilter extends RichTreeItemFilter {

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
        if (item instanceof ShellRespRootTreeItem) {
            return true;
        }
        // 键节点
        if (item instanceof ShellRespKeyTreeItem treeItem) {
            // 仅收藏
            if (1 == this.type && !treeItem.isCollect()) {
                return false;
            }
            // string
            if (2 == this.type && !(treeItem instanceof ShellRespStringKeyTreeItem)) {
                return false;
            }
            // list
            if (3 == this.type && !(treeItem instanceof ShellRespListKeyTreeItem)) {
                return false;
            }
            // set
            if (4 == this.type && !(treeItem instanceof ShellRespSetKeyTreeItem)) {
                return false;
            }
            // zset
            if (5 == this.type && !(treeItem instanceof ShellRespZSetKeyTreeItem)) {
                return false;
            }
            // hash
            if (6 == this.type && !(treeItem instanceof ShellRespHashKeyTreeItem)) {
                return false;
            }
            // stream
            if (7 == this.type && !(treeItem instanceof ShellRespStreamKeyTreeItem)) {
                return false;
            }
            // vector
            if (8 == this.type && !(treeItem instanceof ShellRespVectorKeyTreeItem)) {
                return false;
            }
            String key = treeItem.key();
            TextUtil.MatchText matchText = TextUtil.findText(key, this.getKw(), null, this.isMatchCase(), this.isWholeWord(), false);
            return matchText != TextUtil.MatchText.NOT_FOUND;
        }
        // 查询节点
        if (item instanceof ShellRespQueryTreeItem queryItem) {
            String name = queryItem.queryName();
            TextUtil.MatchText matchText = TextUtil.findText(name, this.getKw(), null, this.isMatchCase(), this.isWholeWord(), false);
            return matchText != TextUtil.MatchText.NOT_FOUND;
        }
        return true;
    }
}
