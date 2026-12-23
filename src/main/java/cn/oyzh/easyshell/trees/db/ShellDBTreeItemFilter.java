package cn.oyzh.easyshell.trees.db;

import cn.oyzh.common.util.TextUtil;
import cn.oyzh.easyshell.internal.ShellBaseClient;
import cn.oyzh.easyshell.trees.db.object.ShellDBIndexTreeItem;
import cn.oyzh.easyshell.trees.db.object.ShellDBTableSubGroupTreeItem;
import cn.oyzh.easyshell.trees.db.object.ShellDBTableSubObjectTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBIndexesTreeItem;
import cn.oyzh.easyshell.trees.db.object.ShellDBTriggerTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBTriggersTreeItem;
import cn.oyzh.easyshell.trees.db.object.ShellDBTypeTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBTypesTreeItem;
import cn.oyzh.fx.db.DBClient;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeItem;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeItemFilter;

/**
 * 数据库树节点过滤器
 * <p>
 * 统一根节点、作用域、分组不参与过滤，索引/触发器/类型与普通对象按名称匹配的规则。
 *
 * @param <C> 客户端类型
 * @author oyzh
 * @since 2026-12-02
 */
public class ShellDBTreeItemFilter<C extends ShellBaseClient & DBClient> extends RichTreeItemFilter {

    @Override
    public boolean test(RichTreeItem<?> item) {
        // 公共类型节点
        if (item instanceof ShellDBTypesTreeItem) {
            return true;
        }
        if (item instanceof ShellDBTypeTreeItem typeItem) {
            return this.matches(typeItem.getValue().name());
        }
        // 公共触发器节点
        if (item instanceof ShellDBTriggersTreeItem) {
            return true;
        }
        if (item instanceof ShellDBTriggerTreeItem triggerItem) {
            return this.matches(triggerItem.getValue().name());
        }
        // 公共索引节点
        if (item instanceof ShellDBIndexesTreeItem) {
            return true;
        }
        if (item instanceof ShellDBIndexTreeItem indexItem) {
            return this.matches(indexItem.getValue().name());
        }
        // 骨架节点不参与过滤
        if (item instanceof ShellDBScopeItem || item instanceof ShellDBGroupItem) {
            return true;
        }
        // 表节点下的子对象分组与叶子随表节点一起展示，不单独参与过滤
        if (item instanceof ShellDBTableSubGroupTreeItem || item instanceof ShellDBTableSubObjectTreeItem) {
            return true;
        }
        // 普通对象节点
        if (item.getValue() != null) {
            return this.matches(item.getValue().name());
        }
        return true;
    }

    /**
     * 名称是否匹配关键字
     *
     * @param name 名称
     * @return 结果
     */
    protected boolean matches(String name) {
        TextUtil.MatchText matchText = TextUtil.findText(name, this.getKw(), null, this.isMatchCase(), this.isWholeWord(), false);
        return matchText != TextUtil.MatchText.NOT_FOUND;
    }
}
