package cn.oyzh.easyshell.trees.sqlite.view;

import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.db.param.DBRecordDeleteParam;
import cn.oyzh.fx.db.param.DBRecordInsertParam;
import cn.oyzh.fx.db.param.DBRecordSelectParam;
import cn.oyzh.fx.db.param.DBRecordUpdateParam;
import cn.oyzh.common.dto.Paging;
import cn.oyzh.easyshell.trees.db.group.ShellDBViewsTreeItem;
import cn.oyzh.easyshell.db.info.ShellInfoDefinition;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.easyshell.sqlite.ShellSqliteClient;
import cn.oyzh.easyshell.sqlite.object.SQLiteColumn;
import cn.oyzh.easyshell.sqlite.object.SQLiteRecord;
import cn.oyzh.easyshell.sqlite.object.SQLiteRecordFilter;
import cn.oyzh.easyshell.sqlite.object.SQLiteRecordPrimaryKey;
import cn.oyzh.easyshell.sqlite.object.SQLiteView;
import cn.oyzh.easyshell.trees.db.object.ShellDBViewTreeItem;
import cn.oyzh.easyshell.trees.db.value.ShellDBViewTreeItemValue;
import cn.oyzh.easyshell.trees.sqlite.root.ShellSqliteRootTreeItem;
import cn.oyzh.easyshell.db.data.ShellDataViewFactory;
import cn.oyzh.easyshell.util.sqlite.ShellSqliteViewFactory;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.record.DBRecordData;
import cn.oyzh.fx.gui.menu.MenuItemHelper;
import cn.oyzh.fx.gui.svg.glyph.database.ViewSVGGlyph;
import cn.oyzh.fx.gui.tree.view.RichTreeView;
import cn.oyzh.fx.plus.information.MessageBox;
import javafx.scene.control.MenuItem;

import java.util.List;
import cn.oyzh.fx.db.param.DBRenameParam;
import cn.oyzh.fx.db.param.DBColumnSelectParam;

/**
 * SQLite视图节点
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class ShellSqliteViewTreeItem extends ShellDBViewTreeItem<ShellDBViewTreeItemValue, SQLiteView, ShellSqliteClient, ShellDBViewsTreeItem<ShellSqliteClient>> {

    /**
     * 构造视图节点
     *
     * @param view     视图对象
     * @param treeView 树视图
     */
    public ShellSqliteViewTreeItem(SQLiteView view, RichTreeView treeView) {
        super(treeView, view);
        super.setFilterable(true);
        this.setValue(new ShellDBViewTreeItemValue(this));
    }

    /**
     * 获取数据库树节点
     *
     * @return 数据库树节点
     */
    @Override
    public ShellSqliteRootTreeItem dbItem() {
        return this.scopeItem();
    }

    // 已上移到基类：克隆流程（复制 → 重新查询 → 挂载到分组）由 ShellDBTableTreeItem / ShellDBViewTreeItem 统一实现，原文注释保留待清理。
//     /**
//      * 克隆视图实际业务
//      */
//     @Override
//     protected void doCloneView() {
//         try {
//             String cloneName = this.cloneName();
//             this.client().cloneView(this.dbName(), null, this.viewName(), cloneName);
//             SQLiteView cloneView = this.client().selectView(this.dbName(), null, cloneName);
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

    // 旧实现：已由父类 ShellDBViewTreeItem 统一实现（作用域由 DBClient#applyScope 折算），原文注释保留待清理。
    //    /**
    //     * 获取视图列信息
    //     *
    //     * @return 视图列信息
    //     */
    //    public DBColumns<SQLiteColumn> viewColumns() {
    //        this.value().setColumns(new DBColumns<>(
    //        this.client().viewColumns(new DBColumnSelectParam(this.dbName(), null, this.viewName()))));
    //        return (DBColumns<SQLiteColumn>) this.value().getColumns();
    //    }

    /**
     * 获取视图列列表
     * <p>
     * 记录页参数需要具体列类型，这里把父类的统一查询结果做类型化封装。
     *
     * @return 视图列列表
     */
    @Override
    public DBColumns<SQLiteColumn> columns() {
        return DBColumns.of(super.columns());
    }

    // 旧实现：已由父类 ShellDBViewTreeItem 统一实现（作用域由 DBClient#applyScope 折算），原文注释保留待清理。
    //    /**
    //     * 获取视图列列表
    //     *
    //     * @return 视图列列表
    //     */
    //    public DBColumns<SQLiteColumn> columns() {
    //        // 视图定义可能被设计器、终端或 SQL 修改，字段列表必须实时读取
    //        return this.viewColumns();
    //    }

    // 旧实现：已由父类 ShellDBViewTreeItem 统一实现（作用域由 DBClient#applyScope 折算），原文注释保留待清理。
    //    /**
    //     * 获取主键列，优先返回自动递增列
    //     *
    //     * @return 主键列
    //     */
    //    public SQLiteColumn getPrimaryKey() {
    //        if (this.value().getColumns() == null) {
    //            this.viewColumns();
    //        }
    //        return (SQLiteColumn) DBColumnUtil.getPrimaryKey(this.value().columns());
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
//     public Paging<SQLiteRecord> recordPage(long pageNo, long limit, List<SQLiteRecordFilter> filters,
//                                            List<SQLiteColumn> columns) {
//         DBRecordSelectParam<SQLiteColumn, SQLiteRecordPrimaryKey> param = new DBRecordSelectParam<>(this.dbName(), null);
//         param.setLimit(limit);
//         param.setReadonly(true);
//         param.setFilters(filters);
//         param.setColumns(columns);
//         param.setDbName(this.dbName());
//         param.setStart(pageNo * limit);
//         param.setTableName(this.viewName());
//         List<SQLiteRecord> records = this.client().selectRecords(param);
//         long count = this.client().selectRecordCount(param);
//         Paging<SQLiteRecord> paging = new Paging<>(records, limit, count);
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
//     public long insertRecord(DBRecordData recordData, SQLiteRecordPrimaryKey primaryKey) {
//         DBRecordInsertParam<SQLiteRecordPrimaryKey> param = new DBRecordInsertParam<>(this.dbName(), null);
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
//         DBRecordDeleteParam<SQLiteRecordPrimaryKey> param = new DBRecordDeleteParam<>(this.dbName(), null);
//         param.setDbName(this.dbName());
//         param.setTableName(this.viewName());
//         param.setRecord(recordData);
//         return this.client().deleteRecord(param);
//     }

    // 已上移到基类：记录操作（分页/增删改查）与完整信息加载由 ShellDBTableTreeItem / ShellDBViewTreeItem 统一实现，原文注释保留待清理。
//     /**
//      * 删除视图记录
//      *
//      * @param primaryKey 主键
//      * @return 受影响行数
//      */
//     public long deleteRecord(SQLiteRecordPrimaryKey primaryKey) {
//         DBRecordDeleteParam<SQLiteRecordPrimaryKey> param = new DBRecordDeleteParam<>(this.dbName(), null);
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
//     public SQLiteRecord selectRecord(SQLiteRecordPrimaryKey primaryKey) {
//         DBRecordSelectParam<SQLiteColumn, SQLiteRecordPrimaryKey> param = new DBRecordSelectParam<>(this.dbName(), null);
//         param.setDbName(this.dbName());
//         param.setTableName(this.viewName());
//         param.setColumns(this.columns());
//         param.setPrimaryKey(primaryKey);
//         param.setReadonly(true);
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
//     public long updateRecord(DBRecordData recordData, SQLiteRecordPrimaryKey primaryKey) {
//         DBRecordUpdateParam<SQLiteRecordPrimaryKey> param = new DBRecordUpdateParam<>(this.dbName(), null);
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
//         DBRecordUpdateParam<SQLiteRecordPrimaryKey> param = new DBRecordUpdateParam<>(this.dbName(), null);
//         param.setDbName(this.dbName());
//         param.setTableName(this.viewName());
//         param.setUpdateRecord(recordData);
//         param.setRecord(originalRecordData);
//         return this.client().updateRecord(param);
//     }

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
        // 旧实现：固定按表类别且未传作用域（工厂传 dbName=null），SQLite 视图会列出表或丢失默认库
        // ShellSqliteViewFactory.exportData(this.client(), this.viewName());
        ShellDataViewFactory.exportData(this.client(), this.dataScope(), this.viewName(), 0, null, true);
    }

    // 已由父类统一实现，原文注释保留待清理。
//    @Override
//    public void showInfo() {
//        super.showInfo();
//        ShellInfoViewFactory.viewInfo(this::loadViewInfo);
//    }

    /**
     * 记录查询是否只读
     * <p>
     * SQLite 视图不支持直接写入，记录页按只读处理。
     *
     * @return 只读返回 true
     */
    @Override
    protected boolean recordReadonly() {
        return true;
    }

    @Override
    protected ShellInfoDefinition loadViewInfo() {
        SQLiteView view = this.client().selectView(this.client().viewParam(this.dbName(), null, this.viewName()));
        if (view == null) {
            return null;
        }
        return ShellInfoDefinition.of(this.getDialect(), view.getName())
                .comment(view.getComment())
                .definition(view.getDefinition())
                .createDefinition(this.client().showCreate(this.dbName(), view.getName()));
    }

    // 旧实现：已由父类 ShellDBViewTreeItem 统一实现（作用域由 DBClient#applyScope 折算），原文注释保留待清理。
    //    @Override
    //    public void cloneObject() {
    //        StageManager.showMask(this.getWindow(), () -> {
    //            try {
    //                String cloneName = this.viewName() + DBUtil.genCloneName();
    //                this.client().cloneView(this.dbName(), null, this.viewName(), cloneName);
    //                SQLiteView cloneView = this.client().selectView(this.dbName(), null, cloneName);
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

    @Override
    protected void dropObject() {
        SQLiteView view = new SQLiteView();
        view.setDbName(this.dbName());
        view.setName(this.viewName());
        this.client().dropView(view);
    }

//    @Override
//    protected void onDropped() {
//        super.onDropped();
//    }

    @Override
    protected void renameObject(String oldName, String newName) {
        this.client().renameView(new DBRenameParam(this.dbName(), null, oldName, newName));
    }

    @Override
    protected void onRenamed(String oldName, String newName) {
        super.onRenamed(oldName, newName);
        this.value().setColumns(null);
        this.parent().doSort();
    }

    @Override
    protected void appendMenuItems(List<MenuItem> items) {
        // 旧实现：基类视图菜单未接入导出时由 SQLite 方言在此补；现基类已与表节点同位置统一接入，
        // 此处再加会出现两条「导出数据」，旧行注释保留
        // items.add(MenuItemHelper.exportData(this::export));
    }
}
