package cn.oyzh.easyshell.trees.sqlserver.view;

import cn.oyzh.fx.db.param.ShellRecordUpdateParam;
import cn.oyzh.fx.db.param.ShellRecordInsertParam;
import cn.oyzh.fx.db.param.ShellRecordDeleteParam;
import cn.oyzh.common.dto.Paging;
import cn.oyzh.easyshell.db.info.ShellInfoDefinition;
import cn.oyzh.easyshell.db.info.ShellInfoViewFactory;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.param.ShellRecordSelectParam;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.event.sqlserver.ShellSqlServerEventUtil;
import cn.oyzh.easyshell.sqlserver.ShellSqlServerClient;
import cn.oyzh.easyshell.sqlserver.column.SqlServerColumn;
import cn.oyzh.easyshell.sqlserver.record.SqlServerRecord;
import cn.oyzh.easyshell.sqlserver.record.SqlServerRecordFilter;
import cn.oyzh.easyshell.sqlserver.record.SqlServerRecordPrimaryKey;
import cn.oyzh.easyshell.sqlserver.view.SqlServerView;
import cn.oyzh.easyshell.trees.db.object.ShellDBViewTreeItem;
import cn.oyzh.easyshell.trees.db.value.ShellDBObjectTreeItemValue;
import cn.oyzh.easyshell.trees.sqlserver.schema.ShellSqlServerSchemaTreeItem;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.record.DBRecordData;
import cn.oyzh.fx.db.util.DBColumnUtil;
import cn.oyzh.fx.db.util.DBUtil;
import cn.oyzh.fx.gui.svg.glyph.database.ViewSVGGlyph;
import cn.oyzh.fx.gui.tree.view.RichTreeView;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.window.StageManager;

import java.util.List;

/**
 * SqlServer数据库树视图节点
 *
 * @author oyzh
 * @since 2026-09-02
 */
public class ShellSqlServerViewTreeItem extends ShellDBViewTreeItem<ShellDBObjectTreeItemValue, SqlServerView, ShellSqlServerClient, ShellSqlServerViewsTreeItem> {

    /**
     * 构造SqlServer数据库树视图节点
     *
     * @param view     视图
     * @param treeView 树视图
     */
    public ShellSqlServerViewTreeItem(SqlServerView view, RichTreeView treeView) {
        super(treeView, view);
        this.setValue(new ShellDBObjectTreeItemValue(this, this::viewName, ViewSVGGlyph::new));
    }


    /**
     * 获取视图名称
     *
     * @return 视图名称
     */
    public String viewName() {
        return this.objectName();
    }

    /**
     * 获取模式名称
     *
     * @return 模式名称
     */
    public String schema() {
        return this.dbName();
    }

    /**
     * 获取所属数据库名称
     *
     * @return 数据库名称
     */
    public String databaseName() {
        ShellSqlServerSchemaTreeItem item = this.scopeItem();
        return item == null ? null : item.databaseName();
    }

    /**
     * 获取连接信息
     *
     * @return 连接信息
     */
    public ShellConnect info() {
        return this.parent().info();
    }

    /**
     * 获取连接名称
     *
     * @return 连接名称
     */
    public String infoName() {
        return this.parent().infoName();
    }

    /**
     * 获取所属模式节点
     *
     * @return 模式节点
     */
    public ShellSqlServerSchemaTreeItem dbItem() {
        return this.parent().parent();
    }

    @Override
    public void open() {
        ShellSqlServerEventUtil.viewOpen(this, this.dbItem());
    }

    @Override
    public void design() {
        ShellSqlServerEventUtil.designView(this.value(), this.dbItem());
    }

    @Override
    protected String confirmDeleteMessage() {
        return ShellI18nHelper.confirmDeleteView(this.viewName());
    }

    @Override
    protected void dropObject() {
        this.dbItem().dropView(this.value());
    }

    @Override
    protected void onDropped() {
        ShellSqlServerEventUtil.dropView(this);
    }

    @Override
    protected void renameObject(String oldName, String newName) {
        this.dbItem().renameView(oldName, newName);
    }

    @Override
    protected void onRenamed(String oldName, String newName) {
        ShellSqlServerEventUtil.viewRenamed(oldName, newName, this.dbItem());
    }

    @Override
    public void cloneObject() {
        StageManager.showMask(this.getWindow(), this::doCloneView);
    }

    /**
     * 执行克隆视图
     */
    private void doCloneView() {
        try {
            String cloneView = this.viewName() + DBUtil.genCloneName();
            this.dbItem().cloneView(this.viewName(), cloneView);
            SqlServerView view = this.dbItem().selectView(cloneView);
            this.parent().addView(view);
        } catch (Exception ex) {
            MessageBox.exception(ex, this.getWindow());
        }
    }

    /**
     * 查看视图信息
     */
    @Override
    public void showInfo() {
        ShellInfoViewFactory.viewInfo(this::loadViewInfo);
    }

    /**
     * 加载视图信息
     *
     * @return 视图信息
     */
    private ShellInfoDefinition loadViewInfo() {
        SqlServerView view = this.dbItem().selectView(this.viewName());
        if (view == null) {
            return null;
        }
        return ShellInfoDefinition.of(DBDialect.SQLSERVER, view.getName())
                .comment(view.getComment())
                .definition(view.getDefinition())
                .createDefinition(view.getCreateDefinition());
    }

    /**
     * 获取视图列
     *
     * @return 视图列
     */
    public DBColumns<SqlServerColumn> viewColumns() {
        this.value().setColumns(this.columns());
        return (DBColumns<SqlServerColumn>) this.value().getColumns();
    }

    /**
     * 查询列
     *
     * @return 列
     */
    public  DBColumns<SqlServerColumn> columns() {
        return DBColumns.of(this.client().viewColumns(this.databaseName(), this.dbName(), this.viewName()));
    }

    /**
     * 获取主键列，优先返回自动递增列
     *
     * @return 主键列
     */
    public SqlServerColumn getPrimaryKey() {
        if (this.value().getColumns() == null) {
            this.viewColumns();
        }
        return (SqlServerColumn) DBColumnUtil.getPrimaryKey(this.value().columns());
    }

    /**
     * 判断视图是否可更新
     *
     * @return 是否可更新
     */
    public boolean isUpdatable() {
        return this.value().isUpdatable();
    }

    /**
     * 分页查询记录
     *
     * @param pageNo  页码
     * @param limit   每页数量
     * @param filters 过滤条件
     * @param columns 列
     * @return 分页数据
     */
    public Paging<SqlServerRecord> recordPage(long pageNo, long limit, List<SqlServerRecordFilter> filters, List<SqlServerColumn> columns) {
        ShellRecordSelectParam<SqlServerColumn, SqlServerRecordPrimaryKey> param = new ShellRecordSelectParam<>(this.databaseName(), this.dbName());
        param.setLimit(limit);
        param.setFilters(filters);
        param.setColumns(columns);
        param.setStart(pageNo * limit);
        param.setDbName(this.databaseName());
        param.setSchema(this.dbName());
        param.setTableName(this.viewName());
        List<SqlServerRecord> records = this.client().viewRecords(param);
        long count = this.client().selectRecordCount(param);
        Paging<SqlServerRecord> paging = new Paging<>(records, limit, count);
        paging.currentPage(pageNo);
        return paging;
    }

    /**
     * 新增记录
     *
     * @param recordData 记录数据
     * @return 影响行数
     */
    public long insertRecord(DBRecordData recordData) {
        return this.insertRecord(recordData, null);
    }

    /**
     * 新增记录
     *
     * @param recordData 记录数据
     * @param primaryKey 主键
     * @return 影响行数
     */
    public long insertRecord(DBRecordData recordData, SqlServerRecordPrimaryKey primaryKey) {
        ShellRecordInsertParam<SqlServerRecordPrimaryKey> param = new ShellRecordInsertParam<>(this.databaseName(), this.dbName());
        param.setRecord(recordData);
        param.setDbName(this.databaseName());
        param.setSchema(this.dbName());
        param.setPrimaryKey(primaryKey);
        param.setTableName(this.viewName());
        return this.client().insertRecord(param);
    }

    /**
     * 删除记录
     *
     * @param recordData 记录数据
     * @return 影响行数
     */
    public long deleteRecord(DBRecordData recordData) {
        ShellRecordDeleteParam<SqlServerRecordPrimaryKey> param = new ShellRecordDeleteParam<>(this.databaseName(), this.dbName());
        param.setRecord(recordData);
        param.setDbName(this.databaseName());
        param.setSchema(this.dbName());
        param.setTableName(this.viewName());
        return this.client().deleteRecord(param);
    }

    /**
     * 删除记录
     *
     * @param primaryKey 主键
     * @return 影响行数
     */
    public long deleteRecord(SqlServerRecordPrimaryKey primaryKey) {
        ShellRecordDeleteParam<SqlServerRecordPrimaryKey> param = new ShellRecordDeleteParam<>(this.databaseName(), this.dbName());
        param.setDbName(this.databaseName());
        param.setSchema(this.dbName());
        param.setTableName(this.viewName());
        param.setPrimaryKey(primaryKey);
        return this.client().deleteRecord(param);
    }

    /**
     * 查询记录
     *
     * @param primaryKey 主键
     * @return 记录
     */
    public SqlServerRecord selectRecord(SqlServerRecordPrimaryKey primaryKey) {
        ShellRecordSelectParam<SqlServerColumn, SqlServerRecordPrimaryKey> param = new ShellRecordSelectParam<>(this.databaseName(), this.dbName());
        param.setDbName(this.databaseName());
        param.setSchema(this.dbName());
        param.setTableName(this.viewName());
        param.setPrimaryKey(primaryKey);
        return this.client().selectRecord(param);
    }

    /**
     * 修改记录
     *
     * @param recordData 记录数据
     * @param primaryKey 主键
     * @return 影响行数
     */
    public long updateRecord(DBRecordData recordData, SqlServerRecordPrimaryKey primaryKey) {
        ShellRecordUpdateParam<SqlServerRecordPrimaryKey> param = new ShellRecordUpdateParam<>(this.databaseName(), this.dbName());
        param.setDbName(this.databaseName());
        param.setSchema(this.dbName());
        param.setTableName(this.viewName());
        param.setPrimaryKey(primaryKey);
        param.setUpdateRecord(recordData);
        return this.client().updateRecord(param);
    }

    /**
     * 修改记录
     *
     * @param recordData         记录数据
     * @param originalRecordData 原始记录数据
     * @return 影响行数
     */
    public long updateRecord(DBRecordData recordData, DBRecordData originalRecordData) {
        ShellRecordUpdateParam<SqlServerRecordPrimaryKey> param = new ShellRecordUpdateParam<>(this.databaseName(), this.dbName());
        param.setDbName(this.databaseName());
        param.setSchema(this.dbName());
        param.setTableName(this.viewName());
        param.setUpdateRecord(recordData);
        param.setRecord(originalRecordData);
        return this.client().updateRecord(param);
    }
}
