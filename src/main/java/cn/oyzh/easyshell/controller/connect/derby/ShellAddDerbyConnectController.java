package cn.oyzh.easyshell.controller.connect.derby;

import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.fx.driver.ShellDriverProviderPane;
import cn.oyzh.easyshell.domain.ShellGroup;
import cn.oyzh.easyshell.event.ShellEventUtil;
import cn.oyzh.easyshell.fx.ShellOsTypeComboBox;
import cn.oyzh.easyshell.fx.derby.DerbyDatabaseFileField;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.derby.ShellDerbyHelper;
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
 * Derby 连接新增控制器。
 *
 * <p>支持文件、远程两种连接模式。</p>
 *
 * @since 2026-11-29
 */
@StageAttribute(
        stageStyle = FXStageStyle.EXTENDED,
        modality = Modality.APPLICATION_MODAL,
        value = FXConst.FXML_PATH + "connect/derby/shellAddDerbyConnect.fxml"
)
/**
 * Derby 新增连接控制器。
 *
 * @author oyzh
 * @since 2026-11-29
 */
public class ShellAddDerbyConnectController extends StageController {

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
    private DerbyDatabaseFileField filePath;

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

    private ShellGroup group;

    private final ShellConnectStore connectStore = ShellConnectStore.INSTANCE;

    @Override
    public void onWindowShown(WindowEvent event) {
        super.onWindowShown(event);
        this.driverPane.setType("Derby");
        this.group = this.getProp("group");
        this.osType.selectType(ShellPrototype.DERBY);
        this.connectTimeOut.setValue(5);
        this.env.setText(ShellDerbyHelper.defaultEnvironment());
        this.createIfMissing.setSelected(false);
        this.modeFile.setSelected(true);
        this.switchMode();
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
     * 添加
     */
    @FXML
    private void add() {
        ShellConnect connect = this.buildConnect();
        if (connect == null) {
            return;
        }
        connect.setGroupId(this.group == null ? null : this.group.getGid());
        try {
            if (this.connectStore.insert(connect)) {
                ShellEventUtil.connectAdded(connect);
                MessageBox.okToast(I18nHelper.operationSuccess(), this.getWindow());
                this.setProp("connect", connect);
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
            String environmentText = ShellDerbyHelper.removeEnvironmentValue(
                    this.env.getText(), "schema");
            environmentText = ShellDerbyHelper.setEnvironmentValue(
                    environmentText, "urlMode", mode);
            environmentText = ShellDerbyHelper.setEnvironmentValue(
                    environmentText, "createIfMissing", String.valueOf(this.createIfMissing.isSelected()));
            ShellDerbyHelper.parseEnvironment(environmentText);
            ShellConnect connect = new ShellConnect();
            this.driverPane.applyTo(connect);
            connect.setType(ShellPrototype.DERBY);
            connect.setOsType(ShellPrototype.DERBY);
            connect.setConnectTimeOut(this.connectTimeOut.getIntValue());
            connect.setReadonly(this.readOnly.isSelected());
            if ("tcp".equals(mode)) {
                String hostText = this.host.getTextTrim();
                if (StringUtil.isBlank(hostText)) {
                    MessageBox.warn(I18nHelper.host(), this.getWindow());
                    return null;
                }
                String databaseText = this.database.getTextTrim();
                if (StringUtil.isBlank(databaseText)) {
                    MessageBox.warn(ShellI18nHelper.shellDerbyDbName(), this.getWindow());
                    return null;
                }
                hostValue = hostText + ":" + this.port.getIntValue();
                connect.setDatabase(databaseText);
                connect.setUser(this.user.getTextTrim());
                connect.setPassword(this.password.getPassword());
            } else {
                String filePathText = this.filePath.getTextTrim();
                if (StringUtil.isBlank(filePathText)) {
                    MessageBox.warn(ShellI18nHelper.shellDerbySelectFile(), this.getWindow());
                    return null;
                }
                Path file = Path.of(filePathText).toAbsolutePath().normalize();
                if (Files.exists(file) && !Files.isDirectory(file)) {
                    MessageBox.warn(ShellI18nHelper.shellDerbyPathNotFile()
                            + " " + file, this.getWindow());
                    return null;
                }
                if (Files.isDirectory(file)) {
                    // Derby 创建数据库要求目标目录不存在：已存在的目录只有本身是
                    // Derby 数据库（含 service.properties）才可打开；否则给明确提示
                    if (!ShellDerbyHelper.isDatabaseDirectory(file)) {
                        if (!Boolean.TRUE.equals(this.createIfMissing.isSelected())) {
                            MessageBox.warn(ShellI18nHelper.shellDerbyDirNotDatabase()
                                    + " " + file, this.getWindow());
                            return null;
                        }
                        if (!ShellDerbyHelper.isEmptyDirectory(file)) {
                            MessageBox.warn(ShellI18nHelper.shellDerbyCreateDirNotEmpty()
                                    + " " + file, this.getWindow());
                            return null;
                        }
                    }
                } else if (!Boolean.TRUE.equals(this.createIfMissing.isSelected())) {
                    MessageBox.warn(ShellI18nHelper.shellDerbyFileNotExist()
                            + " " + file, this.getWindow());
                    return null;
                }
                hostValue = ShellDerbyHelper.databasePath(file.toString()).toString();
                connect.setDatabase(null);
                connect.setUser(null);
                connect.setPassword(null);
            }
            String nameText = this.name.getTextTrim();
            if (StringUtil.isBlank(nameText)) {
                nameText = switch (mode) {
                    case "file" -> Path.of(hostValue).getFileName().toString();
                    default -> this.database.getTextTrim();
                };
                this.name.setText(nameText);
            }
            connect.setName(nameText);
            connect.setHost(hostValue);
            connect.setEnvironment(environmentText);
            connect.setRemark(this.remark.getTextTrim());
            return connect;
        } catch (Exception ex) {
            MessageBox.exception(ex, this.getWindow());
            return null;
        }
    }

    @Override
    public String getViewTitle() {
        return I18nHelper.connectAddTitle();
    }
}
