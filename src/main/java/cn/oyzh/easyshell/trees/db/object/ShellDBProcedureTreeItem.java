package cn.oyzh.easyshell.trees.db.object;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db.ShellDdlHelper;
import cn.oyzh.easyshell.db.info.ShellInfoDefinition;
import cn.oyzh.easyshell.db.info.ShellInfoViewFactory;
import cn.oyzh.easyshell.event.db.procedure.ShellDBProcedureEventUtil;
import cn.oyzh.easyshell.internal.ShellBaseClient;
import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBProceduresTreeItem;
import cn.oyzh.easyshell.trees.db.scope.ShellDBScopeTarget;
import cn.oyzh.easyshell.trees.db.value.ShellDBProcedureTreeItemValue;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.easyshell.util.db.ShellDBCopyHelper;
import cn.oyzh.fx.db.DBClient;
import cn.oyzh.fx.db.param.DBProcedureSelectParam;
import cn.oyzh.fx.db.param.DBRenameParam;
import cn.oyzh.fx.db.routine.DBProcedure;
import cn.oyzh.fx.db.routine.DBRoutine;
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
 * 数据库过程节点
 * <p>
 * 过程节点的设计、删除、重命名、克隆与信息入口全部基于 {@link DBClient} 的过程契约实现，
 * 作用域统一取 {@link #dbName()} 与 {@link #schema()}，因此各方言共用本类，不再各写一份子类。
 *
 * @param <C> 客户端类型
 * @author oyzh
 * @since 2026-12-02
 */
public class ShellDBProcedureTreeItem<C extends ShellBaseClient & DBClient>
        extends ShellDBTreeItem<ShellDBProcedureTreeItemValue, C> {

    /**
     * 过程对象
     */
    private final DBProcedure value;

    /**
     * 构造过程节点
     *
     * @param value    过程对象
     * @param treeView 树视图
     */
    public ShellDBProcedureTreeItem(DBProcedure value, RichTreeView treeView) {
        super(treeView);
        this.value = value;
        this.setValue(new ShellDBProcedureTreeItemValue(this));
    }

    /**
     * 获取过程对象
     *
     * @return 过程对象
     */
    public DBProcedure value() {
        return this.value;
    }

    @SuppressWarnings("unchecked")
    @Override
    public ShellDBProceduresTreeItem<C> parent() {
        return (ShellDBProceduresTreeItem<C>) (Object) this.getParent();
    }

    /**
     * 获取过程名称
     *
     * @return 过程名称
     */
    public String objectName() {
        return this.value == null ? null : this.value.getName();
    }

    /**
     * 获取过程在树上的显示名称。
     * <p>
     * DB2 等支持 SPECIFICNAME 的方言，同名重载仅靠名称无法区分，
     * 有具体名称时显示成 {@code name.SPECIFICNAME}；定位与重命名仍使用纯名称。
     *
     * @return 显示名称
     */
    public String displayName() {
        String name = this.objectName();
        if (this.value instanceof DBRoutine routine && StringUtil.isNotBlank(routine.getSpecificName())) {
            return name + "." + routine.getSpecificName();
        }
        return name;
    }

    /**
     * 获取过程名称
     *
     * @return 名称
     */
    public String procedureName() {
        return this.objectName();
    }

    /**
     * 打开过程，默认进入设计
     */
    public void open() {
        ShellDBTreeItem<?, C> item = this.dbItem();
        if (item != null && !item.supportObjectEdit() && this.infoSupported()) {
            this.showInfo();
            return;
        }
        this.design();
    }

    /**
     * 设计过程
     */
    public void design() {
        ShellDBProcedureEventUtil.designProcedure(this.value(), this.dbItem());
    }

    /**
     * 获取过程目标节点
     *
     * @return 所属作用域节点
     */
    protected ShellDBTreeItem<?, C> dbItem() {
        return this.scopeItem();
    }

    /**
     * 克隆过程
     * <p>
     * 「遮罩 → 执行」是各对象族的固定模板，方言只需提供执行细节。
     */
    public void cloneObject() {
        StageManager.showMask(this.getWindow(), this::doCloneProcedure);
    }

    /**
     * 克隆过程实际业务
     * <p>
     * 克隆后重新读取一次过程对象并挂到过程分组上。
     */
    protected void doCloneProcedure() {
        try {
            String cloneName = ShellDdlHelper.cloneObjectName(
                    this.procedureName(), DBUtil.genCloneName(), this.getDialect());
            DBRenameParam param = new DBRenameParam(this.dbName(), this.schema(), this.procedureName(), cloneName);
            if (this.value instanceof DBRoutine routine) {
                param.setSpecificName(routine.getSpecificName());
            }
            this.client().cloneProcedure(param);
            DBProcedure procedure = this.client().selectProcedure(
                    new DBProcedureSelectParam(this.dbName(), this.schema(), cloneName));
            if (procedure != null && this.parent() != null) {
                this.parent().addProcedure(procedure);
            }
        } catch (Exception ex) {
            MessageBox.exception(ex, this.getWindow());
        }
    }

    /**
     * 查看过程信息
     */
    public void showInfo() {
        ShellInfoViewFactory.procedureInfo(this::loadProcedureInfo);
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
        return ShellI18nHelper.confirmDeleteProcedure(this.objectName());
    }

    /**
     * 执行删除
     */
    protected void dropObject() throws Exception {
        DBProcedure procedure = this.value();
        ShellDBTreeItem<?, C> item = this.dbItem();
        if (item instanceof ShellDBScopeTarget target) {
            target.dropProcedure(procedure);
        } else {
            this.client().dropProcedure(procedure);
        }
    }

    /**
     * 删除后回调
     */
    protected void onDropped() {
        ShellDBProcedureEventUtil.dropProcedure(this);
    }

    /**
     * 执行重命名
     *
     * @param oldName 原名称
     * @param newName 新名称
     */
    protected void renameObject(String oldName, String newName) {
        String specificName = this.value instanceof DBRoutine routine ? routine.getSpecificName() : null;
        DBRenameParam param = new DBRenameParam(this.dbName(), this.schema(), oldName, newName);
        param.setSpecificName(specificName);
        ShellDBTreeItem<?, C> item = this.dbItem();
        if (item instanceof ShellDBScopeTarget target) {
            target.renameProcedure(param);
        } else {
            this.client().renameProcedure(param);
        }
    }

    /**
     * 重命名后回调
     *
     * @param oldName 原名称
     * @param newName 新名称
     */
    protected void onRenamed(String oldName, String newName) {
        ShellDBProcedureEventUtil.procedureRenamed(oldName, newName, this);
    }

    @Override
    public List<MenuItem> getMenuItems() {
        List<MenuItem> items = new ArrayList<>();
        ShellDBTreeItem<?, C> item = this.dbItem();
        boolean editable = item == null || item.supportObjectEdit();
        if (editable) {
            items.add(MenuItemHelper.designProcedure(this::design));
            items.add(MenuItemHelper.renameProcedure(this::rename));
            items.add(MenuItemHelper.deleteProcedure(this::delete));
            items.add(MenuItemHelper.separator());
            items.add(MenuItemHelper.cloneProcedure(this::cloneObject));
        }
        if (this.infoSupported()) {
            items.add(MenuItemHelper.procedureInfo(this::showInfo));
        }
        this.appendMenuItems(items);
        ShellDBCopyHelper.appendObjectMenu(items, this, this.procedureName());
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
     * 加载过程信息
     *
     * @return 信息
     */
    protected ShellInfoDefinition loadProcedureInfo() {
        // DDL 比定义更完整，只有 full 参数才会读取 SHOW CREATE PROCEDURE
        DBProcedureSelectParam procedureParam = this.client().procedureParam(this.dbName(), this.schema(), this.procedureName());
        if (this.value instanceof DBRoutine routine) {
            procedureParam.setSpecificName(routine.getSpecificName());
        }
        DBProcedure procedure = this.client().selectProcedure(procedureParam);
        if (procedure == null) {
            return null;
        }
        ShellInfoDefinition data = ShellInfoDefinition.of(this.getDialect(), procedure.getName());
        // 定义与注释由例程公共模型提供，未实现该模型的方言只展示名称
        if (procedure instanceof DBRoutine routine) {
            data.definition(routine.getDefinition())
                    .createDefinition(routine.getCreateDefinition());
            if (StringUtil.isNotBlank(routine.getComment())) {
                data.comment(routine.getComment());
            }
        }
        return data;
    }
}
