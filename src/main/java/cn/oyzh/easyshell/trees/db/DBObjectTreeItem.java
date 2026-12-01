package cn.oyzh.easyshell.trees.db;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.internal.ShellBaseClient;
import cn.oyzh.fx.db.DBClient;
import cn.oyzh.fx.db.DBName;
import cn.oyzh.fx.db.object.DBNameObject;
import cn.oyzh.fx.gui.tree.view.RichTreeItem;
import cn.oyzh.fx.gui.tree.view.RichTreeItemValue;
import cn.oyzh.fx.gui.tree.view.RichTreeView;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.i18n.I18nHelper;
import javafx.scene.control.MenuItem;
import javafx.scene.control.TreeItem;

import java.util.List;
import java.util.Objects;

/**
 * 数据库树对象节点
 * <p>
 * 统一对象节点的菜单、刷新、重命名、删除与双击行为，方言只需提供实际操作。
 *
 * @param <V> 节点值类型
 * @param <T> 对象类型
 * @param <C> 客户端类型
 * @param <P> 父节点类型
 * @author oyzh
 * @since 2026-12-02
 */
public abstract class DBObjectTreeItem<V extends RichTreeItemValue, T extends DBName, C extends ShellBaseClient & DBClient, P extends DBObjectGroupTreeItem<?, T, C, ?>>
        extends DBTreeItem<V, C> implements DBObjectActions {

    /**
     * 对象
     */
    private final T value;

    /**
     * 构造对象节点
     *
     * @param treeView 树视图
     * @param value    对象
     */
    protected DBObjectTreeItem(RichTreeView treeView, T value) {
        super(treeView);
        this.value = value;
    }

    /**
     * 获取对象
     *
     * @return 对象
     */
    public T value() {
        return this.value;
    }

    @SuppressWarnings("unchecked")
    @Override
    public P parent() {
        return (P) this.getParent();
    }

    /**
     * 获取对象类型
     *
     * @return 对象类型
     */
    protected abstract DBObjectKind kind();

    /**
     * 获取对象名称
     *
     * @return 对象名称
     */
    public String objectName() {
        return this.value == null ? null : this.value.getName();
    }

    @Override
    public List<MenuItem> getMenuItems() {
        List<MenuItem> items = DBObjectMenuSupport.create(this.kind(), this);
        this.appendMenuItems(items);
        return items;
    }

    /**
     * 追加方言菜单
     *
     * @param items 菜单列表
     */
    protected void appendMenuItems(List<MenuItem> items) {
    }

    @Override
    public void delete() {
        try {
            if (!MessageBox.confirm(this.confirmDeleteMessage(), this.getWindow())) {
                return;
            }
            this.dropObject();
            this.onDropped();
            super.remove();
        } catch (Exception ex) {
            MessageBox.exception(ex, this.getWindow());
        }
    }

    /**
     * 删除确认文案
     *
     * @return 确认文案
     */
    protected abstract String confirmDeleteMessage();

    /**
     * 执行删除
     */
    protected abstract void dropObject();

    /**
     * 删除后回调
     */
    protected void onDropped() {
    }

    @Override
    public void rename() {
        try {
            String name = MessageBox.prompt(I18nHelper.pleaseInputName(), this.objectName(), this.getWindow());
            // 名称为null或者跟当前名称相同，则忽略
            if (name == null || Objects.equals(name, this.objectName())) {
                return;
            }
            // 检查名称
            if (StringUtil.isBlank(name)) {
                MessageBox.warn(I18nHelper.pleaseInputContent(), this.getWindow());
                return;
            }
            String oldName = this.objectName();
            this.renameObject(oldName, name);
            this.setObjectName(name);
            this.refresh();
            this.onRenamed(oldName, name);
        } catch (Exception ex) {
            MessageBox.exception(ex, this.getWindow());
        }
    }

    /**
     * 设置对象名称
     * <p>
     * 默认写入名称公共模型；少数对象（如事件）仍使用独立名称字段，可覆盖此方法。
     *
     * @param name 新名称
     */
    protected void setObjectName(String name) {
        if (this.value instanceof DBNameObject object) {
            object.setName(name);
        }
    }

    /**
     * 执行重命名
     *
     * @param oldName 原名称
     * @param newName 新名称
     */
    protected abstract void renameObject(String oldName, String newName);

    /**
     * 重命名后回调
     *
     * @param oldName 原名称
     * @param newName 新名称
     */
    protected void onRenamed(String oldName, String newName) {
    }

    @Override
    public void onPrimaryDoubleClick() {
        this.open();
    }

    @Override
    public void reloadChild() {
        this.clearChild();
        this.setLoaded(false);
        this.loadChild();
    }

    /**
     * 节点是否可见
     *
     * @return 结果
     */
    @Override
    public boolean itemVisible() {
        return this.isVisible();
    }
}
