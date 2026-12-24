// 已停用：本页面已由统一页面 cn.oyzh.easyshell.controller.db.data 下的同名控制器取代，
// 原实现整体保留为注释，仅作历史参考，不再参与编译。
//package cn.oyzh.easyshell.controller.h2.data;
//
//import cn.oyzh.common.file.FileUtil;
//import cn.oyzh.common.system.SystemUtil;
//import cn.oyzh.common.thread.ThreadUtil;
//import cn.oyzh.common.util.StringUtil;
//import cn.oyzh.easyshell.data.h2.handler.ShellH2DataDumpHandler;
//import cn.oyzh.easyshell.domain.ShellConnect;
//import cn.oyzh.easyshell.h2.ShellH2Client;
//import cn.oyzh.fx.db.data.handler.DBDataDumpHandler;
//import cn.oyzh.fx.db.data.ui.DBDataDumpTypeComboBox;
//import cn.oyzh.fx.plus.area.text.gui.MsgTextArea;
//import cn.oyzh.fx.plus.field.text.gui.ReadOnlyTextField;
//import cn.oyzh.fx.plus.FXConst;
//import cn.oyzh.fx.plus.chooser.FXChooserHelper;
//import cn.oyzh.fx.plus.chooser.FXChooserHelper;
//import cn.oyzh.fx.plus.chooser.FileExtensionFilter;
//import cn.oyzh.fx.plus.controller.StageController;
//import cn.oyzh.fx.plus.controls.box.FXVBox;
//import cn.oyzh.fx.plus.controls.button.FXButton;
//import cn.oyzh.fx.plus.controls.button.FXCheckBox;
//import cn.oyzh.fx.plus.controls.label.FXLabel;
//import cn.oyzh.fx.plus.information.MessageBox;
//import cn.oyzh.fx.plus.node.NodeGroupUtil;
//import cn.oyzh.fx.plus.util.Counter;
//import cn.oyzh.fx.plus.window.FXStageStyle;
//import cn.oyzh.fx.plus.window.StageAdapter;
//import cn.oyzh.fx.plus.window.StageAttribute;
//import cn.oyzh.easyshell.util.ShellI18nHelper;
//import cn.oyzh.i18n.I18nHelper;
//import cn.oyzh.i18n.I18nResourceBundle;
//import javafx.fxml.FXML;
//import javafx.stage.WindowEvent;
//
//import java.io.File;
//import java.io.IOException;
//import java.util.List;
//
///**
// * H2 数据转储业务
// *
// * @author oyzh
// * @since 2026-11-02
// */
//@StageAttribute(
//        multipliable = true,
//        stageStyle = FXStageStyle.EXTENDED,
//        value = FXConst.FXML_PATH + "h2/data/shellH2DataDump.fxml"
//)
//public class ShellH2DataDumpController extends StageController {
//
//    /**
//     * 连接信息
//     */
//    private ShellConnect dbInfo;
//
//    /**
//     * db客户端
//     */
//    private ShellH2Client dbClient;
//
//    /**
//     * 1 库
//     * 2 表
//     */
//    private int dumpType;
//
//    /**
//     * 结束转储按钮
//     */
//    @FXML
//    private FXButton stopDumpBtn;
//
//    /**
//     * 转储状态
//     */
//    @FXML
//    private FXLabel dumpStatus;
//
//    /**
//     * 转储消息
//     */
//    @FXML
//    private MsgTextArea dumpMsg;
//
//    /**
//     * 连接
//     */
//    @FXML
//    private ReadOnlyTextField connect;
//
//    /**
//     * 数据库
//     */
//    @FXML
//    private ReadOnlyTextField database;
//
//    /**
//     * 表组件
//     */
//    @FXML
//    private FXVBox tableBox;
//
//    /**
//     * 表
//     */
//    @FXML
//    private ReadOnlyTextField table;
//
//    /**
//     * 数据类型
//     */
//    @FXML
//    private DBDataDumpTypeComboBox dataType;
//
//    /**
//     * 遇到错误时继续
//     */
//    @FXML
//    private FXCheckBox continueWithErrors;
//
//    /**
//     * 转储操作任务
//     */
//    private Thread execTask;
//
//    /**
//     * 计数器
//     */
//    private final Counter counter = new Counter();
//
//    /**
//     * 转储文件
//     */
//    private File dumpFile;
//
//    /**
//     * 转储处理器
//     */
//    private DBDataDumpHandler dumpHandler;
//
//    /**
//     * 检查转储文件
//     *
//     * @return 结果
//     */
//    private boolean checkDumpFile() {
//        if (this.dumpFile == null || !this.dumpFile.exists()) {
//            String name = "";
//            if (this.dumpType == 1) {
//                name = this.database.getText();
//            } else if (this.dumpType == 2) {
//                name = this.table.getText();
//            }
//            if (this.dataType.isFull()) {
//                name += "_full";
//            } else {
//                name += "_structure";
//            }
//            FileExtensionFilter filter = FXChooserHelper.sqlExtensionFilter();
//            this.dumpFile = FXChooserHelper.save(I18nHelper.saveFile(), name, List.of(filter), this.stage.stage());
//            if (this.dumpFile != null) {
//                FileUtil.touch(this.dumpFile);
//            }
//        }
//        return this.dumpFile != null;
//    }
//
//    /**
//     * 执行转储
//     *
//     * @throws IOException 异常
//     */
//    @FXML
//    private void doDump() throws IOException {
//        // 检查转储文件
//        if (!this.checkDumpFile()) {
//            return;
//        }
//        // 重置参数
//        this.counter.reset();
//        // 开始处理
//        this.dumpMsg.clear();
//        // 生成转储处理器
//        if (this.dumpHandler == null) {
//            this.dumpHandler = new ShellH2DataDumpHandler(this.dbClient, this.database.getText());
//            this.dumpHandler.setQueryLimit(10_000)
//                    .setMessageHandler(str -> this.dumpMsg.appendLine(str))
//                    .setProcessedHandler(count -> {
//                        this.counter.incr(count);
//                        this.updateStatus(I18nHelper.dumpInProgress());
//                    });
//        } else {
//            this.dumpHandler.interrupt(false);
//        }
//        // 设置参数
//        this.dumpHandler.dumpFile(this.dumpFile)
//                .setTableName(this.table.getText())
//                .setDumpType((byte) this.dumpType)
//                .setDataType((byte) this.dataType.getSelectedIndex());
//        this.dumpHandler.setContinueWithErrors(this.continueWithErrors.isSelected());
//        NodeGroupUtil.disable(this.stage, "exec");
//        this.stage.appendTitle(ShellI18nHelper.phaseDumpProcessing());
//        // 执行转储
//        this.execTask = ThreadUtil.start(() -> {
//            try {
//                this.stopDumpBtn.enable();
//                // 更新状态
//                this.updateStatus(I18nHelper.dumpStarting());
//                // 执行转储
//                this.dumpHandler.doAction();
//                // 更新状态
//                this.updateStatus(I18nHelper.dumpFinished());
//            } catch (Exception e) {
//                if (e instanceof InterruptedException) {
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
//                this.stopDumpBtn.disable();
//                this.stage.restoreTitle();
//                SystemUtil.gcLater();
//            }
//        });
//    }
//
//    /**
//     * 结束转储
//     */
//    @FXML
//    private void stopDump() {
//        ThreadUtil.interrupt(this.execTask);
//        this.execTask = null;
//        if (this.dumpHandler != null) {
//            this.dumpHandler.interrupt();
//        }
//    }
//
//    @Override
//    public void onWindowShown(WindowEvent event) {
//        super.onWindowShown(event);
//        this.dbClient = this.getProp("dbClient");
//        this.dumpType = this.hasProp("dumpType") ? this.getProp("dumpType") : 0;
//        if (this.dumpType == 0) {
//            this.dumpType = StringUtil.isBlank(this.getProp("tableName")) ? 1 : 2;
//        }
//        this.dbInfo = this.dbClient.getShellConnect();
//        String dbName = this.getProp("dbName");
//        String tableName = this.getProp("tableName");
//        this.database.setText(StringUtil.blankToDefault(dbName, this.dbClient.schema()));
//        this.connect.setText(this.dbInfo.getName());
//        if (this.dumpType == 2) {
//            this.table.setText(tableName);
//            this.tableBox.display();
//        }
//        if (this.hasProp("dataType")) {
//            this.dataType.select(this.<Integer>getProp("dataType"));
//        }
//        this.stage.hideOnEscape();
//    }
//
//    @Override
//    public void onWindowHidden(WindowEvent event) {
//        super.onWindowHidden(event);
//        this.stopDump();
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
//        this.dumpStatus.text(this.counter.unknownFormat());
//    }
//
//    @Override
//    public String getViewTitle() {
//        return I18nResourceBundle.i18nString("base.title.dump");
//    }
//
//    @Override
//    public void onStageInitialize(StageAdapter stage) {
//        super.onStageInitialize(stage);
//        this.tableBox.managedBindVisible();
//    }
//
//    @Override
//    protected void bindListeners() {
//        super.bindListeners();
//        this.dataType.selectedItemChanged((observableValue, oldValue, newValue) -> this.dumpFile = null);
//    }
//}
//
