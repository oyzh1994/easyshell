package cn.oyzh.easyshell.tabs.garnet.home;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.easyshell.dto.garnet.ShellGarnetInfoProp;
import cn.oyzh.easyshell.garnet.ShellGarnetClient;
import cn.oyzh.easyshell.tabs.garnet.ShellGarnetTabPane;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.plus.gui.tabs.RichTabController;
import cn.oyzh.fx.plus.controls.label.FXLabel;
import cn.oyzh.fx.plus.controls.tab.FXTab;
import javafx.fxml.FXML;

/**
 * redis主页标签页控制器
 *
 * @author oyzh
 * @since 2027-01-02
 */
public class ShellGarnetHomeTabController extends RichTabController {

    /**
     * 客户端
     */
    private ShellGarnetClient client;

    @FXML
    private FXLabel version;

    @FXML
    private FXLabel mode;

    @FXML
    private FXLabel role;

    @FXML
    private FXLabel databases;

    @FXML
    private FXLabel keyCount;

    @FXML
    private FXLabel usedMemory;

    @FXML
    private FXLabel clients;

    @FXML
    private FXLabel uptime;

    @FXML
    private FXLabel commands;

    @Override
    public void onTabInit(FXTab tab) {
        super.onTabInit(tab);
        tab.tabPaneProperty().addListener((observable, oldValue, newValue) -> {
            if (newValue instanceof ShellGarnetTabPane tabPane) {
                if (tabPane.getClient() != null) {
                    this.client = tabPane.getClient();
                    this.initInfo();
                } else {
                    tabPane.clientProperty().addListener((observable1, oldValue1, newValue1) -> {
                        if (newValue1 != null) {
                            this.client = newValue1;
                            this.initInfo();
                        }
                    });
                }
            }
        });
        super.flushTab();
    }

    /**
     * 初始化信息
     */
    private void initInfo() {
        try {
            if (this.client == null || this.client.isClosed()) {
                return;
            }
            ShellGarnetInfoProp prop = new ShellGarnetInfoProp();
            prop.parse(this.client.info(null));
            this.version.text(prop.getGarnetVersion());
            this.mode.text(prop.getGarnetMode());
            try {
                this.role.text(String.valueOf(this.client.role().getFirst()));
            } catch (Exception ex) {
                this.role.text("N/A");
            }
            Integer dbCount = this.client.databases();
            this.databases.text(dbCount == null ? "1" : String.valueOf(dbCount));
            Long keyCount = prop.keyCount();
            this.usedMemory.text(prop.getUsedMemoryHuman());
            this.clients.text(String.valueOf(prop.getConnectedClients()));
            this.commands.text(String.valueOf(prop.getTotalCommandsProcessed()));
            this.keyCount.text(keyCount == null ? "N/A" : String.valueOf(keyCount));
            this.uptime.text(ShellI18nHelper.uptimeDays(prop.getUptimeInSeconds() / 86400));
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
        }
    }
}
