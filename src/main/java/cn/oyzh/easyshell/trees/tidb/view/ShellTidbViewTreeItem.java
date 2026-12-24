package cn.oyzh.easyshell.trees.tidb.view;

import cn.oyzh.common.dto.Paging;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.trees.db.group.ShellDBViewsTreeItem;
import cn.oyzh.easyshell.db.info.ShellInfoDefinition;
import cn.oyzh.easyshell.tidb.ShellTidbClient;
import cn.oyzh.easyshell.tidb.object.TidbColumn;
import cn.oyzh.easyshell.tidb.object.TidbRecordPrimaryKey;
import cn.oyzh.easyshell.tidb.object.TidbView;
import cn.oyzh.easyshell.tidb.object.TidbViewUpdateMapping;
import cn.oyzh.easyshell.trees.db.object.ShellDBViewTreeItem;
import cn.oyzh.easyshell.trees.db.value.ShellDBViewTreeItemValue;
import cn.oyzh.easyshell.trees.tidb.database.ShellTidbDatabaseTreeItem;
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
 * tidb视图节点
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class ShellTidbViewTreeItem extends ShellDBViewTreeItem<ShellDBViewTreeItemValue, TidbView, ShellTidbClient, ShellDBViewsTreeItem<ShellTidbClient>> {

    /**
     * 构造视图节点
     *
     * @param view     视图对象
     * @param treeView 树视图
     */
    public ShellTidbViewTreeItem(TidbView view, RichTreeView treeView) {
        super(treeView, view);
        this.setValue(new ShellDBViewTreeItemValue(this));
    }

    /**
     * 获取视图字段列表。
     * <p>
     * TiDB 简单视图的编辑映射依赖视图定义与字段信息，记录页参数必须使用
     * 应用映射后的视图字段，确保虚拟列/生成列标记为只读。
     *
     * @return 视图字段列表
     */
    @Override
    public DBColumns<TidbColumn> columns() {
        return this.viewColumns();
    }

    /**
     * 加载视图字段并解析简单视图到基表的更新映射。
     *
     * @return 视图字段列表
     */
    @Override
    public DBColumns<TidbColumn> viewColumns() {
        DBColumns<TidbColumn> columns = DBColumns.of(super.columns());
        this.value().setColumns(columns);
        TidbViewUpdateMapping mapping = this.client().viewUpdateMapping(
                this.dbName(), this.viewName(), columns);
        this.value().setUpdateMapping(mapping);
        if (mapping != null) {
            mapping.applyTo(columns);
        }
        return columns;
    }

    /**
     * 视图是否可编辑。
     * <p>
     * TiDB 服务端将普通视图统一报告为不可更新，需要先按视图定义解析出
     * 简单单表映射后再判断可编辑性。
     *
     * @return 是否可编辑
     */
    @Override
    public boolean isUpdatable() {
        if (this.value().getUpdateMapping() == null) {
            this.viewColumns();
        }
        return super.isUpdatable();
    }

    /**
     * 记录写入的目标基表名。
     *
     * @return 基表名
     */
    @Override
    protected String recordTableName() {
        return this.requireUpdateMapping().getTableName();
    }

    /**
     * 记录查询是否只读。
     *
     * @return 只读返回 true
     */
    @Override
    protected boolean recordReadonly() {
        return !this.isUpdatable();
    }

    /**
     * 分页查询视图记录。
     * <p>
     * 读取仍直接查视图本身，保留视图别名列与过滤条件；只有写入操作映射到基表。
     *
     * @param pageNo  页码
     * @param limit   每页大小
     * @param filters 过滤条件
     * @param columns 视图字段
     * @return 分页结果
     */
    @Override
    public Paging<? extends DBRecord> recordPage(long pageNo, long limit,
                                                 List<? extends DBRecordFilter> filters,
                                                 List<? extends DBColumn> columns) {
        DBRecordSelectParam<DBColumn, DBRecordPrimaryKey<?>> param =
                new DBRecordSelectParam<>(this.dbName(), this.schema());
        param.setLimit(limit);
        param.setStart(pageNo * limit);
        param.setFilters(ShellTidbViewTreeItem.<DBRecordFilter>cast(filters));
        param.setColumns(ShellTidbViewTreeItem.<DBColumn>cast(columns));
        param.setReadonly(this.recordReadonly());
        param.setTableName(this.viewName());
        this.client().applyScope(param, this.dbName(), this.schema());
        List<? extends DBRecord> rows = this.client().selectRecords(param);
        long count = this.client().selectRecordCount(param);
        Paging<DBRecord> paging = new Paging<>(ShellTidbViewTreeItem.<DBRecord>cast(rows), limit, count);
        paging.currentPage(pageNo);
        return paging;
    }

    /**
     * 查询单条视图记录。
     *
     * @param primaryKey 视图主键
     * @return 视图记录
     */
    @Override
    public DBRecord selectRecord(DBRecordPrimaryKey<?> primaryKey) {
        DBRecordSelectParam<DBColumn, DBRecordPrimaryKey<?>> param =
                new DBRecordSelectParam<>(this.dbName(), this.schema());
        param.setPrimaryKey(primaryKey);
        param.setTableName(this.viewName());
        this.client().applyScope(param, this.dbName(), this.schema());
        return this.client().selectRecord(param);
    }

    /**
     * 新增视图记录，写入映射后的基表。
     * <p>
     * 插入后把基表自增主键返回值回填到视图主键，记录页刷新单行时可按新主键定位。
     *
     * @param recordData 记录数据
     * @param primaryKey 视图主键
     * @return 受影响行数
     */
    @Override
    public long insertRecord(DBRecordData recordData, DBRecordPrimaryKey<?> primaryKey) {
        TidbViewUpdateMapping mapping = this.requireUpdateMapping();
        TidbRecordPrimaryKey sourcePrimaryKey = primaryKey instanceof TidbRecordPrimaryKey key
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

    /**
     * 主键映射。
     *
     * @param primaryKey 视图主键
     * @return 基表主键
     */
    @Override
    protected DBRecordPrimaryKey<?> mapPrimaryKey(DBRecordPrimaryKey<?> primaryKey) {
        if (primaryKey instanceof TidbRecordPrimaryKey key) {
            return this.mapPrimaryKey(key, this.requireUpdateMapping());
        }
        return primaryKey;
    }

    /**
     * 记录数据映射。
     *
     * @param recordData 视图记录
     * @return 基表记录
     */
    @Override
    protected DBRecordData mapRecordData(DBRecordData recordData) {
        return this.mapRecordData(recordData, this.requireUpdateMapping());
    }

    /**
     * 获取并校验更新映射。
     *
     * @return 更新映射
     */
    private TidbViewUpdateMapping requireUpdateMapping() {
        TidbViewUpdateMapping mapping = this.value().getUpdateMapping();
        if (mapping == null) {
            this.viewColumns();
            mapping = this.value().getUpdateMapping();
        }
        if (mapping == null) {
            throw new IllegalStateException("TiDB view is not updatable: " + this.viewName());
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
    private DBRecordData mapRecordData(DBRecordData recordData, TidbViewUpdateMapping mapping) {
        if (recordData == null) {
            return null;
        }
        List<TidbColumn> sourceColumns = this.client().selectColumns(
                new DBColumnSelectParam(this.dbName(), this.schema(), mapping.getTableName()));
        DBRecordData result = new DBRecordData();
        for (Map.Entry<DBColumn, Object> entry : recordData.entries()) {
            String sourceName = mapping.sourceColumn(entry.getKey().getName());
            if (StringUtil.isBlank(sourceName)) {
                continue;
            }
            TidbColumn sourceColumn = sourceColumns.stream()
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
    private TidbRecordPrimaryKey mapPrimaryKey(TidbRecordPrimaryKey primaryKey,
                                               TidbViewUpdateMapping mapping) {
        if (primaryKey == null) {
            return null;
        }
        String sourceName = mapping.sourceColumn(primaryKey.getColumnName());
        if (StringUtil.isBlank(sourceName)) {
            return null;
        }
        TidbColumn sourceColumn = this.client().selectColumns(
                        new DBColumnSelectParam(this.dbName(), this.schema(), mapping.getTableName()))
                .stream()
                .filter(column -> StringUtil.equalsIgnoreCase(column.getName(), sourceName))
                .findFirst().orElse(null);
        TidbRecordPrimaryKey result = new TidbRecordPrimaryKey();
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

    /**
     * 获取所属数据库节点
     *
     * @return 数据库节点
     */
    @Override
    public ShellTidbDatabaseTreeItem dbItem() {
        return (ShellTidbDatabaseTreeItem) this.parent().parent();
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
//        ShellTidbEventUtil.dropView(this);
//    }

    @Override
    protected void renameObject(String oldName, String newName) {
        this.dbItem().renameView(oldName, newName);
    }

    // 已由父类 ShellDBViewTreeItem 的统一实现取代（含统一事件发布），原文注释保留待清理。
//    protected void onRenamed(String oldName, String newName) {
//        ShellTidbEventUtil.viewRenamed(oldName, newName, this.dbItem());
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
//             TidbView view = this.dbItem().selectView(cloneView);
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
        TidbView view = this.dbItem().selectView(this.viewName());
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
    //    public DBColumns<TidbColumn> viewColumns() {
    //        this.value().setColumns(new DBColumns<>(this.columns()));
    //        return (DBColumns<TidbColumn>) this.value().getColumns();
    //    }

    // 旧实现：已由父类 ShellDBViewTreeItem 统一实现（作用域由 DBClient#applyScope 折算），原文注释保留待清理。
    //    /**
    //     * 获取视图列列表
    //     *
    //     * @return 视图列列表
    //     */
    //    public DBColumns<TidbColumn> columns() {
    //        return new DBColumns<>(this.client().viewColumns(new DBColumnSelectParam(this.dbName(), null, this.viewName())));
    //    }

    // 旧实现：已由父类 ShellDBViewTreeItem 统一实现（作用域由 DBClient#applyScope 折算），原文注释保留待清理。
    //    /**
    //     * 获取主键列
    //     *
    //     * @return 主键列
    //     */
    //    public TidbColumn getPrimaryKey() {
    //        if (this.value().getColumns() == null) {
    //            this.viewColumns();
    //        }
    //        return (TidbColumn) DBColumnUtil.getPrimaryKey(this.value().columns());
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
//     public Paging<TidbRecord> recordPage(long pageNo, long limit, List<TidbRecordFilter> filters, List<TidbColumn> columns) {
//         DBRecordSelectParam<TidbColumn, TidbRecordPrimaryKey> param = new DBRecordSelectParam<>(this.dbName(), null);
//         param.setLimit(limit);
//         param.setFilters(filters);
//         param.setColumns(columns);
//         param.setStart(pageNo * limit);
//         param.setDbName(this.dbName());
//         param.setTableName(this.viewName());
//         List<TidbRecord> records = this.client().viewRecords(param);
//         long count = this.client().selectRecordCount(param);
//         Paging<TidbRecord> paging = new Paging<>(records, limit, count);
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
//     public long insertRecord(DBRecordData recordData, TidbRecordPrimaryKey primaryKey) {
//         DBRecordInsertParam<TidbRecordPrimaryKey> param = new DBRecordInsertParam<>(this.dbName(), null);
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
//         DBRecordDeleteParam<TidbRecordPrimaryKey> param = new DBRecordDeleteParam<>(this.dbName(), null);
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
//     public long deleteRecord(TidbRecordPrimaryKey primaryKey) {
//         DBRecordDeleteParam<TidbRecordPrimaryKey> param = new DBRecordDeleteParam<>(this.dbName(), null);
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
//     public TidbRecord selectRecord(TidbRecordPrimaryKey primaryKey) {
//         DBRecordSelectParam<TidbColumn, TidbRecordPrimaryKey> param = new DBRecordSelectParam<>(this.dbName(), null);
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
//     public long updateRecord(DBRecordData recordData, TidbRecordPrimaryKey primaryKey) {
//         DBRecordUpdateParam<TidbRecordPrimaryKey> param = new DBRecordUpdateParam<>(this.dbName(), null);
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
//         DBRecordUpdateParam<TidbRecordPrimaryKey> param = new DBRecordUpdateParam<>(this.dbName(), null);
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
