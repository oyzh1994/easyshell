package cn.oyzh.easyshell.trees.h2.view;

import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.db.param.DBColumnSelectParam;
import cn.oyzh.fx.db.param.DBRecordDeleteParam;
import cn.oyzh.fx.db.param.DBRecordInsertParam;
import cn.oyzh.fx.db.param.DBRecordSelectParam;
import cn.oyzh.fx.db.param.DBRecordUpdateParam;
import cn.oyzh.common.dto.Paging;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.trees.db.group.ShellDBViewsTreeItem;
import cn.oyzh.easyshell.db.info.ShellInfoDefinition;
import cn.oyzh.easyshell.h2.ShellH2Client;
import cn.oyzh.easyshell.h2.object.H2Column;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.easyshell.h2.object.H2Record;
import cn.oyzh.easyshell.h2.object.H2RecordFilter;
import cn.oyzh.easyshell.h2.object.H2RecordPrimaryKey;
import cn.oyzh.easyshell.h2.object.H2View;
import cn.oyzh.easyshell.h2.object.H2ViewUpdateMapping;
import cn.oyzh.easyshell.trees.db.object.ShellDBViewTreeItem;
import cn.oyzh.easyshell.trees.db.value.ShellDBViewTreeItemValue;
import cn.oyzh.easyshell.trees.h2.schema.ShellH2SchemaTreeItem;
import cn.oyzh.easyshell.db.data.ShellDataViewFactory;
import cn.oyzh.easyshell.util.h2.ShellH2ViewFactory;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.record.DBRecordData;
import cn.oyzh.fx.db.record.DBRecordPrimaryKey;
import cn.oyzh.fx.gui.menu.MenuItemHelper;
import cn.oyzh.fx.gui.svg.glyph.database.ViewSVGGlyph;
import cn.oyzh.fx.gui.tree.view.RichTreeView;
import cn.oyzh.fx.plus.information.MessageBox;
import javafx.scene.control.MenuItem;

import java.util.List;

/**
 * H2视图节点
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class ShellH2ViewTreeItem extends ShellDBViewTreeItem<ShellDBViewTreeItemValue, H2View, ShellH2Client, ShellDBViewsTreeItem<ShellH2Client>> {

    /**
     * 构造视图节点
     *
     * @param view     视图对象
     * @param treeView 树视图
     */
    public ShellH2ViewTreeItem(H2View view, RichTreeView treeView) {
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
//             H2View cloneView = this.client().selectView(this.dbName(), this.schema(), cloneName);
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
    public ShellH2SchemaTreeItem schemaItem() {
        return this.scopeItem();
    }

    // 旧实现：返回 H2 根节点，但 db 层事件订阅端统一按模式节点过滤，故改为返回模式节点。原文注释保留待清理。
//    /**
//     * 获取数据库树节点
//     *
//     * @return 数据库树节点
//     */
//    public ShellH2RootTreeItem dbItem() {
//        ShellH2SchemaTreeItem schemaItem = this.schemaItem();
//        return schemaItem == null ? null : schemaItem.parent();
//    }

    /**
     * 获取数据库树节点
     *
     * @return 数据库树节点
     */
    @Override
    public ShellH2SchemaTreeItem dbItem() {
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

    /**
     * 获取视图列列表
     * <p>
     * H2 的列需要先应用可更新映射，记录页参数依赖具体列类型。
     *
     * @return 视图列列表
     */
    @Override
    public DBColumns<H2Column> columns() {
        return this.viewColumns();
    }

    /**
     * 获取视图列信息
     * <p>
     * H2 需要把可更新映射应用到列上，属本方言的差异实现，其余部分沿用父类。
     *
     * @return 视图列信息
     */
    @Override
    public DBColumns<H2Column> viewColumns() {
        DBColumns<H2Column> columns = DBColumns.of(super.columns());
        this.value().setColumns(columns);
        H2ViewUpdateMapping mapping = this.client().viewUpdateMapping(
                this.dbName(), this.schema(), this.viewName(), columns);
        this.value().setUpdateMapping(mapping);
        if (mapping != null) {
            mapping.applyTo(columns);
        }
        return columns;
    }

    /**
     * 视图是否可更新
     * <p>
     * H2 需要先加载可更新映射才能判断，其余逻辑沿用父类。
     *
     * @return 是否可更新
     */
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
    //    public DBColumns<H2Column> viewColumns() {
    //        DBColumns<H2Column> columns = new DBColumns<>(
    //                this.client().viewColumns(new DBColumnSelectParam(this.dbName(), this.schema(), this.viewName())));
    //        this.value().setColumns(columns);
    //        H2ViewUpdateMapping mapping = this.client().viewUpdateMapping(
    //                this.dbName(), this.schema(), this.viewName(), columns);
    //        this.value().setUpdateMapping(mapping);
    //        if (mapping != null) {
    //            mapping.applyTo(columns);
    //        }
    //        return (DBColumns<H2Column>) this.value().getColumns();
    //    }

    // 旧实现：已由父类 ShellDBViewTreeItem 统一实现（作用域由 DBClient#applyScope 折算），原文注释保留待清理。
    //    /**
    //     * 获取视图列列表
    //     *
    //     * @return 视图列列表
    //     */
    //    public DBColumns<H2Column> columns() {
    //        // 视图定义可能被设计器、终端或 SQL 修改，字段列表必须实时读取
    //        return this.viewColumns();
    //    }

    // 旧实现：已由父类 ShellDBViewTreeItem 统一实现（作用域由 DBClient#applyScope 折算），原文注释保留待清理。
    //    /**
    //     * 获取主键列，优先返回自动递增列
    //     *
    //     * @return 主键列
    //     */
    //    public H2Column getPrimaryKey() {
    //        if (this.value().getColumns() == null) {
    //            this.viewColumns();
    //        }
    //        return (H2Column) DBColumnUtil.getPrimaryKey(this.value().columns());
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
//     public Paging<H2Record> recordPage(long pageNo, long limit, List<H2RecordFilter> filters,
//                                        List<H2Column> columns) {
//         DBRecordSelectParam<H2Column, H2RecordPrimaryKey> param = new DBRecordSelectParam<>(this.dbName(), null);
//         param.setLimit(limit);
//         param.setReadonly(!this.isUpdatable());
//         param.setFilters(filters);
//         param.setColumns(columns);
//         param.setDbName(this.dbName());
//         param.setSchema(this.schema());
//         param.setStart(pageNo * limit);
//         param.setTableName(this.viewName());
//         List<H2Record> records = this.client().selectRecords(param);
//         long count = this.client().selectRecordCount(param);
//         Paging<H2Record> paging = new Paging<>(records, limit, count);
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
//     public long insertRecord(DBRecordData recordData, H2RecordPrimaryKey primaryKey) {
//         H2ViewUpdateMapping mapping = this.requireUpdateMapping();
//         H2RecordPrimaryKey sourcePrimaryKey = this.mapPrimaryKey(primaryKey, mapping);
//         DBRecordInsertParam<H2RecordPrimaryKey> param = new DBRecordInsertParam<>(this.dbName(), null);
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
//         H2ViewUpdateMapping mapping = this.requireUpdateMapping();
//         DBRecordDeleteParam<H2RecordPrimaryKey> param = new DBRecordDeleteParam<>(this.dbName(), null);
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
//     public long deleteRecord(H2RecordPrimaryKey primaryKey) {
//         H2ViewUpdateMapping mapping = this.requireUpdateMapping();
//         DBRecordDeleteParam<H2RecordPrimaryKey> param = new DBRecordDeleteParam<>(this.dbName(), null);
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
//     public H2Record selectRecord(H2RecordPrimaryKey primaryKey) {
//         H2ViewUpdateMapping mapping = this.requireUpdateMapping();
//         DBRecordSelectParam<H2Column, H2RecordPrimaryKey> param = new DBRecordSelectParam<>(this.dbName(), null);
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
//     public long updateRecord(DBRecordData recordData, H2RecordPrimaryKey primaryKey) {
//         H2ViewUpdateMapping mapping = this.requireUpdateMapping();
//         DBRecordUpdateParam<H2RecordPrimaryKey> param = new DBRecordUpdateParam<>(this.dbName(), null);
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
//         H2ViewUpdateMapping mapping = this.requireUpdateMapping();
//         DBRecordUpdateParam<H2RecordPrimaryKey> param = new DBRecordUpdateParam<>(this.dbName(), null);
//         param.setDbName(this.dbName());
//         param.setSchema(this.schema());
//         param.setTableName(mapping.getTableName());
//         param.setUpdateRecord(this.mapRecordData(recordData, mapping));
//         param.setRecord(this.mapRecordData(originalRecordData, mapping));
//         return this.client().updateRecord(param);
//     }

    /**
     * 记录操作的目标表名称
     * <p>
     * H2 的普通视图不能直接写入，必须映射到基础表，这里返回映射后的表名。
     *
     * @return 目标表名称
     */
    @Override
    protected String recordTableName() {
        return this.requireUpdateMapping().getTableName();
    }

    /**
     * 记录查询是否只读
     *
     * @return 只读返回 true
     */
    @Override
    protected boolean recordReadonly() {
        return !this.isUpdatable();
    }

    /**
     * 主键映射
     *
     * @param primaryKey 视图主键
     * @return 基础表主键
     */
    @Override
    protected DBRecordPrimaryKey<?> mapPrimaryKey(DBRecordPrimaryKey<?> primaryKey) {
        return this.mapPrimaryKey((H2RecordPrimaryKey) primaryKey, this.requireUpdateMapping());
    }

    /**
     * 记录数据映射
     *
     * @param recordData 视图记录
     * @return 基础表记录
     */
    @Override
    protected DBRecordData mapRecordData(DBRecordData recordData) {
        return this.mapRecordData(recordData, this.requireUpdateMapping());
    }

    /**
     * 获取并校验更新映射
     *
     * @return 更新映射
     */
    private H2ViewUpdateMapping requireUpdateMapping() {
        H2ViewUpdateMapping mapping = this.value().getUpdateMapping();
        if (mapping == null) {
            this.columns();
            mapping = this.value().getUpdateMapping();
        }
        if (mapping == null) {
            throw new IllegalStateException("H2 view is not updatable: " + this.viewName());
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
    private DBRecordData mapRecordData(DBRecordData recordData, H2ViewUpdateMapping mapping) {
        if (recordData == null) {
            return null;
        }
        List<H2Column> sourceColumns = this.client().selectColumns(new DBColumnSelectParam(this.dbName(), this.schemaItem().schema(), mapping.getTableName()));
        DBRecordData result = new DBRecordData();
        for (var entry : recordData.entrySet()) {
            String sourceName = mapping.sourceColumn(entry.getKey().getName());
            H2Column sourceColumn = sourceColumns.stream()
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
    private H2RecordPrimaryKey mapPrimaryKey(H2RecordPrimaryKey primaryKey,
                                             H2ViewUpdateMapping mapping) {
        if (primaryKey == null) {
            return null;
        }
        String sourceName = mapping.sourceColumn(primaryKey.getColumnName());
        if (StringUtil.isBlank(sourceName)) {
            return null;
        }
        H2RecordPrimaryKey result = new H2RecordPrimaryKey();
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
        // 旧实现：固定按表类别且未传作用域，H2 视图会列出表或预选到当前模式而非所属模式
        // ShellH2ViewFactory.exportData(this.client(), this.viewName());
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
        H2View view = this.client().selectView(this.client().viewParam(null, null, this.viewName()));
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
    //                H2View cloneView = this.client().selectView(this.dbName(), this.schema(), cloneName);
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
        // 旧实现：基类视图菜单未接入导出时由 H2 方言在此补；现基类已与表节点同位置统一接入，
        // 此处再加会出现两条「导出数据」，旧行注释保留
        // items.add(MenuItemHelper.exportData(this::export));
    }
}
