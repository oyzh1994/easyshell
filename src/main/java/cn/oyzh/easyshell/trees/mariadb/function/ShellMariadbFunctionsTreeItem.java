package cn.oyzh.easyshell.trees.mariadb.function;

import cn.oyzh.easyshell.event.db.function.ShellDBFunctionEventUtil;
import cn.oyzh.easyshell.mariadb.ShellMariadbClient;
import cn.oyzh.easyshell.mariadb.function.MariadbFunction;
import cn.oyzh.easyshell.trees.db.group.ShellDBFunctionGroupTreeItem;
import cn.oyzh.easyshell.trees.db.object.ShellDBFunctionTreeItem;
import cn.oyzh.easyshell.trees.db.value.ShellDBObjectGroupTreeItemValue;
import cn.oyzh.easyshell.trees.mariadb.database.ShellMariadbDatabaseTreeItem;
import cn.oyzh.fx.gui.svg.glyph.database.FunctionSVGGlyph;
import cn.oyzh.fx.gui.tree.view.RichTreeView;
import cn.oyzh.i18n.I18nHelper;

import java.util.List;

/**
 * mariadb函数类型节点
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class ShellMariadbFunctionsTreeItem extends ShellDBFunctionGroupTreeItem<ShellDBObjectGroupTreeItemValue, MariadbFunction, ShellMariadbClient, ShellMariadbDatabaseTreeItem> {

    /**
     * 构造函数类型节点
     *
     * @param treeView 树视图
     */
    public ShellMariadbFunctionsTreeItem(RichTreeView treeView) {
        super(treeView);
        this.setValue(new ShellDBObjectGroupTreeItemValue(this, I18nHelper::function, FunctionSVGGlyph::new, this::getObjectSize));
    }

    @Override
    protected List<MariadbFunction> selectItems() {
        return this.client().selectFunctionsSimple(this.dbName(), this.schema());
    }

    @Override
    protected ShellDBFunctionTreeItem<?, MariadbFunction, ShellMariadbClient, ?> createItemNode(MariadbFunction item) {
        return new ShellMariadbFunctionTreeItem(item, this.getTreeView());
    }

    @Override
    protected void updateItemValue(ShellDBFunctionTreeItem<?, MariadbFunction, ShellMariadbClient, ?> node, MariadbFunction item) {
        if (node instanceof ShellMariadbFunctionTreeItem functionItem) {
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
        MariadbFunction function = new MariadbFunction();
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
    //    public void addFunction(MariadbFunction function) {
    //        this.addItem(function);
    //        ShellDBFunctionEventUtil.functionAdded(function, this.parent());
    //    }
}
