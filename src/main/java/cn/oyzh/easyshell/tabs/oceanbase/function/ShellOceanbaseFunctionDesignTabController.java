// 已停用：函数/过程设计页统一到 cn.oyzh.easyshell.tabs.db.routine 下的统一页。
// 本文件在原路径全文注释保留，仅作历史参考；方言差异由 ShellFunctionTarget/ShellProcedureTarget 提供。
// package cn.oyzh.easyshell.tabs.oceanbase.function;
//
// import cn.oyzh.common.util.StringUtil;
// import cn.oyzh.easyshell.query.ShellQueryEditor;
// import cn.oyzh.easyshell.fx.db.ShellDBEnumTextFiled;
// import cn.oyzh.fx.db.ui.DBCharsetComboBox;
// import cn.oyzh.fx.db.ui.DBSecurityTypeComboBox;
// import cn.oyzh.easyshell.fx.oceanbase.routine.ShellOceanbaseCharacteristicCombobox;
// import cn.oyzh.easyshell.oceanbase.object.OceanbaseFunction;
// import cn.oyzh.easyshell.oceanbase.generator.function.OceanbaseFunctionAlertSqlGenerator;
// import cn.oyzh.easyshell.oceanbase.generator.function.OceanbaseFunctionCreateSqlGenerator;
// import cn.oyzh.easyshell.oceanbase.object.OceanbaseRoutineParam;
// import cn.oyzh.easyshell.trees.oceanbase.database.ShellOceanbaseDatabaseTreeItem;
// import cn.oyzh.fx.db.DBDialect;
// import cn.oyzh.fx.db.listener.DBStatusListener;
// import cn.oyzh.fx.db.listener.DBStatusListenerManager;
// import cn.oyzh.fx.db.param.DBFunctionAlertParam;
// import cn.oyzh.fx.db.param.DBFunctionCreateParam;
// import cn.oyzh.fx.db.ui.DBFiledTypeComboBox;
// import cn.oyzh.fx.db.ui.DBStatusTableView;
// import cn.oyzh.fx.db.util.DBUtil;
// import cn.oyzh.fx.editor.incubator.Editor;
// import cn.oyzh.fx.plus.tabs.gui.RichTabController;
// import cn.oyzh.fx.plus.field.text.gui.NumberTextField;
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
// /**
//  * OceanBase 函数设计标签页控制器
//  *
//  * @author oyzh
//  * @since 2025-11-06
//  */
// public class ShellOceanbaseFunctionDesignTabController extends RichTabController {
//
//     /**
//      * 函数
//      */
//     private OceanbaseFunction function;
//
//     /**
//      * 获取函数对象
//      *
//      * @return 函数对象
//      */
//     public OceanbaseFunction getFunction() {
//         return function;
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
//      * 返回值类型
//      */
//     @FXML
//     private DBFiledTypeComboBox returnType;
//
//     /**
//      * 返回值列表
//      */
//     @FXML
//     private ShellDBEnumTextFiled returnValues;
//
//     /**
//      * 返回值小数
//      */
//     @FXML
//     private NumberTextField returnDigits;
//
//     /**
//      * 返回值长度
//      */
//     @FXML
//     private NumberTextField returnSize;
//
//     /**
//      * 返回值字符集
//      */
//     @FXML
//     private DBCharsetComboBox returnCharset;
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
//      * @param function 函数对象
//      * @param dbItem   数据库树节点
//      */
//     public void init(OceanbaseFunction function, ShellOceanbaseDatabaseTreeItem dbItem) {
//         // 初始化安全类型下拉选项
//         this.securityType.init(DBDialect.OCEANBASE);
//         this.dbItem = dbItem;
//         // 补全需要连接的库/模式上下文，否则候选里只有关键字、搜不到表
//         if (this.definition instanceof ShellQueryEditor editor) {
//             editor.bindCompletion(dbItem);
//         }
//         this.function = function;
//         // 更新新数据标志位
//         this.newData = this.function.isNew();
//         StageManager.showMask(this.getWindow(), this::doInit);
//     }
//
//     /**
//      * 执行初始化
//      */
//     private void doInit() {
//         // 初始化字符集列表
//         this.returnCharset.init(this.dbItem.client());
//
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
//             DBStatusListenerManager.unbindListener(this.returnType, this.listener);
//             DBStatusListenerManager.unbindListener(this.returnSize, this.listener);
//             DBStatusListenerManager.unbindListener(this.returnDigits, this.listener);
//             DBStatusListenerManager.unbindListener(this.securityType, this.listener);
//             DBStatusListenerManager.unbindListener(this.returnValues, this.listener);
//             DBStatusListenerManager.unbindListener(this.returnCharset, this.listener);
//             DBStatusListenerManager.unbindListener(this.characteristic, this.listener);
//         }
//         // 初始化监听器
//         this.listener = new DBStatusListener(this.function.getDbName() + ":" + this.function.getName()) {
//             @Override
//             public void changed(ObservableValue<?> observable, Object oldValue, Object newValue) {
//                 initChangedFlag();
//             }
//         };
//         DBStatusListenerManager.bindListener(this.definer, this.listener);
//         DBStatusListenerManager.bindListener(this.comment, this.listener);
//         DBStatusListenerManager.bindListener(this.definition, this.listener);
//         DBStatusListenerManager.bindListener(this.returnType, this.listener);
//         DBStatusListenerManager.bindListener(this.returnSize, this.listener);
//         DBStatusListenerManager.bindListener(this.returnDigits, this.listener);
//         DBStatusListenerManager.bindListener(this.securityType, this.listener);
//         DBStatusListenerManager.bindListener(this.returnValues, this.listener);
//         DBStatusListenerManager.bindListener(this.returnCharset, this.listener);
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
//                         RETURN 0;
//                     END
//                     """;
//             this.definition.text(defDefinition);
//             NodeGroupUtil.disappear(this.getTab(), "action3");
//         } else {
//             // 查询函数信息
//             this.function = this.dbItem.selectFunction(this.function.getName());
//             // 初始化数据
//             this.definer.text(this.function.getDefiner());
//             this.comment.text(this.function.getComment());
//             this.definition.text(this.function.getDefinition());
//             this.definition.forgetHistory();
//             this.paramTable.setItem(this.function.getParams());
//             this.securityType.select(this.function.getSecurityType());
//             this.characteristic.select(this.function.getCharacteristic());
//             NodeGroupUtil.display(this.getTab(), "action3");
//         }
//
//         // 返回值处理
//         OceanbaseRoutineParam returnParam = this.function.getReturnParam();
//         if (returnParam != null) {
//             this.returnType.select(returnParam.getType());
//             if (returnParam.getSize() != null) {
//                 this.returnSize.setValue(returnParam.getSize());
//             }
//             if (returnParam.getDigits() != null) {
//                 this.returnDigits.setValue(returnParam.getDigits());
//             }
//             if (StringUtil.isNotBlank(returnParam.getCharset())) {
//                 this.returnCharset.select(returnParam.getCharset());
//             }
//             if (StringUtil.isNotBlank(returnParam.getValue())) {
//                 this.returnValues.setValues(returnParam.getValueList());
//             }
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
//             this.init(this.function, this.dbItem);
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
//      * 函数名称
//      */
//     private String functionName;
//
//     /**
//      * 执行保存
//      */
//     private void doSave() {
//         try {
//             // 创建临时对象
//             OceanbaseFunction tempFunction = this.tempData();
//
//             // 函数名称
//             if (this.newData) {
//                 this.functionName = MessageBox.prompt(I18nHelper.pleaseInputFunctionName(), this.functionName, this.getWindow());
//                 if (this.functionName == null) {
//                     return;
//                 }
//                 tempFunction.setName(this.functionName);
//             } else {
//                 this.functionName = tempFunction.getName();
//             }
//
//             // 创建函数
//             if (this.newData) {
//                 this.dbItem.createFunction(tempFunction);
//                 OceanbaseFunction function = this.dbItem.selectFunction(this.functionName);
//                 this.dbItem.getFunctionTypeChild().addFunction(function);
//                 this.initDBListener();
//             } else {// 修改过程
//                 this.dbItem.alertFunction(tempFunction);
//             }
//             // 更新保存标志位
//             this.unsaved = false;
//             // 更新新数据标志位
//             this.newData = false;
//             this.function = tempFunction;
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
//     private OceanbaseFunction tempData() {
//         // 创建临时对象
//         OceanbaseFunction tempFunction = new OceanbaseFunction();
//         tempFunction.setName(this.function.getName());
//
//         // 基本信息处理
//         tempFunction.setDbName(this.function.getDbName());
//         tempFunction.setParams(this.paramTable.getItems());
//         tempFunction.setDefiner(this.definer.getTextTrim());
//         tempFunction.setComment(this.comment.getTextTrim());
//         tempFunction.setDefinition(this.definition.getTextTrim());
//         tempFunction.setSecurityType(this.securityType.getSelectedItem());
//         tempFunction.setCharacteristic(this.characteristic.getSelectedItem());
//
//         // 返回值处理
//         OceanbaseRoutineParam returnParam = new OceanbaseRoutineParam();
//         returnParam.setType(this.returnType.getValue());
//         if (this.returnSize.isEnable()) {
//             returnParam.setSize(this.returnSize.getIntValue());
//         }
//         if (this.returnValues.isEnable()) {
//             returnParam.setValue(this.returnValues.getTextTrim());
//         }
//         if (this.returnDigits.isEnable()) {
//             returnParam.setDigits(this.returnDigits.getIntValue());
//         }
//         if (this.returnCharset.isEnable()) {
//             returnParam.setCharset(this.returnCharset.getSelectedItem());
//         }
//         tempFunction.setReturnParam(returnParam);
//
//         return tempFunction;
//     }
//
//     /**
//      * 初始化预览
//      */
//     private void initPreview() {
//         OceanbaseFunction temp = this.tempData();
//         String sql;
//         if (this.newData) {
//             DBFunctionCreateParam<OceanbaseFunction> param = new DBFunctionCreateParam<>(this.dbItem.dbName(), null);
//             param.setFunction(temp);
//             param.setDbName(this.dbItem.dbName());
//             if (StringUtil.isBlank(param.getFunctionName())) {
//                 param.setFunctionName("Unnamed_Function");
//             }
//             sql = OceanbaseFunctionCreateSqlGenerator.generateSqlSingle(param);
//         } else {
//             DBFunctionAlertParam<OceanbaseFunction> param = new DBFunctionAlertParam<>(this.dbItem.dbName(), null);
//             param.setFunction(temp);
//             param.setDbName(this.dbItem.dbName());
//             sql = OceanbaseFunctionAlertSqlGenerator.generateSqlSingle(param);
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
//             param.setFunctionParam(true);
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
//         NodeUtil.nodeOnCtrlS(this.returnSize, this::save);
//         NodeUtil.nodeOnCtrlS(this.returnType, this::save);
//         NodeUtil.nodeOnCtrlS(this.returnValues, this::save);
//         NodeUtil.nodeOnCtrlS(this.returnDigits, this::save);
//         NodeUtil.nodeOnCtrlS(this.securityType, this::save);
//         NodeUtil.nodeOnCtrlS(this.returnCharset, this::save);
//         NodeUtil.nodeOnCtrlS(this.characteristic, this::save);
//         NodeUtil.nodeOnCtrlS(this.preview, this::save);
//         this.paramTable.setCtrlSAction(this::save);
//
//         // 返回值监听
//         this.returnType.selectedItemChanged((observable, oldValue, newValue) -> {
//             if (this.returnType.supportCharset()) {
//                 this.returnCharset.enable();
//             } else {
//                 this.returnCharset.disable();
//             }
//             if (this.returnType.supportSize()) {
//                 this.returnSize.enable();
//             } else {
//                 this.returnSize.disable();
//             }
//             if (this.returnType.supportDigits()) {
//                 this.returnDigits.enable();
//             } else {
//                 this.returnDigits.disable();
//             }
//             if (this.returnType.supportValue()) {
//                 this.returnValues.enable();
//             } else {
//                 this.returnValues.disable();
//             }
//         });
//
//         // 切换面板监听
//         this.tabPane.selectedIndexChanged((observable, oldValue, newValue) -> {
//             if (newValue.intValue() == 1) {
//                 NodeGroupUtil.display(this.getTab(), "param");
//             } else {
//                 NodeGroupUtil.disappear(this.getTab(), "param");
//             }
//             if (newValue.intValue() == 4) {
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
//             index.setFunctionParam(true);
//             index.setDbClient(this.dbItem.client());
//         }
//     }
// }
//
