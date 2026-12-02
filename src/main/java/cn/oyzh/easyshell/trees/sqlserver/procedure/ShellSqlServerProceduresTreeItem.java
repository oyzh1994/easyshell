package cn.oyzh.easyshell.trees.sqlserver.procedure;

import cn.oyzh.easyshell.trees.db.object.ShellDBProcedureTreeItem;
import cn.oyzh.easyshell.event.sqlserver.ShellSqlServerEventUtil;
import cn.oyzh.easyshell.sqlserver.ShellSqlServerClient;
import cn.oyzh.easyshell.sqlserver.procedure.SqlServerProcedure;
import cn.oyzh.easyshell.trees.db.group.ShellDBProcedureGroupTreeItem;
import cn.oyzh.easyshell.trees.db.value.ShellDBObjectGroupTreeItemValue;
import cn.oyzh.easyshell.trees.sqlserver.schema.ShellSqlServerSchemaTreeItem;
import cn.oyzh.fx.gui.menu.MenuItemHelper;
import cn.oyzh.fx.gui.svg.glyph.database.ProcedureSVGGlyph;
import cn.oyzh.fx.gui.tree.view.RichTreeView;
import cn.oyzh.i18n.I18nHelper;
import javafx.scene.control.MenuItem;

import java.util.List;

/**
 * SqlServer数据库树过程类型节点
 *
 * @author oyzh
 * @since 2026-09-02
 */
public class ShellSqlServerProceduresTreeItem extends ShellDBProcedureGroupTreeItem<ShellDBObjectGroupTreeItemValue, SqlServerProcedure, ShellSqlServerClient, ShellSqlServerSchemaTreeItem> {

    /**
     * 构造SqlServer数据库树过程类型节点
     *
     * @param treeView 树视图
     */
    public ShellSqlServerProceduresTreeItem(RichTreeView treeView) {
        super(treeView);
        this.setValue(new ShellDBObjectGroupTreeItemValue(this, I18nHelper::procedure, ProcedureSVGGlyph::new, this::getObjectSize));
    }

    @Override
    protected List<SqlServerProcedure> selectItems() {
        return this.client().selectProceduresSimple(this.dbName());
    }

    @Override
    protected ShellDBProcedureTreeItem<?, SqlServerProcedure, ShellSqlServerClient, ?> createItemNode(SqlServerProcedure item) {
        return new ShellSqlServerProcedureTreeItem(item, this.getTreeView());
    }

    @Override
    protected void updateItemValue(ShellDBProcedureTreeItem<?, SqlServerProcedure, ShellSqlServerClient, ?> node, SqlServerProcedure item) {
        if (node instanceof ShellSqlServerProcedureTreeItem procedureItem) {
            procedureItem.value().copy(item);
        }
    }

    @Override
    protected MenuItem createAddMenuItem() {
        return MenuItemHelper.addProcedure(this::addProcedure);
    }

    /**
     * 新增过程
     */
    private void addProcedure() {
        SqlServerProcedure procedure = new SqlServerProcedure();
        procedure.setSchema(this.dbName());
        ShellSqlServerEventUtil.designProcedure(procedure, this.parent());
    }

    /**
     * 获取过程数量
     *
     * @return 过程数量
     */
    public Integer getProcedureSize() {
        return this.getObjectSize();
    }

    /**
     * 新增过程并刷新排序
     *
     * @param procedure 过程对象
     */
    public void addProcedure(SqlServerProcedure procedure) {
        this.addItem(procedure);
    }
}
