package cn.oyzh.easyshell.trees.db.object;

import cn.oyzh.easyshell.db.info.ShellInfoDefinition;
import cn.oyzh.easyshell.db.info.ShellInfoViewFactory;
import cn.oyzh.easyshell.event.db.view.ShellDBViewEventUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.internal.ShellBaseClient;
import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.easyshell.trees.db.scope.ShellDBSchemaTarget;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.db.DBClient;
import cn.oyzh.fx.db.DBView;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.object.DBNameObject;
import cn.oyzh.fx.db.param.DBColumnSelectParam;
import cn.oyzh.fx.db.util.DBColumnUtil;
import cn.oyzh.fx.db.util.DBUtil;
import cn.oyzh.fx.gui.menu.MenuItemHelper;
import cn.oyzh.fx.gui.tree.view.RichTreeItemValue;
import cn.oyzh.fx.gui.tree.view.RichTreeView;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.window.StageManager;
import cn.oyzh.i18n.I18nHelper;
import javafx.scene.control.MenuItem;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * 数据库视图节点
 * <p>
 * 视图节点的打开、设计、克隆与信息入口在此独立实现，
 * 不与表、函数等其它对象共用父类，方言只需提供实际操作。
 *
 * @param <V> 节点值类型
 * @param <T> 视图对象类型
 * @param <C> 客户端类型
 * @param <P> 父节点类型
 * @author oyzh
 * @since 2026-12-02
 */
public abstract class ShellDBViewTreeItem<V extends RichTreeItemValue, T extends DBView, C extends ShellBaseClient & DBClient, P extends ShellDBTreeItem<?, C>>
        extends ShellDBTreeItem<V, C> {

    /**
     * 视图对象
     */
    private final T value;

    /**
     * 构造视图节点
     *
     * @param treeView 树视图
     * @param value    视图对象
     */
    protected ShellDBViewTreeItem(RichTreeView treeView, T value) {
        super(treeView);
        this.value = value;
    }

    /**
     * 获取视图对象
     *
     * @return 视图对象
     */
    public T value() {
        return this.value;
    }

    /**
     * 获取视图名称
     *
     * @return 视图名称
     */
    public String viewName() {
        return this.objectName();
    }

    /**
     * 获取字段列表
     * <p>
     * 作用域（库/模式）由 {@link DBClient#applyScope} 统一折算，方言不再各自拼参数。
     *
     * @return 字段列表
     */
    public List<? extends DBColumn> columns() {
        DBColumnSelectParam param = new DBColumnSelectParam(this.dbName(), this.schema(), this.viewName());
        param.setTableName(this.viewName());
        this.client().applyScope(param, this.dbName(), this.schema());
        return this.client().viewColumns(param);
    }

    /**
     * 加载字段列表并写入视图对象
     * <p>
     * 视图的字段保存在视图对象上，记录页与主键判断都从这里取，方言无需各写一份回填逻辑。
     *
     * @return 字段列表
     */
    public DBColumns<? extends DBColumn> viewColumns() {
        this.value().setColumns(DBColumns.of(this.columns()));
        return this.value().getColumns();
    }

    /**
     * 获取主键列，优先返回自增列
     *
     * @param <K> 字段类型
     * @return 主键列
     */
    @SuppressWarnings("unchecked")
    public <K extends DBColumn> K getPrimaryKey() {
        if (this.value().getColumns() == null) {
            this.viewColumns();
        }
        return (K) DBColumnUtil.getPrimaryKey(this.value().columns());
    }

    /**
     * 视图是否可更新
     *
     * @return 是否可更新
     */
    public boolean isUpdatable() {
        return this.value().isUpdatable();
    }

    @SuppressWarnings("unchecked")
    @Override
    public P parent() {
        return (P) this.getParent();
    }

    /**
     * 获取视图名称
     *
     * @return 视图名称
     */
    public String objectName() {
        return this.value == null ? null : this.value.getName();
    }

    /**
     * 打开视图数据
     * <p>
     * 方言差异只在事件目标节点，由 {@link #dbItem()} 提供。
     */
    public void open() {
        ShellDBViewEventUtil.viewOpen(this, this.dbItem());
    }

    /**
     * 设计视图
     */
    public void design() {
        ShellDBViewEventUtil.designView(this.value(), this.dbItem());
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
     * 导出视图
     * <p>
     * 仅部分方言提供视图导出，默认不处理。
     */
    public void export() {
    }

    /**
     * 克隆视图
     * <p>
     * 「遮罩 → 执行」是各对象族的固定模板，方言只需提供执行细节。
     */
    public void cloneObject() {
        StageManager.showMask(this.getWindow(), this::doCloneView);
    }

    /**
     * 克隆视图实际业务
     * <p>
     * 克隆后的挂载位置各方言不同（部分挂在视图分组、部分挂在模式节点），由子类实现。
     */
    protected void doCloneView() {
    }

    /**
     * 生成克隆视图名称
     *
     * @return 克隆视图名称
     */
    protected String cloneName() {
        return this.viewName() + DBUtil.genCloneName();
    }

    /**
     * 查看视图信息
     */
    public void showInfo() {
        ShellInfoViewFactory.viewInfo(this::loadViewInfo);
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
        return ShellI18nHelper.confirmDeleteView(this.objectName());
    }

    /**
     * 执行删除
     */
    protected void dropObject() {
        DBView view = (DBView) this.value();
        ShellDBTreeItem<?, C> item = this.dbItem();
        if (item instanceof ShellDBSchemaTarget target) {
            target.dropView(view);
        } else {
            this.client().dropView(view);
        }
    }

    /**
     * 删除后回调
     */
    protected void onDropped() {
        ShellDBViewEventUtil.dropView(this);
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
            target.renameView(oldName, newName);
        } else {
            this.client().renameView(this.dbName(), this.schema(), oldName, newName);
        }
    }

    /**
     * 重命名后回调
     *
     * @param oldName 原名称
     * @param newName 新名称
     */
    protected void onRenamed(String oldName, String newName) {
        ShellDBViewEventUtil.viewRenamed(oldName, newName, this);
    }

    @Override
    public List<MenuItem> getMenuItems() {
        List<MenuItem> items = new ArrayList<>();
        items.add(MenuItemHelper.openView(this::open));
        items.add(MenuItemHelper.designView(this::design));
        items.add(MenuItemHelper.renameView(this::rename));
        items.add(MenuItemHelper.deleteView(this::delete));
        items.add(MenuItemHelper.separator());
        items.add(MenuItemHelper.cloneView(this::cloneObject));
        if (this.infoSupported()) {
            items.add(MenuItemHelper.viewInfo(this::showInfo));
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

    @Override
    public boolean itemVisible() {
        return this.isVisible();
    }
    /**
     * 加载view信息
     *
     * @return 信息
     */
    protected abstract ShellInfoDefinition loadViewInfo();

}
