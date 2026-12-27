package cn.oyzh.easyshell.controller.db.data;

import cn.oyzh.common.date.DateUtil;
import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.system.SystemUtil;
import cn.oyzh.common.thread.ThreadUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.driver.ShellProtocolDriverGuard;
import cn.oyzh.easyshell.db.data.ShellDataCapabilities;
import cn.oyzh.easyshell.db.data.adapter.ShellDataAdapter;
import cn.oyzh.easyshell.db.data.dto.ShellDataImportFile;
import cn.oyzh.easyshell.db.data.dto.ShellDataImportOptions;
import cn.oyzh.easyshell.db.data.ui.ShellDataDBComboBox;
import cn.oyzh.easyshell.db.data.ui.ShellDataImportFileTableView;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.db.data.handler.DataImportHandler;
import cn.oyzh.fx.db.data.ui.DBDataDateTextFiled;
import cn.oyzh.fx.db.data.ui.DBDataFieldSeparatorComboBox;
import cn.oyzh.fx.db.data.ui.DBDataRecordLabelComboBox;
import cn.oyzh.fx.db.data.ui.DBDataRecordSeparatorComboBox;
import cn.oyzh.fx.db.data.ui.DBDataTxtIdentifierComboBox;
import cn.oyzh.fx.plus.gui.text.area.MsgTextArea;
import cn.oyzh.fx.plus.gui.text.field.NumberTextField;
import cn.oyzh.fx.plus.FXConst;
import cn.oyzh.fx.plus.chooser.FXChooserHelper;
import cn.oyzh.fx.plus.chooser.FileExtensionFilter;
import cn.oyzh.fx.plus.controls.box.FXVBox;
import cn.oyzh.fx.plus.controls.button.FXButton;
import cn.oyzh.fx.plus.controls.button.FXCheckBox;
import cn.oyzh.fx.plus.controls.label.FXLabel;
import cn.oyzh.fx.plus.controls.toggle.FXToggleGroup;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.node.NodeGroupUtil;
import cn.oyzh.fx.plus.util.Counter;
import cn.oyzh.fx.plus.window.FXStageStyle;
import cn.oyzh.fx.plus.window.StageAttribute;
import cn.oyzh.i18n.I18nHelper;
import cn.oyzh.i18n.I18nResourceBundle;
import javafx.collections.ListChangeListener;
import javafx.fxml.FXML;
import javafx.scene.control.RadioButton;
import javafx.scene.control.Toggle;
import javafx.stage.WindowEvent;

import java.io.File;
import java.util.Date;

/**
 * 数据导入业务
 *
 * @author oyzh
 * @since 2025-11-06
 */
@StageAttribute(
        multipliable = true,
        stageStyle = FXStageStyle.EXTENDED,
        value = FXConst.FXML_PATH + "db/data/shellDBDataImport.fxml"
)
/**
 * DB Data Import 控制器。
 *
 * @author oyzh
 * @since 2026-12-01
 */
public class ShellDBDataImportController extends AbstractShellDBDataController {

    /**
     * 第一步
     */
    @FXML
    private FXVBox step1;

    /**
     * 第二步
     */
    @FXML
    private FXVBox step2;

    /**
     * 第三步
     */
    @FXML
    private FXVBox step3;

    /**
     * 第四步
     */
    @FXML
    private FXVBox step4;

    /**
     * 第五步
     */
    @FXML
    private FXVBox step5;

    /**
     * 导入表组件
     */
    @FXML
    private ShellDataImportFileTableView importFileTableView;

    /**
     * 文件类型
     */
    @FXML
    private FXToggleGroup fileType;

    /**
     * 结束导入按钮
     */
    @FXML
    private FXButton stopImportBtn;

    /**
     * 导入状态
     */
    @FXML
    private FXLabel importStatus;

    /**
     * 导入消息
     */
    @FXML
    private MsgTextArea importMsg;

    /**
     * 行标签
     */
    @FXML
    private DBDataRecordLabelComboBox recordLabel;

    /**
     * 标签属性作为表字段
     */
    @FXML
    private FXCheckBox attrToColumn;

    /**
     * 遇到错误时继续
     */
    @FXML
    private FXCheckBox continueWithErrors;

    /**
     * 字段索引
     */
    @FXML
    private NumberTextField columnIndex;

    /**
     * 数据起始索引
     */
    @FXML
    private NumberTextField dataStartIndex;

    /**
     * 日期预览
     */
    @FXML
    private FXLabel datePreview;

    /**
     * 日期格式
     */
    @FXML
    private DBDataDateTextFiled dateFormat;

    /**
     * 记录分隔符
     */
    @FXML
    private DBDataRecordSeparatorComboBox recordSeparator;

    /**
     * 字段分割符
     */
    @FXML
    private DBDataFieldSeparatorComboBox fieldSeparator;

    /**
     * 文本识别符
     */
    @FXML
    private DBDataTxtIdentifierComboBox txtIdentifier;

    /**
     * 导入模式
     */
    @FXML
    private FXToggleGroup importMode;

    /**
     * 数据库
     */
    @FXML
    private ShellDataDBComboBox database;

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
     * 导入操作任务
     */
    private Thread execTask;

    /**
     * 计数器
     */
    private final Counter counter = new Counter();

    /**
     * 导入处理器
     */
    private DataImportHandler importHandler;

    /**
     * 作用域名称
     * <p>
     * 库型数据库为库名，模式型数据库为模式名，PostgreSQL 为「库.模式」组合。
     */
    private String scope;

    /**
     * 执行导入
     */
    @FXML
    private void doImport() {
        // Excel 导入前校验 POI 运行库：未装驱动时打开安装页并拦下本次导入
        if (StringUtil.equalsAnyIgnoreCase(this.fileType.selectedUserData(), "xls", "xlsx")
                && !ShellProtocolDriverGuard.verifyBeforeExcel()) {
            return;
        }
        // 重置参数
        this.counter.reset();
        // 开始处理
        this.importMsg.clear();
        // 生成导入处理器
        if (this.importHandler == null) {
            this.importHandler = this.adapter.createImportHandler(this.dbClient, this.scope);
            this.importHandler.setMessageHandler(str -> this.importMsg.appendLine(str));
            this.importHandler.setProcessedHandler(count -> {
                this.counter.incr(count.intValue());
                this.updateStatus(I18nHelper.importInProgress());
            });
        } else {
            this.importHandler.interrupt(false);
        }
        // 导入参数
        ShellDataImportOptions options = new ShellDataImportOptions();
        options.setFileType(this.fileType.selectedUserData());
        options.setFieldSeparator(this.fieldSeparator.value());
        options.setRecordSeparator(this.recordSeparator.value());
        options.setTxtIdentifier(this.txtIdentifier.getSelectedItem());
        options.setDateFormat(this.dateFormat.getTextTrim());
        options.setAttrToColumn(this.attrToColumn.isSelected());
        options.setContinueWithErrors(this.continueWithErrors.isSelected());
        options.setImportMode(this.importMode.selectedUserData());
        options.setColumnIndex(this.columnIndex.getIntValue() - 1);
        options.setDataRowStarts(this.dataStartIndex.getIntValue());
        options.setRecordLabel(this.recordLabel.isRoot() ? null : this.recordLabel.getSelectedItem());
        this.adapter.applyImportHandler(this.importHandler, this.importFileTableView.getItems(), options);
        NodeGroupUtil.disable(this.stage, "exec");
        this.stage.appendTitle(ShellI18nHelper.phaseImportInProgress());
        // 执行导入
        this.execTask = ThreadUtil.start(() -> {
            try {
                this.stopImportBtn.enable();
                // 更新状态
                this.updateStatus(I18nHelper.importStarting());
                // 执行导入
                this.importHandler.doAction();
                // 更新状态
                this.updateStatus(I18nHelper.importFinished());
            } catch (Exception ex) {
                if (ex.getClass().isAssignableFrom(InterruptedException.class)) {
                    this.updateStatus(I18nHelper.operationCancel());
                    MessageBox.okToast(I18nHelper.operationCancel(), this.getWindow());
                } else {
                    JulLog.error("Exception caught", ex);
                    this.updateStatus(I18nHelper.operationFail());
                    MessageBox.exception(ex, this.getWindow());
                }
            } finally {
                // 结束处理
                NodeGroupUtil.enable(this.stage, "exec");
                this.stopImportBtn.disable();
                this.stage.restoreTitle();
                SystemUtil.gcLater();
            }
        });
    }

    /**
     * 结束导入
     */
    @FXML
    private void stopImport() {
        ThreadUtil.interrupt(this.execTask);
        this.execTask = null;
        if (this.importHandler != null) {
            this.importHandler.interrupt();
        }
    }

    /**
     * 刷新日期预览
     */
    private void flushDatePreview() {
        try {
            String format = this.dateFormat.getTextTrim();
            this.datePreview.setText(ShellI18nHelper.currentTime(DateUtil.format(new Date(), format)));
        } catch (Exception ex) {
            this.datePreview.setText(I18nHelper.invalidFormat());
        }
    }

    @Override
    protected void bindListeners() {
        super.bindListeners();
        this.dateFormat.textProperty().addListener((observable, oldValue, newValue) -> this.flushDatePreview());
        this.database.selectedItemChanged((observable, oldValue, newValue) -> {
            this.scope = newValue;
            this.importFileTableView.clearItems();
            this.initFileTable();
        });
        // 初始化文件列表
        this.importFileTableView.itemList().addListener((ListChangeListener<ShellDataImportFile>) c -> {
            while (c.next() && (c.wasAdded() || c.wasReplaced())) {
                this.initFileTable();
            }
        });
        this.initFileTable();
    }

    /**
     * 初始化文件表格
     */
    private void initFileTable() {
        for (ShellDataImportFile index : this.importFileTableView.itemList()) {
            index.setAdapter(this.adapter);
            index.setClient(this.dbClient);
            index.setScope(this.scope);
        }
    }

    @Override
    public void onWindowShown(WindowEvent event) {
        this.scope = this.getProp("dbName");
        this.dbClient = this.getProp("dbClient");
        this.adapter = this.adapterOf(this.dbClient);
        this.capabilities = this.adapter.capabilities();
        this.initFileTypes();
        // 目标名称列文案按能力决定，关系型为表名、MongoDB为集合名
        if (this.importFileTableView.getColumns().size() > 1) {
            this.importFileTableView.getColumns().get(1)
                    .setText(I18nResourceBundle.i18nString(this.capabilities.objectLabelKey()));
        }
        if (StringUtil.isNotBlank(this.scope)) {
            this.database.addItem(this.scope);
            this.database.selectFirst();
            this.database.disable();
        } else {
            // 未指定作用域时预选默认作用域，导入文件可直接落到该作用域
            this.database.init(this.adapter, this.dbClient, this.adapter.defaultScope(this.dbClient));
            this.database.enable();
            // 方言未给出默认作用域时回退到首个候选项，避免目标列表为空
            if (StringUtil.isBlank(this.database.getSelectedItem()) && !this.database.getItems().isEmpty()) {
                this.database.selectFirst();
            }
            String scope = this.database.getSelectedItem();
            if (StringUtil.isBlank(this.scope) && StringUtil.isNotBlank(scope)) {
                this.scope = scope;
                this.initFileTable();
            }
        }
        this.stage.hideOnEscape();
        super.onWindowShown(event);
    }

    @Override
    public void onWindowHidden(WindowEvent event) {
        this.stopImport();
    }

    /**
     * 按能力初始化文件类型单选按钮
     */
    private void initFileTypes() {
        RadioButton first = null;
        for (Toggle toggle : this.fileType.getToggles()) {
            if (!(toggle instanceof RadioButton button)) {
                continue;
            }
            String type = button.getUserData() == null ? null : button.getUserData().toString();
            boolean support = type != null && this.capabilities.supportImportFormat(type);
            button.setVisible(support);
            button.setManaged(support);
            if (support && first == null) {
                first = button;
            }
        }
        if (first != null) {
            this.fileType.selectToggle(first);
        }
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
        this.importStatus.text(this.counter.unknownFormat());
    }

    @Override
    public String getViewTitle() {
        return I18nHelper.importTitle();
    }

    /**
     * 显示第一步
     */
    @FXML
    private void showStep1() {
        this.importFileTableView.clearItems();
        this.step2.disappear();
        this.step1.display();
    }

    /**
     * 显示第二步
     */
    @FXML
    private void showStep2() {
        RadioButton button = this.fileType.selectedToggle();
        if (button == null) {
            MessageBox.warn(I18nHelper.pleaseSelectType(), this.getWindow());
            return;
        }
        this.step1.disappear();
        this.step3.disappear();
        this.step2.display();
    }

    /**
     * 显示第三步
     */
    @FXML
    private void showStep3() {
        if (this.importFileTableView.isItemEmpty()) {
            MessageBox.warn(I18nHelper.pleaseSelectFile(), this.getWindow());
            return;
        }
        // 文件类型
        String type = this.fileType.selectedUserData();
        // 显示对应组件
        if (StringUtil.equalsIgnoreCase(type, "json")) {
            NodeGroupUtil.display(this.getStage(), "recordLabel");
            NodeGroupUtil.disappear(this.getStage(), "attrToColumn");
            NodeGroupUtil.disappear(this.getStage(), "txtIdentifier");
            NodeGroupUtil.disappear(this.getStage(), "fieldSeparator");
            NodeGroupUtil.disappear(this.getStage(), "recordSeparator");
            NodeGroupUtil.disappear(this.getStage(), "columnIndex");
            NodeGroupUtil.disappear(this.getStage(), "dataStartIndex");
        } else if (StringUtil.equalsIgnoreCase(type, "txt")) {
            NodeGroupUtil.display(this.getStage(), "txtIdentifier");
            NodeGroupUtil.display(this.getStage(), "fieldSeparator");
            NodeGroupUtil.display(this.getStage(), "recordSeparator");
            NodeGroupUtil.display(this.getStage(), "columnIndex");
            NodeGroupUtil.display(this.getStage(), "dataStartIndex");
            NodeGroupUtil.disappear(this.getStage(), "recordLabel");
            NodeGroupUtil.disappear(this.getStage(), "attrToColumn");
        } else if (StringUtil.equalsIgnoreCase(type, "csv")) {
            NodeGroupUtil.display(this.getStage(), "txtIdentifier");
            NodeGroupUtil.display(this.getStage(), "recordSeparator");
            NodeGroupUtil.display(this.getStage(), "columnIndex");
            NodeGroupUtil.display(this.getStage(), "dataStartIndex");
            NodeGroupUtil.disappear(this.getStage(), "fieldSeparator");
            NodeGroupUtil.disappear(this.getStage(), "recordLabel");
            NodeGroupUtil.disappear(this.getStage(), "attrToColumn");
        } else if (StringUtil.equalsIgnoreCase(type, "xml")) {
            NodeGroupUtil.display(this.getStage(), "attrToColumn");
            NodeGroupUtil.display(this.getStage(), "recordLabel");
            NodeGroupUtil.disappear(this.getStage(), "txtIdentifier");
            NodeGroupUtil.disappear(this.getStage(), "recordSeparator");
            NodeGroupUtil.disappear(this.getStage(), "columnIndex");
            NodeGroupUtil.disappear(this.getStage(), "dataStartIndex");
            NodeGroupUtil.disappear(this.getStage(), "fieldSeparator");
        } else if (StringUtil.equalsIgnoreCase(type, "excel")) {
            NodeGroupUtil.display(this.getStage(), "columnIndex");
            NodeGroupUtil.display(this.getStage(), "dataStartIndex");
            NodeGroupUtil.disappear(this.getStage(), "attrToColumn");
            NodeGroupUtil.disappear(this.getStage(), "recordLabel");
            NodeGroupUtil.disappear(this.getStage(), "txtIdentifier");
            NodeGroupUtil.disappear(this.getStage(), "recordSeparator");
            NodeGroupUtil.disappear(this.getStage(), "fieldSeparator");
        }
        this.flushDatePreview();
        this.step2.disappear();
        this.step4.disappear();
        this.step3.display();
    }

    /**
     * 显示第四步
     */
    @FXML
    private void showStep4() {
        this.step3.disappear();
        this.step5.disappear();
        this.step4.display();
        this.importMsg.clear();
    }

    /**
     * 显示第五步
     */
    @FXML
    private void showStep5() {
        this.step4.disappear();
        this.step5.display();
    }

    /**
     * 添加文件
     */
    @FXML
    private void addFile() {
        String fileType = this.fileType.selectedUserData();
        FileExtensionFilter filter = FXChooserHelper.extensionFilter(fileType);
        File file = FXChooserHelper.choose(I18nHelper.pleaseSelectFile(), filter, this.getWindow());
        if (file != null) {
            ShellDataImportFile importFile = this.adapter.createImportFile(this.dbClient, this.scope);
            importFile.setFile(file);
            this.importFileTableView.addItem(importFile);
        }
    }

    /**
     * 删除文件
     */
    @FXML
    private void deleteFile() {
        this.importFileTableView.removeSelectedItem();
    }
}
