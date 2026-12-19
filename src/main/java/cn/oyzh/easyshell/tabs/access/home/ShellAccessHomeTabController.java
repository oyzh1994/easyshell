package cn.oyzh.easyshell.tabs.access.home;

import cn.oyzh.easyshell.access.ShellAccessClient;
import cn.oyzh.easyshell.access.ShellAccessHelper;
import cn.oyzh.easyshell.tabs.access.ShellAccessTabPane;
import cn.oyzh.fx.gui.tabs.RichTabController;
import cn.oyzh.fx.plus.controls.label.FXLabel;
import cn.oyzh.fx.plus.controls.tab.FXTab;
import cn.oyzh.fx.plus.information.MessageBox;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;

/**
 * Access 主页标签页控制器。
 *
 * @author oyzh
 * @since 2026-12-19
 */
public class ShellAccessHomeTabController extends RichTabController implements Initializable {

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
     * 文件路径
     */
    @FXML
    private FXLabel filePath;

    /**
     * 只读状态
     */
    @FXML
    private FXLabel readOnly;

    @Override
    public void onTabInit(FXTab tab) {
        super.onTabInit(tab);
        tab.tabPaneProperty().addListener((observable, oldValue, newValue) -> {
            if (newValue instanceof ShellAccessTabPane tabPane) {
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
    private void initInfo(ShellAccessClient client) {
        try {
            if (client.isClosed()) {
                return;
            }
            this.type.text(client.selectProduct());
            this.version.text(client.selectVersion());
            this.filePath.text(ShellAccessHelper.connConfig(client.getShellConnect()).getFilePath());
            this.readOnly.text(String.valueOf(client.isReadonly()));
        } catch (Exception ex) {
            MessageBox.exception(ex, this.getWindow());
        }
    }
}
