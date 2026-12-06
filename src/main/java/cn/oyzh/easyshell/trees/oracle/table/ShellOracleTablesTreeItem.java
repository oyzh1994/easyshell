package cn.oyzh.easyshell.trees.oracle.table;

import cn.oyzh.easyshell.event.db.table.ShellDBTableEventUtil;
import cn.oyzh.easyshell.trees.db.object.ShellDBTableTreeItem;
import cn.oyzh.easyshell.oracle.ShellOracleClient;
import cn.oyzh.easyshell.oracle.table.OracleTable;
import cn.oyzh.easyshell.trees.db.group.ShellDBTableGroupTreeItem;
import cn.oyzh.easyshell.trees.db.value.ShellDBObjectGroupTreeItemValue;
import cn.oyzh.easyshell.trees.oracle.schema.ShellOracleSchemaTreeItem;
import cn.oyzh.easyshell.util.oracle.ShellOracleViewFactory;
import cn.oyzh.fx.gui.menu.MenuItemHelper;
import cn.oyzh.fx.gui.svg.glyph.database.TableSVGGlyph;
import cn.oyzh.fx.gui.tree.view.RichTreeView;
import cn.oyzh.i18n.I18nHelper;
import javafx.scene.control.MenuItem;

import java.util.List;

/**
 * Oracle数据库树表类型节点
 *
 * @author oyzh
 * @since 2026-09-02
 */
public class ShellOracleTablesTreeItem extends ShellDBTableGroupTreeItem<ShellDBObjectGroupTreeItemValue, OracleTable, ShellOracleClient, ShellOracleSchemaTreeItem> {

    /**
     * 构造Oracle数据库树表类型节点
     *
     * @param treeView 树视图
     */
    public ShellOracleTablesTreeItem(RichTreeView treeView) {
        super(treeView);
        this.setValue(new ShellDBObjectGroupTreeItemValue(this, I18nHelper::table, TableSVGGlyph::new, this::getObjectSize));
    }

    @Override
    protected List<OracleTable> selectItems() {
        return this.client().selectTablesSimple(null, this.dbName());
    }

    @Override
    protected ShellDBTableTreeItem<?, OracleTable, ShellOracleClient, ?> createItemNode(OracleTable item) {
        return new ShellOracleTableTreeItem(item, this.getTreeView());
    }

    @Override
    protected void updateItemValue(ShellDBTableTreeItem<?, OracleTable, ShellOracleClient, ?> node, OracleTable item) {
        if (node instanceof ShellOracleTableTreeItem tableItem) {
            tableItem.value().copy(item);
        }
    }

    // 旧实现：已由父类 ShellDBTableGroupTreeItem#createAddMenuItem 统一为模板方法，原文注释保留待清理
    //    @Override
    //    protected MenuItem createAddMenuItem() {
    //        return MenuItemHelper.addTable(this::addTable);
    //    }

    // 旧实现：已由父类 ShellDBTableGroupTreeItem#createReloadMenuItem 统一为模板方法，原文注释保留待清理
    //    @Override
    //    protected MenuItem createReloadMenuItem() {
    //        return MenuItemHelper.reloadData(this::reloadChild);
    //    }

    // 旧实现：已由父类 ShellDBTableGroupTreeItem#appendMenuItems 统一为模板方法，原文注释保留待清理
    //    @Override
    //    protected void appendMenuItems(List<MenuItem> items) {
    //        items.add(MenuItemHelper.exportData(this::exportData));
    //        items.add(MenuItemHelper.importData(this::importData));
    //    }

    // 旧实现：已由父类 ShellDBTableGroupTreeItem#exportData 统一为模板方法，原文注释保留待清理
    //    @Override
    //    protected void exportData() {
    //        ShellOracleViewFactory.exportData(this.client(), this.dbName(), null);
    //    }

    // 旧实现：已由父类 ShellDBTableGroupTreeItem#importData 统一为模板方法，原文注释保留待清理
    //    @Override
    //    protected void importData() {
    //        ShellOracleViewFactory.importData(this.client(), this.dbName());
    //    }

    /**
     * 新增表
     */
    @Override
    protected void addTable() {
        OracleTable table = new OracleTable();
        table.setDbName(this.dbName());
        table.setSchema(this.schema());
        ShellDBTableEventUtil.designTable(table, this.parent());
    }

    /**
     * 获取表数量
     *
     * @return 表数量
     */
    public Integer getTableSize() {
        return this.getObjectSize();
    }

    /**
     * 新增表并刷新排序
     *
     * @param table 表对象
     */
    public void addTable(OracleTable table) {
        this.addItem(table);
        ShellDBTableEventUtil.tableAdded(table, this.parent());
    }
}
