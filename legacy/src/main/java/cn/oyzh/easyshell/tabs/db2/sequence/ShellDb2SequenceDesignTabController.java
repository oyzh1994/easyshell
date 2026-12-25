// 已停用：序列设计页统一到 cn.oyzh.easyshell.tabs.db.ShellDBSequenceDesignTab
// 与 cn.oyzh.easyshell.tabs.db.ShellDBSequenceDesignTabController，本文件保留作历史参考。
// 方言差异由 cn.oyzh.easyshell.db.sequence.ShellSequenceTarget 的实现提供。
// package cn.oyzh.easyshell.tabs.db2.sequence;
//
// import cn.oyzh.common.util.StringUtil;
// import cn.oyzh.easyshell.db2.generator.sequence.Db2SequenceAlertSqlGenerator;
// import cn.oyzh.easyshell.db2.generator.sequence.Db2SequenceCreateSqlGenerator;
// import cn.oyzh.easyshell.db2.object.Db2Sequence;
// import cn.oyzh.easyshell.trees.db2.schema.ShellDb2SchemaTreeItem;
// import cn.oyzh.fx.db.listener.DBStatusListener;
// import cn.oyzh.fx.db.listener.DBStatusListenerManager;
// import cn.oyzh.fx.db.param.DBSequenceAlertParam;
// import cn.oyzh.fx.db.param.DBSequenceCreateParam;
// import cn.oyzh.fx.editor.incubator.Editor;
// import cn.oyzh.fx.plus.tabs.gui.RichTabController;
// import cn.oyzh.fx.plus.field.text.gui.NumberTextField;
// import cn.oyzh.fx.plus.controls.button.FXCheckBox;
// import cn.oyzh.fx.plus.controls.tab.FXTabPane;
// import cn.oyzh.fx.plus.information.MessageBox;
// import cn.oyzh.fx.plus.node.NodeGroupUtil;
// import cn.oyzh.fx.plus.node.NodeUtil;
// import cn.oyzh.fx.plus.util.FXUtil;
// import cn.oyzh.fx.plus.window.StageManager;
// import cn.oyzh.easyshell.util.ShellI18nHelper;
// import cn.oyzh.i18n.I18nHelper;
// import javafx.beans.value.ObservableValue;
// import javafx.fxml.FXML;
//
//
// /**
//  * db序列内容组件
//  *
//  * @author oyzh
//  * @since 2026-10-21
//  */
// public class ShellDb2SequenceDesignTabController extends RichTabController {
//
//     /**
//      * 序列
//      */
//     private Db2Sequence sequence;
//
//     /**
//      * 获取序列对象
//      *
//      * @return 序列对象
//      */
//     public Db2Sequence getSequence() {
//         return sequence;
//     }
//
//     /**
//      * db数据库树节点
//      */
//     private ShellDb2SchemaTreeItem dbItem;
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
//      * 最小值
//      */
//     @FXML
//     private NumberTextField minVal;
//
//     /**
//      * 当前值
//      */
//     @FXML
//     private NumberTextField currentVal;
//
//     /**
//      * 最大值
//      */
//     @FXML
//     private NumberTextField maxVal;
//
//     /**
//      * 递增
//      */
//     @FXML
//     private NumberTextField incrementBy;
//
//     /**
//      * 缓存
//      */
//     @FXML
//     private NumberTextField cacheSize;
//
//     /**
//      * 循环
//      */
//     @FXML
//     private FXCheckBox cycle;
//
//     /**
//      * 顺序
//      */
//     @FXML
//     private FXCheckBox order;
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
//      * @param sequence 查询对象
//      * @param dbItem   db库树节点
//      */
//     public void init(Db2Sequence sequence, ShellDb2SchemaTreeItem dbItem) {
//         this.dbItem = dbItem;
//         this.sequence = sequence;
//         // 更新新数据标志位
//         this.newData = sequence.isNew();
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
//             //            DBStatusListenerManager.unbindListener(this.definition, this.listener);
//             DBStatusListenerManager.unbindListener(this.cycle, this.listener);
//             DBStatusListenerManager.unbindListener(this.order, this.listener);
//             DBStatusListenerManager.unbindListener(this.maxVal, this.listener);
//             DBStatusListenerManager.unbindListener(this.minVal, this.listener);
//             DBStatusListenerManager.unbindListener(this.cacheSize, this.listener);
//             DBStatusListenerManager.unbindListener(this.currentVal, this.listener);
//             DBStatusListenerManager.unbindListener(this.incrementBy, this.listener);
//         }
//         // 初始化监听器
//         this.listener = new DBStatusListener(this.sequence.getSchema() + ":" + this.sequence.getName()) {
//             @Override
//             public void changed(ObservableValue<?> observable, Object oldValue, Object newValue) {
//                 initChangedFlag();
//             }
//         };
//         //        DBStatusListenerManager.bindListener(this.definition, this.listener);
//         DBStatusListenerManager.bindListener(this.cycle, this.listener);
//         DBStatusListenerManager.bindListener(this.minVal, this.listener);
//         DBStatusListenerManager.bindListener(this.maxVal, this.listener);
//         DBStatusListenerManager.bindListener(this.cacheSize, this.listener);
//         DBStatusListenerManager.bindListener(this.currentVal, this.listener);
//         DBStatusListenerManager.bindListener(this.incrementBy, this.listener);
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
//             NodeGroupUtil.disappear(this.getTab(), "action3");
//         } else {
//             // 查询序列信息
//             this.sequence = this.dbItem.selectSequence(this.sequence.getName());
//             // 初始化数据
//             this.definition.text(this.sequence.getCreateDefinition());
//             this.minVal.clear();
//             this.maxVal.clear();
//             this.currentVal.clear();
//             this.cacheSize.clear();
//             this.incrementBy.clear();
//             if (this.sequence.getMinVal() != null) {
//                 this.minVal.setValue(this.sequence.getMinVal());
//             }
//             if (this.sequence.getMaxVal() != null) {
//                 this.maxVal.setValue(this.sequence.getMaxVal());
//             }
//             if (this.sequence.getCurrentVal() != null) {
//                 this.currentVal.setValue(this.sequence.getCurrentVal());
//             }
//             if (this.sequence.getCacheSize() != null) {
//                 this.cacheSize.setValue(this.sequence.getCacheSize());
//             }
//             if (this.sequence.getIncrementBy() != null) {
//                 this.incrementBy.setValue(this.sequence.getIncrementBy());
//             }
//             this.order.setSelected(this.sequence.isOrder());
//             this.cycle.setSelected(this.sequence.isCycle());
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
//             this.init(this.sequence, this.dbItem);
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
//      * 序列名称
//      */
//     private String sequenceName;
//
//     /**
//      * 执行保存
//      */
//     private void doSave() {
//         try {
//             // 创建临时对象
//             Db2Sequence tempSequence = this.tempData();
//
//             if (this.newData) {
//                 this.sequenceName = MessageBox.prompt(I18nHelper.pleaseInputSequenceName(), this.sequenceName, this.getWindow());
//                 if (this.sequenceName == null) {
//                     return;
//                 }
//                 tempSequence.setName(this.sequenceName);
//             } else {
//                 this.sequenceName = tempSequence.getName();
//             }
//
//             // 创建序列
//             if (this.newData) {
//                 this.dbItem.createSequence(tempSequence);
//                 Db2Sequence sequence = this.dbItem.selectSequence(this.sequenceName);
//                 this.dbItem.getSequenceTypeChild().addSequence(sequence);
//                 this.initDBListener();
//             } else {// 修改序列
//                 this.dbItem.alertSequence(tempSequence);
//             }
//             // 更新保存标志位
//             this.unsaved = false;
//             // 更新新数据标志位
//             this.newData = false;
//             this.sequence = tempSequence;
//             // 刷新tab
//             this.initInfo();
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
//     private Db2Sequence tempData() {
//         // 创建临时对象
//         Db2Sequence tempSequence = new Db2Sequence();
//         tempSequence.setName(this.sequence.getName());
//
//         // 基本信息处理
//         tempSequence.setSchema(this.sequence.getSchema());
//         if (!this.minVal.isBlank()) {
//             tempSequence.setMinVal(this.minVal.getValue());
//         }
//         if (!this.maxVal.isBlank()) {
//             tempSequence.setMaxVal(this.maxVal.getValue());
//         }
//         if (!this.cacheSize.isBlank()) {
//             tempSequence.setCacheSize(this.cacheSize.getValue());
//         }
//         if (!this.currentVal.isBlank()) {
//             tempSequence.setCurrentVal(this.currentVal.getValue());
//         }
//         if (!this.incrementBy.isBlank()) {
//             tempSequence.setIncrementBy(this.incrementBy.getValue());
//         }
//         tempSequence.setOrder(this.order.isSelected());
//         tempSequence.setCycle(this.cycle.isSelected());
//         return tempSequence;
//     }
//
//     /**
//      * 初始化预览
//      */
//     private void initPreview() {
//         Db2Sequence temp = this.tempData();
//         String sql;
//         if (this.newData) {
//             DBSequenceCreateParam<Db2Sequence> param = new DBSequenceCreateParam<>(this.dbName(), this.schema());
//             param.setSequence(temp);
//             if (StringUtil.isBlank(param.getSequenceName())) {
//                 param.setSequenceName("Unnamed_Sequence");
//             }
//             sql = Db2SequenceCreateSqlGenerator.generateSqlSingle(param);
//         } else {
//             DBSequenceAlertParam<Db2Sequence> param = new DBSequenceAlertParam<>(this.dbName(), this.schema());
//             param.setSequence(temp);
//             param.setOriginalSequence(this.sequence);
//             param.setRestartSupported(this.dbItem.client().supportsSequenceRestart());
//             sql = Db2SequenceAlertSqlGenerator.generateSqlSingle(param);
//         }
//         this.preview.text(sql);
//     }
//
//     /**
//      * 获取数据库树节点
//      *
//      * @return 数据库树节点
//      */
//     public ShellDb2SchemaTreeItem getDbItem() {
//         return dbItem;
//     }
//
//     /**
//      * 设置数据库树节点
//      *
//      * @param dbItem 数据库树节点
//      */
//     public void setDbItem(ShellDb2SchemaTreeItem dbItem) {
//         this.dbItem = dbItem;
//     }
//
//     /**
//      * 获取模式名称
//      *
//      * @return 模式名称
//      */
//     public String schema() {
//         return this.dbItem.schema();
//     }
//
//     /**
//      * 获取库名称
//      *
//      * @return 库名称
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
//
//         // 监听事件
//         NodeUtil.nodeOnCtrlS(this.getTab() == null ? null : this.getTab().getContent(), this::save);
//         NodeUtil.nodeOnCtrlS(this.definition, this::save);
//         NodeUtil.nodeOnCtrlS(this.preview, this::save);
//         // 切换面板监听
//         this.tabPane.selectedIndexChanged((observable, oldValue, newValue) -> {
//             if (newValue.intValue() == 2) {
//                 this.initPreview();
//             }
//         });
//     }
// }
