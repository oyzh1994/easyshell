package cn.oyzh.easyshell.trees.derby.view;

import cn.oyzh.fx.db.param.DBColumnSelectParam;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.trees.db.group.ShellDBViewsTreeItem;
import cn.oyzh.easyshell.db.info.ShellInfoDefinition;
import cn.oyzh.easyshell.derby.ShellDerbyClient;
import cn.oyzh.easyshell.derby.object.DerbyColumn;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.easyshell.derby.object.DerbyRecordPrimaryKey;
import cn.oyzh.easyshell.derby.object.DerbyView;
import cn.oyzh.easyshell.derby.object.DerbyViewUpdateMapping;
import cn.oyzh.easyshell.trees.db.object.ShellDBViewTreeItem;
import cn.oyzh.easyshell.trees.db.value.ShellDBViewTreeItemValue;
import cn.oyzh.easyshell.trees.derby.schema.ShellDerbySchemaTreeItem;
import cn.oyzh.easyshell.db.data.ShellDataViewFactory;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.param.DBRecordSelectParam;
import cn.oyzh.fx.db.record.DBRecord;
import cn.oyzh.fx.db.record.DBRecordData;
import cn.oyzh.fx.db.record.DBRecordFilter;
import cn.oyzh.fx.db.record.DBRecordPrimaryKey;
import cn.oyzh.common.dto.Paging;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeView;
import java.util.Map;
import javafx.scene.control.MenuItem;

import java.util.List;

/**
 * Derby视图节点
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class ShellDerbyViewTreeItem extends ShellDBViewTreeItem<ShellDBViewTreeItemValue, DerbyView, ShellDerbyClient, ShellDBViewsTreeItem<ShellDerbyClient>> {

    /**
     * 构造视图节点
     *
     * @param view     视图对象
     * @param treeView 树视图
     */
    public ShellDerbyViewTreeItem(DerbyView view, RichTreeView treeView) {
        super(treeView, view);
        super.setFilterable(true);
        this.setValue(new ShellDBViewTreeItemValue(this));
    }

    // 已上移到基类：克隆流程（复制 → 重新查询 → 挂载到分组）由 ShellDBTableTreeItem / ShellDBViewTreeItem 统一实现，原文注释保留待清理。
//     /**
//      * 克隆视图实际业务
//      */
//     @Override
//     protected void doCloneView() {
//         try {
//             String cloneName = this.cloneName();
//             this.client().cloneView(this.dbName(), this.schema(), this.viewName(), cloneName);
//             DerbyView cloneView = this.client().selectView(this.dbName(), this.schema(), cloneName);
//             this.parent().addView(cloneView);
//         } catch (Exception ex) {
//             MessageBox.exception(ex, this.getWindow());
//         }
//     }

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
     * 获取所属模式节点
     *
     * @return 模式节点
     */
    public ShellDerbySchemaTreeItem schemaItem() {
        return this.scopeItem();
    }

    // 旧实现：返回 Derby 根节点，但 db 层事件订阅端统一按模式节点过滤，故改为返回模式节点。原文注释保留待清理。
//    /**
//     * 获取数据库树节点
//     *
//     * @return 数据库树节点
//     */
//    public ShellDerbyRootTreeItem dbItem() {
//        ShellDerbySchemaTreeItem schemaItem = this.schemaItem();
//        return schemaItem == null ? null : schemaItem.parent();
//    }

    @Override
    public ShellDerbySchemaTreeItem dbItem() {
        return this.schemaItem();
    }

    // 旧实现：与 connect() 完全等价（仅别名），已统一为基类 connect()，原文注释保留待清理
//    /**
//     * 获取连接信息
//     *
//     * @return 连接信息
//     */
//    public ShellConnect info() {
//        return this.parent().info();
//    }

    // 旧实现：与 connectName() 完全等价（仅别名），已统一为基类 connectName()，原文注释保留待清理
//    /**
//     * 获取连接名称
//     *
//     * @return 连接名称
//     */
//    public String infoName() {
//        return this.parent().infoName();
//    }

    @Override
    public DBColumns<DerbyColumn> columns() {
        return this.viewColumns();
    }

    @Override
    public DBColumns<DerbyColumn> viewColumns() {
        DBColumns<DerbyColumn> columns = DBColumns.of(super.columns());
        this.value().setColumns(columns);
        DerbyViewUpdateMapping mapping = this.client().viewUpdateMapping(
                this.dbName(), this.schema(), this.viewName(), columns);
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

    // 旧实现：已由父类 ShellDBViewTreeItem 统一实现（作用域由 DBClient#applyScope 折算），原文注释保留待清理。
    //    /**
    //     * 获取视图列信息
    //     *
    //     * @return 视图列信息
    //     */
    //    public DBColumns<DerbyColumn> viewColumns() {
    //        DBColumns<DerbyColumn> columns = new DBColumns<>(
    //                this.client().viewColumns(new DBColumnSelectParam(this.dbName(), this.schema(), this.viewName())));
    //        this.value().setColumns(columns);
    //        DerbyViewUpdateMapping mapping = this.client().viewUpdateMapping(
    //                this.dbName(), this.schema(), this.viewName(), columns);
    //        this.value().setUpdateMapping(mapping);
    //        if (mapping != null) {
    //            mapping.applyTo(columns);
    //        }
    //        return (DBColumns<DerbyColumn>) this.value().getColumns();
    //    }

    // 旧实现：已由父类 ShellDBViewTreeItem 统一实现（作用域由 DBClient#applyScope 折算），原文注释保留待清理。
    //    /**
    //     * 获取视图列列表
    //     *
    //     * @return 视图列列表
    //     */
    //    public DBColumns<DerbyColumn> columns() {
    //        // 视图定义可能被设计器、终端或 SQL 修改，字段列表必须实时读取
    //        return this.viewColumns();
    //    }

    // 旧实现：已由父类 ShellDBViewTreeItem 统一实现（作用域由 DBClient#applyScope 折算），原文注释保留待清理。
    //    /**
    //     * 获取主键列，优先返回自动递增列
    //     *
    //     * @return 主键列
    //     */
    //    public DerbyColumn getPrimaryKey() {
    //        if (this.value().getColumns() == null) {
    //            this.viewColumns();
    //        }
    //        return (DerbyColumn) DBColumnUtil.getPrimaryKey(this.value().columns());
    //    }

    // 旧实现：已由父类 ShellDBViewTreeItem 统一实现（作用域由 DBClient#applyScope 折算），原文注释保留待清理。
    //    /**
    //     * 视图是否可更新
    //     *
    //     * @return 是否可更新
    //     */
    //    public boolean isUpdatable() {
    //        if (this.value().getUpdateMapping() == null) {
    //            this.columns();
    //        }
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
//     public Paging<DerbyRecord> recordPage(long pageNo, long limit, List<DerbyRecordFilter> filters,
//                                        List<DerbyColumn> columns) {
//         DBRecordSelectParam<DerbyColumn, DerbyRecordPrimaryKey> param = new DBRecordSelectParam<>(this.dbName(), null);
//         param.setLimit(limit);
//         param.setReadonly(!this.isUpdatable());
//         param.setFilters(filters);
//         param.setColumns(columns);
//         param.setDbName(this.dbName());
//         param.setSchema(this.schema());
//         param.setStart(pageNo * limit);
//         param.setTableName(this.viewName());
//         List<DerbyRecord> records = this.client().selectRecords(param);
//         long count = this.client().selectRecordCount(param);
//         Paging<DerbyRecord> paging = new Paging<>(records, limit, count);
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
//     public long insertRecord(DBRecordData recordData, DerbyRecordPrimaryKey primaryKey) {
//         DerbyViewUpdateMapping mapping = this.requireUpdateMapping();
//         DerbyRecordPrimaryKey sourcePrimaryKey = this.mapPrimaryKey(primaryKey, mapping);
//         DBRecordInsertParam<DerbyRecordPrimaryKey> param = new DBRecordInsertParam<>(this.dbName(), null);
//         param.setRecord(this.mapRecordData(recordData, mapping));
//         param.setDbName(this.dbName());
//         param.setSchema(this.schema());
//         param.setPrimaryKey(sourcePrimaryKey);
//         param.setTableName(mapping.getTableName());
//         long result = this.client().insertRecord(param);
//         if (primaryKey != null && sourcePrimaryKey != null) {
//             primaryKey.setReturnData(sourcePrimaryKey.getReturnData());
//         }
//         return result;
//     }

    // 已上移到基类：记录操作（分页/增删改查）与完整信息加载由 ShellDBTableTreeItem / ShellDBViewTreeItem 统一实现，原文注释保留待清理。
//     /**
//      * 删除视图记录
//      *
//      * @param recordData 记录数据
//      * @return 受影响行数
//      */
//     public long deleteRecord(DBRecordData recordData) {
//         DerbyViewUpdateMapping mapping = this.requireUpdateMapping();
//         DBRecordDeleteParam<DerbyRecordPrimaryKey> param = new DBRecordDeleteParam<>(this.dbName(), null);
//         param.setDbName(this.dbName());
//         param.setSchema(this.schema());
//         param.setTableName(mapping.getTableName());
//         param.setRecord(this.mapRecordData(recordData, mapping));
//         return this.client().deleteRecord(param);
//     }

    // 已上移到基类：记录操作（分页/增删改查）与完整信息加载由 ShellDBTableTreeItem / ShellDBViewTreeItem 统一实现，原文注释保留待清理。
//     /**
//      * 删除视图记录
//      *
//      * @param primaryKey 主键
//      * @return 受影响行数
//      */
//     public long deleteRecord(DerbyRecordPrimaryKey primaryKey) {
//         DerbyViewUpdateMapping mapping = this.requireUpdateMapping();
//         DBRecordDeleteParam<DerbyRecordPrimaryKey> param = new DBRecordDeleteParam<>(this.dbName(), null);
//         param.setDbName(this.dbName());
//         param.setSchema(this.schema());
//         param.setTableName(mapping.getTableName());
//         param.setPrimaryKey(this.mapPrimaryKey(primaryKey, mapping));
//         return this.client().deleteRecord(param);
//     }

    // 已上移到基类：记录操作（分页/增删改查）与完整信息加载由 ShellDBTableTreeItem / ShellDBViewTreeItem 统一实现，原文注释保留待清理。
//     /**
//      * 查询单条视图记录
//      *
//      * @param primaryKey 主键
//      * @return 视图记录
//      */
//     public DerbyRecord selectRecord(DerbyRecordPrimaryKey primaryKey) {
//         DerbyViewUpdateMapping mapping = this.requireUpdateMapping();
//         DBRecordSelectParam<DerbyColumn, DerbyRecordPrimaryKey> param = new DBRecordSelectParam<>(this.dbName(), null);
//         param.setDbName(this.dbName());
//         param.setSchema(this.schema());
//         param.setTableName(mapping.getTableName());
//         param.setPrimaryKey(this.mapPrimaryKey(primaryKey, mapping));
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
//     public long updateRecord(DBRecordData recordData, DerbyRecordPrimaryKey primaryKey) {
//         DerbyViewUpdateMapping mapping = this.requireUpdateMapping();
//         DBRecordUpdateParam<DerbyRecordPrimaryKey> param = new DBRecordUpdateParam<>(this.dbName(), null);
//         param.setDbName(this.dbName());
//         param.setSchema(this.schema());
//         param.setTableName(mapping.getTableName());
//         param.setPrimaryKey(this.mapPrimaryKey(primaryKey, mapping));
//         param.setUpdateRecord(this.mapRecordData(recordData, mapping));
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
//         DerbyViewUpdateMapping mapping = this.requireUpdateMapping();
//         DBRecordUpdateParam<DerbyRecordPrimaryKey> param = new DBRecordUpdateParam<>(this.dbName(), null);
//         param.setDbName(this.dbName());
//         param.setSchema(this.schema());
//         param.setTableName(mapping.getTableName());
//         param.setUpdateRecord(this.mapRecordData(recordData, mapping));
//         param.setRecord(this.mapRecordData(originalRecordData, mapping));
//         return this.client().updateRecord(param);
//     }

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
        // 记录查询始终直接读视图本身，非可更新视图只读展示，不能要求先解析更新映射
        DBRecordSelectParam<DBColumn, DBRecordPrimaryKey<?>> param =
                new DBRecordSelectParam<>(this.dbName(), this.schema());
        param.setLimit(limit);
        param.setStart(pageNo * limit);
        param.setFilters(ShellDerbyViewTreeItem.<DBRecordFilter>cast(filters));
        param.setColumns(ShellDerbyViewTreeItem.<DBColumn>cast(columns));
        param.setReadonly(this.recordReadonly());
        param.setTableName(this.viewName());
        this.client().applyScope(param, this.dbName(), this.schema());
        List<? extends DBRecord> rows = this.client().selectRecords(param);
        long count = this.client().selectRecordCount(param);
        Paging<DBRecord> paging = new Paging<>(ShellDerbyViewTreeItem.<DBRecord>cast(rows), limit, count);
        paging.currentPage(pageNo);
        return paging;
    }

    @Override
    protected DBRecordPrimaryKey<?> mapPrimaryKey(DBRecordPrimaryKey<?> primaryKey) {
        return this.mapPrimaryKey((DerbyRecordPrimaryKey) primaryKey, this.requireUpdateMapping());
    }

    @Override
    protected DBRecordData mapRecordData(DBRecordData recordData) {
        return this.mapRecordData(recordData, this.requireUpdateMapping());
    }

    /**
     * 获取并校验更新映射
     *
     * @return 更新映射
     */
    private DerbyViewUpdateMapping requireUpdateMapping() {
        DerbyViewUpdateMapping mapping = this.value().getUpdateMapping();
        if (mapping == null) {
            this.columns();
            mapping = this.value().getUpdateMapping();
        }
        if (mapping == null) {
            throw new IllegalStateException("Derby view is not updatable: " + this.viewName());
        }
        return mapping;
    }

    /**
     * 将视图记录数据映射为源表记录数据
     *
     * @param recordData 视图记录数据
     * @param mapping    更新映射
     * @return 源表记录数据
     */
    private DBRecordData mapRecordData(DBRecordData recordData, DerbyViewUpdateMapping mapping) {
        if (recordData == null) {
            return null;
        }
        List<DerbyColumn> sourceColumns = this.client().selectColumns(new DBColumnSelectParam(this.dbName(), this.schemaItem().schema(), mapping.getTableName()));
        DBRecordData result = new DBRecordData();
        for (Map.Entry<DBColumn, Object> entry : recordData.entrySet()) {
            String sourceName = mapping.sourceColumn(entry.getKey().getName());
            DerbyColumn sourceColumn = sourceColumns.stream()
                    .filter(column -> StringUtil.equalsIgnoreCase(column.getName(), sourceName))
                    .findFirst().orElse(null);
            if (sourceColumn != null) {
                result.put(sourceColumn, entry.getValue());
            }
        }
        return result;
    }

    /**
     * 将视图主键映射为源表主键
     *
     * @param primaryKey 视图主键
     * @param mapping    更新映射
     * @return 源表主键
     */
    private DerbyRecordPrimaryKey mapPrimaryKey(DerbyRecordPrimaryKey primaryKey,
                                             DerbyViewUpdateMapping mapping) {
        if (primaryKey == null) {
            return null;
        }
        String sourceName = mapping.sourceColumn(primaryKey.getColumnName());
        if (StringUtil.isBlank(sourceName)) {
            return null;
        }
        DerbyRecordPrimaryKey result = new DerbyRecordPrimaryKey();
        result.setColumnName(sourceName);
        result.setData(primaryKey.getData());
        result.setOriginalData(primaryKey.getOriginalData());
        result.setAutoIncrement(this.client().selectColumns(new DBColumnSelectParam(null, this.schema(), mapping.getTableName())).stream()
                .filter(column -> StringUtil.equalsIgnoreCase(column.getName(), sourceName))
                .findFirst()
                .map(DBColumn::isAutoIncrement)
                .orElse(false));
        return result;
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

    @Override
    public void export() {
        // 旧实现：固定按表类别且未传作用域，Derby 视图会列出表或预选到当前模式而非所属模式
        // ShellDerbyViewFactory.exportData(this.client(), this.viewName());
        ShellDataViewFactory.exportData(this.client(), this.dataScope(), this.viewName(), 0, null, true);
    }

    // 已由父类统一实现，原文注释保留待清理。
//    @Override
//    public void showInfo() {
//        super.showInfo();
//        ShellInfoViewFactory.viewInfo(this::loadViewInfo);
//    }

    @Override
    protected ShellInfoDefinition loadViewInfo() {
        DerbyView view = this.client().selectView(this.client().viewParam(null, null, this.viewName()));
        if (view == null) {
            return null;
        }
        return ShellInfoDefinition.of(this.getDialect(), view.getName())
                .comment(view.getComment())
                .definition(view.getDefinition())
                .createDefinition(this.client().showCreate(view.getName()));
    }

    // 旧实现：已由父类 ShellDBViewTreeItem 统一实现（作用域由 DBClient#applyScope 折算），原文注释保留待清理。
    //    @Override
    //    public void cloneObject() {
    //        StageManager.showMask(this.getWindow(), () -> {
    //            try {
    //                String cloneName = this.viewName() + DBUtil.genCloneName();
    //                this.client().cloneView(this.dbName(), this.schema(), this.viewName(), cloneName);
    //                DerbyView cloneView = this.client().selectView(this.dbName(), this.schema(), cloneName);
    //                this.parent().addView(cloneView);
    //            } catch (Exception ex) {
    //                MessageBox.exception(ex, this.getWindow());
    //            }
    //        });
    //    }

    // 旧实现：已由父类 ShellDBViewTreeItem#confirmDeleteMessage 统一为模板方法，原文注释保留待清理
    //    @Override
    //    protected String confirmDeleteMessage() {
    //        return ShellI18nHelper.confirmDeleteView(this.viewName());
    //    }

    // 旧实现：已由父类 ShellDBViewTreeItem#dropObject 统一为模板方法，原文注释保留待清理
    //    @Override
    //    protected void dropObject() {
    //        this.client().dropView(this.value());
    //    }

//    @Override
//    protected void onDropped() {
//        super.onDropped();
//    }

    // 旧实现：已由父类 ShellDBViewTreeItem#renameObject 统一为模板方法，原文注释保留待清理
    //    @Override
    //    protected void renameObject(String oldName, String newName) {
    //        this.client().renameView(this.dbName(), this.schema(), oldName, newName);
    //    }

    @Override
    protected void onRenamed(String oldName, String newName) {
        super.onRenamed(oldName, newName);
        this.value().setColumns(null);
        this.parent().doSort();
    }

    @Override
    protected void appendMenuItems(List<MenuItem> items) {
        // 旧实现：基类视图菜单未接入导出时由 Derby 方言在此补；现基类已与表节点同位置统一接入，
        // 此处再加会出现两条「导出数据」，旧行注释保留
        // items.add(MenuItemHelper.exportData(this::export));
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
}
