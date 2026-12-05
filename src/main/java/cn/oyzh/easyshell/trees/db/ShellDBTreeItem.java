package cn.oyzh.easyshell.trees.db;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.internal.ShellBaseClient;
import cn.oyzh.fx.db.DBClient;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.gui.tree.view.RichTreeItem;
import cn.oyzh.fx.gui.tree.view.RichTreeItemValue;
import cn.oyzh.fx.gui.tree.view.RichTreeView;
import javafx.scene.control.TreeItem;

import java.util.function.Function;

// 旧实现（按具体基类逐层判定）依赖以下 import，随实现一并注释保留待清理：
// import cn.oyzh.easyshell.trees.db.scope.ShellDBDatabaseTreeItem;
// import cn.oyzh.easyshell.trees.db.scope.ShellDBSchemaTreeItem;

/**
 * 数据库树节点基类
 * <p>
 * 统一客户端、连接信息、方言与作用域的获取方式，替代各数据库重复的
 * {@code ShellXxxTreeItem} 强转代码。
 *
 * @param <V> 节点值类型
 * @param <C> 客户端类型
 * @author oyzh
 * @since 2026-12-02
 */
public abstract class ShellDBTreeItem<V extends RichTreeItemValue, C extends ShellBaseClient & DBClient> extends RichTreeItem<V> {

    /**
     * 构造数据库树节点
     *
     * @param treeView 树视图
     */
    protected ShellDBTreeItem(RichTreeView treeView) {
        super(treeView);
    }

    @Override
    @SuppressWarnings("unchecked")
    public ShellDBTreeView<C> getTreeView() {
        return (ShellDBTreeView<C>) super.getTreeView();
    }

    /**
     * 获取数据库客户端
     *
     * @return 客户端
     */
    public C client() {
        ShellDBTreeView<C> treeView = this.getTreeView();
        return treeView == null ? null : treeView.getClient();
    }

    /**
     * 获取连接信息
     *
     * @return 连接信息
     */
    public ShellConnect connect() {
        C client = this.client();
        return client == null ? null : client.getShellConnect();
    }

    // 旧实现：与 connect() 完全等价（仅别名），已统一为基类 connect()，原文注释保留待清理
//    /**
//     * 获取连接信息
//     *
//     * @return 连接信息
//     */
//    public ShellConnect info() {
//        return this.connect();
//    }

    /**
     * 获取连接名称
     *
     * @return 连接名称
     */
    public String connectName() {
        C client = this.client();
        return client == null ? null : client.connectName();
    }

    // 旧实现：与 connectName() 完全等价（仅别名），已统一为基类 connectName()，原文注释保留待清理
//    /**
//     * 获取连接名称
//     *
//     * @return 连接名称
//     */
//    public String infoName() {
//        return this.connectName();
//    }

    /**
     * 获取数据库方言
     *
     * @return 数据库方言
     */
    public DBDialect dialect() {
        C client = this.client();
        return client == null ? null : client.dialect();
    }

    @Override
    public boolean itemVisible() {
        return this.isVisible();
    }

    /**
     * 获取所属作用域名称（数据库名称或模式名称）
     * <p>
     * 沿父节点链查找最近的 {@link ShellDBScopeItem}；自身即作用域节点时由子类覆写自报名称，
     * 此处跳过以避免递归调用。
     *
     * @return 作用域名称，未找到时返回null
     */
    public String scopeName() {
        return this.scopeValue(ShellDBScopeItem::scopeName);
    }

    /**
     * 获取所属库名称
     * <p>
     * 没有独立数据库节点的方言（如 H2、SQLite）由根节点自报库名；模式节点自身没有库维度，
     * 会继续向上找到库节点或根节点。
     *
     * @return 库名称，未找到时返回null
     */
    public String dbName() {
        return this.scopeValue(ShellDBScopeItem::dbName);
    }

    /**
     * 获取所属模式名称
     * <p>
     * 没有独立模式节点的方言返回null，调用方按库维度处理。
     *
     * @return 模式名称，未找到时返回null
     */
    public String schema() {
        return this.scopeValue(ShellDBScopeItem::schema);
    }

    /**
     * 沿父节点链查找作用域维度
     *
     * @param getter 维度取值函数
     * @return 维度值，未找到时返回null
     */
    private String scopeValue(Function<ShellDBScopeItem, String> getter) {
        TreeItem<?> item = this.getParent();
        while (item != null) {
            if (item instanceof ShellDBScopeItem owner) {
                String value = getter.apply(owner);
                if (value != null) {
                    return value;
                }
            }
            item = item.getParent();
        }
        return null;
    }

    // 旧实现：三个方法各自沿父链按具体基类（ShellDBDatabaseTreeItem / ShellDBSchemaTreeItem）
    // 与标记接口分别判定，已由上面的 scopeValue 统一，原文注释保留待清理
//    public String scopeName() {
//        RichTreeItem<?> item = this;
//        while (item != null) {
//            // 自身即作用域节点时由子类覆写提供名称，此处跳过以避免递归调用
//            if (item != this && item instanceof ShellDBScopeItem owner) {
//                String scope = owner.scopeName();
//                if (scope != null) {
//                    return scope;
//                }
//            }
//            TreeItem<?> parent = item.getParent();
//            item = parent instanceof RichTreeItem<?> value ? value : null;
//        }
//        return null;
//    }
//
//    public String dbName() {
//        //        return this.scopeName();
//        RichTreeItem<?> item = this;
//        while (item != null) {
//            // 自身即作用域节点时由子类覆写提供名称，此处跳过以避免递归调用
//            if (item != this && item instanceof ShellDBDatabaseTreeItem<?, ?, ?, ?> owner) {
//                String scope = owner.scopeName();
//                if (scope != null) {
//                    return scope;
//                }
//            }
//            // 无独立数据库节点时（如 H2 单库多模式）由标记接口提供库名称
//            if (item != this && item instanceof ShellDBDatabaseScopeItem owner) {
//                String scope = owner.databaseName();
//                if (scope != null) {
//                    return scope;
//                }
//            }
//            TreeItem<?> parent = item.getParent();
//            item = parent instanceof RichTreeItem<?> value ? value : null;
//        }
//        return null;
//    }
//
//    public String schema() {
//        //        return this.scopeName();
//        RichTreeItem<?> item = this;
//        while (item != null) {
//            // 自身即作用域节点时由子类覆写提供名称，此处跳过以避免递归调用
//            if (item != this && item instanceof ShellDBSchemaTreeItem<?, ?, ?, ?> owner) {
//                String scope = owner.scopeName();
//                if (scope != null) {
//                    return scope;
//                }
//            }
//            TreeItem<?> parent = item.getParent();
//            item = parent instanceof RichTreeItem<?> value ? value : null;
//        }
//        return null;
//    }

    /**
     * 查找指定类型的子节点
     *
     * @param type 子节点类型
     * @param <T>  子节点类型
     * @return 子节点，未找到时返回null
     */
    @SuppressWarnings("unchecked")
    public <T> T child(Class<T> type) {
        for (RichTreeItem<?> item : this.richChildren()) {
            if (type.isInstance(item)) {
                return (T) item;
            }
        }
        return null;
    }

    /**
     * 获取所属作用域节点
     *
     * @param <S> 作用域节点类型
     * @return 作用域节点
     */
    @SuppressWarnings("unchecked")
    public <S extends ShellDBTreeItem<?, C>> S scopeItem() {
        TreeItem<?> item = this.getParent();
        while (item != null) {
            if (item instanceof ShellDBScopeItem) {
                return (S) item;
            }
            item = item.getParent();
        }
        return null;
    }
}
