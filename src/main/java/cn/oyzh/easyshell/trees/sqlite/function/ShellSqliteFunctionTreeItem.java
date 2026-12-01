package cn.oyzh.easyshell.trees.sqlite.function;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.event.sqlite.ShellSqliteEventUtil;
import cn.oyzh.easyshell.sqlite.ShellSqliteClient;
import cn.oyzh.easyshell.sqlite.function.SQLiteFunction;
import cn.oyzh.easyshell.trees.db.DBObjectKind;
import cn.oyzh.easyshell.trees.db.DBObjectTreeItem;
import cn.oyzh.easyshell.trees.db.value.DBObjectTreeItemValue;
import cn.oyzh.easyshell.util.sqlite.ShellSqliteViewFactory;
import cn.oyzh.fx.gui.menu.MenuItemHelper;
import cn.oyzh.fx.gui.svg.glyph.database.FunctionSVGGlyph;
import cn.oyzh.fx.gui.tree.view.RichTreeView;

import java.util.ArrayList;
import java.util.List;

import javafx.scene.control.MenuItem;

/**
 * SQLite函数节点
 * <p>
 * SQLite 不支持持久化函数，节点只提供设计与信息查看，不提供重命名、删除、克隆。
 *
 * @author oyzh
 * @since 2026-11-02
 */
public class ShellSqliteFunctionTreeItem extends DBObjectTreeItem<DBObjectTreeItemValue, SQLiteFunction, ShellSqliteClient, ShellSqliteFunctionsTreeItem> {

    /**
     * 构造函数节点
     *
     * @param function 函数对象
     * @param treeView 树视图
     */
    public ShellSqliteFunctionTreeItem(SQLiteFunction function, RichTreeView treeView) {
        super(treeView, function);
        this.setValue(new DBObjectTreeItemValue(this, this::functionName, FunctionSVGGlyph::new));
    }

    @Override
    protected DBObjectKind kind() {
        return DBObjectKind.FUNCTION;
    }

    /**
     * 获取连接信息
     *
     * @return 连接信息
     */
    public ShellConnect info() {
        return this.parent().info();
    }

    /**
     * 获取连接名称
     *
     * @return 连接名称
     */
    public String infoName() {
        return this.parent().infoName();
    }

    /**
     * 获取函数名称
     *
     * @return 函数名称
     */
    public String functionName() {
        return this.objectName();
    }

    @Override
    public List<MenuItem> getMenuItems() {
        List<MenuItem> items = new ArrayList<>();
        items.add(MenuItemHelper.designFunction(this::design));
        items.add(MenuItemHelper.functionInfo(this::showInfo));
        return items;
    }

    @Override
    public void open() {
        this.design();
    }

    @Override
    public void design() {
        ShellSqliteEventUtil.designFunction(this.client(), this.value());
    }

    @Override
    public void showInfo() {
        ShellSqliteViewFactory.functionInfo(this);
    }

    @Override
    public void cloneObject(boolean includeRecord) {
        // SQLite 不支持持久化函数，无克隆入口
    }

    @Override
    protected String confirmDeleteMessage() {
        return this.functionName();
    }

    @Override
    protected void dropObject() {
        // SQLite 不支持持久化函数，无删除入口
    }

    @Override
    protected void renameObject(String oldName, String newName) {
        // SQLite 不支持持久化函数，无重命名入口
    }
}
