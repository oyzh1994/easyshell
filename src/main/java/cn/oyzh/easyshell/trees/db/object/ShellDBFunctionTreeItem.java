package cn.oyzh.easyshell.trees.db.object;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db.ShellDdlHelper;
import cn.oyzh.easyshell.db.info.ShellInfoDefinition;
import cn.oyzh.easyshell.db.info.ShellInfoViewFactory;
import cn.oyzh.easyshell.event.db.function.ShellDBFunctionEventUtil;
import cn.oyzh.easyshell.internal.ShellBaseClient;
import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBFunctionsTreeItem;
import cn.oyzh.easyshell.trees.db.scope.ShellDBScopeTarget;
import cn.oyzh.easyshell.trees.db.value.ShellDBFunctionTreeItemValue;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.easyshell.util.db.ShellDBCopyHelper;
import cn.oyzh.fx.db.DBClient;
import cn.oyzh.fx.db.param.DBFunctionSelectParam;
import cn.oyzh.fx.db.param.DBRenameParam;
import cn.oyzh.fx.db.routine.DBFunction;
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
 * 数据库函数节点
 * <p>
 * 函数节点的设计、删除、重命名、克隆与信息入口全部基于 {@link DBClient} 的函数契约实现，
 * 作用域统一取 {@link #dbName()} 与 {@link #schema()}，因此各方言共用本类，不再各写一份子类。
 *
 * @param <C> 客户端类型
 * @author oyzh
 * @since 2026-12-02
 */
public class ShellDBFunctionTreeItem<C extends ShellBaseClient & DBClient>
        extends ShellDBTreeItem<ShellDBFunctionTreeItemValue, C> {

    /**
     * 函数对象
     */
    private final DBFunction value;

    /**
     * 构造函数节点
     *
     * @param value    函数对象
     * @param treeView 树视图
     */
    public ShellDBFunctionTreeItem(DBFunction value, RichTreeView treeView) {
        super(treeView);
        this.value = value;
        this.setValue(new ShellDBFunctionTreeItemValue(this));
    }

    /**
     * 获取函数对象
     *
     * @return 函数对象
     */
    public DBFunction value() {
        return this.value;
    }

    @SuppressWarnings("unchecked")
    @Override
    public ShellDBFunctionsTreeItem<C> parent() {
        return (ShellDBFunctionsTreeItem<C>) (Object) this.getParent();
    }

    /**
     * 获取函数名称
     *
     * @return 函数名称
     */
    public String objectName() {
        return this.value == null ? null : this.value.getName();
    }

    /**
     * 获取函数在树上的显示名称。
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
     * 获取函数名称
     *
     * @return 名称
     */
    public String functionName() {
        return this.objectName();
    }

    /**
     * 打开函数，默认进入设计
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
     * 设计函数
     */
    public void design() {
        ShellDBFunctionEventUtil.designFunction(this.value(), this.dbItem());
    }

    /**
     * 获取函数目标节点
     *
     * @return 所属作用域节点
     */
    protected ShellDBTreeItem<?, C> dbItem() {
        return this.scopeItem();
    }

    /**
     * 克隆函数
     * <p>
     * 「遮罩 → 执行」是各对象族的固定模板，方言只需提供执行细节。
     */
    public void cloneObject() {
        StageManager.showMask(this.getWindow(), this::doCloneFunction);
    }

    /**
     * 克隆函数实际业务
     * <p>
     * 克隆后重新读取一次函数对象并挂到函数分组上。
     */
    protected void doCloneFunction() {
        try {
            String cloneName = ShellDdlHelper.cloneObjectName(
                    this.functionName(), DBUtil.genCloneName(), this.getDialect());
            DBRenameParam param = new DBRenameParam(this.dbName(), this.schema(), this.functionName(), cloneName);
            if (this.value instanceof DBRoutine routine) {
                param.setSpecificName(routine.getSpecificName());
            }
            this.client().cloneFunction(param);
            // 克隆后挂到树上的对象必须是 full 对象；否则节点没有返回值等详情，
            // 后续刷新列表用 simple 对象 copy 时也没有可保留的信息。
            DBFunctionSelectParam selectParam = this.client().functionParam(this.dbName(), this.schema(), cloneName);
            if (selectParam == null) {
                selectParam = new DBFunctionSelectParam(this.dbName(), this.schema(), cloneName);
                selectParam.setFull(true);
            }
            DBFunction function = this.client().selectFunction(selectParam);
            if (function != null && this.parent() != null) {
                this.parent().addFunction(function);
            }
        } catch (Exception ex) {
            MessageBox.exception(ex, this.getWindow());
        }
    }

    /**
     * 查看函数信息
     */
    public void showInfo() {
        ShellInfoViewFactory.functionInfo(this::loadFunctionInfo);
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
        return ShellI18nHelper.confirmDeleteFunction(this.objectName());
    }

    /**
     * 执行删除
     */
    protected void dropObject() throws Exception {
        DBFunction function = this.value();
        ShellDBTreeItem<?, C> item = this.dbItem();
        if (item instanceof ShellDBScopeTarget target) {
            target.dropFunction(function);
        } else {
            this.client().dropFunction(function);
        }
    }

    /**
     * 删除后回调
     */
    protected void onDropped() {
        ShellDBFunctionEventUtil.dropFunction(this);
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
            target.renameFunction(param);
        } else {
            this.client().renameFunction(param);
        }
    }

    /**
     * 重命名后回调
     *
     * @param oldName 原名称
     * @param newName 新名称
     */
    protected void onRenamed(String oldName, String newName) {
        ShellDBFunctionEventUtil.functionRenamed(oldName, newName, this);
    }

    @Override
    public List<MenuItem> getMenuItems() {
        List<MenuItem> items = new ArrayList<>();
        ShellDBTreeItem<?, C> item = this.dbItem();
        boolean editable = item == null || item.supportObjectEdit();
        if (editable) {
            items.add(MenuItemHelper.designFunction(this::design));
        }
        if (editable && (item == null || item.supportFunctionRename())) {
            items.add(MenuItemHelper.renameFunction(this::rename));
        }
        if (editable && (item == null || item.supportFunctionDrop())) {
            items.add(MenuItemHelper.deleteFunction(this::delete));
            items.add(MenuItemHelper.separator());
        }
        if (editable && (item == null || item.supportFunctionClone())) {
            items.add(MenuItemHelper.cloneFunction(this::cloneObject));
        }
        if (this.infoSupported()) {
            items.add(MenuItemHelper.functionInfo(this::showInfo));
        }
        this.appendMenuItems(items);
        ShellDBCopyHelper.appendObjectMenu(items, this, this.functionName());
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
     * 加载函数信息
     *
     * @return 信息
     */
    protected ShellInfoDefinition loadFunctionInfo() {
        // DDL 比定义更完整，只有 full 参数才会读取 SHOW CREATE FUNCTION
        DBFunctionSelectParam functionParam = this.client().functionParam(this.dbName(), this.schema(), this.functionName());
        if (this.value instanceof DBRoutine routine) {
            functionParam.setSpecificName(routine.getSpecificName());
        }
        DBFunction function = this.client().selectFunction(functionParam);
        if (function == null) {
            return null;
        }
        ShellInfoDefinition data = ShellInfoDefinition.of(this.getDialect(), function.getName());
        // 定义与注释由例程公共模型提供，未实现该模型的方言只展示名称
        if (function instanceof DBRoutine routine) {
            data.definition(routine.getDefinition())
                    .createDefinition(routine.getCreateDefinition());
            if (StringUtil.isNotBlank(routine.getComment())) {
                data.comment(routine.getComment());
            }
        }
        return data;
    }
}
