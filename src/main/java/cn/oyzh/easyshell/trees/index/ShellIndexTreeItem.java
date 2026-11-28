package cn.oyzh.easyshell.trees.index;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db.index.ShellIndexTarget;
import cn.oyzh.easyshell.event.db.index.ShellIndexEventUtil;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.db.DBIndex;
import cn.oyzh.fx.db.util.DBUtil;
import cn.oyzh.fx.gui.menu.MenuItemHelper;
import cn.oyzh.fx.gui.svg.glyph.CopySVGGlyph;
import cn.oyzh.fx.gui.svg.glyph.DeleteSVGGlyph;
import cn.oyzh.fx.gui.svg.glyph.DesignSVGGlyph;
import cn.oyzh.fx.gui.svg.glyph.RenameSVGGlyph;
import cn.oyzh.fx.gui.tree.view.RichTreeItem;
import cn.oyzh.fx.gui.tree.view.RichTreeView;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.menu.FXMenuItem;
import cn.oyzh.fx.plus.window.StageManager;
import cn.oyzh.i18n.I18nHelper;
import javafx.scene.control.MenuItem;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * 数据库树索引节点
 * <p>
 * 各数据库共用此节点，索引数据与操作由 {@link ShellIndexTarget} 提供。
 *
 * @author oyzh
 * @since 2026-11-28
 */
public class ShellIndexTreeItem extends RichTreeItem<ShellIndexTreeItemValue> {

    /**
     * 当前值
     */
    private final DBIndex value;

    /**
     * 索引设计目标
     */
    private final ShellIndexTarget target;

    /**
     * 获取索引值
     *
     * @return 索引值
     */
    public DBIndex value() {
        return value;
    }

    /**
     * 构造数据库树索引节点
     *
     * @param index    索引
     * @param treeView 树视图
     * @param target   索引设计目标
     */
    public ShellIndexTreeItem(DBIndex index, RichTreeView treeView, ShellIndexTarget target) {
        super(treeView);
        super.setFilterable(true);
        this.value = index;
        this.target = target;
        this.setValue(new ShellIndexTreeItemValue(this));
    }

    @Override
    public ShellIndexesTreeItem parent() {
        return (ShellIndexesTreeItem) super.parent();
    }

    /**
     * 获取索引设计目标
     *
     * @return 索引设计目标
     */
    public ShellIndexTarget target() {
        return target;
    }

    /**
     * 获取索引名称
     *
     * @return 索引名称
     */
    public String indexName() {
        return this.value.getName();
    }

    /**
     * 获取所属表名称
     *
     * @return 表名称
     */
    public String tableName() {
        return this.value.getTableName();
    }

    @Override
    public List<MenuItem> getMenuItems() {
        List<MenuItem> items = new ArrayList<>();
        FXMenuItem design = new FXMenuItem(new DesignSVGGlyph(), ShellI18nHelper.designIndex(), this::design);
        items.add(design);
        FXMenuItem rename = new FXMenuItem(new RenameSVGGlyph(), ShellI18nHelper.renameIndex(), this::rename);
        items.add(rename);
        FXMenuItem delete = new FXMenuItem(new DeleteSVGGlyph(), I18nHelper.deleteIndex(), this::delete);
        items.add(delete);
        items.add(MenuItemHelper.separator());
        FXMenuItem clone = new FXMenuItem(new CopySVGGlyph(), ShellI18nHelper.cloneIndex(), this::cloneIndex);
        items.add(clone);
        FXMenuItem refresh = MenuItemHelper.refreshData(this::refreshIndex);
        items.add(refresh);
        return items;
    }

    /**
     * 设计索引
     */
    private void design() {
        ShellIndexEventUtil.designIndex(this.target, this.value);
    }

    /**
     * 刷新索引
     */
    private void refreshIndex() {
        this.target.reloadIndexes();
    }

    @Override
    public void rename() {
        try {
            String newName = MessageBox.prompt(I18nHelper.pleaseInputName(), this.indexName(), this.getWindow());
            // 名称为null或者跟当前名称相同，则忽略
            if (newName == null || Objects.equals(newName, this.indexName())) {
                return;
            }
            // 检查名称
            if (StringUtil.isBlank(newName)) {
                MessageBox.warn(I18nHelper.pleaseInputContent(), this.getWindow());
                return;
            }
            String oldName = this.indexName();
            this.target.renameIndex(oldName, newName, this.tableName());
            // 先记录旧名称再更新节点值，避免异步事件读取到新名称
            ShellIndexEventUtil.renameIndex(this.target, this.value, newName);
            this.value.setName(newName);
            this.refresh();
        } catch (Exception ex) {
            MessageBox.exception(ex, this.getWindow());
        }
    }

    /**
     * 克隆索引
     */
    private void cloneIndex() {
        StageManager.showMask(this.getWindow(), this::doCloneIndex);
    }

    /**
     * 执行克隆索引
     */
    private void doCloneIndex() {
        try {
            String newName = this.indexName() + DBUtil.genCloneName();
            this.target.cloneIndex(this.indexName(), newName, this.tableName());
            this.target.reloadIndexes();
        } catch (Exception ex) {
            MessageBox.exception(ex, this.getWindow());
        }
    }

    @Override
    public void delete() {
        if (!MessageBox.confirm(ShellI18nHelper.confirmDeleteIndex(this.indexName()), this.getWindow())) {
            return;
        }
        try {
            this.target.dropIndex(this.indexName(), this.tableName());
            ShellIndexEventUtil.dropIndex(this.target, this.value);
            super.remove();
        } catch (Exception ex) {
            MessageBox.exception(ex, this.getWindow());
        }
    }

    @Override
    public void onPrimaryDoubleClick() {
        this.design();
    }
}
