package cn.oyzh.easyshell.trees.dolt.view;

import cn.oyzh.common.dto.Paging;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.trees.db.group.ShellDBViewsTreeItem;
import cn.oyzh.easyshell.db.info.ShellInfoDefinition;
import cn.oyzh.easyshell.dolt.ShellDoltClient;
import cn.oyzh.easyshell.dolt.object.DoltColumn;
import cn.oyzh.easyshell.dolt.object.DoltRecordPrimaryKey;
import cn.oyzh.easyshell.dolt.object.DoltView;
import cn.oyzh.easyshell.dolt.object.DoltViewUpdateMapping;
import cn.oyzh.easyshell.trees.db.object.ShellDBViewTreeItem;
import cn.oyzh.easyshell.trees.db.value.ShellDBViewTreeItemValue;
import cn.oyzh.easyshell.trees.dolt.database.ShellDoltDatabaseTreeItem;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.param.DBColumnSelectParam;
import cn.oyzh.fx.db.param.DBRecordInsertParam;
import cn.oyzh.fx.db.param.DBRecordSelectParam;
import cn.oyzh.fx.db.record.DBRecord;
import cn.oyzh.fx.db.record.DBRecordData;
import cn.oyzh.fx.db.record.DBRecordFilter;
import cn.oyzh.fx.db.record.DBRecordPrimaryKey;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeView;

import java.util.List;
import java.util.Map;

/**
 * dolt视图节点
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class ShellDoltViewTreeItem extends ShellDBViewTreeItem<ShellDBViewTreeItemValue, DoltView, ShellDoltClient, ShellDBViewsTreeItem<ShellDoltClient>> {

    /**
     * 构造视图节点
     *
     * @param view     视图对象
     * @param treeView 树视图
     */
    public ShellDoltViewTreeItem(DoltView view, RichTreeView treeView) {
        super(treeView, view);
        this.setValue(new ShellDBViewTreeItemValue(this));
    }

    @Override
    public DBColumns<DoltColumn> columns() {
        return this.viewColumns();
    }

    @Override
    public DBColumns<DoltColumn> viewColumns() {
        DBColumns<DoltColumn> columns = DBColumns.of(super.columns());
        this.value().setColumns(columns);
        DoltViewUpdateMapping mapping = this.client().viewUpdateMapping(
                this.dbName(), this.viewName(), columns);
        this.value().setUpdateMapping(mapping);
        if (mapping != null) {
            mapping.applyTo(columns);
        }
        return columns;
    }

    @Override
    public boolean isUpdatable() {
        if (this.value().getUpdateMapping() == null) {
            this.viewColumns();
        }
        return super.isUpdatable();
    }

    @Override
    protected String recordTableName() {
        return this.requireUpdateMapping().getTableName();
    }

    @Override
    protected boolean recordReadonly() {
        return !this.isUpdatable();
    }

    @Override
    public Paging<? extends DBRecord> recordPage(long pageNo, long limit,
                                                 List<? extends DBRecordFilter> filters,
                                                 List<? extends DBColumn> columns) {
        DBRecordSelectParam<DBColumn, DBRecordPrimaryKey<?>> param =
                new DBRecordSelectParam<>(this.dbName(), this.schema());
        param.setLimit(limit);
        param.setStart(pageNo * limit);
        param.setFilters(ShellDoltViewTreeItem.<DBRecordFilter>cast(filters));
        param.setColumns(ShellDoltViewTreeItem.<DBColumn>cast(columns));
        param.setReadonly(this.recordReadonly());
        param.setTableName(this.viewName());
        this.client().applyScope(param, this.dbName(), this.schema());
        List<? extends DBRecord> rows = this.client().selectRecords(param);
        long count = this.client().selectRecordCount(param);
        Paging<DBRecord> paging = new Paging<>(ShellDoltViewTreeItem.<DBRecord>cast(rows), limit, count);
        paging.currentPage(pageNo);
        return paging;
    }

    @Override
    public DBRecord selectRecord(DBRecordPrimaryKey<?> primaryKey) {
        DBRecordSelectParam<DBColumn, DBRecordPrimaryKey<?>> param =
                new DBRecordSelectParam<>(this.dbName(), this.schema());
        param.setPrimaryKey(primaryKey);
        param.setTableName(this.viewName());
        this.client().applyScope(param, this.dbName(), this.schema());
        return this.client().selectRecord(param);
    }

    @Override
    public long insertRecord(DBRecordData recordData, DBRecordPrimaryKey<?> primaryKey) {
        DoltViewUpdateMapping mapping = this.requireUpdateMapping();
        DoltRecordPrimaryKey sourcePrimaryKey = primaryKey instanceof DoltRecordPrimaryKey key
                ? this.mapPrimaryKey(key, mapping) : null;
        DBRecordInsertParam<DBRecordPrimaryKey<?>> param =
                new DBRecordInsertParam<>(this.dbName(), this.schema());
        param.setRecord(this.mapRecordData(recordData, mapping));
        param.setPrimaryKey(sourcePrimaryKey);
        param.setTableName(mapping.getTableName());
        this.client().applyScope(param, this.dbName(), this.schema());
        long result = this.client().insertRecord(param);
        if (primaryKey != null && sourcePrimaryKey != null) {
            primaryKey.setReturnData(sourcePrimaryKey.getReturnData());
        }
        return result;
    }

    @Override
    protected DBRecordPrimaryKey<?> mapPrimaryKey(DBRecordPrimaryKey<?> primaryKey) {
        if (primaryKey instanceof DoltRecordPrimaryKey key) {
            return this.mapPrimaryKey(key, this.requireUpdateMapping());
        }
        return primaryKey;
    }

    @Override
    protected DBRecordData mapRecordData(DBRecordData recordData) {
        return this.mapRecordData(recordData, this.requireUpdateMapping());
    }

    /**
     * 获取并校验更新映射。
     *
     * @return 更新映射
     */
    private DoltViewUpdateMapping requireUpdateMapping() {
        DoltViewUpdateMapping mapping = this.value().getUpdateMapping();
        if (mapping == null) {
            this.viewColumns();
            mapping = this.value().getUpdateMapping();
        }
        if (mapping == null) {
            throw new IllegalStateException("Dolt view is not updatable: " + this.viewName());
        }
        return mapping;
    }

    /**
     * 把视图记录映射为基表记录，虚拟列和生成列直接跳过。
     *
     * @param recordData 视图记录数据
     * @param mapping    更新映射
     * @return 基表记录数据
     */
    private DBRecordData mapRecordData(DBRecordData recordData, DoltViewUpdateMapping mapping) {
        if (recordData == null) {
            return null;
        }
        List<DoltColumn> sourceColumns = this.client().selectColumns(
                new DBColumnSelectParam(this.dbName(), this.schema(), mapping.getTableName()));
        DBRecordData result = new DBRecordData();
        for (Map.Entry<DBColumn, Object> entry : recordData.entries()) {
            String sourceName = mapping.sourceColumn(entry.getKey().getName());
            if (StringUtil.isBlank(sourceName)) {
                continue;
            }
            DoltColumn sourceColumn = sourceColumns.stream()
                    .filter(column -> StringUtil.equalsIgnoreCase(column.getName(), sourceName))
                    .findFirst().orElse(null);
            if (sourceColumn != null && !sourceColumn.isGenerated()) {
                result.put(sourceColumn, entry.getValue());
            }
        }
        return result;
    }

    /**
     * 把视图主键映射为基表主键。
     *
     * @param primaryKey 视图主键
     * @param mapping    更新映射
     * @return 基表主键
     */
    private DoltRecordPrimaryKey mapPrimaryKey(DoltRecordPrimaryKey primaryKey,
                                               DoltViewUpdateMapping mapping) {
        if (primaryKey == null) {
            return null;
        }
        String sourceName = mapping.sourceColumn(primaryKey.getColumnName());
        if (StringUtil.isBlank(sourceName)) {
            return null;
        }
        DoltColumn sourceColumn = this.client().selectColumns(
                        new DBColumnSelectParam(this.dbName(), this.schema(), mapping.getTableName()))
                .stream()
                .filter(column -> StringUtil.equalsIgnoreCase(column.getName(), sourceName))
                .findFirst().orElse(null);
        DoltRecordPrimaryKey result = new DoltRecordPrimaryKey();
        result.setColumn(sourceColumn);
        result.setColumnName(sourceName);
        result.setData(primaryKey.getData());
        result.setOriginalData(primaryKey.getOriginalData());
        result.setReturnData(primaryKey.getReturnData());
        result.setAutoIncrement(sourceColumn != null && sourceColumn.isAutoIncrement());
        return result;
    }

    /**
     * 泛型类型转换。
     *
     * @param list 原始列表
     * @param <T>  目标类型
     * @return 转换后的列表
     */
    @SuppressWarnings("unchecked")
    private static <T> List<T> cast(List<?> list) {
        return (List<T>) list;
    }

    // 旧实现：已由父类 ShellDBViewTreeItem 统一实现（作用域由 DBClient#applyScope 折算），原文注释保留待清理。
    //    /**
    //     * 获取视图名称
    //     *
    //     * @return 视图名称
    //     */
    //    public String viewName() {
    //        return this.objectName();
    //    }

    @Override
    public ShellDoltDatabaseTreeItem dbItem() {
        return (ShellDoltDatabaseTreeItem) this.parent().parent();
    }

    // 旧实现：已由父类 ShellDBViewTreeItem#open/#design 统一为模板方法，原文注释保留待清理
    //    @Override
    //    public void open() {
    //        ShellDBViewEventUtil.viewOpen(this, this.dbItem());
    //    }

    // 旧实现：已由父类 ShellDBViewTreeItem#open/#design 统一为模板方法，原文注释保留待清理
    //    @Override
    //    public void design() {
    //        ShellDBViewEventUtil.designView(this.value(), this.dbItem());
    //    }

    // 旧实现：已由父类 ShellDBViewTreeItem#confirmDeleteMessage 统一为模板方法，原文注释保留待清理
    //    @Override
    //    protected String confirmDeleteMessage() {
    //        return ShellI18nHelper.confirmDeleteView(this.viewName());
    //    }

    @Override
    protected void dropObject() {
        this.dbItem().dropView(this.value());
    }

    // 已由父类 ShellDBViewTreeItem 的统一实现取代（含统一事件发布），原文注释保留待清理。
//    protected void onDropped() {
//        ShellDoltEventUtil.dropView(this);
//    }

    @Override
    protected void renameObject(String oldName, String newName) {
        this.dbItem().renameView(oldName, newName);
    }

    // 已由父类 ShellDBViewTreeItem 的统一实现取代（含统一事件发布），原文注释保留待清理。
//    protected void onRenamed(String oldName, String newName) {
//        ShellDoltEventUtil.viewRenamed(oldName, newName, this.dbItem());
//    }

    // 旧实现：已由父类 ShellDBViewTreeItem 统一实现（作用域由 DBClient#applyScope 折算），原文注释保留待清理。
    //    @Override
    //    public void cloneObject() {
    //        StageManager.showMask(this.getWindow(), this::doCloneView);
    //    }

    // 已上移到基类：克隆流程（复制 → 重新查询 → 挂载到分组）由 ShellDBTableTreeItem / ShellDBViewTreeItem 统一实现，原文注释保留待清理。
//     /**
//      * 执行克隆视图
//      */
//     @Override
//     protected void doCloneView() {
//         try {
//             String cloneView = this.cloneName();
//             this.dbItem().cloneView(this.viewName(), cloneView);
//             DoltView view = this.dbItem().selectView(cloneView);
//             this.dbItem().getViewTypeChild().addView(view);
//         } catch (Exception ex) {
//             MessageBox.exception(ex, this.getWindow());
//         }
//     }

    // 已由父类 ShellDBViewTreeItem 的统一实现取代，原文注释保留待清理。
//    public void showInfo() {
//        ShellInfoViewFactory.viewInfo(this::loadViewInfo);
//    }

    @Override
    protected ShellInfoDefinition loadViewInfo() {
        DoltView view = this.dbItem().selectView(this.viewName());
        if (view == null) {
            return null;
        }
        return ShellInfoDefinition.of(this.getDialect(), view.getName())
                .comment(view.getComment())
                .definition(view.getDefinition())
                .createDefinition(view.getCreateDefinition());
    }

    // 旧实现：已由父类 ShellDBViewTreeItem 统一实现（作用域由 DBClient#applyScope 折算），原文注释保留待清理。
    //    /**
    //     * 获取视图列信息
    //     *
    //     * @return 视图列信息
    //     */
    //    public DBColumns<DoltColumn> viewColumns() {
    //        this.value().setColumns(new DBColumns<>(this.columns()));
    //        return (DBColumns<DoltColumn>) this.value().getColumns();
    //    }

    // 旧实现：已由父类 ShellDBViewTreeItem 统一实现（作用域由 DBClient#applyScope 折算），原文注释保留待清理。
    //    /**
    //     * 获取视图列列表
    //     *
    //     * @return 视图列列表
    //     */
    //    public DBColumns<DoltColumn> columns() {
    //        return new DBColumns<>(this.client().viewColumns(new DBColumnSelectParam(this.dbName(), null, this.viewName())));
    //    }

    // 旧实现：已由父类 ShellDBViewTreeItem 统一实现（作用域由 DBClient#applyScope 折算），原文注释保留待清理。
    //    /**
    //     * 获取主键列
    //     *
    //     * @return 主键列
    //     */
    //    public DoltColumn getPrimaryKey() {
    //        if (this.value().getColumns() == null) {
    //            this.viewColumns();
    //        }
    //        return (DoltColumn) DBColumnUtil.getPrimaryKey(this.value().columns());
    //    }

    // 旧实现：已由父类 ShellDBViewTreeItem 统一实现（作用域由 DBClient#applyScope 折算），原文注释保留待清理。
    //    /**
    //     * 视图是否可更新
    //     *
    //     * @return 是否可更新
    //     */
    //    public boolean isUpdatable() {
    //        return this.value().isUpdatable();
    //    }

    // 已上移到基类：记录操作（分页/增删改查）与完整信息加载由 ShellDBTableTreeItem / ShellDBViewTreeItem 统一实现，原文注释保留待清理。
//     /**
//      * 分页查询视图记录
//      *
//      * @param pageNo  页码
//      * @param limit   每页大小
//      * @param filters 过滤条件
//      * @param columns 列信息
//      * @return 分页结果
//      */
//     public Paging<DoltRecord> recordPage(long pageNo, long limit, List<DoltRecordFilter> filters, List<DoltColumn> columns) {
//         DBRecordSelectParam<DoltColumn, DoltRecordPrimaryKey> param = new DBRecordSelectParam<>(this.dbName(), null);
//         param.setLimit(limit);
//         param.setFilters(filters);
//         param.setColumns(columns);
//         param.setStart(pageNo * limit);
//         param.setDbName(this.dbName());
//         param.setTableName(this.viewName());
//         List<DoltRecord> records = this.client().viewRecords(param);
//         long count = this.client().selectRecordCount(param);
//         Paging<DoltRecord> paging = new Paging<>(records, limit, count);
//         paging.currentPage(pageNo);
//         return paging;
//     }

    // 已上移到基类：记录操作（分页/增删改查）与完整信息加载由 ShellDBTableTreeItem / ShellDBViewTreeItem 统一实现，原文注释保留待清理。
//     /**
//      * 新增视图记录
//      *
//      * @param recordData 记录数据
//      * @return 受影响行数
//      */
//     public long insertRecord(DBRecordData recordData) {
//         return this.insertRecord(recordData, null);
//     }

    // 已上移到基类：记录操作（分页/增删改查）与完整信息加载由 ShellDBTableTreeItem / ShellDBViewTreeItem 统一实现，原文注释保留待清理。
//     /**
//      * 新增视图记录
//      *
//      * @param recordData 记录数据
//      * @param primaryKey 主键
//      * @return 受影响行数
//      */
//     public long insertRecord(DBRecordData recordData, DoltRecordPrimaryKey primaryKey) {
//         DBRecordInsertParam<DoltRecordPrimaryKey> param = new DBRecordInsertParam<>(this.dbName(), null);
//         param.setRecord(recordData);
//         param.setDbName(this.dbName());
//         param.setPrimaryKey(primaryKey);
//         param.setTableName(this.viewName());
//         return this.client().insertRecord(param);
//     }

    // 已上移到基类：记录操作（分页/增删改查）与完整信息加载由 ShellDBTableTreeItem / ShellDBViewTreeItem 统一实现，原文注释保留待清理。
//     /**
//      * 删除视图记录
//      *
//      * @param recordData 记录数据
//      * @return 受影响行数
//      */
//     public long deleteRecord(DBRecordData recordData) {
//         DBRecordDeleteParam<DoltRecordPrimaryKey> param = new DBRecordDeleteParam<>(this.dbName(), null);
//         param.setRecord(recordData);
//         param.setDbName(this.dbName());
//         param.setTableName(this.viewName());
//         return this.client().deleteRecord(param);
//     }

    // 已上移到基类：记录操作（分页/增删改查）与完整信息加载由 ShellDBTableTreeItem / ShellDBViewTreeItem 统一实现，原文注释保留待清理。
//     /**
//      * 删除视图记录
//      *
//      * @param primaryKey 主键
//      * @return 受影响行数
//      */
//     public long deleteRecord(DoltRecordPrimaryKey primaryKey) {
//         DBRecordDeleteParam<DoltRecordPrimaryKey> param = new DBRecordDeleteParam<>(this.dbName(), null);
//         param.setDbName(this.dbName());
//         param.setTableName(this.viewName());
//         param.setPrimaryKey(primaryKey);
//         return this.client().deleteRecord(param);
//     }

    // 已上移到基类：记录操作（分页/增删改查）与完整信息加载由 ShellDBTableTreeItem / ShellDBViewTreeItem 统一实现，原文注释保留待清理。
//     /**
//      * 查询单条视图记录
//      *
//      * @param primaryKey 主键
//      * @return 视图记录
//      */
//     public DoltRecord selectRecord(DoltRecordPrimaryKey primaryKey) {
//         DBRecordSelectParam<DoltColumn, DoltRecordPrimaryKey> param = new DBRecordSelectParam<>(this.dbName(), null);
//         param.setDbName(this.dbName());
//         param.setTableName(this.viewName());
//         param.setPrimaryKey(primaryKey);
//         return this.client().selectRecord(param);
//     }

    // 已上移到基类：记录操作（分页/增删改查）与完整信息加载由 ShellDBTableTreeItem / ShellDBViewTreeItem 统一实现，原文注释保留待清理。
//     /**
//      * 更新视图记录
//      *
//      * @param recordData 记录数据
//      * @param primaryKey 主键
//      * @return 受影响行数
//      */
//     public long updateRecord(DBRecordData recordData, DoltRecordPrimaryKey primaryKey) {
//         DBRecordUpdateParam<DoltRecordPrimaryKey> param = new DBRecordUpdateParam<>(this.dbName(), null);
//         param.setDbName(this.dbName());
//         param.setTableName(this.viewName());
//         param.setPrimaryKey(primaryKey);
//         param.setUpdateRecord(recordData);
//         return this.client().updateRecord(param);
//     }

    // 已上移到基类：记录操作（分页/增删改查）与完整信息加载由 ShellDBTableTreeItem / ShellDBViewTreeItem 统一实现，原文注释保留待清理。
//     /**
//      * 更新视图记录
//      *
//      * @param recordData         记录数据
//      * @param originalRecordData 原始记录数据
//      * @return 受影响行数
//      */
//     public long updateRecord(DBRecordData recordData, DBRecordData originalRecordData) {
//         DBRecordUpdateParam<DoltRecordPrimaryKey> param = new DBRecordUpdateParam<>(this.dbName(), null);
//         param.setDbName(this.dbName());
//         param.setTableName(this.viewName());
//         param.setUpdateRecord(recordData);
//         param.setRecord(originalRecordData);
//         return this.client().updateRecord(param);
//     }

    // 旧实现：与 connectName() 完全等价（仅别名），已统一为基类 connectName()，原文注释保留待清理
//    /**
//     * 获取连接名称
//     *
//     * @return 连接名称
//     */
//    public String infoName() {
//        return this.parent().infoName();
//    }
}
