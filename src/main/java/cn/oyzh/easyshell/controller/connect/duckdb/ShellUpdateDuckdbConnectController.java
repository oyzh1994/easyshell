package cn.oyzh.easyshell.controller.connect.duckdb;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.duckdb.ShellDuckdbHelper;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.event.ShellEventUtil;
import cn.oyzh.easyshell.fx.ShellOsTypeComboBox;
import cn.oyzh.easyshell.fx.duckdb.DuckdbDatabaseFileField;
import cn.oyzh.easyshell.fx.driver.ShellDriverProviderPane;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.store.ShellConnectStore;
import cn.oyzh.easyshell.util.ShellConnectUtil;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.plus.gui.text.field.ClearableTextField;
import cn.oyzh.fx.plus.gui.text.field.NumberTextField;
import cn.oyzh.fx.plus.FXConst;
import cn.oyzh.fx.plus.controls.button.FXCheckBox;
import cn.oyzh.fx.plus.controls.text.area.FXTextArea;
import cn.oyzh.fx.plus.controller.StageController;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.window.FXStageStyle;
import cn.oyzh.fx.plus.window.StageAttribute;
import cn.oyzh.i18n.I18nHelper;
import javafx.fxml.FXML;
import javafx.stage.Modality;
import javafx.stage.WindowEvent;

import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Duckdb 连接修改控制器。
 *
 * @author oyzh
 * @since 2026-12-18
 */
@StageAttribute(
        stageStyle = FXStageStyle.EXTENDED,
        modality = Modality.APPLICATION_MODAL,
        value = FXConst.FXML_PATH + "connect/duckdb/shellUpdateDuckdbConnect.fxml"
)
/**
 * DuckDB 编辑连接控制器。
 *
 * @author oyzh
 * @since 2026-12-24
 */
public class ShellUpdateDuckdbConnectController extends StageController {

    @FXML
    private ShellDriverProviderPane driverPane;

    @FXML
    private ClearableTextField name;

    @FXML
    private DuckdbDatabaseFileField filePath;

    @FXML
    private NumberTextField connectTimeOut;

    @FXML
    private FXCheckBox readOnly;

    @FXML
    private FXCheckBox createIfMissing;

    @FXML
    private ShellOsTypeComboBox osType;

    @FXML
    private FXTextArea env;

    @FXML
    private FXTextArea remark;

    private ShellConnect shellConnect;

    private final ShellConnectStore connectStore = ShellConnectStore.INSTANCE;

    @Override
    public void onWindowShown(WindowEvent event) {
        super.onWindowShown(event);
        this.driverPane.setType("DUCKDB");
        this.shellConnect = this.getProp("shellConnect");
        this.driverPane.configure("DUCKDB", this.shellConnect);
        this.osType.selectType(ShellPrototype.DUCKDB);
        this.name.setText(this.shellConnect.getName());
        this.filePath.setText(this.shellConnect.getHost());
        this.connectTimeOut.setValue(this.shellConnect.getConnectTimeOut());
        this.readOnly.setSelected(this.shellConnect.isReadonly());
        this.env.setText(this.shellConnect.getEnvironment());
        this.createIfMissing.setSelected(ShellDuckdbHelper.environmentBoolean(
                this.shellConnect.getEnvironment(), ShellDuckdbHelper.ENV_CREATE_IF_MISSING, true));
        this.remark.setText(this.shellConnect.getRemark());
        this.stage.switchOnTab();
        this.stage.hideOnEscape();
    }

    /**
     * 测试Connect
     */
    @FXML
    private void testConnect() {
        try {
            ShellConnect connect = this.buildConnect();
            if (connect != null) {
                ShellConnectUtil.testConnect(this.stage, connect, connect.connectTimeOutMs());
            }
        } catch (Throwable ex) {
            // 测试连接是 FXML onAction 回调，异常若逃逸会被包装成 InvocationTargetException
            // 由全局处理器吞掉，表现为「点击测试无反应」；这里显式捕获并弹出可读错误。
            JulLog.error("Duckdb testConnect error", ex);
            MessageBox.exception(ex, this.getWindow());
        }
    }

    /**
     * 更新
     */
    @FXML
    private void update() {
        ShellConnect connect = this.buildConnect();
        if (connect == null) {
            return;
        }
        try {
            if (this.connectStore.replace(connect)) {
                ShellEventUtil.connectUpdated(connect);
                MessageBox.okToast(I18nHelper.operationSuccess(), this.getWindow());
                this.closeWindow();
            } else {
                MessageBox.warn(I18nHelper.operationFail(), this.getWindow());
            }
        } catch (Exception ex) {
            MessageBox.exception(ex, this.getWindow());
        }
    }

    /**
     * 构建Connect
     *
     * @return 处理结果
     */
    private ShellConnect buildConnect() {
        try {
            String filePathText = this.filePath.getTextTrim();
            if (StringUtil.isBlank(filePathText)) {
                MessageBox.warn(ShellI18nHelper.shellDuckdbSelectFile(), this.getWindow());
                return null;
            }
            Path file = null;
            if (ShellDuckdbHelper.isMemory(filePathText)) {
                filePathText = ShellDuckdbHelper.MEMORY_PATH;
            } else {
                if (!ShellDuckdbHelper.isDuckdbFile(filePathText)) {
                    MessageBox.warn(ShellI18nHelper.shellDuckdbInvalidExtension() + " " + filePathText,
                            this.getWindow());
                    return null;
                }
                file = Path.of(filePathText).toAbsolutePath().normalize();
                if (!Boolean.TRUE.equals(this.createIfMissing.isSelected()) && !Files.isRegularFile(file)) {
                    MessageBox.warn(ShellI18nHelper.shellDuckdbFileNotExist() + " " + file, this.getWindow());
                    return null;
                }
                if (Files.exists(file) && !Files.isRegularFile(file)) {
                    MessageBox.warn(ShellI18nHelper.shellDuckdbPathNotFile() + " " + file, this.getWindow());
                    return null;
                }
            }
            String nameText = this.name.getTextTrim();
            if (StringUtil.isBlank(nameText)) {
                nameText = file == null ? "memory" : file.getFileName().toString();
                this.name.setText(nameText);
            }
            String environmentText = ShellDuckdbHelper.setEnvironmentValue(
                    this.env.getText(), ShellDuckdbHelper.ENV_CREATE_IF_MISSING,
                    String.valueOf(this.createIfMissing.isSelected()));
            ShellDuckdbHelper.parseEnvironment(environmentText);
            this.shellConnect.setType(ShellPrototype.DUCKDB);
            this.shellConnect.setName(nameText);
            this.shellConnect.setHost(file == null ? ShellDuckdbHelper.MEMORY_PATH : file.toString());
            this.shellConnect.setOsType(ShellPrototype.DUCKDB);
            this.shellConnect.setConnectTimeOut(this.connectTimeOut.getIntValue());
            this.shellConnect.setReadonly(this.readOnly.isSelected());
            this.shellConnect.setEnvironment(environmentText);
            this.shellConnect.setRemark(this.remark.getTextTrim());
            return this.shellConnect;
        } catch (Exception ex) {
            MessageBox.exception(ex, this.getWindow());
            return null;
        }
    }

    @Override
    public String getViewTitle() {
        return I18nHelper.connectUpdateTitle();
    }
}
