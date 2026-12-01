package cn.oyzh.easyshell.trees.oracle.root;

import cn.oyzh.easyshell.oracle.ShellOracleClient;
import cn.oyzh.easyshell.oracle.schema.OracleSchema;
import cn.oyzh.easyshell.trees.db.DBScopeTreeItem;
import cn.oyzh.easyshell.trees.db.DBScopeType;
import cn.oyzh.easyshell.trees.db.DBRootTreeItem;
import cn.oyzh.easyshell.trees.db.value.DBRootTreeItemValue;
import cn.oyzh.easyshell.trees.oracle.ShellOracleTreeView;
import cn.oyzh.easyshell.trees.oracle.schema.ShellOracleSchemaTreeItem;
import cn.oyzh.easyshell.util.oracle.ShellOracleViewFactory;
import cn.oyzh.fx.gui.svg.glyph.database.SchemaSVGGlyph;
import cn.oyzh.fx.plus.window.StageAdapter;
import cn.oyzh.i18n.I18nHelper;

import java.util.List;

/**
 * Oracle数据库树根节点
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class ShellOracleRootTreeItem extends DBRootTreeItem<DBRootTreeItemValue, OracleSchema, ShellOracleClient> {

    /**
     * 构造Oracle数据库树根节点
     *
     * @param treeView 树视图
     */
    public ShellOracleRootTreeItem(ShellOracleTreeView treeView) {
        super(treeView, DBScopeType.SCHEMA);
        this.setValue(new DBRootTreeItemValue(I18nHelper::schema, SchemaSVGGlyph::new));
    }

    @Override
    protected List<OracleSchema> loadScopes() {
        return this.client().selectSchemas();
    }

    @Override
    protected OracleSchema loadScope(String name) {
        return this.client().schema(name);
    }

    @Override
    protected DBScopeTreeItem<?, OracleSchema, ShellOracleClient, ?> createScopeNode(OracleSchema scope) {
        return new ShellOracleSchemaTreeItem(scope, this.getTreeView());
    }

    @Override
    protected String showAddScope() {
        StageAdapter adapter = ShellOracleViewFactory.addSchema(this);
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
