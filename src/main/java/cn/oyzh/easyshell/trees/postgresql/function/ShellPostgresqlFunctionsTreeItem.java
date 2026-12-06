package cn.oyzh.easyshell.trees.postgresql.function;

import cn.oyzh.easyshell.event.db.function.ShellDBFunctionEventUtil;
import cn.oyzh.easyshell.trees.db.object.ShellDBFunctionTreeItem;
import cn.oyzh.easyshell.postgresql.ShellPostgresqlClient;
import cn.oyzh.easyshell.postgresql.function.PostgresqlFunction;
import cn.oyzh.easyshell.trees.db.group.ShellDBFunctionGroupTreeItem;
import cn.oyzh.easyshell.trees.db.value.ShellDBObjectGroupTreeItemValue;
import cn.oyzh.easyshell.trees.postgresql.schema.ShellPostgresqlSchemaTreeItem;
import cn.oyzh.fx.gui.svg.glyph.database.FunctionSVGGlyph;
import cn.oyzh.fx.gui.tree.view.RichTreeView;
import cn.oyzh.i18n.I18nHelper;

import java.util.List;

/**
 * Postgresql数据库树函数类型节点
 *
 * @author oyzh
 * @since 2025-11-06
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
        // 父节点为模式节点：dbName() 取所属库名，schema() 取模式名
        ShellPostgresqlSchemaTreeItem parent = this.parent();
        return this.client().selectFunctionsSimple(parent == null ? null : parent.dbName(), this.dbName());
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

    // 旧实现：已由父类 ShellDBFunctionGroupTreeItem#createAddMenuItem 统一为模板方法，原文注释保留待清理
    //    @Override
    //    protected MenuItem createAddMenuItem() {
    //        return MenuItemHelper.addFunction(this::addFunction);
    //    }


    /**
     * 新增函数
     */
    @Override
    protected void addFunction() {
        PostgresqlFunction function = new PostgresqlFunction();
        function.setDbName(this.dbName());
        function.setSchema(this.schema());
        ShellDBFunctionEventUtil.designFunction(function, this.parent());
    }

    /**
     * 获取函数数量
     *
     * @return 函数数量
     */
    public Integer getFunctionSize() {
        return this.getObjectSize();
    }

    // 旧实现：挂载节点与新增事件已由分组父类统一实现，原文注释保留待清理。
    //    /**
    //     * 新增函数并刷新排序
    //     *
    //     * @param function 函数对象
    //     */
    //    public void addFunction(PostgresqlFunction function) {
    //        this.addItem(function);
    //        ShellDBFunctionEventUtil.functionAdded(function, this.parent());
    //    }
}
