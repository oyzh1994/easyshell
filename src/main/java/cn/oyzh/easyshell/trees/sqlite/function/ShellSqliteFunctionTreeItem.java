package cn.oyzh.easyshell.trees.sqlite.function;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db.info.ShellInfoDefinition;
import cn.oyzh.easyshell.sqlite.ShellSqliteClient;
import cn.oyzh.easyshell.sqlite.function.SQLiteFunction;
import cn.oyzh.easyshell.sqlite.generator.function.SQLiteFunctionCreateSqlGenerator;
import cn.oyzh.easyshell.trees.db.object.ShellDBFunctionTreeItem;
import cn.oyzh.easyshell.trees.db.value.ShellDBObjectTreeItemValue;
import cn.oyzh.fx.db.DBDialect;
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
 * @since 2026-11-03
 */
public class ShellSqliteFunctionTreeItem extends ShellDBFunctionTreeItem<ShellDBObjectTreeItemValue, SQLiteFunction, ShellSqliteClient, ShellSqliteFunctionsTreeItem> {

    /**
     * 构造函数节点
     *
     * @param function 函数对象
     * @param treeView 树视图
     */
    public ShellSqliteFunctionTreeItem(SQLiteFunction function, RichTreeView treeView) {
        super(treeView, function);
        this.setValue(new ShellDBObjectTreeItemValue(this, this::functionName, FunctionSVGGlyph::new));
    }


    // 旧实现：与 connect() 完全等价（仅别名），已统一为基类 connect()，原文注释保留待清理
//    /**
//     * 获取连接信息
//     *
//     * @return 连接信息
//     */
//    public ShellConnect info() {
//        return this.parent().info();
//    }

    // 旧实现：与 connectName() 完全等价（仅别名），已统一为基类 connectName()，原文注释保留待清理
//    /**
//     * 获取连接名称
//     *
//     * @return 连接名称
//     */
//    public String infoName() {
//        return this.parent().infoName();
//    }

    @Override
    protected void doCloneFunction() {
        // SQLite 不支持持久化函数，无克隆入口
    }

    // 旧实现：已由父类 ShellDBFunctionTreeItem 统一实现，原文注释保留待清理。
    //    /**
    //     * 获取函数名称
    //     *
    //     * @return 函数名称
    //     */
    //    public String functionName() {
    //        return this.objectName();
    //    }

    @Override
    public List<MenuItem> getMenuItems() {
        List<MenuItem> items = new ArrayList<>();
        items.add(MenuItemHelper.designFunction(this::design));
        items.add(MenuItemHelper.functionInfo(this::showInfo));
        return items;
    }

    // 旧实现：已由父类 ShellDBFunctionTreeItem#open/#design 统一为模板方法，原文注释保留待清理
    //    @Override
    //    public void open() {
    //        this.design();
    //    }


    // 旧实现：已由父类 ShellDBFunctionTreeItem#open/#design 统一为模板方法，原文注释保留待清理
    //    @Override
    //    public void design() {
    //        ShellDBFunctionEventUtil.designFunction(this.value(), this.parent().parent());
    //    }


    // 已由父类 ShellDBFunctionTreeItem 的统一实现取代，原文注释保留待清理。
//    public void showInfo() {
//        ShellInfoViewFactory.functionInfo(this::loadFunctionInfo);
//    }

    @Override
    protected ShellInfoDefinition loadFunctionInfo() {
        SQLiteFunction function = this.client().<SQLiteFunction>selectFunction(null, null, this.functionName());
        if (function == null) {
            return null;
        }
        ShellInfoDefinition data = ShellInfoDefinition.of(DBDialect.SQLITE, function.getName())
                .definition(StringUtil.blankToDefault(function.getExpression(), function.getDefinition()));
        if (!SQLiteFunction.KIND_BUILTIN.equals(function.getKind())) {
            data.createDefinition(SQLiteFunctionCreateSqlGenerator.createFunction(function));
        }
        return data;
    }

    // 旧实现：已由父类 ShellDBFunctionTreeItem 统一实现，原文注释保留待清理。
    //    @Override
    //    public void cloneObject() {
    //        // SQLite 不支持持久化函数，无克隆入口
    //    }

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
