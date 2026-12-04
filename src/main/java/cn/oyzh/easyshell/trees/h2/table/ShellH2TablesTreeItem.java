package cn.oyzh.easyshell.trees.h2.table;

import cn.oyzh.easyshell.trees.db.object.ShellDBTableTreeItem;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.event.h2.ShellH2EventUtil;
import cn.oyzh.easyshell.h2.ShellH2Client;
import cn.oyzh.easyshell.h2.table.H2Table;
import cn.oyzh.easyshell.trees.db.group.ShellDBTableGroupTreeItem;
import cn.oyzh.easyshell.trees.db.value.ShellDBObjectGroupTreeItemValue;
import cn.oyzh.easyshell.trees.h2.schema.ShellH2SchemaTreeItem;
import cn.oyzh.easyshell.util.h2.ShellH2ViewFactory;
import cn.oyzh.fx.gui.menu.MenuItemHelper;
import cn.oyzh.fx.gui.svg.glyph.database.TableSVGGlyph;
import cn.oyzh.fx.gui.tree.view.RichTreeView;
import cn.oyzh.i18n.I18nHelper;
import javafx.scene.control.MenuItem;

import java.util.List;

/**
 * H2表类型节点
 *
 * @author oyzh
 * @since 2026-11-02
 */
public class ShellH2TablesTreeItem extends ShellDBTableGroupTreeItem<ShellDBObjectGroupTreeItemValue, H2Table, ShellH2Client, ShellH2SchemaTreeItem> {

    /**
     * 构造表类型节点
     *
     * @param treeView 树视图
     */
    public ShellH2TablesTreeItem(RichTreeView treeView) {
        super(treeView);
        this.setValue(new ShellDBObjectGroupTreeItemValue(this, I18nHelper::table, TableSVGGlyph::new, this::getObjectSize));
    }

    @Override
    protected List<H2Table> selectItems() {
        return this.client().selectTablesSimple(this.dbName(), this.schema());
    }

    @Override
    protected ShellDBTableTreeItem<?, H2Table, ShellH2Client, ?> createItemNode(H2Table item) {
        return new ShellH2TableTreeItem(item, this.getTreeView());
    }

    @Override
    protected void updateItemValue(ShellDBTableTreeItem<?, H2Table, ShellH2Client, ?> node, H2Table item) {
        if (node instanceof ShellH2TableTreeItem tableItem) {
            tableItem.value().copy(item);
        }
    }

    @Override
    protected MenuItem createAddMenuItem() {
        return MenuItemHelper.addTable(() -> ShellH2EventUtil.designTable(this.client(), this.schema(), null));
    }

    @Override
    protected MenuItem createReloadMenuItem() {
        return MenuItemHelper.reloadData(this::reloadChild);
    }

    @Override
    protected void appendMenuItems(List<MenuItem> items) {
        items.add(MenuItemHelper.exportData(() -> ShellH2ViewFactory.exportData(this.client(), null)));
        items.add(MenuItemHelper.importData(() -> ShellH2ViewFactory.importData(this.client())));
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
    public void addTable(H2Table table) {
        if (table == null || StringUtil.isBlank(table.getName())) {
            return;
        }
        for (var child : this.richChildren()) {
            if (child instanceof ShellH2TableTreeItem item
                    && StringUtil.equals(item.tableName(), table.getName())) {
                this.refreshCount();
                return;
            }
        }
        this.addItem(table);
        this.expend();
        this.refreshCount();
    }

    /**
     * 刷新表数量
     */
    public void refreshCount() {
        this.refresh();
    }
}
