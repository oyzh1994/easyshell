package cn.oyzh.easyshell.trees.db.object;

import cn.oyzh.easyshell.db.info.ShellInfoTable;
import cn.oyzh.easyshell.db.info.ShellInfoViewFactory;
import cn.oyzh.easyshell.event.db.table.ShellDBTableEventUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.internal.ShellBaseClient;
import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.easyshell.trees.db.scope.ShellDBSchemaTarget;
import cn.oyzh.easyshell.util.db.ShellDB18nHelper;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.db.DBClient;
import cn.oyzh.fx.db.DBTable;
import cn.oyzh.fx.db.DBName;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.object.DBNameObject;
import cn.oyzh.fx.gui.menu.MenuItemHelper;
import cn.oyzh.fx.gui.svg.glyph.CopySVGGlyph;
import cn.oyzh.fx.gui.tree.view.RichTreeItemValue;
import cn.oyzh.fx.gui.tree.view.RichTreeView;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.i18n.I18nHelper;
import javafx.scene.control.Menu;
import javafx.scene.control.MenuItem;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * 数据库表节点
 * <p>
 * 表节点的菜单、清空、截断、转储、导出、克隆与信息入口在此独立实现，
 * 不与视图、函数等其它对象共用父类，方言只需提供实际操作。
 *
 * @param <V> 节点值类型
 * @param <T> 表对象类型
 * @param <C> 客户端类型
 * @param <P> 父节点类型
 * @author oyzh
 * @since 2026-12-02
 */
public abstract class ShellDBTableTreeItem<V extends RichTreeItemValue, T extends DBTable, C extends ShellBaseClient & DBClient, P extends ShellDBTreeItem<?, C>>
        extends ShellDBTreeItem<V, C> {

    /**
     * 表对象
     */
    private final T value;

    /**
     * 构造表节点
     *
     * @param treeView 树视图
     * @param value    表对象
     */
    protected ShellDBTableTreeItem(RichTreeView treeView, T value) {
        super(treeView);
        this.value = value;
    }

    /**
     * 获取表对象
     *
     * @return 表对象
     */
    public T value() {
        return this.value;
    }

    /**
     * 获取字段列表
     *
     * @return 字段列表
     */
    public abstract List<? extends DBColumn> columns();

    @SuppressWarnings("unchecked")
    @Override
    public P parent() {
        return (P) this.getParent();
    }

    /**
     * 获取表名称
     *
     * @return 表名称
     */
    public String objectName() {
        return this.value == null ? null : this.value.getName();
    }

    /**
     * 打开表数据
     * <p>
     * 方言差异只在事件目标节点，由 {@link #dbItem()} 提供。
     */
    public void open() {
        ShellDBTableEventUtil.tableOpen(this, this.dbItem());
    }

    /**
     * 设计表
     * <p>
     * 多数方言在打开设计页前刷新字段节点，H2、SQLite 无需刷新，由 {@link #reloadBeforeDesign()} 控制。
     */
    public void design() {
        if (this.reloadBeforeDesign()) {
            this.reloadChild();
        }
        ShellDBTableEventUtil.designTable(this.value(), this.dbItem());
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
     * 设计表前是否需要刷新字段节点
     *
     * @return 是否需要刷新
     */
    protected boolean reloadBeforeDesign() {
        return true;
    }

    /**
     * 清空表数据
     */
    public void clear() {
    }

    /**
     * 清空表数据并重置自增
     */
    public void truncate() {
    }

    /**
     * 转储表
     */
    public void dump() {
    }

    /**
     * 导出表
     */
    public void export() {
    }

    /**
     * 克隆表
     *
     * @param includeRecord 是否包含数据
     */
    public void cloneObject(boolean includeRecord) {
    }

    /**
     * 查看表信息
     */
    public void showInfo() {
        ShellInfoViewFactory.tableInfo(this::loadTableInfo);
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
        return ShellI18nHelper.confirmDeleteTable(this.objectName());
    }

    /**
     * 执行删除
     */
    protected void dropObject() {
        ShellDBTreeItem<?, C> item = this.dbItem();
        if (item instanceof ShellDBSchemaTarget target) {
            target.dropTable(this.objectName());
        } else {
            this.client().dropTable(this.dbName(), this.schema(), this.objectName());
        }
    }

    /**
     * 删除后回调
     */
    protected void onDropped() {
        ShellDBTableEventUtil.tableDropped(this);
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
            target.renameTable(oldName, newName);
        } else {
            this.client().renameTable(this.dbName(), this.schema(), oldName, newName);
        }
    }

    /**
     * 重命名后回调
     *
     * @param oldName 原名称
     * @param newName 新名称
     */
    protected void onRenamed(String oldName, String newName) {
        ShellDBTableEventUtil.tableRenamed(oldName, newName, this);
    }

    /**
     * 克隆表（含数据）的菜单文案
     *
     * @return 菜单文案
     */
    protected String cloneWithDataText() {
        return ShellDB18nHelper.tableTip3();
    }

    /**
     * 克隆表（仅结构）的菜单文案
     *
     * @return 菜单文案
     */
    protected String cloneStructureText() {
        return ShellDB18nHelper.tableTip4();
    }

    @Override
    public List<MenuItem> getMenuItems() {
        List<MenuItem> items = new ArrayList<>();
        items.add(MenuItemHelper.openTable(this::open));
        items.add(MenuItemHelper.designTable(this::design));
        items.add(MenuItemHelper.renameTable(this::rename));
        items.add(MenuItemHelper.clearTable(this::clear));
        items.add(MenuItemHelper.truncateTable(this::truncate));
        items.add(MenuItemHelper.deleteTable(this::delete));
        items.add(MenuItemHelper.separator());
        items.add(MenuItemHelper.dumpData(this::dump));
        items.add(MenuItemHelper.exportData(this::export));
        // 克隆表：包含数据、仅结构
        Menu cloneMenu = MenuItemHelper.menu(I18nHelper.cloneTable(), new CopySVGGlyph());
        cloneMenu.getItems().addAll(
                MenuItemHelper.menuItem(this.cloneWithDataText(), () -> this.cloneObject(true)),
                MenuItemHelper.menuItem(this.cloneStructureText(), () -> this.cloneObject(false)));
        items.add(cloneMenu);
        if (this.infoSupported()) {
            items.add(MenuItemHelper.tableInfo(this::showInfo));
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
     * 加载table信息
     *
     * @return 信息
     */
    protected abstract ShellInfoTable loadTableInfo();

}
