package cn.oyzh.easyshell.trees.oracle.function;

import cn.oyzh.easyshell.event.db.function.ShellDBFunctionEventUtil;
import cn.oyzh.easyshell.oracle.ShellOracleClient;
import cn.oyzh.easyshell.oracle.function.OracleFunction;
import cn.oyzh.easyshell.trees.db.group.ShellDBFunctionGroupTreeItem;
import cn.oyzh.easyshell.trees.db.object.ShellDBFunctionTreeItem;
import cn.oyzh.easyshell.trees.db.value.ShellDBObjectGroupTreeItemValue;
import cn.oyzh.easyshell.trees.oracle.schema.ShellOracleSchemaTreeItem;
import cn.oyzh.fx.gui.svg.glyph.database.FunctionSVGGlyph;
import cn.oyzh.fx.gui.tree.view.RichTreeView;
import cn.oyzh.i18n.I18nHelper;

import java.util.List;

/**
 * Oracle数据库树函数类型节点
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class ShellOracleFunctionsTreeItem extends ShellDBFunctionGroupTreeItem<ShellDBObjectGroupTreeItemValue, OracleFunction, ShellOracleClient, ShellOracleSchemaTreeItem> {

    /**
     * 构造Oracle数据库树函数类型节点
     *
     * @param treeView 树视图
     */
    public ShellOracleFunctionsTreeItem(RichTreeView treeView) {
        super(treeView);
        this.setValue(new ShellDBObjectGroupTreeItemValue(this, I18nHelper::function, FunctionSVGGlyph::new, this::getObjectSize));
    }

    @Override
    protected List<OracleFunction> selectItems() {
        return this.client().selectFunctionsSimple(this.dbName(), this.schema());
    }

    @Override
    protected ShellDBFunctionTreeItem<?, OracleFunction, ShellOracleClient, ?> createItemNode(OracleFunction item) {
        return new ShellOracleFunctionTreeItem(item, this.getTreeView());
    }

    @Override
    protected void updateItemValue(ShellDBFunctionTreeItem<?, OracleFunction, ShellOracleClient, ?> node, OracleFunction item) {
        if (node instanceof ShellOracleFunctionTreeItem functionItem) {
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
        OracleFunction function = new OracleFunction();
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
    //    public void addFunction(OracleFunction function) {
    //        this.addItem(function);
    //        ShellDBFunctionEventUtil.functionAdded(function, this.parent());
    //    }
}
