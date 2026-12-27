package cn.oyzh.easyshell.controller.db.data;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.system.SystemUtil;
import cn.oyzh.common.thread.ThreadUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db.data.ShellDataCapabilities;
import cn.oyzh.easyshell.db.data.adapter.ShellDataAdapter;
import cn.oyzh.easyshell.db.data.ui.ShellDataDBComboBox;
import cn.oyzh.easyshell.internal.ShellBaseClient;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.db.data.handler.DBDataRunFileHandler;
import cn.oyzh.fx.plus.gui.text.area.MsgTextArea;
import cn.oyzh.fx.plus.gui.text.field.ChooseFileTextField;
import cn.oyzh.fx.plus.gui.text.field.ReadOnlyTextField;
import cn.oyzh.fx.plus.FXConst;
import cn.oyzh.fx.plus.chooser.FXChooserHelper;
import cn.oyzh.fx.plus.controls.button.FXButton;
import cn.oyzh.fx.plus.controls.button.FXCheckBox;
import cn.oyzh.fx.plus.controls.label.FXLabel;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.node.NodeGroupUtil;
import cn.oyzh.fx.plus.util.Counter;
import cn.oyzh.fx.plus.window.FXStageStyle;
import cn.oyzh.fx.plus.window.StageAttribute;
import cn.oyzh.i18n.I18nHelper;
import javafx.fxml.FXML;
import javafx.stage.WindowEvent;

import java.io.File;

/**
 * 数据运行文件业务
 * <p>
 * 关系型数据库运行SQL文件，MongoDB运行JavaScript文件，流程完全一致。
 *
 * @author oyzh
 * @since 2025-11-06
 */
@StageAttribute(
        multipliable = true,
        stageStyle = FXStageStyle.EXTENDED,
        value = FXConst.FXML_PATH + "db/data/shellDBDataRunFile.fxml"
)
/**
 * DB Data Run File 控制器。
 *
 * @author oyzh
 * @since 2026-12-01
 */
public class ShellDBDataRunFileController extends AbstractShellDBDataController {

    /**
     * 连接信息
     */
    private ShellBaseClient dbInfo;

    /**
     * 客户端
     */
    private Object dbClient;

    /**
     * 适配器
     */
    private ShellDataAdapter adapter;

    /**
     * 能力
     */
    private ShellDataCapabilities capabilities;

    /**
     * 运行文件按钮
     */
    @FXML
    private FXButton runFileBtn;

    /**
     * 结束运行文件按钮
     */
    @FXML
    private FXButton stopFileBtn;

    /**
     * 执行状态
     */
    @FXML
    private FXLabel execStatus;

    /**
     * 执行消息
     */
    @FXML
    private MsgTextArea execMsg;

    /**
     * 连接
     */
    @FXML
    private ReadOnlyTextField connect;

    /**
     * 数据库
     */
    @FXML
    private ShellDataDBComboBox database;

    /**
     * 遇到错误时继续
     */
    @FXML
    private FXCheckBox continueWithErrors;

    /**
     * 文件
     */
    @FXML
    private ChooseFileTextField file;

    /**
     * 操作任务
     */
    private Thread execTask;

    /**
     * 计数器
     */
    private final Counter counter = new Counter();

    /**
     * 文件处理器
     */
    private DBDataRunFileHandler<?> fileHandler;

    /**
     * 检查文件
     *
     * @return 结果
     */
    private boolean checkFile() {
        File sqlFile = this.file.getFile();
        if (sqlFile == null) {
            MessageBox.warn(I18nHelper.pleaseSelectFile(), this.getWindow());
            return false;
        }
        return true;
    }

    /**
     * 运行文件
     */
    @FXML
    private void runFile() {
        // 检查文件
        if (!this.checkFile()) {
            return;
        }
        // 检查数据库
        String database = this.database.getSelectedItem();
        if (StringUtil.isBlank(database)) {
            MessageBox.warn(I18nHelper.pleaseSelectDatabase(), this.getWindow());
            return;
        }
        // 重置参数
        this.counter.reset();
        // 开始处理
        this.execMsg.clear();
        // 生成处理器
        if (this.fileHandler == null) {
            this.fileHandler = (DBDataRunFileHandler<?>) this.adapter.createRunFileHandler(this.dbClient, database);
            this.fileHandler.setMessageHandler(str -> this.execMsg.appendLine(str));
            this.fileHandler.setProcessedHandler(count -> {
                this.counter.incr(count.intValue());
                this.updateStatus(I18nHelper.execInProgress());
            });
        } else {
            this.fileHandler.interrupt(false);
        }
        // 设置参数
        this.fileHandler.file(this.file.getFile())
                .setContinueWithErrors(this.continueWithErrors.isSelected());
        NodeGroupUtil.disable(this.stage, "exec");
        this.stage.appendTitle(ShellI18nHelper.phaseExecProcessing());
        // 执行
        this.execTask = ThreadUtil.start(() -> {
            try {
                this.stopFileBtn.enable();
                // 更新状态
                this.updateStatus(I18nHelper.execStarting());
                // 执行
                this.fileHandler.doAction();
                // 更新状态
                this.updateStatus(I18nHelper.execFinished());
            } catch (Exception e) {
                if (e.getClass().isAssignableFrom(InterruptedException.class)) {
                    this.updateStatus(I18nHelper.operationCancel());
                    MessageBox.okToast(I18nHelper.operationCancel(), this.getWindow());
                } else {
                    JulLog.error("Exception caught", e);
                    this.updateStatus(I18nHelper.operationFail());
                    MessageBox.warn(I18nHelper.operationFail(), this.getWindow());
                }
            } finally {
                // 结束处理
                NodeGroupUtil.enable(this.stage, "exec");
                this.stopFileBtn.disable();
                this.stage.restoreTitle();
                SystemUtil.gcLater();
            }
        });
    }

    /**
     * 结束运行
     */
    @FXML
    private void stopFile() {
        ThreadUtil.interrupt(this.execTask);
        this.execTask = null;
        if (this.fileHandler != null) {
            this.fileHandler.interrupt();
        }
    }

    @Override
    public void onWindowShown(WindowEvent event) {
        super.onWindowShown(event);
        this.dbClient = this.getProp("dbClient");
        this.adapter = this.adapterOf(this.dbClient);
        this.capabilities = this.adapter.capabilities();
        if (this.dbClient instanceof ShellBaseClient baseClient) {
            this.dbInfo = baseClient;
        }
        String scope = this.getProp("dbName");
        this.database.init(this.adapter, this.dbClient, scope);
        if (this.dbInfo != null && this.dbInfo.getShellConnect() != null) {
            this.connect.setText(this.dbInfo.getShellConnect().getName());
        }
        // 文件过滤器按能力决定
        boolean script = StringUtil.equalsIgnoreCase(this.capabilities.runFileExtension(), "js");
        this.file.setFilter(script ? FXChooserHelper.jsExtensionFilter() : FXChooserHelper.sqlExtensionFilter());
        // 按钮文案按能力决定
        this.runFileBtn.setText(this.getViewTitle());
        this.runFileBtn.setTipText(this.getViewTitle());
        this.stage.hideOnEscape();
    }

    @Override
    public void onWindowHidden(WindowEvent event) {
        super.onWindowHidden(event);
        this.stopFile();
    }

    /**
     * 更新状态
     *
     * @param extraMsg 额外信息
     */
    private void updateStatus(String extraMsg) {
        if (extraMsg != null) {
            this.counter.setExtraMsg(extraMsg);
        }
        this.execStatus.text(this.counter.unknownFormat());
    }

    @Override
    public String getViewTitle() {
        return ShellI18nHelper.shellDbRunFile();
    }
}
