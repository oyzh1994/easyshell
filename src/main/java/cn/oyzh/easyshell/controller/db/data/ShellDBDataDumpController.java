package cn.oyzh.easyshell.controller.db.data;

import cn.oyzh.common.file.FileUtil;
import cn.oyzh.common.system.SystemUtil;
import cn.oyzh.common.thread.ThreadUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db.data.ShellDataCapabilities;
import cn.oyzh.easyshell.db.data.adapter.ShellDataAdapter;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.internal.ShellBaseClient;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.db.data.handler.DBDataDumpHandler;
import cn.oyzh.fx.db.data.ui.DBDataDumpTypeComboBox;
import cn.oyzh.fx.plus.gui.text.area.MsgTextArea;
import cn.oyzh.fx.plus.gui.text.field.ReadOnlyTextField;
import cn.oyzh.fx.plus.FXConst;
import cn.oyzh.fx.plus.chooser.FXChooserHelper;
import cn.oyzh.fx.plus.chooser.FileExtensionFilter;
import cn.oyzh.fx.plus.controls.box.FXVBox;
import cn.oyzh.fx.plus.controls.button.FXButton;
import cn.oyzh.fx.plus.controls.button.FXCheckBox;
import cn.oyzh.fx.plus.controls.label.FXLabel;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.node.NodeGroupUtil;
import cn.oyzh.fx.plus.util.Counter;
import cn.oyzh.fx.plus.window.FXStageStyle;
import cn.oyzh.fx.plus.window.StageAdapter;
import cn.oyzh.fx.plus.window.StageAttribute;
import cn.oyzh.i18n.I18nHelper;
import javafx.fxml.FXML;
import javafx.stage.WindowEvent;

import java.io.File;
import java.io.IOException;
import java.util.List;

/**
 * 数据转储业务
 *
 * @author oyzh
 * @since 2025-11-06
 */
@StageAttribute(
        multipliable = true,
        stageStyle = FXStageStyle.EXTENDED,
        value = FXConst.FXML_PATH + "db/data/shellDBDataDump.fxml"
)
/**
 * DB Data Dump 控制器。
 *
 * @author oyzh
 * @since 2026-12-01
 */
public class ShellDBDataDumpController extends AbstractShellDBDataController {

    /**
     * 连接信息
     */
    private ShellConnect dbInfo;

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
     * 1 库
     * 2 表
     */
    private int dumpType;

    /**
     * 结束转储按钮
     */
    @FXML
    private FXButton stopDumpBtn;

    /**
     * 转储状态
     */
    @FXML
    private FXLabel dumpStatus;

    /**
     * 转储消息
     */
    @FXML
    private MsgTextArea dumpMsg;

    /**
     * 连接
     */
    @FXML
    private ReadOnlyTextField connect;

    /**
     * 数据库
     */
    @FXML
    private ReadOnlyTextField database;

    /**
     * 表组件
     */
    @FXML
    private FXVBox tableBox;

    /**
     * 表
     */
    @FXML
    private ReadOnlyTextField table;

    /**
     * 数据类型
     */
    @FXML
    private DBDataDumpTypeComboBox dataType;

    /**
     * 遇到错误时继续
     */
    @FXML
    private FXCheckBox continueWithErrors;

    /**
     * 转储操作任务
     */
    private Thread execTask;

    /**
     * 计数器
     */
    private final Counter counter = new Counter();

    /**
     * 转储文件
     */
    private File dumpFile;

    /**
     * 转储处理器
     */
    private DBDataDumpHandler dumpHandler;

    /**
     * 给转储文件名补齐扩展名，已带正确扩展名时不重复追加
     *
     * @param name      文件名或路径
     * @param extension 扩展名
     * @return 带扩展名的文件名或路径
     */
    static String appendDumpExtension(String name, String extension) {
        String ext = StringUtil.isBlank(extension) ? "sql" : extension.trim();
        if (ext.startsWith(".")) {
            ext = ext.substring(1);
        }
        String fileName = StringUtil.isBlank(name) ? "dump" : name.trim();
        String suffix = "." + ext;
        return StringUtil.endWithIgnoreCase(fileName, suffix) ? fileName : fileName + suffix;
    }

    /**
     * 构造转储默认文件名（含后缀），库名/表名为空时兜底为 dump，
     * 避免拼出 "null_full.sql" 或 "_full.sql"。
     *
     * @param database  库名
     * @param table     表名
     * @param dumpType  转储类型（1=库，2=表）
     * @param full      是否含数据
     * @param extension 扩展名
     * @return 默认文件名
     */
    static String defaultDumpFileName(String database, String table, int dumpType, boolean full, String extension) {
        String name;
        if (dumpType == 2) {
            name = StringUtil.blankToDefault(table, "dump");
        } else {
            name = StringUtil.blankToDefault(database, "dump");
        }
        // 作用域可能为 catalog/schema（如 Trino 的 memory/default），文件名不能包含路径分隔符
        name = name.replace('/', '_').replace('\\', '_');
        name += full ? "_full" : "_structure";
        return appendDumpExtension(name, extension);
    }

    /**
     * 确保用户选择的文件也带转储扩展名
     *
     * @param file      选择的文件
     * @param extension 扩展名
     * @return 处理后的文件
     */
    private static File ensureDumpExtension(File file, String extension) {
        if (file == null) {
            return null;
        }
        String path = file.getPath();
        String normalized = appendDumpExtension(path, extension);
        return StringUtil.equals(path, normalized) ? file : new File(normalized);
    }

    /**
     * 检查转储文件
     *
     * @return 结果
     */
    private boolean checkDumpFile() {
        if (this.dumpFile == null || !this.dumpFile.exists()) {
            String extension = this.capabilities.dumpExtension();
            String name = defaultDumpFileName(this.database.getText(), this.table.getText(),
                    this.dumpType, this.dataType.isFull(), extension);
            FileExtensionFilter filter = StringUtil.equalsIgnoreCase(extension, "js")
                    ? FXChooserHelper.jsExtensionFilter() : FXChooserHelper.sqlExtensionFilter();
            this.dumpFile = FXChooserHelper.save(I18nHelper.saveFile(), name, List.of(filter), this.stage.stage());
            if (this.dumpFile != null) {
                this.dumpFile = ensureDumpExtension(this.dumpFile, extension);
                FileUtil.touch(this.dumpFile);
            }
        }
        return this.dumpFile != null;
    }

    /**
     * 执行转储
     *
     * @throws IOException 异常
     */
    @FXML
    private void doDump() throws IOException {
        // 检查转储文件
        if (!this.checkDumpFile()) {
            return;
        }
        // 重置参数
        this.counter.reset();
        // 开始处理
        this.dumpMsg.clear();
        // 生成转储处理器
        if (this.dumpHandler == null) {
            this.dumpHandler = (DBDataDumpHandler) this.adapter.createDumpHandler(this.dbClient, this.database.getText());
            this.dumpHandler.setQueryLimit(10_000);
            this.dumpHandler.setMessageHandler(str -> this.dumpMsg.appendLine(str));
            this.dumpHandler.setProcessedHandler(count -> {
                this.counter.incr(count.intValue());
                this.updateStatus(I18nHelper.dumpInProgress());
            });
        } else {
            this.dumpHandler.interrupt(false);
        }
        // 设置参数
        this.dumpHandler.dumpFile(this.dumpFile)
                .setTableName(this.table.getText())
                .setDumpType((byte) this.dumpType)
                .setDataType((byte) this.dataType.getSelectedIndex());
        this.dumpHandler.setContinueWithErrors(this.continueWithErrors.isSelected());
        NodeGroupUtil.disable(this.stage, "exec");
        this.stage.appendTitle(ShellI18nHelper.phaseDumpProcessing());
        // 执行转储
        this.execTask = ThreadUtil.start(() -> {
            try {
                this.stopDumpBtn.enable();
                // 更新状态
                this.updateStatus(I18nHelper.dumpStarting());
                // 执行转储
                this.dumpHandler.doAction();
                // 更新状态
                this.updateStatus(I18nHelper.dumpFinished());
            } catch (Throwable e) {
                if (e instanceof InterruptedException) {
                    this.updateStatus(I18nHelper.operationCancel());
                    MessageBox.okToast(I18nHelper.operationCancel(), this.getWindow());
                } else {
                    e.printStackTrace();
                    this.updateStatus(I18nHelper.operationFail());
                    MessageBox.warn(I18nHelper.operationFail(), this.getWindow());
                }
            } finally {
                // 结束处理
                NodeGroupUtil.enable(this.stage, "exec");
                this.stopDumpBtn.disable();
                this.stage.restoreTitle();
                SystemUtil.gcLater();
            }
        });
    }

    /**
     * 结束转储
     */
    @FXML
    private void stopDump() {
        ThreadUtil.interrupt(this.execTask);
        this.execTask = null;
        if (this.dumpHandler != null) {
            this.dumpHandler.interrupt();
        }
    }

    @Override
    public void onWindowShown(WindowEvent event) {
        super.onWindowShown(event);
        this.dbClient = this.getProp("dbClient");
        this.adapter = this.adapterOf(this.dbClient);
        this.capabilities = this.adapter.capabilities();
        if (this.hasProp("dumpType")) {
            this.dumpType = this.getProp("dumpType");
        }
        if (this.dbClient instanceof ShellBaseClient baseClient) {
            this.dbInfo = baseClient.getShellConnect();
        }
        String scope = this.getProp("dbName");
        String tableName = this.getProp("tableName");
        if (this.dumpType == 0) {
            this.dumpType = StringUtil.isBlank(tableName) ? 1 : 2;
        }
        if (StringUtil.isBlank(scope)) {
            scope = this.adapter.defaultScope(this.dbClient);
        }
        if (StringUtil.isBlank(scope)) {
            List<String> scopes = this.adapter.scopes(this.dbClient);
            if (scopes != null && !scopes.isEmpty()) {
                scope = scopes.get(0);
            }
        }
        this.database.text(scope);
//        // 无库节点的方言（如 SQLite）可能传入空作用域，回退到方言默认作用域，
//        // 避免默认文件名拼成 "null_full.sql" / "_full.sql"
//        this.database.setText(StringUtil.blankToDefault(scope, this.adapter.defaultScope(this.dbClient)));
        if (this.dbInfo != null) {
            this.connect.text(this.dbInfo.getName());
        }
        if (this.dumpType == 2) {
            this.table.text(tableName);
            this.tableBox.display();
        }
        if (this.hasProp("dataType")) {
            this.dataType.select(this.<Integer>getProp("dataType"));
        }
        this.stage.hideOnEscape();
    }

    @Override
    public void onWindowHidden(WindowEvent event) {
        super.onWindowHidden(event);
        this.stopDump();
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
        this.dumpStatus.text(this.counter.unknownFormat());
    }

    @Override
    public String getViewTitle() {
        return I18nHelper.titleDump();
    }

    @Override
    public void onStageInitialize(StageAdapter stage) {
        super.onStageInitialize(stage);
        this.tableBox.managedBindVisible();
    }

    @Override
    protected void bindListeners() {
        super.bindListeners();
        this.dataType.selectedItemChanged((observableValue, oldValue, newValue) -> this.dumpFile = null);
    }
}
