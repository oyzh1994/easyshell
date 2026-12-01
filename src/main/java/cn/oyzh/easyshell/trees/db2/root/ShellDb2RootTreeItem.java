package cn.oyzh.easyshell.trees.db2.root;

import cn.oyzh.easyshell.db2.ShellDb2Client;
import cn.oyzh.easyshell.db2.schema.Db2Schema;
import cn.oyzh.easyshell.trees.db.DBScopeTreeItem;
import cn.oyzh.easyshell.trees.db.DBScopeType;
import cn.oyzh.easyshell.trees.db.DBRootTreeItem;
import cn.oyzh.easyshell.trees.db.value.DBRootTreeItemValue;
import cn.oyzh.easyshell.trees.db2.ShellDb2TreeView;
import cn.oyzh.easyshell.trees.db2.schema.ShellDb2SchemaTreeItem;
import cn.oyzh.easyshell.util.db2.ShellDb2ViewFactory;
import cn.oyzh.fx.gui.svg.glyph.database.SchemaSVGGlyph;
import cn.oyzh.fx.plus.window.StageAdapter;
import cn.oyzh.i18n.I18nHelper;

import java.util.List;

/**
 * Db2数据库树根节点
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class ShellDb2RootTreeItem extends DBRootTreeItem<DBRootTreeItemValue, Db2Schema, ShellDb2Client> {

    /**
     * 构造Db2数据库树根节点
     *
     * @param treeView 树视图
     */
    public ShellDb2RootTreeItem(ShellDb2TreeView treeView) {
        super(treeView, DBScopeType.SCHEMA);
        this.setValue(new DBRootTreeItemValue(I18nHelper::schema, SchemaSVGGlyph::new));
    }

    @Override
    protected List<Db2Schema> loadScopes() {
        return this.client().selectSchemas();
    }

    @Override
    protected Db2Schema loadScope(String name) {
        return this.client().schema(name);
    }

    @Override
    protected DBScopeTreeItem<?, Db2Schema, ShellDb2Client, ?> createScopeNode(Db2Schema scope) {
        return new ShellDb2SchemaTreeItem(scope, this.getTreeView());
    }

    @Override
    protected String showAddScope() {
        StageAdapter adapter = ShellDb2ViewFactory.addSchema(this);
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
    public void createSchema(Db2Schema schema) {
        this.client().createSchema(schema);
    }

    /**
     * 修改模式
     *
     * @param schema 模式
     * @return 是否成功
     */
    public boolean alterSchema(Db2Schema schema) {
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
