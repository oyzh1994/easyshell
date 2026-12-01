package cn.oyzh.easyshell.trees.db;

import cn.oyzh.easyshell.db.type.ShellTypeTarget;
import cn.oyzh.easyshell.internal.ShellBaseClient;
import cn.oyzh.fx.db.DBClient;
import cn.oyzh.easyshell.trees.type.ShellTypesTreeItem;
import cn.oyzh.fx.db.DBName;
import cn.oyzh.fx.db.DBTypeDefinition;
import cn.oyzh.fx.gui.tree.view.RichTreeItemValue;
import cn.oyzh.fx.gui.tree.view.RichTreeView;

import java.util.List;

/**
 * 支持类型的作用域节点
 * <p>
 * 在 {@link DBScopeTreeItem} 基础上统一类型目标能力，
 * 方言只需提供 {@link ShellTypeTarget#newType()}。
 *
 * @param <V> 节点值类型
 * @param <T> 作用域对象类型
 * @param <C> 客户端类型
 * @param <R> 父节点类型
 * @author oyzh
 * @since 2026-12-02
 */
public abstract class DBTypeScopeTreeItem<V extends RichTreeItemValue, T extends DBName, C extends ShellBaseClient & DBClient, R extends DBTreeItem<?, C>>
        extends DBScopeTreeItem<V, T, C, R> implements ShellTypeTarget {

    /**
     * 构造支持类型的作用域节点
     *
     * @param treeView 树视图
     * @param value    作用域对象
     */
    protected DBTypeScopeTreeItem(RichTreeView treeView, T value) {
        super(treeView, value);
    }

    @Override
    public String typeScope() {
        return this.scopeName();
    }

    @Override
    public List<? extends DBTypeDefinition> selectTypes() {
        return this.client().selectSchemaTypes(this.typeScope());
    }

    @Override
    public String selectTypeDefinition(String typeName) {
        return this.client().selectTypeDefinition(this.typeScope(), typeName);
    }

    @Override
    public void executeTypeSql(List<String> sqlList) {
        this.client().executeTypeSql(this.typeScope(), sqlList);
    }

    @Override
    public boolean existType(String typeName) {
        return this.client().existType(this.typeScope(), typeName);
    }

    @Override
    public void dropType(String typeName, String objectType) {
        this.client().dropType(this.typeScope(), typeName, objectType);
    }

    @Override
    public void reloadTypes() {
        ShellTypesTreeItem typeChild = this.getTypeListChild();
        if (typeChild == null) {
            return;
        }
        if (typeChild.isLoaded()) {
            typeChild.reloadChild();
        } else {
            typeChild.refresh();
        }
    }

    /**
     * 获取类型（自定义类型）子节点
     *
     * @return 类型子节点
     */
    public ShellTypesTreeItem getTypeListChild() {
        return this.child(ShellTypesTreeItem.class);
    }
}
