package cn.oyzh.easyshell.oracle.trees.root;

import cn.oyzh.easyshell.trees.db.ShellDBScopeItem;
import cn.oyzh.fx.gui.menu.MenuItemHelper;
import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.oracle.ShellOracleClient;
import cn.oyzh.easyshell.oracle.object.OracleSchema;
import cn.oyzh.easyshell.trees.db.value.ShellDBRootTreeItemValue;
import cn.oyzh.easyshell.oracle.trees.ShellOracleTreeView;
import cn.oyzh.easyshell.oracle.trees.schema.ShellOracleSchemaTreeItem;
import cn.oyzh.easyshell.oracle.util.ShellOracleViewFactory;
import cn.oyzh.fx.gui.svg.glyph.database.SchemaSVGGlyph;
import cn.oyzh.fx.plus.window.StageAdapter;
import cn.oyzh.i18n.I18nHelper;

import java.util.ArrayList;
import java.util.List;
import javafx.scene.control.MenuItem;
import javafx.scene.control.TreeItem;

/**
 * Oracle数据库树根节点
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class ShellOracleRootTreeItem extends ShellDBTreeItem<ShellDBRootTreeItemValue, ShellOracleClient> implements ShellDBScopeItem {

    /**
     * 构造Oracle数据库树根节点
     *
     * @param treeView 树视图
     */
    public ShellOracleRootTreeItem(ShellOracleTreeView treeView) {
        super(treeView);
        this.setValue(new ShellDBRootTreeItemValue(I18nHelper::schema, SchemaSVGGlyph::new));
    }

    /**
     * 加载Scopes
     *
     * @return 结果集合
     */
    protected List<OracleSchema> loadScopes() {
        return this.client().selectSchemas();
    }

    /**
     * 加载作用域
     *
     * @param name 名称
     * @return 处理结果
     */
    protected OracleSchema loadScope(String name) {
        return this.client().schema(null, name);
    }

    /**
     * 创建作用域节点
     *
     * @param scope 作用域
     * @return 处理结果
     */
    protected ShellOracleSchemaTreeItem createScopeNode(OracleSchema scope) {
        return new ShellOracleSchemaTreeItem(scope, this.getTreeView());
    }

    /**
     * 获取show添加作用域
     *
     * @return 结果字符串
     */
    protected String showAddScope() {
        StageAdapter adapter = ShellOracleViewFactory.addSchema(this);
        return adapter == null ? null : adapter.getProp("databaseName");
    }

    @Override
    public void loadChild() {
        this.clearChild();
        List<TreeItem<?>> list = new ArrayList<>();
        for (OracleSchema scope : this.loadScopes()) {
            TreeItem<?> node = this.createScopeNode(scope);
            if (node != null) {
                list.add(node);
            }
        }
        this.setChild(list);
        this.expend();
        this.doFilter();
        this.doSort();
    }

    @Override
    public void reloadChild() {
        this.loadChild();
    }

    @Override
    public void clearChild() {
        for (TreeItem<?> child : this.unfilteredChildren()) {
            if (child instanceof ShellOracleSchemaTreeItem item) {
                item.closeDB();
            }
        }
        super.clearChild();
    }

    /**
     * 新增模式
     */
    protected void addScope() {
        String name = this.showAddScope();
        if (StringUtil.isNotBlank(name)) {
            this.addScopeNode(name);
        }
    }

    /**
     * 新增模式节点
     *
     * @param name 模式名称
     */
    public void addScopeNode(String name) {
        OracleSchema scope = this.loadScope(name);
        if (scope != null) {
            TreeItem<?> node = this.createScopeNode(scope);
            if (node != null) {
                this.addChild(node);
            }
        }
    }

    @Override
    public List<MenuItem> getMenuItems() {
        List<MenuItem> items = new ArrayList<>();
        items.add(MenuItemHelper.addSchema(this::addScope));
        items.add(MenuItemHelper.reloadSchema(this::reloadChild));
        this.appendMenuItems(items);
        return items;
    }

    /**
     * 追加其他菜单
     *
     * @param items 菜单列表
     */
    protected void appendMenuItems(List<MenuItem> items) {
    }

    /**
     * 判断模式是否存在
     *
     * @param dbName 模式名称
     * @return 是否存在
     */
    public boolean existSchema(String dbName) {
        return this.client().existSchema(dbName);
    }

    /**
     * 创建模式
     *
     * @param schema 模式
     */
    public void createSchema(OracleSchema schema) {
        this.client().createSchema(schema);
    }

    /**
     * 修改模式
     *
     * @param schema 模式
     * @return 是否成功
     */
    public boolean alterSchema(OracleSchema schema) {
        return this.client().alterSchema(schema);
    }

    /**
     * 删除模式
     *
     * @param schema 模式名称
     * @return 是否成功
     */
    public boolean dropSchema(String schema) {
        return this.client().dropSchema(this.dbName(), schema);
    }

    /**
     * 添加模式节点
     * <p>
     * 本方言没有库层级，名为 addDatabase 会与库层级的方言钩子混淆，按实际含义改为新增模式。
     *
     * @param schema 模式名称
     */
    public void addSchema(String schema) {
        this.addScopeNode(schema);
    }
}
