// 已停用：函数/过程设计页统一到 cn.oyzh.easyshell.tabs.db.routine 下的统一页。
// 本文件在原路径全文注释保留，仅作历史参考；方言差异由 ShellFunctionTarget/ShellProcedureTarget 提供。
// package cn.oyzh.easyshell.tabs.oceanbase.procedure;
//
// import cn.oyzh.common.util.StringUtil;
// import cn.oyzh.easyshell.query.ShellQueryEditor;
// import cn.oyzh.fx.db.ui.DBSecurityTypeComboBox;
// import cn.oyzh.easyshell.fx.oceanbase.routine.ShellOceanbaseCharacteristicCombobox;
// import cn.oyzh.easyshell.oceanbase.generator.procedure.OceanbaseProcedureAlertSqlGenerator;
// import cn.oyzh.easyshell.oceanbase.generator.procedure.OceanbaseProcedureCreateSqlGenerator;
// import cn.oyzh.easyshell.oceanbase.object.OceanbaseProcedure;
// import cn.oyzh.easyshell.oceanbase.object.OceanbaseRoutineParam;
// import cn.oyzh.easyshell.trees.oceanbase.database.ShellOceanbaseDatabaseTreeItem;
// import cn.oyzh.fx.db.DBDialect;
// import cn.oyzh.fx.db.listener.DBStatusListener;
// import cn.oyzh.fx.db.listener.DBStatusListenerManager;
// import cn.oyzh.fx.db.param.DBProcedureAlertParam;
// import cn.oyzh.fx.db.param.DBProcedureCreateParam;
// import cn.oyzh.fx.db.ui.DBStatusTableView;
// import cn.oyzh.fx.db.util.DBUtil;
// import cn.oyzh.fx.editor.incubator.Editor;
// import cn.oyzh.fx.plus.tabs.gui.RichTabController;
// import cn.oyzh.fx.plus.controls.tab.FXTabPane;
// import cn.oyzh.fx.plus.controls.text.area.FXTextArea;
// import cn.oyzh.fx.plus.controls.text.field.FXTextField;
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
//
// /**
//  * OceanBase 存储过程设计标签页控制器
//  *
//  * @author oyzh
//  * @since 2025-11-06
//  */
// public class ShellOceanbaseProcedureDesignTabController extends RichTabController {
//
//     /**
//      * 过程
//      */
//     private OceanbaseProcedure procedure;
//
//     /**
//      * 获取过程对象
//      *
//      * @return 过程对象
//      */
//     public OceanbaseProcedure getProcedure() {
//         return procedure;
//     }
//
//     /**
//      * 数据库树节点
//      */
//     private ShellOceanbaseDatabaseTreeItem dbItem;
//
//     /**
//      * 定义
//      */
//     @FXML
//     private Editor definition;
//
//     /**
//      * 预览
//      */
//     @FXML
//     private Editor preview;
//
//     /**
//      * 切换面板
//      */
//     @FXML
//     private FXTabPane tabPane;
//
//     /**
//      * 注释
//      */
//     @FXML
//     private FXTextArea comment;
//
//     /**
//      * 定义者
//      */
//     @FXML
//     private FXTextField definer;
//
//     /**
//      * 安全性
//      */
//     @FXML
//     private DBSecurityTypeComboBox securityType;
//
//     /**
//      * 特征
//      */
//     @FXML
//     private ShellOceanbaseCharacteristicCombobox characteristic;
//
//     /**
//      * 参数表单
//      */
//     @FXML
//     private DBStatusTableView<OceanbaseRoutineParam> paramTable;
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
//     private boolean initiating;
//
//     /**
//      * 执行初始化
//      *
//      * @param procedure 过程对象
//      * @param dbItem    数据库树节点
//      */
//     public void init(OceanbaseProcedure procedure, ShellOceanbaseDatabaseTreeItem dbItem) {
//         // 初始化安全类型下拉选项
//         this.securityType.init(DBDialect.OCEANBASE);
//         this.dbItem = dbItem;
//         // 补全需要连接的库/模式上下文，否则候选里只有关键字、搜不到表
//         if (this.definition instanceof ShellQueryEditor editor) {
//             editor.bindCompletion(dbItem);
//         }
//         this.procedure = procedure;
//         // 更新新数据标志位
//         this.newData = procedure.isNew();
//         StageManager.showMask(this.getWindow(), this::doInit);
//     }
//
//     /**
//      * 执行初始化
//      */
//     private void doInit() {
//         // 初始化监听器
//         this.initDBListener();
//
//         // 初始化信息
//         this.initInfo();
//     }
//
//     /**
//      * 初始化数据监听器
//      */
//     private void initDBListener() {
//         // 销毁监听器
//         if (this.listener != null) {
//             this.listener.destroy();
//             DBStatusListenerManager.unbindListener(this.definer, this.listener);
//             DBStatusListenerManager.unbindListener(this.comment, this.listener);
//             DBStatusListenerManager.unbindListener(this.definition, this.listener);
//             DBStatusListenerManager.unbindListener(this.securityType, this.listener);
//             DBStatusListenerManager.unbindListener(this.characteristic, this.listener);
//         }
//         // 初始化监听器
//         this.listener = new DBStatusListener(this.procedure.getDbName() + ":" + this.procedure.getName()) {
//             @Override
//             public void changed(ObservableValue<?> observable, Object oldValue, Object newValue) {
//                 initChangedFlag();
//             }
//         };
//         DBStatusListenerManager.bindListener(this.definer, this.listener);
//         DBStatusListenerManager.bindListener(this.comment, this.listener);
//         DBStatusListenerManager.bindListener(this.definition, this.listener);
//         DBStatusListenerManager.bindListener(this.securityType, this.listener);
//         DBStatusListenerManager.bindListener(this.characteristic, this.listener);
//         this.paramTable.setStatusListener(this.listener);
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
//      * 初始化信息
//      */
//     protected void initInfo() {
//         // 更新初始化标志位
//         this.initiating = true;
//
//         // 如果是新数据，则默认触发变更
//         if (this.newData) {
//             this.unsaved = true;
//             this.definer.text(DBUtil.wrap(this.dbItem.userName(), DBDialect.OCEANBASE) + "@`%`");
//             String defDefinition = """
//                     BEGIN
//                         #Routine body goes here...
//
//                     END
//                     """;
//             this.definition.text(defDefinition);
//             NodeGroupUtil.disappear(this.getTab(), "action3");
//         } else {
//             // 查询过程信息
//             this.procedure = this.dbItem.selectProcedure(this.procedure.getName());
//             // 初始化数据
//             this.definer.text(this.procedure.getDefiner());
//             this.comment.text(this.procedure.getComment());
//             this.definition.text(this.procedure.getDefinition());
//             this.definition.forgetHistory();
//             this.paramTable.setItem(this.procedure.getParams());
//             this.securityType.select(this.procedure.getSecurityType());
//             this.characteristic.select(this.procedure.getCharacteristic());
//             NodeGroupUtil.display(this.getTab(), "action3");
//         }
//
//         // 标记为结束
//         FXUtil.runPulse(() -> this.initiating = false);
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
//             this.init(this.procedure, this.dbItem);
//             this.flushTab();
//         } catch (Exception ex) {
//             MessageBox.exception(ex, this.getWindow());
//         }
//     }
//
//     /**
//      * 保存
//      */
//     @FXML
//     private void save() {
//         StageManager.showMask(this.getWindow(), this::doSave);
//     }
//
//     /**
//      * 过程名称
//      */
//     private String procedureName;
//
//     /**
//      * 执行保存
//      */
//     private void doSave() {
//         try {
//             // 创建临时对象
//             OceanbaseProcedure tempProcedure = this.tempData();
//
//             if (this.newData) {
//                 this.procedureName = MessageBox.prompt(I18nHelper.pleaseInputProcedureName(), this.procedureName, this.getWindow());
//                 if (this.procedureName == null) {
//                     return;
//                 }
//                 tempProcedure.setName(this.procedureName);
//             } else {
//                 this.procedureName = tempProcedure.getName();
//             }
//
//             // 创建过程
//             if (this.newData) {
//                 this.dbItem.createProcedure(tempProcedure);
//                 OceanbaseProcedure procedure = this.dbItem.selectProcedure(this.procedureName);
//                 this.dbItem.getProcedureTypeChild().addProcedure(procedure);
//                 this.initDBListener();
//             } else {// 修改过程
//                 this.dbItem.alertProcedure(tempProcedure);
//             }
//             // 更新保存标志位
//             this.unsaved = false;
//             // 更新新数据标志位
//             this.newData = false;
//             this.procedure = tempProcedure;
//             // 刷新tab
//             this.initInfo();
//             // 重置表格
//             this.paramTable.reset();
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
//      * 获取临时数据
//      *
//      * @return 临时数据
//      */
//     private OceanbaseProcedure tempData() {
//         // 创建临时对象
//         OceanbaseProcedure tempProcedure = new OceanbaseProcedure();
//         tempProcedure.setName(this.procedure.getName());
//
//         // 基本信息处理
//         tempProcedure.setDbName(this.procedure.getDbName());
//         tempProcedure.setParams(this.paramTable.getItems());
//         tempProcedure.setDefiner(this.definer.getTextTrim());
//         tempProcedure.setComment(this.comment.getTextTrim());
//         tempProcedure.setDefinition(this.definition.getTextTrim());
//         tempProcedure.setSecurityType(this.securityType.getSelectedItem());
//         tempProcedure.setCharacteristic(this.characteristic.getSelectedItem());
//
//         return tempProcedure;
//     }
//
//     /**
//      * 初始化预览
//      */
//     private void initPreview() {
//         OceanbaseProcedure temp = this.tempData();
//         String sql;
//         if (this.newData) {
//             DBProcedureCreateParam<OceanbaseProcedure> param = new DBProcedureCreateParam<>(this.dbName(), null);
//             param.setProcedure(temp);
//             if (StringUtil.isBlank(param.getProcedureName())) {
//                 param.setProcedureName("Unnamed_Procedure");
//             }
//             sql = OceanbaseProcedureCreateSqlGenerator.generateSqlSingle(param);
//         } else {
//             DBProcedureAlertParam<OceanbaseProcedure> param = new DBProcedureAlertParam<>(this.dbItem.dbName(), null);
//             param.setProcedure(temp);
//             param.setDbName(this.dbItem.dbName());
//             sql = OceanbaseProcedureAlertSqlGenerator.generateSqlSingle(param);
//         }
//         this.preview.text(sql);
//     }
//
//     /**
//      * 添加参数
//      */
//     @FXML
//     private void addParam() {
//         try {
//             OceanbaseRoutineParam param = new OceanbaseRoutineParam();
//             param.setCreated(true);
//             this.paramTable.addItem(param);
//             this.paramTable.selectLast();
//         } catch (Exception ex) {
//             MessageBox.exception(ex, this.getWindow());
//         }
//     }
//
//     /**
//      * 删除参数
//      */
//     @FXML
//     private void deleteParam() {
//         try {
//             OceanbaseRoutineParam param = this.paramTable.getSelectedItem();
//             if (param != null) {
//                 // 非新增的数据进行提示
//                 if (!param.isCreated() && !MessageBox.confirm(ShellI18nHelper.confirmDelete(param.getName()), this.getWindow())) {
//                     return;
//                 }
//                 this.paramTable.getItems().remove(param);
//                 // 从table移除数据
//                 if (param.isCreated()) {
//                     this.paramTable.removeItem(param);
//                 } else {// 标记为删除
//                     param.setDeleted(true);
//                 }
//             }
//         } catch (Exception ex) {
//             MessageBox.exception(ex, this.getWindow());
//         }
//     }
//
//     /**
//      * 上移参数
//      */
//     @FXML
//     private void moveParamUp() {
//         try {
//             TableViewUtil.moveUp(this.paramTable);
//         } catch (Exception ex) {
//             MessageBox.exception(ex, this.getWindow());
//         }
//     }
//
//     /**
//      * 下移参数
//      */
//     @FXML
//     private void moveParamDown() {
//         try {
//             TableViewUtil.moveDown(this.paramTable);
//         } catch (Exception ex) {
//             MessageBox.exception(ex, this.getWindow());
//         }
//     }
//
//     /**
//      * 获取数据库树节点
//      *
//      * @return 数据库树节点
//      */
//     public ShellOceanbaseDatabaseTreeItem getDbItem() {
//         return dbItem;
//     }
//
//     /**
//      * 设置数据库树节点
//      *
//      * @param dbItem 数据库树节点
//      */
//     public void setDbItem(ShellOceanbaseDatabaseTreeItem dbItem) {
//         this.dbItem = dbItem;
//     }
//
//     /**
//      * 获取数据库名称
//      *
//      * @return 数据库名称
//      */
//     public String dbName() {
//         return this.dbItem.dbName();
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
//
//     /**
//      * 设置未保存标志
//      *
//      * @param unsaved 未保存标志
//      */
//     public void setUnsaved(boolean unsaved) {
//         this.unsaved = unsaved;
//     }
//
//     @Override
//     protected void bindListeners() {
//         super.bindListeners();
//         // 初始化参数列表
//         this.paramTable.itemList().addListener((ListChangeListener<OceanbaseRoutineParam>) c -> {
//             while (c.next() && (c.wasAdded() || c.wasReplaced())) {
//                 this.initParamTable();
//             }
//         });
//         this.initParamTable();
//
//         // 监听事件
//         NodeUtil.nodeOnCtrlS(this.getTab() == null ? null : this.getTab().getContent(), this::save);
//         NodeUtil.nodeOnCtrlS(this.definer, this::save);
//         NodeUtil.nodeOnCtrlS(this.comment, this::save);
//         NodeUtil.nodeOnCtrlS(this.definition, this::save);
//         NodeUtil.nodeOnCtrlS(this.preview, this::save);
//         this.paramTable.setCtrlSAction(this::save);
//         // 切换面板监听
//         this.tabPane.selectedIndexChanged((observable, oldValue, newValue) -> {
//             if (newValue.intValue() == 1) {
//                 NodeGroupUtil.display(this.getTab(), "param");
//             } else {
//                 NodeGroupUtil.disappear(this.getTab(), "param");
//             }
//             if (newValue.intValue() == 3) {
//                 this.initPreview();
//             }
//         });
//     }
//
//     /**
//      * 初始化参数表格
//      */
//     private void initParamTable() {
//         for (OceanbaseRoutineParam index : this.paramTable.itemList()) {
//             index.setDbClient(this.dbItem.client());
//         }
//     }
// }
//
