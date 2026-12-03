package cn.oyzh.easyshell.trees.postgresql.function;

import cn.oyzh.easyshell.trees.db.object.ShellDBFunctionTreeItem;
import cn.oyzh.easyshell.event.postgresql.ShellPostgresqlEventUtil;
import cn.oyzh.easyshell.postgresql.ShellPostgresqlClient;
import cn.oyzh.easyshell.postgresql.function.PostgresqlFunction;
import cn.oyzh.easyshell.trees.db.group.ShellDBFunctionGroupTreeItem;
import cn.oyzh.easyshell.trees.db.value.ShellDBObjectGroupTreeItemValue;
import cn.oyzh.easyshell.trees.postgresql.schema.ShellPostgresqlSchemaTreeItem;
import cn.oyzh.fx.gui.menu.MenuItemHelper;
import cn.oyzh.fx.gui.svg.glyph.database.FunctionSVGGlyph;
import cn.oyzh.fx.gui.tree.view.RichTreeView;
import cn.oyzh.i18n.I18nHelper;
import javafx.scene.control.MenuItem;

import java.util.List;

/**
 * Postgresql数据库树函数类型节点
 *
 * @author oyzh
 * @since 2026-09-02
 */
public class ShellPostgresqlFunctionsTreeItem extends ShellDBFunctionGroupTreeItem<ShellDBObjectGroupTreeItemValue, PostgresqlFunction, ShellPostgresqlClient, ShellPostgresqlSchemaTreeItem> {

    /**
     * 构造Postgresql数据库树函数类型节点
     *
     * @param treeView 树视图
     */
    public ShellPostgresqlFunctionsTreeItem(RichTreeView treeView) {
        super(treeView);
        this.setValue(new ShellDBObjectGroupTreeItemValue(this, I18nHelper::function, FunctionSVGGlyph::new, this::getObjectSize));
    }

    @Override
    protected List<PostgresqlFunction> selectItems() {
        // 注意：父节点是模式节点，dbName() 返回的是模式名，库名需通过 databaseName() 获取
        ShellPostgresqlSchemaTreeItem parent = this.parent();
        return this.client().selectFunctionsSimple(parent == null ? null : parent.databaseName(), this.dbName());
    }

    @Override
    protected ShellDBFunctionTreeItem<?, PostgresqlFunction, ShellPostgresqlClient, ?> createItemNode(PostgresqlFunction item) {
        return new ShellPostgresqlFunctionTreeItem(item, this.getTreeView());
    }

    @Override
    protected void updateItemValue(ShellDBFunctionTreeItem<?, PostgresqlFunction, ShellPostgresqlClient, ?> node, PostgresqlFunction item) {
        if (node instanceof ShellPostgresqlFunctionTreeItem functionItem) {
            functionItem.value().copy(item);
        }
    }

    @Override
    protected MenuItem createAddMenuItem() {
        return MenuItemHelper.addFunction(this::addFunction);
    }

    /**
     * 新增函数
     */
    private void addFunction() {
        PostgresqlFunction function = new PostgresqlFunction();
        function.setSchema(this.dbName());
        ShellPostgresqlEventUtil.designFunction(function, this.parent());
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
     * 新增函数并刷新排序
     *
     * @param function 函数对象
     */
    public void addFunction(PostgresqlFunction function) {
        this.addItem(function);
    }
}
