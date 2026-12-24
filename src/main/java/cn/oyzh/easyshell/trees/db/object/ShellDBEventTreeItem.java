package cn.oyzh.easyshell.trees.db.object;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db.ShellDdlHelper;
import cn.oyzh.easyshell.db.info.ShellInfoDefinition;
import cn.oyzh.easyshell.db.info.ShellInfoViewFactory;
import cn.oyzh.easyshell.event.db.event.ShellDBEventEventUtil;
import cn.oyzh.easyshell.internal.ShellBaseClient;
import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBEventsTreeItem;
import cn.oyzh.easyshell.trees.db.value.ShellDBEventTreeItemValue;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.easyshell.util.db.ShellDBCopyHelper;
import cn.oyzh.fx.db.DBClient;
import cn.oyzh.fx.db.event.DBEvent;
import cn.oyzh.fx.db.param.DBCloneParam;
import cn.oyzh.fx.db.param.DBRenameParam;
import cn.oyzh.fx.db.util.DBUtil;
import cn.oyzh.fx.plus.gui.menu.MenuItemHelper;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeView;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.window.StageManager;
import cn.oyzh.i18n.I18nHelper;
import javafx.scene.control.MenuItem;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * 数据库事件节点
 * <p>
 * 事件节点的设计、删除、重命名、克隆与信息入口全部基于 {@link DBClient} 的事件契约实现，
 * 作用域统一取 {@link #dbName()} 与 {@link #schema()}，因此各方言共用本类，不再各写一份子类。
 *
 * @param <C> 客户端类型
 * @author oyzh
 * @since 2026-12-02
 */
public class ShellDBEventTreeItem<C extends ShellBaseClient & DBClient>
        extends ShellDBTreeItem<ShellDBEventTreeItemValue, C> {

    /**
     * 事件对象
     */
    private final DBEvent value;

    /**
     * 构造事件节点
     *
     * @param value    事件对象
     * @param treeView 树视图
     */
    public ShellDBEventTreeItem(DBEvent value, RichTreeView treeView) {
        super(treeView);
        this.value = value;
        this.setValue(new ShellDBEventTreeItemValue(this));
    }

    /**
     * 获取事件对象
     *
     * @return 事件对象
     */
    public DBEvent value() {
        return this.value;
    }

    @SuppressWarnings("unchecked")
    @Override
    public ShellDBEventsTreeItem<C> parent() {
        return (ShellDBEventsTreeItem<C>) (Object) this.getParent();
    }

    /**
     * 获取事件名称
     *
     * @return 事件名称
     */
    public String eventName() {
        return this.objectName();
    }

    /**
     * 获取事件名称
     *
     * @return 事件名称
     */
    public String objectName() {
        return this.value == null ? null : this.value.getName();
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
     * 打开事件，默认进入设计
     */
    public void open() {
        this.design();
    }

    /**
     * 设计事件
     */
    public void design() {
        ShellDBEventEventUtil.designEvent(this.value(), this.dbItem());
    }

    /**
     * 克隆事件
     * <p>
     * 「遮罩 → 执行」是各对象族的固定模板，方言只需提供执行细节。
     */
    public void cloneObject() {
        StageManager.showMask(this.getWindow(), this::doCloneEvent);
    }

    /**
     * 克隆事件实际业务
     * <p>
     * 克隆后重新读取一次事件对象并挂到事件分组上。
     */
    protected void doCloneEvent() {
        try {
            String cloneName = ShellDdlHelper.cloneObjectName(
                    this.eventName(), DBUtil.genCloneName(), this.getDialect());
            this.client().cloneEvent(new DBCloneParam(this.dbName(), this.schema(), this.eventName(), cloneName, false));
            DBEvent event = this.client().selectEvent(this.client().eventParam(this.dbName(), this.schema(), cloneName));
            if (event != null && this.parent() != null) {
                this.parent().addEvent(event);
            }
        } catch (Exception ex) {
            MessageBox.exception(ex, this.getWindow());
        }
    }

    /**
     * 查看事件信息
     */
    public void showInfo() {
        ShellInfoViewFactory.eventInfo(this::loadEventInfo);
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
        return ShellI18nHelper.confirmDeleteEvent(this.objectName());
    }

    /**
     * 执行删除
     */
    protected void dropObject() {
        this.client().dropEvent(this.value());
    }

    /**
     * 删除后回调
     */
    protected void onDropped() {
        ShellDBEventEventUtil.dropEvent(this);
    }

    /**
     * 执行重命名
     *
     * @param oldName 原名称
     * @param newName 新名称
     */
    protected void renameObject(String oldName, String newName) {
        this.client().renameEvent(new DBRenameParam(this.dbName(), this.schema(), oldName, newName));
    }

    /**
     * 重命名后回调
     *
     * @param oldName 原名称
     * @param newName 新名称
     */
    protected void onRenamed(String oldName, String newName) {
        ShellDBEventEventUtil.eventRenamed(oldName, newName, this);
    }

    @Override
    public List<MenuItem> getMenuItems() {
        List<MenuItem> items = new ArrayList<>();
        items.add(MenuItemHelper.designEvent(this::design));
        items.add(MenuItemHelper.renameEvent(this::rename));
        items.add(MenuItemHelper.deleteEvent(this::delete));
        items.add(MenuItemHelper.separator());
        items.add(MenuItemHelper.cloneEvent(this::cloneObject));
        if (this.infoSupported()) {
            items.add(MenuItemHelper.eventInfo(this::showInfo));
        }
        this.appendMenuItems(items);
        ShellDBCopyHelper.appendObjectMenu(items, this, this.eventName());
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
        if (!MessageBox.confirm(this.confirmDeleteMessage(), this.getWindow())) {
            return;
        }
        StageManager.showMask(StageManager.getFrontWindow(), () -> {
            try {
                this.dropObject();
                this.onDropped();
                super.remove();
            } catch (Exception ex) {
                MessageBox.exception(ex, this.getWindow());
            }
        });
    }

    @Override
    public void rename() {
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
        StageManager.showMask(StageManager.getFrontWindow(), () -> {
            try {
                this.renameObject(oldName, name);
                this.setObjectName(name);
                this.refresh();
                this.onRenamed(oldName, name);
            } catch (Exception ex) {
                MessageBox.exception(ex, this.getWindow());
            }
        });
    }

    /**
     * 设置对象名称
     *
     * @param name 新名称
     */
    protected void setObjectName(String name) {
        this.value().setName(name);
    }

    @Override
    public void onPrimarySingleClick() {
        this.open();
    }

    /**
     * 加载event信息
     *
     * @return 信息
     */
    protected ShellInfoDefinition loadEventInfo() {
        DBEvent event = this.client().selectEvent(this.client().eventParam(this.dbName(), this.schema(), this.eventName()));
        if (event == null) {
            return null;
        }
        return ShellInfoDefinition.of(this.getDialect(), event.getName())
                .comment(event.getComment())
                .definition(event.getDefinition())
                .createDefinition(event.getCreateDefinition());
    }
}
