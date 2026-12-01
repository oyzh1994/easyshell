package cn.oyzh.easyshell.trees.mariadb.root;

import cn.oyzh.easyshell.mariadb.ShellMariadbClient;
import cn.oyzh.easyshell.mariadb.database.MariadbDatabase;
import cn.oyzh.easyshell.trees.db.DBScopeTreeItem;
import cn.oyzh.easyshell.trees.db.DBScopeType;
import cn.oyzh.easyshell.trees.db.DBRootTreeItem;
import cn.oyzh.easyshell.trees.db.value.DBRootTreeItemValue;
import cn.oyzh.easyshell.trees.mariadb.ShellMariadbTreeView;
import cn.oyzh.easyshell.trees.mariadb.database.ShellMariadbDatabaseTreeItem;
import cn.oyzh.easyshell.util.mariadb.ShellMariadbViewFactory;
import cn.oyzh.fx.gui.svg.glyph.database.DatabaseSVGGlyph;
import cn.oyzh.fx.plus.window.StageAdapter;
import cn.oyzh.i18n.I18nHelper;

import java.util.List;

/**
 * mariadb树根节点
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class ShellMariadbRootTreeItem extends DBRootTreeItem<DBRootTreeItemValue, MariadbDatabase, ShellMariadbClient> {

    /**
     * 构造mariadb树根节点
     *
     * @param treeView 树视图
     */
    public ShellMariadbRootTreeItem(ShellMariadbTreeView treeView) {
        super(treeView, DBScopeType.DATABASE);
        this.setValue(new DBRootTreeItemValue(I18nHelper::database, DatabaseSVGGlyph::new));
    }

    @Override
    protected List<MariadbDatabase> loadScopes() {
        return this.client().databases();
    }

    @Override
    protected MariadbDatabase loadScope(String name) {
        return this.client().database(name);
    }

    @Override
    protected DBScopeTreeItem<?, MariadbDatabase, ShellMariadbClient, ?> createScopeNode(MariadbDatabase scope) {
        return new ShellMariadbDatabaseTreeItem(scope, this.getTreeView());
    }

    @Override
    protected String showAddScope() {
        StageAdapter adapter = ShellMariadbViewFactory.addDatabase(this);
        return adapter == null ? null : adapter.getProp("databaseName");
    }

    /**
     * 数据库是否存在
     *
     * @param dbName 数据库名称
     * @return 是否存在
     */
    public boolean existDatabase(String dbName) {
        return this.client().existDatabase(dbName);
    }

    /**
     * 创建数据库
     *
     * @param database 数据库对象
     */
    public void createDatabase(MariadbDatabase database) {
        this.client().createDatabase(database);
    }

    /**
     * 修改数据库
     *
     * @param database 数据库对象
     * @return 是否修改成功
     */
    public boolean alterDatabase(MariadbDatabase database) {
        return this.client().alterDatabase(database);
    }

    /**
     * 获取数据库排序规则
     *
     * @param dbName 数据库名称
     * @return 排序规则
     */
    public String databaseCollation(String dbName) {
        return this.client().databaseCollation(dbName);
    }

    /**
     * 删除数据库
     *
     * @param dbName 数据库名称
     * @return 是否删除成功
     */
    public boolean dropDatabase(String dbName) {
        return this.client().dropDatabase(dbName);
    }

    /**
     * 新增数据库节点
     *
     * @param databaseName 数据库名称
     */
    public void addDatabase(String databaseName) {
        this.addScopeNode(databaseName);
    }
}
