package cn.oyzh.easyshell.trees.db;

import cn.oyzh.common.util.TextUtil;
import cn.oyzh.easyshell.internal.ShellBaseClient;
import cn.oyzh.easyshell.trees.index.ShellIndexTreeItem;
import cn.oyzh.easyshell.trees.index.ShellIndexesTreeItem;
import cn.oyzh.easyshell.trees.trigger.ShellTriggerTreeItem;
import cn.oyzh.easyshell.trees.trigger.ShellTriggersTreeItem;
import cn.oyzh.easyshell.trees.type.ShellTypeTreeItem;
import cn.oyzh.easyshell.trees.type.ShellTypesTreeItem;
import cn.oyzh.fx.db.DBClient;
import cn.oyzh.fx.gui.tree.view.RichTreeItem;
import cn.oyzh.fx.gui.tree.view.RichTreeItemFilter;

/**
 * 数据库树节点过滤器
 * <p>
 * 统一根节点、作用域、分组不参与过滤，索引/触发器/类型与普通对象按名称匹配的规则。
 *
 * @param <C> 客户端类型
 * @author oyzh
 * @since 2026-12-02
 */
public class DBTreeItemFilter<C extends ShellBaseClient & DBClient> extends RichTreeItemFilter {

    @Override
    public boolean test(RichTreeItem<?> item) {
        // 公共类型节点
        if (item instanceof ShellTypesTreeItem) {
            return true;
        }
        if (item instanceof ShellTypeTreeItem typeItem) {
            return this.matches(typeItem.getValue().name());
        }
        // 公共触发器节点
        if (item instanceof ShellTriggersTreeItem) {
            return true;
        }
        if (item instanceof ShellTriggerTreeItem triggerItem) {
            return this.matches(triggerItem.getValue().name());
        }
        // 公共索引节点
        if (item instanceof ShellIndexesTreeItem) {
            return true;
        }
        if (item instanceof ShellIndexTreeItem indexItem) {
            return this.matches(indexItem.getValue().name());
        }
        // 骨架节点不参与过滤
        if (item instanceof DBRootTreeItem<?, ?, ?>
                || item instanceof DBScopeTreeItem<?, ?, ?, ?>
                || item instanceof DBObjectGroupTreeItem<?, ?, ?, ?>
                || item instanceof DBQueryGroupTreeItem<?, ?>) {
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
