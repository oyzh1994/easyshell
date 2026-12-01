package cn.oyzh.easyshell.trees.mysql.function;

import cn.oyzh.easyshell.event.mysql.ShellMysqlEventUtil;
import cn.oyzh.easyshell.mysql.ShellMysqlClient;
import cn.oyzh.easyshell.mysql.function.MysqlFunction;
import cn.oyzh.easyshell.trees.db.DBObjectGroupTreeItem;
import cn.oyzh.easyshell.trees.db.DBObjectTreeItem;
import cn.oyzh.easyshell.trees.db.value.DBObjectGroupTreeItemValue;
import cn.oyzh.easyshell.trees.mysql.database.ShellMysqlDatabaseTreeItem;
import cn.oyzh.fx.gui.menu.MenuItemHelper;
import cn.oyzh.fx.gui.svg.glyph.database.FunctionSVGGlyph;
import cn.oyzh.fx.gui.tree.view.RichTreeView;
import cn.oyzh.i18n.I18nHelper;
import javafx.scene.control.MenuItem;

import java.util.List;

/**
 * mysql函数类型节点
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class ShellMysqlFunctionsTreeItem extends DBObjectGroupTreeItem<DBObjectGroupTreeItemValue, MysqlFunction, ShellMysqlClient, ShellMysqlDatabaseTreeItem> {

    /**
     * 构造函数类型节点
     *
     * @param treeView 树视图
     */
    public ShellMysqlFunctionsTreeItem(RichTreeView treeView) {
        super(treeView);
        this.setValue(new DBObjectGroupTreeItemValue(this, I18nHelper::function, FunctionSVGGlyph::new, this::getObjectSize));
    }

    @Override
    protected List<MysqlFunction> selectItems() {
        return this.client().selectFunctionsSimple(this.dbName());
    }

    @Override
    protected DBObjectTreeItem<?, MysqlFunction, ShellMysqlClient, ?> createItemNode(MysqlFunction item) {
        return new ShellMysqlFunctionTreeItem(item, this.getTreeView());
    }

    @Override
    protected void updateItemValue(DBObjectTreeItem<?, MysqlFunction, ShellMysqlClient, ?> node, MysqlFunction item) {
        if (node instanceof ShellMysqlFunctionTreeItem functionItem) {
            functionItem.value().copy(item);
        }
    }

    @Override
    protected MenuItem createAddMenuItem() {
        return MenuItemHelper.addFunction(this::add);
    }

    /**
     * 新增函数
     */
    private void add() {
        MysqlFunction function = new MysqlFunction();
        function.setDbName(this.dbName());
        ShellMysqlEventUtil.designFunction(function, this.parent());
    }

    /**
     * 获取函数数量
     *
     * @return 函数数量
     */
    public Integer getFunctionSize() {
        return this.getObjectSize();
    }

    /**
     * 新增函数
     *
     * @param function 函数对象
     */
    public void addFunction(MysqlFunction function) {
        this.addItem(function);
    }
}
