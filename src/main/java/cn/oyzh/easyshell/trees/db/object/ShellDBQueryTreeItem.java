package cn.oyzh.easyshell.trees.db.object;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.domain.ShellQuery;
import cn.oyzh.easyshell.event.db.query.ShellDBQueryEventUtil;
import cn.oyzh.easyshell.internal.ShellBaseClient;
import cn.oyzh.easyshell.store.ShellQueryStore;
import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.easyshell.trees.db.object.ShellDBQueriesTreeItem;
import cn.oyzh.easyshell.trees.db.value.ShellDBQueryTreeItemValue;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.easyshell.util.ShellQueryUtil;
import cn.oyzh.easyshell.util.db.ShellDBCopyHelper;
import cn.oyzh.fx.db.DBClient;
import cn.oyzh.fx.plus.gui.menu.MenuItemHelper;
import cn.oyzh.fx.plus.gui.svg.glyph.CopySVGGlyph;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeView;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.menu.FXMenuItem;
import cn.oyzh.i18n.I18nHelper;
import javafx.scene.control.MenuItem;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * 数据库查询节点
 * <p>
 * 查询保存在本地，克隆、重命名、删除流程统一，打开与事件通知也与方言无关，
 * 因此各方言直接使用本类，不再各自实现一份查询节点。
 *
 * @param <C> 客户端类型
 * @author oyzh
 * @since 2025-11-06
 */
public class ShellDBQueryTreeItem<C extends ShellBaseClient & DBClient>
        extends ShellDBTreeItem<ShellDBQueryTreeItemValue, C> {

    /**
     * 查询对象
     */
    private final ShellQuery value;

    /**
     * 构造查询节点
     *
     * @param treeView 树视图
     * @param value    查询对象
     */
    public ShellDBQueryTreeItem(ShellQuery value, RichTreeView treeView) {
        super(treeView);
        this.value = value;
        this.setValue(new ShellDBQueryTreeItemValue(this));
    }

    /**
     * 获取查询对象
     *
     * @return 查询对象
     */
    public ShellQuery value() {
        return this.value;
    }

    @SuppressWarnings("unchecked")
    @Override
    public ShellDBQueriesTreeItem<C> parent() {
        return (ShellDBQueriesTreeItem<C>) (Object) this.getParent();
    }

    /**
     * 获取查询名称
     *
     * @return 查询名称
     */
    public String queryName() {
        return this.value.getName();
    }

    @Override
    public List<MenuItem> getMenuItems() {
        List<MenuItem> items = new ArrayList<>();
        items.add(MenuItemHelper.openQuery(this::onPrimarySingleClick));
        items.add(MenuItemHelper.renameQuery(this::rename));
        items.add(MenuItemHelper.deleteQuery(this::delete));
        items.add(new FXMenuItem(new CopySVGGlyph(), ShellI18nHelper.cloneQuery(), this::cloneQuery));
        String dbName = StringUtil.isNotBlank(this.value.getDbName()) ? this.value.getDbName() : this.dbName();
        String schema = StringUtil.isNotBlank(this.value.getSchema()) ? this.value.getSchema() : this.schema();
        ShellDBCopyHelper.appendCopyMenu(items, this.queryName(), ShellDBCopyHelper.qualifiedName(
                this.getDialect(), dbName, schema, this.queryName()));
        return items;
    }

    /**
     * 克隆查询
     */
    protected void cloneQuery() {
        ShellQuery query = ShellQueryUtil.cloneQuery(this.value);
        if (ShellQueryStore.INSTANCE.insert(query)) {
            this.parent().addQuery(query);
        } else {
            MessageBox.warn(I18nHelper.operationFail(), this.getWindow());
        }
    }

    @Override
    public void delete() {
        if (!MessageBox.confirm(ShellI18nHelper.confirmDelete(this.queryName()), this.getWindow())) {
            return;
        }
        if (ShellQueryStore.INSTANCE.delete(this.value)) {
            this.onDeleted();
            this.parent().clearQuerySize();
            this.remove();
        } else {
            MessageBox.warn(I18nHelper.operationFail(), this.getWindow());
        }
    }

    /**
     * 删除后回调
     */
    protected void onDeleted() {
        ShellDBQueryEventUtil.queryDeleted(this);
    }

    @Override
    public void rename() {
        String name = MessageBox.prompt(I18nHelper.pleaseInputName(), this.queryName(), this.getWindow());
        // 名称为null或者跟当前名称相同，则忽略
        if (name == null || Objects.equals(name, this.queryName())) {
            return;
        }
        // 检查名称
        if (StringUtil.isBlank(name)) {
            MessageBox.warn(I18nHelper.pleaseInputName(), this.getWindow());
            return;
        }
        String oldName = this.value.getName();
        this.value.setName(name);
        if (ShellQueryStore.INSTANCE.update(this.value)) {
            this.onRenamed(oldName);
            this.refresh();
        } else {
            this.value.setName(oldName);
            MessageBox.warn(I18nHelper.operationFail(), this.getWindow());
        }
    }

    /**
     * 重命名后回调
     *
     * @param oldName 原名称
     */
    protected void onRenamed(String oldName) {
        ShellDBQueryEventUtil.queryRenamed(this, oldName);
    }

    @Override
    public void onPrimarySingleClick() {
        this.openQuery();
    }

    /**
     * 打开查询
     */
    protected void openQuery() {
        ShellDBQueryEventUtil.queryOpen(this.value(), this.scopeItem());
    }

    /**
     * 获取模式名称
     * <p>
     * 优先取查询对象保存的模式名称，历史数据回退到所在节点的作用域名称。
     *
     * @return 模式名称
     */
    public String schema() {
        String schema = this.value().getSchema();
        return schema == null ? this.dbName() : schema;
    }

    /**
     * 获取数据库名称
     *
     * @return 数据库名称
     */
    public String database() {
        return this.value().getDbName();
    }
}
