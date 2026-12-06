package cn.oyzh.easyshell.trees.sqlite.function;

import cn.oyzh.easyshell.event.db.function.ShellDBFunctionEventUtil;
import cn.oyzh.easyshell.trees.db.object.ShellDBFunctionTreeItem;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.sqlite.ShellSqliteClient;
import cn.oyzh.easyshell.sqlite.function.SQLiteFunction;
import cn.oyzh.easyshell.trees.db.group.ShellDBFunctionGroupTreeItem;
import cn.oyzh.easyshell.trees.db.value.ShellDBObjectGroupTreeItemValue;
import cn.oyzh.easyshell.trees.sqlite.root.ShellSqliteRootTreeItem;
import cn.oyzh.fx.gui.menu.MenuItemHelper;
import cn.oyzh.fx.gui.svg.glyph.database.FunctionSVGGlyph;
import cn.oyzh.fx.gui.tree.view.RichTreeView;
import cn.oyzh.i18n.I18nHelper;
import javafx.scene.control.MenuItem;

import java.util.List;

/**
 * SQLite函数类型节点
 *
 * @author oyzh
 * @since 2026-11-03
 */
public class ShellSqliteFunctionsTreeItem extends ShellDBFunctionGroupTreeItem<ShellDBObjectGroupTreeItemValue, SQLiteFunction, ShellSqliteClient, ShellSqliteRootTreeItem> {

    /**
     * 构造函数类型节点
     *
     * @param treeView 树视图
     */
    public ShellSqliteFunctionsTreeItem(RichTreeView treeView) {
        super(treeView);
        this.setValue(new ShellDBObjectGroupTreeItemValue(this, I18nHelper::function, FunctionSVGGlyph::new, this::getObjectSize));
    }

    @Override
    protected List<SQLiteFunction> selectItems() {
        return this.client().<SQLiteFunction>selectFunctions(null, null);
    }

    @Override
    protected ShellDBFunctionTreeItem<?, SQLiteFunction, ShellSqliteClient, ?> createItemNode(SQLiteFunction item) {
        return new ShellSqliteFunctionTreeItem(item, this.getTreeView());
    }

    // 旧实现：已由父类 ShellDBFunctionGroupTreeItem#createAddMenuItem 统一为模板方法，原文注释保留待清理
    //    @Override
    //    protected MenuItem createAddMenuItem() {
    //        return MenuItemHelper.addFunction(() -> ShellDBFunctionEventUtil.designFunction(null, this.parent()));
    //    }

    /**
     * 新增函数
     */
    @Override
    protected void addFunction() {
        ShellDBFunctionEventUtil.designFunction(null, this.parent());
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
    public void addFunction(SQLiteFunction function) {
        if (function == null || StringUtil.isBlank(function.getName())) {
            return;
        }
        this.addItem(function);
        ShellDBFunctionEventUtil.functionAdded(function, this.parent());
    }
}
