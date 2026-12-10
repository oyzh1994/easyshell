// 已停用：表设计页统一到 cn.oyzh.easyshell.tabs.db.table.ShellDBTableDesignTab
// 与 cn.oyzh.easyshell.tabs.db.table.ShellDBTableDesignTabController。
// 本文件在原路径全文注释保留，仅作历史参考；方言差异由 ShellTableTarget 及方言选项面板提供。
// package cn.oyzh.easyshell.tabs.sqlserver.table;
//
// import cn.oyzh.easyshell.db.ShellDBInvalidUtil;
// import cn.oyzh.easyshell.db.ShellDBModelUtil;
// import cn.oyzh.easyshell.event.db.table.ShellDBTableEventUtil;
// import cn.oyzh.fx.db.param.DBTableAlertParam;
// import cn.oyzh.fx.db.param.DBTableCreateParam;
// import cn.oyzh.fx.db.util.DBUtil;
// import cn.oyzh.common.util.CollectionUtil;
// import cn.oyzh.common.util.StringUtil;
// import cn.oyzh.easyshell.sqlserver.object.SqlServerCheck;
// import cn.oyzh.easyshell.sqlserver.object.SqlServerColumn;
// import cn.oyzh.easyshell.sqlserver.object.SqlServerForeignKey;
// import cn.oyzh.easyshell.sqlserver.generator.table.SqlServerTableAlertSqlGenerator;
// import cn.oyzh.easyshell.sqlserver.generator.table.SqlServerTableCreateSqlGenerator;
// import cn.oyzh.easyshell.sqlserver.object.SqlServerIndex;
// import cn.oyzh.easyshell.sqlserver.object.SqlServerTable;
// import cn.oyzh.easyshell.sqlserver.object.SqlServerTrigger;
// import cn.oyzh.easyshell.fx.db.table.ShellDBTableSpaceComboBox;
// import cn.oyzh.easyshell.trees.sqlserver.schema.ShellSqlServerSchemaTreeItem;
// import cn.oyzh.fx.db.column.DBColumn;
// import cn.oyzh.fx.db.column.DBColumns;
// import cn.oyzh.fx.db.check.DBChecks;
// import cn.oyzh.fx.db.foreignKey.DBForeignKeys;
// import cn.oyzh.fx.db.index.DBIndexs;
// import cn.oyzh.fx.db.trigger.DBTriggers;
// import cn.oyzh.fx.db.listener.DBStatusListener;
// import cn.oyzh.fx.db.listener.DBStatusListenerManager;
// import cn.oyzh.fx.db.ui.DBStatusTableView;
// import cn.oyzh.fx.editor.incubator.Editor;
// import cn.oyzh.fx.gui.tabs.ParentTabController;
// import cn.oyzh.fx.gui.tabs.SubTabController;
// import cn.oyzh.fx.plus.controls.tab.FXTabPane;
// import cn.oyzh.fx.plus.controls.text.area.FXTextArea;
// import cn.oyzh.fx.plus.information.MessageBox;
// import cn.oyzh.fx.plus.node.NodeGroupUtil;
// import cn.oyzh.fx.plus.node.NodeUtil;
// import cn.oyzh.fx.plus.tableview.TableViewUtil;
// import cn.oyzh.fx.plus.util.FXUtil;
// import cn.oyzh.fx.plus.window.StageManager;
// import cn.oyzh.easyshell.util.ShellI18nHelper;
// import cn.oyzh.i18n.I18nHelper;
// import javafx.beans.value.ObservableValue;
// import javafx.collections.ListChangeListener;
// import javafx.fxml.FXML;
//
// import java.util.List;
//
// /**
//  * db表设计业务
//  *
//  * @author oyzh
//  * @since 2025-11-06
//  */
// public class ShellSqlServerTableDesignTabController extends ParentTabController {
//
//     /**
//      * 切换面板
//      */
//     @FXML
//     private FXTabPane tabPane;
//
//     /**
//      * 表空间
//      */
//     @FXML
//     private ShellDBTableSpaceComboBox tableSpace;
//
//     /**
//      * 注释
//      */
//     @FXML
//     private FXTextArea tableComment;
//
//     /**
//      * sql预览
//      */
//     @FXML
//     private Editor preview;
//
//     /**
//      * 表字段组件
//      */
//     @FXML
//     private DBStatusTableView<SqlServerColumn> columnTable;
//
//     /**
//      * 表索引组件
//      */
//     @FXML
//     private DBStatusTableView<SqlServerIndex> indexTable;
//
//     /**
//      * 表外键组件
//      */
//     @FXML
//     private DBStatusTableView<SqlServerForeignKey> foreignKeyTable;
//
//     /**
//      * db表
//      */
//     private SqlServerTable table;
//
//     /**
//      * 触发器组件
//      */
//     @FXML
//     private DBStatusTableView<SqlServerTrigger> triggerTable;
//
//     /**
//      * 检查器组件
//      */
//     @FXML
//     private DBStatusTableView<SqlServerCheck> checkTable;
//
//     /**
//      * db库节点
//      */
//     private ShellSqlServerSchemaTreeItem dbItem;
//
//     /**
//      * 数据监听器
//      */
//     private DBStatusListener listener;
//
//     /**
//      * 未保存标志位
//      */
//     private boolean unsaved;
//
//     /**
//      * 新数据标志位
//      */
//     private boolean newData;
//
//     /**
//      * 初始化中标志位
//      */
//     private volatile boolean initiating;
//
//     /**
//      * 额外信息
//      */
//     @FXML
//     private ShellSqlServerTableColumnExtraController tableColumnExtraController;
//
//     /**
//      * 初始化建表参数
//      *
//      * @return 建表参数
//      */
//     private DBTableCreateParam<?> initCreateParam() {
//         return (DBTableCreateParam<?>) this.initParam(true);
//     }
//
//     /**
//      * 初始化改表参数
//      *
//      * @return 改表参数
//      */
//     private DBTableAlertParam<?> initAlertParam() {
//         return (DBTableAlertParam<?>) this.initParam(false);
//     }
//
//     /**
//      * 初始化参数
//      *
//      * @param isCreate 是否新建
//      * @return 结果
//      */
//     private Object initParam(boolean isCreate) {
//         SqlServerTable tempTable = new SqlServerTable();
//         // 数据库
//         tempTable.setSchema(this.table.getSchema());
//
//         // 表名称
//         tempTable.setName(this.table.getName());
//
//         // 注释
//         String comment = this.tableComment.getText();
//         if (!StringUtil.equals(comment, this.table.getComment())) {
//             tempTable.setComment(comment);
//         }
//
//         // 表空间
//         String tableSpace = this.tableSpace.getSelectedItem();
//         if (!StringUtil.equalsIgnoreCase(tableSpace, this.table.getTableSpace())) {
//             tempTable.setTableSpace(tableSpace);
//         }
//
//         // 字段处理
//         DBColumns<SqlServerColumn> columns = new DBColumns<SqlServerColumn>();
//         for (SqlServerColumn column : this.columnTable.getItems()) {
//             if (!column.isInvalid()) {
//                 columns.add(column);
//             }
//         }
//         if (CollectionUtil.isNotEmpty(this.columnTable.getDeleteItems())) {
//             columns.addAll(this.columnTable.getDeleteItems());
//         }
//
//         // 索引处理
//         DBIndexs<SqlServerIndex> indexes = new DBIndexs<>();
//         for (SqlServerIndex index : this.indexTable.getItems()) {
//             if (!index.isInvalid()) {
//                 indexes.add(index);
//             }
//         }
//         if (CollectionUtil.isNotEmpty(this.indexTable.getDeleteItems())) {
//             indexes.addAll(this.indexTable.getDeleteItems());
//         }
//
//         // 外键处理
//         DBForeignKeys<SqlServerForeignKey> foreignKeys = new DBForeignKeys<>();
//         for (SqlServerForeignKey foreignKey : this.foreignKeyTable.getItems()) {
//             if (!foreignKey.isInvalid()) {
//                 foreignKeys.add(foreignKey);
//             }
//         }
//         if (CollectionUtil.isNotEmpty(this.foreignKeyTable.getDeleteItems())) {
//             foreignKeys.addAll(this.foreignKeyTable.getDeleteItems());
//         }
//
//         // 触发器处理
//         DBTriggers<SqlServerTrigger> triggers = new DBTriggers<>();
//         for (SqlServerTrigger trigger : this.triggerTable.getItems()) {
//             if (!trigger.isInvalid()) {
//                 triggers.add(trigger);
//             }
//         }
//         if (CollectionUtil.isNotEmpty(this.triggerTable.getDeleteItems())) {
//             triggers.addAll(this.triggerTable.getDeleteItems());
//         }
//
//         // 检查处理
//         DBChecks<SqlServerCheck> checks = null;
//         if (this.dbItem.isSupportCheckFeature()) {
//             checks = new DBChecks<>();
//             for (SqlServerCheck check : this.checkTable.getItems()) {
//                 if (!check.isInvalid()) {
//                     checks.add(check);
//                 }
//             }
//             if (CollectionUtil.isNotEmpty(this.checkTable.getDeleteItems())) {
//                 checks.addAll(this.checkTable.getDeleteItems());
//             }
//         }
//         if (isCreate) {
//             return this.dbItem.createTableParam(tempTable, columns, indexes, foreignKeys, triggers, checks);
//         }
//         return this.dbItem.alterTableParam(tempTable, columns, indexes, foreignKeys, triggers, checks);
//     }
//
//     /**
//      * 刷新
//      */
//     @FXML
//     private void refresh() {
//         if (!MessageBox.confirm(ShellI18nHelper.confirmRefreshData(), this.getWindow())) {
//             return;
//         }
//         try {
//             this.init(this.table, this.dbItem);
//         } catch (Exception ex) {
//             MessageBox.exception(ex, this.getWindow());
//         }
//     }
//
//     /**
//      * 保存db表
//      */
//     @FXML
//     private void save() {
//         StageManager.showMask(this.getWindow(), this::doSave);
//     }
//
//     /**
//      * 表名称
//      */
//     private String tableName;
//
//     /**
//      * 执行保存
//      */
//     private void doSave() {
//         try {
//             // 字段检查
//             for (SqlServerColumn column : this.columnTable.getItems()) {
//                 if (column.isInvalid()) {
//                     this.tabPane.selectTab("columnTab");
//                     MessageBox.warn(ShellDBInvalidUtil.invalidColumn(column, this.columnTable.getItems()), this.getWindow());
//                     return;
//                 }
//             }
//
//             // 索引检查
//             for (SqlServerIndex index : this.indexTable.getItems()) {
//                 if (index.isInvalid()) {
//                     this.tabPane.selectTab("indexTab");
//                     MessageBox.warn(ShellDBInvalidUtil.invalidIndex(index, this.indexTable.getItems()), this.getWindow());
//                     return;
//                 }
//             }
//
//             // 外键检查
//             for (SqlServerForeignKey foreignKey : this.foreignKeyTable.getItems()) {
//                 if (foreignKey.isInvalid()) {
//                     this.tabPane.selectTab("foreignKeyTab");
//                     MessageBox.warn(ShellDBInvalidUtil.invalidForeignKey(foreignKey, this.foreignKeyTable.getItems()), this.getWindow());
//                     return;
//                 }
//             }
//
//             // 触发器检查
//             for (SqlServerTrigger trigger : this.triggerTable.getItems()) {
//                 if (trigger.isInvalid()) {
//                     this.tabPane.selectTab("triggerTab");
//                     MessageBox.warn(ShellDBInvalidUtil.invalidTrigger(trigger, this.triggerTable.getItems()), this.getWindow());
//                     return;
//                 }
//             }
//
//             // 检查检查
//             if (this.dbItem.isSupportCheckFeature()) {
//                 for (SqlServerCheck check : this.checkTable.getItems()) {
//                     if (check.isInvalid()) {
//                         this.tabPane.selectTab("checkTab");
//                         MessageBox.warn(ShellDBInvalidUtil.invalidCheck(check, this.checkTable.getItems()), this.getWindow());
//                         return;
//                     }
//                 }
//             }
//
//             if (this.newData) {
//                 this.tableName = MessageBox.prompt(I18nHelper.pleaseInputTableName(), this.tableName, this.getWindow());
//                 if (this.tableName == null) {
//                     return;
//                 }
//             } else {
//                 this.tableName = this.table.getName();
//             }
//
//             // 创建表
//             if (this.newData) {
//                 DBTableCreateParam<?> param = this.initCreateParam();
//                 param.setTableName(this.tableName);
//                 if (param.getColumns() != null) {
//                     for (DBColumn column : param.getColumns()) {
//                         column.setSchema(param.schema());
//                         column.setTableName(param.tableName());
//                     }
//                 }
//                 this.dbItem.createTable(param);
//                 this.table = this.dbItem.client().selectTableSimple(this.dbItem.client().tableParam(this.dbItem.dbName(), this.schema(), tableName, false));
//                 this.dbItem.getTableTypeChild().addTable(table);
//             } else {// 修改表
//                 DBTableAlertParam<?> param = this.initAlertParam();
//                 this.dbItem.alterTable(param);
//                 ShellDBTableEventUtil.tableAlerted(this.tableName, this.dbItem);
//             }
//             // 重置保存标志位
//             this.unsaved = false;
//             // 更新新数据标志位
//             this.newData = false;
//             // 初始化信息
//             this.initInfo();
//         } catch (Exception ex) {
//             MessageBox.exception(ex, this.getWindow());
//         } finally {
//             this.flushTab();
//         }
//     }
//
//     /**
//      * 初始化变更标志
//      */
//     private void initChangedFlag() {
//         if (!this.initiating) {
//             this.unsaved = true;
//             this.flushTab();
//         }
//     }
//
//     /**
//      * 重置表单组件
//      *
//      * @throws Exception 异常
//      */
//     protected void resetTable() throws Exception {
//         this.indexTable.reset();
//         this.checkTable.reset();
//         this.columnTable.reset();
//         this.triggerTable.reset();
//         this.foreignKeyTable.reset();
//     }
//
//     /**
//      * 初始化信息
//      */
//     protected void initInfo() {
//         this.initiating = true;
//         try {
//             // 新数据
//             if (this.newData) {
//                 this.unsaved = true;
//                 FXUtil.runWait(this::initNew);
//             } else {// 已有数据
//                 TableDesignSnapshot snapshot = this.loadSnapshot();
//                 FXUtil.runWait(() -> this.initNormal(snapshot));
//             }
//         } finally {
//             // 等待本批UI事件完成后再清理初始化产生的状态
//             FXUtil.runPulse(this::finishInitialization);
//         }
//     }
//
//     /**
//      * 初始化新建表信息
//      */
//     protected void initNew() {
//         NodeGroupUtil.display(this.getTab(), "action2");
//         NodeGroupUtil.disappear(this.getTab(), "action3");
//     }
//
//     /**
//      * 初始化已有表信息
//      */
//     private TableDesignSnapshot loadSnapshot() {
//         String schema = this.dbItem.schema();
//         String tableName = this.table.getName();
//         SqlServerTable currentTable = this.dbItem.client().selectTableSimple(this.dbItem.client().tableParam(this.dbItem.dbName(), schema, tableName, false));
//         List<SqlServerColumn> columns = this.dbItem.columns(tableName);
//         List<SqlServerIndex> indexes = this.dbItem.indexes(tableName);
//         List<SqlServerForeignKey> foreignKeys = this.dbItem.foreignKeys(tableName);
//         List<SqlServerTrigger> triggers = this.dbItem.triggers(tableName);
//         List<SqlServerCheck> checks = this.dbItem.isSupportCheckFeature()
//                 ? this.dbItem.checks(tableName)
//                 : null;
//         return new TableDesignSnapshot(currentTable, columns, indexes, foreignKeys, triggers, checks);
//     }
//
//     /**
//      * 应用已有表信息。
//      *
//      * @param snapshot 表设计元数据
//      */
//     protected void initNormal(TableDesignSnapshot snapshot) {
//         NodeGroupUtil.disappear(this.getTab(), "action2");
//         NodeGroupUtil.display(this.getTab(), "action3");
//
//         this.table = snapshot.table();
//         // 基本信息
//         this.tableSpace.select(this.table.getTableSpace());
//         this.tableComment.text(this.table.getComment());
//
//         // 检查器
//         if (snapshot.checks() != null) {
//             this.checkTable.setItem(ShellDBModelUtil.<SqlServerCheck>copyOf(snapshot.checks()));
//         }
//         // 索引
//         this.indexTable.setItem(ShellDBModelUtil.<SqlServerIndex>copyOf(snapshot.indexes()));
//         // 字段
//         this.columnTable.setItem(ShellDBModelUtil.<SqlServerColumn>copyOf(snapshot.columns()));
//         // 触发器
//         this.triggerTable.setItem(ShellDBModelUtil.<SqlServerTrigger>copyOf(snapshot.triggers()));
//         // 外键
//         this.foreignKeyTable.setItem(ShellDBModelUtil.<SqlServerForeignKey>copyOf(snapshot.foreignKeys()));
//     }
//
//     /**
//      * 完成初始化并清除元数据回填产生的假变更状态。
//      */
//     private void finishInitialization() {
//         try {
//             this.resetTable();
//             this.unsaved = this.newData;
//             if (this.tabPane.isSelectedTab("previewTab")) {
//                 this.initPreview();
//             }
//         } catch (Exception ex) {
//             MessageBox.exception(ex, this.getWindow());
//         } finally {
//             this.initiating = false;
//             this.flushTab();
//         }
//     }
//
//     /**
//      * 表设计初始化元数据。
//      */
//     private record TableDesignSnapshot(
//             SqlServerTable table,
//             List<SqlServerColumn> columns,
//             List<SqlServerIndex> indexes,
//             List<SqlServerForeignKey> foreignKeys,
//             List<SqlServerTrigger> triggers,
//             List<SqlServerCheck> checks
//     ) {
//     }
//
//     /**
//      * 新增字段
//      */
//     private void addColumn() {
//         SqlServerColumn column = new SqlServerColumn();
//         column.setCreated(true);
//         column.setNullable(true);
//         this.columnTable.addItem(column);
//         this.columnTable.selectLast();
//     }
//
//     /**
//      * 删除字段
//      */
//     private void deleteColumn() {
//         try {
//             SqlServerColumn column = this.columnTable.getSelectedItem();
//             if (column == null) {
//                 return;
//             }
//             // 确认操作
//             if (!column.isCreated() && !MessageBox.confirm(ShellI18nHelper.confirmDeleteField(column.getName()), this.getWindow())) {
//                 return;
//             }
//             // 从table移除数据
//             this.columnTable.removeItem(column);
//             column.setDeleted(true);
//         } catch (Exception ex) {
//             MessageBox.exception(ex, this.getWindow());
//         }
//     }
//
//     /**
//      * 新增索引
//      */
//     private void addIndex() {
//         SqlServerIndex index = new SqlServerIndex();
//         index.setCreated(true);
//         this.indexTable.addItem(index);
//         this.indexTable.selectLast();
//     }
//
//     /**
//      * 删除索引
//      */
//     private void deleteIndex() {
//         try {
//             SqlServerIndex index = this.indexTable.getSelectedItem();
//             if (index == null) {
//                 return;
//             }
//             // 确认操作
//             if (!index.isCreated() && !MessageBox.confirm(ShellI18nHelper.confirmDeleteIndex(index.getName()), this.getWindow())) {
//                 return;
//             }
//             // 从table移除数据
//             this.indexTable.removeItem(index);
//             index.setDeleted(true);
//         } catch (Exception ex) {
//             MessageBox.exception(ex, this.getWindow());
//         }
//     }
//
//     /**
//      * 新增外键
//      */
//     private void addForeignKey() {
//         SqlServerForeignKey foreignKey = new SqlServerForeignKey();
//         foreignKey.setName(DBUtil.genForeignKeyName());
//         foreignKey.setCreated(true);
//         this.foreignKeyTable.addItem(foreignKey);
//         this.foreignKeyTable.selectLast();
//     }
//
//     /**
//      * 删除外键
//      */
//     private void deleteForeignKey() {
//         try {
//             SqlServerForeignKey foreignKey = this.foreignKeyTable.getSelectedItem();
//             if (foreignKey == null) {
//                 return;
//             }
//             // 确认操作
//             if (!foreignKey.isCreated() && !MessageBox.confirm(ShellI18nHelper.confirmDeleteForeignKey(foreignKey.getName()), this.getWindow())) {
//                 return;
//             }
//             // 从table移除数据
//             this.foreignKeyTable.removeItem(foreignKey);
//             foreignKey.setDeleted(true);
//         } catch (Exception ex) {
//             MessageBox.exception(ex, this.getWindow());
//         }
//     }
//
//     /**
//      * 新增触发器
//      */
//     private void addTrigger() {
//         SqlServerTrigger trigger = new SqlServerTrigger();
//         trigger.setCreated(true);
//         this.triggerTable.addItem(trigger);
//         this.triggerTable.selectLast();
//     }
//
//     /**
//      * 删除触发器
//      */
//     private void deleteTrigger() {
//         try {
//             SqlServerTrigger trigger = this.triggerTable.getSelectedItem();
//             if (trigger == null) {
//                 return;
//             }
//             // 确认操作
//             if (!trigger.isCreated() && !MessageBox.confirm(ShellI18nHelper.confirmDeleteTrigger(trigger.getName()), this.getWindow())) {
//                 return;
//             }
//             // 从table移除数据
//             this.triggerTable.removeItem(trigger);
//             trigger.setDeleted(true);
//         } catch (Exception ex) {
//             MessageBox.exception(ex, this.getWindow());
//         }
//     }
//
//     /**
//      * 新增检查
//      */
//     private void addCheck() {
//         SqlServerCheck check = new SqlServerCheck();
//         check.setName(DBUtil.genCheckName());
//         check.setCreated(true);
//         this.checkTable.addItem(check);
//         this.checkTable.selectLast();
//     }
//
//     /**
//      * 删除检查
//      */
//     private void deleteCheck() {
//         try {
//             SqlServerCheck check = this.checkTable.getSelectedItem();
//             if (check == null) {
//                 return;
//             }
//             // 确认操作
//             if (!check.isCreated() && !MessageBox.confirm(ShellI18nHelper.confirmDeleteCheck(check.getName()), this.getWindow())) {
//                 return;
//             }
//             // 从table移除数据
//             this.checkTable.removeItem(check);
//             check.setDeleted(true);
//         } catch (Exception ex) {
//             MessageBox.exception(ex, this.getWindow());
//         }
//     }
//
//
//     /**
//      * 初始化列表控件
//      */
//     private void initTable() {
//         // 表单保存事件
//         this.indexTable.setCtrlSAction(this::save);
//         this.checkTable.setCtrlSAction(this::save);
//         this.columnTable.setCtrlSAction(this::save);
//         this.triggerTable.setCtrlSAction(this::save);
//         this.foreignKeyTable.setCtrlSAction(this::save);
//
//         // 监听事件
//         NodeUtil.nodeOnCtrlS(this.getTab() == null ? null : this.getTab().getContent(), this::save);
//         NodeUtil.nodeOnCtrlS(this.tableComment, this::save);
//         NodeUtil.nodeOnCtrlS(this.preview, this::save);
//
//         // 更新字段列表
//         this.columnTable.itemsProperty().get().addListener((ListChangeListener<SqlServerColumn>) c -> {
//             this.initIndexTable();
//             this.initForeignKeyTable();
//         });
//     }
//
//     @Override
//     protected void bindListeners() {
//         super.bindListeners();
//         // 表格下标监听
//         this.tabPane.selectedItemChanged((observable, oldValue, newValue) -> {
//             String tabId = newValue == null ? null : newValue.getId();
//             if (StringUtil.equalsAny(tabId, "columnTab", "indexTab", "foreignKeyTab", "triggerTab", "checkTab")) {
//                 NodeGroupUtil.display(this.getTab(), "action1");
//                 if (this.newData) {
//                     NodeGroupUtil.display(this.getTab(), "action2");
//                 }
//             } else {
//                 NodeGroupUtil.disappear(this.getTab(), "action1");
//                 if (this.newData) {
//                     NodeGroupUtil.disappear(this.getTab(), "action2");
//                 }
//             }
//             // 预览
//             if (StringUtil.equals(tabId, "previewTab")) {
//                 this.initPreview();
//             }
//         });
//
//         this.columnTable.selectedIndexChanged((observable, oldValue, newValue) -> this.tableColumnExtraController.init(this.columnTable.getSelectedItem(), this.dbItem.client()));
//
//         // 初始化索引列表
//         this.indexTable.itemList().addListener((ListChangeListener<SqlServerIndex>) c -> {
//             while (c.next() && (c.wasAdded() || c.wasReplaced())) {
//                 this.initIndexTable();
//             }
//         });
//         this.initIndexTable();
//         // 初始化外键列表
//         this.foreignKeyTable.itemList().addListener((ListChangeListener<SqlServerForeignKey>) c -> {
//             while (c.next() && (c.wasAdded() || c.wasReplaced())) {
//                 this.initForeignKeyTable();
//             }
//         });
//         this.initForeignKeyTable();
//
//         this.initTable();
//     }
//
//     /**
//      * 初始化索引表格
//      */
//     private void initIndexTable() {
//         List list = this.columnTable.getItems();
//         for (SqlServerIndex index : this.indexTable.itemList()) {
//             index.setColumnList(list);
//         }
//     }
//
//     /**
//      * 初始化外键表格
//      */
//     private void initForeignKeyTable() {
//         List list = this.columnTable.getItems();
//         for (SqlServerForeignKey foreignKey : this.foreignKeyTable.itemList()) {
//             foreignKey.setColumnList(list);
//             foreignKey.setSchema(this.dbItem.schema());
//             foreignKey.setDbClient(this.dbItem.client());
//         }
//     }
//
//     /**
//      * 初始化预览
//      */
//     private void initPreview() {
//         String sql;
//         if (this.newData) {
//             DBTableCreateParam<?> param = this.initCreateParam();
//             if (param.tableName() == null) {
//                 param.setTableName(I18nHelper.unnamedTable());
//             }
//             if (param.getColumns() != null) {
//                 for (DBColumn column : param.getColumns()) {
//                     column.setSchema(param.schema());
//                     column.setTableName(param.tableName());
//                 }
//             }
//             sql = SqlServerTableCreateSqlGenerator.generateSqlSingle(param);
//         } else {
//             DBTableAlertParam<?> param = this.initAlertParam();
//             sql = SqlServerTableAlertSqlGenerator.generateSqlSingle(param);
//         }
//         this.preview.text(sql);
//     }
//
//     /**
//      * 执行初始化
//      *
//      * @param table  表信息
//      * @param dbItem db库树节点
//      * @throws Exception 异常
//      */
//     public void init(SqlServerTable table, ShellSqlServerSchemaTreeItem dbItem) throws Exception {
//         // 获取对象
//         this.dbItem = dbItem;
//         this.table = table;
//         // 更新新数据标志位
//         this.newData = table.isNew();
//         this.table.setSchema(this.dbItem.schema());
//         StageManager.showMask(this.getWindow(), this::doInit);
//     }
//
//     /**
//      * 执行初始化
//      */
//     private void doInit() {
//         this.initiating = true;
//         boolean infoInitialized = false;
//         try {
//             // 初始化监听器
//             this.initDBListener();
//
//             // 初始化引擎
//             this.tableSpace.init(this.dbItem.client());
//
//             // 数据查询保持在后台线程，UI只在元数据就绪后统一回填
//             this.initInfo();
//             infoInitialized = true;
//
//             // 移除tab
//             if (!this.dbItem.isSupportCheckFeature()) {
//                 FXUtil.runWait(() -> this.tabPane.removeTab("checkTab"));
//             }
//         } catch (Exception ex) {
//             ex.printStackTrace();
//             MessageBox.exception(ex, this.getWindow());
//         } finally {
//             if (!infoInitialized) {
//                 FXUtil.runPulse(this::finishInitialization);
//             }
//         }
//     }
//
//     /**
//      * 初始化数据监听器
//      */
//     private void initDBListener() {
//         if (this.listener == null) {
//             // 初始化监听器
//             this.listener = new DBStatusListener() {
//                 @Override
//                 public void changed(ObservableValue<?> observable, Object oldValue, Object newValue) {
//                     initChangedFlag();
//                 }
//             };
//
//             // 监听列表变化
//             this.checkTable.setStatusListener(this.listener);
//             this.indexTable.setStatusListener(this.listener);
//             this.columnTable.setStatusListener(this.listener);
//             this.triggerTable.setStatusListener(this.listener);
//             this.foreignKeyTable.setStatusListener(this.listener);
//
//             // 监听组件
//             DBStatusListenerManager.bindListener(this.tableSpace, this.listener);
//             DBStatusListenerManager.bindListener(this.tableComment, this.listener);
//         }
//     }
//
//     /**
//      * 执行添加
//      */
//     @FXML
//     private void doAdd() {
//         if (this.tabPane.isSelectedTab("columnTab")) {
//             this.addColumn();
//         } else if (this.tabPane.isSelectedTab("indexTab")) {
//             this.addIndex();
//         } else if (this.tabPane.isSelectedTab("foreignKeyTab")) {
//             this.addForeignKey();
//         } else if (this.tabPane.isSelectedTab("triggerTab")) {
//             this.addTrigger();
//         } else if (this.tabPane.isSelectedTab("checkTab")) {
//             this.addCheck();
//         }
//     }
//
//     /**
//      * 执行删除
//      */
//     @FXML
//     private void doDelete() {
//         if (this.tabPane.isSelectedTab("columnTab")) {
//             this.deleteColumn();
//         } else if (this.tabPane.isSelectedTab("indexTab")) {
//             this.deleteIndex();
//         } else if (this.tabPane.isSelectedTab("foreignKeyTab")) {
//             this.deleteForeignKey();
//         } else if (this.tabPane.isSelectedTab("triggerTab")) {
//             this.deleteTrigger();
//         } else if (this.tabPane.isSelectedTab("checkTab")) {
//             this.deleteCheck();
//         }
//     }
//
//     /**
//      * 执行上移
//      */
//     @FXML
//     private void doMoveUp() {
//         try {
//             if (this.tabPane.isSelectedTab("columnTab")) {
//                 // this.moveColumnUp();
//                 TableViewUtil.moveUp(this.columnTable);
//             } else if (this.tabPane.isSelectedTab("indexTab")) {
//                 // this.moveIndexUp();
//                 TableViewUtil.moveUp(this.indexTable);
//             } else if (this.tabPane.isSelectedTab("foreignKeyTab")) {
//                 // this.moveForeignKeyUp();
//                 TableViewUtil.moveUp(this.foreignKeyTable);
//             } else if (this.tabPane.isSelectedTab("triggerTab")) {
//                 // this.moveTriggerUp();
//                 TableViewUtil.moveUp(this.triggerTable);
//             } else if (this.tabPane.isSelectedTab("checkTab")) {
//                 // this.moveCheckUp();
//                 TableViewUtil.moveUp(this.checkTable);
//             }
//         } catch (Exception ex) {
//             MessageBox.exception(ex, this.getWindow());
//         }
//     }
//
//     /**
//      * 执行下移
//      */
//     @FXML
//     private void doMoveDown() {
//         try {
//             if (this.tabPane.isSelectedTab("columnTab")) {
//                 // this.moveColumnDown();
//                 TableViewUtil.moveDown(this.columnTable);
//             } else if (this.tabPane.isSelectedTab("indexTab")) {
//                 // this.moveIndexDown();
//                 TableViewUtil.moveDown(this.indexTable);
//             } else if (this.tabPane.isSelectedTab("foreignKeyTab")) {
//                 // this.moveForeignKeyDown();
//                 TableViewUtil.moveDown(this.foreignKeyTable);
//             } else if (this.tabPane.isSelectedTab("triggerTab")) {
//                 // this.moveTriggerDown();
//                 TableViewUtil.moveDown(this.triggerTable);
//             } else if (this.tabPane.isSelectedTab("checkTab")) {
//                 // this.moveCheckDown();
//                 TableViewUtil.moveDown(this.checkTable);
//             }
//         } catch (Exception ex) {
//             MessageBox.exception(ex, this.getWindow());
//         }
//     }
//
//     /**
//      * 获取表名称
//      *
//      * @return 表名称
//      */
//     public String tableName() {
//         return this.table.getName();
//     }
//
//     /**
//      * 获取模式名称
//      *
//      * @return 模式名称
//      */
//     public String schema() {
//         return this.table.getSchema();
//     }
//
//     @Override
//     public List<? extends SubTabController> getSubControllers() {
//         return List.of(this.tableColumnExtraController);
//     }
//
//     /**
//      * 获取数据库树节点
//      *
//      * @return 数据库树节点
//      */
//     public ShellSqlServerSchemaTreeItem getDbItem() {
//         return dbItem;
//     }
//
//     /**
//      * 是否未保存
//      *
//      * @return 是否未保存
//      */
//     public boolean isUnsaved() {
//         return unsaved;
//     }
// }
