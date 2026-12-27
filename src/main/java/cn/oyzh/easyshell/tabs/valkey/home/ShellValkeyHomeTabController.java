package cn.oyzh.easyshell.tabs.valkey.home;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.easyshell.dto.valkey.ShellValkeyInfoProp;
import cn.oyzh.easyshell.valkey.ShellValkeyClient;
import cn.oyzh.easyshell.tabs.valkey.ShellValkeyTabPane;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.plus.gui.tabs.RichTabController;
import cn.oyzh.fx.plus.controls.label.FXLabel;
import cn.oyzh.fx.plus.controls.tab.FXTab;
import javafx.fxml.FXML;

/**
 * redis主页标签页控制器
 *
 * @author oyzh
 * @since 2026-11-07
 */
public class ShellValkeyHomeTabController extends RichTabController {

    /**
     * 客户端
     */
    private ShellValkeyClient client;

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
            if (newValue instanceof ShellValkeyTabPane tabPane) {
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
            ShellValkeyInfoProp prop = new ShellValkeyInfoProp();
            prop.parse(this.client.info(null));
            this.mode.text(prop.getValkeyMode());
            this.version.text(prop.getValkeyVersion());
            try {
                this.role.text(String.valueOf(this.client.role().getFirst()));
            } catch (Exception ex) {
                this.role.text("N/A");
            }
            Integer dbCount = this.client.databases();
            this.databases.text(dbCount == null ? "1" : String.valueOf(dbCount));
            Long keyCount = prop.keyCount();
            this.keyCount.text(keyCount == null ? "N/A" : String.valueOf(keyCount));
            this.usedMemory.text(prop.getUsedMemoryHuman());
            this.clients.text(String.valueOf(prop.getConnectedClients()));
            this.commands.text(String.valueOf(prop.getTotalCommandsProcessed()));
            this.uptime.text(ShellI18nHelper.uptimeDays(prop.getUptimeInSeconds() / 86400));
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
        }
    }
}
