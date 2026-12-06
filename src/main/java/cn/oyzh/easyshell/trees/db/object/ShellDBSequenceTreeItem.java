package cn.oyzh.easyshell.trees.db.object;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db.info.ShellInfoSequence;
import cn.oyzh.easyshell.db.info.ShellInfoViewFactory;
import cn.oyzh.easyshell.event.db.sequence.ShellDBSequenceEventUtil;
import cn.oyzh.easyshell.internal.ShellBaseClient;
import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.easyshell.trees.db.scope.ShellDBSchemaTarget;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.db.DBClient;
import cn.oyzh.fx.db.DBSequence;
import cn.oyzh.fx.db.object.DBNameObject;
import cn.oyzh.fx.gui.menu.MenuItemHelper;
import cn.oyzh.fx.gui.tree.view.RichTreeItemValue;
import cn.oyzh.fx.gui.tree.view.RichTreeView;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.i18n.I18nHelper;
import javafx.scene.control.MenuItem;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import cn.oyzh.fx.plus.window.StageManager;

/**
 * 数据库序列节点
 * <p>
 * 序列节点的设计、克隆与信息入口在此独立实现，不与其它对象共用父类，
 * 方言只需提供实际操作。
 *
 * @param <V> 节点值类型
 * @param <T> 序列对象类型
 * @param <C> 客户端类型
 * @param <P> 父节点类型
 * @author oyzh
 * @since 2026-12-02
 */
public abstract class ShellDBSequenceTreeItem<V extends RichTreeItemValue, T extends DBSequence, C extends ShellBaseClient & DBClient, P extends ShellDBTreeItem<?, C>>
        extends ShellDBTreeItem<V, C> {

    /**
     * 序列对象
     */
    private final T value;

    /**
     * 构造序列节点
     *
     * @param treeView 树视图
     * @param value    序列对象
     */
    protected ShellDBSequenceTreeItem(RichTreeView treeView, T value) {
        super(treeView);
        this.value = value;
    }

    /**
     * 获取序列对象
     *
     * @return 序列对象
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
     * 获取序列名称
     *
     * @return 序列名称
     */
    public String objectName() {
        return this.value == null ? null : this.value.getName();
    }

    /**
     * 获取序列名称
     *
     * @return 名称
     */
    public String sequenceName() {
        return this.objectName();
    }

    /**
     * 打开序列，默认进入设计
     */
    public void open() {
        this.design();
    }

    /**
     * 设计序列
     * <p>
     * 方言差异只在事件目标节点，由 {@link #dbItem()} 提供。
     */
    public void design() {
        ShellDBSequenceEventUtil.designSequence(this.value(), this.dbItem());
    }

    /**
     * 获取事件目标节点
     *
     * @return 所属作用域节点
     */
    protected ShellDBTreeItem<?, C> dbItem() {
        return this.scopeItem();
    }

    /**
     * 克隆序列
     * <p>
     * 「遮罩 → 执行」是各对象族的固定模板，方言只需提供执行细节。
     */
    public void cloneObject() {
        StageManager.showMask(this.getWindow(), this::doCloneSequence);
    }

    /**
     * 克隆序列实际业务
     * <p>
     * 克隆后的挂载与刷新方式各方言不同，由子类实现。
     */
    protected void doCloneSequence() {
    }

    /**
     * 查看序列信息
     */
    public void showInfo() {
        ShellInfoViewFactory.sequenceInfo(this::loadSequenceInfo);
    }

    /**
     * 是否展示信息菜单
     *
     * @return 结果
     */
    protected boolean infoSupported() {
        return true;
    }

    /**
     * 删除确认文案
     *
     * @return 确认文案
     */
    protected String confirmDeleteMessage() {
        return ShellI18nHelper.confirmDeleteSequence(this.objectName());
    }

    /**
     * 执行删除
     */
    protected void dropObject() throws Exception {
        DBSequence sequence = (DBSequence) this.value();
        ShellDBTreeItem<?, C> item = this.dbItem();
        if (item instanceof ShellDBSchemaTarget target) {
            target.dropSequence(sequence);
        } else {
            this.client().dropSequence(sequence);
        }
    }

    /**
     * 删除后回调
     */
    protected void onDropped() {
        ShellDBSequenceEventUtil.dropSequence(this);
    }

    /**
     * 执行重命名
     *
     * @param oldName 原名称
     * @param newName 新名称
     */
    protected void renameObject(String oldName, String newName) {
        ShellDBTreeItem<?, C> item = this.dbItem();
        if (item instanceof ShellDBSchemaTarget target) {
            target.renameSequence(oldName, newName);
        } else {
            this.client().renameSequence(this.dbName(), this.schema(), oldName, newName);
        }
    }

    /**
     * 重命名后回调
     *
     * @param oldName 原名称
     * @param newName 新名称
     */
    protected void onRenamed(String oldName, String newName) {
        ShellDBSequenceEventUtil.sequenceRenamed(oldName, newName, this);
    }

    @Override
    public List<MenuItem> getMenuItems() {
        List<MenuItem> items = new ArrayList<>();
        items.add(MenuItemHelper.designSequence(this::design));
        items.add(MenuItemHelper.renameSequence(this::rename));
        items.add(MenuItemHelper.deleteSequence(this::delete));
        items.add(MenuItemHelper.separator());
        items.add(MenuItemHelper.cloneSequence(this::cloneObject));
        if (this.infoSupported()) {
            items.add(MenuItemHelper.sequenceInfo(this::showInfo));
        }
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
     * 默认写入名称公共模型，方言对象不支持时自行覆盖。
     *
     * @param name 新名称
     */
    protected void setObjectName(String name) {
        if (this.value instanceof DBNameObject object) {
            object.setName(name);
        }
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

//    @Override
//    public boolean itemVisible() {
//        return this.isVisible();
//    }

    /**
     * 加载序列信息
     *
     * @return 序列信息
     */
    protected abstract ShellInfoSequence loadSequenceInfo();
}
