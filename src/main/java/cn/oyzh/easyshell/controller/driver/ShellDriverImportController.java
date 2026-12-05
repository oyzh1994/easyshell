package cn.oyzh.easyshell.controller.driver;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.thread.ThreadUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.fx.driver.ShellDriverPathField;
import cn.oyzh.easyshell.fx.driver.ShellDriverTypeComboBox;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.db.driver.JdbcDriver;
import cn.oyzh.fx.db.driver.JdbcDriverManager;
import cn.oyzh.fx.gui.text.field.ClearableTextField;
import cn.oyzh.fx.plus.FXConst;
import cn.oyzh.fx.plus.controller.StageController;
import cn.oyzh.fx.plus.controls.label.FXLabel;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.util.FXUtil;
import cn.oyzh.fx.plus.window.FXStageStyle;
import cn.oyzh.fx.plus.window.StageAttribute;
import javafx.fxml.FXML;
import javafx.stage.Modality;
import javafx.stage.WindowEvent;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.function.Consumer;

/**
 * 本地 JDBC 驱动安装页面。
 *
 * @author oyzh
 * @since 2026-11-29
 */
@StageAttribute(
        stageStyle = FXStageStyle.EXTENDED,
        cssUrls = "/css/driver/driver.css",
        modality = Modality.APPLICATION_MODAL,
        value = FXConst.FXML_PATH + "driver/shellDriverImport.fxml"
)
public class ShellDriverImportController extends StageController {

    @FXML
    private ClearableTextField nameField;

    @FXML
    private ShellDriverPathField pathField;

    @FXML
    private ClearableTextField classField;

    @FXML
    private ShellDriverTypeComboBox typeCombo;

    @FXML
    private FXLabel detectLabel;

    private Consumer<JdbcDriver> onImported;

    private final JdbcDriverManager driverManager = ShellJdbcDriverContext.MANAGER;

    /**
     * 初始化
     */
    @FXML
    private void initialize() {
        this.pathField.textProperty().addListener((observable, oldValue, newValue) ->
                this.inferType(newValue, this.classField.getTextTrim()));
        this.classField.textProperty().addListener((observable, oldValue, newValue) ->
                this.inferType(this.pathField.getTextTrim(), newValue));
    }

    /**
     * 探测所选 jar/目录中的驱动类与版本。
     */
    @FXML
    private void detect() {
        String text = this.pathField.getTextTrim();
        if (StringUtil.isBlank(text)) {
            MessageBox.warn(ShellI18nHelper.driverPathRequired(), this.getWindow());
            return;
        }
        Path path = Paths.get(text);
        this.async(() -> {
            JdbcDriverManager.ProbeResult result = this.driverManager.probe(path);
            FXUtil.runLater(() -> {
                if (!result.driverClasses().isEmpty()) {
                    this.classField.setText(result.driverClasses().getFirst());
                    this.classField.setTipText(String.join("\n", result.driverClasses()));
                    this.inferType(text, result.driverClasses());
                }
                this.detectLabel.text(ShellI18nHelper.driverDetected(
                        result.driverClasses().size(), result.version()));
                this.detectLabel.setVisible(true);
                this.detectLabel.setManaged(true);
                MessageBox.okToast(ShellI18nHelper.driverDetected(
                        result.driverClasses().size(), result.version()), this.getWindow());
            });
        }, ex -> MessageBox.error(ShellI18nHelper.driverDetectFail(this.message(ex)), this.getWindow()));
    }

    /**
     * 导入本地驱动。
     */
    @FXML
    private void save() {
        String name = this.nameField.getTextTrim();
        String path = this.pathField.getTextTrim();
        String driverClass = this.classField.getTextTrim();
        String type = this.typeCombo.value();
        if (StringUtil.isBlank(path)) {
            MessageBox.warn(ShellI18nHelper.driverPathRequired(), this.getWindow());
            return;
        }
        if (StringUtil.isBlank(driverClass)) {
            MessageBox.warn(ShellI18nHelper.driverClassRequired(), this.getWindow());
            return;
        }
        this.async(() -> {
            JdbcDriver driver = this.driverManager.importCustom(name, Paths.get(path), driverClass, type, name);
            FXUtil.runLater(() -> {
                if (this.onImported != null) {
                    this.onImported.accept(driver);
                }
                this.closeWindow();
            });
        }, ex -> MessageBox.error(ShellI18nHelper.driverImportFail(this.message(ex)), this.getWindow()));
    }

    /**
     * 取消。
     */
    @FXML
    private void cancel() {
        this.closeWindow();
    }

    @Override
    public void onWindowShown(WindowEvent event) {
        super.onWindowShown(event);
        this.onImported = this.getProp("onImported");
        this.stage.hideOnEscape();
    }

    @Override
    public String getViewTitle() {
        return ShellI18nHelper.driverImportTitle();
    }

    /**
     * 执行async处理
     *
     * @param action 参数
     * @param errorHandler 异常
     */
    private void async(ThrowingRunnable action, Consumer<Throwable> errorHandler) {
        ThreadUtil.start(() -> {
            try {
                action.run();
            } catch (Throwable ex) {
                JulLog.debug("driver import failed", ex);
                FXUtil.runLater(() -> errorHandler.accept(ex));
            }
        });
    }

    /**
     * 获取消息
     *
     * @param ex 异常
     * @return 结果字符串
     */
    private static String message(Throwable ex) {
        if (ex == null) {
            return "";
        }
        String message = ex.getMessage();
        return message == null || message.isBlank() ? ex.getClass().getSimpleName() : message;
    }

    /**
     * 执行infer类型处理
     *
     * @param pathText 路径文本
     * @param driverClass driver类
     */
    private void inferType(String pathText, String driverClass) {
        List<String> classes = StringUtil.isBlank(driverClass) ? List.of() : List.of(driverClass);
        this.inferType(pathText, classes);
    }

    /**
     * 执行infer类型处理
     *
     * @param pathText 路径文本
     * @param driverClasses driverClasses
     */
    private void inferType(String pathText, List<String> driverClasses) {
        if (StringUtil.isBlank(pathText)) {
            return;
        }
        String fileName;
        try {
            Path fileNamePath = Paths.get(pathText.trim()).getFileName();
            if (fileNamePath == null) {
                return;
            }
            fileName = fileNamePath.toString();
        } catch (Exception ignored) {
            return;
        }
        for (String driverClass : driverClasses) {
            String inferred = this.driverManager.inferType(fileName, driverClass);
            if (ShellJdbcDriverContext.SUPPORTED_TYPES.contains(inferred)) {
                this.typeCombo.value(inferred);
                return;
            }
        }
        String inferred = this.driverManager.inferType(fileName, "");
        if (ShellJdbcDriverContext.SUPPORTED_TYPES.contains(inferred)) {
            this.typeCombo.value(inferred);
        }
    }

    @FunctionalInterface
    private interface ThrowingRunnable {
        /**
         * 执行运行逻辑
         *
         * @throws Exception 异常
         */
        void run() throws Exception;
    }
}
