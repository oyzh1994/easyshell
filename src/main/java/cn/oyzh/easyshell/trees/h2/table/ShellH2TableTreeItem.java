package cn.oyzh.easyshell.trees.h2.table;

import cn.oyzh.common.dto.Paging;
import cn.oyzh.easyshell.trees.db.group.ShellDBTableGroupTreeItem;
import cn.oyzh.easyshell.db.info.ShellInfoTable;
import cn.oyzh.easyshell.h2.ShellH2Client;
import cn.oyzh.easyshell.h2.object.H2Column;
import cn.oyzh.easyshell.h2.object.H2Record;
import cn.oyzh.easyshell.h2.object.H2RecordFilter;
import cn.oyzh.easyshell.h2.object.H2RecordPrimaryKey;
import cn.oyzh.easyshell.h2.object.H2Table;
import cn.oyzh.easyshell.trees.db.object.ShellDBTableTreeItem;
import cn.oyzh.easyshell.trees.db.value.ShellDBObjectTreeItemValue;
import cn.oyzh.easyshell.trees.h2.schema.ShellH2SchemaTreeItem;
import cn.oyzh.easyshell.util.h2.ShellH2ViewFactory;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.param.DBRecordDeleteParam;
import cn.oyzh.fx.db.param.DBRecordInsertParam;
import cn.oyzh.fx.db.param.DBRecordSelectParam;
import cn.oyzh.fx.db.param.DBRecordUpdateParam;
import cn.oyzh.fx.db.record.DBRecordData;
import cn.oyzh.fx.gui.svg.glyph.database.TableSVGGlyph;
import cn.oyzh.fx.gui.tree.view.RichTreeView;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.i18n.I18nHelper;

import java.util.List;
import cn.oyzh.fx.db.param.DBColumnSelectParam;

/**
 * H2表节点
 *
 * @author oyzh
 * @since 2026-11-03
 */
public class ShellH2TableTreeItem extends ShellDBTableTreeItem<ShellDBObjectTreeItemValue, H2Table, ShellH2Client, ShellDBTableGroupTreeItem<ShellH2Client>> {

    // 旧实现：字段缓存与清空入口已由父类 ShellDBTableTreeItem 统一提供，原文注释保留待清理。
    //    /**
    //     * 最近一次加载的字段列表
    //     */
    //    private DBColumns<H2Column> columns;

    /**
     * 构造表节点
     *
     * @param table    表对象
     * @param treeView 树视图
     */
    public ShellH2TableTreeItem(H2Table table, RichTreeView treeView) {
        super(treeView, table);
        this.setValue(new ShellDBObjectTreeItemValue(this, this::tableName, TableSVGGlyph::new));
    }

    // 旧实现：已由父类 ShellDBTableTreeItem 统一实现（作用域由 DBClient#applyScope 折算），原文注释保留待清理。
    //    /**
    //     * 获取表名称
    //     *
    //     * @return 表名称
    //     */
    //    public String tableName() {
    //        return this.objectName();
    //    }

    // 旧实现：返回 H2 根节点，但 db 层事件订阅端统一按模式节点过滤，故改为返回模式节点。原文注释保留待清理。
//    /**
//     * 获取数据库树节点
//     *
//     * @return 数据库树节点
//     */
//    public ShellH2RootTreeItem dbItem() {
//        ShellH2SchemaTreeItem schemaItem = this.scopeItem();
//        return schemaItem == null ? null : schemaItem.parent();
//    }

    /**
     * 获取数据库树节点
     *
     * @return 数据库树节点
     */
    @Override
    public ShellH2SchemaTreeItem dbItem() {
        return this.scopeItem();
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

    // 旧实现：已由父类 ShellDBTableTreeItem 统一实现（作用域由 DBClient#applyScope 折算），原文注释保留待清理。
    //    /**
    //     * 获取字段列表
    //     *
    //     * @return 字段列表
    //     */
    //    public DBColumns<H2Column> columns() {
    //        // 表结构可能被设计器、终端或 SQL 修改，字段列表必须实时读取，避免记录页继续显示旧字段
    //        this.columns = new DBColumns<>(this.client().selectColumns(
    //                new DBColumnSelectParam(this.dbName(), this.schema(), this.tableName())));
    //        return this.columns;
    //    }

    /**
     * 获取字段列表
     * <p>
     * 记录页与主键判断需要具体列类型，这里把父类的统一查询结果做类型化封装。
     *
     * @return 字段列表
     */
    @Override
    public DBColumns<H2Column> columns() {
        return DBColumns.of(super.columns());
    }

    // 旧实现：字段缓存与清空入口已由父类 ShellDBTableTreeItem 统一提供，原文注释保留待清理。
    //    /**
    //     * 清空字段缓存
    //     */
    //    public void clearColumns() {
    //        this.columns = null;
    //    }

    // 旧实现：已由父类 ShellDBTableTreeItem 统一实现（作用域由 DBClient#applyScope 折算），原文注释保留待清理。
    //    /**
    //     * 获取主键列，优先返回自动递增列
    //     *
    //     * @return 主键列
    //     */
    //    public H2Column getPrimaryKey() {
    //        List<H2Column> primaryKeys = this.columns().primaryKeys();
    //        return primaryKeys.isEmpty() ? null : primaryKeys.getFirst();
    //    }

    // 已上移到基类：记录操作（分页/增删改查）与完整信息加载由 ShellDBTableTreeItem / ShellDBViewTreeItem 统一实现，原文注释保留待清理。
//     /**
//      * 分页查询表记录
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
//         param.setStart(pageNo * limit);
//         param.setFilters(filters);
//         param.setColumns(columns);
//         param.setDbName(this.dbName());
//         param.setSchema(this.schema());
//         param.setTableName(this.tableName());
//         List<H2Record> records = this.client().selectRecords(param);
//         long count = this.client().selectRecordCount(param);
//         Paging<H2Record> paging = new Paging<>(records, limit, count);
//         paging.currentPage(pageNo);
//         return paging;
//     }

    // 已上移到基类：记录操作（分页/增删改查）与完整信息加载由 ShellDBTableTreeItem / ShellDBViewTreeItem 统一实现，原文注释保留待清理。
//     /**
//      * 新增表记录
//      *
//      * @param recordData 记录数据
//      * @return 受影响行数
//      */
//     public long insertRecord(DBRecordData recordData) {
//         return this.insertRecord(recordData, null);
//     }

    // 已上移到基类：记录操作（分页/增删改查）与完整信息加载由 ShellDBTableTreeItem / ShellDBViewTreeItem 统一实现，原文注释保留待清理。
//     /**
//      * 新增表记录
//      *
//      * @param recordData 记录数据
//      * @param primaryKey 主键
//      * @return 受影响行数
//      */
//     public long insertRecord(DBRecordData recordData, H2RecordPrimaryKey primaryKey) {
//         DBRecordInsertParam<H2RecordPrimaryKey> param = new DBRecordInsertParam<>(this.dbName(), null);
//         param.setRecord(recordData);
//         param.setDbName(this.dbName());
//         param.setSchema(this.schema());
//         param.setPrimaryKey(primaryKey);
//         param.setTableName(this.tableName());
//         return this.client().insertRecord(param);
//     }

    // 已上移到基类：记录操作（分页/增删改查）与完整信息加载由 ShellDBTableTreeItem / ShellDBViewTreeItem 统一实现，原文注释保留待清理。
//     /**
//      * 删除表记录
//      *
//      * @param recordData 记录数据
//      * @return 受影响行数
//      */
//     public long deleteRecord(DBRecordData recordData) {
//         DBRecordDeleteParam<H2RecordPrimaryKey> param = new DBRecordDeleteParam<>(this.dbName(), null);
//         param.setDbName(this.dbName());
//         param.setSchema(this.schema());
//         param.setTableName(this.tableName());
//         param.setRecord(recordData);
//         return this.client().deleteRecord(param);
//     }

    // 已上移到基类：记录操作（分页/增删改查）与完整信息加载由 ShellDBTableTreeItem / ShellDBViewTreeItem 统一实现，原文注释保留待清理。
//     /**
//      * 删除表记录
//      *
//      * @param primaryKey 主键
//      * @return 受影响行数
//      */
//     public long deleteRecord(H2RecordPrimaryKey primaryKey) {
//         DBRecordDeleteParam<H2RecordPrimaryKey> param = new DBRecordDeleteParam<>(this.dbName(), null);
//         param.setDbName(this.dbName());
//         param.setSchema(this.schema());
//         param.setTableName(this.tableName());
//         param.setPrimaryKey(primaryKey);
//         return this.client().deleteRecord(param);
//     }

    // 已上移到基类：记录操作（分页/增删改查）与完整信息加载由 ShellDBTableTreeItem / ShellDBViewTreeItem 统一实现，原文注释保留待清理。
//     /**
//      * 查询单条表记录
//      *
//      * @param primaryKey 主键
//      * @return 表记录
//      */
//     public H2Record selectRecord(H2RecordPrimaryKey primaryKey) {
//         DBRecordSelectParam<H2Column, H2RecordPrimaryKey> param = new DBRecordSelectParam<>(this.dbName(), null);
//         param.setDbName(this.dbName());
//         param.setSchema(this.schema());
//         param.setTableName(this.tableName());
//         param.setColumns(this.columns());
//         param.setPrimaryKey(primaryKey);
//         return this.client().selectRecord(param);
//     }

    // 已上移到基类：记录操作（分页/增删改查）与完整信息加载由 ShellDBTableTreeItem / ShellDBViewTreeItem 统一实现，原文注释保留待清理。
//     /**
//      * 更新表记录
//      *
//      * @param recordData 记录数据
//      * @param primaryKey 主键
//      * @return 受影响行数
//      */
//     public long updateRecord(DBRecordData recordData, H2RecordPrimaryKey primaryKey) {
//         DBRecordUpdateParam<H2RecordPrimaryKey> param = new DBRecordUpdateParam<>(this.dbName(), null);
//         param.setDbName(this.dbName());
//         param.setSchema(this.schema());
//         param.setTableName(this.tableName());
//         param.setPrimaryKey(primaryKey);
//         param.setUpdateRecord(recordData);
//         return this.client().updateRecord(param);
//     }

    // 已上移到基类：记录操作（分页/增删改查）与完整信息加载由 ShellDBTableTreeItem / ShellDBViewTreeItem 统一实现，原文注释保留待清理。
//     /**
//      * 更新表记录
//      *
//      * @param recordData         记录数据
//      * @param originalRecordData 原始记录数据
//      * @return 受影响行数
//      */
//     public long updateRecord(DBRecordData recordData, DBRecordData originalRecordData) {
//         DBRecordUpdateParam<H2RecordPrimaryKey> param = new DBRecordUpdateParam<>(this.dbName(), null);
//         param.setDbName(this.dbName());
//         param.setSchema(this.schema());
//         param.setTableName(this.tableName());
//         param.setUpdateRecord(recordData);
//         param.setRecord(originalRecordData);
//         return this.client().updateRecord(param);
//     }

    // 旧实现：已由父类 ShellDBTableTreeItem#open/#design 统一为模板方法，原文注释保留待清理
    //    @Override
    //    public void open() {
    //        ShellH2EventUtil.tableOpen(this.client(), this.schema(), this.tableName());
    //    }
    //
    //    @Override
    //    public void design() {
    //        ShellH2EventUtil.designTable(this.client(), this.schema(), this.tableName());
    //    }

    @Override
    protected boolean reloadBeforeDesign() {
        return false;
    }

    // 旧实现：已由父类 ShellDBTableTreeItem 统一实现（作用域由 DBClient#applyScope 折算），原文注释保留待清理。
    //    @Override
    //    public void clear() {
    //        if (MessageBox.confirm(ShellI18nHelper.confirmClearTable(this.tableName()), this.getWindow())) {
    //            try {
    //                this.client().clearTable(this.dbName(), this.schema(), this.tableName());
    //                ShellDBTableEventUtil.tableCleared(this, this.dbItem());
    //            } catch (Exception ex) {
    //                MessageBox.exception(ex, this.getWindow());
    //            }
    //        }
    //    }

    // 旧实现：已由父类 ShellDBTableTreeItem 统一实现（作用域由 DBClient#applyScope 折算），原文注释保留待清理。
    //    @Override
    //    public void truncate() {
    //        if (MessageBox.confirm(ShellI18nHelper.confirmTruncateTable(this.tableName()), this.getWindow())) {
    //            try {
    //                this.client().truncateTable(this.dbName(), this.schema(), this.tableName());
    //                ShellDBTableEventUtil.tableTruncated(this, this.dbItem());
    //            } catch (Exception ex) {
    //                MessageBox.exception(ex, this.getWindow());
    //            }
    //        }
    //    }

    // 旧实现：已由父类 ShellDBTableTreeItem#confirmDeleteMessage 统一为模板方法，原文注释保留待清理
    //    @Override
    //    protected String confirmDeleteMessage() {
    //        return ShellI18nHelper.confirmDeleteTable(this.tableName());
    //    }

    // 旧实现：已由父类 ShellDBTableTreeItem#dropObject 统一为模板方法，原文注释保留待清理
    //    @Override
    //    protected void dropObject() {
    //        this.client().dropTable(this.dbName(), this.schema(), this.tableName());
    //    }

    @Override
    protected void onDropped() {
        super.onDropped();
    }

    // 旧实现：已由父类 ShellDBTableTreeItem#renameObject 统一为模板方法，原文注释保留待清理
    //    @Override
    //    protected void renameObject(String oldName, String newName) {
    //        this.client().renameTable(this.dbName(), this.schema(), oldName, newName);
    //    }

    @Override
    protected void onRenamed(String oldName, String newName) {
        super.onRenamed(oldName, newName);
        // 字段缓存已由父类统一维护
        this.clearColumnsCache();
        this.parent().doSort();
    }

    @Override
    public void dump() {
        ShellH2ViewFactory.dumpData(this.client(), this.schema(), this.tableName(), 2, 0);
    }

    @Override
    public void export() {
        ShellH2ViewFactory.exportData(this.client(), this.tableName());
    }

    // 旧实现：已由父类 ShellDBTableTreeItem 统一实现（作用域由 DBClient#applyScope 折算），原文注释保留待清理。
    //    @Override
    //    public void cloneObject(boolean includeRecords) {
    //        StageManager.showMask(this.getWindow(), () -> {
    //            try {
    //                String cloneName = this.tableName() + DBUtil.genCloneName();
    //                this.client().cloneTable(this.dbName(), this.schema(), this.tableName(), cloneName, includeRecords);
    //                H2Table cloneTable = this.client().selectTable(this.dbName(), this.schema(), cloneName);
    //                this.parent().addTable(cloneTable);
    //            } catch (Exception ex) {
    //                MessageBox.exception(ex, this.getWindow());
    //            }
    //        });
    //    }

    // 已上移到基类：克隆流程（复制 → 重新查询 → 挂载到分组）由 ShellDBTableTreeItem / ShellDBViewTreeItem 统一实现，原文注释保留待清理。
//     /**
//      * 克隆表实际业务
//      *
//      * @param includeRecord 是否包含数据
//      */
//     @Override
//     protected void doCloneTable(boolean includeRecord) {
//         try {
//             String cloneName = this.cloneName();
//             this.client().cloneTable(this.dbName(), this.schema(), this.tableName(), cloneName, includeRecord);
//             H2Table cloneTable = this.client().selectTable(this.dbName(), this.schema(), cloneName);
//             this.parent().addTable(cloneTable);
//         } catch (Exception ex) {
//             MessageBox.exception(ex, this.getWindow());
//         }
//     }

    // 已由父类统一实现，原文注释保留待清理。
    //    @Override
    //    public void showInfo() {
    //        super.showInfo();
    //        ShellInfoViewFactory.tableInfo(this::loadTableInfo);
    //    }

    @Override
    protected ShellInfoTable loadTableInfo() {
        H2Table table = this.client().selectTable(this.client().tableParam(this.dbName(), this.schema(), this.tableName()));
        if (table == null) {
            return null;
        }
        return ShellInfoTable.of(DBDialect.H2, table.getName())
                .comment(table.getComment())
                .type(table.getType())
                .createDefinition(this.client().showCreate(table.getName()));
    }

    @Override
    public String cloneWithDataText() {
        return I18nHelper.dataAndStructure();
    }

    @Override
    public String cloneStructureText() {
        return I18nHelper.structure();
    }
}
