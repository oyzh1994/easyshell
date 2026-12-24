package cn.oyzh.easyshell.trees.db.object;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db.ShellDdlHelper;
import cn.oyzh.easyshell.db.index.ShellIndexTarget;
import cn.oyzh.easyshell.db.info.ShellInfoIndex;
import cn.oyzh.easyshell.db.info.ShellInfoViewFactory;
import cn.oyzh.easyshell.event.db.index.ShellDBIndexEventUtil;
import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBIndexesTreeItem;
import cn.oyzh.easyshell.trees.db.value.ShellDBIndexTreeItemValue;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.easyshell.util.db.ShellDBCopyHelper;
import cn.oyzh.fx.db.index.DBIndex;
import cn.oyzh.fx.db.util.DBUtil;
import cn.oyzh.fx.plus.gui.menu.MenuItemHelper;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeItem;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeView;
import cn.oyzh.fx.plus.information.MessageBox;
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
public class ShellDBIndexTreeItem extends RichTreeItem<ShellDBIndexTreeItemValue> {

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
    public ShellDBIndexTreeItem(DBIndex index, RichTreeView treeView, ShellIndexTarget target) {
        super(treeView);
        super.setFilterable(true);
        this.value = index;
        this.target = target;
        // 索引对象只带名称与所属表，这里补齐库/模式，
        // 否则删除、重命名会按空作用域拼出 "ON null.`表名`"。
        // 只读展示（如树节点渲染测试）没有设计目标，跳过补全即可。
        if (target != null) {
            target.applyIndexScope(index);
        }
        this.setValue(new ShellDBIndexTreeItemValue(this));
    }

    @Override
    public ShellDBIndexesTreeItem parent() {
        return (ShellDBIndexesTreeItem) super.parent();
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
        boolean editable = !(this.target instanceof ShellDBTreeItem<?, ?> targetItem) || targetItem.supportObjectEdit();
        if (editable) {
            items.add(MenuItemHelper.designIndex(this::design));
            items.add(MenuItemHelper.renameIndex(this::rename));
            items.add(MenuItemHelper.deleteIndex(this::delete));
            items.add(MenuItemHelper.separator());
            items.add(MenuItemHelper.cloneIndex(this::cloneIndex));
        }
        items.add(MenuItemHelper.indexInfo(this::showInfo));
        String name = this.indexName();
        ShellDBTreeItem<?, ?> scopeItem = this.target instanceof ShellDBTreeItem<?, ?> item ? item : null;
        String dbName = scopeItem == null ? this.value.getDbName() : scopeItem.dbName();
        String schema = scopeItem == null ? this.value.getSchema() : scopeItem.schema();
        ShellDBCopyHelper.appendCopyMenu(items, name, ShellDBCopyHelper.qualifiedName(
                this.target.getDialect(), dbName, schema, this.tableName(), name));
        return items;
    }

    /**
     * 设计索引
     */
    private void design() {
        ShellDBIndexEventUtil.designIndex(this.target, this.value);
    }

    /**
     * 查看索引信息
     */
    public void showInfo() {
        ShellInfoViewFactory.indexInfo(this::loadIndexInfo);
    }

    /**
     * 加载索引信息数据
     *
     * @return 索引信息数据
     */
    private ShellInfoIndex loadIndexInfo() {
        String type = this.value.getType();
        if (this.value.isUnique()) {
            type = StringUtil.isBlank(type) ? "UNIQUE" : "UNIQUE " + type;
        }
        String columns = this.value.hasColumns()
                ? String.join(", ", this.value.getColumns().stream().map(Object::toString).toList()) : null;
        return ShellInfoIndex.of(this.target.getDialect(), this.indexName())
                .tableName(this.tableName())
                .type(type)
                .method(this.value.getMethod())
                .columns(columns)
                .comment(this.value.getComment())
                .createDefinition(this.target.selectIndexDefinition(this.value));
    }

    @Override
    public void rename() {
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
        StageManager.showMask(StageManager.getFrontWindow(), () -> {
            try {
                this.target.renameIndex(this.value, newName);
                // 先记录旧名称再更新节点值，避免异步事件读取到新名称
                ShellDBIndexEventUtil.renameIndex(this.target, this.value, newName);
                this.value.setName(newName);
                this.refresh();
            } catch (Exception ex) {
                MessageBox.exception(ex, this.getWindow());
            }
        });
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
            String newName = ShellDdlHelper.cloneObjectName(
                    this.indexName(), DBUtil.genCloneName(), this.target.getDialect());
            this.target.cloneIndex(this.value, newName);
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
        StageManager.showMask(StageManager.getFrontWindow(), () -> {
            try {
                this.target.dropIndex(this.value);
                ShellDBIndexEventUtil.dropIndex(this.target, this.value);
                super.remove();
            } catch (Exception ex) {
                MessageBox.exception(ex, this.getWindow());
            }
        });
    }

    @Override
    public void onPrimarySingleClick() {
        this.design();
    }
}
