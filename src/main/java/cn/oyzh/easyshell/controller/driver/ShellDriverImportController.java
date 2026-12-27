package cn.oyzh.easyshell.controller.driver;

import cn.oyzh.common.driver.DriverPackage;
import cn.oyzh.common.driver.DriverPackageInstaller;
import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.thread.ThreadUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.driver.ShellDriverClassLoaders;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.driver.ShellProtocolDriverRegistry;
import cn.oyzh.easyshell.fx.driver.ShellDriverPathField;
import cn.oyzh.easyshell.fx.driver.ShellDriverTypeChoice;
import cn.oyzh.easyshell.fx.driver.ShellDriverTypeComboBox;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.db.driver.JdbcDriver;
import cn.oyzh.fx.db.driver.JdbcDriverManager;
import cn.oyzh.fx.plus.gui.text.field.ClearableTextField;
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
/**
 * Driver Import 控制器。
 *
 * @author oyzh
 * @since 2026-11-29
 */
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

    private Consumer<Object> onImported;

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
     *
     * <p>数据库驱动允许任意版本；协议驱动只能使用清单声明的版本，导入时
     * 会比对 jar 清单里的版本，不一致直接拒绝。</p>
     */
    @FXML
    private void save() {
        String name = this.nameField.getTextTrim();
        String path = this.pathField.getTextTrim();
        String driverClass = this.classField.getTextTrim();
        ShellDriverTypeChoice choice = this.typeCombo.value();
        if (StringUtil.isBlank(path)) {
            MessageBox.warn(ShellI18nHelper.driverPathRequired(), this.getWindow());
            return;
        }
        if (choice == null) {
            MessageBox.warn(ShellI18nHelper.driverTypeRequired(), this.getWindow());
            return;
        }
        if (choice.isProtocol()) {
            this.saveProtocol(choice, Paths.get(path), driverClass);
            return;
        }
        if (StringUtil.isBlank(driverClass)) {
            MessageBox.warn(ShellI18nHelper.driverClassRequired(), this.getWindow());
            return;
        }
        this.async(() -> {
            JdbcDriver driver = this.driverManager.importCustom(name, Paths.get(path), driverClass,
                    choice.value(), name);
            FXUtil.runLater(() -> {
                if (this.onImported != null) {
                    this.onImported.accept(driver);
                }
                this.closeWindow();
            });
        }, ex -> MessageBox.error(ShellI18nHelper.driverImportFail(this.message(ex)), this.getWindow()));
    }

    /**
     * 导入协议驱动。
     *
     * <p>本地 jar 的版本不再限制在清单声明范围内：读到什么版本就按什么版本导入，
     * 只在提交前提醒一次「与当前要求不一致，可能不兼容」，是否继续由用户决定。</p>
     *
     * @param choice      目标协议驱动
     * @param path        本地 jar 或目录
     * @param driverClass 驱动类，可为空
     */
    private void saveProtocol(ShellDriverTypeChoice choice, Path path, String driverClass) {
        DriverPackage driverPackage = ShellProtocolDriverRegistry.INSTANCE.findById(choice.value());
        if (driverPackage == null) {
            MessageBox.warn(ShellI18nHelper.driverTypeRequired(), this.getWindow());
            return;
        }
        // 版本探测只读 jar 清单里的元数据（毫秒级），放在当前 FX 线程做，
        // 后面的确认框才能弹在正确的线程上（async 是后台线程，弹窗会抛 Not on FX thread）
        String version = null;
        try {
            version = ShellProtocolDriverRegistry.INSTANCE.probeLocalVersion(driverPackage, path);
        } catch (Exception ex) {
            JulLog.warn("probe protocol driver version failed: " + path, ex);
        }
        // 清单没声明过的版本照旧可导入，只在提交时提醒一次
        if (StringUtil.isNotBlank(version) && !driverPackage.supportsVersion(version)
                && !MessageBox.confirm(ShellI18nHelper.driverImportVersionMismatch(
                version, driverPackage.getVersion()), this.getWindow())) {
            return;
        }
        this.async(() -> {
            DriverPackageInstaller.Installed installed = ShellProtocolDriverRegistry.INSTANCE
                    .importLocal(driverPackage, path, driverClass, true);
            // 导入的 jar 也要接进应用类路径，业务代码编译期就引用了这些类库
            ShellDriverClassLoaders.append(driverPackage);
            FXUtil.runLater(() -> {
                if (this.onImported != null) {
                    this.onImported.accept(installed);
                }
                MessageBox.okToast(ShellI18nHelper.driverImportSuccess(), this.getWindow());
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
        return StringUtil.isBlank(message) ? ex.getClass().getSimpleName() : message;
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
                this.typeCombo.selectJdbc(inferred);
                return;
            }
        }
        String inferred = this.driverManager.inferType(fileName, "");
        if (ShellJdbcDriverContext.SUPPORTED_TYPES.contains(inferred)) {
            this.typeCombo.selectJdbc(inferred);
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
