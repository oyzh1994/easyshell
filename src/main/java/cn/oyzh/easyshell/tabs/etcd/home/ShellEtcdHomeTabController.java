package cn.oyzh.easyshell.tabs.etcd.home;

import cn.oyzh.easyshell.dto.etcd.ShellEtcdHeader;
import cn.oyzh.easyshell.dto.etcd.ShellEtcdStatus;
import cn.oyzh.easyshell.dto.etcd.ShellEtcdVersion;
import cn.oyzh.easyshell.etcd.ShellEtcdClient;
import cn.oyzh.easyshell.tabs.etcd.ShellEtcdTabPane;
import cn.oyzh.fx.plus.controls.label.FXLabel;
import cn.oyzh.fx.plus.controls.tab.FXTab;
import cn.oyzh.fx.plus.gui.tabs.RichTabController;
import javafx.fxml.FXML;

/**
 * etcd主页标签页控制器
 *
 * @author oyzh
 * @since 2026-12-24
 */
public class ShellEtcdHomeTabController extends RichTabController {

    /**
     * etcd客户端
     */
    private ShellEtcdClient client;

    /**
     * 服务端版本
     */
    @FXML
    private FXLabel serverVersion;

    /**
     * 集群版本
     */
    @FXML
    private FXLabel clusterVersion;

    /**
     * 集群id
     */
    @FXML
    private FXLabel clusterId;

    /**
     * 成员id
     */
    @FXML
    private FXLabel memberId;

    /**
     * 当前版本
     */
    @FXML
    private FXLabel revision;

    /**
     * 领导者
     */
    @FXML
    private FXLabel leader;

    @Override
    public void onTabInit(FXTab tab) {
        super.onTabInit(tab);
        tab.tabPaneProperty().addListener((observable, oldValue, newValue) -> {
            if (newValue instanceof ShellEtcdTabPane tabPane) {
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
            if (this.client == null || !this.client.isConnected()) {
                return;
            }
            ShellEtcdVersion version = this.client.version();
            ShellEtcdStatus status = this.client.status();
            ShellEtcdHeader header = status == null ? null : status.getHeader();
            this.serverVersion.text(version == null ? null : version.getServerVersion());
            this.clusterVersion.text(version == null ? null : version.getClusterVersion());
            this.clusterId.text(header == null ? null : header.getClusterId());
            this.memberId.text(header == null ? null : header.getMemberId());
            this.revision.text(header == null ? null : String.valueOf(header.getRevision()));
            this.leader.text(status == null ? null : status.getLeader());
        } catch (Exception ex) {
            ex.printStackTrace();
        }
    }
}