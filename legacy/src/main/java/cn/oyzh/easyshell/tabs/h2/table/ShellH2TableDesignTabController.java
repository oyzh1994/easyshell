// 已停用：表设计页统一到 cn.oyzh.easyshell.tabs.db.table.ShellDBTableDesignTab
// 与 cn.oyzh.easyshell.tabs.db.table.ShellDBTableDesignTabController。
// 本文件在原路径全文注释保留，仅作历史参考；方言差异由 ShellTableTarget 及方言选项面板提供。
// package cn.oyzh.easyshell.tabs.h2.table;
//
// import cn.oyzh.easyshell.db.ShellDBInvalidUtil;
// import cn.oyzh.easyshell.db.ShellDBModelUtil;
// import cn.oyzh.easyshell.event.db.table.ShellDBTableEventUtil;
// import cn.oyzh.fx.db.param.DBTriggerSelectParam;
// import cn.oyzh.fx.db.param.DBColumnSelectParam;
// import cn.oyzh.fx.db.param.DBTableAlertParam;
// import cn.oyzh.fx.db.param.DBTableCreateParam;
// import cn.oyzh.common.util.StringUtil;
// import cn.oyzh.easyshell.fx.db.ShellDBEditor;
// import cn.oyzh.easyshell.h2.ShellH2Client;
// import cn.oyzh.easyshell.h2.object.H2Check;
// import cn.oyzh.easyshell.h2.object.H2Column;
// import cn.oyzh.easyshell.h2.object.H2ColumnDefinitionParser;
// import cn.oyzh.easyshell.h2.object.H2ForeignKey;
// import cn.oyzh.easyshell.h2.generator.table.H2TableCreateSqlGenerator;
// import cn.oyzh.easyshell.h2.object.H2Index;
// import cn.oyzh.easyshell.h2.object.H2Table;
// import cn.oyzh.easyshell.h2.object.H2Trigger;
// import cn.oyzh.easyshell.trees.h2.schema.ShellH2SchemaTreeItem;
// import cn.oyzh.easyshell.util.ShellI18nHelper;
// import cn.oyzh.fx.db.column.DBColumns;
// import cn.oyzh.fx.db.index.DBIndex;
// import cn.oyzh.fx.db.index.DBIndexBase;
// import cn.oyzh.fx.db.trigger.DBTrigger;
// import cn.oyzh.fx.db.trigger.DBTriggerBase;
// import cn.oyzh.fx.db.listener.DBStatusListener;
// import cn.oyzh.fx.db.listener.DBStatusListenerManager;
// import cn.oyzh.fx.db.check.DBChecks;
// import cn.oyzh.fx.db.foreignKey.DBForeignKeys;
// import cn.oyzh.fx.db.ui.DBStatusTableView;
// import cn.oyzh.fx.db.util.DBUtil;
// import cn.oyzh.fx.plus.tabs.gui.ParentTabController;
// import cn.oyzh.fx.plus.tabs.gui.RichTabController;
// import cn.oyzh.fx.plus.controls.tab.FXTabPane;
// import cn.oyzh.fx.plus.controls.text.area.FXTextArea;
// import cn.oyzh.fx.plus.information.MessageBox;
// import cn.oyzh.fx.plus.node.NodeGroupUtil;
// import cn.oyzh.fx.plus.node.NodeUtil;
// import cn.oyzh.fx.plus.tableview.TableViewUtil;
// import cn.oyzh.fx.plus.util.FXUtil;
// import cn.oyzh.fx.plus.window.StageManager;
// import cn.oyzh.i18n.I18nHelper;
// import javafx.beans.value.ObservableValue;
// import javafx.collections.ListChangeListener;
// import javafx.fxml.FXML;
// import javafx.scene.control.Tab;
//
// import java.util.ArrayList;
// import java.util.List;
// import cn.oyzh.fx.db.param.DBIndexSelectParam;
//
// /**
//  * H2 表设计器控制器。
//  *
//  * @since 2026-11-03
//  */
// public class ShellH2TableDesignTabController extends ParentTabController {
//
//     /**
//      * 切换面板
//      */
//     @FXML
//     private FXTabPane tabPane;
//
//     /**
//      * 表字段组件
//      */
//     @FXML
//     private DBStatusTableView<H2Column> columnTable;
//
//     /**
//      * 表索引组件
//      */
//     @FXML
//     private DBStatusTableView<H2Index> indexTable;
//
//     /**
//      * 表触发器组件
//      */
//     @FXML
//     private DBStatusTableView<H2Trigger> triggerTable;
//
//     /**
//      * 表外键组件
//      */
//     @FXML
//     private DBStatusTableView<H2ForeignKey> foreignKeyTable;
//
//     /**
//      * 表检查器组件
//      */
//     @FXML
//     private DBStatusTableView<H2Check> checkTable;
//
//     /**
//      * 表约束
//      */
//     @FXML
//     private FXTextArea constraints;
//
//     /**
//      * 表注释
//      */
//     @FXML
//     private FXTextArea tableComment;
//
//     /**
//      * sql预览
//      */
//     @FXML
//     private ShellDBEditor preview;
//
//     /**
//      * 额外信息
//      */
//     @FXML
//     private ShellH2TableColumnExtraController tableColumnExtraController;
//
//     /**
//      * 客户端
//      */
//     private ShellH2Client client;
//
//     /**
//      * 模式节点
//      */
//     private ShellH2SchemaTreeItem dbItem;
//
//     /**
//      * db表
//      */
//     private H2Table table;
//
//     /**
//      * 表名称
//      */
//     private String tableName;
//
//     /**
//      * 原表名称
//      */
//     private String originalName;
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
//     private boolean initiating;
//
//     /**
//      * 数据监听器
//      */
//     private DBStatusListener listener;
//
//     /**
//      * 初始化
//      *
//      * @param table  表对象
//      * @param dbItem 模式节点
//      */
//     public void init(H2Table table, ShellH2SchemaTreeItem dbItem) {
//         this.dbItem = dbItem;
//         this.client = dbItem.client();
//         this.table = table == null ? new H2Table() : table;
//         if (StringUtil.isBlank(this.table.getSchema())) {
//             this.table.setSchema(this.dbItem == null ? this.client.schema() : this.dbItem.schema());
//         }
//         if (StringUtil.isBlank(this.table.getDbName())) {
//             this.table.setDbName(this.client.defaultDatabaseName());
//         }
//         // 更新新数据标志位（刷新新建表时，表对象不为空但表名仍为空）
//         this.newData = table == null || StringUtil.isBlank(table.getName());
//         this.originalName = this.newData ? null : table.getName();
//         this.tableName = this.originalName;
//         this.constraints.setText(StringUtil.blankToDefault(this.table.getConstraints(), ""));
//         StageManager.showMask(this.getWindow(), this::doInit);
//     }
//
//     /**
//      * 执行初始化
//      */
//     private void doInit() {
//         this.initDBListener();
//         this.initInfo();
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
//                 this.initNew();
//             } else {// 已有数据
//                 this.table = this.client.selectTable(this.client.tableParam(null, this.schema(), this.table.getName()));
//                 this.initNormal();
//             }
//         } catch (Exception ex) {
//             MessageBox.exception(ex, this.getWindow());
//         } finally {
//             FXUtil.runPulse(() -> this.initiating = false);
//         }
//     }
//
//     /**
//      * 初始化新建表信息
//      */
//     protected void initNew() {
//         NodeGroupUtil.display(this.getTab(), "action2");
//         NodeGroupUtil.disappear(this.getTab(), "action3");
//         // 重载表数据
//         this.columnTable.setItem(new ArrayList<>());
//         this.indexTable.setItem(new ArrayList<>());
//         this.triggerTable.setItem(new ArrayList<>());
//         this.foreignKeyTable.setItem(new ArrayList<>());
//         this.checkTable.setItem(new ArrayList<>());
//         this.tableComment.clear();
//     }
//
//     /**
//      * 初始化已有表信息
//      */
//     protected void initNormal() {
//         if (this.table == null) {
//             throw new IllegalArgumentException("H2 table does not exist: " + this.originalName);
//         }
//         NodeGroupUtil.disappear(this.getTab(), "action2");
//         NodeGroupUtil.display(this.getTab(), "action3");
//         this.tableComment.text(StringUtil.blankToDefault(this.table.getComment(), ""));
//
//         // 基本信息
//         String createSql = this.client.showCreate(
//                 this.schema(), this.table.getName());
//         this.constraints.setText(StringUtil.blankToDefault(
//                 H2ColumnDefinitionParser.baseTableConstraints(createSql), ""));
//
//         List<H2Column> columns = this.client.selectColumns(new DBColumnSelectParam(
//                 null, StringUtil.blankToDefault(table.getSchema(), this.client.schema()),
//                 table.getName()));
//         // 检查器
//         this.checkTable.setItem(ShellDBModelUtil.<H2Check>copyOf(
//                 H2ColumnDefinitionParser.checksExcludingColumns(
//                         createSql, columns)));
//         // 索引
//         this.indexTable.setItem(this.loadIndexes());
//         // 字段
//         this.columnTable.setItem(ShellDBModelUtil.<H2Column>copyOf(columns));
//         // 触发器
//         this.triggerTable.setItem(this.loadTriggers());
//         // 外键
//         this.foreignKeyTable.setItem(ShellDBModelUtil.<H2ForeignKey>copyOf(
//                 H2ColumnDefinitionParser.foreignKeys(createSql)));
//
//         this.initIndexTable();
//         this.initForeignKeyTable();
//         this.columnTable.selectFirst();
//         this.tableColumnExtraController.init(this.columnTable.getSelectedItem(), this.client);
//         // 重置保存标志位
//         this.unsaved = false;
//         this.flushTab();
//     }
//
//     /**
//      * 加载Indexes
//      *
//      * @return 结果集合
//      */
//     private List<H2Index> loadIndexes() {
//         return ShellDBModelUtil.<H2Index>copyOf(this.client.selectIndexes(this.client.indexesParam(null, this.table.getSchema(), this.originalName)).stream()
//                 .filter(item -> StringUtil.isNotBlank(item.getDefinition()))
//                 .toList());
//     }
//
//     /**
//      * 加载Triggers
//      *
//      * @return 结果集合
//      */
//     private List<H2Trigger> loadTriggers() {
//         return ShellDBModelUtil.<H2Trigger>copyOf(new ArrayList<>(this.client.<H2Trigger>selectTriggers(DBTriggerSelectParam.of(null, this.table.getSchema(), this.originalName))).stream()
//                 .filter(item -> StringUtil.isNotBlank(item.getDefinition()))
//                 .toList());
//     }
//
//     /**
//      * 初始化数据监听器
//      */
//     private void initDBListener() {
//         if (this.listener == null) {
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
//             DBStatusListenerManager.bindListener(this.constraints, this.listener);
//             DBStatusListenerManager.bindListener(this.tableComment, this.listener);
//         }
//     }
//
//     @Override
//     protected void bindListeners() {
//         super.bindListeners();
//         // 表格下标监听
//         this.tabPane.selectedItemChanged((observable, oldValue, newValue) -> this.onTabChanged(newValue));
//
//         this.columnTable.selectedIndexChanged((observable, oldValue, newValue) ->
//                 this.tableColumnExtraController.init(this.columnTable.getSelectedItem(), this.client));
//
//         // 初始化索引列表
//         this.indexTable.itemList().addListener((ListChangeListener<H2Index>) c -> {
//             while (c.next() && (c.wasAdded() || c.wasReplaced())) {
//                 this.initIndexTable();
//             }
//         });
//         this.initIndexTable();
//         // 初始化外键列表
//         this.foreignKeyTable.itemList().addListener((ListChangeListener<H2ForeignKey>) c -> {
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
//      * 初始化列表控件
//      */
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
//         NodeUtil.nodeOnCtrlS(this.constraints, this::save);
//         NodeUtil.nodeOnCtrlS(this.tableComment, this::save);
//         NodeUtil.nodeOnCtrlS(this.preview, this::save);
//
//         // 更新字段列表
//         this.columnTable.itemList().addListener((ListChangeListener<H2Column>) change -> {
//             this.initIndexTable();
//             this.initForeignKeyTable();
//         });
//     }
//
//     /**
//      * 初始化索引表格
//      */
//     private void initIndexTable() {
//         for (H2Index index : this.indexTable.getItems()) {
//             index.setColumnList(this.columnTable.getItems());
//         }
//     }
//
//     /**
//      * 初始化外键表格
//      */
//     private void initForeignKeyTable() {
//         for (H2ForeignKey foreignKey : this.foreignKeyTable.getItems()) {
//             foreignKey.setColumnList(this.columnTable.getItems());
//             foreignKey.setDbClient(this.client);
//         }
//     }
//
//     /**
//      * 切换面板处理
//      *
//      * @param tab 面板
//      */
//     private void onTabChanged(Tab tab) {
//         String tabId = tab == null ? null : tab.getId();
//         if (StringUtil.equalsAny(tabId, "columnTab", "indexTab", "triggerTab", "foreignKeyTab", "checkTab")) {
//             NodeGroupUtil.display(this.getTab(), "action1");
//             if (this.newData) {
//                 NodeGroupUtil.display(this.getTab(), "action2");
//             }
//         } else {
//             NodeGroupUtil.disappear(this.getTab(), "action1");
//             if (this.newData) {
//                 NodeGroupUtil.disappear(this.getTab(), "action2");
//             }
//         }
//         if (StringUtil.equals(tabId, "previewTab")) {
//             this.initPreview();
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
//      * 添加列
//      */
//     private void addColumn() {
//         H2Column column = new H2Column();
//         column.setCreated(true);
//         column.setType("TEXT");
//         column.setNullable(true);
//         this.columnTable.addItem(column);
//         this.columnTable.selectLast();
//     }
//
//     /**
//      * 删除列
//      */
//     private void deleteColumn() {
//         try {
//             H2Column column = this.columnTable.getSelectedItem();
//             if (column == null) {
//                 return;
//             }
//             // 确认操作
//             if (!column.isCreated() && !MessageBox.confirm(ShellI18nHelper.confirmDeleteField(column.getName()), this.getWindow())) {
//                 return;
//             }
//             // 从table移除数据
//             this.columnTable.removeItem((H2Column) column);
//             column.setDeleted(true);
//         } catch (Exception ex) {
//             MessageBox.exception(ex, this.getWindow());
//         }
//     }
//
//     /**
//      * 添加索引
//      */
//     private void addIndex() {
//         H2Index index = new H2Index();
//         index.setTableName(this.designTableName());
//         index.setCreated(true);
//         this.indexTable.addItem(index);
//         this.initIndexTable();
//         this.indexTable.selectLast();
//     }
//
//     /**
//      * 添加Trigger
//      */
//     private void addTrigger() {
//         H2Trigger trigger = new H2Trigger();
//         trigger.setTableName(this.designTableName());
//         trigger.setCreated(true);
//         this.triggerTable.addItem(trigger);
//         this.triggerTable.selectLast();
//     }
//
//     /**
//      * 添加Foreign键
//      */
//     private void addForeignKey() {
//         H2ForeignKey foreignKey = new H2ForeignKey();
//         foreignKey.setName(DBUtil.genForeignKeyName());
//         foreignKey.setCreated(true);
//         this.foreignKeyTable.addItem(foreignKey);
//         this.initForeignKeyTable();
//         this.foreignKeyTable.selectLast();
//     }
//
//     /**
//      * 添加Check
//      */
//     private void addCheck() {
//         H2Check check = new H2Check();
//         check.setName(DBUtil.genCheckName());
//         check.setCreated(true);
//         this.checkTable.addItem(check);
//         this.checkTable.selectLast();
//     }
//
//     /**
//      * 删除Foreign键
//      */
//     private void deleteForeignKey() {
//         try {
//             H2ForeignKey foreignKey = this.foreignKeyTable.getSelectedItem();
//             if (foreignKey == null) {
//                 return;
//             }
//             // 确认操作
//             if (!foreignKey.isCreated() && !MessageBox.confirm(
//                     ShellI18nHelper.deleteForeignKey(foreignKey.getName()), this.getWindow())) {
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
//      * 删除Check
//      */
//     private void deleteCheck() {
//         try {
//             H2Check check = this.checkTable.getSelectedItem();
//             if (check == null) {
//                 return;
//             }
//             // 确认操作
//             if (!check.isCreated() && !MessageBox.confirm(
//                     ShellI18nHelper.deleteCheck(check.getName()), this.getWindow())) {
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
//     /**
//      * 删除索引
//      */
//     private void deleteIndex() {
//         try {
//             H2Index index = this.indexTable.getSelectedItem();
//             if (index == null) {
//                 return;
//             }
//             // 确认操作
//             if (!index.isCreated() && !MessageBox.confirm(ShellI18nHelper.confirmDeleteIndex(index.getName()), this.getWindow())) {
//                 return;
//             }
//             // 从table移除数据
//             this.indexTable.removeItem((H2Index) index);
//             index.setDeleted(true);
//         } catch (Exception ex) {
//             MessageBox.exception(ex, this.getWindow());
//         }
//     }
//
//     /**
//      * 删除Trigger
//      */
//     private void deleteTrigger() {
//         try {
//             H2Trigger trigger = this.triggerTable.getSelectedItem();
//             if (trigger == null) {
//                 return;
//             }
//             // 确认操作
//             if (!trigger.isCreated() && !MessageBox.confirm(ShellI18nHelper.confirmDeleteTrigger(trigger.getName()), this.getWindow())) {
//                 return;
//             }
//             // 从table移除数据
//             this.triggerTable.removeItem((H2Trigger) trigger);
//             trigger.setDeleted(true);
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
//      * 执行保存
//      */
//     private void doSave() {
//         String previousName = this.originalName;
//         try {
//             for (H2Column column : this.columnTable.getItems()) {
//                 if (column.isInvalid()) {
//                     this.tabPane.selectTab("columnTab");
//                     MessageBox.warn(ShellDBInvalidUtil.invalidColumn(column, this.columnTable.getItems()), this.getWindow());
//                     return;
//                 }
//             }
//             for (H2Index index : this.indexTable.getItems()) {
//                 if (!index.isDeleted() && index.isInvalid()) {
//                     this.tabPane.selectTab("indexTab");
//                     MessageBox.warn(ShellDBInvalidUtil.invalidIndex(index, this.indexTable.getItems()), this.getWindow());
//                     return;
//                 }
//             }
//             for (H2Trigger trigger : this.triggerTable.getItems()) {
//                 if (!trigger.isDeleted() && trigger.isInvalid()) {
//                     this.tabPane.selectTab("triggerTab");
//                     MessageBox.warn(ShellDBInvalidUtil.invalidTrigger(trigger, this.triggerTable.getItems()), this.getWindow());
//                     return;
//                 }
//             }
//             for (H2ForeignKey foreignKey : this.foreignKeyTable.getItems()) {
//                 if (!foreignKey.isDeleted() && foreignKey.isInvalid()) {
//                     this.tabPane.selectTab("foreignKeyTab");
//                     MessageBox.warn(ShellDBInvalidUtil.invalidForeignKey(foreignKey, this.foreignKeyTable.getItems()), this.getWindow());
//                     return;
//                 }
//             }
//             for (H2Check check : this.checkTable.getItems()) {
//                 if (!check.isDeleted() && check.isInvalid()) {
//                     this.tabPane.selectTab("checkTab");
//                     MessageBox.warn(ShellDBInvalidUtil.invalidCheck(check, this.checkTable.getItems()), this.getWindow());
//                     return;
//                 }
//             }
//             if (this.newData) {
//                 this.tableName = MessageBox.prompt(I18nHelper.pleaseInputTableName(), this.tableName, this.getWindow());
//                 if (this.tableName == null) {
//                     return;
//                 }
//                 this.tableName = this.tableName.trim();
//                 if (StringUtil.isBlank(this.tableName)) {
//                     MessageBox.warn(I18nHelper.pleaseInputTableName(), this.getWindow());
//                     return;
//                 }
//             } else {
//                 this.tableName = this.table.getName();
//             }
//             String targetName = this.tableName;
//             if (this.newData) {
//                 this.dbItem.createTable(this.buildCreateParam(targetName));
//             } else {
//                 this.dropChangedIndexes();
//                 this.dropChangedTriggers();
//                 DBTableAlertParam<?> param = this.buildAlertParam(targetName);
//                 // 以原名称标识待修改对象，供客户端区分新建与修改
//                 param.getTable().setOriginalName(previousName);
//                 this.dbItem.alterTable(param);
//             }
//             this.createChangedIndexes(previousName, targetName);
//             this.createChangedTriggers(previousName, targetName);
//             this.originalName = targetName;
//             this.table = this.client.selectTable(this.client.tableParam(null, null, targetName));
//             if (this.newData) {
//                 this.dbItem.addTable(this.table);
//             }
//             this.unsaved = false;
//             this.newData = false;
//             ShellDBTableEventUtil.tableAlerted(targetName, this.dbItem);
//             // 初始化信息
//             this.initInfo();
//             // 重置表格
//             this.resetTable();
//             // 初始化预览
//             this.initPreview();
//         } catch (Exception ex) {
//             MessageBox.exception(ex, this.getWindow());
//         } finally {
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
//      * 构建表
//      *
//      * @param name 名称
//      * @return 处理结果
//      */
//     private H2Table buildTable(String name) {
//         H2Table result = new H2Table();
//         result.setName(name);
//         result.setDbName(this.table.getDbName());
//         result.setSchema(this.schema());
//         result.setComment(this.tableComment.getTextTrim());
//         result.setConstraints(this.buildConstraints());
//         return result;
//     }
//
//     /**
//      * 构建创建表参数。
//      *
//      * @param name 表名称
//      * @return 创建表参数
//      */
//     private DBTableCreateParam<?> buildCreateParam(String name) {
//         H2Table table = this.buildTable(name);
//         DBTableCreateParam<H2Table> param = new DBTableCreateParam<>(table);
//         param.setTable(table);
//         param.setColumns(this.buildColumns());
//         param.setChecks(this.buildChecks());
//         param.setForeignKeys(this.buildForeignKeys());
//         return param;
//     }
//
//     /**
//      * 构建修改表参数。
//      *
//      * @param name 表名称
//      * @return 修改表参数
//      */
//     private DBTableAlertParam<?> buildAlertParam(String name) {
//         H2Table table = this.buildTable(name);
//         DBTableAlertParam<H2Table> param = new DBTableAlertParam<>(table);
//         param.setTable(table);
//         param.setColumns(this.buildColumns());
//         param.setChecks(this.buildChecks());
//         param.setForeignKeys(this.buildForeignKeys());
//         return param;
//     }
//
//     /**
//      * 构建字段集合。
//      *
//      * @return 字段集合
//      */
//     private DBColumns<H2Column> buildColumns() {
//         List<H2Column> columns = new ArrayList<>();
//         for (H2Column column : this.columnTable.getItems()) {
//             if (!column.isInvalid()) {
//                 columns.add(column);
//             }
//         }
//         return new DBColumns<H2Column>(columns);
//     }
//
//     /**
//      * 构建检查约束集合。
//      *
//      * @return 检查约束集合
//      */
//     private DBChecks<H2Check> buildChecks() {
//         List<H2Check> checks = new ArrayList<>();
//         checks.addAll(this.checkTable.getItems());
//         if (this.checkTable.getDeleteItems() != null) {
//             checks.addAll(this.checkTable.getDeleteItems());
//         }
//         return DBChecks.of(checks);
//     }
//
//     /**
//      * 构建外键集合。
//      *
//      * @return 外键集合
//      */
//     private DBForeignKeys<H2ForeignKey> buildForeignKeys() {
//         List<H2ForeignKey> foreignKeys = new ArrayList<>();
//         foreignKeys.addAll(this.foreignKeyTable.getItems());
//         if (this.foreignKeyTable.getDeleteItems() != null) {
//             foreignKeys.addAll(this.foreignKeyTable.getDeleteItems());
//         }
//         return DBForeignKeys.of(foreignKeys);
//     }
//
//     /**
//      * 构建Constraints
//      *
//      * @return 结果字符串
//      */
//     private String buildConstraints() {
//         List<String> definitions = new ArrayList<>();
//         String base = this.constraints.getTextTrim();
//         if (StringUtil.isNotBlank(base)) {
//             definitions.add(base);
//         }
//         return String.join(",\n", definitions);
//     }
//
//     /**
//      * 执行dropChangedIndexes处理
//      */
//     private void dropChangedIndexes() {
//         if (this.indexTable.getDeleteItems() != null) {
//             for (H2Index index : this.indexTable.getDeleteItems()) {
//                 this.dropIndex(index);
//             }
//         }
//         for (H2Index index : this.indexTable.getItems()) {
//             if (!index.isCreated() && index.isChangedDefinition()) {
//                 this.dropIndex(index);
//             }
//         }
//     }
//
//     /**
//      * 执行dropChangedTriggers处理
//      */
//     private void dropChangedTriggers() {
//         if (this.triggerTable.getDeleteItems() != null) {
//             for (H2Trigger trigger : this.triggerTable.getDeleteItems()) {
//                 this.dropTrigger(trigger);
//             }
//         }
//         for (H2Trigger trigger : this.triggerTable.getItems()) {
//             if (!trigger.isCreated() && trigger.isChangedDefinition()) {
//                 this.dropTrigger(trigger);
//             }
//         }
//     }
//
//     /**
//      * 执行drop索引处理
//      *
//      * @param index 索引
//      */
//     private void dropIndex(H2Index index) {
//         String name = StringUtil.blankToDefault(index.originalName(), index.getName());
//         if (StringUtil.isNotBlank(name)) {
//             DBIndex target = new DBIndexBase(this.client.getDialect());
//             target.setName(name);
//             target.setDbName(this.dbItem.dbName());
//             target.setSchema(this.dbItem.schema());
//             this.client.dropIndex(target);
//         }
//     }
//
//     /**
//      * 执行dropTrigger处理
//      *
//      * @param trigger 参数
//      */
//     private void dropTrigger(H2Trigger trigger) {
//         String name = StringUtil.blankToDefault(trigger.originalName(), trigger.getName());
//         if (StringUtil.isNotBlank(name)) {
//             DBTrigger target = new DBTriggerBase(this.client.getDialect());
//             target.setName(name);
//             target.setDbName(this.dbItem.dbName());
//             target.setSchema(this.dbItem.schema());
//             target.setTableName(trigger.getTableName());
//             this.client.dropTrigger(target);
//         }
//     }
//
//     /**
//      * 创建ChangedIndexes
//      *
//      * @param previousName 前一个名称
//      * @param targetName 目标名称
//      */
//     private void createChangedIndexes(String previousName, String targetName) {
//         for (H2Index index : this.indexTable.getItems()) {
//             if (index.isDeleted() || StringUtil.isBlank(index.getDefinition())) {
//                 continue;
//             }
//             if (index.isCreated() || index.isChangedDefinition()) {
//                 this.client.executeIndexSql(this.dbItem.dbName(), this.dbItem.schema(),
//                         List.of(index.normalizedDefinition(previousName, targetName)));
//             }
//         }
//     }
//
//     /**
//      * 创建ChangedTriggers
//      *
//      * @param previousName 前一个名称
//      * @param targetName 目标名称
//      */
//     private void createChangedTriggers(String previousName, String targetName) {
//         for (H2Trigger trigger : this.triggerTable.getItems()) {
//             if (trigger.isDeleted() || StringUtil.isBlank(trigger.getDefinition())) {
//                 continue;
//             }
//             if (trigger.isCreated() || trigger.isChangedDefinition()) {
//                 this.client.executeTriggerSql(this.dbItem.dbName(), this.dbItem.schema(),
//                         List.of(trigger.normalizedDefinition(previousName, targetName)));
//             }
//         }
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
//             this.initTable();
//             this.resetTable();
//             this.init(this.table, this.dbItem);
//             this.flushTab();
//             this.initPreview();
//         } catch (Exception ex) {
//             MessageBox.exception(ex, this.getWindow());
//         }
//     }
//
//     /**
//      * 执行移动Up
//      */
//     @FXML
//     private void doMoveUp() {
//         try {
//             if (this.tabPane.isSelectedTab("columnTab")) {
//                 TableViewUtil.moveUp(this.columnTable);
//             } else if (this.tabPane.isSelectedTab("indexTab")) {
//                 TableViewUtil.moveUp(this.indexTable);
//             } else if (this.tabPane.isSelectedTab("foreignKeyTab")) {
//                 TableViewUtil.moveUp(this.foreignKeyTable);
//             } else if (this.tabPane.isSelectedTab("triggerTab")) {
//                 TableViewUtil.moveUp(this.triggerTable);
//             } else if (this.tabPane.isSelectedTab("checkTab")) {
//                 TableViewUtil.moveUp(this.checkTable);
//             }
//         } catch (Exception ex) {
//             MessageBox.exception(ex, this.getWindow());
//         }
//     }
//
//     /**
//      * 执行移动Down
//      */
//     @FXML
//     private void doMoveDown() {
//         try {
//             if (this.tabPane.isSelectedTab("columnTab")) {
//                 TableViewUtil.moveDown(this.columnTable);
//             } else if (this.tabPane.isSelectedTab("indexTab")) {
//                 TableViewUtil.moveDown(this.indexTable);
//             } else if (this.tabPane.isSelectedTab("foreignKeyTab")) {
//                 TableViewUtil.moveDown(this.foreignKeyTable);
//             } else if (this.tabPane.isSelectedTab("triggerTab")) {
//                 TableViewUtil.moveDown(this.triggerTable);
//             } else if (this.tabPane.isSelectedTab("checkTab")) {
//                 TableViewUtil.moveDown(this.checkTable);
//             }
//         } catch (Exception ex) {
//             MessageBox.exception(ex, this.getWindow());
//         }
//     }
//
//     /**
//      * 初始化预览
//      */
//     private void initPreview() {
//         try {
//             String name = this.designTableName();
//             DBTableCreateParam<?> param = this.buildCreateParam(name);
//             StringBuilder sql = new StringBuilder(
//                     H2TableCreateSqlGenerator.generateSqlSingle(param));
//             for (String commentSql : H2TableCreateSqlGenerator.commentSql(
//                     param.getTable().getSchema(), name,
//                     param.getTable().getComment(), param.getColumns())) {
//                 sql.append('\n').append(commentSql).append(';');
//             }
//             for (H2Index index : this.indexTable.getItems()) {
//                 if (!index.isDeleted() && StringUtil.isNotBlank(index.getDefinition())) {
//                     sql.append('\n').append(index.normalizedDefinition(this.originalName, name));
//                 }
//             }
//             for (H2Trigger trigger : this.triggerTable.getItems()) {
//                 if (!trigger.isDeleted() && StringUtil.isNotBlank(trigger.getDefinition())) {
//                     sql.append('\n').append(trigger.normalizedDefinition(this.originalName, name));
//                 }
//             }
//             this.preview.text(sql.toString());
//         } catch (Exception ex) {
//             this.preview.text("-- " + ex.getMessage());
//         }
//     }
//
//     /**
//      * 获取表名称
//      *
//      * @return 表名称
//      */
//     public String tableName() {
//         return this.table == null ? null : this.table.getName();
//     }
//
//     /**
//      * 获取表所属模式。
//      *
//      * @return 模式名称
//      */
//     public String schema() {
//         if (this.table != null && StringUtil.isNotBlank(this.table.getSchema())) {
//             return this.table.getSchema();
//         }
//         return this.dbItem == null ? (this.table == null ? null : this.table.getDbName()) : this.dbItem.schema();
//     }
//
//     /**
//      * 获取design表名称
//      *
//      * @return 结果字符串
//      */
//     private String designTableName() {
//         return StringUtil.blankToDefault(this.tableName(), "Unnamed_Table");
//     }
//
//     /**
//      * 是否未保存
//      *
//      * @return 是否未保存
//      */
//     public boolean isUnsaved() {
//         return this.unsaved;
//     }
//
//     /**
//      * 获取模式节点
//      *
//      * @return 模式节点
//      */
//     public ShellH2SchemaTreeItem getDbItem() {
//         return this.dbItem;
//     }
//
//     @Override
//     public List<? extends RichTabController> getSubControllers() {
//         return List.of(this.tableColumnExtraController);
//     }
//
//     @Override
//     public void destroy() {
//         if (this.preview != null) {
//             this.preview.destroy();
//         }
//         super.destroy();
//     }
// }
