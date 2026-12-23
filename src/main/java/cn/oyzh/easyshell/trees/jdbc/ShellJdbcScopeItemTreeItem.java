package cn.oyzh.easyshell.trees.jdbc;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db.index.ShellIndexTarget;
import cn.oyzh.easyshell.db.trigger.ShellTriggerTarget;
import cn.oyzh.easyshell.db.type.ShellTypeTarget;
import cn.oyzh.easyshell.jdbc.ShellJdbcClient;
import cn.oyzh.easyshell.trees.db.ShellDBScopeItem;
import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBIndexesTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBTriggersTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBTypesTreeItem;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.index.DBIndex;
import cn.oyzh.fx.db.index.DBIndexBase;
import cn.oyzh.fx.db.param.DBTriggerSelectParam;
import cn.oyzh.fx.db.param.DBTypeSelectParam;
import cn.oyzh.fx.db.trigger.DBTrigger;
import cn.oyzh.fx.db.trigger.DBTriggerBase;
import cn.oyzh.fx.db.type.DBType;
import cn.oyzh.fx.db.type.DBTypeBase;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeItemValue;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeView;

import java.util.List;

/**
 * 通用 JDBC 作用域节点基类。
 * <p>
 * 根节点（单作用域驱动回退）、库节点、模式节点都作为对象列表的作用域宿主，
 * 统一在此实现索引、触发器、类型的查询与编辑目标接口，避免各节点重复代码。
 * 兼容模式的元数据与 DDL 统一委托 {@link ShellJdbcClient} 处理。
 *
 * @param <V> 节点值类型
 * @author oyzh
 * @since 2026-12-17
 */
public abstract class ShellJdbcScopeItemTreeItem<V extends RichTreeItemValue>
        extends ShellDBTreeItem<V, ShellJdbcClient>
        implements ShellDBScopeItem, ShellJdbcScopeTreeItem,
        ShellIndexTarget, ShellTriggerTarget, ShellTypeTarget {

    /**
     * 构造通用 JDBC 作用域节点
     *
     * @param treeView 树视图
     */
    protected ShellJdbcScopeItemTreeItem(RichTreeView treeView) {
        super(treeView);
    }

    @Override
    public ShellJdbcTreeView getTreeView() {
        return (ShellJdbcTreeView) super.getTreeView();
    }

    /**
     * 通用 JDBC 兼容协议只提供元数据查询与 SQL 执行，不提供方言级对象设计/新增/重命名/删除/克隆。
     *
     * @return false
     */
    @Override
    public boolean supportObjectEdit() {
        return false;
    }

    @Override
    public boolean supportFunctionRename() {
        return false;
    }

    @Override
    public boolean supportFunctionDrop() {
        return false;
    }

    @Override
    public boolean supportFunctionClone() {
        return false;
    }

    // ===== 索引能力 =====

    @Override
    public String indexScope() {
        return StringUtil.isNotBlank(this.schema()) ? this.schema() : this.dbName();
    }

    @Override
    public List<? extends DBIndex> selectIndexes() {
        return this.client().selectIndexes(this.client().indexesParam(this.dbName(), this.schema(), null));
    }

    @Override
    public String selectIndexDefinition(DBIndex index) {
        if (index == null) {
            return null;
        }
        DBIndex object = this.client().index(this.dbName(), this.schema(), index.getName());
        object.setTableName(index.getTableName());
        if (CollectionUtil.isNotEmpty(index.getColumns())) {
            object.setColumns(index.getColumns());
            object.setUnique(index.isUnique());
            object.setWhere(index.getWhere());
        }
        return this.client().selectIndexDefinition(object);
    }

    @Override
    public void executeIndexSql(List<String> sqlList) {
        this.client().executeIndexSql(this.dbName(), this.schema(), sqlList);
    }

    @Override
    public boolean existIndex(String indexName) {
        return this.client().existIndex(this.client().index(this.dbName(), this.schema(), indexName));
    }

    @Override
    public void dropIndex(DBIndex index) {
        this.client().dropIndex(index);
    }

    @Override
    public DBIndex newIndex() {
        DBIndex index = new DBIndexBase(DBDialect.JDBC);
        index.setDbName(this.dbName());
        index.setSchema(this.schema());
        return index;
    }

    @Override
    public void reloadIndexes() {
        ShellDBIndexesTreeItem child = this.getIndexTypeChild();
        if (child == null) {
            return;
        }
        if (child.isLoaded()) {
            child.reloadChild();
        } else {
            child.refresh();
        }
    }

    // ===== 触发器能力 =====

    @Override
    public String triggerScope() {
        return StringUtil.isNotBlank(this.schema()) ? this.schema() : this.dbName();
    }

    @Override
    public List<? extends DBTrigger> selectTriggers() {
        return this.client().selectTriggers(DBTriggerSelectParam.of(this.dbName(), this.schema(), null));
    }

    @Override
    public String triggerDefinition(DBTrigger trigger) {
        if (trigger == null) {
            return null;
        }
        String definition = trigger.getDefinition();
        return StringUtil.isNotBlank(definition) ? definition : trigger.getCreateDefinition();
    }

    @Override
    public void executeTriggerSql(List<String> sqlList) {
        this.client().executeTriggerSql(this.dbName(), this.schema(), sqlList);
    }

    @Override
    public boolean existTrigger(String triggerName) {
        return this.client().existTrigger(this.client().trigger(this.dbName(), this.schema(), triggerName));
    }

    @Override
    public void dropTrigger(DBTrigger trigger) {
        this.client().dropTrigger(trigger);
    }

    @Override
    public DBTrigger newTrigger() {
        DBTrigger trigger = new DBTriggerBase(DBDialect.JDBC);
        trigger.setDbName(this.dbName());
        trigger.setSchema(this.schema());
        return trigger;
    }

    @Override
    public void reloadTriggers() {
        ShellDBTriggersTreeItem child = this.getTriggerTypeChild();
        if (child == null) {
            return;
        }
        if (child.isLoaded()) {
            child.reloadChild();
        } else {
            child.refresh();
        }
    }

    // ===== 类型能力 =====

    @Override
    public String typeScope() {
        return this.schema();
    }

    @Override
    public String typeDbName() {
        return this.dbName();
    }

    @Override
    public List<? extends DBType> selectTypes() {
        return this.client().selectTypes(new DBTypeSelectParam(this.dbName(), this.schema()));
    }

    @Override
    public String showCreateType(String typeName) {
        return this.client().showCreateType(this.client().type(this.dbName(), this.schema(), typeName));
    }

    @Override
    public void executeTypeSql(List<String> sqlList) {
        this.client().executeTypeSql(this.dbName(), this.schema(), sqlList);
    }

    @Override
    public boolean existType(String typeName) {
        return this.client().existType(this.client().type(this.dbName(), this.schema(), typeName));
    }

    @Override
    public void dropType(String typeName, String objectType) {
        DBType type = this.client().type(this.dbName(), this.schema(), typeName);
        type.setObjectType(objectType);
        this.client().dropType(type);
    }

    @Override
    public DBType newType() {
        DBType type = new DBTypeBase(DBDialect.JDBC);
        type.setDbName(this.dbName());
        type.setSchema(this.schema());
        return type;
    }

    @Override
    public void reloadTypes() {
        ShellDBTypesTreeItem child = this.getTypeListChild();
        if (child == null) {
            return;
        }
        if (child.isLoaded()) {
            child.reloadChild();
        } else {
            child.refresh();
        }
    }
}
