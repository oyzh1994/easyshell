package cn.oyzh.easyshell.trees.postgresql.root;

import cn.oyzh.easyshell.postgresql.ShellPostgresqlClient;
import cn.oyzh.easyshell.postgresql.schema.PostgresqlSchema;
import cn.oyzh.easyshell.trees.db.DBScopeTreeItem;
import cn.oyzh.easyshell.trees.db.DBScopeType;
import cn.oyzh.easyshell.trees.db.DBRootTreeItem;
import cn.oyzh.easyshell.trees.db.value.DBRootTreeItemValue;
import cn.oyzh.easyshell.trees.postgresql.ShellPostgresqlTreeView;
import cn.oyzh.easyshell.trees.postgresql.schema.ShellPostgresqlSchemaTreeItem;
import cn.oyzh.easyshell.util.postgresql.ShellPostgresqlViewFactory;
import cn.oyzh.fx.gui.svg.glyph.database.SchemaSVGGlyph;
import cn.oyzh.fx.plus.window.StageAdapter;
import cn.oyzh.i18n.I18nHelper;

import java.util.List;

/**
 * Postgresql数据库树根节点
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class ShellPostgresqlRootTreeItem extends DBRootTreeItem<DBRootTreeItemValue, PostgresqlSchema, ShellPostgresqlClient> {

    /**
     * 构造Postgresql数据库树根节点
     *
     * @param treeView 树视图
     */
    public ShellPostgresqlRootTreeItem(ShellPostgresqlTreeView treeView) {
        super(treeView, DBScopeType.SCHEMA);
        this.setValue(new DBRootTreeItemValue(I18nHelper::schema, SchemaSVGGlyph::new));
    }

    @Override
    protected List<PostgresqlSchema> loadScopes() {
        return this.client().selectSchemas();
    }

    @Override
    protected PostgresqlSchema loadScope(String name) {
        return this.client().schema(name);
    }

    @Override
    protected DBScopeTreeItem<?, PostgresqlSchema, ShellPostgresqlClient, ?> createScopeNode(PostgresqlSchema scope) {
        return new ShellPostgresqlSchemaTreeItem(scope, this.getTreeView());
    }

    @Override
    protected String showAddScope() {
        StageAdapter adapter = ShellPostgresqlViewFactory.addSchema(this);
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
    public void createSchema(PostgresqlSchema schema) {
        this.client().createSchema(schema);
    }

    /**
     * 修改模式
     *
     * @param schema 模式
     * @return 是否成功
     */
    public boolean alterSchema(PostgresqlSchema schema) {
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
