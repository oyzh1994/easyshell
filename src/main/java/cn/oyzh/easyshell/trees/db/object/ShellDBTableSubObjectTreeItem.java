package cn.oyzh.easyshell.trees.db.object;

import cn.oyzh.easyshell.trees.db.value.ShellDBTableSubObjectTreeItemValue;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.easyshell.util.db.ShellDBCopyHelper;
import cn.oyzh.fx.db.object.DBNameObject;
import cn.oyzh.fx.plus.gui.menu.MenuItemHelper;
import cn.oyzh.fx.plus.gui.svg.glyph.EditSVGGlyph;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeItem;
import javafx.scene.control.MenuItem;

import java.util.ArrayList;
import java.util.List;

/**
 * 表节点下的子对象叶子节点
 * <p>
 * 承载字段、索引、外键、触发器、检查约束的具体对象；单击跳转到表设计页并选中对应页签与行。
 *
 * @author oyzh
 * @since 2026-12-16
 */
public class ShellDBTableSubObjectTreeItem extends RichTreeItem<ShellDBTableSubObjectTreeItemValue> {

    /**
     * 所属分组节点
     */
    private final ShellDBTableSubGroupTreeItem group;

    /**
     * 子对象模型
     */
    private final DBNameObject value;

    /**
     * 构造表节点子对象叶子节点
     *
     * @param group 所属分组节点
     * @param value 子对象模型
     */
    public ShellDBTableSubObjectTreeItem(ShellDBTableSubGroupTreeItem group, DBNameObject value) {
        super(group.getTreeView());
        this.group = group;
        this.value = value;
        super.setFilterable(false);
        super.setSortable(false);
        this.setValue(new ShellDBTableSubObjectTreeItemValue(this));
    }

    /**
     * 获取所属分组节点
     *
     * @return 所属分组节点
     */
    public ShellDBTableSubGroupTreeItem group() {
        return this.group;
    }

    /**
     * 获取子对象模型
     *
     * @return 子对象模型
     */
    public DBNameObject value() {
        return this.value;
    }

    /**
     * 获取子对象类型
     *
     * @return 子对象类型
     */
    public ShellDBTableSubKind kind() {
        return this.group.kind();
    }

    /**
     * 获取子对象名称
     *
     * @return 子对象名称
     */
    public String itemName() {
        return this.value == null ? null : this.value.getName();
    }

    @Override
    public List<MenuItem> getMenuItems() {
        List<MenuItem> items = new ArrayList<>();
        items.add(MenuItemHelper.menuItem(this.editLabel(), new EditSVGGlyph(), this::openDesign));
        ShellDBTableTreeItem<?, ?, ?, ?> table = this.group.tableItem();
        ShellDBCopyHelper.appendCopyMenu(items, this.itemName(), ShellDBCopyHelper.qualifiedName(
                table.getDialect(), table.dbName(), table.schema(), table.tableName(), this.itemName()));
        return items;
    }

    /**
     * 获取编辑菜单文案
     *
     * @return 编辑菜单文案
     */
    private String editLabel() {
        return switch (this.kind()) {
            case FIELD -> ShellI18nHelper.editField();
            case INDEX -> ShellI18nHelper.editIndex();
            case FOREIGN_KEY -> ShellI18nHelper.editForeignKey();
            case TRIGGER -> ShellI18nHelper.editTrigger();
            case CHECK -> ShellI18nHelper.editCheck();
        };
    }

    /**
     * 打开表设计页并定位到当前子对象
     */
    private void openDesign() {
        this.group.tableItem().design(this.kind().tabId(), this.itemName());
    }

    @Override
    public void onPrimarySingleClick() {
        this.openDesign();
    }
}
