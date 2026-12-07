package cn.oyzh.easyshell.trees.db2.view;

import cn.oyzh.common.dto.Paging;
import cn.oyzh.easyshell.trees.db.group.ShellDBViewGroupTreeItem;
import cn.oyzh.easyshell.db.info.ShellInfoDefinition;
import cn.oyzh.fx.db.param.DBRecordDeleteParam;
import cn.oyzh.fx.db.param.DBRecordSelectParam;
import cn.oyzh.fx.db.param.DBRecordUpdateParam;
import cn.oyzh.fx.db.param.DBRecordInsertParam;
import cn.oyzh.easyshell.db2.ShellDb2Client;
import cn.oyzh.easyshell.db2.object.Db2Column;
import cn.oyzh.easyshell.db2.object.Db2Record;
import cn.oyzh.easyshell.db2.object.Db2RecordFilter;
import cn.oyzh.easyshell.db2.object.Db2RecordPrimaryKey;
import cn.oyzh.easyshell.db2.object.Db2View;
import cn.oyzh.easyshell.trees.db.object.ShellDBViewTreeItem;
import cn.oyzh.easyshell.trees.db.value.ShellDBObjectTreeItemValue;
import cn.oyzh.easyshell.trees.db2.schema.ShellDb2SchemaTreeItem;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.record.DBRecordData;
import cn.oyzh.fx.gui.svg.glyph.database.ViewSVGGlyph;
import cn.oyzh.fx.gui.tree.view.RichTreeView;
import cn.oyzh.fx.plus.information.MessageBox;

import java.util.List;
import cn.oyzh.fx.db.param.DBColumnSelectParam;

/**
 * Db2数据库树视图节点
 *
 * @author oyzh
 * @since 2026-09-02
 */
public class ShellDb2ViewTreeItem extends ShellDBViewTreeItem<ShellDBObjectTreeItemValue, Db2View, ShellDb2Client, ShellDBViewGroupTreeItem<ShellDb2Client>> {

    /**
     * 构造Db2数据库树视图节点
     *
     * @param view     视图
     * @param treeView 树视图
     */
    public ShellDb2ViewTreeItem(Db2View view, RichTreeView treeView) {
        super(treeView, view);
        this.setValue(new ShellDBObjectTreeItemValue(this, this::viewName, ViewSVGGlyph::new));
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

    // 旧实现：把库名当模式名（分层方言错、Oracle/达梦直接 null），
    // 模式名已由 ShellDBSchemaTreeItem#schema() 沿父链提供，原文注释保留待清理
//    /**
//     * 获取模式名称
//     *
//     * @return 模式名称
//     */
//    public String schema() {
//        return this.dbName();
//    }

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
     * 获取所属模式节点
     *
     * @return 模式节点
     */
    @Override
    public ShellDb2SchemaTreeItem dbItem() {
        return (ShellDb2SchemaTreeItem) this.parent().parent();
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

    // 旧实现：已由父类 ShellDBViewTreeItem#dropObject 统一为模板方法，原文注释保留待清理
    //    @Override
    //    protected void dropObject() {
    //        this.dbItem().dropView(this.value());
    //    }

    // 已由父类 ShellDBViewTreeItem 的统一实现取代（含统一事件发布），原文注释保留待清理。
//    protected void onDropped() {
//        ShellDb2EventUtil.dropView(this);
//    }

    // 旧实现：已由父类 ShellDBViewTreeItem#renameObject 统一为模板方法，原文注释保留待清理
    //    @Override
    //    protected void renameObject(String oldName, String newName) {
    //        this.dbItem().renameView(oldName, newName);
    //    }

    // 已由父类 ShellDBViewTreeItem 的统一实现取代（含统一事件发布），原文注释保留待清理。
//    protected void onRenamed(String oldName, String newName) {
//        ShellDb2EventUtil.viewRenamed(oldName, newName, this.dbItem());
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
//             Db2View view = this.dbItem().selectView(cloneView);
//             this.parent().addView(view);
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
        Db2View view = this.dbItem().selectView(this.viewName());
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
    //     * 获取视图列
    //     *
    //     * @return 视图列
    //     */
    //    public DBColumns<Db2Column> viewColumns() {
    //        this.value().setColumns(new DBColumns<>(this.columns()));
    //        return (DBColumns<Db2Column>) this.value().getColumns();
    //    }

    // 旧实现：已由父类 ShellDBViewTreeItem 统一实现（作用域由 DBClient#applyScope 折算），原文注释保留待清理。
    //    /**
    //     * 查询列
    //     *
    //     * @return 列
    //     */
    //    public DBColumns<Db2Column> columns() {
    //        return DBColumns.of(this.client().viewColumns(new DBColumnSelectParam(this.dbName(), this.schema(), this.viewName())));
    //    }

    // 旧实现：已由父类 ShellDBViewTreeItem 统一实现（作用域由 DBClient#applyScope 折算），原文注释保留待清理。
    //    /**
    //     * 获取主键列，优先返回自动递增列
    //     *
    //     * @return 主键列
    //     */
    //    public Db2Column getPrimaryKey() {
    //        if (this.value().getColumns() == null) {
    //            this.viewColumns();
    //        }
    //        return (Db2Column) DBColumnUtil.getPrimaryKey(this.value().columns());
    //    }

    // 旧实现：已由父类 ShellDBViewTreeItem 统一实现（作用域由 DBClient#applyScope 折算），原文注释保留待清理。
    //    /**
    //     * 判断视图是否可更新
    //     *
    //     * @return 是否可更新
    //     */
    //    public boolean isUpdatable() {
    //        return this.value().isUpdatable();
    //    }

    // 已上移到基类：记录操作（分页/增删改查）与完整信息加载由 ShellDBTableTreeItem / ShellDBViewTreeItem 统一实现，原文注释保留待清理。
//     /**
//      * 分页查询记录
//      *
//      * @param pageNo  页码
//      * @param limit   每页数量
//      * @param filters 过滤条件
//      * @param columns 列
//      * @return 分页数据
//      */
//     public Paging<Db2Record> recordPage(long pageNo, long limit, List<Db2RecordFilter> filters, List<Db2Column> columns) {
//         DBRecordSelectParam<Db2Column, Db2RecordPrimaryKey> param = new DBRecordSelectParam<>(null, this.dbName());
//         param.setLimit(limit);
//         param.setFilters(filters);
//         param.setColumns(columns);
//         param.setStart(pageNo * limit);
//         param.setDbName(this.dbName());
//         param.setSchema(this.schema());
//         param.setTableName(this.viewName());
//         List<Db2Record> records = this.client().viewRecords(param);
//         long count = this.client().selectRecordCount(param);
//         Paging<Db2Record> paging = new Paging<>(records, limit, count);
//         paging.currentPage(pageNo);
//         return paging;
//     }

    // 已上移到基类：记录操作（分页/增删改查）与完整信息加载由 ShellDBTableTreeItem / ShellDBViewTreeItem 统一实现，原文注释保留待清理。
//     /**
//      * 新增记录
//      *
//      * @param recordData 记录数据
//      * @return 影响行数
//      */
//     public long insertRecord(DBRecordData recordData) {
//         return this.insertRecord(recordData, null);
//     }

    // 已上移到基类：记录操作（分页/增删改查）与完整信息加载由 ShellDBTableTreeItem / ShellDBViewTreeItem 统一实现，原文注释保留待清理。
//     /**
//      * 新增记录
//      *
//      * @param recordData 记录数据
//      * @param primaryKey 主键
//      * @return 影响行数
//      */
//     public long insertRecord(DBRecordData recordData, Db2RecordPrimaryKey primaryKey) {
//         DBRecordInsertParam<Db2RecordPrimaryKey> param = new DBRecordInsertParam<>(this.dbName(), this.schema());
//         param.setRecord(recordData);
//         param.setDbName(this.dbName());
//         param.setSchema(this.schema());
//         param.setPrimaryKey(primaryKey);
//         param.setTableName(this.viewName());
//         return this.client().insertRecord(param);
//     }

    // 已上移到基类：记录操作（分页/增删改查）与完整信息加载由 ShellDBTableTreeItem / ShellDBViewTreeItem 统一实现，原文注释保留待清理。
//     /**
//      * 删除记录
//      *
//      * @param recordData 记录数据
//      * @return 影响行数
//      */
//     public long deleteRecord(DBRecordData recordData) {
//         DBRecordDeleteParam<?> param = new DBRecordDeleteParam<>(this.dbName(), this.schema());
//         param.setRecord(recordData);
//         param.setDbName(this.dbName());
//         param.setSchema(this.schema());
//         param.setTableName(this.viewName());
//         return this.client().deleteRecord(param);
//     }

    // 已上移到基类：记录操作（分页/增删改查）与完整信息加载由 ShellDBTableTreeItem / ShellDBViewTreeItem 统一实现，原文注释保留待清理。
//     /**
//      * 删除记录
//      *
//      * @param primaryKey 主键
//      * @return 影响行数
//      */
//     public long deleteRecord(Db2RecordPrimaryKey primaryKey) {
//         DBRecordDeleteParam<Db2RecordPrimaryKey> param = new DBRecordDeleteParam<>(this.dbName(), this.schema());
//         param.setDbName(this.dbName());
//         param.setSchema(this.schema());
//         param.setTableName(this.viewName());
//         param.setPrimaryKey(primaryKey);
//         return this.client().deleteRecord(param);
//     }

    // 已上移到基类：记录操作（分页/增删改查）与完整信息加载由 ShellDBTableTreeItem / ShellDBViewTreeItem 统一实现，原文注释保留待清理。
//     /**
//      * 查询记录
//      *
//      * @param primaryKey 主键
//      * @return 记录
//      */
//     public Db2Record selectRecord(Db2RecordPrimaryKey primaryKey) {
//         DBRecordSelectParam<Db2Column, Db2RecordPrimaryKey> param = new DBRecordSelectParam<>(null, this.dbName());
//         param.setTableName(this.viewName());
//         param.setPrimaryKey(primaryKey);
//         return this.client().selectRecord(param);
//     }

    // 已上移到基类：记录操作（分页/增删改查）与完整信息加载由 ShellDBTableTreeItem / ShellDBViewTreeItem 统一实现，原文注释保留待清理。
//     /**
//      * 修改记录
//      *
//      * @param recordData 记录数据
//      * @param primaryKey 主键
//      * @return 影响行数
//      */
//     public long updateRecord(DBRecordData recordData, Db2RecordPrimaryKey primaryKey) {
//         DBRecordUpdateParam<Db2RecordPrimaryKey> param = new DBRecordUpdateParam<>(this.dbName(), this.schema());
//         param.setTableName(this.viewName());
//         param.setPrimaryKey(primaryKey);
//         param.setUpdateRecord(recordData);
//         return this.client().updateRecord(param);
//     }

    // 已上移到基类：记录操作（分页/增删改查）与完整信息加载由 ShellDBTableTreeItem / ShellDBViewTreeItem 统一实现，原文注释保留待清理。
//     /**
//      * 修改记录
//      *
//      * @param recordData         记录数据
//      * @param originalRecordData 原始记录数据
//      * @return 影响行数
//      */
//     public long updateRecord(DBRecordData recordData, DBRecordData originalRecordData) {
//         DBRecordUpdateParam<Db2RecordPrimaryKey> param = new DBRecordUpdateParam<>(this.dbName(), this.schema());
//         param.setDbName(this.dbName());
//         param.setSchema(this.schema());
//         param.setTableName(this.viewName());
//         param.setUpdateRecord(recordData);
//         param.setRecord(originalRecordData);
//         return this.client().updateRecord(param);
//     }
}
