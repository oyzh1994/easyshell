package cn.oyzh.easyshell.tabs.influxdb.home;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.easyshell.influxdb.ShellInfluxdbClient;
import cn.oyzh.easyshell.influxdb.ShellInfluxdbHelper;
import cn.oyzh.easyshell.tabs.influxdb.ShellInfluxdbTabPane;
import cn.oyzh.fx.plus.gui.tabs.RichTabController;
import cn.oyzh.fx.plus.controls.label.FXLabel;
import cn.oyzh.fx.plus.controls.tab.FXTab;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;

/**
 * InfluxDB 主页标签页控制器。
 *
 * @author oyzh
 * @since 2027-01-02
 */
public class ShellInfluxdbHomeTabController extends RichTabController implements Initializable {

    /**
     * 类型
     */
    @FXML
    private FXLabel type;

    /**
     * 版本
     */
    @FXML
    private FXLabel version;

    /**
     * 连接地址
     */
    @FXML
    private FXLabel url;

    /**
     * 数据库
     */
    @FXML
    private FXLabel database;

    /**
     * 只读状态
     */
    @FXML
    private FXLabel readOnly;

    @Override
    public void onTabInit(FXTab tab) {
        super.onTabInit(tab);
        tab.tabPaneProperty().addListener((observable, oldValue, newValue) -> {
            if (newValue instanceof ShellInfluxdbTabPane tabPane) {
                if (tabPane.getClient() != null) {
                    this.initInfo(tabPane.getClient());
                } else {
                    tabPane.clientProperty().addListener((observable1, oldValue1, newValue1) -> {
                        if (newValue1 != null) {
                            this.initInfo(newValue1);
                        }
                    });
                }
            }
        });
        super.flushTab();
    }

    /**
     * 初始化信息
     *
     * @param client 客户端
     */
    private void initInfo(ShellInfluxdbClient client) {
        try {
            if (client.isClosed()) {
                return;
            }
            this.type.text(client.selectProduct());
            this.version.text(client.selectVersion());
            this.url.text(ShellInfluxdbHelper.connectionUrl(ShellInfluxdbHelper.connConfig(client.getShellConnect())));
            this.database.text(client.currentDatabase());
            this.readOnly.text(String.valueOf(client.isReadonly()));
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
        }
    }
}
