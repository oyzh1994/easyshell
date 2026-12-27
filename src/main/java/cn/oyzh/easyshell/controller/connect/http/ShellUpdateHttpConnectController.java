package cn.oyzh.easyshell.controller.connect.http;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.event.ShellEventUtil;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.store.ShellConnectStore;
import cn.oyzh.easyshell.fx.proxy.ShellProxyProviderPane;
import cn.oyzh.fx.plus.gui.text.field.ClearableTextField;
import cn.oyzh.fx.plus.gui.text.field.NumberTextField;
import cn.oyzh.fx.plus.FXConst;
import cn.oyzh.fx.plus.controller.StageController;
import cn.oyzh.fx.plus.controls.tab.FXTab;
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
 * 修改 HTTP 工作区。
 *
 * @author oyzh
 * @since 2026-11-08
 */
@StageAttribute(
        stageStyle = FXStageStyle.EXTENDED,
        modality = Modality.APPLICATION_MODAL,
        value = FXConst.FXML_PATH + "connect/http/shellUpdateHttpConnect.fxml"
)
/**
 * HTTP 编辑连接控制器。
 *
 * @author oyzh
 * @since 2026-11-08
 */
public class ShellUpdateHttpConnectController extends StageController {
    /**
     * 代理配置面板
     */
    @FXML
    private ShellProxyProviderPane proxyPane;

    /**
     * 名称
     */
    @FXML
    private ClearableTextField name;

    /**
     * 连接超时
     */
    @FXML
    private NumberTextField connectTimeOut;

    /**
     * 备注
     */
    @FXML
    private FXTextArea remark;

    /**
     * 主配置标签页
     */
    @FXML
    private FXTabPane tabPane;

    /**
     * 代理配置页
     */
    @FXML
    private FXTab proxyTab;

    /**
     * 连接
     */
    private ShellConnect shellConnect;

    /**
     * 连接存储
     */
    private final ShellConnectStore connectStore = ShellConnectStore.INSTANCE;

    @Override
    public void onWindowShown(WindowEvent event) {
        super.onWindowShown(event);
        this.shellConnect = this.getProp("shellConnect");
        this.proxyPane.setProtocolItems("HTTP");
        this.name.setText(this.shellConnect.getName());
        this.connectTimeOut.setValue(this.shellConnect.getConnectTimeOut());
        this.remark.setText(this.shellConnect.getRemark());
        // 代理配置
        this.proxyPane.configure(this.shellConnect);
        this.stage.hideOnEscape();
    }

    /**
     * 更新
     */
    @FXML
    private void update() {
        String nameText = this.name.getTextTrim();
        if (StringUtil.isBlank(nameText)) {
            MessageBox.warn(I18nHelper.contentCanNotEmpty(), this.getWindow());
            return;
        }
        this.shellConnect.setName(nameText);
        // HTTP 连接不再配置基础地址，请求使用完整 URL 或环境变量
        this.shellConnect.setHost(null);
        // 检查代理配置
        if (!this.proxyPane.validate()) {
            this.tabPane.select(this.proxyTab);
            return;
        }
        this.shellConnect.setConnectTimeOut(this.connectTimeOut.getIntValue());
        this.shellConnect.setRemark(this.remark.getTextTrim());
        this.shellConnect.setType(ShellPrototype.HTTP);
        this.shellConnect.setOsType(ShellPrototype.HTTP);
        this.shellConnect.setProxyConfig(this.proxyPane.getConfig(this.shellConnect));
        this.shellConnect.setEnableProxy(this.proxyPane.isEnabledProxy());
        if (this.connectStore.replace(this.shellConnect)) {
            ShellEventUtil.connectUpdated(this.shellConnect);
            this.closeWindow();
        } else {
            MessageBox.warn(I18nHelper.operationFail(), this.getWindow());
        }
    }

    @Override
    protected void bindListeners() {
        super.bindListeners();
    }

    @Override
    public String getViewTitle() {
        return I18nHelper.connectUpdateTitle();
    }
}
