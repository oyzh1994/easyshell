package cn.oyzh.easyshell.controller.connect.hsqldb;

import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.fx.driver.ShellDriverProviderPane;
import cn.oyzh.easyshell.event.ShellEventUtil;
import cn.oyzh.easyshell.fx.ShellOsTypeComboBox;
import cn.oyzh.easyshell.fx.hsqldb.HsqldbDatabaseFileField;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.hsqldb.ShellHsqldbHelper;
import cn.oyzh.easyshell.store.ShellConnectStore;
import cn.oyzh.easyshell.util.ShellConnectUtil;
import cn.oyzh.fx.plus.gui.text.field.ClearableTextField;
import cn.oyzh.fx.plus.gui.text.field.NumberTextField;
import cn.oyzh.fx.plus.gui.text.field.PasswordTextField;
import cn.oyzh.fx.plus.FXConst;
import cn.oyzh.fx.plus.controller.StageController;
import cn.oyzh.fx.plus.controls.box.FXVBox;
import cn.oyzh.fx.plus.controls.button.FXCheckBox;
import cn.oyzh.fx.plus.controls.button.FXRadioButton;
import cn.oyzh.fx.plus.controls.text.area.FXTextArea;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.window.FXStageStyle;
import cn.oyzh.fx.plus.window.StageAttribute;
import cn.oyzh.i18n.I18nHelper;
import javafx.fxml.FXML;
import javafx.scene.control.ToggleGroup;
import javafx.stage.Modality;
import javafx.stage.WindowEvent;

import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Hsqldb 连接修改控制器。
 *
 * <p>支持文件、远程两种连接模式。</p>
 *
 * @since 2026-12-31
 */
@StageAttribute(
        stageStyle = FXStageStyle.EXTENDED,
        modality = Modality.APPLICATION_MODAL,
        value = FXConst.FXML_PATH + "connect/hsqldb/shellUpdateHsqldbConnect.fxml"
)
/**
 * Hsqldb 编辑连接控制器。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class ShellUpdateHsqldbConnectController extends StageController {

    @FXML
    private ShellDriverProviderPane driverPane;

    @FXML
    private ClearableTextField name;

    @FXML
    private ToggleGroup modeGroup;

    @FXML
    private FXRadioButton modeFile;

    @FXML
    private FXRadioButton modeTcp;

    @FXML
    private FXVBox filePane;

    @FXML
    private FXVBox tcpPane;

    @FXML
    private HsqldbDatabaseFileField filePath;

    @FXML
    private ClearableTextField host;

    @FXML
    private NumberTextField port;

    @FXML
    private ClearableTextField database;

    @FXML
    private ClearableTextField user;

    @FXML
    private PasswordTextField password;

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
        this.driverPane.setType("HSQLDB");
        this.shellConnect = this.getProp("shellConnect");
        if (this.port.getValue() == null || this.port.getIntValue() <= 0) {
            this.port.setValue(9001);
        }
        this.driverPane.configure("HSQLDB", this.shellConnect);
        this.osType.selectType(ShellPrototype.HSQLDB);
        this.name.setText(this.shellConnect.getName());
        this.connectTimeOut.setValue(this.shellConnect.getConnectTimeOut());
        this.readOnly.setSelected(this.shellConnect.isReadonly());
        this.env.setText(ShellHsqldbHelper.removeEnvironmentValue(
                this.shellConnect.getEnvironment(), "schema"));
        this.createIfMissing.setSelected(ShellHsqldbHelper.environmentBoolean(
                this.shellConnect.getEnvironment(), "createIfMissing", false));
        this.user.setText(this.shellConnect.getUser());
        this.password.setText(this.shellConnect.getPassword());
        String urlMode = ShellHsqldbHelper.parseEnvironment(this.shellConnect.getEnvironment())
                .getProperty("urlMode", "file");
        if ("tcp".equalsIgnoreCase(urlMode)) {
            this.modeTcp.setSelected(true);
            this.host.setText(this.shellConnect.hostIp());
            if (this.shellConnect.hostPort() > 0) {
                this.port.setValue(this.shellConnect.hostPort());
            }
            this.database.setText(this.shellConnect.getDatabase());
        } else {
            this.modeFile.setSelected(true);
            this.filePath.setText(this.shellConnect.getHost());
        }
        this.switchMode();
        this.remark.setText(this.shellConnect.getRemark());
        this.stage.switchOnTab();
        this.stage.hideOnEscape();
    }

    /**
     * 切换连接模式，显示对应字段区域。
     */
    @FXML
    private void switchMode() {
        String mode = this.currentMode();
        boolean file = "file".equals(mode);
        this.filePane.setVisible(file);
        this.filePane.setManaged(file);
        this.tcpPane.setVisible(!file);
        this.tcpPane.setManaged(!file);
    }

    /**
     * 获取当前连接模式。
     *
     * @return 模式：file/tcp
     */
    private String currentMode() {
        Object data = this.modeGroup.getSelectedToggle() == null ? null : this.modeGroup.getSelectedToggle().getUserData();
        return data == null ? "file" : data.toString();
    }

    /**
     * 测试Connect
     */
    @FXML
    private void testConnect() {
        ShellConnect connect = this.buildConnect();
        if (connect != null) {
            ShellConnectUtil.testConnect(this.stage, connect, connect.connectTimeOutMs());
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
            String mode = this.currentMode();
            String hostValue;
            String environmentText = ShellHsqldbHelper.removeEnvironmentValue(
                    this.env.getText(), "schema");
            environmentText = ShellHsqldbHelper.setEnvironmentValue(
                    environmentText, "urlMode", mode);
            environmentText = ShellHsqldbHelper.setEnvironmentValue(
                    environmentText, "createIfMissing", String.valueOf(this.createIfMissing.isSelected()));
            ShellHsqldbHelper.parseEnvironment(environmentText);
            if ("tcp".equals(mode)) {
                String hostText = this.host.getTextTrim();
                if (StringUtil.isBlank(hostText)) {
                    MessageBox.warn(I18nHelper.host(), this.getWindow());
                    return null;
                }
                String databaseText = this.database.getTextTrim();
                if (StringUtil.isBlank(databaseText)) {
                    MessageBox.warn(ShellI18nHelper.shellHsqldbDbName(), this.getWindow());
                    return null;
                }
                hostValue = hostText;
            } else {
                String filePathText = this.filePath.getTextTrim();
                if (StringUtil.isBlank(filePathText)) {
                    MessageBox.warn(ShellI18nHelper.shellHsqldbSelectFile(), this.getWindow());
                    return null;
                }
                Path file = Path.of(filePathText).toAbsolutePath().normalize();
                boolean databaseFile = ShellHsqldbHelper.isDatabaseFile(filePathText);
                if (Files.isRegularFile(file) && !databaseFile) {
                    MessageBox.warn(ShellI18nHelper.shellHsqldbInvalidFileSuffix()
                            + " " + file, this.getWindow());
                    return null;
                }
                if (Files.exists(file) && !Files.isRegularFile(file)) {
                    MessageBox.warn(ShellI18nHelper.shellHsqldbPathNotFile()
                            + " " + file, this.getWindow());
                    return null;
                }
                Path basePath = ShellHsqldbHelper.databasePath(file.toString());
                Path scriptFile = ShellHsqldbHelper.actualFile(basePath);
                if (!Boolean.TRUE.equals(this.createIfMissing.isSelected())
                        && !Files.isRegularFile(scriptFile)) {
                    MessageBox.warn(ShellI18nHelper.shellHsqldbFileNotExist()
                            + " " + scriptFile, this.getWindow());
                    return null;
                }
                if (ShellHsqldbHelper.isInvalidScript(scriptFile)
                        && !(this.createIfMissing.isSelected() && !this.readOnly.isSelected()
                        && ShellHsqldbHelper.canReinitialize(basePath))) {
                    MessageBox.warn(ShellI18nHelper.shellHsqldbInvalidScript()
                            + " " + scriptFile, this.getWindow());
                    return null;
                }
                hostValue = basePath.toString();
                this.shellConnect.setDatabase(null);
            }
            String nameText = this.name.getTextTrim();
            if (StringUtil.isBlank(nameText)) {
                nameText = switch (mode) {
                    case "file" -> Path.of(hostValue).getFileName().toString();
                    default -> this.database.getTextTrim();
                };
                this.name.setText(nameText);
            }
            this.shellConnect.setType(ShellPrototype.HSQLDB);
            this.shellConnect.setName(nameText);
            this.shellConnect.setHost(hostValue);
            this.shellConnect.setUser(this.user.getTextTrim());
            this.shellConnect.setPassword(this.password.getPassword());
            if ("tcp".equals(mode)) {
                this.shellConnect.setHost(hostValue + ":" + this.port.getIntValue());
                this.shellConnect.setDatabase(this.database.getTextTrim());
            }
            this.shellConnect.setOsType(ShellPrototype.HSQLDB);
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
