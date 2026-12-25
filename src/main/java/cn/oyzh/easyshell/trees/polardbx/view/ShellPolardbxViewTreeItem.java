package cn.oyzh.easyshell.trees.polardbx.view;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db.info.ShellInfoDefinition;
import cn.oyzh.easyshell.polardbx.ShellPolardbxClient;
import cn.oyzh.easyshell.polardbx.ShellPolardbxHelper;
import cn.oyzh.easyshell.polardbx.object.PolardbxView;
import cn.oyzh.easyshell.trees.db.group.ShellDBViewsTreeItem;
import cn.oyzh.easyshell.trees.db.object.ShellDBViewTreeItem;
import cn.oyzh.easyshell.trees.db.value.ShellDBViewTreeItemValue;
import cn.oyzh.easyshell.trees.polardbx.database.ShellPolardbxDatabaseTreeItem;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeView;

/**
 * polardbx视图节点
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class ShellPolardbxViewTreeItem extends ShellDBViewTreeItem<ShellDBViewTreeItemValue, PolardbxView, ShellPolardbxClient, ShellDBViewsTreeItem<ShellPolardbxClient>> {

    /**
     * 构造视图节点
     *
     * @param view     视图对象
     * @param treeView 树视图
     */
    public ShellPolardbxViewTreeItem(PolardbxView view, RichTreeView treeView) {
        super(treeView, view);
        this.setValue(new ShellDBViewTreeItemValue(this));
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
    public ShellPolardbxDatabaseTreeItem dbItem() {
        return (ShellPolardbxDatabaseTreeItem) this.parent().parent();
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
     * 记录写入的目标表名称
     * <p>
     * PolarDB-X 不支持直接在视图上 INSERT/UPDATE/DELETE，且 IS_UPDATABLE 恒为 NO；
     * 对「单表 + 简单字段投影」的视图，按视图定义把写入映射到基础表。
     *
     * @return 写入目标表名称
     */
    @Override
    protected String writeTableName() {
        String baseTable = ShellPolardbxHelper.updatableViewBaseTable(this.value().getDefinition());
        if (StringUtil.isNotBlank(baseTable)) {
            return baseTable;
        }
        return super.writeTableName();
    }

    // 已由父类 ShellDBViewTreeItem 的统一实现取代（含统一事件发布），原文注释保留待清理。
//    protected void onDropped() {
//        ShellPolardbxEventUtil.dropView(this);
//    }

    @Override
    protected void renameObject(String oldName, String newName) {
        this.dbItem().renameView(oldName, newName);
    }

    // 已由父类 ShellDBViewTreeItem 的统一实现取代（含统一事件发布），原文注释保留待清理。
//    protected void onRenamed(String oldName, String newName) {
//        ShellPolardbxEventUtil.viewRenamed(oldName, newName, this.dbItem());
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
//             PolardbxView view = this.dbItem().selectView(cloneView);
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
        PolardbxView view = this.dbItem().selectView(this.viewName());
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
    //    public DBColumns<PolardbxColumn> viewColumns() {
    //        this.value().setColumns(new DBColumns<>(this.columns()));
    //        return (DBColumns<PolardbxColumn>) this.value().getColumns();
    //    }

    // 旧实现：已由父类 ShellDBViewTreeItem 统一实现（作用域由 DBClient#applyScope 折算），原文注释保留待清理。
    //    /**
    //     * 获取视图列列表
    //     *
    //     * @return 视图列列表
    //     */
    //    public DBColumns<PolardbxColumn> columns() {
    //        return new DBColumns<>(this.client().viewColumns(new DBColumnSelectParam(this.dbName(), null, this.viewName())));
    //    }

    // 旧实现：已由父类 ShellDBViewTreeItem 统一实现（作用域由 DBClient#applyScope 折算），原文注释保留待清理。
    //    /**
    //     * 获取主键列
    //     *
    //     * @return 主键列
    //     */
    //    public PolardbxColumn getPrimaryKey() {
    //        if (this.value().getColumns() == null) {
    //            this.viewColumns();
    //        }
    //        return (PolardbxColumn) DBColumnUtil.getPrimaryKey(this.value().columns());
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
//     public Paging<PolardbxRecord> recordPage(long pageNo, long limit, List<PolardbxRecordFilter> filters, List<PolardbxColumn> columns) {
//         DBRecordSelectParam<PolardbxColumn, PolardbxRecordPrimaryKey> param = new DBRecordSelectParam<>(this.dbName(), null);
//         param.setLimit(limit);
//         param.setFilters(filters);
//         param.setColumns(columns);
//         param.setStart(pageNo * limit);
//         param.setDbName(this.dbName());
//         param.setTableName(this.viewName());
//         List<PolardbxRecord> records = this.client().viewRecords(param);
//         long count = this.client().selectRecordCount(param);
//         Paging<PolardbxRecord> paging = new Paging<>(records, limit, count);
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
//     public long insertRecord(DBRecordData recordData, PolardbxRecordPrimaryKey primaryKey) {
//         DBRecordInsertParam<PolardbxRecordPrimaryKey> param = new DBRecordInsertParam<>(this.dbName(), null);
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
//         DBRecordDeleteParam<PolardbxRecordPrimaryKey> param = new DBRecordDeleteParam<>(this.dbName(), null);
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
//     public long deleteRecord(PolardbxRecordPrimaryKey primaryKey) {
//         DBRecordDeleteParam<PolardbxRecordPrimaryKey> param = new DBRecordDeleteParam<>(this.dbName(), null);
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
//     public PolardbxRecord selectRecord(PolardbxRecordPrimaryKey primaryKey) {
//         DBRecordSelectParam<PolardbxColumn, PolardbxRecordPrimaryKey> param = new DBRecordSelectParam<>(this.dbName(), null);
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
//     public long updateRecord(DBRecordData recordData, PolardbxRecordPrimaryKey primaryKey) {
//         DBRecordUpdateParam<PolardbxRecordPrimaryKey> param = new DBRecordUpdateParam<>(this.dbName(), null);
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
//         DBRecordUpdateParam<PolardbxRecordPrimaryKey> param = new DBRecordUpdateParam<>(this.dbName(), null);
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
