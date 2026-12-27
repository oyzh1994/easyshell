package cn.oyzh.easyshell.controller.db.data;

import cn.oyzh.common.date.DateUtil;
import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.system.SystemUtil;
import cn.oyzh.common.thread.ThreadUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.driver.ShellProtocolDriverGuard;
import cn.oyzh.easyshell.data.db.dto.ShellDBDataExportTable;
import cn.oyzh.easyshell.db.data.ShellDataCapabilities;
import cn.oyzh.easyshell.db.data.adapter.ShellDataAdapter;
import cn.oyzh.easyshell.db.data.dto.ShellDataExportOptions;
import cn.oyzh.easyshell.db.data.dto.ShellDataExportTable;
import cn.oyzh.easyshell.db.data.ui.ShellDataDBComboBox;
import cn.oyzh.easyshell.db.data.ui.ShellDataExportColumnListView;
import cn.oyzh.easyshell.db.data.ui.ShellDataExportTableTableView;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.db.data.handler.DataExportHandler;
import cn.oyzh.fx.db.data.handler.DBDataExportHandler;
import cn.oyzh.fx.db.data.ui.DBDataDateTextFiled;
import cn.oyzh.fx.db.data.ui.DBDataFieldSeparatorComboBox;
import cn.oyzh.fx.db.data.ui.DBDataRecordSeparatorComboBox;
import cn.oyzh.fx.db.data.ui.DBDataTxtIdentifierComboBox;
import cn.oyzh.fx.db.ui.DBNameComboBox;
import cn.oyzh.fx.plus.gui.text.area.MsgTextArea;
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
import cn.oyzh.fx.plus.util.FXUtil;
import cn.oyzh.fx.plus.window.FXStageStyle;
import cn.oyzh.fx.plus.window.StageAttribute;
import cn.oyzh.fx.plus.window.StageManager;
import cn.oyzh.i18n.I18nHelper;
import javafx.fxml.FXML;
import javafx.scene.control.RadioButton;
import javafx.scene.control.Toggle;
import javafx.stage.WindowEvent;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

import cn.oyzh.fx.db.DBName;

/**
 * 数据导出业务
 *
 * @author oyzh
 * @since 2025-11-06
 */
@StageAttribute(
        multipliable = true,
        stageStyle = FXStageStyle.EXTENDED,
        value = FXConst.FXML_PATH + "db/data/shellDBDataExport.fxml"
)
/**
 * DB Data Export 控制器。
 *
 * @author oyzh
 * @since 2026-12-01
 */
public class ShellDBDataExportController extends AbstractShellDBDataController {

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
     * 数据库
     */
    @FXML
    private ShellDataDBComboBox database;

    /**
     * 导出表下拉框
     */
    @FXML
    private DBNameComboBox tableCombobox;

    /**
     * 导出表字段列表
     */
    @FXML
    private ShellDataExportColumnListView tableColumns;

    /**
     * 导出表组件
     */
    @FXML
    private ShellDataExportTableTableView exportTableView;

    /**
     * 文件类型
     */
    @FXML
    private FXToggleGroup fileType;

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
     * 包含列标题
     */
    @FXML
    private FXCheckBox includeFields;

    /**
     * 字段作为属性
     */
    @FXML
    private FXCheckBox fieldToAttr;

    /**
     * 早期版本
     */
    @FXML
    private FXCheckBox earlyVersion;

    /**
     * 遇到错误时继续
     */
    @FXML
    private FXCheckBox continueWithError;

    /**
     * 结束导出按钮
     */
    @FXML
    private FXButton stopExportBtn;

    /**
     * 导出状态
     */
    @FXML
    private FXLabel exportStatus;

    /**
     * 导出消息
     */
    @FXML
    private MsgTextArea exportMsg;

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
     * 导出操作任务
     */
    private Thread execTask;

    /**
     * 计数器
     */
    private final Counter counter = new Counter();

    /**
     * 导出处理器
     */
    private DataExportHandler exportHandler;

    /**
     * 作用域名称
     * <p>
     * 库型数据库为库名，模式型数据库为模式名，PostgreSQL 为「库.模式」组合。
     */
    private String scope;

    /**
     * 表
     */
    private String tableName;

    /**
     * 是否按视图对象导出。
     * <p>
     * 从视图节点进入时只列视图并预选当前视图；表节点与其它入口保持原有表列表行为。
     */
    private boolean viewObjects;

    /**
     * 0: 正常导出
     * 1: 查询导出
     */
    private int exportMode = 0;

    /**
     * 导出表
     */
    private ShellDataExportTable exportTable;

    /**
     * 执行导出
     */
    @FXML
    private void doExport() {
        // Excel 导出前校验 POI 运行库：未装驱动时打开安装页并拦下本次导出
        if (StringUtil.equalsAnyIgnoreCase(this.fileType.selectedUserData(), "xls", "xlsx")
                && !ShellProtocolDriverGuard.verifyBeforeExcel()) {
            return;
        }
        // 重置参数
        this.counter.reset();
        // 开始处理
        this.exportMsg.clear();
        // 生成导出处理器
        if (this.exportHandler == null) {
            this.exportHandler = this.adapter.createExportHandler(this.dbClient, this.scope);
            this.exportHandler.setMessageHandler(str -> this.exportMsg.appendLine(str));
            this.exportHandler.setProcessedHandler(count -> {
                this.counter.incr(count.intValue());
                this.updateStatus(I18nHelper.exportInProgress());
            });
        } else {
            this.exportHandler.interrupt(false);
        }
        // 根据不同类型设置不同分页策略
        if (this.exportHandler instanceof DBDataExportHandler handler && !handler.isExcelType()) {
            handler.setQueryLimit(10_000);
        }
        // 导出参数
        ShellDataExportOptions options = new ShellDataExportOptions();
        options.setFileType(this.fileType.selectedUserData());
        options.setDateFormat(this.dateFormat.getTextTrim());
        options.setFieldToAttr(this.fieldToAttr.isSelected());
        options.setEarlyVersion(this.earlyVersion.isSelected());
        options.setFieldSeparator(this.fieldSeparator.value());
        options.setRecordSeparator(this.recordSeparator.value());
        options.setIncludeTitle(this.includeFields.isSelected());
        options.setTxtIdentifier(this.txtIdentifier.getSelectedItem());
        options.setContinueWithError(this.continueWithError.isSelected());
        this.adapter.applyExportHandler(this.exportHandler, this.exportTableView.getSelectedTables(), options);
        NodeGroupUtil.disable(this.stage, "exec");
        this.stage.appendTitle(ShellI18nHelper.phaseExportInProgress());
        // 执行导出
        this.execTask = ThreadUtil.start(() -> {
            try {
                this.stopExportBtn.enable();
                // 更新状态
                this.updateStatus(I18nHelper.exportStarting());
                // 执行导出
                this.exportHandler.doAction();
                // 更新状态
                this.updateStatus(I18nHelper.exportFinished());
            } catch (Exception ex) {
                if (ex.getClass().isAssignableFrom(InterruptedException.class)) {
                    this.updateStatus(I18nHelper.operationCancel());
                    MessageBox.okToast(I18nHelper.operationCancel(), this.getWindow());
                } else {
                    JulLog.error("Exception caught", ex);
                    this.updateStatus(I18nHelper.operationFail());
                    MessageBox.warn(I18nHelper.operationFail(), this.getWindow());
                }
            } finally {
                // 结束处理
                NodeGroupUtil.enable(this.stage, "exec");
                this.stopExportBtn.disable();
                this.stage.restoreTitle();
                SystemUtil.gcLater();
            }
        });
    }

    /**
     * 结束导出
     */
    @FXML
    private void stopExport() {
        ThreadUtil.interrupt(this.execTask);
        this.execTask = null;
        if (this.exportHandler != null) {
            this.exportHandler.interrupt();
        }
    }

    @Override
    protected void bindListeners() {
        super.bindListeners();
        this.tableCombobox.selectedItemChanged((observable, oldValue, newValue) -> {
            if (newValue instanceof ShellDataExportTable table) {
                this.tableColumns.init(table);
            } else {
                this.tableColumns.clearItems();
            }
        });
        this.dateFormat.textProperty().addListener((observable, oldValue, newValue) -> this.flushDatePreview());
        this.database.selectedItemChanged((observable, oldValue, newValue) -> {
            this.scope = newValue;
            StageManager.showMask(this.getWindow(), this::initTables);
        });
    }

    /**
     * 刷新日期预览
     */
    private void flushDatePreview() {
        try {
            String format = this.dateFormat.getTextTrim();
            this.datePreview.text(ShellI18nHelper.currentTime(DateUtil.format(new Date(), format)));
        } catch (Exception ex) {
            this.datePreview.text(I18nHelper.invalidFormat());
        }
    }

    @Override
    public void onWindowShown(WindowEvent event) {
        this.dbClient = this.getProp("dbClient");
        this.adapter = this.adapterOf(this.dbClient);
        this.capabilities = this.adapter.capabilities();
        this.scope = this.getProp("dbName");
        this.tableName = this.getProp("tableName");
        if (this.hasProp("viewObjects")) {
            this.viewObjects = this.getProp("viewObjects");
        }
        if (this.hasProp("exportMode")) {
            this.exportMode = this.getProp("exportMode");
        }
        if (this.hasProp("exportTable")) {
            Object origin = this.getProp("exportTable");
            if (origin != null) {
                this.exportTable = this.adapter.wrapExportTable(origin);
            }
        }
        this.initFileTypes();
        if (StringUtil.isNotBlank(this.scope)) {
            this.database.setItem(this.scope);
            this.database.selectFirst();
            this.database.disable();
        } else {
            // 未指定作用域时预选默认作用域，避免首次打开时对象列表为空
            this.database.init(this.adapter, this.dbClient, this.adapter.defaultScope(this.dbClient));
            this.database.enable();
            // 方言未给出默认作用域时回退到首个候选项，避免对象列表为空
            if (StringUtil.isBlank(this.database.getSelectedItem()) && !this.database.getItems().isEmpty()) {
                this.database.selectFirst();
            }
            String scope = this.database.getSelectedItem();
            if (StringUtil.isBlank(this.scope) && StringUtil.isNotBlank(scope)) {
                this.scope = scope;
                this.initTables();
            }
        }
        this.stage.hideOnEscape();
        super.onWindowShown(event);
    }

    @Override
    public void onWindowHidden(WindowEvent event) {
        this.stopExport();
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
            boolean support = type != null && this.capabilities.supportExportFormat(type);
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
        this.exportStatus.text(this.counter.unknownFormat());
    }

    @Override
    public String getViewTitle() {
        return I18nHelper.exportTitle();
    }

    /**
     * 显示第一步
     */
    @FXML
    private void showStep1() {
        this.step1.display();
        this.step2.disappear();
    }

    /**
     * 初始化表列表
     */
    private void initTables() {
        // 本方法既由 onWindowShown 在 FX 线程直接调用，也由 StageManager.showMask 在后台线程回调，
        // 旧实现直接在回调线程 clearItems/addItem/读取 fileType.selectedToggle()，属于跨线程访问 JavaFX 控件，
        // 真实窗口下会触发或偶发 IllegalStateException/布局错乱；同时文件类型未选中时 button 为 null 会 NPE。
        // 改为 SQL 查询留在当前线程，控件读写统一经 FXUtil.runWait 回到 FX 线程。
        // this.exportTableView.clearItems();
        // // 正常导出
        // if (this.exportMode == 0) {
        //     // 视图入口只列视图，表与其它入口保持原有对象列表；两者都按 tableName 预选当前对象
        //     List<?> objects = this.viewObjects
        //             ? this.adapter.exportViewObjects(this.dbClient, this.scope)
        //             : this.adapter.exportObjects(this.dbClient, this.scope);
        //     AtomicReference<ShellDataExportTable> ref = new AtomicReference<>();
        //     for (Object object : objects) {
        //         String name = object instanceof DBName nameObject ? nameObject.getName() : null;
        //         ShellDBDataExportTable exportTable = new ShellDBDataExportTable();
        //         exportTable.setName(name);
        //         exportTable.setSelected(StringUtil.equals(name, this.tableName));
        //         this.exportTableView.addItem(exportTable);
        //         if (StringUtil.equals(this.tableName, name)) {
        //             ref.set(exportTable);
        //         }
        //     }
        //     if (ref.get() != null) {
        //         FXUtil.runWait(() -> this.exportTableView.scrollTo(ref.get()));
        //     }
        // } else {// 查询导出
        //     this.exportTableView.addItem(this.exportTable);
        // }
        // RadioButton button = this.fileType.selectedToggle();
        // for (ShellDataExportTable exportTable : this.exportTableView.getItems()) {
        //     exportTable.setExtension(FXChooserHelper.extensionFilter(button.getUserData().toString()));
        // }
        List<ShellDataExportTable> rows = new ArrayList<>();
        if (this.exportMode == 0) {
            // 视图入口只列视图，表与其它入口保持原有对象列表；两者都按 tableName 预选当前对象
            List<?> objects = this.viewObjects
                    ? this.adapter.exportViewObjects(this.dbClient, this.scope)
                    : this.adapter.exportObjects(this.dbClient, this.scope);
            for (Object object : objects) {
                String name = object instanceof DBName nameObject ? nameObject.getName() : null;
                ShellDBDataExportTable exportTable = new ShellDBDataExportTable();
                exportTable.setName(name);
                exportTable.setSelected(StringUtil.equals(name, this.tableName));
                rows.add(exportTable);
            }
        } else {// 查询导出
            rows.add(this.exportTable);
        }
        FXUtil.runWait(() -> {
            this.exportTableView.clearItems();
            ShellDataExportTable scrollTarget = null;
            for (ShellDataExportTable exportTable : rows) {
                this.exportTableView.addItem(exportTable);
                if (this.exportMode == 0 && StringUtil.equals(this.tableName, exportTable.getName())) {
                    scrollTarget = exportTable;
                }
            }
            RadioButton button = this.fileType.selectedToggle();
            if (button != null && button.getUserData() != null) {
                FileExtensionFilter extension = FXChooserHelper.extensionFilter(button.getUserData().toString());
                for (ShellDataExportTable exportTable : this.exportTableView.getItems()) {
                    exportTable.setExtension(extension);
                }
            }
            if (scrollTarget != null) {
                this.exportTableView.scrollTo(scrollTarget);
            }
        });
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
        StageManager.showMask(this.getWindow(), this::initTables);
        this.step1.disappear();
        this.step3.disappear();
        this.step2.display();
    }

    /**
     * 显示第三步
     */
    @FXML
    private void showStep3() {
        if (!this.exportTableView.hasSelectedTable()) {
            MessageBox.warn(I18nHelper.pleaseSelectTable(), this.getWindow());
            return;
        }
        try {
            this.tableCombobox.clearItems();
            for (ShellDataExportTable o : this.exportTableView.getSelectedTables()) {
                if (!o.hasColumns()) {
                    o.columns(this.adapter.columns(this.dbClient, this.scope, o.getName()));
                }
                this.tableCombobox.addItem(o);
            }
            this.tableCombobox.selectFirst();
            this.step2.disappear();
            this.step4.disappear();
            this.step3.display();
        } catch (Exception ex) {
            MessageBox.exception(ex, this.getWindow());
        }
    }

    /**
     * 显示第四步
     */
    @FXML
    private void showStep4() {
        this.step3.disappear();
        this.exportMsg.clear();
        // 文件类型
        String type = this.fileType.selectedUserData();
        // 显示对应组件
        if (StringUtil.equalsIgnoreCase(type, "sql") || StringUtil.equalsIgnoreCase(type, "js")) {
            NodeGroupUtil.display(this.getStage(), "includeFields");
            NodeGroupUtil.disappear(this.getStage(), "txtIdentifier");
            NodeGroupUtil.disappear(this.getStage(), "fieldSeparator");
            NodeGroupUtil.disappear(this.getStage(), "recordSeparator");
            NodeGroupUtil.disappear(this.getStage(), "dateFormat");
            NodeGroupUtil.disappear(this.getStage(), "fieldToAttr");
            NodeGroupUtil.disappear(this.getStage(), "earlyVersion");
        } else if (StringUtil.equalsIgnoreCase(type, "txt")) {
            NodeGroupUtil.display(this.getStage(), "txtIdentifier");
            NodeGroupUtil.display(this.getStage(), "fieldSeparator");
            NodeGroupUtil.display(this.getStage(), "recordSeparator");
            NodeGroupUtil.display(this.getStage(), "dateFormat");
            NodeGroupUtil.disappear(this.getStage(), "includeFields");
            NodeGroupUtil.disappear(this.getStage(), "fieldToAttr");
            NodeGroupUtil.disappear(this.getStage(), "earlyVersion");
        } else if (StringUtil.equalsIgnoreCase(type, "json")) {
            NodeGroupUtil.display(this.getStage(), "dateFormat");
            NodeGroupUtil.display(this.getStage(), "earlyVersion");
            NodeGroupUtil.disappear(this.getStage(), "txtIdentifier");
            NodeGroupUtil.disappear(this.getStage(), "fieldSeparator");
            NodeGroupUtil.disappear(this.getStage(), "recordSeparator");
            NodeGroupUtil.disappear(this.getStage(), "includeFields");
            NodeGroupUtil.disappear(this.getStage(), "fieldToAttr");
        } else if (StringUtil.equalsAnyIgnoreCase(type, "xls", "xlsx")) {
            NodeGroupUtil.disappear(this.getStage(), "dateFormat");
            NodeGroupUtil.disappear(this.getStage(), "txtIdentifier");
            NodeGroupUtil.disappear(this.getStage(), "fieldSeparator");
            NodeGroupUtil.disappear(this.getStage(), "recordSeparator");
            NodeGroupUtil.disappear(this.getStage(), "includeFields");
            NodeGroupUtil.disappear(this.getStage(), "fieldToAttr");
            NodeGroupUtil.disappear(this.getStage(), "earlyVersion");
        } else if (StringUtil.equalsIgnoreCase(type, "csv")) {
            NodeGroupUtil.display(this.getStage(), "txtIdentifier");
            NodeGroupUtil.display(this.getStage(), "recordSeparator");
            NodeGroupUtil.display(this.getStage(), "dateFormat");
            NodeGroupUtil.disappear(this.getStage(), "fieldSeparator");
            NodeGroupUtil.disappear(this.getStage(), "includeFields");
            NodeGroupUtil.disappear(this.getStage(), "fieldToAttr");
            NodeGroupUtil.disappear(this.getStage(), "earlyVersion");
        } else if (StringUtil.equalsIgnoreCase(type, "html")) {
            NodeGroupUtil.display(this.getStage(), "dateFormat");
            NodeGroupUtil.disappear(this.getStage(), "txtIdentifier");
            NodeGroupUtil.disappear(this.getStage(), "recordSeparator");
            NodeGroupUtil.disappear(this.getStage(), "fieldSeparator");
            NodeGroupUtil.disappear(this.getStage(), "includeFields");
            NodeGroupUtil.disappear(this.getStage(), "fieldToAttr");
            NodeGroupUtil.disappear(this.getStage(), "earlyVersion");
        } else if (StringUtil.equalsIgnoreCase(type, "xml")) {
            NodeGroupUtil.display(this.getStage(), "dateFormat");
            NodeGroupUtil.display(this.getStage(), "fieldToAttr");
            NodeGroupUtil.disappear(this.getStage(), "txtIdentifier");
            NodeGroupUtil.disappear(this.getStage(), "recordSeparator");
            NodeGroupUtil.disappear(this.getStage(), "fieldSeparator");
            NodeGroupUtil.disappear(this.getStage(), "includeFields");
            NodeGroupUtil.disappear(this.getStage(), "earlyVersion");
        }
        this.step5.disappear();
        this.flushDatePreview();
        this.step4.display();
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
     * 全选表
     */
    @FXML
    private void selectAllTable() {
        for (ShellDataExportTable item : this.exportTableView.getItems()) {
            item.setSelected(true);
        }
    }

    /**
     * 取消全选表
     */
    @FXML
    private void unselectAllTable() {
        for (ShellDataExportTable item : this.exportTableView.getItems()) {
            item.setSelected(false);
        }
    }

    /**
     * 全选字段
     */
    @FXML
    private void selectAllFiled() {
        for (FXCheckBox item : this.tableColumns.getItems()) {
            item.setSelected(true);
        }
    }

    /**
     * 取消全选字段
     */
    @FXML
    private void unselectAllField() {
        for (FXCheckBox item : this.tableColumns.getItems()) {
            item.setSelected(false);
        }
    }
}
