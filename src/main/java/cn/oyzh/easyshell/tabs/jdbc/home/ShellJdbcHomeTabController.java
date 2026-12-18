package cn.oyzh.easyshell.tabs.jdbc.home;

import cn.oyzh.easyshell.db.ShellDBProviderConfig;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.jdbc.ShellJdbcClient;
import cn.oyzh.easyshell.jdbc.ShellJdbcHelper;
import cn.oyzh.easyshell.tabs.jdbc.ShellJdbcTabPane;
import cn.oyzh.fx.gui.tabs.RichTabController;
import cn.oyzh.fx.plus.controls.label.FXLabel;
import cn.oyzh.fx.plus.controls.tab.FXTab;
import cn.oyzh.fx.plus.information.MessageBox;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;

/**
 * 通用 JDBC 主页标签页控制器。
 *
 * @author oyzh
 * @since 2026-12-16
 */
public class ShellJdbcHomeTabController extends RichTabController implements Initializable {

    /**
     * 产品
     */
    @FXML
    private FXLabel product;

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
     * 驱动
     */
    @FXML
    private FXLabel driver;

    /**
     * 当前库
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
            if (newValue instanceof ShellJdbcTabPane tabPane) {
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
    private void initInfo(ShellJdbcClient client) {
        try {
            if (client.isClosed()) {
                return;
            }
            ShellConnect connect = client.getShellConnect();
            this.product.text(client.selectProduct());
            this.version.text(client.selectVersion());
            this.url.text(ShellJdbcHelper.url(connect));
            Object driverId = connect.getExtra(ShellDBProviderConfig.EXTRA_DRIVER_ID);
            this.driver.text(driverId == null ? null : driverId.toString());
            String database = client.currentCatalog();
            if (database == null) {
                database = client.currentSchema();
            }
            this.database.text(ShellJdbcHelper.displayDatabase(database));
            this.readOnly.text(String.valueOf(client.isReadonly()));
        } catch (Exception ex) {
            MessageBox.exception(ex, this.getWindow());
        }
    }
}
