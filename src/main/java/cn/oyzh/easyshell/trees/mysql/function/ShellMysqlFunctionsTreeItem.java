package cn.oyzh.easyshell.trees.mysql.function;

import cn.oyzh.easyshell.event.db.function.ShellDBFunctionEventUtil;
import cn.oyzh.easyshell.trees.db.object.ShellDBFunctionTreeItem;
import cn.oyzh.easyshell.mysql.ShellMysqlClient;
import cn.oyzh.easyshell.mysql.function.MysqlFunction;
import cn.oyzh.easyshell.trees.db.group.ShellDBFunctionGroupTreeItem;
import cn.oyzh.easyshell.trees.db.value.ShellDBObjectGroupTreeItemValue;
import cn.oyzh.easyshell.trees.mysql.database.ShellMysqlDatabaseTreeItem;
import cn.oyzh.fx.gui.svg.glyph.database.FunctionSVGGlyph;
import cn.oyzh.fx.gui.tree.view.RichTreeView;
import cn.oyzh.i18n.I18nHelper;

import java.util.List;

/**
 * mysql函数类型节点
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class ShellMysqlFunctionsTreeItem extends ShellDBFunctionGroupTreeItem<ShellDBObjectGroupTreeItemValue, MysqlFunction, ShellMysqlClient, ShellMysqlDatabaseTreeItem> {

    /**
     * 构造函数类型节点
     *
     * @param treeView 树视图
     */
    public ShellMysqlFunctionsTreeItem(RichTreeView treeView) {
        super(treeView);
        this.setValue(new ShellDBObjectGroupTreeItemValue(this, I18nHelper::function, FunctionSVGGlyph::new, this::getObjectSize));
    }

    @Override
    protected List<MysqlFunction> selectItems() {
        return this.client().selectFunctionsSimple(this.dbName(), this.schema());
    }

    @Override
    protected ShellDBFunctionTreeItem<?, MysqlFunction, ShellMysqlClient, ?> createItemNode(MysqlFunction item) {
        return new ShellMysqlFunctionTreeItem(item, this.getTreeView());
    }

    @Override
    protected void updateItemValue(ShellDBFunctionTreeItem<?, MysqlFunction, ShellMysqlClient, ?> node, MysqlFunction item) {
        if (node instanceof ShellMysqlFunctionTreeItem functionItem) {
            functionItem.value().copy(item);
        }
    }

    // 旧实现：已由父类 ShellDBFunctionGroupTreeItem#createAddMenuItem 统一为模板方法，原文注释保留待清理
    //    @Override
    //    protected MenuItem createAddMenuItem() {
    //        return MenuItemHelper.addFunction(this::add);
    //    }


    // 旧方法名 add()：已更名为 addFunction() 以覆写父类模板接口，原文注释保留待清理
    /**
     * 新增函数
     */
    @Override
    protected void addFunction() {
        MysqlFunction function = new MysqlFunction();
        function.setDbName(this.dbName());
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
    //     * 新增函数
    //     *
    //     * @param function 函数对象
    //     */
    //    public void addFunction(MysqlFunction function) {
    //        this.addItem(function);
    //        ShellDBFunctionEventUtil.functionAdded(function, this.parent());
    //    }
}
