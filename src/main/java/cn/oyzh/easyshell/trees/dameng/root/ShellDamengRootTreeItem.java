package cn.oyzh.easyshell.trees.dameng.root;

import cn.oyzh.easyshell.dameng.ShellDamengClient;
import cn.oyzh.easyshell.dameng.schema.DamengSchema;
import cn.oyzh.easyshell.trees.db.DBScopeTreeItem;
import cn.oyzh.easyshell.trees.db.DBScopeType;
import cn.oyzh.easyshell.trees.db.DBRootTreeItem;
import cn.oyzh.easyshell.trees.db.value.DBRootTreeItemValue;
import cn.oyzh.easyshell.trees.dameng.ShellDamengTreeView;
import cn.oyzh.easyshell.trees.dameng.schema.ShellDamengSchemaTreeItem;
import cn.oyzh.easyshell.util.dameng.ShellDamengViewFactory;
import cn.oyzh.fx.gui.svg.glyph.database.SchemaSVGGlyph;
import cn.oyzh.fx.plus.window.StageAdapter;
import cn.oyzh.i18n.I18nHelper;

import java.util.List;

/**
 * Dameng数据库树根节点
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class ShellDamengRootTreeItem extends DBRootTreeItem<DBRootTreeItemValue, DamengSchema, ShellDamengClient> {

    /**
     * 构造Dameng数据库树根节点
     *
     * @param treeView 树视图
     */
    public ShellDamengRootTreeItem(ShellDamengTreeView treeView) {
        super(treeView, DBScopeType.SCHEMA);
        this.setValue(new DBRootTreeItemValue(I18nHelper::schema, SchemaSVGGlyph::new));
    }

    @Override
    protected List<DamengSchema> loadScopes() {
        return this.client().selectSchemas();
    }

    @Override
    protected DamengSchema loadScope(String name) {
        return this.client().schema(name);
    }

    @Override
    protected DBScopeTreeItem<?, DamengSchema, ShellDamengClient, ?> createScopeNode(DamengSchema scope) {
        return new ShellDamengSchemaTreeItem(scope, this.getTreeView());
    }

    @Override
    protected String showAddScope() {
        StageAdapter adapter = ShellDamengViewFactory.addSchema(this);
        return adapter == null ? null : adapter.getProp("databaseName");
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
    public void createSchema(DamengSchema schema) {
        this.client().createSchema(schema);
    }

    /**
     * 修改模式
     *
     * @param schema 模式
     * @return 是否成功
     */
    public boolean alterSchema(DamengSchema schema) {
        return this.client().alterSchema(schema);
    }

    /**
     * 删除模式
     *
     * @param dbName 模式名称
     * @return 是否成功
     */
    public boolean dropSchema(String dbName) {
        return this.client().dropSchema(dbName);
    }

    /**
     * 添加模式节点
     *
     * @param schema 模式名称
     */
    public void addDatabase(String schema) {
        this.addScopeNode(schema);
    }
}
