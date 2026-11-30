// 已停用：本页面已由统一页面 cn.oyzh.easyshell.controller.db.data 下的同名控制器取代，
// 原实现整体保留为注释，仅作历史参考，不再参与编译。
//package cn.oyzh.easyshell.controller.postgresql.data;
//
//import cn.oyzh.common.system.SystemUtil;
//import cn.oyzh.common.thread.ThreadUtil;
//import cn.oyzh.common.util.StringUtil;
//import cn.oyzh.easyshell.postgresql.ShellPostgresqlClient;
//import cn.oyzh.easyshell.data.postgresql.handler.ShellPostgresqlDataTransportHandler;
//import cn.oyzh.easyshell.domain.ShellConnect;
//import cn.oyzh.easyshell.fx.connect.ShellConnectTextField;
//import cn.oyzh.easyshell.fx.postgresql.ShellPostgresqlSchemaComboBox;
//import cn.oyzh.easyshell.util.ShellClientUtil;
//import cn.oyzh.fx.db.data.ui.DBDataDumpTypeComboBox;
//import cn.oyzh.fx.db.data.ui.DBDataTransportNameListView;
//import cn.oyzh.fx.db.data.ui.DBDataTransportObjectListView;
//import cn.oyzh.fx.gui.text.area.MsgTextArea;
//import cn.oyzh.fx.plus.FXConst;
//import cn.oyzh.fx.plus.controller.StageController;
//import cn.oyzh.fx.plus.controls.box.FXVBox;
//import cn.oyzh.fx.plus.controls.button.FXButton;
//import cn.oyzh.fx.plus.controls.button.FXCheckBox;
//import cn.oyzh.fx.plus.controls.label.FXLabel;
//import cn.oyzh.fx.plus.controls.tab.FXTab;
//import cn.oyzh.fx.plus.controls.tab.FXTabPane;
//import cn.oyzh.fx.plus.information.MessageBox;
//import cn.oyzh.fx.plus.node.NodeGroupUtil;
//import cn.oyzh.fx.plus.util.Counter;
//import cn.oyzh.fx.plus.window.FXStageStyle;
//import cn.oyzh.fx.plus.window.StageAttribute;
//import cn.oyzh.fx.plus.window.StageManager;
//import cn.oyzh.easyshell.util.ShellI18nHelper;
//import cn.oyzh.i18n.I18nHelper;
//import javafx.fxml.FXML;
//import javafx.scene.control.Tab;
//import javafx.stage.WindowEvent;
//
//
///**
// * postgresql数据传输业务
// *
// * @author oyzh
// * @since 2025-11-06
// */
//@StageAttribute(
//        multipliable = true,
//        stageStyle = FXStageStyle.EXTENDED,
//        //        modality = Modality.APPLICATION_MODAL,
//        value = FXConst.FXML_PATH + "postgresql/data/shellPostgresqlDataTransport.fxml"
//)
//public class ShellPostgresqlDataTransportController extends StageController {
//
//    /**
//     * 模式
//     */
//    private String database;
//
//    /**
//     * 第一步
//     */
//    @FXML
//    private FXVBox step1;
//
//    /**
//     * 第二步
//     */
//    @FXML
//    private FXVBox step2;
//
//    /**
//     * 第三步
//     */
//    @FXML
//    private FXVBox step3;
//
//    /**
//     * 第四步
//     */
//    @FXML
//    private FXVBox step4;
//
//    /**
//     * 来源信息名称
//     */
//    @FXML
//    private FXLabel sourceInfoName;
//
//    /**
//     * 来源库名称
//     */
//    @FXML
//    private FXLabel sourceDatabaseName;
//
//    /**
//     * 目标信息名称
//     */
//    @FXML
//    private FXLabel targetInfoName;
//
//    /**
//     * 目标库名称
//     */
//    @FXML
//    private FXLabel targetDatabaseName;
//
//    /**
//     * 来源信息
//     */
//    @FXML
//    private ShellConnectTextField sourceInfo;
//
//    /**
//     * 目标信息
//     */
//    @FXML
//    private ShellConnectTextField targetInfo;
//
//    /**
//     * 来源库组件
//     */
//    @FXML
//    private ShellPostgresqlSchemaComboBox sourceDatabase;
//
//    /**
//     * 目标库组件
//     */
//    @FXML
//    private ShellPostgresqlSchemaComboBox targetDatabase;
//
//    /**
//     * 来源主机
//     */
//    @FXML
//    private FXLabel sourceHost;
//
//    /**
//     * 目标主机
//     */
//    @FXML
//    private FXLabel targetHost;
//
//    /**
//     * 来源服务版本
//     */
//    @FXML
//    private FXLabel sourceVersion;
//
//    /**
//     * 目标服务版本
//     */
//    @FXML
//    private FXLabel targetVersion;
//
//    /**
//     * 来源服务类型
//     */
//    @FXML
//    private FXLabel sourceType;
//
//    /**
//     * 目标服务类型
//     */
//    @FXML
//    private FXLabel targetType;
//
//    /**
//     * 来源客户端
//     */
//    private ShellPostgresqlClient sourceClient;
//
//    /**
//     * 目标客户端
//     */
//    private ShellPostgresqlClient targetClient;
//
//    /**
//     * 结束传输按钮
//     */
//    @FXML
//    private FXButton stopTransportBtn;
//
//    /**
//     * 传输状态
//     */
//    @FXML
//    private FXLabel transportStatus;
//
//    /**
//     * 传输消息
//     */
//    @FXML
//    private MsgTextArea transportMsg;
//
//    /**
//     *
//     */
//    @FXML
//    private FXTabPane tableRoot;
//
//    /**
//     * 表组件
//     */
//    @FXML
//    private FXTab tablePane;
//
//    /**
//     * 视图组件
//     */
//    @FXML
//    private FXTab viewPane;
//
//    /**
//     * 函数组件
//     */
//    @FXML
//    private FXTab functionPane;
//
//    /**
//     * 过程组件
//     */
//    @FXML
//    private FXTab procedurePane;
//
//    /**
//     * 触发器组件
//     */
//    @FXML
//    private FXTab triggerPane;
//
//    /**
//     * 序列组件
//     */
//    @FXML
//    private FXTab sequencePane;
//
//    /**
//     * 表列表
//     */
//    @FXML
//    private DBDataTransportNameListView tableList;
//
//    /**
//     * 视图列表
//     */
//    @FXML
//    private DBDataTransportNameListView viewList;
//
//    /**
//     * 函数列表
//     */
//    @FXML
//    private DBDataTransportNameListView functionList;
//
//    /**
//     * 过程列表
//     */
//    @FXML
//    private DBDataTransportNameListView procedureList;
//
//    /**
//     * 触发器列表
//     */
//    @FXML
//    private DBDataTransportNameListView triggerList;
//
//    /**
//     * 序列列表
//     */
//    @FXML
//    private DBDataTransportNameListView sequenceList;
//
//    /**
//     * 遇到错误时继续
//     */
//    @FXML
//    private FXCheckBox continueWithErrors;
//
//    /**
//     * 数据类型
//     */
//    @FXML
//    private DBDataDumpTypeComboBox dataType;
//
//    /**
//     * 传输操作任务
//     */
//    private Thread execTask;
//
//    /**
//     * 计数器
//     */
//    private final Counter counter = new Counter();
//
//    /**
//     * 传输处理器
//     */
//    private ShellPostgresqlDataTransportHandler transportHandler;
//
//    /**
//     * 执行传输
//     */
//    @FXML
//    private void doTransport() {
//        // 重置参数
//        this.counter.reset();
//        // 清理信息
//        this.transportMsg.clear();
//        this.transportStatus.clear();
//        // 生成传输处理器
//        if (this.transportHandler == null || this.transportHandler.getDialect() != this.sourceClient.dialect()) {
//            this.transportHandler = new ShellPostgresqlDataTransportHandler();
//            this.transportHandler.setMessageHandler(str -> this.transportMsg.appendLine(str))
//                    .setProcessedHandler(count -> {
//                        this.counter.incr(count);
//                        this.updateStatus(I18nHelper.transportInProgress());
//                    });
//        } else {
//            this.transportHandler.interrupt(false);
//        }
//        // 数据类型
//        this.transportHandler.setDataType(this.dataType.getSelectedIndex());
//        // 错误时继续
//        this.transportHandler.setContinueWithErrors(this.continueWithErrors.isSelected());
//        // 来源客户端
//        this.transportHandler.setSourceClient(this.sourceClient);
//        // 目标客户端
//        this.transportHandler.setTargetClient(this.targetClient);
//        // 来源库
//        this.transportHandler.setSourceDatabase(this.sourceDatabase.getSelectedItem());
//        // 目标库
//        this.transportHandler.setTargetDatabase(this.targetDatabase.getSelectedItem());
//        // 视图
//        this.transportHandler.setViews(this.viewList.getSelectedObjects());
//        // 表
//        this.transportHandler.setTables(this.tableList.getSelectedObjects());
//        // 触发器
//        this.transportHandler.setTriggers(this.triggerList.getSelectedObjects());
//        // 序列
//        this.transportHandler.setSequences(this.sequenceList.getSelectedObjects());
//        // 函数
//        this.transportHandler.setFunctions(this.functionList.getSelectedObjects());
//        // 过程
//        this.transportHandler.setProcedures(this.procedureList.getSelectedObjects());
//        // 开始处理
//        NodeGroupUtil.disable(this.stage, "exec");
//        this.stage.appendTitle(ShellI18nHelper.phaseTransportInProgress());
//        // 执行传输
//        this.execTask = ThreadUtil.start(() -> {
//            try {
//                this.stopTransportBtn.enable();
//                // 更新状态
//                this.updateStatus(I18nHelper.transportStarting());
//                // 执行传输
//                this.transportHandler.doAction();
//                // 更新状态
//                this.updateStatus(I18nHelper.transportFinished());
//            } catch (Exception e) {
//                if (e.getClass().isAssignableFrom(InterruptedException.class)) {
//                    this.updateStatus(I18nHelper.operationCancel());
//                    MessageBox.okToast(I18nHelper.operationCancel(), this.getWindow());
//                } else {
//                    e.printStackTrace();
//                    this.updateStatus(I18nHelper.operationFail());
//                    MessageBox.warn(I18nHelper.operationFail(), this.getWindow());
//                }
//            } finally {
//                // 结束处理
//                NodeGroupUtil.enable(this.stage, "exec");
//                this.stopTransportBtn.disable();
//                this.stage.restoreTitle();
//                SystemUtil.gcLater();
//            }
//        });
//    }
//
//    /**
//     * 结束传输
//     */
//    @FXML
//    private void stopTransport() {
//        ThreadUtil.interrupt(this.execTask);
//        this.execTask = null;
//        if (this.transportHandler != null) {
//            this.transportHandler.interrupt();
//        }
//    }
//
//    @Override
//    protected void bindListeners() {
//        super.bindListeners();
//        this.sourceInfo.selectedItemChanged(newValue -> {
//            StageManager.showMask(this.getWindow(), () -> this.doConnect(1, newValue));
//        });
//        this.targetInfo.selectedItemChanged(newValue -> {
//            StageManager.showMask(this.getWindow(), () -> this.doConnect(2, newValue));
//        });
//        this.sourceDatabase.selectedItemChanged((observable, oldValue, newValue) -> {
//            if (newValue != null) {
//                this.sourceDatabaseName.setText(newValue);
//            } else {
//                this.sourceDatabaseName.clear();
//            }
//            this.clearList();
//        });
//        this.targetDatabase.selectedItemChanged((observable, oldValue, newValue) -> {
//            if (newValue != null) {
//                this.targetDatabaseName.setText(newValue);
//            } else {
//                this.targetDatabaseName.clear();
//            }
//            this.clearList();
//        });
//
//        this.viewList.setSelectedChanged(() -> this.flushPaneText("view"));
//        this.tableList.setSelectedChanged(() -> this.flushPaneText("table"));
//        this.triggerList.setSelectedChanged(() -> this.flushPaneText("trigger"));
//        this.sequenceList.setSelectedChanged(() -> this.flushPaneText("sequence"));
//        this.functionList.setSelectedChanged(() -> this.flushPaneText("function"));
//        this.procedureList.setSelectedChanged(() -> this.flushPaneText("procedure"));
//    }
//
//    /**
//     * 执行连接
//     *
//     * @param type    类型 1: 源 2: 目标
//     * @param connect 连接
//     */
//    private void doConnect(int type, ShellConnect connect) {
//        try {
//            if (type == 1) {
//                if (connect != null) {
//                    this.sourceHost.text(connect.getHost());
//                    this.sourceType.text(connect.getType());
//                    this.sourceInfoName.text(connect.getName());
//                    if (this.sourceClient != null) {
//                        this.sourceClient.close();
//                    }
//                    this.sourceClient = ShellClientUtil.newClient(connect);
//                    this.sourceClient.start();
//                    this.sourceVersion.text(this.sourceClient.selectVersion());
//                    this.sourceDatabase.enable();
//                    this.sourceDatabase.init(this.sourceClient, this.database);
//                } else {
//                    this.sourceHost.clear();
//                    this.sourceType.clear();
//                    this.sourceVersion.clear();
//                    this.sourceInfoName.clear();
//                    this.sourceDatabase.disable();
//                    this.sourceDatabase.clearItems();
//                }
//            } else if (type == 2) {
//                if (connect != null) {
//                    this.targetHost.text(connect.getHost());
//                    this.targetType.text(connect.getType());
//                    this.targetInfoName.text(connect.getName());
//                    if (this.targetClient != null) {
//                        this.targetClient.close();
//                    }
//                    this.targetClient = ShellClientUtil.newClient(connect);
//                    this.targetClient.start();
//                    this.targetVersion.text(this.targetClient.selectVersion());
//                    this.targetDatabase.enable();
//                    this.targetDatabase.init(this.targetClient);
//                } else {
//                    this.targetHost.clear();
//                    this.targetType.clear();
//                    this.targetVersion.clear();
//                    this.targetInfoName.clear();
//                    this.targetDatabase.disable();
//                    this.targetDatabase.clearItems();
//                }
//            }
//            this.clearList();
//        } catch (Throwable ex) {
//            MessageBox.warn(I18nHelper.connectInitFail(), this.getWindow());
//            ex.printStackTrace();
//        }
//    }
//
//    @Override
//    public void onWindowShown(WindowEvent event) {
//        super.onWindowShown(event);
//        this.stage.hideOnEscape();
//        ShellConnect connect = this.getProp("connect");
//        this.database = this.getProp("dbName");
//        if (connect != null) {
//            this.sourceInfo.selectItem(connect);
//        }
//    }
//
//    @Override
//    public void onWindowHidden(WindowEvent event) {
//        super.onWindowHidden(event);
//        this.stopTransport();
//    }
//
//    /**
//     * 更新状态
//     *
//     * @param extraMsg 额外信息
//     */
//    private void updateStatus(String extraMsg) {
//        if (extraMsg != null) {
//            this.counter.setExtraMsg(extraMsg);
//        }
//        this.transportStatus.text(this.counter.unknownFormat());
//    }
//
//    @Override
//    public String getViewTitle() {
//        return I18nHelper.transportTitle();
//    }
//
//    /**
//     * 显示第一步
//     */
//    @FXML
//    private void showStep1() {
//        this.step2.disappear();
//        this.step1.display();
//    }
//
//    /**
//     * 显示第二步
//     */
//    @FXML
//    private void showStep2() {
//        ShellConnect sourceInfo = this.sourceInfo.getSelectedItem();
//        ShellConnect targetInfo = this.targetInfo.getSelectedItem();
//        String sourceDatabase = this.sourceDatabase.getSelectedItem();
//        String targetDatabase = this.targetDatabase.getSelectedItem();
//        if (sourceInfo == null) {
//            this.sourceInfo.requestFocus();
//            MessageBox.warn(I18nHelper.pleaseSelectSourceConnect(), this.getWindow());
//            return;
//        }
//        if (targetInfo == null) {
//            this.targetInfo.requestFocus();
//            MessageBox.warn(I18nHelper.pleaseSelectTargetConnect(), this.getWindow());
//            return;
//        }
//        if (sourceDatabase == null) {
//            this.sourceDatabase.requestFocus();
//            MessageBox.warn(I18nHelper.pleaseSelectSourceDatabase(), this.getWindow());
//            return;
//        }
//        if (targetDatabase == null) {
//            this.targetDatabase.requestFocus();
//            MessageBox.warn(I18nHelper.pleaseSelectTargetDatabase(), this.getWindow());
//            return;
//        }
//        if (StringUtil.equalsIgnoreCase(sourceInfo.getName(), targetInfo.getName())
//                && StringUtil.equalsIgnoreCase(sourceDatabase, targetDatabase)) {
//            this.targetDatabase.requestFocus();
//            MessageBox.warn(I18nHelper.pleaseCheckDatabase(), this.getWindow());
//            return;
//        }
//        this.step1.disappear();
//        this.step3.disappear();
//        this.step2.display();
//    }
//
//    /**
//     * 显示第三步
//     */
//    @FXML
//    private void showStep3() {
//        if (this.viewList.isItemEmpty()) {
//            this.viewList.of(this.sourceClient.selectViews(this.sourceDatabase.getSelectedItem()));
//        }
//        if (this.tableList.isItemEmpty()) {
//            this.tableList.of(this.sourceClient.selectTables(this.sourceDatabase.getSelectedItem()));
//        }
//        if (this.triggerList.isItemEmpty()) {
//            this.triggerList.of(this.sourceClient.selectTriggers(this.sourceDatabase.getSelectedItem()));
//        }
//        if (this.functionList.isItemEmpty()) {
//            this.functionList.of(this.sourceClient.selectFunctions(this.sourceDatabase.getSelectedItem()));
//        }
//        if (this.procedureList.isItemEmpty()) {
//            this.procedureList.of(this.sourceClient.selectProcedures(this.sourceDatabase.getSelectedItem()));
//        }
//        if (this.sequenceList.isItemEmpty()) {
//            this.sequenceList.of(this.sourceClient.selectSequences(this.sourceDatabase.getSelectedItem()));
//        }
//        this.step2.disappear();
//        this.step4.disappear();
//        this.step3.display();
//    }
//
//    /**
//     * 显示第四步
//     */
//    @FXML
//    private void showStep4() {
//        this.step3.disappear();
//        this.step4.display();
//    }
//
//    /**
//     * 清楚数据列表
//     */
//    private void clearList() {
//        this.viewList.clearItems();
//        this.tableList.clearItems();
//        this.triggerList.clearItems();
//        this.functionList.clearItems();
//        this.sequenceList.clearItems();
//        this.procedureList.clearItems();
//    }
//
//    /**
//     * 刷新数据面板文字
//     *
//     * @param name 当前面板名称
//     */
//    private void flushPaneText(String name) {
//        if (StringUtil.equalsIgnoreCase(name, "view")) {
//            String viewTipText = "(" + this.viewList.getSelectedSize() + "/" + this.viewList.getItemSize() + ")";
//            this.viewPane.setAppendText(viewTipText);
//        } else if (StringUtil.equalsIgnoreCase(name, "table")) {
//            String tableTipText = "(" + this.tableList.getSelectedSize() + "/" + this.tableList.getItemSize() + ")";
//            this.tablePane.setAppendText(tableTipText);
//        } else if (StringUtil.equalsIgnoreCase(name, "trigger")) {
//            String triggerTipText = "(" + this.triggerList.getSelectedSize() + "/" + this.triggerList.getItemSize() + ")";
//            this.triggerPane.setAppendText(triggerTipText);
//        } else if (StringUtil.equalsIgnoreCase(name, "function")) {
//            String functionTipText = "(" + this.functionList.getSelectedSize() + "/" + this.functionList.getItemSize() + ")";
//            this.functionPane.setAppendText(functionTipText);
//        } else if (StringUtil.equalsIgnoreCase(name, "procedure")) {
//            String procedureTipText = "(" + this.procedureList.getSelectedSize() + "/" + this.procedureList.getItemSize() + ")";
//            this.procedurePane.setAppendText(procedureTipText);
//        } else if (StringUtil.equalsIgnoreCase(name, "sequence")) {
//            String sequenceTipText = "(" + this.sequenceList.getSelectedSize() + "/" + this.sequenceList.getItemSize() + ")";
//            this.sequencePane.setAppendText(sequenceTipText);
//        }
//    }
//
//    /**
//     * 取消全选表
//     */
//    @FXML
//    private void unselectAll() {
//        Tab tab = this.tableRoot.getSelectedItem();
//        DBDataTransportObjectListView listView = (DBDataTransportObjectListView) tab.getContent();
//        for (FXCheckBox item : listView.getItems()) {
//            item.setSelected(false);
//        }
//    }
//
//    /**
//     * 全选字段
//     */
//    @FXML
//    private void selectAll() {
//        Tab tab = this.tableRoot.getSelectedItem();
//        DBDataTransportObjectListView listView = (DBDataTransportObjectListView) tab.getContent();
//        for (FXCheckBox item : listView.getItems()) {
//            item.setSelected(true);
//        }
//    }
//}
//