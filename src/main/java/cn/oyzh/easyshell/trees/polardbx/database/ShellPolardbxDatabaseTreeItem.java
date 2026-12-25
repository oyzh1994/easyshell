package cn.oyzh.easyshell.trees.polardbx.database;

import cn.oyzh.easyshell.db.sequence.ShellSequenceTarget;
import cn.oyzh.easyshell.polardbx.ShellPolardbxClient;
import cn.oyzh.easyshell.polardbx.generator.sequence.PolardbxSequenceAlertSqlGenerator;
import cn.oyzh.easyshell.polardbx.generator.sequence.PolardbxSequenceCreateSqlGenerator;
import cn.oyzh.easyshell.polardbx.object.PolardbxDatabase;
import cn.oyzh.easyshell.polardbx.object.PolardbxFunction;
import cn.oyzh.easyshell.polardbx.object.PolardbxIndex;
import cn.oyzh.easyshell.polardbx.object.PolardbxProcedure;
import cn.oyzh.easyshell.polardbx.object.PolardbxSequence;
import cn.oyzh.easyshell.polardbx.object.PolardbxTable;
import cn.oyzh.easyshell.polardbx.object.PolardbxTrigger;
import cn.oyzh.easyshell.polardbx.object.PolardbxView;
import cn.oyzh.easyshell.trees.db.group.ShellDBEventsTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBFunctionsTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBProceduresTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBSequencesTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBTablesTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBViewsTreeItem;
import cn.oyzh.easyshell.trees.db.object.ShellDBTableTreeItem;
import cn.oyzh.easyshell.trees.db.object.ShellDBViewTreeItem;
import cn.oyzh.easyshell.trees.db.object.ShellDBQueriesTreeItem;
import cn.oyzh.easyshell.trees.db.scope.ShellDBDatabaseTreeItem;
import cn.oyzh.easyshell.trees.db.value.ShellDBScopeTreeItemValue;
import cn.oyzh.easyshell.trees.db.group.ShellDBIndexesTreeItem;
import cn.oyzh.easyshell.trees.polardbx.root.ShellPolardbxRootTreeItem;
import cn.oyzh.easyshell.trees.polardbx.table.ShellPolardbxTableTreeItem;
import cn.oyzh.easyshell.trees.polardbx.terminal.ShellPolardbxTerminalTreeItem;
import cn.oyzh.easyshell.trees.polardbx.view.ShellPolardbxViewTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBTriggersTreeItem;
import cn.oyzh.easyshell.util.polardbx.ShellPolardbxViewFactory;
import cn.oyzh.fx.db.DBFeature;
import cn.oyzh.fx.db.generator.DBSequenceAlertSqlGenerator;
import cn.oyzh.fx.db.generator.DBSequenceCreateSqlGenerator;
import cn.oyzh.fx.db.param.DBSequenceAlertParam;
import cn.oyzh.fx.db.param.DBSequenceCreateParam;
import cn.oyzh.fx.db.routine.DBFunction;
import cn.oyzh.fx.db.index.DBIndex;
import cn.oyzh.fx.db.routine.DBProcedure;
import cn.oyzh.fx.db.sequence.DBSequence;
import cn.oyzh.fx.db.table.DBTable;
import cn.oyzh.fx.db.trigger.DBTrigger;
import cn.oyzh.fx.db.view.DBView;
import cn.oyzh.fx.db.param.DBTableAlertParam;
import cn.oyzh.fx.plus.gui.svg.glyph.database.DatabaseSVGGlyph;
import javafx.scene.control.TreeItem;

import java.util.ArrayList;
import java.util.List;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeView;

/**
 * polardbx数据库节点
 * <p>
 * 库与模式扁平：库节点自身就是作用域，表、视图、索引、触发器、函数、过程、事件、查询等对象的
 * 增删改查由 {@link ShellDBDatabaseTreeItem} 与 {@code ShellDBScopeTarget} 的模板方法统一提供，
 * 这里只声明本库真实存在的分组，以及方言对象模型与节点类型。
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class ShellPolardbxDatabaseTreeItem extends ShellDBDatabaseTreeItem<ShellDBScopeTreeItemValue, PolardbxDatabase, ShellPolardbxClient, ShellPolardbxRootTreeItem> implements ShellSequenceTarget<ShellPolardbxClient> {

    /**
     * 构造数据库节点
     *
     * @param database 数据库对象
     * @param treeView 树视图
     */
    public ShellPolardbxDatabaseTreeItem(PolardbxDatabase database, RichTreeView treeView) {
        super(treeView, database);
        super.setSortable(false);
        super.setFilterable(true);
        this.setValue(new ShellDBScopeTreeItemValue(this, this::dbName, DatabaseSVGGlyph::new));
    }

    @Override
    protected List<TreeItem<?>> createGroupNodes() {
        List<TreeItem<?>> items = new ArrayList<>();
        items.add(new ShellDBTablesTreeItem<ShellPolardbxClient>(this.getTreeView()));
        items.add(new ShellDBViewsTreeItem<ShellPolardbxClient>(this.getTreeView()));
        items.add(new ShellDBIndexesTreeItem(this.getTreeView(), this));
        // PolarDB-X 不支持触发器（CREATE TRIGGER 报 ERR_PARSER: do not support create trigger），不展示触发器分组
        if (!this.client().isPolardbxServer()) {
            items.add(new ShellDBTriggersTreeItem(this.getTreeView(), this));
        }
        items.add(new ShellDBFunctionsTreeItem<ShellPolardbxClient>(this.getTreeView()));
        items.add(new ShellDBProceduresTreeItem<ShellPolardbxClient>(this.getTreeView()));
        items.add(new ShellDBSequencesTreeItem<ShellPolardbxClient>(this.getTreeView()));
        // PolarDB-X 不支持事件（CREATE EVENT 不持久化），不展示事件分组
        if (this.client().isSupportFeature(DBFeature.EVENT)) {
            items.add(new ShellDBEventsTreeItem<ShellPolardbxClient>(this.getTreeView()));
        }
        items.add(new ShellDBQueriesTreeItem<ShellPolardbxClient>(this.getTreeView()));
        items.add(new ShellPolardbxTerminalTreeItem(this.getTreeView()));
        return items;
    }

    @Override
    public void editDB() {
        ShellPolardbxViewFactory.databaseUpdate(this.value(), this.parent());
    }

    /**
     * 视图高级特性面板 FXML 路径
     * <p>
     * PolarDB-X 服务端会忽略视图的 ALGORITHM、DEFINER、SQL SECURITY、CHECK OPTION
     * （建视图/改视图后元数据仍是 DEFINER / NONE，定义者也是当前连接用户），
     * 隐藏高级特性页签，避免出现「能编辑却保存不上」的假象。
     *
     * @return FXML 路径；PolarDB-X 返回 null 不展示高级特性页签
     */
    @Override
    public String viewAdvancedFxml() {
        if (this.client().isPolardbxServer()) {
            return null;
        }
        return super.viewAdvancedFxml();
    }

    /**
     * 填充修改表参数中的「原表主键」信息
     * <p>
     * MySQL 系方言按主键索引是否存在判定，而不是按字段上的主键标记判定。
     *
     * @param param     修改表参数
     * @param tableName 表名称
     */
    @Override
    public void fillAlertTableParam(DBTableAlertParam<?> param, String tableName) {
        param.setExistPrimaryKey(this.client().existPrimaryKey(this.client().table(this.dbName(), null, tableName)));
    }

    @Override
    public DBFunction newFunction() {
        return new PolardbxFunction();
    }

    @Override
    public DBProcedure newProcedure() {
        return new PolardbxProcedure();
    }

    @Override
    public ShellDBTableTreeItem<?, ?, ShellPolardbxClient, ?> newTableNode(DBTable table) {
        return new ShellPolardbxTableTreeItem((PolardbxTable) table, this.getTreeView());
    }

    @Override
    public ShellDBViewTreeItem<?, ?, ShellPolardbxClient, ?> newViewNode(DBView view) {
        return new ShellPolardbxViewTreeItem((PolardbxView) view, this.getTreeView());
    }

    @Override
    public DBTable newTable() {
        PolardbxTable table = new PolardbxTable();
        table.setDbName(this.dbName());
        return table;
    }

    @Override
    public DBView newView() {
        PolardbxView view = new PolardbxView();
        view.setDbName(this.dbName());
        return view;
    }

    @Override
    public DBIndex newIndex() {
        return new PolardbxIndex();
    }

    @Override
    public DBTrigger newTrigger() {
        return new PolardbxTrigger();
    }

    @Override
    public DBSequence newSequence() {
        PolardbxSequence sequence = new PolardbxSequence();
        sequence.setDbName(this.dbName());
        sequence.setSchema(this.dbName());
        return sequence;
    }

    /**
     * PolarDB-X 序列不支持 ORDER 选项。
     *
     * @return 是否支持
     */
    @Override
    public boolean supportsSequenceOrder() {
        return false;
    }

    @Override
    public void applySequenceDefaults(DBSequence sequence) {
        if (this.client().isPolardbxServer() && sequence instanceof PolardbxSequence polarSequence) {
            polarSequence.setSequenceType(PolardbxSequence.TYPE_GROUP);
        }
    }

    @Override
    public boolean supportsSequenceField(DBSequence sequence, SequenceField field) {
        if (!this.client().isPolardbxServer()) {
            return true;
        }
        String type = this.sequenceType(sequence);

        // TIME 序列不支持 START/INCREMENT/MAX/CYCLE 等直接修改；类型转换不在当前设计页提供。
        if (PolardbxSequence.TYPE_TIME.equalsIgnoreCase(type)) {
            return false;
        }

        boolean simple = this.isSimpleSequenceType(type);
        return switch (field) {
            // GROUP 的 VALUE 是步长块分配水位，START WITH 仅为指导值，不能按普通序列精确改写；
            // 仅 SIMPLE/NEW 的 START WITH 会立即决定下一次取值。
            case CURRENT, INCREMENT, MAX, CYCLE -> simple;
            // PolarDB-X 官方 GROUP/SIMPLE 语法及 SHOW SEQUENCES 均不提供 MINVALUE/CACHE。
            case MIN, CACHE -> false;
        };
    }

    private String sequenceType(DBSequence sequence) {
        String type = sequence instanceof PolardbxSequence polarSequence
                ? polarSequence.getSequenceType()
                : PolardbxSequence.TYPE_GROUP;
        if (type == null || type.isBlank()) {
            return PolardbxSequence.TYPE_GROUP;
        }
        return type;
    }

    private boolean isSimpleSequenceType(String type) {
        return PolardbxSequence.TYPE_NEW.equalsIgnoreCase(type)
                || PolardbxSequence.TYPE_SIMPLE.equalsIgnoreCase(type);
    }

    @Override
    public String createSequenceSql(DBSequenceCreateParam<?> param) {
        return DBSequenceCreateSqlGenerator.generateSqlSingle(param, PolardbxSequenceCreateSqlGenerator.class);
    }

    @Override
    public String alertSequenceSql(DBSequenceAlertParam<?> param) {
        return DBSequenceAlertSqlGenerator.generateSqlSingle(param, PolardbxSequenceAlertSqlGenerator.class);
    }
}

// =====================================================================
// 旧实现（已上移到 ShellDBDatabaseTreeItem / ShellDBScopeTarget，待清理）
// 表、视图、函数、过程、事件、索引、记录与 SQL 的操作全部由公共模板提供，
// 原文按约定整段注释保留，便于回溯与对比。
// =====================================================================
//package cn.oyzh.easyshell.trees.polardbx.database;
//
//import cn.oyzh.easyshell.event.db.function.ShellDBFunctionEventUtil;
//import cn.oyzh.easyshell.event.db.procedure.ShellDBProcedureEventUtil;
//import cn.oyzh.easyshell.event.db.event.ShellDBEventEventUtil;
//import cn.oyzh.fx.db.check.DBChecks;
//import cn.oyzh.fx.db.foreignKey.DBForeignKeys;
//import cn.oyzh.fx.db.index.DBIndexs;
//import cn.oyzh.fx.db.trigger.DBTriggers;
//
//import cn.oyzh.fx.db.column.DBColumns;
////import cn.oyzh.easyshell.event.polardbx.ShellPolardbxEventUtil;
//import cn.oyzh.easyshell.polardbx.ShellPolardbxClient;
//import cn.oyzh.easyshell.polardbx.object.PolardbxCheck;
//import cn.oyzh.easyshell.polardbx.object.PolardbxColumn;
//import cn.oyzh.easyshell.polardbx.object.PolardbxDatabase;
//import cn.oyzh.easyshell.polardbx.object.PolardbxEvent;
//import cn.oyzh.easyshell.polardbx.object.PolardbxForeignKey;
//import cn.oyzh.easyshell.polardbx.object.PolardbxFunction;
//import cn.oyzh.easyshell.polardbx.object.PolardbxIndex;
//import cn.oyzh.easyshell.polardbx.object.PolardbxProcedure;
//import cn.oyzh.easyshell.polardbx.object.PolardbxRecord;
//import cn.oyzh.easyshell.polardbx.object.PolardbxRecordPrimaryKey;
//import cn.oyzh.easyshell.polardbx.object.PolardbxTable;
//import cn.oyzh.easyshell.polardbx.object.PolardbxTrigger;
//import cn.oyzh.easyshell.polardbx.object.PolardbxView;
//import cn.oyzh.easyshell.query.polardbx.ShellPolardbxExecuteResult;
//import cn.oyzh.easyshell.query.polardbx.ShellPolardbxExplainResult;
//import cn.oyzh.easyshell.trees.db.scope.ShellDBDatabaseTreeItem;
//import cn.oyzh.easyshell.trees.db.value.ShellDBScopeTreeItemValue;
//import cn.oyzh.easyshell.trees.db.group.ShellDBIndexesTreeItem;
//import cn.oyzh.easyshell.trees.polardbx.event.ShellPolardbxEventTreeItem;
//import cn.oyzh.easyshell.trees.polardbx.event.ShellPolardbxEventsTreeItem;
//import cn.oyzh.easyshell.trees.polardbx.function.ShellPolardbxFunctionTreeItem;
//import cn.oyzh.easyshell.trees.polardbx.function.ShellPolardbxFunctionsTreeItem;
//import cn.oyzh.easyshell.trees.polardbx.procedure.ShellPolardbxProcedureTreeItem;
//import cn.oyzh.easyshell.trees.polardbx.procedure.ShellPolardbxProceduresTreeItem;
//import cn.oyzh.easyshell.trees.polardbx.query.ShellPolardbxQueriesTreeItem;
//import cn.oyzh.easyshell.trees.polardbx.root.ShellPolardbxRootTreeItem;
//import cn.oyzh.easyshell.trees.polardbx.table.ShellPolardbxTableTreeItem;
//import cn.oyzh.easyshell.trees.polardbx.table.ShellPolardbxTablesTreeItem;
//import cn.oyzh.easyshell.trees.polardbx.terminal.ShellPolardbxTerminalTreeItem;
//import cn.oyzh.easyshell.trees.polardbx.view.ShellPolardbxViewTreeItem;
//import cn.oyzh.easyshell.trees.polardbx.view.ShellPolardbxViewsTreeItem;
//import cn.oyzh.easyshell.trees.db.group.ShellDBTriggersTreeItem;
//// 旧实现（confirmDeleteMessage）依赖以下 import，随实现一并注释保留待清理：
////import cn.oyzh.easyshell.util.ShellI18nHelper;
//import cn.oyzh.easyshell.util.polardbx.ShellPolardbxViewFactory;
//import cn.oyzh.fx.db.index.DBIndex;
//import cn.oyzh.fx.db.trigger.DBTrigger;
//import cn.oyzh.fx.db.param.DBTriggerSelectParam;
//import cn.oyzh.fx.db.param.DBColumnSelectParam;
//import cn.oyzh.fx.db.param.DBEventAlertParam;
//import cn.oyzh.fx.db.param.DBEventCreateParam;
//import cn.oyzh.fx.db.param.DBFunctionAlertParam;
//import cn.oyzh.fx.db.param.DBFunctionCreateParam;
//import cn.oyzh.fx.db.param.DBProcedureAlertParam;
//import cn.oyzh.fx.db.param.DBProcedureCreateParam;
//import cn.oyzh.fx.db.param.DBRecordDeleteParam;
//import cn.oyzh.fx.db.param.DBRecordSelectParam;
//import cn.oyzh.fx.db.param.DBTableAlertParam;
//import cn.oyzh.fx.db.param.DBTableCreateParam;
//import cn.oyzh.fx.db.param.DBViewAlertParam;
//import cn.oyzh.fx.db.param.DBViewCreateParam;
//import cn.oyzh.fx.db.query.DBQueryResults;
//import cn.oyzh.fx.plus.database.glyph.svg.gui.DatabaseSVGGlyph;
//import javafx.scene.control.TreeItem;
//
//import java.util.ArrayList;
//import java.util.List;
//
///**
// * polardbx数据库节点
// *
// * @author oyzh
// * @since 2025-11-06
// */
//public class ShellPolardbxDatabaseTreeItem extends ShellDBDatabaseTreeItem<ShellDBScopeTreeItemValue, PolardbxDatabase, ShellPolardbxClient, ShellPolardbxRootTreeItem> {
//
//    /**
//     * 构造数据库节点
//     *
//     * @param database 数据库对象
//     * @param treeView 树视图
//     */
//    public ShellPolardbxDatabaseTreeItem(PolardbxDatabase database, cn.oyzh.fx.plus.view.tree.gui.RichTreeView treeView) {
//        super(treeView, database);
//        super.setSortable(false);
//        super.setFilterable(true);
//        this.setValue(new ShellDBScopeTreeItemValue(this, this::dbName, DatabaseSVGGlyph::new));
//    }
//
//
//    @Override
//    protected List<TreeItem<?>> createGroupNodes() {
//        List<TreeItem<?>> items = new ArrayList<>();
//        items.add(new ShellPolardbxTablesTreeItem(this.getTreeView()));
//        items.add(new ShellPolardbxViewsTreeItem(this.getTreeView()));
//        items.add(new ShellDBIndexesTreeItem(this.getTreeView(), this));
//        items.add(new ShellDBTriggersTreeItem(this.getTreeView(), this));
//        items.add(new ShellPolardbxFunctionsTreeItem(this.getTreeView()));
//        items.add(new ShellPolardbxProceduresTreeItem(this.getTreeView()));
//        items.add(new ShellPolardbxEventsTreeItem(this.getTreeView()));
//        items.add(new ShellPolardbxQueriesTreeItem(this.getTreeView()));
//        items.add(new ShellPolardbxTerminalTreeItem(this.getTreeView()));
//        return items;
//    }
//
//    // 旧实现：与基类默认实现完全一致（只按库名转发到数据页面），已由 ShellDBDatabaseTreeItem#dump()/runSqlFile()/transportData()/confirmDeleteMessage() 提供，原文注释保留待清理
////    @Override
////    protected String confirmDeleteMessage() {
////        return ShellI18nHelper.confirmDeleteDatabase(this.dbName());
////    }
//
//    // 旧实现：只是 parent().dropDatabase(...) 的一层转发，已由 ShellDBTreeItem#dropScope()
//    // 的模板方法统一（无模式维度时删库），原文注释保留待清理
////    @Override
////    protected boolean dropScope() {
////        return this.parent().dropDatabase(this.dbName());
////    }
//
//    // 旧实现：与基类默认实现完全一致（只发数据库事件），已由 ShellDBDatabaseTreeItem#onClosed()/onDropped() 提供，原文注释保留待清理
////    @Override
////    protected void onDropped() {
////        ShellPolardbxEventUtil.databaseDropped(this);
////    }
//
////    @Override
////    protected void onClosed() {
////        ShellPolardbxEventUtil.databaseClosed(this);
////    }
//
//    @Override
//    public void editDB() {
//        ShellPolardbxViewFactory.databaseUpdate(this.value(), this.parent());
//    }
//
////    @Override
////    protected void dump() {
////        ShellPolardbxViewFactory.dumpData(this.client(), this.dbName(), null, 1);
////    }
//
////    @Override
////    protected void runSqlFile() {
////        ShellPolardbxViewFactory.runSqlFile(this.client(), this.dbName());
////    }
//
////    @Override
////    protected void transportData() {
////        ShellPolardbxViewFactory.transportData(this.connect(), this.dbName());
////    }
//
//    /**
//     * 获取用户名
//     *
//     * @return 用户名
//     */
//    public String userName() {
//        return this.connect().getUser();
//    }
//
//    /**
//     * 获取表类型子节点
//     *
//     * @return 表类型子节点
//     */
//    public ShellPolardbxTablesTreeItem getTableTypeChild() {
//        return this.child(ShellPolardbxTablesTreeItem.class);
//    }
//
//    /**
//     * 获取表节点列表
//     *
//     * @return 表节点列表
//     */
//    public List<ShellPolardbxTableTreeItem> getTableChild() {
//        List<ShellPolardbxTableTreeItem> list = new ArrayList<>();
//        ShellPolardbxTablesTreeItem typeChild = this.getTableTypeChild();
//        if (typeChild != null) {
//            for (var child : typeChild.richChildren()) {
//                if (child instanceof ShellPolardbxTableTreeItem treeItem) {
//                    list.add(treeItem);
//                }
//            }
//        }
//        return list;
//    }
//
//    /**
//     * 获取视图类型子节点
//     *
//     * @return 视图类型子节点
//     */
//    public ShellPolardbxViewsTreeItem getViewTypeChild() {
//        return this.child(ShellPolardbxViewsTreeItem.class);
//    }
//
//    /**
//     * 获取视图节点列表
//     *
//     * @return 视图节点列表
//     */
//    public List<ShellPolardbxViewTreeItem> getViewChild() {
//        List<ShellPolardbxViewTreeItem> list = new ArrayList<>();
//        ShellPolardbxViewsTreeItem typeChild = this.getViewTypeChild();
//        if (typeChild != null) {
//            for (var child : typeChild.richChildren()) {
//                if (child instanceof ShellPolardbxViewTreeItem treeItem) {
//                    list.add(treeItem);
//                }
//            }
//        }
//        return list;
//    }
//
//    /**
//     * 获取函数类型子节点
//     *
//     * @return 函数类型子节点
//     */
//    public ShellPolardbxFunctionsTreeItem getFunctionTypeChild() {
//        return this.child(ShellPolardbxFunctionsTreeItem.class);
//    }
//
//    /**
//     * 获取函数节点列表
//     *
//     * @return 函数节点列表
//     */
//    public List<ShellPolardbxFunctionTreeItem> getFunctionChild() {
//        List<ShellPolardbxFunctionTreeItem> list = new ArrayList<>();
//        ShellPolardbxFunctionsTreeItem typeChild = this.getFunctionTypeChild();
//        if (typeChild != null) {
//            for (var child : typeChild.richChildren()) {
//                if (child instanceof ShellPolardbxFunctionTreeItem treeItem) {
//                    list.add(treeItem);
//                }
//            }
//        }
//        return list;
//    }
//
//    /**
//     * 获取过程类型子节点
//     *
//     * @return 过程类型子节点
//     */
//    public ShellPolardbxProceduresTreeItem getProcedureTypeChild() {
//        return this.child(ShellPolardbxProceduresTreeItem.class);
//    }
//
//    /**
//     * 获取过程节点列表
//     *
//     * @return 过程节点列表
//     */
//    public List<ShellPolardbxProcedureTreeItem> getProcedureChild() {
//        List<ShellPolardbxProcedureTreeItem> list = new ArrayList<>();
//        ShellPolardbxProceduresTreeItem typeChild = this.getProcedureTypeChild();
//        if (typeChild != null) {
//            for (var child : typeChild.richChildren()) {
//                if (child instanceof ShellPolardbxProcedureTreeItem treeItem) {
//                    list.add(treeItem);
//                }
//            }
//        }
//        return list;
//    }
//
//    /**
//     * 获取事件类型子节点
//     *
//     * @return 事件类型子节点
//     */
//    public ShellPolardbxEventsTreeItem getEventTypeChild() {
//        return this.child(ShellPolardbxEventsTreeItem.class);
//    }
//
//    /**
//     * 获取事件节点列表
//     *
//     * @return 事件节点列表
//     */
//    public List<ShellPolardbxEventTreeItem> getEventChild() {
//        List<ShellPolardbxEventTreeItem> list = new ArrayList<>();
//        ShellPolardbxEventsTreeItem typeChild = this.getEventTypeChild();
//        if (typeChild != null) {
//            for (var child : typeChild.richChildren()) {
//                if (child instanceof ShellPolardbxEventTreeItem treeItem) {
//                    list.add(treeItem);
//                }
//            }
//        }
//        return list;
//    }
//
//    /**
//     * 获取查询类型子节点
//     *
//     * @return 查询类型子节点
//     */
//    public ShellPolardbxQueriesTreeItem getQueryTypeChild() {
//        return this.child(ShellPolardbxQueriesTreeItem.class);
//    }
//
//    /**
//     * 创建表
//     *
//     * @param table       表对象
//     * @param columns     列信息
//     * @param indexes     索引
//     * @param foreignKeys 外键
//     * @param triggers    触发器
//     * @param checks      检查约束
//     */
//    public void createTable(PolardbxTable table, DBColumns<PolardbxColumn> columns, DBIndexs<PolardbxIndex> indexes, DBForeignKeys<PolardbxForeignKey> foreignKeys, DBTriggers<PolardbxTrigger> triggers, DBChecks<PolardbxCheck> checks) {
//        this.client().createTable(this.createTableParam(table, columns, indexes, foreignKeys, triggers, checks));
//    }
//
//    /**
//     * 创建表
//     *
//     * @param param 创建表参数
//     */
//    public void createTable(DBTableCreateParam<?> param) {
//        this.client().createTable(param);
//    }
//
//    /**
//     * 构建创建表参数
//     *
//     * @param table       表对象
//     * @param columns     列信息
//     * @param indexes     索引
//     * @param foreignKeys 外键
//     * @param triggers    触发器
//     * @param checks      检查约束
//     * @return 创建表参数
//     */
//    public DBTableCreateParam<PolardbxTable> createTableParam(PolardbxTable table, DBColumns<PolardbxColumn> columns, DBIndexs<PolardbxIndex> indexes, DBForeignKeys<PolardbxForeignKey> foreignKeys, DBTriggers<PolardbxTrigger> triggers, DBChecks<PolardbxCheck> checks) {
//        DBTableCreateParam<PolardbxTable> param = new DBTableCreateParam<>(table);
//        param.setTable(table);
//        param.setChecks(checks);
//        param.setColumns(columns);
//        param.setIndexes(indexes);
//        param.setTriggers(triggers);
//        param.setForeignKeys(foreignKeys);
//        return param;
//    }
//
//    /**
//     * 修改表
//     *
//     * @param table       表对象
//     * @param columns     列信息
//     * @param indexes     索引
//     * @param foreignKeys 外键
//     * @param triggers    触发器
//     * @param checks      检查约束
//     */
//    public void alterTable(PolardbxTable table, DBColumns<PolardbxColumn> columns, DBIndexs<PolardbxIndex> indexes, DBForeignKeys<PolardbxForeignKey> foreignKeys, DBTriggers<PolardbxTrigger> triggers, DBChecks<PolardbxCheck> checks) {
//        this.client().alertTable(this.alterTableParam(table, columns, indexes, foreignKeys, triggers, checks));
//    }
//
//    /**
//     * 修改表
//     *
//     * @param param 修改表参数
//     */
//    public void alterTable(DBTableAlertParam<?> param) {
//        this.client().alertTable(param);
//    }
//
//    /**
//     * 构建修改表参数
//     *
//     * @param table       表对象
//     * @param columns     列信息
//     * @param indexes     索引
//     * @param foreignKeys 外键
//     * @param triggers    触发器
//     * @param checks      检查约束
//     * @return 修改表参数
//     */
//    public DBTableAlertParam<PolardbxTable> alterTableParam(PolardbxTable table, DBColumns<PolardbxColumn> columns, DBIndexs<PolardbxIndex> indexes, DBForeignKeys<PolardbxForeignKey> foreignKeys, DBTriggers<PolardbxTrigger> triggers, DBChecks<PolardbxCheck> checks) {
//        DBTableAlertParam<PolardbxTable> param = new DBTableAlertParam<>(table);
//        param.setTable(table);
//        param.setChecks(checks);
//        param.setColumns(columns);
//        param.setIndexes(indexes);
//        param.setTriggers(triggers);
//        param.setForeignKeys(foreignKeys);
//        param.setExistPrimaryKey(this.existPrimaryKey(table.getName()));
//        return param;
//    }
//
//    /**
//     * 主键是否存在
//     *
//     * @param tableName 表名称
//     * @return 是否存在
//     */
//    public boolean existPrimaryKey(String tableName) {
//        return this.client().existPrimaryKey(this.dbName(), null, tableName);
//    }
//
//    /**
//     * 重命名表
//     *
//     * @param oldTableName 原表名称
//     * @param newTableName 新表名称
//     */
//    public void renameTable(String oldTableName, String newTableName) {
//        this.client().renameTable(this.dbName(), null, oldTableName, newTableName);
//    }
//
//    /**
//     * 重命名视图
//     *
//     * @param oldViewName 视图名称
//     * @param newViewName 新视图名称
//     */
//    public void renameView(String oldViewName, String newViewName) {
//        this.client().renameView(this.dbName(), null, oldViewName, newViewName);
//    }
//
//    /**
//     * 重命名事件
//     *
//     * @param oldEventName 事件名称
//     * @param newEventName 新事件名称
//     */
//    public void renameEvent(String oldEventName, String newEventName) {
//        this.client().renameEvent(this.dbName(), null, oldEventName, newEventName);
//    }
//
//    /**
//     * 重命名函数
//     *
//     * @param oldFunctionName 函数名称
//     * @param newFunctionName 新函数名称
//     */
//    public void renameFunction(String oldFunctionName, String newFunctionName) {
//        this.client().renameFunction(this.dbName(), null, oldFunctionName, newFunctionName);
//    }
//
//    /**
//     * 重命名过程
//     *
//     * @param oldProcedureName 过程名称
//     * @param newProcedureName 新过程名称
//     */
//    public void renameProcedure(String oldProcedureName, String newProcedureName) {
//        this.client().renameProcedure(this.dbName(), null, oldProcedureName, newProcedureName);
//    }
//
//    /**
//     * 清空表
//     *
//     * @param tableName 表名称
//     */
//    public void clearTable(String tableName) {
//        this.client().clearTable(this.dbName(), null, tableName);
//    }
//
//    /**
//     * 清空表数据并重置自增
//     *
//     * @param tableName 表名称
//     */
//    public void truncateTable(String tableName) {
//        this.client().truncateTable(this.dbName(), null, tableName);
//    }
//
//    /**
//     * 删除表
//     *
//     * @param tableName 表名称
//     */
//    public void dropTable(String tableName) {
//        this.client().dropTable(this.dbName(), null, tableName);
//    }
//
//    /**
//     * 执行sql
//     *
//     * @param sql sql语句
//     * @return 执行结果集
//     */
//    public DBQueryResults<ShellPolardbxExecuteResult> executeSql(String sql) {
//        return this.client().executeSql(this.dbName(),this.schema(), sql);
//    }
//
//    /**
//     * 执行单条sql
//     *
//     * @param sql sql语句
//     * @return 执行结果
//     */
//    public ShellPolardbxExecuteResult executeSingleSql(String sql) {
//        return this.client().executeSingleSql(this.dbName(), null, sql);
//    }
//
//    /**
//     * 解析sql
//     *
//     * @param sql sql语句
//     * @return 执行结果集
//     */
//    public DBQueryResults<ShellPolardbxExplainResult> explainSql(String sql) {
//        return this.client().explainSql(this.dbName(), null, sql);
//    }
//
//    /**
//     * 创建函数
//     *
//     * @param function 函数对象
//     */
//    public void createFunction(PolardbxFunction function) {
//        DBFunctionCreateParam<PolardbxFunction> param = new DBFunctionCreateParam<>(this.dbName(), null);
//        param.setFunction(function);
//        param.setDbName(this.dbName());
//        this.client().createFunction(param);
//    }
//
//    /**
//     * 修改函数
//     *
//     * @param function 函数对象
//     */
//    public void alertFunction(PolardbxFunction function) {
//        DBFunctionAlertParam<PolardbxFunction> param = new DBFunctionAlertParam<>(this.dbName(), null);
//        param.setFunction(function);
//        param.setDbName(this.dbName());
//        this.client().alertFunction(param);
//        // 结构变更后统一发布变更事件，供已打开页面刷新函数缓存
//        ShellDBFunctionEventUtil.functionAlerted(function, this);
//    }
//
//    /**
//     * 删除函数
//     *
//     * @param function 函数对象
//     */
//    public void dropFunction(PolardbxFunction function) throws Exception {
//        this.client().dropFunction(function);
//    }
//
//    /**
//     * 查询函数
//     *
//     * @param functionName 函数名称
//     * @return 函数对象
//     */
//    public PolardbxFunction selectFunction(String functionName) {
//        return this.client().selectFunction(this.dbName(), null, functionName);
//    }
//
//    /**
//     * 查询过程
//     *
//     * @param procedureName 过程名称
//     * @return 过程对象
//     */
//    public PolardbxProcedure selectProcedure(String procedureName) {
//        return this.client().selectProcedure(this.dbName(), null, procedureName);
//    }
//
//    /**
//     * 创建过程
//     *
//     * @param procedure 过程对象
//     */
//    public void createProcedure(PolardbxProcedure procedure) {
//        DBProcedureCreateParam<PolardbxProcedure> param = new DBProcedureCreateParam<>(this.dbName(), null);
//        param.setDbName(this.dbName());
//        param.setProcedure(procedure);
//        this.client().createProcedure(param);
//    }
//
//    /**
//     * 修改过程
//     *
//     * @param procedure 过程对象
//     */
//    public void alertProcedure(PolardbxProcedure procedure) {
//        DBProcedureAlertParam<PolardbxProcedure> param = new DBProcedureAlertParam<>(this.dbName(), null);
//        param.setDbName(this.dbName());
//        param.setProcedure(procedure);
//        this.client().alertProcedure(param);
//        // 结构变更后统一发布变更事件，供已打开页面刷新过程缓存
//        ShellDBProcedureEventUtil.procedureAlerted(procedure, this);
//    }
//
//    /**
//     * 删除过程
//     *
//     * @param procedure 过程对象
//     */
//    public void dropProcedure(PolardbxProcedure procedure) throws Exception {
//        this.client().dropProcedure(procedure);
//    }
//
//    /**
//     * 查询视图
//     *
//     * @param viewName 视图名称
//     * @return 视图对象
//     */
//    public PolardbxView selectView(String viewName) {
//        return this.client().selectView(this.dbName(), null, viewName);
//    }
//
//    /**
//     * 查询表
//     *
//     * @param tableName 表名称
//     * @return 表对象
//     */
//    public PolardbxTable selectTable(String tableName) {
//        return this.client().selectTable(this.dbName(), null, tableName);
//    }
//
//    /**
//     * 创建视图
//     *
//     * @param view 视图对象
//     */
//    public void createView(PolardbxView view) {
//        DBViewCreateParam<PolardbxView> param = new DBViewCreateParam<>(view);
//        param.setView(view);
//        param.setDbName(this.dbName());
//        this.client().createView(param);
//    }
//
//    /**
//     * 修改视图
//     *
//     * @param view 视图对象
//     */
//    public void alertView(PolardbxView view) {
//        DBViewAlertParam<PolardbxView> param = new DBViewAlertParam<>(view);
//        param.setView(view);
//        param.setDbName(this.dbName());
//        this.client().alertView(param);
//    }
//
//    /**
//     * 删除视图
//     *
//     * @param view 视图对象
//     */
//    public void dropView(PolardbxView view) {
//        this.client().dropView(this.dbName(), null, view);
//    }
//
//    /**
//     * 视图是否存在
//     *
//     * @param viewName 视图名称
//     * @return 是否存在
//     */
//    public boolean existView(String viewName) {
//        return this.client().existView(this.dbName(), null, viewName);
//    }
//
//    /**
//     * 查询事件
//     *
//     * @param eventName 事件名称
//     * @return 事件对象
//     */
//    public PolardbxEvent selectEvent(String eventName) {
//        return this.client().selectEvent(this.dbName(), null, eventName);
//    }
//
//    /**
//     * 修改事件
//     *
//     * @param event 事件对象
//     */
//    public void alertEvent(PolardbxEvent event) {
//        DBEventAlertParam<PolardbxEvent> param = new DBEventAlertParam<>(this.dbName(), null);
//        param.setEvent(event);
//        this.client().alertEvent(param);
//        // 结构变更后统一发布变更事件，供已打开页面刷新事件缓存
//        ShellDBEventEventUtil.eventAlerted(event, this);
//    }
//
//    /**
//     * 创建事件
//     *
//     * @param event 事件对象
//     */
//    public void createEvent(PolardbxEvent event) {
//        DBEventCreateParam<PolardbxEvent> param = new DBEventCreateParam<>(this.dbName(), null);
//        param.setEvent(event);
//        this.client().createEvent(param);
//    }
//
//    /**
//     * 删除事件
//     *
//     * @param event 事件对象
//     */
//    public void dropEvent(PolardbxEvent event) {
//        this.client().dropEvent(event);
//    }
//
//    /**
//     * 是否支持检查约束特性
//     *
//     * @return 是否支持
//     */
//    public boolean isSupportCheckFeature() {
//        return this.client().isSupportCheckFeature();
//    }
//
//    /**
//     * 删除记录
//     *
//     * @param param 删除记录参数
//     * @return 受影响行数
//     */
//    public long deleteRecord(DBRecordDeleteParam<?> param) {
//        return this.client().deleteRecord(param);
//    }
//
//    /**
//     * 获取表检查约束列表
//     *
//     * @param tableName 表名称
//     * @return 表检查约束列表
//     */
//    public List<PolardbxCheck> checks(String tableName) {
//        return this.client().selectChecks(this.dbName(), null, tableName);
//    }
//
//    /**
//     * 获取表触发器列表
//     *
//     * @param tableName 表名称
//     * @return 表触发器列表
//     */
//    public List<PolardbxTrigger> triggers(String tableName) {
//        return this.client().selectTriggers(DBTriggerSelectParam.of(this.dbName(), null, tableName));
//    }
//
//    /**
//     * 获取表列列表
//     *
//     * @param tableName 表名称
//     * @return 表列列表
//     */
//    public List<PolardbxColumn> columns(String tableName) {
//        DBColumnSelectParam param = new DBColumnSelectParam(this.dbName(), null, tableName);
//        param.setDbName(this.dbName());
//        param.setTableName(tableName);
//        return this.client().selectColumns(param);
//    }
//
//    /**
//     * 获取表索引列表
//     *
//     * @param tableName 表名称
//     * @return 表索引列表
//     */
//    public List<PolardbxIndex> indexes(String tableName) {
//        return this.client().selectIndexes(this.dbName(), null, tableName);
//    }
//
//    /**
//     * 获取表外键列表
//     *
//     * @param tableName 表名称
//     * @return 表外键列表
//     */
//    public List<PolardbxForeignKey> foreignKeys(String tableName) {
//        return this.client().selectForeignKeys(this.dbName(), null, tableName);
//    }
//
//    /**
//     * 查询单条记录
//     *
//     * @param param 查询记录参数
//     * @return 记录
//     */
//    public PolardbxRecord selectRecord(DBRecordSelectParam<PolardbxColumn, PolardbxRecordPrimaryKey> param) {
//        return this.client().selectRecord(param);
//    }
//
//    /**
//     * 克隆表
//     *
//     * @param tableName     表名称
//     * @param newTableName  新表名称
//     * @param includeRecord 是否包含数据
//     */
//    public void cloneTable(String tableName, String newTableName, boolean includeRecord) {
//        this.client().cloneTable(this.dbName(), null, tableName, newTableName, includeRecord);
//    }
//
//    /**
//     * 克隆视图
//     *
//     * @param viewName    视图名称
//     * @param newViewName 新视图名称
//     */
//    public void cloneView(String viewName, String newViewName) {
//        this.client().cloneView(this.dbName(), null, viewName, newViewName);
//    }
//
//    /**
//     * 克隆函数
//     *
//     * @param functionName    函数名称
//     * @param newFunctionName 新函数名称
//     */
//    public void cloneFunction(String functionName, String newFunctionName) {
//        this.client().cloneFunction(this.dbName(), null, functionName, newFunctionName);
//    }
//
//    /**
//     * 克隆过程
//     *
//     * @param procedureName    过程名称
//     * @param newProcedureName 新过程名称
//     */
//    public void cloneProcedure(String procedureName, String newProcedureName) {
//        this.client().cloneProcedure(this.dbName(), null, procedureName, newProcedureName);
//    }
//
//    /**
//     * 克隆事件
//     *
//     * @param eventName    事件名称
//     * @param newEventName 新事件名称
//     */
//    public void cloneEvent(String eventName, String newEventName) {
//        this.client().cloneEvent(this.dbName(), null, eventName, newEventName);
//    }
//
//    @Override
//    public DBIndex newIndex() {
//        return new PolardbxIndex();
//    }
//
//    @Override
//    public DBTrigger newTrigger() {
//        return new PolardbxTrigger();
//    }
//
//}
//
