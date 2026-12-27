package cn.oyzh.easyshell.controller.connect.local;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.system.OSUtil;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.domain.ShellGroup;
import cn.oyzh.easyshell.event.ShellEventUtil;
import cn.oyzh.easyshell.fx.ShellOsTypeComboBox;
import cn.oyzh.easyshell.fx.login.ShellLoginScriptProviderPane;
import cn.oyzh.easyshell.fx.term.ShellTermBackspaceTypeCombobox;
import cn.oyzh.easyshell.fx.term.ShellTermTypeComboBox;
import cn.oyzh.easyshell.login.ShellLoginScriptOptions;
import cn.oyzh.easyshell.store.ShellConnectStore;
import cn.oyzh.fx.plus.gui.combobox.CharsetComboBox;
import cn.oyzh.fx.plus.gui.text.field.ClearableTextField;
import cn.oyzh.fx.plus.FXConst;
import cn.oyzh.fx.plus.controller.StageController;
import cn.oyzh.fx.plus.controls.button.FXCheckBox;
import cn.oyzh.fx.plus.controls.tab.FXTabPane;
import cn.oyzh.fx.plus.controls.text.area.FXTextArea;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.window.FXStageStyle;
import cn.oyzh.fx.plus.window.StageAttribute;
import cn.oyzh.i18n.I18nHelper;
import javafx.fxml.FXML;
import javafx.stage.Modality;
import javafx.stage.WindowEvent;

/**
 * local连接新增业务
 *
 * @author oyzh
 * @since 2025-04-24
 */
@StageAttribute(
        stageStyle = FXStageStyle.EXTENDED,
        modality = Modality.APPLICATION_MODAL,
        value = FXConst.FXML_PATH + "connect/local/shellAddLocalConnect.fxml"
)
/**
 * Local 新增连接控制器。
 *
 * @author oyzh
 * @since 2025-06-14
 */
public class ShellAddLocalConnectController extends StageController {

    /**
     * 登录脚本面板
     */
    @FXML
    private ShellLoginScriptProviderPane loginScriptPane;

    /**
     * tab组件
     */
    @FXML
    private FXTabPane tabPane;

    /**
     * 名称
     */
    @FXML
    private ClearableTextField name;

    /**
     * 备注
     */
    @FXML
    private FXTextArea remark;

    /**
     * 字符集
     */
    @FXML
    private CharsetComboBox charset;

    /**
     * 终端退格类型
     */
    @FXML
    private ShellTermBackspaceTypeCombobox backspaceType;

    /**
     * alt修饰
     */
    @FXML
    private FXCheckBox altSendsEscape;

    /**
     * 终端类型
     */
    @FXML
    private ShellTermTypeComboBox termType;

    /**
     * 系统类型
     */
    @FXML
    private ShellOsTypeComboBox osType;

//    /**
//     * 开启背景
//     */
//    @FXML
//    private FXToggleSwitch enableBackground;
//
//    /**
//     * 背景面板
//     */
//    @FXML
//    private FXTab backgroundTab;
//
//    /**
//     * 背景图片
//     */
//    @FXML
//    private ChooseFileTextField backgroundImage;

    /**
     * 分组
     */
    private ShellGroup group;

    /**
     * ssh连接储存对象
     */
    private final ShellConnectStore connectStore = ShellConnectStore.INSTANCE;

    /**
     * 添加连接信息
     */
    @FXML
    private void add() {
        // 检查名称
        if (!this.name.validate()) {
            return;
        }
//        // 检查背景配置
//        if (this.enableBackground.isSelected()) {
//            if (!this.backgroundImage.validate()) {
//                this.tabPane.select(this.backgroundTab);
//                return;
//            }
//        }
        try {
            ShellConnect shellConnect = new ShellConnect();
            String name = this.name.getTextTrim();
            String remark = this.remark.getTextTrim();
            String osType = this.osType.getSelectedItem();
            String charset = this.charset.getCharsetName();
            String termType = this.termType.getSelectedItem();
//            String backgroundImage = this.backgroundImage.getText();
            int backspaceType = this.backspaceType.getSelectedIndex();
            boolean altSendsEscape = this.altSendsEscape.isSelected();
//            boolean enableBackground = this.enableBackground.isSelected();

            shellConnect.setName(name);
            shellConnect.setOsType(osType);
            shellConnect.setRemark(remark);
            shellConnect.setCharset(charset);
            shellConnect.setBackspaceType(backspaceType);
            shellConnect.setAltSendsEscape(altSendsEscape);
            shellConnect.setTermType(termType);
//            // 背景配置
//            shellConnect.setBackgroundImage(backgroundImage);
//            shellConnect.setEnableBackground(enableBackground);
            // 分组及类型
            shellConnect.setType("local");
            shellConnect.setGroupId(this.group == null ? null : this.group.getGid());
            // 登录脚本
            ShellLoginScriptOptions.setScripts(shellConnect, this.loginScriptPane.getItems());
            // 保存数据
            if (this.connectStore.insert(shellConnect)) {
                ShellEventUtil.connectAdded(shellConnect);
                MessageBox.okToast(I18nHelper.operationSuccess(), this.getWindow());
                this.setProp("connect", shellConnect);
                this.closeWindow();
            } else {
                MessageBox.warn(I18nHelper.operationFail(), this.getWindow());
            }
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            MessageBox.exception(ex, this.getWindow());
        }
    }

    @Override
    protected void bindListeners() {
        super.bindListeners();
//        // 背景配置
//        this.enableBackground.selectedChanged((observable, oldValue, newValue) -> {
//            if (newValue) {
//                NodeGroupUtil.enable(this.backgroundTab, "background");
//            } else {
//                NodeGroupUtil.disable(this.backgroundTab, "background");
//            }
//        });
    }

    @Override
    public void onWindowShown(WindowEvent event) {
        super.onWindowShown(event);
        this.group = this.getProp("group");
        this.name.setText(I18nHelper.localTerminal());
        if (OSUtil.isWindows()) {
            this.osType.select("Windows");
        } else if (OSUtil.isMacOS()) {
            this.osType.select("Macos");
        } else if (OSUtil.isLinux()) {
            this.osType.select("Linux");
        }
        this.stage.switchOnTab();
        this.stage.hideOnEscape();
    }

    @Override
    public String getViewTitle() {
        return I18nHelper.connectAddTitle();
    }

    // /**
    //  * 选择背景图片
    //  */
    // @FXML
    // private void chooseBackgroundImage() {
    //     File file = FXChooserHelper.choose(I18nHelper.pleaseSelectFile(), new FileExtensionFilter("Types", "*.jpeg", "*.jpg", "*.png", "*.gif"));
    //     if (file != null) {
    //         this.backgroundImage.setText(file.getPath());
    //     }
    // }
}
